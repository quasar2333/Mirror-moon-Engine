package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3Viewport;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;

/** Keeps inventory transaction IDs while replacing its screen coordinate system. */
public abstract class Jx3ScaledContainerScreen<T extends AbstractContainerMenu> extends AbstractContainerScreen<T> {
    protected Jx3Viewport viewport;
    public final Jx3Viewport uiViewport(){return viewport;}

    protected Jx3ScaledContainerScreen(T menu, Inventory inventory, Component title) { super(menu, inventory, title); }

    @Override protected final void init() {
        var window = minecraft.getWindow();
        viewport = Jx3UiMetrics.viewport(window.getGuiScaledWidth(), window.getGuiScaledHeight(), HudSettings.get().uiScale);
        width = viewport.width();
        height = viewport.height();
        initContents();
    }

    protected void initContents() { super.init(); }

    @Override public final void render(GuiGraphics output, int mouseX, int mouseY, float partial) {
        var graphics = Jx3GuiGraphics.canvas(output, viewport);
        try { renderContents(graphics, (int) viewport.local(mouseX), (int) viewport.local(mouseY), partial); }
        finally { graphics.flush(); }
    }
    protected void renderContents(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
        super.render(graphics, mouseX, mouseY, partial);
    }

    @Override public final boolean mouseClicked(double x, double y, int button) {
        if (Jx3Tooltip.press(this, viewport.local(x), viewport.local(y), button)) return true;
        var popup=activePopup();if(popup!=null&&popup.pressScroll(viewport.local(x),viewport.local(y),button))return true;
        return clickContents(viewport.local(x), viewport.local(y), button);
    }
    protected boolean clickContents(double x, double y, int button) { return super.mouseClicked(x, y, button); }
    @Override public final boolean mouseReleased(double x, double y, int button) {
        releasePointer(button);
        if (Jx3Tooltip.release(this, button)) return true;
        var popup=activePopup();if(popup!=null&&popup.release(button))return true;
        return releaseContents(viewport.local(x), viewport.local(y), button);
    }
    protected void releasePointer(int button) {}
    protected boolean releaseContents(double x, double y, int button) { return super.mouseReleased(x, y, button); }
    @Override public final boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        if (Jx3Tooltip.drag(this, button)) return true;
        var popup=activePopup();if(popup!=null){popup.drag(viewport.local(x),viewport.local(y),button);return true;}
        return dragContents(viewport.local(x), viewport.local(y), button, viewport.local(dx), viewport.local(dy));
    }
    protected boolean dragContents(double x, double y, int button, double dx, double dy) {
        return super.mouseDragged(x, y, button, dx, dy);
    }
    @Override public final boolean mouseScrolled(double x, double y, double amount) {
        if (Jx3Tooltip.scroll(this, viewport.local(x), viewport.local(y), amount)) return true;
        var popup=activePopup();if(popup!=null){popup.scroll(viewport.local(x),viewport.local(y),amount);return true;}
        return scrollContents(viewport.local(x), viewport.local(y), amount);
    }
    protected boolean scrollContents(double x, double y, double amount) { return super.mouseScrolled(x, y, amount); }
    @Override public void onClose(){if(!Jx3DesktopScreen.closeWindow(this))super.onClose();}
    protected Jx3PopupMenu activePopup(){return null;}
    public double screenCoordinate(double coordinate) { return viewport.screen(coordinate); }
    boolean desktopDrop(double x,double y,int button){
        x=viewport.local(x);y=viewport.local(y);
        for(var slot:menu.slots)if(slot.isActive()&&isHovering(slot.x,slot.y,16,16,x,y)){slotClicked(slot,slot.index,button,net.minecraft.world.inventory.ClickType.PICKUP);return true;}
        return false;
    }
    boolean cameraBackground(double x,double y,int button) {
        if (!menu.getCarried().isEmpty()) return false;
        x=viewport.local(x);y=viewport.local(y);
        for (var widget:children()) if(widget.isMouseOver(x,y)) return false;
        for (var slot:menu.slots) if(slot.isActive()&&slot.hasItem()
                &&x>=leftPos+slot.x-4&&x<leftPos+slot.x+20&&y>=topPos+slot.y-4&&y<topPos+slot.y+20) return false;
        return button!=0||x<leftPos-4||x>=leftPos+imageWidth+4||y<topPos-4||y>=topPos+imageHeight+4;
    }
}
