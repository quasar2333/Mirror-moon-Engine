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
    public static KeyMapping workshop, cancelCast, cycleTarget, skillBook, hudLayout, focusTarget, character, map, backpack, skillAssistant, lifeCraft;
    public static final KeyMapping[] skills=new KeyMapping[64];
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
        skillAssistant=register(event,"skillAssistant",InputConstants.Type.KEYSYM,GLFW.GLFW_KEY_UNKNOWN);
        lifeCraft=register(event,"lifeCraft",InputConstants.Type.KEYSYM,GLFW.GLFW_KEY_I);
        skillBook=register(event,"skillBook",InputConstants.Type.KEYSYM,GLFW.GLFW_KEY_P);
        character=register(event,"character",InputConstants.Type.KEYSYM,GLFW.GLFW_KEY_C);
        map=register(event,"map",InputConstants.Type.KEYSYM,GLFW.GLFW_KEY_M);
        backpack=register(event,"backpack",InputConstants.Type.KEYSYM,GLFW.GLFW_KEY_B);
        focusTarget=register(event,"focusTarget",InputConstants.Type.KEYSYM,GLFW.GLFW_KEY_H);
        hudLayout=new KeyMapping("mirror_moon_engine.binds.hudLayout",net.minecraftforge.client.settings.KeyConflictContext.IN_GAME,net.minecraftforge.client.settings.KeyModifier.SHIFT,InputConstants.Type.KEYSYM,GLFW.GLFW_KEY_U,KEY_CATEGORY);event.register(hudLayout);
        for(int i=0;i<skills.length;i++) {
            skills[i]=new KeyMapping("mirror_moon_engine.binds.skill"+(i+1),net.minecraftforge.client.settings.KeyConflictContext.IN_GAME,
                    i<8?net.minecraftforge.client.settings.KeyModifier.ALT:i<16?net.minecraftforge.client.settings.KeyModifier.SHIFT:net.minecraftforge.client.settings.KeyModifier.NONE,
                    InputConstants.Type.KEYSYM,i<16?GLFW.GLFW_KEY_1+i%8:GLFW.GLFW_KEY_UNKNOWN,KEY_CATEGORY);
            event.register(skills[i]);
        }
    }
    @SubscribeEvent public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> net.minecraft.client.gui.screens.MenuScreens.register(
                com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgBagRegistry.CRAFTING.get(),
                com.ultimate_kevin.mirror_moon_engine.rpg.client.Jx3DesktopScreen<com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgCraftingMenu>::new));
        event.enqueueWork(()->net.minecraft.client.gui.screens.MenuScreens.register(com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgBagRegistry.DESKTOP.get(),com.ultimate_kevin.mirror_moon_engine.rpg.client.Jx3DesktopScreen<com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgDesktopMenu>::new));
        event.enqueueWork(()->net.minecraft.client.gui.screens.MenuScreens.register(com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgBagRegistry.REFINING.get(),com.ultimate_kevin.mirror_moon_engine.rpg.client.Jx3DesktopScreen<com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgRefiningMenu>::new));
        event.enqueueWork(()->{
            net.minecraft.client.gui.screens.MenuScreens.<com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgCharacterMenu,
                    com.ultimate_kevin.mirror_moon_engine.rpg.client.Jx3CharacterScreen<com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgCharacterMenu>>register(com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgBagRegistry.CHARACTER.get(),
                    com.ultimate_kevin.mirror_moon_engine.rpg.client.Jx3CharacterScreen::new);
            net.minecraft.client.renderer.item.ItemProperties.register(com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgBagRegistry.NATIVE_EQUIPMENT.get(),
                    new net.minecraft.resources.ResourceLocation("mirror_moon_engine","original_equipment_icon"),
                    (stack,level,entity,seed)->com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgNativeEquipment.icon(stack));
            net.minecraft.client.renderer.item.ItemProperties.register(com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgBagRegistry.NATIVE_STONE.get(),
                    new net.minecraft.resources.ResourceLocation("mirror_moon_engine","original_stone_icon"),
                    (stack,level,entity,seed)->com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgNativeStone.icon(stack));
        });
        event.enqueueWork(()->net.minecraft.client.gui.screens.MenuScreens.register(
                com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgBagRegistry.SHOP.get(),
                com.ultimate_kevin.mirror_moon_engine.rpg.client.Jx3DesktopScreen<com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgShopMenu>::new));
        event.enqueueWork(() -> net.minecraft.client.gui.screens.MenuScreens.register(
                com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgBagRegistry.BANK.get(),
                com.ultimate_kevin.mirror_moon_engine.rpg.client.Jx3DesktopScreen<com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgBankMenu>::new));
        event.enqueueWork(() -> net.minecraft.client.gui.screens.MenuScreens.<com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgBagMenu,
                com.ultimate_kevin.mirror_moon_engine.rpg.client.Jx3BackpackScreen<com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgBagMenu>>register(
                com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgBagRegistry.BACKPACK.get(),
                (menu, inventory, title) -> new com.ultimate_kevin.mirror_moon_engine.rpg.client.Jx3BackpackScreen<>(menu, inventory, title)));
        event.enqueueWork(() -> net.minecraft.client.gui.screens.MenuScreens.<com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgContainerMenu,
                com.ultimate_kevin.mirror_moon_engine.rpg.client.Jx3DesktopScreen<com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgContainerMenu>>register(
                com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgBagRegistry.STORAGE.get(),
                com.ultimate_kevin.mirror_moon_engine.rpg.client.Jx3DesktopScreen<com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgContainerMenu>::new));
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
        @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut event) { Mod.reset(Minecraft.getInstance());com.ultimate_kevin.mirror_moon_engine.rpg.client.RpgClient.clear();com.ultimate_kevin.mirror_moon_engine.rpg.client.Jx3Minimap.reset(); }
    }
}
