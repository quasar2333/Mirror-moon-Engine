package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;

/** A native clickable widget drawn exclusively from imported original control states. */
public final class Jx3OriginalButton extends AbstractButton {
    private final String sprite;
    private final Runnable action;
    private final int fontScheme;
    private final int textOffsetY;
    private boolean pressed;
    private Template template;
    private Paint paint;
    private record Template(Jx3Layout layout,String section,String text,Jx3ControlLayout.Control profile,float offsetX,float offsetY) {}
    record Paint(String section,String label,String state,int fontScheme,Jx3ControlLayout.Box bounds,
                 Jx3ControlLayout.Box image,Jx3ControlLayout.Box text) {}
    Paint paint(){return paint;}
    String sourceSection(){return template==null?"":template.section();}
    private java.util.function.BooleanSupplier selected=()->false;
    public Jx3OriginalButton selected(java.util.function.BooleanSupplier value){selected=value;return this;}
    public Jx3OriginalButton(int x,int y,int width,int height,String sprite,String label,Runnable action){
        this(x,y,width,height,sprite,label,0,action);
    }
    public Jx3OriginalButton(int x,int y,int width,int height,String sprite,String label,int fontScheme,Runnable action){
        this(x,y,width,height,sprite,label,fontScheme,0,action);
    }
    public Jx3OriginalButton(int x,int y,int width,int height,String sprite,String label,int fontScheme,int textOffsetY,Runnable action){
        super(x,y,width,height,Component.literal(label));this.sprite=sprite;this.action=action;this.fontScheme=fontScheme;this.textOffsetY=textOffsetY;
    }
    static Jx3OriginalButton template(Jx3Layout layout,String prefix,String section,String text,
                                      Jx3ControlLayout.Control profile,float x,float y,String label,Runnable action) {
        var size=profile.bounds().half();int left=(int)Math.floor(x),top=(int)Math.floor(y);
        var button=new Jx3OriginalButton(left,top,(int)Math.ceil(size.width()),(int)Math.ceil(size.height()),
                prefix+"/"+section.toLowerCase(java.util.Locale.ROOT),label,action);
        button.template=new Template(layout,section,text,profile,x-left,y-top);return button;
    }
    static Jx3OriginalButton template(Jx3Layout layout,String prefix,String section,String text,
                                      float x,float y,String label,Runnable action) {
        var profile=text==null?new Jx3ControlLayout.Control(new Jx3ControlLayout.Box(0,0,
                layout.number(section,"Width",0),layout.number(section,"Height",0)),Jx3ControlLayout.image(layout,section),null,-1):
                Jx3ControlLayout.plainText(layout,section,text,0,0);
        return template(layout,prefix,section,text,profile,x,y,label,action);
    }
    @Override public boolean isMouseOver(double x,double y) {
        return template==null?super.isMouseOver(x,y):visible&&template.profile().bounds().half()
                .contains(x-getX()-template.offsetX(),y-getY()-template.offsetY());
    }
    @Override protected boolean clicked(double x,double y){return template==null?super.clicked(x,y):active&&isMouseOver(x,y);}
    @Override public void onPress(){action.run();}
    @Override public boolean mouseClicked(double x,double y,int button){boolean consumed=super.mouseClicked(x,y,button);pressed=consumed;return consumed;}
    @Override public boolean mouseReleased(double x,double y,int button){pressed=false;return super.mouseReleased(x,y,button);}
    @Override protected void renderWidget(GuiGraphics g,int mx,int my,float dt){
        if(template!=null){renderTemplate(g,mx,my);return;}
        Jx3UiSkin.drawState(g,sprite,!active?"disabled":selected.getAsBoolean()?(isHoveredOrFocused()?"checked_hover":"checked"):pressed?"pressed":isHoveredOrFocused()?"hover":"normal",getX(),getY(),width,height);
        if(!getMessage().getString().isEmpty()){
            var font=Jx3UiSkin.font(fontScheme);String text=font.plainSubstrByWidth(getMessage().getString(),Math.max(1,width-2));
            g.drawString(font,text,getX()+(width-font.width(text))/2f,getY()+(height-Jx3UiSkin.fontHeight(fontScheme))/2f+textOffsetY,active?0xFFFFFFFF:0xFF888888,false);
        }
    }
    private void renderTemplate(GuiGraphics g,int mx,int my) {
        isHovered=isMouseOver(mx,my);var t=template;boolean check=t.layout().value(t.section(),"._WndType","").equals("WndCheckBox");
        String state=!active?"disabled":selected.getAsBoolean()?(check?(isHoveredOrFocused()?"checked_hover":"checked"):"pressed"):
                pressed?"pressed":isHoveredOrFocused()?"hover":"normal";
        float x=getX()+t.offsetX(),y=getY()+t.offsetY();
        var bounds=t.profile().bounds().half().offset(x,y);var image=t.profile().image().half().offset(x,y);
        String key=Jx3UiSkin.has(sprite+"_"+state)?sprite+"_"+state:sprite;
        Jx3OriginalImage.draw(g,key,0,t.layout().number(t.section(),"Alpha",255),
                (float)image.x(),(float)image.y(),(float)image.width(),(float)image.height(),.5f);
        int scheme=-1;Jx3ControlLayout.Box text=null;
        if(t.text()!=null) {
            scheme=Jx3ControlLayout.fontScheme(t.layout(),t.section(),t.text(),state);
            var layout=scheme==t.profile().fontScheme()?t.layout():t.layout().withFontScheme(t.text(),scheme);
            text=t.profile().text().half().offset(x,y);
            Jx3OriginalText.drawBox(g,layout,t.text(),getMessage().getString(),(float)text.x(),(float)text.y(),
                    (float)text.width(),(float)text.height(),0xFFFFFFFF);
        }
        paint=new Paint(t.section(),getMessage().getString(),state,scheme,bounds,image,text);
    }
    @Override protected void updateWidgetNarration(NarrationElementOutput output){defaultButtonNarrationText(output);}
}
