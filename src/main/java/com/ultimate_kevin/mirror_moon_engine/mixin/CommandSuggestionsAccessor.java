package com.ultimate_kevin.mirror_moon_engine.mixin;

import net.minecraft.client.gui.components.CommandSuggestions;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import java.util.List;

/** Retain the command provider/history while the original UI owns its surfaces and coordinates. */
@Mixin(CommandSuggestions.class)
public interface CommandSuggestionsAccessor {
    @Accessor("suggestions") CommandSuggestions.SuggestionsList mirrorMoon$list();
    @Accessor("commandUsage") List<FormattedCharSequence> mirrorMoon$usage();
    @Accessor("commandUsagePosition") int mirrorMoon$usagePosition();
    @Accessor("suggestionLineLimit") int mirrorMoon$lineLimit();
}
