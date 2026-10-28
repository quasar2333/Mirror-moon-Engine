package com.ultimate_kevin.mirror_moon_engine.mixin;

import com.ultimate_kevin.mirror_moon_engine.rpg.client.Jx3BackpackScreen;
import com.ultimate_kevin.mirror_moon_engine.rpg.client.Jx3CharacterScreen;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Original box states belong after the item and before its quantity, including empty cells. */
@Mixin(AbstractContainerScreen.class)
public abstract class OriginalContainerBoxMixin {
    @Inject(method="removed",at=@At("HEAD"),cancellable=true)
    private void mirrorMoon$retainDesktopCursor(CallbackInfo ci){
        if(com.ultimate_kevin.mirror_moon_engine.rpg.client.Jx3DesktopScreen.owns((net.minecraft.client.gui.screens.Screen)(Object)this))ci.cancel();
    }
    @Inject(method="renderFloatingItem",at=@At("HEAD"),cancellable=true)
    private void mirrorMoon$oneDesktopCursor(CallbackInfo ci){
        if(com.ultimate_kevin.mirror_moon_engine.rpg.client.Jx3DesktopScreen.owns((net.minecraft.client.gui.screens.Screen)(Object)this))ci.cancel();
    }
    @Unique private boolean mirrorMoon$sourceCellPose;
    @Unique private boolean mirrorMoon$sourceCellClip;

    @Inject(method="renderSlot",at=@At("HEAD"))
    private void mirrorMoon$sourceCellOrigin(GuiGraphics graphics,Slot slot,CallbackInfo ci) {
        mirrorMoon$sourceCellPose=false;
        mirrorMoon$sourceCellClip=false;
        if((Object)this instanceof Jx3BackpackScreen<?> screen) {
            mirrorMoon$sourceCellClip=screen.originalSlotClip(graphics,slot);
            float dx=screen.originalSlotShiftX(slot),dy=screen.originalSlotShiftY(slot);
            if(dx!=0||dy!=0){graphics.flush();graphics.pose().pushPose();graphics.pose().translate(dx,dy,0);mirrorMoon$sourceCellPose=true;}
        }else if((Object)this instanceof Jx3CharacterScreen<?> screen){
            screen.beginOriginalSlot(slot);
            float dx=screen.originalSlotShiftX(slot),dy=screen.originalSlotShiftY(slot);
            if(dx!=0||dy!=0){graphics.flush();graphics.pose().pushPose();graphics.pose().translate(dx,dy,0);mirrorMoon$sourceCellPose=true;}
        }
    }

    @Inject(method="renderSlot",at=@At("RETURN"))
    private void mirrorMoon$restoreCellOrigin(GuiGraphics graphics,Slot slot,CallbackInfo ci) {
        if(mirrorMoon$sourceCellPose){graphics.flush();graphics.pose().popPose();mirrorMoon$sourceCellPose=false;}
        if(mirrorMoon$sourceCellClip){graphics.flush();graphics.disableScissor();mirrorMoon$sourceCellClip=false;}
        if((Object)this instanceof Jx3CharacterScreen<?> screen)screen.endOriginalSlot();
    }

    @Redirect(method="renderSlot",at=@At(value="INVOKE",target="Lnet/minecraft/client/gui/GuiGraphics;renderItemDecorations(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;IILjava/lang/String;)V"))
    private void mirrorMoon$boxBeforeQuantity(GuiGraphics graphics,Font font,ItemStack item,int x,int y,String text,GuiGraphics output,Slot slot) {
        if((Object)this instanceof Jx3BackpackScreen<?> screen){screen.recordOriginalSlotPose(graphics,slot);screen.renderOriginalSlotStates(graphics,slot);}
        else if((Object)this instanceof Jx3CharacterScreen<?> screen)screen.renderOriginalSlotStates(graphics,slot);
        graphics.renderItemDecorations(font,item,x,y,text);
        if((Object)this instanceof Jx3BackpackScreen<?> screen)screen.renderOriginalSlotOverText(graphics,slot);
    }

    @Redirect(method="renderSlot",at=@At(value="INVOKE",target="Lnet/minecraft/client/gui/GuiGraphics;fill(IIIII)V"))
    private void mirrorMoon$originalDistributionState(GuiGraphics graphics,int left,int top,int right,int bottom,int color) {
        if((Object)this instanceof Jx3BackpackScreen<?> screen)screen.suppressNativeDistributionFill();
        else if((Object)this instanceof Jx3CharacterScreen<?> screen)screen.suppressNativeDistributionFill();
        else graphics.fill(left,top,right,bottom,color);
    }
}
