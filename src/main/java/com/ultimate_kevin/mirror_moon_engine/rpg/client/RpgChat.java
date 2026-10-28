package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.mixin.ChatComponentAccessor;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3ChatPages;
import net.minecraft.client.GuiMessage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraftforge.client.event.ClientChatReceivedEvent;
import java.util.*;

/** Original chat pages over canonical messages; no second text history or old workshop UI. */
public final class RpgChat {
    private record Context(String channel, String contact, String name, String target) {}
    private record Pending(String text, Context context, long time, int guiTick) {}
    public record NativeMessage(GuiMessage message, String channel, String contact) {}
    public record Contact(String key, String name, String target) {}
    private static final Context SYSTEM = new Context("系统", "", "", "");
    private static final Deque<Pending> pending = new ArrayDeque<>();
    private static final Map<GuiMessage, Context> categories = new IdentityHashMap<>();
    private static List<GuiMessage> previous = List.of();
    private static String recentContact = "";
    private RpgChat() {}

    public static void receive(ClientChatReceivedEvent event) {
        var mc = Minecraft.getInstance();
        if (mc.level == null) return;
        var bound = event.getBoundChatType();
        var key = bound == null ? null : mc.level.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.CHAT_TYPE).getKey(bound.chatType());
        String type = key == null ? "" : key.toString();
        String channel = Jx3ChatPages.category(type, event.isSystem());
        Context context = new Context(channel, "", "", "");
        if (channel.equals("密聊") && bound != null) {
            boolean outgoing = type.equals("minecraft:msg_command_outgoing");
            var name = outgoing ? bound.targetName() : bound.name();
            String display = name == null ? "" : name.getString();
            var info = outgoing ? null : mc.getConnection().getPlayerInfo(event.getSender());
            if (outgoing) for (var candidate : mc.getConnection().getOnlinePlayers()) {
                String account = candidate.getProfile().getName();
                var decorated = net.minecraft.world.scores.PlayerTeam.formatNameForTeam(mc.level.getScoreboard().getPlayersTeam(account), Component.literal(account));
                if (account.equals(display) || decorated.getString().equals(display)) { info = candidate; break; }
            }
            String target = info == null ? display : info.getProfile().getName();
            String contact = info == null ? "name:" + display.toLowerCase(Locale.ROOT) : info.getProfile().getId().toString();
            context = new Context(channel, contact, display, Jx3ChatPages.sendTarget(target) ? target : "");
        }
        remember(event.getMessage().getString(), context);
    }

    public static void add(String text, String channel) {
        if (!Jx3ChatPages.CHANNELS.contains(channel)) throw new IllegalArgumentException("聊天频道无效");
        var component = Component.literal("[" + channel + "] " + text);
        remember(component.getString(), new Context(channel, "", "", ""));
        Minecraft.getInstance().gui.getChat().addMessage(component);
    }
    private static void remember(String text, Context context) {
        pending.addLast(new Pending(text, context, System.currentTimeMillis(), Minecraft.getInstance().gui.getGuiTicks()));
        while (pending.size() > 128) pending.removeFirst();
    }

    /** Server deletion replaces a GuiMessage with a same-tick marker; never revive its old component. */
    public static List<NativeMessage> nativeMessages() {
        var originals = List.copyOf(((ChatComponentAccessor) Minecraft.getInstance().gui.getChat()).mirrorMoon$getMessages());
        var current = Collections.newSetFromMap(new IdentityHashMap<GuiMessage, Boolean>());
        current.addAll(originals);
        var removed = new HashMap<Integer, List<Context>>();
        for (var message : previous) if (!current.contains(message) && categories.containsKey(message))
            removed.computeIfAbsent(message.addedTime(), ignored -> new ArrayList<>()).add(categories.get(message));
        pending.removeIf(value -> System.currentTimeMillis() - value.time > 2000);
        for (int i = originals.size() - 1; i >= 0; i--) {
            var message = originals.get(i);
            if (categories.containsKey(message)) continue;
            Context context = SYSTEM;
            if (message.content().getContents() instanceof TranslatableContents translated && translated.getKey().equals("chat.deleted_marker")) {
                var candidates = removed.getOrDefault(message.addedTime(), List.of());
                if (candidates.size() == 1) context = candidates.get(0);
                else if (i < previous.size() && !current.contains(previous.get(i)) && previous.get(i).addedTime() == message.addedTime())
                    context = categories.getOrDefault(previous.get(i), SYSTEM);
            } else for (var iterator = pending.iterator(); iterator.hasNext();) {
                var value = iterator.next();
                if (message.addedTime() == value.guiTick && message.content().getString().equals(value.text)) {
                    context = value.context; iterator.remove(); break;
                }
            }
            categories.put(message, context);
        }
        categories.keySet().removeIf(message -> !current.contains(message));
        previous = originals;
        return originals.stream().map(message -> new NativeMessage(message, categories.get(message).channel, categories.get(message).contact)).toList();
    }

    public static List<Contact> contacts() {
        var result = new LinkedHashMap<String, Contact>();
        for (var message : nativeMessages()) {
            var context = categories.get(message.message);
            if (context.channel.equals("密聊") && !context.contact.isEmpty())
                result.putIfAbsent(context.contact, new Contact(context.contact, context.name, context.target));
        }
        return List.copyOf(result.values());
    }
    public static Contact selectedContact() { return contacts().stream().filter(contact -> contact.key.equals(recentContact)).findFirst().orElse(null); }
    public static String contactKey() { return recentContact; }
    public static boolean chooseContact(String key) {
        if (contacts().stream().noneMatch(contact -> contact.key.equals(key))) return false;
        recentContact = key; Jx3ChatPane.resetScroll(); return true;
    }
    public static List<String> channels() { return Jx3ChatPages.PAGES; }
    public static String selected() { return HudSettings.get().chatChannel; }
    public static void choose(String page) {
        if (!channels().contains(page)) throw new IllegalArgumentException("聊天页无效");
        HudSettings.get().chatChannel = page;
        if (page.equals("最近") && selectedContact() == null) contacts().stream().findFirst().ifPresent(contact -> recentContact = contact.key);
        HudSettings.save(); Jx3ChatPane.resetScroll();
    }
    public static boolean accepts(NativeMessage message) {
        return Jx3ChatPages.accepts(selected(), message.channel, message.contact, recentContact, HudSettings.get().chatCommonChannels);
    }
    public static void toggleCommon(String channel) {
        if (!Jx3ChatPages.CHANNELS.contains(channel)) throw new IllegalArgumentException("聊天频道无效");
        var selected = HudSettings.get().chatCommonChannels;
        if (!selected.remove(channel)) selected.add(channel);
        HudSettings.save(); Jx3ChatPane.resetScroll();
    }
    public static String initialInput() {
        if (selected().equals("地图")) return "/mirror map ";
        if (selected().equals("最近")) return privatePrefix();
        if (selected().equals("常用") && HudSettings.get().chatCommonChannels.equals(Set.of("队伍"))) return "/teammsg ";
        return "";
    }
    public static String privatePrefix() {
        var contact = selectedContact();
        return com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3ChatInput.privatePrefix(contact == null ? "" : contact.target);
    }
    public static void clear() { pending.clear(); categories.clear(); previous = List.of(); recentContact = ""; Jx3ChatPane.clear(); }
    public static void render(GuiGraphics graphics, boolean edit) {
        if (Jx3ChatPane.ready()) Jx3ChatPane.render(graphics, edit);
    }
    public static boolean click(Minecraft mc, double x, double y) { return Jx3ChatPane.click(x, y, 0); }
}
