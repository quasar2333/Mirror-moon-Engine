package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import java.util.*;
import java.util.function.IntConsumer;
import org.lwjgl.glfw.GLFW;

/** Modal GetNumberPanel controls; all rectangles/state images come from the original INI. */
final class Jx3NumberDialog {
    private final Jx3Layout layout=Jx3UiSkin.layout("quantity");
    private final int maximum;
    private final IntConsumer accept;
    private final Runnable cancel;
    private final List<AbstractWidget> widgets=new ArrayList<>();
    private EditBox input;
    private Button confirm;
    private boolean clamping;
    private int x,y;

    Jx3NumberDialog(int maximum,int width,int height,IntConsumer accept,Runnable cancel) {
        Jx3Tooltip.dismiss();
        this.maximum=maximum;this.accept=accept;this.cancel=cancel;
        resize(width,height);
    }
    private static int px(int n){return (int)Math.round(n*.5);}
    private Jx3Layout.Rect rect(String section){var r=layout.rectangle(section,0,0);return new Jx3Layout.Rect(px(r.x()),px(r.y()),px(r.width()),px(r.height()));}
    void resize(int width,int height){
        String old=input==null?Integer.toString(Math.max(1,(maximum+1)/2)):input.getValue();
        x=(width-px(layout.width()))/2;y=(height-px(layout.height()))/2;
        widgets.clear();var r=rect("Edit_Number");
        input=new Jx3OriginalNumberField(layout,"Edit_Number",new Jx3Layout.Rect(x+r.x(),y+r.y(),r.width(),r.height()),Component.literal("拆分数量"));
        input.setValue(old);input.setFocused(true);widgets.add(input);
        button("Btn_Dec","",()->change(-1));button("Btn_Add","",()->change(1));
        confirm=button("Btn_Sure","确定",this::submit);button("Btn_Cancel","取消",cancel);
        input.setResponder(ignored->update());update();
        input.setCursorPosition(input.getValue().length());input.setHighlightPos(0);
    }
    EditBox input(){return input;}
    private int number(){try{return Integer.parseInt(input.getValue());}catch(NumberFormatException ignored){return 0;}}
    private void update(){
        if(!clamping&&!input.getValue().isEmpty()) {
            int value=Math.max(1,Math.min(maximum,number()));
            if(value!=number()){clamping=true;input.setValue(Integer.toString(value));clamping=false;}
        }
        confirm.active=number()>=1&&number()<=maximum;
    }
    private void change(int delta){input.setValue(Integer.toString(Math.max(1,Math.min(maximum,number()+delta))));}
    void initial(int value){input.setValue(Integer.toString(Math.max(1,Math.min(maximum,value))));}
    private void submit(){if(confirm.active)accept.accept(number());}
    private Button button(String section,String label,Runnable action){
        var r=rect(section);var b=new Button(x+r.x(),y+r.y(),r.width(),r.height(),Component.literal(label),ignored->action.run(),narration->narration.get()){
            private boolean pressed;
            @Override public boolean mouseClicked(double x,double y,int button){boolean result=super.mouseClicked(x,y,button);pressed=result;return result;}
            @Override public boolean mouseReleased(double x,double y,int button){pressed=false;return super.mouseReleased(x,y,button);}
            @Override protected void renderWidget(GuiGraphics g,int mx,int my,float dt){
                Jx3UiSkin.drawState(g,"quantity/"+section.toLowerCase(Locale.ROOT),!active?"disabled":pressed?"pressed":isHoveredOrFocused()?"hover":"normal",getX(),getY(),getWidth(),getHeight());
                if(!getMessage().getString().isEmpty()) {
                    Jx3OriginalText.draw(g,layout,section.equals("Btn_Sure")?"Text_Sure":"Text_Cancel",getMessage().getString(),Jx3NumberDialog.this.x,Jx3NumberDialog.this.y,active?0xFFE1E5DB:0xFF888888);
                }
            }
        };widgets.add(b);return b;
    }
    void render(GuiGraphics g,int mx,int my,float dt){
        if(Jx3ScreenLayers.defer(g,layout,()->render(g,mx,my,dt)))return;
        g.pose().pushPose();g.pose().translate(0,0,700);
        for(String section:List.of("Image_BgPopUp","Image_EditBg")){var r=rect(section);Jx3UiSkin.draw(g,"quantity/"+section.toLowerCase(Locale.ROOT),x+r.x(),y+r.y(),r.width(),r.height());}
        for(var widget:widgets)widget.render(g,mx,my,dt);g.pose().popPose();
    }
    void clicked(double x,double y,int button){for(var widget:widgets)if(widget.mouseClicked(x,y,button))break;input.setFocused(true);}
    void released(double x,double y,int button){for(var widget:widgets)widget.mouseReleased(x,y,button);}
    boolean key(int key,int scan,int mods){if(key==GLFW.GLFW_KEY_ESCAPE){cancel.run();return true;}if(key==GLFW.GLFW_KEY_ENTER||key==GLFW.GLFW_KEY_KP_ENTER){submit();return true;}if(key==GLFW.GLFW_KEY_RIGHT||key==GLFW.GLFW_KEY_UP){change(1);return true;}if(key==GLFW.GLFW_KEY_LEFT||key==GLFW.GLFW_KEY_DOWN){change(-1);return true;}input.keyPressed(key,scan,mods);return true;}
    boolean typed(char value,int mods){return input.charTyped(value,mods);}
}
