package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import com.google.gson.JsonParser;

/** Keep saved geometry and custom scales while migrating former defaults. */
public final class HudLayoutMigration {
    private HudLayoutMigration() {}
    public static HudLayout read(String text) {
        var document = JsonParser.parseString(text).getAsJsonObject();
        var layout = SkillCodec.GSON.fromJson(document, HudLayout.class);
        if (!document.has("uiScaleVersion")) {
            if (!document.has("uiScale") || Double.compare(layout.uiScale, .8) == 0)
                layout.uiScale = Jx3Viewport.DEFAULT_UI_SCALE;
            layout.uiScaleVersion = Jx3Viewport.SCALE_VERSION;
        } else if (layout.uiScaleVersion == 1) {
            if (Double.compare(layout.uiScale, .75) == 0)
                layout.uiScale = Jx3Viewport.DEFAULT_UI_SCALE;
            layout.uiScaleVersion = Jx3Viewport.SCALE_VERSION;
        }
        layout.validate();
        return layout;
    }
}
