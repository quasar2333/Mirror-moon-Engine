package com.ultimate_kevin.mirror_moon_engine.rpg.runtime;

import com.ultimate_kevin.mirror_moon_engine.MirrorMoonEngine;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class RpgBagRegistry {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MirrorMoonEngine.MOD_ID);
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, MirrorMoonEngine.MOD_ID);
    public static final RegistryObject<Item> SMALL_BAG = ITEMS.register("small_bag", () -> new RpgBagItem(12));
    public static final RegistryObject<Item> NATIVE_EQUIPMENT = ITEMS.register("native_equipment", RpgNativeEquipmentItem::new);
    public static final RegistryObject<Item> NATIVE_STONE = ITEMS.register("native_stone", RpgNativeStoneItem::new);
    public static final RegistryObject<Item> RECIPE_BOOK = ITEMS.register("recipe_book", RpgRecipeBookItem::new);
    public static final RegistryObject<Item> TRAVELLER_BAG = ITEMS.register("traveller_bag", () -> new RpgBagItem(32,net.minecraft.world.item.Rarity.UNCOMMON));
    public static final RegistryObject<Item> SILK_BAG = ITEMS.register("silk_bag", () -> new RpgBagItem(26,net.minecraft.world.item.Rarity.EPIC));
    public static final RegistryObject<Item> SOFT_SILK_BAG = ITEMS.register("soft_silk_bag", () -> new RpgBagItem(30,net.minecraft.world.item.Rarity.EPIC));
    public static final RegistryObject<Item> LANTERN_BAG = ITEMS.register("lantern_bag", () -> new RpgBagItem(30,net.minecraft.world.item.Rarity.RARE));
    public static final RegistryObject<MenuType<RpgBagMenu>> BACKPACK = MENUS.register("backpack", () -> IForgeMenuType.create((id, inventory, data) -> new RpgBagMenu(id, inventory)));
    public static final RegistryObject<MenuType<RpgCraftingMenu>> CRAFTING = MENUS.register("crafting", () -> IForgeMenuType.create((id, inventory, data) -> new RpgCraftingMenu(id, inventory, data==null||!data.isReadable()?15:data.readVarInt())));
    public static final RegistryObject<MenuType<RpgCharacterMenu>> CHARACTER = MENUS.register("character", () -> IForgeMenuType.create((id, inventory, data) -> new RpgCharacterMenu(id, inventory)));
    public static final RegistryObject<MenuType<RpgRefiningMenu>> REFINING = MENUS.register("refining", () -> IForgeMenuType.create((id,inventory,data)->new RpgRefiningMenu(id,inventory,data.readEnum(com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3EquipmentSlot.class))));
    public static final RegistryObject<MenuType<RpgContainerMenu>> STORAGE = MENUS.register("storage", () -> IForgeMenuType.create((id, inventory, data) -> new RpgContainerMenu(id, inventory)));
    public static final RegistryObject<MenuType<RpgBankMenu>> BANK = MENUS.register("personal_bank", () -> IForgeMenuType.create((id, inventory, data) -> new RpgBankMenu(id, inventory)));
    public static final RegistryObject<MenuType<RpgShopMenu>> SHOP = MENUS.register("npc_shop", () -> IForgeMenuType.create((id,inventory,data)->new RpgShopMenu(id,inventory,data==null||data.readableBytes()<4?0:data.readInt())));
    public static final RegistryObject<MenuType<RpgDesktopMenu>> DESKTOP = MENUS.register("desktop", () -> IForgeMenuType.create((id, inventory, data) -> new RpgDesktopMenu(id, inventory, data.readVarInt())));
    private RpgBagRegistry() {}
    public static void register(net.minecraftforge.eventbus.api.IEventBus bus) { ITEMS.register(bus); MENUS.register(bus); }
}
