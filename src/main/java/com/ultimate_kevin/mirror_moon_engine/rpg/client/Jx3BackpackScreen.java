package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import static com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3MenuButtons.*;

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
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.Map;
import java.util.WeakHashMap;

/** Original backpack artwork and INI geometry over the native inventory transaction system. */
public class Jx3BackpackScreen<T extends net.minecraft.world.inventory.AbstractContainerMenu> extends Jx3ScaledContainerScreen<T> {
    @Override protected Jx3PopupMenu activePopup(){return popup;}

    private static final Map<net.minecraft.world.inventory.AbstractContainerMenu, int[][]> SLOT_ORIGINS = new WeakHashMap<>();
    private static Object sizingConnection;
    private static Jx3BackpackFit.Size restoreSize;
    private static boolean miniBagUnlocked;
    record MaxButtonPaint(String state,String sprite,int sourceGroup,Jx3ControlLayout.Box bounds) {}
    private MaxButtonPaint maxButtonPaint;
    private Button maxButton;
    MaxButtonPaint maxButtonPaint(){return maxButtonPaint;}
    boolean hasRestoreSize(){syncSizingSession();return restoreSize!=null;}
    private void syncSizingSession(){
        Object connection=minecraft.getConnection();
        if(connection!=sizingConnection){sizingConnection=connection;restoreSize=null;miniBagUnlocked=false;}
        var stats=RpgClient.state.getAsJsonObject("stats");
        if(stats!=null&&stats.has("level")&&stats.get("level").getAsInt()>=30)miniBagUnlocked=true;
    }
    private List<Boolean> openGroups(){return HudSettings.get().backpackOpen.subList(0,capacities.size());}
    private Jx3BackpackFit.Size sourceSize(){return new Jx3BackpackFit.Size(imageWidth*2,imageHeight*2);}
    private void persistSize(){
        HudSettings.get().backpackWidth=imageWidth*2;HudSettings.get().backpackHeight=imageHeight*2;savePosition();
    }
    private void applySourceSize(Jx3BackpackFit.Size size){resizeBag(unit(size.width()),unit(size.height()));persistSize();}
    private void maximizeBag(){
        syncSizingSession();
        if(restoreSize!=null){
            var before=sourceSize();var saved=restoreSize;restoreSize=null;
            applySourceSize(Jx3BackpackFit.update(controls,before,saved.width(),saved.height(),compact(),capacities,openGroups()));
            return;
        }
        // Original OnLButtonClick expands folded groups first only in normal mode.
        if(!compact()&&HudSettings.get().backpackOpen.stream().anyMatch(open->!open)){
            java.util.Collections.fill(HudSettings.get().backpackOpen,true);arrangeSlots();
        }else restoreSize=sourceSize();
        applySourceSize(Jx3BackpackFit.maximum(controls,sourceSize(),maximumPanelWidth()*2,height*2,compact(),capacities,openGroups()));
    }
    static int[][] originalSlots(net.minecraft.world.inventory.AbstractContainerMenu menu) {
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
    private Jx3Layout textLayout;
    private Jx3Layout controls;
    Jx3Layout originalWindow(){return controls;}
    record ControlPaint(String control,String textSection,String label,String state,int fontScheme,
                        Jx3ControlLayout.Box bounds,Jx3ControlLayout.Box image,Jx3ControlLayout.Box text) {}
    private final Map<String,ControlPaint> controlPaints=new java.util.LinkedHashMap<>();
    List<ControlPaint> controlPaints(){return List.copyOf(controlPaints.values());}
    record BoxPaint(int slot,String sprite,Jx3ControlLayout.Box bounds,int order) {}
    private final List<BoxPaint> boxPaints=new ArrayList<>();
    private int pressedBox=-1,nativeHoverFills,nativeDistributionFills;
    private double boxMouseX,boxMouseY;
    private boolean renderingOriginalSlots;
    List<BoxPaint> boxPaints(){return List.copyOf(boxPaints);}
    int suppressedNativeHoverFills(){return nativeHoverFills;}
    int suppressedNativeDistributionFills(){return nativeDistributionFills;}
    @Override public int getSlotColor(int slot){nativeHoverFills++;return 0;}
    public final void suppressNativeDistributionFill(){nativeDistributionFills++;}
    protected boolean slotStatesBlocked(){return bagModalOpen()||activePopup()!=null||dragging||resizing;}
    protected Jx3ControlLayout.Box originalSlotBounds(Slot slot){
        var cell=bagCells.get(slot.index);
        if(cell!=null&&slot.x>-9000&&slot.y>-9000)return cell;
        boolean bag=equippedBags.contains(slot);
        return new Jx3ControlLayout.Box(slot.x-(bag?3:2),slot.y-(bag?3:2),bag?22:20,bag?22:20);
    }
    public float originalSlotShiftX(Slot slot){var cell=bagCells.get(slot.index);return cell==null||slot.x<-9000||slot.y<-9000?0:(float)(cell.x()+2-slot.x);}
    public float originalSlotShiftY(Slot slot){var cell=bagCells.get(slot.index);return cell==null||slot.x<-9000||slot.y<-9000?0:(float)(cell.y()+2-slot.y);}
    public boolean originalSlotClip(GuiGraphics graphics,Slot slot){
        if(!bagCells.containsKey(slot.index)||slot.x<-9000||slot.y<-9000)return false;
        var clip=bagClipBounds();Jx3GuiGraphics.localScissor(graphics,(float)clip.x()-leftPos,(float)clip.y()-topPos,
                (float)(clip.x()+clip.width())-leftPos,(float)(clip.y()+clip.height())-topPos);return true;
    }
    public void recordOriginalSlotPose(GuiGraphics graphics,Slot slot){
        var cell=bagCells.get(slot.index);if(cell==null||slot.x<-9000||slot.y<-9000)return;
        var pose=graphics.pose().last().pose();var at=pose.transformPosition(new org.joml.Vector3f(slot.x-2,slot.y-2,0));
        bagCellPoses.add(new BagCellPose(slot.index,cell.offset(leftPos,topPos),at.x/pose.m00(),at.y/pose.m11(),slot.getItem().getCount()));
    }
    /** Original Box over-text is painted after its actual item and decoration layers. */
    public void renderOriginalSlotOverText(GuiGraphics graphics,Slot slot){
        if(!compact()||slot.x<-9000||slot.y<-9000)return;
        int group=equippedBags.indexOf(slot)+1;if(group>0&&group<capacities.size())drawBagCounter(graphics,group,slot.index);
    }
    protected Jx3ControlLayout.Box originalHoverBounds(int x,int y){
        var hit=bagHits.get(cellKey(x,y));if(hit!=null)return hit;
        boolean bag=bagIconPosition(x,y);int offset=bag?3:2,size=bag?22:20;
        return new Jx3ControlLayout.Box(x-offset,y-offset,size,size);
    }
    protected boolean bagIconPosition(int x,int y){return equippedBags.stream().anyMatch(s->s.x==x&&s.y==y);}
    private boolean pointerOverWidget(){return floatingBagOverlayAt(boxMouseX,boxMouseY)||children().stream().anyMatch(w->w.isMouseOver(boxMouseX,boxMouseY));}
    protected final void pressOriginalBox(int id){pressedBox=id;}
    @Override protected void releasePointer(int button){if(button==0)pressedBox=-1;}
    public final void renderOriginalSlotStates(GuiGraphics graphics,Slot slot){
        if(!slot.isActive()||slot.x<-9000||slot.y<-9000||slotStatesBlocked())return;
        var bounds=originalSlotBounds(slot);
        boolean over=slot.isHighlightable()&&!pointerOverWidget()&&originalHoverBounds(slot.x,slot.y).contains(boxMouseX-leftPos,boxMouseY-topPos);
        boolean pressed=pressedBox==slot.index||((ContainerInputAccessor)(Object)this).mirrorMoon$isQuickCrafting()&&quickCraftSlots.contains(slot);
        float dx=originalSlotShiftX(slot),dy=originalSlotShiftY(slot);
        graphics.flush();graphics.pose().pushPose();graphics.pose().translate(-dx,-dy,0);
        try{drawOriginalBox(graphics,slot.index,bounds,pressed,over,slot.hasItem(),310,true);}
        finally{graphics.flush();graphics.pose().popPose();}
    }
    protected final void renderBaseBagStates(GuiGraphics graphics,int id,float x,float y){
        if(slotStatesBlocked())return;
        var bounds=new Jx3ControlLayout.Box(x,y,22,22);
        drawOriginalBox(graphics,id,bounds,pressedBox==id,!pointerOverWidget()&&bounds.contains(boxMouseX,boxMouseY),true,410,false);
    }
    private void drawOriginalBox(GuiGraphics graphics,int id,Jx3ControlLayout.Box bounds,boolean pressed,boolean hovered,boolean occupied,int z,boolean relative){
        if(!pressed&&!hovered)return;
        graphics.flush();graphics.pose().pushPose();graphics.pose().translate(0,0,z);
        var recorded=relative?bounds.offset(leftPos,topPos):bounds;
        if(pressed)drawBoxLayer(graphics,id,"box/pressed",bounds,recorded,0);
        if(hovered)drawBoxLayer(graphics,id,occupied?"box/mouse_over":"box/no_object_mouse_over",bounds,recorded,1);
        graphics.flush();graphics.pose().popPose();
    }
    private void drawBoxLayer(GuiGraphics graphics,int id,String sprite,Jx3ControlLayout.Box bounds,Jx3ControlLayout.Box recorded,int order){
        Jx3OriginalImage.draw(graphics,sprite,0,255,(float)bounds.x(),(float)bounds.y(),(float)bounds.width(),(float)bounds.height(),.5f);
        boxPaints.add(new BoxPaint(id,sprite,recorded,order));
    }
    private final int[][] savedSlots;
    private final List<Slot> visibleSlots = new ArrayList<>();
    private final List<Slot> bagSlots = new ArrayList<>();
    private com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3BagGeometry.Content content;
    private Jx3BackpackGroupLayout.Flow groupLayout;
    private final Map<Integer,Jx3ControlLayout.Box> bagCells=new HashMap<>();
    private final Map<Long,Jx3ControlLayout.Box> bagHits=new HashMap<>();
    private final List<Jx3ControlLayout.Box> bagBackgrounds=new ArrayList<>();
    record BagCellPose(int slot,Jx3ControlLayout.Box bounds,float paintedX,float paintedY,int count) {}
    record BagGroupPaint(int bag,String label,boolean open,boolean hovered,Jx3BackpackGroupLayout.Parts parts) {}
    record BagCounterPaint(int bag,String text,Jx3ControlLayout.Box box,Jx3ControlLayout.Box bounds,int fontScheme,int nativeSlot) {}
    private final List<BagCellPose> bagCellPoses=new ArrayList<>();
    private final List<BagGroupPaint> bagGroupPaints=new ArrayList<>();
    private final List<BagCounterPaint> bagCounterPaints=new ArrayList<>();
    List<BagCellPose> bagCellPoses(){return List.copyOf(bagCellPoses);}
    List<BagGroupPaint> bagGroupPaints(){return List.copyOf(bagGroupPaints);}
    List<BagCounterPaint> bagCounterPaints(){return List.copyOf(bagCounterPaints);}
    Map<Integer,Jx3ControlLayout.Box> bagCellBounds(){return Map.copyOf(bagCells);}
    Jx3ControlLayout.Box bagClipBounds(){return Jx3BackpackGroupLayout.viewport(controls,imageWidth*2,imageHeight*2,compact()).half().offset(leftPos,topPos);}
    protected boolean backpackCounterCovered(Jx3ControlLayout.Box box){return false;}
    private static long cellKey(int x,int y){return (long)x<<32|(y&0xffffffffL);}
    private boolean resizing;
    private int scroll, contentHeight;
    private List<Integer> capacities = List.of(24,12);
    private final List<Slot> equippedBags = new ArrayList<>();
    private EditBox search;
    private String query = "", category = "全部";
    private int categoryId,subcategoryId;
    private String subcategory="全部";
    private int extraFilter, filterRowY, filterRowEnd;
    private boolean filterPopup, toolPopup, destroying;
    private Jx3PopupMenu popup;
    private boolean itemPopup;
    private Slot itemMenuSlot;
    private int itemMenuAddress,itemMenuFingerprint;
    private Jx3ExteriorPreview exteriorPreview;
    private Set<Integer> lockDraft;
    private Set<Integer> lockExpected;
    private boolean splitting, locking, dragging;
    private double dragX, dragY;
    private int gridX, gridY, step, rows, footerY;
    private int shortcutSource=-1;
    private Button splitButton, lockButton;
    private Button clearSearchButton;
    private Button toolButton;
    private Jx3NumberDialog quantity;
    private int quantitySource=-1,quantityFingerprint;
    private Slot quantitySlot;
    private Jx3ConfirmDialog confirmation;
    private Jx3BookReaderDialog reader;
    private Jx3ItemCatalog catalog;
    Jx3ItemCatalog itemCatalog(){return catalog;}
    private void openCatalog(){if(!menu.getCarried().isEmpty())return;search.setFocused(false);catalog=new Jx3ItemCatalog(width,height,()->catalog=null);}
    private Slot readerSlot;
    private int readerFingerprint;
    private boolean modalRelease;
    public EditBox quantityInput(){return quantity==null?null:quantity.input();}
    boolean confirmingDestroy(){return confirmation!=null;}
    com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3PopupGeometry popupGeometry(){return filterPopup||toolPopup?popup.geometry():null;}
    Jx3Layout.Rect destroyButtonHit(boolean confirm){var r=confirmation.button(confirm);return new Jx3Layout.Rect((int)Math.round(screenCoordinate(r.x())),(int)Math.round(screenCoordinate(r.y())),(int)Math.round(screenCoordinate(r.width())),(int)Math.round(screenCoordinate(r.height())));}
    Jx3Layout.Rect popupItemHit(int index){var r=popup.geometry();return new Jx3Layout.Rect((int)Math.round(screenCoordinate(r.x()+r.padding())),(int)Math.round(screenCoordinate(r.itemY(index))),(int)Math.round(screenCoordinate(r.itemWidth())),(int)Math.round(screenCoordinate(r.rowHeight())));}
    Jx3Layout.Rect toolButtonHit(){return new Jx3Layout.Rect((int)Math.round(screenCoordinate(toolButton.getX())),(int)Math.round(screenCoordinate(toolButton.getY())),(int)Math.round(screenCoordinate(toolButton.getWidth())),(int)Math.round(screenCoordinate(toolButton.getHeight())));}
    protected boolean bagInteractionMode(){return locking||splitting||destroying;}
    protected boolean splittingMode(){return splitting;}
    protected boolean bagModalOpen(){return catalog!=null||reader!=null||confirmation!=null||quantity!=null||filterPopup||toolPopup||itemPopup;}
    protected boolean floatingBagOverlayAt(double x,double y){return exteriorPreview!=null&&exteriorPreview.contains(x,y);}

    @SuppressWarnings("unchecked")
    public Jx3BackpackScreen(Player player) { this((T) player.inventoryMenu, player.getInventory(), Component.literal("背包")); }

    public Jx3BackpackScreen(T menu, net.minecraft.world.entity.player.Inventory inventory, Component title) {
        super(menu, inventory, title);
        original = Jx3UiSkin.backpack();
        if (original == null) throw new IllegalStateException("原背包资源尚未加载");
        savedSlots = originalSlots(menu);
    }

    private int unit(int originalPixels) { return (int) Math.round(originalPixels * .5); }
    protected int maximumPanelWidth() { return width; }
    protected boolean backpackVisible(){return true;}
    private int n(String section, String key, int fallback) { return unit(original.number(section, key, fallback)); }

    @Override protected void initContents() {
        syncSizingSession();
        filterPopup=false;toolPopup=false;itemPopup=false;itemMenuSlot=null;popup=null;
        imageWidth = Math.min(maximumPanelWidth(), unit(Math.max(HudSettings.get().backpackCompact?575:594,HudSettings.get().backpackWidth)));
        imageHeight = Math.min(height, unit(Math.max(624,HudSettings.get().backpackHeight)));
        textLayout = Jx3BackpackTextLayout.resized(Jx3UiSkin.layout("backpack"), imageWidth * 2, imageHeight * 2);
        controls=Jx3UiSkin.layout("backpack");
        gridX = n("Handle_Bag_Compact", "Left", 63);
        gridY = n("Handle_Bag_Compact", "Top", 112);
        step = original.number("Handle_Mode", "Width", 45);
        footerY = imageHeight - 18;
        contentHeight = Math.max(1, imageHeight - gridY - 30);
        super.initContents();
        font = Jx3UiSkin.font(original.number("Edit_Search","FontScheme",18));
        leftPos = (int) Math.round(Math.max(0, width - imageWidth) * HudSettings.get().backpackX);
        topPos = (int) Math.round(Math.max(0, height - imageHeight) * HudSettings.get().backpackY);
        bagSlots.clear();
        equippedBags.clear();
        if (menu instanceof com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgBagMenu bag) {
            capacities = bag.capacities();
            for (int group = 0; group < capacities.size(); group++) for (int cell = 0; cell < capacities.get(group); cell++)
                bagSlots.add(menu.slots.get(com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgBagStorage.address(group, cell)));
            for (int group = 0; group < 5; group++) equippedBags.add(menu.slots.get(com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgBagStorage.BAG_SLOTS + group));
        } else {
            capacities = List.of(24,12);
            for (int index = 0; index < 36; index++) {
                int inventoryIndex = index < 27 ? index + 9 : index - 27;
                bagSlots.add(menu.slots.stream().filter(slot -> slot.container == minecraft.player.getInventory()
                        && slot.getContainerSlot() == inventoryIndex).findFirst().orElseThrow());
            }
        }
        arrangeSlots();
        rebuildControls();
        if(quantity!=null)quantity.resize(width,height);
        if(reader!=null)reader.resize(width,height);
        if(catalog!=null)catalog.resize(width,height);
        if(exteriorPreview!=null)exteriorPreview.resize(width,height);
    }

    protected void arrangeSlots() {
        contentHeight=(int)Math.floor(bagClipBounds().height());
        groupLayout=Jx3BackpackGroupLayout.arrange(controls,imageWidth*2,compact(),capacities,HudSettings.get().backpackOpen.subList(0,capacities.size()));
        content=groupLayout.content();
        scroll = Math.max(0, Math.min(scroll, Math.max(0, (int)Math.ceil(content.height()*.5) - contentHeight)));
        visibleSlots.clear();bagCells.clear();bagHits.clear();bagBackgrounds.clear();
        for (var slot : menu.slots) {
            ((InventorySlotAccessor) slot).mirrorMoon$setX(-10000);
            ((InventorySlotAccessor) slot).mirrorMoon$setY(-10000);
        }
        if(!backpackVisible())return;
        var clip=bagClipBounds().offset(-leftPos,-topPos);
        var sourceBox=Jx3ControlLayout.within(controls,"Box","Handle_Mode").half();
        var sourceBackground=Jx3ControlLayout.within(controls,"Image_Bg","Handle_Mode").half();
        for (var cell : content.cells()) {
            int index = cell.index();
            for (int group = 0; group < cell.bag(); group++) index += capacities.get(group);
            double x=clip.x()+cell.x()*.5,y=clip.y()+cell.y()*.5-scroll;
            var bg=sourceBackground.offset(x,y);
            if(bg.y()<clip.y()+clip.height()&&bg.y()+bg.height()>clip.y())bagBackgrounds.add(bg);
            var bounds=sourceBox.offset(x,y);
            double left=Math.max(bounds.x(),clip.x()),top=Math.max(bounds.y(),clip.y());
            double right=Math.min(bounds.x()+bounds.width(),clip.x()+clip.width()),bottom=Math.min(bounds.y()+bounds.height(),clip.y()+clip.height());
            if(right<=left||bottom<=top)continue;
            var slot = bagSlots.get(index);
            ((InventorySlotAccessor) slot).mirrorMoon$setX((int)Math.round(bounds.x()+2));
            ((InventorySlotAccessor) slot).mirrorMoon$setY((int)Math.round(bounds.y()+2));
            bagCells.put(slot.index,bounds);bagHits.put(cellKey(slot.x,slot.y),new Jx3ControlLayout.Box(left,top,right-left,bottom-top));
            visibleSlots.add(slot);
        }
        for (int group = 0; group < equippedBags.size(); group++) {
            var slot = equippedBags.get(group);
            ((InventorySlotAccessor) slot).mirrorMoon$setX(n("Handle_BagList","Left",8)+3);
            ((InventorySlotAccessor) slot).mirrorMoon$setY(n("Handle_BagList","Top",80)+(group+1)*23+3);
        }
    }

    private void resizeBag(int requestedWidth, int requestedHeight) {
        imageWidth = Math.max(Math.min(maximumPanelWidth(),unit(HudSettings.get().backpackCompact?575:594)),Math.min(Math.min(maximumPanelWidth(),unit(1124)),requestedWidth));
        imageHeight = Math.max(Math.min(height,unit(624)),Math.min(height,requestedHeight));
        leftPos = Math.max(0,Math.min(leftPos,width-imageWidth));
        topPos = Math.max(0,Math.min(topPos,height-imageHeight));
        footerY = imageHeight - 18;
        contentHeight = Math.max(1,imageHeight-gridY-30);
        arrangeSlots();
        rebuildControls();
    }

    private void savePosition() {
        HudSettings.get().backpackX = leftPos / (double) Math.max(1,width-imageWidth);
        HudSettings.get().backpackY = topPos / (double) Math.max(1,height-imageHeight);
        HudSettings.save();
    }

    boolean compact() {return HudSettings.get().backpackCompact;}
    int scrollOffset() {return scroll;}
    private void scrollBag(int delta) {scroll+=delta;arrangeSlots();}

    protected void rebuildControls() {
        pressedBox=-1;
        clearWidgets();
        controlPaints.clear();
        textLayout=Jx3BackpackTextLayout.resized(controls,imageWidth*2,imageHeight*2);
        var searchLayout=Jx3UiSkin.layout("backpack");var bounds=searchLayout.rectangle("Edit_Search",118,18);
        search = new Jx3OriginalEditBox(searchLayout,"Edit_Search",new Jx3Layout.Rect(leftPos+unit(bounds.x()),topPos+unit(bounds.y()),unit(bounds.width()),unit(bounds.height())),Component.literal("搜索物品"));
        search.setValue(query);
        query=search.getValue();
        search.setResponder(value -> {query=value;if(clearSearchButton!=null)clearSearchButton.visible=!value.isBlank();});
        if(!backpackVisible())return;
        addRenderableWidget(search);
        clearSearchButton=addButton("Btn_ClearSearch", leftPos + 101, topPos + 3, 10, 10, "", () -> search.setValue(""));
        clearSearchButton.visible=!query.isBlank();
        addButton("Btn_Close", leftPos + imageWidth - 20, topPos, 15, 15, "", this::onClose);
        addMaxButton();
        addButton("CheckBox_Compact",leftPos+n("CheckBox_Compact","Left",13),
                topPos+n("CheckBox_Compact","Top",45),16,16,"",()->{
                    HudSettings.get().backpackCompact=!HudSettings.get().backpackCompact;
                    restoreSize=null;
                    scroll=0;arrangeSlots();rebuildControls();HudSettings.save();
                });
        addButton("Btn_Up",leftPos+imageWidth-12,topPos+gridY,6,9," ",()->scrollBag(-unit(step)));
        addButton("Btn_Down",leftPos+imageWidth-12,topPos+imageHeight-26,6,9," ",()->scrollBag(unit(step)));
        var main=new ArrayList<com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3BagFilters.Filter>();
        main.add(new com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3BagFilters.Filter(0,0,"全部",-1,-1,-1));
        main.addAll(Jx3UiSkin.bagFilters().stream().filter(f->f.subcategory()==0).toList());
        rebuildFilters(main);
        gridY=n("Handle_Bag_Normal","Top",112);arrangeSlots();
        addFooterButton("Btn_CU","整理",()->false,()->send("sort",-1));
        splitButton = addFooterButton("Btn_Split","拆分",()->splitting,() -> {
            splitting = !splitting; locking = false;lockDraft=null;destroying=false; rebuildControls();
        });
        addFooterButton("Btn_Stack","堆叠",()->false,()->send("stack",-1));
        lockButton = addFooterButton("Btn_Lock","锁定",()->locking,() -> {
            if(locking){locking=false;lockDraft=null;}else{lockDraft=locks();lockExpected=Set.copyOf(lockDraft);locking=true;}
            splitting=false;destroying=false;rebuildControls();
        });
        toolButton=addButton("Btn_Menu",leftPos+10,topPos+footerY,12,12,"",()->{
            openPopup(false,toolButton.getX()+6,toolButton.getY()+6);
        });
        if(locking) {
            addButton("Btn_LockEdit_Sure",leftPos+imageWidth-101,topPos+footerY-22,44,12,"确定",()->{
                RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.InventoryLocks(lockExpected.stream().sorted().toList(),lockDraft.stream().sorted().toList()));
                locking=false;lockDraft=null;rebuildControls();
            });
            addButton("Btn_LockEdit_Cancel",leftPos+imageWidth-56,topPos+footerY-22,44,12,"取消",()->{locking=false;lockDraft=null;rebuildControls();});
        }
        addRenderableWidget(new Jx3OriginalButton(leftPos+150,topPos+footerY,50,12,"backpack/btn_cu","原版物品",this::openCatalog));
        updateModes();
    }

    private void addMaxButton(){
        // Keep both title controls on the same centerline; never stretch their atlas frames.
        float x=leftPos+imageWidth-33,y=topPos+2;
        var bounds=new Jx3ControlLayout.Box(x,y,11,11);
        maxButton=addRenderableWidget(new Button((int)Math.floor(x),(int)Math.floor(y),11,12,Component.literal("调整背包大小"),
                button->maximizeBag(),narration->narration.get()){
            private boolean held;
            @Override public boolean isMouseOver(double mx,double my){return visible&&bounds.contains(mx,my);}
            @Override public boolean mouseClicked(double mx,double my,int button){
                if(button!=0||!active||!isMouseOver(mx,my))return false;
                playDownSound(minecraft.getSoundManager());held=true;return true;
            }
            @Override public boolean mouseReleased(double mx,double my,int button){
                if(button!=0||!held)return false;
                held=false;if(active&&isMouseOver(mx,my))onPress();return true;
            }
            @Override protected void renderWidget(GuiGraphics g,int mx,int my,float partial){
                isHovered=isMouseOver(mx,my);String state=!active?"disabled":held?"pressed":isHoveredOrFocused()?"hover":"normal";
                boolean restore=hasRestoreSize();String sprite="backpack/btn_"+(restore?"restore":"max")+"_"+state;
                int offset=switch(state){case "hover"->1;case "pressed"->2;case "disabled"->3;default->0;};
                Jx3OriginalImage.draw(g,sprite,0,controls.number("Btn_Max","Alpha",255),x,y,11,11,.5f);
                maxButtonPaint=new MaxButtonPaint(state,sprite,(restore?32:28)+offset,bounds);
            }
        });
    }

    private void rebuildFilters(List<com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3BagFilters.Filter> main) {
        var measured=new ArrayList<Jx3ControlLayout.Control>();
        for(var filter:main) {
            int scheme=controls.number("Text_FilterMain","FontScheme",18);
            measured.add(Jx3ControlLayout.plainText(controls,"CheckBox_FilterMain","Text_FilterMain",
                    Jx3UiSkin.font(scheme).getSplitter().stringWidth(filter.label())*2,Jx3UiSkin.fontHeight(scheme)*2));
        }
        var flow=Jx3ControlLayout.horizontal(controls.number("WndContainer_FilterMainList","Width",605),
                measured.stream().map(Jx3ControlLayout.Control::bounds).toList());
        var origin=controls.rectangle("WndContainer_FilterMainList",0,0);
        for(int i=0;i<main.size();i++) {
            var filter=main.get(i);var at=flow.items().get(i);
            addTemplateButton("CheckBox_FilterMain","Text_FilterMain",measured.get(i),
                    (float)(leftPos+(origin.x()+at.x())*.5),(float)(topPos+(origin.y()+at.y())*.5),filter.label(),
                    ()->categoryId==filter.category(),()->{
                        category=filter.label();categoryId=filter.category();subcategoryId=0;subcategory="全部";rebuildControls();
                    });
        }
        var rows=new ArrayList<com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3BagFilters.Filter>();
        var mainFilter=main.stream().filter(f->f.category()==categoryId).findFirst().orElseThrow();
        // Bag_SetSubFilterList uses frame40 for class0; other source classes retain their own frame states.
        rows.add(new com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3BagFilters.Filter(categoryId,0,"全部",
                categoryId==0?40:mainFilter.normalFrame(),categoryId==0?40:mainFilter.selectedFrame(),-1));
        rows.addAll(Jx3UiSkin.bagFilters().stream().filter(f->f.category()==categoryId&&f.subcategory()!=0).toList());
        var subSize=new Jx3ControlLayout.Box(0,0,controls.number("CheckBox_FilterSub","Width",40),controls.number("CheckBox_FilterSub","Height",30));
        var subFlow=Jx3ControlLayout.horizontal(controls.number("WndContainer_FilterSubList","Width",605),java.util.Collections.nCopies(rows.size(),subSize));
        var subOrigin=controls.rectangle("WndContainer_FilterSubList",0,0);
        for(int i=0;i<rows.size();i++) {
            var at=subFlow.items().get(i);
            addFilterIcon(rows.get(i),(float)(leftPos+(subOrigin.x()+at.x())*.5),
                    (float)(topPos+(subOrigin.y()+at.y())*.5),(float)(at.width()*.5),(float)(at.height()*.5));
        }
        filterRowY=unit(subOrigin.y());
        filterRowEnd=(int)Math.ceil((subOrigin.y()+subFlow.height())*.5);
        rebuildSelector();
    }

    private Button addFooterButton(String section,String label,java.util.function.BooleanSupplier selected,Runnable action) {
        String text="Text_"+section.substring(4);
        var at=Jx3ControlLayout.within(controls,section,"WndContainer_Btn");
        var profile=Jx3ControlLayout.plainText(controls,section,text,0,0);
        // UpdateSize positions WndContainer_Btn at source(63,nH-36).
        return addTemplateButton(section,text,profile,(float)(leftPos+31.5+at.x()*.5),
                (float)(topPos+imageHeight-18+at.y()*.5),label,selected,action);
    }

    private void rebuildSelector() {
        // BigBagPanel.UpdateSize: SetRelX(nW - selector:GetW() + 2), original Y retained.
        float x=leftPos+imageWidth-controls.number("Wnd_Selector","Width",180)*.5f+1;
        float y=topPos+controls.number("Wnd_Selector","Top",81)*.5f;
        float offsetX=x-(float)Math.floor(x),offsetY=y-(float)Math.floor(y);
        var bounds=new Jx3ControlLayout.Box(0,0,controls.number("Wnd_Selector","Width",180)*.5,controls.number("Wnd_Selector","Height",30)*.5);
        var clear=Jx3ControlLayout.within(controls,"Btn_ClearFilter","Wnd_Selector").half();
        addRenderableWidget(new Button((int)Math.floor(x),(int)Math.floor(y),(int)Math.ceil(bounds.width()),(int)Math.ceil(bounds.height()),
                Component.literal(extraFilterLabel()),button->openPopup(true,button.getX()+68,button.getY()+12),narration->narration.get()) {
            @Override public boolean isMouseOver(double mx,double my) {
                double px=mx-getX()-offsetX,py=my-getY()-offsetY;
                // The native clear child receives input before its parent selector.
                return visible&&bounds.contains(px,py)&&(extraFilter==0||!clear.contains(px,py));
            }
            @Override protected boolean clicked(double mx,double my){return active&&isMouseOver(mx,my);}
            @Override protected void renderWidget(GuiGraphics g,int mx,int my,float partial) {
                isHovered=isMouseOver(mx,my);float left=getX()+offsetX,top=getY()+offsetY;
                var background=Jx3ControlLayout.within(controls,"Image_BgAll","Wnd_Selector").half().offset(left,top);
                drawSourceImage(g,"backpack/image_bgall","Image_BgAll",background);
                var arrow=Jx3ControlLayout.within(controls,"Btn_Selector","Wnd_Selector");
                var image=Jx3ControlLayout.image(controls,"Btn_Selector").offset(arrow.x(),arrow.y()).half().offset(left,top);
                drawControlState(g,"Btn_Selector",!active?"disabled":isHoveredOrFocused()?"hover":"normal",image);
                var text=Jx3ControlLayout.within(controls,"Text_SelectorTitle","Wnd_Selector").half().offset(left,top);
                paintText(g,"Wnd_Selector","Text_SelectorTitle",getMessage().getString(),"normal",bounds.offset(left,top),image,text);
            }
        });
        if(extraFilter!=0) {
            var profile=new Jx3ControlLayout.Control(new Jx3ControlLayout.Box(0,0,controls.number("Btn_ClearFilter","Width",24),
                    controls.number("Btn_ClearFilter","Height",24)),Jx3ControlLayout.image(controls,"Btn_ClearFilter"),null,-1);
            addTemplateButton("Btn_ClearFilter",null,profile,(float)(x+clear.x()),(float)(y+clear.y()),"",()->false,
                    ()->{extraFilter=0;rebuildControls();});
        }
    }

    private Button addTemplateButton(String section,String textSection,Jx3ControlLayout.Control profile,float x,float y,
                                     String label,java.util.function.BooleanSupplier selected,Runnable action) {
        var size=profile.bounds().half();float offsetX=x-(float)Math.floor(x),offsetY=y-(float)Math.floor(y);
        return addRenderableWidget(new Button((int)Math.floor(x),(int)Math.floor(y),(int)Math.ceil(size.width()),(int)Math.ceil(size.height()),
                Component.literal(label),ignored->action.run(),narration->narration.get()) {
            private boolean pressed;
            @Override public boolean isMouseOver(double mx,double my){return visible&&size.contains(mx-getX()-offsetX,my-getY()-offsetY);}
            @Override protected boolean clicked(double mx,double my){return active&&isMouseOver(mx,my);}
            @Override public boolean mouseClicked(double mx,double my,int button){pressed=super.mouseClicked(mx,my,button);return pressed;}
            @Override public boolean mouseReleased(double mx,double my,int button){pressed=false;return super.mouseReleased(mx,my,button);}
            @Override protected void renderWidget(GuiGraphics g,int mx,int my,float partial) {
                isHovered=isMouseOver(mx,my);float left=getX()+offsetX,top=getY()+offsetY;
                String state=!active?"disabled":selected.getAsBoolean()?(section.startsWith("CheckBox_")?(isHoveredOrFocused()?"checked_hover":"checked"):"pressed"):
                        pressed?"pressed":isHoveredOrFocused()?"hover":"normal";
                var image=profile.image().half().offset(left,top);drawControlState(g,section,state,image);
                if(textSection!=null)paintText(g,section,textSection,getMessage().getString(),state,size.offset(left,top),image,profile.text().half().offset(left,top));
                if(section.equals("Btn_ClearFilter")) {
                    var clear=Jx3ControlLayout.within(controls,"Image_ClearFilter",section).half().offset(left,top);
                    drawSourceImage(g,"backpack/image_clearfilter","Image_ClearFilter",clear);
                    controlPaints.put(section,new ControlPaint(section,"","",state,-1,size.offset(left,top),clear,null));
                }
            }
        });
    }

    private void drawControlState(GuiGraphics g,String section,String state,Jx3ControlLayout.Box image) {
        String key="backpack/"+section.toLowerCase(Locale.ROOT);
        if(Jx3UiSkin.sprite(key+"_"+state)!=null)key+="_"+state;
        Jx3OriginalImage.draw(g,key,0,controls.number(section,"Alpha",255),(float)image.x(),(float)image.y(),
                (float)image.width(),(float)image.height(),.5f);
    }

    private void drawSourceImage(GuiGraphics g,String key,String section,Jx3ControlLayout.Box image) {
        Jx3OriginalImage.draw(g,key,controls.number(section,"ImageType",0),controls.number(section,"Alpha",255),
                (float)image.x(),(float)image.y(),(float)image.width(),(float)image.height(),.5f);
    }

    private void paintText(GuiGraphics g,String section,String textSection,String label,String state,Jx3ControlLayout.Box bounds,
                           Jx3ControlLayout.Box image,Jx3ControlLayout.Box text) {
        int scheme=controls.number(textSection,"FontScheme",0),override=controls.number(section,
                state.equals("disabled")?"DisableFont":state.equals("pressed")?"MouseDownFont":state.contains("hover")?"MouseOverFont":
                        state.startsWith("checked")?"CheckFont":"NormalFont",-1);
        if(override>=0)scheme=override;
        var layout=scheme==controls.number(textSection,"FontScheme",0)?controls:controls.withFontScheme(textSection,scheme);
        Jx3OriginalText.drawBox(g,layout,textSection,label,(float)text.x(),(float)text.y(),(float)text.width(),(float)text.height(),0xFFFFFFFF);
        controlPaints.put(section+":"+label,new ControlPaint(section,textSection,label,state,scheme,bounds,image,text));
    }

    private void addFilterIcon(com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3BagFilters.Filter filter,float x,float y,float w,float h) {
        float offsetX=x-(float)Math.floor(x),offsetY=y-(float)Math.floor(y);
        var control=new Button((int)Math.floor(x),(int)Math.floor(y),(int)Math.ceil(w),(int)Math.ceil(h),Component.literal(filter.label()),ignored->{
            subcategoryId=filter.subcategory();subcategory=filter.label();rebuildControls();
        },narration->narration.get()) {
            @Override public boolean isMouseOver(double mx,double my){return visible&&mx>=getX()+offsetX&&my>=getY()+offsetY&&mx<getX()+offsetX+w&&my<getY()+offsetY+h;}
            @Override protected boolean clicked(double mx,double my){return active&&isMouseOver(mx,my);}
            @Override protected void renderWidget(GuiGraphics g,int mx,int my,float partial) {
                isHovered=isMouseOver(mx,my);boolean selected=subcategoryId==filter.subcategory();
                float left=getX()+offsetX,top=getY()+offsetY;String state=selected?"checked":isHoveredOrFocused()?"hover":"normal";
                var background=Jx3ControlLayout.image(controls,"CheckBox_FilterSub").half().offset(left,top);
                drawControlState(g,"CheckBox_FilterSub",state,background);
                int frame=selected?filter.selectedFrame():filter.normalFrame();
                var icon=Jx3ControlLayout.within(controls,"Image_Type","CheckBox_FilterSub").half().offset(left,top);
                drawSourceImage(g,"backpack/filter_icon_"+frame,"Image_Type",icon);
                controlPaints.put("CheckBox_FilterSub:"+filter.subcategory(),new ControlPaint("CheckBox_FilterSub","",filter.label(),state,-1,
                        new Jx3ControlLayout.Box(left,top,w,h),background,icon));
            }
        };
        control.setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal(filter.label())));
        addRenderableWidget(control);
    }

    private String extraFilterLabel(){return switch(extraFilter){case 1->"可交易";case 2->"限时";case 3->"新获得";default->"筛选";};}
    private String[] popupLabels(){return filterPopup?new String[]{"可交易","限时","新获得"}:new String[]{"销毁物品","整理背包","拆分物品","堆叠物品"};}
    private void openPopup(boolean filter,int x,int y) {
        if(Jx3UiSkin.layout("popup")==null||!Jx3UiSkin.has("popup/image_bg")||!Jx3UiSkin.has("popup/image_over")) {
            RpgClient.notify("请加载含原弹出菜单的剑网三 UI 资源包",false);return;
        }
        boolean open=filter?!filterPopup:!toolPopup;
        filterPopup=filter&&open;toolPopup=!filter&&open;
        popup=open?new Jx3PopupMenu(List.of(popupLabels()),x,y,filter?10:0,!filter,width,height):null;
        search.setFocused(false);
    }
    private void renderPopup(GuiGraphics g,int mx,int my) {
        if(!filterPopup&&!toolPopup&&!itemPopup)return;
        popup.render(g,mx,my);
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
                        || (section.equals("CheckBox_Compact")&&HudSettings.get().backpackCompact)
                        || (section.equals("CheckBox_FilterMain")&&getMessage().getString().equals(category))
                        || (section.equals("CheckBox_FilterSub")&&getMessage().getString().equals(subcategory));
                String state = !active ? "disabled" : section.startsWith("CheckBox_")&&selected ? (isHoveredOrFocused()?"checked_hover":"checked") : pressed || selected ? "pressed" : isHoveredOrFocused() ? "hover" : "normal";
                Jx3UiSkin.drawState(graphics, "backpack/" + section.toLowerCase(Locale.ROOT), state, getX(), getY(), getWidth(), getHeight());
                if(getMessage().getString().isBlank())return;
                String textSection=section.startsWith("Btn_")?"Text_"+section.substring(4):"";
                var bounds=new Jx3ControlLayout.Box(getX(),getY(),getWidth(),getHeight());
                if(controls.contains(textSection)) {
                    var text=Jx3ControlLayout.within(controls,textSection,section).half().offset(getX(),getY());
                    paintText(graphics,section,textSection,getMessage().getString(),state,bounds,bounds,text);
                } else {
                    int scheme=controls.number(section,!active?"DisableFont":pressed?"MouseDownFont":isHoveredOrFocused()?"MouseOverFont":"NormalFont",18);
                    var face=Jx3UiSkin.font(scheme);double advance=face.getSplitter().stringWidth(getMessage().getString());
                    float x=Jx3TextLine.origin(getX(),getWidth(),advance,1),y=Jx3TextLine.origin(getY(),getHeight(),Jx3UiSkin.fontHeight(scheme),1);
                    graphics.drawString(face,getMessage().getString(),x,y,Jx3UiSkin.textColor(scheme,"",0xFFFFFFFF),false);
                    controlPaints.put(section,new ControlPaint(section,"",getMessage().getString(),state,scheme,bounds,bounds,
                            new Jx3ControlLayout.Box(x,y,advance,Jx3UiSkin.fontHeight(scheme))));
                }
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
        return matchesFilter(item,query,categoryId,subcategoryId,extraFilter);
    }

    private Jx3BackpackGroupLayout.Parts groupParts(Jx3BackpackGroupLayout.Group group){
        var clip=bagClipBounds();var p=Jx3BackpackGroupLayout.parts(controls,imageWidth*2,group);
        double x=clip.x(),y=clip.y()+group.y()*.5-scroll;
        return new Jx3BackpackGroupLayout.Parts(p.background().half().offset(x,y),p.header().half().offset(x,y),
                p.caption().half().offset(x,y),p.headerHit().half().offset(x,y),p.arrow().half().offset(x,y));
    }

    private int usedInBag(int group){
        int start=0,count=0;for(int i=0;i<group;i++)start+=capacities.get(i);
        for(int i=0;i<capacities.get(group);i++)if(!bagSlots.get(start+i).getItem().isEmpty())count++;
        return count;
    }

    private void drawBagCounter(GuiGraphics g,int group,int nativeSlot){
        int capacity=capacities.get(group);if(capacity==0)return;
        var box=Jx3ControlLayout.within(controls,"Box_Bag"+(group+1),controls.root()).half().offset(leftPos,topPos);
        if(backpackCounterCovered(box))return;
        String text=usedInBag(group)+"/"+capacity;var face=Jx3UiSkin.font(213);
        var at=Jx3BankGroupLayout.counter(box,face.getSplitter().stringWidth(text),Jx3UiSkin.fontHeight(213));
        g.flush();g.pose().pushPose();g.pose().translate(nativeSlot<0?0:-leftPos,nativeSlot<0?0:-topPos,nativeSlot<0?420:320);
        g.drawString(face,text,(float)at.x(),(float)at.y(),Jx3UiSkin.textColor(213,"",0xFFFFFFFF),false);
        g.flush();g.pose().popPose();bagCounterPaints.add(new BagCounterPaint(group,text,box,at,213,nativeSlot));
    }

    private void drawGroupImage(GuiGraphics g,String section,Jx3ControlLayout.Box box){
        Jx3OriginalImage.draw(g,"backpack/"+section.toLowerCase(Locale.ROOT),controls.number(section,"ImageType",0),
                controls.number(section,"Alpha",255),(float)box.x(),(float)box.y(),(float)box.width(),(float)box.height(),.5f);
    }
    protected boolean matchesFilter(ItemStack item,String query,int categoryId,int subcategoryId,int extraFilter) {
        if (item.isEmpty()) return query.isBlank() && categoryId==0 && extraFilter==0;
        boolean equipment = item.getItem() instanceof Equipable || item.getItem() instanceof TieredItem;
        boolean food = item.isEdible() || item.getItem() instanceof PotionItem;
        food=food||item.getUseAnimation()==net.minecraft.world.item.UseAnim.EAT||item.getUseAnimation()==net.minecraft.world.item.UseAnim.DRINK;
        int kind=equipment?2:food?5:6,sub=equipment?(item.getItem() instanceof net.minecraft.world.item.ArmorItem?2:1):food?1:
                item.getItem() instanceof net.minecraft.world.item.BookItem||item.getItem() instanceof net.minecraft.world.item.EnchantedBookItem?4:item.isStackable()?3:5;
        if(item.hasTag()&&item.getTag().contains("MirrorMoonJx3Class",net.minecraft.nbt.Tag.TAG_INT)) {
            kind=item.getTag().getInt("MirrorMoonJx3Class");sub=item.getTag().getInt("MirrorMoonJx3SubClass");
        }
        var nativeEquipment=com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgNativeEquipment.definition(item);
        var nativeStone=com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgNativeStone.materialDefinition(item);
        if(nativeEquipment!=null){kind=2;sub=switch(nativeEquipment.table()){case 6->1;case 7->2;case 8->3;default->4;};}
        if(nativeStone!=null&&(nativeStone.refinable()||nativeStone.genre()==11)){kind=6;sub=2;}
        if(item.getItem() instanceof com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgRecipeBookItem){kind=6;sub=4;}
        boolean bound=nativeStone!=null?nativeStone.binding()==3:item.hasTag()&&item.getTag().getBoolean("MirrorMoonJx3Bound");
        String text = com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3BagSearch.normalize(query);
        boolean extra=extraFilter==0||extraFilter==1&&!bound
                ||extraFilter==2&&item.hasTag()&&item.getTag().getInt("MirrorMoonJx3ExistType")>=1&&item.getTag().getInt("MirrorMoonJx3ExistType")<=4
                ||extraFilter==3&&Jx3RecentBagItems.contains(item);
        return extra&&(categoryId==0||categoryId==kind&&(subcategoryId==0||subcategoryId==sub)) && (text.isBlank()
                ||item.getTooltipLines(minecraft.player,net.minecraft.world.item.TooltipFlag.Default.NORMAL).stream().anyMatch(line->com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3BagSearch.normalize(line.getString()).contains(text))
                ||net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(item.getItem()).toString().contains(text));
    }

    @Override protected void renderBg(GuiGraphics graphics, float partial, int mx, int my) {
        if(!backpackVisible())return;
        for(String section:List.of("Image_HBg","Image_Bg_Title","Image_TextureL","Image_TextureR","Image_HBg_Ornament",
                "Image_Search","Image_SearchIcon","Image_Line","Image_Line_1")) {
            var r=textLayout.rectangle(section,0,0);
            var image=new Jx3ControlLayout.Box(leftPos+r.x()*.5,topPos+r.y()*.5,r.width()*.5,r.height()*.5);
            drawSourceImage(graphics,"backpack/"+section.toLowerCase(Locale.ROOT),section,image);
            controlPaints.put(section,new ControlPaint(section,"","","normal",-1,image,image,null));
        }
        int total=capacities.stream().mapToInt(Integer::intValue).sum();
        long used=bagSlots.stream().filter(slot->!slot.getItem().isEmpty()).count();
        String caption="背包("+used+"/"+total+")";
        Jx3OriginalText.draw(graphics,textLayout,"Text_Title",caption,leftPos,topPos,0xFFE1EDEE);
        Jx3UiSkin.drawState(graphics,"backpack/btn_drag",resizing?"pressed":"normal",leftPos+imageWidth-8,topPos+imageHeight-8,8,8);
        var clip=bagClipBounds();bagGroupPaints.clear();
        Jx3GuiGraphics.localScissor(graphics,(float)clip.x(),(float)clip.y(),(float)(clip.x()+clip.width()),(float)(clip.y()+clip.height()));
        for(var group:groupLayout.groups()) {
            int index=group.bag();var parts=groupParts(group);String suffix=Integer.toString(index+1);
            boolean open=HudSettings.get().backpackOpen.get(index);
            drawGroupImage(graphics,"Image_BgB"+suffix,parts.background());drawGroupImage(graphics,"Image_Bg"+suffix+"_1",parts.header());
            String name=index==0?Jx3UiSkin.originalText("BAG1","行囊"):equippedBags.size()>=index?equippedBags.get(index-1).getItem().getHoverName().getString():"包裹";
            String text=name+"("+usedInBag(index)+"/"+capacities.get(index)+")";var at=parts.caption();
            Jx3OriginalText.drawBox(graphics,controls,"Text_Bag"+suffix,text,(float)at.x(),(float)at.y(),(float)at.width(),(float)at.height(),0xFFE4EBEC);
            boolean hovered=clip.contains(boxMouseX,boxMouseY)&&(parts.headerHit().contains(boxMouseX,boxMouseY)||parts.arrow().contains(boxMouseX,boxMouseY));
            syncSizingSession();
            String arrowState=open?"open":miniBagUnlocked?"closed":"unavailable";
            var arrow=parts.arrow();Jx3OriginalImage.draw(graphics,"backpack/group_"+arrowState+(hovered?"_hover":""),0,255,
                    (float)arrow.x(),(float)arrow.y(),(float)arrow.width(),(float)arrow.height(),.5f);
            bagGroupPaints.add(new BagGroupPaint(index,text,open,hovered,parts));
        }
        for(var bg:bagBackgrounds)drawGroupImage(graphics,"Image_Bg",bg.offset(leftPos,topPos));
        graphics.disableScissor();
        int bagX=leftPos+n("Handle_BagList","Left",8),bagY=topPos+n("Handle_BagList","Top",80);
        Jx3UiSkin.draw(graphics,"backpack/image_bagbox1",bagX,bagY,22,22);
        Jx3UiSkin.draw(graphics,"backpack/bag_icon_base",bagX+1,bagY+1,20,20);
        renderBaseBagStates(graphics,-2,bagX,bagY);
        for(int group=0;group<equippedBags.size();group++) {
            var slot=equippedBags.get(group);
            if(slot.x<-9000||slot.y<-9000)continue;
            Jx3UiSkin.draw(graphics,"backpack/image_bagbox"+(group+2),leftPos+slot.x-3,topPos+slot.y-3,22,22);
        }
        bagCounterPaints.clear();if(compact())drawBagCounter(graphics,0,-1);
        if(locking) {
            Jx3UiSkin.draw(graphics,"backpack/image_lockeditbg",leftPos+gridX,topPos+footerY-42,imageWidth-gridX-8,37);
            graphics.drawString(font,"选择格子锁定",leftPos+gridX+7,topPos+footerY-37,0xFFE4EBEC,false);
            graphics.drawString(font,"已选择："+lockDraft.size(),leftPos+gridX+7,topPos+footerY-20,0xFFE4EBEC,false);
        }
    }

    @Override protected void renderLabels(GuiGraphics graphics, int mx, int my) {}
    @Override protected void renderTooltip(GuiGraphics graphics,int mx,int my){
        if(!slotStatesBlocked()&&!floatingBagOverlayAt(mx,my))super.renderTooltip(graphics,mx,my);
    }

    @Override protected boolean isHovering(int x,int y,int width,int height,double mouseX,double mouseY) {
        if(width==16&&height==16){
            if(renderingOriginalSlots){mouseX=boxMouseX;mouseY=boxMouseY;}
            return originalHoverBounds(x,y).contains(mouseX-leftPos,mouseY-topPos);
        }
        return super.isHovering(x,y,width,height,mouseX,mouseY);
    }

    @Override protected void renderContents(GuiGraphics graphics, int mx, int my, float partial) {
        bagCellPoses.clear();
        var window=minecraft.getWindow();
        boxMouseX=viewport.local(minecraft.mouseHandler.xpos()*window.getGuiScaledWidth()/window.getScreenWidth());
        boxMouseY=viewport.local(minecraft.mouseHandler.ypos()*window.getGuiScaledHeight()/window.getScreenHeight());
        if(Jx3DesktopScreen.background())boxMouseX=boxMouseY=-10000;
        boxPaints.clear();nativeHoverFills=0;nativeDistributionFills=0;
        if(quantity!=null&&!quantityValid())closeQuantity();
        if(reader!=null&&!readerValid())closeReader();
        if(itemPopup&&!itemMenuValid())closeItemMenu();
        if (menu instanceof com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgBagMenu bag && !capacities.equals(bag.capacities())) {
            capacities = bag.capacities(); bagSlots.clear();
            for (int group = 0; group < capacities.size(); group++) for (int cell = 0; cell < capacities.get(group); cell++)
                bagSlots.add(menu.slots.get(com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgBagStorage.address(group, cell)));
            arrangeSlots();
        }
        Jx3RecentBagItems.observe(minecraft.player,bagSlots.stream().map(Slot::getItem).toList(),menu.getCarried(),equippedBags.stream().map(Slot::getItem).toList());
        renderingOriginalSlots=true;
        try{super.renderContents(graphics, mx, my, partial);}
        finally{renderingOriginalSlots=false;}
        var locked = locking?lockDraft:locks();
        graphics.flush();graphics.pose().pushPose();graphics.pose().translate(0,0,350);
        var clip=bagClipBounds();Jx3GuiGraphics.localScissor(graphics,(float)clip.x(),(float)clip.y(),(float)(clip.x()+clip.width()),(float)(clip.y()+clip.height()));
        for (var slot : visibleSlots) {
            if(slot.x<-9000||slot.y<-9000)continue;
            var box=bagCells.get(slot.index).offset(leftPos,topPos);
            graphics.pose().pushPose();graphics.pose().translate(box.x(),box.y(),0);
            if (!slot.getItem().isEmpty()&&!matches(slot.getItem())) graphics.fill(0,0,20,20,0xEF081015);
            if (locked.contains(slot.getContainerSlot())) {
                Jx3UiSkin.draw(graphics, "backpack/image_sortlock_son",1,1,18,18);
            }
            graphics.flush();graphics.pose().popPose();
        }
        graphics.disableScissor();
        graphics.flush();graphics.pose().popPose();
        long copper = RpgClient.state.has("copper") ? RpgClient.state.get("copper").getAsLong() : 0;
        if(backpackVisible())drawMoney(graphics, copper);
        renderTooltip(graphics, mx, my);
        if(exteriorPreview!=null)exteriorPreview.render(graphics,mx,my,partial);
        renderPopup(graphics,mx,my);
        if(quantity!=null)quantity.render(graphics,mx,my,partial);
        if(confirmation!=null)confirmation.render(graphics,mx,my,partial);
        if(reader!=null)reader.render(graphics,mx,my,partial);
        if(catalog!=null)catalog.render(graphics,mx,my,partial);
    }

    protected void drawMoney(GuiGraphics graphics, long copper) {
        var moneyFont=Jx3UiSkin.font(0);
        String[] icons=copper>=100000000?new String[]{"brick","gold","silver","copper"}:new String[]{"gold","silver","copper"};
        long[] amounts=copper>=100000000?new long[]{copper/100000000,copper/10000%10000,copper/100%100,copper%100}:new long[]{copper/10000,copper/100%100,copper%100};
        int total=0;
        for(long amount:amounts) total+=moneyFont.width(Long.toString(amount))+12;
        var line=textLayout.rectangle("Handle_M",0,0);
        float y=topPos+line.y()*.5f+(line.height()*.5f-Jx3UiSkin.fontHeight(0))/2f;
        int x=Math.round(leftPos+(line.x()+line.width())*.5f)-total;
        for(int i=0;i<amounts.length;i++) {
            String number=Long.toString(amounts[i]);
            graphics.drawString(moneyFont,number,x,y,0xFFD8DFCB,false);x+=moneyFont.width(number);
            Jx3UiSkin.draw(graphics,"currency/"+icons[i],x,Math.round(y-1),10,10);x+=12;
        }
        String coins=Long.toString(RpgClient.state.has("coin")?RpgClient.state.get("coin").getAsLong():0);
        Jx3OriginalText.draw(graphics,textLayout,"Text_Coin",coins,leftPos,topPos,0xFFD8DFCB);
        var coin=textLayout.rectangle("Image_Coin",0,0).scaled(.5);
        Jx3UiSkin.draw(graphics,"backpack/image_coin",leftPos+coin.x(),topPos+coin.y(),coin.width(),coin.height());
    }

    int desktopBagAddress(double x,double y){
        if(bagInteractionMode()||bagModalOpen())return -1;x=viewport.local(x);y=viewport.local(y);
        for(var slot:visibleSlots)if(slot.isActive()&&x>=leftPos+slot.x&&x<leftPos+slot.x+16&&y>=topPos+slot.y&&y<topPos+slot.y+16)return slot.index;
        return -1;
    }
    @Override protected void slotClicked(Slot slot, int id, int button, ClickType type) {
        if(slot!=null&&visibleSlots.contains(slot)&&!bagInteractionMode()&&minecraft.screen instanceof Jx3DesktopScreen<?> desktop)desktop.noteRefiningBagSlot(slot,id,button,type);
        if(slot!=null&&visibleSlots.contains(slot)&&!bagInteractionMode()&&minecraft.screen instanceof Jx3DesktopScreen<?> desktop
                &&desktop.shopBagAction(slot,id,button,type))return;
        if(slot!=null&&visibleSlots.contains(slot)&&!bagInteractionMode()&&button==1&&type==ClickType.PICKUP&&menu.getCarried().isEmpty()
                &&minecraft.screen instanceof Jx3DesktopScreen<?> desktop&&(desktop.window(com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgDesktopMenu.BANK)!=null||desktop.window(com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgDesktopMenu.STORAGE)!=null)){
            minecraft.gameMode.handleInventoryMouseClick(menu.containerId,id,0,ClickType.QUICK_MOVE,minecraft.player);return;
        }
        // AbstractContainerScreen translates Shift + either mouse button into
        // QUICK_MOVE. The original bag uses Shift + left to split, rather than
        // the Minecraft quick-transfer/equip operation.
        if(slot!=null&&visibleSlots.contains(slot)&&type==ClickType.QUICK_MOVE){
            if(locking){if(button==0){int index=slot.getContainerSlot();if(!lockDraft.remove(index))lockDraft.add(index);}}
            else if(button==0)openSplit(slot,slot.getContainerSlot());
            else if(button==1)openItemMenu(slot);
            return;
        }
        if(locking&&slot!=null&&equippedBags.contains(slot))return;
        if(slot!=null&&equippedBags.contains(slot)&&type==ClickType.PICKUP&&button==0&&menu.getCarried().isEmpty()) {
            int group=equippedBags.indexOf(slot)+1;
            if(slot.hasItem())toggleGroup(group);
            return;
        }
        if(slot!=null&&equippedBags.contains(slot)&&type==ClickType.PICKUP&&!menu.getCarried().isEmpty()
                &&com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgBagStorage.bagCapacity(menu.getCarried())==0) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId,BAG_GROUP+1+equippedBags.indexOf(slot));return;
        }
        if(slot==null&&id==-999&&type==ClickType.PICKUP&&!menu.getCarried().isEmpty()&&Jx3UiSkin.layout("exit")!=null){
            var snapshot=menu.getCarried().copy();int fingerprint=snapshot.save(new net.minecraft.nbt.CompoundTag()).hashCode();
            confirmation=new Jx3ConfirmDialog("确定销毁 "+snapshot.getHoverName().getString()+" ×"+snapshot.getCount()+"？",width,height,
                    ()->{send("destroy",fingerprint);confirmation=null;},()->confirmation=null);
            return;
        }
        if (slot != null && locking && visibleSlots.contains(slot) && type == ClickType.PICKUP) {
            if(button!=0)return;
            int index=slot.getContainerSlot();if(!lockDraft.remove(index))lockDraft.add(index);return;
        }
        if(slot!=null&&visibleSlots.contains(slot)&&destroying&&type==ClickType.PICKUP&&slot.hasItem()&&menu.getCarried().isEmpty()) {
            int index=slot.getContainerSlot();var snapshot=slot.getItem().copy();
            confirmation=new Jx3ConfirmDialog("确定销毁 "+snapshot.getHoverName().getString()+" ×"+snapshot.getCount()+"？",width,height,
                    ()->{send("d"+snapshot.save(new net.minecraft.nbt.CompoundTag()).hashCode(),index);confirmation=null;},()->confirmation=null);
            return;
        }
        if(slot!=null&&visibleSlots.contains(slot)&&!splitting&&button==1&&type==ClickType.PICKUP&&menu.getCarried().isEmpty()){
            if(slot.hasItem())send("use",slot.getContainerSlot());
            return;
        }
        if(slot!=null&&visibleSlots.contains(slot)&&splitting&&type==ClickType.PICKUP&&menu.getCarried().isEmpty()){
            openSplit(slot,slot.getContainerSlot());
            return;
        }
        if(slot!=null&&visibleSlots.contains(slot)&&type==ClickType.PICKUP&&menu.getCarried().isEmpty())shortcutSource=slot.getContainerSlot();
        super.slotClicked(slot, id, splitting && type == ClickType.PICKUP && menu.getCarried().isEmpty() ? 1 : button, type);
    }
    private boolean itemMenuValid(){return itemMenuSlot!=null&&visibleSlots.contains(itemMenuSlot)&&itemMenuSlot.isActive()
            &&menu.getCarried().isEmpty()&&itemMenuSlot.getItem().save(new net.minecraft.nbt.CompoundTag()).hashCode()==itemMenuFingerprint;}
    private void closeItemMenu(){itemPopup=false;itemMenuSlot=null;popup=null;}
    private void openItemMenu(Slot source){
        if(!source.isActive()||!source.hasItem()||!menu.getCarried().isEmpty()||bagInteractionMode())return;
        Jx3Tooltip.dismiss();search.setFocused(false);setFocused(null);filterPopup=toolPopup=false;
        itemMenuSlot=source;itemMenuAddress=source.getContainerSlot();itemMenuFingerprint=source.getItem().save(new net.minecraft.nbt.CompoundTag()).hashCode();
        var entries=new java.util.ArrayList<Jx3PopupMenu.Entry>();
        entries.add(Jx3PopupMenu.Entry.item(Jx3UiSkin.originalText("USE",""),true,()->{
            if(itemMenuValid())RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.InventoryContextUse(menu.containerId,itemMenuAddress,itemMenuFingerprint));closeItemMenu();
        }));
        if(Jx3UiSkin.layout("exterior_view")!=null&&Jx3ExteriorPreview.position(source.getItem())!=null)
            entries.add(Jx3PopupMenu.Entry.item(Jx3UiSkin.originalText("EQUIP_VIEW",""),true,()->{
                if(!itemMenuValid()){closeItemMenu();return;}var item=itemMenuSlot.getItem().copy();closeItemMenu();
                if(exteriorPreview==null)exteriorPreview=new Jx3ExteriorPreview(item,width,height,()->exteriorPreview=null);else exteriorPreview.preview(item);
            }));
        var window=minecraft.getWindow();itemPopup=true;
        popup=Jx3PopupMenu.rich(entries,(int)viewport.local(minecraft.mouseHandler.xpos()*window.getGuiScaledWidth()/window.getScreenWidth()),
                (int)viewport.local(minecraft.mouseHandler.ypos()*window.getGuiScaledHeight()/window.getScreenHeight()),width,height);
    }
    Jx3Layout.Rect itemMenuHit(String label){if(!itemPopup)return null;var r=popup.rowHit(label);return r==null?null:new Jx3Layout.Rect((int)screenCoordinate(r.x()),(int)screenCoordinate(r.y()),(int)screenCoordinate(r.width()),(int)screenCoordinate(r.height()));}
    Jx3ExteriorPreview exteriorPreview(){return exteriorPreview;}
    protected final void openSplit(Slot slot,int address){
        if(!menu.getCarried().isEmpty()||!slot.isActive()||!slot.mayPickup(minecraft.player)
                ||slot.getItem().getCount()<=1||Jx3UiSkin.layout("quantity")==null)return;
        quantitySource=address;quantitySlot=slot;quantityFingerprint=slot.getItem().save(new net.minecraft.nbt.CompoundTag()).hashCode();
        Jx3Tooltip.dismiss();
        search.setFocused(false);setFocused(null);
        quantity=new Jx3NumberDialog(Math.min(999999,slot.getItem().getCount()-1),width,height,
                amount->{if(quantityValid())RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.InventorySplit(menu.containerId,quantitySource,amount,quantityFingerprint));closeQuantity();},this::closeQuantity);
    }
    private boolean quantityValid(){return quantitySource>=0&&quantitySlot!=null&&menu.slots.contains(quantitySlot)&&quantitySlot.isActive()
            &&menu.getCarried().isEmpty()&&quantitySlot.getItem().save(new net.minecraft.nbt.CompoundTag()).hashCode()==quantityFingerprint;}
    private void closeQuantity(){quantity=null;quantitySource=-1;quantitySlot=null;}

    /** Called only after the server resolved and broadcast the actual source book. */
    void openBook(int containerId,int source,int fingerprint) {
        if(containerId!=menu.containerId||quantity!=null||confirmation!=null
                ||bagInteractionMode()||!menu.getCarried().isEmpty()||Jx3UiSkin.layout("reader")==null)return;
        // The packet uses a container address, which differs from a Slot's
        // menu index in a legacy InventoryMenu.
        var slot=bagSlots.stream().filter(s->s.getContainerSlot()==source).findFirst().orElse(null);
        if(slot==null)return;var item=slot.getItem();
        if(!(item.getItem() instanceof net.minecraft.world.item.WrittenBookItem)
                ||item.save(new net.minecraft.nbt.CompoundTag()).hashCode()!=fingerprint)return;
        readerSlot=slot;readerFingerprint=fingerprint;search.setFocused(false);filterPopup=false;toolPopup=false;
        reader=new Jx3BookReaderDialog(item.getHoverName().getString(),
                net.minecraft.client.gui.screens.inventory.BookViewScreen.BookAccess.fromItem(item),width,height,
                this::closeReader,this::handleComponentClicked);
    }
    private boolean readerValid(){return readerSlot!=null&&bagSlots.contains(readerSlot)&&menu.getCarried().isEmpty()
            &&readerSlot.getItem().save(new net.minecraft.nbt.CompoundTag()).hashCode()==readerFingerprint;}
    private void closeReader(){reader=null;readerSlot=null;}
    Jx3BookReaderDialog bookReader(){return reader;}

    boolean desktopModal(){return catalog!=null||reader!=null||confirmation!=null||quantity!=null||filterPopup||toolPopup||itemPopup;}
    boolean desktopContains(double x,double y){
        x=viewport.local(x);y=viewport.local(y);
        return catalog!=null||reader!=null||confirmation!=null||quantity!=null||filterPopup||toolPopup||itemPopup
                ||exteriorPreview!=null&&exteriorPreview.contains(x,y)||x>=leftPos&&x<leftPos+imageWidth&&y>=topPos&&y<topPos+imageHeight;
    }
    @Override public boolean keyPressed(int key, int scan, int modifiers) {
        if(itemPopup&&key==org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE){closeItemMenu();return true;}
        if(catalog!=null)return catalog.key(key,scan,modifiers);
        if(reader!=null)return reader.key(key);
        if(confirmation!=null)return confirmation.key(key);
        if(quantity!=null)return quantity.key(key,scan,modifiers);
        if(exteriorPreview!=null&&!filterPopup&&!toolPopup&&exteriorPreview.key(key))return true;
        if(key==org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE&&(filterPopup||toolPopup||destroying||locking||splitting)) {
            filterPopup=false;toolPopup=false;destroying=false;locking=false;splitting=false;lockDraft=null;rebuildControls();return true;
        }
        if (children().stream().noneMatch(widget->widget instanceof EditBox edit&&edit.isFocused())
                && com.ultimate_kevin.mirror_moon_engine.ClientInit.backpack.matches(key,scan)) { onClose(); return true; }
        if (search.isFocused() && key != org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE && key != org.lwjgl.glfw.GLFW.GLFW_KEY_TAB) {
            if (key == org.lwjgl.glfw.GLFW.GLFW_KEY_ENTER) search.setFocused(false);
            else search.keyPressed(key, scan, modifiers);
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }
    @Override protected boolean checkHotbarKeyPressed(int key,int scan) {
        return !(menu instanceof com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgBagMenu) && super.checkHotbarKeyPressed(key,scan);
    }

    @Override protected boolean clickContents(double x, double y, int button) {
        if(!backpackVisible()&&!bagModalOpen())return clickNativeContents(x,y,button);
        if(itemPopup){if(!popup.click(x,y,button))closeItemMenu();modalRelease=true;return true;}
        if(catalog!=null){var opened=catalog;opened.click(x,y,button);
            if(!opened.contains(x,y)&&super.cameraBackground(viewport.pixel(x),viewport.pixel(y),button))return false;
            modalRelease=true;return true;}
        if(reader!=null){reader.click(x,y,button);modalRelease=true;return true;}
        if(confirmation!=null){confirmation.click(x,y,button);modalRelease=true;return true;}
        if(quantity!=null){quantity.clicked(x,y,button);modalRelease=true;return true;}
        if(exteriorPreview!=null&&!filterPopup&&!toolPopup&&exteriorPreview.click(x,y,button)){modalRelease=true;return true;}
        if (search.isMouseOver(x, y)) {
            boolean accepted = search.mouseClicked(x, y, button);
            if (accepted) { setFocused(search); setDragging(button == 0); }
            return accepted;
        }
        search.setFocused(false);
        if (getFocused() == search) setFocused(null);
        if(filterPopup||toolPopup) {
            int index=popup.itemAt(x,y);
            if(button==0&&index>=0) {
                if(filterPopup)extraFilter=index+1;
                else if(index==0){destroying=true;locking=false;splitting=false;lockDraft=null;}
                else if(index==1)send("sort",-1);
                else if(index==2){splitting=true;locking=false;destroying=false;lockDraft=null;}
                else send("stack",-1);
            }
            filterPopup=false;toolPopup=false;popup=null;modalRelease=true;rebuildControls();return true;
        }
        int baseX=leftPos+n("Handle_BagList","Left",8),baseY=topPos+n("Handle_BagList","Top",80);
        if(button==0&&x>=baseX&&x<baseX+22&&y>=baseY&&y<baseY+22) {
            pressOriginalBox(-2);
            if(!menu.getCarried().isEmpty()&&menu instanceof com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgBagMenu)minecraft.gameMode.handleInventoryButtonClick(menu.containerId,BAG_GROUP);
            else toggleGroup(0);
            return true;
        }
        if (button == 0 && menu.getCarried().isEmpty() && children().stream().noneMatch(widget -> widget.isMouseOver(x, y))
                && x >= leftPos && x < leftPos + imageWidth && y >= topPos && y < topPos + 17) {
            dragging = true; dragX = x - leftPos; dragY = y - topPos; return true;
        }
        if(button==0&&menu.getCarried().isEmpty()) {
            if(x>=leftPos+imageWidth-10&&x<leftPos+imageWidth&&y>=topPos+imageHeight-10&&y<topPos+imageHeight){restoreSize=null;resizing=true;return true;}
            if(!compact()&&bagClipBounds().contains(x,y)) {
                for(var header:groupLayout.groups()) {
                    var parts=groupParts(header);
                    if(parts.headerHit().contains(x,y)||parts.arrow().contains(x,y)) {
                        toggleGroup(header.bag());return true;
                    }
                }
            }
        }
        // Original OnItemLButtonDBClick delegates OnItemLButtonClick; using equipment is
        // the separate DoItemRButtonClick -> OnUseItem flow. Disable native collect-all.
        return clickNativeContents(x,y,button);
    }

    public boolean textInputActive() { return search != null && search.isFocused() || quantity != null || catalog!=null&&catalog.typing(); }
    @Override boolean cameraBackground(double x,double y,int button) {
        return (catalog==null||!catalog.contains(viewport.local(x),viewport.local(y)))&&reader==null&&confirmation==null&&quantity==null&&!filterPopup&&!toolPopup&&!dragging&&!resizing
                && !itemPopup && (exteriorPreview==null||!exteriorPreview.contains(viewport.local(x),viewport.local(y)))
                &&super.cameraBackground(x,y,button);
    }
    Jx3Layout.Rect searchHit() { return new Jx3Layout.Rect(viewport.pixel(search.getX()),viewport.pixel(search.getY()),viewport.pixel(search.getWidth()),viewport.pixel(search.getHeight())); }
    String searchText() { return search.getValue(); }
    void selectSearchAll(){search.setCursorPosition(0);search.setHighlightPos(search.getValue().length());}
    int searchDisplayPosition(){return ((com.ultimate_kevin.mirror_moon_engine.mixin.EditBoxSelectionAccessor)(Object)search).mirrorMoon$displayPos();}
    protected final boolean clickNativeContents(double x,double y,int button) {
        if(button==0&&!slotStatesBlocked()&&children().stream().noneMatch(w->w.isMouseOver(x,y))){
            pressedBox=-1;
            for(var slot:menu.slots)if(slot.isActive()&&slot.x>-9000&&slot.y>-9000&&originalHoverBounds(slot.x,slot.y).contains(x-leftPos,y-topPos)){pressedBox=slot.index;break;}
        }
        ((ContainerInputAccessor) (Object) this).mirrorMoon$setLastClickTime(0);
        return super.clickContents(x, y, button);
    }
    private void toggleGroup(int group) {
        syncSizingSession();if(!miniBagUnlocked)return;
        var open=HudSettings.get().backpackOpen;open.set(group,!open.get(group));restoreSize=null;arrangeSlots();
        if(!open.get(group))applySourceSize(Jx3BackpackFit.correct(controls,sourceSize(),compact(),capacities,openGroups()));
        else HudSettings.save();
    }

    @Override protected boolean dragContents(double x, double y, int button, double dx, double dy) {
        if(itemPopup)return true;
        if(catalog!=null||reader!=null)return true;
        if(confirmation!=null)return true;
        if(quantity!=null)return true;
        if(filterPopup||toolPopup)return true;
        if(exteriorPreview!=null&&exteriorPreview.drag(x,y,button,dx,dy))return true;
        if(resizing){resizeBag((int)Math.round(x-leftPos),(int)Math.round(y-topPos));return true;}
        if (!dragging) return super.dragContents(x, y, button, dx, dy);
        leftPos = (int) Math.max(0, Math.min(Math.max(0, width - imageWidth), x - dragX));
        topPos = (int) Math.max(0, Math.min(Math.max(0, height - imageHeight), y - dragY));
        rebuildControls();
        return true;
    }

    @Override protected boolean releaseContents(double x, double y, int button) {
        if(maxButton!=null&&maxButton.mouseReleased(x,y,button))return true;
        if(exteriorPreview!=null)exteriorPreview.release(x,y,button);
        if(modalRelease){modalRelease=false;if(exteriorPreview!=null)exteriorPreview.release(x,y,button);if(confirmation!=null)confirmation.release(x,y,button);if(quantity!=null)quantity.released(x,y,button);if(reader!=null)reader.release(x,y,button);return true;}
        if(catalog!=null)return true;
        if(reader!=null){reader.release(x,y,button);return true;}
        if(confirmation!=null){confirmation.release(x,y,button);return true;}
        if(quantity!=null){quantity.released(x,y,button);return true;}
        if(resizing){resizing=false;HudSettings.get().backpackWidth=imageWidth*2;HudSettings.get().backpackHeight=imageHeight*2;savePosition();return true;}
        if (dragging) {dragging=false;savePosition();return true;}
        if(button==0&&shortcutSource>=0&&!menu.getCarried().isEmpty()) {
            int target=Jx3Hud.slotAtDesign(HudSettings.get(),x,y,width,height);
            if(target>=0){
                if(Jx3ActionBars.acceptsDrop(target,hasShiftDown()))send("bind:"+target,shortcutSource);
                else RpgClient.notify("快捷栏已锁定，按住 Shift 可更改",false);
                return true;
            }
        }
        return super.releaseContents(x, y, button);
    }

    @Override public boolean charTyped(char value,int modifiers){return catalog!=null?catalog.typed(value,modifiers):reader!=null||confirmation!=null|| (quantity!=null?quantity.typed(value,modifiers):super.charTyped(value,modifiers));}
    @Override protected boolean scrollContents(double x,double y,double amount){if(catalog!=null){catalog.scroll(amount);return true;}if(reader!=null||confirmation!=null||quantity!=null||filterPopup||toolPopup||itemPopup)return true;if(exteriorPreview!=null&&exteriorPreview.scroll(x,y,amount))return true;if(x>=leftPos&&x<leftPos+imageWidth&&y>=topPos+gridY&&y<topPos+footerY){scrollBag((int)Math.round(-amount*unit(step)));return true;}return super.scrollContents(x,y,amount);}

    @Override public void removed() {
        closeItemMenu();exteriorPreview=null;
        for (int i = 0; i < savedSlots.length; i++) {
            var coordinates = (InventorySlotAccessor) menu.slots.get(i);
            coordinates.mirrorMoon$setX(savedSlots[i][0]);
            coordinates.mirrorMoon$setY(savedSlots[i][1]);
        }
        super.removed();
    }

}
