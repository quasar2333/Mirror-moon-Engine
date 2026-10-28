package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.Charset;
import java.util.LinkedHashMap;
import java.util.Map;

/** Native ordinary-diamond identity joins and RefinePanel.JudgeCanMountDiamond policy. */
public final class Jx3SocketRules {
    private static Jx3SocketRules installed;
    private final Jx3RefiningRules refining;
    private final Jx3StoneCatalog stones;
    private final Jx3TableIndex enchants;
    private final Map<Integer, Jx3StoneCatalog.Entry> byEnchant;

    public Jx3SocketRules(Jx3RefiningRules refining, Jx3StoneCatalog stones, InputStream input) throws IOException {
        this.refining = java.util.Objects.requireNonNull(refining);
        this.stones = java.util.Objects.requireNonNull(stones);
        if (input == null) throw new IOException("Missing original Enchant.tab");
        byte[] raw = input.readNBytes(4 * 1024 * 1024 + 1);
        if (raw.length > 4 * 1024 * 1024) throw new IOException("Original socket enchants exceed the read limit");
        enchants = new Jx3TableIndex(new ByteArrayInputStream(raw), Charset.forName("GB18030"), "ID");
        if (!enchants.columns().containsAll(java.util.List.of("Attribute1ID", "Attribute1Value1", "Attribute1Value2", "Score")))
            throw new IOException("Unexpected original Enchant.tab columns");
        var values = new LinkedHashMap<Integer, Jx3StoneCatalog.Entry>();
        for (var item : stones.all()) {
            if (!item.refinable()) continue;
            int enchant = enchantId(item);
            if (enchant <= 0 || enchants.row(enchant).isEmpty() || values.putIfAbsent(enchant, item) != null)
                throw new IOException("Missing or ambiguous original diamond enchant identity");
        }
        byEnchant = Map.copyOf(values);
    }

    public static synchronized Jx3SocketRules bundled() throws IOException {
        if (installed == null) try (var input = Jx3SocketRules.class.getResourceAsStream(
                "/assets/mirror_moon_engine/ui/refining/socket_enchants.tab")) {
            installed = new Jx3SocketRules(Jx3RefiningRules.bundled(), Jx3StoneCatalog.bundled(), input);
        }
        return installed;
    }

    private static int enchantId(Jx3StoneCatalog.Entry item) {
        String raw = item.effective().getOrDefault("EnchantID", "0");
        if (!raw.matches("[0-9]{1,7}")) throw new IllegalArgumentException("Invalid original diamond enchant ID");
        int value = Integer.parseInt(raw);
        if (value > 1_000_000) throw new IllegalArgumentException("Original enchant ID exceeds the limit");
        return value;
    }

    public Jx3StoneCatalog.Entry diamond(int enchantId) { return byEnchant.get(enchantId); }
    public Map<String, String> enchant(int id) { return enchants.row(id); }
    public int diamondCount() { return byEnchant.size(); }

    public Jx3RefiningRules.GemSlot socket(Jx3EquipmentSlot position, int socket) {
        return refining.box(position).gems().stream().filter(value -> value.position() == socket).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("The original equipment box has no such socket"));
    }

    /** Current-season same/lower replacements are rejected; outdated quality may be renewed with any level. */
    public Jx3SocketState.Progress prepare(Jx3EquipmentSlot position, int socket,
            Jx3SocketState.Progress existing, int materialId) {
        var slot = socket(position, socket);
        var item = stones.find(materialId);
        if (item == null || !item.refinable()) throw new IllegalArgumentException("Original diamond material required");
        if (existing.enchant() > 0) {
            var old = diamond(existing.enchant());
            if (old == null) throw new IllegalArgumentException("Unknown original mounted diamond identity");
            if (existing.quality() >= slot.maximumQuality() && old.level() >= item.level())
                throw new IllegalArgumentException("Current original socket already has this or a higher diamond level");
        }
        return new Jx3SocketState.Progress(enchantId(item), slot.maximumQuality());
    }

    /** A stored diamond belongs to the box; its effect still requires this worn item's socket and quality. */
    public int effectiveLevel(Jx3EquipmentCatalog.Entry item, int socket, Jx3SocketState.Progress progress) {
        if (socket < 0 || socket > 2) throw new IllegalArgumentException("Invalid original item socket");
        if (progress.enchant() == 0 || progress.quality() < item.integer("Level")
                || item.integer("DiamondAttributeID" + (socket + 1)) == 0) return 0;
        var diamond = diamond(progress.enchant());
        if (diamond == null) throw new IllegalArgumentException("Unknown original mounted diamond identity");
        return diamond.level();
    }
}
