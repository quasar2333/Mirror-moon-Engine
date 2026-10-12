package com.ultimate_kevin.mirror_moon_engine.mixin;

import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.components.CommandSuggestions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ChatScreen.class)
public interface ChatScreenAccessor {
    @Accessor("initial") String mirrorMoon$getInitial();
    @Accessor("commandSuggestions") CommandSuggestions mirrorMoon$getSuggestions();
    @Accessor("commandSuggestions") void mirrorMoon$setSuggestions(CommandSuggestions suggestions);
}
