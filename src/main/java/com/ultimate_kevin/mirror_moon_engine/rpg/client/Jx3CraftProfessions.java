package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.*;
import net.minecraft.world.item.alchemy.PotionBrewing;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingRecipe;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/** Original manufacturing identities/art; Minecraft recipe routing is an explicit adapter. */
final class Jx3CraftProfessions {
    static final int COOKING = 4, TAILORING = 5, FORGING = 6, MEDICINE = 7, ARTISAN = 15;
    record Profession(int id, int craftId, String name, String theme, int originalOrder) {}
    record Group(int profession, int id, String name) {}
    private record Catalog(int format, List<Profession> professions, List<Group> groups) {}
    private static List<Profession> manufacturing = List.of();
    private static List<Group> groups = List.of();

    static void reload(ResourceManager resources) throws java.io.IOException {
        manufacturing = List.of();
        groups = List.of();
        var path = new ResourceLocation("mirror_moon_engine", "ui/jx3_craft_professions.json");
        try (var reader = new InputStreamReader(resources.getResourceOrThrow(path).open(), StandardCharsets.UTF_8)) {
            var catalog = SkillCodec.GSON.fromJson(reader, Catalog.class);
            if (catalog == null || catalog.format() != 1 || catalog.professions() == null
                    || catalog.professions().size() != 5
                    || !catalog.professions().stream().map(Profession::id).collect(Collectors.toSet())
                    .equals(Set.of(COOKING, TAILORING, FORGING, MEDICINE, ARTISAN)))
                throw new IllegalArgumentException("原制造职业表不完整");
            for (var entry : catalog.professions()) if (entry.name() == null || entry.name().isBlank()
                    || entry.theme() == null || Jx3UiSkin.sprite(entry.theme()) == null)
                throw new IllegalArgumentException("原制造职业背景缺失：" + entry.id());
            if (catalog.groups() == null || catalog.groups().isEmpty()
                    || catalog.groups().stream().anyMatch(g -> g.id() < 0 || g.name() == null || g.name().isBlank())
                    || catalog.groups().stream().map(g -> g.profession() + ":" + g.id()).distinct().count() != catalog.groups().size())
                throw new IllegalArgumentException("原制造分组表无效");
            manufacturing = List.copyOf(catalog.professions());
            groups = List.copyOf(catalog.groups());
        }
    }

    static List<Profession> manufacturing() { return manufacturing; }
    static Profession get(int id) { return manufacturing.stream().filter(p -> p.id() == id).findFirst().orElseThrow(); }
    static String groupName(int profession, int id) {
        return groups.stream().filter(g -> g.profession() == profession && g.id() == id).findFirst().orElseThrow().name();
    }

    static int group(int profession, CraftingRecipe recipe, ItemStack output) {
        // IDs/names come from CraftBelongName.txt; assigning Minecraft outputs to
        // them is an adapter, not a substitute for original recipes' szBelong data.
        return switch (profession) {
            case COOKING -> output.is(Items.GOLDEN_APPLE) || output.is(Items.ENCHANTED_GOLDEN_APPLE)
                    || output.is(Items.GOLDEN_CARROT) ? 30 : output.is(Items.CAKE) || output.is(Items.SUSPICIOUS_STEW) ? 40 : 10;
            case TAILORING -> output.getItem() instanceof ArmorItem armor ? switch (armor.getEquipmentSlot()) {
                case HEAD -> 10; case CHEST -> 20; case LEGS -> 30; case FEET -> 40; default -> 100;
            } : 80;
            case FORGING -> output.getItem() instanceof SwordItem ? 30 : output.getItem() instanceof ShieldItem ? 200 : 120;
            case MEDICINE -> output.getItem() instanceof PotionItem ? 10 : 50;
            case ARTISAN -> {
                if (output.is(ItemTags.FLOWERS)) yield 100;
                if (output.is(ItemTags.SAPLINGS) || output.is(ItemTags.LEAVES)) yield 30;
                if (recipe.category() == CraftingBookCategory.REDSTONE || output.is(Items.CHEST)
                        || output.is(Items.TRAPPED_CHEST) || output.is(Items.BARREL) || output.is(Items.FURNACE)
                        || output.is(Items.BLAST_FURNACE) || output.is(Items.SMOKER) || output.is(Items.CRAFTING_TABLE)
                        || output.is(Items.ENCHANTING_TABLE) || output.is(Items.BOOKSHELF)) yield 20;
                yield output.getItem() instanceof BlockItem ? 10 : 90;
            }
            default -> throw new IllegalArgumentException("Unknown manufacturing profession " + profession);
        };
    }

    static int profession(CraftingRecipe recipe, ItemStack output) {
        // Minecraft items have no JX3 profession metadata. Every workstation recipe
        // has exactly one home; the artisan fallback keeps mod/data-pack recipes reachable.
        if (output.isEdible() || output.is(Items.CAKE)) return COOKING;
        if (output.getItem() instanceof ArmorItem || output.is(ItemTags.WOOL) || output.is(ItemTags.WOOL_CARPETS)
                || output.is(ItemTags.BANNERS) || output.is(ItemTags.BEDS) || output.is(Items.STRING)
                || output.is(Items.LEATHER) || output.is(Items.LEAD)) return TAILORING;
        if (PotionBrewing.isIngredient(output) || output.getItem() instanceof PotionItem
                || output.is(Items.GLASS_BOTTLE) || output.is(Items.BREWING_STAND)) return MEDICINE;
        if (recipe.category() == CraftingBookCategory.EQUIPMENT || output.is(net.minecraftforge.common.Tags.Items.INGOTS)
                || output.is(net.minecraftforge.common.Tags.Items.NUGGETS)) return FORGING;
        return ARTISAN;
    }
}
