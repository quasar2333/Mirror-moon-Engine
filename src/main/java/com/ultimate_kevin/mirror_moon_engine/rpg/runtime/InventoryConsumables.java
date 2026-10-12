package com.ultimate_kevin.mirror_moon_engine.rpg.runtime;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import java.util.*;

/** Real inventory EAT/DRINK items remain in their slots until native completion.
 * This is the bag-use adapter, not a temporary hand swap or a copied item use.
 */
public final class InventoryConsumables {
    private record Use(ServerPlayer player, int slot, ItemStack source, ItemStack comparison,
                       Vec3 origin, Level level, int selected, long start, int duration) {}
    private final Map<UUID, Use> uses = new HashMap<>();
    private final RpgServer runtime;
    public InventoryConsumables(RpgServer runtime) { this.runtime = runtime; }
    public static boolean supported(ItemStack stack) {
        return !stack.isEmpty() && !(stack.getItem() instanceof net.minecraft.world.item.ThrowablePotionItem)
                && (stack.getUseAnimation() == UseAnim.EAT || stack.getUseAnimation() == UseAnim.DRINK)
                && stack.getUseDuration() > 0 && stack.getUseDuration() <= 72000;
    }
    public boolean busy(ServerPlayer player) { return uses.containsKey(player.getUUID()); }
    public boolean begin(ServerPlayer player, int slot) {
        if (slot < 0 || slot >= 36 || !player.isAlive() || player.isSpectator()
                || player.containerMenu != player.inventoryMenu || !player.inventoryMenu.getCarried().isEmpty()) return false;
        var stack = player.getInventory().getItem(slot);
        if (!supported(stack)) return false;
        if (runtime.casting(player) || RpgServer.traveling(player) || player.isUsingItem() || !runtime.inventoryUseAllowed(player)) {
            runtime.result(player, false, "请先结束当前使用或运功"); return false;
        }
        if (player.getCooldowns().isOnCooldown(stack.getItem())) {
            runtime.result(player, false, "该物品正在调息"); return false;
        }
        var food = stack.getFoodProperties(player);
        if (food != null && !player.canEat(food.canAlwaysEat())) {
            runtime.result(player, false, "当前不需要进食"); return false;
        }
        uses.put(player.getUUID(), new Use(player, slot, stack, stack.copy(), player.position(), player.level(),
                player.getInventory().selected, runtime.now(), stack.getUseDuration()));
        runtime.result(player, true, "正在使用物品");return true;
    }
    public boolean cancel(ServerPlayer player) { return uses.remove(player.getUUID()) != null; }
    public void clear() { uses.clear(); }
    public Map<String, Object> snapshot(ServerPlayer player) {
        var use = uses.get(player.getUUID());if (use == null) return Map.of();
        return Map.of("name", "使用物品", "nameComponent", Component.Serializer.toJson(
                        Component.literal("使用 ").append(use.comparison.getHoverName())),
                "id", net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(use.comparison.getItem()).toString(),
                "channel", false, "total", use.duration, "elapsed", Math.max(0, runtime.now() - use.start), "inventoryUse", true);
    }
    public void tick(long tick) {
        for (var use : new ArrayList<>(uses.values())) {
            var player = use.player;var actual = player.getInventory().getItem(use.slot);
            boolean valid = player.isAlive() && !player.isRemoved() && !player.isSpectator() && player.level() == use.level
                    && player.containerMenu == player.inventoryMenu && player.inventoryMenu.getCarried().isEmpty()
                    && !player.isUsingItem() && runtime.inventoryUseAllowed(player) && !player.getCooldowns().isOnCooldown(actual.getItem())
                    && player.getInventory().selected == use.selected && player.distanceToSqr(use.origin) <= .01
                    && actual == use.source && actual.getCount() == use.comparison.getCount()
                    && ItemStack.isSameItemSameTags(actual, use.comparison);
            var food = actual.getFoodProperties(player);
            if (food != null && !player.canEat(food.canAlwaysEat())) valid = false;
            if (!valid) {
                uses.remove(player.getUUID());runtime.result(player, false, "使用已打断，未消耗物品");continue;
            }
            if (tick - use.start < use.duration) continue;
            // Effects may call back into the RPG runtime. Remove the pending
            // entry before invoking the actual item, never insert the comparison copy.
            uses.remove(player.getUUID());
            var result = actual.finishUsingItem(player.level(), player);
            var current = player.getInventory().getItem(use.slot);
            if (!result.isEmpty() && containsReference(player, result)) {
                // A native handler already placed this same result object.
            } else if (current == actual || current.isEmpty()) player.getInventory().setItem(use.slot, result);
            else if (!result.isEmpty()) {
                if (!player.getInventory().add(result)) player.drop(result, false);
            }
            player.getInventory().setChanged();player.inventoryMenu.broadcastChanges();
            runtime.result(player, true, "物品使用完成");
        }
    }
    private static boolean containsReference(ServerPlayer player, ItemStack stack) {
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++)
            if (player.getInventory().getItem(slot) == stack) return true;
        return false;
    }
}
