package com.ultimate_kevin.mirror_moon_engine.skill.client;

import com.ultimate_kevin.mirror_moon_engine.button.CustomButton;
import com.ultimate_kevin.mirror_moon_engine.button.CustomButtonConfig;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.Window;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Environment(EnvType.CLIENT)
public final class SkillButtonBridge {

    private static String lastCharacterId = "";
    private static int lastUnlockedCount = 0;
    private static String lastSlotSignature = "";

    private SkillButtonBridge() {
    }

    public static void reset() {
        lastCharacterId = "";
        lastUnlockedCount = -1;
        lastSlotSignature = "";
    }

    public static void syncAll() {
        ClientSkillData data = ClientSkillData.getInstance();
        if (!data.hasCharacter()) {
            reset();
            return;
        }

        String characterId = data.getCharacterId();
        int unlockedCount = data.getUnlockedSkills().size();
        String slotSignature = buildSlotSignature(data);
        if (!characterId.equals(lastCharacterId) || unlockedCount != lastUnlockedCount || !slotSignature.equals(lastSlotSignature)) {
            lastCharacterId = characterId;
            lastUnlockedCount = unlockedCount;
            lastSlotSignature = slotSignature;
            ensureSkillButtons(data);
        }

        for (CustomButton button : CustomButtonConfig.getInstance().buttons) {
            if (!button.isSkillButton()) {
                continue;
            }
            syncButton(button, data);
        }
    }

    private static void ensureSkillButtons(ClientSkillData data) {
        List<CustomButton> buttons = CustomButtonConfig.getInstance().buttons;
        MinecraftClient client = MinecraftClient.getInstance();
        Window window = client.getWindow();
        int screenWidth = window != null ? window.getScaledWidth() : 400;
        int screenHeight = window != null ? window.getScaledHeight() : 300;

        Set<String> existingSkillIds = new HashSet<>();
        for (CustomButton button : buttons) {
            if (button.isSkillButton()) {
                existingSkillIds.add(button.skillId);
            }
        }

        List<String> newSkillIds = new java.util.ArrayList<>();
        for (int slot = 0; slot < 12; slot++) {
            String skillId = data.getSkillInSlot(slot);
            if (skillId.isEmpty() || existingSkillIds.contains(skillId)) {
                continue;
            }
            newSkillIds.add(skillId);
        }

        if (newSkillIds.isEmpty()) {
            return;
        }

        int buttonSize = 32;
        int gap = 4;
        int existingCount = (int) buttons.stream().filter(CustomButton::isSkillButton).count();
        int totalCount = existingCount + newSkillIds.size();
        int totalWidth = totalCount * (buttonSize + gap) - gap;
        int startX = (screenWidth - totalWidth) / 2;
        int startY = screenHeight - buttonSize - 20;

        int index = existingCount;
        for (String skillId : newSkillIds) {
            CustomButton button = new CustomButton();
            button.skillId = skillId;
            button.displayName = getShortName(skillId);
            button.x = startX + index * (buttonSize + gap);
            button.y = startY;
            button.size = buttonSize;
            button.command = "";
            button.color = 0xAA1A1A2E;
            button.hoverColor = 0xCC2A2A4E;
            buttons.add(button);
            index++;
        }

        CustomButtonConfig.save();
    }

    private static void syncButton(CustomButton button, ClientSkillData data) {
        String skillId = button.skillId;

        button.setSkillUnlocked(data.isSkillUnlocked(skillId));
        button.setSkillGcdReady(data.isGcdReady());

        int remainingTicks = data.getSkillCdRemaining(skillId);
        int totalTicks = data.getSkillCdTotal(skillId);
        boolean onCooldown = remainingTicks > 0;
        button.setSkillOnCooldown(onCooldown);
        if (onCooldown && totalTicks > 0) {
            button.setSkillCooldownProgress((float) remainingTicks / totalTicks);
            button.setSkillCooldownSeconds(remainingTicks / 20.0f);
        } else {
            button.setSkillCooldownProgress(0.0f);
            button.setSkillCooldownSeconds(0.0f);
        }
    }

    private static String getShortName(String skillId) {
        if (skillId == null || skillId.isBlank()) {
            return "Skill";
        }
        int separator = Math.max(skillId.lastIndexOf('/'), skillId.lastIndexOf(':'));
        return separator >= 0 ? skillId.substring(separator + 1) : skillId;
    }

    private static String buildSlotSignature(ClientSkillData data) {
        StringBuilder builder = new StringBuilder();
        for (int slot = 0; slot < 12; slot++) {
            builder.append(slot).append('=').append(data.getSkillInSlot(slot)).append(';');
        }
        return builder.toString();
    }
}
