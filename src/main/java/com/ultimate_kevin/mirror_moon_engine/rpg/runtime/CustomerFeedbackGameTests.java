package com.ultimate_kevin.mirror_moon_engine.rpg.runtime;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork;
import net.minecraft.gametest.framework.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.*;
import java.util.*;
import static com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillDefinition.*;

/** Customer regressions run against actual Forge entities, collision and packet handlers. */
@GameTestHolder("mirror_moon_feedback") @PrefixGameTestTemplate(false)
public final class CustomerFeedbackGameTests {
    @GameTest(template="flight_arena",timeoutTicks=70)
    public static void originalBagFoodUseConsumesOneAndRetainsActualWeaponAndTags(GameTestHelper h){
        var p=player(h);var r=RpgServer.get(p.server);
        var food=new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.APPLE,3);food.getOrCreateTag().putString("audit","kept");
        var sword=new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_SWORD);p.getInventory().setItem(0,sword);p.getInventory().setItem(9,food);
        p.getFoodData().setFoodLevel(20);InventoryOrganizer.request(r,p,"use",9);
        h.assertTrue(!r.consumables.busy(p)&&food.getCount()==3,"Full player consumed ordinary food");
        p.getFoodData().setFoodLevel(10);r.inventory(p,"use",9);
        h.assertTrue(r.consumables.busy(p),"Actual inventory request did not start item use");
        h.runAfterDelay(12,()->{h.assertTrue(food.getCount()==3,"Food was consumed before completing its native duration");r.inventory(p,"use",9);});
        h.runAfterDelay(42,()->{
            h.assertTrue(food.getCount()==2&&p.getFoodData().getFoodLevel()==14&&!r.consumables.busy(p),"Food did not consume exactly once or apply actual nutrition");
            h.assertTrue("kept".equals(food.getTag().getString("audit"))&&p.getMainHandItem()==sword,"Food tags or actual held weapon changed");done(h,p);
        });
    }
    @GameTest(template="flight_arena",timeoutTicks=70)
    public static void originalBagPotionReturnsOneBottleAndExposesActualNativeEffect(GameTestHelper h){
        var p=player(h);var r=RpgServer.get(p.server);
        var potion=net.minecraft.world.item.alchemy.PotionUtils.setPotion(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.POTION),net.minecraft.world.item.alchemy.Potions.SWIFTNESS);
        p.getInventory().setItem(11,potion);r.inventory(p,"use",11);
        h.runAfterDelay(42,()->{
            h.assertTrue(p.getInventory().getItem(11).is(net.minecraft.world.item.Items.GLASS_BOTTLE)&&p.getInventory().getItem(11).getCount()==1,"Potion return container was missing or duplicated");
            h.assertTrue(p.hasEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SPEED),"Actual native potion effect was not applied");
            var effects=NativeEffectSnapshot.read(p);h.assertTrue(effects.stream().anyMatch(e->e.get("nativeEffect").equals("minecraft:speed")&&e.get("negative").equals(false)),"Actual potion state was missing from UI snapshot");done(h,p);
        });
    }
    @GameTest(template="flight_arena",timeoutTicks=70)
    public static void originalBagMovementCancellationNeverConsumesOrSwapsStacks(GameTestHelper h){
        var p=player(h);var r=RpgServer.get(p.server);var food=new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.APPLE,4);
        p.getInventory().setItem(10,food);p.getFoodData().setFoodLevel(10);r.inventory(p,"use",10);
        h.runAfterDelay(8,()->p.setPos(p.getX()+.5,p.getY(),p.getZ()));
        h.runAfterDelay(42,()->{h.assertTrue(food.getCount()==4&&p.getFoodData().getFoodLevel()==10&&!r.consumables.busy(p),"Movement consumed pending food");done(h,p);});
    }
    @GameTest(template="flight_arena",timeoutTicks=70)
    public static void originalBagSplitDuringUsePreservesBothActualStacksWithoutFinishing(GameTestHelper h){
        var p=player(h);var r=RpgServer.get(p.server);p.getInventory().setItem(9,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.APPLE,3));
        p.getFoodData().setFoodLevel(10);r.inventory(p,"use",9);
        h.runAfterDelay(8,()->r.inventory(p,"split:1",9));
        h.runAfterDelay(42,()->{
            h.assertTrue(p.getInventory().getItem(9).getCount()==2&&p.inventoryMenu.getCarried().getCount()==1&&p.getFoodData().getFoodLevel()==10&&!r.consumables.busy(p),"Split/use race lost or consumed actual items");
            p.inventoryMenu.setCarried(net.minecraft.world.item.ItemStack.EMPTY);done(h,p);
        });
    }
    @GameTest(template="flight_arena",timeoutTicks=70)
    public static void originalBagLogoutAndRestartOfSessionCancelPendingUseWithoutMovingInventory(GameTestHelper h){
        var p=player(h);var r=RpgServer.get(p.server);var food=new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.APPLE,3);
        p.getInventory().setItem(9,food);p.getFoodData().setFoodLevel(10);r.inventory(p,"use",9);
        h.runAfterDelay(8,()->{r.logout(p);r.login(p);});
        h.runAfterDelay(42,()->{h.assertTrue(p.getInventory().getItem(9)==food&&food.getCount()==3&&p.getFoodData().getFoodLevel()==10&&!r.consumables.busy(p),"Logout kept a detached use or lost actual items");done(h,p);});
    }
    @GameTest(template="flight_arena",timeoutTicks=30)
    public static void originalBagRejectsCarriedCooldownAndInvalidUseSlots(GameTestHelper h){
        var p=player(h);var r=RpgServer.get(p.server);var food=new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.APPLE,3);
        p.getInventory().setItem(9,food);p.getFoodData().setFoodLevel(10);
        p.inventoryMenu.setCarried(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND));InventoryOrganizer.request(r,p,"use",9);
        p.inventoryMenu.setCarried(net.minecraft.world.item.ItemStack.EMPTY);p.getCooldowns().addCooldown(net.minecraft.world.item.Items.APPLE,20);
        InventoryOrganizer.request(r,p,"use",9);InventoryOrganizer.request(r,p,"use",-1);InventoryOrganizer.request(r,p,"use",36);
        h.assertTrue(!r.consumables.busy(p)&&food.getCount()==3,"Invalid, carried or cooldown use started");done(h,p);
    }
    @GameTest(template="flight_arena",timeoutTicks=180)
    public static void originalBagActualSoupMilkAndFullInventoryHoneyKeepReturnContainers(GameTestHelper h){
        var p=player(h,true);var r=RpgServer.get(p.server);p.getFoodData().setFoodLevel(10);
        p.getInventory().setItem(9,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.MUSHROOM_STEW));r.inventory(p,"use",9);
        h.runAfterDelay(42,()->{
            h.assertTrue(p.getInventory().getItem(9).is(net.minecraft.world.item.Items.BOWL)&&p.getInventory().getItem(9).getCount()==1,"Actual soup did not return one bowl");
            p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN,400));
            p.getInventory().setItem(10,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.MILK_BUCKET));r.inventory(p,"use",10);
        });
        h.runAfterDelay(84,()->{
            h.assertTrue(p.getInventory().getItem(10).is(net.minecraft.world.item.Items.BUCKET)&&!p.hasEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN),"Milk did not apply native removal/return bucket");
            for(int i=0;i<36;i++)p.getInventory().setItem(i,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COBBLESTONE,64));
            p.getInventory().setItem(11,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.HONEY_BOTTLE,2));r.inventory(p,"use",11);
        });
        h.runAfterDelay(138,()->{
            int bottles=0;for(int i=0;i<36;i++)if(p.getInventory().getItem(i).is(net.minecraft.world.item.Items.GLASS_BOTTLE))bottles+=p.getInventory().getItem(i).getCount();
            // A native overflow drop moves forward before this assertion. Count
            // the disposable arena, rather than only the player's pickup radius.
            for(var e:p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,p.getBoundingBox().inflate(8)))
                if(e.getItem().is(net.minecraft.world.item.Items.GLASS_BOTTLE))bottles+=e.getItem().getCount();
            h.assertTrue(p.getInventory().getItem(11).is(net.minecraft.world.item.Items.HONEY_BOTTLE)&&p.getInventory().getItem(11).getCount()==1&&bottles==1,"Full-inventory honey lost or copied return container: stack="+p.getInventory().getItem(11)+", bottles="+bottles+", pending="+r.consumables.busy(p));done(h,p);
        });
    }
    @GameTest(template="flight_arena",timeoutTicks=70)
    public static void originalBagActualDamageInterruptsUseWithoutConsumingFood(GameTestHelper h){
        var p=player(h,true);var r=RpgServer.get(p.server);var food=new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.APPLE,3);
        p.getInventory().setItem(9,food);p.getFoodData().setFoodLevel(10);r.inventory(p,"use",9);
        h.runAfterDelay(8,()->{h.assertTrue(p.hurt(p.damageSources().generic(),1),"Fixture damage was not applied to the actual server player");});
        h.runAfterDelay(42,()->{h.assertTrue(food.getCount()==3&&p.getFoodData().getFoodLevel()==10&&!r.consumables.busy(p),"Actual damage consumed interrupted food");done(h,p);});
    }
    private static ServerPlayer player(GameTestHelper h){return player(h,false);}
    private static ServerPlayer player(GameTestHelper h,boolean damageable){
        for(int x=0;x<18;x++)for(int z=0;z<18;z++){h.setBlock(x,1,z,Blocks.STONE);for(int y=2;y<16;y++)h.setBlock(x,y,z,Blocks.AIR);}
        var profile=new com.mojang.authlib.GameProfile(UUID.randomUUID(),"feedback-test");
        ServerPlayer p=damageable?new ServerPlayer(h.getLevel().getServer(),h.getLevel(),profile):new net.minecraftforge.common.util.FakePlayer(h.getLevel(),profile);
        p.connection=new net.minecraft.server.network.ServerGamePacketListenerImpl(h.getLevel().getServer(),new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND),p){@Override public void teleport(double x,double y,double z,float yaw,float pitch){if(p.server.isRunning())p.moveTo(x,y,z,yaw,pitch);}@Override public void send(net.minecraft.network.protocol.Packet<?> packet){}};
        h.getLevel().addNewPlayer(p);var at=h.absoluteVec(new Vec3(2.5,2,2.5));p.moveTo(at.x,at.y,at.z,0,0);p.setNoGravity(true);p.setOnGround(true);
        // Real players have 60 ticks of spawn immunity; this fixture must exercise actual damage.
        if(damageable)for(int i=0;i<61;i++)p.tick();
        RpgServer.get(p.server).trainingReset(p);return p;
    }
    private static LivingEntity dummy(GameTestHelper h,double x,double y,double z){var e=h.spawnWithNoFreeWill(EntityType.COW,new Vec3(x,y,z));e.setNoGravity(true);e.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);e.setHealth(100);return e;}
    private static SkillDefinition skill(String name){var s=new SkillDefinition();s.id="mirror_moon_engine:feedback_"+name;s.durationTicks=1;s.cooldownTicks=0;s.participatesInGcd=false;s.costs.put("mana",10d);s.effects.get(0).coefficient=0;s.effects.get(0).canCrit=false;return s;}
    private static void equip(ServerPlayer p,SkillDefinition s){var r=RpgServer.get(p.server);try{r.library.publish(s,r.library.revision(s.id));}catch(Exception e){throw new RuntimeException(e);}r.equip(p,new RpgNetwork.Equip(0,s.id));}
    private static void cast(ServerPlayer p,int target){RpgServer.get(p.server).cast(p,new RpgNetwork.Cast(0,target,1000000,-1000000,1000000));}
    private static void done(GameTestHelper h,ServerPlayer p){RpgServer.get(p.server).logout(p);p.discard();h.succeed();}
    private static SkillDefinition dash(String name){var s=skill(name);s.targetMode=TargetMode.DIRECTION;var f=s.effects.get(0);f.type=EffectType.DASH;f.recipient=Recipient.CASTER;f.amount=6;f.movement.speed=16;return s;}
    private static net.minecraft.world.entity.animal.horse.Horse mount(GameTestHelper h,ServerPlayer p,boolean saddle){var e=h.spawnWithNoFreeWill(EntityType.HORSE,new Vec3(2.5,2,2.5));e.setTamed(true);if(saddle)e.equipSaddle(net.minecraft.sounds.SoundSource.NEUTRAL);e.setNoGravity(false);p.setNoGravity(false);p.startRiding(e,true);e.positionRider(p);return e;}

    @GameTest(template="flight_arena",timeoutTicks=30)
    public static void taggedPracticeMonsterSurvivesPeacefulAndEntityReload(GameTestHelper h){
        var level=h.getLevel();var previous=level.getDifficulty();
        var ordinary=EntityType.HUSK.create(level);ordinary.setPersistenceRequired();
        var practice=EntityType.HUSK.create(level);practice.addTag("mirror_moon_training");practice.setNoAi(true);practice.setPersistenceRequired();
        var saved=practice.saveWithoutId(new net.minecraft.nbt.CompoundTag());var loaded=EntityType.HUSK.create(level);loaded.load(saved);
        try{
            level.getServer().setDifficulty(net.minecraft.world.Difficulty.PEACEFUL,true);
            ordinary.checkDespawn();practice.checkDespawn();loaded.checkDespawn();
            h.assertTrue(ordinary.isRemoved(),"Ordinary hostile mobs lost normal peaceful despawning");
            h.assertTrue(!practice.isRemoved()&&!loaded.isRemoved()&&loaded.isNoAi(),"Tagged or reloaded practice actor vanished in peaceful difficulty");
        }finally{level.getServer().setDifficulty(previous,true);ordinary.discard();practice.discard();loaded.discard();}
        h.succeed();
    }

    @GameTest(template="flight_arena",timeoutTicks=30)
    public static void noLockSingleSkillChoosesNearestVisibleEnemyEvenBehind(GameTestHelper h){
        var p=player(h);var near=dummy(h,2.5,2,.5);var far=dummy(h,2.5,2,6.5);var s=skill("auto_nearest");s.range=8;s.requireFacing=true;equip(p,s);cast(p,-1);
        h.assertTrue(near.getHealth()<100&&far.getHealth()==100,"Automatic single-target cast missed the closest valid enemy behind the caster");h.assertTrue(RpgServer.get(p.server).character(p).resources.get("mana")==90,"Automatic cast did not spend its normal cost");near.discard();far.discard();done(h,p);
    }
    @GameTest(template="flight_arena",timeoutTicks=30)
    public static void explicitSelectionIsPreservedAndInvalidSelectionNeverRetargets(GameTestHelper h){
        var p=player(h);var near=dummy(h,2.5,2,4.5);var far=dummy(h,2.5,2,6.5);var s=skill("manual_preserved");s.range=8;equip(p,s);cast(p,far.getId());
        h.assertTrue(far.getHealth()<100&&near.getHealth()==100,"Existing selection was replaced by the nearer creature");h.runAfterDelay(3,()->{cast(p,Integer.MAX_VALUE);h.assertTrue(near.getHealth()==100&&RpgServer.get(p.server).character(p).resources.get("mana")==90,"Invalid explicit target fell back or spent resources");near.discard();far.discard();done(h,p);});
    }
    @GameTest(template="flight_arena",timeoutTicks=30)
    public static void automaticSelectionSkipsWallsInvisibleAndOwnedPets(GameTestHelper h){
        var p=player(h);var hidden=dummy(h,2.5,2,3.5);hidden.setInvisible(true);var blocked=dummy(h,4.5,2,2.5);for(int y=2;y<5;y++)h.setBlock(3,y,2,Blocks.STONE);
        var pet=h.spawnWithNoFreeWill(EntityType.WOLF,new Vec3(2.5,2,1.5));pet.setTame(true);pet.setOwnerUUID(p.getUUID());pet.setNoGravity(true);var target=dummy(h,2.5,2,6.5);var s=skill("auto_filters");s.range=8;equip(p,s);cast(p,-1);
        h.assertTrue(target.getHealth()<100&&hidden.getHealth()==100&&blocked.getHealth()==100&&pet.getHealth()==pet.getMaxHealth(),"Automatic target included an invisible, blocked or owned creature");hidden.discard();blocked.discard();pet.discard();target.discard();done(h,p);
    }
    @GameTest(template="flight_arena",timeoutTicks=30)
    public static void noEnemyOrNonSingleModeDoesNotSpendOrChangeFacing(GameTestHelper h){
        var p=player(h);var s=skill("no_auto_target");s.range=1;s.cooldownTicks=100;s.participatesInGcd=true;equip(p,s);float yaw=p.getYRot();cast(p,-1);var r=RpgServer.get(p.server);
        h.assertTrue(r.character(p).resources.get("mana")==100&&r.character(p).clock.recovery().isEmpty()&&p.getYRot()==yaw,"No-target failure spent cost/cooldown or turned the character");
        var enemy=dummy(h,2.5,2,6.5);h.runAfterDelay(3,()->{s.shape=Shape.SPHERE;s.range=8;equip(p,s);cast(p,-1);h.assertTrue(enemy.getHealth()==100&&r.character(p).resources.get("mana")==100,"Area spell inherited automatic single targeting");enemy.discard();done(h,p);});
    }
    @GameTest(template="flight_arena",timeoutTicks=30)
    public static void vanillaAndSkillDamageMarkBothSidesButAbsorbedDamageDoesNot(GameTestHelper h){
        var p=player(h);var r=RpgServer.get(p.server);var target=dummy(h,2.5,2,6.5);target.setAbsorptionAmount(20);target.hurt(p.damageSources().playerAttack(p),5);
        h.assertTrue(!r.inCombat(p)&&!r.inCombat(target),"Fully absorbed hit entered combat");target.setAbsorptionAmount(0);target.invulnerableTime=0;target.hurt(p.damageSources().playerAttack(p),5);
        h.assertTrue(r.inCombat(p)&&r.inCombat(target)&&r.combatRemaining(p)==400,"Actual vanilla damage did not enter combat for both sides");r.trainingReset(p);target.invulnerableTime=0;equip(p,skill("rpg_combat"));cast(p,target.getId());h.assertTrue(r.inCombat(p),"RPG damage bypassed combat state");target.discard();done(h,p);
    }
    @GameTest(template="flight_arena",timeoutTicks=30)
    public static void blockedDamageAndHealingNeverEnterCombat(GameTestHelper h){
        var p=player(h,true);var r=RpgServer.get(p.server);var s=skill("combat_shield");s.targetMode=TargetMode.SELF;s.effects.get(0).type=EffectType.SHIELD;s.effects.get(0).recipient=Recipient.CASTER;s.effects.get(0).amount=100;s.effects.get(0).duration=100;equip(p,s);cast(p,-1);
        p.hurt(p.damageSources().generic(),5);h.assertTrue(!r.inCombat(p),"Shielded damage entered combat");p.heal(5);h.assertTrue(!r.inCombat(p),"Healing entered combat");done(h,p);
    }
    @GameTest(template="flight_arena",timeoutTicks=440)
    public static void combatBlocksLightfootInputsAndHotbarUntilExactlyQuietWindow(GameTestHelper h){
        var p=player(h,true);var r=RpgServer.get(p.server);p.hurt(p.damageSources().generic(),1);long until=r.character(p).combatUntil;var at=p.position();
        var rise=r.library.get(r.rules.lightfoot.stages.get(0));r.equip(p,new RpgNetwork.Equip(0,rise.id));cast(p,-1);arm(r,p);forward(r,p,3,0);forward(r,p,4,0);
        h.assertTrue(!RpgServer.traveling(p)&&r.character(p).resources.get("stamina")==100&&p.position().distanceToSqr(at)<.01,"Combat lightfoot activation/hotbar spent resources or moved the player");
        // GameTest's scheduled tick origin can precede the first execution tick.
        // Check both exact boundaries against the actual world clock used by combat.
        boolean[] before={false};h.onEachTick(()->{
            if(r.now()==until-1){before[0]=true;h.assertTrue(r.inCombat(p),"Combat expired before twenty seconds");}
            if(r.now()==until){h.assertTrue(before[0]&&!r.inCombat(p)&&r.requirementContext(p,0).buffStacks(CombatState.KEY)==0,"Combat did not expire after exactly twenty seconds");cast(p,-1);h.assertTrue(RpgServer.traveling(p)&&r.character(p).resources.get("stamina")<100,"Lightfoot remained blocked after combat expired");done(h,p);}
        });
    }
    @GameTest(template="flight_arena",timeoutTicks=40)
    public static void damageRefreshesCombatAndDispelCannotRemoveIt(GameTestHelper h){
        var p=player(h,true);var r=RpgServer.get(p.server);p.hurt(p.damageSources().generic(),1);long before=r.character(p).combatUntil;
        h.runAfterDelay(22,()->{p.hurt(p.damageSources().generic(),1);h.assertTrue(r.character(p).combatUntil==r.now()+400&&r.character(p).combatUntil>before,"Received damage did not restart the quiet timer");var s=skill("combat_dispel");s.targetMode=TargetMode.SELF;s.effects.get(0).type=EffectType.REMOVE_BUFF;s.effects.get(0).recipient=Recipient.CASTER;s.effects.get(0).key=CombatState.KEY;equip(p,s);cast(p,-1);h.assertTrue(r.inCombat(p)&&r.requirementContext(p,0).buffStacks(CombatState.KEY)==1,"Combat state was dispelled");done(h,p);});
    }
    @GameTest(template="flight_arena",timeoutTicks=40)
    public static void combatPersistsTransitionsAndOrdinaryDashRemainsAvailable(GameTestHelper h){
        var p=player(h,true);var r=RpgServer.get(p.server);p.hurt(p.damageSources().generic(),1);long until=r.character(p).combatUntil;r.transition(p);h.assertTrue(r.inCombat(p)&&r.character(p).combatUntil==until,"Dimension transition cleared combat");r.logout(p);r.login(p);h.assertTrue(r.inCombat(p)&&r.character(p).combatUntil==until,"Relog cleared or restarted combat");
        equip(p,dash("combat_dash"));cast(p,-1);h.assertTrue(RpgServer.traveling(p),"Ordinary combat dash was blocked as large lightfoot");h.runAfterDelay(4,()->{h.assertTrue(p.position().distanceToSqr(h.absoluteVec(new Vec3(2.5,2,2.5)))>1,"Allowed combat dash did not actually move");done(h,p);});
    }
    @GameTest(template="flight_arena",timeoutTicks=40)
    public static void receivingDamageStopsActiveBoundLightfoot(GameTestHelper h){
        var p=player(h,true);var r=RpgServer.get(p.server);arm(r,p);forward(r,p,3,0);h.assertTrue(RpgServer.traveling(p),"Lightfoot setup failed");
        h.runAfterDelay(2,()->{p.hurt(p.damageSources().generic(),1);h.assertTrue(r.inCombat(p)&&!RpgServer.traveling(p),"Active lightfoot kept moving in combat");done(h,p);});
    }
    @GameTest(template="flight_arena",timeoutTicks=30)
    public static void realDummyCommandsKeepPermissionsCollisionAndCombat(GameTestHelper h){
        var p=player(h);var r=RpgServer.get(p.server);var commands=p.server.getCommands().getDispatcher();
        r.character(p).resources.put("mana",17d);
        try{
            h.assertTrue(commands.execute("mirror dummy",p.createCommandSourceStack().withPermission(0))==0,"Unprivileged dummy creation accepted");
            h.assertTrue(p.serverLevel().getEntitiesOfClass(LivingEntity.class,p.getBoundingBox().inflate(10),e->e.getTags().contains("mirror_moon_training")).isEmpty(),"Denied command spawned a dummy");
            for(int y=2;y<5;y++)h.setBlock(2,y,7,Blocks.STONE);
            h.assertTrue(commands.execute("mirror demo",p.createCommandSourceStack().withPermission(2))==0,"Blocked dummy spawn reported success");
            for(int y=2;y<5;y++)h.setBlock(2,y,7,Blocks.AIR);
            h.assertTrue(commands.execute("mirror dummy",p.createCommandSourceStack().withPermission(2))==1,"Dummy alias did not generate an actor");
            var spawned=p.serverLevel().getEntitiesOfClass(LivingEntity.class,p.getBoundingBox().inflate(10),e->e.getTags().contains("mirror_moon_training"));
            h.assertTrue(spawned.size()==1,"Dummy command did not produce exactly one actor");
            var actor=spawned.get(0);var attack=skill("command_dummy_attack");equip(p,attack);cast(p,actor.getId());
            h.assertTrue(actor.getHealth()<actor.getMaxHealth(),"Generated practice actor could not receive RPG damage");
            h.assertTrue(commands.execute("mirror clear_dummies",p.createCommandSourceStack().withPermission(2))==1&&actor.isRemoved(),"Clear command did not remove the generated actor");
        }catch(com.mojang.brigadier.exceptions.CommandSyntaxException ex){throw new RuntimeException(ex);}
        done(h,p);
    }


    @GameTest(template="flight_arena",timeoutTicks=30)
    public static void unmetMountEventConditionsDoNotPreflightAnUnreachableMount(GameTestHelper h){
        var p=player(h);var s=skill("conditional_mount");s.targetMode=TargetMode.SELF;var effect=s.effects.get(0);effect.type=EffectType.MOUNT;effect.recipient=Recipient.CASTER;effect.mount.action=MountAction.NEARBY;effect.condition.healthMax=.1;equip(p,s);cast(p,-1);
        h.assertTrue(!p.isPassenger()&&RpgServer.get(p.server).character(p).resources.get("mana")==90,"An inactive conditional mount incorrectly rejected the whole skill");done(h,p);
    }
    @GameTest(template="flight_arena",timeoutTicks=30)
    public static void playerQuickCastCanUseTargetFeetOnAManualAuthoredGroundSkill(GameTestHelper h){
        var p=player(h);var target=dummy(h,2.5,2,6.5);var s=skill("player_quick_target");s.targetMode=TargetMode.GROUND;s.shape=Shape.SPHERE;s.radius=1;equip(p,s);
        RpgServer.get(p.server).cast(p,new RpgNetwork.Cast(0,target.getId(),1e6,-1e6,1e6,RpgNetwork.GroundIntent.TARGET_FEET));h.assertTrue(target.getHealth()<100,"Player quick intent ignored or client coordinates trusted");target.discard();done(h,p);
    }
    @GameTest(template="flight_arena",timeoutTicks=30)
    public static void playerManualCastCanOverrideOldTargetFeetAuthoring(GameTestHelper h){
        var p=player(h);var target=dummy(h,2.5,2,6.5);var s=skill("player_manual_point");s.targetMode=TargetMode.GROUND;s.groundCast=GroundCast.TARGET_FEET;s.shape=Shape.SPHERE;s.radius=1;equip(p,s);var point=h.absoluteVec(new Vec3(2.5,2,6.5));
        RpgServer.get(p.server).cast(p,new RpgNetwork.Cast(0,-1,point.x,point.y,point.z,RpgNetwork.GroundIntent.MOUSE_POINT));h.assertTrue(target.getHealth()<100,"Manual override still required a lock");target.discard();done(h,p);
    }
    @GameTest(template="flight_arena",timeoutTicks=30)
    public static void explicitGroundIntentStillRejectsWallsAndOutOfRange(GameTestHelper h){
        var p=player(h);var s=skill("player_quick_guard");s.targetMode=TargetMode.GROUND;s.groundCast=GroundCast.TARGET_FEET;s.cooldownTicks=100;equip(p,s);var runtime=RpgServer.get(p.server);
        runtime.cast(p,new RpgNetwork.Cast(0,-1,1e6,2,1e6,RpgNetwork.GroundIntent.MOUSE_POINT));
        for(int x=1;x<5;x++)for(int y=2;y<5;y++)h.setBlock(x,y,4,Blocks.STONE);var point=h.absoluteVec(new Vec3(2.5,2,6.5));runtime.cast(p,new RpgNetwork.Cast(0,-1,point.x,point.y,point.z,RpgNetwork.GroundIntent.MOUSE_POINT));
        var c=runtime.character(p);h.assertTrue(c.resources.get("mana")==100&&!c.clock.recovery().containsKey(s.id),"Invalid mouse ground point committed gameplay");done(h,p);
    }
    @GameTest(template="flight_arena",timeoutTicks=30)
    public static void authoredPathCanRouteAroundAnObstacleInsteadOfCuttingThroughIt(GameTestHelper h){
        var p=player(h);for(int x=1;x<4;x++)for(int y=2;y<5;y++)h.setBlock(x,y,5,Blocks.STONE);var s=dash("waypoint_detour");s.effects.get(0).amount=8;s.effects.get(0).movement.speed=80;s.effects.get(0).movement.points.add(new PathPoint(.25,3,0));s.effects.get(0).movement.points.add(new PathPoint(.75,3,0));equip(p,s);var start=p.position();cast(p,-1);
        h.runAfterDelay(3,()->h.assertTrue(p.getX()>start.x+2.5,"Path did not reach authored detour"));
        h.runAfterDelay(10,()->{h.assertTrue(p.position().distanceTo(start.add(0,0,8))<.08&&!RpgServer.traveling(p),"Detour cut across a wall or failed to arrive");done(h,p);});
    }
    @GameTest(template="flight_arena",timeoutTicks=30)
    public static void highSpeedPathChecksEveryCornerEvenWithinASingleTick(GameTestHelper h){
        var p=player(h);for(int z=3;z<8;z++)for(int y=2;y<5;y++)h.setBlock(5,y,z,Blocks.STONE);var s=dash("waypoint_fast_collision");s.effects.get(0).amount=6;s.effects.get(0).movement.speed=640;s.effects.get(0).movement.points.add(new PathPoint(.5,4,0));equip(p,s);var start=p.position();cast(p,-1);
        h.runAfterDelay(3,()->{h.assertTrue(p.getZ()<start.z+3&&p.getX()>start.x+1&&!RpgServer.traveling(p),"A high-speed step skipped the colliding path corner");done(h,p);});
    }
    @GameTest(template="flight_arena",timeoutTicks=30)
    public static void targetFeetQuickCastDerivesThePointFromServerEntity(GameTestHelper h){
        var p=player(h);var target=dummy(h,2.5,2,6.5);var bystander=dummy(h,11.5,2,6.5);var s=skill("quick_ground");s.targetMode=TargetMode.GROUND;s.groundCast=GroundCast.TARGET_FEET;s.shape=Shape.SPHERE;s.radius=2;equip(p,s);cast(p,target.getId());
        h.assertTrue(target.getHealth()<100&&bystander.getHealth()==100,"Quick cast used client coordinates or wrong area");h.assertTrue(RpgServer.get(p.server).character(p).resources.get("mana")==90,"Quick cast was rejected or paid twice");target.discard();bystander.discard();done(h,p);
    }
    @GameTest(template="flight_arena",timeoutTicks=30)
    public static void quickCastWithoutAValidTargetSpendsNothing(GameTestHelper h){
        var p=player(h);var s=skill("quick_invalid");s.targetMode=TargetMode.GROUND;s.groundCast=GroundCast.TARGET_FEET;s.cooldownTicks=100;equip(p,s);cast(p,-1);
        var c=RpgServer.get(p.server).character(p);h.assertTrue(c.resources.get("mana")==100&&!c.clock.recovery().containsKey(s.id),"Invalid quick cast spent resource or charge");done(h,p);
    }
    @GameTest(template="flight_arena",timeoutTicks=30)
    public static void targetHeightChangesTheActualDashEndpoint(GameTestHelper h){
        var p=player(h);var target=dummy(h,2.5,4,8.5);var s=dash("three_dimensional");s.targetMode=TargetMode.ENEMY;s.effects.get(0).amount=12;s.effects.get(0).movement.direction=TravelDirection.TARGET;equip(p,s);var start=p.position();cast(p,target.getId());
        h.runAfterDelay(3,()->h.assertTrue(p.getY()>start.y+.1&&p.getZ()>start.z+.1,"Target dash discarded elevation"));
        h.runAfterDelay(14,()->{h.assertTrue(Math.abs(p.getY()-target.getY())<.01&&Math.abs(p.getZ()-target.getZ()+1.2)<.02,"3D dash did not arrive at target height");h.assertTrue(!RpgServer.traveling(p),"3D dash ownership did not end");target.discard();done(h,p);});
    }
    @GameTest(template="flight_arena",timeoutTicks=30)
    public static void rearConeHitsBehindWithoutTurningThePlayer(GameTestHelper h){
        var p=player(h);var at=h.absoluteVec(new Vec3(8.5,2,8.5));p.moveTo(at.x,at.y,at.z,0,0);var back=dummy(h,8.5,2,5.5);var front=dummy(h,8.5,2,11.5);var s=skill("rotated_cone");s.targetMode=TargetMode.DIRECTION;s.shape=Shape.CONE;s.radius=5;s.angle=70;s.angleOffset=180;equip(p,s);cast(p,-1);
        h.assertTrue(back.getHealth()<100&&front.getHealth()==100&&p.getYRot()==0,"Area rotation changed facing or hit forward");back.discard();front.discard();done(h,p);
    }
    @GameTest(template="flight_arena",timeoutTicks=30)
    public static void eventSelectionHasItsOwnIndependentConeRotation(GameTestHelper h){
        var p=player(h);var at=h.absoluteVec(new Vec3(8.5,2,8.5));p.moveTo(at.x,at.y,at.z,0,0);var back=dummy(h,8.5,2,5.5);var front=dummy(h,8.5,2,11.5);var s=skill("event_rotated_cone");s.targetMode=TargetMode.SELF;var t=s.effects.get(0).selection;t.policy=TargetPolicy.CENTER_CASTER;t.shape=Shape.CONE;t.radius=5;t.angle=70;t.angleOffset=180;equip(p,s);cast(p,-1);
        h.assertTrue(back.getHealth()<100&&front.getHealth()==100,"Module rotation was ignored");back.discard();front.discard();done(h,p);
    }
    @GameTest(template="flight_arena",timeoutTicks=30)
    public static void mountedDashMovesTheMountAndRetainsItsRider(GameTestHelper h){
        var p=player(h);var horse=mount(h,p,true);var start=horse.position();var offset=p.getY()-horse.getY();equip(p,dash("mounted_travel"));cast(p,-1);
        h.runAfterDelay(3,()->h.assertTrue(horse.getZ()>start.z&&p.getVehicle()==horse&&Math.abs(p.getY()-horse.getY()-offset)<.05,"Rider moved independently from mount"));
        h.runAfterDelay(12,()->{h.assertTrue(Math.abs(horse.getZ()-start.z-6)<.05&&p.getVehicle()==horse&&!horse.isNoGravity(),"Mounted handoff dismounted player or left gravity lock");horse.discard();done(h,p);});
    }
    @GameTest(template="flight_arena",timeoutTicks=30)
    public static void mountedCollisionIncludesTheRidersHead(GameTestHelper h){
        var p=player(h);var horse=mount(h,p,true);for(int x=1;x<=4;x++)h.setBlock(x,4,6,Blocks.STONE);var start=horse.getZ();equip(p,dash("rider_ceiling"));cast(p,-1);
        h.runAfterDelay(12,()->{h.assertTrue(horse.getZ()<start+3.8&&!RpgServer.traveling(p)&&p.getVehicle()==horse,"Mount passed rider's head through ceiling");horse.discard();done(h,p);});
    }
    @GameTest(template="flight_arena",timeoutTicks=30)
    public static void passengerWithoutControlCannotSpendResourcesOnMovement(GameTestHelper h){
        var p=player(h);var horse=mount(h,p,false);var s=dash("uncontrolled_mount");s.cooldownTicks=100;equip(p,s);cast(p,-1);var c=RpgServer.get(p.server).character(p);
        h.assertTrue(c.resources.get("mana")==100&&!c.clock.recovery().containsKey(s.id)&&!horse.isNoGravity(),"Rejected mounted move committed gameplay");horse.discard();done(h,p);
    }
    @GameTest(template="flight_arena",timeoutTicks=40)
    public static void aChainedMovementCancelsTheOldArrivalAndFinishesTheNewOne(GameTestHelper h){
        var p=player(h);var first=dash("chain_first");first.effects.get(0).amount=12;first.effects.get(0).movement.speed=8;var arrived=new Effect();arrived.type=EffectType.BUFF;arrived.recipient=Recipient.CASTER;arrived.trigger=Trigger.ON_ARRIVE;arrived.source=0;arrived.key="old_arrival";arrived.duration=100;first.effects.add(arrived);equip(p,first);cast(p,-1);double[] start={0};
        h.runAfterDelay(4,()->{start[0]=p.getZ();var second=dash("chain_second");second.effects.get(0).amount=4;second.effects.get(0).movement.chain=true;equip(p,second);cast(p,-1);});
        h.runAfterDelay(13,()->{h.assertTrue(Math.abs(p.getZ()-start[0]-4)<.05&&!RpgServer.traveling(p),"Replacement movement did not complete");h.assertTrue(RpgServer.get(p.server).requirementContext(p,0).buffStacks("old_arrival")==0,"Cancelled movement fired arrival");done(h,p);});
    }
    @GameTest(template="flight_arena",timeoutTicks=30)
    public static void doubleTapForwardAndJumpUseServerOwnedStagesAndCosts(GameTestHelper h){
        var p=player(h);var r=RpgServer.get(p.server);var start=p.position();r.lightfoot(p,new RpgNetwork.Lightfoot(0,0,0));r.lightfoot(p,new RpgNetwork.Lightfoot(1,0,0));r.lightfoot(p,new RpgNetwork.Lightfoot(0,0,0));r.lightfoot(p,new RpgNetwork.Lightfoot(3,0,0));
        h.assertTrue(RpgServer.traveling(p)&&r.character(p).resources.get("stamina")==82,"Initial lightfoot did not use authored stage or cost");
        h.runAfterDelay(4,()->{r.lightfoot(p,new RpgNetwork.Lightfoot(3,0,0));h.assertTrue(r.character(p).resources.get("stamina")==60,"Second lightfoot stage did not replace travel and spend its own cost");});
        h.runAfterDelay(7,()->{h.assertTrue(p.getY()>start.y+1&&RpgServer.traveling(p),"Lightfoot stages did not rise continuously: position="+p.position()+", start="+start+", travel="+RpgServer.traveling(p));done(h,p);});
    }
    @GameTest(template="flight_arena",timeoutTicks=30)
    public static void lightfootCannotStartFromAJumpWithoutDoubleTap(GameTestHelper h){
        var p=player(h);var r=RpgServer.get(p.server);r.lightfoot(p,new RpgNetwork.Lightfoot(3,0,0));h.assertTrue(!RpgServer.traveling(p)&&r.character(p).resources.get("stamina")==100,"Jump request bypassed activation");done(h,p);
    }
    @GameTest(template="flight_arena",timeoutTicks=30)
    public static void mountedLightfootUsesTheConfiguredMountedStage(GameTestHelper h){
        var p=player(h);var horse=mount(h,p,true);var r=RpgServer.get(p.server);var start=horse.position();r.lightfoot(p,new RpgNetwork.Lightfoot(0,0,0));r.lightfoot(p,new RpgNetwork.Lightfoot(1,0,0));r.lightfoot(p,new RpgNetwork.Lightfoot(0,0,0));r.lightfoot(p,new RpgNetwork.Lightfoot(3,0,0));
        h.runAfterDelay(4,()->{h.assertTrue(horse.getY()>start.y+.5&&p.getVehicle()==horse&&r.character(p).resources.get("mounted_stamina")==82&&r.character(p).resources.get("stamina")==100,"Mounted lightfoot: position="+horse.position()+", start="+start+", rider="+p.getVehicle()+", stamina="+r.character(p).resources.get("stamina")+", travel="+RpgServer.traveling(p));horse.discard();done(h,p);});
    }
    @GameTest(template="flight_arena",timeoutTicks=35)
    public static void straightDashStepsFromPathToGrassWithoutLosingHorizontalSpeed(GameTestHelper h){
        var p=player(h);for(int x=0;x<18;x++)for(int z=0;z<18;z++)h.setBlock(x,1,z,z<5?Blocks.DIRT_PATH:Blocks.GRASS_BLOCK);
        var at=h.absoluteVec(new Vec3(2.5,1.9375,2.5));p.moveTo(at.x,at.y,at.z,0,0);var s=dash("path_step");s.effects.get(0).amount=9;equip(p,s);var start=p.position();cast(p,-1);double[] previous={start.z};
        for(int tick=2;tick<=11;tick++)h.runAfterDelay(tick,()->{h.assertTrue(Math.abs(p.getZ()-previous[0]-.8)<.015,"Grass edge changed constant horizontal speed: "+(p.getZ()-previous[0]));previous[0]=p.getZ();});
        h.runAfterDelay(15,()->{h.assertTrue(Math.abs(p.getZ()-start.z-9)<.02&&Math.abs(p.getY()-start.y-.0625)<.002&&!RpgServer.traveling(p),"Path-to-grass sweep stalled or retained wrong elevation: "+p.position());done(h,p);});
    }
    @GameTest(template="flight_arena",timeoutTicks=30)
    public static void dashStepsOntoASlabAndReturnsToGround(GameTestHelper h){
        var p=player(h);h.setBlock(2,2,5,Blocks.STONE_SLAB);var start=p.position();equip(p,dash("slab_step"));cast(p,-1);
        h.runAfterDelay(4,()->h.assertTrue(p.getY()>start.y+.49&&p.getZ()>start.z+2.3,"Supported dash did not step onto slab: "+p.position()+", start="+start));
        h.runAfterDelay(12,()->{h.assertTrue(Math.abs(p.getZ()-start.z-6)<.02&&Math.abs(p.getY()-start.y)<.002,"Slab traversal did not settle back onto ground");done(h,p);});
    }
    @GameTest(template="flight_arena",timeoutTicks=30)
    public static void stepAssistCannotClimbAFullWallOrPassLowCeilings(GameTestHelper h){
        var p=player(h);for(int x=1;x<5;x++){h.setBlock(x,2,5,Blocks.STONE);h.setBlock(x,3,5,Blocks.STONE);}var start=p.position();equip(p,dash("wall_step"));cast(p,-1);
        h.runAfterDelay(12,()->{h.assertTrue(p.getZ()<start.z+2.5&&p.getY()==start.y&&!RpgServer.traveling(p),"Step assist climbed an unwalkable wall");done(h,p);});
    }
    @GameTest(template="flight_arena",timeoutTicks=35)
    public static void stationaryCastAbsorbsStartupInertiaThenStillInterruptsMovement(GameTestHelper h){
        var p=player(h);var s=skill("cast_grace");s.targetMode=TargetMode.SELF;s.castMode=CastMode.CAST;s.castTicks=22;s.stationaryGraceTicks=6;s.effects.get(0).type=EffectType.BUFF;s.effects.get(0).key="grace_finished";s.effects.get(0).duration=100;equip(p,s);cast(p,-1);
        h.runAfterDelay(2,()->p.setPos(p.position().add(.4,0,0)));h.runAfterDelay(4,()->p.setPos(p.position().add(.2,0,0)));
        h.runAfterDelay(8,()->h.assertTrue(RpgServer.get(p.server).casting(p),"Residual movement interrupted during startup grace"));
        h.runAfterDelay(10,()->p.setPos(p.position().add(.3,0,0)));
        h.runAfterDelay(13,()->{var r=RpgServer.get(p.server);h.assertTrue(!r.casting(p)&&r.requirementContext(p,0).buffStacks("grace_finished")==0,"Movement after grace did not interrupt cast");done(h,p);});
    }
    @GameTest(template="flight_arena",timeoutTicks=30)
    public static void zeroGraceAndChannelsStillInterruptImmediately(GameTestHelper h){
        var p=player(h);var s=skill("channel_no_grace");s.targetMode=TargetMode.SELF;s.castMode=CastMode.CHANNEL;s.durationTicks=25;s.stationaryGraceTicks=20;s.effects.get(0).type=EffectType.BUFF;s.effects.get(0).key="channel_motion";s.effects.get(0).duration=1;equip(p,s);cast(p,-1);
        h.runAfterDelay(2,()->p.setPos(p.position().add(.3,0,0)));h.runAfterDelay(4,()->{h.assertTrue(!RpgServer.get(p.server).casting(p),"Standing channel incorrectly inherited cast startup grace");done(h,p);});
    }
    private static SkillDefinition glide(String name){var s=dash(name);s.costs.clear();var m=s.effects.get(0).movement;m.mode=TravelMode.GLIDE;m.ticks=100;m.speed=2;m.sinkSpeed=.4;m.turnRate=160;m.upkeepCost=8;m.requireForward=true;s.effects.get(0).amount=0;return s;}
    private static void forward(RpgServer r,ServerPlayer p,int action,float yaw){r.lightfoot(p,new RpgNetwork.Lightfoot(action,yaw,0));}
    private static void airborne(GameTestHelper h,ServerPlayer p){var at=h.absoluteVec(new Vec3(8.5,6,6.5));p.moveTo(at.x,at.y,at.z,0,0);p.setOnGround(false);}
    @GameTest(template="flight_arena",timeoutTicks=45)
    public static void sustainedGlideSteersChargesPerSecondAndEndsWhenForwardIsReleased(GameTestHelper h){
        var p=player(h);airborne(h,p);p.setNoGravity(false);var r=RpgServer.get(p.server);forward(r,p,0,179);equip(p,glide("continuous_glide"));cast(p,-1);var start=p.position();
        h.runAfterDelay(5,()->forward(r,p,2,-179));h.runAfterDelay(15,()->forward(r,p,2,-179));h.runAfterDelay(23,()->{
            h.assertTrue(RpgServer.traveling(p)&&p.getY()>start.y-.55&&p.getY()<start.y-.35,"Glide fell immediately or ignored authored sink rate");
            h.assertTrue(r.character(p).resources.get("stamina")==92,"Glide did not charge exactly one per-second upkeep");h.assertTrue(Math.abs(net.minecraft.util.Mth.wrapDegrees(p.getYRot()+179))<.1&&Math.abs(p.yHeadRot-p.yBodyRot)<.01,"Flight facing spun across camera wrap");
            forward(r,p,1,-179);h.assertTrue(!RpgServer.traveling(p)&&!p.isNoGravity(),"Forward release did not restore gravity and travel ownership");done(h,p);
        });
    }
    @GameTest(template="flight_arena",timeoutTicks=45)
    public static void glideStopsOnResourceExhaustionAndRejectsGroundedCastsWithoutCost(GameTestHelper h){
        var p=player(h);var r=RpgServer.get(p.server);var s=glide("exhausted_glide");s.costs.put("mana",10d);forward(r,p,0,0);equip(p,s);cast(p,-1);h.assertTrue(r.character(p).resources.get("mana")==100&&!RpgServer.traveling(p),"Grounded glide spent resources");airborne(h,p);p.setNoGravity(false);
        // Apply the insufficient balance when casting, after any idle second-boundary regeneration.
        h.runAfterDelay(3,()->{r.character(p).resources.put("stamina",1d);cast(p,-1);});
        h.runAfterDelay(10,()->forward(r,p,2,0));h.runAfterDelay(25,()->{h.assertTrue(!RpgServer.traveling(p)&&!p.isNoGravity()&&r.character(p).resources.get("stamina")>=1&&r.character(p).resources.get("stamina")<=13,"Unfunded glide: travel="+RpgServer.traveling(p)+", gravity="+p.isNoGravity()+", stamina="+r.character(p).resources.get("stamina"));done(h,p);});
    }
    @GameTest(template="flight_arena",timeoutTicks=45)
    public static void holdingForwardAfterTheLastLeapContinuesIntoTheBoundGlide(GameTestHelper h){
        var p=player(h);var r=RpgServer.get(p.server);var start=p.position();
        forward(r,p,0,0);forward(r,p,1,0);forward(r,p,0,0);forward(r,p,3,0);
        h.runAfterDelay(8,()->forward(r,p,2,0));h.runAfterDelay(16,()->{h.assertTrue(RpgServer.traveling(p)&&p.getY()>start.y+4.5,"Leap ended in a free fall instead of bound glide");forward(r,p,1,0);done(h,p);});
    }
    @GameTest(template="flight_arena",timeoutTicks=30)
    public static void mountedGlideStopsWhenRidingChanges(GameTestHelper h){
        var p=player(h);var horse=mount(h,p,true);var at=h.absoluteVec(new Vec3(8.5,6,6.5));horse.moveTo(at.x,at.y,at.z,0,0);horse.positionRider(p);horse.setOnGround(false);var r=RpgServer.get(p.server);forward(r,p,0,0);equip(p,glide("mount_glide"));cast(p,-1);
        h.runAfterDelay(4,()->{h.assertTrue(RpgServer.traveling(p)&&p.getVehicle()==horse,"Mounted glide did not move the carrier");p.stopRiding();});
        h.runAfterDelay(6,()->{h.assertTrue(!RpgServer.traveling(p)&&!horse.isNoGravity(),"Dismount left carrier under glide ownership");horse.discard();done(h,p);});
    }

    @GameTest(template="flight_arena",timeoutTicks=30)
    public static void anAuthoredGlideMayContinueWithoutHoldingForwardAndStillCancels(GameTestHelper h){
        var p=player(h);airborne(h,p);p.setNoGravity(false);var r=RpgServer.get(p.server);var s=glide("free_glide");s.effects.get(0).movement.requireForward=false;equip(p,s);cast(p,-1);
        h.runAfterDelay(3,()->forward(r,p,1,0));h.runAfterDelay(6,()->{h.assertTrue(RpgServer.traveling(p)&&p.isNoGravity(),"Authored no-forward glide was stopped by key release");r.cancel(p,"cancel fixture");h.assertTrue(!RpgServer.traveling(p)&&!p.isNoGravity(),"Cancel did not end independent glide");done(h,p);});
    }
    @GameTest(template="flight_arena",timeoutTicks=30)
    public static void glideLandingRestoresGravityWithoutPassingThroughGround(GameTestHelper h){
        var p=player(h);var at=h.absoluteVec(new Vec3(8.5,2.3,6.5));p.moveTo(at.x,at.y,at.z,0,0);p.setNoGravity(false);p.setOnGround(false);var s=glide("landing_glide");s.effects.get(0).movement.requireForward=false;s.effects.get(0).movement.sinkSpeed=1;equip(p,s);cast(p,-1);
        h.runAfterDelay(12,()->{h.assertTrue(!RpgServer.traveling(p)&&!p.isNoGravity()&&p.getY()>=at.y-.301,"Glide landing retained gravity lock or crossed floor");done(h,p);});
    }

    private static SkillDefinition mountSkill(String name,MountAction action){var s=skill(name);s.targetMode=TargetMode.SELF;var f=s.effects.get(0);f.type=EffectType.MOUNT;f.recipient=Recipient.CASTER;f.mount.action=action;return s;}
    @GameTest(template="flight_arena",timeoutTicks=30)
    public static void rpgSummonedMountIsInvulnerableToVanillaCreativeAndVoidDamage(GameTestHelper h){
        var p=player(h,true);var r=RpgServer.get(p.server);equip(p,mountSkill("immune_mount",MountAction.SUMMON));cast(p,-1);var horse=(LivingEntity)p.getVehicle();float hp=horse.getHealth();
        h.assertTrue(RpgMounts.protectedMount(horse)&&horse.isInvulnerable(),"Summoned mount did not enter protected state");
        horse.hurt(horse.damageSources().generic(),10);horse.hurt(horse.damageSources().onFire(),10);horse.hurt(horse.damageSources().fellOutOfWorld(),1000);
        p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);horse.hurt(horse.damageSources().playerAttack(p),1000);p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        p.stopRiding();horse.hurt(horse.damageSources().generic(),1000);
        h.assertTrue(horse.isAlive()&&horse.getHealth()==hp&&!r.inCombat(p),"Mount damage changed health, entered combat or lost protection after dismount");horse.discard();done(h,p);
    }
    @GameTest(template="flight_arena",timeoutTicks=30)
    public static void nearbyRpgMountProtectionPersistsWithoutCreatingSummonLifetime(GameTestHelper h){
        var p=player(h);var horse=h.spawnWithNoFreeWill(EntityType.HORSE,new Vec3(4.5,2,2.5));equip(p,mountSkill("adopt_mount",MountAction.NEARBY));cast(p,-1);
        h.assertTrue(p.getVehicle()==horse&&RpgMounts.protectedMount(horse)&&!horse.getPersistentData().hasUUID(RpgMounts.OWNER),"Nearby mount was not protected or was given summon ownership");
        var saved=horse.saveWithoutId(new net.minecraft.nbt.CompoundTag());var loaded=EntityType.HORSE.create(h.getLevel());loaded.load(saved);loaded.setInvulnerable(false);var r=RpgServer.get(p.server);r.mounts.track(loaded,r.now());
        h.assertTrue(RpgMounts.protectedMount(loaded)&&loaded.isInvulnerable()&&!loaded.isRemoved(),"Loaded nearby mount lost protection or was retired as an unknown summon");loaded.discard();horse.discard();done(h,p);
    }
    @GameTest(template="flight_arena",timeoutTicks=30)
    public static void ordinaryVanillaHorseKeepsItsNormalDamageAndNoRpgMarker(GameTestHelper h){
        var p=player(h);var horse=mount(h,p,true);float hp=horse.getHealth();horse.hurt(horse.damageSources().generic(),3);
        h.assertTrue(!RpgMounts.protectedMount(horse)&&!horse.isInvulnerable()&&horse.getHealth()<hp,"Unadopted vanilla horse became an invulnerable RPG mount");horse.discard();done(h,p);
    }
    @GameTest(template="flight_arena",timeoutTicks=30)
    public static void automaticEnemySelectionSkipsProtectedMount(GameTestHelper h){
        var p=player(h);var r=RpgServer.get(p.server);equip(p,mountSkill("auto_ignore_mount",MountAction.SUMMON));cast(p,-1);var horse=(LivingEntity)p.getVehicle();float hp=horse.getHealth();p.stopRiding();var at=h.absoluteVec(new Vec3(2.5,2,4.5));horse.moveTo(at.x,at.y,at.z,0,0);var target=dummy(h,2.5,2,7.5);
        h.runAfterDelay(3,()->{r.trainingReset(p);var s=skill("enemy_after_mount");s.range=10;equip(p,s);cast(p,-1);
            h.assertTrue(target.getHealth()<100&&horse.getHealth()==hp&&r.character(p).resources.get("mana")==90,"Automatic enemy selection failed: enemy="+target.getHealth()+", mount="+horse.getHealth()+"/"+hp+", mana="+r.character(p).resources.get("mana"));target.discard();horse.discard();done(h,p);});
    }
    @GameTest(template="flight_arena",timeoutTicks=30)
    public static void exhaustedLightfootIgnoresExtraInputAndLandingRestoresStages(GameTestHelper h)throws Exception{
        var p=player(h);var r=RpgServer.get(p.server);airborne(h,p);arm(r,p);
        var method=RpgServer.class.getDeclaredMethod("fighter",LivingEntity.class);method.setAccessible(true);var f=(Combatant)method.invoke(r,p);f.lightfoot.stage=r.rules.lightfoot.stages.size();f.lightfoot.lastJump=-100;
        double vigor=r.character(p).resources.get("stamina");var clocks=new java.util.HashMap<>(r.character(p).clock.recovery());forward(r,p,3,0);forward(r,p,3,0);
        h.assertTrue(f.lightfoot.stage==r.rules.lightfoot.stages.size()&&!RpgServer.traveling(p)&&r.character(p).resources.get("stamina")==vigor&&r.character(p).clock.recovery().equals(clocks),"Extra jump committed motion, stage, resource or cooldown");
        forward(r,p,1,0);var at=h.absoluteVec(new Vec3(2.5,2,2.5));p.moveTo(at.x,at.y,at.z,0,0);p.setOnGround(true);
        h.runAfterDelay(3,()->{h.assertTrue(f.lightfoot.stage==0,"Landing did not restore the lightfoot round");done(h,p);});
    }
    @GameTest(template="flight_arena",timeoutTicks=30)
    public static void summonSkillMountsASaddledOwnedHorseAndDismountClearsTheDerivedBuff(GameTestHelper h){
        var p=player(h);var r=RpgServer.get(p.server);equip(p,mountSkill("summon_horse",MountAction.SUMMON));cast(p,-1);var horse=p.getVehicle();
        h.assertTrue(horse instanceof net.minecraft.world.entity.animal.horse.Horse&&horse.getControllingPassenger()==p&&((net.minecraft.world.entity.animal.horse.Horse)horse).getOwnerUUID().equals(p.getUUID()),"Summon did not mount a controlled owned horse");
        h.assertTrue(r.requirementContext(p,0).buffStacks(RIDING_BUFF)==1&&r.character(p).resources.get("mana")==90,"Summon did not spend once or publish actual riding state");
        h.runAfterDelay(3,()->{equip(p,mountSkill("dismount_horse",MountAction.DISMOUNT));cast(p,-1);h.assertTrue(!p.isPassenger()&&r.requirementContext(p,0).buffStacks(RIDING_BUFF)==0,"Dismount left riding state");horse.discard();done(h,p);});
    }
    @GameTest(template="flight_arena",timeoutTicks=30)
    public static void unsupportedMountTypesAndOccupiedRideSpendNothing(GameTestHelper h){
        var p=player(h);var r=RpgServer.get(p.server);var s=mountSkill("invalid_mount",MountAction.SUMMON);s.effects.get(0).mount.entity="minecraft:cow";s.cooldownTicks=100;equip(p,s);cast(p,-1);
        h.assertTrue(!p.isPassenger()&&r.character(p).resources.get("mana")==100&&!r.character(p).clock.recovery().containsKey(s.id),"Unsupported mount committed resources or cooldown");
        var horse=mount(h,p,true);h.runAfterDelay(3,()->{equip(p,mountSkill("occupied_mount",MountAction.SUMMON));cast(p,-1);h.assertTrue(p.getVehicle()==horse&&r.character(p).resources.get("mana")==100,"Mounted summon displaced a rider or spent resources");horse.discard();done(h,p);});
    }
    @GameTest(template="flight_arena",timeoutTicks=30)
    public static void summoningChecksTheRidersHeadroomBeforeSpending(GameTestHelper h){
        var p=player(h);for(int x=1;x<=4;x++)for(int z=1;z<=4;z++)h.setBlock(x,4,z,Blocks.STONE);var r=RpgServer.get(p.server);equip(p,mountSkill("blocked_mount",MountAction.SUMMON));cast(p,-1);
        h.assertTrue(!p.isPassenger()&&r.character(p).resources.get("mana")==100,"Summoned through a rider-height ceiling");done(h,p);
    }
    @GameTest(template="flight_arena",timeoutTicks=30)
    public static void nearbyMountSkipsAnotherCharactersOwnedHorse(GameTestHelper h){
        var p=player(h);var foreign=h.spawnWithNoFreeWill(EntityType.HORSE,new Vec3(4.5,2,2.5));foreign.setTamed(true);foreign.setOwnerUUID(UUID.randomUUID());var mine=h.spawnWithNoFreeWill(EntityType.HORSE,new Vec3(6.5,2,2.5));mine.setTamed(true);mine.setOwnerUUID(p.getUUID());equip(p,mountSkill("nearby_owned",MountAction.NEARBY));cast(p,-1);
        h.assertTrue(p.getVehicle()==mine&&foreign.getPassengers().isEmpty(),"Nearby selection stole another character's mount");mine.discard();foreign.discard();done(h,p);
    }
    @GameTest(template="flight_arena",timeoutTicks=40)
    public static void summonedMountExpiresWithItsRiderAndRidingStateCleared(GameTestHelper h){
        var p=player(h);var s=mountSkill("expiring_mount",MountAction.SUMMON);s.effects.get(0).mount.lifetimeTicks=20;equip(p,s);cast(p,-1);var horse=p.getVehicle();h.assertTrue(horse!=null,"Expiration setup did not summon");
        h.runAfterDelay(23,()->{h.assertTrue(horse.isRemoved()&&!p.isPassenger()&&RpgServer.get(p.server).requirementContext(p,0).buffStacks(RIDING_BUFF)==0,"Expiration left a rider, entity or buff");done(h,p);});
    }
    @GameTest(template="flight_arena",timeoutTicks=30)
    public static void mountOwnershipAndExpirationSurviveWorldDataRoundTrip(GameTestHelper h){
        var p=player(h);var r=RpgServer.get(p.server);var s=mountSkill("saved_mount",MountAction.SUMMON);s.effects.get(0).mount.lifetimeTicks=20;equip(p,s);cast(p,-1);var horse=p.getVehicle();var restored=RpgMounts.load(r.mounts.save(new net.minecraft.nbt.CompoundTag()));restored.track(horse,r.now());h.assertTrue(!horse.isRemoved(),"Saved owner link was not restored");restored.tick(r.now()+21);h.assertTrue(horse.isRemoved()&&!p.isPassenger(),"Restored expiration did not retire the mount");done(h,p);
    }
    @GameTest(template="flight_arena",timeoutTicks=30)
    public static void resummoningRetiresThePreviousOwnedMount(GameTestHelper h){
        var p=player(h);var s=mountSkill("replacement_mount",MountAction.SUMMON);equip(p,s);cast(p,-1);var old=p.getVehicle();h.runAfterDelay(3,()->{p.stopRiding();var at=h.absoluteVec(new Vec3(8.5,2,8.5));p.moveTo(at.x,at.y,at.z,0,0);cast(p,-1);h.assertTrue(p.getVehicle()!=null&&p.getVehicle()!=old&&old.isRemoved(),"Repeated summon accumulated owned mounts");p.getVehicle().discard();done(h,p);});
    }
    @GameTest(template="flight_arena",timeoutTicks=30)
    public static void shiftDoesNothingOutsideTheArmedAirborneLightfootState(GameTestHelper h){
        var p=player(h);var r=RpgServer.get(p.server);forward(r,p,4,0);forward(r,p,0,0);forward(r,p,1,0);forward(r,p,0,0);forward(r,p,4,0);h.assertTrue(!RpgServer.traveling(p)&&r.character(p).resources.get("stamina")==100,"Shift bypassed activation or stage/air requirements");done(h,p);
    }
    @GameTest(template="flight_arena",timeoutTicks=40)
    public static void shiftClimbReplacesTheLeapAtConstantSpeedAndKeepsTheNextStage(GameTestHelper h){
        var p=player(h);var r=RpgServer.get(p.server);forward(r,p,0,0);forward(r,p,1,0);forward(r,p,0,0);forward(r,p,3,0);double[] y={0};
        h.runAfterDelay(4,()->{y[0]=p.getY();forward(r,p,4,0);h.assertTrue(r.character(p).resources.get("stamina")==62,"Shift did not cast the authored climb with its cost");});
        h.runAfterDelay(10,()->{h.assertTrue(p.getY()>y[0]+7,"Climb failed to rise continuously");forward(r,p,3,0);h.assertTrue(r.character(p).resources.get("stamina")==40,"Non-consuming branch advanced or lost the next space stage");r.cancel(p,"fixture complete");done(h,p);});
    }
    @GameTest(template="flight_arena",timeoutTicks=40)
    public static void airborneDoubleForwardRoutesToTheConfiguredSurge(GameTestHelper h){
        var p=player(h);var r=RpgServer.get(p.server);forward(r,p,0,0);forward(r,p,1,0);forward(r,p,0,0);forward(r,p,3,0);
        h.runAfterDelay(11,()->forward(r,p,1,0));h.runAfterDelay(12,()->forward(r,p,0,0));h.runAfterDelay(14,()->{forward(r,p,1,0);forward(r,p,0,0);h.assertTrue(RpgServer.traveling(p)&&r.character(p).resources.get("stamina")==67,"Airborne double W did not cast the authored branch");r.cancel(p,"fixture complete");done(h,p);});
    }
    @GameTest(template="flight_arena",timeoutTicks=30)
    public static void authoredBranchRangePriorityAndStageConsumptionAreHonored(GameTestHelper h){
        var p=player(h);var r=RpgServer.get(p.server);var s=skill("branch_marker");s.targetMode=TargetMode.SELF;var fx=s.effects.get(0);fx.type=EffectType.BUFF;fx.recipient=Recipient.CASTER;fx.key="branch_marker";fx.duration=100;equip(p,s);forward(r,p,0,0);forward(r,p,1,0);forward(r,p,0,0);forward(r,p,3,0);
        h.runAfterDelay(4,()->{var original=r.rules.lightfoot.branches;try{var miss=new LightfootRules.Branch();miss.fromStage=2;miss.toStage=2;miss.skill=s.id;var match=new LightfootRules.Branch();match.fromStage=1;match.toStage=1;match.skill=s.id;match.consumeStage=true;r.rules.lightfoot.branches=new ArrayList<>(List.of(miss,match));forward(r,p,4,0);h.assertTrue(r.requirementContext(p,0).buffStacks("branch_marker")==1&&r.character(p).resources.get("mana")==90,"Stage range or branch priority ignored");forward(r,p,3,0);h.assertTrue(r.character(p).resources.get("stamina")==66,"Consuming branch did not skip the next space stage");}finally{r.rules.lightfoot.branches=original;}r.cancel(p,"fixture complete");done(h,p);});
    }
    @GameTest(template="flight_arena",timeoutTicks=30)
    public static void mountedShiftUsesTheMountedBranchAndRetainsItsRider(GameTestHelper h){
        var p=player(h);var horse=mount(h,p,true);var r=RpgServer.get(p.server);forward(r,p,0,0);forward(r,p,1,0);forward(r,p,0,0);forward(r,p,3,0);double[] y={0};h.runAfterDelay(4,()->{y[0]=horse.getY();forward(r,p,4,0);h.assertTrue(p.getVehicle()==horse&&r.character(p).resources.get("mounted_stamina")==62&&r.character(p).resources.get("stamina")==100,"Mounted shift selected a foot branch or detached rider");});h.runAfterDelay(8,()->{h.assertTrue(horse.getY()>y[0]+4&&p.getVehicle()==horse,"Mounted climb did not move the whole carrier");r.cancel(p,"fixture complete");horse.discard();done(h,p);});
    }

    private static void arm(RpgServer r,ServerPlayer p){forward(r,p,0,0);forward(r,p,1,0);forward(r,p,0,0);}
    @GameTest(template="flight_arena",timeoutTicks=30)
    public static void emptyWalkingVigorDoesNotBlockMountedLightfoot(GameTestHelper h){
        var p=player(h);var horse=mount(h,p,true);var r=RpgServer.get(p.server);var c=r.character(p);c.resources.put("stamina",0d);arm(r,p);forward(r,p,3,0);
        h.assertTrue(c.resources.get("stamina")==0&&c.resources.get("mounted_stamina")==82&&RpgServer.traveling(p),"Mounted jump used walking vigor or was blocked by an empty walking pool");
        h.runAfterDelay(3,()->{h.assertTrue(p.getVehicle()==horse,"Mounted vigor cast detached the rider");r.cancel(p,"fixture complete");horse.discard();done(h,p);});
    }
    @GameTest(template="flight_arena",timeoutTicks=30)
    public static void emptyMountVigorCannotBorrowWalkingVigorOrCommitTheJump(GameTestHelper h){
        var p=player(h);var horse=mount(h,p,true);var r=RpgServer.get(p.server);var c=r.character(p);c.resources.put("stamina",73d);c.resources.put("mounted_stamina",0d);var recovery=c.clock.recovery();arm(r,p);forward(r,p,3,0);
        h.assertTrue(!RpgServer.traveling(p)&&c.resources.get("stamina")==73&&c.resources.get("mounted_stamina")==0&&c.clock.recovery().equals(recovery),"Rejected mounted jump borrowed walking vigor or committed gameplay");horse.discard();done(h,p);
    }
    @GameTest(template="flight_arena",timeoutTicks=30)
    public static void emptyMountVigorDoesNotBlockWalkingLightfoot(GameTestHelper h){
        var p=player(h);var r=RpgServer.get(p.server);var c=r.character(p);c.resources.put("mounted_stamina",0d);arm(r,p);forward(r,p,3,0);
        h.assertTrue(c.resources.get("stamina")==82&&c.resources.get("mounted_stamina")==0&&RpgServer.traveling(p),"Walking lightfoot used the mount pool");r.cancel(p,"fixture complete");done(h,p);
    }
    @GameTest(template="flight_arena",timeoutTicks=40)
    public static void mountedSprintBlocksOnlyMountRegenerationWhileWalkingVigorRecovers(GameTestHelper h){
        var p=player(h);var horse=mount(h,p,true);var r=RpgServer.get(p.server);var c=r.character(p);c.resources.put("stamina",20d);c.resources.put("mounted_stamina",80d);
        // FakePlayer has no client vehicle-movement packets to maintain the grounded flag.
        h.assertTrue(MovementSweep.supported(horse),"Sprint fixture is not standing on its floor");h.onEachTick(()->{if(!horse.isRemoved())horse.setOnGround(true);});arm(r,p);
        h.runAfterDelay(15,()->forward(r,p,2,0));h.runAfterDelay(25,()->{h.assertTrue(c.resources.get("mounted_stamina")==64&&c.resources.get("stamina")>=32,"Sprint costs or independent idle regeneration are incorrect: "+c.resources);forward(r,p,1,0);horse.discard();done(h,p);});
    }
    @GameTest(template="flight_arena",timeoutTicks=40)
    public static void mountedGlideUpkeepUsesOnlyTheIndependentMountPool(GameTestHelper h){
        var p=player(h);var horse=mount(h,p,true);var at=h.absoluteVec(new Vec3(8.5,6,6.5));horse.moveTo(at.x,at.y,at.z,0,0);horse.positionRider(p);horse.setOnGround(false);var r=RpgServer.get(p.server);var s=glide("mounted_vigor_upkeep");s.mountPolicy=MountPolicy.MOUNTED;s.effects.get(0).movement.upkeepResource="mounted_stamina";equip(p,s);r.character(p).resources.put("mounted_stamina",30d);forward(r,p,0,0);cast(p,-1);
        h.runAfterDelay(15,()->forward(r,p,2,0));h.runAfterDelay(25,()->{var c=r.character(p);h.assertTrue(RpgServer.traveling(p)&&p.getVehicle()==horse&&c.resources.get("mounted_stamina")==22&&c.resources.get("stamina")==100,"Mounted glide spent or regenerated the wrong pool: "+c.resources);r.cancel(p,"fixture complete");horse.discard();done(h,p);});
    }
    @GameTest(template="flight_arena",timeoutTicks=30)
    public static void ridingTransitionsPreserveBothPoolsAndOrdinarySkillsKeepTheirAuthoredCost(GameTestHelper h){
        var p=player(h);var horse=mount(h,p,true);var r=RpgServer.get(p.server);var c=r.character(p);c.resources.put("stamina",19d);c.resources.put("mounted_stamina",41d);p.stopRiding();r.transition(p);p.startRiding(horse,true);r.transition(p);
        h.assertTrue(c.resources.get("stamina")==19&&c.resources.get("mounted_stamina")==41,"Riding transition refilled or exchanged the pools");var s=skill("ordinary_cost_while_mounted");s.targetMode=TargetMode.SELF;s.costs.clear();s.costs.put("stamina",5d);s.effects.get(0).type=EffectType.BUFF;s.effects.get(0).recipient=Recipient.CASTER;s.effects.get(0).key="ordinary_vigor_cost";equip(p,s);cast(p,-1);
        h.assertTrue(c.resources.get("stamina")==14&&c.resources.get("mounted_stamina")==41,"Ordinary skill cost was redirected to the mount pool");horse.discard();done(h,p);
    }

}
