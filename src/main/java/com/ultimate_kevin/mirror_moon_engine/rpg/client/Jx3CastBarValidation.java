package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgServer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import java.nio.file.Files;
import java.util.*;
import java.util.function.Consumer;

/** Owned disposable world and source-template contact sheets. Never included in the release mod. */
public final class Jx3CastBarValidation {
    private static final String PREFIX = "mirror_moon_engine:jx3_castbar_validation/";
    private static double scale;
    private static int gui;
    private static volatile String failure = "";
    private static volatile boolean prepared, cleaned;
    private static final Map<Integer, String> previousSlots = new HashMap<>();
    private static final com.google.gson.JsonArray samples = new com.google.gson.JsonArray();
    private static void check(boolean value, String message) { if (!value) throw new IllegalStateException(message); }
    private static void cancel() { RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.CancelCast()); }

    private static void inspectCast(String expected, boolean channel, String name, Consumer<String> shot) {
        var cast = RpgClient.state.getAsJsonObject("cast");
        check(cast != null && cast.has("id") && cast.get("id").getAsString().startsWith(PREFIX), "Actual cast snapshot missing");
        var style = Jx3CastBarRenderer.style(cast);
        check(style.handle().equals(expected), "Cast chose the player's current heart instead of its own school: " + style.handle());
        check(cast.get("channel").getAsBoolean() == channel, "Actual server cast mode differs");
        var state = Jx3CastBar.progress(ServerDisplayNames.cast(cast), cast.get("elapsed").getAsDouble(), cast.get("total").getAsDouble(), channel);
        var source = Jx3UiSkin.layout("cast");
        var sample = new com.google.gson.JsonObject();
        sample.addProperty("name", name); sample.addProperty("style", style.handle());
        sample.addProperty("label", state.text()); sample.addProperty("percentage", state.percentage());
        sample.addProperty("fontScheme", source.number(style.text(), "FontScheme", 0));
        sample.add("sourceTextBox", SkillCodec.GSON.toJsonTree(source.rectangle(style.text(), 0, 0)));
        sample.addProperty("guiScale", Minecraft.getInstance().getWindow().getGuiScale());
        sample.addProperty("uiScale", HudSettings.get().uiScale); samples.add(sample);
        shot.accept("jx3-castbar-" + name + ".png");
    }

    private static final class Sheet extends Jx3ScaledScreen {
        private final int page;
        Sheet(int page) { super(Component.literal("Original OTActionBar templates")); this.page = page; }
        @Override protected void initContents() {}
        @Override protected void renderContents(GuiGraphics graphics, int mx, int my, float partial) {
            var schools = new ArrayList<>(Jx3UiSkin.martialCatalog().schools.values());
            schools.remove("流派");
            for (int cell = 0; cell < 6; cell++) {
                int index = page * 6 + cell;
                if (index >= schools.size()) break;
                String school = schools.get(index);
                var style = Jx3UiSkin.castStyles().forSchool(school);
                int x = 12 + cell % 2 * 220, y = 25 + cell / 2 * 85;
                graphics.fill(x, y, x + 210, y + 75, cell % 2 == 0 ? 0xFFF1E5BC : 0xFF25343A);
                graphics.drawString(Jx3UiSkin.font(18), school + " / " + style.handle(), x + 4, y + 3, cell % 2 == 0 ? 0xFF202020 : 0xFFFFFFFF, false);
                graphics.pose().pushPose(); graphics.pose().translate(x + 3, y + 17, 0);
                Jx3CastBarRenderer.renderTemplate(graphics, Jx3UiSkin.layout("cast"), style,
                        Jx3CastBar.progress("招式名称", 35, 120, false));
                graphics.pose().popPose();
            }
        }
        @Override public boolean isPauseScreen() { return false; }
    }

    private static final class ProjectionProbe extends Jx3ScaledScreen {
        ProjectionProbe() { super(Component.literal("Original font projection")); }
        @Override protected void initContents() {
            var projected = Jx3UiSkin.fontMetrics(Jx3UiSkin.font(18));
            var plain = Jx3UiSkin.fontMetrics(Jx3UiSkin.font(4));
            var outlined = Jx3UiSkin.fontMetrics(Jx3UiSkin.font(224));
            check(projected.projectionSize == 1 && projected.projectionOffset() == .5f
                    && projected.projectionColor == 0xFF262626, "Original gray7/one-pixel projection missing");
            check(projected.face.equals(plain.face) && plain.projectionOffset() == 0, "Probe changes glyph pixels instead of only the original effect");
            check(outlined.projectionSize == 2 && outlined.borderSize == 1 && outlined.projectionOffset() == 0, "Outline did not suppress original projection");
        }
        @Override protected void renderContents(GuiGraphics graphics, int mx, int my, float partial) {
            graphics.fill(12, 20, 460, 245, 0xFFF1E5BC);
            graphics.drawString(Jx3UiSkin.font(4), "Original projection / identical plain face", 24, 30, 0xFF202020, false);
            graphics.drawString(Jx3UiSkin.font(18), "剑网三ABC01 (1.75/6.00)", 24, 58, 0xFFF0F0F0, false);
            graphics.drawString(Jx3UiSkin.font(4), "剑网三ABC01 (1.75/6.00)", 24, 88, 0xFFF0F0F0, false);
            var colored = Component.literal("剑网三ABC01").withStyle(style -> style.withColor(0x22AA55)).getVisualOrderText();
            graphics.drawString(Jx3UiSkin.font(18), colored, 24, 118, 0x80FFFFFF, false);
            graphics.drawString(Jx3UiSkin.font(4), colored, 24, 148, 0x80FFFFFF, false);
            graphics.drawString(Jx3UiSkin.font(224), "Outline suppresses projection", 24, 188, 0xFFFFFFFF, false);
        }
        @Override public boolean isPauseScreen() { return false; }
    }

    public static boolean tick(int tick, Consumer<String> shot) throws Exception {
        var mc = Minecraft.getInstance();
        if (tick == 0) {
            scale = HudSettings.get().uiScale; gui = mc.options.guiScale().get();
            HudSettings.get().uiScale = .75; mc.options.guiScale().set(2); mc.resizeDisplay(); mc.setScreen(null);
            check(Jx3UiSkin.layout("cast").root().equals("OTActionBar"), "Generic ProgressBar layout is still active");
            check(Jx3UiSkin.castStyles().styles().size() == 25, "Original cast template table incomplete");
            mc.getSingleplayerServer().execute(() -> { try {
                var p = mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID());
                check(p.server.getWorldData().getLevelName().equals("MirrorMoon-JX3-Backpack-Validation"), "Cast driver requires the owned disposable world");
                var runtime = RpgServer.get(p.server); runtime.trainingReset(p); var character = runtime.character(p);
                int[] schools = {0, 1, 18, 999};
                for (int index = 0; index < schools.length; index++) {
                    var skill = new SkillDefinition(); skill.id = PREFIX + index; skill.name = index == 1 ? "穿云" : index == 2 ? "苍云引导" : "自定义运功";
                    skill.ui.schoolId = schools[index]; skill.ui.page = SkillUi.Page.MONSTER;
                    skill.targetMode = SkillDefinition.TargetMode.SELF; skill.cooldownTicks = 0; skill.participatesInGcd = false;
                    skill.castMode = index == 2 ? SkillDefinition.CastMode.CHANNEL : SkillDefinition.CastMode.CAST;
                    skill.castTicks = 120; skill.durationTicks = 120; skill.allowMovement = true;
                    skill.effects.get(0).type = SkillDefinition.EffectType.PARTICLE;
                    runtime.library.publish(skill, runtime.library.revision(skill.id)); character.skillRanks.put(skill.id, 1);
                    previousSlots.put(84 + index, character.loadout.get(84 + index));
                }
                check(runtime.reload(), "Cast fixtures failed to reload");
                for (int index = 0; index < schools.length; index++) runtime.equip(p, new RpgNetwork.Equip(84 + index, PREFIX + index));
                runtime.syncProgress(p); prepared = true;
            } catch (Exception exception) { failure = exception.toString(); } });
        }
        if (tick == 20) { check(prepared && failure.isEmpty(), "Cast fixtures unavailable: " + failure); RpgClient.castSlot(84); }
        if (tick == 38) inspectCast("Handle_Common", false, "common-gui2", shot);
        if (tick == 45) cancel();
        if (tick == 60) RpgClient.castSlot(85);
        if (tick == 78) inspectCast("Handle_TianCe", false, "tiance-gui2", shot);
        if (tick == 85) cancel();
        if (tick == 100) { HudSettings.get().uiScale = 1.25; mc.options.guiScale().set(4); mc.resizeDisplay(); RpgClient.castSlot(86); }
        if (tick == 118) inspectCast("Handle_CangYun_Common", true, "channel-gui4", shot);
        if (tick == 125) cancel();
        if (tick == 140) RpgClient.castSlot(87);
        if (tick == 158) inspectCast("Handle_Common", false, "custom-fallback-gui4", shot);
        if (tick == 165) cancel();
        if (tick == 175) { HudSettings.get().uiScale = .75; mc.options.guiScale().set(2); mc.resizeDisplay(); mc.setScreen(new Sheet(0)); }
        for (int page = 0; page < 4; page++) {
            if (tick == 190 + page * 30) mc.setScreen(new Sheet(page));
            if (tick == 205 + page * 30) shot.accept("jx3-castbar-schools-" + page + "-gui2.png");
        }
        if (tick == 305) { HudSettings.get().uiScale = 1.25; mc.options.guiScale().set(4); mc.resizeDisplay(); mc.setScreen(new Sheet(0)); }
        if (tick == 325) shot.accept("jx3-castbar-schools-0-gui4.png");
        if (tick == 330) mc.setScreen(new ProjectionProbe());
        if (tick == 335) shot.accept("jx3-castbar-font-projection-gui4.png");
        if (tick == 340) {
            mc.setScreen(null); HudSettings.get().uiScale = scale; mc.options.guiScale().set(gui); mc.resizeDisplay();
            mc.getSingleplayerServer().execute(() -> { try {
                var p = mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID()); var runtime = RpgServer.get(p.server); runtime.trainingReset(p); var character = runtime.character(p);
                for (int index = 0; index < 4; index++) { String id = PREFIX + index; character.skillRanks.remove(id); character.mastery.remove(id); runtime.library.delete(id, runtime.library.revision(id)); }
                runtime.reload();
                for (var entry : previousSlots.entrySet()) runtime.equip(p, new RpgNetwork.Equip(entry.getKey(), entry.getValue() == null ? "" : entry.getValue()));
                runtime.syncProgress(p); cleaned = true;
            } catch (Exception exception) { failure = exception.toString(); } });
        }
        if (tick == 360) {
            check(cleaned && failure.isEmpty(), "Cast fixture cleanup failed: " + failure);
            var output = mc.gameDirectory.toPath().toAbsolutePath().normalize().getParent().resolve("build"); Files.createDirectories(output.resolve("ui-port"));
            Files.writeString(output.resolve("ui-port/castbar-native-metrics.json"), SkillCodec.GSON.toJson(samples));
            Files.writeString(output.resolve("jx3-castbar-client-result.txt"), "PASS\nOriginal OTActionBar/table25, actual ordinary server prepare/channel snapshots, common/TianCe/CangYun/custom fallback, combined elapsed/total and original text boxes/font schemes, GUI2/4, all22 normal-school templates on light/dark native contact sheets. Original font18 gray7/one-source-pixel projection, identical plain-face and formatted colored/half-opacity probe, outline precedence checked. Special native hoard/movement-delay/divide/PSS effects, full font/DPI equivalence, physical input/IME and full UI remain incomplete.\n");
            return true;
        }
        return false;
    }
}
