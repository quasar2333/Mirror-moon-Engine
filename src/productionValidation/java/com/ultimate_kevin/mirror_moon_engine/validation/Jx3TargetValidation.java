package com.ultimate_kevin.mirror_moon_engine.validation;

import com.ultimate_kevin.mirror_moon_engine.mod.Mod;
import com.ultimate_kevin.mirror_moon_engine.rpg.client.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.HudLayout;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillCodec;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.EntityType;
import org.lwjgl.glfw.GLFW;
import java.nio.file.*;
import java.util.UUID;
import java.util.function.Consumer;

/** Native renderer checks against real entities in the disposable integrated server. */
public final class Jx3TargetValidation {
    private static LivingEntity first;
    private static volatile UUID second;
    private static long before, hiddenFrames;
    private static boolean previousLine, previousNameplates;
    private static void check(boolean condition, String message) {
        if (!condition) throw new IllegalStateException(message);
    }
    public static boolean tick(int tick, Consumer<String> shot) throws Exception {
        var mc = Minecraft.getInstance();
        if (tick == 1940) {
            mc.setScreen(null);
            check(Jx3TargetMarkers.ready(), "Original target bitmap did not load from the original resource pack");
            first = java.util.stream.StreamSupport.stream(mc.level.entitiesForRendering().spliterator(), false)
                    .filter(e -> e instanceof LivingEntity living && living.isAlive() && e.getDisplayName().getString().equals("试招木人"))
                    .map(e -> (LivingEntity)e).min(java.util.Comparator.comparingDouble(mc.player::distanceToSqr)).orElseThrow();
            previousLine = HudSettings.get().targetLine;
            previousNameplates = HudSettings.get().nameplates;
            // Existing procedural head plates are not part of this original-bitmap
            // stage. Temporarily hide them so the screenshot can show the art.
            HudSettings.get().nameplates = false;
            HudSettings.get().targetLine = false;
            check(HudSettings.save(), "Target-line off setting could not save");
            Mod.lockOnTarget = first;
            before = Jx3TargetMarkers.renderedFrames();
            var player = mc.player.getUUID();
            mc.getSingleplayerServer().execute(() -> {
                var p = mc.getSingleplayerServer().getPlayerList().getPlayer(player);
                var pig = EntityType.PIG.create(p.serverLevel());
                pig.setNoAi(true); pig.setSilent(true); pig.setCustomName(net.minecraft.network.chat.Component.literal("目标切换验收"));
                pig.moveTo(-1.5, p.getY(), 4.5, 0, 0);
                p.serverLevel().addFreshEntity(pig);
                second = pig.getUUID();
            });
        }
        if (tick == 1970) {
            check(!mc.shouldEntityAppearGlowing(first), "Former forced white outline still obscured the original marker");
            check(Jx3TargetMarkers.renderedFrames() > before && first.getUUID().equals(Jx3TargetMarkers.renderedTarget()),
                    "Native render did not attach original brackets to the actual target while target line was off");
            shot.accept("jx3-original-target-brackets-line-off.png");
        }
        if (tick == 1980) {
            var player = mc.player.getUUID(); var target = first.getUUID();
            mc.getSingleplayerServer().execute(() -> {
                var p = mc.getSingleplayerServer().getPlayerList().getPlayer(player);
                var entity = p.serverLevel().getEntity(target);
                entity.teleportTo(2.5, p.getY(), 6.5);
            });
        }
        if (tick == 2000) check(Math.abs(first.getX() - 2.5) < .05 && first.getUUID().equals(Jx3TargetMarkers.renderedTarget()),
                "Original marker lost the real server-moved target");
        if (tick == 2010) {
            check(second != null, "Second target did not spawn on the actual server");
            Mod.lockOnTarget = java.util.stream.StreamSupport.stream(mc.level.entitiesForRendering().spliterator(), false)
                    .filter(e -> e.getUUID().equals(second)).findFirst().orElseThrow();
        }
        if (tick == 2025) {
            check(second.equals(Jx3TargetMarkers.renderedTarget()), "Original target mark retained the previous entity after target change");
            shot.accept("jx3-original-target-brackets-switched.png");
        }
        if (tick == 2030) {
            HudSettings.get().targetLine = true; check(HudSettings.save(), "Target-line on setting could not save");
        }
        if (tick == 2050) shot.accept("jx3-original-target-brackets-line-on.png");
        if (tick == 2055) mc.options.hideGui = true;
        if (tick == 2060) hiddenFrames = Jx3TargetMarkers.renderedFrames();
        if (tick == 2070) check(hiddenFrames == Jx3TargetMarkers.renderedFrames() && Jx3TargetMarkers.renderedTarget() == null,
                "Original target marker remained rendered with HUD hidden");
        if (tick == 2075) mc.options.hideGui = false;
        if (tick == 2085) {
            GLFW.glfwSetWindowSize(mc.getWindow().getWindow(), 960, 600);
            mc.options.guiScale().set(4); mc.resizeDisplay();
        }
        if (tick == 2095) {
            check(second.equals(Jx3TargetMarkers.renderedTarget()), "Window/GUI scaling detached original target marker");
            shot.accept("jx3-original-target-brackets-960x600-scale4.png");
        }
        if (tick == 2100) {
            var player = mc.player.getUUID(); var target = second;
            mc.getSingleplayerServer().execute(() -> {
                var p = mc.getSingleplayerServer().getPlayerList().getPlayer(player);
                var entity = p.serverLevel().getEntity(target);
                entity.kill();
            });
        }
        if (tick == 2140) check(Jx3TargetMarkers.renderedTarget() == null,
                "Original target marker remained after actual server target death/removal");
        if (tick == 2150) {
            Mod.lockOnTarget = null;
            shot.accept("jx3-original-target-brackets-cleared.png");
        }
        if (tick == 2170) {
            var disk = SkillCodec.GSON.fromJson(Files.readString(WorkshopFiles.ROOT.resolve("hud-layout.json")), HudLayout.class);
            check(disk.targetLine, "Real target-line setting was not persisted");
            HudSettings.get().targetLine = previousLine;
            HudSettings.get().nameplates = previousNameplates;
            check(HudSettings.save(), "Could not restore test-world target-line preference");
            Files.writeString(mc.gameDirectory.toPath().toAbsolutePath().normalize().getParent().resolve("build/jx3-backpack-client-result.txt"),
                    "\nOriginal target bitmap stage PASS: CRN highest-resolution original gold-bracket pixels preserved; actual native world renderer attached to real selected target; marker independent from target-line setting; authoritative server movement; switching actual targets; HUD hide; 960x600 GUI-scale4; actual server target death/removal; clearing selection; target-line on/off persisted. Bracket PSS animation/native scale, original connection effect, direction/range mesh, full original nameplates and original-game visual comparison remain pending.\n", StandardOpenOption.APPEND);
        }
        return tick >= 2180;
    }
}
