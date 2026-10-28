package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3Viewport;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Maps native mouse input into the same coordinate space as original UI rendering. */
public abstract class Jx3ScaledScreen extends Screen {
    protected Jx3Viewport viewport;
    public final Jx3Viewport uiViewport(){return viewport;}

    protected Jx3ScaledScreen(Component title) { super(title); }

    @Override protected final void init() {
        var window = minecraft.getWindow();
        viewport = Jx3UiMetrics.viewport(window.getGuiScaledWidth(), window.getGuiScaledHeight(), HudSettings.get().uiScale);
        if (minimumCanvasWidth() > 0 && minimumCanvasHeight() > 0)
            viewport = viewport.fitCanvas(window.getGuiScaledWidth(), window.getGuiScaledHeight(),
                    minimumCanvasWidth(), minimumCanvasHeight());
        width = viewport.width();
        height = viewport.height();
        initContents();
    }

    protected abstract void initContents();
    protected int minimumCanvasWidth() { return 0; }
    protected int minimumCanvasHeight() { return 0; }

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
        if (Jx3Tooltip.release(this, button)) return true;
        var popup=activePopup();if(popup!=null&&popup.release(button))return true;
        return releaseContents(viewport.local(x), viewport.local(y), button);
    }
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
    protected Jx3Layout.Rect screenRectangle(Jx3Layout.Rect rectangle) {
        return new Jx3Layout.Rect(viewport.pixel(rectangle.x()), viewport.pixel(rectangle.y()),
                viewport.pixel(rectangle.width()), viewport.pixel(rectangle.height()));
    }
}
