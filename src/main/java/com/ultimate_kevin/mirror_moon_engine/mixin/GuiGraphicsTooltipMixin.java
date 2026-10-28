package com.ultimate_kevin.mirror_moon_engine.mixin;

import com.ultimate_kevin.mirror_moon_engine.rpg.client.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import java.util.List;

@Mixin(GuiGraphics.class)
public abstract class GuiGraphicsTooltipMixin {
    @Shadow(remap = false) private ItemStack tooltipStack;
    @Inject(method="renderTooltipInternal",at=@At("HEAD"),cancellable=true)
    private void mirrorMoon$originalTip(Font font,List<ClientTooltipComponent> components,int x,int y,ClientTooltipPositioner positioner,CallbackInfo ci){
        if(Jx3PartyUi.active()){ci.cancel();return;}
        if(!Jx3UiSkin.has("tip/image_bg"))return;
        var output=(GuiGraphics)(Object)this;
        if(output instanceof Jx3GuiGraphics){Jx3Tooltip.render(output,font,tooltipStack,components,x,y,positioner,false);ci.cancel();return;}
        var screen=Jx3DesktopScreen.current();
        var viewport=screen instanceof Jx3ScaledScreen s?s.uiViewport():screen instanceof Jx3ScaledContainerScreen<?> s?s.uiViewport():null;
        if(viewport!=null){
            var canvas=Jx3GuiGraphics.canvas(output,viewport);
            try{Jx3Tooltip.render(canvas,font,tooltipStack,components,(int)viewport.local(x),(int)viewport.local(y),positioner,true);}
            finally{canvas.flush();}
            ci.cancel();
        }
    }
}
