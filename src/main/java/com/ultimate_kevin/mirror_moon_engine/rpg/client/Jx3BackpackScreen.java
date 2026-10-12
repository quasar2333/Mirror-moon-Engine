package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.mixin.InventorySlotAccessor;
import com.ultimate_kevin.mirror_moon_engine.mixin.ContainerInputAccessor;
import com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PotionItem;
import net.minecraft.world.item.TieredItem;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.Map;
import java.util.WeakHashMap;

/** Original backpack artwork and INI geometry over the native inventory transaction system. */
public final class Jx3BackpackScreen extends AbstractContainerScreen<InventoryMenu> {
    private static final String[] CATEGORIES = {"全部", "装备", "材料", "消耗", "其他"};
    private static final Map<InventoryMenu, int[][]> SLOT_ORIGINS = new WeakHashMap<>();
    static int[][] originalSlots(InventoryMenu menu) {
        return SLOT_ORIGINS.computeIfAbsent(menu, originalMenu -> {
            int[][] coordinates = new int[originalMenu.slots.size()][2];
            for (int i = 0; i < originalMenu.slots.size(); i++) {
                coordinates[i][0] = originalMenu.slots.get(i).x;
                coordinates[i][1] = originalMenu.slots.get(i).y;
            }
            return coordinates;
        });
    }
    private final Jx3BackpackLayout original;
    private final int[][] savedSlots;
    private final List<Slot> visibleSlots = new ArrayList<>();
    private EditBox search;
    private String query = "", category = "全部";
    private boolean splitting, locking, dragging;
    private double dragX, dragY;
    private int gridX, gridY, step, rows, footerY;
    private Button splitButton, lockButton;
    private Jx3NumberDialog quantity;
    public EditBox quantityInput(){return quantity==null?null:quantity.input();}

    public Jx3BackpackScreen(Player player) {
        super(player.inventoryMenu, player.getInventory(), Component.literal("背包"));
        original = Jx3UiSkin.backpack();
        if (original == null) throw new IllegalStateException("原背包资源尚未加载");
        savedSlots = originalSlots(menu);
    }

    private int unit(int originalPixels) { return (int) Math.round(originalPixels * .5); }
    private int n(String section, String key, int fallback) { return unit(original.number(section, key, fallback)); }

    @Override protected void init() {
        imageWidth = n("BigBagPanel", "Width", 410);
        gridX = n("Handle_Bag_Compact", "Left", 63);
        gridY = n("Handle_Bag_Compact", "Top", 112);
        step = original.number("Handle_Mode", "Width", 45);
        int columns = Math.max(1, original.number("Handle_Bag_Compact", "Width", 330) / Math.max(1, step));
        rows = (36 + columns - 1) / columns;
        footerY = unit(original.number("Handle_Bag_Compact", "Top", 112) + rows * step) + 4;
        imageHeight = footerY + 34;
        super.init();
        font = Jx3UiSkin.backpackFont(minecraft.font);
        leftPos = (int) Math.round(Math.max(0, width - imageWidth) * HudSettings.get().backpackX);
        topPos = (int) Math.round(Math.max(0, height - imageHeight) * HudSettings.get().backpackY);
        visibleSlots.clear();
        for (var slot : menu.slots) {
            var coordinates = (InventorySlotAccessor) slot;
            coordinates.mirrorMoon$setX(-10000);
            coordinates.mirrorMoon$setY(-10000);
        }
        // Preserve native slot IDs. The 27 bag items precede the nine hotbar items.
        for (int index = 0; index < 36; index++) {
            int inventoryIndex = index < 27 ? index + 9 : index - 27;
            var slot = menu.slots.stream().filter(s -> s.container == minecraft.player.getInventory()
                    && s.getContainerSlot() == inventoryIndex).findFirst().orElseThrow();
            var coordinates = (InventorySlotAccessor) slot;
            coordinates.mirrorMoon$setX(unit(original.number("Handle_Bag_Compact", "Left", 63)
                    + (index % columns) * step + original.number("Box", "Left", 1)) + 2);
            coordinates.mirrorMoon$setY(unit(original.number("Handle_Bag_Compact", "Top", 112)
                    + (index / columns) * original.number("Handle_Mode", "Height", 45)
                    + original.number("Box", "Top", 1)) + 2);
            visibleSlots.add(slot);
        }
        rebuildControls();
        if(quantity!=null)quantity.resize(width,height);
    }

    private void rebuildControls() {
        clearWidgets();
        int searchX = n("WndContainer_Other", "Left", 63) + n("Edit_Search", "Left", 21);
        search = new EditBox(font, leftPos + searchX, topPos + 4,
                n("Edit_Search", "Width", 118), 10, Component.literal("搜索物品"));
        search.setBordered(false);
        search.setHint(Component.literal("搜索物品"));
        search.setValue(query);
        search.setResponder(value -> query = value);
        addRenderableWidget(search);
        addButton("Btn_ClearSearch", leftPos + 101, topPos + 3, 10, 10, "", () -> search.setValue(""));
        addButton("Btn_Close", leftPos + imageWidth - 18, topPos + 1, 15, 15, "", this::onClose);
        int categoryX = n("WndContainer_FilterMainList", "Left", 60);
        int categoryY = n("WndContainer_FilterMainList", "Top", 46);
        int categoryWidth = n("CheckBox_FilterMain", "Width", 54);
        for (int i = 0; i < CATEGORIES.length; i++) {
            String value = CATEGORIES[i];
            addButton("CheckBox_FilterMain", leftPos + categoryX + i * (categoryWidth + 1),
                    topPos + categoryY, categoryWidth, 15, value, () -> {category = value; rebuildControls();});
        }
        int buttonsX = n("WndContainer_Btn", "Left", 57);
        addButton("Btn_CU", leftPos + buttonsX, topPos + footerY, 22, 14, "整理", () -> send("sort", -1));
        splitButton = addButton("Btn_Split", leftPos + buttonsX + 24, topPos + footerY, 22, 14, "拆分", () -> {
            splitting = !splitting; locking = false; updateModes();
        });
        addButton("Btn_Stack", leftPos + buttonsX + 48, topPos + footerY, 22, 14, "堆叠", () -> send("stack", -1));
        lockButton = addButton("Btn_Lock", leftPos + buttonsX + 72, topPos + footerY, 22, 14, "锁定", () -> {
            locking = !locking; splitting = false; updateModes();
        });
        updateModes();
    }

    private Button addButton(String section, int x, int y, int w, int h, String label, Runnable action) {
        return addRenderableWidget(new Button(x, y, w, h, Component.literal(label), ignored -> action.run(), narration -> narration.get()) {
            private boolean pressed;
            @Override public boolean mouseClicked(double mx, double my, int button) {
                boolean consumed = super.mouseClicked(mx, my, button);
                if (consumed) pressed = true;
                return consumed;
            }
            @Override public boolean mouseReleased(double mx, double my, int button) {
                pressed = false;
                return super.mouseReleased(mx, my, button);
            }
            @Override protected void renderWidget(GuiGraphics graphics, int mx, int my, float partial) {
                boolean selected = (section.equals("Btn_Split") && splitting) || (section.equals("Btn_Lock") && locking)
                        || getMessage().getString().equals(category);
                String state = !active ? "disabled" : pressed || selected ? "pressed" : isHoveredOrFocused() ? "hover" : "normal";
                Jx3UiSkin.drawState(graphics, "backpack/" + section.toLowerCase(Locale.ROOT), state, getX(), getY(), getWidth(), getHeight());
                int color = getMessage().getString().equals(category) ? 0xFF48DBCE : 0xFFE4EBEC;
                graphics.drawCenteredString(font, getMessage(), getX() + getWidth() / 2, getY() + (getHeight() - 9) / 2, color);
            }
        });
    }

    private void updateModes() {
        if (splitButton != null) splitButton.setMessage(Component.literal("拆分"));
        if (lockButton != null) lockButton.setMessage(Component.literal("锁定"));
    }

    private void send(String action, int slot) {
        if (RpgClient.connected()) RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.InventoryAction(action, slot));
    }

    private Set<Integer> locks() {
        Set<Integer> result = new HashSet<>();
        if (RpgClient.state.has("lockedInventory")) for (var entry : RpgClient.state.getAsJsonArray("lockedInventory")) result.add(entry.getAsInt());
        return result;
    }

    public boolean matches(ItemStack item) {
        if (item.isEmpty()) return query.isBlank() && category.equals("全部");
        boolean equipment = item.getItem() instanceof Equipable || item.getItem() instanceof TieredItem;
        boolean food = item.isEdible() || item.getItem() instanceof PotionItem;
        food=food||item.getUseAnimation()==net.minecraft.world.item.UseAnim.EAT||item.getUseAnimation()==net.minecraft.world.item.UseAnim.DRINK;
        String type = equipment ? "装备" : food ? "消耗" : item.isStackable() ? "材料" : "其他";
        String text = query.toLowerCase(Locale.ROOT);
        return (category.equals("全部") || category.equals(type)) && (text.isBlank()
                || item.getHoverName().getString().toLowerCase(Locale.ROOT).contains(text)
                || net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(item.getItem()).toString().contains(text));
    }

    @Override protected void renderBg(GuiGraphics graphics, float partial, int mx, int my) {
        Jx3UiSkin.draw(graphics, "backpack/image_hbg", leftPos, topPos + 16, imageWidth, imageHeight - 16);
        Jx3UiSkin.draw(graphics, "backpack/image_bg_title", leftPos, topPos, imageWidth, 17);
        Jx3UiSkin.draw(graphics, "backpack/image_texturel", leftPos, topPos, 128, 17);
        Jx3UiSkin.draw(graphics, "backpack/image_texturer", leftPos + imageWidth - 86, topPos, 86, 17);
        Jx3UiSkin.draw(graphics, "backpack/image_hbg_ornament", leftPos + imageWidth - 73, topPos + imageHeight - 37, 73, 37);
        Jx3UiSkin.draw(graphics, "backpack/image_search", leftPos + 31, topPos + 2, 80, 12);
        Jx3UiSkin.draw(graphics, "backpack/image_searchicon", leftPos + 32, topPos + 3, 10, 10);
        graphics.drawString(font, "背包", leftPos + 5, topPos + 4, 0xFFE1EDEE, false);
        for (var slot : visibleSlots) Jx3UiSkin.draw(graphics, "backpack/image_bg", leftPos + slot.x - 2, topPos + slot.y - 2, 20, 20);
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mx, int my) {}

    @Override protected boolean isHovering(int x,int y,int width,int height,double mouseX,double mouseY) {
        if(width==16&&height==16)return super.isHovering(x-2,y-2,n("Box","Width",40),n("Box","Height",40),mouseX,mouseY);
        return super.isHovering(x,y,width,height,mouseX,mouseY);
    }

    @Override public void render(GuiGraphics graphics, int mx, int my, float partial) {
        renderBackground(graphics);
        super.render(graphics, mx, my, partial);
        var locked = locks();
        for (var slot : visibleSlots) {
            int x = leftPos + slot.x, y = topPos + slot.y;
            if (!matches(slot.getItem())) graphics.fill(x - 1, y - 1, x + 17, y + 17, 0xB0081015);
            if (locked.contains(slot.getContainerSlot())) {
                Jx3UiSkin.draw(graphics, "backpack/image_sortlock_son", x - 1, y - 1, 18, 18);
            }
        }
        long copper = RpgClient.state.has("copper") ? RpgClient.state.get("copper").getAsLong() : 0;
        drawMoney(graphics, copper);
        renderTooltip(graphics, mx, my);
        if(quantity!=null)quantity.render(graphics,mx,my,partial);
    }

    private void drawMoney(GuiGraphics graphics, long copper) {
        String[] icons={"gold","silver","copper"};
        long[] amounts={copper/10000,copper/100%100,copper%100};
        int total=0;
        for(long amount:amounts) total+=font.width(Long.toString(amount))+16;
        int x=leftPos+imageWidth-14-total, y=topPos+imageHeight-14;
        for(int i=0;i<amounts.length;i++) {
            if(!Jx3UiSkin.draw(graphics,"currency/"+icons[i],x,y-1,10,10)) {
                graphics.drawString(font,new String[]{"金","银","铜"}[i],x,y,0xFFD8DFCB,false);
            }
            x+=11;
            String number=Long.toString(amounts[i]);
            graphics.drawString(font,number,x,y,0xFFD8DFCB,false);
            x+=font.width(number)+5;
        }
    }

    @Override protected void slotClicked(Slot slot, int id, int button, ClickType type) {
        if (slot != null && locking && visibleSlots.contains(slot) && type == ClickType.PICKUP) {
            send("lock", slot.getContainerSlot()); return;
        }
        if(slot!=null&&visibleSlots.contains(slot)&&!splitting&&button==1&&type==ClickType.PICKUP&&menu.getCarried().isEmpty()){
            if(slot.hasItem())send("use",slot.getContainerSlot());
            return;
        }
        if(slot!=null&&splitting&&type==ClickType.PICKUP&&menu.getCarried().isEmpty()
                &&slot.getItem().getCount()>1&&Jx3UiSkin.layout("quantity")!=null){
            int index=slot.getContainerSlot();
            quantity=new Jx3NumberDialog(font,Math.min(999999,slot.getItem().getCount()-1),width,height,
                    amount->{send("split:"+amount,index);quantity=null;},()->quantity=null);
            return;
        }
        super.slotClicked(slot, id, splitting && type == ClickType.PICKUP ? 1 : button, type);
    }

    @Override public boolean keyPressed(int key, int scan, int modifiers) {
        if(quantity!=null)return quantity.key(key,scan,modifiers);
        if (search.isFocused() && key != org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE && key != org.lwjgl.glfw.GLFW.GLFW_KEY_TAB) {
            if (key == org.lwjgl.glfw.GLFW.GLFW_KEY_ENTER) search.setFocused(false);
            else search.keyPressed(key, scan, modifiers);
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    @Override public boolean mouseClicked(double x, double y, int button) {
        if(quantity!=null){quantity.clicked(x,y,button);return true;}
        if (button == 0 && menu.getCarried().isEmpty() && children().stream().noneMatch(widget -> widget.isMouseOver(x, y))
                && x >= leftPos && x < leftPos + imageWidth && y >= topPos && y < topPos + 17) {
            dragging = true; dragX = x - leftPos; dragY = y - topPos; return true;
        }
        // Original OnItemLButtonDBClick delegates OnItemLButtonClick; using equipment is
        // the separate DoItemRButtonClick -> OnUseItem flow. Disable native collect-all.
        ((ContainerInputAccessor) (Object) this).mirrorMoon$setLastClickTime(0);
        return super.mouseClicked(x, y, button);
    }

    @Override public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        if(quantity!=null)return true;
        if (!dragging) return super.mouseDragged(x, y, button, dx, dy);
        leftPos = (int) Math.max(0, Math.min(Math.max(0, width - imageWidth), x - dragX));
        topPos = (int) Math.max(0, Math.min(Math.max(0, height - imageHeight), y - dragY));
        rebuildControls();
        return true;
    }

    @Override public boolean mouseReleased(double x, double y, int button) {
        if(quantity!=null){quantity.released(x,y,button);return true;}
        if (dragging) {
            dragging = false;
            HudSettings.get().backpackX = leftPos / (double) Math.max(1, width - imageWidth);
            HudSettings.get().backpackY = topPos / (double) Math.max(1, height - imageHeight);
            HudSettings.save();
            return true;
        }
        return super.mouseReleased(x, y, button);
    }

    @Override public boolean charTyped(char value,int modifiers){return quantity!=null?quantity.typed(value,modifiers):super.charTyped(value,modifiers);}
    @Override public boolean mouseScrolled(double x,double y,double amount){return quantity!=null||super.mouseScrolled(x,y,amount);}

    @Override public void removed() {
        for (int i = 0; i < savedSlots.length; i++) {
            var coordinates = (InventorySlotAccessor) menu.slots.get(i);
            coordinates.mirrorMoon$setX(savedSlots[i][0]);
            coordinates.mirrorMoon$setY(savedSlots[i][1]);
        }
        super.removed();
    }

}
