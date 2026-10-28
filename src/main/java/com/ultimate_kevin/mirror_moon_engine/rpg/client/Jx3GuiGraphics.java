package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3Viewport;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3TextMetrics;
import net.minecraft.client.gui.Font;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import org.joml.Vector3f;

/** Original controls, text, item rendering and tooltip bounds use the same canvas. */
public final class Jx3GuiGraphics extends GuiGraphics {
    private final Jx3Viewport viewport;
    private boolean objectIcon;

    private Jx3GuiGraphics(GuiGraphics output, Jx3Viewport viewport) {
        super(Minecraft.getInstance(), output.bufferSource());
        this.viewport = viewport;
        pose().last().pose().set(output.pose().last().pose());
        pose().last().normal().set(output.pose().last().normal());
        pose().scale((float) viewport.scale(), (float) viewport.scale(), 1);
    }

    public static Jx3GuiGraphics canvas(GuiGraphics output, Jx3Viewport viewport) {
        output.flush();
        return new Jx3GuiGraphics(output, viewport);
    }

    @Override public int guiWidth() { return viewport.width(); }
    @Override public int guiHeight() { return viewport.height(); }

    private float snapped(float coordinate, boolean horizontal) {
        var matrix = pose().last().pose();
        if (Math.abs(matrix.m01()) > .00001 || Math.abs(matrix.m10()) > .00001) return coordinate;
        return Jx3TextMetrics.snap(coordinate, horizontal ? matrix.m00() : matrix.m11(),
                horizontal ? matrix.m30() : matrix.m31(), Minecraft.getInstance().getWindow().getGuiScale());
    }

    private float textY(Font font, float coordinate) {
        var metrics=Jx3UiSkin.fontMetrics(font);
        if(metrics==null||metrics.ascent<=0||metrics.baseline<=0)return snapped(coordinate,false);
        var matrix=pose().last().pose();
        if(Math.abs(matrix.m01())>.00001||Math.abs(matrix.m10())>.00001)
            return coordinate+metrics.baseline-metrics.ascent;
        return Jx3TextMetrics.baselineOrigin(coordinate,metrics.ascent,metrics.baseline,
                matrix.m11(),matrix.m31(),Minecraft.getInstance().getWindow().getGuiScale());
    }

    @Override public int drawString(Font font, String text, float x, float y, int color, boolean shadow) {
        if (Jx3UiSkin.originalFont(font)) { x = snapped(x, true); y = textY(font,y); }
        var metrics = Jx3UiSkin.fontMetrics(font);
        if (metrics != null && metrics.projectionOffset() > 0 && text != null && !text.isEmpty()) {
            float offset = metrics.projectionOffset();
            flush();
            super.drawString(font, text, x + offset, y + offset, metrics.projectionArgb(color), false);
            flush();
        }
        var border = Jx3UiSkin.borderFont(font);
        if (border != null && text != null && !text.isEmpty()) {
            flush();
            super.drawString(border, text, x, y, Jx3UiSkin.borderColor(font, color), false);
            flush();
        }
        return super.drawString(font, text, x, y, color, shadow && !Jx3UiSkin.originalFont(font));
    }

    @Override public int drawString(Font font, FormattedCharSequence text, float x, float y, int color, boolean shadow) {
        if (Jx3UiSkin.originalFont(font)) { x = snapped(x, true); y = textY(font,y); }
        var metrics = Jx3UiSkin.fontMetrics(font);
        if (metrics != null && metrics.projectionOffset() > 0) {
            int projectionColor = metrics.projectionArgb(color);
            FormattedCharSequence projected = sink -> text.accept((index, style, character) ->
                    sink.accept(index, style.withColor(projectionColor & 0xFFFFFF), character));
            float offset = metrics.projectionOffset();
            flush();
            super.drawString(font, projected, x + offset, y + offset, projectionColor, false);
            flush();
        }
        var border = Jx3UiSkin.borderFont(font);
        if (border != null) {
            int borderColor = Jx3UiSkin.borderColor(font, color);
            FormattedCharSequence outlined = sink -> text.accept((index, style, character) ->
                    sink.accept(index, style.withColor(borderColor & 0xFFFFFF), character));
            flush();
            super.drawString(border, outlined, x, y, borderColor, false);
            flush();
        }
        return super.drawString(font, text, x, y, color, shadow && !Jx3UiSkin.originalFont(font));
    }

    @Override public void renderItem(net.minecraft.world.item.ItemStack item,int x,int y) {
        // Container slots use the seed overload, while the carried stack uses this one.
        renderItem(item,x,y,0);
    }

    @Override public void renderItem(net.minecraft.world.item.ItemStack item,int x,int y,int seed) {
        if(item.isEmpty())return;
        if(!objectIcon&&Jx3DesktopScreen.current() instanceof Jx3CharacterScreen<?> screen){
            var box=screen.originalIconBounds(x,y);
            String sprite=Jx3UiSkin.itemSprite(item);
            if(sprite!=null)Jx3OriginalImage.draw(this,sprite,0,255,(float)box.x(),(float)box.y(),(float)box.width(),(float)box.height(),.5f);
            else{pose().pushPose();pose().translate(box.x(),box.y(),0);pose().scale((float)box.width()/16,(float)box.height()/16,1);
                super.renderItem(Minecraft.getInstance().player,item,0,0,seed);pose().popPose();flush();}
            screen.recordOriginalIcon(this,item,box);
            pose().pushPose();pose().translate(0,0,300);
            Jx3OriginalImage.draw(this,Jx3UiSkin.itemQuality(item),0,255,(float)box.x(),(float)box.y(),(float)box.width(),(float)box.height(),.5f);pose().popPose();return;
        }
        boolean backpack=!objectIcon&&Jx3DesktopScreen.current() instanceof Jx3BackpackScreen<?>;
        if(Jx3UiSkin.drawItemIcon(this,item,backpack?x-2:x,backpack?y-2:y,backpack?20:16)){
            // The same source pixels and dimensions are used for slots and carried stacks.
        }else if(backpack){
            pose().pushPose();pose().translate(x-2,y-2,0);pose().scale(1.25f,1.25f,1);
            super.renderItem(Minecraft.getInstance().player,item,0,0,seed);pose().popPose();flush();
        }else{super.renderItem(item,x,y,seed);return;}
        if(!backpack)return;
        pose().pushPose();pose().translate(0,0,300);Jx3UiSkin.draw(this,Jx3UiSkin.itemQuality(item),x-3,y-3,22,22);pose().popPose();
    }
    @Override public void renderItemDecorations(net.minecraft.client.gui.Font nativeFont,net.minecraft.world.item.ItemStack item,int x,int y,String label) {
        boolean character=Jx3DesktopScreen.current() instanceof Jx3CharacterScreen<?>;
        if(objectIcon||!character&&!(Jx3DesktopScreen.current() instanceof Jx3BackpackScreen<?>)){super.renderItemDecorations(nativeFont,item,x,y,label);return;}
        if(item.isEmpty())return;
        pose().pushPose();pose().translate(0,0,320);
        if(item.getCount()!=1||label!=null) {
            var face=Jx3UiSkin.font(15);String text=label==null?Integer.toString(item.getCount()):label;
            var box=character?((Jx3CharacterScreen<?>)Jx3DesktopScreen.current()).originalIconBounds(x,y):null;
            float right=character?(float)(box.x()+box.width()):x+18,bottom=character?(float)(box.y()+box.height()):y+18;
            drawString(face,text,right-face.getSplitter().stringWidth(text),bottom-Jx3UiSkin.fontHeight(15),Jx3UiSkin.textColor(15,"",0xFFFFFFFF),false);
        }
        if(!character&&item.isBarVisible()){fill(x-1,y+15,x+17,y+18,0xFF000000);fill(x-1,y+15,x-1+Math.round(item.getBarWidth()*18/13f),y+17,0xFF000000|item.getBarColor());}
        pose().popPose();
    }

    /** Object controls already supply their own scale; only actual bag cells use the 20px treatment. */
    public static void objectIcon(GuiGraphics graphics,net.minecraft.world.item.ItemStack item,int x,int y,Font countFont) {
        if(graphics instanceof Jx3GuiGraphics canvas){
            boolean previous=canvas.objectIcon;canvas.objectIcon=true;
            try{canvas.renderItem(item,x,y);if(countFont!=null)canvas.renderItemDecorations(countFont,item,x,y);}
            finally{canvas.objectIcon=previous;}
        }else{
            if(!Jx3UiSkin.drawItemIcon(graphics,item,x,y,16))graphics.renderItem(item,x,y);
            if(countFont!=null)graphics.renderItemDecorations(countFont,item,x,y);
        }
    }

    public static void localScissor(GuiGraphics graphics, float left, float top, float right, float bottom) {
        var matrix = graphics.pose().last().pose();
        var a = matrix.transformPosition(new Vector3f(left, top, 0));
        var b = matrix.transformPosition(new Vector3f(right, bottom, 0));
        graphics.enableScissor((int) Math.floor(a.x), (int) Math.floor(a.y),
                (int) Math.ceil(b.x), (int) Math.ceil(b.y));
    }
}
