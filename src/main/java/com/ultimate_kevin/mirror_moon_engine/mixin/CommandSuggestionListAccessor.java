package com.ultimate_kevin.mirror_moon_engine.mixin;

import com.mojang.brigadier.suggestion.Suggestion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import java.util.List;

@Mixin(targets="net.minecraft.client.gui.components.CommandSuggestions$SuggestionsList")
public interface CommandSuggestionListAccessor {
    @Accessor("suggestionList") List<Suggestion> mirrorMoon$entries();
    @Accessor("offset") int mirrorMoon$offset();
    @Accessor("offset") void mirrorMoon$setOffset(int offset);
    @Accessor("current") int mirrorMoon$current();
}
