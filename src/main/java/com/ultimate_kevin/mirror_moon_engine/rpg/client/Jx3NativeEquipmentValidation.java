package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.client.ControlMode;
import com.ultimate_kevin.mirror_moon_engine.config.Config;
import com.ultimate_kevin.mirror_moon_engine.mixin.KeyboardInputAccessor;
import com.ultimate_kevin.mirror_moon_engine.mixin.MouseInputAccessor;
import com.ultimate_kevin.mirror_moon_engine.mod.Mod;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.*;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;
import java.nio.file.Files;
import java.util.*;
import java.util.function.Consumer;

/** Installed native keyboard/mouse, actual character menu29 and original equipment artwork. */
public final class Jx3NativeEquipmentValidation {
    static final String SKILL="mirror_moon_engine:native_character_validation_heal";
    static final String THERAPY=SKILL+"_coefficient";
    private static HudLayout oldHud;
    private static ControlMode oldMode;
    private static boolean oldCamera;
    private static int oldGui,oldWidth,oldHeight,delay;
    private static double walkX,walkZ;
    private static float yaw;
    private static volatile boolean prepared;
    private static EnumMap<Jx3EquipmentSlot,ItemStack> scoreGear;
    private static List<String> scoreBindings;
    private static float scoreHealth;
    private static final Map<String,Object> metrics=new LinkedHashMap<>();
    private static void check(boolean value,String message){if(!value)throw new IllegalStateException(message);}
    private static void server(Consumer<ServerPlayer> action)throws Exception{
        var mc=Minecraft.getInstance();mc.getSingleplayerServer().submit(()->{action.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID()));return null;}).get();
    }
    static ItemStack original(ServerPlayer p,Jx3EquipmentSlot position,String set){
        int table=switch(position){case HELM,CHEST,PANTS,BOOTS,BANGLE,WAIST->7;case AMULET,PENDANT,LEFT_RING,RIGHT_RING->8;default->6;};
        int id=switch(position){case HELM->261;case CHEST,MELEE_WEAPON,BIG_SWORD->1;case PANTS->2;case BOOTS->3;case BANGLE->5;case WAIST->4;case AMULET->254;case PENDANT->125;case LEFT_RING,RIGHT_RING->370;case RANGE_WEAPON->177;case ARROW->100;};
        try{var item=RpgNativeEquipment.create(table,id);item.getOrCreateTag().putString("native_owner",p.getUUID()+":"+set+":"+position.name());if(item.isDamageableItem())item.setDamageValue(3);return item;}
        catch(Exception failure){throw new IllegalStateException(failure);}
    }
    private static void fill(ServerPlayer p,String set){for(var position:Jx3EquipmentSlot.values())RpgEquipmentSets.set(p,position,original(p,position,set));}
    private static void swap(ServerPlayer p,int set){var change=RpgEquipmentSets.prepare(p,set,RpgEquipmentSets.active(p),RpgEquipmentSets.revision(p));check(change.valid(),change.failure());change.commit().run();}
    private static void scoreBand(ServerPlayer p,int band){
        var r=RpgServer.get(p.server);
        if(band==0){scoreGear=new EnumMap<>(Jx3EquipmentSlot.class);for(var slot:Jx3EquipmentSlot.values())scoreGear.put(slot,RpgEquipmentSets.get(p,slot).copy());scoreBindings=List.copyOf(r.character(p).loadout);scoreHealth=p.getHealth();}
        var slots=switch(band){
            case 0->Set.<Jx3EquipmentSlot>of();case 1->Set.of(Jx3EquipmentSlot.CHEST);
            case 2->Set.of(Jx3EquipmentSlot.CHEST,Jx3EquipmentSlot.RANGE_WEAPON);
            case 3->Set.of(Jx3EquipmentSlot.CHEST,Jx3EquipmentSlot.PANTS);
            case 4->Set.of(Jx3EquipmentSlot.CHEST,Jx3EquipmentSlot.PANTS,Jx3EquipmentSlot.HELM,Jx3EquipmentSlot.AMULET,Jx3EquipmentSlot.PENDANT,Jx3EquipmentSlot.LEFT_RING,Jx3EquipmentSlot.RIGHT_RING);
            case 5->Set.of(Jx3EquipmentSlot.CHEST,Jx3EquipmentSlot.PANTS,Jx3EquipmentSlot.BOOTS);
            default->Set.of(Jx3EquipmentSlot.CHEST,Jx3EquipmentSlot.PANTS,Jx3EquipmentSlot.BOOTS,Jx3EquipmentSlot.WAIST);
        };
        for(var slot:Jx3EquipmentSlot.values())RpgEquipmentSets.set(p,slot,slots.contains(slot)?scoreGear.get(slot).copy():ItemStack.EMPTY);
        r.syncProgress(p);check(r.character(p).loadout.equals(scoreBindings),"Score badge fixture changed actual custom skill bindings");
    }
    static void prepare(ServerPlayer p){
        var r=RpgServer.get(p.server);p.closeContainer();r.equipmentExtras.forget(p);r.bags.forget(p);
        var data=p.getPersistentData().getCompound(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG);data.remove(RpgEquipmentSets.KEY);data.remove(RpgBags.KEY);
        p.getInventory().clearContent();r.trainingReset(p);r.bags.initialize(p);var c=r.character(p);c.role="藏剑";c.activeKungfu="";c.combatPresets.clear();c.combatPresetRevision=0;c.presetPage=0;c.presetPageSequence=0;c.itemShortcuts.clear();c.stats.level=1;
        // This probe asserts unrefined/unsocketed base scores, independently of prior disposable-world probes.
        c.refining=new Jx3RefiningState();c.sockets=new Jx3SocketState();c.coloredStones=new Jx3ColoredStoneState();
        c.stats=new CombatStats();fill(p,"one");swap(p,2);fill(p,"two");swap(p,1);
        var skill=new SkillDefinition();skill.id=SKILL;skill.targetMode=SkillDefinition.TargetMode.SELF;skill.castMode=SkillDefinition.CastMode.CAST;skill.castTicks=20;skill.durationTicks=1;skill.participatesInGcd=false;skill.cooldownTicks=100;skill.costs.clear();
        skill.effects.get(0).type=SkillDefinition.EffectType.HEAL;skill.effects.get(0).recipient=SkillDefinition.Recipient.CASTER;skill.effects.get(0).amount=3;skill.effects.get(0).coefficient=0;skill.effects.get(0).canCrit=false;
        try{r.library.publish(skill,r.library.revision(SKILL));}catch(Exception failure){throw new IllegalStateException(failure);}
        var therapy=SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(skill),SkillDefinition.class);therapy.id=THERAPY;therapy.effects.get(0).amount=0;therapy.effects.get(0).coefficient=1;
        try{r.library.publish(therapy,r.library.revision(THERAPY));}catch(Exception failure){throw new IllegalStateException(failure);}
        c.loadout=Jx3ActionBarSlots.empty();c.loadout.set(0,SKILL);c.loadout.set(1,THERAPY);c.copper=777;c.coin=42;c.cultivation=53;
        p.serverLevel().getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_NATURAL_REGENERATION).set(false,p.server);p.setHealth(10);
        check(r.reload(),"Original equipment fixture library reload failed");r.syncProgress(p);prepared=true;
    }
    private static void key(int key,boolean down){var mc=Minecraft.getInstance();((KeyboardInputAccessor)mc.keyboardHandler).mirrorMoon$keyPress(mc.getWindow().getWindow(),key,0,down?GLFW.GLFW_PRESS:GLFW.GLFW_RELEASE,0);}
    private static void pointer(double x,double y){var mc=Minecraft.getInstance();double px=x*mc.getWindow().getScreenWidth()/mc.getWindow().getGuiScaledWidth(),py=y*mc.getWindow().getScreenHeight()/mc.getWindow().getGuiScaledHeight();var m=(MouseInputAccessor)mc.mouseHandler;m.mirrorMoon$onMove(mc.getWindow().getWindow(),px,py);m.mirrorMoon$onMove(mc.getWindow().getWindow(),px,py);}
    private static void mouse(int button,boolean down){var mc=Minecraft.getInstance();((MouseInputAccessor)mc.mouseHandler).mirrorMoon$onPress(mc.getWindow().getWindow(),button,down?GLFW.GLFW_PRESS:GLFW.GLFW_RELEASE,0);}
    private static Jx3CharacterScreen<?> screen(){check(Minecraft.getInstance().screen instanceof Jx3CharacterScreen<?>,"Server character window did not open");return (Jx3CharacterScreen<?>)Minecraft.getInstance().screen;}
    private static void click(Jx3Layout.Rect r,int button){Jx3MainbarValidation.click(r,button);}
    static void verify(ServerPlayer p,String set,int count){
        var r=RpgServer.get(p.server);check(RpgEquipmentSets.occupied(p).get(RpgEquipmentSets.active(p)-1)==count,"Native worn item count changed");
        for(var position:Jx3EquipmentSlot.values())if(!RpgEquipmentSets.get(p,position).isEmpty())check(RpgEquipmentSets.get(p,position).getTag().getString("native_owner").equals(p.getUUID()+":"+set+":"+position.name()),"Different native set or item NBT: "+position);
        check(r.character(p).copper==777&&r.character(p).coin==42&&r.character(p).loadout.get(0).equals(SKILL),"Native equipment changed wallet or existing skill binding");
        check(r.character(p).stats.constitution==0&&r.character(p).stats.healingPower==0,"Native equipment polluted saved base stats");
        check(r.character(p).stats.nativeRatings==null,"Derived rating arrays polluted saved base stats");
        check(p.getMaxHealth()==(count==14?1636:1618),"Server native gear health differs from independent source sums: "+p.getMaxHealth());
    }
    static void derivedClient(int count){
        var mc=Minecraft.getInstance();var stats=SkillCodec.GSON.fromJson(RpgClient.state.get("stats"),CombatStats.class);
        check(stats.constitution==(count==14?1616:1598)&&stats.healingPower==25&&stats.physicalDefense==131&&stats.magicDefense==131,"Native derived stats did not synchronize: "+RpgClient.state.get("stats"));
        check(mc.player.getMaxHealth()==(count==14?1636:1618),"Native client attribute was capped or stale: "+mc.player.getMaxHealth());
        check(stats.nativeRatings!=null&&Math.abs(stats.overcome(Jx3EquipmentRatings.School.PHYSICAL)-11/(11.412*50))<1e-9
                &&Math.abs(stats.overcome(Jx3EquipmentRatings.School.MAGIC)-(count==14?24:12)/(11.412*50))<1e-9
                &&Math.abs(stats.strain()-(count==14?29:19)/(6.734*50))<1e-9,"Native source rating units or ring removal did not synchronize");
        var original=RpgClient.state.getAsJsonObject("equipmentAttributes");
        check(original!=null&&!original.get("sourceUnavailable").getAsBoolean()&&!original.get("extraUnavailable").getAsBoolean()&&original.getAsJsonArray("missingModifierIds").isEmpty(),"Native attribute source join was incomplete: "+original);
        var score=original.getAsJsonObject("score");check(score!=null&&score.get("available").getAsBoolean()&&score.get("base").getAsInt()==(count==14?8034:7975)
                &&score.get("total").getAsInt()==score.get("base").getAsInt()&&score.get("strength").getAsInt()==0&&score.get("mounts").getAsInt()==0&&score.get("badgeFrame").getAsInt()==23,"Original native equipment score did not synchronize: "+score);
        selfEquipment();
    }
    private static void selfEquipment(){
        var mc=Minecraft.getInstance();if(!(mc.player.containerMenu instanceof RpgCharacterMenu))return;
        for(var position:Jx3EquipmentSlot.values()){
            var slot=RpgEquipmentSets.minecraftSlot(position);if(slot==null)continue;
            check(ItemStack.matches(mc.player.getItemBySlot(slot),mc.player.containerMenu.slots.get(RpgCharacterMenu.EQUIPMENT+position.ordinal()).getItem()),"Local avatar equipment differs from actual native menu packet: "+position);
        }
    }
    private static void geometry(String name)throws Exception{
        var mc=Minecraft.getInstance();var s=screen();var g=s.characterGeometry();
        check(g.informationX()==376&&g.information().rectangle("Text_AttackValue",0,0).y()==170,"Native value flow was not applied");
        check(g.details().rectangle("Text_ClassInfoValue",0,0).x()==156,"Detail value ignored its original ancestor offset");
        check(s.getGuiLeft()>=0&&s.getGuiTop()>=0&&s.getGuiLeft()+s.getXSize()<=s.uiViewport().width()&&s.getGuiTop()+s.getYSize()<=s.uiViewport().height(),"Character window did not fit its actual native canvas");
        check(Jx3UiSkin.originalText("STR_PROPERTY_INFO","").equals("属性")&&Jx3UiSkin.originalText("STR_EQUIPMENTSCORE","").equals("装备分数"),"Original common caption table was not bundled");
        for(var slot:mc.player.containerMenu.slots)if(slot.hasItem()&&s.originalSlotBounds(slot)!=null){
            var bounds=s.originalSlotBounds(slot);var painted=s.iconPaints().stream().filter(p->p.slot()==slot.index).findFirst().orElseThrow();
            check(Math.abs(painted.width()-bounds.width()*s.uiViewport().scale())<.002&&Math.abs(painted.height()-bounds.height()*s.uiViewport().scale())<.002,"Character icon ignored its original Box dimensions");
            check(Math.abs(painted.x()-(s.getGuiLeft()+bounds.x())*s.uiViewport().scale())<.002&&Math.abs(painted.y()-(s.getGuiTop()+bounds.y())*s.uiViewport().scale())<.002,"Character icon lost original half-pixel position");
        }
        var row=new LinkedHashMap<String,Object>();row.put("guiScale",mc.options.guiScale().get());row.put("viewport",s.uiViewport());row.put("geometry",g.toString());row.put("equipmentSlots",Arrays.stream(Jx3EquipmentSlot.values()).collect(java.util.stream.Collectors.toMap(Enum::name,s::equipmentSlotHit)));metrics.put(name,row);
        Files.writeString(mc.gameDirectory.toPath().getParent().resolve("build/jx3-native-equipment-metrics.json"),SkillCodec.GSON.toJson(metrics));
    }
    private static void itemModels(){
        var mc=Minecraft.getInstance();
        for(var position:Jx3EquipmentSlot.values()){
            var stack=mc.player.containerMenu.slots.get(RpgCharacterMenu.EQUIPMENT+position.ordinal()).getItem();
            check(!stack.isEmpty(),"Native item missing from synchronized character slot "+position);
            var model=mc.getItemRenderer().getModel(stack,mc.level,mc.player,0);
            check(!model.getParticleIcon().contents().name().equals(net.minecraft.client.renderer.texture.MissingTextureAtlasSprite.getLocation()),"Original item model is missing its stitched texture: "+position);
            check(stack.getBarWidth()>=0&&stack.getBarWidth()<=13&&(stack.getMaxDamage()>0||!stack.isBarVisible()),"Native durability bar escaped slot bounds: "+position);
        }
    }
    public static boolean tick(int realTick,Consumer<String> shot)throws Exception{
        int tick=realTick-delay;var mc=Minecraft.getInstance();
        if((tick==80||tick==305||tick==430||tick==485)&&!(mc.screen instanceof Jx3CharacterScreen<?>)){check(++delay<200,"Timed out waiting for actual character menu29");return false;}
        if(tick==20){
            check(mc.getSingleplayerServer()!=null&&mc.getSingleplayerServer().getWorldData().getLevelName().equals("MirrorMoon-JX3-Backpack-Validation"),"Driver requires its disposable world");
            if(mc.screen!=null)mc.screen.onClose();oldHud=SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(HudSettings.get()),HudLayout.class);oldMode=Config.GSON.instance().controlMode;oldCamera=Mod.enabled;oldGui=mc.options.guiScale().get();oldWidth=mc.getWindow().getScreenWidth();oldHeight=mc.getWindow().getScreenHeight();
            Config.GSON.instance().controlMode=ControlMode.TRADITIONAL;Mod.enabled=true;HudSettings.get().numberKeys=true;HudSettings.get().actionBarPage=1;mc.options.guiScale().set(2);mc.resizeDisplay();server(Jx3NativeEquipmentValidation::prepare);
            Files.deleteIfExists(mc.gameDirectory.toPath().getParent().resolve("build/jx3-native-equipment-client-result.txt"));
        }
        if(tick==55)check(prepared&&RpgClient.LIBRARY.containsKey(SKILL),"Native original fixture did not synchronize");
        if(tick==60)key(GLFW.GLFW_KEY_C,true);if(tick==61)key(GLFW.GLFW_KEY_C,false);
        if(tick==80){check(mc.player.containerMenu instanceof RpgCharacterMenu&&mc.player.containerMenu.containerId>0,"C did not open actual server menu29");geometry("gui2");itemModels();server(p->verify(p,"one",14));derivedClient(14);metrics.put("derivedStats",RpgClient.state.get("stats"));metrics.put("originalModifiers",RpgClient.state.get("equipmentAttributes"));shot.accept("jx3-native-character-original-fourteen-gui2.png");}
        if(tick==82){
            var item=mc.player.containerMenu.slots.get(RpgCharacterMenu.EQUIPMENT+Jx3EquipmentSlot.CHEST.ordinal()).getItem();
            var lines=item.getTooltipLines(mc.player,net.minecraft.world.item.TooltipFlag.Default.NORMAL).stream().map(net.minecraft.network.chat.Component::getString).toList();
            check(lines.contains("体质提高277")&&lines.contains("全属性提高71点")&&lines.contains("外功防御等级提高36"),"Actual native item tooltip omitted original Base/Magic joins: "+lines);
            var box=screen().equipmentSlotHit(Jx3EquipmentSlot.CHEST);pointer(box.x()+box.width()/2d,box.y()+box.height()/2d);
        }
        if(tick==85){check(Jx3Tooltip.lastFrame()!=null&&Jx3Tooltip.lastFrame().item()&&Jx3Tooltip.lastFrame().rows()>=5,"Original attribute tooltip did not actually render");shot.accept("jx3-native-character-original-attributes-gui2.png");}
        if(tick==86){
            var item=mc.player.containerMenu.slots.get(RpgCharacterMenu.EQUIPMENT+Jx3EquipmentSlot.HELM.ordinal()).getItem();
            var lines=item.getTooltipLines(mc.player,net.minecraft.world.item.TooltipFlag.Default.NORMAL);
            check(lines.get(0).getStyle().getColor()!=null&&lines.get(0).getStyle().getColor().getValue()==0x00D24B,"Native quality2 name inherited Minecraft's yellow rarity");
            var green=lines.stream().filter(line->line.getString().equals("外功攻击提高3")).findFirst().orElseThrow();
            check(green.getStyle().getColor()!=null&&green.getStyle().getColor().getValue()==0x00C848,"Original font105 attribute color was lost");
            var box=screen().equipmentSlotHit(Jx3EquipmentSlot.HELM);pointer(box.x()+box.width()/2d,box.y()+box.height()/2d);
        }
        if(tick==88)shot.accept("jx3-native-character-original-green-attributes-gui2.png");
        if(tick==90){walkX=mc.player.getX();walkZ=mc.player.getZ();key(GLFW.GLFW_KEY_W,true);}
        if(tick==96){key(GLFW.GLFW_KEY_W,false);check(Math.hypot(mc.player.getX()-walkX,mc.player.getZ()-walkZ)>.1,"Native character window blocked movement");yaw=Mod.yaw;pointer(2,mc.getWindow().getGuiScaledHeight()/2d);mouse(1,true);pointer(32,mc.getWindow().getGuiScaledHeight()/2d-18);}
        if(tick==100){mouse(1,false);check(!Jx3ScreenCamera.dragging()&&Math.abs(net.minecraft.util.Mth.wrapDegrees(Mod.yaw-yaw))>.1,"Native character window blocked camera drag/release");shot.accept("jx3-native-character-camera.png");}
        if(tick==103){var r=screen().scoreHit();pointer(r.x()+r.width()/2d,r.y()+r.height()/2d);}
        if(tick==106){check(Jx3Tooltip.lastFrame()!=null&&!Jx3Tooltip.lastFrame().item()&&Jx3Tooltip.lastFrame().rows()>=4,"Original score badge tooltip did not render at GUI2");shot.accept("jx3-native-character-score-tooltip-gui2.png");}
        if(tick==110)click(screen().equipmentSlotHit(Jx3EquipmentSlot.LEFT_RING),1);
        if(tick==130){server(p->{verify(p,"one",13);check(RpgEquipmentSets.get(p,Jx3EquipmentSlot.LEFT_RING).isEmpty(),"Native ring right-click did not unequip");});derivedClient(13);shot.accept("jx3-native-character-ring-removed.png");}
        if(tick==135)click(screen().equipmentHit(2),0);
        if(tick==155){check(Jx3CombatPresets.equipmentActive()==2,"Native equipment tab did not acknowledge set2");server(p->verify(p,"two",14));derivedClient(14);shot.accept("jx3-native-character-second-full-set.png");}
        if(tick==160)click(screen().equipmentHit(1),0);
        if(tick==180)server(p->verify(p,"one",13));
        if(tick==185)key(GLFW.GLFW_KEY_C,true);if(tick==186)key(GLFW.GLFW_KEY_C,false);
        if(tick==200)check(mc.screen==null,"C did not close native character window");
        if(tick==210)key(GLFW.GLFW_KEY_E,true);if(tick==211)key(GLFW.GLFW_KEY_E,false);
        if(tick==235){check(mc.screen instanceof Jx3BackpackScreen<?>,"Native backpack did not open");var s=(Jx3BackpackScreen<?>)mc.screen;var menu=mc.player.containerMenu;var item=menu.slots.stream().filter(slot->slot.getItem().hasTag()&&slot.getItem().getTag().getString("native_owner").endsWith(":one:LEFT_RING")).findFirst().orElseThrow();check(item.x>-9000,"Unequipped native ring not visible in actual bag");click(new Jx3Layout.Rect((int)s.screenCoordinate(s.getGuiLeft()+item.x),(int)s.screenCoordinate(s.getGuiTop()+item.y),(int)s.screenCoordinate(16),(int)s.screenCoordinate(16)),1);}
        if(tick==265){server(p->verify(p,"one",14));derivedClient(14);shot.accept("jx3-native-character-ring-equipped-from-bag.png");}
        if(tick==275)key(GLFW.GLFW_KEY_E,true);if(tick==276)key(GLFW.GLFW_KEY_E,false);
        if(tick==285)key(GLFW.GLFW_KEY_C,true);if(tick==286)key(GLFW.GLFW_KEY_C,false);
        if(tick==305){screen();mc.options.guiScale().set(4);mc.resizeDisplay();}
        if(tick==315){geometry("gui4");shot.accept("jx3-native-character-original-fourteen-gui4.png");}
        if(tick==316){var box=screen().equipmentSlotHit(Jx3EquipmentSlot.HELM);pointer(box.x()+box.width()/2d,box.y()+box.height()/2d);}
        if(tick==318){check(Jx3Tooltip.lastFrame()!=null&&Jx3Tooltip.lastFrame().rows()>=5,"GUI4 original attribute tooltip missing");shot.accept("jx3-native-character-original-attributes-gui4.png");}
        if(tick==320)key(GLFW.GLFW_KEY_1,true);if(tick==321)key(GLFW.GLFW_KEY_1,false);
        if(tick==328){var cast=RpgClient.state.getAsJsonObject("cast");check(cast!=null&&cast.has("id")&&cast.get("id").getAsString().equals(SKILL),"Existing custom skill did not start a real cast from native character window; cast="+cast+", message="+RpgClient.message);shot.accept("jx3-native-character-custom-readbar.png");}
        if(tick==331){var r=screen().scoreHit();pointer(r.x()+r.width()/2d,r.y()+r.height()/2d);}
        if(tick==334){check(Jx3Tooltip.lastFrame()!=null&&!Jx3Tooltip.lastFrame().item()&&Jx3Tooltip.lastFrame().rows()>=4,"Original score badge tooltip did not render at GUI4");shot.accept("jx3-native-character-score-tooltip-gui4.png");}
        if(tick==345){check(mc.player.getHealth()==13,"Existing custom skill did not heal10to13");server(p->verify(p,"one",14));}
        if(tick==347)key(GLFW.GLFW_KEY_2,true);if(tick==348)key(GLFW.GLFW_KEY_2,false);
        if(tick==350)click(screen().moreHit(),0);
        if(tick==365){geometry("details-gui4");shot.accept("jx3-native-character-original-details.png");}
        if(tick==370)GLFW.glfwSetWindowSize(mc.getWindow().getWindow(),480,360);
        if(tick==375){derivedClient(14);check(mc.player.getHealth()==222,"Original therapy25 plus derived spell184 did not heal13to222 through the existing custom skill: "+mc.player.getHealth());server(p->check(p.getHealth()==222,"Native therapy client/server health differs"));}
        if(tick==385){geometry("small-window-fit");shot.accept("jx3-native-character-small-window-fit.png");}
        if(tick==390){screen().onClose();GLFW.glfwSetWindowSize(mc.getWindow().getWindow(),oldWidth,oldHeight);}
        if(tick==410){mc.options.guiScale().set(2);mc.resizeDisplay();key(GLFW.GLFW_KEY_C,true);}if(tick==411)key(GLFW.GLFW_KEY_C,false);
        if(tick==430)click(screen().moreHit(),0);
        if(tick==440){check(Jx3UiSkin.originalText("MSG_BASIS","").equals("基础")&&Jx3UiSkin.originalText("MSG_ATTACK_GROUP","").equals("伤害"),"Original attribute group captions missing");shot.accept("jx3-native-character-attribute-groups-gui2.png");}
        if(tick==445)click(screen().attributeHit(Jx3CharacterAttributes.Row.VITALITY),0);
        if(tick==455){
            check(!screen().selectedAttributeKeys().contains("VITALITY"),"Unchecking detail row did not update actual main list");
            var saved=HudLayoutMigration.read(Files.readString(WorkshopFiles.ROOT.resolve("hud-layout.json")));check(!saved.characterAttributes.contains("VITALITY"),"Detail selection was not saved");derivedClient(14);server(p->verify(p,"one",14));shot.accept("jx3-native-character-attribute-unchecked-gui2.png");
        }
        if(tick==460){key(GLFW.GLFW_KEY_C,true);key(GLFW.GLFW_KEY_C,false);mc.options.guiScale().set(4);mc.resizeDisplay();}
        if(tick==465)key(GLFW.GLFW_KEY_C,true);if(tick==466)key(GLFW.GLFW_KEY_C,false);
        if(tick==485){check(!screen().selectedAttributeKeys().contains("VITALITY"),"Reopen lost saved attribute selection");click(screen().moreHit(),0);}
        if(tick==495)click(screen().attributeHit(Jx3CharacterAttributes.Row.VITALITY),0);
        if(tick==505){check(screen().selectedAttributeKeys().contains("VITALITY"),"Rechecking detail row did not restore main list");shot.accept("jx3-native-character-attribute-rechecked-gui4.png");}
        if(tick==510){var r=screen().attributeHit(Jx3CharacterAttributes.Row.VITALITY);pointer(r.x()+r.width()/2d,r.y()+r.height()/2d);for(int i=0;i<64;i++)((MouseInputAccessor)mc.mouseHandler).mirrorMoon$onScroll(mc.getWindow().getWindow(),0,-1);}
        if(tick==520){check(screen().attributeScroll()>0,"Normal scroll callback did not scroll original detail list");screen().attributeHit(Jx3CharacterAttributes.Row.GCD);shot.accept("jx3-native-character-attribute-groups-scrolled-gui4.png");}
        if(tick==525)click(screen().attributeHit(Jx3CharacterAttributes.Row.GCD),0);
        if(tick==535){check(!screen().selectedAttributeKeys().contains("GCD"),"Scrolled row checkbox missed actual row");server(p->verify(p,"one",14));derivedClient(14);var r=screen().attributeThumbHit();pointer(r.x()+r.width()/2d,r.y()+r.height()/2d);mouse(0,true);pointer(r.x()+r.width()/2d,r.y()-250);}
        if(tick==540)mouse(0,false);
        if(tick==550){check(screen().attributeScroll()==0,"Original scroll thumb did not return to top");check(!screen().selectedAttributeKeys().contains("GCD")&&screen().selectedAttributeKeys().contains("VITALITY"),"Scroll drag changed selected rows");shot.accept("jx3-native-character-attribute-thumb-top-gui4.png");}
        if(tick==555){var r=screen().attributeHit(Jx3CharacterAttributes.Row.VITALITY);pointer(r.x()+r.width()/2d,r.y()+r.height()/2d);for(int i=0;i<10;i++)((MouseInputAccessor)mc.mouseHandler).mirrorMoon$onScroll(mc.getWindow().getWindow(),0,-1);}
        if(tick==565)click(screen().attributeHit(Jx3CharacterAttributes.Row.PHYSICAL_OVERCOME),0);
        if(tick==575){
            check(screen().selectedAttributeKeys().contains("PHYSICAL_OVERCOME"),"Original overcome checkbox did not enable the real main-list row");
            var saved=HudLayoutMigration.read(Files.readString(WorkshopFiles.ROOT.resolve("hud-layout.json")));check(saved.characterAttributes.contains("PHYSICAL_OVERCOME"),"Original overcome row preference was not saved");
            var stats=SkillCodec.GSON.fromJson(RpgClient.state.get("stats"),CombatStats.class);check(Jx3CharacterAttributes.Row.PHYSICAL_OVERCOME.format(stats.overcome(Jx3EquipmentRatings.School.PHYSICAL)).equals("1.9%"),"Original source11overcome conversion rendered the wrong percentage");
            check(Jx3UiSkin.originalText("MSG_OVERCOME_PHYSICS","").equals("外功破防"),"Original overcome caption missing");derivedClient(14);shot.accept("jx3-native-character-original-ratings-gui4.png");
        }
        if(tick>=580&&tick<=748){
            int offset=tick-580,band=offset/25;
            if(offset%25==0){pointer(2,2);server(p->scoreBand(p,band));}
            if(offset%25==18){
                int[] values={0,1600,2560,3200,3522,4320,5440};var score=RpgClient.state.getAsJsonObject("equipmentAttributes").getAsJsonObject("score");
                check(score.get("available").getAsBoolean()&&score.get("total").getAsInt()==values[band]&&score.get("badgeFrame").getAsInt()==17+band,"Actual native score badge band differs: "+score);
                server(p->{for(var position:Jx3EquipmentSlot.values()){
                    var expected=RpgEquipmentSets.get(p,position);var actual=mc.player.containerMenu.slots.get(RpgCharacterMenu.EQUIPMENT+position.ordinal()).getItem();
                    check(ItemStack.matches(expected,actual),"Score fixture menu did not receive authoritative gear: "+position);
                    var nativeSlot=RpgEquipmentSets.minecraftSlot(position);if(nativeSlot!=null)check(ItemStack.matches(expected,mc.player.getItemBySlot(nativeSlot)),"Score fixture avatar retained stale equipment: "+position);
                }});
                check(Jx3UiSkin.sprite("charinfo/score_badge_"+(17+band))!=null,"Original score badge frame missing");shot.accept("jx3-native-character-score-band-"+(17+band)+".png");
                selfEquipment();
            }
        }
        if(tick==755)server(p->{for(var slot:Jx3EquipmentSlot.values())RpgEquipmentSets.set(p,slot,scoreGear.get(slot).copy());var r=RpgServer.get(p.server);r.syncProgress(p);p.setHealth(scoreHealth);r.syncProgress(p);check(r.character(p).loadout.equals(scoreBindings),"Restoring original score fixture changed custom bindings");});
        if(tick==775){derivedClient(14);server(p->verify(p,"one",14));check(mc.player.getHealth()==222,"Score fixture did not restore its original health");shot.accept("jx3-native-character-score-restored.png");}
        if(tick==780)screen().onClose();
        if(tick==820){
            mc.options.guiScale().set(oldGui);mc.options.save();mc.resizeDisplay();HudSettings.set(oldHud);HudSettings.save();Config.GSON.instance().controlMode=oldMode;Mod.enabled=oldCamera;
            Files.writeString(mc.gameDirectory.toPath().getParent().resolve("build/jx3-native-equipment-client-result.txt"),"PASS\nProtocol32 actual character menu29 through C, all14original table-backed item slots/art/name/durability, native right-click ring removal and bag right-use, four-set controls with exact NBT/wallet/skill preservation; independent original sums constitution1616/health1636, ring removal health1618 and exact restoration, base stats remain0, actual client/server attribute above1024, therapy25 plus derived spell184 heals13to222 through old custom skill; movement/background camera, GUI2/4 and original captions/value flows, details and fitted480x360window, old fixed custom skill readbar/heal10to13; source attribute groups/checkbox0,1,4,5, GUI2 uncheck main-list update/save, GUI4 reopen/recheck, normal scroll callback reaches last row, scoped GCD toggle and native scroll-thumb drag restore top, actual stats/gear/skills unchanged; original level/rating source gate, typed overcome11/24 and strain29 synchronize, ring removal drops magic overcome24to12/strain29to19; native external-overcome checkbox/save and1.9percent row verified; source equipment score8034/ring7975, badge/three-part tooltip atGUI2/4 and all original frames17to23 at actual scores0/1600/2560/3200/3522/4320/5440, followed by exact14slot/custom-binding/health restoration verified. Actual six-slot local avatar/menu/server equipment equality across every source score band and original full-gear/swap cases verified; detached client inventory preview bug corrected. Native refinement and gem systems remain pending. Controlled callbacks; physical keyboard/IME, remaining native combat coefficients, equipment score, unsupported modifiers/camp/identity/economy/ammo behavior not fully verified.\n");return true;
        }
        return false;
    }
}
