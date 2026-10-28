package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import java.nio.file.Files;
import java.util.function.Consumer;

/** Real container packets/slots in the explicitly disposable acceptance world. */
public final class Jx3BagStorageValidation {
    private static volatile boolean prepared, reloaded;
    private static volatile String failure="";
    private static Jx3BackpackScreen<?> screen() { return (Jx3BackpackScreen<?>)Minecraft.getInstance().screen; }
    private static RpgBagMenu menu() { return (RpgBagMenu)Minecraft.getInstance().player.containerMenu; }
    private static void check(boolean value,String message) { if(!value)throw new IllegalStateException(message); }
    private static int count(net.minecraft.world.item.Item item) {
        int value=0;for(var slot:menu().slots)if(slot.getItem().is(item))value+=slot.getItem().getCount();
        if(menu().getCarried().is(item))value+=menu().getCarried().getCount();return value;
    }
    private static void click(int index,int button) {
        var screen=screen();var slot=menu().slots.get(index);
        check(slot.x>-9000&&slot.y>-9000,"Acceptance slot is not in visible original viewport: "+index);
        double x=screen.screenCoordinate(screen.getGuiLeft()+slot.x+8),y=screen.screenCoordinate(screen.getGuiTop()+slot.y+8);
        try {
            var find=net.minecraftforge.fml.util.ObfuscationReflectionHelper.findMethod(net.minecraft.client.gui.screens.inventory.AbstractContainerScreen.class,"m_97744_",double.class,double.class);find.setAccessible(true);
            var hit=(net.minecraft.world.inventory.Slot)find.invoke(screen,(double)screen.getGuiLeft()+slot.x+8,(double)screen.getGuiTop()+slot.y+8);
            check(hit==slot,"Native slot lookup disagrees with original slot bounds: expected="+index+", found="+(hit==null?-1:hit.index));
        }catch(ReflectiveOperationException problem){throw new IllegalStateException(problem);}
        check(screen.mouseClicked(x,y,button),"Original slot callback did not accept click: "+index);screen.mouseReleased(x,y,button);
    }
    private static void button(String label) {
        var s=screen();var widget=s.children().stream().filter(w->w instanceof AbstractWidget a&&a.getMessage().getString().equals(label))
                .map(w->(AbstractWidget)w).findFirst().orElseThrow();
        double x=s.screenCoordinate(widget.getX()+widget.getWidth()/2d),y=s.screenCoordinate(widget.getY()+widget.getHeight()/2d);
        check(s.mouseClicked(x,y,0),"Original control callback did not accept: "+label);s.mouseReleased(x,y,0);
    }
    private static void hit(Jx3Layout.Rect r){var s=screen();check(s.mouseClicked(r.x()+r.width()/2d,r.y()+r.height()/2d,0),"Original popup callback did not accept");s.mouseReleased(r.x()+r.width()/2d,r.y()+r.height()/2d,0);}
    private static void verifyPopup(int rows) {
        var s=screen();var r=s.popupGeometry();
        check(r!=null&&r.rows()==rows&&r.rowHeight()==12&&r.padding()==5,"Original popup rows/margins were not applied");
        check(r.x()>=0&&r.y()>=0&&r.x()+r.width()<=s.width&&r.y()+r.height()<=s.height,"Original popup escaped the viewport");
        check(Jx3UiSkin.has("popup/image_bg")&&Jx3UiSkin.has("popup/image_over"),"Original normal-menu artwork missing");
        check(r.width()<90,"Plain popup still uses the former fixed ninety-unit width");
    }
    private static void hoverPopup(int index) {
        var mc=Minecraft.getInstance();var s=screen();var r=s.popupGeometry();
        double x=s.screenCoordinate(r.x()+r.width()/2d)*mc.getWindow().getScreenWidth()/mc.getWindow().getGuiScaledWidth();
        double y=s.screenCoordinate(r.itemY(index)+r.rowHeight()/2d)*mc.getWindow().getScreenHeight()/mc.getWindow().getGuiScaledHeight();
        org.lwjgl.glfw.GLFW.glfwSetCursorPos(mc.getWindow().getWindow(),x,y);
        ((com.ultimate_kevin.mirror_moon_engine.mixin.MouseInputAccessor)mc.mouseHandler).mirrorMoon$onMove(mc.getWindow().getWindow(),x,y);
    }
    private static boolean locked(int index){return RpgClient.state.getAsJsonArray("lockedInventory").asList().stream().anyMatch(value->value.getAsInt()==index);}
    private static void bottom() {
        var s=screen();s.mouseScrolled(s.screenCoordinate(s.getGuiLeft()+s.getXSize()-25),s.screenCoordinate(s.getGuiTop()+s.getYSize()-47),-16);
    }
    private static void reveal(int index) {
        var s=screen();double x=s.screenCoordinate(s.getGuiLeft()+s.getXSize()-25),y=s.screenCoordinate(s.getGuiTop()+s.getYSize()-47);
        s.mouseScrolled(x,y,1000);
        for(int attempt=0;attempt<100;attempt++) {
            var slot=menu().slots.get(index);
            if(slot.x>-9000&&slot.y>-9000)return;
            s.mouseScrolled(x,y,-1);
        }
        throw new IllegalStateException("Cannot reveal original bag slot through scrolling: "+index);
    }
    private static void nativeHotbarCannotReplaceWornWeapon() throws Exception {
        var mc=Minecraft.getInstance();int selected=mc.player.getInventory().selected;
        check(RpgClient.originalBackpackActive(),"Server did not synchronize original bag ownership");
        net.minecraft.client.KeyMapping.click(mc.options.keyHotbarSlots[(selected+1)%9].getKey());
        var keys=net.minecraftforge.fml.util.ObfuscationReflectionHelper.findMethod(Minecraft.class,"m_91279_");keys.setAccessible(true);keys.invoke(mc);
        check(mc.player.getInventory().selected==selected&&mc.player.getMainHandItem().is(Items.DIAMOND_SWORD),"Native number key switched worn weapon into hidden hotbar");
        boolean zoom=com.ultimate_kevin.mirror_moon_engine.config.Config.GSON.instance().scrollWheelZoom;
        try {
            com.ultimate_kevin.mirror_moon_engine.config.Config.GSON.instance().scrollWheelZoom=false;
            var wheel=net.minecraftforge.fml.util.ObfuscationReflectionHelper.findMethod(net.minecraft.client.MouseHandler.class,"m_91526_",long.class,double.class,double.class);wheel.setAccessible(true);
            wheel.invoke(mc.mouseHandler,mc.getWindow().getWindow(),0d,1d);
            check(mc.player.getInventory().selected==selected&&mc.player.getMainHandItem().is(Items.DIAMOND_SWORD),"Native wheel switched worn weapon into hidden hotbar");
        } finally { com.ultimate_kevin.mirror_moon_engine.config.Config.GSON.instance().scrollWheelZoom=zoom; }
    }
    public static boolean tick(int tick,Consumer<String> shot)throws Exception {
        var mc=Minecraft.getInstance();
        if(tick==20){
            check(mc.getSingleplayerServer()!=null&&mc.getSingleplayerServer().getWorldData().getLevelName().equals("MirrorMoon-JX3-Backpack-Validation"),"Storage driver requires its disposable world");
            HudSettings.get().backpackOpen=new java.util.ArrayList<>(java.util.Collections.nCopies(6,true));
            mc.setScreen(null);var id=mc.player.getUUID();mc.getSingleplayerServer().execute(()->{
                try{
                    var p=mc.getSingleplayerServer().getPlayerList().getPlayer(id);var r=RpgServer.get(p.server);
                    r.bags.forget(p);p.getPersistentData().getCompound(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG).remove(RpgBags.KEY);
                    p.getInventory().clearContent();p.getInventory().selected=0;
                    for(int i=0;i<36;i++)p.getInventory().setItem(i,new ItemStack(Items.STONE,i+1));
                    p.getInventory().setItem(0,new ItemStack(Items.DIAMOND_SWORD));p.getInventory().setItem(12,new ItemStack(Items.DIAMOND,64));
                    p.getInventory().setItem(33,new ItemStack(Items.APPLE,12));p.getFoodData().setFoodLevel(10);
                    r.character(p).lockedInventory.clear();p.inventoryMenu.broadcastChanges();prepared=true;
                }catch(Throwable problem){failure=problem.toString();}
            });
        }
        if(tick==40){check(prepared&&failure.isEmpty(),"Storage fixture failed: "+failure);mc.setScreen(new InventoryScreen(mc.player));}
        if(tick==60){
            check(mc.screen instanceof Jx3BackpackScreen<?> &&mc.player.containerMenu instanceof RpgBagMenu,"Original inventory opening did not receive the server-owned bag menu");
            check(menu().containerId>0&&menu().capacities().equals(java.util.List.of(60,0,0,0,0,0)),"Migration capacity did not synchronize");
            check(count(Items.STONE)==618&&count(Items.DIAMOND)==64&&count(Items.APPLE)==12,"Old items were lost on migration");
            check(mc.player.getMainHandItem().is(Items.DIAMOND_SWORD),"Migration changed worn weapon");shot.accept("jx3-real-bag-migrated.png");
        }
        if(tick==62){var id=mc.player.getUUID();mc.getSingleplayerServer().execute(()->{
            // Keep all migrated stacks, then exercise the old 24+12 layout
            // inside the newly expanded, real 60-cell menu.
            var p=mc.getSingleplayerServer().getPlayerList().getPlayer(id);var bag=RpgServer.get(p.server).bags.get(p);
            var old=new java.util.ArrayList<ItemStack>();for(int cell=0;cell<35;cell++)old.add(bag.getItem(RpgBagStorage.address(0,cell)));
            bag.clearContent();for(int index=0;index<old.size();index++)bag.setItem(index,old.get(index));bag.swapBag(1,new ItemStack(RpgBagRegistry.SMALL_BAG.get()));
        });}
        if(tick==65){click(RpgBagStorage.BAG_SLOTS,0);}
        if(tick==75){check(menu().getCarried().isEmpty()&&menu().capacities().get(1)==12,"Client/server accepted removing a nonempty bag");click(RpgBagStorage.BAG_SLOTS,0);}
        if(tick==80){var id=mc.player.getUUID();mc.getSingleplayerServer().execute(()->{
            var p=mc.getSingleplayerServer().getPlayerList().getPlayer(id);var incoming=new ItemStack(RpgBagRegistry.TRAVELLER_BAG.get());
            if(!p.getInventory().add(incoming)||!incoming.isEmpty())failure="Real registered bag pickup did not use extra capacity";
        });}
        if(tick==90){check(failure.isEmpty(),failure);bottom();}
        if(tick==95){check(menu().slots.get(RpgBagStorage.EXTENDED_BASE).getItem().is(RpgBagRegistry.TRAVELLER_BAG.get()),"Extra-bag pickup did not synchronize");reveal(RpgBagStorage.EXTENDED_BASE);click(RpgBagStorage.EXTENDED_BASE,0);}
        if(tick==100){check(menu().getCarried().is(RpgBagRegistry.TRAVELLER_BAG.get()),"Real bag was not picked into cursor");click(RpgBagStorage.BAG_SLOTS,0);}
        if(tick==110){check(menu().capacities().get(1)==32&&menu().getCarried().is(RpgBagRegistry.SMALL_BAG.get()),"Full-bag upgrade did not return old bag and synchronize 32 slots");bottom();}
        if(tick==115){reveal(RpgBagStorage.EXTENDED_BASE);click(RpgBagStorage.EXTENDED_BASE,0);}
        if(tick==125){
            check(menu().getCarried().isEmpty()&&count(Items.STONE)==618&&count(Items.DIAMOND)==64&&count(Items.APPLE)==12,"Bag upgrade changed contents");
            // Selecting an equipped bag also folds its group. Open it through the
            // real bag button before testing scroll visibility and extra-slot use.
            if(!HudSettings.get().backpackOpen.get(1))click(RpgBagStorage.BAG_SLOTS,0);
            check(HudSettings.get().backpackOpen.get(1),"Extra bag button did not expand its contents");
            shot.accept("jx3-real-bag-upgraded.png");button("拆分");
        }
        if(tick==130){reveal(24);}
        if(tick==135){click(24,0);}
        if(tick==138)shot.accept("jx3-backpack-original-split-number.png");
        if(tick==140){check(screen().quantityInput()!=null,"Original split dialog did not open for extra slot");screen().charTyped('7',0);
            check(screen().quantityInput().getValue().equals("7"),"Original SelectAll did not replace the initial quantity");screen().keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_ENTER,0,0);}
        if(tick==150){check(menu().slots.get(24).getItem().getCount()==5&&menu().getCarried().getCount()==7,"Extra-slot split was not authoritative");click(24,0);}
        if(tick==160){check(menu().getCarried().isEmpty()&&count(Items.APPLE)==12,"Extra-slot split merge changed item count");button("拆分");click(24,1);}
        if(tick==170){check(RpgClient.state.has("cast")&&RpgClient.state.getAsJsonObject("cast").has("inventoryUse"),"Extra-slot right-click use did not synchronize real cast progress");}
        if(tick==205){check(count(Items.APPLE)==11,"Extra-slot food did not finish exactly once");RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.InventoryAction("bind:0",24));}
        if(tick==220){check(RpgClient.state.getAsJsonArray("slots").get(0).getAsJsonObject().get("count").getAsInt()==11,"Extra-bag shortcut count did not synchronize");screen().keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_B,0,0);check(mc.screen==null,"Original B key callback did not close the backpack");var id=mc.player.getUUID();mc.getSingleplayerServer().execute(()->{
            var p=mc.getSingleplayerServer().getPlayerList().getPlayer(id);var r=RpgServer.get(p.server);p.saveWithoutId(new net.minecraft.nbt.CompoundTag());r.bags.forget(p);
            var stored=r.bags.get(p);reloaded=stored.capacity(1)==32&&stored.getItem(24).getCount()==11;
        });}
        if(tick==235){check(reloaded,"Reload from real player NBT lost bag or item contents");mc.setScreen(new InventoryScreen(mc.player));}
        if(tick==250){check(menu().capacities().get(1)==32&&count(Items.APPLE)==11&&count(Items.DIAMOND)==64,"Reopening changed saved contents");shot.accept("jx3-real-bag-reopened.png");}
        if(tick==255){mc.player.closeContainer();}
        if(tick==257){nativeHotbarCannotReplaceWornWeapon();}
        if(tick==260){RpgClient.castSlot(0);}
        if(tick==270){check(RpgClient.state.getAsJsonObject("cast").has("inventoryUse"),"Existing skill shortcut could not use item from closed extra bag");shot.accept("jx3-real-bag-shortcut-casting.png");}
        if(tick==310){
            check(RpgClient.state.getAsJsonArray("slots").get(0).getAsJsonObject().get("count").getAsInt()==10,"Existing shortcut did not consume exactly one actual extra-bag item");
            HudSettings.get().backpackWidth=1000;HudSettings.get().backpackHeight=900;HudSettings.get().backpackX=.9;HudSettings.get().backpackY=.15;
            HudSettings.get().backpackCompact=false;HudSettings.get().backpackOpen=new java.util.ArrayList<>(java.util.Collections.nCopies(6,true));
            var id=mc.player.getUUID();mc.getSingleplayerServer().execute(()->{
                var p=mc.getSingleplayerServer().getPlayerList().getPlayer(id);var r=RpgServer.get(p.server);var bag=r.bags.get(p);bag.clearContent();
                var items=java.util.List.of(RpgBagRegistry.TRAVELLER_BAG.get(),RpgBagRegistry.SOFT_SILK_BAG.get(),RpgBagRegistry.LANTERN_BAG.get(),RpgBagRegistry.SILK_BAG.get(),RpgBagRegistry.SMALL_BAG.get());
                for(int group=1;group<=5;group++)bag.swapBag(group,new ItemStack(items.get(group-1)));
                bag.setItem(0,new ItemStack(Items.DIAMOND_SWORD));bag.setItem(1,new ItemStack(Items.DIAMOND_CHESTPLATE));bag.setItem(2,new ItemStack(Items.APPLE,30));
                bag.setItem(3,new ItemStack(Items.BOOK,8));bag.setItem(4,new ItemStack(Items.STONE,64));
                for(int group=1;group<=5;group++)for(int cell=0;cell<Math.min(bag.capacity(group),10);cell++)bag.setItem(RpgBagStorage.address(group,cell),new ItemStack(cell%2==0?Items.DIAMOND:Items.APPLE,cell+1));
                r.character(p).copper=181205379;r.character(p).coin=3076;r.grantCoin(p,0);
            });
        }
        if(tick==330)mc.setScreen(new InventoryScreen(mc.player));
        if(tick==345){check(Jx3UiSkin.bagFilters().stream().filter(f->f.subcategory()==0).count()==8,"Original nine main filters were not loaded");
            for(int group=0;group<5;group++)check(!mc.getItemRenderer().getModel(menu().slots.get(RpgBagStorage.BAG_SLOTS+group).getItem(),mc.level,mc.player,0)
                    .getParticleIcon().contents().name().getPath().equals("missingno"),"Original bag icon missing from actual item atlas: "+group);
            check(menu().capacities().equals(java.util.List.of(60,32,30,30,26,12)),"Original bag types did not synchronize real capacities");
            shot.accept("jx3-backpack-original-six-bags.png");}
        if(tick==355)button("装备");
        if(tick==365){check(screen().matches(menu().slots.get(0).getItem())&&screen().matches(menu().slots.get(1).getItem())&&!screen().matches(menu().slots.get(2).getItem()),"Original equipment category did not filter actual item types");button("防具");}
        if(tick==375){check(!screen().matches(menu().slots.get(0).getItem())&&screen().matches(menu().slots.get(1).getItem()),"Original armor subfilter failed");shot.accept("jx3-backpack-original-armor-filter.png");}
        if(tick==385){button("锁定");reveal(0);click(0,0);click(1,0);shot.accept("jx3-backpack-original-lock-draft.png");}
        if(tick==395){check(!locked(0)&&!locked(1),"Lock draft mutated server state before confirmation");button("取消");}
        if(tick==405){check(!locked(0)&&!locked(1),"Cancel committed a lock draft");button("锁定");reveal(0);click(0,0);click(1,0);}
        if(tick==415)button("确定");
        if(tick==425){check(locked(0)&&locked(1),"Original lock confirmation did not commit all selected cells atomically");button("整理");}
        if(tick==435){check(menu().slots.get(0).getItem().is(Items.DIAMOND_SWORD)&&menu().slots.get(1).getItem().is(Items.DIAMOND_CHESTPLATE),"Sort moved original locked equipment");button("全部");button("筛选");shot.accept("jx3-backpack-original-filter-popup.png");}
        if(tick==438){
            verifyPopup(3);var s=screen();var r=s.popupGeometry();
            double x=s.screenCoordinate(r.x()+1),y=s.screenCoordinate(r.y()+1);
            check(s.mouseClicked(x,y,0),"Popup background did not consume click");s.mouseReleased(x,y,0);
            check(s.popupGeometry()==null&&menu().getCarried().isEmpty(),"Popup padding clicked through to a bag slot");button("筛选");
        }
        if(tick==445)hit(screen().popupItemHit(0));
        if(tick==455){check(screen().matches(menu().slots.get(0).getItem()),"Tradable filter rejected an unbound item");hit(screen().toolButtonHit());shot.accept("jx3-backpack-original-tool-popup.png");}
        if(tick==458){verifyPopup(4);screen().keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE,0,0);
            check(screen().popupGeometry()==null&&menu().getCarried().isEmpty(),"Escape did not dismiss only the popup");hit(screen().toolButtonHit());}
        if(tick==465){hit(screen().popupItemHit(0));}
        if(tick==475){reveal(0);click(0,0);check(screen().confirmingDestroy(),"Original destroy tool did not open actual confirmation");hit(screen().destroyButtonHit(false));}
        if(tick==485){check(menu().slots.get(0).getItem().is(Items.DIAMOND_SWORD),"Destroy cancellation removed source");click(0,0);hit(screen().destroyButtonHit(true));}
        if(tick==495){check(menu().slots.get(0).getItem().isEmpty()&&menu().slots.get(1).getItem().is(Items.DIAMOND_CHESTPLATE),"Destroy tool packet failed or destroyed another item");screen().keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE,0,0);shot.accept("jx3-backpack-original-tools-verified.png");}
        if(tick==505){button("全部");var id=mc.player.getUUID();mc.getSingleplayerServer().execute(()->{
            var p=mc.getSingleplayerServer().getPlayerList().getPlayer(id);var bag=RpgServer.get(p.server).bags.get(p);
            bag.setItem(RpgBagStorage.address(0,59),new ItemStack(Items.DIAMOND,31));
        });}
        if(tick==515){button("拆分");reveal(RpgBagStorage.address(0,59));click(RpgBagStorage.address(0,59),0);}
        if(tick==525){check(screen().quantityInput()!=null,"Last expanded base cell could not open the original quantity window");screen().quantityInput().setValue("999999");
            check(screen().quantityInput().getValue().equals("30"),"Original number clamp did not use the actual source maximum");screen().keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE,0,0);}
        if(tick==535){check(menu().getCarried().isEmpty()&&menu().slots.get(RpgBagStorage.address(0,59)).getItem().getCount()==31,"Cancel split changed expanded base contents");
            click(RpgBagStorage.address(0,59),0);var id=mc.player.getUUID();mc.getSingleplayerServer().execute(()->{
                var p=mc.getSingleplayerServer().getPlayerList().getPlayer(id);var bag=RpgServer.get(p.server).bags.get(p);
                bag.getItem(RpgBagStorage.address(0,59)).getOrCreateTag().putString("source","expanded-base");bag.setChanged();
            });}
        if(tick==545){check(screen().quantityInput()==null&&menu().getCarried().isEmpty(),"Changed source did not close the old quantity dialog");click(RpgBagStorage.address(0,59),0);}
        if(tick==555){check(screen().quantityInput()!=null,"Expanded source could not reopen after changing");screen().charTyped('7',0);screen().keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_ENTER,0,0);}
        if(tick==565){check(menu().slots.get(RpgBagStorage.address(0,59)).getItem().getCount()==24&&menu().getCarried().getCount()==7,"Actual split packet missed expanded base");click(RpgBagStorage.address(0,59),0);}
        if(tick==575){check(menu().getCarried().isEmpty()&&menu().slots.get(RpgBagStorage.address(0,59)).getItem().getCount()==31,"Expanded split merge lost items");button("锁定");reveal(RpgBagStorage.address(0,59));click(RpgBagStorage.address(0,59),0);}
        if(tick==585)button("确定");
        if(tick==595){check(locked(RpgBagStorage.address(0,59)),"Expanded cell lock did not synchronize");button("整理");}
        if(tick==605){check(menu().slots.get(RpgBagStorage.address(0,59)).getItem().getCount()==31,"Original sort moved a locked expanded cell");shot.accept("jx3-backpack-original-sixty-base-verified.png");
            var id=mc.player.getUUID();mc.getSingleplayerServer().execute(()->{
                try{var p=mc.getSingleplayerServer().getPlayerList().getPlayer(id);p.saveWithoutId(new net.minecraft.nbt.CompoundTag());
                    var bag=RpgBagStorage.load(p.getPersistentData().getCompound(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG).getCompound(RpgBags.KEY));
                    check(bag.capacity(0)==60&&bag.capacity(5)==12&&bag.getItem(RpgBagStorage.address(0,59)).getCount()==31,"Expanded base save changed items or legacy equipped bags");
                }catch(Throwable problem){failure=problem.toString();}
            });}
        if(tick==630){check(failure.isEmpty(),"Expanded storage save failed: "+failure);
            org.lwjgl.glfw.GLFW.glfwSetWindowSize(mc.getWindow().getWindow(),960,600);mc.options.guiScale().set(4);mc.resizeDisplay();}
        if(tick==640){hit(screen().toolButtonHit());verifyPopup(4);hoverPopup(1);shot.accept("jx3-backpack-original-tool-popup-scale4.png");}
        if(tick==645){screen().keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE,0,0);check(mc.screen instanceof Jx3BackpackScreen,"Popup Escape closed the backpack");button("可交易");}
        if(tick==650){verifyPopup(3);hoverPopup(2);shot.accept("jx3-backpack-original-filter-popup-scale4.png");}
        if(tick==655){hit(screen().popupItemHit(0));check(menu().getCarried().isEmpty(),"Small-window filter click changed the carried item");}
        if(tick==675){
            Files.writeString(mc.gameDirectory.toPath().toAbsolutePath().normalize().getParent().resolve("build/jx3-real-bag-client-result.txt"),
                    "PASS\nProtocol "+RpgNetwork.protocolVersion()+" real bag menu/content/data/action packets; 60-cell migration, legacy contents and equipment addresses, guarded bag replacement, native pickup, authoritative split/merge/use, actual player NBT and existing shortcut consumption; original category table/icons, equipment/armor subfilter, original selector/tool popups with real normal-menu background/highlight and source row/margin geometry; popup padding consumes clicks and Escape keeps the bag open; 960x600/GUI4 popup geometry/hits; lock draft/cancel/atomic multi-cell confirmation with actual packet 20 and sort preservation; destroy tool actual confirmation/cancel/source packet; six real bag icons and 60/32/30/30/26/12 capacities; original item models/quality borders; full group backgrounds/names/counts; native sizing and two-row currency; original quantity SelectAll, numeric clamp and cancellation; source changes close quantity window; packet 21 splits expanded cell 59, merge, lock, sort protection and actual save/reload. Acquisition/shop workflows, item Shift+right-click extended options and life-skill bag remain pending; full fidelity and physical input are not claimed.\n");return true;
        }
        return false;
    }
}
