package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillCodec;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgBagMenu;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.nbt.CompoundTag;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Consumer;

/** Current server-owned backpack, applied scale and full-JVM persistence; never distributed. */
public final class Jx3PixelUiValidation {
    private static double previousScale,oldX,oldY;
    private static JsonObject bookmark;
    private static final JsonArray scaleSamples = new JsonArray();
    private static final JsonArray typographySamples = new JsonArray();
    private static final JsonArray fontIdSamples = new JsonArray();
    private static double textSavedScale;
    private static int textSavedGui;
    private static java.util.concurrent.CompletableFuture<Void> fontReload;
    private static int fontsBeforeReload;
    private static int fontReloadComplete=-1;
    private static int fontOverlayHiddenSince=-1;
    private static int fontReloadShotAt=-1;
    private static final String TEXT_LONG_SKILL="mirror_moon_engine:jx3_martial_validation/cangyue";

    private static void hoverLongSkill() {
        var mc=Minecraft.getInstance();var rect=((Jx3SkillScreen)mc.screen).skillHit(TEXT_LONG_SKILL);
        double x=(rect.x()+rect.width()/2d)*mc.getWindow().getScreenWidth()/mc.getWindow().getGuiScaledWidth();
        double y=(rect.y()+rect.height()/2d)*mc.getWindow().getScreenHeight()/mc.getWindow().getGuiScaledHeight();
        org.lwjgl.glfw.GLFW.glfwSetCursorPos(mc.getWindow().getWindow(),x,y);
        ((com.ultimate_kevin.mirror_moon_engine.mixin.MouseInputAccessor)mc.mouseHandler)
                .mirrorMoon$onMove(mc.getWindow().getWindow(),x,y);
    }

    private static void verifyLongSkillTooltip() {
        var skill=RpgClient.LIBRARY.get(TEXT_LONG_SKILL);
        check(skill!=null&&skill.name.equals(Jx3MartialValidation.LONG_SKILL_NAME),"Display fitting changed the authored skill name");
        check(Jx3UiSkin.font(18).getSplitter().stringWidth(skill.name)>
                Jx3UiSkin.layout("skills").number("Text_SkillName","Width",0)*.5,
                "Long-name fixture does not exceed the real original caption width");
        check(com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillTooltipText
                .basic(skill,SkillBookScreen.rank(skill),RpgClient.rules.resources).get(0).contains(skill.name),
                "Full custom skill name was lost from its tooltip");
        var frame=Jx3Tooltip.lastFrame();
        check(frame!=null&&frame.source().equals("skill:"+TEXT_LONG_SKILL),"Long-name native skill hover missed its real tooltip");
    }

    private static final class TextProbe extends Jx3ScaledScreen {
        private static final String VALUE="剑网三界面文字";
        private static final Jx3Layout SOURCE=Jx3Layout.read(("[Probe]\n._WndType=WndFrame\nWidth=640\nHeight=400\n"
                +"[Default]\nFontScheme=18\nVAlign=1\n"
                +"[Clip]\nFontScheme=18\nVAlign=1\nShowAll=0\n"
                +"[Ellipsis]\nFontScheme=18\nVAlign=1\nShowAll=0\nAutoEtc=1\n"
                +"[Center]\nFontScheme=18\nVAlign=1\nHAlign=1\n"
                +"[Right]\nFontScheme=18\nVAlign=1\nHAlign=2\n")
                .getBytes(java.nio.charset.StandardCharsets.US_ASCII));
        TextProbe(){super(net.minecraft.network.chat.Component.literal("Original text control probe"));}
        @Override protected void initContents(){}
        private float boxWidth(){return Jx3UiSkin.font(18).getSplitter().stringWidth("剑网三")+.125f;}
        void verify(){
            float limit=boxWidth();
            check(Jx3OriginalText.line(SOURCE,"Default",VALUE,limit).text().equals(VALUE),"Default ShowAll truncated original text");
            var clip=Jx3OriginalText.line(SOURCE,"Clip",VALUE,limit);
            check(clip.text().equals("剑网三"),"Fractional original fitting changed visible glyphs: "+clip.text());
            var dots=Jx3OriginalText.line(SOURCE,"Ellipsis",VALUE,limit);
            check(dots.text().equals("剑网…")&&dots.alignmentWidth()==clip.alignmentWidth(),"Original last-glyph ellipsis/alignment changed");
        }
        @Override protected void renderContents(net.minecraft.client.gui.GuiGraphics g,int mx,int my,float partial){
            g.fill(12,20,320,190,0xE025343A);
            g.drawString(Jx3UiSkin.font(18),"Original single-line text probe",24,28,0xFFFFFFFF,false);
            int index=0;
            for(String section:new String[]{"Default","Clip","Ellipsis","Center","Right"}) {
                int y=48+index++*25;
                g.drawString(Jx3UiSkin.font(18),section,24,y+2,0xFFFFFFFF,false);
                g.renderOutline(180,y,(int)Math.ceil(boxWidth()),12,0xFF719D9C);
                Jx3OriginalText.drawBox(g,SOURCE,section,VALUE,180.25f,y+.25f,boxWidth(),12,0xFFFFFFFF);
            }
        }
        @Override public boolean isPauseScreen(){return false;}
    }

    private static final class FlowProbe extends Jx3ScaledScreen {
        private static final String PARAGRAPH="剑网三界面字体与长段文字换行验证。".repeat(4);
        private static final Jx3Layout SPACING=Jx3Layout.read(("[Probe]\n._WndType=WndFrame\nWidth=800\nHeight=520\n"
                +"[Spaced]\nFontScheme=18\nFontSpacing=2\n"
                +"[Clipped]\nFontScheme=18\nFontSpacing=2\nShowAll=0\nAutoEtc=1\n")
                .getBytes(java.nio.charset.StandardCharsets.US_ASCII));
        private static final Jx3Layout SOURCE=Jx3Layout.read(("[Probe]\n._WndType=WndFrame\nWidth=800\nHeight=520\n"
                +"[Wrapped]\nFontScheme=18\nMultiLine=1\nRowSpacing=4\nShowAll=1\n"
                +"[Center]\nFontScheme=18\nMultiLine=1\nRowSpacing=-2\nHAlign=1\nVAlign=1\n"
                +"[Truncated]\nFontScheme=18\nMultiLine=1\nShowAll=0\nAutoEtc=1\nHAlign=2\nVAlign=2\n"
                +"[Blank]\nFontScheme=18\nMultiLine=1\nRowSpacing=2\n")
                .getBytes(java.nio.charset.StandardCharsets.US_ASCII));
        FlowProbe(){super(net.minecraft.network.chat.Component.literal("Original multiline control probe"));}
        @Override protected void initContents(){}
        @Override protected int minimumCanvasWidth(){return 400;}
        @Override protected int minimumCanvasHeight(){return 260;}
        void verify(){
            var wrapped=Jx3OriginalText.flow(SOURCE,"Wrapped",PARAGRAPH,96,45);
            check(wrapped.rows().size()>2&&!wrapped.truncated(),"Original ShowAll multiline unexpectedly truncated");
            check(wrapped.rows().stream().map(Jx3TextLine.Fitted::text).collect(java.util.stream.Collectors.joining()).equals(PARAGRAPH),"Wrapped original text lost content");
            var clipped=Jx3OriginalText.flow(SOURCE,"Truncated",PARAGRAPH,75,16);
            check(clipped.truncated()&&clipped.rows().get(clipped.rows().size()-1).text().endsWith("…"),"Original height-limited last-row ellipsis missing");
            var category=Jx3OriginalText.flow(Jx3UiSkin.layout("skills"),"Text_KungFuName","羽林枪法",8.5f,40.5f);
            check(category.rows().stream().map(Jx3TextLine.Fitted::text).toList().equals(java.util.List.of("羽","林","枪","法"))&&category.rowSpacing()==-1,"Real narrow martial category lost wrapping/negative spacing");
            check(Jx3OriginalText.flow(SOURCE,"Blank","A\n\nB\n",60,24).rows().size()==3,"Original explicit blank line changed");
            String letters="剑网三字距对齐验证".repeat(8);
            var dense=Jx3OriginalText.flow(Jx3UiSkin.layout("skills"),"Text_IllustrateContent",letters,96,45);
            var normal=Jx3OriginalText.flow(SOURCE,"Wrapped",letters,96,45);
            check(dense.rows().get(0).text().length()>normal.rows().get(0).text().length(),"Original negative glyph spacing did not affect wrapping");
            check(dense.rows().stream().map(Jx3TextLine.Fitted::text).collect(java.util.stream.Collectors.joining()).equals(letters),"Spaced source paragraph lost text");
            var sample=Jx3OriginalText.line(SPACING,"Spaced","剑网三",300);
            check(sample.alignmentWidth()==Jx3UiSkin.font(18).getSplitter().stringWidth("剑网三")+2,"Positive glyph gap was not measured between glyphs");
            float pairWidth=Jx3UiSkin.font(18).getSplitter().stringWidth("剑网")+1;
            var styled=Jx3OriginalText.line(SPACING,"Clipped","\u00a7a剑网三",pairWidth);
            check(styled.text().equals("\u00a7a剑…"),"Spacing/ellipsis split an inline style or fitted glyph");
        }
        private void box(net.minecraft.client.gui.GuiGraphics g,String section,String value,int x,int y,int w,int h){
            g.renderOutline(x,y,w,h,0xFF719D9C);
            Jx3OriginalText.drawBox(g,SOURCE,section,value,x,y,w,h,0xFFFFFFFF);
        }
        @Override protected void renderContents(net.minecraft.client.gui.GuiGraphics g,int mx,int my,float partial){
            g.fill(12,20,388,246,0xE025343A);
            g.drawString(Jx3UiSkin.font(18),"Original horizontal multiline probe",24,28,0xFFFFFFFF,false);
            g.drawString(Jx3UiSkin.font(18),"ShowAll + rows",24,48,0xFFFFFFFF,false);
            box(g,"Wrapped",PARAGRAPH,24,70,96,45);
            g.drawString(Jx3UiSkin.font(18),"Center / -2",144,48,0xFFFFFFFF,false);
            box(g,"Center","天策武学分类与目标增强说明",144,70,48,60);
            g.drawString(Jx3UiSkin.font(18),"Height / ellipsis",240,48,0xFFFFFFFF,false);
            box(g,"Truncated",PARAGRAPH,240,70,75,16);
            g.drawString(Jx3UiSkin.font(18),"Original narrow category",24,166,0xFFFFFFFF,false);
            g.renderOutline(24,186,9,41,0xFF719D9C);
            Jx3OriginalText.drawBox(g,Jx3UiSkin.layout("skills"),"Text_KungFuName","羽林枪法",24,186,8.5f,40.5f,0xFFFFFFFF);
            g.drawString(Jx3UiSkin.font(18),"Explicit blank row",144,166,0xFFFFFFFF,false);
            box(g,"Blank","A\n\nB\n",144,186,60,24);
            g.drawString(Jx3UiSkin.font(18),"Gap +2 / source -1",240,166,0xFFFFFFFF,false);
            Jx3OriginalText.drawBox(g,SPACING,"Spaced","剑网三字距 \u00a7a样本",240,186,120,16,0xFFFFFFFF);
            Jx3OriginalText.drawBox(g,Jx3UiSkin.layout("skills"),"Text_IllustrateContent",PARAGRAPH,240,210,120,24,0xFFFFFFFF);
        }
        @Override public boolean isPauseScreen(){return false;}
    }

    private static final class VerticalProbe extends Jx3ScaledScreen {
        private static final Jx3Layout SOURCE=Jx3Layout.read(("[Probe]\n._WndType=WndFrame\nWidth=640\nHeight=400\n"
                +"[Inherited]\nFontScheme=42\nHAlign=1\nVAlign=1\n"
                +"[Explicit]\nFontScheme=18\nVertical=1\nHAlign=1\nVAlign=1\nFontSpacing=2\n"
                +"[Clip]\nFontScheme=42\nShowAll=0\nAutoEtc=1\nHAlign=1\nVAlign=1\n"
                +"[Columns]\nFontScheme=42\nMultiLine=1\nShowAll=0\nAutoEtc=1\nHAlign=1\nVAlign=1\n"
                +"[Forward]\nFontScheme=42\nMultiLine=1\nVertLtoR=1\nHAlign=1\nVAlign=1\nRowSpacing=2\n")
                .getBytes(java.nio.charset.StandardCharsets.US_ASCII));
        VerticalProbe(){super(net.minecraft.network.chat.Component.literal("Original vertical text probe"));}
        @Override protected void initContents(){}
        void verify(){
            check(Jx3UiSkin.fontVertical(42)&&!Jx3UiSkin.fontVertical(18),"Font-level Vertical metadata was lost");
            check(Jx3UiSkin.verticalAdvance(42)==7.5f&&Jx3UiSkin.columnWidth(42)==8,"Original vmtx/max-width geometry changed");
            check(Jx3UiSkin.verticalAdvance(18)==7.5f&&Jx3UiSkin.columnWidth(18)==8,"Control-forced vertical metrics fell back to the line height");
            check(Math.abs(Jx3UiSkin.font(18).getSplitter().stringWidth("剑网三")-22.5)<.0001,"Original em width was shrunk by STB pixel-height normalization");
            var metrics=Jx3UiSkin.fontMetrics(Jx3UiSkin.font(18));
            check(metrics!=null&&metrics.baseline==7&&metrics.ascent==6.73828125f&&Jx3UiSkin.fontHeight(18)==8.5f,"Original baseline/line height metadata changed");
            check(Jx3OriginalText.vertical(SOURCE,"Inherited")&&Jx3OriginalText.vertical(SOURCE,"Explicit"),"Font/control vertical dispatch changed");
            var title=Jx3OriginalText.verticalLine(SOURCE,"Inherited","奇穴",11);
            check(title.text().equals("奇穴")&&title.alignmentWidth()==15,"Vertical title was fitted as horizontal text");
            var clipped=Jx3OriginalText.verticalLine(SOURCE,"Clip","\u00a7a剑网三",16);
            check(clipped.text().equals("\u00a7a剑…")&&clipped.alignmentWidth()==15,"Vertical styled clipping/ellipsis changed");
            var columns=Jx3OriginalText.columns(SOURCE,"Columns","剑网三界面文字排版验证",16,23);
            check(columns.rows().size()==2&&columns.rows().get(0).text().equals("剑网三")
                    &&columns.rows().get(1).text().equals("界面…")&&columns.truncated(),"Vertical column dimensions/ellipsis changed");
            check(Jx3UiSkin.layout("skills").number("Text_QiXueName_22","FontScheme",0)==42,"Real martial title lost its original vertical font");
        }
        private void box(net.minecraft.client.gui.GuiGraphics g,String section,String value,int x,int y,int width,int height){
            g.renderOutline(x,y,width,height,0xFF86AAA5);
            Jx3OriginalText.drawBox(g,SOURCE,section,value,x,y,width,height,0xFFFFFFFF);
        }
        @Override protected void renderContents(net.minecraft.client.gui.GuiGraphics g,int mx,int my,float partial){
            g.fill(12,20,380,258,0xE025343A);
            g.drawString(Jx3UiSkin.font(18),"Original font/control Vertical",24,28,0xFFFFFFFF,false);
            g.drawString(Jx3UiSkin.font(18),"Font 42 / explicit 18 / clip",24,54,0xFFFFFFFF,false);
            box(g,"Inherited","奇穴",32,80,11,46);
            box(g,"Explicit","剑网三ABC",94,80,12,70);
            box(g,"Clip","\u00a7a剑网三",160,80,16,46);
            g.drawString(Jx3UiSkin.font(18),"Right to left / source VertLtoR",24,174,0xFFFFFFFF,false);
            box(g,"Columns","剑网三界面文字排版验证",32,200,16,23);
            box(g,"Forward","剑网三\n界面字\n体",112,200,32,23);
            Jx3OriginalText.drawBox(g,Jx3UiSkin.layout("skills"),"Text_QiXueName_22","奇穴",240,80,11,46,0xFFFFFFFF);
        }
        @Override public boolean isPauseScreen(){return false;}
    }

    private static final class FontIdProbe extends Jx3ScaledScreen {
        private static final int[] SCHEMES={0,18,51,85,114,140,178,10,175,224,7};
        FontIdProbe(){super(net.minecraft.network.chat.Component.literal("Original loaded FontID sizes"));}
        @Override protected void initContents(){}
        void verify(){
            var rows=new JsonArray();
            var original=Jx3UiSkin.font(18);
            var originalSet=((com.ultimate_kevin.mirror_moon_engine.mixin.FontAccessor)original).mirrorMoon$getFontSet(new net.minecraft.resources.ResourceLocation("minecraft","default"));
            check(originalSet.getGlyphInfo('A',false).getClass().getName().contains("Jx3FreeTypeGlyphProvider"),"Original font still uses the previous rasterizer");
            check(Math.abs(original.getSplitter().stringWidth("ABC01")-23.5)<.0001,"Loaded hinted Latin/numeric advance is not used for actual UI text");
            for(int scheme:SCHEMES){
                var font=Jx3UiSkin.font(scheme);
                float advance=font.getSplitter().stringWidth("剑网三");
                check(Math.abs(advance-(scheme==0?24:22.5))<.0001,
                        "Legacy scheme Size replaced the loaded FontID: "+scheme+"/"+advance);
                var row=new JsonObject();row.addProperty("scheme",scheme);
                row.addProperty("threeChineseAdvance",advance);
                row.addProperty("lineHeight",Jx3UiSkin.fontHeight(scheme));rows.add(row);
            }
            var sample=new JsonObject();sample.addProperty("uiScale",HudSettings.get().uiScale);
            sample.addProperty("guiScale",Minecraft.getInstance().getWindow().getGuiScale());
            sample.add("schemes",rows);fontIdSamples.add(sample);
            try{Files.writeString(file("ui-port/fontid-native-metrics.json"),SkillCodec.GSON.toJson(fontIdSamples));}
            catch(java.io.IOException error){throw new IllegalStateException(error);}
        }
        @Override protected void renderContents(net.minecraft.client.gui.GuiGraphics g,int mx,int my,float partial){
            g.fill(12,20,380,300,0xF025343A);
            g.drawString(Jx3UiSkin.font(18),"Original FontID / loaded em / sample",24,28,0xFFFFFFFF,false);
            int y=54;
            for(int scheme:SCHEMES){
                var font=Jx3UiSkin.font(scheme);
                g.drawString(Jx3UiSkin.font(18),Integer.toString(scheme),24,y,0xFFFFFFFF,false);
                g.drawString(Jx3UiSkin.font(18),scheme==0?"16":"15",78,y,0xFFFFFFFF,false);
                g.drawString(font,"剑网三 · 背包武学 ABC 012",126,y,Jx3UiSkin.textColor(scheme,"",0xFFFFFFFF),false);
                y+=21;
            }
        }
        @Override public boolean isPauseScreen(){return false;}
    }

    private static final class FontBorderProbe extends Jx3ScaledScreen {
        private static final int[] SCHEMES={18,224,7,15,99,238};
        FontBorderProbe(){super(net.minecraft.network.chat.Component.literal("Original font outlines"));}
        @Override protected void initContents(){}
        void verify(){
            for(int scheme:SCHEMES){
                var body=Jx3UiSkin.font(scheme);var outline=Jx3UiSkin.borderFont(body);
                if(scheme==18){check(outline==null,"Unoutlined original scheme gained a border");continue;}
                check(outline!=null,"Original border scheme has no outline atlas: "+scheme);
                check(body!=Jx3UiSkin.font(scheme==238?0:18),"Different font schemes share rendering-style identity");
                check(Math.abs(body.getSplitter().stringWidth("剑网三ABC01")-outline.getSplitter().stringWidth("剑网三ABC01"))<.0001,"Outline changed original text layout");
                var id=new net.minecraft.resources.ResourceLocation("minecraft","default");
                var bodyInfo=((com.ultimate_kevin.mirror_moon_engine.mixin.FontAccessor)body).mirrorMoon$getFontSet(id).getGlyphInfo('剑',false);
                var outlineInfo=((com.ultimate_kevin.mirror_moon_engine.mixin.FontAccessor)outline).mirrorMoon$getFontSet(id).getGlyphInfo('剑',false);
                var dimensions=new int[4];
                bodyInfo.bake(info->{dimensions[0]=info.getPixelWidth();dimensions[1]=info.getPixelHeight();return null;});
                outlineInfo.bake(info->{dimensions[2]=info.getPixelWidth();dimensions[3]=info.getPixelHeight();return null;});
                check(dimensions[2]>dimensions[0]&&dimensions[3]>dimensions[1],"Outline atlas reused body pixels: "+scheme);
                check((Jx3UiSkin.borderColor(body,0x80FFFFFF)>>>24)==128,"Outline lost parent opacity");
            }
        }
        @Override protected void renderContents(net.minecraft.client.gui.GuiGraphics g,int mx,int my,float partial){
            g.fill(12,20,460,285,0xFF25343A);
            g.drawString(Jx3UiSkin.font(18),"Original outline / same body without outline",24,30,0xFFFFFFFF,false);
            int y=58;
            for(int scheme:SCHEMES){
                g.fill(20,y-3,448,y+25,0xFF85959D);
                g.drawString(Jx3UiSkin.font(18),Integer.toString(scheme),24,y,0xFFFFFFFF,false);
                g.drawString(Jx3UiSkin.font(scheme),"剑网三 ABC01",72,y,0xFFFFFFFF,false);
                g.drawString(Jx3UiSkin.font(scheme==238?0:18),"剑网三 ABC01",270,y,0xFFFFFFFF,false);
                var text=net.minecraft.network.chat.Component.literal("彩色 ABC").withStyle(net.minecraft.ChatFormatting.YELLOW).getVisualOrderText();
                g.drawString(Jx3UiSkin.font(scheme),text,72,y+12,0xFFFFFFFF,false);
                y+=35;
            }
        }
        @Override public boolean isPauseScreen(){return false;}
    }

    public static boolean textTick(int tick,Consumer<String> shot)throws Exception {
        var mc=Minecraft.getInstance();
        if(tick<=500){Jx3MartialValidation.tick(tick,shot);return false;}
        if(tick==502){textSavedScale=HudSettings.get().uiScale;textSavedGui=mc.options.guiScale().get();HudSettings.get().uiScale=.75;mc.options.guiScale().set(2);mc.resizeDisplay();}
        if(tick==505)shot.accept("jx3-text-martial-longname-scale075-gui2.png");
        if(tick==507)hoverLongSkill();
        if(tick==509){verifyLongSkillTooltip();shot.accept("jx3-text-martial-fullname-tip-scale075-gui2.png");}
        if(tick==510)mc.setScreen(new Jx3CharacterScreen(mc.player));
        if(tick==520)shot.accept("jx3-text-character-scale075-gui2.png");
        if(tick==530)mc.setScreen(new TextProbe());
        if(tick==540){((TextProbe)mc.screen).verify();shot.accept("jx3-text-source-flags-scale075-gui2.png");}
        if(tick==550){HudSettings.get().uiScale=1.25;mc.options.guiScale().set(4);mc.resizeDisplay();}
        if(tick==560){((TextProbe)mc.screen).verify();shot.accept("jx3-text-source-flags-scale125-gui4.png");}
        if(tick==565)mc.setScreen(SkillBookScreen.create("mirror_moon_engine:jx3_martial_validation/learn"));
        if(tick==566)hoverLongSkill();
        if(tick==568){verifyLongSkillTooltip();shot.accept("jx3-text-martial-fullname-tip-scale125-gui4.png");}
        if(tick==570)mc.setScreen(new Jx3CharacterScreen(mc.player));
        if(tick==580)shot.accept("jx3-text-character-scale125-gui4.png");
        if(tick==590){HudSettings.get().uiScale=.75;mc.options.guiScale().set(2);mc.resizeDisplay();mc.setScreen(new FlowProbe());}
        if(tick==600){((FlowProbe)mc.screen).verify();shot.accept("jx3-text-multiline-scale075-gui2.png");}
        if(tick==610){HudSettings.get().uiScale=1.25;mc.options.guiScale().set(4);mc.resizeDisplay();}
        if(tick==620){((FlowProbe)mc.screen).verify();shot.accept("jx3-text-multiline-scale125-gui4.png");}
        if(tick==630){HudSettings.get().uiScale=.75;mc.options.guiScale().set(2);mc.resizeDisplay();mc.setScreen(new VerticalProbe());}
        if(tick==640){((VerticalProbe)mc.screen).verify();shot.accept("jx3-text-vertical-scale075-gui2.png");}
        if(tick==650){HudSettings.get().uiScale=1.25;mc.options.guiScale().set(4);mc.resizeDisplay();}
        if(tick==660){((VerticalProbe)mc.screen).verify();shot.accept("jx3-text-vertical-scale125-gui4.png");}
        if(tick==670){HudSettings.get().uiScale=.75;mc.options.guiScale().set(2);mc.resizeDisplay();mc.setScreen(new FontIdProbe());}
        if(tick==680){((FontIdProbe)mc.screen).verify();shot.accept("jx3-text-fontid-scale075-gui2.png");}
        if(tick==690){HudSettings.get().uiScale=1.25;mc.options.guiScale().set(4);mc.resizeDisplay();}
        if(tick==700){((FontIdProbe)mc.screen).verify();shot.accept("jx3-text-fontid-scale125-gui4.png");}
        if(tick==710){HudSettings.get().uiScale=.75;mc.options.guiScale().set(2);mc.resizeDisplay();mc.setScreen(new FontBorderProbe());}
        if(tick==720){((FontBorderProbe)mc.screen).verify();shot.accept("jx3-text-original-borders-scale075-gui2.png");}
        if(tick==730){HudSettings.get().uiScale=1.25;mc.options.guiScale().set(4);mc.resizeDisplay();}
        if(tick==740){((FontBorderProbe)mc.screen).verify();shot.accept("jx3-text-original-borders-scale125-gui4.png");}
        if(tick==750){mc.setScreen(null);HudSettings.get().uiScale=textSavedScale;mc.options.guiScale().set(textSavedGui);mc.resizeDisplay();}
        if(tick==760){fontsBeforeReload=com.ultimate_kevin.mirror_moon_engine.rpg.client.font.Jx3FreeTypeFont.liveFonts();check(fontsBeforeReload>0,"No original native fonts are live");fontReload=mc.reloadResourcePacks();}
        if(tick>760&&fontReload!=null&&fontReload.isDone()){
            fontReload.join();fontReload=null;
            check(com.ultimate_kevin.mirror_moon_engine.rpg.client.font.Jx3FreeTypeFont.liveFonts()==fontsBeforeReload,"Resource reload leaked or dropped original native fonts");
            mc.setScreen(new FontIdProbe());fontReloadComplete=tick;
            var reload=new JsonObject();reload.addProperty("liveFontsBefore",fontsBeforeReload);reload.addProperty("liveFontsAfter",com.ultimate_kevin.mirror_moon_engine.rpg.client.font.Jx3FreeTypeFont.liveFonts());
            reload.addProperty("actualUiLatinAdvance",Jx3UiSkin.font(18).getSplitter().stringWidth("ABC01"));
            Files.writeString(file("ui-port/native-font-reload.json"),SkillCodec.GSON.toJson(reload));
        }
        if(fontReloadComplete>=0){
            if(mc.getOverlay()!=null)fontOverlayHiddenSince=-1;
            else if(fontOverlayHiddenSince<0)fontOverlayHiddenSince=tick;
        }
        if(fontOverlayHiddenSince>=0&&tick>=fontOverlayHiddenSince+4&&fontReloadShotAt<0){
            ((FontIdProbe)mc.screen).verify();shot.accept("jx3-text-native-font-after-reload.png");fontReloadShotAt=tick;
        }
        if(fontReloadShotAt>=0&&tick>=fontReloadShotAt+10){
            check(mc.screen instanceof FontIdProbe,"Font probe closed before its screenshot completed");mc.setScreen(null);
            Files.writeString(file("jx3-text-client-result.txt"),"PASS\nActual martial learning/skills/talent callbacks, original vertical title, horizontal/vertical text probes, original FreeType C renderer and loaded glyph advances, Latin/numeric ABC01=23.5 and Chinese triple22.5 in the actual UI font; source baseline/line geometry, inherited direction, clipping/spacing/wrapping/ellipsis, long-name tooltip and loaded FontID sizes at0.75/GUI2 and1.25/GUI4. Original border1/2 schemes use separate expanded glyph atlases with unchanged body advances, scheme identity and parent opacity; plain and styled colored text displayed at both scales. Real resource reload retained native font count and repainted text including border schemes. Controlled probes do not accept full original business flows. Original projection/independent FontScale/mixed rich-style routing, full runtime backend/DPI equivalence and full UI remain pending; no physical input/IME or external TCP claim.\n");return true;
        }
        if(tick>2400&&(fontReload!=null||fontReloadComplete>=0))throw new IllegalStateException("Original native font reload/overlay did not finish");
        return false;
    }
    private static Path file(String name) { return Minecraft.getInstance().gameDirectory.toPath().toAbsolutePath().normalize().getParent().resolve("build/"+name); }
    private static void check(boolean value,String message) { if(!value)throw new IllegalStateException(message); }
    private static Jx3BackpackScreen<?> bag() {
        var mc=Minecraft.getInstance();
        check(mc.screen instanceof Jx3BackpackScreen<?> &&mc.player.containerMenu instanceof RpgBagMenu,"Real server-owned backpack missing");
        return (Jx3BackpackScreen<?>)mc.screen;
    }
    private static JsonArray items() {
        var rows=new JsonArray();
        for(var slot:bag().getMenu().slots)if(!slot.getItem().isEmpty()){
            var row=new JsonObject();row.addProperty("slot",slot.index);
            row.addProperty("stack",slot.getItem().save(new CompoundTag()).toString());rows.add(row);
        }
        return rows;
    }
    private static void contained() {
        var s=bag();check(s.getGuiLeft()>=0&&s.getGuiTop()>=0&&s.getGuiLeft()+s.getXSize()<=s.width&&s.getGuiTop()+s.getYSize()<=s.height,"Pixel-scaled backpack escaped the real canvas");
    }
    private static void metrics(String stage) throws Exception {
        var mc=Minecraft.getInstance();var window=mc.getWindow();var viewport=bag().uiViewport();
        double dpi=Jx3UiMetrics.displayPixelScale();
        double logicalFactor=viewport.scale()*window.getGuiScale()/dpi;
        check(Math.abs(logicalFactor-2*HudSettings.get().uiScale)<.001,"UI has the wrong logical size on the native display");
        var row=new JsonObject();row.addProperty("stage",stage);
        row.addProperty("framebufferWidth",window.getWidth());row.addProperty("framebufferHeight",window.getHeight());
        row.addProperty("logicalWindowWidth",window.getScreenWidth());row.addProperty("logicalWindowHeight",window.getScreenHeight());
        row.addProperty("displayPixelScale",dpi);row.addProperty("guiScale",window.getGuiScale());
        row.addProperty("preferredUiScale",HudSettings.get().uiScale);row.addProperty("logicalFactor",logicalFactor);
        row.addProperty("backpackLogicalWidth",bag().getXSize()*logicalFactor);
        row.addProperty("backpackLogicalHeight",bag().getYSize()*logicalFactor);scaleSamples.add(row);
        Files.writeString(file("ui-port/scale-native-metrics.json"),SkillCodec.GSON.toJson(scaleSamples));
        typographyMetrics(stage);
    }
    private static void typographyMetrics(String stage) throws Exception {
        var field=Jx3BackpackScreen.class.getDeclaredField("textLayout");field.setAccessible(true);
        var source=(Jx3Layout)field.get(bag());
        var title=source.rectangle("Text_Title",0,0);
        var coin=source.rectangle("Text_Coin",0,0);
        var icon=source.rectangle("Image_Coin",0,0);
        check(title.width()==bag().getXSize()*2&&title.height()==33,"Backpack title lost original resized bounds");
        check(coin.x()+coin.width()==bag().getXSize()*2-47&&coin.y()==bag().getYSize()*2-27,"Coin text did not retain original parent/resize offsets");
        check(icon.x()+icon.width()==bag().getXSize()*2-23,"Coin icon lost original right margin");
        var sample=new JsonObject();sample.addProperty("stage",stage);
        for(String section:new String[]{"Text_Title","Text_Bag1","Text_Coin"}) {
            var row=new JsonObject();int scheme=source.number(section,"FontScheme",0);
            row.addProperty("fontScheme",scheme);row.addProperty("fontHeight",Jx3UiSkin.fontHeight(scheme));
            row.addProperty("sourceHeight",source.number(section,"Height",0));
            row.addProperty("verticalAlignment",source.number(section,"VAlign",0));sample.add(section,row);
        }
        sample.addProperty("coinSourceX",coin.x());sample.addProperty("coinSourceY",coin.y());
        sample.addProperty("guiScale",Minecraft.getInstance().getWindow().getGuiScale());
        sample.addProperty("canvasScale",bag().uiViewport().scale());typographySamples.add(sample);
        Files.writeString(file("ui-port/bag-typography-native-metrics.json"),SkillCodec.GSON.toJson(typographySamples));
    }
    private static void fontMetrics() throws Exception {
        var rows=new JsonArray();
        for(int scheme:new int[]{0,2,18,50,248,328}) {
            var face=Jx3UiSkin.font(scheme);
            var set=((com.ultimate_kevin.mirror_moon_engine.mixin.FontAccessor)face).mirrorMoon$getFontSet(new net.minecraft.resources.ResourceLocation("minecraft","default"));
            for(int character:"背包甲Ag01".codePoints().toArray()) {
                set.getGlyphInfo(character,false).bake(sheet->{
                    float top=sheet.getUp()-3,bottom=sheet.getDown()-3;
                    double outputPixels=2*HudSettings.get().uiScale*Jx3UiMetrics.displayPixelScale();
                    check(sheet.getOversample()+.0001>=outputPixels,"Original glyph raster is smaller than the active framebuffer transform");
                    check(top>=-.5&&bottom<=Jx3UiSkin.fontHeight(scheme)+1,"TTF glyph lies outside its original line box: "+scheme+"/"+character+" "+top+".."+bottom);
                    var row=new JsonObject();row.addProperty("scheme",scheme);row.addProperty("character",new String(Character.toChars(character)));
                    row.addProperty("lineHeight",Jx3UiSkin.fontHeight(scheme));row.addProperty("inkTop",top);row.addProperty("inkBottom",bottom);
                    row.addProperty("rasterOversample",sheet.getOversample());row.addProperty("rasterWidth",sheet.getPixelWidth());row.addProperty("rasterHeight",sheet.getPixelHeight());rows.add(row);
                    row.addProperty("framebufferPixelsPerCanvasUnit",outputPixels);
                    return null;
                });
            }
        }
        Files.createDirectories(file("ui-port/font-native-metrics.json").getParent());
        Files.writeString(file("ui-port/font-native-metrics.json"),SkillCodec.GSON.toJson(rows));
    }
    private static void press(String label) {
        var s=(Jx3UiSettingsScreen)Minecraft.getInstance().screen;
        var button=s.children().stream().filter(w->w instanceof Jx3OriginalButton b&&b.getMessage().getString().equals(label)).map(w->(Jx3OriginalButton)w).findFirst().orElseThrow();
        double x=s.screenCoordinate(button.getX()+button.getWidth()/2d),y=s.screenCoordinate(button.getY()+button.getHeight()/2d);
        check(s.mouseClicked(x,y,0),"Original settings button did not receive its scaled pointer: "+label);s.mouseReleased(x,y,0);
    }
    private static void slider(double fraction) {
        var s=(Jx3UiSettingsScreen)Minecraft.getInstance().screen;
        var control=s.children().stream().filter(w->w instanceof AbstractSliderButton).map(w->(AbstractSliderButton)w).findFirst().orElseThrow();
        double x=s.screenCoordinate(control.getX()+4+fraction*(control.getWidth()-8)),y=s.screenCoordinate(control.getY()+control.getHeight()/2d);
        check(s.mouseClicked(x,y,0),"Original scale slider missed its native coordinates");s.mouseReleased(x,y,0);
    }
    private static boolean restart(int tick,Consumer<String> shot)throws Exception {
        var mc=Minecraft.getInstance();
        if(tick==20){
            Files.deleteIfExists(file("jx3-pixel-ui-restart-client-result.txt"));
            bookmark=SkillCodec.GSON.fromJson(Files.readString(file("jx3-pixel-ui-restart-bookmark.json")),JsonObject.class);
            check(bookmark.get("process").getAsLong()!=ProcessHandle.current().pid(),"Restart reused the same JVM");
            var h=HudSettings.get();
            check(h.uiScale==1&&h.uiScaleVersion==2&&h.backpackX==bookmark.get("x").getAsDouble()&&h.backpackY==bookmark.get("y").getAsDouble(),"Fresh JVM lost saved scale or backpack position");
        }
        if(tick==30)mc.setScreen(new InventoryScreen(mc.player));
        if(tick==50){
            contained();check(items().equals(bookmark.getAsJsonArray("items")),"Fresh world/menu changed actual backpack items or NBT");
            check(((RpgBagMenu)mc.player.containerMenu).capacities().equals(java.util.List.of(60,32,30,30,26,12)),"Fresh JVM lost the six real bag capacities");
            shot.accept("jx3-pixel-scale-backpack-fresh-jvm.png");
        }
        if(tick==65){Files.writeString(file("jx3-pixel-ui-restart-client-result.txt"),"PASS\nNew native JVM restored saved version2/1.0, exact backpack position, all six bag capacities and every occupied real server slot/count/NBT from the disposable world.\n");return true;}
        return false;
    }
    public static boolean tick(int tick,Consumer<String> shot)throws Exception {
        if(Boolean.getBoolean("mirrorMoon.jx3PixelUiRestart"))return restart(tick,shot);
        var mc=Minecraft.getInstance();
        if(tick==20){Files.deleteIfExists(file("jx3-pixel-ui-client-result.txt"));fontMetrics();}
        if(tick<=675){Jx3BagStorageValidation.tick(tick,shot);if(tick==605||tick==640){contained();metrics("storage-"+tick);}return false;}
        if(tick==680)bag().onClose();
        if(tick==700){previousScale=HudSettings.get().uiScale;mc.setScreen(new Jx3UiSettingsScreen(null));}
        if(tick==710){slider(.5);check(HudSettings.get().uiScale==previousScale,"Scale draft applied before confirmation");}
        if(tick==715)press("应用");
        if(tick==720){check(Math.abs(HudSettings.get().uiScale-1.25)<.001,"Original Apply did not save 1.25 scale");slider(0);}
        if(tick==730){press("取消");check(mc.screen==null&&Math.abs(HudSettings.get().uiScale-1.25)<.001,"Cancel changed the applied scale");}
        if(tick==735)mc.setScreen(new Jx3UiSettingsScreen(null));
        if(tick==745){press("恢复默认");press("确定");check(HudSettings.get().uiScale==1,"Original Restore Default did not apply 1.0");}
        if(tick==755){
            HudSettings.get().backpackWidth=594;HudSettings.get().backpackHeight=624;
            org.lwjgl.glfw.GLFW.glfwSetWindowSize(mc.getWindow().getWindow(),1260,720);
            mc.options.guiScale().set(2);mc.resizeDisplay();mc.setScreen(new InventoryScreen(mc.player));
        }
        if(tick==763)((com.ultimate_kevin.mirror_moon_engine.mixin.MouseInputAccessor)mc.mouseHandler).mirrorMoon$onMove(mc.getWindow().getWindow(),1,1);
        if(tick==765){contained();metrics("default-gui2");shot.accept("jx3-font-default-backpack-gui2.png");}
        if(tick==767){
            var s=bag();var slot=s.getMenu().slots.stream().filter(v->v.x>=0&&v.y>=0&&!v.getItem().isEmpty()).findFirst().orElseThrow();
            double x=s.screenCoordinate(s.getGuiLeft()+slot.x+8)*mc.getWindow().getScreenWidth()/mc.getWindow().getGuiScaledWidth();
            double y=s.screenCoordinate(s.getGuiTop()+slot.y+8)*mc.getWindow().getScreenHeight()/mc.getWindow().getGuiScaledHeight();
            ((com.ultimate_kevin.mirror_moon_engine.mixin.MouseInputAccessor)mc.mouseHandler).mirrorMoon$onMove(mc.getWindow().getWindow(),x,y);
        }
        if(tick==770){check(Jx3Tooltip.lastFrame()!=null&&Jx3Tooltip.lastFrame().item(),"Actual item tooltip was not rendered after the font correction");shot.accept("jx3-font-item-tooltip.png");}
        if(tick==775){
            contained();var s=bag();oldX=HudSettings.get().backpackX;oldY=HudSettings.get().backpackY;
            double x=s.screenCoordinate(s.getGuiLeft()+s.getXSize()/2d),y=s.screenCoordinate(s.getGuiTop()+6);
            double dx=s.screenCoordinate(-30),dy=s.screenCoordinate(18);
            s.mouseClicked(x,y,0);s.mouseDragged(x+dx,y+dy,0,dx,dy);s.mouseReleased(x+dx,y+dy,0);
            check(HudSettings.get().backpackX!=oldX||HudSettings.get().backpackY!=oldY,"Original title drag did not save a changed position");
        }
        if(tick==780){mc.options.guiScale().set(4);mc.resizeDisplay();}
        if(tick==785){contained();metrics("default-gui4");shot.accept("jx3-font-backpack-typography-gui4.png");}
        if(tick==786)bag().onClose();
        if(tick==790)mc.setScreen(new InventoryScreen(mc.player));
        if(tick==800){
            contained();metrics("default-restored");var h=HudSettings.get();check(HudSettings.save(),"Applied scale/layout could not be persisted");
            var saved=SkillCodec.GSON.fromJson(Files.readString(WorkshopFiles.ROOT.resolve("hud-layout.json")),JsonObject.class);
            check(saved.get("uiScale").getAsDouble()==1&&saved.get("uiScaleVersion").getAsInt()==2,"Saved HUD did not record the new scale version");
            bookmark=new JsonObject();bookmark.addProperty("process",ProcessHandle.current().pid());bookmark.addProperty("x",h.backpackX);bookmark.addProperty("y",h.backpackY);bookmark.add("items",items());
            Files.writeString(file("jx3-pixel-ui-restart-bookmark.json"),SkillCodec.GSON.toJson(bookmark));shot.accept("jx3-pixel-scale-original-backpack.png");
        }
        if(tick==815){Files.writeString(file("jx3-pixel-ui-client-result.txt"),"PASS\nCurrent real60+five-bag/packet21 storage baseline passed; original scale slider draft/apply1.25/cancel/default1.0 passed; scaled title drag, real menu close/reopen and version2 HUD persistence passed; original glyph ink bounds and display-aware raster density passed; normal1260x720/GUI2 and GUI4 maintain logical scale. Fresh-JVM verification is a separate required run.\n");return true;}
        return false;
    }
}
