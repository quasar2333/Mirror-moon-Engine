package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.google.gson.JsonObject;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3ActionBarSlots;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillDefinition;
import com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork;
import net.minecraft.client.Minecraft;
import java.util.Comparator;
import java.util.List;

/** MainBarPanel.UpdateKungfu: server-confirmed heart and its optional default page. */
public final class Jx3KungfuBars {
    private static String previousHeart;
    private static int previousPage;
    private static long previousPresetSequence=-1;
    private Jx3KungfuBars() {}

    public static String currentId() {
        var data = RpgClient.state.getAsJsonObject("kungfu");
        return data == null ? "" : data.get("active").getAsString();
    }

    public static SkillDefinition current() {
        var heart = RpgClient.LIBRARY.get(currentId());
        return heart != null && heart.kungfu.heart() ? heart : null;
    }

    public static JsonObject state(SkillDefinition heart) {
        var data = RpgClient.state.getAsJsonObject("kungfu");
        var hearts = data == null ? null : data.getAsJsonObject("hearts");
        return hearts == null || !hearts.has(heart.id) ? null : hearts.getAsJsonObject(heart.id);
    }

    public static List<SkillDefinition> learned() {
        return RpgClient.LIBRARY.values().stream().filter(heart -> heart.kungfu.heart()
                        && state(heart) != null && state(heart).get("rank").getAsInt() > 0)
                .sorted(Comparator.comparingInt((SkillDefinition heart) -> heart.ui.schoolId)
                        .thenComparingInt(heart -> heart.ui.order).thenComparing(heart -> heart.id)).toList();
    }

    public static int page(SkillDefinition heart) {
        var data = state(heart);
        return data == null || !data.has("page") ? 0 : data.get("page").getAsInt();
    }

    public static String failure(SkillDefinition heart) {
        var data = state(heart);
        if (!RpgClient.connected() || data == null) return "心法状态尚未同步";
        if (data.get("revision").getAsInt() != RpgClient.REVISIONS.getOrDefault(heart.id, -1))
            return "此心法资料已更新，请重新打开武学";
        return data.get("failure").getAsString();
    }

    public static void activate(SkillDefinition heart) {
        if (failure(heart).isEmpty()) RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.ActivateKungfu(
                heart.id, currentId(), RpgClient.REVISIONS.get(heart.id)));
    }

    public static void bind(SkillDefinition heart, int page) {
        var data = state(heart);
        if (!RpgClient.connected() || data == null || data.get("rank").getAsInt() < 1
                || data.get("revision").getAsInt() != RpgClient.REVISIONS.getOrDefault(heart.id, -1)) return;
        RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.BindKungfuPage(heart.id, page(heart), page,
                RpgClient.REVISIONS.get(heart.id)));
    }

    public static void sync(JsonObject state) {
        var data = state.getAsJsonObject("kungfu");
        if (data == null || Minecraft.getInstance().player == null) return;
        String heart = data.get("active").getAsString();
        int page = data.has("page") ? data.get("page").getAsInt() : 0;
        if ((!heart.equals(previousHeart) || page != previousPage) && !heart.isEmpty()
                && page >= 1 && page <= Jx3ActionBarSlots.MAIN_PAGES) {
            HudSettings.get().actionBarPage = page;
            HudSettings.save();
        }
        previousHeart = heart;
        previousPage = page;
        var preset=state.getAsJsonObject("presetPage");
        if(preset!=null){
            long sequence=preset.get("sequence").getAsLong();int selected=preset.get("page").getAsInt();
            if(sequence!=previousPresetSequence&&sequence>0&&selected>=1&&selected<=Jx3ActionBarSlots.MAIN_PAGES){
                HudSettings.get().actionBarPage=selected;HudSettings.save();
            }
            previousPresetSequence=sequence;
        }
    }

    public static void reset() { previousHeart = null; previousPage = 0; previousPresetSequence=-1; }
}
