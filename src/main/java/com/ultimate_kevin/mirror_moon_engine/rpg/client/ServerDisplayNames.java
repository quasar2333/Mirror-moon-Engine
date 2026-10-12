package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.google.gson.JsonObject;
import net.minecraft.network.chat.Component;

/** Resolve server item/effect components with the actual client language. */
public final class ServerDisplayNames {
    private ServerDisplayNames() {}
    public static String cast(JsonObject value) {
        if(value.has("nameComponent"))try {
            String json=value.get("nameComponent").getAsString();
            if(json.length()<=4096){var component=Component.Serializer.fromJson(json);if(component!=null)return component.getString();}
        } catch(RuntimeException ignored) {}
        return value.get("name").getAsString();
    }
    public static String effect(JsonObject value) {
        return value.has("translationKey")?Component.translatable(value.get("translationKey").getAsString()).getString():value.get("name").getAsString();
    }
}
