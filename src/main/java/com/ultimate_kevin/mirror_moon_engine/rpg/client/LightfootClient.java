package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.google.gson.JsonObject;
import com.ultimate_kevin.mirror_moon_engine.mod.Mod;
import com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork;
import net.minecraft.client.Minecraft;

/** Edge-triggered input only; the server owns arming, stage limits, skill validation and movement. */
public final class LightfootClient {
    private static boolean forward,jump,armed,sneak;
    private static long lastTap=-100,lastKeep=-100;
    private static int pendingStage,confirmedStage;
    private static long pendingAt=-100;
    private LightfootClient() {}
    public static boolean armed(){return armed;}
    public static void sync(JsonObject state){if(state!=null&&state.has("armed")){armed=state.get("armed").getAsBoolean();if(state.has("stage")){confirmedStage=state.get("stage").getAsInt();pendingStage=armed?Math.max(pendingStage,confirmedStage):confirmedStage;}}}
    private static boolean shiftAvailable(){var mc=Minecraft.getInstance();return armed&&RpgClient.ready&&mc.player!=null&&mc.screen==null&&mc.isWindowActive()&&mc.options.keyUp.isDown();}
    private static boolean branchMatches(int stage,boolean ground){var mc=Minecraft.getInstance();return RpgClient.rules.lightfoot.branches.stream().anyMatch(b->b.matches(com.ultimate_kevin.mirror_moon_engine.rpg.model.LightfootRules.Input.SHIFT,stage,ground)&&!b.skill(mc.player.isPassenger()).isEmpty());}
    /** Reserve Shift while an authored jump is awaiting acknowledgement, avoiding a vanilla dismount. */
    public static boolean consumesShift(){var mc=Minecraft.getInstance();if(!shiftAvailable())return false;boolean next=mc.options.keyJump.isDown()&&!jump;int stage=pendingStage+(next?1:0);return branchMatches(stage,com.ultimate_kevin.mirror_moon_engine.rpg.model.MovementSweep.supported(mc.player.getRootVehicle())&&!(next||pendingStage>confirmedStage||mc.level.getGameTime()-pendingAt<=3));}
    public static boolean pollShift(){var mc=Minecraft.getInstance();boolean held=mc.options.keyShift.isDown(),consume=consumesShift();boolean ready=shiftAvailable()&&branchMatches(confirmedStage,com.ultimate_kevin.mirror_moon_engine.rpg.model.MovementSweep.supported(mc.player.getRootVehicle()));if(held&&ready&&!sneak)send(4);sneak=held&&ready;return held&&consume;}
    private static void send(int action){var mc=Minecraft.getInstance();if(mc.player==null||!RpgClient.connected())return;RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.Lightfoot(action,Mod.isCameraActive(mc)?Mod.yaw:mc.player.getYRot(),Mod.isCameraActive(mc)?Mod.pitch:mc.player.getXRot()));}
    public static void tick(){
        var mc=Minecraft.getInstance();
        if(mc.player==null||!RpgClient.ready||!RpgClient.connected()){clear();return;}
        if(RpgClient.inCombat()){if(forward)send(1);clear();return;}
        if(mc.screen!=null||!mc.isWindowActive()||mc.isPaused()){if(forward)send(1);clear();return;}
        long tick=mc.level.getGameTime();boolean held=mc.options.keyUp.isDown(),space=mc.options.keyJump.isDown();
        if(tick-pendingAt>20)pendingStage=confirmedStage;
        if(held&&!forward){send(0);if(RpgClient.rules.lightfoot.enabled&&tick-lastTap<=RpgClient.rules.lightfoot.doubleTapTicks)armed=true;lastTap=tick;lastKeep=tick;}
        if(!held&&forward){send(1);armed=false;}
        if(held&&tick-lastKeep>=(ClientTravel.gliding(mc.player)?2:10)){send(2);lastKeep=tick;}
        if(space&&!jump&&armed&&pendingStage<RpgClient.rules.lightfoot.stages.size()){send(3);pendingStage++;pendingAt=tick;}
        forward=held;jump=space;
        pollShift();
    }
    public static void clear(){forward=jump=armed=sneak=false;pendingStage=confirmedStage=0;lastTap=lastKeep=pendingAt=-100;}
}
