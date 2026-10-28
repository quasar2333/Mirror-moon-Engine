package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import java.util.*;

/** RefinePanel's four shared colored slots and six weapon-definition bindings. */
public final class Jx3ColoredStoneState {
    public static final int PLANS = 4, BINDINGS = 6;
    public record Binding(int table, int item, int plan) {
        public boolean valid() { return table == 6 && item > 0 && item <= 1_000_000 && plan >= 0 && plan <= PLANS; }
        public boolean matches(Jx3EquipmentCatalog.Entry weapon) { return weapon != null && table == weapon.table() && item == weapon.id(); }
    }
    public Map<Integer,Jx3SocketState.Slot> slots = new LinkedHashMap<>();
    public Map<Integer,Binding> bindings = new LinkedHashMap<>();
    public long revision;

    private static boolean valid(Jx3SocketState.Slot value) {
        return value != null && value.enchant >= 0 && value.enchant <= 1_000_000 && value.quality >= 0 && value.quality <= 1_000_000;
    }
    public void sanitize() {
        if (slots == null) slots = new LinkedHashMap<>();
        slots.entrySet().removeIf(row -> row.getKey() == null || row.getKey() < 1 || row.getKey() > PLANS || !valid(row.getValue()));
        if (bindings == null) bindings = new LinkedHashMap<>();
        var clean = new LinkedHashMap<Integer,Binding>();
        var identities = new HashSet<String>();
        for (int i = 1; i <= BINDINGS; i++) {
            var value = bindings.get(i);
            if (value != null && value.valid() && identities.add(value.table + ":" + value.item)) clean.put(i,value);
        }
        bindings = clean;
        if (revision < 0) revision = 0;
    }
    public Jx3SocketState.Progress progress(int plan) {
        var value = slots == null ? null : slots.get(plan);
        return plan < 1 || plan > PLANS || !valid(value) ? Jx3SocketState.EMPTY : new Jx3SocketState.Progress(value.enchant,value.quality);
    }
    public Binding binding(int index) { var value = bindings == null ? null : bindings.get(index); return index >= 1 && index <= BINDINGS && value != null && value.valid() ? value : null; }
    public int bindingFor(Jx3EquipmentCatalog.Entry weapon) {
        for (int i = 1; i <= BINDINGS; i++) { var value = binding(i); if (value != null && value.matches(weapon)) return i; }
        return 0;
    }
    public int availableBinding(Jx3EquipmentCatalog.Entry weapon) {
        int existing = bindingFor(weapon); if (existing > 0) return existing;
        for (int i = 1; i <= BINDINGS; i++) if (binding(i) == null) return i;
        return 0;
    }
    public int activePlan(Jx3EquipmentCatalog.Entry weapon) {
        var value = binding(bindingFor(weapon));
        return value == null || progress(value.plan).enchant() == 0 ? 0 : value.plan;
    }
    public boolean mount(int plan,long expected,Jx3SocketState.Progress next) {
        if (plan < 1 || plan > PLANS || next == null || next.enchant() == 0) throw new IllegalArgumentException("Invalid colored plan");
        if (expected < 0 || expected != revision || revision == Long.MAX_VALUE) return false;
        sanitize();slots.put(plan,new Jx3SocketState.Slot(next));revision++;return true;
    }
    public boolean bind(int index,long expected,Binding next) {
        if (index < 1 || index > BINDINGS || next != null && !next.valid()) throw new IllegalArgumentException("Invalid colored weapon binding");
        if (next != null && next.plan > 0 && progress(next.plan).enchant() == 0) throw new IllegalArgumentException("Empty colored plan");
        for (int i = 1; i <= BINDINGS; i++) { var old = binding(i); if (i != index && old != null && next != null && old.table == next.table && old.item == next.item) throw new IllegalArgumentException("Duplicate colored weapon binding"); }
        if (expected < 0 || expected != revision || revision == Long.MAX_VALUE) return false;
        if (Objects.equals(binding(index),next)) return false;
        sanitize();if (next == null) bindings.remove(index); else bindings.put(index,next);revision++;return true;
    }
    public Map<String,Object> snapshot() {
        var plans = new LinkedHashMap<Integer,Map<String,Integer>>();var weapons = new LinkedHashMap<Integer,Binding>();
        for (int i = 1; i <= PLANS; i++) { var p = progress(i); if (p.enchant() > 0) plans.put(i,Map.of("enchant",p.enchant(),"quality",p.quality())); }
        for (int i = 1; i <= BINDINGS; i++) { var b = binding(i); if (b != null) weapons.put(i,b); }
        return Map.of("revision",revision,"slots",Map.copyOf(plans),"bindings",Map.copyOf(weapons));
    }
}
