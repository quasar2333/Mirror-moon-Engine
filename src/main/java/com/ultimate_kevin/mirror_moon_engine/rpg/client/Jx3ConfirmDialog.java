package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import java.util.List;

/** Original confirmation artwork, embedded without closing the real inventory transaction. */
final class Jx3ConfirmDialog {
    private final Jx3Layout original=Jx3UiSkin.layout("exit");
    private final String message;
    private final Runnable cancel;
    private final List<Jx3OriginalButton> buttons;
    private final int left,top;
    private static int half(int n){return (int)Math.round(n*.5);}
    Jx3ConfirmDialog(String message,int width,int height,Runnable confirm,Runnable cancel){
        Jx3Tooltip.dismiss();
        this.message=message;this.cancel=cancel;
        var at=original.anchor().position(width,height,half(original.width()),half(original.height()),0,.5);left=at.x();top=at.y();
        buttons=List.of(button("Btn_Sure","确定",confirm),button("Btn_Cancel","取消",cancel));
    }
    private Jx3OriginalButton button(String section,String label,Runnable action){var r=original.rectangle(section,88,28);return new Jx3OriginalButton(left+half(r.x()),top+half(r.y()),half(r.width()),half(r.height()),"exit/"+section.toLowerCase(java.util.Locale.ROOT),label,original.number(section,"NormalFont",18),action);}
    void render(GuiGraphics graphics,int mx,int my,float partial){
        if(Jx3ScreenLayers.defer(graphics,original,()->render(graphics,mx,my,partial)))return;
        graphics.pose().pushPose();graphics.pose().translate(0,0,700);
        for(String section:List.of("Image_Bg_0","Image_Bg_0_OrnamentCenterUp","Image_Bg_0_OrnamentCenterDown","Image_Warning")){var r=original.rectangle(section,0,0);Jx3UiSkin.draw(graphics,"exit/"+section.toLowerCase(java.util.Locale.ROOT),left+half(r.x()),top+half(r.y()),half(r.width()),half(r.height()));}
        var r=original.rectangle("Text_ExitGame",241,55);var font=Jx3UiSkin.font(original.number("Text_ExitGame","FontScheme",18));
        var lines=font.split(Component.literal(message),half(r.width()));
        for(int i=0;i<Math.min(2,lines.size());i++)graphics.drawString(font,lines.get(i),left+half(r.x()),top+half(r.y())+i*Math.round(Jx3UiSkin.fontHeight(original.number("Text_ExitGame","FontScheme",18))),0xFFFFFFFF,false);
        for(var button:buttons)button.render(graphics,mx,my,partial);graphics.pose().popPose();
    }
    void click(double x,double y,int button){for(var control:buttons)if(control.mouseClicked(x,y,button))break;}
    void release(double x,double y,int button){for(var control:buttons)control.mouseReleased(x,y,button);}
    boolean key(int key){if(key==org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE)cancel.run();return true;}
    Jx3Layout.Rect button(boolean confirm){var r=original.rectangle(confirm?"Btn_Sure":"Btn_Cancel",88,28);return new Jx3Layout.Rect(left+half(r.x()),top+half(r.y()),half(r.width()),half(r.height()));}
}
