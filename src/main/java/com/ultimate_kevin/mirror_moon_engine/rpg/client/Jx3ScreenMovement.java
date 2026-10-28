package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3MovementKeys;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.OptionsScreen;
import net.minecraft.client.gui.screens.OptionsSubScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraftforge.client.settings.IKeyConflictContext;
import net.minecraftforge.client.settings.KeyConflictContext;
import org.lwjgl.glfw.GLFW;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/** Only movement bindings pass through non-settings windows; combat and item keys stay owned by the UI. */
public final class Jx3ScreenMovement {
    private static final Jx3MovementKeys KEYS = new Jx3MovementKeys();
    private static final Map<KeyMapping, IKeyConflictContext> CONTEXTS = new IdentityHashMap<>();
    private static boolean hadScreen;
    private Jx3ScreenMovement() {}

    public static boolean settings(Screen screen) {
        return screen instanceof OptionsScreen || screen instanceof OptionsSubScreen
                || screen instanceof Jx3UiSettingsScreen || screen instanceof Jx3TargetFaceScreen
                || screen instanceof Jx3GraphicsSettingsScreen || screen instanceof Jx3SoundSettingsScreen
                || screen instanceof Jx3HotkeyScreen || screen instanceof Jx3HudLayoutScreen
                || screen instanceof HudLayoutScreen || screen instanceof Jx3ChatSettingsScreen;
    }
    public static boolean allows(Minecraft mc) {
        return mc.player != null && mc.level != null && RpgClient.ready && RpgClient.connected()
                && Jx3UiSkin.hudReady() && mc.getOverlay() == null && !settings(mc.screen);
    }
    private static boolean editing(GuiEventListener element) {
        if (element instanceof EditBox box) return box.isFocused();
        return element instanceof ContainerEventHandler group && group.getFocused() != element && editing(group.getFocused());
    }
    public static boolean typing(Screen screen) {
        if(screen instanceof Jx3DesktopScreen<?> desktop)return typing(desktop.front());
        return screen != null && (editing(screen) || screen instanceof Jx3BackpackScreen<?> bag && bag.textInputActive()
                || screen instanceof net.minecraft.client.gui.screens.inventory.BookEditScreen
                || screen instanceof net.minecraft.client.gui.screens.inventory.AbstractSignEditScreen);
    }
    public static boolean ownsKey(int key,int scan) {
        var mc=Minecraft.getInstance();
        return mc.screen!=null&&allows(mc)&&!typing(mc.screen)&&bindings(mc).stream().anyMatch(binding->binding.matches(key,scan));
    }
    public static void key(int code, int scan, int action) {
        if (action == GLFW.GLFW_RELEASE) KEYS.release(code, scan);
        else if (action == GLFW.GLFW_PRESS || action == GLFW.GLFW_REPEAT) {
            var mc = Minecraft.getInstance();
            KEYS.press(code, scan, settings(mc.screen) || typing(mc.screen));
        }
    }
    private static List<KeyMapping> bindings(Minecraft mc) {
        return List.of(mc.options.keyUp, mc.options.keyDown, mc.options.keyLeft, mc.options.keyRight,
                mc.options.keyJump, mc.options.keyShift, mc.options.keySprint);
    }
    public static void update() {
        var mc = Minecraft.getInstance();
        boolean enabled = allows(mc) && mc.isWindowActive();
        boolean window = enabled && mc.screen != null;
        if (window) for (var binding : bindings(mc)) {
            CONTEXTS.putIfAbsent(binding, binding.getKeyConflictContext());
            binding.setKeyConflictContext(KeyConflictContext.UNIVERSAL);
        }
        else { CONTEXTS.forEach(KeyMapping::setKeyConflictContext); CONTEXTS.clear(); }
        if (mc.screen != null || hadScreen) for (var binding : bindings(mc))
            binding.setDown(enabled && KEYS.down(binding::matches));
        hadScreen = mc.screen != null;
    }
    public static void focusLost() {
        KEYS.clear();
        CONTEXTS.forEach((binding, context) -> { binding.setKeyConflictContext(context); binding.setDown(false); });
        CONTEXTS.clear(); hadScreen = false;
    }
}
