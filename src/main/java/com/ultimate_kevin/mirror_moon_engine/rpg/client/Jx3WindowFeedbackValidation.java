package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.mixin.MouseInputAccessor;
import com.ultimate_kevin.mirror_moon_engine.mod.Mod;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import org.lwjgl.glfw.GLFW;
import java.nio.file.Files;
import java.util.UUID;
import java.util.function.Consumer;

/** Native GLFW callbacks and render frames in the owned disposable client; excluded from releases. */
public final class Jx3WindowFeedbackValidation {
    private static HudLayout saved;
    private static com.ultimate_kevin.mirror_moon_engine.client.ControlMode savedMode;
    private static long normalFrames,editorFrames;
    private static float yaw,pitch;
    private static double pointerX,pointerY,originalX,originalY,panX,walkX,walkZ;
    private static UUID selected;
    private static int inventoryCount;
    private static void check(boolean value,String message){if(!value)throw new IllegalStateException(message);}
    private static void pointer(double x,double y){var mc=Minecraft.getInstance();((MouseInputAccessor)mc.mouseHandler).mirrorMoon$onMove(mc.getWindow().getWindow(),x*mc.getWindow().getScreenWidth()/mc.getWindow().getGuiScaledWidth(),y*mc.getWindow().getScreenHeight()/mc.getWindow().getGuiScaledHeight());}
    private static void mouse(int button,boolean down){var mc=Minecraft.getInstance();((MouseInputAccessor)mc.mouseHandler).mirrorMoon$onPress(mc.getWindow().getWindow(),button,down?GLFW.GLFW_PRESS:GLFW.GLFW_RELEASE,0);}
    private static void beginCamera(int button,double x,double y){yaw=Mod.yaw;pitch=Mod.pitch;pointer(x,y);pointer(x,y);mouse(button,true);pointer(x+24,y-12);check(Jx3ScreenCamera.dragging(),"Native window-background press did not become camera drag");}
    private static void cameraMoved(String window){var mc=Minecraft.getInstance();check(mc.screen!=null&&Math.abs(net.minecraft.util.Mth.wrapDegrees(Mod.yaw-yaw))>.1,window+" blocked camera yaw");check(GLFW.glfwGetInputMode(mc.getWindow().getWindow(),GLFW.GLFW_CURSOR)==GLFW.GLFW_CURSOR_DISABLED,window+" did not capture the cursor");check(Mod.lockOnTarget!=null&&Mod.lockOnTarget.getUUID().equals(selected),window+" changed selected target");}
    private static void releaseCamera(int button){mouse(button,false);check(!Jx3ScreenCamera.dragging(),"Camera release left drag held");check(GLFW.glfwGetInputMode(Minecraft.getInstance().getWindow().getWindow(),GLFW.GLFW_CURSOR)==GLFW.GLFW_CURSOR_NORMAL,"Camera release did not restore UI cursor");}
    private static int items(){var mc=Minecraft.getInstance();return mc.player.containerMenu.slots.stream().mapToInt(s->s.getItem().getCount()).sum()+mc.player.containerMenu.getCarried().getCount();}
    private static Jx3BackpackScreen<?> bag(){return (Jx3BackpackScreen<?>)Minecraft.getInstance().screen;}
    private static void baseline(){normalFrames=Jx3Hud.normalFrames();editorFrames=Jx3Hud.editorFrames();originalX=HudSettings.get().parts.get(HudLayout.Part.PRIMARY).x;originalY=HudSettings.get().parts.get(HudLayout.Part.PRIMARY).y;}
    private static void hiddenPreview(boolean hidden){
        var mc=Minecraft.getInstance();var draft=Jx3Hud.editedLayout();
        check(mc.screen instanceof Jx3HudLayoutScreen,"Layout entry did not use the original editor");
        check(draft.parts.get(HudLayout.Part.PRIMARY).visible!=hidden,"Delete did not toggle the draft primary bar");
        check(Jx3Hud.editorParts().contains(HudLayout.Part.PRIMARY)!=hidden,"Hidden draft bar left painted content behind");
        for(var part:Jx3Hud.editorParts())check(draft.parts.get(part).visible,"Hidden part was painted in the editor: "+part);
        for(var part:java.util.List.of(HudLayout.Part.CUSTOM1,HudLayout.Part.CUSTOM2))
            if(!draft.parts.get(part).visible)check(!Jx3Hud.editorParts().contains(part),"Hidden custom bar still painted a duplicate preview");
        check(HudSettings.get().parts.get(HudLayout.Part.PRIMARY).visible==saved.parts.get(HudLayout.Part.PRIMARY).visible,"Draft visibility changed committed settings");
        String help=RpgHud.partName(HudLayout.Part.PRIMARY)+(hidden?"（隐藏）":"")+"\n拖动 · 滚轮缩放 · Delete 开关 · Esc 取消";
        var flow=Jx3OriginalText.flow(Jx3UiSkin.layout("custom_ui"),"Text_Msg",help,157,20);
        check(flow.rows().size()==2&&flow.height()<=20,"Selected-part help does not fit the original message control");
    }
    private static void preview(){var mc=Minecraft.getInstance();check(Jx3Hud.normalFrames()==normalFrames,"Saved HUD still rendered behind layout editor");check(Jx3Hud.editorFrames()>editorFrames,"Draft HUD was not rendered");double scale=mc.screen instanceof Jx3ScaledScreen s?s.uiViewport().scale():Jx3UiMetrics.viewport(mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight(),HudSettings.get().uiScale).scale();check(Math.abs(Jx3Hud.editorCanvasScale()-scale)<.001,"Editor applied UI scale twice");check(Jx3Hud.editedLayout()!=HudSettings.get(),"Editor rendered committed layout instead of draft");}
    private static void dragPrimary(){
        var mc=Minecraft.getInstance();var layout=Jx3Hud.editedLayout();boolean scaled=mc.screen instanceof Jx3ScaledScreen;var screen=scaled?(Jx3ScaledScreen)mc.screen:null;
        int w=scaled?screen.uiViewport().width():mc.getWindow().getGuiScaledWidth(),h=scaled?screen.uiViewport().height():mc.getWindow().getGuiScaledHeight();
        var r=scaled?Jx3Hud.rectangleDesign(layout,HudLayout.Part.PRIMARY,w,h):RpgHud.rectangle(layout,HudLayout.Part.PRIMARY,w,h);boolean found=false;
        for(int iy=1;iy<8&&!found;iy++)for(int ix=1;ix<12&&!found;ix++){
            double x=r.x()+r.width()*ix/12d,y=r.y()+r.height()*iy/8d;HudLayout.Part hit=null;var parts=HudLayout.Part.values();
            for(int i=parts.length-1;i>=0;i--){var p=parts[i];if(scaled&&(p==HudLayout.Part.ENEMIES||p==HudLayout.Part.FEED))continue;if((scaled?Jx3Hud.rectangleDesign(layout,p,w,h):RpgHud.rectangle(layout,p,w,h)).contains(x,y)){hit=p;break;}}
            if(hit==HudLayout.Part.PRIMARY){pointerX=scaled?screen.screenCoordinate(x):x;pointerY=scaled?screen.screenCoordinate(y):y;found=true;}
        }
        check(found,"No usable pointer position on primary HUD draft");pointer(pointerX,pointerY);pointer(pointerX,pointerY);mouse(0,true);
        pointer(pointerX+20,pointerY-90);mouse(0,false);
    }
    private static void unchanged(){var p=HudSettings.get().parts.get(HudLayout.Part.PRIMARY);check(p.x==originalX&&p.y==originalY,"Preview drag committed before confirmation");var draft=Jx3Hud.editedLayout().parts.get(HudLayout.Part.PRIMARY);check(Math.abs(draft.x-originalX)+Math.abs(draft.y-originalY)>.01,"Native layout drag did not move primary HUD");}
    private static void button(String label){var s=(Jx3ScaledScreen)Minecraft.getInstance().screen;var w=s.children().stream().filter(e->e instanceof AbstractWidget a&&a.getMessage().getString().equals(label)).map(e->(AbstractWidget)e).findFirst().orElseThrow();pointer(s.screenCoordinate(w.getX()+w.getWidth()/2d),s.screenCoordinate(w.getY()+w.getHeight()/2d));mouse(0,true);mouse(0,false);}
    public static boolean tick(int tick,Consumer<String> shot)throws Exception{
        var mc=Minecraft.getInstance();
        if(tick==5){savedMode=com.ultimate_kevin.mirror_moon_engine.config.Config.GSON.instance().controlMode;com.ultimate_kevin.mirror_moon_engine.config.Config.GSON.instance().controlMode=com.ultimate_kevin.mirror_moon_engine.client.ControlMode.TRADITIONAL;Files.deleteIfExists(mc.gameDirectory.toPath().toAbsolutePath().normalize().getParent().resolve("build/jx3-window-feedback-client-result.txt"));saved=SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(HudSettings.get()),HudLayout.class);selected=Mod.lockOnTarget.getUUID();mc.setScreen(new Jx3CharacterScreen(mc.player));}
        if(tick==10){beginCamera(1,4,mc.getWindow().getGuiScaledHeight()*.3);walkX=mc.player.getX();walkZ=mc.player.getZ();((com.ultimate_kevin.mirror_moon_engine.mixin.KeyboardInputAccessor)mc.keyboardHandler).mirrorMoon$keyPress(mc.getWindow().getWindow(),mc.options.keyUp.getKey().getValue(),0,GLFW.GLFW_PRESS,0);}
        if(tick==20){cameraMoved("Character window");check(Math.hypot(mc.player.getX()-walkX,mc.player.getZ()-walkZ)>.1,"Window camera blocked simultaneous movement");shot.accept("jx3-window-character-camera.png");}
        if(tick==25){com.ultimate_kevin.mirror_moon_engine.config.Config.GSON.instance().controlMode=com.ultimate_kevin.mirror_moon_engine.client.ControlMode.JOYSTICK;((com.ultimate_kevin.mirror_moon_engine.mixin.KeyboardInputAccessor)mc.keyboardHandler).mirrorMoon$keyPress(mc.getWindow().getWindow(),mc.options.keyUp.getKey().getValue(),0,GLFW.GLFW_RELEASE,0);releaseCamera(1);mc.screen.onClose();mc.setScreen(new InventoryScreen(mc.player));}
        if(tick==40){check(mc.screen instanceof Jx3BackpackScreen<?>,"Real bag missing for window camera check");inventoryCount=items();beginCamera(1,4,mc.getWindow().getGuiScaledHeight()*.3);}
        if(tick==50){cameraMoved("Backpack window");check(items()==inventoryCount&&bag().getMenu().getCarried().isEmpty(),"Window camera drag changed inventory");shot.accept("jx3-window-backpack-camera.png");}
        if(tick==55){releaseCamera(1);mc.screen.onClose();mc.setScreen(SkillBookScreen.create("mirror_moon_engine:jx3_martial_validation/learn"));}
        if(tick==65)beginCamera(0,4,mc.getWindow().getGuiScaledHeight()*.3);
        if(tick==75){cameraMoved("Martial window");shot.accept("jx3-window-martial-camera.png");}
        if(tick==80){releaseCamera(0);mc.screen.onClose();mc.setScreen(new Jx3MiddleMapScreen());}
        if(tick==90){var s=(Jx3MiddleMapScreen)mc.screen;var r=s.mapBounds();panX=s.centerX();yaw=Mod.yaw;pointerX=r.x()+r.width()*.5;pointerY=r.y()+r.height()*.5;pointer(pointerX,pointerY);mouse(0,true);pointer(pointerX+15,pointerY);}
        if(tick==95){mouse(0,false);check(!Jx3ScreenCamera.dragging()&&Mod.yaw==yaw&&((Jx3MiddleMapScreen)mc.screen).centerX()!=panX,"Map pan was stolen by window camera");beginCamera(2,pointerX,pointerY);}
        if(tick==105){cameraMoved("Middle map");shot.accept("jx3-window-map-camera.png");}
        if(tick==110){releaseCamera(2);mc.screen.onClose();mc.setScreen(new Jx3TargetFaceScreen(null,new HudLayout()));yaw=Mod.yaw;pointer(4,40);mouse(1,true);pointer(50,65);}
        if(tick==120){mouse(1,false);check(!Jx3ScreenCamera.dragging()&&yaw==Mod.yaw,"Settings allowed camera drag");mc.setScreen(new Jx3CharacterScreen(mc.player));}
        if(tick==125){beginCamera(1,4,60);mc.setWindowActive(false);check(!Jx3ScreenCamera.dragging()&&GLFW.glfwGetInputMode(mc.getWindow().getWindow(),GLFW.GLFW_CURSOR)==GLFW.GLFW_CURSOR_NORMAL,"Focus loss kept camera/cursor captured");mc.setWindowActive(true);mouse(1,false);}
        if(tick==130){beginCamera(1,4,60);mc.setScreen(new Jx3UiSettingsScreen(null));check(!Jx3ScreenCamera.dragging()&&GLFW.glfwGetInputMode(mc.getWindow().getWindow(),GLFW.GLFW_CURSOR)==GLFW.GLFW_CURSOR_NORMAL,"Screen change kept camera captured");}
        if(tick==140){mc.setScreen(null);mc.options.guiScale().set(2);mc.resizeDisplay();mc.setScreen(new Jx3HudLayoutScreen(null));}
        if(tick==150){baseline();dragPrimary();}
        if(tick==153)mc.screen.keyPressed(GLFW.GLFW_KEY_DELETE,0,0);
        if(tick==158){preview();unchanged();hiddenPreview(true);shot.accept("jx3-layout-hidden-clean-gui2.png");}
        if(tick==163)mc.screen.keyPressed(GLFW.GLFW_KEY_DELETE,0,0);
        if(tick==165){preview();unchanged();hiddenPreview(false);shot.accept("jx3-layout-draft-single-gui2.png");}
        if(tick==170)mc.screen.onClose();
        if(tick==175){check(mc.screen==null&&Jx3Hud.normalFrames()>normalFrames,"Normal HUD did not return after cancelling editor");var p=HudSettings.get().parts.get(HudLayout.Part.PRIMARY);check(p.x==originalX&&p.y==originalY,"Cancelling editor did not restore saved position");mc.setScreen(new Jx3HudLayoutScreen(null));}
        if(tick==185){baseline();dragPrimary();}
        if(tick==195){preview();unchanged();button("确定");}
        if(tick==205){check(mc.screen==null,"Editor did not close after confirmation");var p=HudSettings.get().parts.get(HudLayout.Part.PRIMARY);check(Math.abs(p.x-originalX)+Math.abs(p.y-originalY)>.01,"Confirmed draft did not apply");var loaded=HudLayoutMigration.read(Files.readString(WorkshopFiles.ROOT.resolve("hud-layout.json")));check(loaded.parts.get(HudLayout.Part.PRIMARY).x==p.x&&loaded.parts.get(HudLayout.Part.PRIMARY).y==p.y,"Confirmed position did not persist");HudSettings.set(SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(saved),HudLayout.class));mc.options.guiScale().set(4);mc.resizeDisplay();mc.setScreen(new HudLayoutScreen());}
        if(tick==215){check(mc.screen instanceof Jx3HudLayoutScreen,"Legacy layout entry still opened the previous UI");baseline();dragPrimary();}
        if(tick==230){preview();unchanged();shot.accept("jx3-layout-legacy-draft-single-gui4.png");}
        if(tick==235){mc.screen.onClose();mc.setScreen(new Jx3HudLayoutScreen(null));}
        if(tick==245){baseline();dragPrimary();}
        if(tick==247)mc.screen.keyPressed(GLFW.GLFW_KEY_DELETE,0,0);
        if(tick==252){preview();unchanged();hiddenPreview(true);shot.accept("jx3-layout-hidden-clean-gui4.png");}
        if(tick==257)mc.screen.keyPressed(GLFW.GLFW_KEY_DELETE,0,0);
        if(tick==260){preview();unchanged();hiddenPreview(false);shot.accept("jx3-layout-draft-single-gui4.png");}
        if(tick==265){mc.screen.onClose();com.ultimate_kevin.mirror_moon_engine.config.Config.GSON.instance().controlMode=savedMode;HudSettings.set(saved);HudSettings.save();Mod.yaw=yaw;Mod.pitch=pitch;check(!Jx3ScreenCamera.dragging(),"Final window camera remained active");check(com.ultimate_kevin.mirror_moon_engine.client.WorldMouseInput.pollClick()==null,"Window drag leaked a world click");Files.writeString(mc.gameDirectory.toPath().toAbsolutePath().normalize().getParent().resolve("build/jx3-window-feedback-client-result.txt"),"PASS\nNormal MouseHandler callbacks: character/backpack/martial/map camera rotation and cursor capture/release; inventory quantities and target preserved; left map pan remains map pan; settings block camera; focus and screen changes clear capture. Actual render counters: saved HUD does not render behind original or legacy layout editor; single canvas scale at GUI2/GUI4; native draft drag stays uncommitted, cancel restores, confirmation saves/reopens; normal HUD returns. Original editor respects draft hidden parts, Delete hide/show removes and restores the primary preview at GUI2/GUI4 without committing visibility; selected-part help fits the original message control and legacy entry redirects to the original panel. Physical hardware input is not claimed.\n");return true;}
        return false;
    }
}
