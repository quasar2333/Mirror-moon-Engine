package com.ultimate_kevin.mirror_moon_engine.skill.client;

import com.ultimate_kevin.mirror_moon_engine.button.CustomButton;
import com.ultimate_kevin.mirror_moon_engine.button.CustomButtonConfig;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.Window;

import java.util.List;
import java.util.Set;

/**
 * 技能按钮桥接器
 * 1) 角色切换时自动为已解锁技能创建CustomButton
 * 2) 每帧同步ClientSkillData的技能状态到CustomButton
 */
@Environment(EnvType.CLIENT)
public class SkillButtonBridge {

    // 缓存上次同步时的状态，避免每帧重复创建
    private static String lastCharacterId = "";
    private static int lastUnlockedCount = 0;
    private static int lastEquippedCount = 0;

    /**
     * 每帧调用，同步所有技能按钮的运行时状态
     */
    public static void syncAll() {
        ClientSkillData data = ClientSkillData.getInstance();
        if (!data.hasCharacter()) return;

        // 检测角色切换、解锁变化、装备变化 → 自动创建/更新按钮
        String charId = data.getCharacterId();
        int unlockedCount = data.getUnlockedSkills().size();
        int equippedCount = countEquippedSlots(data);
        if (!charId.equals(lastCharacterId) || unlockedCount != lastUnlockedCount
                || equippedCount != lastEquippedCount) {
            lastCharacterId = charId;
            lastUnlockedCount = unlockedCount;
            lastEquippedCount = equippedCount;
            ensureSkillButtons(data);
        }

        // 同步运行时状态
        for (CustomButton btn : CustomButtonConfig.getInstance().buttons) {
            if (!btn.isSkillButton()) continue;
            syncButton(btn, data);
        }
    }

    /**
     * 确保每个技能槽位中的技能都有对应的CustomButton
     */
    private static void ensureSkillButtons(ClientSkillData data) {
        List<CustomButton> buttons = CustomButtonConfig.getInstance().buttons;
        MinecraftClient client = MinecraftClient.getInstance();
        Window window = client.getWindow();
        int screenW = window != null ? window.getScaledWidth() : 400;
        int screenH = window != null ? window.getScaledHeight() : 300;

        boolean changed = false;
        int btnSize = 32;
        int gap = 4;

        // 收集所有已存在的技能按钮skillId
        Set<String> existingSkillIds = new java.util.HashSet<>();
        for (CustomButton btn : buttons) {
            if (btn.isSkillButton()) existingSkillIds.add(btn.skillId);
        }

        // 遍历12个技能槽位，为没有按钮的技能创建按钮
        java.util.List<String> newSkillIds = new java.util.ArrayList<>();
        for (int slot = 0; slot < 12; slot++) {
            String skillId = data.getSkillInSlot(slot);
            if (skillId.isEmpty()) continue;
            if (existingSkillIds.contains(skillId)) continue;
            newSkillIds.add(skillId);
        }

        if (newSkillIds.isEmpty()) return;

        // 计算起始位置（屏幕底部居中排列）
        // 统计当前已有技能按钮数
        int existingCount = (int) buttons.stream().filter(CustomButton::isSkillButton).count();
        int totalCount = existingCount + newSkillIds.size();
        int totalW = totalCount * (btnSize + gap) - gap;
        int startX = (screenW - totalW) / 2;
        int startY = screenH - btnSize - 20;

        int idx = existingCount;
        for (String skillId : newSkillIds) {
            CustomButton btn = new CustomButton();
            btn.skillId = skillId;
            btn.displayName = getShortName(skillId);
            btn.x = startX + idx * (btnSize + gap);
            btn.y = startY;
            btn.size = btnSize;
            btn.color = 0xAA1a1a2e;
            btn.hoverColor = 0xCC2a2a4e;
            buttons.add(btn);
            idx++;
            changed = true;
        }

        if (changed) {
            CustomButtonConfig.save();
        }
    }

    private static void syncButton(CustomButton btn, ClientSkillData data) {
        String skillId = btn.skillId;

        // 解锁状态
        btn.setSkillUnlocked(data.isSkillUnlocked(skillId));

        // GCD状态
        btn.setSkillGcdReady(data.isGcdReady());

        // 技能独立CD
        int cdRemaining = data.getSkillCdRemaining(skillId);
        int cdTotal = data.getSkillCdTotal(skillId);
        boolean onCd = cdRemaining > 0;
        btn.setSkillOnCooldown(onCd);
        if (onCd && cdTotal > 0) {
            btn.setSkillCooldownProgress((float) cdRemaining / cdTotal);
            btn.setSkillCooldownSeconds(cdRemaining / 20.0f);
        } else {
            btn.setSkillCooldownProgress(0f);
            btn.setSkillCooldownSeconds(0f);
        }
    }

    /** 重置缓存状态（断开连接时调用） */
    public static void reset() {
        lastCharacterId = "";
        lastUnlockedCount = 0;
        lastEquippedCount = 0;
    }

    /** 统计当前装备槽位中有技能的数量 */
    private static int countEquippedSlots(ClientSkillData data) {
        int count = 0;
        for (int slot = 0; slot < 12; slot++) {
            if (!data.getSkillInSlot(slot).isEmpty()) count++;
        }
        return count;
    }

    private static String getShortName(String skillId) {
        if (skillId == null || skillId.isEmpty()) return "Skill";
        int slash = skillId.lastIndexOf('/');
        return slash >= 0 ? skillId.substring(slash + 1) : skillId;
    }
}
