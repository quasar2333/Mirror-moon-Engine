package com.ultimate_kevin.mirror_moon_engine.rpg.runtime;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork;
import net.minecraft.gametest.framework.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.*;
import java.util.*;

/** Real server costs, casting and persistence for the original guide's single confirmation. */
@GameTestHolder("mirror_moon_kungfu")
@PrefixGameTestTemplate(false)
public final class TalentRecommendationGameTests {
    private record Fixture(ServerPlayer player, RpgServer runtime, SkillDefinition heart,
                           List<SkillDefinition> skills, String regular, String mixed) {
        PlayerProgress.Character character() { return runtime.character(player); }
        SkillDefinition skill(String suffix) { return skills.stream().filter(s -> s.id.endsWith("/" + suffix)).findFirst().orElseThrow(); }
        TalentRecommendation quote(boolean replace) {
            var ids = List.of(skill("r").id, skill("d").id, skill("b").id, skill("a").id);
            var revisions = new LinkedHashMap<String, Integer>(); revisions.put(heart.id, runtime.library.revision(heart.id));
            ids.forEach(id -> revisions.put(id, runtime.library.revision(id)));
            return new TalentRecommendation(UUID.randomUUID(), heart.id, character().talentPlan,
                    TalentRecommendation.fingerprint(character().talents), 6, ids, revisions, replace);
        }
    }
    private static SkillDefinition heal(String id, String heart, int mount) {
        var s = new SkillDefinition(); s.id = id; s.name = "Guide server regression";
        s.ui.schoolId = 1; s.ui.mountKungfuId = mount; s.kungfu.required = heart;
        s.targetMode = SkillDefinition.TargetMode.SELF; s.gcdGroup = SkillDefinition.GcdGroup.NONE;
        s.participatesInGcd = false; s.durationTicks = 1; s.cooldownTicks = 100; s.costs.clear();
        var effect = s.effects.get(0); effect.type = SkillDefinition.EffectType.HEAL; effect.recipient = SkillDefinition.Recipient.CASTER;
        effect.amount = 2; effect.coefficient = 0; effect.canCrit = false;
        return s;
    }
    private static ServerPlayer player(GameTestHelper h, String name) {
        var p = new net.minecraftforge.common.util.FakePlayer(h.getLevel(), new com.mojang.authlib.GameProfile(UUID.randomUUID(), name)) {
            @Override public boolean isInvulnerableTo(net.minecraft.world.damagesource.DamageSource source) { return false; }
        };
        var at = h.absoluteVec(new Vec3(2.5, 1, 2.5)); h.getLevel().addNewPlayer(p);
        p.moveTo(at.x, at.y, at.z, 0, 0); p.setNoGravity(true); p.setGameMode(GameType.SURVIVAL);
        RpgServer.get(p.server).trainingReset(p); return p;
    }
    private static Fixture fixture(GameTestHelper h, int mount) {
        var p = player(h, "guide-" + mount); var r = RpgServer.get(p.server); var c = r.character(p);
        String prefix = "mirror_moon_engine:test_guide_" + mount + "/";
        var heart = new SkillDefinition(); heart.id = prefix + "heart"; heart.name = "Guide test heart";
        heart.ui.schoolId = 1; heart.ui.mountKungfuId = mount; heart.kungfu.mountId = mount;
        heart.targetMode = SkillDefinition.TargetMode.SELF; heart.effects.clear(); heart.costs.clear(); heart.participatesInGcd = false;
        var skills = new ArrayList<SkillDefinition>(); skills.add(heart);
        for (String suffix : List.of("old_r", "r", "a", "b", "c", "d")) {
            var s = heal(prefix + suffix, heart.id, mount); boolean regular = suffix.equals("r") || suffix.equals("old_r");
            s.growth.talentGroup = "test_guide_" + mount + "/" + (regular ? "regular" : "mixed"); s.growth.talentChoices = regular ? 1 : 3;
            s.ui.talentKind = regular ? SkillUi.TalentKind.REGULAR : SkillUi.TalentKind.MIXED;
            s.growth.initiallyLearned = false; s.growth.learnCost = 3; skills.add(s);
        }
        var casting = heal(prefix + "casting", heart.id, mount); casting.castMode = SkillDefinition.CastMode.CAST;
        casting.castTicks = 35; casting.allowMovement = true; skills.add(casting);
        try { for (var s : skills) r.library.publish(s, r.library.revision(s.id)); }
        catch (Exception error) { throw new IllegalStateException(error); }
        c.activeKungfu = heart.id; c.enabled = true; c.stats.level = 130; c.cultivation = 30; c.copper = 456;
        c.loadout = Jx3ActionBarSlots.empty(); c.itemShortcuts.clear(); c.talents.clear(); c.talentPlans.clear(); c.talentPlan = 1;
        for (String suffix : List.of("old_r", "a", "b", "c")) c.skillRanks.put(prefix + suffix, 1);
        c.talents.put("test_guide_" + mount + "/regular", prefix + "old_r");
        for (int i = 0; i < 3; i++) c.talents.put("test_guide_" + mount + "/mixed#" + i, prefix + List.of("a", "b", "c").get(i));
        c.loadout.set(0, prefix + "old_r"); c.loadout.set(1, prefix + "c"); c.loadout.set(127, prefix + "old_r");
        r.trainingReset(p); p.setHealth(10);
        return new Fixture(p, r, heart, skills, "test_guide_" + mount + "/regular", "test_guide_" + mount + "/mixed");
    }
    private static String progress(Fixture f) {
        var c = f.character(); return SkillCodec.GSON.toJson(List.of(c.cultivation, c.talents, c.loadout, c.skillRanks, c.talentPlans));
    }
    private static void done(GameTestHelper h, Fixture f) {
        f.runtime.logout(f.player); f.player.discard();
        try { for (var s : f.skills) f.runtime.library.delete(s.id, f.runtime.library.revision(s.id)); }
        catch (Exception error) { throw new IllegalStateException(error); }
        h.succeed();
    }
    @GameTest(template="test_arena", timeoutTicks=55, batch="kungfu_activation")
    public static void guideAtomicallyLearnsReplacesCastsAndPersistsPerPlayer(GameTestHelper h) {
        var f = fixture(h, 51100); var c = f.character(); var r = f.runtime; var p = f.player;
        var other = player(h, "guide-other"); var beforeOther = SkillCodec.GSON.toJson(r.character(other).talents);
        var quote = f.quote(true);
        h.runAtTickTime(1, () -> r.cast(p, new RpgNetwork.Cast(0, -1, 0, 0, 0)));
        h.runAtTickTime(8, () -> {
            h.assertTrue(p.getHealth() == 12, "Old selected custom skill never executed");
            h.assertTrue(r.recommendTalents(p, quote), "Valid complete recommendation rejected");
            h.assertTrue(c.cultivation == 24 && c.copper == 456, "Aggregate cost did not commit exactly once");
            h.assertTrue(c.talents.get(f.regular).equals(f.skill("r").id)
                    && TalentSelections.selected(c.talents, f.mixed).equals(List.of(f.skill("a").id, f.skill("b").id, f.skill("d").id)), "Ordinary/mixed selection order is wrong");
            h.assertTrue(c.loadout.get(0).equals(f.skill("r").id) && c.loadout.get(1).equals(f.skill("d").id)
                    && c.loadout.get(127).equals(f.skill("r").id), "Automatic shortcut replacement missed another bar");
            h.assertTrue(c.clock.recovery().containsKey(f.skill("old_r").id), "Recommendation reset the old skill cooldown");
        });
        h.runAtTickTime(15, () -> r.cast(p, new RpgNetwork.Cast(0, -1, 0, 0, 0)));
        h.runAtTickTime(20, () -> {
            h.assertTrue(p.getHealth() == 14 && c.clock.recovery().containsKey(f.skill("r").id), "New custom skill did not cast through the existing backend");
            r.cast(p, new RpgNetwork.Cast(0, -1, 0, 0, 0));
            String before = progress(f); h.assertTrue(!r.recommendTalents(p, quote), "Stale confirmed recommendation replayed");
            h.assertTrue(before.equals(progress(f)), "Rejected replay changed progress");
        });
        h.runAtTickTime(27, () -> {
            h.assertTrue(p.getHealth() == 14, "New shortcut bypassed the existing cooldown");
            var data = p.server.overworld().getDataStorage().computeIfAbsent(PlayerProgress::load, PlayerProgress::new, PlayerProgress.KEY);
            var saved = PlayerProgress.load(data.save(new net.minecraft.nbt.CompoundTag())); var restored = saved.character(p.getUUID(), r.rules);
            h.assertTrue(restored.talents.equals(c.talents) && restored.talentPlans.get(1).equals(c.talents)
                    && restored.loadout.equals(c.loadout) && restored.cultivation == 24, "Recommendation failed real SavedData round trip");
            h.assertTrue(beforeOther.equals(SkillCodec.GSON.toJson(saved.character(other.getUUID(), r.rules).talents)), "Recommendation changed another player's selections");
            r.logout(other); other.discard(); done(h, f);
        });
    }
    @GameTest(template="test_arena", timeoutTicks=100, batch="kungfu_activation")
    public static void guideRejectsStaleCostInsufficientWalletCastingCombatAndSpectator(GameTestHelper h) {
        var f = fixture(h, 51200); var p = f.player; var r = f.runtime; var c = f.character(); var quote = f.quote(true);
        var revisions = new HashMap<>(quote.revisions()); revisions.put(f.skill("d").id, revisions.get(f.skill("d").id) + 1);
        var stale = new TalentRecommendation(quote.requestId(), quote.heart(), quote.plan(), quote.selections(), 6, quote.chosen(), revisions, true);
        h.runAtTickTime(1, () -> reject(h, f, stale, "Stale definition was accepted"));
        h.runAtTickTime(7, () -> { c.cultivation = 5; reject(h, f, quote, "Combined cost allowed partial learning"); });
        h.runAtTickTime(13, () -> {
            c.cultivation = 30;
            var price = new TalentRecommendation(quote.requestId(), quote.heart(), quote.plan(), quote.selections(), 3, quote.chosen(), quote.revisions(), true);
            reject(h, f, price, "Stale quoted price was accepted");
        });
        h.runAtTickTime(19, () -> { r.equip(p, new RpgNetwork.Equip(2, f.skill("casting").id)); r.cast(p, new RpgNetwork.Cast(2, -1, 0, 0, 0)); });
        h.runAtTickTime(25, () -> { h.assertTrue(r.casting(p), "Cast fixture never started"); reject(h, f, quote, "Recommendation interrupted casting"); h.assertTrue(r.casting(p), "Rejected recommendation cancelled casting"); });
        h.runAtTickTime(61, () -> { p.invulnerableTime = 0; h.assertTrue(p.hurt(p.damageSources().genericKill(), 1) && r.inCombat(p), "Real damage did not enter combat"); reject(h, f, quote, "Combat recommendation was accepted"); });
        h.runAtTickTime(67, () -> { r.trainingReset(p); p.setGameMode(GameType.SPECTATOR); reject(h, f, quote, "Spectator recommendation accepted"); });
        h.runAtTickTime(73, () -> { p.setGameMode(GameType.SURVIVAL); c.enabled = false; reject(h, f, quote, "Disabled RPG character learned skills"); });
        h.runAtTickTime(79, () -> { c.enabled = true; h.assertTrue(r.recommendTalents(p, quote), "Valid recommendation did not recover after rejected attempts"); done(h, f); });
    }
    private static void reject(GameTestHelper h, Fixture f, TalentRecommendation quote, String message) {
        String before = progress(f); h.assertTrue(!f.runtime.recommendTalents(f.player, quote), message);
        h.assertTrue(before.equals(progress(f)), "Rejected recommendation partially mutated skills, wallet, plan or bars");
    }
    @GameTest(template="test_arena", timeoutTicks=35, batch="kungfu_activation")
    public static void uncheckedGuideKeepsBindingsAndRejectsStaleSelectionAndPlan(GameTestHelper h) {
        var f = fixture(h, 51300); var c = f.character(); var quote = f.quote(false); var original = List.copyOf(c.loadout);
        h.runAtTickTime(1, () -> { c.talentPlan = 2; reject(h, f, quote, "Old current-plan confirmation was accepted"); });
        h.runAtTickTime(7, () -> { c.talentPlan = 1; c.talents.put(f.regular, f.skill("r").id); reject(h, f, quote, "Old selection snapshot was accepted"); });
        h.runAtTickTime(13, () -> {
            c.talents.put(f.regular, f.skill("old_r").id);
            h.assertTrue(f.runtime.recommendTalents(f.player, quote), "Unchecked auto-replace recommendation failed");
            h.assertTrue(c.loadout.equals(original) && c.cultivation == 24, "Unchecked option replaced bindings or charged the wrong cost"); done(h, f);
        });
    }
}
