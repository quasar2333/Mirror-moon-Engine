package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.ClientInit;
import com.ultimate_kevin.mirror_moon_engine.MirrorMoonEngine;
import com.ultimate_kevin.mirror_moon_engine.client.WorldMouseInput;
import com.ultimate_kevin.mirror_moon_engine.mod.Mod;
import com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import java.util.Comparator;

@net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid=MirrorMoonEngine.MOD_ID,value=Dist.CLIENT)
public final class RpgClientEvents {
    private static int watchTicks;
    @SubscribeEvent public static void frame(TickEvent.RenderTickEvent event){if(event.phase==TickEvent.Phase.START){Jx3Glass.beginFrame();Jx3Hud.beginFrame();}}
    @SubscribeEvent public static void removed(net.minecraftforge.event.entity.EntityLeaveLevelEvent event){if(event.getLevel().isClientSide())RpgClient.forgetMount(event.getEntity().getId());}
    @SubscribeEvent public static void inventory(ScreenEvent.Opening event){
        if(RpgClient.ready&&RpgClient.connected()&&event.getNewScreen()!=null&&event.getNewScreen().getClass()==net.minecraft.client.gui.screens.inventory.InventoryScreen.class&&Minecraft.getInstance().player!=null){
            if(Jx3UiSkin.backpack()!=null){event.setNewScreen(null);Jx3DesktopScreen.open(com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgDesktopMenu.BAG);}
            else event.setNewScreen(RpgInventoryScreen.create(Minecraft.getInstance().player));
        }
    }
    @SubscribeEvent public static void systemMenu(ScreenEvent.Opening event){if(RpgClient.ready&&RpgClient.connected()&&Jx3SystemMenuScreen.ready()&&event.getNewScreen() instanceof net.minecraft.client.gui.screens.PauseScreen)event.setNewScreen(new Jx3SystemMenuScreen());}
    @SubscribeEvent public static void bookScreen(ScreenEvent.Opening event) {
        if(RpgClient.ready&&RpgClient.connected()&&Jx3UiSkin.layout("reader")!=null&&event.getNewScreen()!=null
                &&event.getNewScreen().getClass()==net.minecraft.client.gui.screens.inventory.BookViewScreen.class)
            event.setNewScreen(new Jx3BookReaderScreen((net.minecraft.client.gui.screens.inventory.BookViewScreen)event.getNewScreen()));
    }
    @SubscribeEvent public static void chatScreen(ScreenEvent.Opening event){
        if(RpgClient.ready&&RpgClient.connected()&&Jx3ChatPane.ready()&&event.getNewScreen()!=null
                &&event.getNewScreen().getClass()==net.minecraft.client.gui.screens.ChatScreen.class)
            event.setNewScreen(new Jx3ChatScreen(((com.ultimate_kevin.mirror_moon_engine.mixin.ChatScreenAccessor)event.getNewScreen()).mirrorMoon$getInitial()));
    }
    @SubscribeEvent public static void chat(ClientChatReceivedEvent event){RpgChat.receive(event);}
    @SubscribeEvent public static void title(ScreenEvent.Init.Post event) {
        if(event.getScreen() instanceof net.minecraft.client.gui.screens.TitleScreen screen)
            event.addListener(WorkshopTheme.button(screen.width-92,8,84,20,"镜月 · 技能工坊",false,()->Minecraft.getInstance().setScreen(new SkillEditorScreen())));
    }
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event) {
        if(event.phase!=TickEvent.Phase.END)return;var mc=Minecraft.getInstance();
        ClientTravel.tick();
        Jx3PartyUi.checkContext();
        Jx3WorldMarkUi.checkContext();
        SkillEffects.tick();
        PlayerAnimations.tick();
        ClientAssets.tick();
        LightfootClient.tick();
        if(RpgClient.ready)Jx3Minimap.tick();
        com.ultimate_kevin.mirror_moon_engine.client.TargetContextOverlay.tick();
        // Non-pausing windows keep the world active, including newly selected target/focus state.
        if(mc.player!=null&&!mc.isPaused()&&RpgClient.connected()&&++watchTicks%10==0)
            RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.Watch(Mod.lockOnTarget==null?-1:Mod.lockOnTarget.getId(),RpgClient.focusId));
        if(ClientInit.workshop==null)return;
        if(mc.player==null||mc.screen!=null||!mc.isWindowActive()||mc.isPaused()) {
            while(ClientInit.workshop.consumeClick()){}
            while(ClientInit.cancelCast.consumeClick()){}
            while(ClientInit.cycleTarget.consumeClick()){}
            while(ClientInit.map.consumeClick()){}while(ClientInit.character.consumeClick()){}while(ClientInit.skillBook.consumeClick()){}while(ClientInit.hudLayout.consumeClick()){}while(ClientInit.focusTarget.consumeClick()){}
            while(ClientInit.backpack.consumeClick()){}
            while(ClientInit.lifeCraft.consumeClick()){}
            while(ClientInit.skillAssistant.consumeClick()){}
            for(var key:ClientInit.skills)while(key.consumeClick()){}
            RpgClient.aimingSlot=-1;
            Jx3SkillAssistant.tick();
            return;
        }
        if(ClientInit.workshop.consumeClick()){mc.setScreen(new SkillEditorScreen());return;}
        while(ClientInit.skillAssistant.consumeClick())Jx3SkillAssistant.toggle();
        if(ClientInit.backpack.consumeClick()&&RpgClient.ready&&RpgClient.connected()&&Jx3UiSkin.backpack()!=null){Jx3DesktopScreen.open(com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgDesktopMenu.BAG);return;}
        if(ClientInit.map.consumeClick()&&Jx3UiSkin.layout("middle_map")!=null){Jx3MiddleMapScreen.open();return;}
        if(ClientInit.character.consumeClick()){if(Jx3DesktopScreen.available())Jx3DesktopScreen.open(com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgDesktopMenu.CHARACTER);else mc.setScreen(CharacterScreen.create());return;}
        if(ClientInit.lifeCraft.consumeClick()){Jx3LifeCraftScreen.open();return;}
        if(ClientInit.skillBook.consumeClick()){if(Jx3DesktopScreen.available())Jx3DesktopScreen.open(com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgDesktopMenu.SKILLS);else mc.setScreen(SkillBookScreen.create());return;}
        if(ClientInit.hudLayout.consumeClick()){mc.setScreen(Jx3UiSettingsScreen.ready()?new Jx3UiSettingsScreen(null):new HudLayoutScreen());return;}
        while(ClientInit.focusTarget.consumeClick()){RpgClient.focusId=Mod.lockOnTarget==null?-1:Mod.lockOnTarget.getId();RpgClient.notify(RpgClient.focusId<0?"已清除焦点":"已设置焦点，点击焦点头像可重新选中",true);}
        while(ClientInit.cancelCast.consumeClick()) {
            Jx3SkillAssistant.stop();
            RpgClient.aimingSlot=-1;
            if(RpgClient.connected())RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.CancelCast());
        }
        for(int i=0;i<ClientInit.skills.length;i++)while(ClientInit.skills[i].consumeClick())RpgClient.castSlot(Jx3ActionBars.boundSlot(i));
        while(ClientInit.cycleTarget.consumeClick()) {
            var targets=mc.level.getEntitiesOfClass(LivingEntity.class,mc.player.getBoundingBox().inflate(32),
                    e->WorldMouseInput.isSelectable(mc,e)&&!mc.player.isAlliedTo(e)&&mc.player.hasLineOfSight(e))
                    .stream().sorted(Comparator.comparingDouble((LivingEntity e)->mc.player.distanceToSqr(e)).thenComparingInt(net.minecraft.world.entity.Entity::getId)).toList();
            if(!targets.isEmpty())Mod.lockOnTarget=targets.get((targets.indexOf(Mod.lockOnTarget)+1)%targets.size());
        }
        Jx3SkillAssistant.tick();
    }
    @SubscribeEvent public static void hud(RenderGuiEvent.Post event) {RpgHud.render(event.getGuiGraphics(),event.getPartialTick());Jx3ActionBarDragging.render(event.getGuiGraphics());com.ultimate_kevin.mirror_moon_engine.client.TargetContextOverlay.render(event.getGuiGraphics());if(Minecraft.getInstance().screen==null){Jx3WorldMarkUi.render(event.getGuiGraphics());Jx3PartyUi.render(event.getGuiGraphics(),event.getPartialTick());Jx3MapGuide.render(event.getGuiGraphics());}}
    @SubscribeEvent public static void partyOverlay(ScreenEvent.Render.Post event){Jx3WorldMarkUi.render(event.getGuiGraphics());Jx3PartyUi.render(event.getGuiGraphics(),event.getPartialTick());Jx3MapGuide.render(event.getGuiGraphics());}
    @SubscribeEvent public static void vanillaHud(RenderGuiOverlayEvent.Pre event){
        var id=event.getOverlay().id();
        if(RpgClient.ready&&RpgClient.connected()){
            if(Jx3UiSkin.hudReady()&&Jx3Hud.replaces(id)){event.setCanceled(true);return;}
            if(id.equals(net.minecraftforge.client.gui.overlay.VanillaGuiOverlay.JUMP_BAR.id()))event.setCanceled(true);
            var player=Minecraft.getInstance().player;
            if(player!=null&&player.isPassenger()&&RpgClient.protectedMount(player.getRootVehicle())&&id.equals(net.minecraftforge.client.gui.overlay.VanillaGuiOverlay.MOUNT_HEALTH.id()))event.setCanceled(true);
            if(!Jx3UiSkin.hudReady()&&HudSettings.get().parts.get(com.ultimate_kevin.mirror_moon_engine.rpg.model.HudLayout.Part.CHAT).visible&&id.equals(net.minecraftforge.client.gui.overlay.VanillaGuiOverlay.CHAT_PANEL.id())&&!(Minecraft.getInstance().screen instanceof net.minecraft.client.gui.screens.ChatScreen))event.setCanceled(true);
        }
        if(!RpgHud.shown()||!HudSettings.get().hideVanillaVitals)return;
        if(id.equals(net.minecraftforge.client.gui.overlay.VanillaGuiOverlay.PLAYER_HEALTH.id())||id.equals(net.minecraftforge.client.gui.overlay.VanillaGuiOverlay.ARMOR_LEVEL.id())||id.equals(net.minecraftforge.client.gui.overlay.VanillaGuiOverlay.FOOD_LEVEL.id()))event.setCanceled(true);
    }

    @SubscribeEvent public static void numberKeys(net.minecraftforge.client.event.InputEvent.Key event){var mc=Minecraft.getInstance();if(!HudSettings.get().numberKeys||!RpgHud.shown()||event.getAction()!=org.lwjgl.glfw.GLFW.GLFW_PRESS||event.getModifiers()!=0)return;if(event.getKey()>=org.lwjgl.glfw.GLFW.GLFW_KEY_1&&event.getKey()<=org.lwjgl.glfw.GLFW.GLFW_KEY_8)RpgClient.castSlot(Jx3ActionBars.boundSlot(event.getKey()-org.lwjgl.glfw.GLFW.GLFW_KEY_1));}
    @SubscribeEvent public static void controlled(MovementInputUpdateEvent event) {
        if(LightfootClient.armed())event.getInput().jumping=false;
        if(ClientTravel.active(Minecraft.getInstance().player)){
            var input=event.getInput();input.forwardImpulse=0;input.leftImpulse=0;input.jumping=false;input.up=input.down=input.left=input.right=false;return;
        }
        if(!RpgClient.connected()||!RpgClient.state.has("buffs"))return;
        for(var value:RpgClient.state.getAsJsonArray("buffs")) {
            var type=value.getAsJsonObject().get("type").getAsString();
            if(type.equals("STUN")||type.equals("KNOCKDOWN")) {
                var input=event.getInput();input.forwardImpulse=0;input.leftImpulse=0;input.jumping=false;input.up=input.down=input.left=input.right=false;break;
            }
        }
    }
    @SubscribeEvent public static void world(RenderLevelStageEvent event) {
        if(event.getStage()==RenderLevelStageEvent.Stage.AFTER_PARTICLES){RpgWorldRenderer.render(event);Jx3TargetMarkers.render(event);CombatNameplates.render(event);Jx3TeamMarks.renderWorld(event);Jx3WorldMarks.renderWorld(event);Jx3MapGuide.project(event);}
    }
    @SubscribeEvent public static void names(RenderNameTagEvent event){
        if(event.getEntity() instanceof LivingEntity entity
                &&((RpgClient.ready&&Jx3UiSkin.hudReady())||CombatNameplates.eligible(entity))){
            event.setResult(net.minecraftforge.eventbus.api.Event.Result.DENY);
            CombatNameplates.vanillaNameTagSuppressed();
        }
    }
    @SubscribeEvent public static void ground(InputEvent.InteractionKeyMappingTriggered event) {
        var mc=Minecraft.getInstance();
        if(!Mod.isCameraActive(mc)&&RpgClient.aimingSlot>=0&&(event.isAttack()||event.isUseItem())) {
            RpgClient.worldClick(event.isAttack()?0:1,mc.hitResult);event.setCanceled(true);event.setSwingHand(false);
        }
    }
}
