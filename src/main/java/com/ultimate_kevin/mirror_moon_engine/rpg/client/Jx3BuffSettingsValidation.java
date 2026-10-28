package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;
import java.nio.file.Files;
import java.util.function.Consumer;

/** One batched native settings interaction check. Excluded from the release JAR. */
public final class Jx3BuffSettingsValidation {
    private static HudLayout saved;
    private static int gui;
    private static void check(boolean ok,String message){if(!ok)throw new IllegalStateException(message);}
    private static Object field(Object object,String name)throws Exception{var f=object.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(object);}
    private static void button(String text){
        var screen=(Jx3UiSettingsScreen)Minecraft.getInstance().screen;
        var widget=screen.children().stream().filter(c->c instanceof AbstractWidget w&&w.getMessage().getString().equals(text)).map(c->(AbstractWidget)c).findFirst().orElseThrow();
        check(screen.mouseClicked(screen.screenCoordinate(widget.getX()+widget.getWidth()*.5),screen.screenCoordinate(widget.getY()+widget.getHeight()*.5),0),"Settings button not clickable: "+text);
    }
    private static void control(String section,double ratio)throws Exception{
        var screen=(Jx3UiSettingsScreen)Minecraft.getInstance().screen;var page=field(screen,"buffControls");
        var original=Jx3UiSkin.layout("settings");var r=original.rectangle(section,0,0).scaled(.5);
        double x=(int)field(page,"left")+r.x()+Math.min(r.width()-1,r.width()*ratio),y=(int)field(page,"top")+r.y()+r.height()*.5-(int)field(page,"scroll");
        check(screen.mouseClicked(screen.screenCoordinate(x),screen.screenCoordinate(y),0),"Buff settings control missed: "+section);
        screen.mouseReleased(screen.screenCoordinate(x),screen.screenCoordinate(y),0);
    }
    private static final class Probe extends Jx3ScaledScreen {
        Probe(){super(Component.literal("Buff settings display"));}
        @Override protected void initContents(){}
        @Override public boolean isPauseScreen(){return false;}
        @Override protected void renderContents(GuiGraphics g,int mx,int my,float partial){
            g.fill(0,0,width,height,0xFF16232F);
            var current=RpgClient.state;if(current==null)return;var state=current.deepCopy();var buffs=new JsonArray();
            for(int i=0;i<18;i++){var b=new JsonObject();b.addProperty("key","buff_settings_"+i);b.addProperty("name","状态显示样例");b.addProperty("type","BUFF");b.addProperty("remaining",400);b.addProperty("stacks",i%4+1);b.addProperty("skill","mirror_moon_engine:buff_settings_preview");b.addProperty("icon","");b.addProperty("iconId",324+i%2);buffs.add(b);}
            state.add("buffs",buffs);RpgClient.state=state;
            try{Jx3Hud.render(g,partial,HudSettings.get(),false);}finally{RpgClient.state=current;}
        }
    }
    public static boolean tick(int tick,Consumer<String> shot)throws Exception{
        var mc=Minecraft.getInstance();
        if(tick==5){
            check(mc.getSingleplayerServer().getWorldData().getLevelName().equals("MirrorMoon-JX3-Backpack-Validation"),"Requires disposable world");
            saved=SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(HudSettings.get()),HudLayout.class);gui=mc.options.guiScale().get();
            var layout=new HudLayout();for(var p:layout.parts.values())p.visible=false;layout.parts.get(HudLayout.Part.BUFFS).visible=true;layout.uiScale=1;
            HudSettings.set(layout);mc.options.guiScale().set(2);mc.resizeDisplay();mc.setScreen(new Jx3UiSettingsScreen(null));
        }
        if(tick==20)button("增减益效果");
        if(tick==35)shot.accept("jx3-buff-settings-top.png");
        if(tick==40){control("Image_BuffSize",1);control("Image_BuffLine",0);mc.screen.keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_RIGHT,0,0);control("CheckBox_BuffShowText",.5);control("CheckBox_BuffRightToLeft",.5);}
        if(tick==55){shot.accept("jx3-buff-settings-edited.png");var screen=(Jx3UiSettingsScreen)mc.screen;var page=field(screen,"buffControls");var clip=(Jx3Layout.Rect)field(page,"clip");screen.mouseScrolled(screen.screenCoordinate(clip.x()+10),screen.screenCoordinate(clip.y()+10),-20);}
        if(tick==70){control("Image_DebuffSize_0",0);control("CheckBox_Simplify",.5);}
        if(tick==85){shot.accept("jx3-buff-settings-bottom.png");button("应用");
            var own=HudSettings.get().buffs.get(HudLayout.Part.BUFFS);check(own.size==64&&own.lines==2&&!own.showTime&&own.rightToLeft,"Apply did not preserve independent source controls: "+SkillCodec.GSON.toJson(own));
            check(HudSettings.get().buffs.get(HudLayout.Part.TARGET_DEBUFFS).size==12&&!HudSettings.get().buffs.simplifyTargetDebuffs,"Scrolled controls did not apply");
        }
        if(tick==95)mc.setScreen(new Probe());
        if(tick==115){var paints=Jx3Buffs.paints();check(paints.size()==18&&paints.get(0).size()==32&&paints.get(0).x()>paints.get(1).x(),"Configured size/direction lost during render");shot.accept("jx3-buff-settings-large-rtl.png");}
        if(tick==125){mc.setScreen(new Jx3UiSettingsScreen(null));button("增减益效果");button("恢复默认");button("取消");check(HudSettings.get().buffs.get(HudLayout.Part.BUFFS).size==64,"Cancel applied draft defaults");}
        if(tick==140){mc.setScreen(new Jx3UiSettingsScreen(null));button("增减益效果");button("恢复默认");button("确定");check(HudSettings.get().buffs.get(HudLayout.Part.BUFFS).size==40,"Confirmed defaults not restored");mc.options.guiScale().set(4);mc.resizeDisplay();mc.setScreen(new Probe());}
        if(tick==160){check(Jx3Buffs.paints().get(0).size()==20,"GUI scale changed logical status icon size");shot.accept("jx3-buff-settings-defaults-gui4.png");}
        if(tick==175){HudSettings.set(saved);HudSettings.save();mc.options.guiScale().set(gui);mc.resizeDisplay();mc.setScreen(null);
            Files.writeString(mc.gameDirectory.toPath().getParent().resolve("build/jx3-buff-settings-client-result.txt"),"PASS\nOriginal buff settings page: native screen mouse/keyboard and scroll routing; independent own/target size, row count, countdown and direction; simplify toggle; apply, cancel and restore defaults; GUI2/4 rendering. Display probe uses synthetic local status samples. Full fold classifications/monitor/dispel and physical input/Windows/TCP remain pending.\n");return true;
        }
        return false;
    }
}
