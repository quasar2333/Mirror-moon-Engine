package com.ultimate_kevin.mirror_moon_engine;

import com.mojang.blaze3d.platform.InputConstants;
import com.ultimate_kevin.mirror_moon_engine.config.Config;
import com.ultimate_kevin.mirror_moon_engine.config.Gui;
import com.ultimate_kevin.mirror_moon_engine.mod.Mod;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import org.lwjgl.glfw.GLFW;

@net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid=MirrorMoonEngine.MOD_ID,bus=net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
public final class ClientInit {
    private static final String KEY_CATEGORY = "mirror_moon_engine.binds.category";
    public static KeyMapping toggleBinding, controlModeBinding, moveCameraBinding;
    public static KeyMapping primaryActionBinding, useActionBinding, lockOn, cancelLock;
    public static KeyMapping workshop, cancelCast, cycleTarget, skillBook, hudLayout, focusTarget, character;
    public static final KeyMapping[] skills=new KeyMapping[16];
    @SubscribeEvent public static void keys(RegisterKeyMappingsEvent event) {
        toggleBinding=register(event,"toggle",InputConstants.Type.KEYSYM,GLFW.GLFW_KEY_F4);
        controlModeBinding=register(event,"controlMode",InputConstants.Type.KEYSYM,GLFW.GLFW_KEY_F6);
        moveCameraBinding=register(event,"moveCamera",InputConstants.Type.MOUSE,GLFW.GLFW_MOUSE_BUTTON_MIDDLE);
        primaryActionBinding=register(event,"primaryAction",InputConstants.Type.KEYSYM,GLFW.GLFW_KEY_R);
        useActionBinding=register(event,"useAction",InputConstants.Type.KEYSYM,GLFW.GLFW_KEY_G);
        lockOn=register(event,"lockOn",InputConstants.Type.KEYSYM,GLFW.GLFW_KEY_V);
        cancelLock=register(event,"cancelLock",InputConstants.Type.KEYSYM,GLFW.GLFW_KEY_Z);
        workshop=register(event,"workshop",InputConstants.Type.KEYSYM,GLFW.GLFW_KEY_F7);
        cancelCast=register(event,"cancelCast",InputConstants.Type.KEYSYM,GLFW.GLFW_KEY_X);
        cycleTarget=register(event,"cycleTarget",InputConstants.Type.KEYSYM,GLFW.GLFW_KEY_GRAVE_ACCENT);
        skillBook=register(event,"skillBook",InputConstants.Type.KEYSYM,GLFW.GLFW_KEY_P);
        character=register(event,"character",InputConstants.Type.KEYSYM,GLFW.GLFW_KEY_C);
        focusTarget=register(event,"focusTarget",InputConstants.Type.KEYSYM,GLFW.GLFW_KEY_H);
        hudLayout=new KeyMapping("mirror_moon_engine.binds.hudLayout",net.minecraftforge.client.settings.KeyConflictContext.IN_GAME,net.minecraftforge.client.settings.KeyModifier.SHIFT,InputConstants.Type.KEYSYM,GLFW.GLFW_KEY_U,KEY_CATEGORY);event.register(hudLayout);
        for(int i=0;i<skills.length;i++) {
            skills[i]=new KeyMapping("mirror_moon_engine.binds.skill"+(i+1),net.minecraftforge.client.settings.KeyConflictContext.IN_GAME,
                    i<8?net.minecraftforge.client.settings.KeyModifier.ALT:net.minecraftforge.client.settings.KeyModifier.SHIFT,InputConstants.Type.KEYSYM,GLFW.GLFW_KEY_1+i%8,KEY_CATEGORY);
            event.register(skills[i]);
        }
    }
    @SubscribeEvent public static void setup(FMLClientSetupEvent event) {
        Config.GSON.load();
        ModLoadingContext.get().registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class,
                ()->new ConfigScreenHandler.ConfigScreenFactory((mc,parent)->new Gui(parent)));
    }
    private static KeyMapping register(RegisterKeyMappingsEvent event,String name,InputConstants.Type type,int key) {
        var binding=new KeyMapping("mirror_moon_engine.binds."+name,type,key,KEY_CATEGORY);
        event.register(binding); return binding;
    }
    @net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid=MirrorMoonEngine.MOD_ID,value=Dist.CLIENT)
    public static final class Events {
        @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut event) { Mod.reset(Minecraft.getInstance());com.ultimate_kevin.mirror_moon_engine.rpg.client.RpgClient.clear(); }
    }
}
