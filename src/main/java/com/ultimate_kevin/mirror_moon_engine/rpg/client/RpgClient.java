package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.ultimate_kevin.mirror_moon_engine.MirrorMoonEngine;
import com.ultimate_kevin.mirror_moon_engine.client.CharacterFacing;
import com.ultimate_kevin.mirror_moon_engine.mod.Mod;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.world.phys.*;
import java.util.*;

/** Read-only mirror of server state; local drafts never authorize gameplay. */
public final class RpgClient {
    public static final Map<String,SkillDefinition> LIBRARY=new LinkedHashMap<>();
    public static final Map<String,Integer> REVISIONS=new HashMap<>();
    public static final Map<String,Integer> PUBLISH_ACK=new HashMap<>();
    public static final Map<String,Boolean> DELETE_ACK=new HashMap<>();
    public static long libraryChanges;
    public static RpgRules rules=new RpgRules();
    public static RuleDocument ruleDocument=new RuleDocument();
    public static int rulesRevision=1;
    public static int rulesAcknowledged;
    public static JsonObject state=new JsonObject();
    public static JsonObject refiningResult=new JsonObject();
    public static JsonObject talentResult=new JsonObject();
    public static JsonObject talentPlanView=new JsonObject();
    public static boolean editable,ready;
    public static long stateReceived;
    public static String message="";
    public static boolean messageSuccess;
    public static long messageUntil;
    public static int aimingSlot=-1;
    public static int focusId=-1;
    public static final Map<Integer,JsonObject> WATCHED=new HashMap<>();
    public static final List<JsonObject> PARTY=new ArrayList<>();
    public static long partyReceived;
    public static JsonObject partyState=new JsonObject();
    private static final Map<Integer,UUID> PROTECTED_MOUNTS=new HashMap<>();
    public static long watchedReceived;
    private RpgClient() {}
    public static boolean connected() {
        var c=Minecraft.getInstance().getConnection();return c!=null&&RpgNetwork.CHANNEL.isRemotePresent(c.getConnection());
    }
    public static boolean inCombat(){return state.has("combat")&&state.get("combat").getAsBoolean();}
    public static boolean protectedMount(net.minecraft.world.entity.Entity entity){
        if(!ready||entity==null)return false;
        var watched=WATCHED.get(entity.getId());
        return entity.getUUID().equals(PROTECTED_MOUNTS.get(entity.getId()))
                ||state.has("protectedVehicle")&&state.get("protectedVehicle").getAsInt()==entity.getId()
                ||watched!=null&&watched.has("protectedMount")&&watched.get("protectedMount").getAsBoolean();
    }
    public static void forgetMount(int entity){PROTECTED_MOUNTS.remove(entity);}
    public static JsonObject recipeView=new JsonObject();
    public static void receive(RpgNetwork.Sync packet) {
        var json=JsonParser.parseString(packet.json()).getAsJsonObject();
        switch(packet.kind()) {
            case "recipe_view" -> recipeView=json;
            case "refine_result" -> refiningResult=json;
            case "talent_result" -> talentResult=json;
            case "talent_plan_view" -> talentPlanView=json;
            case "library_start" -> { recipeView=new JsonObject(); talentPlanView=new JsonObject();LIBRARY.clear();REVISIONS.clear();ready=false;libraryChanges++;editable=json.get("editable").getAsBoolean();rules=SkillCodec.GSON.fromJson(json.get("rules"),RpgRules.class);ruleDocument=RuleDocument.decode(json.get("ruleDocument").toString());rulesRevision=json.get("rulesRevision").getAsInt(); }
            case "skill" -> { var skill=SkillCodec.decode(json.get("skill").toString());LIBRARY.put(skill.id,skill);REVISIONS.put(skill.id,json.get("revision").getAsInt());libraryChanges++; }
            case "library_deleted" -> json.entrySet().forEach(entry->REVISIONS.put(entry.getKey(),entry.getValue().getAsInt()));
            case "skill_deleted" -> {String id=json.get("id").getAsString();LIBRARY.remove(id);REVISIONS.put(id,json.get("revision").getAsInt());PUBLISH_ACK.remove(id);libraryChanges++;}
            case "delete_ack" -> DELETE_ACK.put(json.get("id").getAsString(),json.get("success").getAsBoolean());
            case "library_end" -> {PlayerCastSettings.get();ready=true;}
            case "state" -> {state=json;stateReceived=System.nanoTime();LightfootClient.sync(json.getAsJsonObject("lightfoot"));Jx3KungfuBars.sync(json);}
            case "shop" -> {var p=Minecraft.getInstance().player;if(p!=null&&p.containerMenu instanceof com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgShopMenu shop
                    &&shop.containerId==json.get("menu").getAsInt())shop.snapshot=json;}
            case "lightfoot" -> LightfootClient.sync(json);
            case "mount_meta" -> PROTECTED_MOUNTS.put(json.get("entity").getAsInt(),UUID.fromString(json.get("uuid").getAsString()));
            case "auto_target" -> {
                var mc=Minecraft.getInstance();
                if(mc.player!=null&&mc.level!=null&&Mod.lockOnTarget==null&&mc.level.getEntity(json.get("target").getAsInt()) instanceof net.minecraft.world.entity.LivingEntity target&&target.isAlive()){
                    Mod.lockOnTarget=target;mc.player.setYRot(json.get("yaw").getAsFloat());mc.player.setXRot(json.get("pitch").getAsFloat());CharacterFacing.alignModel(mc.player);
                    mc.player.connection.send(new ServerboundMovePlayerPacket.Rot(mc.player.getYRot(),mc.player.getXRot(),mc.player.onGround()));
                }
            }
            case "watched" -> {WATCHED.clear();watchedReceived=System.nanoTime();for(var v:json.getAsJsonArray("targets")){var s=v.getAsJsonObject();WATCHED.put(s.get("entity").getAsInt(),s);}}
            case "map_ping" -> Jx3Minimap.receive(json);
            case "map_flags" -> Jx3MapFlags.receive(json);
            case "map_guide" -> Jx3MapGuide.receive(json);
            case "book" -> { var screen=Minecraft.getInstance().screen;
                if(screen instanceof Jx3DesktopScreen<?> desktop)screen=desktop.window(com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgDesktopMenu.BAG);
                if(screen instanceof Jx3BackpackScreen<?> bag)bag.openBook(json.get("menu").getAsInt(),json.get("slot").getAsInt(),json.get("fingerprint").getAsInt()); }
            case "party" -> {partyState=json;PARTY.clear();partyReceived=System.nanoTime();for(var member:json.getAsJsonArray("members"))PARTY.add(member.getAsJsonObject());Jx3PartyUi.sync();}
            case "motion" -> PlayerAnimations.receive(json);
            case "movement_start" -> ClientTravel.start(json);
            case "movement_stop" -> ClientTravel.stop(json);
            case "movement_update" -> ClientTravel.update(json);
                case "motion_stop" -> {int caster=json.get("caster").getAsInt();PlayerAnimations.stop(caster);SkillEffects.stopTelegraph(caster); }
            case "result" -> notify(json.get("message").getAsString(),json.get("success").getAsBoolean());
            case "cancel" -> {LightfootClient.clear();if(state.has("cast"))state.add("cast",new JsonObject());var p=Minecraft.getInstance().player;if(p!=null)PlayerAnimations.stop(p.getId()); }
            case "visual","visual_stop","combat" -> {SkillEffects.receive(packet.kind(),json);if(packet.kind().equals("combat"))CombatJournal.receive(json);}
            case "asset_ready" -> ClientAssets.accepted(json.get("id").getAsString());
            case "asset_error" -> ClientAssets.rejected();
            case "publish_ack" -> PUBLISH_ACK.put(json.get("id").getAsString(),json.get("revision").getAsInt());
            case "rules_ack" -> rulesAcknowledged=json.get("revision").getAsInt();
        }
    }
    public static void notify(String text,boolean success) { message=text;messageSuccess=success;messageUntil=System.currentTimeMillis()+5000; }
    public static SkillDefinition slot(int slot) {
        if(!state.has("slots")||slot<0||slot>=state.getAsJsonArray("slots").size())return null;
        return LIBRARY.get(state.getAsJsonArray("slots").get(slot).getAsJsonObject().get("id").getAsString());
    }
    private static boolean objectShortcut(int slot) {
        if(!state.has("slots")||slot<0||slot>=state.getAsJsonArray("slots").size())return false;
        var object=state.getAsJsonArray("slots").get(slot).getAsJsonObject();
        return object.has("item")||object.has("lifeCraft");
    }
    public static void castSlot(int slot) {
        Jx3WorldMarkUi.cancelAim();
        var mc=Minecraft.getInstance();var s=slot(slot);
        if(connected()&&mc.player!=null&&objectShortcut(slot)) {
            sendCast(slot,mc.player.position());return;
        }
        if(!connected()||s==null||mc.player==null) { notify("请连接安装了镜月引擎的服务器，并先装备招式",false);return; }
        if(s.targetMode==SkillDefinition.TargetMode.GROUND) {
            if(PlayerCastSettings.quickGroundCast(s.id)){
                var target=Mod.lockOnTarget;
                if(target!=null&&target.isAlive()){sendCast(slot,target.position(),RpgNetwork.GroundIntent.TARGET_FEET);return;}
                var hit=groundHit();
                if(hit instanceof BlockHitResult&&hit.getType()==HitResult.Type.BLOCK)sendCast(slot,hit.getLocation());
                else notify("请选择可见的地面",false);
                return;
            }
            aimingSlot=slot;notify("左键确认落点，右键取消",true);return;
        }
        sendCast(slot,mc.player.position());
    }
    public static boolean originalBackpackActive() { return ready && state.has("backpackActive") && state.get("backpackActive").getAsBoolean(); }
    public static void sendCast(int slot,Vec3 point) {
        sendCast(slot,point,RpgNetwork.GroundIntent.MOUSE_POINT);
    }
    public static HitResult groundHit(){var mc=Minecraft.getInstance();return Mod.isCameraActive(mc)?Mod.groundTarget:mc.player==null?null:mc.player.pick(128,1,false);}
    private static void sendCast(int slot,Vec3 point,RpgNetwork.GroundIntent intent) {
        var mc=Minecraft.getInstance();if(mc.player==null||!connected())return;
        var s=slot(slot);
        if(s==null&&!objectShortcut(slot))return;
        var target=Mod.lockOnTarget;
        if(s!=null&&s.targetMode==SkillDefinition.TargetMode.ALLY&&target==null)target=mc.player;
        if(s!=null&&target!=null&&s.targetMode==SkillDefinition.TargetMode.ENEMY) {
            CharacterFacing.faceAction(mc.player,target.getBoundingBox().getCenter());
            mc.player.connection.send(new ServerboundMovePlayerPacket.Rot(mc.player.getYRot(),mc.player.getXRot(),mc.player.onGround()));
        }
        Jx3SkillAssistant.submitted();RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.Cast(slot,target==null?-1:target.getId(),point.x,point.y,point.z,intent));
        aimingSlot=-1;
    }
    public static boolean worldClick(int button,HitResult hit) {
        if(aimingSlot<0)return false;
        if(button==1) {aimingSlot=-1;return true;}
        if(button==0) {var point=hit instanceof BlockHitResult?hit:groundHit();if(point instanceof BlockHitResult&&point.getType()==HitResult.Type.BLOCK)sendCast(aimingSlot,point.getLocation());else notify("请选择可见的地面",false);return true;}
        return false;
    }
    public static void clear() { Jx3MapGuide.clear();Jx3MapFlags.clear();Jx3Glass.clear();Jx3SkillAssistant.stop();LIBRARY.clear();REVISIONS.clear();PUBLISH_ACK.clear();DELETE_ACK.clear();libraryChanges++;WATCHED.clear();PARTY.clear();partyState=new JsonObject();Jx3PartyUi.clear();Jx3WorldMarkUi.clear();partyReceived=0;PROTECTED_MOUNTS.clear();ClientTravel.clear();LightfootClient.clear();Jx3KungfuBars.reset();PlayerAnimations.clear();CombatJournal.clear();RpgChat.clear();focusId=-1;state=new JsonObject();talentResult=new JsonObject();talentPlanView=new JsonObject();ready=editable=false;rulesAcknowledged=0;ruleDocument=new RuleDocument();rules=ruleDocument.combat;rulesRevision=1;aimingSlot=-1;SkillEffects.clear();ClientAssets.clear(); }
}
