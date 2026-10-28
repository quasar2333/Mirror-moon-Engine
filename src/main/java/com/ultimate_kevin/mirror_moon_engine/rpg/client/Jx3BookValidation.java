package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgBagMenu;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgServer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import java.nio.file.Files;
import java.util.function.Consumer;
import org.lwjgl.glfw.GLFW;

/** Opt-in real menu/packet/render exercise in the existing disposable validation world. */
public final class Jx3BookValidation {
    private static volatile boolean prepared;
    private static int container;
    private Jx3BookValidation() {}
    private static void check(boolean value,String message) { if(!value)throw new IllegalStateException(message); }
    private static Jx3BackpackScreen<?> screen() { return (Jx3BackpackScreen<?>)Minecraft.getInstance().screen; }
    private static void click(int source,int button) {
        var s=screen();var slot=s.getMenu().slots.get(source);
        check(slot.x>-9000,"Book source outside original viewport");
        double x=s.screenCoordinate(s.getGuiLeft()+slot.x+8),y=s.screenCoordinate(s.getGuiTop()+slot.y+8);
        check(s.mouseClicked(x,y,button),"Original book slot click rejected");s.mouseReleased(x,y,button);
    }
    private static void control(String name) {
        var s=screen();var r=s.bookReader().hit(name);
        double x=s.screenCoordinate(r.x()+r.width()/2d),y=s.screenCoordinate(r.y()+r.height()/2d);
        check(s.mouseClicked(x,y,0),"Original reader control click rejected: "+name);s.mouseReleased(x,y,0);
    }
    private static ItemStack book(String title,String... content) {
        var book=new ItemStack(Items.WRITTEN_BOOK);var tag=new CompoundTag();var pages=new ListTag();
        tag.putString("title",title);tag.putString("author","镜月验证");
        for(String text:content)pages.add(StringTag.valueOf(text));
        tag.put("pages",pages);book.setTag(tag);return book;
    }
    public static boolean tick(int tick,Consumer<String> shot)throws Exception {
        var mc=Minecraft.getInstance();
        if(tick==20) {
            Files.deleteIfExists(mc.gameDirectory.toPath().toAbsolutePath().normalize().getParent().resolve("build/jx3-book-client-result.txt"));
            mc.getToasts().clear();var uuid=mc.player.getUUID();
            mc.getSingleplayerServer().execute(()->{
                var p=mc.getSingleplayerServer().getPlayerList().getPlayer(uuid);var storage=RpgServer.get(p.server).bags.initialize(p);
                storage.clearContent();
                storage.setItem(0,book("镜月书卷",Component.Serializer.toJson(Component.literal("剑网三书籍阅读\n\n这份内容来自服务器的真实背包物品。\n\n左右双页，每次翻两页。")),
                        "{\"text\":\"阅读者：\",\"extra\":[{\"selector\":\"@s\"}]}",
                        Component.Serializer.toJson(Component.literal("第三页\n\n这是末页。\n右侧应留空，下一页按钮隐藏。"))));
                storage.setItem(1,book("长篇书卷",Component.Serializer.toJson(Component.literal("完整保留书籍内容。\n".repeat(60))),Component.Serializer.toJson(Component.literal("结尾页"))));
                storage.setItem(2,new ItemStack(Items.DIAMOND,17));p.serverLevel().setWeatherParameters(6000,0,false,false);
                p.containerMenu.broadcastChanges();prepared=true;
            });
        }
        if(tick==40){check(prepared,"Book fixture missing");mc.setScreen(new InventoryScreen(mc.player));}
        if(tick==60){check(screen().getMenu() instanceof RpgBagMenu,"Reader did not use real RPG bag");container=screen().getMenu().containerId;click(0,1);}
        if(tick==80){
            var reader=screen().bookReader();check(reader!=null,"Server use/book acknowledgement did not open original reader");
            check(reader.pageCount()==3&&reader.firstPage()==0&&!reader.hasPrevious()&&reader.hasNext(),"First double-page controls disagree with original Lua");
            var book=screen().getMenu().slots.get(0).getItem();
            check(book.getTag().getBoolean("resolved")&&book.getTag().getList("pages",8).getString(1).contains(mc.player.getName().getString()),"Server did not resolve book selector before content synchronization");
            check(screen().getMenu().containerId==container&&screen().getMenu().getCarried().isEmpty(),"Opening reader closed or moved the actual bag");
            shot.accept("jx3-backpack-original-book-first.png");
        }
        if(tick==90){control("Btn_HerNext");check(screen().bookReader().firstPage()==2&&!screen().bookReader().hasNext()&&screen().bookReader().hasPrevious(),"Original next did not turn two pages/hide at odd end");}
        if(tick==92)shot.accept("jx3-backpack-original-book-last.png");
        if(tick==100){
            control("Btn_HerPrev");check(screen().bookReader().firstPage()==0,"Original previous did not return first spread");
            screen().keyPressed(GLFW.GLFW_KEY_END,0,0);check(screen().bookReader().firstPage()==2,"End exceeded valid odd page");
            screen().keyPressed(GLFW.GLFW_KEY_PAGE_UP,0,0);check(screen().bookReader().firstPage()==0,"Page Up did not turn back");
            screen().charTyped('搜',0);screen().mouseScrolled(0,0,-8);
            check(screen().getMenu().getCarried().isEmpty()&&screen().getMenu().slots.get(2).getItem().getCount()==17,"Reader input changed bag contents");
        }
        if(tick==110){mc.options.guiScale().set(4);GLFW.glfwSetWindowSize(mc.getWindow().getWindow(),960,600);mc.resizeDisplay();}
        if(tick==130){check(screen().bookReader()!=null&&screen().bookReader().firstPage()==0,"Resize lost the reader/source");shot.accept("jx3-backpack-original-book-scale4.png");}
        if(tick==140){screen().keyPressed(GLFW.GLFW_KEY_ESCAPE,0,0);check(screen().bookReader()==null&&screen().getMenu().containerId==container,"Escape closed bag instead of reader");}
        if(tick==150)click(1,1);
        if(tick==170){check(screen().bookReader()!=null&&screen().bookReader().pageCount()>=4,"Long authored page lost its overflow");screen().keyPressed(GLFW.GLFW_KEY_END,0,0);shot.accept("jx3-backpack-original-book-overflow.png");}
        if(tick==180){control("Btn_HerExit");check(screen().bookReader()==null&&screen().getMenu().containerId==container,"Original exit closed server bag");click(0,1);}
        if(tick==195){
            check(screen().bookReader()!=null,"Reader reopen failed");
            var uuid=mc.player.getUUID();mc.getSingleplayerServer().execute(()->{var p=mc.getSingleplayerServer().getPlayerList().getPlayer(uuid);RpgServer.get(p.server).bags.get(p).setItem(0,new ItemStack(Items.EMERALD,3));p.containerMenu.broadcastChanges();});
        }
        if(tick==210){check(screen().bookReader()==null&&screen().getMenu().slots.get(0).getItem().is(Items.EMERALD),"Changed source left stale reader open");click(2,0);}
        if(tick==225){check(screen().getMenu().getCarried().getCount()==17,"Bag pickup no longer works after reader closes");click(2,0);}
        if(tick==240){
            check(screen().getMenu().getCarried().isEmpty()&&screen().getMenu().slots.get(2).getItem().getCount()==17,"Read/close changed actual item quantities");
            screen().onClose();
        }
        if(tick==250){
            var uuid=mc.player.getUUID();mc.getSingleplayerServer().execute(()->{
                var p=mc.getSingleplayerServer().getPlayerList().getPlayer(uuid);
                var item=book("随身书卷",Component.Serializer.toJson(Component.literal("手持书籍同样使用剑网三的阅读窗口。\n\n这个入口来自真实服务器打开书籍的数据包。")));
                p.getInventory().setItem(p.getInventory().selected,item);p.inventoryMenu.broadcastChanges();p.openItemGui(item,net.minecraft.world.InteractionHand.MAIN_HAND);
            });
        }
        if(tick==270){check(mc.screen instanceof Jx3BookReaderScreen,"Server hand-held book packet reopened vanilla book UI");shot.accept("jx3-original-hand-book-reader.png");}
        if(tick==290){
            mc.screen.keyPressed(GLFW.GLFW_KEY_ESCAPE,0,0);check(mc.screen==null,"Hand-held original reader did not close");
            Files.writeString(mc.gameDirectory.toPath().toAbsolutePath().normalize().getParent().resolve("build/jx3-book-client-result.txt"),"PASS original horizontal reader; real packet/server selector resolution; odd two-page navigation; overflow; original controls/Escape; 960x600 GUI4; source invalidation; actual bag conservation; server hand-held book packet replaces vanilla reader");
            if(!Boolean.getBoolean("mirrorMoon.jx3Physical"))mc.stop();return true;
        }
        return false;
    }
}
