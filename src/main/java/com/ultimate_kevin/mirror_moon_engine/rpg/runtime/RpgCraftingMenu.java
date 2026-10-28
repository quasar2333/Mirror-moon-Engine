package com.ultimate_kevin.mirror_moon_engine.rpg.runtime;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3CraftAllocation;
import net.minecraft.core.NonNullList;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraftforge.common.crafting.IShapedRecipe;
import java.util.*;

/** Server-owned crafting through the RPG bags, preserving the original workstation validity. */
public final class RpgCraftingMenu extends RpgCharacterMenu {
    public static final int SELECT = 65536, QUANTITY = 131072, START = 1, ALL = 2, STOP = 3;
    public static final int MAX_BATCH = 999;
    // Adapter cadence; this is not a recovered JX3 profession recipe duration.
    private static final int CRAFT_TICKS = 10;
    private final Player owner;
    private final AbstractContainerMenu workstation;
    private final ContainerData state = new SimpleContainerData(6);
    public final int initialProfession;
    private net.minecraft.core.BlockPos overviewWorkstation;
    private boolean workstationRemoved;
    private long nextCraft;
    private final List<CraftingRecipe> recipes;

    public RpgCraftingMenu(int id, Inventory inventory) {
        this(id, inventory, 15);
    }
    public RpgCraftingMenu(int id, Inventory inventory, int profession) {
        this(id, inventory, RpgNativeStackCount.container(RpgBagStorage.TOTAL), clientCapacities(), null, profession);
    }
    public RpgCraftingMenu(int id, Inventory inventory, RpgBagStorage storage, AbstractContainerMenu workstation) {
        this(id, inventory, storage, capacityData(storage), workstation, 15);
    }
    public RpgCraftingMenu(int id, Inventory inventory, RpgBagStorage storage, int profession) {
        this(id, inventory, storage, capacityData(storage), null, profession);
    }
    private RpgCraftingMenu(int id, Inventory inventory, Container storage, ContainerData capacities, AbstractContainerMenu workstation, int profession) {
        super(RpgBagRegistry.CRAFTING.get(), id, inventory, storage, capacities);
        owner = inventory.player; this.workstation = workstation; initialProfession = profession;
        recipes = owner.level().getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING).stream()
                .filter(recipe -> !recipe.isSpecial() && recipe.canCraftInDimensions(3, 3)
                        && recipe.getIngredients().size() <= 9 && recipe.getIngredients().stream().anyMatch(i -> !i.isEmpty())
                        && !recipe.getResultItem(owner.level().registryAccess()).isEmpty())
                .sorted(Comparator.comparing(recipe -> recipe.getId().toString())).limit(32767).toList();
        state.set(0, -1); state.set(1, 1); state.set(5, 1); addDataSlots(state);
    }
    public List<CraftingRecipe> recipes() { return recipes; }
    public int selection() { return state.get(0); }
    public int quantity() { return state.get(1); }
    public int remaining() { return state.get(2); }
    public int completed() { return state.get(3); }
    public int problem() { return state.get(4); }
    public CraftingRecipe selected() { int i = selection(); return i >= 0 && i < recipes.size() ? recipes.get(i) : null; }
    public boolean craftingOpen() { return state.get(5) != 0; }
    private boolean accessible(Player player) {
        return craftingOpen() && stillValid(player) && (workstation == null || workstation.stillValid(player));
    }
    private boolean usableTable(net.minecraft.core.BlockPos pos) {
        return pos != null && owner.distanceToSqr(pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5) <= 64
                && owner.level().hasChunkAt(pos) && owner.level().getBlockState(pos).is(net.minecraft.world.level.block.Blocks.CRAFTING_TABLE);
    }
    private boolean manufacturingPlace(boolean find) {
        if (workstation != null) return workstation.stillValid(owner);
        if (usableTable(overviewWorkstation)) return true;
        overviewWorkstation = null;
        if (find) for (var pos : net.minecraft.core.BlockPos.betweenClosed(owner.blockPosition().offset(-8, -8, -8), owner.blockPosition().offset(8, 8, 8)))
            if (usableTable(pos)) { overviewWorkstation = pos.immutable(); return true; }
        return false;
    }
    private void closeCrafting(Player player) {
        state.set(2, 0); state.set(5, 0);
        if (workstation != null && !workstationRemoved) { workstationRemoved = true; workstation.removed(player); }
    }
    private boolean known(CraftingRecipe recipe) {
        return !(owner instanceof ServerPlayer p) || !p.level().getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_LIMITED_CRAFTING)
                || p.getRecipeBook().contains(recipe);
    }
    public int[] allocation(CraftingRecipe recipe, Set<Integer> locked) {
        var ingredients = recipe.getIngredients().stream().filter(i -> !i.isEmpty()).toList();
        var addresses = RpgBagStorage.itemAddresses();
        int[] counts = new int[addresses.size()];
        for (int i = 0; i < counts.length; i++) {
            int address = addresses.get(i);
            counts[i] = slots.get(address).isActive() && !locked.contains(address) ? storage().getItem(address).getCount() : 0;
        }
        java.util.function.BiPredicate<Integer, Integer> accepts = (ingredient, slot) -> ingredients.get(ingredient).test(storage().getItem(addresses.get(slot)));
        int batch = Jx3CraftAllocation.maximumBatches(ingredients.size(), counts, accepts, Math.max(1, remaining()));
        int[] assigned = Jx3CraftAllocation.assignBatch(ingredients.size(), counts, accepts, batch);
        if (assigned != null) for (int i = 0; i < assigned.length; i++) assigned[i] = addresses.get(assigned[i]);
        return assigned;
    }
    public int availableBatches(CraftingRecipe recipe, Set<Integer> locked) {
        var ingredients = recipe.getIngredients().stream().filter(i -> !i.isEmpty()).toList();
        var addresses = RpgBagStorage.itemAddresses();
        int[] counts = new int[addresses.size()];
        for (int i = 0; i < counts.length; i++) {
            int address = addresses.get(i);
            counts[i] = slots.get(address).isActive() && !locked.contains(address) ? storage().getItem(address).getCount() : 0;
        }
        return Jx3CraftAllocation.maximumBatches(ingredients.size(), counts,
                (ingredient, slot) -> ingredients.get(ingredient).test(storage().getItem(addresses.get(slot))), MAX_BATCH);
    }
    public void action(ServerPlayer player, int action, String recipe, int amount) {
        if (player.containerMenu != this || !accessible(player)) return;
        if (action == 0) {
            for (int i = 0; i < recipes.size(); i++) if (recipes.get(i).getId().toString().equals(recipe)) {
                clickMenuButton(player, SELECT + i); break;
            }
        } else if (action == 4 && amount >= 1 && amount <= MAX_BATCH) clickMenuButton(player, QUANTITY + amount);
        else if (action >= START && action <= STOP) clickMenuButton(player, action);
        broadcastChanges();
    }
    @Override public boolean clickMenuButton(Player player, int button) {
        if (!(player instanceof ServerPlayer) || !stillValid(player) || player.containerMenu != this) return false;
        if (button == com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3MenuButtons.CRAFTING_CLOSE) {
            closeCrafting(player); broadcastChanges(); return true;
        }
        if (button != START && button != ALL && button != STOP && button < SELECT) return super.clickMenuButton(player, button);
        if (!accessible(player)) return false;
        if (button >= SELECT && button < SELECT + recipes.size()) {
            if (remaining() != 0) return false;
            state.set(0, button - SELECT); state.set(3, 0); state.set(4, 0); return true;
        }
        if (button > QUANTITY && button <= QUANTITY + MAX_BATCH) {
            if (remaining() != 0) return false;
            state.set(1, button - QUANTITY); return true;
        }
        if (button == STOP) { state.set(2, 0); return true; }
        if (button == START || button == ALL) {
            if (remaining() != 0 || selected() == null || !getCarried().isEmpty()) return false;
            if (!known(selected())) { state.set(4, 3); return false; }
            if (!manufacturingPlace(true)) { state.set(4, 4); return false; }
            int count = button == ALL ? availableBatches(selected(), RpgServer.get(((ServerPlayer) player).server).character((ServerPlayer) player).lockedInventory) : quantity();
            if (count == 0) { state.set(4, 1); return false; }
            state.set(2, count); state.set(3, 0); state.set(4, 0);
            nextCraft = player.level().getGameTime() + CRAFT_TICKS; return true;
        }
        return super.clickMenuButton(player, button);
    }
    @Override public void broadcastChanges() {
        if (!owner.level().isClientSide && craftingOpen() && !accessible(owner)) closeCrafting(owner);
        if (owner instanceof ServerPlayer p && remaining() > 0 && p.level().getGameTime() >= nextCraft) {
            nextCraft = p.level().getGameTime() + CRAFT_TICKS;
            if (!accessible(p) || p.containerMenu != this || !getCarried().isEmpty()) state.set(2, 0);
            else if (craft(p)) { state.set(2, remaining() - 1); state.set(3, completed() + 1); }
            else state.set(2, 0);
        }
        super.broadcastChanges();
    }
    private boolean craft(ServerPlayer player) {
        if (!manufacturingPlace(false)) { state.set(4, 4); return false; }
        var recipe = selected();
        if (recipe == null || !known(recipe)) { state.set(4, 3); return false; }
        var assigned = allocation(recipe, RpgServer.get(player.server).character(player).lockedInventory);
        if (assigned == null) { state.set(4, 1); return false; }
        int width = recipe instanceof IShapedRecipe<?> shaped ? shaped.getRecipeWidth() : 3;
        if (width < 1 || width > 3 || (recipe.getIngredients().size() + width - 1) / width > 3) { state.set(4, 3); return false; }
        var inputs = NonNullList.withSize(9, ItemStack.EMPTY);
        int next = 0;
        for (int i = 0; i < recipe.getIngredients().size(); i++) if (!recipe.getIngredients().get(i).isEmpty()) {
            inputs.set(i / width * 3 + i % width, storage().getItem(assigned[next++]).copyWithCount(1));
        }
        var grid = new TransientCraftingContainer(this, 3, 3, inputs);
        if (!recipe.matches(grid, player.level())) { state.set(4, 3); return false; }
        ItemStack output = recipe.assemble(grid, player.level().registryAccess());
        if (output.isEmpty() || !output.isItemEnabled(player.level().enabledFeatures())) { state.set(4, 3); return false; }
        NonNullList<ItemStack> remainders;
        net.minecraftforge.common.ForgeHooks.setCraftingPlayer(player);
        try { remainders = recipe.getRemainingItems(grid); }
        finally { net.minecraftforge.common.ForgeHooks.setCraftingPlayer(null); }
        // Plan the whole transaction before consuming anything. Output AND buckets/bottles must fit.
        var after = new RpgBagStorage();
        for (int i = 0; i < RpgBagStorage.TOTAL; i++) after.setItem(i, storage().getItem(i).copy());
        for (int address : assigned) after.getItem(address).shrink(1);
        var product = output.copy(); after.insert(product);
        if (!product.isEmpty()) { state.set(4, 2); return false; }
        for (var remainder : remainders) {
            var item = remainder.copy(); after.insert(item);
            if (!item.isEmpty()) { state.set(4, 2); return false; }
        }
        for (int address : RpgBagStorage.itemAddresses()) if (!ItemStack.matches(storage().getItem(address), after.getItem(address)))
            storage().setItem(address, after.getItem(address));
        storage().setChanged();
        output.onCraftedBy(player.level(), player, output.getCount());
        net.minecraftforge.event.ForgeEventFactory.firePlayerCraftingEvent(player, output, grid);
        player.awardRecipes(List.of(recipe));
        state.set(4, 0); return true;
    }
    @Override public void removed(Player player) {
        closeCrafting(player);
        super.removed(player);
    }
}
