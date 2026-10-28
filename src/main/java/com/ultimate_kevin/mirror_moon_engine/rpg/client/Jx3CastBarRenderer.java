package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.google.gson.JsonObject;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3CastBar;
import net.minecraft.client.gui.GuiGraphics;
import java.util.Locale;

/** Original prepare/channel templates; spell timing and school stay in the existing skill system. */
final class Jx3CastBarRenderer {
    private Jx3CastBarRenderer() {}

    static Jx3CastBar.Style style(JsonObject cast) {
        var catalog = Jx3UiSkin.castStyles();
        if (catalog == null) return null;
        var skill = cast != null && cast.has("id") ? RpgClient.LIBRARY.get(cast.get("id").getAsString()) : null;
        String school = skill == null || skill.ui == null ? "" : Jx3UiSkin.martialCatalog().school(skill.ui.schoolId);
        return catalog.forSchool(school);
    }

    static void render(GuiGraphics graphics, JsonObject cast, double interpolationTicks) {
        var layout = Jx3UiSkin.layout("cast");
        var style = style(cast);
        if (layout == null || style == null || cast == null || !cast.has("total")) return;
        double total = cast.get("total").getAsDouble();
        if (!Double.isFinite(total) || total <= 0) return;
        var state = Jx3CastBar.progress(ServerDisplayNames.cast(cast),
                cast.get("elapsed").getAsDouble() + interpolationTicks, total,
                cast.has("channel") && cast.get("channel").getAsBoolean());
        renderTemplate(graphics, layout, style, state);
    }

    static void renderTemplate(GuiGraphics graphics, Jx3Layout layout, Jx3CastBar.Style style, Jx3CastBar.Progress state) {
        for (String section : layout.names()) {
            if (!visible(layout, section, style)) continue;
            String kind = layout.value(section, "._WndType", "");
            if (section.equals(style.text())) {
                Jx3OriginalText.draw(graphics, layout, section, state.text(), 0, 0, 0xFFFFFFFF);
            } else if (kind.equals("Image") || kind.equals("Animate")) {
                String sprite = "cast/" + section.toLowerCase(Locale.ROOT);
                if (kind.equals("Animate")) sprite = Jx3UiSkin.animationFrame(sprite,
                        (long) (state.elapsedTicks() * 50), layout.number(section, "LoopCount", -1));
                var source = sprite == null ? null : Jx3UiSkin.sprite(sprite);
                if (source == null) continue;
                var box = layout.rectangle(section, source.width, source.height);
                int alpha = layout.number(section, "Alpha", 255);
                if (section.equals(style.progress()))
                    Jx3OriginalImage.percentage(graphics, sprite, alpha, box.x() * .5f, box.y() * .5f,
                            box.width() * .5f, box.height() * .5f, state.percentage());
                else Jx3OriginalImage.draw(graphics, sprite, layout.number(section, "ImageType", 0), alpha,
                        box.x() * .5f, box.y() * .5f, box.width() * .5f, box.height() * .5f, .5f);
            }
        }
    }

    private static boolean visible(Jx3Layout layout, String section, Jx3CastBar.Style style) {
        // PrepareProgressBar explicitly shows the chosen template. Delay/divide/GCD and special
        // handles are runtime controls, not static decoration; no unsupported state is painted.
        String current = section;
        for (int depth = 0; depth < 64 && !current.isEmpty(); depth++) {
            if (current.equals(style.handle())) return true;
            if (current.equals(style.delay()) || current.equals(style.gcd()) || current.equals(style.divide())
                    || current.equals(style.divideMiddle()) || current.equals(style.special())
                    || layout.number(current, "LockShowAndHide", 0) != 0) return false;
            current = layout.value(current, "._Parent", "");
        }
        return false;
    }
}
