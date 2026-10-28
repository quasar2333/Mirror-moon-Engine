package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.mixin.BookViewAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.BookViewScreen;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.item.WrittenBookItem;

/** The hand-held book opening uses the same original reader as the bag. */
public final class Jx3BookReaderScreen extends Jx3ScaledScreen {
    private final BookViewScreen.BookAccess book;
    private final int initialPage;
    private Jx3BookReaderDialog reader;

    public Jx3BookReaderScreen(BookViewScreen original) {
        super(Component.literal("书籍"));
        var access=(BookViewAccessor)original;book=access.mirrorMoon$bookAccess();initialPage=access.mirrorMoon$currentPage();
    }
    @Override protected void initContents() {
        if(reader!=null){reader.resize(width,height);return;}
        String title="书籍";var player=Minecraft.getInstance().player;
        if(player!=null)for(var hand:net.minecraft.world.InteractionHand.values()) {
            var item=player.getItemInHand(hand);if(!(item.getItem() instanceof WrittenBookItem))continue;
            var candidate=BookViewScreen.BookAccess.fromItem(item);boolean same=candidate.getPageCount()==book.getPageCount();
            for(int page=0;same&&page<book.getPageCount();page++)same=candidate.getPage(page).getString().equals(book.getPage(page).getString());
            if(same){title=item.getHoverName().getString();break;}
        }
        reader=new Jx3BookReaderDialog(title,book,width,height,this::onClose,this::bookStyle);
        reader.sourcePage(initialPage);
    }
    private boolean bookStyle(Style style) {
        boolean handled=handleComponentClicked(style);
        if(handled&&style.getClickEvent()!=null&&style.getClickEvent().getAction()==ClickEvent.Action.RUN_COMMAND)onClose();
        return handled;
    }
    @Override protected void renderContents(GuiGraphics graphics,int x,int y,float partial) { reader.render(graphics,x,y,partial); }
    @Override protected boolean clickContents(double x,double y,int button) { reader.click(x,y,button);return true; }
    @Override protected boolean releaseContents(double x,double y,int button) { reader.release(x,y,button);return true; }
    @Override protected boolean dragContents(double x,double y,int button,double dx,double dy) { return true; }
    @Override protected boolean scrollContents(double x,double y,double amount) { return true; }
    @Override public boolean keyPressed(int key,int scan,int modifiers) { return reader.key(key); }
    @Override public boolean charTyped(char character,int modifiers) { return true; }
    @Override public boolean isPauseScreen() { return false; }
}
