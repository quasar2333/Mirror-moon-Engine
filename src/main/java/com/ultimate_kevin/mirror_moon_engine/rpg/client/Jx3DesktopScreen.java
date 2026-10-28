package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.ClientInit;
import com.ultimate_kevin.mirror_moon_engine.mixin.InventorySlotAccessor;
import com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgDesktopMenu;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgCharacterMenu;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgBankMenu;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgContainerMenu;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgCraftingMenu;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgShopMenu;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Independent original window layers sharing a single server menu and cursor stack. */
public final class Jx3DesktopScreen<T extends RpgCharacterMenu> extends Screen implements MenuAccess<T> {
    private static final class Window {
        final int kind;
        final Screen screen;
        int[][] slots;
        Window(int kind,Screen screen){this.kind=kind;this.screen=screen;}
    }
    private static java.lang.ref.WeakReference<net.minecraft.client.multiplayer.ClientLevel> transferLevel=new java.lang.ref.WeakReference<>(null);
    private static java.util.UUID transferPlayer;
    private static int transferWindows,transferTick;
    private final T menu;
    private final Inventory inventory;
    private final int initialWindows;
    private final List<Window> windows=new ArrayList<>();
    private Window context,pressed,tooltipWindow;
    private double pressedX,pressedY;
    private com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3Viewport cursorViewport;
    private double cursorWidth=20,cursorHeight=20;
    private boolean background,disposing,explicitClose,refiningDismissed;
    private int seenRefiningPosition;

    public Jx3DesktopScreen(T menu,Inventory inventory,Component title){
        super(title);this.menu=menu;this.inventory=inventory;
        int initial=menu instanceof RpgDesktopMenu desktop?desktop.initialWindows:RpgDesktopMenu.BAG|(menu instanceof RpgShopMenu?RpgDesktopMenu.SHOP:menu instanceof RpgBankMenu?RpgDesktopMenu.BANK:menu instanceof RpgContainerMenu?RpgDesktopMenu.STORAGE:menu instanceof RpgCraftingMenu?RpgDesktopMenu.CRAFTING:0);
        if((menu instanceof RpgBankMenu||menu instanceof RpgShopMenu||menu instanceof RpgContainerMenu||menu instanceof RpgCraftingMenu||menu instanceof com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgRefiningMenu)&&Minecraft.getInstance().screen instanceof Jx3DesktopScreen<?> previous)
            for(var window:previous.windows)initial|=window.kind&RpgDesktopMenu.PERSONAL_WINDOWS;
        var mc=Minecraft.getInstance();
        if((menu instanceof RpgBankMenu||menu instanceof RpgShopMenu||menu instanceof RpgContainerMenu||menu instanceof RpgCraftingMenu||menu instanceof com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgRefiningMenu)&&mc.player!=null&&transferLevel.get()==mc.level&&mc.player.getUUID().equals(transferPlayer)
                &&mc.player.tickCount>=transferTick&&mc.player.tickCount-transferTick<=20)initial|=transferWindows;
        transferWindows=0;initialWindows=initial;
    }
    public static void openRefining(com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3EquipmentSlot position){
        var mc=Minecraft.getInstance();
        if(mc.screen instanceof Jx3DesktopScreen<?> desktop){
            desktop.refiningDismissed=false;
            var window=desktop.windows.stream().filter(w->w.kind==RpgDesktopMenu.REFINING).findFirst().orElse(null);
            if(window!=null){desktop.focus(window);desktop.with(window,()->{((Jx3RefiningScreen)window.screen).choosePosition(position);return null;});}
        }
        RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.OpenRefining(position));
    }
    public static boolean available(){return RpgClient.ready&&RpgClient.connected()&&Jx3UiSkin.hudReady()&&Jx3UiSkin.backpack()!=null;}
    public static void open(int kind){
        var mc=Minecraft.getInstance();
        if(mc.screen instanceof Jx3DesktopScreen<?> desktop)desktop.toggle(kind);
        else RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.OpenDesktop(kind));
    }
    public static Screen current(){
        var screen=Minecraft.getInstance().screen;
        return screen instanceof Jx3DesktopScreen<?> desktop?desktop.context!=null?desktop.context.screen:desktop.front():screen;
    }
    public static boolean background(){return Minecraft.getInstance().screen instanceof Jx3DesktopScreen<?> desktop&&desktop.background;}
    public static boolean owns(Screen screen){
        return Minecraft.getInstance().screen instanceof Jx3DesktopScreen<?> desktop
                &&(desktop.context!=null&&desktop.context.screen==screen||desktop.windows.stream().anyMatch(w->w.screen==screen));
    }
    public static boolean closeWindow(Screen screen){
        if(!(Minecraft.getInstance().screen instanceof Jx3DesktopScreen<?> desktop))return false;
        var window=desktop.windows.stream().filter(w->w.screen==screen).findFirst().orElse(null);
        if(window==null)return false;
        if(window.kind==RpgDesktopMenu.BANK&&desktop.menu instanceof RpgBankMenu bank&&bank.bankOpen())
            desktop.minecraft.gameMode.handleInventoryButtonClick(bank.containerId,com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3MenuButtons.BANK_CLOSE);
        if(window.kind==RpgDesktopMenu.SHOP&&desktop.menu instanceof RpgShopMenu shop&&shop.shopOpen())
            desktop.minecraft.gameMode.handleInventoryButtonClick(shop.containerId,com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3MenuButtons.SHOP_CLOSE);
        if(window.kind==RpgDesktopMenu.STORAGE&&desktop.menu instanceof RpgContainerMenu storage&&storage.storageOpen())
            desktop.minecraft.gameMode.handleInventoryButtonClick(storage.containerId,com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3MenuButtons.STORAGE_CLOSE);
        if(window.kind==RpgDesktopMenu.CRAFTING&&desktop.menu instanceof RpgCraftingMenu craft&&craft.craftingOpen())
            desktop.minecraft.gameMode.handleInventoryButtonClick(craft.containerId,com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3MenuButtons.CRAFTING_CLOSE);
        if(window.kind==RpgDesktopMenu.REFINING&&desktop.menu.refiningOpen()){
            desktop.refiningDismissed=true;
            desktop.minecraft.gameMode.handleInventoryButtonClick(desktop.menu.containerId,com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3MenuButtons.REFINING_CLOSE);
        }
        desktop.windows.remove(window);desktop.with(window,()->{screen.removed();return null;});
        if(desktop.pressed==window)desktop.pressed=null;
        Jx3Tooltip.dismiss();
        if(desktop.windows.isEmpty())desktop.onClose();
        return true;
    }
    private com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3Viewport viewport(Window window){
        if(window==null)return null;
        return window.screen instanceof Jx3ScaledContainerScreen<?> c?c.uiViewport():((Jx3ScaledScreen)window.screen).uiViewport();
    }
    void beginTooltip(){
        if(Jx3Tooltip.staying()&&tooltipWindow!=null&&windows.contains(tooltipWindow))return;
        var w=minecraft.getWindow();tooltipWindow=at(minecraft.mouseHandler.xpos()*w.getGuiScaledWidth()/w.getScreenWidth(),minecraft.mouseHandler.ypos()*w.getGuiScaledHeight()/w.getScreenHeight());
    }
    com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3Viewport tooltipViewport(){return viewport(tooltipWindow!=null?tooltipWindow:windows.isEmpty()?null:windows.get(windows.size()-1));}
    Screen window(int kind){return windows.stream().filter(w->w.kind==kind).map(w->w.screen).findFirst().orElse(null);}
    Jx3Layout.Rect windowBounds(int kind){
        var w=window(kind);if(w instanceof Jx3SkillScreen skill)return skill.desktopBounds();
        if(w instanceof Jx3MiddleMapScreen map)return map.desktopBounds();
        if(w instanceof Jx3PersonalBankScreen bank)return bank.desktopBounds();
        if(w instanceof Jx3ShopScreen shop)return shop.desktopBounds();
        if(w instanceof Jx3ContainerScreen storage)return storage.desktopBounds();
        if(w instanceof Jx3CraftingScreen craft)return craft.desktopBounds();
        if(w instanceof Jx3LifeCraftScreen life)return life.desktopBounds();
        if(w instanceof Jx3CraftIntroScreen intro)return intro.desktopBounds();
        if(w instanceof Jx3RefiningScreen refine)return refine.desktopBounds();
        var c=(Jx3ScaledContainerScreen<?>)w;var v=c.uiViewport();return new Jx3Layout.Rect(v.pixel(c.getGuiLeft()),v.pixel(c.getGuiTop()),v.pixel(c.getXSize()),v.pixel(c.getYSize()));
    }
    Jx3Layout.Rect slotHit(int kind,int index){
        var window=windows.stream().filter(w->w.kind==kind).findFirst().orElseThrow();
        return with(window,()->{var c=(Jx3ScaledContainerScreen<?>)window.screen;var s=menu.slots.get(index);var v=c.uiViewport();return new Jx3Layout.Rect(v.pixel(c.getGuiLeft()+s.x),v.pixel(c.getGuiTop()+s.y),v.pixel(16),v.pixel(16));});
    }
    Screen front(){return windows.isEmpty()?null:windows.get(windows.size()-1).screen;}
    List<Screen> openWindows(){return windows.stream().map(w->w.screen).toList();}
    private Window create(int kind){
        return new Window(kind,switch(kind){
            case RpgDesktopMenu.BAG->new Jx3BackpackScreen<>(menu,inventory,Component.literal("背包"));
            case RpgDesktopMenu.CHARACTER->new Jx3CharacterScreen<>(menu,inventory,Component.literal("角色"));
            case RpgDesktopMenu.SKILLS->new Jx3SkillScreen("");
            case RpgDesktopMenu.MAP->new Jx3MiddleMapScreen();
            case RpgDesktopMenu.LIFE_CRAFT->new Jx3LifeCraftScreen();
            case RpgDesktopMenu.CRAFT_INTRO->new Jx3CraftIntroScreen();
            case RpgDesktopMenu.CRAFTING->new Jx3CraftingScreen((RpgCraftingMenu)menu,inventory,getTitle());
            case RpgDesktopMenu.STORAGE->new Jx3ContainerScreen((RpgContainerMenu)menu,inventory,getTitle());
            case RpgDesktopMenu.BANK->new Jx3PersonalBankScreen((RpgBankMenu)menu,inventory,Component.literal("银行"));
            case RpgDesktopMenu.REFINING->new Jx3RefiningScreen(menu,inventory,Component.literal("强化"));
            case RpgDesktopMenu.SHOP->new Jx3ShopScreen((RpgShopMenu)menu,inventory,Component.literal("商店"));
            default->throw new IllegalArgumentException("Unknown normal window");
        });
    }
    void show(int kind){
        if(kind==RpgDesktopMenu.CRAFTING&&(!(menu instanceof RpgCraftingMenu craft)||!craft.craftingOpen()))return;
        if(kind==RpgDesktopMenu.STORAGE&&(!(menu instanceof RpgContainerMenu storage)||!storage.storageOpen()))return;
        if(kind==RpgDesktopMenu.REFINING&&(!menu.refiningOpen()||refiningDismissed))return;
        if(kind==RpgDesktopMenu.SHOP&&(!(menu instanceof RpgShopMenu shop)||!shop.shopOpen()))return;
        if(kind==RpgDesktopMenu.BANK&&(!(menu instanceof RpgBankMenu bank)||!bank.bankOpen()))return;
        var existing=windows.stream().filter(w->w.kind==kind).findFirst().orElse(null);
        if(existing!=null){focus(existing);return;}
        var window=create(kind);windows.add(window);
        with(window,()->{window.screen.init(minecraft,width,height);return null;});
        Jx3Tooltip.dismiss();
    }
    private void toggle(int kind){
        var window=windows.stream().filter(w->w.kind==kind).findFirst().orElse(null);
        if(window==null)show(kind);else closeWindow(window.screen);
    }
    @Override protected void init(){
        if(windows.isEmpty())for(int kind:new int[]{RpgDesktopMenu.BAG,RpgDesktopMenu.CHARACTER,RpgDesktopMenu.SKILLS,RpgDesktopMenu.MAP,RpgDesktopMenu.BANK,RpgDesktopMenu.SHOP,RpgDesktopMenu.STORAGE,RpgDesktopMenu.LIFE_CRAFT,RpgDesktopMenu.CRAFT_INTRO,RpgDesktopMenu.CRAFTING}){
            if((initialWindows&kind)!=0)show(kind);
        }
        else for(var window:List.copyOf(windows))with(window,()->{window.screen.resize(minecraft,width,height);return null;});
    }
    private int[][] positions(){return menu.slots.stream().map(s->new int[]{s.x,s.y}).toArray(int[][]::new);}
    private void positions(int[][] values){
        if(values==null)return;
        for(int i=0;i<values.length;i++){
            var slot=(InventorySlotAccessor)menu.slots.get(i);slot.mirrorMoon$setX(values[i][0]);slot.mirrorMoon$setY(values[i][1]);
        }
    }
    private <T>T with(Window window,Supplier<T> action){
        var previous=context;var before=positions();context=window;positions(window.slots);
        try{return action.get();}finally{window.slots=positions();positions(before);context=previous;}
    }
    private void focus(Window window){
        if(front()==window.screen)return;
        windows.remove(window);windows.add(window);Jx3Tooltip.dismiss();
    }
    private boolean contains(Window window,double x,double y){
        return with(window,()->{
            if(window.screen instanceof Jx3BackpackScreen<?> bag)return bag.desktopContains(x,y);
            if(window.screen instanceof Jx3CharacterScreen<?> character)return character.desktopContains(x,y);
            if(window.screen instanceof Jx3MiddleMapScreen map)return map.desktopContains(x,y);
            if(window.screen instanceof Jx3LifeCraftScreen life)return life.desktopContains(x,y);
            if(window.screen instanceof Jx3CraftIntroScreen intro)return intro.desktopContains(x,y);
            return ((Jx3SkillScreen)window.screen).desktopContains(x,y);
        });
    }
    private Window modal(){
        for(int i=windows.size()-1;i>=0;i--){var w=windows.get(i);if(w.screen instanceof Jx3BackpackScreen<?> b&&b.desktopModal()||w.screen instanceof Jx3SkillScreen s&&s.desktopModal()||w.screen instanceof Jx3MiddleMapScreen m&&m.desktopModal())return w;}
        return null;
    }
    private List<Window> orderedWindows(){
        // Focus orders peers, but cannot raise a Normal window above the original Topmost1 map.
        return windows.stream().sorted(java.util.Comparator.comparingInt(w->Jx3ScreenLayers.layer(w.screen))).toList();
    }
    private Window at(double x,double y){
        var modal=modal();if(modal!=null)return modal;
        var ordered=orderedWindows();
        for(int i=ordered.size()-1;i>=0;i--)if(contains(ordered.get(i),x,y))return ordered.get(i);
        return null;
    }
    @Override public void render(GuiGraphics graphics,int x,int y,float partial){
        var hover=tooltipWindow;
        for(var window:orderedWindows()){
            Runnable paint=()->{
                boolean previous=background;background=window!=hover;
                try{with(window,()->{
                    Jx3ScreenLayers.nextLayer(graphics);
                    window.screen.render(graphics,background?-10000:x,background?-10000:y,partial);
                    return null;
                });}finally{background=previous;}
            };
            if(!Jx3ScreenLayers.defer(graphics,Jx3ScreenLayers.source(window.screen),paint))paint.run();
        }
    }
    @Override public void tick(){
        if(minecraft.player==null||!minecraft.player.isAlive()||minecraft.player.containerMenu!=menu){onClose();return;}
        if(menu instanceof RpgBankMenu bank&&!bank.bankOpen()){
            var window=window(RpgDesktopMenu.BANK);if(window!=null)closeWindow(window);
        }
        if(menu instanceof RpgContainerMenu storage&&!storage.storageOpen()){
            var window=window(RpgDesktopMenu.STORAGE);if(window!=null)closeWindow(window);
        }
        if(menu instanceof RpgShopMenu shop&&!shop.shopOpen()){
            var window=window(RpgDesktopMenu.SHOP);if(window!=null)closeWindow(window);
        }
        if(menu instanceof RpgCraftingMenu craft&&!craft.craftingOpen()){
            var window=window(RpgDesktopMenu.CRAFTING);if(window!=null)closeWindow(window);
        }
        if(menu.refiningOpen()){
            if(!refiningDismissed){
                int position=menu.refiningPosition().ordinal()+1;
                var window=windows.stream().filter(w->w.kind==RpgDesktopMenu.REFINING).findFirst().orElse(null);
                if(window==null)show(RpgDesktopMenu.REFINING);
                else if(seenRefiningPosition!=0&&seenRefiningPosition!=position)with(window,()->{((Jx3RefiningScreen)window.screen).choosePosition(menu.refiningPosition());return null;});
                seenRefiningPosition=position;
            }
        }else{
            refiningDismissed=false;seenRefiningPosition=0;
            var window=window(RpgDesktopMenu.REFINING);if(window!=null)closeWindow(window);
        }
        for(var window:List.copyOf(windows))with(window,()->{window.screen.tick();return null;});
    }
    void noteRefiningBagSlot(net.minecraft.world.inventory.Slot slot,int id,int button,net.minecraft.world.inventory.ClickType type){
        var window=windows.stream().filter(w->w.kind==RpgDesktopMenu.REFINING).findFirst().orElse(null);
        if(window!=null)with(window,()->{((Jx3RefiningScreen)window.screen).noteBagSlot(slot,id,button,type);return null;});
    }
    boolean shopBagAction(net.minecraft.world.inventory.Slot slot,int id,int button,net.minecraft.world.inventory.ClickType type){
        var window=windows.stream().filter(w->w.kind==RpgDesktopMenu.SHOP).findFirst().orElse(null);
        return window!=null&&with(window,()->((Jx3ShopScreen)window.screen).bagAction(slot,id,button,type));
    }
    @Override public boolean mouseClicked(double x,double y,int button){
        var tip=tooltipViewport();
        if(tip!=null&&Jx3Tooltip.press(this,tip.local(x),tip.local(y),button))return true;
        var window=at(x,y);if(window==null)return false;
        focus(window);pressed=window;pressedX=x;pressedY=y;
        if(window.kind==RpgDesktopMenu.BAG&&modal()==null&&menu.getCarried().isEmpty()){
            int address=with(window,()->((Jx3BackpackScreen<?>)window.screen).desktopBagAddress(x,y));
            var refining=windows.stream().filter(w->w.kind==RpgDesktopMenu.REFINING).findFirst().orElse(null);
            if(address>=0&&refining!=null){
                var view=viewport(refining);int size=(int)Math.round(view.local(viewport(window).pixel(20)));
                if(with(refining,()->((Jx3RefiningScreen)refining.screen).bagPress(address,button,view.local(x),view.local(y),size))){pressed=refining;focus(refining);return true;}
            }
        }
        boolean empty=menu.getCarried().isEmpty();
        boolean handled=with(window,()->window.screen.mouseClicked(x,y,button));
        if(empty&&!menu.getCarried().isEmpty()){
            cursorViewport=viewport(window);
            if(window.screen instanceof Jx3CharacterScreen<?> c){cursorWidth=c.carriedWidth();cursorHeight=c.carriedHeight();}
            else cursorWidth=cursorHeight=20;
        }
        return handled;
    }
    @Override public boolean mouseReleased(double x,double y,int button){
        if(Jx3Tooltip.release(this,button))return true;
        var window=pressed;pressed=null;if(window==null)return false;
        var target=at(x,y);
        if(target!=window&&window.screen instanceof Jx3RefiningScreen refine&&refine.stoneDragging()){
            refine.cancelStoneDrag();return true;
        }
        if(target!=null&&target!=window&&window.screen instanceof Jx3SkillScreen skills&&skills.draggingSkill()){
            skills.cancelSkillDrag();return true;
        }
        if(target!=null&&target!=window&&window.screen instanceof Jx3LifeCraftScreen life&&life.draggingCraft()){
            life.cancelCraftDrag();return true;
        }
        if(target!=null&&target!=window&&window.screen instanceof Jx3ScaledContainerScreen<?> &&!menu.getCarried().isEmpty()){
            // Releasing over a map or martial window must not become an outside-container drop.
            with(window,()->window.screen.mouseReleased(pressedX,pressedY,button));
            if(target.screen instanceof Jx3ScaledContainerScreen<?> container&&!menu.getCarried().isEmpty())with(target,()->container.desktopDrop(x,y,button));
            focus(target);return true;
        }
        return with(window,()->window.screen.mouseReleased(x,y,button));
    }
    @Override public boolean mouseDragged(double x,double y,int button,double dx,double dy){
        if(Jx3Tooltip.drag(this,button))return true;
        return pressed!=null&&with(pressed,()->pressed.screen.mouseDragged(x,y,button,dx,dy));
    }
    @Override public boolean mouseScrolled(double x,double y,double amount){
        var tip=tooltipViewport();if(tip!=null&&Jx3Tooltip.scroll(this,tip.local(x),tip.local(y),amount))return true;
        var window=at(x,y);return window!=null&&with(window,()->window.screen.mouseScrolled(x,y,amount));
    }
    @Override public boolean keyPressed(int key,int scan,int mods){
        var modal=modal();if(modal!=null)return with(modal,()->modal.screen.keyPressed(key,scan,mods));
        if(!Jx3ScreenMovement.typing(front())&&hotkey(key,scan))return true;
        var window=windows.isEmpty()?null:windows.get(windows.size()-1);
        return window!=null&&with(window,()->window.screen.keyPressed(key,scan,mods));
    }
    private boolean hotkey(int key,int scan){
        if(ClientInit.backpack.matches(key,scan)||minecraft.options.keyInventory.matches(key,scan)){toggle(RpgDesktopMenu.BAG);return true;}
        if(ClientInit.lifeCraft.matches(key,scan)){toggle(RpgDesktopMenu.LIFE_CRAFT);return true;}
        if(ClientInit.character.matches(key,scan)){toggle(RpgDesktopMenu.CHARACTER);return true;}
        if(ClientInit.skillBook.matches(key,scan)){toggle(RpgDesktopMenu.SKILLS);return true;}
        if(ClientInit.map.matches(key,scan)&&Jx3UiSkin.layout("middle_map")!=null){toggle(RpgDesktopMenu.MAP);return true;}
        return false;
    }
    @Override public boolean keyReleased(int key,int scan,int mods){
        var window=windows.isEmpty()?null:windows.get(windows.size()-1);
        return window!=null&&with(window,()->window.screen.keyReleased(key,scan,mods));
    }
    @Override public boolean charTyped(char character,int mods){
        var window=windows.isEmpty()?null:windows.get(windows.size()-1);
        return window!=null&&with(window,()->window.screen.charTyped(character,mods));
    }
    public void renderCarried(GuiGraphics output,int x,int y){
        // Skill drags belong to the desktop cursor layer, even outside their source window.
        for(var window:windows)if(window.screen instanceof Jx3SkillScreen skills&&skills.draggingSkill()){
            Jx3ScreenLayers.nextLayer(output);var view=viewport(window);
            with(window,()->{skills.renderDraggedSkill(Jx3GuiGraphics.canvas(output,view),view.local(x),view.local(y));return null;});
        }
        for(var window:windows)if(window.screen instanceof Jx3RefiningScreen refine&&refine.stoneDragging()){
            Jx3ScreenLayers.nextLayer(output);var view=viewport(window);
            with(window,()->{refine.renderStoneDrag(Jx3GuiGraphics.canvas(output,view),view.local(x),view.local(y));return null;});
        }
        for(var window:windows)if(window.screen instanceof Jx3LifeCraftScreen life&&life.draggingCraft()){
            Jx3ScreenLayers.nextLayer(output);var view=viewport(window);
            with(window,()->{life.renderDraggedCraft(Jx3GuiGraphics.canvas(output,view),view.local(x),view.local(y));return null;});
        }
        var stack=menu.getCarried();if(stack.isEmpty())return;
        var view=cursorViewport!=null?cursorViewport:tooltipViewport();if(view==null)return;
        Jx3ScreenLayers.nextLayer(output);var g=Jx3GuiGraphics.canvas(output,view);
        float left=(float)(view.local(x)-cursorWidth/2),top=(float)(view.local(y)-cursorHeight/2);
        g.pose().pushPose();g.pose().translate(left,top,0);g.pose().scale((float)cursorWidth/16,(float)cursorHeight/16,1);
        Jx3GuiGraphics.objectIcon(g,stack,0,0,null);g.flush();g.pose().popPose();
        g.pose().pushPose();g.pose().translate(0,0,400);Jx3OriginalImage.draw(g,Jx3UiSkin.itemQuality(stack),0,255,left-1,top-1,(float)cursorWidth+2,(float)cursorHeight+2,.5f);
        if(stack.getCount()!=1){var face=Jx3UiSkin.font(15);var text=Integer.toString(stack.getCount());g.drawString(face,text,left+(float)cursorWidth-face.getSplitter().stringWidth(text),top+(float)cursorHeight-Jx3UiSkin.fontHeight(15),0xFFFFFFFF,false);}
        g.flush();g.pose().popPose();
    }
    boolean cameraBackground(double x,double y,int button,boolean unhandled){
        if(!menu.getCarried().isEmpty()||modal()!=null)return false;
        var window=at(x,y);if(window==null)return true;
        if(window.screen instanceof Jx3ScaledContainerScreen<?> container)return with(window,()->container.cameraBackground(x,y,button));
        return unhandled;
    }
    boolean cameraBackground(double x,double y){return menu.getCarried().isEmpty()&&at(x,y)==null;}
    @Override public boolean isPauseScreen(){return false;}
    @Override public T getMenu(){return menu;}
    @Override public void onClose(){explicitClose=true;transferWindows=0;if(minecraft.player!=null&&minecraft.player.containerMenu==menu)minecraft.player.closeContainer();else minecraft.setScreen(null);}
    @Override public void removed(){
        if(disposing)return;disposing=true;
        // A server container replacement sends Close before Open. Keep only personal-window visibility
        // for that short transition; never revive explicitly closed windows or cross world/player sessions.
        if(!explicitClose&&minecraft.player!=null&&minecraft.player.isAlive()){
            transferWindows=0;for(var window:windows)transferWindows|=window.kind&RpgDesktopMenu.PERSONAL_WINDOWS;
            transferLevel=new java.lang.ref.WeakReference<>(minecraft.level);transferPlayer=minecraft.player.getUUID();transferTick=minecraft.player.tickCount;
        }
        for(var window:List.copyOf(windows))with(window,()->{window.screen.removed();return null;});
        windows.clear();pressed=null;context=null;Jx3Tooltip.dismiss();
        if(minecraft.player!=null)menu.removed(minecraft.player);
    }
}
