package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgCharacterMenu;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import java.util.List;
import java.util.Locale;
import java.util.LinkedHashMap;
import java.util.Map;

/** The original CharacterPanel strengthening page, with real read-only worn equipment. */
final class Jx3StrengthenPane {
    private final Jx3StrengthenGeometry geometry = Jx3StrengthenGeometry.of(originalLayout());
    private static int px(int value) { return (int) Math.round(value * .5); }
    int width() { return px(geometry.width()); }

    private static Jx3Layout originalLayout() {
        var source = Jx3UiSkin.layout("character");
        var changes = new LinkedHashMap<String, Map<String, Integer>>();
        for (String name : source.names()) {
            if (!source.value(name, "._WndType", "").equals("Image") || source.number(name, "AutoSize", 0) == 0) continue;
            var sprite = Jx3UiSkin.sprite("character/" + name.toLowerCase(Locale.ROOT));
            if (sprite != null) changes.put(name, Map.of("Width", sprite.width, "Height", sprite.height));
        }
        return source.withNumbers(changes);
    }

    private Jx3ControlLayout.Box rect(String name, int x, int y) {
        var sprite = Jx3UiSkin.sprite("character/" + name.toLowerCase(Locale.ROOT));
        var r = geometry.layout().rectangle(name, sprite == null ? 0 : sprite.width, sprite == null ? 0 : sprite.height);
        return new Jx3ControlLayout.Box(r.x(), r.y(), r.width(), r.height()).half().offset(x, y);
    }
    Jx3ControlLayout.Box slot(Jx3EquipmentSlot position, boolean cangjian, int x, int y) {
        return rect("Handle_" + Jx3StrengthenGeometry.stem(position, cangjian), x, y);
    }
    private void image(GuiGraphics graphics, String section, int x, int y) {
        if (!geometry.layout().contains(section)) return;
        var r = rect(section, x, y);
        Jx3OriginalImage.draw(graphics, "character/" + section.toLowerCase(Locale.ROOT),
                geometry.layout().number(section, "ImageType", 0), geometry.layout().number(section, "Alpha", 255),
                (float) r.x(), (float) r.y(), (float) r.width(), (float) r.height(), .5f);
    }
    void render(GuiGraphics graphics, RpgCharacterMenu menu, Jx3RefiningState state, Jx3RefiningRules rules,
                Jx3EquipmentSlot selected, boolean cangjian, int x, int y, int mouseX, int mouseY) {
        for (String name : List.of("Image_Bg_376x500", "Image_Bg_Title_376x500", "Image_Bg_376x500_Ornament"))
            image(graphics, name, x, y);
        var player = Minecraft.getInstance().player;
        graphics.flush();
        InventoryScreen.renderEntityInInventoryFollowsAngle(graphics, x + px(189), y + px(427), px(135), .15f, .03f, player);
        Jx3OriginalText.draw(graphics, geometry.layout(), "Text_Playername", player.getName().getString(), x, y, 0xFFEFE9D9);
        for (var position : Jx3StrengthenGeometry.positions(cangjian)) {
            String stem = Jx3StrengthenGeometry.stem(position, cangjian);
            String normal = "Image_" + stem + "Normal";
            // These authored placeholders are initially hidden; the source Lua only shows On/Sel.
            if (geometry.layout().number(normal, "LockShowAndHide", 0) == 0) image(graphics, normal, x, y);
            var item = menu.slots.get(menu.equipmentStart() + position.ordinal()).getItem();
            var object = rect("Box_" + stem, x, y);
            if (item.isEmpty()) image(graphics, "Image_" + stem, x, y);
            else {
                graphics.pose().pushPose();
                graphics.pose().translate(object.x(), object.y(), 0);
                graphics.pose().scale((float) object.width() / 16, (float) object.height() / 16, 1);
                Jx3GuiGraphics.objectIcon(graphics, item, 0, 0, null);
                graphics.flush();
                graphics.pose().popPose();
            }
            graphics.pose().pushPose();
            graphics.pose().translate(0, 0, 300);
            if (!item.isEmpty()) Jx3OriginalImage.draw(graphics, Jx3UiSkin.itemQuality(item), 0, 255,
                    (float) object.x(), (float) object.y(), (float) object.width(), (float) object.height(), .5f);
            var progress = state.progress(position); var box = rules.box(position);
            if (progress.level() >= 6) {
                if (progress.quality() < box.maximumQuality()) image(graphics, "Image_" + stem + "_Limit", x, y);
                else if (progress.level() == box.maximumLevel() && progress.level() == 8) image(graphics, "Image_" + stem + "_Max", x, y);
                else image(graphics, "Image_" + stem + "_Full", x, y);
            }
            if (slot(position, cangjian, x, y).contains(mouseX, mouseY)) image(graphics, "Image_" + stem + "On", x, y);
            if (position == selected) image(graphics, "Image_" + stem + "Sel", x, y);
            String value = Jx3UiSkin.originalText("STR_NEW_PQ_TYPE2", "<D0>/<D1>")
                    .replace("<D0>", Integer.toString(progress.level())).replace("<D1>", Integer.toString(box.maximumLevel()));
            String section = "Text_" + stem;
            int scheme = geometry.layout().number(section, "FontScheme", 18);
            var text = geometry.levelText(stem, Jx3OriginalText.line(geometry.layout(), section, value,
                    geometry.layout().number(section, "Width", 0) * .5f).alignmentWidth(), Jx3UiSkin.fontHeight(scheme)).offset(x, y);
            Jx3OriginalText.drawColoredLineBox(graphics, geometry.layout(), section, value,
                    (float) text.x(), (float) text.y(), (float) text.width(), (float) text.height(),
                    Jx3StrengthenGeometry.levelColor(progress, box.maximumQuality()));
            int socket = 0;
            for (String name : geometry.layout().names()) {
                if (name.startsWith("Image_" + stem + "StoneBg") && socket++ < box.gems().size()) image(graphics, name, x, y);
            }
            graphics.flush();
            graphics.pose().popPose();
        }
    }
    Jx3EquipmentSlot hit(double mouseX, double mouseY, boolean cangjian, int x, int y) {
        for (var position : Jx3StrengthenGeometry.positions(cangjian))
            if (slot(position, cangjian, x, y).contains(mouseX, mouseY)) return position;
        return null;
    }
}
