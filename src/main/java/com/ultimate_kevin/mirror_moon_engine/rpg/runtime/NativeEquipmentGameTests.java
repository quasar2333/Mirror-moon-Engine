package com.ultimate_kevin.mirror_moon_engine.rpg.runtime;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraftforge.gametest.*;
import java.util.*;
import static com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3EquipmentSlot.*;

/** Real original stacks, native container transfers and version-one/two persistence. */
@GameTestHolder("mirror_moon_equipment")
@PrefixGameTestTemplate(false)
public final class NativeEquipmentGameTests {
    @GameTest(template="test_arena",timeoutTicks=40,batch="native_refining")
    public static void characterRefiningSavePreservesSharedWeaponAndIndependentRings(GameTestHelper h)throws Exception{
        var p=player(h,"native-refine-save");var other=player(h,"native-refine-private");var r=RpgServer.get(p.server);var c=r.character(p);var rules=Jx3RefiningRules.bundled();
        c.copper=777;c.cultivation=3000;
        h.assertTrue(c.refining.replace(rules,BIG_SWORD,0,new Jx3RefiningRules.Progress(5,43900)),"Native weapon slot progress rejected");
        h.assertTrue(c.refining.replace(rules,LEFT_RING,1,new Jx3RefiningRules.Progress(7,43900)),"Native ring slot progress rejected");
        var data=p.server.overworld().getDataStorage().computeIfAbsent(PlayerProgress::load,PlayerProgress::new,PlayerProgress.KEY);
        var restored=PlayerProgress.load(data.save(new CompoundTag())).character(p.getUUID(),r.rules);
        h.assertTrue(restored.refining.progress(MELEE_WEAPON).level()==5&&restored.refining.progress(BIG_SWORD).level()==5&&restored.refining.progress(LEFT_RING).level()==7&&restored.refining.progress(RIGHT_RING).level()==0,"Slot save lost its original sharing rules");
        h.assertTrue(restored.copper==777&&restored.cultivation==3000&&restored.refining.revision==2&&r.character(other).refining.slots.isEmpty(),"Refining save changed currency, revision or another UUID");
        var legacy=new CompoundTag();var json=SkillCodec.GSON.toJsonTree(c).getAsJsonObject();json.remove("refining");legacy.putString(p.getUUID().toString(),json.toString());
        var old=PlayerProgress.load(legacy).character(p.getUUID(),r.rules);
        h.assertTrue(old.refining.slots.isEmpty()&&old.copper==777&&old.cultivation==3000,"Adding refinement discarded an older character");done(h,p,other);
    }

    @GameTest(template="test_arena",timeoutTicks=40,batch="native_refining")
    public static void savedSlotProgressChangesRealAttributesAndScoreWithoutMovingTheItem(GameTestHelper h)throws Exception{
        var p=player(h,"native-refine-attrs");var r=RpgServer.get(p.server);var c=r.character(p);c.stats.level=130;
        var item=RpgNativeEquipment.create(7,111020);item.getOrCreateTag().putString("native_owner","refining-keeps-item");
        RpgEquipmentSets.set(p,PANTS,item);r.syncProgress(p);
        h.assertTrue(p.getMaxHealth()==19125,"Original unrefined19105vitality missing");
        h.assertTrue(c.refining.replace(Jx3RefiningRules.bundled(),PANTS,0,new Jx3RefiningRules.Progress(6,43900)),"Native six-level pants slot failed");
        r.syncProgress(p);var view=RpgEquipmentStats.refresh(r,p,c.stats,0,null);
        h.assertTrue(p.getMaxHealth()==20558&&view.bonuses.stats().spell==4237,"Native rounded19105+1433vitality or3936+295attack missing");
        h.assertTrue(view.bonuses.stats().physicalDefense==1025&&view.bonuses.stats().magicDefense==1281,"Magic-only refinement incorrectly changed original base armor");
        h.assertTrue(view.score.base()==62640&&view.score.strength()==4698&&view.score.total()==67338,"Actual native strength score remained zero or used rounded base twice");
        for(int n=0;n<5;n++){r.syncProgress(p);h.assertTrue(p.getMaxHealth()==20558,"Refresh stacked the same refinement bonus");}
        h.assertTrue(ItemStack.matches(item,RpgEquipmentSets.get(p,PANTS))&&c.stats.constitution==0&&c.stats.spell==6,"Refining mutated the item or saved derived stats as base");
        RpgEquipmentSets.set(p,PANTS,ItemStack.EMPTY);r.syncProgress(p);h.assertTrue(p.getMaxHealth()==20,"Removing refined item retained its derived health");
        RpgEquipmentSets.set(p,PANTS,item);r.syncProgress(p);h.assertTrue(p.getMaxHealth()==20558&&c.refining.progress(PANTS).level()==6,"Reequipping lost the slot progress");done(h,p);
    }

    @GameTest(template="test_arena",timeoutTicks=40,batch="native_refining")
    public static void refiningChangesAnExistingAuthoredHealAndRemovingProgressRestoresItsAmount(GameTestHelper h)throws Exception{
        var p=player(h,"native-refine-heal");var r=RpgServer.get(p.server);var c=r.character(p);c.stats.level=130;
        RpgEquipmentSets.set(p,PANTS,RpgNativeEquipment.create(7,111020));c.refining.replace(Jx3RefiningRules.bundled(),PANTS,0,new Jx3RefiningRules.Progress(6,43900));r.syncProgress(p);
        var s=new SkillDefinition();s.id="mirror_moon_engine:native_refined_authored_heal";s.targetMode=SkillDefinition.TargetMode.SELF;s.participatesInGcd=false;s.cooldownTicks=0;s.durationTicks=1;
        var fx=s.effects.get(0);fx.type=SkillDefinition.EffectType.HEAL;fx.amount=0;fx.coefficient=1;fx.canCrit=false;
        r.library.publish(s,r.library.revision(s.id));c.loadout.set(0,s.id);p.setHealth(1);
        h.runAtTickTime(2,()->r.cast(p,new RpgNetwork.Cast(0,-1,0,0,0)));
        h.runAtTickTime(6,()->{
            h.assertTrue(p.getHealth()==4238,"Refined original magic attack did not reach the existing authored heal");
            try{c.refining.replace(Jx3RefiningRules.bundled(),PANTS,1,new Jx3RefiningRules.Progress(0,43900));}catch(Exception invalid){throw new IllegalStateException(invalid);}
            r.syncProgress(p);p.setHealth(1);
        });
        h.runAtTickTime(9,()->r.cast(p,new RpgNetwork.Cast(0,-1,0,0,0)));
        h.runAtTickTime(14,()->{h.assertTrue(p.getHealth()==3943&&c.loadout.get(0).equals(s.id)&&c.stats.spell==6,"Cleared refinement did not restore unrefined skill power or polluted its binding/base");done(h,p);});
    }

    @GameTest(template="test_arena",timeoutTicks=40,batch="native_stones")
    public static void originalStoneLargeStacksSurviveTheRealBagAndItemNbt(GameTestHelper h)throws Exception{
        var p=player(h,"native-stone-save");var r=RpgServer.get(p.server);var bag=r.bags.get(p);
        var material=RpgNativeStone.create(24423,2000);material.getOrCreateTag().putString("stone_owner",p.getUUID().toString());
        h.assertTrue(material.getMaxStackSize()==2000&&!material.isDamageableItem(),"Original stack limit became equipment durability");
        bag.setItem(0,material);h.assertTrue(bag.getItem(0).getCount()==2000,"Server bag clamped an original stack");
        var saved=material.save(new CompoundTag());var restored=ItemStack.of(saved);
        h.assertTrue(ItemStack.matches(material,restored)&&restored.getCount()==2000,"Signed-byte ItemStack save lost native quantity/NBT");
        h.assertTrue(saved.getByte("Count")==1&&saved.getInt("MirrorMoonNativeCount")==2000,"Native quantity was not stored outside the byte count");
        var loaded=RpgBagStorage.load(bag.save());h.assertTrue(ItemStack.matches(material,loaded.getItem(0)),"Player bag NBT lost a native stack");
        var ordinary=new ItemStack(Items.DIAMOND,64);var ordinarySaved=ordinary.save(new CompoundTag());
        h.assertTrue(ordinarySaved.getByte("Count")==64&&!ordinarySaved.contains("MirrorMoonNativeCount")&&ItemStack.matches(ordinary,ItemStack.of(ordinarySaved)),"Ordinary item NBT changed");
        done(h,p);
    }
    @GameTest(template="test_arena",timeoutTicks=40,batch="native_stones")
    public static void realItemPacketsPreserveBothOriginalStackLimitsAndExactTags(GameTestHelper h)throws Exception{
        var p=player(h,"native-stone-wire");
        for(int amount:new int[]{1,64,127,128,200,1999,2000}){
            var item=RpgNativeStone.create(24423,amount);item.getOrCreateTag().putString("wire_owner",p.getUUID().toString());var before=item.copy();
            for(boolean limited:new boolean[]{true,false}){
                var buffer=new net.minecraft.network.FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
                try{buffer.writeItemStack(item,limited);var copy=buffer.readItem();
                    h.assertTrue(ItemStack.matches(before,item),"Packet encoder mutated a live native stack");
                    h.assertTrue(ItemStack.matches(before,copy)&&copy.getCount()==amount,"Native quantity or identity failed actual packet round trip: "+amount);
                    h.assertTrue(!copy.getTag().contains("MirrorMoonWireCount")&&buffer.readableBytes()==0,"Wire marker escaped decoding or packet alignment changed");
                }finally{buffer.release();}
            }
        }
        var old=RpgNativeStone.create(6337,200);h.assertTrue(old.getMaxStackSize()==200,"Older stone's original 200-item limit was overwritten");
        done(h,p);
    }
    @GameTest(template="test_arena",timeoutTicks=40,batch="native_stones")
    public static void actualNativeSplitAndMergePreserveTwoThousandItemsAndRejectReplay(GameTestHelper h)throws Exception{
        var p=player(h,"native-stone-split");var r=RpgServer.get(p.server);var bag=r.bags.get(p);var menu=new RpgBagMenu(95,p.getInventory(),bag);p.containerMenu=menu;
        var item=RpgNativeStone.create(24423,2000);item.getOrCreateTag().putString("split_owner",p.getUUID().toString());bag.setItem(0,item);
        var request=new RpgNetwork.InventorySplit(95,0,1376,item.save(new CompoundTag()).hashCode());
        h.assertTrue(InventoryOrganizer.split(r,p,request)&&bag.getItem(0).getCount()==624&&menu.getCarried().getCount()==1376,"Native split lost quantities beyond the byte range");
        menu.clicked(1,0,ClickType.PICKUP,p);h.assertTrue(bag.getItem(1).getCount()==1376&&menu.getCarried().isEmpty(),"Native cursor placement was clamped");
        h.assertTrue(!InventoryOrganizer.split(r,p,request)&&bag.getItem(0).getCount()==624&&bag.getItem(1).getCount()==1376,"Replayed old split changed the real bag");
        menu.clicked(1,0,ClickType.PICKUP,p);menu.clicked(0,0,ClickType.PICKUP,p);
        h.assertTrue(bag.getItem(0).getCount()==2000&&bag.getItem(1).isEmpty()&&menu.getCarried().isEmpty(),"Native merge did not restore the exact original stack");done(h,p);
    }
    @GameTest(template="test_arena",timeoutTicks=40,batch="native_stones")
    public static void bankAndClientMenuContainersRetainTheOriginalLargeQuantity(GameTestHelper h)throws Exception{
        var p=player(h,"native-stone-bank");var r=RpgServer.get(p.server);var bank=r.banks.initialize(p);var material=RpgNativeStone.create(24442,2000);
        bank.setItem(0,material.copy());h.assertTrue(ItemStack.matches(material,RpgBagStorage.load(bank.save()).getItem(0)),"Personal bank save clamped bound stones");
        var bagClient=new RpgBagMenu(96,p.getInventory());bagClient.slots.get(0).set(material.copy());
        var roleClient=new RpgCharacterMenu(97,p.getInventory());roleClient.slots.get(0).set(material.copy());
        var bankClient=new RpgBankMenu(98,p.getInventory());bankClient.slots.get(RpgBankMenu.BANK).set(material.copy());
        h.assertTrue(bagClient.slots.get(0).getItem().getCount()==2000&&roleClient.slots.get(0).getItem().getCount()==2000&&bankClient.slots.get(RpgBankMenu.BANK).getItem().getCount()==2000,"Client menu placeholder containers clamped server contents");
        done(h,p);
    }
    @GameTest(template="test_arena",timeoutTicks=40,batch="native_stones")
    public static void currentStoneDefinitionsRejectInventedIdentitiesAndOverLimitCreation(GameTestHelper h)throws Exception{
        var p=player(h,"native-stone-source");boolean badAmount=false,badId=false;
        try{RpgNativeStone.create(24423,2001);}catch(IllegalArgumentException expected){badAmount=true;}
        try{RpgNativeStone.create(1,1);}catch(IllegalArgumentException expected){badId=true;}
        h.assertTrue(badAmount&&badId,"Unknown source identities or impossible source stack quantities were created");
        var forged=new ItemStack(RpgBagRegistry.NATIVE_STONE.get());forged.getOrCreateTag().putInt("Jx3Table",6);forged.getOrCreateTag().putInt("Jx3ItemID",24423);
        h.assertTrue(RpgNativeStone.definition(forged)==null,"An equipment-table identity was accepted as a stone");
        var ordinary=new ItemStack(Items.DIAMOND,64);ordinary.getOrCreateTag().putInt("MirrorMoonWireCount",2000);
        var buffer=new net.minecraft.network.FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
        try{buffer.writeItem(ordinary);h.assertTrue(ItemStack.matches(ordinary,buffer.readItem()),"Ordinary item metadata was interpreted as a native quantity");}finally{buffer.release();}
        done(h,p);
    }
    @GameTest(template="test_arena",timeoutTicks=40,batch="native_context")
    public static void deferredUseRejectsChangedSourceAndPreservesExactEquipmentNbt(GameTestHelper h){
        var p=player(h,"native-context-a");var r=RpgServer.get(p.server);var bag=r.bags.get(p);var menu=new RpgBagMenu(93,p.getInventory(),bag);p.containerMenu=menu;
        var source=new ItemStack(Items.IRON_HELMET);source.getOrCreateTag().putString("context_owner",p.getUUID().toString());source.enchant(Enchantments.UNBREAKING,2);source.setDamageValue(7);bag.setItem(0,source);
        var request=new RpgNetwork.InventoryContextUse(93,0,source.save(new CompoundTag()).hashCode());
        var changed=source.copy();changed.setDamageValue(8);bag.setItem(0,changed);
        h.assertTrue(!InventoryOrganizer.contextUse(r,p,request)&&p.getItemBySlot(EquipmentSlot.HEAD).isEmpty()&&bag.getItem(0)==changed,"Stale popup used the replacement source");
        var current=new RpgNetwork.InventoryContextUse(93,0,changed.save(new CompoundTag()).hashCode());
        h.assertTrue(InventoryOrganizer.contextUse(r,p,current)&&bag.getItem(0).isEmpty(),"Current popup did not execute existing bag equipment action");
        h.assertTrue(ItemStack.matches(p.getItemBySlot(EquipmentSlot.HEAD),changed),"Popup use lost actual source NBT/durability/enchantment");
        h.assertTrue(!InventoryOrganizer.contextUse(r,p,current)&&ItemStack.matches(p.getItemBySlot(EquipmentSlot.HEAD),changed),"Popup replay duplicated/moved worn equipment");done(h,p);
    }
    @GameTest(template="test_arena",timeoutTicks=40,batch="native_context")
    public static void deferredUseRejectsClosedForeignCarriedAndInactiveSources(GameTestHelper h){
        var p=player(h,"native-context-b");var other=player(h,"native-context-c");var r=RpgServer.get(p.server);var bag=r.bags.get(p);var menu=new RpgBagMenu(94,p.getInventory(),bag);p.containerMenu=menu;
        var source=new ItemStack(Items.IRON_HELMET);bag.setItem(0,source);int fingerprint=source.save(new CompoundTag()).hashCode();var request=new RpgNetwork.InventoryContextUse(94,0,fingerprint);
        menu.setCarried(new ItemStack(Items.APPLE,7));h.assertTrue(!InventoryOrganizer.contextUse(r,p,request)&&menu.getCarried().getCount()==7,"Popup use ignored carried stack");menu.setCarried(ItemStack.EMPTY);
        h.assertTrue(!InventoryOrganizer.contextUse(r,p,new RpgNetwork.InventoryContextUse(93,0,fingerprint)),"Stale menu ID accepted");
        h.assertTrue(!InventoryOrganizer.contextUse(r,p,new RpgNetwork.InventoryContextUse(94,RpgBagStorage.address(1,0),fingerprint)),"Closed bag source accepted");
        p.setItemSlot(EquipmentSlot.MAINHAND,source.copy());h.assertTrue(!InventoryOrganizer.contextUse(r,p,new RpgNetwork.InventoryContextUse(94,RpgInventoryAccess.HAND,fingerprint)),"Deferred bag use accessed worn hand alias");
        p.containerMenu=new RpgBagMenu(94,other.getInventory(),r.bags.get(other));h.assertTrue(!InventoryOrganizer.contextUse(r,p,request),"Foreign menu owner accepted");
        p.containerMenu=p.inventoryMenu;h.assertTrue(!InventoryOrganizer.contextUse(r,p,request)&&bag.getItem(0)==source&&p.getItemBySlot(EquipmentSlot.HEAD).isEmpty(),"Closed popup used or removed its source");done(h,p,other);
    }
    private static net.minecraft.world.entity.animal.Pig ratingPig(GameTestHelper h){
        var p=h.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.PIG,new net.minecraft.world.phys.Vec3(4.5,2,2.5));
        p.setNoGravity(true);p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(500);p.setHealth(500);return p;
    }
    private static SkillDefinition ratingSkill(RpgServer r,String id,boolean crit){
        var s=new SkillDefinition();s.id=id;s.targetMode=SkillDefinition.TargetMode.ENEMY;s.requireFacing=false;s.participatesInGcd=false;s.cooldownTicks=0;s.durationTicks=1;s.range=16;
        var f=s.effects.get(0);f.amount=10;f.coefficient=0;f.canCrit=crit;f.damageKind=SkillDefinition.DamageKind.PHYSICAL;
        try{r.library.publish(s,r.library.revision(s.id));}catch(Exception failure){throw new IllegalStateException(failure);}return s;
    }
    private static void ratingCast(GameTestHelper h,ServerPlayer p,net.minecraft.world.entity.LivingEntity target,float health){
        h.assertTrue(target.getHealth()==health,"Rating fixture changed health before cast: "+target.getHealth()+" at "+target.position()+"; damage="+(target.getLastDamageSource()==null?"none":target.getLastDamageSource().getMsgId())+"; feet="+target.level().getBlockState(target.blockPosition())+"; head="+target.level().getBlockState(target.blockPosition().above()));
        h.assertTrue(p.isAlive()&&p.hasLineOfSight(target),"Rating fixture caster cannot see target: "+p.position()+" -> "+target.position());
        RpgServer.get(p.server).cast(p,new RpgNetwork.Cast(0,target.getId(),0,0,0));
    }
    @GameTest(template="test_arena",timeoutTicks=45,batch="native_equipment")
    public static void originalCriticalAndOvercomeChangeRealDamageAndUnequipRemovesThem(GameTestHelper h){
        var p=player(h,"native-rating-damage");p.setPos(p.getX(),p.getY()+1,p.getZ());var r=RpgServer.get(p.server);var target=ratingPig(h);
        try{RpgEquipmentSets.set(p,MELEE_WEAPON,RpgNativeEquipment.create(6,613));}catch(Exception failure){throw new IllegalStateException(failure);}
        RpgEquipmentSets.set(p,HELM,item(p,HELM,"rating"));r.syncProgress(p);var s=ratingSkill(r,"mirror_moon_engine:native_rating_damage",true);r.character(p).loadout.set(0,s.id);
        h.runAtTickTime(2,()->ratingCast(h,p,target,500));
        h.runAtTickTime(6,()->{
            double expected=17.5*(1+11/(11.412*50));h.assertTrue(Math.abs((500-target.getHealth())-expected)<.01,"Original499critical/11overcome did not alter actual native skill damage: "+(500-target.getHealth()));
            h.assertTrue(r.character(p).stats.nativeRatings==null,"Derived ratings polluted saved base stats");
            RpgEquipmentSets.set(p,MELEE_WEAPON,ItemStack.EMPTY);RpgEquipmentSets.set(p,HELM,ItemStack.EMPTY);r.character(p).stats.critChance=0;r.trainingReset(p);target.setHealth(500);target.invulnerableTime=0;
        });
        h.runAtTickTime(10,()->r.cast(p,new RpgNetwork.Cast(0,target.getId(),0,0,0)));
        h.runAtTickTime(14,()->{h.assertTrue(target.getHealth()==490&&r.character(p).stats.nativeRatings==null,"Unequipped rating remained in real damage or base stats");target.discard();done(h,p);});
    }
    @GameTest(template="test_arena",timeoutTicks=45,batch="native_equipment")
    public static void originalStrainChangesActualBossDamageButNotOrdinaryMobs(GameTestHelper h){
        var p=player(h,"native-rating-boss");p.setPos(p.getX(),p.getY()+1,p.getZ());var r=RpgServer.get(p.server);var ordinary=ratingPig(h);
        var boss=h.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.WITHER,new net.minecraft.world.phys.Vec3(4.5,2,4.5));boss.setNoGravity(true);boss.setInvulnerableTicks(0);boss.setHealth(250);
        try{RpgEquipmentSets.set(p,MELEE_WEAPON,RpgNativeEquipment.create(6,613));}catch(Exception failure){throw new IllegalStateException(failure);}
        r.syncProgress(p);var s=ratingSkill(r,"mirror_moon_engine:native_rating_boss",false);r.character(p).loadout.set(0,s.id);
        h.runAtTickTime(2,()->ratingCast(h,p,ordinary,500));
        h.runAtTickTime(6,()->{h.assertTrue(ordinary.getHealth()==490,"Strain increased ordinary mob damage");boss.setHealth(250);r.cast(p,new RpgNetwork.Cast(0,boss.getId(),0,0,0));
            double expected=10*100/(100d+Math.max(0,boss.getArmorValue()*4-60*.2))*(1+399/(6.734*50));
            h.assertTrue(Math.abs((250-boss.getHealth())-expected)<.01,"Original399strain did not increase actual boss damage: "+(250-boss.getHealth()));
            h.assertTrue(r.character(p).stats.nativeRatings==null,"Boss strain was persisted as base stats");ordinary.discard();boss.discard();done(h,p);
        });
    }
    private static ServerPlayer player(GameTestHelper h, String name) {
        var p=new net.minecraftforge.common.util.FakePlayer(h.getLevel(),new com.mojang.authlib.GameProfile(UUID.randomUUID(),name));
        var pos=h.absolutePos(new net.minecraft.core.BlockPos(2,1,2));h.getLevel().addNewPlayer(p);p.moveTo(pos.getX()+.5,pos.getY(),pos.getZ()+.5,0,0);
        p.setNoGravity(true);p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        var r=RpgServer.get(p.server);r.trainingReset(p);r.character(p).role="藏剑";r.bags.initialize(p);return p;
    }
    private static ItemStack item(ServerPlayer p,Jx3EquipmentSlot slot,String set) {
        int table=switch(slot){case HELM,CHEST,PANTS,BOOTS,BANGLE,WAIST->7;case AMULET,PENDANT,LEFT_RING,RIGHT_RING->8;default->6;};
        int id=switch(slot){case HELM->261;case CHEST,MELEE_WEAPON,BIG_SWORD->1;case PANTS->2;case BOOTS->3;case WAIST->4;case BANGLE->5;
            case AMULET->254;case PENDANT->125;case LEFT_RING,RIGHT_RING->370;case RANGE_WEAPON->177;case ARROW->100;};
        try {
            var stack=RpgNativeEquipment.create(table,id);stack.getOrCreateTag().putString("native_owner",p.getUUID()+":"+set+":"+slot.name());
            if(stack.isDamageableItem())stack.setDamageValue(3);
            if(slot==HELM)stack.enchant(Enchantments.UNBREAKING,2);return stack;
        } catch(Exception failure){throw new IllegalStateException(failure);}
    }
    private static List<ItemStack> equip(ServerPlayer p,String set) {
        for(var slot:Jx3EquipmentSlot.values())RpgEquipmentSets.set(p,slot,item(p,slot,set));return worn(p);
    }
    private static List<ItemStack> worn(ServerPlayer p) {return Arrays.stream(Jx3EquipmentSlot.values()).map(s->RpgEquipmentSets.get(p,s).copy()).toList();}
    private static boolean same(ServerPlayer p,List<ItemStack> items) {
        for(var slot:Jx3EquipmentSlot.values())if(!ItemStack.matches(RpgEquipmentSets.get(p,slot),items.get(slot.ordinal())))return false;return true;
    }
    private static void swap(GameTestHelper h,ServerPlayer p,int target) {
        var change=RpgEquipmentSets.prepare(p,target,RpgEquipmentSets.active(p),RpgEquipmentSets.revision(p));h.assertTrue(change.valid(),change.failure());change.commit().run();
    }
    private static CompoundTag saved(ServerPlayer p) {return RpgEquipmentSets.raw(p).copy();}
    private static void done(GameTestHelper h,ServerPlayer... players) {for(var p:players){RpgServer.get(p.server).logout(p);p.discard();}h.succeed();}

    @GameTest(template="test_arena",timeoutTicks=40,batch="native_equipment")
    public static void originalEquipmentBaseScoreUsesRealItemsBothSwordsAndRoleCache(GameTestHelper h){
        var p=player(h,"native-original-score");var r=RpgServer.get(p.server);equip(p,"score");
        var original=RpgEquipmentStats.refresh(r,p,r.character(p).stats,0,null);
        h.assertTrue(original.score.available()&&original.score.base()==8034,"Actual original fourteen-slot base score differs: "+original.score);
        RpgEquipmentSets.set(p,LEFT_RING,ItemStack.EMPTY);var ring=RpgEquipmentStats.refresh(r,p,r.character(p).stats,0,original);
        h.assertTrue(ring.score.base()==7975&&ring.bonuses.stats().constitution==1598,"Ring removal did not update both real score and existing attributes");
        RpgEquipmentSets.set(p,LEFT_RING,item(p,LEFT_RING,"score"));
        try{RpgEquipmentSets.set(p,MELEE_WEAPON,RpgNativeEquipment.create(6,613));}catch(Exception failure){throw new IllegalStateException(failure);}
        var swords=RpgEquipmentStats.refresh(r,p,r.character(p).stats,0,ring);var before=saved(p);
        h.assertTrue(swords.score.base()==8898,"Original unequal swords were not counted with half weights");
        r.character(p).role="天策";var single=RpgEquipmentStats.refresh(r,p,r.character(p).stats,0,swords);
        h.assertTrue(single!=swords&&single.score.base()==9762&&saved(p).equals(before),"Role change reused stale score or changed actual equipment NBT");
        RpgEquipmentSets.set(p,HELM,new ItemStack(Items.DIAMOND_HELMET));var mixed=RpgEquipmentStats.refresh(r,p,r.character(p).stats,0,single);
        h.assertTrue(!mixed.score.available()&&r.character(p).stats.nativeRatings==null,"Unknown MC item received an invented original score or polluted base stats");done(h,p);
    }

    @GameTest(template="test_arena",timeoutTicks=40,batch="native_equipment")
    public static void originalNamesDurabilityFourteenSlotsAndRightClickTransfers(GameTestHelper h) {
        var p=player(h,"native-slots");var r=RpgServer.get(p.server);var before=equip(p,"one");
        h.assertTrue(RpgEquipmentSets.get(p,CHEST).getHoverName().getString().equals("侠少上衣"),"Internal designer name replaced actual original UI name");
        h.assertTrue(RpgEquipmentSets.get(p,CHEST).getMaxDamage()==1942&&RpgEquipmentSets.get(p,CHEST).getDamageValue()==3,"Original durability not used");
        var menu=new RpgCharacterMenu(77,p.getInventory(),r.bags.get(p));p.containerMenu=menu;
        for(var slot:Jx3EquipmentSlot.values())h.assertTrue(ItemStack.matches(menu.slots.get(RpgCharacterMenu.EQUIPMENT+slot.ordinal()).getItem(),before.get(slot.ordinal())),"Native slot points to a different item: "+slot);
        menu.clicked(RpgCharacterMenu.EQUIPMENT+LEFT_RING.ordinal(),1,ClickType.PICKUP,p);
        h.assertTrue(RpgEquipmentSets.get(p,LEFT_RING).isEmpty()&&menu.getCarried().isEmpty(),"Native right click did not unequip into actual bag");
        int address=-1;for(int a:RpgBagStorage.itemAddresses())if(ItemStack.matches(r.bags.get(p).getItem(a),before.get(LEFT_RING.ordinal())))address=a;
        h.assertTrue(address>=0,"Unequipped original ring was lost or copied");InventoryOrganizer.request(r,p,"use",address);
        h.assertTrue(same(p,before)&&r.bags.get(p).getItem(address).isEmpty(),"Native bag right-use did not restore exact separate ring/NBT");done(h,p);
    }

    @GameTest(template="test_arena",timeoutTicks=45,batch="native_equipment")
    public static void nativeZeroDurabilityAndDamagedNbtNeverDrawOutsideItemBounds(GameTestHelper h) {
        var p=player(h,"native-durability");int noDurability=0;
        for(var position:Jx3EquipmentSlot.values()){
            var stack=item(p,position,"durability");int maximum=stack.getMaxDamage();
            if(maximum==0){noDurability++;stack.setDamageValue(3);h.assertTrue(!stack.isDamageableItem()&&!stack.isBarVisible(),"Original zero-durability item gained a durability bar: "+position);}
            else{stack.setDamageValue(maximum+100);h.assertTrue(stack.getBarWidth()==0,"Overdamaged original item drew a negative/infinite bar: "+position);}
            h.assertTrue(stack.getBarWidth()>=0&&stack.getBarWidth()<=13,"Native durability bar escaped its item: "+position);
        }
        h.assertTrue(noDurability>0,"Fixture did not exercise an original zero-durability row");done(h,p);
    }

    @GameTest(template="test_arena",timeoutTicks=45,batch="native_equipment")
    public static void fourFullSetsKeepFiftySixActualItemsAndAllNbt(GameTestHelper h) {
        var p=player(h,"native-four-sets");var expected=new ArrayList<List<ItemStack>>();
        for(int set=1;set<=4;set++){if(set>1)swap(h,p,set);expected.add(equip(p,"set"+set));}
        for(int set=1;set<=4;set++){swap(h,p,set);h.assertTrue(same(p,expected.get(set-1)),"Full native set/NBT changed: "+set);}
        var tag=saved(p);h.assertTrue(tag.getInt("Version")==2&&tag.getList("Items",Tag.TAG_COMPOUND).size()==42&&tag.getList("ActiveExtras",Tag.TAG_COMPOUND).size()==8,"Active native items duplicated into inactive backup");
        h.assertTrue(RpgEquipmentSets.occupied(p).equals(List.of(14,14,14,14)),"Full set item count changed");
        var markers=new HashSet<String>();for(var s:worn(p))markers.add(s.getTag().getString("native_owner"));
        for(var raw:tag.getList("Items",Tag.TAG_COMPOUND))markers.add(ItemStack.of((CompoundTag)raw).getTag().getString("native_owner"));
        h.assertTrue(markers.size()==56,"Native items were duplicated or lost");
        var playerSave=p.saveWithoutId(new CompoundTag());h.assertTrue(playerSave.getCompound("ForgeData").getCompound(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG).getCompound(RpgEquipmentSets.KEY).equals(tag),"Actual player save omitted active extras or inactive sets");
        var replacement=player(h,"native-clone");RpgEquipmentSets.clone(p,replacement);swap(h,replacement,1);
        h.assertTrue(same(replacement,expected.get(0)),"Clone lost full fourteen-position backup");done(h,p,replacement);
    }

    @GameTest(template="test_arena",timeoutTicks=35,batch="native_equipment")
    public static void versionOneSixAddressesMigrateWithoutReinterpretingHandStacks(GameTestHelper h) {
        var p=player(h,"native-v1");var tag=new CompoundTag();tag.putInt("Version",1);tag.putInt("Active",2);tag.putLong("Revision",9);tag.putString("opaque_extension","retain");var items=new ListTag();
        var helmet=new ItemStack(Items.DIAMOND_HELMET).save(new CompoundTag());helmet.putInt("Set",1);helmet.putInt("Slot",0);items.add(helmet);
        var hand=new ItemStack(Items.APPLE,64).save(new CompoundTag());hand.putInt("Set",1);hand.putInt("Slot",4);items.add(hand);
        var off=new ItemStack(Items.STONE,7).save(new CompoundTag());off.putInt("Set",3);off.putInt("Slot",5);items.add(off);tag.put("Items",items);
        RpgEquipmentSets.persisted(p).put(RpgEquipmentSets.KEY,tag);swap(h,p,1);
        h.assertTrue(p.getItemBySlot(EquipmentSlot.HEAD).is(Items.DIAMOND_HELMET)&&p.getMainHandItem().is(Items.APPLE)&&p.getMainHandItem().getCount()==64,"Version-one slot addresses changed");
        h.assertTrue(saved(p).getInt("Version")==2&&saved(p).getString("opaque_extension").equals("retain"),"Migration overwrote unknown top-level data");
        swap(h,p,3);h.assertTrue(p.getOffhandItem().is(Items.STONE)&&p.getOffhandItem().getCount()==7,"Version-one offhand quantity changed");done(h,p);
    }

    @GameTest(template="test_arena",timeoutTicks=40,batch="native_equipment")
    public static void wrongPositionRequirementsCurseAndCursorCannotMutateEquipment(GameTestHelper h) {
        var p=player(h,"native-guards");var r=RpgServer.get(p.server);var before=equip(p,"guard");
        var menu=new RpgCharacterMenu(78,p.getInventory(),r.bags.get(p));p.containerMenu=menu;
        h.assertTrue(!menu.slots.get(RpgCharacterMenu.EQUIPMENT+LEFT_RING.ordinal()).mayPlace(item(p,AMULET,"wrong")),"Amulet was accepted into ring slot");
        h.assertTrue(!menu.slots.get(RpgCharacterMenu.EQUIPMENT+BANGLE.ordinal()).mayPlace(new ItemStack(Items.STONE)),"Arbitrary MC item was accepted as native accessory");
        try {var high=RpgNativeEquipment.create(6,176);r.bags.get(p).setItem(0,high);InventoryOrganizer.request(r,p,"use",0);h.assertTrue(ItemStack.matches(high,r.bags.get(p).getItem(0))&&same(p,before),"Unqualified native equipment consumed or replaced an item");}
        catch(java.io.IOException invalid){throw new IllegalStateException(invalid);}
        menu.setCarried(new ItemStack(Items.APPLE));var tag=saved(p);
        h.assertTrue(!RpgEquipmentSets.prepare(p,2,1,0).valid()&&saved(p).equals(tag)&&same(p,before),"Carried stack allowed a partial native set switch");menu.setCarried(ItemStack.EMPTY);
        RpgEquipmentSets.get(p,HELM).enchant(Enchantments.BINDING_CURSE,1);
        h.assertTrue(!menu.slots.get(RpgCharacterMenu.EQUIPMENT+HELM.ordinal()).mayPickup(p)&&!RpgEquipmentSets.prepare(p,2,1,0).valid(),"Native armor binding curse was bypassed");done(h,p);
    }

    @GameTest(template="test_arena",timeoutTicks=40,batch="native_equipment")
    public static void changedActiveExtrasAndFutureFormatsCannotReplayOrBeOverwritten(GameTestHelper h) {
        var p=player(h,"native-stale");equip(p,"stale");var change=RpgEquipmentSets.prepare(p,2,1,0);
        RpgEquipmentSets.get(p,LEFT_RING).getTag().putString("changed_after_prepare","retain");boolean rejected=false;
        try{change.commit().run();}catch(IllegalStateException expected){rejected=true;}
        h.assertTrue(rejected&&RpgEquipmentSets.active(p)==1,"Prepared change overwrote newer actual accessory NBT");
        var future=new CompoundTag();future.putInt("Version",3);future.putInt("Active",1);future.putLong("Revision",0);future.putString("future_payload","retain");
        RpgEquipmentSets.persisted(p).put(RpgEquipmentSets.KEY,future.copy());
        h.assertTrue(Boolean.FALSE.equals(RpgEquipmentSets.snapshot(p).get("available")),"Future equipment data was accepted as empty");
        RpgServer.get(p.server).equipmentExtras.forget(p);h.assertTrue(saved(p).equals(future),"Old cache overwrote future equipment data");done(h,p);
    }

    @GameTest(template="test_arena",timeoutTicks=35,batch="native_equipment")
    public static void actualPlayerSaveCapturesInPlaceAccessoryMutations(GameTestHelper h) {
        var p=player(h,"native-live-save");equip(p,"save");
        RpgEquipmentSets.get(p,LEFT_RING).getOrCreateTag().putString("changed_before_save","retain");
        var data=p.saveWithoutId(new CompoundTag()).getCompound("ForgeData").getCompound(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG).getCompound(RpgEquipmentSets.KEY);
        var entries=data.getList("ActiveExtras",Tag.TAG_COMPOUND);boolean found=false;
        for(var entry:entries){var item=ItemStack.of((CompoundTag)entry);if(item.hasTag()&&item.getTag().getString("changed_before_save").equals("retain"))found=true;}
        h.assertTrue(found,"Actual player NBT save lost in-place accessory changes");done(h,p);
    }

    @GameTest(template="test_arena",timeoutTicks=35,batch="native_equipment")
    public static void disablingCombatDoesNotDisableOrdinaryEquipmentTransfers(GameTestHelper h) {
        var p=player(h,"native-combat-off");var r=RpgServer.get(p.server);r.character(p).enabled=false;
        var ring=item(p,LEFT_RING,"combat-off");RpgEquipmentSets.set(p,LEFT_RING,ring);
        var menu=new RpgCharacterMenu(80,p.getInventory(),r.bags.get(p));p.containerMenu=menu;
        var slot=menu.slots.get(RpgCharacterMenu.EQUIPMENT+LEFT_RING.ordinal());
        h.assertTrue(slot.mayPickup(p)&&slot.mayPlace(ring),"Disabling combat removed the player's normal equipment access");
        menu.clicked(RpgCharacterMenu.EQUIPMENT+LEFT_RING.ordinal(),1,ClickType.PICKUP,p);
        h.assertTrue(RpgEquipmentSets.get(p,LEFT_RING).isEmpty()&&menu.getCarried().isEmpty(),"Ordinary right-click transfer failed with combat disabled");done(h,p);
    }

    @GameTest(template="test_arena",timeoutTicks=40,batch="native_equipment")
    public static void activeExtraContainersRemainPrivateToTheirPlayer(GameTestHelper h) {
        var a=player(h,"native-owner-a");var b=player(h,"native-owner-b");var expectedA=equip(a,"a");var expectedB=equip(b,"b");
        swap(h,a,2);h.assertTrue(same(b,expectedB),"Player A changed player B's active extras");swap(h,a,1);
        h.assertTrue(same(a,expectedA)&&same(b,expectedB),"Private active/backup state leaked across players");
        h.assertTrue(!saved(a).equals(saved(b)),"Player equipment compounds were shared");done(h,a,b);
    }

    @GameTest(template="test_arena",timeoutTicks=45,batch="native_equipment")
    public static void existingCustomSkillStillCastsWhileNativeCharacterContainerIsOpen(GameTestHelper h) {
        var p=player(h,"native-skill");var r=RpgServer.get(p.server);var before=equip(p,"cast");
        var skill=new SkillDefinition();skill.id="mirror_moon_engine:native_equipment_heal";skill.targetMode=SkillDefinition.TargetMode.SELF;skill.durationTicks=1;skill.participatesInGcd=false;skill.cooldownTicks=100;skill.costs.clear();
        var effect=skill.effects.get(0);effect.type=SkillDefinition.EffectType.HEAL;effect.recipient=SkillDefinition.Recipient.CASTER;effect.amount=3;effect.coefficient=0;effect.canCrit=false;
        try{r.library.publish(skill,r.library.revision(skill.id));}catch(Exception failure){throw new IllegalStateException(failure);}
        var c=r.character(p);c.loadout=Jx3ActionBarSlots.empty();c.loadout.set(0,skill.id);c.copper=777;c.coin=42;p.setHealth(10);
        p.containerMenu=new RpgCharacterMenu(79,p.getInventory(),r.bags.get(p));
        h.runAtTickTime(2,()->r.cast(p,new RpgNetwork.Cast(0,-1,0,0,0)));
        h.runAtTickTime(10,()->{h.assertTrue(p.getHealth()==13&&same(p,before)&&c.copper==777&&c.coin==42&&c.loadout.get(0).equals(skill.id),"Original skill did not execute or changed native equipment/wallet/binding");done(h,p);});
    }

    @GameTest(template="test_arena",timeoutTicks=40,batch="native_equipment")
    public static void derivedArmorHealthSurvivesSwapsAndSaveWithoutPollutingBase(GameTestHelper h){
        var p=player(h,"native-derived-armor");var r=RpgServer.get(p.server);RpgEquipmentSets.set(p,CHEST,item(p,CHEST,"derived"));r.syncProgress(p);
        h.assertTrue(p.getMaxHealth()==368,"Original277vitality+71all-primary did not change actual maximum health");
        for(int n=0;n<8;n++){
            p.setHealth(300);swap(h,p,2);r.syncProgress(p);h.assertTrue(p.getMaxHealth()==20&&p.getHealth()==20,"Unequipping did not remove health or clamp current health");
            swap(h,p,1);r.syncProgress(p);h.assertTrue(p.getMaxHealth()==368&&p.getHealth()==20,"Reequipping accumulated or healed derived health");
        }
        var c=r.character(p);h.assertTrue(c.stats.constitution==0&&c.stats.strength==0,"Equipment bonus contaminated saved base stats");
        var data=p.server.overworld().getDataStorage().computeIfAbsent(PlayerProgress::load,PlayerProgress::new,PlayerProgress.KEY);var restored=PlayerProgress.load(data.save(new CompoundTag()));
        h.assertTrue(restored.character(p.getUUID(),r.rules).stats.constitution==0,"Derived stats were serialized as base stats");
        r.transition(p);h.assertTrue(p.getMaxHealth()==368,"Transition applied the same gear bonus twice");done(h,p);
    }

    @GameTest(template="test_arena",timeoutTicks=40,batch="native_equipment")
    public static void originalTherapyAmuletChangesExistingCustomSkillAndUnequipRestoresIt(GameTestHelper h){
        var p=player(h,"native-derived-heal");var r=RpgServer.get(p.server);RpgEquipmentSets.set(p,AMULET,item(p,AMULET,"heal"));r.syncProgress(p);
        var s=new SkillDefinition();s.id="mirror_moon_engine:native_derived_heal";s.targetMode=SkillDefinition.TargetMode.SELF;s.participatesInGcd=false;s.cooldownTicks=0;s.durationTicks=1;
        var fx=s.effects.get(0);fx.type=SkillDefinition.EffectType.HEAL;fx.amount=0;fx.coefficient=1;fx.canCrit=false;
        try{r.library.publish(s,r.library.revision(s.id));}catch(Exception failure){throw new IllegalStateException(failure);}
        r.character(p).loadout.set(0,s.id);p.setHealth(1);
        h.runAtTickTime(2,()->r.cast(p,new RpgNetwork.Cast(0,-1,0,0,0)));
        h.runAtTickTime(6,()->{
            h.assertTrue(p.getHealth()==32&&p.getMaxHealth()==49,"Original25therapy did not add to actual legacy healing6");
            RpgEquipmentSets.set(p,AMULET,ItemStack.EMPTY);r.trainingReset(p);p.setHealth(1);
        });
        h.runAtTickTime(9,()->r.cast(p,new RpgNetwork.Cast(0,-1,0,0,0)));
        h.runAtTickTime(14,()->{h.assertTrue(p.getHealth()==7&&p.getMaxHealth()==20&&r.character(p).stats.healingPower==0,"Removed therapy persisted or polluted saved stats");done(h,p);});
    }

    @GameTest(template="test_arena",timeoutTicks=40,batch="native_equipment")
    public static void nativeFullGearHealthExceedsVanillaCapOnlyForEngineModifiedInstances(GameTestHelper h){
        var p=player(h,"native-health-range");var ordinary=player(h,"native-ordinary-cap");var r=RpgServer.get(p.server);
        ordinary.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(5000);
        h.assertTrue(ordinary.getMaxHealth()==1024,"RPG health support changed unrelated attribute instances");
        equip(p,"full-health");r.syncProgress(p);h.assertTrue(p.getMaxHealth()>1024,"Native health was silently capped at1024");
        h.assertTrue(p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).getModifier(RpgAttributeLimits.HEALTH_ID)!=null,"Native health did not use the persistent engine modifier identity");
        for(var position:Jx3EquipmentSlot.values())RpgEquipmentSets.set(p,position,ItemStack.EMPTY);r.syncProgress(p);
        h.assertTrue(p.getMaxHealth()==20&&ordinary.getMaxHealth()==1024,"Removing gear did not restore the original health range");done(h,p,ordinary);
    }

    @GameTest(template="test_arena",timeoutTicks=40,batch="native_equipment")
    public static void futureEquipmentDataDoesNotCrashStatRefreshOrChangeOtherPlayer(GameTestHelper h){
        var a=player(h,"native-derived-future");var b=player(h,"native-derived-private");var r=RpgServer.get(a.server);
        RpgEquipmentSets.set(b,CHEST,item(b,CHEST,"private"));r.syncProgress(b);
        var future=new CompoundTag();future.putInt("Version",999);future.putString("payload","retain");RpgEquipmentSets.persisted(a).put(RpgEquipmentSets.KEY,future.copy());
        r.syncProgress(a);r.syncProgress(b);h.assertTrue(saved(a).equals(future)&&a.getMaxHealth()==20&&b.getMaxHealth()==368,"Future data or one UUID changed another player's modifiers");done(h,a,b);
    }

    @GameTest(template="test_arena",timeoutTicks=45,batch="native_equipment")
    public static void explicitGameplayHeartSelectsOneSwordWhileUiGroupingCannotGrantBonuses(GameTestHelper h){
        var p=player(h,"native-active-sword");var r=RpgServer.get(p.server);
        try{RpgEquipmentSets.set(p,MELEE_WEAPON,RpgNativeEquipment.create(6,367));RpgEquipmentSets.set(p,BIG_SWORD,RpgNativeEquipment.create(6,613));}
        catch(Exception failure){throw new IllegalStateException(failure);}
        var displayOnly=new SkillDefinition();displayOnly.id="mirror_moon_engine:native_ui_only_sword";displayOnly.ui.mountKungfuId=10145;displayOnly.ui.schoolId=6;
        var heart=new SkillDefinition();heart.id="mirror_moon_engine:native_actual_heavy_heart";heart.kungfu.mountId=10145;heart.ui.mountKungfuId=10145;heart.ui.schoolId=6;heart.effects.clear();heart.targetMode=SkillDefinition.TargetMode.SELF;heart.participatesInGcd=false;
        try{r.library.publish(displayOnly,r.library.revision(displayOnly.id));r.library.publish(heart,r.library.revision(heart.id));}catch(Exception failure){throw new IllegalStateException(failure);}
        r.character(p).activeKungfu=displayOnly.id;r.syncProgress(p);
        h.assertTrue(p.getMaxHealth()==26,"Stored heavy weapon or UI-only mount metadata granted its732vitality");
        h.assertTrue(r.activateKungfu(p,new RpgNetwork.ActivateKungfu(heart.id,"",r.library.revision(heart.id))),"Explicit native gameplay heart could not activate");
        h.assertTrue(p.getMaxHealth()==752,"Switching to native heavy heart did not select exactly one weapon");
        h.assertTrue(!RpgEquipmentSets.get(p,MELEE_WEAPON).isEmpty()&&!RpgEquipmentSets.get(p,BIG_SWORD).isEmpty(),"Stat selection moved or destroyed a stored weapon");done(h,p);
    }
}
