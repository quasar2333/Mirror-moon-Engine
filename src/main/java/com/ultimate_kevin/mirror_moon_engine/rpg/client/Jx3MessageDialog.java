package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3AttributeText;
import org.lwjgl.glfw.GLFW;
import java.util.List;

/** Text/rich-text and one/two-option subset of the original MessageBox flex container. */
final class Jx3MessageDialog {
    record CheckOption(String label,java.util.function.BooleanSupplier checked,java.util.function.Consumer<Boolean> changed) {}
    private final Jx3Layout layout=Jx3UiSkin.layout("message_box");
    private final Jx3MessageText.Flow text;
    private final Jx3OriginalButton yes,no;
    private final Runnable accept,decline;
    private final int left,top,width,height;
    private final CheckOption checkOption;
    private final float checkY;
    private final List<Jx3MessageBackground.Image> backgrounds;
    private long confirmAfter;
    private String positiveCaption;
    Jx3MessageDialog delay(int seconds){
        if(seconds<0||seconds>60)throw new IllegalArgumentException("Invalid original confirmation delay");
        positiveCaption=yes.getMessage().getString();confirmAfter=net.minecraft.Util.getMillis()+seconds*1000L;updateDelay();return this;
    }
    private void updateDelay(){
        if(positiveCaption==null)return;
        int remaining=(int)Math.max(0,(confirmAfter-net.minecraft.Util.getMillis()+999)/1000);
        yes.active=remaining==0;
        yes.setMessage(Component.literal(remaining==0?positiveCaption:Jx3UiSkin.originalText("MSG_BRACKET","<D0>(<D1>)")
                .replace("<D0>",positiveCaption).replace("<D1>",Integer.toString(remaining))));
    }
    private static int px(int value){return (int)Math.round(value*.5);}
    Jx3MessageDialog(String message,String positive,String negative,int viewportWidth,int viewportHeight,Runnable accept,Runnable decline){
        this(List.of(new Jx3AttributeText.Fragment(message,18)),positive,negative,viewportWidth,viewportHeight,accept,decline,null,null);
    }
    Jx3MessageDialog(List<Jx3AttributeText.Fragment> message,String positive,String negative,int viewportWidth,int viewportHeight,Runnable accept,Runnable decline){
        this(message,positive,negative,viewportWidth,viewportHeight,accept,decline,null,null);
    }
    Jx3MessageDialog(String message,String positive,String negative,int viewportWidth,int viewportHeight,Runnable accept,Runnable decline,CheckOption check){
        this(List.of(new Jx3AttributeText.Fragment(message,18)),positive,negative,viewportWidth,viewportHeight,accept,decline,check,null);
    }
    Jx3MessageDialog(String message,String positive,String negative,int viewportWidth,int viewportHeight,Runnable accept,Runnable decline,CheckOption check,Jx3Layout.Rect parent){
        this(List.of(new Jx3AttributeText.Fragment(message,18)),positive,negative,viewportWidth,viewportHeight,accept,decline,check,parent);
    }
    private Jx3MessageDialog(List<Jx3AttributeText.Fragment> message,String positive,String negative,int viewportWidth,int viewportHeight,Runnable accept,Runnable decline,CheckOption check,Jx3Layout.Rect parent){
        Jx3Tooltip.dismiss();
        this.accept=accept;this.decline=decline;
        this.checkOption=check;
        text=Jx3MessageText.layout(message,px(layout.number("Handle_Message","Width",500)),
                (float)layout.decimal("Handle_Message","RowSpacing",1)*.5f);
        var optionFont=Jx3UiSkin.font(18);
        int labelWidth=Math.max(optionFont.width(positive),negative==null?0:optionFont.width(negative));
        // MessageBox's captured 85/.18 constants expand option widths only for long labels.
        int buttonWidth=labelWidth*2>=85?(int)Math.ceil(labelWidth*1.18):px(layout.number("Btn_Option1","Width",88));
        int buttonHeight=px(layout.number("Btn_Option1","Height",28));
        int options=negative==null?1:2;
        width=Math.max(Math.max(buttonWidth*options+px(40+(options-1)*10),(int)Math.ceil(text.width())),
                check==null?0:Jx3UiSkin.font(18).width(check.label())+px(64));
        int marginTop=px(layout.number("Wnd_Msg","FlexMarginTop",20));
        int marginBottom=px(layout.number("Wnd_Msg","FlexMarginBottom",18));
        float checkboxHeight=layout.number("CheckBox_Msg","Height",23)*.5f;
        // MessageBox L23 binds the checkbox above option1, then keeps 15 source
        // pixels after the message. Its containing frame grows by delta minus7.
        int checkboxDelta=check==null?0:(int)Math.ceil(Math.max(0,15*.5f+checkboxHeight-marginBottom));
        int textHeight=(int)Math.ceil(text.height());
        height=marginTop+textHeight+marginBottom+buttonHeight+px(20)+(check==null?0:checkboxDelta-px(7));
        var at=layout.anchor().position(viewportWidth,viewportHeight,width,height,0,.5);
        left=parent==null?at.x():Math.max(px(28),Math.min(viewportWidth-width-px(28),parent.x()+(parent.width()-width)/2));
        top=parent==null?at.y():Math.max(0,Math.min(viewportHeight-height,parent.y()+(parent.height()-height)/2));
        int optionY=top+marginTop+textHeight+marginBottom+checkboxDelta;
        checkY=optionY-checkboxHeight;
        int gap=(width-options*buttonWidth)/(options+1);
        yes=new Jx3OriginalButton(left+gap,optionY,buttonWidth,buttonHeight,"message_box/btn_option1",positive,18,accept);
        no=negative==null?null:new Jx3OriginalButton(left+gap*2+buttonWidth,optionY,buttonWidth,buttonHeight,"message_box/btn_option2",negative,18,decline);
        var frames=new java.util.LinkedHashMap<String,Jx3MessageBackground.Frame>();
        for(String section:Jx3MessageBackground.SECTIONS){
            var sprite=Jx3UiSkin.sprite("message_box/"+section.toLowerCase(java.util.Locale.ROOT));
            if(sprite!=null)frames.put(section,new Jx3MessageBackground.Frame(sprite.width,sprite.height));
        }
        backgrounds=Jx3MessageBackground.plan(layout,frames,left,top,width,height);
    }
    void render(GuiGraphics g,int mx,int my,float partial){
        if(Jx3ScreenLayers.defer(g,layout,()->render(g,mx,my,partial)))return;
        updateDelay();
        g.flush();g.pose().pushPose();g.pose().translate(0,0,700);
        try{
            if(!backgrounds.isEmpty()){
                var surface=backgrounds.get(0);
                Jx3OriginalImage.draw(g,"message_box/image_bgpopup_glassmorphism",16,layout.number("Image_BgPopUp_Glassmorphism","Alpha",255),
                        surface.x(),surface.y(),surface.width(),surface.height(),.5f);
            }
            // Keep the native mask/filter surface below the independently sliced ordinary frame.
            for(var image:backgrounds)Jx3OriginalImage.draw(g,"message_box/"+image.section().toLowerCase(java.util.Locale.ROOT),image.imageType(),image.alpha(),
                    image.x(),image.y(),image.width(),image.height(),.5f);
            Jx3MessageText.draw(g,text,left,top+px(layout.number("Wnd_Msg","FlexMarginTop",20)),width);
            if(checkOption!=null){
                var hit=checkbox();boolean checked=checkOption.checked().getAsBoolean();
                String state=checked?(hit.contains(mx,my)?"checked_hover":"checked"):hit.contains(mx,my)?"hover":"normal";
                Jx3OriginalImage.draw(g,"message_box/checkbox_msg_"+state,0,255,yes.getX(),checkY,
                        layout.number("CheckBox_Msg","ImageWidth",20)*.5f,layout.number("CheckBox_Msg","ImageHeight",20)*.5f,.5f);
                Jx3OriginalText.drawBox(g,layout,"Text_Msg",checkOption.label(),yes.getX()+layout.number("Text_Msg","Left",24)*.5f,
                        checkY,Jx3UiSkin.font(18).getSplitter().stringWidth(checkOption.label()),layout.number("Text_Msg","Height",20)*.5f,0xFFFFFFFF);
            }
            yes.render(g,mx,my,partial);if(no!=null)no.render(g,mx,my,partial);
        }finally{g.flush();g.pose().popPose();}
    }
    void click(double x,double y,int button){updateDelay();if(checkOption!=null&&button==0&&checkbox().contains(x,y)){checkOption.changed().accept(!checkOption.checked().getAsBoolean());return;}if(!yes.mouseClicked(x,y,button)&&no!=null)no.mouseClicked(x,y,button);}
    void release(double x,double y,int button){yes.mouseReleased(x,y,button);if(no!=null)no.mouseReleased(x,y,button);}
    boolean key(int key){updateDelay();if(key==GLFW.GLFW_KEY_ESCAPE){decline.run();return true;}if(key==GLFW.GLFW_KEY_ENTER||key==GLFW.GLFW_KEY_KP_ENTER){if(yes.active)accept.run();return true;}return false;}
    Jx3Layout.Rect button(boolean positive){var b=positive||no==null?yes:no;return new Jx3Layout.Rect(b.getX(),b.getY(),b.getWidth(),b.getHeight());}
    int options(){return no==null?1:2;}
    List<Jx3MessageBackground.Image> backgroundPaint(){return backgrounds;}
    Jx3MessageText.Flow textPaint(){return text;}
    boolean contains(double x,double y){return x>=left-px(28)&&x<left+width+px(28)&&y>=top&&y<top+height;}
    boolean confirmEnabled(){updateDelay();return yes.active;}
    Jx3Layout.Rect checkbox(){
        if(checkOption==null)return null;
        return new Jx3Layout.Rect(yes.getX(),(int)Math.floor(checkY),
                (int)Math.ceil(layout.number("Text_Msg","Left",24)*.5f+Jx3UiSkin.font(18).getSplitter().stringWidth(checkOption.label())),
                (int)Math.ceil(layout.number("CheckBox_Msg","Height",23)*.5f));
    }
}
