package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.mixin.FontAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.StringSplitter;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import org.joml.Matrix4f;
import java.util.List;

/** Keep the game's face, enlarge dense authoring text and align its origin to framebuffer pixels. */
public final class UiFonts {
    public static final float AUTHORING_SIZE = 1.25f;
    private static Font font;

    private UiFonts() {}

    public static Font get() {
        var screen = Minecraft.getInstance().screen;
        return screen instanceof WorkshopScreen || screen instanceof SkillEditorScreen || screen instanceof RulesScreen
                ? authoring() : world();
    }

    public static Font world() { return Minecraft.getInstance().font; }

    public static Font authoring() {
        if (font == null) {
            font = new ReadableFont();
        }
        return font;
    }

    public static int height() { return Math.round(world().lineHeight * (get() == world() ? 1 : AUTHORING_SIZE)); }

    private static final class ReadableFont extends Font {
        private final StringSplitter splitter = new StringSplitter((codepoint, style) ->
                ((FontAccessor) world()).mirrorMoon$getFontSet(style.getFont())
                        .getGlyphInfo(codepoint, false).getAdvance(style.isBold()) * AUTHORING_SIZE);

        ReadableFont() {
            super(id -> ((FontAccessor) world()).mirrorMoon$getFontSet(id), false);
        }

        private Matrix4f aligned(Matrix4f pose, float x, float y) {
            var result = new Matrix4f(pose).translate(x, y, 0).scale(AUTHORING_SIZE, AUTHORING_SIZE, 1);
            double pixels = Minecraft.getInstance().getWindow().getGuiScale();
            result.m30((float) (Math.round(result.m30() * pixels) / pixels));
            result.m31((float) (Math.round(result.m31() * pixels) / pixels));
            return result;
        }

        @Override public int drawInBatch(String text,float x,float y,int color,boolean shadow,Matrix4f pose,MultiBufferSource buffers,DisplayMode mode,int bg,int light) {
            return drawInBatch(text,x,y,color,shadow,pose,buffers,mode,bg,light,isBidirectional());
        }
        @Override public int drawInBatch(String text,float x,float y,int color,boolean shadow,Matrix4f pose,MultiBufferSource buffers,DisplayMode mode,int bg,int light,boolean bidi) {
            int end = super.drawInBatch(text,0,0,color,shadow,aligned(pose,x,y),buffers,mode,bg,light,bidi);
            return Math.round(x + end * AUTHORING_SIZE);
        }
        @Override public int drawInBatch(Component text,float x,float y,int color,boolean shadow,Matrix4f pose,MultiBufferSource buffers,DisplayMode mode,int bg,int light) {
            return drawInBatch(text.getVisualOrderText(),x,y,color,shadow,pose,buffers,mode,bg,light);
        }
        @Override public int drawInBatch(FormattedCharSequence text,float x,float y,int color,boolean shadow,Matrix4f pose,MultiBufferSource buffers,DisplayMode mode,int bg,int light) {
            int end = super.drawInBatch(text,0,0,color,shadow,aligned(pose,x,y),buffers,mode,bg,light);
            return Math.round(x + end * AUTHORING_SIZE);
        }
        @Override public int width(String text) { return (int) Math.ceil(splitter.stringWidth(text)); }
        @Override public int width(FormattedText text) { return (int) Math.ceil(splitter.stringWidth(text)); }
        @Override public int width(FormattedCharSequence text) { return (int) Math.ceil(splitter.stringWidth(text)); }
        @Override public String plainSubstrByWidth(String text,int width,boolean reverse) {
            return reverse ? splitter.plainTailByWidth(text,width,Style.EMPTY) : splitter.plainHeadByWidth(text,width,Style.EMPTY);
        }
        @Override public String plainSubstrByWidth(String text,int width) { return plainSubstrByWidth(text,width,false); }
        @Override public FormattedText substrByWidth(FormattedText text,int width) { return splitter.headByWidth(text,width,Style.EMPTY); }
        @Override public List<FormattedCharSequence> split(FormattedText text,int width) {
            return net.minecraft.locale.Language.getInstance().getVisualOrder(splitter.splitLines(text,width,Style.EMPTY));
        }
        @Override public StringSplitter getSplitter() { return splitter; }
    }
}
