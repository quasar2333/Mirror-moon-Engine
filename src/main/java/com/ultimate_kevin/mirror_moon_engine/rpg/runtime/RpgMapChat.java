package com.ultimate_kevin.mirror_moon_engine.rpg.runtime;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.MessageArgument;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.OutgoingChatMessage;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import java.time.Instant;

/** Map messages use native signed commands/filtering, scoped by the server's sending level. */
public final class RpgMapChat {
    public static final ResourceKey<ChatType> TYPE = ResourceKey.create(Registries.CHAT_TYPE,
            new ResourceLocation("mirror_moon_engine", "map"));
    private RpgMapChat() {}

    public static com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> command() {
        return Commands.literal("map").requires(source -> source.getEntity() instanceof ServerPlayer)
                .then(Commands.argument("message", MessageArgument.message()).executes(context -> {
                    var source = context.getSource();
                    var level = source.getLevel();
                    var bound = ChatType.bind(TYPE, source);
                    MessageArgument.resolveChatMessage(context, "message", message -> {
                        source.getServer().logChatMessage(message.decoratedContent(), bound,
                                message.hasSignature() && !message.hasExpiredServer(Instant.now()) ? null : "Not Secure");
                        var outgoing = OutgoingChatMessage.create(message);
                        boolean filtered = false;
                        for (var recipient : level.players()) {
                            boolean shouldFilter = source.shouldFilterMessageTo(recipient);
                            recipient.sendChatMessage(outgoing, shouldFilter, bound);
                            filtered |= shouldFilter && message.isFullyFiltered();
                        }
                        if (filtered) source.sendSystemMessage(PlayerList.CHAT_FILTERED_FULL);
                    });
                    return 1;
                }));
    }
}
