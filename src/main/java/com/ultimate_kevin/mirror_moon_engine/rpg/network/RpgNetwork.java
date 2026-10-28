package com.ultimate_kevin.mirror_moon_engine.rpg.network;

import com.ultimate_kevin.mirror_moon_engine.MirrorMoonEngine;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillCodec;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgServer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.*;
import net.minecraftforge.network.simple.SimpleChannel;

/** All gameplay requests run on the server thread and carry intent, never damage results. */
public final class RpgNetwork {
    private static final String PROTOCOL="58";
    public static String protocolVersion(){return PROTOCOL;}
    private static final int SYNC_JSON_LIMIT=256*1024;
    public static final SimpleChannel CHANNEL=NetworkRegistry.newSimpleChannel(
            new ResourceLocation(MirrorMoonEngine.MOD_ID,"rpg"),()->PROTOCOL,
            s->PROTOCOL.equals(s)||NetworkRegistry.ABSENT.equals(s)||NetworkRegistry.ACCEPTVANILLA.equals(s),
            s->PROTOCOL.equals(s)||NetworkRegistry.ABSENT.equals(s)||NetworkRegistry.ACCEPTVANILLA.equals(s));
    public enum GroundIntent { SKILL_DEFAULT, MOUSE_POINT, TARGET_FEET }
    public record Cast(int slot,int target,double x,double y,double z,GroundIntent groundIntent) {
        public Cast(int slot,int target,double x,double y,double z){this(slot,target,x,y,z,GroundIntent.SKILL_DEFAULT);}
    }
    public record Equip(int slot,String skill) {}
    public record Publish(int expectedRevision,String json) {}
    public record DeleteSkill(String id,int expectedRevision) {}
    public record RequestLibrary() {}
    public record OpenCharacter() {}
    public record OpenDesktop(int windows) {}
    public record OpenCrafting(int profession) {}
    public record BindLifeCraft(int slot, int profession) {}
    public record WorldMarkCast(int index,String party,long revision,double x,double y,double z) {}
    public record MapFlagAction(com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgMapFlags.Action action,
                                java.util.UUID id,int type,String name,String dimension,double x,double z,
                                long flagsRevision,String party,long partyRevision) {}
    public record MapGuideAction(com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgMapFlags.GuideAction action,
                                 java.util.UUID id,String dimension,long flagsRevision,String party,long partyRevision) {}
    public record OpenRefining(com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3EquipmentSlot position) {}
    public record RefineMaterial(int address,int count,int fingerprint) {}
    public record RefineExtract(int menu,com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3EquipmentSlot position,long revision) {}
    public record SocketMaterial(int socket,int address,int fingerprint) {}
    public record ColoredMount(int menu,long revision,int plan,int address,int fingerprint) {}
    public record ColoredBind(int menu,long revision,int binding,int table,int item,int plan,int address,int fingerprint,
                              com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3EquipmentSlot position) {}
    public record ColoredBindHeld(int menu,long revision,int binding,int address,int fingerprint) {}
    public record SocketAttempt(int menu,com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3EquipmentSlot position,long revision,java.util.List<SocketMaterial> materials){
        public SocketAttempt{materials=java.util.List.copyOf(materials);if(materials.size()>3)throw new IllegalArgumentException("熔嵌材料过多");}
    }
    private static java.util.List<SocketMaterial> readSocketMaterials(FriendlyByteBuf b){
        int size=b.readVarInt();if(size<0||size>3)throw new IllegalArgumentException("熔嵌材料数量无效");
        var result=new java.util.ArrayList<SocketMaterial>(size);for(int i=0;i<size;i++)result.add(new SocketMaterial(b.readVarInt(),b.readVarInt(),b.readInt()));return result;
    }
    public record RefineAttempt(int menu,com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3EquipmentSlot position,long revision,java.util.List<RefineMaterial> materials){
        public RefineAttempt{materials=java.util.List.copyOf(materials);if(materials.size()>128)throw new IllegalArgumentException("精炼材料过多");}
    }
    private static java.util.List<RefineMaterial> readRefineMaterials(FriendlyByteBuf buffer){
        int size=buffer.readVarInt();if(size<0||size>128)throw new IllegalArgumentException("精炼材料数量无效");
        var result=new java.util.ArrayList<RefineMaterial>(size);for(int i=0;i<size;i++)result.add(new RefineMaterial(buffer.readVarInt(),buffer.readVarInt(),buffer.readInt()));return result;
    }
    public record PartyAction(com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgParties.Action action,
                              java.util.UUID target,String party,long revision,java.util.UUID invitation,int group) {}
    public record CancelCast() {}
    public record CancelBuff(String key) {}
    public record RecipePreview(java.util.UUID request,String skill){
        public RecipePreview{if(request==null||!com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillKungfu.identifier(skill))throw new IllegalArgumentException("秘籍预览请求无效");}
    }
    public record Sync(String kind,String json) {}
    public record AssetChunk(String id,int part,int total,byte[] bytes) {}
    public record AssetRequest(String id) {}
    public record AssetData(String id,int part,int total,byte[] bytes) {}
    public record RulesChange(int revision,String json) {}
    public record Watch(int target,int focus) {}
    public record NpcEquip(int entity,String skill,boolean clear) {}
    public record Swap(int from,int to) {}
    public record Learn(String skill,boolean select) {}
    public record ActivateKungfu(String skill,String expected,int revision) {}
    public record BindKungfuPage(String skill,int expected,int page,int revision) {}
    public record CombatPresetSave(int slot,long expected,com.ultimate_kevin.mirror_moon_engine.rpg.model.CombatPreset preset,int heartRevision) {}
    public record EquipmentSet(int target,int expected,long revision) {}
    public record CombatPresetApply(int slot,long expected,String expectedHeart,int heartRevision,long equipmentRevision) {}
    public record TalentPlan(int number,boolean save) {}
    public record TalentPlanPreview(java.util.UUID request,String heart,int number){
        public TalentPlanPreview{
            if(request==null||heart==null||!heart.isEmpty()&&!com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillKungfu.identifier(heart)||number<1||number>5)
                throw new IllegalArgumentException("奇穴预览请求无效");
        }
    }
    public record MixedTalents(String pool,java.util.List<String> expected,java.util.List<String> chosen){
        public MixedTalents{expected=java.util.List.copyOf(expected);chosen=java.util.List.copyOf(chosen);}
    }
    private static java.util.List<String> readTalents(FriendlyByteBuf b){int count=b.readVarInt();if(count<0||count>3)throw new IllegalArgumentException("混选数量无效");var ids=new java.util.ArrayList<String>();for(int i=0;i<count;i++)ids.add(b.readUtf(96));return ids;}
    private static void writeTalents(FriendlyByteBuf b,java.util.List<String> ids){if(ids.size()>3)throw new IllegalArgumentException("混选数量无效");b.writeVarInt(ids.size());for(String id:ids)b.writeUtf(id,96);}
    public record InventoryAction(String action,int slot) {}
    public record CraftAction(int menu, int action, String recipe, int amount) {}
    public record InventoryContextUse(int menu,int slot,int fingerprint) {}
    public record Lightfoot(int action,float yaw,float pitch) {}
    public record MapPing(double x,double z) {}
    public record OpenBackpack() {}
    public record InventorySplit(int menu,int slot,int amount,int fingerprint) {}
    public record ShopAction(int menu,int revision,int action,int index,int amount,int fingerprint) {}
    public record InventoryLocks(java.util.List<Integer> expected,java.util.List<Integer> replacement) {
        public InventoryLocks {expected=java.util.List.copyOf(expected);replacement=java.util.List.copyOf(replacement);}
    }
    private static java.util.List<Integer> readLocks(FriendlyByteBuf buffer) {
        int size=buffer.readVarInt();
        if(size<0||size>com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgBagStorage.ITEM_SLOTS)throw new IllegalArgumentException("锁定格子数量无效");
        var values=new java.util.ArrayList<Integer>(size);for(int i=0;i<size;i++)values.add(buffer.readVarInt());return values;
    }
    private static void writeLocks(FriendlyByteBuf buffer,java.util.List<Integer> values) {
        if(values.size()>com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgBagStorage.ITEM_SLOTS)throw new IllegalArgumentException("锁定格子数量无效");
        buffer.writeVarInt(values.size());for(int value:values)buffer.writeVarInt(value);
    }
    private RpgNetwork() {}
    private static void coloredResult(ServerPlayer player,int menu,com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgColoredStones.Result result){
        var runtime=RpgServer.get(player.server);
        send(player,"refine_result",java.util.Map.of("menu",menu,"accepted",result.accepted(),"success",result.accepted(),
                "revision",runtime.character(player).coloredStones.revision,"message",result.message(),"kind","colored"));runtime.result(player,result.accepted(),result.message());
    }
    public static void register() {
        CHANNEL.messageBuilder(MapGuideAction.class,48,NetworkDirection.PLAY_TO_SERVER)
                .encoder((p,b)->{b.writeEnum(p.action());b.writeUUID(p.id());b.writeUtf(p.dimension(),256);b.writeVarLong(p.flagsRevision());b.writeUtf(p.party(),32);b.writeVarLong(p.partyRevision());})
                .decoder(b->new MapGuideAction(b.readEnum(com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgMapFlags.GuideAction.class),b.readUUID(),b.readUtf(256),b.readVarLong(),b.readUtf(32),b.readVarLong()))
                .consumerMainThread((p,c)->{var player=c.get().getSender();if(player!=null){var r=RpgServer.get(player.server);r.mapFlags.guideRequest(r,player,p);}}).add();
        CHANNEL.messageBuilder(MapFlagAction.class,47,NetworkDirection.PLAY_TO_SERVER)
                .encoder((p,b)->{b.writeEnum(p.action());b.writeUUID(p.id());b.writeVarInt(p.type());b.writeUtf(p.name(),6);b.writeUtf(p.dimension(),256);b.writeDouble(p.x());b.writeDouble(p.z());b.writeVarLong(p.flagsRevision());b.writeUtf(p.party(),32);b.writeVarLong(p.partyRevision());})
                .decoder(b->new MapFlagAction(b.readEnum(com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgMapFlags.Action.class),b.readUUID(),b.readVarInt(),b.readUtf(6),b.readUtf(256),b.readDouble(),b.readDouble(),b.readVarLong(),b.readUtf(32),b.readVarLong()))
                .consumerMainThread((p,c)->{var player=c.get().getSender();if(player!=null){var r=RpgServer.get(player.server);r.mapFlags.request(r,player,p);}}).add();
        CHANNEL.messageBuilder(WorldMarkCast.class,46,NetworkDirection.PLAY_TO_SERVER)
                .encoder((p,b)->{b.writeVarInt(p.index());b.writeUtf(p.party(),32);b.writeVarLong(p.revision());b.writeDouble(p.x());b.writeDouble(p.y());b.writeDouble(p.z());})
                .decoder(b->new WorldMarkCast(b.readVarInt(),b.readUtf(32),b.readVarLong(),b.readDouble(),b.readDouble(),b.readDouble()))
                .consumerMainThread((p,c)->{var player=c.get().getSender();if(player!=null)RpgServer.get(player.server).worldMark(player,p);}).add();
        CHANNEL.messageBuilder(OpenDesktop.class,45,NetworkDirection.PLAY_TO_SERVER)
                .encoder((p,b)->b.writeVarInt(p.windows())).decoder(b->new OpenDesktop(b.readVarInt()))
                .consumerMainThread((p,c)->{var player=c.get().getSender();if(player!=null)RpgServer.get(player.server).openDesktop(player,p.windows());}).add();
        // Keep the existing identifiers; recipes add intents 43/44 under protocol 41.
        CHANNEL.messageBuilder(com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillRecipeChange.class,43,NetworkDirection.PLAY_TO_SERVER)
                .encoder((p,b)->{b.writeUUID(p.request());b.writeUtf(p.skill(),96);b.writeUtf(p.recipe(),48);b.writeEnum(p.action());b.writeVarInt(p.definitionRevision());b.writeVarLong(p.stateRevision());b.writeVarLong(p.cost());})
                .decoder(b->new com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillRecipeChange(b.readUUID(),b.readUtf(96),b.readUtf(48),b.readEnum(com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillRecipeChange.Action.class),b.readVarInt(),b.readVarLong(),b.readVarLong()))
                .consumerMainThread((p,c)->{var player=c.get().getSender();if(player!=null)RpgServer.get(player.server).changeRecipe(player,p);}).add();
        CHANNEL.messageBuilder(RecipePreview.class,44,NetworkDirection.PLAY_TO_SERVER)
                .encoder((p,b)->{b.writeUUID(p.request());b.writeUtf(p.skill(),96);}).decoder(b->new RecipePreview(b.readUUID(),b.readUtf(96)))
                .consumerMainThread((p,c)->{var player=c.get().getSender();if(player!=null)RpgServer.get(player.server).previewRecipes(player,p.request(),p.skill());}).add();
        CHANNEL.messageBuilder(CancelBuff.class,42,NetworkDirection.PLAY_TO_SERVER)
                .encoder((p,b)->b.writeUtf(p.key,128)).decoder(b->new CancelBuff(b.readUtf(128)))
                .consumerMainThread((p,c)->{var sender=c.get().getSender();if(sender!=null)RpgServer.get(sender.server).cancelBuff(sender,p.key);}).add();
        CHANNEL.messageBuilder(com.ultimate_kevin.mirror_moon_engine.rpg.model.TalentPlanChange.class,40,NetworkDirection.PLAY_TO_SERVER)
                .encoder((p,b)->TalentPlanChangeCodec.write(b,p)).decoder(TalentPlanChangeCodec::read)
                .consumerMainThread((p,c)->{var sender=c.get().getSender();if(sender!=null)RpgServer.get(sender.server).enableTalentPlan(sender,p);}).add();
        CHANNEL.messageBuilder(TalentPlanPreview.class,41,NetworkDirection.PLAY_TO_SERVER)
                .encoder((p,b)->{b.writeUUID(p.request);b.writeUtf(p.heart,96);b.writeVarInt(p.number);})
                .decoder(b->new TalentPlanPreview(b.readUUID(),b.readUtf(96),b.readVarInt()))
                .consumerMainThread((p,c)->{var sender=c.get().getSender();if(sender!=null)RpgServer.get(sender.server).previewTalentPlan(sender,p);}).add();
        CHANNEL.messageBuilder(com.ultimate_kevin.mirror_moon_engine.rpg.model.TalentRecommendation.class,39,NetworkDirection.PLAY_TO_SERVER)
                .encoder((p,b)->TalentRecommendationCodec.write(b,p)).decoder(TalentRecommendationCodec::read)
                .consumerMainThread((p,c)->{var sender=c.get().getSender();if(sender!=null)RpgServer.get(sender.server).recommendTalents(sender,p);}).add();
        CHANNEL.messageBuilder(ColoredBindHeld.class,38,NetworkDirection.PLAY_TO_SERVER)
                .encoder((p,b)->{b.writeVarInt(p.menu);b.writeLong(p.revision);b.writeVarInt(p.binding);b.writeVarInt(p.address);b.writeInt(p.fingerprint);})
                .decoder(b->new ColoredBindHeld(b.readVarInt(),b.readLong(),b.readVarInt(),b.readVarInt(),b.readInt()))
                .consumerMainThread((p,c)->{var sender=c.get().getSender();if(sender!=null){var r=RpgServer.get(sender.server);var result=com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgColoredStones.bindHeld(r,sender,p);coloredResult(sender,p.menu,result);}}).add();
        CHANNEL.messageBuilder(ColoredMount.class,36,NetworkDirection.PLAY_TO_SERVER)
                .encoder((p,b)->{b.writeVarInt(p.menu);b.writeLong(p.revision);b.writeVarInt(p.plan);b.writeVarInt(p.address);b.writeInt(p.fingerprint);})
                .decoder(b->new ColoredMount(b.readVarInt(),b.readLong(),b.readVarInt(),b.readVarInt(),b.readInt()))
                .consumerMainThread((p,c)->{var sender=c.get().getSender();if(sender!=null){var r=RpgServer.get(sender.server);var result=com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgColoredStones.mount(r,sender,p);coloredResult(sender,p.menu,result);}}).add();
        CHANNEL.messageBuilder(ColoredBind.class,37,NetworkDirection.PLAY_TO_SERVER)
                .encoder((p,b)->{b.writeVarInt(p.menu);b.writeLong(p.revision);b.writeVarInt(p.binding);b.writeVarInt(p.table);b.writeVarInt(p.item);b.writeVarInt(p.plan);b.writeVarInt(p.address);b.writeInt(p.fingerprint);b.writeEnum(p.position);})
                .decoder(b->new ColoredBind(b.readVarInt(),b.readLong(),b.readVarInt(),b.readVarInt(),b.readVarInt(),b.readVarInt(),b.readVarInt(),b.readInt(),b.readEnum(com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3EquipmentSlot.class)))
                .consumerMainThread((p,c)->{var sender=c.get().getSender();if(sender!=null){var r=RpgServer.get(sender.server);var result=com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgColoredStones.bind(r,sender,p);coloredResult(sender,p.menu,result);}}).add();
        CHANNEL.messageBuilder(SocketAttempt.class,35,NetworkDirection.PLAY_TO_SERVER)
                .encoder((p,b)->{b.writeVarInt(p.menu);b.writeEnum(p.position);b.writeLong(p.revision);b.writeVarInt(p.materials.size());for(var source:p.materials){b.writeVarInt(source.socket);b.writeVarInt(source.address);b.writeInt(source.fingerprint);}})
                .decoder(b->new SocketAttempt(b.readVarInt(),b.readEnum(com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3EquipmentSlot.class),b.readLong(),readSocketMaterials(b)))
                .consumerMainThread((p,c)->{var sender=c.get().getSender();if(sender!=null){var runtime=RpgServer.get(sender.server);var result=com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgSocketing.attempt(runtime,sender,p);RpgNetwork.send(sender,"refine_result",java.util.Map.of("menu",p.menu,"accepted",result.accepted(),"success",result.accepted(),"revision",runtime.character(sender).sockets.revision,"message",result.message()));runtime.result(sender,result.accepted(),result.message());}}).add();
        CHANNEL.messageBuilder(RefineExtract.class,34,NetworkDirection.PLAY_TO_SERVER)
                .encoder((p,b)->{b.writeVarInt(p.menu);b.writeEnum(p.position);b.writeLong(p.revision);})
                .decoder(b->new RefineExtract(b.readVarInt(),b.readEnum(com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3EquipmentSlot.class),b.readLong()))
                .consumerMainThread((p,c)->{var sender=c.get().getSender();if(sender!=null){var runtime=RpgServer.get(sender.server);var result=com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgRefining.extract(runtime,sender,p);RpgNetwork.send(sender,"refine_result",java.util.Map.of("menu",p.menu,"accepted",result.accepted(),"success",result.accepted(),"revision",runtime.character(sender).refining.revision,"message",result.message()));runtime.result(sender,result.accepted(),result.message());}}).add();
        CHANNEL.messageBuilder(OpenRefining.class,32,NetworkDirection.PLAY_TO_SERVER)
                .encoder((p,b)->b.writeEnum(p.position)).decoder(b->new OpenRefining(b.readEnum(com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3EquipmentSlot.class)))
                .consumerMainThread((p,c)->{var sender=c.get().getSender();if(sender!=null)com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgRefining.open(RpgServer.get(sender.server),sender,p.position);}).add();
        CHANNEL.messageBuilder(RefineAttempt.class,33,NetworkDirection.PLAY_TO_SERVER)
                .encoder((p,b)->{b.writeVarInt(p.menu);b.writeEnum(p.position);b.writeLong(p.revision);b.writeVarInt(p.materials.size());for(var source:p.materials){b.writeVarInt(source.address);b.writeVarInt(source.count);b.writeInt(source.fingerprint);}})
                .decoder(b->new RefineAttempt(b.readVarInt(),b.readEnum(com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3EquipmentSlot.class),b.readLong(),readRefineMaterials(b)))
                .consumerMainThread((p,c)->{var sender=c.get().getSender();if(sender!=null){var runtime=RpgServer.get(sender.server);var result=com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgRefining.attempt(runtime,sender,p);RpgNetwork.send(sender,"refine_result",java.util.Map.of("menu",p.menu,"accepted",result.accepted(),"success",result.success(),"revision",runtime.character(sender).refining.revision,"message",result.message()));runtime.result(sender,result.accepted()&&result.success(),result.message());}}).add();
        CHANNEL.messageBuilder(InventoryContextUse.class,31,NetworkDirection.PLAY_TO_SERVER)
                .encoder((p,b)->{b.writeVarInt(p.menu);b.writeVarInt(p.slot);b.writeInt(p.fingerprint);})
                .decoder(b->new InventoryContextUse(b.readVarInt(),b.readVarInt(),b.readInt()))
                .consumerMainThread((p,c)->{var sender=c.get().getSender();if(sender!=null)RpgServer.get(sender.server).inventoryContextUse(sender,p);}).add();
        CHANNEL.messageBuilder(PartyAction.class,30,NetworkDirection.PLAY_TO_SERVER)
                .encoder((p,b)->{b.writeEnum(p.action);b.writeUUID(p.target);b.writeUtf(p.party,16);b.writeLong(p.revision);b.writeUUID(p.invitation);b.writeVarInt(p.group);})
                .decoder(b->new PartyAction(b.readEnum(com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgParties.Action.class),b.readUUID(),b.readUtf(16),b.readLong(),b.readUUID(),b.readVarInt()))
                .consumerMainThread((p,c)->{var sender=c.get().getSender();if(sender!=null){var runtime=RpgServer.get(sender.server);runtime.parties.request(runtime,sender,p);}}).add();
        CHANNEL.messageBuilder(OpenCharacter.class,29,NetworkDirection.PLAY_TO_SERVER)
                .encoder((p,b)->{}).decoder(b->new OpenCharacter())
                .consumerMainThread((p,c)->{var sender=c.get().getSender();if(sender!=null)RpgServer.get(sender.server).openCharacter(sender);}).add();
        CHANNEL.messageBuilder(CombatPresetSave.class,26,NetworkDirection.PLAY_TO_SERVER)
                .encoder((p,b)->{b.writeVarInt(p.slot);b.writeLong(p.expected);b.writeUtf(p.preset.heart(),96);b.writeVarInt(p.preset.equipment());b.writeVarInt(p.preset.talent());b.writeVarInt(p.preset.page());b.writeVarInt(p.preset.name());b.writeVarInt(p.heartRevision);})
                .decoder(b->new CombatPresetSave(b.readVarInt(),b.readLong(),new com.ultimate_kevin.mirror_moon_engine.rpg.model.CombatPreset(b.readUtf(96),b.readVarInt(),b.readVarInt(),b.readVarInt(),b.readVarInt()),b.readVarInt()))
                .consumerMainThread((p,c)->{var sender=c.get().getSender();if(sender!=null)RpgServer.get(sender.server).saveCombatPreset(sender,p.slot,p.expected,p.preset,p.heartRevision);}).add();
        CHANNEL.messageBuilder(EquipmentSet.class,27,NetworkDirection.PLAY_TO_SERVER)
                .encoder((p,b)->{b.writeVarInt(p.target);b.writeVarInt(p.expected);b.writeLong(p.revision);})
                .decoder(b->new EquipmentSet(b.readVarInt(),b.readVarInt(),b.readLong()))
                .consumerMainThread((p,c)->{var sender=c.get().getSender();if(sender!=null)RpgServer.get(sender.server).equipmentSet(sender,p.target,p.expected,p.revision);}).add();
        CHANNEL.messageBuilder(CombatPresetApply.class,28,NetworkDirection.PLAY_TO_SERVER)
                .encoder((p,b)->{b.writeVarInt(p.slot);b.writeLong(p.expected);b.writeUtf(p.expectedHeart,96);b.writeVarInt(p.heartRevision);b.writeLong(p.equipmentRevision);})
                .decoder(b->new CombatPresetApply(b.readVarInt(),b.readLong(),b.readUtf(96),b.readVarInt(),b.readLong()))
                .consumerMainThread((p,c)->{var sender=c.get().getSender();if(sender!=null)RpgServer.get(sender.server).applyCombatPreset(sender,p.slot,p.expected,p.expectedHeart,p.heartRevision,p.equipmentRevision);}).add();
        CHANNEL.messageBuilder(BindKungfuPage.class,25,NetworkDirection.PLAY_TO_SERVER)
                .encoder((p,b)->{b.writeUtf(p.skill,96);b.writeVarInt(p.expected);b.writeVarInt(p.page);b.writeVarInt(p.revision);})
                .decoder(b->new BindKungfuPage(b.readUtf(96),b.readVarInt(),b.readVarInt(),b.readVarInt()))
                .consumerMainThread((p,c)->{var sender=c.get().getSender();if(sender!=null)RpgServer.get(sender.server).bindKungfuPage(sender,p);}).add();
        CHANNEL.messageBuilder(ActivateKungfu.class,24,NetworkDirection.PLAY_TO_SERVER)
                .encoder((p,b)->{b.writeUtf(p.skill,96);b.writeUtf(p.expected,96);b.writeVarInt(p.revision);})
                .decoder(b->new ActivateKungfu(b.readUtf(96),b.readUtf(96),b.readVarInt()))
                .consumerMainThread((p,c)->{var sender=c.get().getSender();if(sender!=null)RpgServer.get(sender.server).activateKungfu(sender,p);}).add();
        CHANNEL.messageBuilder(ShopAction.class,23,NetworkDirection.PLAY_TO_SERVER)
                .encoder((p,b)->{b.writeVarInt(p.menu);b.writeVarInt(p.revision);b.writeVarInt(p.action);b.writeVarInt(p.index);b.writeVarInt(p.amount);b.writeInt(p.fingerprint);})
                .decoder(b->new ShopAction(b.readVarInt(),b.readVarInt(),b.readVarInt(),b.readVarInt(),b.readVarInt(),b.readInt()))
                .consumerMainThread((p,c)->{var sender=c.get().getSender();if(sender!=null)RpgServer.get(sender.server).shops.request(sender,p.menu,p.revision,p.action,p.index,p.amount,p.fingerprint);}).add();
        CHANNEL.messageBuilder(MixedTalents.class,22,NetworkDirection.PLAY_TO_SERVER)
                .encoder((p,b)->{b.writeUtf(p.pool,60);writeTalents(b,p.expected);writeTalents(b,p.chosen);})
                .decoder(b->new MixedTalents(b.readUtf(60),readTalents(b),readTalents(b)))
                .consumerMainThread((p,c)->{var sender=c.get().getSender();if(sender!=null)RpgServer.get(sender.server).mixedTalents(sender,p);}).add();
        CHANNEL.messageBuilder(InventorySplit.class,21,NetworkDirection.PLAY_TO_SERVER)
                .encoder((p,b)->{b.writeVarInt(p.menu);b.writeVarInt(p.slot);b.writeVarInt(p.amount);b.writeInt(p.fingerprint);})
                .decoder(b->new InventorySplit(b.readVarInt(),b.readVarInt(),b.readVarInt(),b.readInt()))
                .consumerMainThread((p,c)->{var sender=c.get().getSender();if(sender!=null)RpgServer.get(sender.server).inventorySplit(sender,p);}).add();
        CHANNEL.messageBuilder(InventoryLocks.class,20,NetworkDirection.PLAY_TO_SERVER)
                .encoder((p,b)->{writeLocks(b,p.expected);writeLocks(b,p.replacement);}).decoder(b->new InventoryLocks(readLocks(b),readLocks(b)))
                .consumerMainThread((p,c)->{var sender=c.get().getSender();if(sender!=null)RpgServer.get(sender.server).inventoryLocks(sender,p);}).add();
        CHANNEL.messageBuilder(OpenBackpack.class,19,NetworkDirection.PLAY_TO_SERVER)
                .encoder((p,b)->{}).decoder(b->new OpenBackpack())
                .consumerMainThread((p,c)->{var sender=c.get().getSender();if(sender!=null)RpgServer.get(sender.server).openBackpack(sender);}).add();
        CHANNEL.messageBuilder(MapPing.class,18,NetworkDirection.PLAY_TO_SERVER)
                .encoder((p,b)->{b.writeDouble(p.x);b.writeDouble(p.z);}).decoder(b->new MapPing(b.readDouble(),b.readDouble()))
                .consumerMainThread((p,c)->{var sender=c.get().getSender();if(sender!=null)RpgServer.get(sender.server).mapPing(sender,p.x,p.z);}).add();
        CHANNEL.messageBuilder(Cast.class,0,NetworkDirection.PLAY_TO_SERVER)
                .encoder((p,b)->{b.writeVarInt(p.slot);b.writeInt(p.target);b.writeDouble(p.x);b.writeDouble(p.y);b.writeDouble(p.z);b.writeEnum(p.groundIntent);})
                .decoder(b->new Cast(b.readVarInt(),b.readInt(),b.readDouble(),b.readDouble(),b.readDouble(),b.readEnum(GroundIntent.class)))
                .consumerMainThread((p,c)->{var s=c.get().getSender();if(s!=null) RpgServer.get(s.server).cast(s,p);}).add();
        CHANNEL.messageBuilder(Equip.class,1,NetworkDirection.PLAY_TO_SERVER)
                .encoder((p,b)->{b.writeVarInt(p.slot);b.writeUtf(p.skill,100);})
                .decoder(b->new Equip(b.readVarInt(),b.readUtf(100)))
                .consumerMainThread((p,c)->{var s=c.get().getSender();if(s!=null) RpgServer.get(s.server).equip(s,p);}).add();
        CHANNEL.messageBuilder(Publish.class,2,NetworkDirection.PLAY_TO_SERVER)
                .encoder((p,b)->{b.writeInt(p.expectedRevision);b.writeByteArray(PacketJson.pack(p.json));})
                .decoder(b->new Publish(b.readInt(),PacketJson.unpack(b.readByteArray(PacketJson.MAX_WIRE))))
                .consumerMainThread((p,c)->{var s=c.get().getSender();if(s!=null) RpgServer.get(s.server).publish(s,p);}).add();
        CHANNEL.messageBuilder(RequestLibrary.class,3,NetworkDirection.PLAY_TO_SERVER)
                .encoder((p,b)->{}).decoder(b->new RequestLibrary())
                .consumerMainThread((p,c)->{var s=c.get().getSender();if(s!=null) RpgServer.get(s.server).sendLibrary(s);}).add();
        CHANNEL.messageBuilder(CancelCast.class,4,NetworkDirection.PLAY_TO_SERVER)
                .encoder((p,b)->{}).decoder(b->new CancelCast())
                .consumerMainThread((p,c)->{var s=c.get().getSender();if(s!=null) RpgServer.get(s.server).cancel(s,"已取消施法");}).add();
        CHANNEL.messageBuilder(Sync.class,5,NetworkDirection.PLAY_TO_CLIENT)
                .encoder((p,b)->{b.writeUtf(p.kind,32);b.writeUtf(p.json,SYNC_JSON_LIMIT);})
                .decoder(b->new Sync(b.readUtf(32),b.readUtf(SYNC_JSON_LIMIT)))
                .consumerMainThread((p,c)->DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                        ()->()->com.ultimate_kevin.mirror_moon_engine.rpg.client.RpgClient.receive(p))).add();
        CHANNEL.messageBuilder(AssetChunk.class,6,NetworkDirection.PLAY_TO_SERVER)
                .encoder((p,b)->{b.writeUtf(p.id,64);b.writeVarInt(p.part);b.writeVarInt(p.total);b.writeByteArray(p.bytes);})
                .decoder(b->new AssetChunk(b.readUtf(64),b.readVarInt(),b.readVarInt(),b.readByteArray(com.ultimate_kevin.mirror_moon_engine.rpg.asset.AssetBundle.CHUNK_BYTES)))
                .consumerMainThread((p,c)->{var s=c.get().getSender();if(s!=null)RpgServer.get(s.server).assets.upload(s,p);}).add();
        CHANNEL.messageBuilder(AssetRequest.class,7,NetworkDirection.PLAY_TO_SERVER)
                .encoder((p,b)->b.writeUtf(p.id,64)).decoder(b->new AssetRequest(b.readUtf(64)))
                .consumerMainThread((p,c)->{var s=c.get().getSender();if(s!=null)RpgServer.get(s.server).assets.request(s,p.id);}).add();
        CHANNEL.messageBuilder(AssetData.class,8,NetworkDirection.PLAY_TO_CLIENT)
                .encoder((p,b)->{b.writeUtf(p.id,64);b.writeVarInt(p.part);b.writeVarInt(p.total);b.writeByteArray(p.bytes);})
                .decoder(b->new AssetData(b.readUtf(64),b.readVarInt(),b.readVarInt(),b.readByteArray(com.ultimate_kevin.mirror_moon_engine.rpg.asset.AssetBundle.CHUNK_BYTES)))
                .consumerMainThread((p,c)->DistExecutor.unsafeRunWhenOn(Dist.CLIENT,()->()->com.ultimate_kevin.mirror_moon_engine.rpg.client.ClientAssets.receive(p))).add();
        CHANNEL.messageBuilder(RulesChange.class,9,NetworkDirection.PLAY_TO_SERVER)
                .encoder((p,b)->{b.writeInt(p.revision);b.writeByteArray(PacketJson.pack(p.json));})
                .decoder(b->new RulesChange(b.readInt(),PacketJson.unpack(b.readByteArray(PacketJson.MAX_WIRE))))
                .consumerMainThread((p,c)->{var s=c.get().getSender();if(s!=null)RpgServer.get(s.server).publishRules(s,p);}).add();
        CHANNEL.messageBuilder(Watch.class,10,NetworkDirection.PLAY_TO_SERVER).encoder((p,b)->{b.writeInt(p.target);b.writeInt(p.focus);}).decoder(b->new Watch(b.readInt(),b.readInt())).consumerMainThread((p,c)->{var s=c.get().getSender();if(s!=null)RpgServer.get(s.server).watch(s,p.target,p.focus);}).add();
        CHANNEL.messageBuilder(NpcEquip.class,11,NetworkDirection.PLAY_TO_SERVER).encoder((p,b)->{b.writeInt(p.entity);b.writeUtf(p.skill,100);b.writeBoolean(p.clear);}).decoder(b->new NpcEquip(b.readInt(),b.readUtf(100),b.readBoolean())).consumerMainThread((p,c)->{var sender=c.get().getSender();if(sender!=null)RpgServer.get(sender.server).npcs.request(sender,p.entity,p.skill,p.clear);}).add();
        CHANNEL.messageBuilder(Swap.class,12,NetworkDirection.PLAY_TO_SERVER).encoder((p,b)->{b.writeVarInt(p.from);b.writeVarInt(p.to);}).decoder(b->new Swap(b.readVarInt(),b.readVarInt())).consumerMainThread((p,c)->{var sender=c.get().getSender();if(sender!=null)RpgServer.get(sender.server).swap(sender,p.from,p.to);}).add();
        CHANNEL.messageBuilder(Learn.class,13,NetworkDirection.PLAY_TO_SERVER).encoder((p,b)->{b.writeUtf(p.skill,100);b.writeBoolean(p.select);}).decoder(b->new Learn(b.readUtf(100),b.readBoolean())).consumerMainThread((p,c)->{var sender=c.get().getSender();if(sender!=null)RpgServer.get(sender.server).learn(sender,p.skill,p.select);}).add();
        CHANNEL.messageBuilder(TalentPlan.class,15,NetworkDirection.PLAY_TO_SERVER).encoder((p,b)->{b.writeVarInt(p.number);b.writeBoolean(p.save);}).decoder(b->new TalentPlan(b.readVarInt(),b.readBoolean())).consumerMainThread((p,c)->{var sender=c.get().getSender();if(sender!=null)RpgServer.get(sender.server).talentPlan(sender,p.number,p.save);}).add();
        CHANNEL.messageBuilder(BindLifeCraft.class,51,NetworkDirection.PLAY_TO_SERVER)
                .encoder((p,b)->{b.writeVarInt(p.slot());b.writeVarInt(p.profession());})
                .decoder(b->new BindLifeCraft(b.readVarInt(),b.readVarInt()))
                .consumerMainThread((p,c)->{var sender=c.get().getSender();if(sender!=null)RpgServer.get(sender.server).bindLifeCraft(sender,p.slot(),p.profession());}).add();
        CHANNEL.messageBuilder(OpenCrafting.class,50,NetworkDirection.PLAY_TO_SERVER)
                .encoder((p,b)->b.writeVarInt(p.profession())).decoder(b->new OpenCrafting(b.readVarInt()))
                .consumerMainThread((p,c)->{var sender=c.get().getSender();if(sender!=null)RpgServer.get(sender.server).openCrafting(sender,p.profession());}).add();
        CHANNEL.messageBuilder(CraftAction.class,49,NetworkDirection.PLAY_TO_SERVER)
                .encoder((p,b)->{b.writeVarInt(p.menu);b.writeVarInt(p.action);b.writeUtf(p.recipe,256);b.writeVarInt(p.amount);})
                .decoder(b->new CraftAction(b.readVarInt(),b.readVarInt(),b.readUtf(256),b.readVarInt()))
                .consumerMainThread((p,c)->{var sender=c.get().getSender();if(sender!=null
                        &&sender.containerMenu.containerId==p.menu
                        &&sender.containerMenu instanceof com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgCraftingMenu menu)
                    menu.action(sender,p.action,p.recipe,p.amount);}).add();
        CHANNEL.messageBuilder(InventoryAction.class,14,NetworkDirection.PLAY_TO_SERVER).encoder((p,b)->{b.writeUtf(p.action,12);b.writeVarInt(p.slot);}).decoder(b->new InventoryAction(b.readUtf(12),b.readVarInt())).consumerMainThread((p,c)->{var sender=c.get().getSender();if(sender!=null)RpgServer.get(sender.server).inventory(sender,p.action,p.slot);}).add();
        CHANNEL.messageBuilder(Lightfoot.class,16,NetworkDirection.PLAY_TO_SERVER).encoder((p,b)->{b.writeVarInt(p.action);b.writeFloat(p.yaw);b.writeFloat(p.pitch);}).decoder(b->new Lightfoot(b.readVarInt(),b.readFloat(),b.readFloat())).consumerMainThread((p,c)->{var sender=c.get().getSender();if(sender!=null)RpgServer.get(sender.server).lightfoot(sender,p);}).add();
        CHANNEL.messageBuilder(DeleteSkill.class,17,NetworkDirection.PLAY_TO_SERVER)
                .encoder((p,b)->{b.writeUtf(p.id,96);b.writeInt(p.expectedRevision);})
                .decoder(b->new DeleteSkill(b.readUtf(96),b.readInt()))
                .consumerMainThread((p,c)->{var sender=c.get().getSender();if(sender!=null)RpgServer.get(sender.server).deleteSkill(sender,p);}).add();
    }
    public static boolean available(ServerPlayer player) {
        return player.connection!=null&&player.connection.connection!=null&&player.connection.connection.channel()!=null
                &&CHANNEL.isRemotePresent(player.connection.connection);
    }
    public static void send(ServerPlayer player,String kind,Object object) {
        if(available(player)) CHANNEL.send(PacketDistributor.PLAYER.with(()->player),new Sync(kind,SkillCodec.GSON.toJson(object)));
    }
}
