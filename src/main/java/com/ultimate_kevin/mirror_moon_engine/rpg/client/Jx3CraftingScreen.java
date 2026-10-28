package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgBagStorage;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgCraftingMenu;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3ScrollGeometry;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3ScrollGroup;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.CraftingRecipe;
import org.lwjgl.glfw.GLFW;
import java.util.*;

/** Original CraftManagePanelnew over the same authoritative bags used by combat and inventory. */
public final class Jx3CraftingScreen extends Jx3BackpackScreen<RpgCraftingMenu> {
    private final Jx3Layout craft = Jx3UiSkin.layout("craft");
    private int panelX, panelY, scroll, refreshed = -1;
    private boolean positioned, onlyMake, makeAll, draggingPanel, draggingScroll;
    private double dragX, dragY, thumbGrab, wheelRemainder;
    private int profession = Jx3CraftProfessions.ARTISAN;
    private String query = "";
    private EditBox search;
    private Jx3OriginalNumberField quantity;
    private Jx3OriginalButton make;
    private List<Integer> filtered = List.of();
    private List<ListRow> listRows = List.of();
    private Jx3ScrollGroup listGeometry = new Jx3ScrollGroup(new int[0], 306, 10);
    private final Map<Integer, Integer> expandedGroups = new HashMap<>(), selectedRecipes = new HashMap<>();
    private int pendingSelection = -1, requestedSelection = -1;
    private boolean selectFirstSearch;
    private final Map<Integer, Integer> available = new HashMap<>();
    private final List<ItemHit> itemHits = new ArrayList<>();
    private record ItemHit(Jx3Layout.Rect bounds, ItemStack item) {}
    private record Material(Ingredient ingredient, int count) {}
    private record ListRow(int group, int recipe) { boolean header() { return recipe < 0; } }

    public Jx3CraftingScreen(RpgCraftingMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        profession = menu.initialProfession;
        if (craft == null) throw new IllegalStateException("原制造窗口资源尚未加载");
    }
    @Override Jx3Layout originalWindow() { return craft; }
    @Override protected boolean backpackVisible() { return !Jx3DesktopScreen.owns(this); }
    @Override boolean desktopContains(double x, double y) { return desktopModal() || panel().contains(viewport.local(x), viewport.local(y)); }
    Jx3Layout.Rect desktopBounds() { var r = panel(); return new Jx3Layout.Rect(viewport.pixel(r.x()), viewport.pixel(r.y()), viewport.pixel(r.width()), viewport.pixel(r.height())); }
    private Jx3Layout.Rect panel() { return new Jx3Layout.Rect(panelX, panelY, craft.width() / 2, craft.height() / 2); }
    private Jx3Layout.Rect rect(String name) {
        var r = craft.rectangle(name, 0, 0).scaled(.5);
        return new Jx3Layout.Rect(panelX + r.x(), panelY + r.y(), r.width(), r.height());
    }
    @Override public boolean textInputActive() {
        return search != null && search.isFocused() || quantity != null && quantity.isFocused() || super.textInputActive();
    }
    @Override protected int maximumPanelWidth() { return backpackVisible() ? Math.max(297, width - craft.width() / 2 - 15) : width; }
    @Override protected boolean slotStatesBlocked() { return draggingPanel || draggingScroll || super.slotStatesBlocked(); }
    @Override protected void initContents() {
        var window = minecraft.getWindow();
        viewport = viewport.fitCanvas(window.getGuiScaledWidth(), window.getGuiScaledHeight(), backpackVisible() ? 700 : 385, 250);
        width = viewport.width(); height = viewport.height();
        if (!positioned) { panelX = 4; panelY = Math.max(0, (height - craft.height() / 2) / 2 - 8); positioned = true; }
        panelX = Math.max(0, Math.min(width - panel().width(), panelX));
        panelY = Math.max(0, Math.min(height - panel().height(), panelY));
        draggingPanel = false; draggingScroll = false; refreshed = -1; super.initContents();
    }
    private Jx3OriginalButton control(String section, String text, String caption, Runnable action) {
        var r = rect(section);
        return addRenderableWidget(Jx3OriginalButton.template(craft, "craft", section, text, r.x(), r.y(), caption, action));
    }
    private void send(int button) {
        int action = button >= RpgCraftingMenu.QUANTITY ? 4 : button >= RpgCraftingMenu.SELECT ? 0 : button;
        String recipe = action == 0 ? menu.recipes().get(button - RpgCraftingMenu.SELECT).getId().toString() : "";
        com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork.CHANNEL.sendToServer(
                new com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork.CraftAction(menu.containerId, action, recipe,
                        action == 4 ? button - RpgCraftingMenu.QUANTITY : 0));
    }
    private int group(int index) {
        var recipe = menu.recipes().get(index);
        return Jx3CraftProfessions.group(profession, recipe, recipe.getResultItem(minecraft.level.registryAccess()));
    }
    private void selectRecipe(int index) {
        pendingSelection = index;
        selectedRecipes.put(profession, index);
    }
    @Override protected void containerTick() {
        super.containerTick(); refresh();
        if (pendingSelection >= 0 && menu.remaining() == 0) {
            int index = pendingSelection; pendingSelection = -1;
            if (filtered.contains(index)) {
                requestedSelection = index;
                if (menu.selection() != index) send(RpgCraftingMenu.SELECT + index);
            }
        }
    }
    void chooseProfession(int id) {
        if (menu.remaining() > 0 || profession == id) return;
        profession = id; scroll = 0; wheelRemainder = 0; refreshed = -1;
        pendingSelection = -1; requestedSelection = -1;
        search.setValue(""); search.setFocused(false);
        Integer remembered = selectedRecipes.get(profession);
        if (remembered != null) expandedGroups.put(profession, group(remembered));
        refresh();
        if (remembered != null && filtered.contains(remembered)) selectRecipe(remembered);
    }
    private int amount() { try { return Math.max(1, Math.min(RpgCraftingMenu.MAX_BATCH, Integer.parseInt(quantity.getValue()))); } catch (NumberFormatException ignored) { return 1; } }
    private void setAmount(int value) { quantity.setValue(Integer.toString(Math.max(1, Math.min(RpgCraftingMenu.MAX_BATCH, value)))); }
    @Override protected void rebuildControls() {
        String oldAmount = quantity == null ? Integer.toString(menu.quantity()) : quantity.getValue();
        if (backpackVisible()) leftPos = Math.max(craft.width() / 2 + 12, Math.min(leftPos, width - imageWidth));
        super.rebuildControls();
        var tabs = rect("WndContainer_CraftList");
        var professions = Jx3CraftProfessions.manufacturing();
        for (int i = 0; i < professions.size(); i++) {
            var entry = professions.get(i);
            addRenderableWidget(Jx3OriginalButton.template(craft, "craft", "CheckBox_CraftTitleMod", "Text_CraftMod",
                    tabs.x() + i * craft.number("CheckBox_CraftTitleMod", "Width", 68) * .5f, tabs.y(), entry.name(),
                    () -> chooseProfession(entry.id())).selected(() -> profession == entry.id()));
        }
        search = new Jx3OriginalEditBox(craft, "Edit_Search", rect("Edit_Search"), Component.literal("搜索配方"));
        search.setValue(query); search.setResponder(value -> {
            query = value; scroll = 0; refreshed = -1; pendingSelection = -1; selectFirstSearch = !value.isBlank();
        }); addRenderableWidget(search);
        quantity = new Jx3OriginalNumberField(craft, "Edit_Number", rect("Edit_Number"), Component.literal("制造次数"));
        quantity.setMaxLength(3); quantity.setValue(oldAmount); addRenderableWidget(quantity);
        control("Btn_Close", null, "", this::onClose);
        control("Btn_Del", null, "", () -> setAmount(amount() - 1));
        control("Btn_Add", null, "", () -> setAmount(amount() + 1));
        control("CheckBox_MakeAll", "Text_makeAll", "全部制造", () -> makeAll = !makeAll).selected(() -> makeAll);
        control("CheckBox_Make", null, "", () -> { onlyMake = !onlyMake; scroll = 0; refreshed = -1; }).selected(() -> onlyMake);
        make = control("Btn_Make", "Text_Make", "制造", () -> {
            if (menu.remaining() > 0) send(RpgCraftingMenu.STOP);
            else if (selectedInProfession() != null) { send(RpgCraftingMenu.QUANTITY + amount()); send(makeAll ? RpgCraftingMenu.ALL : RpgCraftingMenu.START); }
        });
    }
    private Set<Integer> locks() {
        var result = new HashSet<Integer>();
        if (RpgClient.state.has("lockedInventory")) for (var address : RpgClient.state.getAsJsonArray("lockedInventory")) result.add(address.getAsInt());
        return result;
    }
    private void refresh() {
        int tick = minecraft.player.tickCount / 10;
        if (refreshed == tick) return; refreshed = tick;
        String match = query.strip().toLowerCase(Locale.ROOT);
        var locks = locks(); var result = new ArrayList<Integer>(); available.clear();
        for (int i = 0; i < menu.recipes().size(); i++) {
            var recipe = menu.recipes().get(i); var item = recipe.getResultItem(minecraft.level.registryAccess());
            if (Jx3CraftProfessions.profession(recipe, item) != profession) continue;
            if (!match.isEmpty() && !item.getHoverName().getString().toLowerCase(Locale.ROOT).contains(match)
                    && !recipe.getId().toString().contains(match)) continue;
            if (onlyMake && batches(i, locks) == 0) continue;
            result.add(i);
        }
        filtered = result;
        var rows = new ArrayList<ListRow>();
        if (!match.isEmpty()) {
            // Original UpdateSearchList bypasses the collapsed title containers.
            for (int index : filtered) rows.add(new ListRow(group(index), index));
            if (selectFirstSearch && !filtered.isEmpty()) selectRecipe(filtered.get(0));
            selectFirstSearch = false;
        } else {
            var grouped = new TreeMap<Integer, List<Integer>>();
            for (int index : filtered) grouped.computeIfAbsent(group(index), ignored -> new ArrayList<>()).add(index);
            Integer expanded = expandedGroups.get(profession);
            if (!grouped.isEmpty() && (expanded == null || expanded >= 0 && !grouped.containsKey(expanded))) {
                expanded = grouped.firstKey(); expandedGroups.put(profession, expanded);
                selectRecipe(grouped.get(expanded).get(0));
            }
            for (var entry : grouped.entrySet()) {
                rows.add(new ListRow(entry.getKey(), -1));
                if (Objects.equals(expanded, entry.getKey()))
                    for (int index : entry.getValue()) rows.add(new ListRow(entry.getKey(), index));
            }
            if (menu.remaining() == 0 && pendingSelection < 0 && !filtered.contains(menu.selection())
                    && (requestedSelection < 0 || requestedSelection == menu.selection())
                    && expanded != null && grouped.containsKey(expanded)) selectRecipe(grouped.get(expanded).get(0));
        }
        listRows = List.copyOf(rows);
        listGeometry = new Jx3ScrollGroup(rows.stream().mapToInt(r -> craft.number(r.header() ? "Handle_Title" : "Handle_ItemsMod", "Height", r.header() ? 36 : 28)).toArray(),
                craft.number("Handle_All", "Height", 306), craft.number("WndScroll_List", "SetpSize", 10));
        scroll = Math.max(0, Math.min(scroll, maximumScroll()));
    }
    private void toggleGroup(int id) {
        if (menu.remaining() > 0) return;
        boolean closing = Objects.equals(expandedGroups.get(profession), id);
        expandedGroups.put(profession, closing ? -1 : id); pendingSelection = -1;
        if (!closing) filtered.stream().filter(i -> group(i) == id).findFirst().ifPresent(this::selectRecipe);
        refreshed = -1; refresh();
        // Keep the newly expanded title visible after the preceding group's rows vanish.
        if (!closing) for (int i = 0; i < listRows.size(); i++) if (listRows.get(i).header() && listRows.get(i).group() == id) {
            scroll = Math.min(scroll, listGeometry.rowTop(i) / craft.number("WndScroll_List", "SetpSize", 10)); break;
        }
    }
    private int batches(int index, Set<Integer> locks) { return available.computeIfAbsent(index, i -> menu.availableBatches(menu.recipes().get(i), locks)); }
    private Jx3Layout.Rect listBounds() { return rect("Handle_All"); }
    private int maximumScroll() { return listGeometry.maximum(); }
    private Jx3ScrollGeometry scrollbar() {
        var r = rect("Scroll_List");
        return Jx3ScrollGeometry.vertical(r.x(), r.y(), r.width(), r.height(), maximumScroll(),
                craft.number("Scroll_List", "PageStepCount", 6), scroll, true, false, craft.number("Btn_List", "Height", 60) * .5);
    }
    private void image(GuiGraphics g, String name) {
        String alias = name.equals("Image_theme") ? Jx3CraftProfessions.get(profession).theme() : "craft/" + name.toLowerCase(Locale.ROOT);
        var art = Jx3UiSkin.sprite(alias); if (art == null) return;
        var r = craft.rectangle(name, art.width, art.height);
        Jx3OriginalImage.draw(g, alias, craft.number(name, "ImageType", 0), craft.number(name, "Alpha", 255),
                panelX + r.x() * .5f, panelY + r.y() * .5f, r.width() * .5f, r.height() * .5f, .5f);
    }
    private void item(GuiGraphics g, ItemStack item, Jx3Layout.Rect r) {
        if (item.isEmpty()) return;
        if (!Jx3UiSkin.drawItemIcon(g, item, r.x(), r.y(), r.width())) {
            g.pose().pushPose(); g.pose().translate(r.x(), r.y(), 0); g.pose().scale(r.width() / 16f, r.height() / 16f, 1);
            Jx3GuiGraphics.objectIcon(g, item, 0, 0, null); g.flush(); g.pose().popPose();
        }
        g.flush(); g.pose().pushPose(); g.pose().translate(0, 0, 300);
        Jx3OriginalImage.draw(g, Jx3UiSkin.itemQuality(item), 0, 255, r.x(), r.y(), r.width(), r.height(), .5f);
        g.flush(); g.pose().popPose();
        itemHits.add(new ItemHit(r, item));
    }
    private Jx3Layout.Rect row(int i) {
        var r = listBounds(); var geometry = listGeometry.atStep(scroll);
        int width = listRows.get(i).header() ? craft.number("Handle_Title", "Width", 213) : craft.number("Handle_ItemsMod", "Width", 230);
        var local = new Jx3Layout.Rect(0, geometry.rowTop(i), width, geometry.rowHeight(i)).scaled(.5);
        return new Jx3Layout.Rect(r.x(), r.y() + local.y(), local.width(), local.height());
    }
    private void groupImage(GuiGraphics g, String section, String alias, Jx3Layout.Rect row) {
        var r = craft.within(section, "Handle_Title", 0, 0).scaled(.5);
        Jx3OriginalImage.draw(g, alias, craft.number(section, "ImageType", 0), craft.number(section, "Alpha", 255),
                row.x() + r.x(), row.y() + r.y(), r.width(), r.height(), .5f);
    }
    private void groupHeader(GuiGraphics g, ListRow entry, Jx3Layout.Rect row, int mx, int my) {
        boolean expanded = Objects.equals(expandedGroups.get(profession), entry.group()), hover = row.contains(mx, my);
        groupImage(g, "Image_TitleBtnNomal", !expanded && hover ? "craft/group_title_hover" : "craft/image_titlebtnnomal", row);
        groupImage(g, "Image_IconPackUp", expanded ? "craft/group_open" : hover ? "craft/group_closed_hover" : "craft/image_iconpackup", row);
        var text = craft.within("Text_ListTitle", "Handle_Title", 0, 0).scaled(.5);
        line(g, "Text_ListTitle", Jx3CraftProfessions.groupName(profession, entry.group()),
                new Jx3Layout.Rect(row.x() + text.x(), row.y() + text.y(), text.width(), text.height()), 0xFFE1EDEE);
    }
    private void line(GuiGraphics g, String section, String value, Jx3Layout.Rect r, int color) {
        Jx3OriginalText.drawColoredLineBox(g, craft, section, value, r.x(), r.y(), r.width(), r.height(), color);
    }
    private List<Material> materials() {
        var result = new ArrayList<Material>();
        if (menu.selected() == null) return result;
        for (var ingredient : menu.selected().getIngredients()) {
            if (ingredient.isEmpty()) continue;
            int found = -1;
            for (int i = 0; i < result.size(); i++) if (result.get(i).ingredient().toJson().equals(ingredient.toJson())) { found = i; break; }
            if (found < 0) result.add(new Material(ingredient, 1));
            else { var old = result.get(found); result.set(found, new Material(old.ingredient(), old.count() + 1)); }
        }
        return result;
    }
    private CraftingRecipe selectedInProfession() {
        if (pendingSelection >= 0 || requestedSelection >= 0 && requestedSelection != menu.selection()) return null;
        if (!filtered.contains(menu.selection())) return null;
        var selected = menu.selected();
        return selected != null && Jx3CraftProfessions.profession(selected, selected.getResultItem(minecraft.level.registryAccess())) == profession ? selected : null;
    }
    @Override protected void renderBg(GuiGraphics g, float partial, int mx, int my) {
        super.renderBg(g, partial, mx, my); refresh(); itemHits.clear();
        for (String section : List.of("Image_Glassmorphism_770x500", "Image_Bg_Title_770x500", "Image_Bg_770x500",
                "Image_Bg_770x500_Ornament", "Image_TextureR_770x500", "Image_TextureL_770x500", "Image_theme",
                "Image_fengexian", "Image_SFBg2", "Image_searchIcon", "Image_bgComtemt", "Image_bgNum", "Image_BgTarget")) {
            if (filtered.isEmpty() && menu.remaining() == 0 && Set.of("Image_bgComtemt", "Image_bgNum", "Image_BgTarget").contains(section)) continue;
            image(g, section);
        }
        Jx3OriginalText.draw(g, craft, "Text_BookTitle", Jx3CraftProfessions.get(profession).name(), panelX, panelY, 0xFFE1EDEE);
        line(g, "Text_Search", "配方 (" + filtered.size() + ")", new Jx3Layout.Rect(panelX + 15, panelY + 43, 99, 12), 0xFFE1EDEE);
        line(g, "Text_CanMake", "可制造", new Jx3Layout.Rect(panelX + 19, panelY + 231, 70, 10), 0xFFE1EDEE);
        var clip = listBounds(); var locked = locks();
        // Scissor coordinates are in the GUI viewport; the original Handle uses pixel scrolling.
        g.enableScissor(viewport.pixel(clip.x()), viewport.pixel(clip.y()), viewport.pixel(clip.x() + clip.width()), viewport.pixel(clip.y() + clip.height()));
        for (int i = Math.max(0, listGeometry.atStep(scroll).rowAt(0)); i < listRows.size() && row(i).y() < clip.y() + clip.height(); i++) {
            var entry = listRows.get(i); var r = row(i);
            if (entry.header()) { groupHeader(g, entry, r, mx, my); continue; }
            int index = entry.recipe(); var recipe = menu.recipes().get(index);
            String state = index == menu.selection() ? "image_itemslistselected" : r.contains(mx, my) ? "image_itemslistcover" : null;
            if (state != null) Jx3OriginalImage.draw(g, "craft/" + state, 10, 255, r.x(), r.y(), r.width(), r.height(), .5f);
            var item = recipe.getResultItem(minecraft.level.registryAccess());
            // No fictitious profession level: use its vacant span for the Minecraft item name.
            line(g, "Text_ItemsName", item.getHoverName().getString(), new Jx3Layout.Rect(r.x() + 4, r.y() + 2, 81, 11), index == menu.selection() ? 0xFFFFE69D : 0xFFE1EDEE);
            int count = batches(index, locked);
            line(g, "Text_ItemsNum", count > 0 ? Integer.toString(count) : "", new Jx3Layout.Rect(r.x() + 87, r.y() + 2, 20, 11), 0xFFC4D5D6);
        }
        g.disableScissor();
        var bar = scrollbar();
        if (bar.thumb() != null) {
            var thumb = bar.thumb(); String state = draggingScroll ? "pressed" : thumb.contains(mx, my) ? "hover" : "normal";
            Jx3OriginalImage.draw(g, "craft/btn_list_" + state, 0, 255, (float) thumb.x(), (float) thumb.y(),
                    craft.number("Btn_List", "Width", 12) * .5f, (float) thumb.height(), .5f);
        }
        var selected = selectedInProfession();
        if (selected != null) {
            var output = selected.getResultItem(minecraft.level.registryAccess()); item(g, output, rect("Box_Item"));
            Jx3OriginalText.draw(g, craft, "Text_Item", output.getHoverName().getString() + (output.getCount() > 1 ? " ×" + output.getCount() : ""), panelX, panelY, 0xFFE1EDEE);
            var materials = materials();
            for (int i = 0; i < materials.size(); i++) {
                var material = materials.get(i); int available = 0; ItemStack icon = ItemStack.EMPTY;
                for (int address : RpgBagStorage.itemAddresses()) if (menu.slots.get(address).isActive() && !locked.contains(address)) {
                    var stack = menu.storage().getItem(address);
                    if (material.ingredient().test(stack)) { available += stack.getCount(); if (icon.isEmpty()) icon = stack.copyWithCount(1); }
                }
                if (icon.isEmpty() && material.ingredient().getItems().length > 0) icon = material.ingredient().getItems()[0];
                var base = rect("Box_ItemRaw"); var r = new Jx3Layout.Rect(base.x() + i % 5 * 41, base.y() + i / 5 * 34, base.width(), base.height());
                item(g, icon, r);
                int need = material.count() * (makeAll ? Math.max(1, batches(menu.selection(), locked)) : amount());
                boolean enough = available >= need;
                int scheme = enough ? 15 : 17;
                var countFont = Jx3UiSkin.font(scheme); String count = available + "/" + need;
                g.flush(); g.pose().pushPose(); g.pose().translate(0, 0, 350);
                g.drawString(countFont, count, r.x() + r.width() - countFont.getSplitter().stringWidth(count),
                        r.y() + r.height() - Jx3UiSkin.fontHeight(scheme), Jx3UiSkin.textColor(scheme, "", enough ? 0xFFFFFFFF : 0xFFFF7777), false);
                var name = rect("Text_materialName");
                Jx3OriginalText.drawBox(g, craft.withFontScheme("Text_materialName", enough ? 18 : 111), "Text_materialName",
                        icon.getHoverName().getString(), name.x() + i % 5 * 41, name.y() + i / 5 * 34, name.width(), name.height(), 0xFFFFFFFF);
                g.flush(); g.pose().popPose();
            }
        }
        String status = menu.remaining() > 0 ? "制造中：" + menu.completed() + " / " + (menu.completed() + menu.remaining()) : switch (menu.problem()) {
            case 1 -> "材料不足，或材料已锁定"; case 2 -> "背包空间不足（含返还材料）"; case 3 -> "此配方当前不可制造"; case 4 -> "需要附近的工作台";
            default -> menu.completed() > 0 ? "已完成 " + menu.completed() + " 次制造" : "材料从背包取用";
        };
        if (selected == null && menu.remaining() == 0) status = "请选择配方";
        line(g, "Text_warning", status, new Jx3Layout.Rect(panelX + 130, panelY + 216, 245, 10), menu.problem() == 0 ? 0xFFE1EDEE : 0xFFFF8888);
        quantity.setEditable(menu.remaining() == 0 && !makeAll);
        boolean detailsVisible = !filtered.isEmpty() || menu.remaining() > 0;
        quantity.visible = detailsVisible;
        for (var child : children()) if (child instanceof Jx3OriginalButton button) {
            if (button.sourceSection().equals("CheckBox_CraftTitleMod")) button.active = menu.remaining() == 0;
            if (Set.of("Btn_Make", "Btn_Add", "Btn_Del", "CheckBox_MakeAll").contains(button.sourceSection())) button.visible = detailsVisible;
        }
        make.active = menu.remaining() > 0 || selected != null && menu.getCarried().isEmpty(); make.setMessage(Component.literal(menu.remaining() > 0 ? "停止" : "制造"));
    }
    @Override protected void renderContents(GuiGraphics g, int mx, int my, float partial) {
        super.renderContents(g, mx, my, partial);
        if (!bagModalOpen()) for (var hit : itemHits) if (hit.bounds().contains(mx, my)) g.renderTooltip(Jx3UiSkin.font(18), hit.item(), mx, my);
    }
    @Override protected boolean clickContents(double x, double y, int button) {
        if (bagModalOpen()) return super.clickContents(x, y, button);
        if (search != null && !search.isMouseOver(x, y)) search.setFocused(false);
        if (quantity != null && !quantity.isMouseOver(x, y)) quantity.setFocused(false);
        if (button == 0 && panel().contains(x, y)) {
            var bar = scrollbar();
            if (bar.thumb() != null && bar.track().contains(x, y)) {
                if (bar.thumb().contains(x, y)) { draggingScroll = true; thumbGrab = y - bar.thumb().y(); }
                else scroll = bar.pagedPosition(y);
                wheelRemainder = 0; return true;
            }
            if (listBounds().contains(x, y)) {
                int i = listGeometry.atStep(scroll).rowAt((y - listBounds().y()) * 2);
                if (i >= 0 && row(i).contains(x, y) && menu.remaining() == 0) {
                    var entry = listRows.get(i);
                    if (entry.header()) toggleGroup(entry.group()); else selectRecipe(entry.recipe());
                }
                return true;
            }
            if (y < panelY + 17 && children().stream().noneMatch(w -> w.isMouseOver(x, y)) && menu.getCarried().isEmpty()) {
                draggingPanel = true; dragX = x - panelX; dragY = y - panelY; return true;
            }
        }
        return super.clickContents(x, y, button);
    }
    @Override protected boolean dragContents(double x, double y, int button, double dx, double dy) {
        if (draggingScroll && button == 0) { scroll = scrollbar().draggedPosition(y, thumbGrab); return true; }
        if (draggingPanel && button == 0) {
            panelX = Math.max(0, Math.min(width - panel().width(), (int) Math.round(x - dragX)));
            panelY = Math.max(0, Math.min(height - panel().height(), (int) Math.round(y - dragY)));
            rebuildControls(); return true;
        }
        return super.dragContents(x, y, button, dx, dy);
    }
    @Override protected boolean releaseContents(double x, double y, int button) {
        if (draggingScroll && button == 0) { draggingScroll = false; return true; }
        if (draggingPanel && button == 0) { draggingPanel = false; return true; }
        return super.releaseContents(x, y, button);
    }
    @Override protected boolean scrollContents(double x, double y, double amount) {
        if (!bagModalOpen() && rect("WndScroll_List").contains(x, y)) {
            wheelRemainder += amount; int steps = (int) wheelRemainder; wheelRemainder -= steps;
            scroll = Math.max(0, Math.min(maximumScroll(), scroll - steps * 3)); return true;
        }
        return super.scrollContents(x, y, amount);
    }
    @Override protected boolean hasClickedOutside(double x, double y, int left, int top, int button) {
        return !panel().contains(x, y) && (!backpackVisible() || super.hasClickedOutside(x, y, left, top, button));
    }
    @Override public boolean keyPressed(int key, int scan, int modifiers) {
        EditBox active = search != null && search.isFocused() ? search : quantity != null && quantity.isFocused() ? quantity : null;
        if (active != null && key != GLFW.GLFW_KEY_ESCAPE && key != GLFW.GLFW_KEY_TAB) {
            if (key == GLFW.GLFW_KEY_ENTER) active.setFocused(false); else active.keyPressed(key, scan, modifiers); return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }
    @Override boolean cameraBackground(double x, double y, int button) {
        return !draggingPanel && !draggingScroll && !(button == 0 && panel().contains(viewport.local(x), viewport.local(y))) && super.cameraBackground(x, y, button);
    }
}
