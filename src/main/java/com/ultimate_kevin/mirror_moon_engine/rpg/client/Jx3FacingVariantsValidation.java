package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.mod.Mod;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.HudLayout;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillCodec;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.world.entity.LivingEntity;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

/** Focused original-facing comparison in the owned disposable world; excluded from release. */
public final class Jx3FacingVariantsValidation {
    private static final int[] ANGLES = {30, 60, 90, 135, 180};
    private static final ArrayList<Map<String, Object>> samples = new ArrayList<>();
    private static HudLayout saved;
    private static UUID target;
    private static LivingEntity entity() {
        for (var e : Minecraft.getInstance().level.entitiesForRendering())
            if (e instanceof LivingEntity living && e.getUUID().equals(target)) return living;
        throw new IllegalStateException("Facing fixture not tracked");
    }
    private static void check(boolean ok, String message) { if (!ok) throw new IllegalStateException(message); }
    private static void button(String text) {
        var screen = (Jx3ScaledScreen)Minecraft.getInstance().screen;
        var widget = screen.children().stream().filter(w -> w instanceof AbstractWidget a && a.getMessage().getString().equals(text))
                .map(w -> (AbstractWidget)w).findFirst().orElseThrow();
        double x=screen.screenCoordinate(widget.getX()+widget.getWidth()/2d), y=screen.screenCoordinate(widget.getY()+widget.getHeight()/2d);
        check(screen.mouseClicked(x,y,0), "Facing control did not receive click: "+text);screen.mouseReleased(x,y,0);
    }
    public static boolean tick(int tick, Consumer<String> shot) throws Exception {
        var mc=Minecraft.getInstance();check(tick<500,"Facing variants workflow timed out");
        mc.level.setRainLevel(0);mc.level.setThunderLevel(0);
        if(tick==10) {
            check(mc.getSingleplayerServer().getWorldData().getLevelName().equals("MirrorMoon-JX3-Backpack-Validation"),"Disposable world required");
            saved=SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(HudSettings.get()),HudLayout.class);
            var h=HudSettings.get();h.targetFacingEnemy=true;h.targetFacingOther=true;h.targetMarkerNpc=true;h.targetLine=true;
            h.targetFacingScale=1;h.targetFacingAlpha=255;h.targetFacingAngle=60;h.targetFacingHollow=false;
            mc.options.hideGui=false;mc.setScreen(null);
            mc.getSingleplayerServer().submit(()->{
                var p=mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID());
                var a=p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.monster.Husk.class,p.getBoundingBox().inflate(30),e->e.getName().getString().equals("试招木人")).get(0);
                a.setNoAi(true);a.setSilent(true);a.setYRot(180);a.yBodyRot=180;a.yHeadRot=180;target=a.getUUID();
                p.serverLevel().setWeatherParameters(6000,0,false,false);
                return null;
            }).get();
        }
        if(tick==30) {
            Mod.lockOnTarget=entity();
            for(int angle:ANGLES) for(boolean hollow:new boolean[]{false,true})
                check(Jx3FacingRenderer.variantReady(angle,hollow),"Missing original variant "+angle+" / "+hollow);
            check(Jx3TargetFaceScreen.ready(),"Facing settings not ready");
            mc.setScreen(new Jx3TargetFaceScreen(null,HudSettings.get()));button("角度");
        }
        if(tick==40)shot.accept("jx3-facing-variants-settings-five-angles.png");
        if(tick==45) {button("135°");button("确定");check(HudSettings.get().targetFacingAngle==135,"135-degree menu selection failed");}
        if(tick==50) {mc.setScreen(new Jx3TargetFaceScreen(null,HudSettings.get()));button("角度");button("180°");button("确定");check(HudSettings.get().targetFacingAngle==180,"180-degree last menu row failed");}
        if(tick==55 && Boolean.getBoolean("mirrorMoon.jx3FacingMenuOnly")) {
            HudSettings.set(saved); Mod.lockOnTarget=null;
            Files.writeString(mc.gameDirectory.toPath().getParent().resolve("build/jx3-facing-variants-client-result.txt"),
                    "PASS: focused facing menu foreground screenshot, all five rows, 135/180 selection. Facing rendering unchanged from the core run.\n");
            return true;
        }
        if(tick>=60&&tick<260) {
            int index=(tick-60)/20, step=(tick-60)%20, angle=ANGLES[index/2];boolean hollow=index%2==1;
            if(step==0) {HudSettings.get().targetFacingAngle=angle;HudSettings.get().targetFacingHollow=hollow;}
            if(step==15) {
                check(target.equals(Jx3FacingRenderer.renderedTarget())&&Jx3FacingRenderer.lastDrawnLayers()==4,"Facing layers missing: "+angle+" / "+hollow);
                check(Jx3FacingRenderer.renderedAngle()==angle&&Jx3FacingRenderer.renderedHollow()==hollow,"Wrong facing source selected");
                check(target.equals(Jx3TargetMarkers.renderedTarget())&&target.equals(RpgWorldRenderer.renderedLineTarget()),"Original selection or existing line lost its target");
                samples.add(Map.of("angle",angle,"hollow",hollow,"layers",Jx3FacingRenderer.lastDrawnLayers(),"target",target.toString()));
                shot.accept("jx3-facing-variants-"+angle+(hollow?"-hollow":"-solid")+".png");
            }
        }
        if(tick==265)HudSettings.get().targetLine=false;
        if(tick==280) {
            check(RpgWorldRenderer.renderedLineTarget()==null&&target.equals(Jx3FacingRenderer.renderedTarget())&&target.equals(Jx3TargetMarkers.renderedTarget()),"Line switch changed selection/facing");
            Mod.lockOnTarget=null;
        }
        if(tick==295) {
            check(Jx3FacingRenderer.renderedTarget()==null&&Jx3TargetMarkers.renderedTarget()==null,"Deselection retained markers");
            var output=mc.gameDirectory.toPath().getParent().resolve("build");Files.createDirectories(output.resolve("ui-port"));
            Files.writeString(output.resolve("ui-port/facing-variants-native-metrics.json"),SkillCodec.GSON.toJson(samples));
            HudSettings.set(saved);
            Files.writeString(output.resolve("jx3-facing-variants-client-result.txt"),"PASS: ten original solid/hollow variants each rendered four active layers; 135/180 menu clicks; selected-target and optional-line association; deselection. Eleven screenshots. Controlled screen callbacks; native FX timing and physical input not claimed.\n");
            return true;
        }
        return false;
    }
}
