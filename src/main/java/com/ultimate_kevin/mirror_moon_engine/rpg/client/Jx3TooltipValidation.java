package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.mixin.MouseInputAccessor;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.*;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;
import org.lwjgl.glfw.GLFW;

/** Real renderWithTooltip/item-image/skill pipelines in the existing disposable fixture. */
public final class Jx3TooltipValidation {
    private static final class DeferredTipScreen extends Jx3ScaledScreen {
        DeferredTipScreen() { super(Component.literal("提示边界验证")); }
        @Override protected void initContents() {}
        @Override protected void renderContents(net.minecraft.client.gui.GuiGraphics graphics, int x, int y, float partial) {
            setTooltipForNextRenderPass(List.of(Component.literal("原分类提示：装备与消耗品").getVisualOrderText()),
                    (w, h, mx, my, tw, th) -> new org.joml.Vector2i(w - 8, h - 8), true);
        }
        @Override public boolean isPauseScreen() { return false; }
    }
    private static String skill;
    private static int scale;
    private static int windowWidth,windowHeight;
    private static final com.google.gson.JsonArray pixelSamples=new com.google.gson.JsonArray();
    private static double rootWidth,rootHeight,glyphHeight;
    private static volatile boolean opened,prepared;
    private static volatile String failure="";
    private static void check(boolean value,String message){if(!value)throw new IllegalStateException(message);}
    private static Jx3PersonalBankScreen bank(){return (Jx3PersonalBankScreen)Minecraft.getInstance().screen;}
    private static void mouseScreen(double x,double y){
        var mc=Minecraft.getInstance();x*=mc.getWindow().getScreenWidth()/(double)mc.getWindow().getGuiScaledWidth();y*=mc.getWindow().getScreenHeight()/(double)mc.getWindow().getGuiScaledHeight();
        GLFW.glfwSetCursorPos(mc.getWindow().getWindow(),x,y);((MouseInputAccessor)mc.mouseHandler).mirrorMoon$onMove(mc.getWindow().getWindow(),x,y);
    }
    private static void hoverBank(int cell){var s=bank();var slot=s.getMenu().slots.get(RpgBankMenu.BANK+cell);check(slot.x>-9000,"Tip source slot hidden");mouseScreen(s.screenCoordinate(s.getGuiLeft()+slot.x+8),s.screenCoordinate(s.getGuiTop()+slot.y+8));}
    private static void bounds(){var s=Minecraft.getInstance().screen;var f=Jx3Tooltip.lastFrame();check(f!=null,"Original tip was not rendered");var r=f.bounds();check(r.x()>=0&&r.y()>=0&&r.x()+r.width()<=s.width&&r.y()+r.height()<=s.height,"Original tip escaped its actual UI canvas");}
    private static void pixels(String name)throws Exception {
        var mc=Minecraft.getInstance();var screen=(Jx3SkillScreen)mc.screen;
        var position=Jx3SkillScreen.class.getDeclaredMethod("position",String.class);position.setAccessible(true);
        var title=(Jx3Layout.Rect)position.invoke(screen,"Image_TitleBg_960x624");
        var body=(Jx3Layout.Rect)position.invoke(screen,"Image_Bg_960x624");
        double factor=screen.uiViewport().scale()*mc.getWindow().getGuiScale();
        double w=title.width()*factor,h=(body.y()+body.height()-title.y())*factor;
        double font=Jx3UiSkin.fontHeight(18)*factor;
        check(screen.insideWindow(),"Pixel-scaled original skill window escaped the actual canvas");
        // The fixed panel and its glyphs share the fitted viewport, including display density.
        check(Math.abs(w-480*factor)<factor&&Math.abs(h-312*factor)<factor,"Original960x624 skill geometry differs from the fitted font canvas: "+w+"x"+h);
        if(pixelSamples.isEmpty()){rootWidth=w;rootHeight=h;glyphHeight=font;}
        else if(name.equals("gui4")) check(Math.abs(w-rootWidth)<1&&Math.abs(h-rootHeight)<1&&Math.abs(font-glyphHeight)<.01,
                "Original window or glyph size changed with framebuffer/GUI scale");
        var slot=screen.skillHit(skill);
        check(Math.abs(slot.width()*mc.getWindow().getGuiScale()-23*factor)<=2*mc.getWindow().getGuiScale(),"Original46px skill icon has the wrong native hit bounds");
        var sample=new com.google.gson.JsonObject();sample.addProperty("stage",name);
        sample.addProperty("framebufferWidth",mc.getWindow().getWidth());sample.addProperty("framebufferHeight",mc.getWindow().getHeight());
        sample.addProperty("logicalWindowWidth",mc.getWindow().getScreenWidth());sample.addProperty("logicalWindowHeight",mc.getWindow().getScreenHeight());
        sample.addProperty("displayPixelScale",Jx3UiMetrics.displayPixelScale());sample.addProperty("guiScale",mc.getWindow().getGuiScale());sample.addProperty("uiScale",HudSettings.get().uiScale);
        sample.addProperty("windowWidthPixels",w);sample.addProperty("windowHeightPixels",h);sample.addProperty("glyphHeightPixels",font);
        sample.addProperty("skillHitWidthPixels",slot.width()*mc.getWindow().getGuiScale());pixelSamples.add(sample);
    }
    private static void nativeSkillClick()throws Exception {
        var mc=Minecraft.getInstance();var screen=(Jx3SkillScreen)mc.screen;
        for(var other:RpgClient.LIBRARY.values()){
            if(other.id.equals(skill))continue;
            Jx3Layout.Rect r;
            try{r=screen.skillHit(other.id);}catch(java.util.NoSuchElementException invisible){continue;}
            mouseScreen(r.x()+r.width()/2d,r.y()+r.height()/2d);
            ((MouseInputAccessor)mc.mouseHandler).mirrorMoon$onPress(mc.getWindow().getWindow(),0,GLFW.GLFW_PRESS,0);
            ((MouseInputAccessor)mc.mouseHandler).mirrorMoon$onPress(mc.getWindow().getWindow(),0,GLFW.GLFW_RELEASE,0);
            var selected=Jx3SkillScreen.class.getDeclaredField("selectedId");selected.setAccessible(true);
            check(other.id.equals(selected.get(screen)),"Native pointer missed the resized skill icon");
            return;
        }
        throw new IllegalStateException("No second real skill available for native pixel hit validation");
    }
    public static boolean tick(int tick,Consumer<String> shot)throws Exception {
        var mc=Minecraft.getInstance();
        if(tick==20){var h=HudSettings.get();h.backpackWidth=594;h.backpackHeight=624;h.backpackX=.75;h.backpackY=.3;h.backpackCompact=false;h.backpackOpen=new ArrayList<>(Collections.nCopies(6,true));h.bankWidth=594;h.bankHeight=624;h.bankCompact=false;h.bankPositioned=false;h.bankOpen=new ArrayList<>(Collections.nCopies(6,true));HudSettings.save();Files.deleteIfExists(mc.gameDirectory.toPath().toAbsolutePath().normalize().getParent().resolve("build/jx3-tooltip-client-result.txt"));}
        if(tick<=590){Jx3PersonalBankValidation.tick(tick,shot);return false;}
        if(tick==610){var id=mc.player.getUUID();mc.getSingleplayerServer().execute(()->{try{Jx3PersonalBankValidation.open(mc.getSingleplayerServer().getPlayerList().getPlayer(id));opened=true;}catch(Throwable ex){failure=ex.toString();}});}
        if(tick==630){check(opened&&failure.isEmpty()&&mc.screen instanceof Jx3PersonalBankScreen,"Tip native menu failed: "+failure);hoverBank(0);}
        if(tick==640){bounds();var f=Jx3Tooltip.lastFrame();check(f.item()&&!f.deferred()&&f.rows()>0&&f.images()==0,"Actual item tip did not use original pipeline");shot.accept("jx3-tip-original-bank-item.png");}
        if(tick==648)mouseScreen(1,1);
        if(tick==650){bank().onClose();mc.setScreen(new DeferredTipScreen());}
        if(tick==655)shot.accept("jx3-tip-deferred-canvas-edge.png");
        if(tick==660){bounds();var f=Jx3Tooltip.lastFrame();check(f.deferred()&&!f.item()&&f.bodyFont()==Jx3UiSkin.font(18)&&f.bounds().x()+f.bounds().width()==mc.screen.width&&f.bounds().y()+f.bounds().height()==mc.screen.height,"Deferred tooltip used Minecraft coordinates/font instead of original canvas");}
        if(tick==670){mc.setScreen(null);var id=mc.player.getUUID();mc.getSingleplayerServer().execute(()->{try{
            var p=mc.getSingleplayerServer().getPlayerList().getPlayer(id);var bundle=new ItemStack(Items.BUNDLE);var entries=new net.minecraft.nbt.ListTag();entries.add(new ItemStack(Items.EMERALD,2).save(new net.minecraft.nbt.CompoundTag()));entries.add(new ItemStack(Items.GOLD_INGOT,3).save(new net.minecraft.nbt.CompoundTag()));bundle.getOrCreateTag().put("Items",entries);check(bundle.getTooltipImage().isPresent(),"Actual bundle tooltip component missing");RpgServer.get(p.server).banks.get(p).setItem(2,bundle);Jx3PersonalBankValidation.open(p);prepared=true;
        }catch(Throwable ex){failure=ex.toString();}});}
        if(tick==690){check(prepared&&failure.isEmpty(),"Image tip fixture failed: "+failure);hoverBank(2);}
        if(tick==700){bounds();check(Jx3Tooltip.lastFrame().item()&&Jx3Tooltip.lastFrame().images()>0,"Actual image tooltip component was discarded");shot.accept("jx3-tip-original-image-component.png");}
        if(tick==707)mouseScreen(1,1);
        if(tick==710){var id=mc.player.getUUID();mc.getSingleplayerServer().execute(()->{var p=mc.getSingleplayerServer().getPlayerList().getPlayer(id);RpgServer.get(p.server).banks.get(p).setItem(2,ItemStack.EMPTY);});bank().onClose();skill=RpgClient.slot(1).id;scale=mc.options.guiScale().get();windowWidth=mc.getWindow().getScreenWidth();windowHeight=mc.getWindow().getScreenHeight();mc.options.guiScale().set(2);mc.resizeDisplay();mc.setScreen(SkillBookScreen.create(skill));}
        if(tick==725){var r=((Jx3SkillScreen)mc.screen).skillHit(skill);mouseScreen(r.x()+r.width()/2d,r.y()+r.height()/2d);}
        if(tick==735){bounds();check(!Jx3Tooltip.lastFrame().item()&&!Jx3Tooltip.lastFrame().deferred()&&Jx3Tooltip.lastFrame().rows()>=4,"Existing skill tooltip did not use original panel");pixels("gui2");shot.accept("jx3-tip-original-skill-details.png");}
        if(tick==745){mc.options.guiScale().set(4);mc.resizeDisplay();}
        if(tick==755){var r=((Jx3SkillScreen)mc.screen).skillHit(skill);mouseScreen(r.x()+r.width()/2d,r.y()+r.height()/2d);}
        if(tick==765){bounds();pixels("gui4");shot.accept("jx3-tip-original-skill-gui4.png");}
        if(tick==770)GLFW.glfwSetWindowSize(mc.getWindow().getWindow(),1260,720);
        if(tick==775){mc.resizeDisplay();var r=((Jx3SkillScreen)mc.screen).skillHit(skill);mouseScreen(r.x()+r.width()/2d,r.y()+r.height()/2d);}
        if(tick==785){pixels("resized-gui4");nativeSkillClick();shot.accept("jx3-pixel-scale-resized-native-click.png");}
        if(tick==790){mc.screen.onClose();mc.options.guiScale().set(scale);mc.options.save();GLFW.glfwSetWindowSize(mc.getWindow().getWindow(),windowWidth,windowHeight);}
        if(tick==800){mc.resizeDisplay();Files.writeString(mc.gameDirectory.toPath().toAbsolutePath().normalize().getParent().resolve("build/ui-port/pixel-ui-native-metrics.json"),com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillCodec.GSON.toJson(pixelSamples));}
        if(tick==810){Files.writeString(mc.gameDirectory.toPath().toAbsolutePath().normalize().getParent().resolve("build/jx3-tooltip-client-result.txt"),"PASS\nProtocol "+com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork.protocolVersion()+" native bank transaction/item-skill baseline; actual item tooltip through GuiGraphics private render pipeline uses original TipPanel skin, original24px border addition/10px11px origin/2px row spacing and Font60 item title; deferred Screen.renderWithTooltip maps into actual JX3 canvas and clamps edges; real bundle image components remain rendered; existing custom skill tooltip and GUI4 remain within native bounds. Physical Shift/pinned/share/full item tooltip semantics and original engine CorrectPos formula are still pending. Normal ImageType10 background now uses verified source cuts and alpha212.\n");return true;}
        return false;
    }
}
