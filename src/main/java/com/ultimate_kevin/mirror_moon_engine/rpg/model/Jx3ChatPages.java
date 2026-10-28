package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import java.util.List;
import java.util.Set;

/** The supplied tab layout, with original RecentWhisper and common-channel group semantics. */
public final class Jx3ChatPages {
    public static final List<String> PAGES = List.of("全部", "最近", "战斗", "世界", "常用", "地图");
    public static final List<String> CHANNELS = List.of("世界", "地图", "队伍", "密聊", "战斗", "系统");
    public static final Set<String> DEFAULT_COMMON = Set.of("队伍", "密聊", "系统");
    private Jx3ChatPages() {}

    public static String category(String type, boolean system) {
        if (type.equals("mirror_moon_engine:map")) return "地图";
        if (type.equals("minecraft:msg_command_incoming") || type.equals("minecraft:msg_command_outgoing")) return "密聊";
        if (type.equals("minecraft:team_msg_command_incoming") || type.equals("minecraft:team_msg_command_outgoing")) return "队伍";
        return system ? "系统" : "世界";
    }

    public static boolean accepts(String page, String channel, String contact, String selectedContact,
                                  Set<String> common) {
        return switch (page) {
            case "全部" -> true;
            case "最近" -> channel.equals("密聊") && !selectedContact.isEmpty() && selectedContact.equals(contact);
            case "常用" -> common.contains(channel);
            default -> page.equals(channel);
        };
    }

    public static boolean sendTarget(String name) { return name != null && !name.isBlank() && name.length() <= 64 && name.chars().noneMatch(Character::isISOControl); }
}
