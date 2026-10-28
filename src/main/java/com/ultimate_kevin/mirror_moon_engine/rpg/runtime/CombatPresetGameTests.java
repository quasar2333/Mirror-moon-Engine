package com.ultimate_kevin.mirror_moon_engine.rpg.runtime;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraftforge.gametest.*;
import java.util.*;
import static com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillDefinition.*;

/** Real inventory and combined-operation checks in a disposable, separate library/world. */
@GameTestHolder("mirror_moon_presets")
@PrefixGameTestTemplate(false)
public final class CombatPresetGameTests {
    private static final List<EquipmentSlot> SLOTS = List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST,
            EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND);
    private record Fixture(ServerPlayer p, RpgServer r, SkillDefinition a, SkillDefinition b, SkillDefinition talent, SkillDefinition legacy) {}

    private static ServerPlayer player(GameTestHelper h, String name) {
        var p = new net.minecraftforge.common.util.FakePlayer(h.getLevel(), new com.mojang.authlib.GameProfile(UUID.randomUUID(), name)) {
            @Override public boolean isInvulnerableTo(net.minecraft.world.damagesource.DamageSource source) { return false; }
        };
        var pos = h.absolutePos(new net.minecraft.core.BlockPos(2, 1, 2));
        h.getLevel().addNewPlayer(p);p.moveTo(pos.getX() + .5, pos.getY(), pos.getZ() + .5, 0, 0);p.setNoGravity(true);
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);RpgServer.get(p.server).trainingReset(p);return p;
    }

    private static Fixture fixture(GameTestHelper h, int base) {
        var p = player(h, "preset-" + base);var r = RpgServer.get(p.server);var hearts = new ArrayList<SkillDefinition>();
        for (int i = 0; i < 2; i++) {
            var s = new SkillDefinition();s.id = "mirror_moon_engine:preset_heart_" + (base + i);s.name = "预设心法" + i;
            s.ui.schoolId = 1;s.ui.mountKungfuId = base + i;s.kungfu.mountId = base + i;
            s.targetMode = TargetMode.SELF;s.effects.clear();s.participatesInGcd = false;s.cooldownTicks = 40;hearts.add(s);
        }
        var talent = new SkillDefinition();talent.id = "mirror_moon_engine:preset_talent_" + base;
        talent.growth.talentGroup = "preset_" + base;talent.targetMode = TargetMode.SELF;
        talent.ui.schoolId=1;talent.ui.mountKungfuId=base;talent.kungfu.required=hearts.get(0).id;
        var legacy = new SkillDefinition();legacy.id = "mirror_moon_engine:preset_legacy_" + base;legacy.targetMode = TargetMode.SELF;
        legacy.participatesInGcd = false;legacy.cooldownTicks = 200;legacy.costs.clear();legacy.effects.get(0).type = EffectType.HEAL;
        legacy.effects.get(0).recipient = Recipient.CASTER;legacy.effects.get(0).amount = 2;legacy.effects.get(0).coefficient = 0;
        legacy.effects.get(0).canCrit = false;legacy.durationTicks = 1;
        try {for (var s : List.of(hearts.get(0), hearts.get(1), talent, legacy)) r.library.publish(s, r.library.revision(s.id));}
        catch (Exception failure) {throw new RuntimeException(failure);}
        var c = r.character(p);c.activeKungfu = "";c.loadout = Jx3ActionBarSlots.empty();c.loadout.set(0, legacy.id);
        c.stats.level=130;c.copper = 777;c.coin = 42;c.cultivation = 53;c.talentPlans.put(5, Map.of(talent.growth.talentKey(), talent.id));
        c.itemShortcuts.put(16, Jx3ItemShortcut.of(new ItemStack(Items.APPLE)));p.setHealth(10);
        return new Fixture(p,r,hearts.get(0),hearts.get(1),talent,legacy);
    }

    private static ItemStack tagged(Item item, int count, String id) {
        var stack = new ItemStack(item,count);stack.getOrCreateTag().putString("preset_owner",id);
        if (stack.isDamageableItem()) stack.setDamageValue(3);return stack;
    }
    private static void worn(ServerPlayer p, ItemStack... values) {
        for (int i = 0; i < SLOTS.size(); i++) p.setItemSlot(SLOTS.get(i), i < values.length ? values[i].copy() : ItemStack.EMPTY);
    }
    private static List<ItemStack> worn(ServerPlayer p) { return SLOTS.stream().map(s -> p.getItemBySlot(s).copy()).toList(); }
    private static boolean sameWorn(ServerPlayer p, List<ItemStack> expected) {
        for (int i = 0; i < SLOTS.size(); i++) if (!ItemStack.matches(expected.get(i), p.getItemBySlot(SLOTS.get(i)))) return false;
        return true;
    }
    private static CompoundTag stored(ServerPlayer p) {
        return p.getPersistentData().getCompound(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG).getCompound(RpgEquipmentSets.KEY).copy();
    }
    private static void setStored(ServerPlayer p, CompoundTag value) {
        p.getPersistentData().getCompound(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG).put(RpgEquipmentSets.KEY,value);
    }
    private static void swap(GameTestHelper h, ServerPlayer p, int target) {
        var change = RpgEquipmentSets.prepare(p,target,RpgEquipmentSets.active(p),RpgEquipmentSets.revision(p));
        h.assertTrue(change.valid(),change.failure());change.commit().run();
    }
    private static void done(GameTestHelper h, ServerPlayer... players) {
        for (var p : players) {RpgServer.get(p.server).logout(p);p.discard();}h.succeed();
    }

    @GameTest(template="test_arena",timeoutTicks=50,batch="combat_presets")
    public static void fourRealSetsPreserveEveryItemNbtAndPlayerSave(GameTestHelper h) {
        var p = player(h,"equipment-cycle");var helmet = tagged(Items.DIAMOND_HELMET,1,p.getUUID().toString());
        helmet.enchant(Enchantments.UNBREAKING,2);worn(p,helmet,ItemStack.EMPTY,ItemStack.EMPTY,ItemStack.EMPTY,
                tagged(Items.APPLE,64,"hand-one"),tagged(Items.SHIELD,1,"off-one"));
        var first = worn(p);swap(h,p,2);h.assertTrue(SLOTS.stream().allMatch(s -> p.getItemBySlot(s).isEmpty()),"New set copied worn items");
        worn(p,tagged(Items.GOLDEN_HELMET,1,"two"),ItemStack.EMPTY,ItemStack.EMPTY,ItemStack.EMPTY,tagged(Items.DIAMOND_SWORD,1,"two-hand"));
        var second = worn(p);swap(h,p,3);
        worn(p,ItemStack.EMPTY,ItemStack.EMPTY,ItemStack.EMPTY,tagged(Items.IRON_BOOTS,1,"three"),tagged(Items.ENDER_PEARL,3,"three-hand"));
        var third = worn(p);swap(h,p,4);
        worn(p,ItemStack.EMPTY,tagged(Items.DIAMOND_CHESTPLATE,1,"four"),ItemStack.EMPTY,ItemStack.EMPTY,ItemStack.EMPTY,tagged(Items.STONE,7,"four-off"));
        var fourth = worn(p);swap(h,p,1);h.assertTrue(sameWorn(p,first),"First full NBT set changed");
        swap(h,p,2);h.assertTrue(sameWorn(p,second),"Second set changed");swap(h,p,3);h.assertTrue(sameWorn(p,third),"Third set changed");
        swap(h,p,4);h.assertTrue(sameWorn(p,fourth),"Fourth set changed");swap(h,p,1);
        h.assertTrue(RpgEquipmentSets.occupied(p).equals(List.of(3,2,2,2)),"A set duplicated or lost items");
        var saved = p.saveWithoutId(new CompoundTag());
        h.assertTrue(saved.getCompound("ForgeData").getCompound(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG)
                .getCompound(RpgEquipmentSets.KEY).equals(stored(p)),"Player save omitted inactive items");
        var replacement = player(h,"equipment-clone");RpgEquipmentSets.clone(p,replacement);
        swap(h,replacement,2);h.assertTrue(sameWorn(replacement,second),"Respawn clone omitted backup NBT");done(h,p,replacement);
    }

    @GameTest(template="test_arena",timeoutTicks=30,batch="combat_presets")
    public static void preparedEquipmentChangeCannotReplayOrOverwriteNewerWornItems(GameTestHelper h) {
        var p = player(h,"equipment-stale");p.setItemSlot(EquipmentSlot.MAINHAND,tagged(Items.APPLE,64,"stale"));
        var before = stored(p);var stale = RpgEquipmentSets.prepare(p,2,1,0);p.getMainHandItem().shrink(1);
        boolean rejected = false;try {stale.commit().run();}catch (IllegalStateException expected) {rejected = true;}
        h.assertTrue(rejected && stored(p).equals(before) && p.getMainHandItem().getCount()==63,"Old preparation overwrote current equipment");
        var valid = RpgEquipmentSets.prepare(p,2,1,0);valid.commit().run();var after = stored(p);
        rejected = false;try {valid.commit().run();}catch (IllegalStateException expected) {rejected = true;}
        h.assertTrue(rejected && stored(p).equals(after) && p.getMainHandItem().isEmpty(),"Repeated commit duplicated gear");
        h.assertTrue(!RpgEquipmentSets.prepare(p,3,1,0).valid(),"Stale active set/version accepted");swap(h,p,1);
        h.assertTrue(p.getMainHandItem().getCount()==63,"Item count changed during rejected replay");done(h,p);
    }

    @GameTest(template="test_arena",timeoutTicks=35,batch="combat_presets")
    public static void cursesCarriedStackAndForeignMenusRejectWholeGearSwap(GameTestHelper h) {
        var p = player(h,"equipment-guard");var helmet = new ItemStack(Items.DIAMOND_HELMET);helmet.enchant(Enchantments.BINDING_CURSE,1);
        p.setItemSlot(EquipmentSlot.HEAD,helmet);p.setItemSlot(EquipmentSlot.MAINHAND,tagged(Items.APPLE,7,"guard"));
        var before = stored(p);h.assertTrue(!RpgEquipmentSets.prepare(p,2,1,0).valid(),"Binding curse was bypassed");
        p.setItemSlot(EquipmentSlot.HEAD,ItemStack.EMPTY);p.inventoryMenu.setCarried(new ItemStack(Items.STONE));
        h.assertTrue(!RpgEquipmentSets.prepare(p,2,1,0).valid(),"Carried stack allowed equipment swap");p.inventoryMenu.setCarried(ItemStack.EMPTY);
        p.containerMenu = net.minecraft.world.inventory.ChestMenu.threeRows(9,p.getInventory());
        h.assertTrue(!RpgEquipmentSets.prepare(p,2,1,0).valid(),"Foreign transaction menu allowed equipment swap");p.containerMenu = p.inventoryMenu;
        h.assertTrue(stored(p).equals(before) && p.getMainHandItem().getCount()==7,"Rejected gear swap mutated backup or hand");done(h,p);
    }

    @GameTest(template="test_arena",timeoutTicks=30,batch="combat_presets")
    public static void unknownEquipmentNbtIsRetainedAndCannotBreakOtherState(GameTestHelper h) {
        var p = player(h,"equipment-future");var value = new CompoundTag();value.putInt("Version",1);value.putInt("Active",1);value.putLong("Revision",0);
        var entries = new ListTag();var unknown = new CompoundTag();unknown.putString("id","absent_mod:relic");unknown.putByte("Count",(byte)1);
        unknown.putInt("Set",2);unknown.putInt("Slot",0);entries.add(unknown);value.put("Items",entries);setStored(p,value.copy());
        h.assertTrue(!RpgServer.get(p.server).equipmentSet(p,2,1,0),"Unknown item was silently discarded");
        h.assertTrue(stored(p).equals(value) && Boolean.FALSE.equals(RpgEquipmentSets.snapshot(p).get("available")),"Original unknown item data changed");
        value.putInt("Version",3);value.put("Items",new ListTag());setStored(p,value.copy());boolean rejected = false;
        try {RpgEquipmentSets.prepare(p,2,1,0);}catch (IllegalArgumentException expected) {rejected = true;}
        h.assertTrue(rejected && stored(p).equals(value),"Future save version was overwritten");done(h,p);
    }

    @GameTest(template="test_arena",timeoutTicks=55,batch="combat_presets")
    public static void combinedPresetAppliesHeartEquipmentTalentAndPageWithoutReplacingSkills(GameTestHelper h) {
        var f = fixture(h,60100);var p = f.p;var r = f.r;var c = r.character(p);
        p.setItemSlot(EquipmentSlot.HEAD,tagged(Items.IRON_HELMET,1,"one"));swap(h,p,2);
        p.setItemSlot(EquipmentSlot.HEAD,tagged(Items.GOLDEN_HELMET,1,"two"));p.setItemSlot(EquipmentSlot.MAINHAND,tagged(Items.DIAMOND_SWORD,1,"two-hand"));
        var expected = worn(p);swap(h,p,1);var skills = List.copyOf(c.loadout);var itemSlots = Map.copyOf(c.itemShortcuts);
        var preset = new CombatPreset(f.a.id,2,5,5,5);var ready = new long[1];
        h.runAtTickTime(1,() -> h.assertTrue(r.saveCombatPreset(p,6,0,preset,r.library.revision(f.a.id)),"Valid sixth preset did not save"));
        h.runAtTickTime(5,() -> r.cast(p,new RpgNetwork.Cast(0,-1,0,0,0)));
        h.runAtTickTime(10,() -> {h.assertTrue(p.getHealth()==12,"Existing custom skill did not execute");ready[0]=c.clock.recovery().get(f.legacy.id).get(0);
            h.assertTrue(c.activeKungfu.isEmpty() && RpgEquipmentSets.active(p)==1 && c.talents.isEmpty(),"Editing preset changed live gameplay");});
        h.runAtTickTime(13,() -> h.assertTrue(r.applyCombatPreset(p,6,1,"",r.library.revision(f.a.id),RpgEquipmentSets.revision(p)),"Combined preset rejected"));
        h.runAtTickTime(17,() -> {
            h.assertTrue(c.activeKungfu.equals(f.a.id) && RpgEquipmentSets.active(p)==2 && sameWorn(p,expected),"Actual heart/equipment not applied");
            h.assertTrue(c.talentPlan==5 && c.talents.equals(c.talentPlans.get(5)) && c.presetPage==5 && c.presetPageSequence==1,"Talent/page references not applied");
            h.assertTrue(c.loadout.equals(skills) && c.itemShortcuts.equals(itemSlots) && c.clock.recovery().get(f.legacy.id).get(0)==ready[0],"Preset replaced bindings or reset cooldown");
            h.assertTrue(c.copper==777 && c.coin==42 && c.cultivation==53,"Preset charged unrelated currency");
            var data = p.server.overworld().getDataStorage().computeIfAbsent(PlayerProgress::load,PlayerProgress::new,PlayerProgress.KEY);
            var loaded = PlayerProgress.load(data.save(new CompoundTag())).character(p.getUUID(),r.rules);
            h.assertTrue(loaded.combatPresets.equals(Map.of(6,preset)) && loaded.presetPage==5 && loaded.presetPageSequence==1,"Preset persistence failed");done(h,p);
        });
    }

    @GameTest(template="test_arena",timeoutTicks=65,batch="combat_presets")
    public static void rejectedCombinedChangesLeaveEverySubsystemUntouched(GameTestHelper h) {
        var f = fixture(h,60200);var p = f.p;var r = f.r;var c = r.character(p);
        p.setItemSlot(EquipmentSlot.MAINHAND,tagged(Items.APPLE,7,"one"));swap(h,p,2);
        p.setItemSlot(EquipmentSlot.HEAD,tagged(Items.DIAMOND_HELMET,1,"two"));swap(h,p,1);
        var worn = worn(p);var backups = stored(p);c.combatPresets.put(1,new CombatPreset(f.a.id,2,5,5,0));c.combatPresetRevision=1;
        var other = player(h,"preset-other");c.skillRanks.put(f.a.id,0);
        h.runAtTickTime(1,() -> h.assertTrue(!r.applyCombatPreset(p,1,1,"",r.library.revision(f.a.id),RpgEquipmentSets.revision(p)),"Unlearned heart accepted"));
        h.runAtTickTime(5,() -> {c.skillRanks.put(f.a.id,1);c.talentPlans.put(5,Map.of("unloaded","absent:talent"));h.assertTrue(!r.applyCombatPreset(p,1,1,"",r.library.revision(f.a.id),RpgEquipmentSets.revision(p)),"Unresolved talent plan accepted");});
        h.runAtTickTime(9,() -> {c.talentPlans.put(5,Map.of(f.talent.growth.talentKey(),f.talent.id));h.assertTrue(!r.applyCombatPreset(p,1,0,"",r.library.revision(f.a.id),RpgEquipmentSets.revision(p)),"Stale preset revision accepted");});
        h.runAtTickTime(13,() -> h.assertTrue(!r.applyCombatPreset(p,1,1,"",r.library.revision(f.a.id)-1,RpgEquipmentSets.revision(p)),"Stale heart definition accepted"));
        h.runAtTickTime(17,() -> h.assertTrue(!r.applyCombatPreset(p,1,1,f.b.id,r.library.revision(f.a.id),RpgEquipmentSets.revision(p)),"Stale current heart accepted"));
        h.runAtTickTime(21,() -> h.assertTrue(!r.applyCombatPreset(p,1,1,"",r.library.revision(f.a.id),RpgEquipmentSets.revision(p)-1),"Stale gear revision accepted"));
        h.runAtTickTime(25,() -> {p.inventoryMenu.setCarried(new ItemStack(Items.STONE));h.assertTrue(!r.applyCombatPreset(p,1,1,"",r.library.revision(f.a.id),RpgEquipmentSets.revision(p)),"Carried stack bypassed combined preflight");p.inventoryMenu.setCarried(ItemStack.EMPTY);});
        h.runAtTickTime(29,() -> {
            h.assertTrue(c.activeKungfu.isEmpty() && c.talents.isEmpty() && c.presetPageSequence==0 && c.presetPage==0,"Rejected operation partly applied gameplay");
            h.assertTrue(sameWorn(p,worn) && stored(p).equals(backups) && c.copper==777 && c.coin==42,"Rejected operation changed items/wallet");
            h.assertTrue(r.character(other).combatPresets.isEmpty() && RpgEquipmentSets.active(other)==1,"Preset data escaped owner UUID");done(h,p,other);
        });
    }

    @GameTest(template="test_arena",timeoutTicks=45,batch="combat_presets")
    public static void heartRequirementsUseProjectedGearBeforeAtomicCommit(GameTestHelper h) {
        var f = fixture(h,60300);var p = f.p;var r = f.r;var c = r.character(p);
        for (var heart : List.of(f.a,f.b)) {
            var group = new SkillRequirements.Group();var held = new SkillRequirements.Predicate();held.kind=SkillRequirements.Kind.HELD_ITEM;held.key="minecraft:diamond_sword";
            group.predicates.add(held);heart.castRequirements.groups.add(group);
            try {r.library.publish(heart,r.library.revision(heart.id));}catch (Exception failure) {throw new RuntimeException(failure);}
        }
        swap(h,p,2);p.setItemSlot(EquipmentSlot.MAINHAND,tagged(Items.DIAMOND_SWORD,1,"projected"));swap(h,p,1);
        c.combatPresets.put(1,new CombatPreset(f.a.id,2,0,3,0));c.combatPresets.put(2,new CombatPreset(f.b.id,1,0,4,1));c.combatPresetRevision=1;
        h.runAtTickTime(1,() -> h.assertTrue(r.applyCombatPreset(p,1,1,"",r.library.revision(f.a.id),RpgEquipmentSets.revision(p)),"New gear requirement used old empty hand"));
        h.runAtTickTime(7,() -> {
            var saved = stored(p);h.assertTrue(!r.applyCombatPreset(p,2,1,f.a.id,r.library.revision(f.b.id),RpgEquipmentSets.revision(p)),"Old sword incorrectly authorized new empty hand");
            h.assertTrue(c.activeKungfu.equals(f.a.id),"Failed projected requirement changed current heart");
            h.assertTrue(RpgEquipmentSets.active(p)==2 && stored(p).equals(saved),"Failed projected requirement changed equipment");
            h.assertTrue(c.presetPage==3 && c.presetPageSequence==1,"Failed projected requirement changed page intent");
            // State queries initialize an empty recovery queue; only a nonempty queue spends a cooldown.
            h.assertTrue(c.clock.recovery().getOrDefault(f.b.id,List.of()).isEmpty(),"Failed projected requirement spent a cooldown");done(h,p);
        });
    }

    @GameTest(template="test_arena",timeoutTicks=85,batch="combat_presets")
    public static void nativeFeesAndIndependentHeartBooksCommitWithRealEquipmentOrRejectTogether(GameTestHelper h)throws Exception {
        var f=fixture(h,60400);var p=f.p;var r=f.r;var c=r.character(p);var definitions=new LinkedHashMap<String,SkillDefinition>();
        f.a.kungfu.mountId=10026;f.a.ui.mountKungfuId=10026;f.b.kungfu.mountId=10062;f.b.ui.mountKungfuId=10062;
        f.talent.ui.mountKungfuId=10026;f.talent.ui.originalSkillId=24896;
        var second=SkillCodec.decode(SkillCodec.encode(f.talent));second.id="mirror_moon_engine:preset_talent_new_60400";second.ui.originalSkillId=30654;
        var b=SkillCodec.decode(SkillCodec.encode(f.talent));b.id="mirror_moon_engine:preset_talent_b_60400";b.ui.mountKungfuId=10062;b.ui.originalSkillId=0;b.kungfu.required=f.b.id;
        for(var skill:List.of(f.a,f.b,f.talent,second,b))r.library.publish(skill,r.library.revision(skill.id));
        r.library.all().forEach(skill->definitions.put(skill.id,skill));
        c.activeKungfu=f.a.id;c.talentPlan=1;c.talents.clear();c.talentPlans.clear();c.heartTalentPlans.clear();c.cultivation=1000;
        c.talents.put(f.talent.growth.talentKey(),f.talent.id);c.talentPlans.put(2,new LinkedHashMap<>(Map.of(second.growth.talentKey(),second.id)));HeartTalentPlans.capture(c,definitions);
        HeartTalentPlans.activate(c,f.b.id,definitions);c.talentPlan=4;c.talents.put(b.growth.talentKey(),b.id);HeartTalentPlans.capture(c,definitions);
        c.talentPlans.put(2,new LinkedHashMap<>(Map.of(b.growth.talentKey(),b.id)));
        worn(p,tagged(Items.IRON_HELMET,1,"native-one"));swap(h,p,2);worn(p,tagged(Items.GOLDEN_HELMET,1,"native-two"),ItemStack.EMPTY,ItemStack.EMPTY,ItemStack.EMPTY,tagged(Items.DIAMOND_SWORD,1,"native-two-hand"));
        var expected=worn(p);swap(h,p,1);var original=worn(p);var backup=stored(p);var bindings=List.copyOf(c.loadout);
        c.combatPresets.put(1,new CombatPreset(f.a.id,2,2,3,0));c.combatPresets.put(2,new CombatPreset(f.b.id,1,0,4,0));c.combatPresets.put(3,new CombatPreset(f.a.id,2,0,5,0));c.combatPresetRevision=1;
        h.runAtTickTime(1,()->{
            c.cultivation=299;String books=SkillCodec.GSON.toJson(c.heartTalentPlans);
            h.assertTrue(!r.applyCombatPreset(p,1,1,f.b.id,r.library.revision(f.a.id),RpgEquipmentSets.revision(p)),"Preset bypassed the original300 fee");
            h.assertTrue(c.activeKungfu.equals(f.b.id)&&c.talentPlan==4&&c.cultivation==299&&books.equals(SkillCodec.GSON.toJson(c.heartTalentPlans))&&sameWorn(p,original)&&stored(p).equals(backup),"Insufficient fee partly changed heart/plan/gear");
        });
        h.runAtTickTime(6,()->{
            c.cultivation=1000;h.assertTrue(!r.applyCombatPreset(p,1,1,f.b.id,r.library.revision(f.a.id),RpgEquipmentSets.revision(p)-1),"Stale gear accepted");
            h.assertTrue(c.cultivation==1000&&c.activeKungfu.equals(f.b.id)&&sameWorn(p,original)&&stored(p).equals(backup),"Rejected gear spent native fee or changed the heart");
        });
        h.runAtTickTime(11,()->{
            h.assertTrue(r.applyCombatPreset(p,1,1,f.b.id,r.library.revision(f.a.id),RpgEquipmentSets.revision(p)),"Native per-heart preset did not commit");
            h.assertTrue(c.activeKungfu.equals(f.a.id)&&c.talentPlan==2&&c.talents.get(second.growth.talentKey()).equals(second.id)&&c.cultivation==700&&sameWorn(p,expected),"Wrong heart book/native fee/equipment committed");
            h.assertTrue(c.loadout.equals(bindings)&&c.heartTalentPlans.get(f.b.id).current==4&&c.heartTalentPlans.get(f.b.id).plans.get(4).containsValue(b.id),"Preset overwrote old skills or the other heart book");
        });
        h.runAtTickTime(18,()->{
            h.assertTrue(r.applyCombatPreset(p,2,1,f.a.id,r.library.revision(f.b.id),RpgEquipmentSets.revision(p)),"Preset without a plan could not restore heart B");
            h.assertTrue(c.talentPlan==4&&c.talents.containsValue(b.id)&&c.cultivation==700&&sameWorn(p,original),"Unspecified plan lost heart B or charged again");
        });
        h.runAtTickTime(56,()->{
            h.assertTrue(r.applyCombatPreset(p,3,1,f.b.id,r.library.revision(f.a.id),RpgEquipmentSets.revision(p)),"Returning heart A preset failed after cooldown");
            h.assertTrue(c.talentPlan==2&&c.talents.containsValue(second.id)&&c.cultivation==700&&sameWorn(p,expected),"Returning heart A lost its plan or charged again");
        });
        h.runAtTickTime(65,()->{
            var data=p.server.overworld().getDataStorage().computeIfAbsent(PlayerProgress::load,PlayerProgress::new,PlayerProgress.KEY);
            var saved=PlayerProgress.load(data.save(new CompoundTag())).character(p.getUUID(),r.rules);
            h.assertTrue(SkillCodec.GSON.toJson(saved.heartTalentPlans).equals(SkillCodec.GSON.toJson(c.heartTalentPlans))&&saved.cultivation==700&&saved.presetPage==5&&saved.presetPageSequence==3,"Combined plan books/cost/page did not persist");done(h,p);
        });
    }
}
