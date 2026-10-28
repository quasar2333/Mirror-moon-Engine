package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3GuideText;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.DefaultTooltipPositioner;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import java.util.List;

/** Literal original help markup inside the original TipPanel. No Lua or arbitrary rich tags. */
final class Jx3HelpTooltip {
    private Jx3HelpTooltip() {}
    static void render(GuiGraphics g,String text,int x,int y){
        render(g,text,x,y,250);
    }
    static void render(GuiGraphics g,String text,int x,int y,int width){
        if(text.isEmpty())return;
        if(!text.startsWith("<text>")){g.renderTooltip(Jx3UiSkin.font(18),Component.literal(text),x,y);return;}
        var flow=Jx3GuideText.flow(Jx3GuideText.parse(text,18),Math.max(20,Math.min(width,g.guiWidth()-24)),new Jx3GuideText.Metrics(){
            public double width(int font,String value){return Jx3UiSkin.font(font).getSplitter().stringWidth(value);}
            public double height(int font){return Jx3UiSkin.fontHeight(font);}
        });
        var component=new ClientTooltipComponent(){
            public int getHeight(){return (int)Math.ceil(flow.height());}
            public int getWidth(Font font){return (int)Math.ceil(flow.width());}
            public void renderImage(Font font,int left,int top,GuiGraphics graphics){
                for(var run:flow.runs())graphics.drawString(Jx3UiSkin.font(run.font()),run.text(),left+run.x(),top+run.y(),Jx3UiSkin.textColor(run.font(),"",0xFFFFFFFF),false);
            }
        };
        Jx3Tooltip.render(g,Jx3UiSkin.font(18),ItemStack.EMPTY,List.of(component),x,y,DefaultTooltipPositioner.INSTANCE,false);
    }
}
