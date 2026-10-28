package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import java.util.LinkedHashMap;
import java.util.Map;

/** Character-owned native equipment-box progress; independent of equipment sets and item stacks. */
public final class Jx3RefiningState {
    public static final class Slot {
        public int level, quality;
        public Slot() {}
        public Slot(int level, int quality) { this.level = level; this.quality = quality; }
        private boolean valid() { return level >= 0 && level <= 8 && quality >= 0 && quality <= 1_000_000; }
    }
    public Map<Integer, Slot> slots = new LinkedHashMap<>();
    public long revision;
    public long vigor;
    public boolean vigorInitialized;
    public boolean initializeVigor(int initial){
        if(initial<0||initial>1_000_000)throw new IllegalArgumentException("Invalid original initial vigor");
        if(vigorInitialized)return false;
        vigor=initial;vigorInitialized=true;return true;
    }

    /** Reject damaged entries individually so a bad new field cannot discard an old character. */
    public void sanitize() {
        if (slots == null) slots = new LinkedHashMap<>();
        slots.entrySet().removeIf(entry -> entry.getKey() == null || entry.getKey() < 0 || entry.getKey() > 12
                || entry.getValue() == null || !entry.getValue().valid());
        if (revision < 0) revision = 0;
        vigor=Math.max(0,Math.min(1_000_000_000L,vigor));
    }

    public Jx3RefiningRules.Progress progress(Jx3EquipmentSlot position) {
        var value = slots == null ? null : slots.get(Jx3RefiningRules.nativeBox(position));
        return value == null || !value.valid() ? new Jx3RefiningRules.Progress(0, 0)
                : new Jx3RefiningRules.Progress(value.level, value.quality);
    }

    /** Caller owns the server transaction. Compare-and-set rejects repeated or stale confirmations. */
    public boolean replace(Jx3RefiningRules rules, Jx3EquipmentSlot position, long expected,
            Jx3RefiningRules.Progress next) {
        var box = rules.box(position);
        if (expected < 0 || expected != revision || revision == Long.MAX_VALUE) return false;
        if (next.level() > box.maximumLevel()) throw new IllegalArgumentException("Refining level exceeds the original slot limit");
        sanitize();
        slots.put(box.nativeId(), new Slot(next.level(), next.quality()));
        revision++;
        return true;
    }

    /** Copy values into the synchronization snapshot; mutable saved data never escapes to UI consumers. */
    public Map<String, Object> snapshot() {
        var values = new LinkedHashMap<Integer, Map<String, Integer>>();
        if (slots != null) slots.forEach((key, value) -> {
            if (key != null && key >= 0 && key <= 12 && value != null && value.valid())
                values.put(key, Map.of("level", value.level, "quality", value.quality));
        });
        return Map.of("revision", revision, "slots", values,"vigor",vigor,"vigorInitialized",vigorInitialized);
    }
}
