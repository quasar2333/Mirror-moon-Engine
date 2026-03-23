package com.ultimate_kevin.mirror_moon_engine.skill.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.ultimate_kevin.mirror_moon_engine.skill.attribute.CombatAttributes;
import com.ultimate_kevin.mirror_moon_engine.skill.buff.BuffContainer;
import com.ultimate_kevin.mirror_moon_engine.skill.buff.BuffDefinition;
import com.ultimate_kevin.mirror_moon_engine.skill.buff.BuffInstance;
import com.ultimate_kevin.mirror_moon_engine.skill.buff.BuffRegistry;
import com.ultimate_kevin.mirror_moon_engine.skill.model.SkillTemplate;
import com.ultimate_kevin.mirror_moon_engine.skill.network.s2c.SkillStateSyncS2CPacket;
import com.ultimate_kevin.mirror_moon_engine.skill.player.ISkillPlayerDataHolder;
import com.ultimate_kevin.mirror_moon_engine.skill.player.SkillPlayerData;
import com.ultimate_kevin.mirror_moon_engine.skill.runtime.SkillTemplateRegistry;
import net.minecraft.command.CommandRegistryAccess;
import net.minecraft.command.argument.IdentifierArgumentType;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.Collection;
import java.util.Map;
import java.util.UUID;

/**
 * /mm 命令注册 — 技能系统管理命令
 *
 * 子命令:
 *   /mm skill equip <slot> <skillId>  — 装备技能到槽位
 *   /mm skill list                    — 列出所有已注册技能
 *   /mm skill unlock <skillId>        — 解锁技能
 *   /mm buff add <buffId> [stacks]    — 给自己施加 Buff
 *   /mm buff remove <buffId>          — 移除指定 Buff
 *   /mm buff list                     — 列出当前所有活跃 Buff
 *   /mm buff clear                    — 清除所有 Buff
 *   /mm attr show                     — 显示当前战斗属性
 *   /mm attr set <attr> <value>       — 设置属性值
 *   /mm status                        — 显示完整状态摘要
 */
public final class MirrorMoonCommand {

    private MirrorMoonCommand() {}

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher,
                                CommandRegistryAccess registryAccess,
                                CommandManager.RegistrationEnvironment environment) {

        dispatcher.register(CommandManager.literal("mm")
                .requires(source -> source.hasPermissionLevel(2))

                // /mm status
                .then(CommandManager.literal("status")
                        .executes(MirrorMoonCommand::showStatus))

                // /mm skill ...
                .then(CommandManager.literal("skill")
                        .then(CommandManager.literal("equip")
                                .then(CommandManager.argument("slot", IntegerArgumentType.integer(0, 11))
                                        .then(CommandManager.argument("skillId", IdentifierArgumentType.identifier())
                                                .suggests((ctx, builder) -> {
                                                    SkillTemplateRegistry.getAllIds().forEach(builder::suggest);
                                                    return builder.buildFuture();
                                                })
                                                .executes(MirrorMoonCommand::equipSkill))))
                        .then(CommandManager.literal("list")
                                .executes(MirrorMoonCommand::listSkills))
                        .then(CommandManager.literal("unlock")
                                .then(CommandManager.argument("skillId", IdentifierArgumentType.identifier())
                                        .suggests((ctx, builder) -> {
                                            SkillTemplateRegistry.getAllIds().forEach(builder::suggest);
                                            return builder.buildFuture();
                                        })
                                        .executes(MirrorMoonCommand::unlockSkill))))

                // /mm buff ...
                .then(CommandManager.literal("buff")
                        .then(CommandManager.literal("add")
                                .then(CommandManager.argument("buffId", IdentifierArgumentType.identifier())
                                        .suggests((ctx, builder) -> {
                                            BuffRegistry.getAllIds().forEach(builder::suggest);
                                            return builder.buildFuture();
                                        })
                                        .executes(ctx -> addBuff(ctx, 1))
                                        .then(CommandManager.argument("stacks", IntegerArgumentType.integer(1, 99))
                                                .executes(ctx -> addBuff(ctx, IntegerArgumentType.getInteger(ctx, "stacks"))))))
                        .then(CommandManager.literal("remove")
                                .then(CommandManager.argument("buffId", IdentifierArgumentType.identifier())
                                        .suggests((ctx, builder) -> {
                                            ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                                            SkillPlayerData d = ISkillPlayerDataHolder.getOrCreate(p);
                                            d.getBuffContainer().getActiveBuffIds().forEach(builder::suggest);
                                            return builder.buildFuture();
                                        })
                                        .executes(MirrorMoonCommand::removeBuff)))
                        .then(CommandManager.literal("list")
                                .executes(MirrorMoonCommand::listBuffs))
                        .then(CommandManager.literal("clear")
                                .executes(MirrorMoonCommand::clearBuffs)))

                // /mm attr ...
                .then(CommandManager.literal("attr")
                        .then(CommandManager.literal("show")
                                .executes(MirrorMoonCommand::showAttributes))
                        .then(CommandManager.literal("set")
                                .then(CommandManager.argument("attr", StringArgumentType.string())
                                        .suggests((ctx, builder) -> {
                                            for (String a : new String[]{"maxHealth", "maxMana", "mana",
                                                    "attackPower", "spellPower", "criticalRate",
                                                    "criticalDamage", "defense", "manaRegen"}) {
                                                builder.suggest(a);
                                            }
                                            return builder.buildFuture();
                                        })
                                        .then(CommandManager.argument("value", FloatArgumentType.floatArg())
                                                .executes(MirrorMoonCommand::setAttribute)))))
        );
    }

    // ——— /mm status ———

    private static int showStatus(CommandContext<ServerCommandSource> ctx) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
        SkillPlayerData data = ISkillPlayerDataHolder.getOrCreate(player);
        CombatAttributes attrs = data.getCombatAttributes();

        msg(player, "§6══════ MirrorMoon 状态 ══════§r");
        msg(player, "§e角色:§r " + data.getActiveCharacterId());
        msg(player, "§e已解锁技能:§r " + data.getUnlockedSkills());

        // 装备的技能
        var charState = data.getActiveCharacterState();
        msg(player, "§e技能槽位:§r");
        charState.equippedSkills().forEach((slot, skillId) ->
                msg(player, "  §7[" + slot + "]§r " + skillId));

        // 属性
        msg(player, "§e---------- 属性 ----------§r");
        msg(player, String.format("  HP: §a%.0f§r  MP: §b%.0f/%.0f§r",
                attrs.getMaxHealth(), attrs.getCurrentMana(), attrs.getMaxMana()));
        msg(player, String.format("  攻击力: §c%.1f§r  法术强度: §d%.1f§r",
                attrs.getAttackPower(), attrs.getSpellPower()));
        msg(player, String.format("  暴击率: §e%.1f%%§r  暴击伤害: §e%.1f%%§r",
                attrs.getCriticalRate() * 100, attrs.getCriticalDamage() * 100));

        // Buff
        msg(player, "§e---------- 活跃 Buff ----------§r");
        BuffContainer bc = data.getBuffContainer();
        if (bc.getBuffCount() == 0) {
            msg(player, "  §7(无)§r");
        } else {
            for (String buffId : bc.getActiveBuffIds()) {
                BuffInstance inst = bc.getBuff(buffId);
                if (inst != null) {
                    msg(player, String.format("  §a%s§r x%d (剩余 %.1fs)",
                            buffId, inst.getCurrentStacks(), inst.getRemainingSeconds()));
                }
            }
        }

        return 1;
    }

    // ——— /mm skill equip <slot> <skillId> ———

    private static int equipSkill(CommandContext<ServerCommandSource> ctx) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
        int slot = IntegerArgumentType.getInteger(ctx, "slot");
        String skillId = IdentifierArgumentType.getIdentifier(ctx, "skillId").toString();

        SkillPlayerData data = ISkillPlayerDataHolder.getOrCreate(player);

        // 检查是否有活跃角色
        if (!data.hasActiveCharacter()) {
            error(player, "请先选择角色（使用 /mm status 查看当前状态）");
            return 0;
        }

        // 验证技能是否存在
        SkillTemplate template = SkillTemplateRegistry.get(skillId);
        if (template == null) {
            error(player, "未知技能: " + skillId);
            msg(player, "§7使用 /mm skill list 查看可用技能§r");
            return 0;
        }

        // 检查该槽位是否已装备相同技能
        String currentInSlot = data.getActiveCharacterState().equippedSkills().get(slot);
        if (skillId.equals(currentInSlot)) {
            msg(player, "§e技能 " + skillId + " 已经在槽位 [" + slot + "]，无需重复装备§r");
            return 0;
        }

        // 提示替换
        boolean wasUnlocked = data.isSkillUnlocked(skillId);
        data.setEquippedSkill(slot, skillId);

        StringBuilder message = new StringBuilder();
        if (currentInSlot != null && !currentInSlot.isEmpty()) {
            message.append("§7槽位 [").append(slot).append("] 原技能 ").append(currentInSlot).append(" 已被替换§r\n");
        }
        message.append("§a技能 ").append(skillId).append(" 已装备到槽位 [").append(slot).append("]§r");
        if (!wasUnlocked) {
            message.append("\n§7（已自动解锁该技能）§r");
        }

        syncAndNotify(player, data, message.toString());
        return 1;
    }

    // ——— /mm skill list ———

    private static int listSkills(CommandContext<ServerCommandSource> ctx) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
        Collection<String> ids = SkillTemplateRegistry.getAllIds();

        msg(player, "§6══════ 已注册技能 (" + ids.size() + ") ══════§r");
        for (String id : ids) {
            SkillTemplate t = SkillTemplateRegistry.get(id);
            if (t != null) {
                msg(player, String.format("  §e%s§r §7[%s %s CD=%dt]§r",
                        id, t.castMode(), t.targetMode(), t.cooldownTicks()));
            }
        }
        return 1;
    }

    // ——— /mm skill unlock <skillId> ———

    private static int unlockSkill(CommandContext<ServerCommandSource> ctx) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
        String skillId = IdentifierArgumentType.getIdentifier(ctx, "skillId").toString();

        // 检查技能是否存在
        SkillTemplate template = SkillTemplateRegistry.get(skillId);
        if (template == null) {
            error(player, "未知技能: " + skillId);
            msg(player, "§7使用 /mm skill list 查看可用技能§r");
            return 0;
        }

        SkillPlayerData data = ISkillPlayerDataHolder.getOrCreate(player);

        // 检查是否已解锁
        if (data.isSkillUnlocked(skillId)) {
            msg(player, "§e技能 " + skillId + " 已经解锁，无需重复操作§r");
            return 0;
        }

        data.unlockSkill(skillId);
        syncAndNotify(player, data, "§a技能 " + skillId + " 已解锁§r");
        return 1;
    }

    // ——— /mm buff add <buffId> [stacks] ———

    private static int addBuff(CommandContext<ServerCommandSource> ctx, int stacks) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
        String buffId = IdentifierArgumentType.getIdentifier(ctx, "buffId").toString();

        BuffDefinition def = BuffRegistry.get(buffId);
        if (def == null) {
            error(player, "未知 Buff: " + buffId);
            msg(player, "§7使用 /mm buff list 查看已注册的 Buff，或检查 Buff ID 拼写§r");
            return 0;
        }

        SkillPlayerData data = ISkillPlayerDataHolder.getOrCreate(player);
        UUID source = player.getUuid();

        for (int i = 0; i < stacks; i++) {
            data.getBuffContainer().addBuff(def, source);
        }

        syncAndNotify(player, data, String.format("§a已施加 Buff: %s x%d (持续 %.1fs)§r",
                buffId, stacks, def.durationTicks() / 20.0f));
        return 1;
    }

    // ——— /mm buff remove <buffId> ———

    private static int removeBuff(CommandContext<ServerCommandSource> ctx) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
        String buffId = IdentifierArgumentType.getIdentifier(ctx, "buffId").toString();

        SkillPlayerData data = ISkillPlayerDataHolder.getOrCreate(player);
        BuffInstance removed = data.getBuffContainer().removeBuff(buffId);
        if (removed == null) {
            error(player, "你没有该 Buff: " + buffId);
            return 0;
        }

        syncAndNotify(player, data, "§c已移除 Buff: " + buffId + "§r");
        return 1;
    }

    // ——— /mm buff list ———

    private static int listBuffs(CommandContext<ServerCommandSource> ctx) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
        SkillPlayerData data = ISkillPlayerDataHolder.getOrCreate(player);
        BuffContainer bc = data.getBuffContainer();

        msg(player, "§6══════ 已注册 Buff ══════§r");
        for (String id : BuffRegistry.getAllIds()) {
            BuffDefinition def = BuffRegistry.get(id);
            if (def != null) {
                msg(player, String.format("  §e%s§r §7[%s max=%d %s %.1fs]§r",
                        id, def.category(), def.maxStacks(), def.stackRule(),
                        def.durationTicks() / 20.0f));
            }
        }

        msg(player, "§6══════ 活跃 Buff (" + bc.getBuffCount() + ") ══════§r");
        for (String buffId : bc.getActiveBuffIds()) {
            BuffInstance inst = bc.getBuff(buffId);
            if (inst != null) {
                msg(player, String.format("  §a%s§r x%d 剩余%.1fs",
                        buffId, inst.getCurrentStacks(), inst.getRemainingSeconds()));
            }
        }
        return 1;
    }

    // ——— /mm buff clear ———

    private static int clearBuffs(CommandContext<ServerCommandSource> ctx) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
        SkillPlayerData data = ISkillPlayerDataHolder.getOrCreate(player);
        int count = data.getBuffContainer().getBuffCount();
        data.getBuffContainer().clear();
        syncAndNotify(player, data, "§c已清除 " + count + " 个 Buff§r");
        return 1;
    }

    // ——— /mm attr show ———

    private static int showAttributes(CommandContext<ServerCommandSource> ctx) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
        CombatAttributes attrs = ISkillPlayerDataHolder.getOrCreate(player).getCombatAttributes();

        msg(player, "§6══════ 战斗属性 ══════§r");
        msg(player, String.format("  §c最大生命: §f%.0f§r", attrs.getMaxHealth()));
        msg(player, String.format("  §b最大蓝量: §f%.0f§r  §b当前蓝量: §f%.0f§r", attrs.getMaxMana(), attrs.getCurrentMana()));
        msg(player, String.format("  §c攻击力: §f%.1f§r  §d法术强度: §f%.1f§r", attrs.getAttackPower(), attrs.getSpellPower()));
        msg(player, String.format("  §e暴击率: §f%.1f%%§r  §e暴击伤害: §f%.1f%%§r",
                attrs.getCriticalRate() * 100, attrs.getCriticalDamage() * 100));
        msg(player, String.format("  §2防御: §f%.1f§r  §b蓝量回复: §f%.1f/s§r", attrs.getDefense(), attrs.getManaRegen()));
        return 1;
    }

    // ——— /mm attr set <attr> <value> ———

    private static int setAttribute(CommandContext<ServerCommandSource> ctx) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
        String attr = StringArgumentType.getString(ctx, "attr");
        float value = FloatArgumentType.getFloat(ctx, "value");

        CombatAttributes attrs = ISkillPlayerDataHolder.getOrCreate(player).getCombatAttributes();

        switch (attr) {
            case "maxHealth" -> attrs.setMaxHealth(value);
            case "maxMana" -> attrs.setMaxMana(value);
            case "mana" -> attrs.setCurrentMana(value);
            case "attackPower" -> attrs.setBaseAttackPower(value);
            case "spellPower" -> attrs.setBaseSpellPower(value);
            case "criticalRate" -> attrs.setCriticalRate(value);
            case "criticalDamage" -> attrs.setCriticalDamage(value);
            case "defense" -> attrs.setDefense(value);
            case "manaRegen" -> attrs.setManaRegen(value);
            default -> {
                error(player, "未知属性: " + attr);
                return 0;
            }
        }

        SkillPlayerData data = ISkillPlayerDataHolder.getOrCreate(player);
        syncAndNotify(player, data, String.format("§a属性 %s 已设为 %.2f§r", attr, value));
        return 1;
    }

    // ——— 工具方法 ———

    private static void syncAndNotify(ServerPlayerEntity player, SkillPlayerData data, String message) {
        long tick = player.getServerWorld().getServer().getTicks();
        SkillStateSyncS2CPacket.send(player, data, tick);
        msg(player, message);
    }

    private static void msg(ServerPlayerEntity player, String text) {
        player.sendMessage(Text.literal(text), false);
    }

    private static void error(ServerPlayerEntity player, String text) {
        player.sendMessage(Text.literal("§c[MirrorMoon] " + text + "§r"), false);
    }
}
