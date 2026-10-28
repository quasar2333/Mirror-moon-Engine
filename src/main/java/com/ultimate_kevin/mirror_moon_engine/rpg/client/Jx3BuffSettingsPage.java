package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.HudLayout;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

/** Original buff settings page, clipped and scrolled in the original content viewport. */
final class Jx3BuffSettingsPage {
    private final Jx3Layout original=Jx3UiSkin.layout("settings");
    private final List<AbstractWidget> widgets=new ArrayList<>();
    private final Map<String,IntSupplier> values=new HashMap<>();
    private final JsonObject definition;
    private final List<String> contentSections;
    private final int left,top;
    private final Jx3Layout.Rect clip,track;
    private final int maxScroll;
    private int scroll;
    private boolean scrollDrag;
    private AbstractWidget pressed,focused;

    static boolean ready(){return Jx3UiSkin.layout("settings")!=null&&Jx3UiSkin.has("buff_settings/btn_buffsize_normal");}
    Jx3BuffSettingsPage(HudLayout draft,int left,int top){
        this.left=left;this.top=top;
        try(var in=Minecraft.getInstance().getResourceManager().open(new ResourceLocation("mirror_moon_engine","ui/jx3_buff_settings.json"))){
            definition=JsonParser.parseString(new String(in.readNBytes(65536),StandardCharsets.UTF_8)).getAsJsonObject();
        }catch(java.io.IOException error){throw new IllegalStateException("原状态栏设置不可用",error);}
        contentSections=original.names().stream().filter(this::content).toList();
        clip=rect("WndContainer_BuffList");track=rect("Scroll_List_BuffList");
        var bottom=rect("WndContainer_DebuffTitle_0");maxScroll=Math.max(0,bottom.y()+bottom.height()-clip.y()-clip.height());
        list(draft,HudLayout.Part.BUFFS,"Buff","");
        list(draft,HudLayout.Part.DEBUFFS,"Debuff","");
        list(draft,HudLayout.Part.TARGET_BUFFS,"Buff","_0");
        list(draft,HudLayout.Part.TARGET_DEBUFFS,"Debuff","_0");
        check("CheckBox_Simplify",()->draft.buffs.simplifyTargetDebuffs,()->draft.buffs.simplifyTargetDebuffs=!draft.buffs.simplifyTargetDebuffs);
    }
    String title(){return definition.getAsJsonObject("labels").get("Text_Buff").getAsString();}
    private void list(HudLayout draft,HudLayout.Part part,String name,String suffix){
        var settings=draft.buffs.get(part);
        check("CheckBox_"+name+"ShowText"+suffix,()->settings.showTime,()->settings.showTime=!settings.showTime);
        if(part==HudLayout.Part.BUFFS||part==HudLayout.Part.DEBUFFS)check("CheckBox_"+name+"RightToLeft"+suffix,()->settings.rightToLeft,()->settings.rightToLeft=!settings.rightToLeft);
        slider(name+"Line"+suffix,()->settings.lines,value->settings.lines=value);
        slider(name+"Size"+suffix,()->settings.size,value->settings.size=value);
    }
    private Jx3Layout.Rect rect(String section){var r=original.rectangle(section,0,0).scaled(.5);return new Jx3Layout.Rect(left+r.x(),top+r.y(),r.width(),r.height());}
    private static String sprite(String section){return "buff_settings/"+section.toLowerCase(Locale.ROOT);}
    private boolean content(String section){
        var visited=new HashSet<String>();String current=section;
        while(!current.isEmpty()&&visited.add(current)){
            // Folding requires the original per-effect collapse classification, still pending.
            if(current.equals("WndContainer_AllBuffFold")||current.equals("CheckBox_DebuffRightToLeft_0"))return false;
            if(current.equals("WndContainer_BuffList"))return true;
            current=original.value(current,"._Parent","");
        }
        return false;
    }
    private void check(String section,BooleanSupplier read,Runnable toggle){
        var at=rect(section);
        widgets.add(new AbstractButton(at.x(),at.y(),at.width(),at.height(),Component.literal(section)){
            @Override public void onPress(){toggle.run();}
            @Override public void renderWidget(GuiGraphics g,int x,int y,float partial){
                String state=read.getAsBoolean()?(isHovered()?"checked_hover":"checked"):(isHovered()?"hover":"normal");
                Jx3UiSkin.drawState(g,sprite(section),state,getX()+Math.round(original.number(section,"ImageRelX",0)*.5f),getY()+Math.round(original.number(section,"ImageRelY",0)*.5f),
                        Math.round(original.number(section,"ImageWidth",20)*.5f),Math.round(original.number(section,"ImageHeight",20)*.5f));
            }
            @Override protected void updateWidgetNarration(net.minecraft.client.gui.narration.NarrationElementOutput out){defaultButtonNarrationText(out);}
        });
    }
    private void slider(String name,IntSupplier read,IntConsumer write){
        var source=definition.getAsJsonObject("tables").getAsJsonObject("scrolls").getAsJsonObject("Scroll_"+name);
        int min=source.get("start").getAsInt(),range=source.get("step").getAsInt();
        values.put(source.get("textname").getAsString(),read);
        var at=rect("Image_"+name);int thumb=Math.round(original.number("Btn_"+name,"Width",40)*.5f);
        widgets.add(new AbstractSliderButton(at.x(),at.y(),at.width(),at.height(),Component.literal(name),(read.getAsInt()-min)/(double)range){
            private boolean down;
            @Override protected void updateMessage(){}
            @Override protected void applyValue(){int selected=min+(int)Math.round(value*range);value=(selected-min)/(double)range;write.accept(selected);}
            private void at(double x){value=Math.max(0,Math.min(1,(x-getX()-thumb*.5)/Math.max(1,getWidth()-thumb)));applyValue();}
            @Override public boolean mouseClicked(double x,double y,int button){if(!super.mouseClicked(x,y,button))return false;down=true;at(x);return true;}
            @Override public boolean mouseReleased(double x,double y,int button){down=false;return super.mouseReleased(x,y,button);}
            @Override protected void onDrag(double x,double y,double dx,double dy){at(x);}
            @Override public boolean keyPressed(int key,int scan,int modifiers){
                if(key==org.lwjgl.glfw.GLFW.GLFW_KEY_LEFT||key==org.lwjgl.glfw.GLFW.GLFW_KEY_RIGHT){
                    value=Math.max(0,Math.min(1,value+(key==org.lwjgl.glfw.GLFW.GLFW_KEY_LEFT?-1:1d)/range));applyValue();return true;
                }
                return false;
            }
            @Override public void renderWidget(GuiGraphics g,int x,int y,float partial){
                Jx3UiSkin.drawState(g,sprite("Btn_"+name),down?"pressed":isHoveredOrFocused()?"hover":"normal",getX()+(int)Math.round(value*(getWidth()-thumb)),getY(),thumb,getHeight());
            }
        });
    }
    void render(GuiGraphics g,int mx,int my,float partial){
        Jx3GuiGraphics.localScissor(g,clip.x(),clip.y(),clip.x()+clip.width(),clip.y()+clip.height());
        g.pose().pushPose();g.pose().translate(0,-scroll,0);
        try{
            for(String section:contentSections){
                if(original.value(section,"._WndType","").equals("Image")&&Jx3UiSkin.has(sprite(section))){
                    var at=rect(section);Jx3OriginalImage.draw(g,sprite(section),original.number(section,"ImageType",0),original.number(section,"Alpha",255),at.x(),at.y(),at.width(),at.height(),.5f);
                }
                if(definition.getAsJsonObject("labels").has(section)){
                    String text=values.containsKey(section)?Integer.toString(values.get(section).getAsInt()):definition.getAsJsonObject("labels").get(section).getAsString();
                    Jx3OriginalText.draw(g,original,section,text,left,top,0xFFFFFFFF);
                }
            }
            for(var widget:widgets)widget.render(g,clip.contains(mx,my)?mx:-10000,my+scroll,partial);
        }finally{g.flush();g.pose().popPose();g.disableScissor();}
        for(String name:List.of("Btn_Up_BuffList","Btn_Down_BuffList")){
            var at=rect(name);Jx3UiSkin.drawState(g,sprite(name),at.contains(mx,my)?"hover":"normal",at.x(),at.y(),at.width(),at.height());
        }
        var thumb=thumb();Jx3UiSkin.drawState(g,sprite("Btn_Scroll_BuffList"),scrollDrag?"pressed":thumb.contains(mx,my)?"hover":"normal",thumb.x(),thumb.y(),thumb.width(),thumb.height());
    }
    private Jx3Layout.Rect thumb(){int height=Math.max(12,track.height()*clip.height()/(clip.height()+maxScroll));return new Jx3Layout.Rect(track.x(),track.y()+(maxScroll==0?0:scroll*(track.height()-height)/maxScroll),track.width(),height);}
    private void moveScroll(double y){var thumb=thumb();scroll=Math.max(0,Math.min(maxScroll,(int)Math.round((y-track.y()-thumb.height()*.5)*maxScroll/Math.max(1,track.height()-thumb.height()))));}
    boolean click(double x,double y,int button){
        if(button!=0)return false;
        if(track.contains(x,y)){scrollDrag=true;moveScroll(y);return true;}
        if(rect("Btn_Up_BuffList").contains(x,y)){scroll=Math.max(0,scroll-18);return true;}
        if(rect("Btn_Down_BuffList").contains(x,y)){scroll=Math.min(maxScroll,scroll+18);return true;}
        if(!clip.contains(x,y))return false;
        for(var widget:widgets)if(widget.mouseClicked(x,y+scroll,button)){
            if(focused!=null)focused.setFocused(false);focused=pressed=widget;focused.setFocused(true);return true;
        }
        return true;
    }
    boolean drag(double x,double y,int button,double dx,double dy){
        if(scrollDrag){moveScroll(y);return true;}
        return pressed!=null&&pressed.mouseDragged(x,y+scroll,button,dx,dy);
    }
    boolean release(double x,double y,int button){boolean handled=scrollDrag||pressed!=null;scrollDrag=false;if(pressed!=null){pressed.mouseReleased(x,y+scroll,button);pressed=null;}return handled;}
    boolean scroll(double x,double y,double delta){if(!clip.contains(x,y)&&!track.contains(x,y))return false;scroll=Math.max(0,Math.min(maxScroll,scroll-(int)Math.round(delta*18)));return true;}
    boolean key(int key,int scan,int modifiers){return focused!=null&&focused.keyPressed(key,scan,modifiers);}
}
