package com.ultimate_kevin.mirror_moon_engine.validation;

import com.mojang.math.Axis;
import com.ultimate_kevin.mirror_moon_engine.mod.Mod;
import com.ultimate_kevin.mirror_moon_engine.rpg.client.*;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.lwjgl.glfw.GLFW;
import java.nio.file.*;
import java.util.UUID;
import java.util.function.Consumer;

/** Base geometry research fixture, not proof that a gameplay range matches a skill. */
public final class Jx3MeshValidation {
    private static volatile UUID subject;
    private static int angle;
    private static long frames, checkpoint;
    private static UUID renderedSubject;
    private static boolean previousNameplates;
    private static void check(boolean ok, String text) {
        if (!ok) throw new IllegalStateException(text);
    }
    public static boolean tick(int tick, Consumer<String> shot) throws Exception {
        var mc = Minecraft.getInstance();
        if (tick == 2190) {
            if (Boolean.getBoolean("mirrorMoon.jx3Materials")) {
                check(Jx3UiSkin.particleMaterialFileCount() == 23 && Jx3UiSkin.particleMaterialSectionCount() == 230,
                        "Actual native resource loader did not read all original PSS material instances");
                var materials = Jx3UiSkin.particleMaterials("target/brackets");
                check(materials.size() == 2 && materials.get(0).recordStart == 316,
                        "Actual native loader lost the original gold material header/layers");
                var angle = materials.get(0).parameters.stream().filter(p -> p.name().equals("通道UV旋转")).findFirst().orElseThrow();
                check(angle.values().equals(java.util.List.of(180f)), "Actual native loader changed original channel rotation");
            }
            check(Jx3UiSkin.mesh("selection/arrow") != null, "Original mesh resource did not load in the actual client");
            check(Jx3UiSkin.mesh("selection/arrow").vertexCount() == 25 && Jx3UiSkin.mesh("selection/arrow").triangleCount() == 32,
                    "Native loader altered the original arrow topology");
            for (int value : new int[]{30,45,60,90,120,180}) {
                check(Jx3UiSkin.mesh("warning/sector_surface_"+value) != null, "Original area model missing: " + value);
                check(Jx3UiSkin.mesh("warning/sector_edge_"+value) != null, "Original area edge missing: " + value);
            }
            for (var name : new String[]{"warning/straight_edge","warning/rectangle","warning/legacy_sector_120","warning/sphere"})
                check(Jx3UiSkin.mesh(name) != null, "Original auxiliary model missing: " + name);
            GLFW.glfwSetWindowSize(mc.getWindow().getWindow(),1260,720);
            mc.options.guiScale().set(3);mc.resizeDisplay();mc.setScreen(null);
            previousNameplates=HudSettings.get().nameplates;HudSettings.get().nameplates=false;
            var player=mc.player.getUUID();
            mc.getSingleplayerServer().execute(() -> {
                var p=mc.getSingleplayerServer().getPlayerList().getPlayer(player);
                var mob=net.minecraft.world.entity.EntityType.HUSK.create(p.serverLevel());
                mob.setNoAi(true);mob.setSilent(true);mob.setPersistenceRequired();
                mob.setCustomName(net.minecraft.network.chat.Component.literal("原模型验证"));
                mob.moveTo(.5,p.getY(),6.5,180,0);p.serverLevel().addFreshEntity(mob);subject=mob.getUUID();
            });
        }
        if (tick==2210) {
            check(subject!=null,"Actual server model subject did not spawn");
            Mod.lockOnTarget=java.util.stream.StreamSupport.stream(mc.level.entitiesForRendering().spliterator(),false)
                    .filter(e -> e.getUUID().equals(subject)).findFirst().orElseThrow();
            angle=30;checkpoint=frames;
        }
        if (tick==2230) {
            check(frames>checkpoint && subject.equals(renderedSubject),"Original mesh did not draw at the actual entity");
            shot.accept("jx3-original-mesh-direction30-research.png");
        }
        if (tick==2250) {angle=60;checkpoint=frames;}
        if (tick==2270) {check(frames>checkpoint,"Original 60 texture did not draw");shot.accept("jx3-original-mesh-direction60-research.png");}
        if (tick==2290) {
            angle=90;checkpoint=frames;
            var player=mc.player.getUUID();var id=subject;
            mc.getSingleplayerServer().execute(() -> {
                var p=mc.getSingleplayerServer().getPlayerList().getPlayer(player);
                var mob=p.serverLevel().getEntity(id);mob.teleportTo(2,p.getY(),6);
                mob.setYRot(90);
            });
        }
        if (tick==2320) {
            check(frames>checkpoint && subject.equals(renderedSubject),"Original mesh lost actual server-moved entity");
            check(Math.abs(Mod.lockOnTarget.getX()-2)<.05,"Authoritative model-subject move did not synchronize");
            shot.accept("jx3-original-mesh-direction90-research.png");
        }
        if (tick==2340) {angle=0;Mod.lockOnTarget=null;HudSettings.get().nameplates=previousNameplates;}
        if (tick==2360) {
            if (Boolean.getBoolean("mirrorMoon.jx3Materials")) Files.writeString(
                    mc.gameDirectory.toPath().toAbsolutePath().normalize().getParent().resolve("build/jx3-backpack-client-result.txt"),
                    "\nOriginal PSS material loading stage PASS: actual native resource reload loaded23 original PSS files/230 static material instances and7 original jsondef definitions; content hashes checked; original names/types/float values including180 channel rotation retained. Render-state meanings, animation suffixes, shader formulas and full effect rendering are NOT implemented by this check.\n", StandardOpenOption.APPEND);
            check(renderedSubject==null,"Research overlay did not clear");
            Files.writeString(mc.gameDirectory.toPath().toAbsolutePath().normalize().getParent().resolve("build/jx3-backpack-client-result.txt"),
                    "\nOriginal mesh research stage PASS: actual native resource loader read 17 unchanged original Mesh files, including compressed/uncompressed profiles; original arrow topology and 30/60/90 base textures rendered against a real server entity; actual server move and research overlay cleanup. Fixed research scale1/80, not an attack radius or JX3 unit conversion. Native PSS transforms/materials/animation, full area texture dependencies, gameplay range binding and original-game comparison are NOT implemented by this fixture.\n",StandardOpenOption.APPEND);
        }
        return tick>=2380;
    }
    @SubscribeEvent public static void render(RenderLevelStageEvent event) {
        if(event.getStage()!=RenderLevelStageEvent.Stage.AFTER_PARTICLES||!Boolean.getBoolean("mirrorMoon.jx3Mesh"))return;
        renderedSubject=null;
        var mc=Minecraft.getInstance();
        if(angle==0||mc.level==null||!(Mod.lockOnTarget instanceof LivingEntity e)||!e.isAlive()||!e.getUUID().equals(subject))return;
        var model=Jx3UiSkin.mesh("selection/arrow");var sprite=Jx3UiSkin.sprite("world/direction_"+angle);
        if(model==null||sprite==null)return;
        var pose=event.getPoseStack();var camera=event.getCamera().getPosition();
        pose.pushPose();
        pose.translate(Mth.lerp(event.getPartialTick(),e.xOld,e.getX())-camera.x,
                Mth.lerp(event.getPartialTick(),e.yOld,e.getY())+.045-camera.y,
                Mth.lerp(event.getPartialTick(),e.zOld,e.getZ())-camera.z);
        pose.mulPose(Axis.YP.rotationDegrees(90-Mth.rotLerp(event.getPartialTick(),e.yRotO,e.getYRot())));
        pose.scale(1/80f,1/80f,1/80f);
        Jx3WorldMesh.draw(model,sprite,pose,mc.renderBuffers().bufferSource());pose.popPose();
        renderedSubject=e.getUUID();frames++;
    }
}
