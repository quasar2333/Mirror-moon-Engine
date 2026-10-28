package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import static com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3MenuButtons.*;

import com.ultimate_kevin.mirror_moon_engine.mixin.InventorySlotAccessor;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3BagGeometry;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3BankExpansion;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3BankLayout;
import net.minecraft.client.gui.components.AbstractWidget;
import com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgBagStorage;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgBankMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.HashMap;
import java.util.HashSet;
import org.lwjgl.glfw.GLFW;

/** BigBankPanel's six groups; real player-owned bank and bag share one server menu. */
public final class Jx3PersonalBankScreen extends Jx3BackpackScreen<RpgBankMenu> {
    @Override Jx3Layout originalWindow(){return bank;}
    @Override protected boolean backpackVisible(){return !Jx3DesktopScreen.owns(this);}
    @Override boolean desktopModal(){return quantity!=null||purchase!=null||bankPopup!=null||super.desktopModal();}
    @Override boolean desktopContains(double x,double y){return desktopModal()||bankRect().contains(viewport.local(x),viewport.local(y));}
    Jx3Layout.Rect desktopBounds(){return new Jx3Layout.Rect(viewport.pixel(bankLeft),viewport.pixel(bankTop),viewport.pixel(bankWidth),viewport.pixel(bankHeight));}
    @Override public boolean textInputActive(){return quantity!=null||search!=null&&search.isFocused()||super.textInputActive();}
    @Override protected Jx3PopupMenu activePopup(){return bankPopup!=null?bankPopup:super.activePopup();}
    @Override protected boolean slotStatesBlocked(){return quantity!=null||purchase!=null||draggingBank||resizingBank||super.slotStatesBlocked();}
    @Override protected Jx3ControlLayout.Box originalSlotBounds(Slot slot){
        var cell=bankCells.get(slot.index);
        if(cell!=null&&slot.x>-9000&&slot.y>-9000)return cell;
        if(RpgBagStorage.isBagAddress(slot.index-RpgBankMenu.BANK))
            return new Jx3ControlLayout.Box(slot.x-3,slot.y-3,22,22);
        return super.originalSlotBounds(slot);
    }
    @Override public float originalSlotShiftX(Slot slot){
        var cell=bankCells.get(slot.index);return cell==null?super.originalSlotShiftX(slot):slot.x<-9000||slot.y<-9000?0:(float)(cell.x()+2-slot.x);
    }
    @Override public float originalSlotShiftY(Slot slot){
        var cell=bankCells.get(slot.index);return cell==null?super.originalSlotShiftY(slot):slot.x<-9000||slot.y<-9000?0:(float)(cell.y()+2-slot.y);
    }
    @Override public boolean originalSlotClip(GuiGraphics graphics,Slot slot){
        if(!bankCells.containsKey(slot.index))return super.originalSlotClip(graphics,slot);
        if(slot.x<-9000||slot.y<-9000)return false;
        var clip=bankContentClip();
        Jx3GuiGraphics.localScissor(graphics,(float)clip.x()-leftPos,(float)clip.y()-topPos,
                (float)(clip.x()+clip.width())-leftPos,(float)(clip.y()+clip.height())-topPos);return true;
    }
    private static long cellKey(int x,int y){return (long)x<<32|(y&0xffffffffL);}
    @Override protected Jx3ControlLayout.Box originalHoverBounds(int x,int y){
        var hit=bankHits.get(cellKey(x,y));return hit==null?super.originalHoverBounds(x,y):hit;
    }
    @Override public void recordOriginalSlotPose(GuiGraphics graphics,Slot slot){
        super.recordOriginalSlotPose(graphics,slot);
        var cell=bankCells.get(slot.index);if(cell==null||slot.x<-9000||slot.y<-9000)return;
        var pose=graphics.pose().last().pose();
        var at=pose.transformPosition(new org.joml.Vector3f(slot.x-2,slot.y-2,0));
        cellPoses.add(new CellPose(slot.index,cell.offset(leftPos,topPos),at.x/pose.m00(),at.y/pose.m11(),
                originalSlotShiftX(slot),originalSlotShiftY(slot),slot.getItem().getCount()));
    }
    @Override public void renderOriginalSlotOverText(GuiGraphics graphics,Slot slot){
        super.renderOriginalSlotOverText(graphics,slot);
        if(!compact||slot.x<-9000||slot.y<-9000||!RpgBagStorage.isBagAddress(slot.index-RpgBankMenu.BANK))return;
        int group=slot.index-RpgBankMenu.BANK-RpgBagStorage.BAG_SLOTS+1;
        if(group>=1&&group<=menu.purchased())drawBankCounter(graphics,group,slot.index);
    }
    @Override protected boolean backpackCounterCovered(Jx3ControlLayout.Box box){
        var front=bankRect();return bankFront&&box.x()<front.x()+front.width()&&box.x()+box.width()>front.x()
                &&box.y()<front.y()+front.height()&&box.y()+box.height()>front.y();
    }
    @Override protected boolean bagIconPosition(int x,int y){
        for(int i=RpgBankMenu.BANK+RpgBagStorage.BAG_SLOTS;i<RpgBankMenu.BANK+RpgBagStorage.EXTENDED_BASE;i++){
            var slot=menu.slots.get(i);if(slot.x==x&&slot.y==y)return true;
        }
        return super.bagIconPosition(x,y);
    }

    private final Jx3Layout bank;
    private Jx3Layout bankLayout;
    private final Map<String,ControlPaint> bankPaints=new java.util.LinkedHashMap<>();
    List<Jx3OriginalButton.Paint> bankButtonPaints(){return bankWidgets.stream().filter(w->w instanceof Jx3OriginalButton)
            .map(w->((Jx3OriginalButton)w).paint()).filter(java.util.Objects::nonNull).toList();}
    List<ControlPaint> bankControlPaints(){return List.copyOf(bankPaints.values());}
    private List<Boolean> open=new ArrayList<>(Collections.nCopies(6,true));
    private final List<Slot> visible=new ArrayList<>();
    private Jx3BagGeometry.Content content;
    private Jx3BankGroupLayout.Flow groupLayout;
    private final Map<Integer,Jx3ControlLayout.Box> bankCells=new HashMap<>();
    private final Map<Long,Jx3ControlLayout.Box> bankHits=new HashMap<>();
    private final List<Jx3ControlLayout.Box> cellBackgrounds=new ArrayList<>();
    record GroupPaint(int bag,String label,boolean open,boolean hovered,Jx3BankGroupLayout.Parts parts) {}
    private final List<GroupPaint> groupPaints=new ArrayList<>();
    record CellPose(int slot,Jx3ControlLayout.Box bounds,float paintedX,float paintedY,float shiftX,float shiftY,int count) {}
    private final List<CellPose> cellPoses=new ArrayList<>();
    record CounterPaint(int bag,String text,Jx3ControlLayout.Box box,Jx3ControlLayout.Box bounds,int fontScheme,int nativeSlot) {}
    private final List<CounterPaint> counterPaints=new ArrayList<>();
    List<GroupPaint> bankGroupPaints(){return List.copyOf(groupPaints);}
    Map<Integer,Jx3ControlLayout.Box> bankCellBounds(){return Map.copyOf(bankCells);}
    List<CellPose> bankCellPoses(){return List.copyOf(cellPoses);}
    Jx3ControlLayout.Box bankClipBounds(){return bankContentClip();}
    List<CounterPaint> bankCounterPaints(){return List.copyOf(counterPaints);}
    private int bankLeft,bankTop,bankWidth,bankHeight,gridTop=56,scroll,category,subcategory;
    private int controlsPurchased=-1,quantitySource=-1,quantityFingerprint,purchaseExpected;
    private boolean compact,modalRelease,bankFront=true,draggingBank,resizingBank;
    private double dragX,dragY;
    private int dragWidth,dragHeight,extraFilter;
    private final Set<AbstractWidget> bankWidgets=new HashSet<>();
    private final Map<AbstractWidget,Boolean> coveredWidgets=new HashMap<>();
    private Jx3PopupMenu bankPopup;
    private String query="";
    private EditBox search;
    private Jx3OriginalButton clearSearch;
    private Jx3NumberDialog quantity;
    private Jx3ConfirmDialog purchase;

    public Jx3PersonalBankScreen(RpgBankMenu menu,Inventory inventory,Component title) {
        super(menu,inventory,title);bank=Jx3UiSkin.layout("bank");
        if(bank==null)throw new IllegalStateException("原银行窗口资源尚未加载");
    }
    private static int half(int value){return Math.round(value*.5f);}
    private void positionBank(){
        if(bankWidth!=0)return;
        var settings=HudSettings.get();
        var size=Jx3BankLayout.place(width,height,settings.bankWidth,settings.bankHeight,compact,0,0);
        int x=settings.bankPositioned?(int)Math.round((width-size.width())*settings.bankX):leftPos-size.width()-12;
        int y=settings.bankPositioned?(int)Math.round((height-size.height())*settings.bankY):topPos;
        applyRect(Jx3BankLayout.place(width,height,settings.bankWidth,settings.bankHeight,compact,x,y));
    }
    private void applyRect(Jx3BankLayout.Rect rect){bankLeft=rect.x();bankTop=rect.y();bankWidth=rect.width();bankHeight=rect.height();}
    private Jx3BankLayout.Rect bankRect(){return new Jx3BankLayout.Rect(bankLeft,bankTop,bankWidth,bankHeight);}
    private Jx3BankLayout.Rect bagRect(){return new Jx3BankLayout.Rect(leftPos,topPos,imageWidth,imageHeight);}
    @Override protected void initContents(){
        bankWidth=0;bankHeight=0;bankPopup=null;draggingBank=false;resizingBank=false;
        compact=HudSettings.get().bankCompact;open=new ArrayList<>(HudSettings.get().bankOpen);
        super.initContents();purchase=null;
        if(quantity!=null)quantity.resize(width,height);
    }
    private void saveBank(){
        var settings=HudSettings.get();settings.bankCompact=compact;settings.bankOpen=new ArrayList<>(open);HudSettings.save();
    }
    private void toggleGroup(int group){open.set(group,!open.get(group));saveBank();refreshPanels();}
    private void saveBankPosition(){
        var settings=HudSettings.get();settings.bankPositioned=true;
        settings.bankX=bankLeft/(double)Math.max(1,width-bankWidth);settings.bankY=bankTop/(double)Math.max(1,height-bankHeight);saveBank();
    }
    private void restoreWidgetVisibility(){for(var entry:coveredWidgets.entrySet())entry.getKey().visible=entry.getValue();coveredWidgets.clear();}
    private void applyLayerMask(){
        restoreWidgetVisibility();if(!backpackVisible())return;var front=bankFront?bankRect():bagRect();
        for(int index=0;index<menu.slots.size();index++)if((index<RpgBankMenu.BANK)==bankFront){
            var slot=menu.slots.get(index);
            var box=originalSlotBounds(slot).offset(leftPos,topPos);
            if(slot.x>-9000&&box.x()<front.x()+front.width()&&box.x()+box.width()>front.x()
                    &&box.y()<front.y()+front.height()&&box.y()+box.height()>front.y()){
                ((InventorySlotAccessor)slot).mirrorMoon$setX(-10000);((InventorySlotAccessor)slot).mirrorMoon$setY(-10000);
            }
        }
        for(var child:children())if(child instanceof AbstractWidget widget&&bankWidgets.contains(widget)!=bankFront
                &&front.intersects(widget.getX(),widget.getY(),widget.getWidth(),widget.getHeight())){
            coveredWidgets.put(widget,widget.visible);widget.visible=false;widget.setFocused(false);
        }
    }
    private void refreshPanels(){super.arrangeSlots();arrangeBank();applyLayerMask();}
    @Override protected void rebuildControls(){
        restoreWidgetVisibility();bankWidgets.clear();bankPaints.clear();positionBank();super.rebuildControls();controlsPurchased=menu.purchased();
        bankLayout=Jx3BankControlLayout.resized(bank,bankWidth*2,bankHeight*2);
        var edit=bank.rectangle("Edit_Search",0,0);
        search=new Jx3OriginalEditBox(bank,"Edit_Search",new Jx3Layout.Rect(bankLeft+half(edit.x()),bankTop+half(edit.y()),half(edit.width()),half(edit.height())),Component.literal("搜索银行物品"));
        search.setValue(query);query=search.getValue();search.setResponder(value->{query=value;if(clearSearch!=null)clearSearch.visible=!value.isBlank();});addRenderableWidget(search);bankWidgets.add(search);
        clearSearch=control("Btn_ClearSearch","",()->search.setValue(""));clearSearch.visible=!query.isBlank();
        control("Btn_Close","",this::onClose);
        control("Btn_CU","整理",()->sendButton(100));
        control("Btn_Stack","堆叠",()->sendButton(101));
        control("Btn_Down",bankLeft+bankWidth-12,bankTop+bankHeight-26,"",()->scroll(23));
        control("CheckBox_Compact","",()->{
            compact=!compact;scroll=0;var settings=HudSettings.get();
            applyRect(Jx3BankLayout.place(width,height,settings.bankWidth,settings.bankHeight,compact,bankLeft,bankTop));
            saveBank();rebuildControls();
        }).selected(()->compact);
        if(menu.purchased()<Jx3BankExpansion.MAX_PACKAGES)
            control("Btn_Buy",bankLeft+4,bankTop+half(80+(menu.purchased()+1)*46),"购",this::confirmPurchase);
        var main=new ArrayList<com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3BagFilters.Filter>();
        main.add(new com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3BagFilters.Filter(0,0,"全部",40,40,-1));
        main.addAll(Jx3UiSkin.bagFilters().stream().filter(f->f.subcategory()==0).toList());
        var profiles=new ArrayList<Jx3ControlLayout.Control>();
        int scheme=bank.number("Text_FilterMain","FontScheme",18);
        for(var filter:main)profiles.add(Jx3ControlLayout.plainText(bank,"CheckBox_FilterMain","Text_FilterMain",
                Jx3UiSkin.font(scheme).getSplitter().stringWidth(filter.label())*2,Jx3UiSkin.fontHeight(scheme)*2));
        var flow=Jx3ControlLayout.horizontal(bank.number("WndContainer_FilterMainList","Width",605),
                profiles.stream().map(Jx3ControlLayout.Control::bounds).toList());
        var mainOrigin=bank.rectangle("WndContainer_FilterMainList",0,0);
        for(int i=0;i<main.size();i++) {
            var filter=main.get(i);var at=flow.items().get(i);
            var widget=Jx3OriginalButton.template(bank,"bank","CheckBox_FilterMain","Text_FilterMain",profiles.get(i),
                    (float)(bankLeft+(mainOrigin.x()+at.x())*.5),(float)(bankTop+(mainOrigin.y()+at.y())*.5),filter.label(),()->{
                        category=filter.category();subcategory=0;rebuildControls();}).selected(()->category==filter.category());
            bankWidgets.add(addRenderableWidget(widget));
        }
        var all=main.stream().filter(f->f.category()==category).findFirst().orElseThrow();
        var rows=new ArrayList<com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3BagFilters.Filter>();rows.add(all);
        rows.addAll(Jx3UiSkin.bagFilters().stream().filter(f->f.category()==category&&f.subcategory()!=0).toList());
        var subSize=new Jx3ControlLayout.Box(0,0,bank.number("CheckBox_FilterSub","Width",40),bank.number("CheckBox_FilterSub","Height",30));
        var subFlow=Jx3ControlLayout.horizontal(bank.number("WndContainer_FilterSubList","Width",605),Collections.nCopies(rows.size(),subSize));
        var subOrigin=bank.rectangle("WndContainer_FilterSubList",0,0);
        for(int i=0;i<rows.size();i++){
            var filter=rows.get(i);var at=subFlow.items().get(i);
            float x=(float)(bankLeft+(subOrigin.x()+at.x())*.5),y=(float)(bankTop+(subOrigin.y()+at.y())*.5);
            var button=new Button((int)x,(int)y,20,15,Component.literal(filter.label()),ignored->{subcategory=filter.subcategory();},narration->narration.get()){
                @Override protected void renderWidget(GuiGraphics g,int mx,int my,float dt){
                    String state=subcategory==filter.subcategory()?(isHoveredOrFocused()?"checked_hover":"checked"):isHoveredOrFocused()?"hover":"normal";
                    var image=Jx3ControlLayout.image(bank,"CheckBox_FilterSub").half().offset(x,y);drawBankState(g,"CheckBox_FilterSub",state,image);
                    int frame=category==0&&filter.subcategory()==0?40:subcategory==filter.subcategory()?filter.selectedFrame():filter.normalFrame();
                    var icon=Jx3ControlLayout.within(bank,"Image_Type","CheckBox_FilterSub").half().offset(x,y);
                    Jx3OriginalImage.draw(g,"backpack/filter_icon_"+frame,0,255,(float)icon.x(),(float)icon.y(),(float)icon.width(),(float)icon.height(),.5f);
                    bankPaints.put("sub:"+filter.subcategory(),new ControlPaint("CheckBox_FilterSub","",filter.label(),state,-1,
                            subSize.half().offset(x,y),image,icon));
                }
            };button.setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal(filter.label())));addRenderableWidget(button);bankWidgets.add(button);
        }
        gridTop=half(bank.number("WndScroll_Bag","Top",112));
        var selectorRect=bankLayout.rectangle("Wnd_Selector",0,0);
        float selectorX=bankLeft+selectorRect.x()*.5f,selectorY=bankTop+selectorRect.y()*.5f;
        var selectorBounds=new Jx3ControlLayout.Box(selectorX,selectorY,selectorRect.width()*.5,selectorRect.height()*.5);
        var clear=Jx3ControlLayout.within(bank,"Btn_ClearFilter","Wnd_Selector").half().offset(selectorX,selectorY);
        var selector=new Button((int)selectorX,(int)selectorY,(int)Math.ceil(selectorBounds.width()),(int)Math.ceil(selectorBounds.height()),Component.literal(extraFilterLabel()),ignored->{
            bankPopup=bankPopup==null?new Jx3PopupMenu(List.of("可交易","限时","新获得"),(int)(selectorX+68),(int)(selectorY+12),10,false,width,height):null;
            search.setFocused(false);
        },narration->narration.get()){
            @Override public boolean isMouseOver(double mx,double my){return visible&&selectorBounds.contains(mx,my)&&(extraFilter==0||!clear.contains(mx,my));}
            @Override protected boolean clicked(double mx,double my){return active&&isMouseOver(mx,my);}
            @Override protected void renderWidget(GuiGraphics g,int mx,int my,float dt){
                isHovered=isMouseOver(mx,my);
                drawBankImage(g,"Image_BgAll",Jx3ControlLayout.within(bank,"Image_BgAll","Wnd_Selector").half().offset(selectorX,selectorY));
                var arrow=Jx3ControlLayout.within(bank,"Btn_Selector","Wnd_Selector");
                var image=Jx3ControlLayout.image(bank,"Btn_Selector").offset(arrow.x(),arrow.y()).half().offset(selectorX,selectorY);
                String state=isHoveredOrFocused()?"hover":"normal";drawBankState(g,"Btn_Selector",state,image);
                var text=Jx3ControlLayout.within(bank,"Text_SelectorTitle","Wnd_Selector").half().offset(selectorX,selectorY);
                Jx3OriginalText.drawBox(g,bank,"Text_SelectorTitle",getMessage().getString(),(float)text.x(),(float)text.y(),(float)text.width(),(float)text.height(),0xFFFFFFFF);
                bankPaints.put("selector",new ControlPaint("Wnd_Selector","Text_SelectorTitle",getMessage().getString(),state,329,selectorBounds,image,text));
            }
        };
        addRenderableWidget(selector);bankWidgets.add(selector);
        if(extraFilter!=0)control("Btn_ClearFilter",(float)clear.x(),(float)clear.y(),"",()->{extraFilter=0;rebuildControls();});
        control("Btn_Up",bankLeft+bankWidth-12,bankTop+gridTop,"",()->scroll(-23));
        refreshPanels();
    }
    private void sendButton(int button){minecraft.gameMode.handleInventoryButtonClick(menu.containerId,button);}
    private Jx3OriginalButton control(String section,String text,Runnable action){
        var r=bankLayout.rectangle(section,0,0);
        return control(section,bankLeft+r.x()*.5f,bankTop+r.y()*.5f,text,action);
    }
    private Jx3OriginalButton control(String section,float x,float y,String text,Runnable action){
        String label="Text_"+section.substring(section.indexOf('_')+1);
        var control=Jx3OriginalButton.template(bankLayout,"bank",section,bankLayout.contains(label)?label:null,x,y,text,action);
        bankWidgets.add(control);return addRenderableWidget(control);
    }
    private String extraFilterLabel(){return switch(extraFilter){case 1->"可交易";case 2->"限时";case 3->"新获得";default->"筛选";};}
    private void confirmPurchase(){
        if(!menu.getCarried().isEmpty()||menu.purchased()>=5)return;
        purchaseExpected=menu.purchased();long price=Jx3BankExpansion.nextPrice(purchaseExpected);
        String cost=price>=10000?price/10000+"金":price/100+"银";
        purchase=new Jx3ConfirmDialog("开启银行包位需 "+cost+"。确定购买？",width,height,
                ()->{if(menu.purchased()==purchaseExpected)sendButton(BANK_BUY+purchaseExpected);purchase=null;},()->purchase=null);
        search.setFocused(false);
    }
    private int contentHeight(){return Math.max(22,bankHeight-gridTop-25);}
    private float gridLeft(){return bank.number("WndScroll_Bag","Left",63)*.5f;}
    private Jx3ControlLayout.Box bankContentClip(){
        return new Jx3ControlLayout.Box(bankLeft+gridLeft(),bankTop+gridTop,bankWidth-gridLeft(),contentHeight());
    }
    private Jx3BankGroupLayout.Parts groupParts(Jx3BankGroupLayout.Group group){
        double x=bankLeft+gridLeft(),y=bankTop+gridTop+group.y()*.5-scroll;
        var source=Jx3BankGroupLayout.parts(bank,bankWidth*2,group);
        return new Jx3BankGroupLayout.Parts(source.background().half().offset(x,y),source.header().half().offset(x,y),
                source.caption().half().offset(x,y),source.headerHit().half().offset(x,y),source.arrow().half().offset(x,y));
    }
    private void scroll(int amount){scroll+=amount;refreshPanels();}
    private void arrangeBank(){
        positionBank();visible.clear();bankCells.clear();bankHits.clear();cellBackgrounds.clear();
        groupLayout=Jx3BankGroupLayout.arrange(bank,bankWidth*2,compact,menu.bankCapacities(),open);
        content=groupLayout.content();
        scroll=Math.max(0,Math.min(scroll,Math.max(0,(int)Math.ceil(content.height()*.5)-contentHeight())));
        for(int index=RpgBankMenu.BANK;index<menu.slots.size();index++){
            var slot=menu.slots.get(index);((InventorySlotAccessor)slot).mirrorMoon$setX(-10000);((InventorySlotAccessor)slot).mirrorMoon$setY(-10000);
        }
        String template=compact?"Handle_Compact_Mod":"Handle_Mode";
        var box=Jx3ControlLayout.within(bank,compact?"Box_Impact":"Box",template).half();
        var background=Jx3ControlLayout.within(bank,compact?"Image_Bg_Compact1":"Image_Bg",template).half();
        var clip=bankContentClip();
        for(var cell:content.cells()){
            double x=bankLeft+gridLeft()+cell.x()*.5,y=bankTop+gridTop+cell.y()*.5-scroll;
            var bg=background.offset(x,y);
            if(bg.y()<clip.y()+clip.height()&&bg.y()+bg.height()>clip.y())cellBackgrounds.add(bg);
            var bounds=box.offset(x,y);
            double left=Math.max(bounds.x(),clip.x()),top=Math.max(bounds.y(),clip.y());
            double right=Math.min(bounds.x()+bounds.width(),clip.x()+clip.width());
            double bottom=Math.min(bounds.y()+bounds.height(),clip.y()+clip.height());
            if(right<=left||bottom<=top)continue;
            var slot=menu.slots.get(RpgBankMenu.BANK+RpgBagStorage.address(cell.bag(),cell.index()));
            var relative=bounds.offset(-leftPos,-topPos);
            ((InventorySlotAccessor)slot).mirrorMoon$setX((int)Math.round(relative.x()+2));
            ((InventorySlotAccessor)slot).mirrorMoon$setY((int)Math.round(relative.y()+2));visible.add(slot);
            bankCells.put(slot.index,relative);
            bankHits.put(cellKey(slot.x,slot.y),new Jx3ControlLayout.Box(left-leftPos,top-topPos,right-left,bottom-top));
        }
        for(int group=1;group<=menu.purchased();group++){
            var slot=menu.slots.get(RpgBankMenu.BANK+RpgBagStorage.BAG_SLOTS+group-1);
            ((InventorySlotAccessor)slot).mirrorMoon$setX(bankLeft-leftPos+7);
            ((InventorySlotAccessor)slot).mirrorMoon$setY(bankTop-topPos+half(80+group*46)+3);
        }
    }
    @Override protected void renderBg(GuiGraphics g,float dt,int mx,int my){
        refreshPanels();
        if(bankFront){super.renderBg(g,dt,mx,my);drawBankBackground(g,mx,my);}
        else {drawBankBackground(g,mx,my);super.renderBg(g,dt,mx,my);}
    }
    private void drawBankBackground(GuiGraphics g,int mx,int my){
        for(String section:new String[]{"Image_HBg","Image_Bg_Title","Image_TextureL","Image_TextureR","Image_HBg_Ornament",
                "Image_Search","Image_SearchIcon","Image_Line","Image_Line_1"}) {
            var r=bankLayout.rectangle(section,0,0);
            drawBankImage(g,section,new Jx3ControlLayout.Box(r.x()*.5+bankLeft,r.y()*.5+bankTop,r.width()*.5,r.height()*.5));
        }
        int used=0;for(int index=0;index<RpgBagStorage.TOTAL;index++)if(RpgBagStorage.isItemAddress(index)&&!menu.bank().getItem(index).isEmpty())used++;
        String title=Jx3UiSkin.originalText("BIG_BANK","储物箱")+"("+used+"/"+menu.bankCapacities().stream().mapToInt(Integer::intValue).sum()+")";
        Jx3OriginalText.draw(g,bankLayout,"Text_Title",title,bankLeft,bankTop,0xFFFFFFFF);
        if(extraFilter!=0) {
            var r=bankLayout.rectangle("Image_ClearFilter",0,0);
            drawBankImage(g,"Image_ClearFilter",new Jx3ControlLayout.Box(r.x()*.5+bankLeft,r.y()*.5+bankTop,r.width()*.5,r.height()*.5));
        }
        var clip=bankContentClip();groupPaints.clear();
        var window=minecraft.getWindow();
        double pointerX=viewport.local(minecraft.mouseHandler.xpos()*window.getGuiScaledWidth()/window.getScreenWidth());
        double pointerY=viewport.local(minecraft.mouseHandler.ypos()*window.getGuiScaledHeight()/window.getScreenHeight());
        Jx3GuiGraphics.localScissor(g,(float)clip.x(),(float)clip.y(),(float)(clip.x()+clip.width()),(float)(clip.y()+clip.height()));
        for(var header:groupLayout.groups()){
            int group=header.bag();var parts=groupParts(header);
            drawBankImage(g,"Image_BgBag",parts.background());drawBankImage(g,"Image_Bg1",parts.header());
            int count=0;for(int cell=0;cell<menu.bankCapacity(group);cell++)if(!menu.bank().getItem(RpgBagStorage.address(group,cell)).isEmpty())count++;
            String label=group==0?Jx3UiSkin.originalText("BANK_FIXED","固定仓库"):menu.bank().getItem(RpgBagStorage.BAG_SLOTS+group-1).getHoverName().getString();
            label+="("+count+"/"+menu.bankCapacity(group)+")";
            var text=parts.caption();
            Jx3OriginalText.drawBox(g,bank,"Text_Bag",label,(float)text.x(),(float)text.y(),(float)text.width(),(float)text.height(),0xFFE4EBEC);
            boolean hovered=clip.contains(pointerX,pointerY)&&(parts.headerHit().contains(pointerX,pointerY)||parts.arrow().contains(pointerX,pointerY));
            String sprite="bank/group_"+(open.get(group)?"open":"closed")+(hovered?"_hover":"");var arrow=parts.arrow();
            Jx3OriginalImage.draw(g,sprite,0,255,(float)arrow.x(),(float)arrow.y(),(float)arrow.width(),(float)arrow.height(),.5f);
            groupPaints.add(new GroupPaint(group,label,open.get(group),hovered,parts));
        }
        for(var bg:cellBackgrounds)Jx3OriginalImage.draw(g,compact?"bank/image_bg_compact1":"bank/image_bg",10,255,
                (float)bg.x(),(float)bg.y(),(float)bg.width(),(float)bg.height(),.5f);
        g.disableScissor();
        for(int group=0;group<=menu.purchased();group++)Jx3UiSkin.draw(g,"bank/image_bagbox"+(group+1),bankLeft+4,bankTop+half(80+group*46),22,22);
        Jx3UiSkin.draw(g,"bank/base_icon",bankLeft+5,bankTop+41,20,20);
        renderBaseBagStates(g,-3,bankLeft+4,bankTop+40);
        Jx3UiSkin.drawState(g,"bank/btn_drag",resizingBank?"pressed":"normal",bankLeft+bankWidth-7,bankTop+bankHeight-7,8,8);
        counterPaints.clear();
        if(compact)drawBankCounter(g,0,-1);
    }
    private void drawBankCounter(GuiGraphics g,int group,int nativeSlot){
        int capacity=menu.bankCapacity(group),count=0;if(capacity==0)return;
        for(int cell=0;cell<capacity;cell++)if(!menu.bank().getItem(RpgBagStorage.address(group,cell)).isEmpty())count++;
        var number=Jx3UiSkin.font(15);String text=count+"/"+capacity;
        var box=Jx3ControlLayout.within(bank,"Box_Bag"+(group+1),bank.root()).half().offset(bankLeft,bankTop);
        var front=bagRect();
        if(!bankFront&&box.x()<front.x()+front.width()&&box.x()+box.width()>front.x()
                &&box.y()<front.y()+front.height()&&box.y()+box.height()>front.y())return;
        var at=Jx3BankGroupLayout.counter(box,number.getSplitter().stringWidth(text),Jx3UiSkin.fontHeight(15));
        g.flush();g.pose().pushPose();g.pose().translate(nativeSlot<0?0:-leftPos,nativeSlot<0?0:-topPos,nativeSlot<0?420:320);
        g.drawString(number,text,(float)at.x(),(float)at.y(),Jx3UiSkin.textColor(15,"",0xFFE4EBEC),false);
        g.flush();g.pose().popPose();
        counterPaints.add(new CounterPaint(group,text,box,at,15,nativeSlot));
    }
    private void drawBankImage(GuiGraphics g,String section,Jx3ControlLayout.Box image) {
        Jx3OriginalImage.draw(g,"bank/"+section.toLowerCase(Locale.ROOT),bank.number(section,"ImageType",0),bank.number(section,"Alpha",255),
                (float)image.x(),(float)image.y(),(float)image.width(),(float)image.height(),.5f);
        bankPaints.put(section,new ControlPaint(section,"","","normal",-1,image,image,null));
    }
    private void drawBankState(GuiGraphics g,String section,String state,Jx3ControlLayout.Box image) {
        String key="bank/"+section.toLowerCase(Locale.ROOT);
        if(Jx3UiSkin.has(key+"_"+state))key+="_"+state;
        Jx3OriginalImage.draw(g,key,0,bank.number(section,"Alpha",255),(float)image.x(),(float)image.y(),(float)image.width(),(float)image.height(),.5f);
    }
    @Override protected void renderContents(GuiGraphics g,int mx,int my,float dt){
        cellPoses.clear();
        if(controlsPurchased!=menu.purchased())rebuildControls();
        if(quantity!=null&&!quantityValid())closeQuantity();
        if(purchase!=null&&menu.purchased()!=purchaseExpected)purchase=null;
        super.renderContents(g,mx,my,dt);
        g.flush();g.pose().pushPose();g.pose().translate(0,0,350);
        var clip=bankContentClip();Jx3GuiGraphics.localScissor(g,(float)clip.x(),(float)clip.y(),(float)(clip.x()+clip.width()),(float)(clip.y()+clip.height()));
        for(var slot:visible)if(slot.x>-9000&&!matchesFilter(slot.getItem(),query,category,subcategory,extraFilter)){
            var cell=bankCells.get(slot.index);g.pose().pushPose();g.pose().translate(leftPos+cell.x(),topPos+cell.y(),0);
            g.fill(0,0,(int)cell.width(),(int)cell.height(),0xC3081015);g.flush();g.pose().popPose();
        }
        g.disableScissor();
        g.flush();g.pose().popPose();
        drawBankMoney(g);
        if(bankPopup!=null)bankPopup.render(g,mx,my);
        if(quantity!=null)quantity.render(g,mx,my,dt);if(purchase!=null)purchase.render(g,mx,my,dt);
    }
    @Override protected void drawMoney(GuiGraphics g,long copper){
        if(!bankFront||!bankRect().intersects(leftPos,topPos+imageHeight-24,imageWidth,24))super.drawMoney(g,copper);
    }
    private void drawBankMoney(GuiGraphics g){
        var face=Jx3UiSkin.font(0);long copper=RpgClient.state.has("copper")?RpgClient.state.get("copper").getAsLong():0;
        String[] icons=copper>=100000000?new String[]{"brick","gold","silver","copper"}:new String[]{"gold","silver","copper"};
        long[] values=copper>=100000000?new long[]{copper/100000000,copper/10000%10000,copper/100%100,copper%100}:new long[]{copper/10000,copper/100%100,copper%100};
        int w=0;for(long value:values)w+=face.width(Long.toString(value))+12;
        int x=bankLeft+bankWidth-12-w,y=bankTop+bankHeight-19;
        if(!bankFront&&bagRect().intersects(x,y,w,12))return;
        for(int i=0;i<values.length;i++){
            String text=Long.toString(values[i]);g.drawString(face,text,x,y+3,0xFFD8DFCB,false);x+=face.width(text);
            Jx3UiSkin.draw(g,"currency/"+icons[i],x,y+1,10,10);x+=12;
        }
    }
    private boolean quantityValid(){return quantitySource>=RpgBankMenu.BANK&&quantitySource<menu.slots.size()&&menu.getCarried().isEmpty()
            &&menu.slots.get(quantitySource).isActive()&&menu.slots.get(quantitySource).getItem().save(new net.minecraft.nbt.CompoundTag()).hashCode()==quantityFingerprint;}
    private void closeQuantity(){quantity=null;quantitySource=-1;}
    @Override protected void slotClicked(Slot slot,int id,int button,ClickType type){
        if(slot!=null&&id>=RpgBankMenu.BANK){
            if(bagInteractionMode()&&!splittingMode())return;
            int address=id-RpgBankMenu.BANK;
            if(type==ClickType.QUICK_MOVE&&RpgBagStorage.isItemAddress(address)){
                if(button==0)openBankSplit(slot,id);return;
            }
            if(RpgBagStorage.isBagAddress(address)&&type==ClickType.PICKUP){
                int group=address-RpgBagStorage.BAG_SLOTS+1;
                if(button==0&&menu.getCarried().isEmpty()){if(slot.hasItem())toggleGroup(group);return;}
                if(!menu.getCarried().isEmpty()&&RpgBagStorage.bagCapacity(menu.getCarried())==0){sendButton(BANK_GROUP+group);return;}
            }else if(type==ClickType.PICKUP&&menu.getCarried().isEmpty()){
                if(splittingMode()){openBankSplit(slot,id);return;}
                if(button==1){minecraft.gameMode.handleInventoryMouseClick(menu.containerId,id,0,ClickType.QUICK_MOVE,minecraft.player);return;}
            }
            minecraft.gameMode.handleInventoryMouseClick(menu.containerId,id,button,type,minecraft.player);return;
        }
        if(slot!=null&&RpgBagStorage.isItemAddress(id)&&type==ClickType.PICKUP&&button==1&&menu.getCarried().isEmpty()&&!bagInteractionMode()){
            minecraft.gameMode.handleInventoryMouseClick(menu.containerId,id,0,ClickType.QUICK_MOVE,minecraft.player);return;
        }
        super.slotClicked(slot,id,button,type);
    }
    private void openBankSplit(Slot slot,int id){
        if(!menu.getCarried().isEmpty()||!slot.isActive()||!slot.mayPickup(minecraft.player)||slot.getItem().getCount()<=1)return;
        quantitySource=id;quantityFingerprint=slot.getItem().save(new net.minecraft.nbt.CompoundTag()).hashCode();
        Jx3Tooltip.dismiss();
        search.setFocused(false);setFocused(null);
        quantity=new Jx3NumberDialog(Math.min(999999,slot.getItem().getCount()-1),width,height,
                amount->{if(quantityValid())RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.InventorySplit(menu.containerId,id,amount,quantityFingerprint));closeQuantity();},this::closeQuantity);
    }
    @Override protected void renderTooltip(GuiGraphics graphics,int mx,int my){
        if(quantity==null&&purchase==null&&bankPopup==null)super.renderTooltip(graphics,mx,my);
    }
    @Override protected boolean clickContents(double x,double y,int button){
        if(quantity!=null){quantity.clicked(x,y,button);modalRelease=true;return true;}
        if(purchase!=null){purchase.click(x,y,button);modalRelease=true;return true;}
        if(bankPopup!=null){int index=bankPopup.itemAt(x,y);if(button==0&&index>=0)extraFilter=index+1;bankPopup=null;modalRelease=true;rebuildControls();return true;}
        if(bagModalOpen()||floatingBagOverlayAt(x,y))return super.clickContents(x,y,button);
        if(bankRect().contains(x,y)&&(!backpackVisible()||!bagRect().contains(x,y)||bankFront)){bankFront=true;refreshPanels();}
        else if(backpackVisible()&&bagRect().contains(x,y)){bankFront=false;refreshPanels();}
        boolean bankHit=bankRect().contains(x,y)&&(!backpackVisible()||bankFront||!bagRect().contains(x,y));
        if(button==0&&bankHit&&menu.getCarried().isEmpty()){
            if(x>=bankLeft+bankWidth-9&&y>=bankTop+bankHeight-9){resizingBank=true;dragX=x;dragY=y;dragWidth=bankWidth;dragHeight=bankHeight;return true;}
            if(y<bankTop+20&&children().stream().noneMatch(w->w.isMouseOver(x,y))){draggingBank=true;dragX=x-bankLeft;dragY=y-bankTop;return true;}
        }
        if(button==0&&bankHit&&x>=bankLeft+4&&x<bankLeft+26&&y>=bankTop+40&&y<bankTop+62){
            pressOriginalBox(-3);
            if(!menu.getCarried().isEmpty())sendButton(BANK_GROUP);else toggleGroup(0);return true;
        }
        if(button==0&&bankHit&&!compact&&menu.getCarried().isEmpty()&&bankContentClip().contains(x,y)){
            for(var header:groupLayout.groups()){
                var parts=groupParts(header);
                if(parts.headerHit().contains(x,y)||parts.arrow().contains(x,y)){toggleGroup(header.bag());return true;}
            }
        }
        return bankHit?clickNativeContents(x,y,button):super.clickContents(x,y,button);
    }
    @Override protected boolean releaseContents(double x,double y,int button){
        if(quantity!=null)quantity.released(x,y,button);if(purchase!=null)purchase.release(x,y,button);
        if(modalRelease){modalRelease=false;return true;}
        if(button==0&&(draggingBank||resizingBank)){draggingBank=false;resizingBank=false;saveBankPosition();return true;}
        return super.releaseContents(x,y,button);
    }
    @Override protected boolean dragContents(double x,double y,int button,double dx,double dy){
        if(quantity!=null||purchase!=null||bankPopup!=null)return true;
        if(button==0&&draggingBank){applyRect(Jx3BankLayout.place(width,height,bankWidth*2,bankHeight*2,compact,(int)Math.round(x-dragX),(int)Math.round(y-dragY)));rebuildControls();return true;}
        if(button==0&&resizingBank){
            if(x<10||x>width-10||y<25||y>height)return true;
            var settings=HudSettings.get();settings.bankWidth=Math.max(compact?Jx3BankLayout.COMPACT_MIN_WIDTH:Jx3BankLayout.NORMAL_MIN_WIDTH,Math.min(Jx3BankLayout.MAX_WIDTH,(int)Math.round((dragWidth+x-dragX)*2)));
            settings.bankHeight=Math.max(Jx3BankLayout.MIN_HEIGHT,Math.min(8192,(int)Math.round((dragHeight+y-dragY)*2)));
            applyRect(Jx3BankLayout.place(width,height,settings.bankWidth,settings.bankHeight,compact,bankLeft,bankTop));rebuildControls();return true;
        }
        return super.dragContents(x,y,button,dx,dy);
    }
    @Override protected boolean scrollContents(double x,double y,double amount){
        if(quantity!=null||purchase!=null||bankPopup!=null)return true;if(bagModalOpen()||floatingBagOverlayAt(x,y))return super.scrollContents(x,y,amount);
        if((bankFront||!bagRect().contains(x,y))&&x>=bankLeft&&x<bankLeft+bankWidth&&y>=bankTop+gridTop&&y<bankTop+bankHeight-26){scroll((int)Math.round(-amount*23));return true;}
        return super.scrollContents(x,y,amount);
    }
    @Override protected boolean hasClickedOutside(double x,double y,int left,int top,int button){
        if(x>=bankLeft&&x<bankLeft+bankWidth&&y>=bankTop&&y<bankTop+bankHeight)return false;
        return !backpackVisible()||super.hasClickedOutside(x,y,left,top,button);
    }
    @Override public boolean keyPressed(int key,int scan,int mods){
        if(quantity!=null)return quantity.key(key,scan,mods);if(purchase!=null)return purchase.key(key);
        if(bankPopup!=null){if(key==GLFW.GLFW_KEY_ESCAPE)bankPopup=null;return true;}
        if(bagModalOpen())return super.keyPressed(key,scan,mods);
        if(search.isFocused()&&key!=GLFW.GLFW_KEY_ESCAPE&&key!=GLFW.GLFW_KEY_TAB){
            if(key==GLFW.GLFW_KEY_ENTER)search.setFocused(false);else search.keyPressed(key,scan,mods);return true;
        }
        return super.keyPressed(key,scan,mods);
    }
    @Override public boolean charTyped(char value,int mods){if(quantity!=null)return quantity.typed(value,mods);if(purchase!=null||bankPopup!=null)return true;return super.charTyped(value,mods);}
    Jx3Layout.Rect bankBounds(){return new Jx3Layout.Rect(bankLeft,bankTop,bankWidth,bankHeight);}
    Jx3Layout.Rect purchaseButton(boolean confirm){return purchase.button(confirm);}
    EditBox bankQuantityInput(){return quantity==null?null:quantity.input();}
    EditBox bankSearch(){return search;}
    int bankExtraFilter(){return extraFilter;}
    boolean bankInFront(){return bankFront;}
    Jx3PopupMenu bankFilterPopup(){return bankPopup;}
}
