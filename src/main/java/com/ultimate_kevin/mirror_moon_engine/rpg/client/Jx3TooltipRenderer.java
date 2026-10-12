package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.MirrorMoonEngine;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** Keeps native item text, attributes, NBT and image components over the original tooltip artwork. */
@net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid=MirrorMoonEngine.MOD_ID, value=Dist.CLIENT)
public final class Jx3TooltipRenderer {
    private static boolean enabled() {
        var screen=Minecraft.getInstance().screen;
        return (screen instanceof Jx3BackpackScreen || screen instanceof Jx3CharacterScreen || screen instanceof Jx3SkillScreen
                ||screen==null&&RpgClient.ready&&RpgClient.connected()&&Jx3UiSkin.hudReady()) && Jx3UiSkin.has("tooltip/image_bg");
    }

    @SubscribeEvent public static void background(RenderTooltipEvent.Pre event) {
        if (!enabled() || event.getComponents().isEmpty() || event.isCanceled()) return;
        event.setFont(Jx3UiSkin.backpackFont(Minecraft.getInstance().font));
        int width=0, height=event.getComponents().size()==1 ? -2 : 0;
        for (var component:event.getComponents()) {
            width=Math.max(width, component.getWidth(event.getFont()));
            height+=component.getHeight();
        }
        var position=event.getTooltipPositioner().positionTooltip(event.getScreenWidth(),event.getScreenHeight(),
                event.getX(),event.getY(),width,height);
        var graphics=event.getGraphics();
        graphics.pose().pushPose();
        graphics.pose().translate(0,0,400);
        Jx3UiSkin.draw(graphics,"tooltip/image_bg",position.x()-5,position.y()-5,width+10,height+10);
        graphics.pose().popPose();
    }

    @SubscribeEvent public static void colors(RenderTooltipEvent.Color event) {
        if (!enabled()) return;
        event.setBackground(0);
        event.setBorderStart(0);
        event.setBorderEnd(0);
    }
}
