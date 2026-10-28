package com.ultimate_kevin.mirror_moon_engine.rpg.model;

/** Switching an original send header retains message text and never rewrites unrelated commands. */
public final class Jx3ChatInput {
    public record Draft(String channel, String body) {}
    private Jx3ChatInput() {}
    public static Draft parse(String input) {
        for (String prefix : new String[] {"/mirror map ", "/teammsg ", "/tm "})
            if (input.startsWith(prefix)) return new Draft(prefix.equals("/mirror map ") ? "地图" : "队伍", input.substring(prefix.length()));
        for (String command : new String[] {"/msg ", "/tell ", "/w "}) if (input.startsWith(command)) {
            var reader = new com.mojang.brigadier.StringReader(input.substring(command.length()));
            try {
                reader.readString();
                if (reader.canRead() && reader.peek() == ' ') reader.skip();
                return new Draft("密聊", reader.getRemaining());
            } catch (com.mojang.brigadier.exceptions.CommandSyntaxException incomplete) { return new Draft("命令", input); }
        }
        return new Draft(input.startsWith("/") ? "命令" : "世界", input);
    }
    public static String switchChannel(String input, String channel, String target) {
        var draft = parse(input);
        if (draft.channel.equals("命令")) return input;
        String prefix = switch (channel) {
            case "世界" -> "";
            case "地图" -> "/mirror map ";
            case "队伍" -> "/teammsg ";
            case "密聊" -> privatePrefix(target);
            default -> throw new IllegalArgumentException("无法发送此频道");
        };
        return prefix + draft.body;
    }
    public static String privatePrefix(String target) {
        return "/msg " + (Jx3ChatPages.sendTarget(target) ? com.mojang.brigadier.arguments.StringArgumentType.escapeIfRequired(target) + " " : "");
    }
}
