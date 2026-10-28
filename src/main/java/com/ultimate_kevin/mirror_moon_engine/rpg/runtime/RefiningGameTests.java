package com.ultimate_kevin.mirror_moon_engine.rpg.runtime;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.*;
import net.minecraftforge.gametest.*;
import java.util.*;
import static com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3EquipmentSlot.*;

/** Actual guarded material transactions; deterministic rolls remain server-side test injection only. */
@GameTestHolder("mirror_moon_equipment")
@PrefixGameTestTemplate(false)
public final class RefiningGameTests {
    private static ServerPlayer player(GameTestHelper h,String name)throws Exception{
        var p=new net.minecraftforge.common.util.FakePlayer(h.getLevel(),new com.mojang.authlib.GameProfile(UUID.randomUUID(),name));
        h.getLevel().addNewPlayer(p);var at=h.absolutePos(new net.minecraft.core.BlockPos(2,1,2));p.moveTo(at.getX()+.5,at.getY(),at.getZ()+.5,0,0);p.setNoGravity(true);p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        var r=RpgServer.get(p.server);r.trainingReset(p);var c=r.character(p);c.copper=100_000_000;c.cultivation=1_000_000;
        var bags=r.bags.initialize(p);bags.setItem(0,RpgNativeStone.create(24430,20));p.containerMenu=new RpgRefiningMenu(119,p.getInventory(),bags,PANTS);return p;
    }
    private static RpgNetwork.RefineMaterial material(ServerPlayer p,int address,int count){var stack=RpgServer.get(p.server).bags.get(p).getItem(address);return new RpgNetwork.RefineMaterial(address,count,stack.save(new CompoundTag()).hashCode());}
    private static RpgNetwork.RefineAttempt request(ServerPlayer p,Jx3EquipmentSlot slot,List<RpgNetwork.RefineMaterial> materials){return new RpgNetwork.RefineAttempt(p.containerMenu.containerId,slot,RpgServer.get(p.server).character(p).refining.revision,materials);}
    private static String snapshot(ServerPlayer p){var r=RpgServer.get(p.server);return SkillCodec.GSON.toJson(r.character(p))+r.bags.get(p).save()+p.containerMenu.getCarried().save(new CompoundTag());}
    private static void done(GameTestHelper h,ServerPlayer p){RpgServer.get(p.server).logout(p);p.discard();h.succeed();}

    @GameTest(template="test_arena",timeoutTicks=40,batch="refining_transactions")
    public static void actualSuccessConsumesExactlyTheChosenQuantityAndPreservesTheAuthoredSkill(GameTestHelper h)throws Exception{
        var p=player(h,"refine-success");var r=RpgServer.get(p.server);var c=r.character(p);var bag=r.bags.get(p);var oldSkills=List.copyOf(c.loadout);var source=bag.getItem(0).copy();
        var q=new Jx3RefiningMath(Jx3RefiningRules.bundled()).quote(PANTS,c.refining.progress(PANTS),List.of(new Jx3RefiningMath.Stone(8,1)),false);
        h.assertTrue(q.chance()==Jx3RefiningRules.PROBABILITY_SCALE,"Fixture did not supply guaranteed native success");
        var request=request(p,PANTS,List.of(material(p,0,1)));var result=RpgRefining.attempt(r,p,request);
        h.assertTrue(result.accepted()&&result.success()&&bag.getItem(0).getCount()==19&&ItemStack.isSameItemSameTags(source,bag.getItem(0)),"Actual refinement lost or changed its material identity");
        h.assertTrue(c.refining.progress(PANTS).equals(new Jx3RefiningRules.Progress(1,43900))&&c.refining.revision==1,"Native progress did not advance once");
        h.assertTrue(c.copper==100_000_000L-q.copper()&&c.cultivation==1_000_000L-q.training()&&c.refining.vigor==3000-q.vigor()&&c.loadout.equals(oldSkills),"Success costs or old skill bindings changed");
        String after=snapshot(p);h.assertTrue(!RpgRefining.attempt(r,p,request).accepted()&&after.equals(snapshot(p)),"Replayed confirmation charged or refined twice");done(h,p);
    }
    @GameTest(template="test_arena",timeoutTicks=40,batch="refining_transactions")
    public static void failedRollConsumesMaterialsButRetainsOldProgressVigorAndTraining(GameTestHelper h)throws Exception{
        var p=player(h,"refine-failure");var r=RpgServer.get(p.server);var c=r.character(p);var bag=r.bags.get(p);bag.setItem(0,RpgNativeStone.create(24423,2000));
        c.refining.replace(Jx3RefiningRules.bundled(),PANTS,0,new Jx3RefiningRules.Progress(6,27800));long vigor=c.refining.vigor,training=c.cultivation;
        var result=RpgRefining.attempt(r,p,request(p,PANTS,List.of(material(p,0,1))),()->Jx3RefiningRules.PROBABILITY_SCALE-1);
        h.assertTrue(result.accepted()&&!result.success()&&bag.getItem(0).getCount()==1999,"Failed original roll did not consume only the selected stone");
        h.assertTrue(c.refining.progress(PANTS).equals(new Jx3RefiningRules.Progress(6,27800))&&c.refining.revision==2&&c.refining.vigor==vigor&&c.cultivation==training,"Failed roll upgraded old quality, lowered a level or charged success-only resources");done(h,p);
    }
    @GameTest(template="test_arena",timeoutTicks=40,batch="refining_transactions")
    public static void malformedDuplicateUnavailableAndStaleSourcesNeverChangeTheCharacter(GameTestHelper h)throws Exception{
        var p=player(h,"refine-invalid");var r=RpgServer.get(p.server);var source=material(p,0,1);
        for(var materials:List.of(List.<RpgNetwork.RefineMaterial>of(),List.of(source,source),List.of(new RpgNetwork.RefineMaterial(-1,1,0)),List.of(new RpgNetwork.RefineMaterial(RpgBagStorage.address(1,0),1,0)),List.of(new RpgNetwork.RefineMaterial(0,21,source.fingerprint())),List.of(new RpgNetwork.RefineMaterial(0,1,source.fingerprint()+1)))){
            String before=snapshot(p);h.assertTrue(!RpgRefining.attempt(r,p,request(p,PANTS,materials)).accepted()&&before.equals(snapshot(p)),"Rejected source caused partial mutation");
        }
        r.bags.get(p).setItem(0,new ItemStack(Items.DIAMOND));String before=snapshot(p);h.assertTrue(!RpgRefining.attempt(r,p,request(p,PANTS,List.of(material(p,0,1)))).accepted()&&before.equals(snapshot(p)),"Minecraft materials were accepted as original stones");done(h,p);
    }
    @GameTest(template="test_arena",timeoutTicks=40,batch="refining_transactions")
    public static void insufficientResourcesCombatAndCursorRejectBeforeAnyDeduction(GameTestHelper h)throws Exception{
        var p=player(h,"refine-preflight");var r=RpgServer.get(p.server);var c=r.character(p);
        for(int condition=0;condition<5;condition++){
            c.copper=100_000_000;c.cultivation=1_000_000;c.refining.vigor=3000;c.combatUntil=0;p.containerMenu.setCarried(ItemStack.EMPTY);
            if(condition==0)c.copper=0;if(condition==1)c.cultivation=0;if(condition==2)c.refining.vigor=0;if(condition==3)c.combatUntil=r.now()+100;if(condition==4)p.containerMenu.setCarried(new ItemStack(Items.APPLE));
            var request=request(p,PANTS,List.of(material(p,0,1)));String before=snapshot(p);
            h.assertTrue(!RpgRefining.attempt(r,p,request).accepted()&&before.equals(snapshot(p)),"Invalid resource/combat/cursor state caused partial consumption");
        }done(h,p);
    }
    @GameTest(template="test_arena",timeoutTicks=40,batch="refining_transactions")
    public static void materialCapsCountUnitsAndMaximumOrForeignMenusCannotRefine(GameTestHelper h)throws Exception{
        var p=player(h,"refine-cap");var r=RpgServer.get(p.server);var c=r.character(p);r.bags.get(p).setItem(0,RpgNativeStone.create(24423,2000));
        String before=snapshot(p);h.assertTrue(!RpgRefining.attempt(r,p,request(p,PANTS,List.of(material(p,0,17)))).accepted()&&before.equals(snapshot(p)),"A single stack bypassed the16-unit cap");
        c.refining.replace(Jx3RefiningRules.bundled(),LEFT_RING,0,new Jx3RefiningRules.Progress(6,43900));before=snapshot(p);
        h.assertTrue(!RpgRefining.attempt(r,p,request(p,LEFT_RING,List.of(material(p,0,129)))).accepted()&&before.equals(snapshot(p)),"Expanded source exceeded128 units");
        c.refining.replace(Jx3RefiningRules.bundled(),PANTS,1,new Jx3RefiningRules.Progress(6,43900));before=snapshot(p);
        h.assertTrue(!RpgRefining.attempt(r,p,request(p,PANTS,List.of(material(p,0,1)))).accepted()&&before.equals(snapshot(p)),"Maximum-level slot consumed more materials");
        p.containerMenu=new RpgBagMenu(120,p.getInventory(),r.bags.get(p));before=snapshot(p);
        h.assertTrue(!RpgRefining.attempt(r,p,request(p,RIGHT_RING,List.of(material(p,0,1)))).accepted()&&before.equals(snapshot(p)),"An ordinary bag was accepted as a refinement session");done(h,p);
    }
    private static String worn(ServerPlayer p){var result=new StringBuilder();for(var slot:Jx3EquipmentSlot.values())result.append(RpgEquipmentSets.get(p,slot).save(new CompoundTag()));return result.toString();}
    private static RpgNetwork.RefineExtract extraction(ServerPlayer p,Jx3EquipmentSlot slot){return new RpgNetwork.RefineExtract(p.containerMenu.containerId,slot,RpgServer.get(p.server).character(p).refining.revision);}
    @GameTest(template="test_arena",timeoutTicks=40,batch="refining_transactions")
    public static void extractionReturnsOriginalBoundStonesAndRejectsReplayWithoutTouchingSkillsOrWornItems(GameTestHelper h)throws Exception{
        var p=player(h,"extract-success");var r=RpgServer.get(p.server);var c=r.character(p);var rules=Jx3RefiningRules.bundled();
        c.refining.replace(rules,MELEE_WEAPON,0,new Jx3RefiningRules.Progress(8,43900));
        var quote=new Jx3ExtractionMath(rules).quote(BIG_SWORD,c.refining.progress(BIG_SWORD),false);
        String worn=worn(p);var skills=List.copyOf(c.loadout);long vigor=c.refining.vigor,training=c.cultivation;
        var request=extraction(p,BIG_SWORD);var result=RpgRefining.extract(r,p,request);
        h.assertTrue(result.accepted()&&c.refining.progress(MELEE_WEAPON).level()==0&&c.refining.progress(BIG_SWORD).level()==0&&c.refining.revision==2,"Shared native weapon refinement was not cleared exactly once");
        for(var material:quote.materials()){
            int count=0;for(int address:RpgBagStorage.itemAddresses()){var stack=r.bags.get(p).getItem(address);var item=RpgNativeStone.materialDefinition(stack);if(item!=null&&item.id()==material.id())count+=stack.getCount();}
            h.assertTrue(count==material.count(),"Extraction returned a different original material or amount");
        }
        h.assertTrue(c.copper==100_000_000L-quote.copper()&&c.refining.vigor==vigor&&c.cultivation==training&&c.loadout.equals(skills)&&worn(p).equals(worn),"Extraction altered success-only resources, worn equipment or skill bindings");
        String after=snapshot(p);h.assertTrue(!RpgRefining.extract(r,p,request).accepted()&&snapshot(p).equals(after),"Duplicate extraction granted more materials");done(h,p);
    }
    @GameTest(template="test_arena",timeoutTicks=40,batch="refining_transactions")
    public static void extractionCapacityFailureRollsBackEvenWhenTheFirstMaterialFitsAnExistingStack(GameTestHelper h)throws Exception{
        var p=player(h,"extract-space");var r=RpgServer.get(p.server);var c=r.character(p);var bags=r.bags.get(p);
        c.refining.replace(Jx3RefiningRules.bundled(),MELEE_WEAPON,0,new Jx3RefiningRules.Progress(1,43900));
        for(int address:RpgBagStorage.itemAddresses())if(bags.enabled(address))bags.setItem(address,new ItemStack(Items.DIRT,64));
        bags.setItem(0,RpgNativeStone.create(24442,1998));String before=snapshot(p);
        h.assertTrue(!RpgRefining.extract(r,p,extraction(p,MELEE_WEAPON)).accepted()&&snapshot(p).equals(before),"Partial return survived a later capacity failure");done(h,p);
    }
    @GameTest(template="test_arena",timeoutTicks=40,batch="refining_transactions")
    public static void extractionUsesSavedSeasonQualityAndKeepsTheOtherRingIndependent(GameTestHelper h)throws Exception{
        var p=player(h,"extract-old");var r=RpgServer.get(p.server);var c=r.character(p);var rules=Jx3RefiningRules.bundled();
        c.refining.replace(rules,LEFT_RING,0,new Jx3RefiningRules.Progress(3,22000));c.refining.replace(rules,RIGHT_RING,1,new Jx3RefiningRules.Progress(6,43900));
        h.assertTrue(rules.effectiveLevel(LEFT_RING,c.refining.progress(LEFT_RING))==0,"Expected old season fixture");
        h.assertTrue(RpgRefining.extract(r,p,extraction(p,LEFT_RING)).accepted()&&c.refining.progress(LEFT_RING).level()==0&&c.refining.progress(RIGHT_RING).equals(new Jx3RefiningRules.Progress(6,43900)),"Old progress was rejected or the other ring changed");done(h,p);
    }
    @GameTest(template="test_arena",timeoutTicks=40,batch="refining_transactions")
    public static void extractionRejectsCombatCursorPoorEmptyAndForeignSessionsBeforeMutation(GameTestHelper h)throws Exception{
        var p=player(h,"extract-guards");var r=RpgServer.get(p.server);var c=r.character(p);
        c.refining.replace(Jx3RefiningRules.bundled(),PANTS,0,new Jx3RefiningRules.Progress(1,43900));
        for(int condition=0;condition<6;condition++){
            c.copper=100_000_000;c.combatUntil=0;p.containerMenu.setCarried(ItemStack.EMPTY);p.inventoryMenu.setCarried(ItemStack.EMPTY);
            var request=extraction(p,PANTS);
            if(condition==0)c.copper=0;if(condition==1)c.combatUntil=r.now()+100;
            if(condition==2)p.containerMenu.setCarried(new ItemStack(Items.APPLE));if(condition==3)p.inventoryMenu.setCarried(new ItemStack(Items.APPLE));
            if(condition==4)request=extraction(p,CHEST);if(condition==5)p.containerMenu=new RpgBagMenu(120,p.getInventory(),r.bags.get(p));
            String before=snapshot(p);h.assertTrue(!RpgRefining.extract(r,p,request).accepted()&&snapshot(p).equals(before),"Rejected extraction mutated state");
        }done(h,p);
    }
    @GameTest(template="test_arena",timeoutTicks=40,batch="refining_transactions")
    public static void faultyExtractionMaterialRetainsOriginalNameAndCannotBeUsedAsARefiningStone(GameTestHelper h)throws Exception{
        var p=player(h,"extract-faulty");var r=RpgServer.get(p.server);var stack=RpgNativeStone.create(6413,200);
        h.assertTrue(RpgNativeStone.definition(stack)==null&&RpgNativeStone.materialDefinition(stack).genre()==3&&stack.getMaxStackSize()==200&&stack.getHoverName().getString().equals("破损的五行石")&&RpgNativeStone.icon(stack)==2311,"Faulty material lost its original identity or became refinable");
        r.bags.get(p).setItem(0,stack);String before=snapshot(p);
        h.assertTrue(!RpgRefining.attempt(r,p,request(p,PANTS,List.of(material(p,0,1)))).accepted()&&snapshot(p).equals(before),"Faulty diamond was consumed as a refining stone");done(h,p);
    }
    private static RpgNetwork.SocketAttempt socketRequest(ServerPlayer p,Jx3EquipmentSlot slot,int... holes){
        var result=new ArrayList<RpgNetwork.SocketMaterial>();int fingerprint=RpgServer.get(p.server).bags.get(p).getItem(0).save(new CompoundTag()).hashCode();
        for(int hole:holes)result.add(new RpgNetwork.SocketMaterial(hole,0,fingerprint));
        return new RpgNetwork.SocketAttempt(p.containerMenu.containerId,slot,RpgServer.get(p.server).character(p).sockets.revision,result);
    }
    @GameTest(template="test_arena",timeoutTicks=40,batch="socket_transactions")
    public static void socketBatchConsumesThreeUnitsOnceAndRejectsReplay(GameTestHelper h)throws Exception{
        var p=player(h,"socket-batch");var r=RpgServer.get(p.server);var c=r.character(p);String worn=worn(p);var skills=List.copyOf(c.loadout);
        long copper=c.copper,training=c.cultivation,vigor=c.refining.vigor;var request=socketRequest(p,BIG_SWORD,0,1,2);
        h.assertTrue(RpgSocketing.attempt(r,p,request).accepted(),"Actual three-hole socket transaction failed");
        h.assertTrue(r.bags.get(p).getItem(0).getCount()==17&&c.sockets.revision==1,"Socket batch consumed a wrong quantity or incremented more than once");
        for(int hole=0;hole<3;hole++)h.assertTrue(c.sockets.progress(MELEE_WEAPON,hole).equals(new Jx3SocketState.Progress(6218,43900)),"Source enchant identity or shared sword progress changed");
        h.assertTrue(c.copper==copper&&c.cultivation==training&&c.refining.vigor==vigor&&c.loadout.equals(skills)&&worn(p).equals(worn),"Socketing charged unrelated resources or moved equipment/skills");
        String after=snapshot(p);h.assertTrue(!RpgSocketing.attempt(r,p,request).accepted()&&snapshot(p).equals(after),"Socket replay consumed or changed progress twice");done(h,p);
    }
    @GameTest(template="test_arena",timeoutTicks=40,batch="socket_transactions")
    public static void socketInvalidHolesSourcesAndInsufficientSharedStackNeverPartiallyCommit(GameTestHelper h)throws Exception{
        var p=player(h,"socket-invalid");var r=RpgServer.get(p.server);var bag=r.bags.get(p);bag.setItem(0,RpgNativeStone.create(24442,1));
        for(var holes:List.of(new int[]{0,1},new int[]{0,0},new int[]{-1},new int[]{3},new int[]{})){
            String before=snapshot(p);h.assertTrue(!RpgSocketing.attempt(r,p,socketRequest(p,MELEE_WEAPON,holes)).accepted()&&snapshot(p).equals(before),"Invalid socket batch partially committed");
        }
        for(var slot:List.of(LEFT_RING,RIGHT_RING,ARROW)){
            String before=snapshot(p);h.assertTrue(!RpgSocketing.attempt(r,p,socketRequest(p,slot,0)).accepted()&&snapshot(p).equals(before),"Unsupported native socket consumed a stone");
        }
        var request=socketRequest(p,CHEST,0);bag.setItem(0,RpgNativeStone.create(24443,1));String before=snapshot(p);
        h.assertTrue(!RpgSocketing.attempt(r,p,request).accepted()&&snapshot(p).equals(before),"Stale source fingerprint was accepted");
        bag.setItem(0,RpgNativeStone.create(6413,1));before=snapshot(p);
        h.assertTrue(!RpgSocketing.attempt(r,p,socketRequest(p,CHEST,0)).accepted()&&snapshot(p).equals(before),"Damaged five-element stone was mounted");done(h,p);
    }
    @GameTest(template="test_arena",timeoutTicks=40,batch="socket_transactions")
    public static void socketCombatCursorAndForeignMenuRejectWithoutMutation(GameTestHelper h)throws Exception{
        var p=player(h,"socket-guards");var r=RpgServer.get(p.server);var c=r.character(p);
        for(int condition=0;condition<4;condition++){
            c.combatUntil=0;p.containerMenu.setCarried(ItemStack.EMPTY);p.inventoryMenu.setCarried(ItemStack.EMPTY);var request=socketRequest(p,CHEST,0);
            if(condition==0)c.combatUntil=r.now()+100;if(condition==1)p.containerMenu.setCarried(new ItemStack(Items.APPLE));
            if(condition==2)p.inventoryMenu.setCarried(new ItemStack(Items.APPLE));if(condition==3)p.containerMenu=new RpgBagMenu(120,p.getInventory(),r.bags.get(p));
            String before=snapshot(p);h.assertTrue(!RpgSocketing.attempt(r,p,request).accepted()&&snapshot(p).equals(before),"Socket guard allowed partial consumption");
        }done(h,p);
    }
    @GameTest(template="test_arena",timeoutTicks=40,batch="socket_transactions")
    public static void socketOldSeasonCanRenewLowerButCurrentSeasonCannotDowngrade(GameTestHelper h)throws Exception{
        var p=player(h,"socket-renew");var r=RpgServer.get(p.server);var c=r.character(p);var rules=Jx3RefiningRules.bundled();r.bags.get(p).setItem(0,RpgNativeStone.create(24442,3));
        c.sockets.replace(rules,CHEST,0,0,new Jx3SocketState.Progress(6223,43900));String before=snapshot(p);
        h.assertTrue(!RpgSocketing.attempt(r,p,socketRequest(p,CHEST,0)).accepted()&&snapshot(p).equals(before),"Current socket was downgraded");
        c.sockets.replace(rules,CHEST,0,1,new Jx3SocketState.Progress(6223,0));
        h.assertTrue(RpgSocketing.attempt(r,p,socketRequest(p,CHEST,0)).accepted()&&c.sockets.progress(CHEST,0).equals(new Jx3SocketState.Progress(6210,43900))&&r.bags.get(p).getItem(0).getCount()==2,"Legacy zero-quality socket did not renew using one source unit");done(h,p);
    }
    @GameTest(template="test_arena",timeoutTicks=40,batch="socket_transactions")
    public static void savedSocketProgressIsPrivateAndRefinementExtractionDoesNotRemoveIt(GameTestHelper h)throws Exception{
        var p=player(h,"socket-save");var r=RpgServer.get(p.server);var c=r.character(p);var rules=Jx3RefiningRules.bundled();
        h.assertTrue(RpgSocketing.attempt(r,p,socketRequest(p,CHEST,0,1)).accepted(),"Socket fixture failed");var data=new PlayerProgress();
        data.character(p.getUUID(),r.rules).sockets=c.sockets;var restored=PlayerProgress.load(data.save(new CompoundTag()));
        h.assertTrue(restored.character(p.getUUID(),r.rules).sockets.snapshot().equals(c.sockets.snapshot())&&restored.character(UUID.randomUUID(),r.rules).sockets.slots.isEmpty(),"Actual character saved data lost or leaked socket progress");
        c.refining.replace(rules,CHEST,c.refining.revision,new Jx3RefiningRules.Progress(1,43900));var sockets=c.sockets.snapshot();
        h.assertTrue(RpgRefining.extract(r,p,extraction(p,CHEST)).accepted()&&c.sockets.snapshot().equals(sockets),"Refinement extraction also removed native mounted stones");done(h,p);
    }
    @GameTest(template="test_arena",timeoutTicks=40,batch="socket_transactions")
    public static void coloredMaterialsCannotBeConsumedAsOrdinaryRefiningOrSocketStones(GameTestHelper h)throws Exception{
        var p=player(h,"colored-guards");var r=RpgServer.get(p.server);var bag=r.bags.get(p);
        for(int id:new int[]{8853,12001,75298}){
            var item=RpgNativeStone.create(id,1);item.getOrCreateTag().putString("source_owner",p.getUUID().toString());bag.setItem(0,item);
            String before=snapshot(p);
            h.assertTrue(!RpgRefining.attempt(r,p,request(p,PANTS,List.of(material(p,0,1)))).accepted()&&snapshot(p).equals(before),"Colored material was consumed as an ordinary refinement stone");
            h.assertTrue(!RpgSocketing.attempt(r,p,socketRequest(p,CHEST,0)).accepted()&&snapshot(p).equals(before),"Colored material was consumed in an ordinary socket");
        }done(h,p);
    }
    @GameTest(template="test_arena",timeoutTicks=40,batch="socket_transactions")
    public static void coloredMaterialLimitsAndIdentitySurviveTheActualWireAndBagSave(GameTestHelper h)throws Exception{
        var p=player(h,"colored-wire");var r=RpgServer.get(p.server);var bag=r.bags.get(p);
        for(int id:new int[]{8853,12001,12003,12005,75298}){
            var definition=Jx3ColoredStoneCatalog.bundled().find(id);var original=RpgNativeStone.create(id,definition.maximumStack());
            original.getOrCreateTag().putString("source_owner",p.getUUID().toString());bag.setItem(0,original.copy());
            var buffer=new net.minecraft.network.FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
            try{buffer.writeItem(original);var restored=buffer.readItem();h.assertTrue(ItemStack.matches(original,restored)&&restored.getMaxStackSize()==definition.maximumStack(),"Colored material wire clamped its count or changed its identity");}finally{buffer.release();}
            h.assertTrue(ItemStack.matches(original,RpgBagStorage.load(bag.save()).getItem(0)),"Colored material save lost count or full NBT");
        }done(h,p);
    }
    @GameTest(template="test_arena",timeoutTicks=40,batch="socket_transactions")
    public static void coloredMountConsumesOneSourceUnitAndOverwritesOnlyTheChosenPlan(GameTestHelper h)throws Exception{
        var p=player(h,"colored-mount");var r=RpgServer.get(p.server);var c=r.character(p);var bag=r.bags.get(p);bag.setItem(0,RpgNativeStone.create(75298,6));bag.getItem(0).getOrCreateTag().putString("source_owner",p.getUUID().toString());
        long copper=c.copper,vigor=c.refining.vigor,training=c.cultivation;var skills=List.copyOf(c.loadout);var sockets=c.sockets.snapshot();
        for(int plan=1;plan<=4;plan++){
            var request=new RpgNetwork.ColoredMount(p.containerMenu.containerId,c.coloredStones.revision,plan,0,bag.getItem(0).save(new CompoundTag()).hashCode());
            h.assertTrue(RpgColoredStones.mount(r,p,request).accepted()&&bag.getItem(0).getCount()==6-plan&&c.coloredStones.progress(plan).equals(new Jx3SocketState.Progress(15777,43900)),"Colored mounting consumed a different amount or stored a wrong enchant/season");
            String after=snapshot(p);h.assertTrue(!RpgColoredStones.mount(r,p,request).accepted()&&snapshot(p).equals(after),"Replayed colored mount consumed twice");
        }
        bag.setItem(1,RpgNativeStone.create(12001,1));var other=c.coloredStones.progress(2);
        h.assertTrue(RpgColoredStones.mount(r,p,new RpgNetwork.ColoredMount(p.containerMenu.containerId,c.coloredStones.revision,1,1,bag.getItem(1).save(new CompoundTag()).hashCode())).accepted()&&bag.getItem(1).isEmpty()&&c.coloredStones.progress(2).equals(other),"Replacing one colored plan changed another plan");
        h.assertTrue(c.copper==copper&&c.cultivation==training&&c.refining.vigor==vigor&&c.sockets.snapshot().equals(sockets)&&c.loadout.equals(skills),"Colored mounting charged unrelated resources or changed old skills");
        var data=new PlayerProgress();data.character(p.getUUID(),r.rules).coloredStones=c.coloredStones;var restored=PlayerProgress.load(data.save(new CompoundTag()));h.assertTrue(restored.character(p.getUUID(),r.rules).coloredStones.snapshot().equals(c.coloredStones.snapshot()),"Colored plan saved data did not survive reload");done(h,p);
    }
    @GameTest(template="test_arena",timeoutTicks=40,batch="socket_transactions")
    public static void coloredGuardsRejectChangedNbtCombatCursorsAndWrongMaterialsBeforeConsumption(GameTestHelper h)throws Exception{
        var p=player(h,"colored-guards2");var r=RpgServer.get(p.server);var c=r.character(p);var bag=r.bags.get(p);
        for(int condition=0;condition<7;condition++){
            bag.setItem(0,RpgNativeStone.create(condition==0?24447:75298,2));c.combatUntil=0;p.containerMenu.setCarried(ItemStack.EMPTY);p.inventoryMenu.setCarried(ItemStack.EMPTY);
            var request=new RpgNetwork.ColoredMount(p.containerMenu.containerId,c.coloredStones.revision,condition==1?5:1,0,bag.getItem(0).save(new CompoundTag()).hashCode());
            if(condition==2)bag.getItem(0).getOrCreateTag().putString("changed","after-dialog");if(condition==3)c.combatUntil=r.now()+100;
            if(condition==4)p.containerMenu.setCarried(new ItemStack(Items.APPLE));if(condition==5)p.inventoryMenu.setCarried(new ItemStack(Items.APPLE));
            if(condition==6)request=new RpgNetwork.ColoredMount(p.containerMenu.containerId+1,c.coloredStones.revision,1,0,request.fingerprint());
            String before=snapshot(p);h.assertTrue(!RpgColoredStones.mount(r,p,request).accepted()&&snapshot(p).equals(before),"Rejected colored mount partially mutated state");
        }done(h,p);
    }
    @GameTest(template="test_arena",timeoutTicks=40,batch="socket_transactions")
    public static void coloredWeaponBindingChecksOwnershipAndPersistsAfterThePhysicalWeaponLeaves(GameTestHelper h)throws Exception{
        var p=player(h,"colored-bind");var r=RpgServer.get(p.server);var c=r.character(p);var bag=r.bags.get(p);c.coloredStones.mount(1,0,Jx3ColoredStoneRules.prepare(75298));bag.setItem(0,RpgNativeEquipment.create(6,367));
        int fingerprint=bag.getItem(0).save(new CompoundTag()).hashCode();var request=new RpgNetwork.ColoredBind(p.containerMenu.containerId,c.coloredStones.revision,1,6,613,1,0,fingerprint,MELEE_WEAPON);String before=snapshot(p);
        h.assertTrue(!RpgColoredStones.bind(r,p,request).accepted()&&snapshot(p).equals(before),"Binding trusted a source definition different from the owned weapon");
        request=new RpgNetwork.ColoredBind(p.containerMenu.containerId,c.coloredStones.revision,1,6,367,1,0,fingerprint,MELEE_WEAPON);
        h.assertTrue(RpgColoredStones.bind(r,p,request).accepted()&&bag.getItem(0).getCount()==1,"Valid binding consumed or rejected the actual weapon");before=snapshot(p);
        h.assertTrue(!RpgColoredStones.bind(r,p,request).accepted()&&snapshot(p).equals(before),"Replayed binding changed revision");
        bag.setItem(0,ItemStack.EMPTY);h.assertTrue(RpgColoredStones.bind(r,p,new RpgNetwork.ColoredBind(p.containerMenu.containerId,c.coloredStones.revision,1,6,367,0,-2,0,MELEE_WEAPON)).accepted(),"Saved binding could not be disabled after moving the weapon");
        h.assertTrue(RpgColoredStones.bind(r,p,new RpgNetwork.ColoredBind(p.containerMenu.containerId,c.coloredStones.revision,1,0,0,0,-2,0,MELEE_WEAPON)).accepted()&&c.coloredStones.binding(1)==null,"Binding deletion lost its saved state");done(h,p);
    }
    private static void coloredEquipment(ServerPlayer p)throws Exception{
        var r=RpgServer.get(p.server);var c=r.character(p);c.role="藏剑";c.stats.level=130;c.stats.maxHealthBonus=10000;
        RpgEquipmentSets.set(p,MELEE_WEAPON,RpgNativeEquipment.create(6,367));RpgEquipmentSets.set(p,BIG_SWORD,RpgNativeEquipment.create(6,613));
        RpgEquipmentSets.set(p,CHEST,RpgNativeEquipment.create(7,425));RpgEquipmentSets.set(p,PANTS,RpgNativeEquipment.create(7,111020));RpgEquipmentSets.set(p,BANGLE,RpgNativeEquipment.create(7,144));
        var rules=Jx3SocketRules.bundled();var refining=Jx3RefiningRules.bundled();
        for(var position:List.of(CHEST,PANTS,BANGLE))for(var hole:refining.box(position).gems())if(RpgNativeEquipment.definition(RpgEquipmentSets.get(p,position)).integer("DiamondAttributeID"+(hole.position()+1))>0)
            c.sockets.replace(refining,position,hole.position(),c.sockets.revision,rules.prepare(position,hole.position(),Jx3SocketState.EMPTY,24443));
        r.bags.get(p).setItem(0,RpgNativeStone.create(15241,3));r.syncProgress(p);
    }
    private static RpgNetwork.ColoredBindHeld holdWeapon(ServerPlayer p,int id,int address)throws Exception{
        var r=RpgServer.get(p.server);var item=RpgNativeEquipment.create(6,id);item.setDamageValue(0);
        r.bags.get(p).setItem(address,ItemStack.EMPTY);p.containerMenu.setCarried(item);
        return new RpgNetwork.ColoredBindHeld(p.containerMenu.containerId,r.character(p).coloredStones.revision,2,address,item.save(new CompoundTag()).hashCode());
    }
    @GameTest(template="test_arena",timeoutTicks=40,batch="socket_transactions")
    public static void heldWeaponBindingReturnsTheExactWeaponOnceAndPreservesPlansSkillsAndResources(GameTestHelper h)throws Exception{
        var p=player(h,"colored-hand");var r=RpgServer.get(p.server);var c=r.character(p);c.coloredStones.mount(1,0,Jx3ColoredStoneRules.prepare(15241));
        var request=holdWeapon(p,613,RpgBagStorage.address(0,29));var item=p.containerMenu.getCarried().save(new CompoundTag());
        var plans=Map.copyOf(c.coloredStones.slots);var skills=List.copyOf(c.loadout);long copper=c.copper,training=c.cultivation;var slots=c.sockets.snapshot();
        h.assertTrue(RpgColoredStones.bindHeld(r,p,request).accepted(),"Real held weapon binding was rejected");
        h.assertTrue(p.containerMenu.getCarried().isEmpty()&&r.bags.get(p).getItem(request.address()).save(new CompoundTag()).equals(item),"Held weapon was consumed, duplicated or returned to the wrong stable bag address");
        h.assertTrue(new Jx3ColoredStoneState.Binding(6,613,0).equals(c.coloredStones.binding(2))&&c.coloredStones.revision==2,"Binding enabled a plan or advanced more than once");
        h.assertTrue(c.coloredStones.slots.equals(plans)&&c.loadout.equals(skills)&&c.copper==copper&&c.cultivation==training&&c.sockets.snapshot().equals(slots),"AppendWeapon changed mounted plans, old skills or resources");
        String after=snapshot(p);h.assertTrue(!RpgColoredStones.bindHeld(r,p,request).accepted()&&snapshot(p).equals(after),"Held request replay duplicated a weapon");done(h,p);
    }
    @GameTest(template="test_arena",timeoutTicks=40,batch="socket_transactions")
    public static void heldWeaponBindingRejectsChangedSlotsNbtMenusCombatAndRevisionsWithoutPartialMutation(GameTestHelper h)throws Exception{
        var p=player(h,"colored-hand-guard");var r=RpgServer.get(p.server);var c=r.character(p);var bag=r.bags.get(p);
        for(int condition=0;condition<8;condition++){
            c.combatUntil=0;p.inventoryMenu.setCarried(ItemStack.EMPTY);var request=holdWeapon(p,613,0);
            if(condition==0)bag.setItem(0,new ItemStack(Items.APPLE));
            if(condition==1)p.containerMenu.getCarried().getOrCreateTag().putInt("changed",1);
            if(condition==2)c.combatUntil=r.now()+100;
            if(condition==3)request=new RpgNetwork.ColoredBindHeld(request.menu()+1,request.revision(),2,0,request.fingerprint());
            if(condition==4)request=new RpgNetwork.ColoredBindHeld(request.menu(),request.revision()+1,2,0,request.fingerprint());
            if(condition==5)request=new RpgNetwork.ColoredBindHeld(request.menu(),request.revision(),7,0,request.fingerprint());
            if(condition==6)request=new RpgNetwork.ColoredBindHeld(request.menu(),request.revision(),2,RpgBagStorage.address(1,0),request.fingerprint());
            if(condition==7)p.inventoryMenu.setCarried(new ItemStack(Items.APPLE));
            String before=snapshot(p);h.assertTrue(!RpgColoredStones.bindHeld(r,p,request).accepted()&&snapshot(p).equals(before),"Rejected held binding partially moved its item or changed state");
        }done(h,p);
    }
    @GameTest(template="test_arena",timeoutTicks=40,batch="socket_transactions")
    public static void heldWeaponBindingRejectsNonWeaponsStacksAndDuplicateBindings(GameTestHelper h)throws Exception{
        var p=player(h,"colored-hand-types");var r=RpgServer.get(p.server);var c=r.character(p);
        for(int condition=0;condition<3;condition++){
            var request=holdWeapon(p,613,0);
            if(condition==0)p.containerMenu.setCarried(RpgNativeStone.create(75298,1));
            if(condition==1)p.containerMenu.getCarried().setCount(2);
            if(condition==2)c.coloredStones.bind(1,c.coloredStones.revision,new Jx3ColoredStoneState.Binding(6,613,0));
            request=new RpgNetwork.ColoredBindHeld(request.menu(),c.coloredStones.revision,2,0,p.containerMenu.getCarried().save(new CompoundTag()).hashCode());
            String before=snapshot(p);h.assertTrue(!RpgColoredStones.bindHeld(r,p,request).accepted()&&snapshot(p).equals(before),"Wrong or duplicate held object changed its source or binding");
        }done(h,p);
    }
    @GameTest(template="test_arena",timeoutTicks=40,batch="socket_transactions")
    public static void replacingAHeldWeaponRowResetsOnlyItsBindingAndRetainsTheMountedStone(GameTestHelper h)throws Exception{
        var p=player(h,"colored-hand-replace");var r=RpgServer.get(p.server);var c=r.character(p);
        c.coloredStones.mount(1,0,Jx3ColoredStoneRules.prepare(15241));c.coloredStones.bind(2,1,new Jx3ColoredStoneState.Binding(6,367,1));
        var plan=c.coloredStones.progress(1);var request=holdWeapon(p,613,0);
        h.assertTrue(RpgColoredStones.bindHeld(r,p,request).accepted()&&new Jx3ColoredStoneState.Binding(6,613,0).equals(c.coloredStones.binding(2)),"Replacing a binding retained the old weapon or enabled its previous plan");
        h.assertTrue(c.coloredStones.progress(1).equals(plan)&&c.coloredStones.revision==3&&p.containerMenu.getCarried().isEmpty()&&r.bags.get(p).getItem(0).getCount()==1,"Replacing a weapon changed the mounted stone or lost its actual item");done(h,p);
    }
    @GameTest(template="test_arena",timeoutTicks=40,batch="socket_transactions")
    public static void coloredActivationChangesTheExistingAuthoredHealAndDisablingItRestoresTheOldStats(GameTestHelper h)throws Exception{
        var p=player(h,"colored-heal");coloredEquipment(p);var r=RpgServer.get(p.server);var c=r.character(p);var bag=r.bags.get(p);var before=RpgEquipmentStats.refresh(r,p,c.stats,0,null);
        var skill=new SkillDefinition();skill.id="mirror_moon_engine:native_colored_authored_heal";skill.targetMode=SkillDefinition.TargetMode.SELF;skill.participatesInGcd=false;skill.cooldownTicks=0;skill.durationTicks=1;
        var fx=skill.effects.get(0);fx.type=SkillDefinition.EffectType.HEAL;fx.amount=0;fx.coefficient=1;fx.canCrit=false;r.library.publish(skill,r.library.revision(skill.id));c.loadout.set(0,skill.id);p.setHealth(1);float[] healed={0};
        h.runAtTickTime(2,()->r.cast(p,new RpgNetwork.Cast(0,-1,0,0,0)));
        h.runAtTickTime(6,()->{
            healed[0]=p.getHealth();h.assertTrue(RpgColoredStones.mount(r,p,new RpgNetwork.ColoredMount(p.containerMenu.containerId,c.coloredStones.revision,1,0,bag.getItem(0).save(new CompoundTag()).hashCode())).accepted(),"Actual colored mount failed");
            h.assertTrue(RpgColoredStones.bind(r,p,new RpgNetwork.ColoredBind(p.containerMenu.containerId,c.coloredStones.revision,1,6,367,1,-1,RpgEquipmentSets.get(p,MELEE_WEAPON).save(new CompoundTag()).hashCode(),MELEE_WEAPON)).accepted(),"Actual worn-weapon binding failed");
            var after=RpgEquipmentStats.refresh(r,p,c.stats,0,before);h.assertTrue(after.colored.active().equals(List.of(true,false,false))&&after.bonuses.stats().healingPower-before.bonuses.stats().healingPower==118,"Original five-stone/ten-level condition did not activate exactly118 therapy");p.setHealth(1);
        });
        h.runAtTickTime(9,()->r.cast(p,new RpgNetwork.Cast(0,-1,0,0,0)));
        h.runAtTickTime(14,()->{
            h.assertTrue(p.getHealth()-healed[0]==118&&c.loadout.get(0).equals(skill.id)&&bag.getItem(0).getCount()==2,"Colored plan did not affect the old skill or consumed extra material");
            h.assertTrue(RpgColoredStones.bind(r,p,new RpgNetwork.ColoredBind(p.containerMenu.containerId,c.coloredStones.revision,1,6,367,0,-2,0,MELEE_WEAPON)).accepted(),"Disabling colored plan failed");
            h.assertTrue(RpgEquipmentStats.refresh(r,p,c.stats,0,null).bonuses.stats().healingPower==before.bonuses.stats().healingPower,"Disabled colored plan left a stale cached bonus");done(h,p);
        });
    }
    @GameTest(template="test_arena",timeoutTicks=40,batch="socket_transactions")
    public static void onlyTheSelectedPhysicalSwordAppliesItsOwnColoredBinding(GameTestHelper h)throws Exception{
        var p=player(h,"colored-swords");coloredEquipment(p);var r=RpgServer.get(p.server);var c=r.character(p);var baseline=RpgEquipmentStats.refresh(r,p,c.stats,10144,null);
        c.coloredStones.mount(1,0,Jx3ColoredStoneRules.prepare(15241));c.coloredStones.mount(2,1,Jx3ColoredStoneRules.prepare(15241));c.coloredStones.bind(1,2,new Jx3ColoredStoneState.Binding(6,367,1));c.coloredStones.bind(2,3,new Jx3ColoredStoneState.Binding(6,613,2));
        var light=RpgEquipmentStats.refresh(r,p,c.stats,10144,baseline);var heavy=RpgEquipmentStats.refresh(r,p,c.stats,10145,light);
        h.assertTrue(light.colored.plan()==1&&heavy.colored.plan()==2&&light.bonuses.stats().healingPower-baseline.bonuses.stats().healingPower==118&&heavy.bonuses.stats().healingPower-baseline.bonuses.stats().healingPower==118,"Both swords granted colored bonuses or heart switch retained the wrong plan");done(h,p);
    }
    @GameTest(template="test_arena",timeoutTicks=40,batch="socket_transactions")
    public static void socketTherapyChangesAnExistingAuthoredHealAndUnequippingRestoresIt(GameTestHelper h)throws Exception{
        var p=player(h,"socket-heal");var r=RpgServer.get(p.server);var c=r.character(p);c.stats.level=130;c.stats.maxHealthBonus=10000;
        RpgEquipmentSets.set(p,BANGLE,RpgNativeEquipment.create(7,144));r.bags.get(p).setItem(0,RpgNativeStone.create(24447,2));r.syncProgress(p);
        var before=RpgEquipmentStats.refresh(r,p,c.stats,0,null);double therapy=before.bonuses.stats().healingPower;
        var s=new SkillDefinition();s.id="mirror_moon_engine:native_socket_authored_heal";s.targetMode=SkillDefinition.TargetMode.SELF;s.participatesInGcd=false;s.cooldownTicks=0;s.durationTicks=1;
        var fx=s.effects.get(0);fx.type=SkillDefinition.EffectType.HEAL;fx.amount=0;fx.coefficient=1;fx.canCrit=false;
        r.library.publish(s,r.library.revision(s.id));c.loadout.set(0,s.id);p.setHealth(1);float[] healed={0};
        h.runAtTickTime(2,()->r.cast(p,new RpgNetwork.Cast(0,-1,0,0,0)));
        h.runAtTickTime(6,()->{healed[0]=p.getHealth();h.assertTrue(RpgSocketing.attempt(r,p,socketRequest(p,BANGLE,0)).accepted(),"Therapy stone failed to mount");var after=RpgEquipmentStats.refresh(r,p,c.stats,0,before);h.assertTrue(after.bonuses.stats().healingPower-therapy==288,"Native156 therapy socket did not scale to288");p.setHealth(1);});
        h.runAtTickTime(9,()->r.cast(p,new RpgNetwork.Cast(0,-1,0,0,0)));
        h.runAtTickTime(14,()->{h.assertTrue(p.getHealth()-healed[0]==288&&c.loadout.get(0).equals(s.id),"Mounted stone did not affect the existing authored skill");RpgEquipmentSets.set(p,BANGLE,ItemStack.EMPTY);r.syncProgress(p);var removed=RpgEquipmentStats.refresh(r,p,c.stats,0,null);h.assertTrue(removed.bonuses.stats().healingPower==c.stats.healingPower&&c.sockets.progress(BANGLE,0).enchant()==6223,"Unequipping retained derived therapy or lost box progress");done(h,p);});
    }
}
