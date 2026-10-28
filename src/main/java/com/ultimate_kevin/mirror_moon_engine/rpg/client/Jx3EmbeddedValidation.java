package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import java.nio.file.Files;
import java.util.function.Consumer;

/** Native installed/development verification with no selected external UI pack. Excluded from releases. */
public final class Jx3EmbeddedValidation {
    private static String sourcePack;
    private static int feedbackStart=-1;
    private static int windowFeedbackStart=-1;
    private static int qixueStart=-1;
    private static int shopStart=-1;
    private static int merchantStart=-1;
    private static int itemStart=-1;
    private static int kungfuStart=-1;
    private static int mainbarStart=-1;
    private static int presetsStart=-1;
    private static int equipmentStart=-1;
    private static int containerStart=-1;
    private static int personalBankStart=-1;
    private static int responseDelay;
    private static long bagClosedAt;
    private static void check(boolean value,String message){if(!value)throw new IllegalStateException(message);}
    /** Native callbacks, with a controlled active window; this does not claim physical input/IME coverage. */
    static void originalSearch(net.minecraft.client.gui.components.EditBox edit,int maximum,String query,java.util.function.DoubleUnaryOperator coordinate){
        originalSearch(edit,maximum,query,coordinate,coordinate);
    }
    static void originalSearch(net.minecraft.client.gui.components.EditBox edit,int maximum,String query,java.util.function.DoubleUnaryOperator horizontal,java.util.function.DoubleUnaryOperator vertical){
        var mc=Minecraft.getInstance();var window=mc.getWindow();
        check(edit instanceof Jx3OriginalEditBox,"Search still uses vanilla edit rendering");
        edit.setValue("");
        double x=horizontal.applyAsDouble(edit.getX()+edit.getWidth()/2d)*window.getScreenWidth()/window.getGuiScaledWidth();
        double y=vertical.applyAsDouble(edit.getY()+edit.getHeight()/2d)*window.getScreenHeight()/window.getGuiScaledHeight();
        var mouse=(com.ultimate_kevin.mirror_moon_engine.mixin.MouseInputAccessor)mc.mouseHandler;
        mouse.mirrorMoon$onMove(window.getWindow(),x,y);
        mouse.mirrorMoon$onPress(window.getWindow(),0,org.lwjgl.glfw.GLFW.GLFW_PRESS,0);
        mouse.mirrorMoon$onPress(window.getWindow(),0,org.lwjgl.glfw.GLFW.GLFW_RELEASE,0);
        check(edit.isFocused(),"Original search geometry did not receive native focus");
        var keyboard=(com.ultimate_kevin.mirror_moon_engine.mixin.KeyboardInputAccessor)mc.keyboardHandler;
        String typed="甲乙丙丁戊己庚辛壬癸子丑寅卯辰巳午未申酉".repeat(maximum<0?10:1);
        typed.codePoints().forEach(c->keyboard.mirrorMoon$charTyped(window.getWindow(),c,0));
        String expected=maximum<0?typed:typed.substring(0,maximum);
        check(edit.getValue().equals(expected),"Original source search length/Unicode entry differs");
        check(((com.ultimate_kevin.mirror_moon_engine.mixin.EditBoxSelectionAccessor)(Object)edit).mirrorMoon$displayPos()>0,"Long Chinese search did not scroll inside its original rectangle");
        edit.setCursorPosition(0);edit.setHighlightPos(2);
        keyboard.mirrorMoon$charTyped(window.getWindow(),'词',0);
        check(edit.getValue().equals("词"+expected.substring(2)),"Native selection replacement duplicated/lost text");
        if(maximum!=10)check(((Jx3OriginalEditBox)edit).backgroundColor("SelectBgColor")==0xFF000000,"Omitted original selection name inherited the text color");
        edit.setValue(query);
        check(((com.ultimate_kevin.mirror_moon_engine.mixin.EditBoxSelectionAccessor)(Object)edit).mirrorMoon$displayPos()==0,"Short search retained its old scroll offset and clipped the leading glyph");
        edit.setCursorPosition(0);edit.setHighlightPos(query.length());
    }
    public static boolean tick(int realTick,Consumer<String> shot)throws Exception {
        var mc=Minecraft.getInstance();
        // Synthetic callbacks use a controlled active-window state; the window driver also tests explicit focus loss.
        mc.setWindowActive(true);
        if(Boolean.getBoolean("mirrorMoon.jx3InventoryBoxesOnly"))return Jx3FeedbackValidation.inventoryBoxesTick(realTick,shot);
        if(Boolean.getBoolean("mirrorMoon.jx3CharacterBoxesOnly"))return Jx3CharacterBoxValidation.tick(realTick,shot);
        if(Boolean.getBoolean("mirrorMoon.jx3CompactPartyOnly"))return Jx3CompactPartyValidation.tick(realTick,shot);
        if(Boolean.getBoolean("mirrorMoon.jx3Oct18Only"))return Jx3Oct18FeedbackValidation.tick(realTick,shot);
        if(Boolean.getBoolean("mirrorMoon.jx3ActionBoxesOnly"))return Jx3ActionBoxValidation.tick(realTick,shot);
        if(Boolean.getBoolean("mirrorMoon.jx3UnitHudOnly"))return Jx3UnitHudValidation.tick(realTick,shot);
        if(Boolean.getBoolean("mirrorMoon.jx3DamageShieldOnly"))return Jx3DamageShieldValidation.tick(realTick,shot);
        if(Boolean.getBoolean("mirrorMoon.jx3MapMarkerOnly"))return Jx3MapMarkerValidation.tick(realTick,shot);
        if(Boolean.getBoolean("mirrorMoon.jx3DesktopRefiningOnly"))return Jx3DesktopRefiningValidation.tick(realTick,shot);
        if(Boolean.getBoolean("mirrorMoon.jx3DesktopShopOnly"))return Jx3DesktopShopValidation.tick(realTick,shot);
        if(Boolean.getBoolean("mirrorMoon.jx3DesktopBankOnly"))return Jx3DesktopBankValidation.tick(realTick,shot);
        if(Boolean.getBoolean("mirrorMoon.jx3DesktopSkillDragOnly"))return Jx3DesktopSkillDragValidation.tick(realTick,shot);
        if(Boolean.getBoolean("mirrorMoon.jx3DesktopMapOnly"))return Jx3DesktopMapValidation.tick(realTick,shot);
        if(Boolean.getBoolean("mirrorMoon.jx3DesktopOnly"))return Jx3DesktopValidation.tick(realTick,shot);
        if(Boolean.getBoolean("mirrorMoon.jx3ScreenLayersOnly"))return Jx3ScreenLayerValidation.tick(realTick,shot);
        if(Boolean.getBoolean("mirrorMoon.jx3RecipeBooksOnly"))return Jx3RecipeBookValidation.tick(realTick,shot);
        if(Boolean.getBoolean("mirrorMoon.jx3RecipesOnly"))return Jx3RecipeValidation.tick(realTick,shot);
        if(Boolean.getBoolean("mirrorMoon.jx3BuffSettingsOnly"))return Jx3BuffSettingsValidation.tick(realTick,shot);
        if(Boolean.getBoolean("mirrorMoon.jx3BuffsOnly"))return Jx3BuffValidation.tick(realTick,shot);
        if(Boolean.getBoolean("mirrorMoon.jx3TargetPortraitOnly"))return Jx3TargetPortraitValidation.tick(realTick,shot);
        if(Boolean.getBoolean("mirrorMoon.jx3FontDensityOnly"))return Jx3FontDensityValidation.tick(realTick,shot);
        if(Boolean.getBoolean("mirrorMoon.jx3BackpackMaxOnly"))return Jx3BackpackMaxValidation.tick(realTick,shot);
        if(Boolean.getBoolean("mirrorMoon.jx3BackpackGroupsOnly"))return Jx3BackpackGroupValidation.tick(realTick,shot);
        if(Boolean.getBoolean("mirrorMoon.jx3BankGroupsOnly"))return Jx3BankGroupValidation.tick(realTick,shot);
        if(Boolean.getBoolean("mirrorMoon.jx3TalentApplyOnly"))return Jx3TalentApplyValidation.tick(realTick-10,shot);
        if(Boolean.getBoolean("mirrorMoon.jx3TalentPlanOnly"))return Jx3TalentPlanValidation.tick(realTick-10,shot);
        if(Boolean.getBoolean("mirrorMoon.jx3SkillGuideOnly"))return Jx3SkillGuideValidation.tick(realTick-10,shot);
        if(Boolean.getBoolean("mirrorMoon.jx3CastbarOnly"))return Jx3CastBarValidation.tick(realTick-10,shot);
        if(Boolean.getBoolean("mirrorMoon.jx3AssistantPlaybackOnly"))return Jx3MartialValidation.tick(realTick,shot);
        if(Boolean.getBoolean("mirrorMoon.jx3AssistantOnly"))return Jx3MartialValidation.tick(realTick,shot);
        if(Boolean.getBoolean("mirrorMoon.jx3CultivationOnly"))return Jx3MartialValidation.tick(realTick,shot);
        if(Boolean.getBoolean("mirrorMoon.jx3TextOnly"))return Jx3PixelUiValidation.textTick(realTick,shot);
        if(Boolean.getBoolean("mirrorMoon.jx3TooltipStayOnly"))return Jx3TooltipStayValidation.tick(realTick,shot);
        if(Boolean.getBoolean("mirrorMoon.jx3TooltipOnly"))return Jx3TooltipValidation.tick(realTick,shot);
        if(Boolean.getBoolean("mirrorMoon.jx3BookOnly"))return Jx3BookValidation.tick(realTick,shot);
        if(Boolean.getBoolean("mirrorMoon.jx3ChatOnly"))return Jx3ChatValidation.tick(realTick,shot);
        if(Boolean.getBoolean("mirrorMoon.jx3RefiningActionsOnly"))return Jx3RefiningActionValidation.tick(realTick,shot);
        if(Boolean.getBoolean("mirrorMoon.jx3RefiningOnly"))return Jx3RefiningValidation.tick(realTick,shot);
        if(Boolean.getBoolean("mirrorMoon.jx3StoneOnly"))return Jx3StoneValidation.tick(realTick,shot);
        if(Boolean.getBoolean("mirrorMoon.jx3ShopOnly"))return Jx3ShopValidation.tick(realTick,shot);
        if(Boolean.getBoolean("mirrorMoon.jx3MerchantOnly"))return Jx3MerchantValidation.tick(realTick,shot);
        if(Boolean.getBoolean("mirrorMoon.jx3ItemIconsOnly"))return Jx3ItemIconValidation.tick(realTick,shot);
        if(Boolean.getBoolean("mirrorMoon.jx3KungfuOnly"))return Jx3KungfuValidation.tick(realTick,shot);
        if(Boolean.getBoolean("mirrorMoon.jx3MainbarOnly"))return Jx3MainbarValidation.tick(realTick,shot);
        if(Boolean.getBoolean("mirrorMoon.jx3PresetsOnly"))return Jx3PresetValidation.tick(realTick,shot);
        if(Boolean.getBoolean("mirrorMoon.jx3NativeEquipmentOnly"))return Jx3NativeEquipmentValidation.tick(realTick,shot);
        if(Boolean.getBoolean("mirrorMoon.jx3ActionLayoutOnly"))return Jx3ActionLayoutValidation.tick(realTick,shot);
        if(Boolean.getBoolean("mirrorMoon.jx3ActionGridOnly"))return Jx3ActionGridValidation.tick(realTick,shot);
        if(Boolean.getBoolean("mirrorMoon.jx3ActionDockOnly"))return Jx3ActionDockValidation.tick(realTick,shot);
        if(Boolean.getBoolean("mirrorMoon.jx3CraftIntroOnly"))return Jx3CraftIntroValidation.tick(realTick,shot);
        if(Boolean.getBoolean("mirrorMoon.jx3FacingVariantsOnly"))return Jx3FacingVariantsValidation.tick(realTick,shot);
        if(Boolean.getBoolean("mirrorMoon.jx3LifeShortcutsOnly"))return Jx3LifeShortcutValidation.tick(realTick,shot);
        if(Boolean.getBoolean("mirrorMoon.jx3CraftingOnly"))return Jx3CraftingValidation.tick(realTick,shot);
        if(Boolean.getBoolean("mirrorMoon.jx3MapGuideOnly"))return Jx3MapGuideValidation.tick(realTick,shot);
        if(Boolean.getBoolean("mirrorMoon.jx3MapFlagsOnly"))return Jx3MapFlagValidation.tick(realTick,shot);
        if(Boolean.getBoolean("mirrorMoon.jx3WorldMarkOnly"))return Jx3WorldMarkValidation.tick(realTick,shot);
        if(Boolean.getBoolean("mirrorMoon.jx3TeamMarkOnly"))return Jx3TeamMarkValidation.tick(realTick,shot);
        if(Boolean.getBoolean("mirrorMoon.jx3PartyAuthorityOnly"))return Jx3PartyAuthorityValidation.tick(realTick,shot);
        if(Boolean.getBoolean("mirrorMoon.jx3PartyReadyOnly"))return Jx3PartyReadyValidation.tick(realTick,shot);
        if(Boolean.getBoolean("mirrorMoon.jx3ContainerOnly"))return Jx3ContainerValidation.tick(realTick,shot);
        if(Boolean.getBoolean("mirrorMoon.jx3PersonalBankOnly"))return Jx3PersonalBankValidation.tick(realTick,shot);
        if(Boolean.getBoolean("mirrorMoon.jx3QixueOnly"))return Jx3QixueValidation.tick(realTick,shot);
        int tick=realTick-responseDelay;
        // Rendering/font work can delay the integrated server; wait for real menu/clock acknowledgement.
        boolean waitForReply=(tick==765||tick==800)&&!(mc.screen instanceof Jx3BackpackScreen<?> &&mc.player.containerMenu instanceof com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgBagMenu);
        if(tick==790){var server=mc.getSingleplayerServer();var id=mc.player.getUUID();waitForReply=!server.submit(()->{var p=server.getPlayerList().getPlayer(id);return p!=null&&p.containerMenu==p.inventoryMenu&&server.overworld().getGameTime()>=bagClosedAt+5;}).get();}
        if(waitForReply){check(++responseDelay<=200,"Timed out waiting for actual backpack close/open acknowledgement");return false;}
        if(tick==10){
            Files.deleteIfExists(mc.gameDirectory.toPath().toAbsolutePath().normalize().getParent().resolve("build/jx3-embedded-client-result.txt"));
            check(mc.getResourcePackRepository().getSelectedIds().stream().noneMatch(id->id.startsWith("file/")),"An external pack is selected in the embedded-resource verification");
            var resource=mc.getResourceManager().getResource(new ResourceLocation("mirror_moon_engine","ui/jx3_skin.json")).orElseThrow();
            sourcePack=resource.sourcePackId();
            check(!sourcePack.startsWith("file/")&&Jx3UiSkin.hudReady(),"Original UI did not load from built-in mod resources: "+sourcePack);
        }
        if(tick<=815){Jx3PixelUiValidation.tick(tick,shot);if(tick==785)bagClosedAt=mc.getSingleplayerServer().overworld().getGameTime();return false;}
        if(tick==820){check(mc.screen instanceof Jx3BackpackScreen,"Embedded backpack screen missing");mc.screen.onClose();}
        if(tick>=825&&tick<=1325){Jx3MartialValidation.tick(tick-825,shot);return false;}
        if(tick==1330){mc.setScreen(new Jx3CharacterScreen(mc.player));}
        if(tick==1340){check(mc.screen instanceof Jx3CharacterScreen,"Embedded character screen missing");shot.accept("jx3-embedded-character.png");}
        if(tick==1350){mc.setScreen(new Jx3ChatScreen("模组内置资源验证"));}
        if(tick==1360){check(mc.screen instanceof Jx3ChatScreen,"Embedded original chat screen missing");shot.accept("jx3-embedded-chat.png");}
        if(tick==1370){mc.screen.onClose();}
        if(feedbackStart<0&&tick>=1380&&Jx3TargetValidation.tick(tick-1380,shot))feedbackStart=tick+1;
        if(windowFeedbackStart<0&&feedbackStart>=0&&Jx3FeedbackValidation.tick(tick-feedbackStart,shot))windowFeedbackStart=tick+1;
        if(qixueStart<0&&windowFeedbackStart>=0&&Jx3WindowFeedbackValidation.tick(tick-windowFeedbackStart,shot))qixueStart=tick+1;
        if(qixueStart>=0&&Boolean.getBoolean("mirrorMoon.jx3FeedbackOnly")){
            Files.writeString(mc.gameDirectory.toPath().toAbsolutePath().normalize().getParent().resolve("build/jx3-feedback-focus-client-result.txt"),
                    "PASS\nBuilt-in resources; original font glyph bounds/oversample, full actual backpack storage/scale/save, martial/target setup and custom skill actions, October14 movement/search/drag/map-opacity/180-degree feedback, window camera/capture/focus loss, and layout single-render/draft/save/cancel passed. This focused run does not prove full UI, physical keyboard/mouse/IME or external TCP acceptance.\n");
            return true;
        }
        if(shopStart<0&&qixueStart>=0&&Jx3QixueValidation.tick(tick-qixueStart,shot))shopStart=tick+1;
        if(merchantStart<0&&shopStart>=0&&Jx3ShopValidation.tick(tick-shopStart,shot))merchantStart=tick+1;
        if(itemStart<0&&merchantStart>=0&&Jx3MerchantValidation.tick(tick-merchantStart,shot))itemStart=tick+1;
        if(kungfuStart<0&&itemStart>=0&&Jx3ItemIconValidation.tick(tick-itemStart,shot))kungfuStart=tick+1;
        if(mainbarStart<0&&kungfuStart>=0&&Jx3KungfuValidation.tick(tick-kungfuStart,shot))mainbarStart=tick+1;
        if(presetsStart<0&&mainbarStart>=0&&Jx3MainbarValidation.tick(tick-mainbarStart,shot))presetsStart=tick+1;
        if(equipmentStart<0&&presetsStart>=0&&Jx3PresetValidation.tick(tick-presetsStart,shot))equipmentStart=tick+1;
        if(containerStart<0&&equipmentStart>=0&&Jx3NativeEquipmentValidation.tick(tick-equipmentStart,shot))containerStart=tick+1;
        if(personalBankStart<0&&containerStart>=0&&Jx3ContainerValidation.tick(tick-containerStart,shot))personalBankStart=tick+1;
        if(personalBankStart>=0&&Jx3PersonalBankValidation.tick(tick-personalBankStart,shot)){
            check(mc.getResourcePackRepository().getSelectedIds().stream().noneMatch(id->id.startsWith("file/")),"An external resource pack was added during verification");
            Files.writeString(mc.gameDirectory.toPath().toAbsolutePath().normalize().getParent().resolve("build/jx3-embedded-client-result.txt"),
                    "PASS\nOriginal UI manifest loaded from "+sourcePack+"; no external file pack selected. Protocol "+com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork.protocolVersion()+". DPI-aware default1.0 scale, slider draft/apply/cancel/default and saved layout; full real60+five-bag storage regression, school/heart/learning/talent/loadout regression, character/chat renders, selected target/facing/optional line/real custom skill regression, October14 movement/search/drag/map-opacity/180-degree feedback, window camera/layout-editor single-render/save/cancel, original HX/CG/MIX mixed-pool/plan/persistence, original NPC shop/purchase/buyback/repair, and actual character menu29/native14slot original gear/art/models/persistence/custom keyboard cast regression passed using built-in mod resources; actual chest and full personal-bank opening/transactions, native Shift split dispatch with source-checked packet21 and preserved worn hand also passed.\n");
            return true;
        }
        return false;
    }
}
