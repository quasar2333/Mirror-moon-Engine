package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3Viewport;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import java.util.List;

/** Original common dialog artwork for game results and system notices; notice text is retained. */
public final class Jx3Notifications {
    private static final int WIDTH=220;
    private Jx3Notifications(){}
    public static boolean ready(){return RpgClient.connected()&&Jx3UiSkin.has("exit/image_bg_0");}
    private static Jx3Viewport view(){var w=Minecraft.getInstance().getWindow();return Jx3UiMetrics.viewport(w.getGuiScaledWidth(),w.getGuiScaledHeight(),HudSettings.get().uiScale);}
    private static String plain(List<FormattedCharSequence> lines){var result=new StringBuilder();for(var line:lines){if(!result.isEmpty())result.append(' ');line.accept((index,style,codePoint)->{result.appendCodePoint(codePoint);return true;});}return result.toString();}
    private static List<FormattedCharSequence> wrap(List<FormattedCharSequence> lines){return Jx3UiSkin.font(18).split(Component.literal(plain(lines)),WIDTH-20);}
    private static int designHeight(List<FormattedCharSequence> lines){return (int)Math.ceil(Jx3UiSkin.fontHeight(2)+wrap(lines).size()*(Jx3UiSkin.fontHeight(18)+2)+18);}
    public static int toastWidth(){return (int)Math.ceil(WIDTH*view().scale());}
    public static int toastHeight(List<FormattedCharSequence> lines){return (int)Math.ceil(designHeight(lines)*view().scale());}
    private static void panel(GuiGraphics g,Component title,List<FormattedCharSequence> lines){
        int height=designHeight(lines);Jx3UiSkin.draw(g,"exit/image_bg_0",0,0,WIDTH,height);
        g.drawString(Jx3UiSkin.font(2),title,10,7,0xFFE6D59A,false);int y=(int)Math.ceil(Jx3UiSkin.fontHeight(2))+10;
        for(var line:wrap(lines)){g.drawString(Jx3UiSkin.font(18),line,10,y,0xFFFFFFFF,false);y+=(int)Math.ceil(Jx3UiSkin.fontHeight(18))+2;}
    }
    public static void toast(GuiGraphics output,Component title,List<FormattedCharSequence> lines){var graphics=Jx3GuiGraphics.canvas(output,view());try{panel(graphics,title,lines);}finally{graphics.flush();}}
    static void gameResult(GuiGraphics g){
        if(!ready()||System.currentTimeMillis()>=RpgClient.messageUntil||RpgClient.message.isEmpty())return;
        var lines=List.of(Component.literal(RpgClient.message).getVisualOrderText());g.pose().pushPose();g.pose().translate((g.guiWidth()-WIDTH)/2,45,800);
        panel(g,Component.literal(RpgClient.messageSuccess?"提示":"无法执行"),lines);g.pose().popPose();
    }
}
