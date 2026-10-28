package com.ultimate_kevin.mirror_moon_engine.rpg.runtime;

import com.mojang.logging.LogUtils;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.*;
import java.io.IOException;
import java.util.*;
import static com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillDefinition.*;

/** Authoritative skill runtime. The camera and vanilla action pipeline do not depend on it. */
public final class RpgServer {
    private static final Map<MinecraftServer,RpgServer> SERVERS=new IdentityHashMap<>();
    private static final UUID SPEED_ID=UUID.nameUUIDFromBytes("mirror_moon_engine:speed".getBytes(java.nio.charset.StandardCharsets.UTF_8));
    private static final UUID HEALTH_ID=RpgAttributeLimits.HEALTH_ID;
    private static final TagKey<EntityType<?>> BOSSES=TagKey.create(Registries.ENTITY_TYPE,new ResourceLocation("mirror_moon_engine","bosses"));
    public final MinecraftServer server;
    public final SkillLibrary library;
    public final ServerAssets assets;
    public final RpgMounts mounts;
    public RpgRules rules;
    public RuleDocument ruleDocument=new RuleDocument();
    private final java.nio.file.Path rulesFile;
    public int rulesRevision=1;
    private final PlayerProgress progress;
    private final Jx3TalentRules talentRules;
    private final Map<UUID,Combatant> fighters=new HashMap<>();
    private final List<Action> actions=new ArrayList<>();
    private final Map<UUID,int[]> watching=new HashMap<>();
    private boolean ticking;
    private long visualSequence;
    public final NpcAbilities npcs=new NpcAbilities(this);
    public final InventoryConsumables consumables=new InventoryConsumables(this);
    public final RpgBags bags=new RpgBags(this);
    public final RpgBanks banks=new RpgBanks();
    public final RpgEquipmentExtras equipmentExtras=new RpgEquipmentExtras();
    public final RpgShops shops;
    public final RpgParties parties;
    public final RpgMapFlags mapFlags;

    private RpgServer(MinecraftServer server) {
        this.server=server;
        try{talentRules=Jx3TalentRules.bundled();}catch(java.io.IOException invalid){throw new IllegalStateException("内置奇穴规则无法读取",invalid);}
        rulesFile=server.getWorldPath(LevelResource.ROOT).resolve("mirror_moon_engine/rules.json");
        try{ruleDocument=RuleDocument.load(rulesFile);}catch(Exception ex){LogUtils.getLogger().error("RPG rules invalid; using example defaults without overwriting the file",ex);}
        rules=ruleDocument.combat;
        progress=server.overworld().getDataStorage().computeIfAbsent(PlayerProgress::load,PlayerProgress::new,PlayerProgress.KEY);
        mounts=server.overworld().getDataStorage().computeIfAbsent(RpgMounts::load,RpgMounts::new,RpgMounts.KEY);
        parties=server.overworld().getDataStorage().computeIfAbsent(RpgParties::load,RpgParties::new,RpgParties.KEY);
        mapFlags=server.overworld().getDataStorage().computeIfAbsent(RpgMapFlags::load,RpgMapFlags::new,RpgMapFlags.KEY);
        library=new SkillLibrary(server.getWorldPath(LevelResource.ROOT).resolve("mirror_moon_engine/skills"));
        assets=new ServerAssets(server.getWorldPath(LevelResource.ROOT).resolve("mirror_moon_engine/assets"),this);
        shops=new RpgShops(this,server.getWorldPath(LevelResource.ROOT).resolve("mirror_moon_engine/shops"));
        reload();
    }
    public static RpgServer get(MinecraftServer server) { return SERVERS.computeIfAbsent(server,RpgServer::new); }
    public static void close(MinecraftServer server) {
        var runtime=SERVERS.get(server);
        if(runtime!=null){for(var action:runtime.actions)runtime.stopTravel(action,false);runtime.actions.clear();runtime.consumables.clear();}
        SERVERS.remove(server);
    }
    public static boolean traveling(ServerPlayer player) {
        var runtime=SERVERS.get(player.server);
        return runtime!=null&&runtime.actions.stream().anyMatch(a->a.caster==player&&!a.finished&&a.travel!=null);
    }
    public static void reloadIfRunning() { for(var value:SERVERS.values()) value.server.execute(value::reload); }
    public long now() { return server.overworld().getGameTime(); }
    public boolean reload() {
        try { shops.reload(); library.load(); for(var p:server.getPlayerList().getPlayers()) sendLibraryNow(p); return true; }
        catch(Exception ex) { LogUtils.getLogger().error("Cannot load RPG library; previous definitions retained",ex); return false; }
    }
    public PlayerProgress.Character character(ServerPlayer player) {
        var c=progress.character(player.getUUID(),rules);
        if(!c.activeKungfu.isEmpty()){
            var heart=library.get(c.activeKungfu);
            if(heart==null||!heart.kungfu.heart()||SkillLearning.rank(c,heart)<1||c.stats.level<heart.growth.minimumLevel){c.activeKungfu="";progress.setDirty();}
        }
        return c;
    }
    public void syncProgress(ServerPlayer player){progress.setDirty();sendState(player);}
    public void openBackpack(ServerPlayer player) {
        var f = fighter(player); if (now() - f.lastInventory < 3) return; f.lastInventory = now();
        try { bags.open(player); progress.setDirty(); sendState(player); }
        catch (RuntimeException failure) { LogUtils.getLogger().error("Cannot open RPG bag for {}", player.getUUID(), failure); result(player, false, "背包数据无法读取，原数据已保留"); }
    }
    public void openDesktop(ServerPlayer player,int windows) {
        if(windows<1||(windows&~RpgDesktopMenu.PERSONAL_WINDOWS)!=0||!player.isAlive()||player.isSpectator()||!RpgInventoryAccess.menuAllowed(player)
                ||!player.containerMenu.getCarried().isEmpty()||!player.inventoryMenu.getCarried().isEmpty())return;
        var f=fighter(player);if(now()-f.lastInventory<3)return;f.lastInventory=now();
        try{
            RpgEquipmentSets.active(player);var storage=bags.initialize(player);
            net.minecraftforge.network.NetworkHooks.openScreen(player,new net.minecraft.world.SimpleMenuProvider(
                    (id,inventory,ignored)->new RpgDesktopMenu(id,inventory,storage,windows),net.minecraft.network.chat.Component.literal("江湖")),
                    buffer->buffer.writeVarInt(windows));
            progress.setDirty();sendState(player);
        }catch(RuntimeException failure){LogUtils.getLogger().error("Cannot open RPG windows for {}",player.getUUID(),failure);result(player,false,"界面数据无法读取，原数据已保留");}
    }
    public void openCrafting(ServerPlayer player, int profession) {
        if (!Jx3LifeCraftAction.manufacturing(profession) || !player.isAlive() || player.isSpectator()
                || !RpgInventoryAccess.menuAllowed(player) || !player.containerMenu.getCarried().isEmpty()
                || !player.inventoryMenu.getCarried().isEmpty()
                || player.containerMenu instanceof RpgCraftingMenu craft && craft.remaining() > 0) return;
        var f = fighter(player); if (now() - f.lastInventory < 3) return; f.lastInventory = now();
        try {
            RpgEquipmentSets.active(player); var storage = bags.initialize(player);
            net.minecraftforge.network.NetworkHooks.openScreen(player, new net.minecraft.world.SimpleMenuProvider(
                    (id, inventory, ignored) -> new RpgCraftingMenu(id, inventory, storage, profession),
                    net.minecraft.network.chat.Component.literal("制造")), buffer -> buffer.writeVarInt(profession));
            progress.setDirty(); sendState(player);
        } catch (RuntimeException failure) {
            LogUtils.getLogger().error("Cannot open manufacturing for {}", player.getUUID(), failure);
            result(player, false, "制造界面无法打开，原数据已保留");
        }
    }
    public void openCharacter(ServerPlayer player) {
        var f = fighter(player); if (now() - f.lastInventory < 3) return; f.lastInventory = now();
        if (!player.isAlive() || player.isSpectator() || !RpgInventoryAccess.menuAllowed(player)
                || !player.containerMenu.getCarried().isEmpty() || !player.inventoryMenu.getCarried().isEmpty()) return;
        try {
            RpgEquipmentSets.active(player); var storage = bags.initialize(player);
            net.minecraftforge.network.NetworkHooks.openScreen(player, new net.minecraft.world.SimpleMenuProvider(
                    (id, inventory, ignored) -> new RpgCharacterMenu(id, inventory, storage), net.minecraft.network.chat.Component.literal("角色")));
            progress.setDirty(); sendState(player);
        } catch (IllegalArgumentException invalid) {result(player, false, "装备数据无法读取，原数据已保留");}
    }
    private Combatant fighter(LivingEntity entity) {
        var f=fighters.get(entity.getUUID());
        if(f==null) {
            if(entity instanceof ServerPlayer player) {
                var c=character(player); f=new Combatant(entity,c.stats,c.resources); f.clock.restore(c.clock);f.combat.restore(c.combatUntil);
            } else f=new Combatant(entity,new CombatStats(),new HashMap<>());
            fighters.put(entity.getUUID(),f);
        }
        f.entity=entity;
        if(entity instanceof ServerPlayer player){
            var c=character(player);var heart=library.get(c.activeKungfu);int mount=heart!=null&&heart.kungfu.heart()?heart.kungfu.mountId:0;
            var next=RpgEquipmentStats.refresh(this,player,c.stats,mount,f.equipmentStats);
            if(next!=f.equipmentStats){f.equipmentStats=next;f.stats=next.bonuses.stats();}
            updateModifiers(f);
        }
        return f;
    }
    public void login(ServerPlayer player) {
        parties.login(this,player);
        var c=character(player);
        if(c.loadout.stream().allMatch(String::isEmpty)) {
            String[] defaults={"four_symbols","two_forms","sword_vortex","sleeve_heal","taiji_field","charge","cloud_step","mind_shield","healing_dance","flowing_lotus","bleeding_spear","sword_finish","interrupt","last_stand"};
            for(int i=0;i<defaults.length;i++) if(library.get("mirror_moon_engine:"+defaults[i])!=null) c.loadout.set(i,"mirror_moon_engine:"+defaults[i]);
            progress.setDirty();
        }
        fighter(player);sendLibraryNow(player);sendState(player);
    }
    public void sendLibrary(ServerPlayer player) {
        var f=fighter(player);if(now()-f.lastLibrary<40)return;f.lastLibrary=now();sendLibraryNow(player);
    }
    private void sendLibraryNow(ServerPlayer player) {
        mapFlags.sync(player);
        RpgNetwork.send(player,"library_start",Map.of("editable",player.hasPermissions(2),"rules",rules,"ruleDocument",ruleDocument,"rulesRevision",rulesRevision));
        for(var s:library.all()) RpgNetwork.send(player,"skill",Map.of("skill",s,"revision",library.revision(s.id)));
        RpgNetwork.send(player,"library_deleted",library.deletedRevisions());
        RpgNetwork.send(player,"library_end",Map.of("count",library.all().size()));
    }
    public void publish(ServerPlayer player,RpgNetwork.Publish request) {
        if(!player.hasPermissions(2)) { result(player,false,"你可以编辑和保存草稿；发布到服务器需要管理员权限"); return; }
        var f=fighter(player);if(now()-f.lastPublish<10) { result(player,false,"请稍后再发布");return; }
        f.lastPublish=now();
        try {
            var skill=SkillCodec.decode(request.json());
            for(var fx:skill.effects)if(fx.style!=null&&!fx.style.asset.isEmpty()){
                var asset=assets.get(fx.style.asset);
                if(!fx.style.animation.isEmpty()&&!asset.model().animations.containsKey(fx.style.animation))throw new IllegalArgumentException("事件模型中没有这段动画");
            }
            if(!skill.visual.asset.isEmpty()) {
                var asset=assets.get(skill.visual.asset);
                if(!skill.visual.animation.isEmpty()&&!asset.model().animations.containsKey(skill.visual.animation))throw new IllegalArgumentException("模型中没有这段动画");
            }
            if(!skill.icon.isEmpty())assets.icon(skill.icon);
            validateMotionAssets(skill.motion,skill.hitbox,skill.shape==Shape.BONE);
            for(var fx:skill.effects){
                if(fx.motion!=null&&!fx.motion.asset.isEmpty())validateMotionAssets(fx.motion,fx.hitbox==null?skill.hitbox:fx.hitbox,false);
                if(fx.boneMotion!=null&&!fx.boneMotion.asset.isEmpty())validateMotionAssets(fx.boneMotion,fx.hitbox==null?skill.hitbox:fx.hitbox,fx.selection.shape==Shape.BONE&&fx.selection.policy!=TargetPolicy.INHERIT||skill.shape==Shape.BONE);
            }
            for(String cost:skill.costs.keySet()) if(!rules.resources.containsKey(cost)) throw new IllegalArgumentException("未知资源："+cost);
            for(var effect:skill.effects)if(effect.type==EffectType.DASH&&effect.movement.upkeepCost>0&&!rules.resources.containsKey(effect.movement.upkeepResource))throw new IllegalArgumentException("未知持续消耗资源："+effect.movement.upkeepResource);
            int revision=library.publish(skill,request.expectedRevision());
            for(var p:server.getPlayerList().getPlayers()) RpgNetwork.send(p,"skill",Map.of("skill",skill,"revision",revision));
            RpgNetwork.send(player,"publish_ack",Map.of("id",skill.id,"revision",revision));
            result(player,true,"已发布「"+skill.name+"」");
        } catch(Exception ex) { result(player,false,ex.getMessage()==null?"发布失败":ex.getMessage()); }
    }
    public void deleteSkill(ServerPlayer player,RpgNetwork.DeleteSkill request) {
        try {
            if(!player.hasPermissions(2))throw new IllegalArgumentException("删除服务器招式需要管理员权限");
            var f=fighter(player);if(now()-f.lastPublish<10)throw new IllegalArgumentException("请稍后再删除");f.lastPublish=now();
            var skill=library.get(request.id());String name=skill==null?request.id():skill.name;
            int revision=library.delete(request.id(),request.expectedRevision());
            for(var a:actions)if(a.skill.id.equals(request.id())) {stopTravel(a,false);a.finished=true;stopMotion(a.caster);}
            if(!ticking)actions.removeIf(a->a.finished);
            progress.removeSkillBindings(request.id());fighters.values().forEach(value->value.clock.reset(request.id()));npcs.removeSkill(request.id());
            for(var p:server.getPlayerList().getPlayers()) {
                RpgNetwork.send(p,"skill_deleted",Map.of("id",request.id(),"revision",revision));sendState(p);
            }
            RpgNetwork.send(player,"delete_ack",Map.of("id",request.id(),"success",true));
            result(player,true,"已删除「"+name+"」，原招式已备份");
        } catch(Exception ex) {
            RpgNetwork.send(player,"delete_ack",Map.of("id",request.id(),"success",false));
            result(player,false,ex.getMessage()==null?"删除失败，招式保留":ex.getMessage());
        }
    }
    private void validateMotionAssets(Motion motion,SkillDefinition.Hitbox box,boolean bone)throws Exception {
        if(motion.asset.isEmpty())return;
        var model=assets.get(motion.asset).model();var clip=model.animations.get(motion.animation);
        if(clip==null)throw new IllegalArgumentException("人物模型中没有这段动画");
        if(motion.trimStart>=clip.length()||motion.trimEnd>clip.length()+.001)throw new IllegalArgumentException("动作裁剪超出动画长度");
        for(var mapped:motion.bones.values())if(!mapped.isEmpty()&&!model.bones.containsKey(mapped))throw new IllegalArgumentException("人物动作中没有骨骼："+mapped);
        if(bone&&!model.bones.containsKey(box.bone))throw new IllegalArgumentException("命中骨骼不存在");
    }
    public SkillRequirements.Context requirementContext(LivingEntity entity,double distance) {
        return requirementContext(entity,distance,null);
    }
    private SkillRequirements.Context requirementContext(LivingEntity entity,double distance,String heldItem) {
        var f=fighter(entity);
        return new SkillRequirements.Context(){
            public int buffStacks(String key){if(CombatState.KEY.equals(key))return inCombat(entity)?1:0;if(RIDING_BUFF.equals(key))return entity.isPassenger()?1:0;var b=f.buffs.get(key);return b!=null&&b.expires>now()?b.stacks:0;}
            public double resource(String key){return f.resources.getOrDefault(key,0d);}
            public double healthRatio(){return entity.getHealth()/Math.max(.001,entity.getMaxHealth());}
            public int level(){return f.stats.level;}
            public int rank(String id){var skill=library.get(id);return skill!=null&&entity instanceof ServerPlayer p?SkillLearning.rank(character(p),skill):0;}
            public boolean tag(String key){return entity.getTags().contains(key);}
            public String heldItem(){return heldItem==null?net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(entity.getMainHandItem().getItem()).toString():heldItem;}
            public double distance(){return distance;}
        };
    }
    private void consumeBuffs(Combatant f,Map<String,Integer> costs){costs.forEach((key,count)->{var b=f.buffs.get(key);if(b!=null){b.stacks-=count;if(b.stacks<=0)f.buffs.remove(key);}});}
    public int skillRank(ServerPlayer p,String id){var s=library.get(id);return s==null?0:SkillLearning.rank(character(p),s);}
    private String kungfuFailure(ServerPlayer player,PlayerProgress.Character c,SkillDefinition heart,Combatant f,long tick){
        return kungfuFailure(player,c,heart,f,tick,requirementContext(player,0));
    }
    private String kungfuFailure(ServerPlayer player,PlayerProgress.Character c,SkillDefinition heart,Combatant f,long tick,SkillRequirements.Context context){
        String failure=KungfuActivation.failure(c,heart,casting(player),inCombat(player),player.isAlive()&&!player.isSpectator(),heart==null?0:f.clock.recoveryRemaining(heart,tick));
        if(!failure.isEmpty())return failure;
        failure=heart.castRequirements.failure(context);
        if(!failure.isEmpty())return failure;
        return !heart.requiresBuff.isEmpty()&&context.buffStacks(heart.requiresBuff)<1||!heart.forbidsBuff.isEmpty()&&context.buffStacks(heart.forbidsBuff)>0?"当前状态不满足此心法条件":"";
    }
    public boolean activateKungfu(ServerPlayer player,RpgNetwork.ActivateKungfu request){
        var c=character(player);var f=fighter(player);long tick=now();
        if(tick-f.lastLearn<5)return false;f.lastLearn=tick;
        var heart=library.get(request.skill());
        String failure=!c.activeKungfu.equals(request.expected())?"当前心法已改变，请重新选择":
                heart!=null&&library.revision(heart.id)!=request.revision()?"此心法已有新版本，请重新打开武学":
                kungfuFailure(player,c,heart,f,tick);
        if(!failure.isEmpty()){result(player,false,failure);sendState(player);return false;}
        var context=requirementContext(player,0);
        f.clock.commit(heart,tick,0);consumeBuffs(f,heart.castRequirements.consumedBuffs(context));
        if(heart.consumeRequiredBuff&&!heart.requiresBuff.isEmpty())f.buffs.remove(heart.requiresBuff);
        HeartTalentPlans.activate(c,heart.id,talentLibrary());c.clock=f.clock.snapshot();c.presetPage=0;
        if(c.presetPageSequence<Long.MAX_VALUE)c.presetPageSequence++;
        progress.setDirty();result(player,true,"已启用心法「"+heart.name+"」");sendState(player);return true;
    }
    public boolean bindKungfuPage(ServerPlayer player,RpgNetwork.BindKungfuPage request){
        var fighter=fighter(player);long tick=now();
        if(tick-fighter.lastKungfuBar<3)return false;fighter.lastKungfuBar=tick;
        var character=character(player);var heart=library.get(request.skill());
        String failure=heart!=null&&library.revision(heart.id)!=request.revision()?"此心法已有新版本，请重新打开列表":
                KungfuBarBindings.bind(character,heart,request.expected(),request.page());
        if(!failure.isEmpty()){result(player,false,failure);sendState(player);return false;}
        if(character.activeKungfu.equals(request.skill())){character.presetPage=0;if(character.presetPageSequence<Long.MAX_VALUE)character.presetPageSequence++;}
        progress.setDirty();
        result(player,true,request.page()==0?"已取消此心法的主快捷栏绑定":"已绑定此心法到主快捷栏 "+request.page());
        sendState(player);return true;
    }
    private String presetDefinitionFailure(PlayerProgress.Character character,CombatPreset preset,int heartRevision){
        if(preset==null||!preset.valid())return "战斗预设无效";
        if(!preset.heart().isEmpty()){
            var heart=library.get(preset.heart());
            if(heart==null||!heart.kungfu.heart())return "此心法定义已不存在";
            if(library.revision(heart.id)!=heartRevision)return "此心法已有新版本，请重新打开";
            if(SkillLearning.rank(character,heart)<1||character.stats.level<heart.growth.minimumLevel)return "尚未满足此心法的学习和等级条件";
        }
        if(preset.talent()>0){
            return CombatPresetTalents.referenceFailure(character,preset.heart(),preset.talent(),talentLibrary(),talentRules);
        }
        return "";
    }
    public boolean saveCombatPreset(ServerPlayer player,int slot,long expected,CombatPreset preset,int heartRevision){
        var fighter=fighter(player);long tick=now();
        if(tick-fighter.lastPresets<3)return false;fighter.lastPresets=tick;
        var character=character(player);
        String failure=presetDefinitionFailure(character,preset,heartRevision);
        if(failure.isEmpty())failure=CombatPresets.save(character,slot,expected,preset);
        if(!failure.isEmpty()){result(player,false,failure);sendState(player);return false;}
        progress.setDirty();result(player,true,preset.empty()?"战斗预设已删除":"战斗预设已保存");sendState(player);return true;
    }
    public boolean equipmentSet(ServerPlayer player,int target,int expected,long revision){
        var fighter=fighter(player);long tick=now();
        if(tick-fighter.lastPresets<3)return false;fighter.lastPresets=tick;
        String failure=!character(player).enabled||casting(player)||inCombat(player)?"当前状态不能更换装备方案":"";
        try{
            var change=RpgEquipmentSets.prepare(player,target,expected,revision);
            if(failure.isEmpty())failure=change.failure();
            if(failure.isEmpty()){change.commit().run();result(player,true,"已切换装备方案 "+target);sendState(player);return true;}
        }catch(IllegalArgumentException|IllegalStateException invalid){failure="备用装备数据已改变或无法读取，原数据已保留";}
        result(player,false,failure);sendState(player);return false;
    }
    public boolean applyCombatPreset(ServerPlayer player,int slot,long expected,String expectedHeart,int heartRevision,long equipmentRevision){
        var fighter=fighter(player);long tick=now();
        if(tick-fighter.lastPresets<3)return false;fighter.lastPresets=tick;
        var character=character(player);var preset=character.combatPresets.get(slot);
        String failure=slot<1||slot>6||preset==null||preset.heart().isEmpty()?"此战斗预设尚未设置":
                expected!=character.combatPresetRevision?"战斗预设已改变，请重新打开":
                !character.activeKungfu.equals(expectedHeart)?"当前心法已改变，请重新选择":
                !character.enabled||!player.isAlive()||player.isSpectator()||player.isPassenger()||casting(player)||inCombat(player)?"当前状态不能切换战斗预设":
                presetDefinitionFailure(character,preset,heartRevision);
        if(failure.isEmpty()&&character.presetPageSequence==Long.MAX_VALUE)failure="战斗预设版本已达上限";
        var heart=preset==null?null:library.get(preset.heart());
        boolean switchHeart=heart!=null&&!heart.id.equals(character.activeKungfu);
        RpgEquipmentSets.Change equipment=null;
        CombatPresetTalents.Prepared talents=null;
        Runnable talentCommit=()->{};
        Map<String,Integer> consumed=Map.of();
        try{
            if(failure.isEmpty()){
                talents=CombatPresetTalents.prepare(character,heart.id,preset.talent(),talentLibrary(),talentRules);
                failure=talents.failure();
            }
            if(failure.isEmpty()&&preset.equipment()>0){
                equipment=RpgEquipmentSets.prepare(player,preset.equipment(),RpgEquipmentSets.active(player),equipmentRevision);
                failure=equipment.failure();
            }
            if(failure.isEmpty()&&switchHeart){
                if(tick-fighter.lastLearn<5)failure="请稍后再切换心法";
                else{
                    String held=equipment==null?null:net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(equipment.mainHand().getItem()).toString();
                    var context=requirementContext(player,0,held);
                    failure=kungfuFailure(player,character,heart,fighter,tick,context);
                    if(failure.isEmpty())consumed=heart.castRequirements.consumedBuffs(context);
                }
            }
            if(failure.isEmpty())talentCommit=talents.commitAction(character);
            if(failure.isEmpty()&&equipment!=null)equipment.commit().run();
        }catch(IllegalArgumentException|IllegalStateException invalid){failure="备用装备数据已改变或无法读取，原数据已保留";}
        if(!failure.isEmpty()){result(player,false,failure);sendState(player);return false;}
        if(switchHeart){
            fighter.lastLearn=tick;fighter.clock.commit(heart,tick,0);consumeBuffs(fighter,consumed);
            if(heart.consumeRequiredBuff&&!heart.requiresBuff.isEmpty())fighter.buffs.remove(heart.requiresBuff);
            character.clock=fighter.clock.snapshot();
        }
        talentCommit.run();
        character.presetPage=preset.page();character.presetPageSequence++;
        progress.setDirty();result(player,true,"已切换战斗预设 "+slot);sendState(player);return true;
    }
    public boolean learn(ServerPlayer player,String id,boolean select){
        var s=library.get(id);if(s==null)return false;var c=character(player);var f=fighter(player);
        if(now()-f.lastLearn<5)return false;f.lastLearn=now();
        String failure=select||!s.growth.talentGroup.isEmpty()?talentPlanFailure(player):casting(player)?"运功期间不能改变武学方案":"";
        var definitions=talentLibrary();var prepared=TalentLearning.prepare(c,s,select,definitions,requirementContext(player,0),talentRules);
        if(failure.isEmpty())failure=prepared.failure();
        if(!failure.isEmpty()){result(player,false,failure);sendState(player);return false;}
        HeartTalentPlans.capture(c,definitions);prepared.commit(c);HeartTalentPlans.capture(c,definitions);consumeBuffs(f,prepared.buffs());
        progress.setDirty();result(player,true,select?"已启用奇穴「"+s.name+"」":"「"+s.name+"」已修至 "+SkillLearning.rank(c,s)+" 重");sendState(player);return true;
    }
    public boolean talentPlan(ServerPlayer p,int number,boolean save){
        var f=fighter(p);if(now()-f.lastLearn<5)return false;f.lastLearn=now();var c=character(p);
        String failure=talentPlanFailure(p);var prepared=LegacyTalentPlans.prepare(c,number,save,talentLibrary(),talentRules);
        if(failure.isEmpty())failure=prepared.failure();
        if(!failure.isEmpty()){result(p,false,failure);sendState(p);return false;}
        prepared.commit(c);progress.setDirty();result(p,true,save?"奇穴方案 "+number+" 已保存":"已切换奇穴方案 "+number);sendState(p);return true;
    }
    private Map<String,SkillDefinition> talentLibrary(){var result=new LinkedHashMap<String,SkillDefinition>();for(var s:library.all())result.put(s.id,s);return result;}
    private String talentPlanFailure(ServerPlayer player){
        return !character(player).enabled||!player.isAlive()||player.isSpectator()||player.isPassenger()||casting(player)||inCombat(player)
                ?"当前状态不能改变武学方案":"";
    }
    private String recipeFailure(ServerPlayer player){
        return !character(player).enabled||!player.isAlive()||player.isSpectator()||casting(player)||inCombat(player)
                ?"当前状态不能研读或更换秘籍":"";
    }
    String recipeReadingFailure(ServerPlayer player,SkillRecipes.Reading reading){
        String blocked=!character(player).enabled||inCombat(player)||traveling(player)||player.isPassenger()?"当前状态不能研读秘籍":"";
        return SkillRecipes.readingFailure(character(player),library.get(reading.skill()),library.revision(reading.skill()),reading,requirementContext(player,0),blocked);
    }
    void finishRecipeBook(ServerPlayer player,RpgInventoryAccess.Ref source,SkillRecipes.Reading reading){
        var stack=source.get();var binding=RpgRecipeBookItem.binding(stack);
        if(binding==null||!binding.skill().equals(reading.skill())||!binding.recipe().equals(reading.recipe()))return;
        var skill=library.get(reading.skill());var context=requirementContext(player,0);
        String failure=SkillRecipes.readBook(character(player),skill,library.revision(reading.skill()),reading,context,recipeFailure(player));
        if(!failure.isEmpty()){result(player,false,failure+"，未消耗秘籍");return;}
        var recipe=skill.recipes.stream().filter(r->r.id.equals(reading.recipe())).findFirst().orElseThrow();
        stack.shrink(1);source.changed();RpgInventoryAccess.changed(player);
        consumeBuffs(fighter(player),recipe.unlock.consumedBuffs(context));progress.setDirty();sendState(player);
        result(player,true,"已领悟「"+recipe.name+"」，可在武学中装备");
    }
    public void previewRecipes(ServerPlayer player,UUID request,String skill){
        sendRecipes(player,request,skill,true,"");
    }
    private void sendRecipes(ServerPlayer player,UUID request,String id,boolean accepted,String message){
        var skill=library.get(id);var response=new LinkedHashMap<String,Object>();
        if(skill!=null)response.putAll(SkillRecipes.view(character(player),skill,library.revision(id),requirementContext(player,0),recipeFailure(player)));
        response.put("request",request.toString());response.put("skill",id);response.put("accepted",accepted&&skill!=null);
        response.put("message",skill==null?"招式资料不存在":message);
        RpgNetwork.send(player,"recipe_view",response);
    }
    public boolean changeRecipe(ServerPlayer player,SkillRecipeChange request){
        var f=fighter(player);long tick=now();
        String blocked=tick-f.lastLearn<5?"操作过于频繁，请稍候":recipeFailure(player);
        f.lastLearn=tick;
        var skill=library.get(request.skill());var context=requirementContext(player,0);
        var recipe=skill==null?null:skill.recipes.stream().filter(r->r.id.equals(request.recipe())).findFirst().orElse(null);
        var consumed=recipe!=null&&request.action()==SkillRecipeChange.Action.LEARN?recipe.unlock.consumedBuffs(context):Map.<String,Integer>of();
        String failure=SkillRecipes.change(character(player),skill,library.revision(request.skill()),request,context,blocked);
        boolean accepted=failure.isEmpty();
        String message=accepted?switch(request.action()){case LEARN->"已研读秘籍";case ACTIVATE->"已装备秘籍";case DEACTIVATE->"已卸下秘籍";}:failure;
        if(accepted){consumeBuffs(f,consumed);progress.setDirty();}
        sendState(player);sendRecipes(player,request.request(),request.skill(),accepted,message);result(player,accepted,message);return accepted;
    }
    public void previewTalentPlan(ServerPlayer player,RpgNetwork.TalentPlanPreview request){
        var c=character(player);var definitions=talentLibrary();var response=new LinkedHashMap<String,Object>();
        response.put("request",request.request().toString());response.put("heart",request.heart());response.put("number",request.number());
        response.put("current",TalentRecommendation.fingerprint(c.talents));
        try{
            var selections=HeartTalentPlans.preview(c,request.heart(),request.number(),definitions);
            var quote=TalentPlanChanges.quote(c,request.heart(),request.number(),definitions,library::revision,talentRules);
            String failure=quote.valid()?talentPlanFailure(player):quote.failure();
            response.put("currentPlan",HeartTalentPlans.current(c,request.heart(),definitions));response.put("selections",selections);
            response.put("target",TalentRecommendation.fingerprint(selections));response.put("cost",quote.cost());
            response.put("revisions",quote.revisions());response.put("failure",failure);
        }catch(IllegalArgumentException invalid){
            response.put("currentPlan",1);response.put("selections",Map.of());response.put("target",TalentRecommendation.fingerprint(Map.of()));
            response.put("cost",0);response.put("revisions",Map.of());response.put("failure",invalid.getMessage());
        }
        RpgNetwork.send(player,"talent_plan_view",response);
    }
    public boolean enableTalentPlan(ServerPlayer player,TalentPlanChange request){
        var c=character(player);var f=fighter(player);long tick=now(),cost=0;
        String failure=tick-f.lastLearn<5?"操作过于频繁，请稍候":talentPlanFailure(player);
        if(failure.isEmpty()){
            f.lastLearn=tick;
            try{
                var prepared=TalentPlanChanges.prepare(c,request,talentLibrary(),library::revision,talentRules);
                failure=prepared.failure();
                if(prepared.valid()){prepared.commit(c);cost=prepared.cost();progress.setDirty();}
            }catch(IllegalArgumentException|IllegalStateException stale){failure="奇穴方案资料已改变，请重新确认";}
        }
        boolean accepted=failure.isEmpty();String message=accepted?"已启用奇穴方案 "+request.to():failure;
        sendState(player);RpgNetwork.send(player,"talent_result",Map.of("request",request.requestId().toString(),"accepted",accepted,"cost",cost,"message",message));
        result(player,accepted,message);return accepted;
    }
    public boolean recommendTalents(ServerPlayer player,TalentRecommendation request){
        var f=fighter(player);var c=character(player);long tick=now();String failure="";
        if(tick-f.lastLearn<5)failure="操作过于频繁，请稍候";
        else{
            f.lastLearn=tick;
            failure=talentPlanFailure(player);
        }
        long cost=0;
        if(failure.isEmpty()){
            var definitions=talentLibrary();var prepared=TalentRecommendations.prepare(c,request,definitions,library::revision,requirementContext(player,0),talentRules);
            failure=prepared.failure();
            if(prepared.valid()){
                HeartTalentPlans.capture(c,definitions);prepared.commit(c);HeartTalentPlans.capture(c,definitions);consumeBuffs(f,prepared.buffs());cost=prepared.cost();progress.setDirty();
            }
        }
        boolean accepted=failure.isEmpty();String message=accepted?"已应用推荐奇穴":failure;
        sendState(player);
        RpgNetwork.send(player,"talent_result",Map.of("request",request.requestId().toString(),"accepted",accepted,"cost",cost,"message",message));
        result(player,accepted,message);return accepted;
    }
    public boolean mixedTalents(ServerPlayer player,RpgNetwork.MixedTalents request){
        var f=fighter(player);if(now()-f.lastLearn<5)return false;f.lastLearn=now();
        String failure=talentPlanFailure(player);if(!failure.isEmpty()){result(player,false,failure);sendState(player);return false;}
        var c=character(player);var definitions=talentLibrary();var prepared=TalentSelections.prepare(c,request.pool(),request.expected(),request.chosen(),definitions,requirementContext(player,0),talentRules);
        if(!prepared.valid()){result(player,false,prepared.failure());sendState(player);return false;}
        HeartTalentPlans.capture(c,definitions);prepared.commit(c);HeartTalentPlans.capture(c,definitions);consumeBuffs(f,prepared.buffs());progress.setDirty();result(player,true,"已应用混选奇穴");sendState(player);return true;
    }
    public void grantProgress(ServerPlayer player,long experience,long cultivation){
        var c=character(player);c.experience=Math.min(1000000000L,c.experience+Math.max(0,experience));c.cultivation=Math.min(RpgRules.MAX_CULTIVATION,c.cultivation+Math.max(0,cultivation));
        while(c.stats.level<rules.maximumLevel&&c.experience>=rules.experienceForLevel(c.stats.level)){c.experience-=rules.experienceForLevel(c.stats.level);c.stats.level++;}
        progress.setDirty();sendState(player);
    }
    public void grantCurrency(ServerPlayer p,long delta){var c=character(p);long bounded=Math.max(-1000000000000L,Math.min(1000000000000L,delta));c.copper=Math.max(0,Math.min(1000000000000L,c.copper+bounded));progress.setDirty();sendState(p);}
    public void grantCoin(ServerPlayer p,long delta){var c=character(p);long bounded=Math.max(-1000000000000L,Math.min(1000000000000L,delta));c.coin=Math.max(0,Math.min(1000000000000L,c.coin+bounded));progress.setDirty();sendState(p);}
    public void setRole(ServerPlayer p,String name,String icon){var c=character(p);c.role=name;c.roleIcon=icon;progress.setDirty();sendState(p);}
    public void inventory(ServerPlayer player,String action,int slot){var f=fighter(player);if(now()-f.lastInventory<3)return;f.lastInventory=now();InventoryOrganizer.request(this,player,action,slot);progress.setDirty();sendState(player);}
    public void inventoryLocks(ServerPlayer player,RpgNetwork.InventoryLocks request){var f=fighter(player);if(now()-f.lastInventory<3)return;f.lastInventory=now();if(InventoryOrganizer.applyLocks(this,player,request.expected(),request.replacement()))progress.setDirty();sendState(player);}
    public void inventorySplit(ServerPlayer player,RpgNetwork.InventorySplit request){var f=fighter(player);if(now()-f.lastInventory<3)return;f.lastInventory=now();InventoryOrganizer.split(this,player,request);sendState(player);}
    public void inventoryContextUse(ServerPlayer player,RpgNetwork.InventoryContextUse request){var f=fighter(player);if(now()-f.lastInventory<3)return;f.lastInventory=now();if(InventoryOrganizer.contextUse(this,player,request))progress.setDirty();sendState(player);}
    public void equip(ServerPlayer player,RpgNetwork.Equip request) {
        if(request.slot()<0||request.slot()>=Jx3ActionBarSlots.TOTAL || (!request.skill().isEmpty()&&library.get(request.skill())==null)) return;
        if(!request.skill().isEmpty()) {String failure=SkillLearning.castFailure(character(player),library.get(request.skill()));if(!failure.isEmpty()){result(player,false,failure);return;}}
        character(player).loadout.set(request.slot(),request.skill());character(player).itemShortcuts.remove(request.slot());character(player).lifeCraftShortcuts.remove(request.slot());progress.setDirty();sendState(player);
    }
    public void bindLifeCraft(ServerPlayer player, int slot, int profession) {
        if (!player.isAlive() || player.isSpectator() || !RpgInventoryAccess.menuAllowed(player)
                || !player.containerMenu.getCarried().isEmpty() || !player.inventoryMenu.getCarried().isEmpty()) return;
        if (LifeCraftBindings.bind(character(player), slot, profession)) { progress.setDirty(); sendState(player); }
    }
    public void swap(ServerPlayer player, int from, int to) {
        if (LifeCraftBindings.swap(character(player), from, to)) { progress.setDirty(); sendState(player); }
    }
    public void publishRules(ServerPlayer player,RpgNetwork.RulesChange request) {
        if(!player.hasPermissions(2)){result(player,false,"发布规则需要管理员权限");return;}
        var f=fighter(player);if(now()-f.lastPublish<10)return;f.lastPublish=now();
        try{
            if(request.revision()!=rulesRevision)throw new IllegalArgumentException("规则已有新版本，请返回后重新打开数值规则");
            var next=RuleDocument.decode(request.json());
            for(var skill:library.all())for(var key:skill.costs.keySet())if(!next.combat.resources.containsKey(key))throw new IllegalArgumentException("现有招式仍在使用资源："+key);
            next.save(rulesFile);ruleDocument=next;rules=next.combat;rulesRevision++;
            for(var fighter:fighters.values())rules.resources.forEach((key,r)->fighter.resources.compute(key,(k,v)->CombatStats.clamp(v==null?r.initial():v,0,r.maximum())));
            for(var p:server.getPlayerList().getPlayers())sendLibraryNow(p);
            RpgNetwork.send(player,"rules_ack",Map.of("revision",rulesRevision));
            result(player,true,"数值规则已发布");
        }catch(Exception ex){result(player,false,"规则发布失败："+ex.getMessage());}
    }
    public void logout(ServerPlayer player) {
        mapFlags.logout(player);
        parties.logout(this,player);
        consumables.cancel(player);
        bags.forget(player);
        equipmentExtras.forget(player);
        banks.forget(player);
        var f=fighters.remove(player.getUUID());if(f!=null){character(player).clock=f.clock.snapshot();progress.setDirty();f.buffs.clear();updateModifiers(f);}
        removeActions(player);assets.logout(player.getUUID());
        watching.remove(player.getUUID());
    }
    public void transition(ServerPlayer player) {
        mapFlags.logout(player);
        consumables.cancel(player);
        // A control anchor belongs to its original world/entity. Keep progression and cooldowns, not temporary effects.
        var f=fighter(player);f.buffs.clear();
        endLightfoot(f);f.lightfoot.stage=0;
        removeActions(player);
        updateModifiers(f);login(player);
    }
    public void setStats(ServerPlayer player,CombatStats stats) {stats.validate();character(player).stats=stats;fighter(player);progress.setDirty();sendState(player);}
    public void trainingReset(ServerPlayer player) {
        consumables.cancel(player);
        var f=fighter(player);removeActions(player);f.buffs.clear();f.combat.clear();character(player).combatUntil=0;
        endLightfoot(f);f.lightfoot.stage=0;f.lightfoot.forward=false;
        for(var s:library.all())f.clock.reset(s.id);
        f.clock.restore(new SkillClock.Snapshot(Map.of(),0,0));
        rules.resources.forEach((key,r)->f.resources.put(key,r.maximum()));player.setHealth(player.getMaxHealth());character(player).clock=f.clock.snapshot();progress.setDirty();sendState(player);
    }
    public void cast(ServerPlayer player,RpgNetwork.Cast request) {
        if(request.slot()<0||request.slot()>=Jx3ActionBarSlots.TOTAL)return;
        var f=fighter(player);long tick=now();if(tick-f.lastRequest<2)return;f.lastRequest=tick;
        var lifeCraft=character(player).lifeCraftShortcuts.get(request.slot());
        if(lifeCraft!=null){openCrafting(player,lifeCraft);return;}
        var item=character(player).itemShortcuts.get(request.slot());
        if(item!=null){
            if(!player.isAlive()||player.isSpectator())return;
            for(int i=0;i<RpgInventoryAccess.size(player);i++)if(item.matches(RpgInventoryAccess.get(player,i))){InventoryOrganizer.request(this,player,"use",i);sendState(player);return;}
            result(player,false,"背包中没有可使用的 "+item.name());return;
        }
        castSkill(player,library.get(character(player).loadout.get(request.slot())),request);
    }
    public void worldMark(ServerPlayer player,RpgNetwork.WorldMarkCast request){
        var f=fighter(player);long tick=now();if(tick-f.lastRequest<2)return;f.lastRequest=tick;
        if(!parties.worldMarkAllowed(this,player,request))return;
        if(request.index()==WorldMarkSkills.CLEAR_GATHER){parties.worldMark(this,player,request,player.position());return;}
        var cast=new RpgNetwork.Cast(0,-1,request.x(),request.y(),request.z(),RpgNetwork.GroundIntent.MOUSE_POINT);
        castSkill(player,WorldMarkSkills.definition(request.index()),cast,point->parties.worldMark(this,player,request,point));
    }
    private boolean castSkill(ServerPlayer player,SkillDefinition s,RpgNetwork.Cast request) {
        return castSkill(player,s,request,null);
    }
    private boolean castSkill(ServerPlayer player,SkillDefinition s,RpgNetwork.Cast request,java.util.function.Consumer<Vec3> utility) {
        if(!player.isAlive()||player.isSpectator())return false;
        if(consumables.busy(player)){result(player,false,"正在使用物品，请先完成或取消");return false;}
        var f=fighter(player);long tick=now();
        if(s==null) { result(player,false,"这个技能栏尚未装备招式");return false; }
        if(inCombat(player)&&rules.lightfoot.containsSkill(s.id)){result(player,false,"战斗中不能施展大轻功");return false;}
        for(var effect:s.effects)if(effect.type==EffectType.DASH&&effect.movement.mode==TravelMode.GLIDE){
            if(effect.movement.requireForward&&(!f.lightfoot.forward||tick-f.lightfoot.lastKeep>30)){result(player,false,"持续滑翔需要保持前进键");return false;}
            if(MovementSweep.supported(player.getRootVehicle())){result(player,false,"先离地再开始滑翔");return false;}
            if(effect.movement.upkeepCost>0&&!rules.resources.containsKey(effect.movement.upkeepResource)){result(player,false,"请先定义持续消耗的能量条");return false;}
        }
        if(s.mountPolicy==MountPolicy.ON_FOOT&&player.isPassenger()||s.mountPolicy==MountPolicy.MOUNTED&&!player.isPassenger()){result(player,false,s.mountPolicy==MountPolicy.MOUNTED?"这招需要骑乘坐骑":"这招需要先下坐骑");return false;}
        if(traveling(player)&&s.effects.stream().anyMatch(fx->fx.type==EffectType.DASH&&!fx.movement.chain)){result(player,false,"正在位移，抵达后再施展下一段轻功");return false;}
        if(s.effects.stream().anyMatch(fx->fx.type==EffectType.DASH)&&player.isPassenger()&&player.getRootVehicle().getControllingPassenger()!=player){result(player,false,"需要由你驾驭坐骑才能位移");return false;}
        String growthFailure=SkillLearning.castFailure(character(player),s);if(!growthFailure.isEmpty()){result(player,false,growthFailure);return false;}
        s=SkillRecipes.effective(character(player),s);
        if(player.isPassenger())s=rules.lightfoot.mountedCast(s);
        if(f.controlled()||f.has(EffectType.SILENCE)||f.has(EffectType.DISARM)) { result(player,false,"受控制期间无法施法");return false; }
        if(actions.stream().anyMatch(a->a.caster==player&&a.blocksCast(tick))) { result(player,false,"正在运功，先完成或取消当前招式");return false; }
        if(!f.clock.gcdReady(s.cooldownGroup(),tick)) { result(player,false,"公共调息尚未结束");return false; }
        if(f.clock.charges(s,tick)==0) { result(player,false,"招式正在调息");return false; }
        if(!s.requiresBuff.isEmpty()&&requirementContext(player,0).buffStacks(s.requiresBuff)==0) { result(player,false,"需要状态："+s.requiresBuff);return false; }
        if(!s.forbidsBuff.isEmpty()&&requirementContext(player,0).buffStacks(s.forbidsBuff)>0) { result(player,false,"当前状态禁止施展这招");return false; }
        for(var cost:s.costs.entrySet()) if(f.resources.getOrDefault(cost.getKey(),0.0)<cost.getValue()) { result(player,false,"资源不足："+cost.getKey());return false; }
        LivingEntity target=null;Vec3 point=player.position();boolean automaticTarget=false;
        if(s.targetMode==TargetMode.ENEMY||s.targetMode==TargetMode.ALLY) {
            Entity selected=player.level().getEntity(request.target());
            if(request.target()==-1&&s.targetMode==TargetMode.ENEMY&&s.shape==Shape.SINGLE){
                var targetSkill=s;
                selected=player.serverLevel().getEntitiesOfClass(LivingEntity.class,player.getBoundingBox().inflate(s.range),living->validTarget(player,living,targetSkill,true))
                        .stream().min(Comparator.comparingDouble((LivingEntity living)->player.distanceToSqr(living)).thenComparingInt(Entity::getId)).orElse(null);
                automaticTarget=selected!=null;
            }
            if(!(selected instanceof LivingEntity living)||!validTarget(player,living,s,s.targetMode==TargetMode.ENEMY)) { result(player,false,"目标无效、超出距离或被遮挡");return false; }
            target=living;point=living.position();
        } else if(s.targetMode==TargetMode.GROUND) {
            if(request.groundIntent()==RpgNetwork.GroundIntent.TARGET_FEET||request.groundIntent()==RpgNetwork.GroundIntent.SKILL_DEFAULT&&s.groundCast==GroundCast.TARGET_FEET){
                var selected=player.level().getEntity(request.target());
                if(!(selected instanceof LivingEntity locked)||!validTarget(player,locked,s,false)){result(player,false,"快捷施法需要可见且在范围内的目标");return false;}
                var feet=locked.position();
                var floor=player.level().clip(new ClipContext(feet.add(0,.5,0),feet.add(0,-32,0),ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,player));
                if(floor.getType()!=HitResult.Type.BLOCK){result(player,false,"目标脚下没有可用落点");return false;}
                point=floor.getLocation();
            }else point=new Vec3(request.x(),request.y(),request.z());
            if(!finite(point)||player.distanceToSqr(point)>s.range*s.range||!player.serverLevel().hasChunkAt(BlockPos.containing(point))) { result(player,false,"落点超出施法范围");return false; }
            var hit=player.level().clip(new ClipContext(player.getEyePosition(),point.add(0,-0.05,0),ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,player));
            if(hit.getType()!=HitResult.Type.BLOCK||hit.getLocation().distanceToSqr(point)>1) { result(player,false,"无法看见这个落点");return false; }
            point=hit.getLocation();
        }
        if(s.requireFacing&&target!=null&&!automaticTarget&&!inCone(player.getYRot(),target.position().subtract(player.position()),120)) { result(player,false,"请先面向目标");return false; }
        if(actions.stream().filter(a->a.caster==player).count()>=16) { result(player,false,"同时生效的招式过多");return false; }
        var requirements=requirementContext(player,target==null?player.position().distanceTo(point):player.distanceTo(target));
        String failure=s.castRequirements.failure(requirements);if(!failure.isEmpty()){result(player,false,failure);return false;}
        for(var effect:s.effects)if(effect.type==EffectType.MOUNT&&effect.at==0&&effect.trigger==Trigger.TIMELINE&&mountPreflightApplies(player,effect)){String reason=mounts.failure(player,effect.mount);if(!reason.isEmpty()){result(player,false,reason);return false;}}
        // Trusted, instant, cost-free utility casts share all cast/ground checks above.
        // They never enter the combat timeline, mutate a loadout, or emit combat visuals.
        if(utility!=null){utility.accept(point);return true;}
        Map<String,Integer> consumed=s.castRequirements.consumedBuffs(requirements);
        // Commit only after every check; a rejected cast spends neither charges nor resources.
        s.costs.forEach((key,value)->f.resources.compute(key,(k,v)->(v==null?0:v)-value));
        if(s.consumeRequiredBuff&&!s.requiresBuff.isEmpty()) f.buffs.remove(s.requiresBuff);
        consumeBuffs(f,consumed);
        if(s.growth.maxRank>1)character(player).mastery.merge(s.id,s.growth.masteryPerCast,(a,b)->Math.min(1000000,a+b));
        f.clock.commit(s,tick,rules.gcd(f.stats));
        character(player).clock=f.clock.snapshot();progress.setDirty();
        if(automaticTarget){
            var delta=target.getBoundingBox().getCenter().subtract(player.getEyePosition());
            float yaw=GlideMotion.yaw(delta,player.getYRot()),pitch=(float)-Math.toDegrees(Math.atan2(delta.y,delta.horizontalDistance()));
            TravelFacing.apply(player,yaw);player.setXRot(pitch);
            RpgNetwork.send(player,"auto_target",Map.of("target",target.getId(),"yaw",yaw,"pitch",pitch));
        }
        var action=new Action(player,target,point,SkillCodec.copy(s),tick);
        if(action.lockedTarget==null&&player.level().getEntity(request.target()) instanceof LivingEntity locked)action.lockedTarget=locked;
        actions.add(action);
        if(!s.motion.asset.isEmpty()&&!traveling(player))broadcast(player.serverLevel(),player.position(),"motion",Map.of("caster",player.getId(),"skill",s.id,"motion",s.motion,"duration",s.castTicks+s.durationTicks));
        if(s.castMode==CastMode.CAST&&s.castTicks>0)visual(action,VisualShape.RING,s.castTicks,"telegraph");advance(action,tick);sendState(player);return true;
    }
    private static boolean finite(Vec3 p) { return Double.isFinite(p.x)&&Double.isFinite(p.y)&&Double.isFinite(p.z); }
    private boolean validTarget(LivingEntity caster,LivingEntity target,SkillDefinition s,boolean hostile) {
        return target.isAlive()&&!target.isRemoved()&&target.level()==caster.level()&&!target.isSpectator()
                &&!hidden(caster,target)&&caster.distanceToSqr(target)<=s.range*s.range&&caster.hasLineOfSight(target)
                &&(!hostile||canHarm(caster,target));
    }
    private boolean canHarm(LivingEntity caster,LivingEntity target) {
        if(caster==target||RpgMounts.protectedMount(target)) return false;
        if(target instanceof TamableAnimal pet && caster.getUUID().equals(pet.getOwnerUUID())) return false;
        if(!rules.friendlyFire&&caster.isAlliedTo(target)) return false;
        return !(target instanceof ServerPlayer player)||!player.isCreative()&&(caster instanceof ServerPlayer p?server.isPvpAllowed()&&p.canHarmPlayer(player):true);
    }
    private static boolean hidden(LivingEntity caster,LivingEntity target){return caster instanceof net.minecraft.world.entity.player.Player p&&target.isInvisibleTo(p);}
    private static boolean helpful(EffectType type) {
        return switch(type) { case HEAL,HOT,SPEED,SHIELD,INVULNERABLE,CONTROL_IMMUNITY,RESISTANCE,RESOURCE,RESET_COOLDOWN,BUFF,REMOVE_BUFF -> true;default -> false; };
    }
    public void cancel(LivingEntity player,String reason) {
        boolean itemUse=player instanceof ServerPlayer p&&consumables.cancel(p);
        if(player instanceof ServerPlayer)endLightfoot(fighter(player));
        boolean found=actions.stream().anyMatch(a->a.caster==player&&(a.blocksCast(now())||a.travel!=null));
        if(!found&&!itemUse)return;
        for(var a:actions)if(a.caster==player&&(a.blocksCast(now())||a.travel!=null)){stopTravel(a,false);a.finished=true;}
        if(!ticking)actions.removeIf(a->a.finished);
        stopMotion(player);if(player instanceof ServerPlayer p)RpgNetwork.send(p,"cancel",Map.of("reason",reason));result(player,false,reason);
    }
    private void advance(Action a,long tick) {
        var f=fighter(a.caster);
        if(!a.caster.isAlive()||a.caster.isRemoved()||a.caster.isSpectator()||a.caster.level()!=a.level) { stopTravel(a,false);a.finished=true;return; }
        if(a.travel!=null&&f.controlled()){stopTravel(a,false);a.finished=true;stopMotion(a.caster);return;}
        boolean startupGrace=a.skill.castMode==CastMode.CAST&&tick-a.start<a.skill.stationaryGraceTicks;
        if(startupGrace)a.stationaryAnchor=a.caster.position();
        if(a.blocksCast(tick)&&(f.controlled()||f.has(EffectType.SILENCE)||f.has(EffectType.DISARM)
                ||(!startupGrace&&!a.skill.allowMovement&&a.travel==null&&!isTraveling(a.caster)&&a.caster.position().distanceToSqr(a.stationaryAnchor)>0.015))) {
            stopTravel(a,false);a.finished=true;stopMotion(a.caster);result(a.caster,false,"运功被打断");if(a.caster instanceof ServerPlayer p)RpgNetwork.send(p,"cancel",Map.of("reason","运功被打断"));return;
        }
        int age=(int)(tick-a.start)-(a.skill.castMode==CastMode.CAST?a.skill.castTicks:0);
        if(age<0)return;
        advanceTravel(a,tick);
        if(!a.activated) {
            if(a.target!=null&&!validTarget(a.caster,a.target,a.skill,a.skill.targetMode==TargetMode.ENEMY)) { a.finished=true;stopMotion(a.caster);result(a.caster,false,"目标已失效，招式中断");return; }
            a.activated=true;if(a.skill.effects.stream().noneMatch(fx->fx.type==EffectType.PROJECTILE)&&!(a.skill.visual.shape==VisualShape.TRAIL&&a.skill.effects.stream().anyMatch(fx->fx.type==EffectType.DASH)))visual(a,a.skill.visual.shape,Math.max(8,a.skill.durationTicks),"start");
        }
        int end=Math.min(age,a.skill.durationTicks-1);
        for(int frame=a.lastAge+1;frame<=end;frame++) {
            for(var fx:a.skill.effects) {
                int interval=a.skill.hasteAffectsPulses?rules.pulseInterval(fx.interval,f.stats.haste):fx.interval;
                if(fx.trigger==Trigger.TIMELINE && (frame==fx.at || (fx.repeatFor>0&&frame>fx.at&&frame<fx.at+fx.repeatFor&&(frame-fx.at)%interval==0))) execute(a,fx);
            }
        }
        a.lastAge=end;
        advanceProjectiles(a,tick);
        for(var pending:new ArrayList<>(a.pending))if(pending.due<=tick){a.pending.remove(pending);execute(a,pending.effect,pending.target,pending.point);}
        if(age>=a.skill.durationTicks&&!a.ended){a.ended=true;for(var fx:a.skill.effects)if(fx.trigger==Trigger.ON_END)schedule(a,fx,a.target,a.center(),tick+fx.at);}
        if(a.ended&&a.pending.isEmpty()&&a.projectiles.isEmpty()&&a.travel==null)a.finished=true;
    }
    private List<LivingEntity> targets(Action a,Effect fx) {
        if(fx.recipient==Recipient.CASTER)return List.of(a.caster);
        if(a.skill.shape==Shape.BONE)return boneTargets(a,fx);
        if(a.skill.shape==Shape.SINGLE) {
            LivingEntity t=a.target==null?a.caster:a.target;
            if(!t.isAlive()||t.level()!=a.level)return List.of();
            if(t!=a.caster&&!validTarget(a.caster,t,a.skill,!helpful(fx.type)))return List.of();
            return List.of(t);
        }
        Vec3 center=a.center();double radius=a.skill.shape==Shape.LINE?a.skill.range: a.skill.radius;
        return a.level.getEntitiesOfClass(LivingEntity.class,new AABB(center,center).inflate(radius+1),t->{
            if(!t.isAlive()||t.isSpectator()||hidden(a.caster,t))return false;
            if(helpful(fx.type)) {
                if(t!=a.caster&&!a.caster.isAlliedTo(t)&&!(a.caster instanceof ServerPlayer&&t instanceof ServerPlayer))return false;
            } else if(!canHarm(a.caster,t))return false;
            Vec3 delta=t.position().subtract(center);
            if(a.skill.shape==Shape.LINE) {
                Vec3 direction=Vec3.directionFromRotation(0,a.yaw);double along=delta.dot(direction);
                if(along<0||along>a.skill.range||delta.subtract(direction.scale(along)).lengthSqr()>a.skill.radius*a.skill.radius)return false;
            } else if(delta.lengthSqr()>radius*radius)return false;
            if(a.skill.shape==Shape.CONE&&!TargetingGeometry.inCone(a.yaw,a.skill.angleOffset,delta,a.skill.angle))return false;
            var obstruction=a.level.clip(new ClipContext(center.add(0,.5,0),t.getBoundingBox().getCenter(),ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,a.caster));
            return obstruction.getType()==HitResult.Type.MISS;
        }).stream().sorted(Comparator.comparingDouble((LivingEntity t)->t.distanceToSqr(center)).thenComparingInt(Entity::getId)).limit(a.skill.maxTargets).toList();
    }
    private List<LivingEntity> boneTargets(Action a,Effect fx){
        try {
            var motion=fx.boneMotion==null?a.skill.motion:fx.boneMotion;var h=fx.hitbox==null?a.skill.hitbox:fx.hitbox;
            if(fx.boneMotion==null)motion=a.motionClips.getOrDefault(motion.asset+"|"+motion.animation,motion);
            var model=assets.get(motion.asset).model();var clip=model.animations.get(motion.animation);if(clip==null)return List.of();
            float length=(float)((motion.trimEnd>0?motion.trimEnd:clip.length())-motion.trimStart);float elapsed=(now()-a.motionTimes.getOrDefault(motion.asset+"|"+motion.animation,a.start))/20f*(float)motion.speed;float seconds=(float)motion.trimStart+(clip.loop()?elapsed/Math.max(.001f,length)%1*length:Math.min(elapsed,length));
            var transform=new org.joml.Matrix4f().rotateY((float)Math.toRadians(-a.yaw)).mul(com.ultimate_kevin.mirror_moon_engine.rpg.asset.BoneTransforms.matrix(model,h.bone,motion.animation,seconds));
            var p=model.bones.get(h.bone).pivot();var box=com.ultimate_kevin.mirror_moon_engine.rpg.asset.BoneTransforms.box(transform,p.x()/16+(float)h.x,p.y()/16+(float)h.y,p.z()/16+(float)h.z,(float)h.width,(float)h.height,(float)h.depth);
            var corners=box.corners();double minX=corners.stream().mapToDouble(v->v.x).min().orElse(0),minY=corners.stream().mapToDouble(v->v.y).min().orElse(0),minZ=corners.stream().mapToDouble(v->v.z).min().orElse(0),maxX=corners.stream().mapToDouble(v->v.x).max().orElse(0),maxY=corners.stream().mapToDouble(v->v.y).max().orElse(0),maxZ=corners.stream().mapToDouble(v->v.z).max().orElse(0);
            double cx=a.caster.getX(),cy=a.caster.getY(),cz=a.caster.getZ();return a.level.getEntitiesOfClass(LivingEntity.class,new AABB(minX+cx,minY+cy,minZ+cz,maxX+cx,maxY+cy,maxZ+cz),t->{
                if(!t.isAlive()||t.isSpectator()||hidden(a.caster,t)||(!helpful(fx.type)&&!canHarm(a.caster,t)))return false;
                if(helpful(fx.type)&&t!=a.caster&&!a.caster.isAlliedTo(t))return false;
                var b=t.getBoundingBox();return box.intersects((float)(b.minX-cx),(float)(b.minY-cy),(float)(b.minZ-cz),(float)(b.maxX-cx),(float)(b.maxY-cy),(float)(b.maxZ-cz))&&a.caster.hasLineOfSight(t);
            }).stream().sorted(Comparator.comparingDouble((LivingEntity t)->t.distanceToSqr(a.caster)).thenComparingInt(Entity::getId)).limit(a.skill.maxTargets).toList();
        }catch(Exception ex){return List.of();}
    }
    private static boolean inCone(float yaw,Vec3 delta,double angle) {
        if(delta.horizontalDistanceSqr()<1e-8)return true;
        var d=Vec3.directionFromRotation(0,yaw);
        return (delta.x*d.x+delta.z*d.z)/Math.sqrt(delta.horizontalDistanceSqr())>=Math.cos(Math.toRadians(angle/2));
    }
    private void execute(Action a,Effect fx) { execute(a,fx,null,null); }
    private void execute(Action a,Effect fx,LivingEntity hitTarget,Vec3 hitPoint) {
        Vec3 point=fx.recipient==Recipient.CASTER?a.caster.position():hitPoint==null?a.center():hitPoint;
        Visual style=fx.style==null?a.skill.visual:fx.style;
        if(fx.type==EffectType.PROJECTILE){if(fx.condition.subject!=ConditionSubject.CASTER||condition(a,fx,a.caster,hitTarget)){if(!fx.animateRecipient)playMotion(a,fx,List.of(a.caster));launch(a,fx,style,point);}return;}
        if(fx.type==EffectType.PARTICLE||fx.type==EffectType.SOUND) {
            if(fx.selection.policy!=TargetPolicy.INHERIT&&fx.recipient!=Recipient.CASTER){var recipients=select(a,fx,hitTarget,point).stream().filter(t->condition(a,fx,t,hitTarget)).toList();if(!recipients.isEmpty())playMotion(a,fx,recipients);for(var recipient:recipients)visual(a,fx.visual,Math.max(6,fx.duration),fx.type==EffectType.SOUND?"sound":"effect",style,recipient.position(),recipient,0,null);}
            else if(condition(a,fx,fx.recipient==Recipient.CASTER?a.caster:hitTarget==null?a.target==null?a.caster:a.target:hitTarget,hitTarget)){playMotion(a,fx,List.of(a.caster));visual(a,fx.visual,Math.max(6,fx.duration),fx.type==EffectType.SOUND?"sound":"effect",style,point,hitTarget,0,null);}return;
        }
        if(fx.type==EffectType.DASH) { if(condition(a,fx,a.caster,hitTarget))dash(a,fx,hitTarget);return; }
        if(fx.type==EffectType.MOUNT){if(a.caster instanceof ServerPlayer player&&condition(a,fx,player,hitTarget)){String reason=mounts.apply(player,fx.mount,now());if(!reason.isEmpty())result(player,false,reason);else{playMotion(a,fx,List.of(player));visual(a,fx.visual,Math.max(8,style.lifeTicks),"effect",style,player.position(),player,0,null);sendState(player);}}return;}
        List<LivingEntity> recipients;
        if(fx.recipient==Recipient.CASTER)recipients=List.of(a.caster);
        else if(fx.selection.policy!=TargetPolicy.INHERIT)recipients=select(a,fx,hitTarget,point);
        else if(hitTarget!=null&&fx.area==0)recipients=hitTarget.isAlive()&&hitTarget.level()==a.level?List.of(hitTarget):List.of();
        else if(fx.area>0)recipients=a.level.getEntitiesOfClass(LivingEntity.class,new AABB(point,point).inflate(fx.area),t->validTarget(a.caster,t,a.skill,!helpful(fx.type))&&t.distanceToSqr(point)<=fx.area*fx.area).stream().sorted(Comparator.comparingDouble(t->t.distanceToSqr(point))).limit(a.skill.maxTargets).toList();
        else recipients=targets(a,fx);
        recipients=recipients.stream().filter(t->condition(a,fx,t,hitTarget)).toList();
        if(!recipients.isEmpty())playMotion(a,fx,recipients);
        if(fx.type==EffectType.ANIMATION)return;
        for(var target:recipients) {
            Combatant t=fighter(target),source=fighter(a.caster);
            switch(fx.type) {
                case DAMAGE -> damage(a.caster,target,fx,source.stats,critical->onHit(a,fx,target,critical));
                case COMMAND -> {if(a.commands++<32){String command=fx.command.replace("{caster}",a.caster.getUUID().toString()).replace("{target}",target.getUUID().toString()).replace("{x}",Double.toString(target.getX())).replace("{y}",Double.toString(target.getY())).replace("{z}",Double.toString(target.getZ()));server.getCommands().performPrefixedCommand(a.caster.createCommandSourceStack().withPermission(2).withPosition(target.position()).withSuppressedOutput(),command);}}
                case HEAL -> heal(a.caster,target,fx,source.stats);
                case RESOURCE -> {
                    var resource=rules.resources.get(fx.key);
                    if(resource!=null)t.resources.compute(fx.key,(k,v)->CombatStats.clamp((v==null?0:v)+fx.amount,0,resource.maximum()));
                }
                case RESET_COOLDOWN -> t.clock.reset(fx.key);
                case REMOVE_BUFF -> t.buffs.remove(fx.key);
                case KNOCKBACK -> {
                    if(!t.has(EffectType.CONTROL_IMMUNITY)) {
                        Vec3 direction=target.position().subtract(a.caster.position()).normalize();
                        target.push(direction.x*Math.min(3,fx.amount),.15,direction.z*Math.min(3,fx.amount));target.hurtMarked=true;
                    }
                }
                case INTERRUPT -> {
                    if(actions.stream().anyMatch(v->v.caster==target&&v.skill.interruptible&&v.blocksCast(now()))) cancel(target,"被打断");
                    if(target.isUsingItem())target.stopUsingItem();
                }
                default -> addBuff(t,a.caster,fx,a.skill,source.stats,a.skill.hasteAffectsPulses);
            }
        }
        if((fx.type==EffectType.DAMAGE||fx.type==EffectType.HEAL)&&!recipients.isEmpty())for(var target:recipients)visual(a,fx.visual,Math.max(8,style.lifeTicks),"hit",style,target.position(),target,0,null);
    }
    private boolean mountPreflightApplies(ServerPlayer player,Effect effect){
        var c=effect.condition;if(c.chance!=1||!c.branch.isEmpty()||c.subject==ConditionSubject.HIT_TARGET)return false;
        var f=fighter(player);var buffs=f.buffs.values().stream().filter(b->b.expires>now()).map(b->b.key).collect(java.util.stream.Collectors.toSet());
        systemBuffKeys(f,buffs);
        return ConditionRules.matches(c,player.getHealth()/Math.max(.001,player.getMaxHealth()),0,f.resources,buffs,player.getTags(),0)&&c.requirements.matches(requirementContext(player,0));
    }
    private boolean condition(Action a,Effect fx,LivingEntity recipient,LivingEntity hitTarget){
        var subject=switch(fx.condition.subject){case CASTER->a.caster;case RECIPIENT->recipient;case HIT_TARGET->hitTarget;};if(subject==null||!subject.isAlive())return false;
        var f=fighter(subject);var buffs=f.buffs.values().stream().filter(b->b.expires>now()).map(b->b.key).collect(java.util.stream.Collectors.toSet());
        systemBuffKeys(f,buffs);
        String branch=fx.condition.branch+":"+subject.getUUID();int event=a.skill.effects.indexOf(fx);
        if(!fx.condition.branch.isEmpty()&&a.branches.containsKey(branch)&&a.branches.get(branch)!=event)return false;
        boolean matches=com.ultimate_kevin.mirror_moon_engine.rpg.model.ConditionRules.matches(fx.condition,subject.getHealth()/Math.max(.001,subject.getMaxHealth()),a.caster.distanceTo(subject),f.resources,buffs,subject.getTags(),subject.getRandom().nextDouble());
        if(matches)matches=fx.condition.requirements.matches(requirementContext(subject,a.caster.distanceTo(subject)));
        if(matches){if(!fx.condition.branch.isEmpty())a.branches.putIfAbsent(branch,event);consumeBuffs(f,fx.condition.requirements.consumedBuffs(requirementContext(subject,a.caster.distanceTo(subject))));}return matches;
    }
    private List<LivingEntity> select(Action a,Effect fx,LivingEntity hit,Vec3 point){
        var t=fx.selection;boolean hostile=t.policy==TargetPolicy.NEAREST_ENEMY||t.policy!=TargetPolicy.NEAREST_ALLY&&t.policy!=TargetPolicy.LOWEST_HEALTH_ALLY&&!helpful(fx.type);
        if(t.policy==TargetPolicy.LOCKED){var locked=a.lockedTarget;return !t.excludePrimary&&locked!=null&&locked.isAlive()&&!locked.isSpectator()&&locked.level()==a.level&&!hidden(a.caster,locked)&&a.caster.distanceToSqr(locked)<=t.range*t.range&&a.caster.hasLineOfSight(locked)&&(!hostile||canHarm(a.caster,locked))?List.of(locked):List.of();}
        if(t.shape==Shape.BONE)return boneTargets(a,fx);
        Vec3 center=t.policy==TargetPolicy.CENTER_CASTER||t.policy==TargetPolicy.NEAREST_ENEMY||t.policy==TargetPolicy.NEAREST_ALLY||t.policy==TargetPolicy.LOWEST_HEALTH_ALLY?a.caster.position():point;
        double radius=fx.area>0?fx.area:t.radius,bounds=t.shape==Shape.LINE?t.range:radius;
        Vec3 sightOrigin=center.add(0,.5,0);
        if(t.policy==TargetPolicy.CENTER_CASTER||t.policy==TargetPolicy.NEAREST_ENEMY||t.policy==TargetPolicy.NEAREST_ALLY||t.policy==TargetPolicy.LOWEST_HEALTH_ALLY)sightOrigin=a.caster.getEyePosition();
        else if(hit!=null)sightOrigin=hit.getEyePosition();else if(a.target!=null)sightOrigin=a.target.getEyePosition();
        final Vec3 rayOrigin=sightOrigin;
        var list=a.level.getEntitiesOfClass(LivingEntity.class,new AABB(center,center).inflate(bounds+1),entity->{
            if(!entity.isAlive()||entity.isSpectator()||hidden(a.caster,entity)||a.caster.distanceToSqr(entity)>t.range*t.range)return false;
            if(t.excludePrimary&&(entity==hit||entity==a.lockedTarget))return false;
            if(hostile){if(!canHarm(a.caster,entity))return false;}
            else if(entity!=a.caster&&!a.caster.isAlliedTo(entity)&&!(a.caster instanceof ServerPlayer&&entity instanceof ServerPlayer))return false;
            if((t.policy==TargetPolicy.NEAREST_ALLY||t.policy==TargetPolicy.LOWEST_HEALTH_ALLY)&&entity==a.caster)return false;
            Vec3 delta=entity.position().subtract(center);
            if(t.shape==Shape.LINE){var direction=Vec3.directionFromRotation(0,a.yaw);double along=delta.dot(direction);if(along<0||along>t.range||delta.subtract(direction.scale(along)).lengthSqr()>radius*radius)return false;}
            else if(delta.lengthSqr()>radius*radius)return false;
            if(t.shape==Shape.CONE&&!TargetingGeometry.inCone(a.yaw,t.angleOffset,delta,t.angle))return false;
            return a.level.clip(new ClipContext(rayOrigin,entity.getEyePosition(),ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,a.caster)).getType()==HitResult.Type.MISS;
        });
        Comparator<LivingEntity> order=t.policy==TargetPolicy.LOWEST_HEALTH_ALLY?Comparator.comparingDouble(e->e.getHealth()/Math.max(.001,e.getMaxHealth())):Comparator.comparingDouble(e->e.distanceToSqr(center));
        int max=t.shape==Shape.SINGLE||t.policy==TargetPolicy.NEAREST_ENEMY||t.policy==TargetPolicy.NEAREST_ALLY||t.policy==TargetPolicy.LOWEST_HEALTH_ALLY?1:t.maxTargets;
        return list.stream().sorted(order.thenComparingInt(Entity::getId)).limit(max).toList();
    }
    private void playMotion(Action a,Effect fx,List<LivingEntity> recipients){
        if(fx.motion==null||fx.motion.asset.isEmpty())return;
        try{var clip=assets.get(fx.motion.asset).model().animations.get(fx.motion.animation);if(clip==null)return;int duration=(int)Math.ceil(((fx.motion.trimEnd>0?fx.motion.trimEnd:clip.length())-fx.motion.trimStart)/fx.motion.speed*20);
            a.motionTimes.put(fx.motion.asset+"|"+fx.motion.animation,now());
            a.motionClips.put(fx.motion.asset+"|"+fx.motion.animation,fx.motion);
            for(var entity:fx.animateRecipient?recipients:List.of(a.caster))if(!isTraveling(entity))broadcast(a.level,entity.position(),"motion",Map.of("caster",entity.getId(),"skill",a.skill.id,"motion",fx.motion,"duration",Math.max(1,duration)));
        }catch(Exception ignored){}
    }
    private void playTravelMotion(Action a,Effect fx,Movement movement){
        var source=MovementMotion.source(a.skill,fx);if(source==null||source.asset.isEmpty())return;
        try{var clip=assets.get(source.asset).model().animations.get(source.animation);if(clip==null)return;
            var motion=MovementMotion.fit(source,movement,clip.length());
            int duration=(int)Math.ceil(((motion.trimEnd>0?Math.min(clip.length(),motion.trimEnd):clip.length())-motion.trimStart)/motion.speed*20);
            if(movement.matchAnimation&&movement.mode!=TravelMode.TELEPORT)duration=movement.ticks;
            String key=motion.asset+"|"+motion.animation;a.motionTimes.put(key,now());a.motionClips.put(key,motion);
            broadcast(a.level,a.caster.position(),"motion",Map.of("caster",a.caster.getId(),"skill",a.skill.id,"motion",motion,"duration",Math.max(1,duration)));
        }catch(Exception ignored){}
    }
    private record Pending(Effect effect,LivingEntity target,Vec3 point,long due) {}
    private static final class Flight {
        final Effect effect;final Visual style;final Vec3 origin,aim;final float yaw;final long start,token;
        final Set<Integer> hit=new HashSet<>();Vec3 previous;
        Flight(Effect fx,Visual style,Vec3 origin,Vec3 aim,float yaw,long start,long token){this.effect=fx;this.style=style;this.origin=origin;this.aim=aim;this.yaw=yaw;this.start=start;this.token=token;previous=origin;}
    }
    private void schedule(Action a,Effect fx,LivingEntity target,Vec3 point,long due){
        int index=a.skill.effects.indexOf(fx);if(fx.once&&!a.onceEvents.add(index))return;
        int interval=a.skill.hasteAffectsPulses?rules.pulseInterval(fx.interval,fighter(a.caster).stats.haste):fx.interval;
        for(int offset=0;offset==0||offset<fx.repeatFor;offset+=interval){if(a.pending.size()>=256)break;a.pending.add(new Pending(fx,target,point,due+offset));}
    }
    private void onHit(Action a,Effect source,LivingEntity target,boolean critical){
        int index=a.skill.effects.indexOf(source);
        for(int i=index+1;i<a.skill.effects.size();i++){var fx=a.skill.effects.get(i);if((fx.trigger==Trigger.ON_HIT||fx.trigger==Trigger.ON_CRIT&&critical)&&(fx.source==-1&&index>=fx.sourceMin||fx.source==index))schedule(a,fx,target,target.position(),now()+fx.at);}
    }
    private void launch(Action a,Effect fx,Visual original,Vec3 point){
        for(int i=0;i<original.count&&a.projectiles.size()<32;i++){
            Visual style=SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(original),Visual.class);style.count=1;
            if(style.trajectory==Trajectory.STATIC)style.trajectory=Trajectory.FORWARD;
            float yaw=a.yaw+(float)((i-(original.count-1)/2.0)*original.spread);
            Vec3 origin=a.caster.position().add(0,1,0).add(new Vec3(style.offsetX,style.offsetY,style.offsetZ).yRot((float)Math.toRadians(-yaw)));
            Vec3 aim=a.target==null?origin.add(Vec3.directionFromRotation(0,yaw).scale(style.length)):a.target.position().add(0,1,0);
            var flight=new Flight(fx,style,origin,aim,yaw,now(),++visualSequence);a.projectiles.add(flight);
            visual(a,fx.visual,style.lifeTicks,"projectile",style,origin,a.target,flight.token,aim);
        }
    }
    private void advanceProjectiles(Action a,long tick){
        var ended=new ArrayList<Flight>();
        for(var flight:a.projectiles){
            double age=tick-flight.start;Vec3 next=EffectTrajectory.position(flight.style,flight.origin,flight.aim,flight.yaw,age);
            boolean terminal=age>=flight.style.lifeTicks;
            var wall=a.level.clip(new ClipContext(flight.previous,next,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,a.caster));
            if(wall.getType()!=HitResult.Type.MISS){next=wall.getLocation();terminal=true;}
            final Vec3 end=next,from=flight.previous;
            double scale=Math.max(com.ultimate_kevin.mirror_moon_engine.rpg.model.EffectTrajectory.scale(flight.style,age,flight.style.lifeTicks),com.ultimate_kevin.mirror_moon_engine.rpg.model.EffectTrajectory.scale(flight.style,Math.max(0,age-1),flight.style.lifeTicks));
            double width=flight.style.width*scale*.5,height=Math.max(.05,flight.style.thickness*scale*.5);
            var candidates=a.level.getEntitiesOfClass(LivingEntity.class,new AABB(from,end).inflate(width+.5,height+.5,width+.5),t->!flight.hit.contains(t.getId())&&canHarm(a.caster,t)&&t.isAlive()&&!hidden(a.caster,t)&&com.ultimate_kevin.mirror_moon_engine.rpg.model.EffectCollision.intersects(t.getBoundingBox(),from,end,width,height))
                .stream().sorted(Comparator.comparingDouble(t->t.distanceToSqr(from))).limit(Math.max(0,a.skill.maxTargets-flight.hit.size())).toList();
            for(var target:candidates){
                var box=target.getBoundingBox();Vec3 contact=new Vec3(net.minecraft.util.Mth.clamp(end.x,box.minX,box.maxX),net.minecraft.util.Mth.clamp(end.y,box.minY,box.maxY),net.minecraft.util.Mth.clamp(end.z,box.minZ,box.maxZ));
                var obstruction=a.level.clip(new ClipContext(from,contact,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,a.caster));if(obstruction.getType()!=HitResult.Type.MISS)continue;
                flight.hit.add(target.getId());
                if(flight.effect.condition.subject==ConditionSubject.CASTER||condition(a,flight.effect,target,target)){
                    boolean applied=damage(a.caster,target,flight.effect,fighter(a.caster).stats,critical->onHit(a,flight.effect,target,critical));
                    if(applied&&flight.effect.animateRecipient)playMotion(a,flight.effect,List.of(target));
                }
                visual(a,VisualShape.BURST,12,"hit",flight.style,target.position(),target,0,null);
                if(!flight.style.piercing||flight.hit.size()>=a.skill.maxTargets){terminal=true;break;}
            }
            flight.previous=next;
            if(terminal){ended.add(flight);broadcast(a.level,next,"visual_stop",Map.of("token",flight.token));}
        }
        a.projectiles.removeAll(ended);
    }
    private void dash(Action a,Effect fx,LivingEntity hit) {
        var prior=actions.stream().filter(other->other.caster==a.caster&&!other.finished&&other.travel!=null).findFirst().orElse(null);
        if(prior!=null){if(!fx.movement.chain)return;stopTravel(prior,false);}
        Entity carrier=a.caster.isPassenger()?a.caster.getRootVehicle():a.caster;
        if(carrier!=a.caster&&carrier.getControllingPassenger()!=a.caster)return;
        Vec3 origin=carrier.position();LivingEntity target=hit==null?a.target:hit;
        if(fx.selection.policy!=TargetPolicy.INHERIT)target=select(a,fx,hit,origin).stream().findFirst().orElse(null);
        Vec3 aim=target!=null?target.position():a.skill.targetMode==TargetMode.GROUND?a.point:null;
        Vec3 end=MovementTrajectory.endpoint(fx.movement,origin,aim,a.yaw,a.caster.getXRot(),fx.amount,target==null?0:Math.max(1.2,(carrier.getBbWidth()+target.getBbWidth())*.5+.2));
        var movement=MovementTrajectory.resolve(fx.movement,origin,end);
        playTravelMotion(a,fx,movement);
        if(fx.movement.mode==TravelMode.TELEPORT){
            Vec3 safe=MovementSweep.safePosition(carrier,end);
            moveCarrier(a,carrier,safe);
            if(carrier==a.caster&&a.caster instanceof ServerPlayer p)p.connection.teleport(safe.x,safe.y,safe.z,p.getYRot(),p.getXRot());
            else if(a.caster instanceof ServerPlayer p)p.connection.send(new net.minecraft.network.protocol.game.ClientboundMoveVehiclePacket(carrier));
            a.stationaryAnchor=a.caster.position();
            a.caster.fallDistance=0;
            if(safe.distanceToSqr(end)<1e-6)arrived(a,fx);
        }else{
            a.travel=new Travel(fx,movement,carrier,origin,end,now(),++visualSequence,carrier.isNoGravity());
            carrier.setNoGravity(true);carrier.setDeltaMovement(Vec3.ZERO);
            if(end.y>origin.y+.01||movement.arcHeight>0){carrier.setOnGround(false);a.caster.setOnGround(false);}
            if(carrier instanceof Mob mob)mob.getNavigation().stop();
            broadcast(a.level,origin,"movement_start",Map.of("caster",a.caster.getId(),"carrier",carrier.getId(),"origin",origin,"end",end,
                    "movement",movement,"token",a.travel.token,"noGravity",a.travel.noGravity,"groundFollow",a.travel.groundFollow));
        }
        Visual style=SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(fx.style==null?a.skill.visual:fx.style),Visual.class);
        style.anchor=Anchor.CASTER;
        long trail=a.travel==null?0:a.travel.token;
        visual(a,VisualShape.TRAIL,movement.mode==TravelMode.GLIDE?24:fx.movement.mode==TravelMode.TELEPORT?12:movement.ticks+8,"dash",style,origin,a.caster,trail,null);
    }
    private void advanceTravel(Action a,long tick) {
        var travel=a.travel;if(travel==null)return;
        if(travel.carrier.isRemoved()||!travel.carrier.isAlive()||a.caster.getRootVehicle()!=travel.carrier){stopTravel(a,false);return;}
        boolean glide=travel.movement.mode==TravelMode.GLIDE;
        if(glide&&a.caster instanceof ServerPlayer){var input=fighter(a.caster).lightfoot;
            if(travel.movement.requireForward&&(!input.forward||tick-input.lastKeep>30)){stopTravel(a,false);return;}
            travel.yaw=GlideMotion.steer(travel.yaw,input.yaw,travel.movement.turnRate);
        }
        if(glide&&tick-travel.lastUpkeep>=20){travel.lastUpkeep=tick;var f=fighter(a.caster);var key=travel.movement.upkeepResource;double cost=travel.movement.upkeepCost;
            if(cost>0){if(f.resources.getOrDefault(key,0d)<cost){stopTravel(a,false);endLightfoot(f);result(a.caster,false,"气力不足，滑翔结束");return;}f.resources.compute(key,(k,v)->v-cost);}
        }
        Vec3 base=glide?travel.carrier.position().add(GlideMotion.velocity(travel.yaw,travel.movement)):MovementTrajectory.position(travel.movement,travel.origin,travel.end,tick-travel.start);
        var path=glide?List.of(base):MovementTrajectory.samples(travel.movement,travel.origin,travel.end,tick-travel.start-1,tick-travel.start);
        var sweep=MovementSweep.path(travel.carrier,path,glide?0:travel.groundOffset,glide?0:travel.movement.stepHeight,travel.groundFollow);
        Vec3 safe=sweep.point();var delta=safe.subtract(travel.carrier.position());
        if(!glide)travel.groundOffset=safe.y-base.y;
        moveCarrier(a,travel.carrier,safe);
        if(travel.groundFollow)travel.carrier.setOnGround(sweep.grounded());
        if(travel.movement.faceTravel){travel.yaw=glide?travel.yaw:GlideMotion.yaw(delta,travel.yaw);TravelFacing.apply(a.caster,travel.yaw);if(travel.carrier instanceof LivingEntity living&&living!=a.caster)TravelFacing.apply(living,travel.yaw);}
        for(var action:actions)if(action.caster==a.caster&&!action.finished)action.stationaryAnchor=a.caster.position();
        if(a.caster instanceof ServerPlayer p)p.connection.resetPosition();
        if(glide&&tick%2==0)broadcast(a.level,safe,"movement_update",Map.of("caster",a.caster.getId(),"token",travel.token,"point",safe,"yaw",travel.yaw));
        if(glide&&tick-travel.lastTrail>=18){travel.lastTrail=tick;var style=SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(travel.effect.style==null?a.skill.visual:travel.effect.style),Visual.class);style.anchor=Anchor.CASTER;style.sound="";
            visual(a,VisualShape.TRAIL,24,"dash",style,safe,a.caster,travel.token,null);
        }
        boolean landed=glide&&sweep.grounded()&&travel.movement.sinkSpeed>0;
        if(landed)travel.carrier.setOnGround(true);
        if(sweep.blocked()||landed||tick-travel.start>=travel.movement.ticks){stopTravel(a,landed||!sweep.blocked());if(sweep.blocked()&&!landed)result(a.caster,false,"位移被障碍阻挡，已停在障碍前");}
    }
    private void stopTravel(Action a,boolean completed) {
        var travel=a.travel;if(travel==null)return;a.travel=null;
        travel.carrier.setNoGravity(travel.noGravity);travel.carrier.setDeltaMovement(Vec3.ZERO);travel.carrier.fallDistance=0;a.caster.fallDistance=0;
        if(a.caster instanceof ServerPlayer p){if(travel.carrier==a.caster)p.connection.teleport(p.getX(),p.getY(),p.getZ(),p.getYRot(),p.getXRot());else p.connection.send(new net.minecraft.network.protocol.game.ClientboundMoveVehiclePacket(travel.carrier));}
        broadcast(a.level,travel.origin,"movement_stop",Map.of("caster",a.caster.getId(),"token",travel.token,"point",travel.carrier.position()));
        if(travel.movement.mode==TravelMode.GLIDE){broadcast(a.level,travel.carrier.position(),"visual_stop",Map.of("token",travel.token));stopMotion(a.caster);}
        else if(!completed)stopMotion(a.caster);
        if(completed)arrived(a,travel.effect);
    }
    private void moveCarrier(Action a,Entity carrier,Vec3 point){
        carrier.setPos(point.x,point.y,point.z);carrier.setDeltaMovement(Vec3.ZERO);carrier.fallDistance=0;
        for(var passenger:carrier.getPassengers()){carrier.positionRider(passenger);passenger.fallDistance=0;}
        a.caster.fallDistance=0;
        if(a.caster instanceof ServerPlayer p&&carrier!=a.caster&&p.connection instanceof com.ultimate_kevin.mirror_moon_engine.api.SkillVehicleSync sync)sync.mirrorMoon$vehiclePosition(carrier);
    }
    private void arrived(Action a,Effect source) {
        int index=a.skill.effects.indexOf(source);
        for(int i=index+1;i<a.skill.effects.size();i++){var fx=a.skill.effects.get(i);
            if(fx.trigger==Trigger.ON_ARRIVE&&(fx.source==index||fx.source<0&&index>=fx.sourceMin))schedule(a,fx,null,a.caster.position(),now()+fx.at);
        }
    }
    private void removeActions(LivingEntity caster) {
        for(var a:actions)if(a.caster.getUUID().equals(caster.getUUID())){stopTravel(a,false);a.finished=true;}
        if(!ticking)actions.removeIf(a->a.finished);
    }
    private void addBuff(Combatant target,LivingEntity source,Effect effect,SkillDefinition skill,CombatStats sourceStats,boolean hasteAffectsPulses) {
        boolean control=switch(effect.type){case STUN,SLOW,KNOCKDOWN,KNOCKBACK,SILENCE,DISARM->true;default->false;};
        if(control&&target.has(EffectType.CONTROL_IMMUNITY))return;
        String key=effect.key.isEmpty()?effect.type.name().toLowerCase(Locale.ROOT)+":"+source.getUUID():effect.key;
        if(!target.buffs.containsKey(key)&&target.buffs.size()>=64)return;
        var b=target.buffs.get(key);int stacks=b==null?1:Math.min(effect.maxStacks,b.stacks+1);
        long expiry=now()+CombatMath.controlDuration(effect.type,Math.max(1,effect.duration),target.stats.tenacity);
        int interval=hasteAffectsPulses?rules.pulseInterval(effect.interval,sourceStats.haste):effect.interval;
        if(b==null||b.expires<=now()) { b=new Combatant.Buff();b.key=key;b.nextPulse=now()+interval; }
        b.pulseInterval=interval;
        b.effect=SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(effect),Effect.class);b.name=skill.name;b.source=source.getUUID();b.sourcePlayer=source instanceof net.minecraft.world.entity.player.Player;b.stacks=stacks;
        b.skill=skill.id;b.icon=skill.icon;b.iconId=skill.ui.iconId;
        b.sourceStats=SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(sourceStats),CombatStats.class);
        b.value=effect.amount;b.anchor=target.entity.position();
        if(effect.type==EffectType.SHIELD)b.value=effect.amount+sourceStats.power(DamageKind.SPELL,rules)*effect.coefficient;
        if(effect.refreshDuration||b.expires==0)b.expires=expiry;
        target.buffs.put(key,b);
        if(target.controlled())cancel(target.entity,"受到控制，运功中断");
    }
    private DamageSource source(LivingEntity caster,DamageKind kind) {
        String id="skill_"+kind.name().toLowerCase(Locale.ROOT);
        var key=ResourceKey.create(Registries.DAMAGE_TYPE,new ResourceLocation("mirror_moon_engine",id));
        return new DamageSource(caster.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(key),caster);
    }
    private boolean damage(LivingEntity source,LivingEntity target,Effect fx,CombatStats stats) {
        return damage(source,target,fx,stats,null);
    }
    private boolean damage(LivingEntity source,LivingEntity target,Effect fx,CombatStats stats,java.util.function.Consumer<Boolean> hit) {
        if(!canHarm(source,target))return false;
        CombatStats defense=SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(fighter(target).stats),CombatStats.class);
        defense.defense+=target.getArmorValue()*rules.vanillaArmorToDefense;
        var amount=CombatMath.damage(fx,stats,defense,rules,target instanceof ServerPlayer,target.getType().is(BOSSES),target.getRandom().nextDouble());
        float before=target.getHealth();
        if(amount.amount()>0&&target.hurt(source(source,fx.damageKind),(float)amount.amount())) {
            broadcast((ServerLevel)source.level(),target.position(),"combat",Map.of("source",source.getId(),"target",target.getId(),"amount",Math.max(0,before-target.getHealth()),"heal",false,"critical",amount.critical()));
            if(hit!=null)hit.accept(amount.critical());
            return true;
        }
        return false;
    }
    private void heal(LivingEntity source,LivingEntity target,Effect fx,CombatStats stats) {
        var result=CombatMath.heal(fx,stats,rules,0,target.getRandom().nextDouble());
        float before=target.getHealth();target.heal((float)result.amount());
        broadcast((ServerLevel)source.level(),target.position(),"combat",Map.of("source",source.getId(),"target",target.getId(),"amount",target.getHealth()-before,"heal",true,"critical",result.critical()));
    }
    public float mitigate(LivingEntity entity,float amount) {
        var f=fighters.get(entity.getUUID());if(f==null)return amount;
        for(var b:f.buffs.values())if(b.effect.type==EffectType.INVULNERABLE&&b.expires>now()) {
            if(b.value>0&&--b.value<=0)b.expires=now();return 0;
        }
        amount*=(float)((1-CombatStats.clamp(f.sum(EffectType.RESISTANCE),0,.95))*(1+f.sum(EffectType.VULNERABILITY)));
        for(var b:f.buffs.values())if(b.effect.type==EffectType.SHIELD&&b.expires>now()) {
            double absorbed=Math.min(amount,b.value);b.value-=absorbed;amount-=absorbed;if(b.value<=0)b.expires=now();
        }
        return Math.max(0,amount);
    }
    public float reduceHealing(LivingEntity entity,float amount) {
        var f=fighters.get(entity.getUUID());return f==null?amount:(float)(amount*(1-CombatStats.clamp(f.sum(EffectType.HEALING_REDUCTION),0,.95)));
    }
    public boolean blocksAttack(LivingEntity entity) { var f=fighters.get(entity.getUUID());return f!=null&&(f.controlled()||f.has(EffectType.DISARM)); }
    public boolean inCombat(LivingEntity entity){return fighter(entity).combat.active(now());}
    public long combatRemaining(LivingEntity entity){return fighter(entity).combat.remaining(now());}
    /** Called after mitigation, armor and absorption. Attempts and fully blocked hits do not count. */
    public void damageTaken(LivingEntity victim,DamageSource source){
        if(victim instanceof ServerPlayer p&&consumables.cancel(p))result(p,false,"受伤打断物品使用");
        enterCombat(victim);
        if(source.getEntity() instanceof LivingEntity attacker&&attacker!=victim&&attacker.isAlive()&&attacker.level()==victim.level())enterCombat(attacker);
    }
    private void enterCombat(LivingEntity entity){
        var f=fighter(entity);f.combat.damage(now());
        if(entity instanceof ServerPlayer p){
            character(p).combatUntil=f.combat.snapshot();progress.setDirty();endLightfoot(f);
            for(var action:actions)if(action.caster==p&&!action.finished&&rules.lightfoot.containsSkill(action.skill.id)){stopTravel(action,false);action.finished=true;stopMotion(p);}
            sendState(p);
        }
    }
    private void systemBuffKeys(Combatant f,Set<String> buffs){
        buffs.remove(RIDING_BUFF);if(f.entity.isPassenger())buffs.add(RIDING_BUFF);
        buffs.remove(CombatState.KEY);if(f.combat.active(now()))buffs.add(CombatState.KEY);
    }
    public void death(LivingEntity entity) { var f=fighters.get(entity.getUUID());if(f!=null){f.buffs.clear();f.combat.clear();}if(entity instanceof ServerPlayer p){character(p).combatUntil=0;progress.setDirty();}cancel(entity,"重伤，施法结束"); }
    public void lightfoot(ServerPlayer player,RpgNetwork.Lightfoot request){
        if(request.action()<0||request.action()>4||!Float.isFinite(request.yaw())||!Float.isFinite(request.pitch()))return;
        var f=fighter(player);var state=f.lightfoot;long tick=now();var profile=rules.lightfoot;
        if(!player.isAlive()||player.isSpectator()||f.controlled()){state.forward=false;endLightfoot(f);return;}
        state.yaw=net.minecraft.util.Mth.wrapDegrees(request.yaw());state.pitch=net.minecraft.util.Mth.clamp(request.pitch(),-80,80);
        if(request.action()==1){state.forward=false;endLightfoot(f);sendState(player);return;}
        if(f.combat.active(tick)){endLightfoot(f);RpgNetwork.send(player,"lightfoot",Map.of("armed",false,"stage",state.stage));if(request.action()==3||request.action()==4)result(player,false,"战斗中不能施展大轻功");return;}
        if(request.action()==0){
            if(state.forward)return;state.forward=true;state.lastKeep=tick;
            if(profile.enabled&&tick-state.lastTap<=profile.doubleTapTicks){state.armed=true;state.mounted=player.isPassenger();RpgNetwork.send(player,"lightfoot",Map.of("armed",true,"stage",state.stage));lightfootBranch(player,f,LightfootRules.Input.DOUBLE_FORWARD);}
            state.lastTap=tick;return;
        }
        if(request.action()==2){if(state.forward)state.lastKeep=tick;return;}
        if(!profile.enabled||!state.armed||!state.forward||tick-state.lastKeep>30)return;
        if(state.mounted!=player.isPassenger()){endLightfoot(f);return;}
        if(request.action()==4){lightfootBranch(player,f,LightfootRules.Input.SHIFT);return;}
        if(tick-state.lastJump<4)return;
        if(state.stage>=profile.stages.size())return;
        var skill=library.get(profile.stage(state.mounted,state.stage));
        if(!lightfootSkill(skill)){result(player,false,"请先发布并绑定这一段的瞬发轻功招式");return;}
        TravelFacing.apply(player,request.yaw());player.setXRot(net.minecraft.util.Mth.clamp(request.pitch(),-80,80));
        if(castSkill(player,skill,new RpgNetwork.Cast(-1,-1,0,0,0))){state.lastJump=tick;state.stage++;sendState(player);}
    }
    private void lightfootBranch(ServerPlayer player,Combatant f,LightfootRules.Input input){
        var state=f.lightfoot;long tick=now();if(tick-state.lastBranch<4)return;
        boolean onGround=MovementSweep.supported(player.getRootVehicle());
        for(var branch:rules.lightfoot.branches)if(branch.matches(input,state.stage,onGround)){
            String id=branch.skill(state.mounted);if(id.isEmpty())continue;
            state.lastBranch=tick;var skill=library.get(id);
            if(!lightfootSkill(skill)){result(player,false,"请先发布并绑定分支招式："+branch.name);return;}
            TravelFacing.apply(player,state.yaw);player.setXRot(state.pitch);
            if(castSkill(player,skill,new RpgNetwork.Cast(-1,-1,0,0,0))){if(branch.consumeStage)state.stage=Math.min(rules.lightfoot.stages.size(),state.stage+1);sendState(player);}return;
        }
    }
    private static boolean lightfootSkill(SkillDefinition skill){return skill!=null&&skill.castMode==CastMode.INSTANT&&(skill.targetMode==TargetMode.SELF||skill.targetMode==TargetMode.DIRECTION);}
    private boolean grounded(Entity actor){return actor.onGround()&&!actor.level().noCollision(actor,actor.getBoundingBox().move(0,-.15,0));}
    private void endLightfoot(Combatant f){
        f.lightfoot.armed=false;
        for(var action:actions)if(action.caster==f.entity&&action.travel!=null&&action.travel.movement.mode==TravelMode.GLIDE&&action.travel.movement.requireForward)stopTravel(action,false);
        for(String key:f.lightfoot.sprintBuffs){var buff=f.buffs.get(key);if(buff!=null&&f.entity.getUUID().equals(buff.source))f.buffs.remove(key);}
        f.lightfoot.sprintBuffs.clear();updateModifiers(f);
    }
    private void tickLightfoot(ServerPlayer player,Combatant f,long tick){
        var state=f.lightfoot;var profile=rules.lightfoot;
        if(grounded(player.getRootVehicle())&&!traveling(player))state.stage=0;
        if(!state.armed)return;
        if(f.combat.active(tick)||!profile.enabled||!state.forward||tick-state.lastKeep>30||f.controlled()||state.mounted!=player.isPassenger()){endLightfoot(f);return;}
        if(traveling(player)||casting(player))return;
        if(!grounded(player.getRootVehicle())){
            if(!profile.autoGlide||state.stage<1)return;String id=state.mounted?profile.mountedGlide:profile.glide;if(id.isEmpty())return;
            var skill=library.get(id);
            if(!lightfootSkill(skill)||skill.effects.stream().noneMatch(fx->fx.type==EffectType.DASH&&fx.movement.mode==TravelMode.GLIDE)||!castSkill(player,skill,new RpgNetwork.Cast(-1,-1,0,0,0))){endLightfoot(f);return;}
            return;
        }
        if(tick-state.lastSprint<20)return;
        String id=state.mounted?profile.mountedSprint:profile.sprint;if(id.isEmpty())return;
        var skill=library.get(id);state.lastSprint=tick;
        if(!lightfootSkill(skill)||!castSkill(player,skill,new RpgNetwork.Cast(-1,-1,0,0,0))){endLightfoot(f);return;}
        for(var effect:skill.effects)if(effect.type==EffectType.SPEED||effect.type==EffectType.BUFF)state.sprintBuffs.add(effect.key.isEmpty()?effect.type.name().toLowerCase(Locale.ROOT)+":"+player.getUUID():effect.key);
    }
    public void tick() {
        parties.tick(this);
        mapFlags.tickGuides(this);
        assets.tick();mounts.tick(now());
        consumables.tick(now());
        long tick=now();npcs.tick(tick);ticking=true;
        try {
            for(var a:actions)if(!a.finished)advance(a,tick);
            actions.removeIf(a->a.finished);
            for(var f:new ArrayList<>(fighters.values())) {
                if(f.entity.isRemoved()||!f.entity.isAlive()) { if(!(f.entity instanceof ServerPlayer))fighters.remove(f.entity.getUUID());continue; }
                if(f.entity instanceof ServerPlayer player)fighter(player);
                for(var b:new ArrayList<>(f.buffs.values())) if((b.effect.type==EffectType.DOT||b.effect.type==EffectType.HOT)&&tick>=b.nextPulse&&tick<=b.expires) {
                    b.nextPulse=tick+b.pulseInterval;
                    var sourceFighter=fighters.get(b.source);
                    LivingEntity source=sourceFighter!=null&&!sourceFighter.entity.isRemoved()?sourceFighter.entity:null;
                    if(source!=null&&source.level()==f.entity.level()) {
                        var pulse=SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(b.effect),Effect.class);
                        pulse.amount*=b.stacks;pulse.coefficient*=b.stacks;pulse.fixedCoefficient*=b.stacks;
                        if(b.effect.type==EffectType.DOT)damage(source,f.entity,pulse,b.sourceStats);else heal(source,f.entity,pulse,b.sourceStats);
                    }
                }
                f.buffs.values().removeIf(b->b.expires<=tick);
                updateModifiers(f);
                if(f.controlled()) {
                    var b=f.buffs.values().stream().filter(v->v.effect.type==EffectType.STUN||v.effect.type==EffectType.KNOCKDOWN).findFirst().orElseThrow();
                    f.entity.setDeltaMovement(0,f.entity.getDeltaMovement().y,0);
                    if(f.entity.position().subtract(b.anchor).horizontalDistanceSqr()>.01) {
                        if(f.entity instanceof ServerPlayer p)p.connection.teleport(b.anchor.x,p.getY(),b.anchor.z,p.getYRot(),p.getXRot());
                        else f.entity.setPos(b.anchor.x,f.entity.getY(),b.anchor.z);
                    }
                }
                if(f.entity instanceof ServerPlayer p)tickLightfoot(p,f,tick);
                if(tick%20==0&&!f.resources.isEmpty())rules.resources.forEach((key,r)->{if(!rules.lightfoot.regenerateOnlyIdle||!key.equals(rules.lightfoot.resource(f.entity.isPassenger()))||!f.lightfoot.armed&&!isTraveling(f.entity))f.resources.compute(key,(k,v)->CombatStats.clamp((v==null?r.initial():v)+r.regenerationPerSecond(),0,r.maximum()));});
                if(f.entity instanceof ServerPlayer player) {
                    if(tick%5==0) { character(player).clock=f.clock.snapshot();progress.setDirty();sendState(player); }
                    if(tick%5==0&&watching.containsKey(player.getUUID()))sendWatched(player);
                }
            }
        } finally { ticking=false; }
    }
    private void updateModifiers(Combatant f) {
        double speed=CombatStats.clamp(f.sum(EffectType.SPEED)-f.sum(EffectType.SLOW),-.95,3);
        modifier(f.entity.getAttribute(Attributes.MOVEMENT_SPEED),SPEED_ID,speed,AttributeModifier.Operation.MULTIPLY_TOTAL);
        var root=f.entity.getRootVehicle();LivingEntity carrier=root!=f.entity&&root instanceof LivingEntity living&&root.getControllingPassenger()==f.entity?living:null;
        if(f.speedCarrier!=null&&f.speedCarrier!=carrier)modifier(f.speedCarrier.getAttribute(Attributes.MOVEMENT_SPEED),SPEED_ID,0,AttributeModifier.Operation.MULTIPLY_TOTAL);
        f.speedCarrier=carrier;if(carrier!=null)modifier(carrier.getAttribute(Attributes.MOVEMENT_SPEED),SPEED_ID,speed,AttributeModifier.Operation.MULTIPLY_TOTAL);
        modifier(f.entity.getAttribute(Attributes.MAX_HEALTH),HEALTH_ID,f.stats.constitution*rules.constitutionToHealth+f.stats.maxHealthBonus,AttributeModifier.Operation.ADDITION);
        if(f.entity.getHealth()>f.entity.getMaxHealth())f.entity.setHealth(f.entity.getMaxHealth());
    }
    private static void modifier(AttributeInstance attr,UUID id,double value,AttributeModifier.Operation operation) {
        if(attr==null)return;var old=attr.getModifier(id);
        if(old!=null&&old.getAmount()==value)return;
        attr.removeModifier(id);if(value!=0)attr.addTransientModifier(new AttributeModifier(id,"Mirror Moon RPG",value,operation));
    }
    private void visual(Action a,VisualShape shape,int duration,String phase) {
        visual(a,shape,duration,phase,a.skill.visual,a.center(),a.target,0,null);
    }
    private void visual(Action a,VisualShape shape,int duration,String phase,Visual style,Vec3 c,LivingEntity target,long token,Vec3 aim) {
        Map<String,Object> v=new LinkedHashMap<>();
        v.put("caster",a.caster.getId());v.put("target",target==null?-1:target.getId());v.put("skill",a.skill.id);
        v.put("x",c.x);v.put("y",c.y);v.put("z",c.z);v.put("yaw",phase.equals("projectile")?a.projectiles.stream().filter(f->f.token==token).map(f->f.yaw).findFirst().orElse(a.yaw):a.yaw);v.put("radius",a.skill.radius);
        if(style==a.skill.visual&&!phase.equals("start")&&!phase.equals("projectile")&&!style.asset.isEmpty()){style=SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(style),Visual.class);style.asset="";style.animation="";}
        v.put("duration",duration);v.put("shape",shape);v.put("visual",style);v.put("token",token);v.put("phase",phase);
        v.put("targetMode",phase.equals("start")||phase.equals("telegraph")?a.skill.targetMode:TargetMode.GROUND);
        if(aim!=null){v.put("aimX",aim.x);v.put("aimY",aim.y);v.put("aimZ",aim.z);}
        broadcast(a.level,c,"visual",v);
    }
    private void broadcast(ServerLevel level,Vec3 center,String kind,Object value) {
        for(var player:level.players())if(player.distanceToSqr(center)<96*96)RpgNetwork.send(player,kind,value);
    }
    public void result(LivingEntity player,boolean success,String message) { if(player instanceof ServerPlayer p)RpgNetwork.send(p,"result",Map.of("success",success,"message",message)); }
    private void stopMotion(LivingEntity entity){broadcast((ServerLevel)entity.level(),entity.position(),"motion_stop",Map.of("caster",entity.getId()));}
    public boolean casting(LivingEntity entity){return entity instanceof ServerPlayer p&&consumables.busy(p)||actions.stream().anyMatch(a->a.caster==entity&&a.blocksCast(now()));}
    public boolean inventoryUseAllowed(ServerPlayer player){return !fighter(player).controlled();}
    private boolean isTraveling(LivingEntity entity){return actions.stream().anyMatch(a->a.caster==entity&&!a.finished&&a.travel!=null);}
    public void clearNpc(Mob mob){removeActions(mob);stopMotion(mob);}
    public void initializeNpc(Mob mob){var f=fighter(mob);rules.resources.forEach((key,r)->f.resources.putIfAbsent(key,r.maximum()));}
    /** NPCs use the same costs, charge clock, effects, collision and interruption rules as players. */
    public boolean castNpc(Mob mob,SkillDefinition s,LivingEntity target){
        if(!mob.isAlive()||mob.level().isClientSide())return false;var f=fighter(mob);long tick=now();
        if(s.effects.stream().anyMatch(fx->fx.type==EffectType.DASH)&&actions.stream().anyMatch(a->a.caster==mob&&a.travel!=null&&!a.finished))return false;
        if(casting(mob)||f.controlled()||f.has(EffectType.SILENCE)||f.has(EffectType.DISARM)||!f.clock.gcdReady(s.cooldownGroup(),tick)||f.clock.charges(s,tick)==0)return false;
        if(!s.requiresBuff.isEmpty()&&requirementContext(mob,0).buffStacks(s.requiresBuff)==0||!s.forbidsBuff.isEmpty()&&requirementContext(mob,0).buffStacks(s.forbidsBuff)>0)return false;
        if(!s.castRequirements.matches(requirementContext(mob,target==null?0:mob.distanceTo(target))))return false;
        for(var cost:s.costs.entrySet())if(f.resources.getOrDefault(cost.getKey(),0d)<cost.getValue())return false;
        boolean needsTarget=s.targetMode==TargetMode.ENEMY||s.targetMode==TargetMode.ALLY||s.targetMode==TargetMode.GROUND;
        if(needsTarget&&(target==null||!validTarget(mob,target,s,s.targetMode!=TargetMode.ALLY)))return false;
        if(actions.stream().filter(a->a.caster==mob).count()>=16)return false;
        if(target!=null){var d=target.position().subtract(mob.position());mob.setYRot((float)Math.toDegrees(Math.atan2(-d.x,d.z)));mob.setYHeadRot(mob.getYRot());mob.yBodyRot=mob.getYRot();}
        if(!s.allowMovement&&!isTraveling(mob)){mob.getNavigation().stop();mob.setDeltaMovement(0,mob.getDeltaMovement().y,0);}
        s.costs.forEach((key,value)->f.resources.compute(key,(k,v)->(v==null?0:v)-value));
        consumeBuffs(f,s.castRequirements.consumedBuffs(requirementContext(mob,target==null?0:mob.distanceTo(target))));if(s.consumeRequiredBuff&&!s.requiresBuff.isEmpty())f.buffs.remove(s.requiresBuff);f.clock.commit(s,tick,rules.gcd(f.stats));
        var a=new Action(mob,needsTarget?target:null,target==null?mob.position():target.position(),SkillCodec.copy(s),tick);a.lockedTarget=target;actions.add(a);
        if(!s.motion.asset.isEmpty()&&!isTraveling(mob))broadcast((ServerLevel)mob.level(),mob.position(),"motion",Map.of("caster",mob.getId(),"skill",s.id,"motion",s.motion,"duration",s.castTicks+s.durationTicks));
        if(s.castMode==CastMode.CAST&&s.castTicks>0)visual(a,VisualShape.RING,s.castTicks,"telegraph");advance(a,tick);
        return true;
    }
    public void watch(ServerPlayer player,int target,int focus){watching.put(player.getUUID(),new int[]{target,focus});}
    public boolean mapPing(ServerPlayer player,double x,double z){
        if(!Double.isFinite(x)||!Double.isFinite(z)||!player.isAlive()||player.isSpectator()
                ||Math.abs(x)>30000000||Math.abs(z)>30000000||Math.hypot(x-player.getX(),z-player.getZ())>1024
                ||!player.level().getWorldBorder().isWithinBounds(BlockPos.containing(x,player.getY(),z)))return false;
        var f=fighter(player);if(now()-f.lastMapPing<20)return false;f.lastMapPing=now();
        var data=Map.of("x",x,"z",z,"dimension",player.level().dimension().location().toString(),"sender",player.getUUID().toString());
        for(var recipient:player.serverLevel().players())if(recipient==player||player.getTeam()!=null&&player.getTeam()==recipient.getTeam())RpgNetwork.send(recipient,"map_ping",data);
        return true;
    }
    private void sendWatched(ServerPlayer viewer){
        List<Map<String,Object>> states=new ArrayList<>();var ids=new LinkedHashSet<Integer>();for(int id:watching.getOrDefault(viewer.getUUID(),new int[0]))ids.add(id);
        for(var p:viewer.serverLevel().players())if(ids.size()<27&&p!=viewer&&viewer.isAlliedTo(p)&&viewer.distanceToSqr(p)<64*64)ids.add(p.getId());
        for(int id:ids){
            var entity=viewer.level().getEntity(id);if(!(entity instanceof LivingEntity living)||!living.isAlive()||living.isInvisibleTo(viewer)||viewer.distanceToSqr(living)>64*64)continue;
            var f=fighter(living);Map<String,Object> state=new LinkedHashMap<>();state.put("entity",id);state.put("resources",f.resources);state.put("level",f.stats.level);state.put("buffs",buffSnapshot(f));state.put("cast",castSnapshot(living));state.put("protectedMount",RpgMounts.protectedMount(living));if(living instanceof ServerPlayer p){state.put("role",character(p).role);state.put("roleIcon",character(p).roleIcon);}
            var target=living instanceof Mob mob?mob.getTarget():actions.stream().filter(a->a.caster==living&&!a.finished).map(a->a.target).filter(Objects::nonNull).findFirst().orElse(null);state.put("target",target==null?-1:target.getId());state.put("ally",living!=viewer&&viewer.isAlliedTo(living));state.put("health",living.getHealth());state.put("maxHealth",living.getMaxHealth());
            states.add(state);
        }RpgNetwork.send(viewer,"watched",Map.of("targets",states));
        sendParty(viewer);
    }

    public void sendParty(ServerPlayer player){RpgNetwork.send(player,"party",partySnapshot(player));}

    /** A scoreboard team is the existing authoritative party, including distant/offline members. */
    public Map<String,Object> partySnapshot(ServerPlayer viewer) {
        var team=viewer.getTeam();
        var result=new LinkedHashMap<String,Object>(parties.metadata(this,viewer));result.put("team",team==null?"":team.getName());
        if(team==null){result.put("members",List.of());return result;}
        var online=new HashMap<String,ServerPlayer>();
        for(var level:server.getAllLevels())for(var player:level.players())online.put(player.getScoreboardName(),player);
        var members=new ArrayList<Map<String,Object>>();
        for(String name:team.getPlayers().stream().sorted(Comparator.comparingInt((String name)->parties.memberSlot(viewer,name,Integer.MAX_VALUE)).thenComparing(String.CASE_INSENSITIVE_ORDER)).toList()) {
            var player=online.get(name);
            // Scoreboard teams may also contain mob UUIDs. They are not player party members.
            if(player==null&&!name.matches("[A-Za-z0-9_]{1,16}"))continue;
            var member=new LinkedHashMap<String,Object>();
            member.put("account",name);member.put("name",player==null?name:player.getDisplayName().getString());
            var memberId=player==null?parties.memberId(viewer,name):player.getUUID();
            member.put("online",player!=null);member.put("uuid",memberId==null?"":memberId.toString());
            member.put("slot",parties.memberSlot(viewer,name,members.size()));member.put("leader",memberId!=null&&memberId.toString().equals(result.get("leader")));
            member.put("distributor",memberId!=null&&memberId.toString().equals(result.get("distributor")));
            member.put("marker",memberId!=null&&memberId.toString().equals(result.get("marker")));
            member.put("readyState",parties.readyState(viewer,memberId));
            member.put("entity",player==null?-1:player.getId());
            if(player!=null) {
                var f=fighter(player);var c=character(player);
                member.put("dimension",player.level().dimension().location().toString());
                member.put("sameDimension",player.level()==viewer.level());member.put("alive",player.isAlive());
                member.put("health",player.getHealth());member.put("maxHealth",player.getMaxHealth());
                member.put("role",c.role);member.put("roleIcon",c.roleIcon);member.put("level",f.stats.level);
                var heart=library.get(c.activeKungfu);
                if(heart!=null&&heart.kungfu.heart())member.put("kungfu",Map.of("id",heart.id,"name",heart.name,"icon",heart.icon,"iconId",heart.ui.iconId));
                member.put("resources",new LinkedHashMap<>(f.resources));member.put("buffs",buffSnapshot(f));
                if(player.level()==viewer.level()){member.put("distance",viewer.distanceTo(player));member.put("x",player.getX());member.put("z",player.getZ());}
            }
            members.add(member);
        }
        result.put("members",members);return result;
    }
    /** A request names a status on the sender only; clients never choose an entity or eligibility. */
    public void cancelBuff(ServerPlayer player,String key){
        if(!player.isAlive()||player.isSpectator()||key==null||key.isEmpty()||key.length()>128)return;
        boolean removed=false;var f=fighter(player);
        // Custom keys are looked up first so a skill named vanilla:... cannot cancel another effect.
        var buff=f.buffs.get(key);
        if(buff!=null){
            if(buff.expires>now()&&BuffCancellation.allowed(buff.effect)){f.buffs.remove(key);updateModifiers(f);removed=true;}
        }else if(key.startsWith("vanilla:")){
            var id=ResourceLocation.tryParse(key.substring(8));
            var type=id==null?null:net.minecraftforge.registries.ForgeRegistries.MOB_EFFECTS.getValue(id);
            if(type!=null&&type.getCategory()==net.minecraft.world.effect.MobEffectCategory.BENEFICIAL&&player.hasEffect(type))removed=player.removeEffect(type);
        }
        if(removed)sendState(player);
    }

    private List<Map<String,Object>> buffSnapshot(Combatant f){
        long tick=now();var buffs=new ArrayList<Map<String,Object>>();
        if(f.entity.isPassenger())buffs.add(Map.of("key",RIDING_BUFF,"name","骑乘状态","type",EffectType.MOUNT,"remaining",0,"stacks",1,"value",0,"persistent",true));
        if(f.combat.active(tick))buffs.add(Map.of("key",CombatState.KEY,"name","战斗状态","type",EffectType.BUFF,"remaining",f.combat.remaining(tick),"stacks",1,"value",0));
        f.buffs.values().stream().filter(b->b.expires>tick&&!RIDING_BUFF.equals(b.key)&&!CombatState.KEY.equals(b.key)).forEach(b->{
            var snapshot=new LinkedHashMap<String,Object>();snapshot.put("key",b.key);snapshot.put("name",b.name);snapshot.put("type",b.effect.type);
            snapshot.put("remaining",Math.max(0,b.expires-tick));snapshot.put("stacks",b.stacks);snapshot.put("value",b.value);
            snapshot.put("skill",b.skill);snapshot.put("icon",b.icon);snapshot.put("iconId",b.iconId);snapshot.put("source",b.source.toString());snapshot.put("sourcePlayer",b.sourcePlayer);snapshot.put("cancelable",BuffCancellation.allowed(b.effect));
            buffs.add(snapshot);
        });
        buffs.addAll(NativeEffectSnapshot.read(f.entity));return buffs;
    }
    private Map<String,Object> castSnapshot(LivingEntity entity){long tick=now();var a=actions.stream().filter(v->v.caster==entity&&!v.finished&&v.blocksCast(tick)).findFirst().orElse(null);return a==null?entity instanceof ServerPlayer p?consumables.snapshot(p):Map.of():Map.of("name",a.skill.name,"id",a.skill.id,"channel",a.skill.castMode==CastMode.CHANNEL,"total",a.skill.castMode==CastMode.CAST?a.skill.castTicks:a.skill.durationTicks,"elapsed",tick-a.start);}
    private static String compactReason(String reason){return reason.length()>96?reason.substring(0,93)+"…":reason;}
    private void sendState(ServerPlayer player) {
        var f=fighter(player);long tick=now();var c=character(player);List<Map<String,Object>> slots=new ArrayList<>();
        for(int index=0;index<c.loadout.size();index++) {
            String id=c.loadout.get(index);var item=c.itemShortcuts.get(index);
            var lifeCraft=c.lifeCraftShortcuts.get(index);
            if(lifeCraft!=null){slots.add(Map.of("id","","lifeCraft",lifeCraft,"charges",0,"cooldown",0L,"gcd",0L,"gcdTotal",0));continue;}
            if(item!=null){
                int count=0;for(int i=0;i<RpgInventoryAccess.size(player);i++)if(item.matches(RpgInventoryAccess.get(player,i)))count+=RpgInventoryAccess.get(player,i).getCount();
                var shortcut=new LinkedHashMap<String,Object>();shortcut.put("id","");shortcut.put("item",item.item());shortcut.put("fingerprint",item.fingerprint());
                shortcut.put("name",item.name());shortcut.put("count",count);shortcut.put("charges",count>0?1:0);shortcut.put("cooldown",0);shortcut.put("gcd",0);shortcut.put("gcdTotal",0);
                slots.add(shortcut);continue;
            }
            var base=library.get(id);var s=base==null?null:SkillRecipes.effective(c,base);
            slots.add(s==null?Map.of("id","","charges",0,"cooldown",0L,"gcd",0L,"gcdTotal",0):Map.of("id",id,"charges",f.clock.charges(s,tick),"cooldown",f.clock.recoveryRemaining(s,tick),"cooldownTotal",s.cooldownTicks,"maxCharges",s.charges,"gcd",f.clock.gcdRemaining(s.cooldownGroup(),tick),"gcdTotal",s.cooldownGroup()==GcdGroup.NONE?0:rules.gcd(f.stats)));
        }
        List<Map<String,Object>> buffs=buffSnapshot(f);
        var active=actions.stream().filter(a->a.caster==player&&!a.finished&&a.blocksCast(tick)).findFirst().orElse(null);
        Map<String,Object> state=new LinkedHashMap<>();state.put("tick",tick);state.put("slots",slots);state.put("resources",f.resources);state.put("buffs",buffs);state.put("stats",f.stats);
        if(f.equipmentStats!=null)state.put("equipmentAttributes",f.equipmentStats.snapshot());
        state.put("refining",c.refining.snapshot());
        state.put("sockets",c.sockets.snapshot());
        state.put("coloredStones",c.coloredStones.snapshot());
        state.put("backpackActive", bags.active(player));
        state.put("gcd",Map.of("attack",f.clock.gcdRemaining(GcdGroup.NORMAL,tick),"movement",f.clock.gcdRemaining(GcdGroup.MOVEMENT,tick),"total",rules.gcd(f.stats)));
        state.put("lightfoot",Map.of("armed",f.lightfoot.armed,"stage",f.lightfoot.stage,"stages",rules.lightfoot.stages.size(),"mounted",player.isPassenger()));
        state.put("combat",f.combat.active(tick));state.put("combatRemaining",f.combat.remaining(tick));
        state.put("protectedVehicle",player.isPassenger()&&RpgMounts.protectedMount(player.getRootVehicle())?player.getRootVehicle().getId():-1);
        state.put("copper",c.copper);state.put("coin",c.coin);state.put("cultivation",c.cultivation);state.put("experience",c.experience);state.put("nextLevelExperience",rules.experienceForLevel(c.stats.level));state.put("role",c.role);state.put("roleIcon",c.roleIcon);state.put("lockedInventory",c.lockedInventory);state.put("talentPlan",c.talentPlan);state.put("talentPlans",c.talentPlans.keySet());state.put("bankPackages",c.bankPackages);
        state.put("talentSelections",c.talents);
        state.put("recipeCapability",1);state.put("activeRecipes",c.recipes.snapshot(library.all(),c.stats.level));
        state.put("recipeRevisions",c.recipes.books.entrySet().stream().collect(java.util.stream.Collectors.toMap(Map.Entry::getKey,e->e.getValue().revision)));
        var planStamps=new LinkedHashMap<Integer,String>();var definitions=talentLibrary();
        for(int number=1;number<=5;number++)planStamps.put(number,TalentRecommendation.fingerprint(HeartTalentPlans.preview(c,c.activeKungfu,number,definitions)));
        state.put("talentPlanStamps",planStamps);state.put("talentPlanLevel",talentRules.desktopLevel());
        state.put("tags",player.getTags());
        state.put("equipmentSets",RpgEquipmentSets.snapshot(player));
        var presetQuotes=new LinkedHashMap<Integer,Object>();
        c.combatPresets.forEach((slot,preset)->{
            var quote=CombatPresetTalents.quote(c,preset.heart(),preset.talent(),definitions,talentRules);
            presetQuotes.put(slot,Map.of("cost",quote.cost(),"failure",quote.failure()));
        });
        state.put("combatPresets",Map.of("revision",c.combatPresetRevision,"plans",c.combatPresets,"quotes",presetQuotes));
        state.put("presetPage",Map.of("sequence",c.presetPageSequence,"page",c.presetPage));
        var hearts=new LinkedHashMap<String,Object>();
        for(var heart:library.all())if(heart.kungfu.heart())hearts.put(heart.id,Map.of("mountId",heart.kungfu.mountId,"revision",library.revision(heart.id),"rank",SkillLearning.rank(c,heart),"cooldown",f.clock.recoveryRemaining(heart,tick),
                "failure",kungfuFailure(player,c,heart,f,tick),"page",KungfuBarBindings.page(c,heart.id),"talentPlan",HeartTalentPlans.current(c,heart.id,definitions)));
        state.put("kungfu",Map.of("active",c.activeKungfu,"page",KungfuBarBindings.page(c,c.activeKungfu),"hearts",hearts));
        Map<String,Object> learning=new LinkedHashMap<>();for(var skill:library.all()){
            int rank=SkillLearning.rank(c,skill);var context=requirementContext(player,0);
            var learn=TalentLearning.quote(c,skill,false,definitions,context,talentRules);
            var selected=TalentLearning.quote(c,skill,true,definitions,context,talentRules);
            learning.put(skill.id,Map.of("rank",rank,"mastery",c.mastery.getOrDefault(skill.id,0),"selected",TalentSelections.active(c.talents,skill),"active",SkillLearning.active(c,skill),"learnFailure",compactReason(SkillLearning.learnFailure(c,skill,context)),"castFailure",compactReason(SkillLearning.castFailure(c,skill)),
                    "learnTotalCost",learn.cost(),"talentLearnFailure",compactReason(learn.failure()),"selectCost",selected.cost(),"selectFailure",compactReason(selected.failure())));
        }state.put("learning",learning);
        state.put("cast",castSnapshot(player));
        RpgNetwork.send(player,"state",state);
    }
    private static final class Action {
        final LivingEntity caster; final LivingEntity target; LivingEntity lockedTarget; final ServerLevel level;
        final Vec3 point,startPosition; final SkillDefinition skill; final long start; final float yaw;
        boolean activated,finished,ended;int lastAge=-1,commands;Travel travel;Vec3 stationaryAnchor;
        final List<Pending> pending=new ArrayList<>();final List<Flight> projectiles=new ArrayList<>();final Set<Integer> onceEvents=new HashSet<>();
        final Map<String,Integer> branches=new HashMap<>();
        final Map<String,Long> motionTimes=new HashMap<>();
        final Map<String,Motion> motionClips=new HashMap<>();
        Action(LivingEntity caster,LivingEntity target,Vec3 point,SkillDefinition skill,long start) {
            this.caster=caster;this.target=target;this.lockedTarget=target;this.level=(ServerLevel)caster.level();this.point=point;this.startPosition=caster.position();this.stationaryAnchor=startPosition;this.skill=skill;this.start=start;this.yaw=caster.getYRot();
        }
        boolean blocksCast(long tick) { return !finished&&(skill.castMode==CastMode.CHANNEL || skill.castMode==CastMode.CAST&&tick<start+skill.castTicks); }
        Vec3 center() { return skill.targetMode==TargetMode.SELF||skill.targetMode==TargetMode.DIRECTION?caster.position():target!=null?target.position():point; }
    }
    private static final class Travel {
        final Effect effect;final Movement movement;final Entity carrier;final Vec3 origin,end;final long start,token;final boolean noGravity,groundFollow;
        double groundOffset;float yaw;long lastUpkeep,lastTrail;
        Travel(Effect effect,Movement movement,Entity carrier,Vec3 origin,Vec3 end,long start,long token,boolean noGravity){
            this.effect=effect;this.movement=movement;this.carrier=carrier;this.origin=origin;this.end=end;this.start=start;this.token=token;this.noGravity=noGravity;
            this.groundFollow=movement.mode==TravelMode.TRAVEL&&movement.arcHeight==0&&movement.points.stream().allMatch(p->Math.abs(p.height)<1e-7)&&Math.abs(end.y-origin.y)<=movement.stepHeight+1e-7&&MovementSweep.supported(carrier);
            yaw=GlideMotion.yaw(end.subtract(origin),carrier.getYRot());lastUpkeep=lastTrail=start;
        }
    }
}
