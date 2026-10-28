package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.HudLayout;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillCodec;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgDesktopMenu;
import com.ultimate_kevin.mirror_moon_engine.mixin.MouseInputAccessor;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;
import java.nio.file.Files;
import java.util.function.Consumer;

/** One focused read-only browser workflow in the owned world; excluded from release. */
public final class Jx3CraftIntroValidation {
    private static int phase, entered, gui;
    private static HudLayout saved;
    private static String serverBefore;
    private static void check(boolean ok, String why) { if (!ok) throw new IllegalStateException(why); }
    private static Jx3DesktopScreen<?> desktop() { return (Jx3DesktopScreen<?>)Minecraft.getInstance().screen; }
    private static Jx3CraftIntroScreen screen() { return (Jx3CraftIntroScreen)desktop().window(RpgDesktopMenu.CRAFT_INTRO); }
    private static Jx3LifeCraftScreen life() { return (Jx3LifeCraftScreen)desktop().window(RpgDesktopMenu.LIFE_CRAFT); }
    private static void pointer(double x, double y) {
        var mc = Minecraft.getInstance(); var w = mc.getWindow();
        ((MouseInputAccessor)mc.mouseHandler).mirrorMoon$onMove(w.getWindow(), x*w.getScreenWidth()/w.getGuiScaledWidth(), y*w.getScreenHeight()/w.getGuiScaledHeight());
    }
    private static void mouse(boolean down) { var mc=Minecraft.getInstance(); ((MouseInputAccessor)mc.mouseHandler).mirrorMoon$onPress(mc.getWindow().getWindow(), 0, down?GLFW.GLFW_PRESS:GLFW.GLFW_RELEASE, 0); }
    private static void hover(Jx3Layout.Rect r) { pointer(r.x()+r.width()/2d, r.y()+r.height()/2d); }
    private static void click(Jx3Layout.Rect r) { hover(r); mouse(true); mouse(false); }
    private static void photo(String name) { var mc=Minecraft.getInstance(); net.minecraft.client.Screenshot.grab(mc.gameDirectory,name,mc.getMainRenderTarget(),ignored->{}); }
    private static String state() throws Exception {
        var mc=Minecraft.getInstance();
        return mc.getSingleplayerServer().submit(() -> {
            var p=mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID());
            var r=com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgServer.get(p.server); var c=r.character(p);
            return SkillCodec.GSON.toJson(java.util.List.of(c.copper, c.loadout, c.lifeCraftShortcuts, c.itemShortcuts))
                    +p.getInventory().save(new net.minecraft.nbt.ListTag());
        }).get();
    }
    public static boolean tick(int tick, Consumer<String> shot) throws Exception {
        var mc=Minecraft.getInstance(); check(tick<800, "Craft introduction timed out at "+phase);
        if(tick-entered<25)return false;
        switch(phase) {
            case 0 -> {
                check(mc.getSingleplayerServer().getWorldData().getLevelName().equals("MirrorMoon-JX3-Backpack-Validation"), "Disposable world required");
                saved=SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(HudSettings.get()),HudLayout.class); gui=mc.options.guiScale().get();
                HudSettings.get().uiScale=1; mc.options.guiScale().set(2); mc.resizeDisplay(); mc.setScreen(null);
                serverBefore=state(); Jx3LifeCraftScreen.open();
            }
            case 1 -> { check(life()!=null,"Life overview did not open"); click(life().controlHit("Btn_Help")); }
            case 2 -> {
                check(screen()!=null&&screen().selectedId()==6&&screen().categoryId()==1,"Original initial manufacturing page missing");
                check(Jx3ScreenMovement.allows(mc)&&!Jx3ScreenMovement.typing(desktop()),"Help blocks normal-window input");
                photo("jx3-craft-intro-forging-gui2.png"); hover(screen().controlHit("Handle_ProductMod"));
            }
            case 3 -> { photo("jx3-craft-intro-product-tip.png"); click(screen().controlHit("Handle_About")); }
            case 4 -> { check(screen().selectedId()==1&&screen().categoryId()==2,"Forging did not link to mining"); photo("jx3-craft-intro-gathering.png"); click(screen().entryHit(2)); }
            case 5 -> { check(screen().selectedId()==2,"Gathering icon selection missed"); click(screen().controlHit("Handle_About")); }
            case 6 -> { check(screen().selectedId()==7&&screen().categoryId()==1,"Herbalism did not link back to medicine"); click(screen().controlHit("Btn_Right")); }
            case 7 -> { check(screen().categoryId()==2,"Next category missed"); click(screen().controlHit("Btn_Right")); }
            case 8 -> { check(screen().categoryId()==3&&screen().selectedId()==100,"Other craft page missing"); photo("jx3-craft-intro-treasure.png"); click(screen().entryHit(300)); }
            case 9 -> { check(screen().selectedId()==300,"Original mount help ID lost"); HudSettings.get().uiScale=1.25;mc.options.guiScale().set(4);mc.resizeDisplay(); }
            case 10 -> { check(screen().selectedId()==300,"Resize reset selected help page"); photo("jx3-craft-intro-mount-gui4.png"); var r=screen().desktopBounds();pointer(r.x()+60,r.y()+5);mouse(true);pointer(-100,-100);mouse(false); }
            case 11 -> { var r=screen().desktopBounds();check(r.x()==0&&r.y()==0,"Help drag did not clamp to screen");photo("jx3-craft-intro-dragged-gui4.png");desktop().keyPressed(GLFW.GLFW_KEY_ESCAPE,0,0); }
            case 12 -> { check(screen()==null&&life()!=null,"Escape closed parent overview");click(life().controlHit("Btn_Help")); }
            case 13 -> { check(screen().selectedId()==6,"Reopened guide retained stale transition");click(screen().entryHit(5)); }
            case 14 -> { check(screen().selectedId()==5,"Tailoring selection missed");photo("jx3-craft-intro-tailoring-gui4.png");click(screen().controlHit("Btn_OK")); }
            case 15 -> { check(screen()==null&&life()!=null,"I-know button did not close only help");hover(life().entryHit(6)); }
            case 16 -> { photo("jx3-craft-intro-overview-description.png");check(serverBefore.equals(state()),"Read-only help changed inventory, currency or skill bindings");desktop().onClose();HudSettings.set(saved);mc.options.guiScale().set(gui);mc.resizeDisplay();
                Files.writeString(mc.gameDirectory.toPath().getParent().resolve("build/jx3-craft-intro-client-result.txt"),"PASS: original help entry; three categories; forging/mining and herbalism/medicine links; product tooltip; mount ID300 source label; GUI2/4 plus UI1.25; drag clamp; Escape/OK preserve overview; read-only inventory/currency/skill conservation. Eight screenshots. Controlled native mouse callbacks; physical input/IME, external TCP and complete profession gameplay remain unverified.\n");return true; }
        }
        phase++;entered=tick;return false;
    }
}
