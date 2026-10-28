package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.ClientInit;
import net.minecraft.client.Minecraft;
import net.minecraftforge.client.settings.KeyConflictContext;
import org.lwjgl.glfw.GLFW;

/** Routes combat shortcuts before a floating container can interpret them as item swaps. */
public final class Jx3ScreenSkillInput {
    private Jx3ScreenSkillInput() {}

    public static boolean key(int key,int scan,int action,int modifiers) {
        var mc=Minecraft.getInstance();
        if(mc.screen==null||action==GLFW.GLFW_RELEASE||!Jx3ScreenMovement.allows(mc)
                ||Jx3ScreenMovement.typing(mc.screen)||!mc.player.containerMenu.getCarried().isEmpty())return false;
        var assistant=ClientInit.skillAssistant;
        if(assistant!=null&&!assistant.isUnbound()&&assistant.matches(key,scan)&&assistant.getKeyModifier().isActive(KeyConflictContext.GUI)){
            if(action==GLFW.GLFW_PRESS)Jx3SkillAssistant.toggle();return true;
        }
        var cancel=ClientInit.cancelCast;
        if(cancel!=null&&!cancel.isUnbound()&&cancel.matches(key,scan)&&cancel.getKeyModifier().isActive(KeyConflictContext.GUI)){
            if(action==GLFW.GLFW_PRESS){
                Jx3SkillAssistant.stop();RpgClient.aimingSlot=-1;
                com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork.CHANNEL.sendToServer(new com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork.CancelCast());
            }
            return true;
        }
        int slot=-1;
        if(HudSettings.get().numberKeys&&(modifiers&(GLFW.GLFW_MOD_SHIFT|GLFW.GLFW_MOD_CONTROL|GLFW.GLFW_MOD_ALT|GLFW.GLFW_MOD_SUPER))==0
                &&key>=GLFW.GLFW_KEY_1&&key<=GLFW.GLFW_KEY_8)slot=Jx3ActionBars.boundSlot(key-GLFW.GLFW_KEY_1);
        else for(int i=0;i<ClientInit.skills.length;i++) {
            var binding=ClientInit.skills[i];
            if(binding!=null&&!binding.isUnbound()&&binding.matches(key,scan)
                    &&binding.getKeyModifier().isActive(KeyConflictContext.GUI)) {
                slot=Jx3ActionBars.boundSlot(i);break;
            }
        }
        if(slot<0)return false;
        if(action==GLFW.GLFW_PRESS)RpgClient.castSlot(slot);
        return true;
    }
}
