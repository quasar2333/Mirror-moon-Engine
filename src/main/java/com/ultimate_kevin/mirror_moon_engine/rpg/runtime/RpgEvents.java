package com.ultimate_kevin.mirror_moon_engine.rpg.runtime;

import com.ultimate_kevin.mirror_moon_engine.MirrorMoonEngine;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.*;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid=MirrorMoonEngine.MOD_ID)
public final class RpgEvents {
    @SubscribeEvent(priority=net.minecraftforge.eventbus.api.EventPriority.HIGHEST)
    public static void shop(net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteract event){
        if(event.getHand()!=net.minecraft.world.InteractionHand.MAIN_HAND||!(event.getTarget() instanceof LivingEntity npc)
                ||npc instanceof net.minecraft.world.entity.player.Player||npc.getTags().stream().noneMatch(t->t.startsWith(RpgShops.TAG_PREFIX)))return;
        event.setCanceled(true);event.setCancellationResult(net.minecraft.world.InteractionResult.SUCCESS);
        if(event.getEntity() instanceof ServerPlayer player)RpgServer.get(player.server).shops.open(player,npc);
    }
    @SubscribeEvent public static void reload(AddReloadListenerEvent event) { event.addListener(SkillLibrary.reloadListener()); }
    @SubscribeEvent public static void join(net.minecraftforge.event.entity.EntityJoinLevelEvent event){
        if(!event.getLevel().isClientSide()&&RpgMounts.protectedMount(event.getEntity())){var entity=event.getEntity();event.getLevel().getServer().execute(()->{var r=RpgServer.get(entity.getServer());r.mounts.track(entity,r.now());});}
        if(!event.getLevel().isClientSide()&&event.getEntity() instanceof net.minecraft.world.entity.Mob mob&&NpcAbilities.configured(mob))event.getLevel().getServer().execute(()->RpgServer.get(mob.getServer()).npcs.track(mob));
    }
    @SubscribeEvent public static void start(ServerStartedEvent event) { RpgServer.get(event.getServer()); }
    @SubscribeEvent public static void stop(ServerStoppedEvent event) { RpgServer.close(event.getServer()); }
    @SubscribeEvent public static void tick(TickEvent.ServerTickEvent event) { if(event.phase==TickEvent.Phase.END) RpgServer.get(event.getServer()).tick(); }
    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent event) { if(event.getEntity() instanceof ServerPlayer p) RpgServer.get(p.server).login(p); }
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent event) { if(event.getEntity() instanceof ServerPlayer p) RpgServer.get(p.server).logout(p); }
    @SubscribeEvent public static void respawn(PlayerEvent.PlayerRespawnEvent event) { if(event.getEntity() instanceof ServerPlayer p) RpgServer.get(p.server).transition(p); }
    @SubscribeEvent public static void dimension(PlayerEvent.PlayerChangedDimensionEvent event) { if(event.getEntity() instanceof ServerPlayer p) RpgServer.get(p.server).transition(p); }
    @SubscribeEvent public static void tracking(PlayerEvent.StartTracking event){if(event.getEntity() instanceof ServerPlayer player)RpgMounts.sync(event.getTarget(),player);}
    @SubscribeEvent public static void clone(PlayerEvent.Clone event) {
        if (event.getOriginal() instanceof ServerPlayer original) {
            RpgServer.get(original.server).bags.persist(original);RpgServer.get(original.server).banks.persist(original);
            RpgServer.get(original.server).equipmentExtras.persist(original);
        }
        RpgBags.clone(event.getOriginal(), event.getEntity());
        RpgBanks.clone(event.getOriginal(), event.getEntity());
        RpgEquipmentSets.clone(event.getOriginal(), event.getEntity());
    }
    @SubscribeEvent public static void death(LivingDeathEvent event) { if(!event.getEntity().level().isClientSide()) {var runtime=RpgServer.get(event.getEntity().getServer());runtime.death(event.getEntity());if(event.getSource().getEntity() instanceof ServerPlayer p && event.getEntity() instanceof net.minecraft.world.entity.monster.Monster && !event.getEntity().getTags().contains("mirror_moon_training"))runtime.grantProgress(p,runtime.rules.killExperience,runtime.rules.killCultivation);} }
    @SubscribeEvent public static void hurt(LivingHurtEvent event) {
        var e=event.getEntity();if(e.level().isClientSide())return;
        if(RpgMounts.protectedMount(e)){event.setCanceled(true);return;}
        float amount=RpgServer.get(e.getServer()).mitigate(e,event.getAmount());
        if(amount<=0)event.setCanceled(true);else event.setAmount(amount);
    }
    @SubscribeEvent public static void attack(LivingAttackEvent event) {
        if(!event.getEntity().level().isClientSide()&&event.getSource().getEntity() instanceof ServerPlayer p)
            RpgServer.get(p.server).consumables.cancel(p);
        if(!event.getEntity().level().isClientSide()&&RpgMounts.protectedMount(event.getEntity())){event.setCanceled(true);return;}
        if(!event.getEntity().level().isClientSide()&&event.getSource().getEntity() instanceof LivingEntity source
                &&RpgServer.get(source.getServer()).blocksAttack(source))event.setCanceled(true);
    }
    @SubscribeEvent(priority=net.minecraftforge.eventbus.api.EventPriority.LOWEST)
    public static void damaged(LivingDamageEvent event){
        var entity=event.getEntity();
        if(!entity.level().isClientSide()&&!event.isCanceled()&&event.getAmount()>0)
            RpgServer.get(entity.getServer()).damageTaken(entity,event.getSource());
    }
    @SubscribeEvent public static void heal(LivingHealEvent event) {
        var e=event.getEntity();if(!e.level().isClientSide())event.setAmount(RpgServer.get(e.getServer()).reduceHealing(e,event.getAmount()));
    }
}
