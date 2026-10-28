package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.mixin.MouseInputAccessor;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgServer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import org.lwjgl.glfw.GLFW;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Installed original guide callbacks in the owned disposable world; excluded from release. */
public final class Jx3SkillGuideValidation {
    private static final String PREFIX = "mirror_moon_engine:jx3_guide_validation/";
    private static String A, B;
    private static final List<String> ids = new ArrayList<>();
    private static final java.util.Map<String, Integer> previousRanks = new java.util.HashMap<>();
    private static final com.google.gson.JsonArray samples = new com.google.gson.JsonArray();
    private static double originalScale, walkX, walkZ;
    private static int originalGui, originalLevel;
    private static long originalCultivation;
    private static String originalHeart;
    private static boolean originalMonitor;
    private static float yaw;
    private static com.ultimate_kevin.mirror_moon_engine.client.ControlMode originalMode;
    private static void check(boolean condition, String message) { if (!condition) throw new IllegalStateException(message); }
    private static Jx3SkillScreen screen() { return (Jx3SkillScreen) Minecraft.getInstance().screen; }
    private static Jx3SkillGuidePanel panel() { var value = screen().guide(); check(value != null, "Original guide did not open"); return value; }
    private static void server(Consumer<net.minecraft.server.level.ServerPlayer> action) throws Exception {
        var mc = Minecraft.getInstance(); mc.getSingleplayerServer().submit(() -> { action.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID())); return null; }).get();
    }
    private static void pointer(double x, double y) {
        var mc = Minecraft.getInstance(); var w = mc.getWindow();
        ((MouseInputAccessor) mc.mouseHandler).mirrorMoon$onMove(w.getWindow(), x * w.getScreenWidth() / w.getGuiScaledWidth(), y * w.getScreenHeight() / w.getGuiScaledHeight());
    }
    private static void mouse(int button, boolean pressed) {
        var mc = Minecraft.getInstance(); ((MouseInputAccessor) mc.mouseHandler).mirrorMoon$onPress(mc.getWindow().getWindow(), button, pressed ? GLFW.GLFW_PRESS : GLFW.GLFW_RELEASE, 0);
    }
    private static void click(Jx3SkillGuidePanel.Rect r) {
        check(r != null, "Guide control was not actually rendered");
        pointer(screen().screenCoordinate(r.x() + r.width() / 2), screen().screenCoordinate(r.y() + r.height() / 2)); mouse(0, true); mouse(0, false);
    }
    private static void open() {
        var s = screen(); var b = s.children().stream().filter(c -> c instanceof AbstractWidget w && w.getMessage().getString().equals("武学指导"))
                .map(c -> (AbstractWidget) c).findFirst().orElseThrow();
        check(b.active, "Guide button is still gated by selected-skill learning");
        pointer(s.screenCoordinate(b.getX() + b.getWidth() / 2d), s.screenCoordinate(b.getY() + b.getHeight() / 2d)); mouse(0, true); mouse(0, false);
    }
    private static void sample(String name, Consumer<String> shot) {
        var p = panel(); var r = p.bounds();
        check(r.x() >= 0 && r.y() >= 0 && r.x() + r.width() <= screen().width + .01 && r.y() + r.height() <= screen().height + .01, "Guide escaped its canvas");
        var data = new com.google.gson.JsonObject(); data.addProperty("name", name); data.addProperty("heart", p.activeHeart());
        data.addProperty("tabs", p.tabCount()); data.addProperty("selected", p.selectedTab()); data.addProperty("scroll", p.scrollPosition()); data.addProperty("maximum", p.scrollMaximum());
        data.addProperty("level", RpgClient.state.getAsJsonObject("stats").get("level").getAsInt());
        data.add("bounds", SkillCodec.GSON.toJsonTree(r)); data.addProperty("guiScale", Minecraft.getInstance().getWindow().getGuiScale()); data.addProperty("uiScale", HudSettings.get().uiScale);
        samples.add(data); shot.accept("jx3-skill-guide-" + name + ".png");
    }
    private static void prepare(net.minecraft.server.level.ServerPlayer p) {
        check(p.server.getWorldData().getLevelName().equals("MirrorMoon-JX3-Backpack-Validation"), "Guide fixture requires the disposable world");
        var r = RpgServer.get(p.server); var c = r.character(p);
        originalHeart = c.activeKungfu; originalLevel = c.stats.level; originalCultivation = c.cultivation;
        var definitions = new ArrayList<SkillDefinition>();
        for (int mount : List.of(10026, 10062)) {
            var existing = r.library.all().stream().filter(s -> s.kungfu.heart() && s.ui.schoolId == 1 && s.kungfu.mountId == mount).findFirst().orElse(null);
            var definition = existing == null ? Jx3KungfuValidation.heart(PREFIX + "heart_" + mount, mount, true) : existing;
            if (existing == null) definitions.add(definition);
            if (mount == 10026) A = definition.id; else B = definition.id;
            previousRanks.put(definition.id, c.skillRanks.get(definition.id)); c.skillRanks.put(definition.id, 1);
        }
        var lesson = Jx3UiSkin.skillGuide().forHeart(10026, 130).get(0);
        for (int index = 0; index < 9; index++) {
            int original = lesson.talents().get(index).get(2); var nativeSkill = Jx3UiSkin.skillGuide().skills.get(original);
            var skill = new SkillDefinition(); skill.id = PREFIX + "talent_" + index; skill.name = nativeSkill.name();
            skill.description = "自定义奇穴"; skill.ui.schoolId = 1; skill.ui.mountKungfuId = 10026; skill.ui.originalSkillId = original;
            skill.ui.iconId = nativeSkill.iconId(); skill.ui.passiveIcon = true; skill.ui.talentColor = index % 4 + 1;
            skill.ui.talentKind = index < 6 ? SkillUi.TalentKind.REGULAR : SkillUi.TalentKind.MIXED;
            skill.ui.order = index; skill.kungfu.required = A; skill.growth.talentGroup = index < 6 ? "guide/regular_" + index : "guide/mixed";
            skill.growth.talentChoices = index < 6 ? 1 : 3; skill.effects.get(0).type = SkillDefinition.EffectType.PARTICLE;
            definitions.add(skill);
        }
        try { for (var skill : definitions) { r.library.publish(skill, r.library.revision(skill.id)); ids.add(skill.id); c.skillRanks.put(skill.id, 1); } }
        catch (Exception failure) { throw new IllegalStateException(failure); }
        c.activeKungfu = A; c.stats.level = 130; c.cultivation = 500; r.trainingReset(p);
        check(r.reload(), "Guide custom fixtures did not reload"); r.syncProgress(p);
    }
    public static boolean tick(int tick, Consumer<String> shot) throws Exception {
        var mc = Minecraft.getInstance();
        if (tick == 0) {
            originalScale = HudSettings.get().uiScale; originalGui = mc.options.guiScale().get(); originalMonitor = PlayerCastSettings.get().teachingMonitor;
            originalMode = com.ultimate_kevin.mirror_moon_engine.config.Config.GSON.instance().controlMode;
            HudSettings.get().uiScale = .75; mc.options.guiScale().set(2); mc.resizeDisplay();
            check(Jx3UiSkin.skillGuide() != null && Jx3UiSkin.skillGuide().lessons.size() == 272, "Embedded original teaching catalog missing");
            check(mc.getResourcePackRepository().getSelectedIds().stream().noneMatch(id -> id.startsWith("file/")), "Guide test selected an external resource pack");
            var origin = mc.getResourceManager().getResource(new net.minecraft.resources.ResourceLocation("mirror_moon_engine", "ui/jx3_skill_guide.json")).orElseThrow().sourcePackId();
            check(!origin.startsWith("file/"), "Guide catalog did not come from the installed mod");
            for (var lesson : Jx3UiSkin.skillGuide().lessons) { Jx3GuideText.parse(lesson.skillDescription()); Jx3GuideText.parse(lesson.talentDescription()); }
            server(Jx3SkillGuideValidation::prepare);
        }
        if (tick == 20) mc.setScreen(new Jx3SkillScreen(A));
        if (tick == 35) open();
        if (tick == 50) { check(panel().activeHeart() == 10026 && panel().tabCount() == 2, "Native mounted-heart/PVP guide choices differ"); sample("pve-top-gui2", shot); }
        if (tick == 60) click(panel().monitorHit());
        if (tick == 70) {
            check(PlayerCastSettings.get().teachingMonitor != originalMonitor, "Original monitor checkbox did not persist its choice");
            var saved = SkillCodec.GSON.fromJson(Files.readString(WorkshopFiles.ROOT.resolve("cast-preferences.json")), CastPreferences.class);
            check(saved.teachingMonitor == PlayerCastSettings.get().teachingMonitor, "Guide checkbox JSON differs");
            var r = panel().rect("Wnd_Content"); screen().mouseScrolled(screen().screenCoordinate(r.x() + 20), screen().screenCoordinate(r.y() + 20), -1);
        }
        if (tick == 85) sample("pve-scrolled-gui2", shot);
        if (tick == 95) {
            var s = screen(); var bar = panel().scrollGeometry(); var t = bar.thumb(); check(t != null, "Original guide scroll range missing");
            double x = s.screenCoordinate(t.x() + t.width() / 2), y = s.screenCoordinate(t.y() + t.height() / 2), end = s.screenCoordinate(bar.track().y() + bar.track().height() + t.height());
            pointer(x, y); mouse(0, true); pointer(x, end); mouse(0, false);
        }
        if (tick == 110) { check(panel().scrollPosition() == panel().scrollMaximum(), "Guide thumb did not reach the final text"); sample("pve-bottom-gui2", shot); }
        if (tick == 120) click(panel().tab(1));
        if (tick == 135) { check(panel().selectedTab() == 1, "PVP source tab did not switch"); sample("pvp-gui2", shot); }
        if (tick == 145) { HudSettings.get().uiScale = 1.25; mc.options.guiScale().set(4); mc.resizeDisplay(); }
        if (tick == 165) sample("pvp-gui4", shot);
        if (tick == 175) click(panel().tab(0));
        if (tick == 190) sample("pve-top-gui4", shot);
        if (tick == 200) {
            var p = panel(); var s = screen(); double x = s.screenCoordinate(p.bounds().x() + 40), y = s.screenCoordinate(p.bounds().y() + 5);
            pointer(x, y); mouse(0, true); pointer(s.screenCoordinate(45), s.screenCoordinate(10)); mouse(0, false);
        }
        if (tick == 215) { check(!panel().busy(), "Guide title retained drag capture"); sample("detached-gui4", shot); screen().keyPressed(GLFW.GLFW_KEY_ESCAPE, 0, 0); check(screen().guide() == null, "Escape closed the martial parent"); }
        if (tick == 230) open();
        if (tick == 245) RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.ActivateKungfu(B, A, RpgClient.REVISIONS.get(B)));
        if (tick == 270) { check(panel().activeHeart() == 10062 && panel().tabCount() == 2, "Actual heart change left old guide content"); sample("actual-heart-switched", shot); }
        if (tick == 275) server(p -> { var r = RpgServer.get(p.server); r.character(p).stats.level = 94; r.syncProgress(p); });
        if (tick == 290) { check(panel().tabCount() == 0, "Guide filled the original iron-prison level94 gap with another level or PVP data"); sample("level94", shot); }
        if (tick == 300) server(p -> { var r = RpgServer.get(p.server); r.character(p).stats.level = 95; r.syncProgress(p); });
        if (tick == 310) { check(panel().tabCount() == 2, "PVP guide did not unlock at95"); sample("level95", shot); }
        if (tick == 320) {
            com.ultimate_kevin.mirror_moon_engine.config.Config.GSON.instance().controlMode = com.ultimate_kevin.mirror_moon_engine.client.ControlMode.TRADITIONAL;
            yaw = com.ultimate_kevin.mirror_moon_engine.mod.Mod.yaw; pointer(2, 60); pointer(2, 60); mouse(1, true); pointer(28, 47);
            check(Jx3ScreenCamera.dragging(), "Guide window blocked background camera drag"); walkX = mc.player.getX(); walkZ = mc.player.getZ();
            ((com.ultimate_kevin.mirror_moon_engine.mixin.KeyboardInputAccessor) mc.keyboardHandler).mirrorMoon$keyPress(mc.getWindow().getWindow(), mc.options.keyUp.getKey().getValue(), 0, GLFW.GLFW_PRESS, 0);
        }
        if (tick == 335) {
            check(Math.abs(net.minecraft.util.Mth.wrapDegrees(com.ultimate_kevin.mirror_moon_engine.mod.Mod.yaw - yaw)) > .1 && Math.hypot(mc.player.getX() - walkX, mc.player.getZ() - walkZ) > .1, "Guide blocked camera rotation or movement");
            sample("movement-camera", shot); mouse(1, false);
            ((com.ultimate_kevin.mirror_moon_engine.mixin.KeyboardInputAccessor) mc.keyboardHandler).mirrorMoon$keyPress(mc.getWindow().getWindow(), mc.options.keyUp.getKey().getValue(), 0, GLFW.GLFW_RELEASE, 0);
        }
        if (tick == 345) {
            click(panel().rect("Btn_Close")); check(screen().guide() == null, "Guide close button closed the wrong window");
            server(p -> { var r = RpgServer.get(p.server); var c = r.character(p); check(c.cultivation == 500, "Opening guidance learned or charged a skill");
                try { for (var id : ids) { r.library.delete(id, r.library.revision(id)); c.skillRanks.remove(id); } }
                catch (Exception error) { throw new IllegalStateException(error); }
                for (var rank : previousRanks.entrySet()) { if (rank.getValue() == null) c.skillRanks.remove(rank.getKey()); else c.skillRanks.put(rank.getKey(), rank.getValue()); }
                c.activeKungfu = originalHeart; c.stats.level = originalLevel; c.cultivation = originalCultivation; r.reload(); r.syncProgress(p); });
            PlayerCastSettings.teachingMonitor(originalMonitor); mc.setScreen(null); HudSettings.get().uiScale = originalScale; mc.options.guiScale().set(originalGui); mc.resizeDisplay();
            com.ultimate_kevin.mirror_moon_engine.config.Config.GSON.instance().controlMode = originalMode;
        }
        if (tick == 365) {
            var out = mc.gameDirectory.toPath().toAbsolutePath().normalize().getParent().resolve("build"); Files.createDirectories(out.resolve("ui-port"));
            Files.writeString(out.resolve("ui-port/skill-guide-native-metrics.json"), SkillCodec.GSON.toJson(samples));
            Files.writeString(out.resolve("jx3-skill-guide-client-result.txt"), "PASS\nOriginal SkillIntroduce window; embedded272/33 teaching catalog and rich literal text; source guide button no longer learns a skill; mounted heart/level/PVP95 gates, PVE/PVP tabs, scrolling and thumb endpoint, actual native icon mask on explicitly authored passive icons, GUI2/4, independent title drag/clamp, close/Escape parent preservation, persisted checkbox, actual server heart/level updates, window movement and camera callbacks. No application transaction, recipes business, native passive metadata inference, full monitoring, mobile variant, physical input/IME or TCP acceptance claimed.\n");
            return true;
        }
        return false;
    }
}
