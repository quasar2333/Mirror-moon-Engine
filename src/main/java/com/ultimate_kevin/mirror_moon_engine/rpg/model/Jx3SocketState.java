package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import java.util.LinkedHashMap;
import java.util.Map;

/** Equipment-box diamond enchant IDs and their recorded season quality; independent of worn items. */
public final class Jx3SocketState {
    public record Progress(int enchant, int quality) {
        public Progress {
            if (enchant < 0 || enchant > 1_000_000 || quality < 0 || quality > 1_000_000)
                throw new IllegalArgumentException("Invalid original socket progress");
        }
    }
    public static final Progress EMPTY = new Progress(0, 0);
    public static final class Slot {
        public int enchant, quality;
        public Slot() {}
        public Slot(Progress value) { enchant = value.enchant(); quality = value.quality(); }
        private boolean valid() {
            return enchant >= 0 && enchant <= 1_000_000 && quality >= 0 && quality <= 1_000_000;
        }
    }
    public Map<Integer, Map<Integer, Slot>> slots = new LinkedHashMap<>();
    public long revision;

    public void sanitize() {
        if (slots == null) slots = new LinkedHashMap<>();
        slots.entrySet().removeIf(row -> row.getKey() == null || row.getKey() < 0 || row.getKey() > 12 || row.getValue() == null);
        for (var row : slots.values()) row.entrySet().removeIf(value -> value.getKey() == null || value.getKey() < 0
                || value.getKey() > 2 || value.getValue() == null || !value.getValue().valid());
        if (revision < 0) revision = 0;
    }

    public Progress progress(Jx3EquipmentSlot position, int socket) {
        var row = slots == null ? null : slots.get(Jx3RefiningRules.nativeBox(position));
        var value = row == null ? null : row.get(socket);
        return value == null || !value.valid() ? EMPTY : new Progress(value.enchant, value.quality);
    }

    public boolean replace(Jx3RefiningRules rules, Jx3EquipmentSlot position, int socket, long expected, Progress next) {
        if (rules.box(position).gems().stream().noneMatch(value -> value.position() == socket))
            throw new IllegalArgumentException("The original equipment box has no such socket");
        java.util.Objects.requireNonNull(next);
        if (expected < 0 || expected != revision || revision == Long.MAX_VALUE) return false;
        sanitize();
        slots.computeIfAbsent(Jx3RefiningRules.nativeBox(position), ignored -> new LinkedHashMap<>()).put(socket, new Slot(next));
        revision++;
        return true;
    }

    /** One server confirmation may reserve several holes from the same material stack. */
    public boolean replaceAll(Jx3RefiningRules rules, Jx3EquipmentSlot position, long expected, Map<Integer, Progress> next) {
        if (next.isEmpty() || next.size() > 3) throw new IllegalArgumentException("Invalid original socket batch");
        for (var row : next.entrySet()) {
            if (row.getKey() == null || row.getValue() == null
                    || rules.box(position).gems().stream().noneMatch(value -> value.position() == row.getKey()))
                throw new IllegalArgumentException("The original equipment box has no such socket");
        }
        if (expected < 0 || expected != revision || revision == Long.MAX_VALUE) return false;
        sanitize();
        var row = slots.computeIfAbsent(Jx3RefiningRules.nativeBox(position), ignored -> new LinkedHashMap<>());
        next.forEach((socket, value) -> row.put(socket, new Slot(value)));
        revision++;
        return true;
    }

    public Map<String, Object> snapshot() {
        var copy = new LinkedHashMap<Integer, Map<Integer, Map<String, Integer>>>();
        if (slots != null) slots.forEach((box, row) -> {
            if (box == null || box < 0 || box > 12 || row == null) return;
            var values = new LinkedHashMap<Integer, Map<String, Integer>>();
            row.forEach((socket, value) -> {
                if (socket != null && socket >= 0 && socket <= 2 && value != null && value.valid())
                    values.put(socket, Map.of("enchant", value.enchant, "quality", value.quality));
            });
            copy.put(box, Map.copyOf(values));
        });
        return Map.of("revision", revision, "slots", Map.copyOf(copy));
    }
}
