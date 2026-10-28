package com.ultimate_kevin.mirror_moon_engine.mixin;

import net.minecraft.client.gui.components.EditBox;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Original edit-field selection paint, while retaining native editing behavior. */
@Mixin(EditBox.class)
public interface EditBoxSelectionAccessor {
    @Accessor("highlightPos") int mirrorMoon$highlightPos();
    @Accessor("displayPos") int mirrorMoon$displayPos();
    @Accessor("displayPos") void mirrorMoon$setDisplayPos(int position);
    @Accessor("formatter") java.util.function.BiFunction<String,Integer,net.minecraft.util.FormattedCharSequence> mirrorMoon$formatter();
    @Accessor("suggestion") String mirrorMoon$suggestion();
}
