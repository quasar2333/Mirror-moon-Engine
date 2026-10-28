package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.mixin.InventorySlotAccessor;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3BagFilters;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3BankLayout;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgContainerMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.lwjgl.glfw.GLFW;

/** BigBankPanel controls for native storage; the shared desktop owns the independent backpack. */
public final class Jx3ContainerScreen extends Jx3BackpackScreen<RpgContainerMenu> {
    private final Jx3Layout bank;
    private Jx3Layout bankLayout;
    private final Component storageTitle;
    private int bankLeft, bankTop, bankWidth, bankHeight, bankScroll, gridTop=56, category;
    private String query="";
    private EditBox bankSearch;
    private Jx3OriginalButton clearSearch;
    private boolean draggingBank;
    private double dragX,dragY;
    private final Map<Integer,Jx3ControlLayout.Box> cells=new LinkedHashMap<>();

    public Jx3ContainerScreen(RpgContainerMenu menu,Inventory inventory,Component title) {
        super(menu,inventory,title);bank=Jx3UiSkin.layout("bank");storageTitle=title;
        if(bank==null)throw new IllegalStateException("原仓库窗口资源尚未加载");
    }
    @Override Jx3Layout originalWindow(){return bank;}
    @Override protected boolean backpackVisible(){return !Jx3DesktopScreen.owns(this);}
    @Override boolean desktopContains(double x,double y){return desktopModal()||bankBounds().contains(viewport.local(x),viewport.local(y));}
    Jx3Layout.Rect desktopBounds(){return new Jx3Layout.Rect(viewport.pixel(bankLeft),viewport.pixel(bankTop),viewport.pixel(bankWidth),viewport.pixel(bankHeight));}
    private Jx3Layout.Rect bankBounds(){return new Jx3Layout.Rect(bankLeft,bankTop,bankWidth,bankHeight);}
    @Override public boolean textInputActive(){return bankSearch!=null&&bankSearch.isFocused()||super.textInputActive();}
    @Override protected boolean slotStatesBlocked(){return draggingBank||super.slotStatesBlocked();}
    @Override protected int maximumPanelWidth(){return backpackVisible()?Math.max(100,(width-12)/2):width;}
    @Override protected void initContents(){bankWidth=0;draggingBank=false;super.initContents();}

    private void positionBank() {
        if(bankWidth!=0)return;
        var settings=HudSettings.get();
        var size=Jx3BankLayout.place(width,height,Jx3BankLayout.NORMAL_MIN_WIDTH,Jx3BankLayout.MIN_HEIGHT,false,0,0);
        bankWidth=size.width();bankHeight=size.height();
        bankLeft=(int)Math.round(Math.max(0,width-bankWidth)*settings.storageX);
        bankTop=(int)Math.round(Math.max(0,height-bankHeight)*settings.storageY);
        if(backpackVisible())leftPos=Math.max(bankWidth+12,Math.min(leftPos,width-imageWidth));
    }
    @Override protected void rebuildControls() {
        positionBank();super.rebuildControls();
        bankLayout=Jx3BankControlLayout.resized(bank,bankWidth*2,bankHeight*2);
        var edit=bank.rectangle("Edit_Search",0,0).scaled(.5);
        bankSearch=new Jx3OriginalEditBox(bank,"Edit_Search",new Jx3Layout.Rect(bankLeft+edit.x(),bankTop+edit.y(),edit.width(),edit.height()),Component.literal("搜索储物物品"));
        bankSearch.setValue(query);query=bankSearch.getValue();
        bankSearch.setResponder(value->{query=value;if(clearSearch!=null)clearSearch.visible=!value.isBlank();});addRenderableWidget(bankSearch);
        clearSearch=control("Btn_ClearSearch","",()->bankSearch.setValue(""));clearSearch.visible=!query.isBlank();
        control("Btn_Close","",this::onClose);
        control("Btn_CU","整理",()->send(100));control("Btn_Stack","堆叠",()->send(101));
        var filters=new ArrayList<Jx3BagFilters.Filter>();filters.add(new Jx3BagFilters.Filter(0,0,"全部",40,40,-1));
        filters.addAll(Jx3UiSkin.bagFilters().stream().filter(f->f.subcategory()==0).toList());
        var profiles=new ArrayList<Jx3ControlLayout.Control>();int scheme=bank.number("Text_FilterMain","FontScheme",18);
        for(var filter:filters)profiles.add(Jx3ControlLayout.plainText(bank,"CheckBox_FilterMain","Text_FilterMain",
                Jx3UiSkin.font(scheme).getSplitter().stringWidth(filter.label())*2,Jx3UiSkin.fontHeight(scheme)*2));
        var origin=bank.rectangle("WndContainer_FilterMainList",0,0);
        var flow=Jx3ControlLayout.horizontal(Math.max(1,bankWidth*2-origin.x()-12),profiles.stream().map(Jx3ControlLayout.Control::bounds).toList());
        for(int i=0;i<filters.size();i++){
            var filter=filters.get(i);var at=flow.items().get(i);
            addRenderableWidget(Jx3OriginalButton.template(bank,"bank","CheckBox_FilterMain","Text_FilterMain",profiles.get(i),
                    (float)(bankLeft+(origin.x()+at.x())*.5),(float)(bankTop+(origin.y()+at.y())*.5),filter.label(),()->{category=filter.category();rebuildControls();}).selected(()->category==filter.category()));
        }
        gridTop=Math.max(56,(int)Math.ceil((origin.y()+flow.height())*.5)+14);
        control("Btn_Up",bankLeft+bankWidth-12,bankTop+gridTop,"",()->scroll(-23));
        control("Btn_Down",bankLeft+bankWidth-12,bankTop+bankHeight-26,"",()->scroll(23));
        arrangeBank();
    }
    private void send(int button){minecraft.gameMode.handleInventoryButtonClick(menu.containerId,button);}
    private Jx3OriginalButton control(String section,String text,Runnable action){
        var r=bankLayout.rectangle(section,0,0);return control(section,bankLeft+r.x()*.5f,bankTop+r.y()*.5f,text,action);
    }
    private Jx3OriginalButton control(String section,float x,float y,String text,Runnable action){
        String label="Text_"+section.substring(section.indexOf('_')+1);
        return addRenderableWidget(Jx3OriginalButton.template(bankLayout,"bank",section,bankLayout.contains(label)?label:null,x,y,text,action));
    }
    private void arrangeBank() {
        positionBank();cells.clear();
        int step=bank.number("Handle_Mode","Width",45),row=bank.number("Handle_Mode","Height",45);
        int columns=Math.max(1,(bankWidth-44)*2/step),height=Math.max(20,bankHeight-gridTop-26);
        double total=Math.ceil(menu.externalSlots()/(double)columns)*row*.5;
        bankScroll=Math.max(0,Math.min(bankScroll,(int)Math.ceil(Math.max(0,total-height))));
        for(int index=0;index<RpgContainerMenu.MAX_EXTERNAL;index++) {
            var slot=menu.slots.get(RpgContainerMenu.EXTERNAL+index);
            ((InventorySlotAccessor)slot).mirrorMoon$setX(-10000);((InventorySlotAccessor)slot).mirrorMoon$setY(-10000);
            double y=index/columns*row*.5-bankScroll;
            if(index>=menu.externalSlots()||!slot.isActive()||y<0||y+20>height)continue;
            var cell=new Jx3ControlLayout.Box(bankLeft-leftPos+32+index%columns*step*.5,bankTop-topPos+gridTop+y,20,20);
            ((InventorySlotAccessor)slot).mirrorMoon$setX((int)Math.floor(cell.x()+2));
            ((InventorySlotAccessor)slot).mirrorMoon$setY((int)Math.floor(cell.y()+2));cells.put(slot.index,cell);
        }
    }
    @Override protected void arrangeSlots(){super.arrangeSlots();if(bank!=null)arrangeBank();}
    @Override protected Jx3ControlLayout.Box originalSlotBounds(Slot slot){return cells.getOrDefault(slot.index,super.originalSlotBounds(slot));}
    @Override public float originalSlotShiftX(Slot slot){var box=cells.get(slot.index);return box==null?super.originalSlotShiftX(slot):(float)(box.x()+2-slot.x);}
    @Override public float originalSlotShiftY(Slot slot){var box=cells.get(slot.index);return box==null?super.originalSlotShiftY(slot):(float)(box.y()+2-slot.y);}
    @Override protected Jx3ControlLayout.Box originalHoverBounds(int x,int y){
        for(var entry:cells.entrySet()){var slot=menu.slots.get(entry.getKey());if(slot.x==x&&slot.y==y)return entry.getValue();}
        return super.originalHoverBounds(x,y);
    }
    private void image(GuiGraphics graphics,String section){
        String name="bank/"+section.toLowerCase(Locale.ROOT);var art=Jx3UiSkin.sprite(name);if(art==null)return;
        var r=bankLayout.rectangle(section,art.width,art.height);
        Jx3OriginalImage.draw(graphics,name,bankLayout.number(section,"ImageType",0),bankLayout.number(section,"Alpha",255),
                bankLeft+r.x()*.5f,bankTop+r.y()*.5f,r.width()*.5f,r.height()*.5f,.5f);
    }
    @Override protected void renderBg(GuiGraphics graphics,float partial,int mx,int my) {
        super.renderBg(graphics,partial,mx,my);arrangeBank();
        for(String section:List.of("Image_HBg","Image_Bg_Title","Image_TextureL","Image_TextureR","Image_HBg_Ornament","Image_Search","Image_SearchIcon","Image_Line"))image(graphics,section);
        int used=0;for(int index=0;index<menu.externalSlots();index++)if(!menu.slots.get(RpgContainerMenu.EXTERNAL+index).getItem().isEmpty())used++;
        String caption=storageTitle.getString()+"("+used+"/"+menu.externalSlots()+")";
        Jx3OriginalText.draw(graphics,bankLayout,"Text_Title",caption,bankLeft,bankTop,0xFFE1EDEE);
        for(var cell:cells.values())Jx3OriginalImage.draw(graphics,"bank/image_bg",0,255,
                (float)(leftPos+cell.x()),(float)(topPos+cell.y()),20,20,.5f);
    }
    @Override protected void renderContents(GuiGraphics graphics,int mx,int my,float partial) {
        super.renderContents(graphics,mx,my,partial);
        graphics.pose().pushPose();graphics.pose().translate(0,0,350);
        for(var entry:cells.entrySet())if(!matchesFilter(menu.slots.get(entry.getKey()).getItem(),query,category,0,0)){
            var cell=entry.getValue();graphics.pose().pushPose();graphics.pose().translate(leftPos+cell.x(),topPos+cell.y(),0);
            graphics.fill(0,0,20,20,0xEF081015);graphics.pose().popPose();
        }
        graphics.flush();graphics.pose().popPose();
    }
    @Override protected void slotClicked(Slot slot,int id,int button,ClickType type) {
        if(slot!=null&&id>=RpgContainerMenu.EXTERNAL&&id<RpgContainerMenu.EXTERNAL+RpgContainerMenu.MAX_EXTERNAL){
            if(type==ClickType.QUICK_MOVE){if(button==0&&(!bagInteractionMode()||splittingMode()))openSplit(slot,id);return;}
            if(splittingMode()&&type==ClickType.PICKUP){openSplit(slot,id);return;}
            if(bagInteractionMode())return;
            if(type==ClickType.PICKUP&&button==1&&menu.getCarried().isEmpty()){
                minecraft.gameMode.handleInventoryMouseClick(menu.containerId,id,0,ClickType.QUICK_MOVE,minecraft.player);return;
            }
            minecraft.gameMode.handleInventoryMouseClick(menu.containerId,id,button,type,minecraft.player);return;
        }
        super.slotClicked(slot,id,button,type);
    }
    @Override protected boolean clickContents(double x,double y,int button){
        if(bagModalOpen())return super.clickContents(x,y,button);
        if(bankSearch!=null&&bankSearch.isFocused()&&!bankSearch.isMouseOver(x,y))bankSearch.setFocused(false);
        if(button==0&&bankBounds().contains(x,y)&&y<bankTop+17&&menu.getCarried().isEmpty()
                &&children().stream().noneMatch(w->w.isMouseOver(x,y))){draggingBank=true;dragX=x-bankLeft;dragY=y-bankTop;return true;}
        return super.clickContents(x,y,button);
    }
    @Override protected boolean dragContents(double x,double y,int button,double dx,double dy){
        if(button==0&&draggingBank){bankLeft=Math.max(0,Math.min(width-bankWidth,(int)Math.round(x-dragX)));bankTop=Math.max(0,Math.min(height-bankHeight,(int)Math.round(y-dragY)));rebuildControls();return true;}
        return super.dragContents(x,y,button,dx,dy);
    }
    @Override protected boolean releaseContents(double x,double y,int button){
        if(button==0&&draggingBank){draggingBank=false;var settings=HudSettings.get();settings.storagePositioned=true;
            settings.storageX=bankLeft/(double)Math.max(1,width-bankWidth);settings.storageY=bankTop/(double)Math.max(1,height-bankHeight);HudSettings.save();return true;}
        return super.releaseContents(x,y,button);
    }
    @Override protected boolean hasClickedOutside(double x,double y,int left,int top,int button){
        if(bankBounds().contains(x,y))return false;return !backpackVisible()||super.hasClickedOutside(x,y,left,top,button);
    }
    private void scroll(int amount){bankScroll+=amount;arrangeBank();}
    @Override protected boolean scrollContents(double x,double y,double amount){
        if(bagModalOpen())return super.scrollContents(x,y,amount);
        if(bankBounds().contains(x,y)&&y>=bankTop+gridTop&&y<bankTop+bankHeight-26){scroll((int)Math.round(-amount*23));return true;}
        return super.scrollContents(x,y,amount);
    }
    @Override public boolean keyPressed(int key,int scan,int mods){
        if(!bagModalOpen()&&bankSearch!=null&&bankSearch.isFocused()&&key!=GLFW.GLFW_KEY_ESCAPE&&key!=GLFW.GLFW_KEY_TAB){
            if(key==GLFW.GLFW_KEY_ENTER)bankSearch.setFocused(false);else bankSearch.keyPressed(key,scan,mods);return true;}
        return super.keyPressed(key,scan,mods);
    }
    @Override boolean cameraBackground(double x,double y,int button){
        double localX=viewport.local(x),localY=viewport.local(y);
        return !draggingBank&&cells.values().stream().noneMatch(cell->cell.offset(leftPos,topPos).contains(localX,localY))&&super.cameraBackground(x,y,button);
    }
    EditBox bankSearch(){return bankSearch;}
    Jx3Layout.Rect headerHit(){return new Jx3Layout.Rect(viewport.pixel(bankLeft+bankWidth/2-12),viewport.pixel(bankTop+2),viewport.pixel(24),viewport.pixel(12));}
    Jx3Layout.Rect buttonHit(String text){var widget=children().stream().filter(w->w instanceof Jx3OriginalButton b&&b.getMessage().getString().equals(text)).map(w->(Jx3OriginalButton)w).findFirst().orElseThrow();return new Jx3Layout.Rect(viewport.pixel(widget.getX()),viewport.pixel(widget.getY()),viewport.pixel(widget.getWidth()),viewport.pixel(widget.getHeight()));}
}
