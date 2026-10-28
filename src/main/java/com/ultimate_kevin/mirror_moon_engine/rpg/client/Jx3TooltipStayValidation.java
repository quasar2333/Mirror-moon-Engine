package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.mixin.KeyboardInputAccessor;
import com.ultimate_kevin.mirror_moon_engine.mixin.MouseInputAccessor;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillDefinition;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;
import java.nio.file.Files;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/** Native callback, real skill window, covered control and retained long-content checks. */
public final class Jx3TooltipStayValidation {
    private static SkillDefinition skill;
    private static String oldDescription;
    private static Jx3Layout.Rect covered;
    private static int scale;
    private static Boolean oldHideGui;
    private static Boolean oldCameraEnabled;
    private static Integer worldPreviousPage;
    private static final java.util.List<java.util.Map<String,Object>> worldMetrics = new java.util.ArrayList<>();
    private static void worldMetric(String stage) throws Exception {
        var client = Minecraft.getInstance(); var window = client.getWindow();
        var layout = HudSettings.get(); var frame = Jx3Tooltip.lastFrame();
        double x = client.mouseHandler.xpos() * window.getGuiScaledWidth() / window.getScreenWidth();
        double y = client.mouseHandler.ypos() * window.getGuiScaledHeight() / window.getScreenHeight();
        var data = new java.util.LinkedHashMap<String,Object>();
        data.put("stage",stage); data.put("screen",client.screen == null ? "world" : client.screen.getClass().getSimpleName());
        data.put("hudShown",RpgHud.shown()); data.put("hudReady",Jx3UiSkin.hudReady()); data.put("hideGui",client.options.hideGui);
        data.put("cameraActive",com.ultimate_kevin.mirror_moon_engine.mod.Mod.isCameraActive(client));
        data.put("activeWindow",client.isWindowActive()); data.put("grabbed",client.mouseHandler.isMouseGrabbed());
        data.put("mouseX",x); data.put("mouseY",y); data.put("guiWidth",window.getGuiScaledWidth()); data.put("guiHeight",window.getGuiScaledHeight());
        data.put("uiScale",layout.uiScale); data.put("page",layout.actionBarPage);
        data.put("slotAtPointer",Jx3Hud.slotAt(layout,x,y,window.getGuiScaledWidth(),window.getGuiScaledHeight()));
        data.put("expectedHit",Jx3Hud.slotRectangle(layout,com.ultimate_kevin.mirror_moon_engine.rpg.model.HudLayout.Part.PRIMARY,1,window.getGuiScaledWidth(),window.getGuiScaledHeight()));
        data.put("tip",frame == null ? "" : frame.source()); data.put("held",Jx3Tooltip.staying());
        worldMetrics.add(data);
        Files.writeString(client.gameDirectory.toPath().getParent().resolve("build/ui-port/tooltip-stay-world-native-metrics.json"),
                com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillCodec.GSON.toJson(worldMetrics));
    }
    private static void check(boolean value, String message) { if (!value) throw new IllegalStateException(message); }
    private static Jx3SkillScreen screen() { return (Jx3SkillScreen) Minecraft.getInstance().screen; }
    private static void mouse(double x, double y) {
        var client = Minecraft.getInstance();
        x *= client.getWindow().getScreenWidth() / (double) client.getWindow().getGuiScaledWidth();
        y *= client.getWindow().getScreenHeight() / (double) client.getWindow().getGuiScaledHeight();
        GLFW.glfwSetCursorPos(client.getWindow().getWindow(), x, y);
        ((MouseInputAccessor) client.mouseHandler).mirrorMoon$onMove(client.getWindow().getWindow(), x, y);
    }
    private static void key(int value, int action) {
        var client = Minecraft.getInstance();
        ((KeyboardInputAccessor) client.keyboardHandler).mirrorMoon$keyPress(client.getWindow().getWindow(), value,
                GLFW.glfwGetKeyScancode(value), action, action == GLFW.GLFW_RELEASE ? 0 : GLFW.GLFW_MOD_SHIFT);
    }
    private static void button(int action) {
        var client = Minecraft.getInstance();
        ((MouseInputAccessor) client.mouseHandler).mirrorMoon$onPress(client.getWindow().getWindow(), 0, action, GLFW.GLFW_MOD_SHIFT);
    }
    private static void wheel(double amount) {
        var client = Minecraft.getInstance();
        ((MouseInputAccessor) client.mouseHandler).mirrorMoon$onScroll(client.getWindow().getWindow(), 0, amount);
    }
    private static void hoverSkill() {
        var rect = screen().skillHit(skill.id);
        mouse(rect.x() + rect.width() / 2d, rect.y() + rect.height() / 2d);
    }
    private static void hoverTip() {
        var rect = Jx3Tooltip.lastFrame().bounds();
        mouse(screen().screenCoordinate(rect.contentX() + 8), screen().screenCoordinate(rect.contentY() + 8));
    }
    private static void hoverShortcut() {
        var client = Minecraft.getInstance();
        var rect = Jx3Hud.slotRectangle(HudSettings.get(), com.ultimate_kevin.mirror_moon_engine.rpg.model.HudLayout.Part.PRIMARY,
                1, client.getWindow().getGuiScaledWidth(), client.getWindow().getGuiScaledHeight());
        mouse(rect.x() + rect.width() / 2d, rect.y() + rect.height() / 2d);
    }
    private static void selectShortcutPage() {
        var client = Minecraft.getInstance(); var layout = HudSettings.get();
        worldPreviousPage = layout.actionBarPage;
        for (int attempt = 0; layout.actionBarPage != 1 && attempt < 4; attempt++) {
            var view = Jx3UiMetrics.viewport(client.getWindow().getGuiScaledWidth(), client.getWindow().getGuiScaledHeight(), layout.uiScale);
            var frame = Jx3Hud.rectangleDesign(layout, com.ultimate_kevin.mirror_moon_engine.rpg.model.HudLayout.Part.PRIMARY, view.width(), view.height());
            var control = Jx3ActionBars.control("Btn_PageDown");
            mouse(view.screen(frame.x() + (control.x() + control.width() / 2d) * frame.scale()),
                    view.screen(frame.y() + (control.y() + control.height() / 2d) * frame.scale()));
            int previous = layout.actionBarPage;
            var input = (MouseInputAccessor) client.mouseHandler;
            input.mirrorMoon$onPress(client.getWindow().getWindow(), 0, GLFW.GLFW_PRESS, 0);
            input.mirrorMoon$onPress(client.getWindow().getWindow(), 0, GLFW.GLFW_RELEASE, 0);
            check(layout.actionBarPage == com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3ActionBarSlots.page(previous, 1),
                    "Original mainbar page button did not select the skill's actual page");
        }
        check(layout.actionBarPage == 1, "HUD skill fixture did not reach page1");
    }
    private static void bounds() {
        var frame = Jx3Tooltip.lastFrame(); var screen = Minecraft.getInstance().screen;
        check(frame.bounds().x() >= 0 && frame.bounds().y() >= 0
                && frame.bounds().x() + frame.bounds().width() <= screen.width
                && frame.bounds().y() + frame.bounds().height() <= screen.height, "Held tooltip escaped actual canvas");
    }
    private static void held() {
        check(Jx3Tooltip.staying() && Jx3Tooltip.lastFrame().staying()
                && Jx3Tooltip.lastFrame().source().equals("skill:" + skill.id), "Skill ShiftStay lost or replaced its snapshot");
    }
    private static String selected() throws Exception {
        var field = Jx3SkillScreen.class.getDeclaredField("selectedId"); field.setAccessible(true);
        return (String) field.get(screen());
    }
    private static Jx3Layout.Rect coveredSkill() {
        var tip = Jx3Tooltip.lastFrame().bounds(); var view = screen().uiViewport();
        for (var other : RpgClient.LIBRARY.values()) {
            if (other.id.equals(skill.id)) continue;
            try {
                var rect = screen().skillHit(other.id);
                double x = view.local(rect.x() + rect.width() / 2d), y = view.local(rect.y() + rect.height() / 2d);
                if (x >= tip.x() && x < tip.x() + tip.width() && y >= tip.y() && y < tip.y() + tip.height()) return rect;
            } catch (java.util.NoSuchElementException absent) { /* Not in the current real catalog viewport. */ }
        }
        throw new IllegalStateException("No real skill control underneath the held tip");
    }
    private static final class EmptyScene extends Jx3ScaledScreen {
        EmptyScene() { super(Component.literal("提示场景切换验证")); }
        @Override protected void initContents() {}
        @Override public boolean isPauseScreen() { return false; }
    }
    public static void restore() {
        if (skill != null && oldDescription != null) skill.description = oldDescription;
        key(GLFW.GLFW_KEY_LEFT_SHIFT, GLFW.GLFW_RELEASE);
        key(GLFW.GLFW_KEY_RIGHT_SHIFT, GLFW.GLFW_RELEASE);
        if (oldHideGui != null) Minecraft.getInstance().options.hideGui = oldHideGui;
        if (oldCameraEnabled != null) com.ultimate_kevin.mirror_moon_engine.mod.Mod.setEnabled(Minecraft.getInstance(), oldCameraEnabled);
        if (worldPreviousPage != null) { HudSettings.get().actionBarPage = worldPreviousPage; HudSettings.save(); }
        Jx3Tooltip.focusLost();
    }
    public static boolean tick(int tick, Consumer<String> shot) throws Exception {
        var client = Minecraft.getInstance();
        if (tick == 20) {
            worldMetrics.clear();
            worldPreviousPage = null;
            oldCameraEnabled = com.ultimate_kevin.mirror_moon_engine.mod.Mod.enabled;
            Files.deleteIfExists(client.gameDirectory.toPath().toAbsolutePath().normalize().getParent().resolve("build/jx3-tooltip-stay-client-result.txt"));
        }
        if (tick <= 810) { Jx3TooltipValidation.tick(tick, shot); return false; }
        if (tick == 815) {
            skill = RpgClient.LIBRARY.get(RpgClient.slot(1).id); check(skill != null, "Existing skill missing");
            oldDescription = skill.description;
            skill.description = IntStream.rangeClosed(1, 90).mapToObj(i -> "第" + i + "段：现有自定义技能长说明，保留每一行内容供留驻滚动验收。").collect(Collectors.joining("\n"));
            client.setScreen(SkillBookScreen.create(skill.id));
        }
        if (tick == 825) hoverSkill();
        if (tick == 835) {
            bounds(); var frame = Jx3Tooltip.lastFrame();
            check(frame.source().equals("skill:" + skill.id) && frame.contentHeight() > frame.bounds().contentHeight()
                    && frame.bounds().width() > 115 && frame.bounds().width() <= 212, "Original400px long skill layout missing");
            key(GLFW.GLFW_KEY_LEFT_SHIFT, GLFW.GLFW_PRESS);
        }
        if (tick == 845) { held(); covered = coveredSkill(); mouse(covered.x() + covered.width() / 2d, covered.y() + covered.height() / 2d); }
        if (tick == 855) {
            held(); check(selected().equals(skill.id), "Hover changed actual selected skill");
            button(GLFW.GLFW_PRESS); button(GLFW.GLFW_RELEASE);
            check(selected().equals(skill.id), "Held tip click reached covered real skill control");
            shot.accept("jx3-skill-tip-shift-stay.png");
        }
        if (tick == 865) { hoverTip(); wheel(-1000); }
        if (tick == 875) {
            held(); var frame = Jx3Tooltip.lastFrame();
            check(frame.scrollOffset() == frame.contentHeight() - frame.bounds().contentHeight(), "Long skill tip bottom cannot be reached");
            shot.accept("jx3-skill-tip-scroll-last-lines.png");
        }
        if (tick == 880) {
            scale = client.options.guiScale().get(); client.options.guiScale().set(4); client.resizeDisplay();
        }
        if (tick == 885) { held(); bounds(); hoverTip(); wheel(1000); }
        if (tick == 895) {
            held(); check(Jx3Tooltip.lastFrame().scrollOffset() == 0, "Long skill tip top cannot be restored");
            shot.accept("jx3-skill-tip-shift-gui4.png");
            key(GLFW.GLFW_KEY_RIGHT_SHIFT, GLFW.GLFW_PRESS); key(GLFW.GLFW_KEY_LEFT_SHIFT, GLFW.GLFW_RELEASE);
        }
        if (tick == 905) { held(); button(GLFW.GLFW_PRESS); key(GLFW.GLFW_KEY_RIGHT_SHIFT, GLFW.GLFW_RELEASE); button(GLFW.GLFW_RELEASE); mouse(1, 1); }
        if (tick == 915) { check(!Jx3Tooltip.staying(), "Both Shift releases did not hide the retained tip"); client.options.guiScale().set(scale); client.resizeDisplay(); hoverSkill(); }
        if (tick == 925) key(GLFW.GLFW_KEY_LEFT_SHIFT, GLFW.GLFW_PRESS);
        if (tick == 935) { held(); mouse(1, 1); client.setScreen(new Jx3ChatScreen("未发送的聊天草稿")); }
        if (tick == 945) { held(); bounds(); check(client.screen instanceof Jx3ChatScreen chat && chat.messageInput().getValue().equals("未发送的聊天草稿"), "Actual chat scene lost its draft or held skill tip"); shot.accept("jx3-skill-tip-original-chat-stay.png"); }
        if (tick == 950) { key(GLFW.GLFW_KEY_LEFT_SHIFT, GLFW.GLFW_RELEASE); check(!Jx3Tooltip.staying(), "Global tip was not hidden after Shift release"); client.setScreen(SkillBookScreen.create(skill.id)); }
        if (tick == 955) hoverSkill();
        if (tick == 965) key(GLFW.GLFW_KEY_LEFT_SHIFT, GLFW.GLFW_PRESS);
        if (tick == 975) { held(); client.setWindowActive(false); check(!Jx3Tooltip.staying(), "Focus loss left a stuck held tip"); client.setWindowActive(true); mouse(1, 1); }
        if (tick == 985) { restore(); client.screen.onClose(); Jx3Tooltip.dismiss(); }
        if (tick == 990) {
            com.ultimate_kevin.mirror_moon_engine.mod.Mod.setEnabled(client, true);
            check(client.screen == null && com.ultimate_kevin.mirror_moon_engine.mod.Mod.isCameraActive(client),
                    "HUD tooltip fixture requires the normal active camera and a living player");
            hoverShortcut();
            worldMetric("world-camera-enabled");
        }
        if (tick == 992) { selectShortcutPage(); worldMetric("world-original-page-button-selected"); }
        if (tick == 995) { hoverShortcut(); worldMetric("world-pointer-settled"); shot.accept("jx3-skill-tip-world-hover-before-shift.png"); }
        if (tick == 1000) {
            worldMetric("world-before-shift");
            check(Jx3Tooltip.lastFrame() != null && Jx3Tooltip.lastFrame().source().equals("skill:" + skill.id), "Actual HUD skill tip did not use the shared renderer; see world pointer metrics");
            key(GLFW.GLFW_KEY_LEFT_SHIFT, GLFW.GLFW_PRESS);
            worldMetric("world-shift-pressed");
        }
        if (tick == 1010) { held(); mouse(1, 1); }
        if (tick == 1020) { held(); shot.accept("jx3-skill-tip-world-shift.png"); }
        if (tick == 1030) {
            var rect = Jx3Tooltip.lastFrame().bounds();
            var view = Jx3UiMetrics.viewport(client.getWindow().getGuiScaledWidth(), client.getWindow().getGuiScaledHeight(), HudSettings.get().uiScale);
            mouse(view.screen(rect.contentX() + 8), view.screen(rect.contentY() + 8));
            check(Jx3Tooltip.worldButton(client, 0, true), "Held world tip did not capture a press at its actual cursor");
            key(GLFW.GLFW_KEY_LEFT_SHIFT, GLFW.GLFW_RELEASE);
            check(Jx3Tooltip.worldButton(client, 0, false), "Retained world mouse release leaked after Shift was released");
            mouse(1, 1);
        }
        if (tick == 1040) hoverShortcut();
        if (tick == 1045) key(GLFW.GLFW_KEY_LEFT_SHIFT, GLFW.GLFW_PRESS);
        if (tick == 1050) { held(); oldHideGui = client.options.hideGui; client.options.hideGui = true; }
        if (tick == 1060) { check(!Jx3Tooltip.staying(), "Hidden HUD retained an invisible interactive tip"); client.options.hideGui = oldHideGui; key(GLFW.GLFW_KEY_LEFT_SHIFT, GLFW.GLFW_RELEASE); mouse(1, 1); }
        if (tick == 1070) restore();
        if (tick == 1080) {
            Files.writeString(client.gameDirectory.toPath().toAbsolutePath().normalize().getParent().resolve("build/jx3-tooltip-stay-client-result.txt"),
                    "PASS\nProtocol "+com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork.protocolVersion()+" native bank/item/image/deferred/skill baseline; original Skill.lua400px normal width, ShiftStay and hidden share footer; real keyboard/mouse callbacks hold existing custom skill, prevent replacement and covered skill selection, reach all long-description lines by scrolling, retain/reflow snapshot in GUI4 and across original window owners, release only after both Shift keys, preserve captured mouse release, and clear on focus loss; actual HUD skill stay, world press/release routing and hidden-HUD cleanup. Shared skill text uses rank-adjusted values and configured resource names. Item source/copy/preview eligibility, glossary/linked tips, unsupported legacy screens, exact engine CorrectPos/wheel units and physical input remain pending. Normal ImageType10 background now uses verified source cuts and alpha212.\n");
            return true;
        }
        return false;
    }
}
