package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import java.util.*;

/** Original RefinePanel alongside the existing real backpack; selected materials remain in their source slots. */
public final class Jx3RefiningScreen extends Jx3BackpackScreen<RpgCharacterMenu> {
    @Override Jx3Layout originalWindow(){return original;}
    @Override protected boolean backpackVisible(){return !Jx3DesktopScreen.owns(this);}
    @Override boolean desktopModal(){return confirmation!=null||bindingPopup!=null||pickerQuantity!=null||smallBag!=null||super.desktopModal();}
    @Override boolean desktopContains(double x,double y){return desktopModal()||inPanel(viewport.local(x),viewport.local(y));}
    Jx3Layout.Rect desktopBounds(){return new Jx3Layout.Rect(viewport.pixel(panelX-equipmentPane.width()),viewport.pixel(panelY),viewport.pixel(panelWidth()+equipmentPane.width()),viewport.pixel(px(original.height())));}
    @Override protected boolean hasClickedOutside(double x,double y,int left,int top,int button){return !inPanel(x,y)&&(!backpackVisible()||super.hasClickedOutside(x,y,left,top,button));}
    @Override boolean desktopDrop(double x,double y,int button){
        if(socketing&&weaponPlans&&weaponPosition()&&button==0)for(int i=1;i<=6;i++)if(colorRect("Box_Weapon",0,i).contains(viewport.local(x),viewport.local(y))){bindHeldWeapon(i);return true;}
        return false;
    }
    @Override protected Jx3PopupMenu activePopup(){return bindingPopup!=null?bindingPopup:super.activePopup();}
    @Override protected boolean slotStatesBlocked(){return confirmation!=null||pickerQuantity!=null||draggingPanel||super.slotStatesBlocked();}
    @Override protected boolean floatingBagOverlayAt(double x,double y){return smallBag!=null&&smallBag.contains(x,y)||super.floatingBagOverlayAt(x,y);}

    private record Selection(int count,int fingerprint) {}
    private record MaterialHit(int address,Jx3Layout.Rect bounds) {}
    private record ReturnHit(ItemStack item,Jx3Layout.Rect bounds) {}
    private record SocketSelection(int address,int fingerprint,ItemStack item) {}
    private record BindingSource(int address,int fingerprint,long revision) {}
    private record MaterialGroup(int key,ItemStack item,List<Integer> addresses,int count,int available) {}
    private record MaterialRow(int key,Jx3OriginalNumberField input,Jx3OriginalButton reduce,
                               Jx3OriginalButton increase,Jx3OriginalButton delete) {}
    private final Jx3Layout original=Jx3UiSkin.layout("refine").withNumbers(Map.of("Handle_EBarPropertyInfo",Map.of("Top",83)));
    private final Jx3StrengthenPane equipmentPane=new Jx3StrengthenPane();
    private final Map<Integer,Selection> selected=new LinkedHashMap<>();
    private final List<MaterialHit> materialHits=new ArrayList<>();
    private final List<ReturnHit> returnHits=new ArrayList<>();
    private final Map<Integer,SocketSelection> socketSelected=new TreeMap<>();
    private final Map<Integer,List<Jx3Layout>> socketLayouts=new HashMap<>();
    private SocketSelection coloredSelection;
    private int coloredPlan,pickerType,pickerBinding;
    private boolean weaponPlans;
    private final List<MaterialRow> materialRows=new ArrayList<>();
    private List<Integer> visibleMaterialKeys=List.of();
    private int rowPanelX,rowPanelY,rowScroll;
    private boolean updatingMaterialField;
    private Jx3EquipmentSlot position;
    private Jx3OriginalButton start,fill,extract,socketApply,coloredApply;
    private boolean extraction,socketing;
    private int selectedSocket;
    private Jx3SmallBagPanel smallBag;
    private Jx3NumberDialog pickerQuantity;
    private int pickerHole=-1;
    private static final class StoneDrag {
        final int address,fingerprint,origin,size;
        final ItemStack item;
        final double x,y;
        boolean started;
        StoneDrag(int address,int fingerprint,int origin,int size,ItemStack item,double x,double y){this.address=address;this.fingerprint=fingerprint;this.origin=origin;this.size=size;this.item=item;this.x=x;this.y=y;}
    }
    private StoneDrag stoneDrag;
    private Jx3ExtractionMath extractor;
    private Jx3MessageDialog confirmation;
    private Jx3PopupMenu bindingPopup;
    private BindingSource bindingSource;
    private final long animationEpoch=System.nanoTime()/1_000_000L;
    private long coloredBurst=-1;
    private Jx3EquipmentSlot tooltipPosition;
    private com.google.gson.JsonObject seenResult;
    private int panelX,panelY,materialScroll;
    private boolean pending,modalRelease,draggingPanel;
    private double panelDragX,panelDragY;

    public Jx3RefiningScreen(RpgCharacterMenu menu,Inventory inventory,Component title){super(menu,inventory,title);position=menu.refiningPosition();seenResult=RpgClient.refiningResult;}
    private static int px(int value){return (int)Math.round(value*.5);}
    private Jx3Layout.Rect rect(String section){var r=original.rectangle(section,0,0);return new Jx3Layout.Rect(panelX+px(r.x()),panelY+px(r.y()),px(r.width()),px(r.height()));}
    private boolean weaponPosition(){return position==Jx3EquipmentSlot.MELEE_WEAPON||position==Jx3EquipmentSlot.BIG_SWORD;}
    private int panelWidth(){return px(socketing?weaponPlans&&weaponPosition()?629:380:extraction?376:original.width());}
    private boolean inPanel(double x,double y){return x>=panelX-equipmentPane.width()&&x<panelX+panelWidth()&&y>=panelY&&y<panelY+px(original.height());}
    private boolean cangjian(){
        if(RpgClient.state.has("role")&&RpgClient.state.get("role").getAsString().equals("藏剑"))return true;
        var heart=RpgClient.state.has("kungfu")?RpgClient.state.getAsJsonObject("kungfu"):null;
        var skill=heart==null||!heart.has("active")?null:RpgClient.LIBRARY.get(heart.get("active").getAsString());return skill!=null&&skill.ui.schoolId==6;
    }
    private Jx3RefiningState saved(){var value=RpgClient.state.get("refining");var result=value==null?new Jx3RefiningState():SkillCodec.GSON.fromJson(value,Jx3RefiningState.class);result.sanitize();return result;}
    private Jx3SocketState sockets(){var value=RpgClient.state.get("sockets");var result=value==null?new Jx3SocketState():SkillCodec.GSON.fromJson(value,Jx3SocketState.class);result.sanitize();return result;}
    private Jx3ColoredStoneState colored(){var value=RpgClient.state.get("coloredStones");var result=value==null?new Jx3ColoredStoneState():SkillCodec.GSON.fromJson(value,Jx3ColoredStoneState.class);result.sanitize();return result;}
    private Jx3RefiningRules rules(){try{return Jx3RefiningRules.bundled();}catch(java.io.IOException unavailable){throw new IllegalStateException(unavailable);}}
    private int total(){return selected.values().stream().mapToInt(Selection::count).sum();}
    private int limit(){return rules().maximumMaterialCount(position,saved().progress(position));}
    private ItemStack source(int address){return address>=0&&address<RpgBagStorage.TOTAL?menu.slots.get(address).getItem():ItemStack.EMPTY;}
    private boolean valid(int address,Selection value){var stack=source(address);return RpgNativeStone.definition(stack)!=null&&menu.slots.get(address).isActive()&&value.count>0&&value.count<=stack.getCount()&&value.fingerprint==stack.save(new CompoundTag()).hashCode();}
    private List<Jx3RefiningMath.Stone> materials(){
        var result=new ArrayList<Jx3RefiningMath.Stone>();
        for(var entry:selected.entrySet()){
            if(!valid(entry.getKey(),entry.getValue()))return null;
            result.add(new Jx3RefiningMath.Stone(RpgNativeStone.definition(source(entry.getKey())).level(),entry.getValue().count));
        }return result;
    }
    private Jx3RefiningMath.Quote quote(){
        try{var materials=materials();return materials==null||materials.isEmpty()?null:new Jx3RefiningMath(rules()).quote(position,saved().progress(position),materials,false);}
        catch(java.io.IOException|IllegalArgumentException unavailable){return null;}
    }
    private boolean affordable(Jx3RefiningMath.Quote q){return q!=null&&q.chance()>0&&saved().vigor>=q.vigor()&&RpgClient.state.has("copper")&&RpgClient.state.get("copper").getAsLong()>=q.copper()&&RpgClient.state.get("cultivation").getAsLong()>=q.training();}
    private Jx3ExtractionMath.Quote extractionQuote(){
        try{if(extractor==null)extractor=new Jx3ExtractionMath(rules());return extractor.quote(position,saved().progress(position),false);}
        catch(java.io.IOException|IllegalArgumentException unavailable){return null;}
    }
    private void selectPage(int page){if(pending)return;boolean extract=page==2,socket=page==1;if(extraction==extract&&socketing==socket)return;smallBag=null;pickerQuantity=null;stoneDrag=null;extraction=extract;socketing=socket;coloredSelection=null;coloredPlan=0;pickerType=0;weaponPlans=false;selected.clear();socketSelected.clear();selectedSocket=0;materialScroll=0;panelX=Math.max(equipmentPane.width(),Math.min(width-panelWidth(),panelX));rebuildControls();}

    @Override protected void initContents(){
        smallBag=null;pickerQuantity=null;stoneDrag=null;bindingPopup=null;coloredBurst=-1;
        var window=minecraft.getWindow();viewport=viewport.fitCanvas(window.getGuiScaledWidth(),window.getGuiScaledHeight(),equipmentPane.width()+(backpackVisible()?730:px(original.width())),330);width=viewport.width();height=viewport.height();
        var settings=HudSettings.get();
        panelX=equipmentPane.width()+(settings.refiningPositioned?(int)Math.round(Math.max(0,width-equipmentPane.width()-panelWidth())*settings.refiningX):5);
        panelY=settings.refiningPositioned?(int)Math.round(Math.max(0,height-px(original.height()))*settings.refiningY):Math.max(0,(height-px(original.height()))/2-8);
        confirmation=null;super.initContents();
    }
    @Override protected int maximumPanelWidth(){return Math.max(297,width-335-equipmentPane.width());}
    @Override protected void rebuildControls(){
        if(backpackVisible())leftPos=Math.max(330+equipmentPane.width(),Math.min(leftPos,width-imageWidth));super.rebuildControls();materialRows.clear();visibleMaterialKeys=List.of();
        for(String section:List.of("CheckBox_EquipBoxRefine","CheckBox_EquipBoxSlot","CheckBox_EquipBoxExtract","CheckBox_EquipEnchanting")){
            var b=control(section,caption(section),()->selectPage(section.equals("CheckBox_EquipBoxExtract")?2:section.equals("CheckBox_EquipBoxSlot")?1:0));
            b.selected(()->section.equals(socketing?"CheckBox_EquipBoxSlot":extraction?"CheckBox_EquipBoxExtract":"CheckBox_EquipBoxRefine"));
            b.active=!pending&&!section.equals("CheckBox_EquipEnchanting");
        }
        start=null;fill=null;extract=null;socketApply=null;coloredApply=null;
        if(socketing){var r=socketRect("Btn_SlotApply",0);socketApply=addRenderableWidget(new Jx3OriginalButton(r.x(),r.y(),r.width(),r.height(),"refine/btn_slotapply",caption("Text_SlotApply"),18,this::confirmSocket));
            var at=colorRect("Btn_StonePanel",0,0);coloredApply=addRenderableWidget(new Jx3OriginalButton(at.x(),at.y(),at.width(),at.height(),"refine/btn_stonepanel",caption("Text_StonePanel"),18,this::confirmColored));coloredApply.visible=weaponPosition();}
        else if(extraction)extract=control("Btn_Making_1",caption("Btn_Making_1"),this::confirmExtraction);
        else{start=control("Btn_StartEBar",caption("Text_EBar"),this::confirm);fill=control("Btn_Fill",caption("Text_Fill"),this::fill);}
        addRenderableWidget(new Jx3OriginalButton(panelX+px(345),panelY+px(4),px(26),px(26),"character/btn_close","",this::onClose));
        syncMaterialControls();
    }
    private String caption(String section){
        String key=original.value(section,"$Text","");
        if(key.isBlank())for(String name:original.names())if(original.value(name,"._Parent","").equals(section)||original.value(original.value(name,"._Parent",""),"._Parent","").equals(section)){
            key=original.value(name,"$Text","");if(!key.isBlank())break;
        }
        return original.value(section,"OrgText","").equals("1")?key:Jx3UiSkin.originalText(key,key);
    }
    private Jx3OriginalButton control(String section,String text,Runnable action){
        int scheme=original.number(section,"FontScheme",18);
        for(String child:original.names())if(!original.value(child,"$Text","").isBlank()
                &&(original.value(child,"._Parent","").equals(section)||original.value(original.value(child,"._Parent",""),"._Parent","").equals(section))){scheme=original.number(child,"FontScheme",scheme);break;}
        var r=rect(section);var button=new Jx3OriginalButton(r.x(),r.y(),r.width(),r.height(),"refine/"+section.toLowerCase(Locale.ROOT),text,scheme,action);addRenderableWidget(button);return button;
    }
    private void image(GuiGraphics g,String section){if(original.number(section,"ImageType",0)==16)return;var r=rect(section);var sprite=Jx3UiSkin.sprite("refine/"+section.toLowerCase(Locale.ROOT));if(sprite!=null)Jx3OriginalImage.draw(g,"refine/"+section.toLowerCase(Locale.ROOT),original.number(section,"ImageType",0),original.number(section,"Alpha",255),r.x(),r.y(),r.width()==0?px(sprite.width):r.width(),r.height()==0?px(sprite.height):r.height(),.5f);}
    private void label(GuiGraphics g,String section,String value){Jx3OriginalText.draw(g,original,section,value,panelX,panelY,0xFFE7E4D8);}
    private void stack(GuiGraphics g,ItemStack stack,Jx3Layout.Rect at){
        int size=Math.min(at.width(),at.height());Jx3UiSkin.draw(g,"backpack/quality_common",at.x(),at.y(),size,size);
        if(stack.isEmpty())return;
        g.pose().pushPose();g.pose().translate(at.x(),at.y(),0);g.pose().scale(size/16f,size/16f,1);
        Jx3GuiGraphics.objectIcon(g,stack,0,0,null);g.flush();g.pose().popPose();
        g.pose().pushPose();g.pose().translate(0,0,300);Jx3UiSkin.draw(g,Jx3UiSkin.itemQuality(stack),at.x(),at.y(),size,size);
        if(stack.getCount()>1){String count=Integer.toString(stack.getCount());var font=Jx3UiSkin.font(18);g.drawString(font,count,at.x()+size-font.width(count),at.y()+size-8,0xFFFFFFFF,false);}
        g.flush();g.pose().popPose();
    }
    @Override protected void renderBg(GuiGraphics g,float partial,int mx,int my){
        super.renderBg(g,partial,mx,my);materialHits.clear();returnHits.clear();
        equipmentPane.render(g,menu,saved(),rules(),position,cangjian(),panelX-equipmentPane.width(),panelY,mx,my);
        if(socketing){renderSocket(g,mx,my);return;}
        if(extraction){renderExtraction(g);return;}
        for(String name:List.of("Image_Bg_376x500","Image_Bg_Title_376x500","Image_Bg_376x500_Ornament","Image_TextureL_376x500","Image_TextureR_376x500","Image_TabBg","Image_Line1","Image_EBarDivide1","Image_EBarDivide2","Image_EBarDivide","Image_DivideupgrateInfo_1_2","Image_GoldEB","Image_SilverEB","Image_CopperEB","Image_EnergyEB","Image_XiuweiEB"))image(g,name);
        for(String name:original.names())if(original.value(name,"._Parent","").equals("Handle_Bg_254x500")&&name.startsWith("Image_"))image(g,name);
        label(g,"Text_Title",caption("Text_Title"));var state=saved();var progress=state.progress(position);var box=rules().box(position);int level=rules().effectiveLevel(position,progress);
        label(g,"Text_EBarLv",box.name());label(g,"Text_EBarLv_Num",level+"/"+box.maximumLevel());
        label(g,"Text_EBarNewLv_Num",rules().atMaximum(position,progress)?"":Math.min(box.maximumLevel(),level+1)+"/"+box.maximumLevel());
        label(g,"Text_EBarGradeLimit",caption("Text_EBarGradeLimit"));var grade=rect("Text_EBarGradeLimit");String gradeText=caption("Text_EBarGradeLimit");var gradeFont=Jx3UiSkin.font(original.number("Text_EBarGradeLimit_Num","FontScheme",162));g.drawString(gradeFont,Integer.toString(box.maximumQuality()),grade.x()+Jx3UiSkin.font(162).width(gradeText)+2,grade.y(),0xFFE7E4D8,false);
        var selectedItem=menu.slots.get(menu.equipmentStart()+position.ordinal()).getItem();var itemRect=rect("Box_EquipmentBox");stack(g,selectedItem,itemRect);
        if(selectedItem.isEmpty())Jx3UiSkin.draw(g,"character/"+position.image.toLowerCase(Locale.ROOT),itemRect.x(),itemRect.y(),itemRect.width(),itemRect.height());
        label(g,"Text_Title2_0",caption("Text_Title2_0"));renderMaterials(g,mx,my);
        var q=quote();for(String label:List.of("Text_CostMoneyEB","Text_EnergyEB","Text_XiuweiEB","Text_SuccedTitle_0","Text_EBarPropertyTitle"))label(g,label,caption(label));
        label(g,"Text_GoldEB",q==null?"0":Integer.toString(q.copper()/10000));label(g,"Text_SilverEB",q==null?"0":Integer.toString(q.copper()/100%100));label(g,"Text_CopperEB",q==null?"0":Integer.toString(q.copper()%100));
        label(g,"Text_EnergyValueEB",q==null?"0":Integer.toString(q.vigor()));label(g,"Text_XiuweiValueEB",q==null?"0":Integer.toString(q.training()));
        String rate=q==null?"0.00%":String.format(Locale.ROOT,"%.2f%%",q.chance()*100d/Jx3RefiningRules.PROBABILITY_SCALE);
        var rateBox=rect("Text_SucceedRate_0");
        // Preserve the original position and font without truncating the percentage sign.
        Jx3OriginalText.drawBox(g,original,"Text_SucceedRate_0",rate,rateBox.x(),rateBox.y(),0,rateBox.height(),0xFFE7E4D8);
        start.active=!pending&&total()<=limit()&&!rules().atMaximum(position,progress)&&affordable(q)&&!RpgClient.inCombat();fill.active=!pending&&!rules().atMaximum(position,progress)&&total()<limit();
        renderProperties(g,selectedItem,level);
    }
    private void renderMaterials(GuiGraphics g,int mx,int my){
        syncMaterialControls();
        if(limit()==16){
            var units=new ArrayList<Integer>();selected.forEach((address,value)->{for(int i=0;i<value.count;i++)units.add(address);});
            for(int i=0;i<16;i++){var r=rect("Box_BarExpend"+i);var item=ItemStack.EMPTY;if(i<units.size()){int address=units.get(i);item=source(address).copy();item.setCount(1);materialHits.add(new MaterialHit(address,r));}stack(g,item,r);}
        }else{
            var area=expandedArea();
            for(String section:List.of("Image_SpecialBg","Image_SpecialAdd")){
                var local=original.within(section,"Handle_Special",0,0);var sprite=Jx3UiSkin.sprite("refine/"+section.toLowerCase(Locale.ROOT));
                if(sprite!=null)Jx3OriginalImage.draw(g,"refine/"+section.toLowerCase(Locale.ROOT),original.number(section,"ImageType",0),original.number(section,"Alpha",255),area.x()+px(80+local.x()),area.y()+px(local.y()),local.width()==0?px(sprite.width):px(local.width()),local.height()==0?px(sprite.height):px(local.height()),.5f);
            }
            var count=original.within("Text_RefineNum","Handle_Special",0,0);
            Jx3OriginalText.drawBox(g,original,"Text_RefineNum",total()+"/"+limit(),area.x()+px(80+count.x()),area.y()+px(count.y()),0,px(count.height()),0xFFE7E4D8);
            var groups=materialGroups();
            for(int i=materialScroll;i<Math.min(groups.size(),materialScroll+3);i++){
                var group=groups.get(i);int row=i-materialScroll;
                if(i%2==0)rowImage(g,"Image_Line",row);
                rowImage(g,"Image_StoneBg",row);rowImage(g,"Image_StartBg2",row);
                var r=materialRect("Box_SpecialStone",row);var item=group.item.copy();item.setCount(1);stack(g,item,r);materialHits.add(new MaterialHit(group.addresses.get(0),r));
                var title=materialRect("Text_DiamondTitle",row);
                g.drawString(Jx3UiSkin.font(original.number("Text_DiamondTitle","FontScheme",18)),materialTitle(item),title.x(),title.y(),0xFF000000|Jx3EquipmentQuality.color(RpgNativeStone.definition(item).quality()),false);
            }
        }
    }
    private void renderExtraction(GuiGraphics g){
        syncMaterialControls();
        for(String section:List.of("Image_Bg_376x500","Image_Bg_Title_376x500","Image_Bg_376x500_Ornament","Image_TextureL_376x500","Image_TextureR_376x500","Image_TabBg","Image_Line1",
                "Image_BarItemBg","Image_TipsBG","Image_Break_1","Image_Break_2","Image_TipsRule","Image_Cooper_1"))image(g,section);
        for(String section:original.names())if(original.value(section,"._Parent","").equals("Handle_BoxBg")&&section.startsWith("Image_"))image(g,section);
        label(g,"Text_Title",caption("Text_Title"));
        var progress=saved().progress(position);var box=rules().box(position);
        String name=Jx3UiSkin.originalText("REFINE_SLOT_NAME_"+(cangjian()&&position==Jx3EquipmentSlot.MELEE_WEAPON?"CANG_MELEE_WEAPON":position.name()),box.name());
        var title=rect("Text_BarItemName");
        Jx3OriginalText.drawBox(g,original,"Text_BarItemName",name,title.x(),title.y(),title.width(),title.height(),Jx3StrengthenGeometry.levelColor(progress,box.maximumQuality()));
        var icon=rect("Image_BarItemExtract");var sprite=Jx3UiSkin.sprite("refine/extract_"+position.name().toLowerCase(Locale.ROOT));
        if(sprite!=null)Jx3UiSkin.draw(g,"refine/extract_"+position.name().toLowerCase(Locale.ROOT),icon.x(),icon.y(),px(sprite.width),px(sprite.height));
        if(progress.level()>=6)image(g,progress.quality()<box.maximumQuality()?"Image_LeftRingSt_Limit":progress.level()==8?"Image_LeftRingSt_Max":"Image_LeftRingSt_Full");
        label(g,"Text_PendantSt",progress.level()+"/"+box.maximumLevel());
        label(g,"Text_TipsTitle",Jx3UiSkin.originalText("EXTRACT_EQUIP_QUALITY","").replace("<D0>",Integer.toString(progress.quality())));
        label(g,"Text_Money_1",caption("Text_Money_1"));label(g,"Text_FE_1",caption("Text_FE_1"));
        var quote=extractionQuote();int copper=quote==null?0:quote.copper(),gold=copper/10000,silver=copper/100%100;
        if(gold>0)image(g,"Image_Gold_1");if(silver>0||copper%100>0)image(g,"Image_Silver_1");
        label(g,"Text_Gold_1",gold==0?"":Integer.toString(gold));label(g,"Text_Silver_1",gold==0&&silver==0?"":Integer.toString(silver));label(g,"Text_Cooper_1",Integer.toString(copper%100));
        if(quote!=null){
            int index=1;
            try{for(var material:quote.materials()){
                var stack=RpgNativeStone.create(material.id(),material.count());var at=rect("Box_Item"+(index++)+"_1");
                Jx3UiSkin.drawItemIcon(g,stack,at.x(),at.y(),at.width());Jx3UiSkin.draw(g,Jx3UiSkin.itemQuality(stack),at.x(),at.y(),at.width(),at.height());
                if(stack.getCount()>1){String count=Integer.toString(stack.getCount());var font=Jx3UiSkin.font(18);g.drawString(font,count,at.x()+at.width()-font.width(count),at.y()+at.height()-8,0xFFFFFFFF,false);}
                returnHits.add(new ReturnHit(stack,at));
            }}catch(java.io.IOException|IllegalArgumentException unavailable){returnHits.clear();}
        }
        extract.active=quote!=null&&!pending&&!RpgClient.inCombat()&&RpgClient.state.has("copper")&&RpgClient.state.get("copper").getAsLong()>=copper;
    }
    private Jx3Layout socketLayout(int row){
        int count=rules().box(position).gems().size();
        return socketLayouts.computeIfAbsent(count,n->{
            var layouts=new ArrayList<Jx3Layout>();
            for(int i=0;i<Math.max(1,n);i++)layouts.add(Jx3SocketGeometry.row(original,n,i));
            return layouts;
        }).get(Math.min(row,Math.max(0,count-1)));
    }
    private Jx3Layout.Rect socketRect(String section,int row){var r=socketLayout(row).rectangle(section,0,0);return new Jx3Layout.Rect(panelX+px(r.x()),panelY+px(r.y()),px(r.width()),px(r.height()));}
    private void socketImage(GuiGraphics g,String section,int row){
        var r=socketRect(section,row);var sprite=Jx3UiSkin.sprite("refine/"+section.toLowerCase(Locale.ROOT));
        if(sprite!=null)Jx3OriginalImage.draw(g,"refine/"+section.toLowerCase(Locale.ROOT),original.number(section,"ImageType",0),original.number(section,"Alpha",255),r.x(),r.y(),r.width()==0?px(sprite.width):r.width(),r.height()==0?px(sprite.height):r.height(),.5f);
    }
    private void socketLabel(GuiGraphics g,String section,String text,int row,int color){
        if(!section.equals("Text_Desc")){Jx3OriginalText.draw(g,socketLayout(row),section,text,panelX,panelY,color);return;}
        var r=socketRect(section,row);var face=Jx3UiSkin.font(original.number(section,"FontScheme",18));
        String visible=r.width()>0?face.plainSubstrByWidth(text,r.width()):text;
        int align=original.number(section,"HAlign",0),vertical=original.number(section,"VAlign",0);
        float x=r.x()+(align==1?(r.width()-face.width(visible))/2f:align==2?r.width()-face.width(visible):0);
        float line=Jx3UiSkin.fontHeight(original.number(section,"FontScheme",18));
        float y=r.y()+(r.height()==0?0:vertical==1?(r.height()-line)/2f:vertical==2?r.height()-line:0);
        g.drawString(face,visible,x,y,color,false);
    }
    private List<RpgNetwork.SocketMaterial> socketMaterials(){
        var result=new ArrayList<RpgNetwork.SocketMaterial>();var used=new HashMap<Integer,Integer>();
        try{var state=sockets();for(var entry:socketSelected.entrySet()){
            var choice=entry.getValue();var item=source(choice.address);var stone=RpgNativeStone.definition(item);
            if(stone==null||!menu.slots.get(choice.address).isActive()||choice.fingerprint!=item.save(new CompoundTag()).hashCode()||used.merge(choice.address,1,Integer::sum)>item.getCount())return null;
            Jx3SocketRules.bundled().prepare(position,entry.getKey(),state.progress(position,entry.getKey()),stone.id());
            result.add(new RpgNetwork.SocketMaterial(entry.getKey(),choice.address,choice.fingerprint));
        }}catch(java.io.IOException|IllegalArgumentException unavailable){return null;}
        return result;
    }
    private void chooseSocketMaterial(int address){
        int count=rules().box(position).gems().size();if(pending||count==0)return;selectedSocket=Math.min(selectedSocket,count-1);
        var item=source(address);var stone=RpgNativeStone.definition(item);if(stone==null)return;
        try{Jx3SocketRules.bundled().prepare(position,selectedSocket,sockets().progress(position,selectedSocket),stone.id());}
        catch(java.io.IOException|IllegalArgumentException unavailable){notice("STR_FUSION_LEVEL_LOW");return;}
        long used=socketSelected.entrySet().stream().filter(row->row.getKey()!=selectedSocket&&row.getValue().address==address).count();
        if(used>=item.getCount())return;
        socketSelected.put(selectedSocket,new SocketSelection(address,item.save(new CompoundTag()).hashCode(),item.copyWithCount(1)));
        for(int i=1;i<=count;i++){int next=(selectedSocket+i)%count;if(!socketSelected.containsKey(next)){selectedSocket=next;break;}}
    }
    private void renderSocket(GuiGraphics g,int mx,int my){
        syncMaterialControls();
        for(String section:List.of("Image_Bg_376x500","Image_Bg_Title_376x500","Image_Bg_376x500_Ornament","Image_TextureL_376x500","Image_TextureR_376x500","Image_TabBg","Image_Line1"))image(g,section);
        label(g,"Text_Title",caption("Text_Title"));
        var state=sockets();var holes=rules().box(position).gems();
        socketApply.visible=!holes.isEmpty();
        if(holes.isEmpty()){
            socketApply.active=false;socketImage(g,"Image_Empty1",0);socketLabel(g,"Text_Empty",caption("Text_Empty"),0,0xFFC0C0C0);return;
        }
        for(String name:original.names())if(original.value(name,"._Parent","").equals("Handle_Title")){
            if(name.startsWith("Image_"))socketImage(g,name,0);
            else if(name.equals("Text_EqTitle"))socketLabel(g,name,Jx3UiSkin.originalText(Jx3SocketGeometry.titleKey(position,cangjian()),rules().box(position).name()),0,0xFFE7E4D8);
        }
        int amount=0,intensity=0;
        try{
            var sourceRules=Jx3SocketRules.bundled();
            var wornItems=new EnumMap<Jx3EquipmentSlot,Jx3EquipmentCatalog.Entry>(Jx3EquipmentSlot.class);
            for(var slot:Jx3EquipmentSlot.values()){
                var item=RpgNativeEquipment.definition(menu.slots.get(menu.equipmentStart()+slot.ordinal()).getItem());
                if(item!=null)wornItems.put(slot,item);
            }
            var derived=RpgClient.state.has("equipmentAttributes")?RpgClient.state.getAsJsonObject("equipmentAttributes"):null;
            boolean heavy=derived!=null&&derived.has("activeMelee")&&derived.get("activeMelee").getAsString().equals("BIG_SWORD");
            var summary=Jx3SocketSummary.calculate(sourceRules,wornItems,state,heavy);amount=summary.count();intensity=summary.intensity();
            for(String section:List.of("Image_DiamondSumBG","Image_DiamondSum","Image_Break_Diamon","Image_Break_Diamon2"))socketImage(g,section,0);
            for(String section:List.of("Text_NumName","Text_NumTitle","Text_LevelTitle"))socketLabel(g,section,caption(section),0,0xFFE7E4D8);
            socketLabel(g,"Text_DiamondSumNum",Integer.toString(amount),0,0xFFE7E4D8);socketLabel(g,"Text_DiamondSumLevel",Integer.toString(intensity),0,0xFFE7E4D8);
            var worn=RpgNativeEquipment.definition(menu.slots.get(menu.equipmentStart()+position.ordinal()).getItem());
            var attributes=Jx3EquipmentAssets.installed().attributes();
            for(var hole:holes){int row=hole.position();socketImage(g,"Image_SlotBg",row);
                var draft=socketSelected.get(row);var current=state.progress(position,row);var stone=sourceRules.diamond(current.enchant());
                ItemStack item=draft!=null?draft.item:stone==null?ItemStack.EMPTY:RpgNativeStone.create(stone.id(),1);
                var r=socketRect("Box_Slot",row);
                if(item.isEmpty())socketImage(g,"Image_BarBGBoxadd_0",row);
                else{Jx3UiSkin.drawItemIcon(g,item,r.x(),r.y(),r.width());Jx3UiSkin.draw(g,Jx3UiSkin.itemQuality(item),r.x(),r.y(),r.width(),r.height());returnHits.add(new ReturnHit(item,r));}
                int quality=draft==null?current.quality():hole.maximumQuality();int level=draft!=null?RpgNativeStone.definition(draft.item).level():stone==null?0:stone.level();
                String description=Jx3UiSkin.originalText("STR_SLOT_QUALITY_HIDE","");int color=0xFFC0C0C0;
                if(worn!=null){description="";var base=attributes.socketBase(worn,row);
                    if(base!=null){
                        if(level>0&&quality<worn.integer("Level")){description=Jx3UiSkin.originalText("STR_SLOT_QUALITY_LOW","");color=0xFFFF0000;}
                        else{var text=level==0?attributes.describeUnknown(base,Jx3UiSkin.originalText("STR_QUESTION_M","？")):attributes.describe(Jx3SocketAttributes.apply(rules(),base,level));description=text.stream().map(Jx3AttributeText.Fragment::text).reduce("",String::concat);if(level>0)color=0xFF00C800;}
                    }
                }
                socketLabel(g,"Text_Desc",description,row,color);
                if(quality>0)socketLabel(g,"Text_SlotLevelNum",Jx3UiSkin.originalText("STR_SLOT_QUALITY_LEVEL","").replace("<D0>",Integer.toString(quality)),row,0xFFC0C0C0);
            }
        }catch(java.io.IOException|IllegalArgumentException unavailable){com.mojang.logging.LogUtils.getLogger().debug("Original socket pane source unavailable",unavailable);}
        var choices=socketMaterials();socketApply.active=!pending&&stoneDrag==null&&!RpgClient.inCombat()&&choices!=null&&!choices.isEmpty()&&menu.getCarried().isEmpty();
        renderColored(g,mx,my);
    }
    private Jx3Layout colorLayout(int plan,int binding){
        var changes=new LinkedHashMap<String,Map<String,Integer>>();
        if(plan>0)changes.put("Handle_Stone",Map.of("Left",(plan-1)*original.number("Handle_Stone","Width",43),"Top",0));
        if(binding>0){changes.put("Handle_Plans",Map.of("Left",0,"Top",(binding-1)*original.number("Handle_Plans","Height",62)));changes.put("Handle_StonePlans",Map.of("Left",0,"Top",0));}
        return socketLayout(0).withNumbers(changes);
    }
    private Jx3Layout.Rect colorRect(String name,int plan,int binding){var r=colorLayout(plan,binding).rectangle(name,0,0);return new Jx3Layout.Rect(panelX+px(r.x()),panelY+px(r.y()),px(r.width()),px(r.height()));}
    private void colorImage(GuiGraphics g,Jx3Layout layout,String name){var b=layout.rectangle(name,0,0);var sprite=Jx3UiSkin.sprite("refine/"+name.toLowerCase(Locale.ROOT));if(sprite!=null)Jx3OriginalImage.draw(g,"refine/"+name.toLowerCase(Locale.ROOT),layout.number(name,"ImageType",0),layout.number(name,"Alpha",255),panelX+px(b.x()),panelY+px(b.y()),b.width()>0?px(b.width()):px(sprite.width),b.height()>0?px(b.height()):px(sprite.height),.5f);}
    private boolean below(String name,String ancestor){for(int i=0;i<64&&!name.isBlank();i++){if(name.equals(ancestor))return true;name=original.value(name,"._Parent","");}return false;}
    private ItemStack coloredStack(Jx3SocketState.Progress value)throws java.io.IOException{var stone=Jx3ColoredStoneCatalog.bundled().enchant(value.enchant());return stone==null?ItemStack.EMPTY:RpgNativeStone.create(stone.id(),1);}
    private ItemStack selectedWeapon(){return weaponPosition()?menu.slots.get(menu.equipmentStart()+position.ordinal()).getItem():ItemStack.EMPTY;}
    private String colorAnimationFrame(String name,long started){return started<0?null:Jx3UiSkin.animationFrame("refine/"+name.toLowerCase(Locale.ROOT),System.nanoTime()/1_000_000L-started,original.number(name,"LoopCount",1));}
    private void colorAnimation(GuiGraphics g,Jx3Layout layout,String name,long started){
        String frame=colorAnimationFrame(name,started);if(frame==null)return;var at=layout.rectangle(name,0,0);
        Jx3UiSkin.draw(g,frame,panelX+px(at.x()),panelY+px(at.y()),px(at.width()),px(at.height()));
    }
    private boolean colorHover(Jx3Layout.Rect at,int mx,int my){return bindingPopup==null&&smallBag==null&&confirmation==null&&stoneDrag==null&&!bagModalOpen()&&at.contains(mx,my);}
    private void renderColored(GuiGraphics g,int mx,int my){
        if(coloredApply==null)return;coloredApply.visible=weaponPosition();if(!weaponPosition())return;
        var state=colored();var layout=colorLayout(0,0);
        for(String name:original.names())if(below(name,"Wnd_Stone")){if(name.startsWith("Image_"))colorImage(g,layout,name);else if(name.startsWith("Text_"))Jx3OriginalText.draw(g,layout,name,caption(name),panelX,panelY,0xFFE7E4D8);}
        for(String name:List.of("Image_Bg","Image_Bg1","Image_Bg2","Image_DiamondBg"))colorImage(g,layout,name);
        Jx3OriginalText.draw(g,layout,"Text_WeaponBd",caption("Text_WeaponBd"),panelX,panelY,0xFFE7E4D8);
        try{
            for(int i=1;i<=Jx3ColoredStoneState.PLANS;i++){
                var row=colorLayout(i,0);colorImage(g,row,"Image_Normal");var item=coloredStack(state.progress(i));var at=colorRect("Box_Stone",i,0);
                if(!item.isEmpty()){Jx3UiSkin.drawItemIcon(g,item,at.x(),at.y(),at.width());Jx3UiSkin.draw(g,Jx3UiSkin.itemQuality(item),at.x(),at.y(),at.width(),at.height());returnHits.add(new ReturnHit(item,at));}
                if(colorHover(colorRect("Handle_Stone",i,0),mx,my))colorImage(g,row,"Image_StoneOn");
                if(coloredPlan==i)colorAnimation(g,row,"Animate_StoneSel",animationEpoch);
            }
            var weapon=RpgNativeEquipment.definition(selectedWeapon());int shown=coloredPlan>0?coloredPlan:state.activePlan(weapon);
            var value=state.progress(shown);var item=coloredSelection==null?coloredStack(value):coloredSelection.item;
            var box=colorRect("Box_Diamond",0,0);
            if(item.isEmpty())colorImage(g,layout,"Image_BarBGBoxadd_1");else{
                Jx3UiSkin.drawItemIcon(g,item,box.x(),box.y(),box.width());Jx3UiSkin.draw(g,Jx3UiSkin.itemQuality(item),box.x(),box.y(),box.width(),box.height());returnHits.add(new ReturnHit(item,box));
                var material=RpgNativeStone.materialDefinition(item);int enchant=coloredSelection==null?value.enchant():Integer.parseInt(material.effective().get("EnchantID"));
                int quality=coloredSelection==null?value.quality():rules().integerConstant("ColorDiamondLevel");
                var effects=Jx3ColoredStoneAttributes.resolve(enchant);var textLayout=layout.withNumbers(Map.of("Text_DiamondName",Map.of("Top",0),"Handle_DiamondAttrs",Map.of("Top",28),"Text_DiamondTips",Map.of("Top",28+effects.size()*20),"Text_DiamondLowTips",Map.of("Top",28)));
                var nameBox=textLayout.rectangle("Text_DiamondName",0,0);var nameFont=Jx3UiSkin.font(original.number("Text_DiamondName","FontScheme",162));
                g.drawString(nameFont,nameFont.plainSubstrByWidth(item.getHoverName().getString(),px(nameBox.width())),panelX+px(nameBox.x()),panelY+px(nameBox.y())+(px(nameBox.height())-Jx3UiSkin.fontHeight(162))/2,0xFF000000|Jx3EquipmentQuality.color(material.quality()),false);
                var derived=RpgClient.state.has("equipmentAttributes")?RpgClient.state.getAsJsonObject("equipmentAttributes"):null;
                var active=derived!=null&&derived.has("coloredStone")?derived.getAsJsonObject("coloredStone"):null;
                boolean same=coloredSelection==null&&active!=null&&active.get("enchant").getAsInt()==enchant&&state.activePlan(weapon)==shown
                        &&derived.has("activeMelee")&&derived.get("activeMelee").getAsString().equals(position.name());
                if(weapon!=null&&quality<weapon.integer("Level"))Jx3OriginalText.draw(g,textLayout,"Text_DiamondLowTips",Jx3UiSkin.originalText("STR_SLOT_QUALITY_LOW",""),panelX,panelY,0xFFFF0000);
                else for(int i=0;i<effects.size();i++){
                    var row=textLayout.withNumbers(Map.of("Handle_DiamondAttr",Map.of("Top",i*20)));
                    String text=Jx3EquipmentAssets.installed().attributes().describe(effects.get(i).attribute()).stream().map(Jx3AttributeText.Fragment::text).reduce("",String::concat);
                    boolean on=same&&i<active.getAsJsonArray("active").size()&&active.getAsJsonArray("active").get(i).getAsBoolean();var at=row.rectangle("Text_DiamondAttr",0,0);
                    g.drawString(Jx3UiSkin.font(original.number("Text_DiamondAttr","FontScheme",18)),text,panelX+px(at.x()),panelY+px(at.y()),on?0xFF00C800:0xFFC0C0C0,false);
                }
                Jx3OriginalText.draw(g,textLayout,"Text_DiamondTips",Jx3UiSkin.originalText("STR_SLOT_QUALITY_LEVEL","").replace("<D0>",Integer.toString(quality)),panelX,panelY,0xFFC0C0C0);
            }
            colorAnimation(g,layout,"Animate_Diamond",coloredBurst);
            if(weaponPlans)renderWeaponBindings(g,state,mx,my);
        }catch(java.io.IOException|IllegalArgumentException unavailable){com.mojang.logging.LogUtils.getLogger().debug("Original colored stone source unavailable",unavailable);}
        coloredApply.active=!pending&&!RpgClient.inCombat()&&coloredPlan>0&&coloredSelectionValid();
    }
    private boolean coloredSelectionValid(){if(coloredSelection==null)return false;var item=source(coloredSelection.address);var material=RpgNativeStone.materialDefinition(item);return menu.slots.get(coloredSelection.address).isActive()&&material!=null&&material.genre()==11&&item.save(new CompoundTag()).hashCode()==coloredSelection.fingerprint;}
    private void confirmColored(){
        if(pending||coloredPlan==0||!coloredSelectionValid())return;
        var request=new RpgNetwork.ColoredMount(menu.containerId,colored().revision,coloredPlan,coloredSelection.address,coloredSelection.fingerprint);
        confirmation=new Jx3MessageDialog(Jx3UiSkin.originalText("tActivation_MOUNT_COLOR_DIAMOND","").replace("<D0>",Integer.toString(coloredPlan)),Jx3UiSkin.originalText("STR_HOTKEY_SURE",""),Jx3UiSkin.originalText("STR_HOTKEY_CANCEL",""),width,height,
                ()->{confirmation=null;pending=true;coloredBurst=System.nanoTime()/1_000_000L;RpgNetwork.CHANNEL.sendToServer(request);},()->confirmation=null);
    }
    private void renderWeaponBindings(GuiGraphics g,Jx3ColoredStoneState state,int mx,int my)throws java.io.IOException{
        for(String name:original.names())if(name.startsWith("Image_")&&below(name,"Wnd_WeaponPlan")&&!below(name,"Handle_Plans"))colorImage(g,colorLayout(0,0),name);
        for(int i=1;i<=Jx3ColoredStoneState.BINDINGS;i++){
            var layout=colorLayout(0,i);for(String name:List.of("Image_PlanBG","Image_Wbg","Image_BKS1"))colorImage(g,layout,name);
            if(colorHover(colorRect("Handle_Weapon",0,i),mx,my))colorImage(g,layout,"Image_WeaponOn");
            var binding=state.binding(i);if(binding==null)continue;
            var weapon=RpgNativeEquipment.create(binding.table(),binding.item());var at=colorRect("Box_Weapon",0,i);Jx3UiSkin.drawItemIcon(g,weapon,at.x(),at.y(),at.width());returnHits.add(new ReturnHit(weapon,at));
            var title=layout.rectangle("Text_Weapon",0,0);var face=Jx3UiSkin.font(original.number("Text_Weapon","FontScheme",18));g.drawString(face,face.plainSubstrByWidth(weapon.getHoverName().getString(),px(145)),panelX+px(title.x()),panelY+px(title.y()),0xFFE7E4D8,false);
            var stone=coloredStack(state.progress(binding.plan()));var box=colorRect("Box_Stone1",0,i);
            if(!stone.isEmpty()){Jx3UiSkin.drawItemIcon(g,stone,box.x(),box.y(),box.width());returnHits.add(new ReturnHit(stone,box));}
        }
    }
    private List<Jx3SmallBagPanel.Entry> coloredEntries(){
        var entries=new ArrayList<Jx3SmallBagPanel.Entry>();
        if(pickerType==3){var state=colored();var binding=state.binding(pickerBinding);for(int i=1;i<=4;i++)try{var item=coloredStack(state.progress(i));entries.add(new Jx3SmallBagPanel.Entry(i,0,item,!item.isEmpty(),binding!=null&&binding.plan()==i&&!item.isEmpty()));}catch(java.io.IOException unavailable){return List.of();}return entries;}
        for(int address:RpgBagStorage.itemAddresses()){
            var slot=menu.slots.get(address);var item=slot.getItem();if(!slot.isActive())continue;
            var material=RpgNativeStone.materialDefinition(item);
            if(material!=null&&material.genre()==11)entries.add(new Jx3SmallBagPanel.Entry(address,item.save(new CompoundTag()).hashCode(),item.copy(),true));
        }
        return List.copyOf(entries);
    }
    private void openColoredPicker(int type,int binding,Jx3Layout.Rect at){
        if(pending||!menu.getCarried().isEmpty())return;if(type==1&&coloredPlan==0){notice("tActivation_NO_SELECT_BOX");return;}
        blurMaterial();for(var child:children())if(child instanceof EditBox edit)edit.setFocused(false);setFocused(null);
        pickerType=type;pickerBinding=binding;
        smallBag=new Jx3SmallBagPanel(at,width,height,coloredEntries(),entry->{
            int selectedType=pickerType;smallBag=null;
            if(selectedType==1){var item=source(entry.address());var material=RpgNativeStone.materialDefinition(item);if(material!=null&&material.genre()==11&&entry.fingerprint()==item.save(new CompoundTag()).hashCode())coloredSelection=new SocketSelection(entry.address(),entry.fingerprint(),item.copyWithCount(1));}
            else {var saved=colored().binding(binding);if(saved!=null)sendColoredBind(binding,new Jx3EquipmentCatalog.Entry(saved.table(),saved.item(),0,Map.of(),Map.of()),saved.plan()==entry.address()?0:entry.address(),-2,0);}
        },()->smallBag=null,type==3);
    }
    private void sendColoredBind(int binding,Jx3EquipmentCatalog.Entry weapon,int plan,int address,int fingerprint){
        if(pending||binding<1||binding>6)return;pending=true;
        RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.ColoredBind(menu.containerId,colored().revision,binding,weapon==null?0:weapon.table(),weapon==null?0:weapon.id(),plan,address,fingerprint,position));
    }
    @Override protected void slotClicked(net.minecraft.world.inventory.Slot slot,int id,int button,net.minecraft.world.inventory.ClickType type){
        noteBagSlot(slot,id,button,type);
        super.slotClicked(slot,id,button,type);
    }
    void noteBagSlot(net.minecraft.world.inventory.Slot slot,int id,int button,net.minecraft.world.inventory.ClickType type){
        if(menu.getCarried().isEmpty()){
            bindingSource=null;
            if(slot!=null&&slot.isActive()&&button==0&&type==net.minecraft.world.inventory.ClickType.PICKUP
                    &&!bagInteractionMode()&&RpgBagStorage.itemAddresses().contains(id)){
                var item=slot.getItem();var weapon=RpgNativeEquipment.definition(item);
                if(weapon!=null&&weapon.table()==6&&weapon.integer("SubType")==0&&item.getCount()==1)
                    bindingSource=new BindingSource(id,item.save(new CompoundTag()).hashCode(),colored().revision);
            }
        }
    }
    private void bindHeldWeapon(int binding){
        var source=bindingSource;var held=menu.getCarried();
        if(pending||source==null||held.isEmpty()||held.save(new CompoundTag()).hashCode()!=source.fingerprint)return;
        pending=true;
        RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.ColoredBindHeld(menu.containerId,source.revision,binding,source.address,source.fingerprint));
    }
    private void finishNativeBindingGesture(){
        var input=(com.ultimate_kevin.mirror_moon_engine.mixin.ContainerInputAccessor)(Object)this;
        input.mirrorMoon$setSkipNextRelease(false);input.mirrorMoon$setQuickCrafting(false);input.mirrorMoon$setLastClickTime(0);
    }
    private void openBindingPopup(int binding,double x,double y){
        var state=colored();if(pending||state.binding(binding)==null)return;
        blurMaterial();for(var child:children())if(child instanceof EditBox edit)edit.setFocused(false);setFocused(null);
        // Capture the displayed revision so a stale menu cannot delete a replacement binding.
        var request=new RpgNetwork.ColoredBind(menu.containerId,state.revision,binding,0,0,0,-2,0,position);
        bindingPopup=Jx3PopupMenu.rich(List.of(Jx3PopupMenu.Entry.item(Jx3UiSkin.originalText("STR_DELETE",""),true,()->{
            bindingPopup=null;if(!pending){pending=true;RpgNetwork.CHANNEL.sendToServer(request);}
        })),(int)Math.round(x),(int)Math.round(y),width,height);
    }
    private boolean coloredInteractive(double x,double y){
        if(colorRect("Handle_WeaponBd",0,0).contains(x,y)||colorRect("Box_Diamond",0,0).contains(x,y))return true;
        for(int i=1;i<=4;i++)if(colorRect("Box_Stone",i,0).contains(x,y))return true;
        if(weaponPlans)for(int i=1;i<=6;i++)if(colorRect("Box_Weapon",0,i).contains(x,y)||colorRect("Box_Stone1",0,i).contains(x,y))return true;
        return false;
    }
    private boolean clickColored(double x,double y,int button){
        if(colorRect("Handle_WeaponBd",0,0).contains(x,y)){
            if(button==0&&!pending){weaponPlans=!weaponPlans;panelX=Math.max(equipmentPane.width(),Math.min(width-panelWidth(),panelX));rebuildControls();}return true;
        }
        for(int i=1;i<=4;i++)if(colorRect("Box_Stone",i,0).contains(x,y)){
            if(button==0&&!pending){
                coloredPlan=coloredPlan==i?0:i;
                var weapon=RpgNativeEquipment.definition(selectedWeapon());var state=colored();
                if(coloredPlan>0&&state.progress(i).enchant()>0&&weapon!=null&&coloredSelection==null){
                    int index=state.availableBinding(weapon);
                    if(index==0)notice("tActivation_WEAPON_BIND_FULL");
                    else if(state.activePlan(weapon)!=i)sendColoredBind(index,weapon,i,-1,selectedWeapon().save(new CompoundTag()).hashCode());
                }
            }return true;
        }
        if(colorRect("Box_Diamond",0,0).contains(x,y)){
            if(!pending){if(button==1)coloredSelection=null;else if(button==0){if(coloredSelection!=null)beginStoneDrag(coloredSelection.address,-2,colorRect("Box_Diamond",0,0).width(),x,y);else openColoredPicker(1,0,colorRect("Box_Diamond",0,0));}}return true;
        }
        if(weaponPlans)for(int i=1;i<=6;i++){
            if(colorRect("Box_Weapon",0,i).contains(x,y)){
                if(!pending){if(button==1&&menu.getCarried().isEmpty())openBindingPopup(i,x,y);else if(button==0)bindHeldWeapon(i);}return true;
            }
            if(colorRect("Box_Stone1",0,i).contains(x,y)){if(button==0&&!pending&&colored().binding(i)!=null)openColoredPicker(3,i,colorRect("Box_Stone1",0,i));return true;}
        }
        for(int address:RpgBagStorage.itemAddresses()){
            var slot=menu.slots.get(address);var material=RpgNativeStone.materialDefinition(slot.getItem());
            if(slot.isActive()&&material!=null&&material.genre()==11&&x>=leftPos+slot.x&&x<leftPos+slot.x+16&&y>=topPos+slot.y&&y<topPos+slot.y+16){
                if(!pending){if(button==0)beginStoneDrag(address,-3,20,x,y);else if(button==1&&coloredSelection!=null&&coloredSelection.address==address)coloredSelection=null;}return true;
            }
        }
        return false;
    }
    private void confirmSocket(){
        var materials=socketMaterials();if(pending||stoneDrag!=null||materials==null||materials.isEmpty())return;
        var request=new RpgNetwork.SocketAttempt(menu.containerId,position,sockets().revision,materials);
        String message=Jx3UiSkin.originalText("tActivation_MESSAGE","");if(message.isBlank())return;
        confirmation=new Jx3MessageDialog(message,Jx3UiSkin.originalText("STR_HOTKEY_SURE","确定"),Jx3UiSkin.originalText("STR_HOTKEY_CANCEL","取消"),width,height,
                ()->{confirmation=null;pending=true;RpgNetwork.CHANNEL.sendToServer(request);},()->confirmation=null);
    }
    private List<Jx3SmallBagPanel.Entry> pickerEntries(){
        if(pickerType!=0)return coloredEntries();
        var sources=new ArrayList<Jx3StonePicker.Source>();
        for(int address:RpgBagStorage.itemAddresses()){
            var slot=menu.slots.get(address);var item=slot.getItem();var stone=RpgNativeStone.definition(item);if(!slot.isActive()||stone==null)continue;
            int used=pickerHole<0?selected.containsKey(address)?selected.get(address).count:0:(int)socketSelected.values().stream().filter(value->value.address==address).count();
            sources.add(new Jx3StonePicker.Source(address,stone.id(),stone.bound(),item.getCount(),used));
        }
        var result=new ArrayList<Jx3SmallBagPanel.Entry>();
        try{for(var entry:Jx3StonePicker.entries(sources)){
            var item=entry.address()<0?RpgNativeStone.create(entry.id(),1):source(entry.address()).copy();
            result.add(new Jx3SmallBagPanel.Entry(entry.address(),item.save(new CompoundTag()).hashCode(),item,entry.enabled()));
        }}catch(java.io.IOException|IllegalArgumentException unavailable){return List.of();}
        return result;
    }
    private boolean validPickerEntry(Jx3SmallBagPanel.Entry entry){return entry.address()>=0&&menu.slots.get(entry.address()).isActive()&&RpgNativeStone.definition(source(entry.address()))!=null&&entry.fingerprint()==source(entry.address()).save(new CompoundTag()).hashCode();}
    private void openPicker(Jx3Layout.Rect at,int hole){
        if(pending||!menu.getCarried().isEmpty())return;
        pickerType=0;
        blurMaterial();for(var child:children())if(child instanceof EditBox edit)edit.setFocused(false);setFocused(null);pickerHole=hole;
        smallBag=new Jx3SmallBagPanel(at,width,height,pickerEntries(),entry->{
            if(!validPickerEntry(entry)){smallBag=null;return;}
            if(pickerHole>=0){selectedSocket=pickerHole;smallBag=null;chooseSocketMaterial(entry.address());return;}
            int used=selected.containsKey(entry.address())?selected.get(entry.address()).count:0,available=source(entry.address()).getCount()-used;
            if(available<=1){add(entry.address(),1);smallBag=null;return;}
            pickerQuantity=new Jx3NumberDialog(available,width,height,count->{pickerQuantity=null;if(validPickerEntry(entry))add(entry.address(),count);smallBag=null;},()->pickerQuantity=null);
            pickerQuantity.initial(1);
        },()->smallBag=null);
    }
    private void beginStoneDrag(int address,int origin,int size,double x,double y){var item=source(address);stoneDrag=new StoneDrag(address,item.save(new CompoundTag()).hashCode(),origin,size,item.copyWithCount(1),x,y);}
    private void finishStoneDrag(double x,double y){
        var drag=stoneDrag;stoneDrag=null;if(drag==null)return;
        if(drag.fingerprint!=source(drag.address).save(new CompoundTag()).hashCode())return;
        var material=RpgNativeStone.materialDefinition(drag.item);
        if(material!=null&&material.genre()==11){
            if(!drag.started&&drag.origin==-2){openColoredPicker(1,0,colorRect("Box_Diamond",0,0));return;}
            if(!drag.started||colorRect("Box_Diamond",0,0).contains(x,y)){
                if(coloredPlan==0)notice("tActivation_NO_SELECT_BOX");
                else coloredSelection=new SocketSelection(drag.address,drag.fingerprint,drag.item);
            }return;
        }
        if(!drag.started){if(drag.origin>=0)openPicker(socketRect("Box_Slot",drag.origin),drag.origin);else chooseSocketMaterial(drag.address);return;}
        for(var hole:rules().box(position).gems())if(socketRect("Image_SlotBg",hole.position()).contains(x,y)){selectedSocket=hole.position();chooseSocketMaterial(drag.address);return;}
    }
    private static int materialKey(ItemStack item){var stone=RpgNativeStone.definition(item);return stone==null?-1:stone.level()*2-(stone.bound()?1:0);}
    private static String materialTitle(ItemStack item){
        var stone=RpgNativeStone.definition(item);if(stone==null)return "";
        return Jx3UiSkin.originalText("STR_DAIMOND_TITLE","").replace("<D0>",Jx3UiSkin.originalText("STR_NUMBER."+stone.level(),""))
                +(stone.bound()?"":Jx3UiSkin.originalText("STR_DAIMOND_BIND",""));
    }
    private List<MaterialGroup> materialGroups(){
        var counts=new TreeMap<Integer,Integer>();var addresses=new LinkedHashMap<Integer,List<Integer>>();
        for(var entry:selected.entrySet()){
            var item=source(entry.getKey());if(RpgNativeStone.definition(item)==null)continue;
            int key=materialKey(item);counts.merge(key,entry.getValue().count,Integer::sum);addresses.computeIfAbsent(key,ignored->new ArrayList<>()).add(entry.getKey());
        }
        var groups=new ArrayList<MaterialGroup>();
        counts.forEach((key,count)->{
            var cells=addresses.get(key);var item=source(cells.get(0));int available=0;
            for(int address:RpgBagStorage.itemAddresses())if(menu.slots.get(address).isActive()&&materialKey(source(address))==key)available+=source(address).getCount();
            groups.add(new MaterialGroup(key,item,List.copyOf(cells),count,available));
        });return groups;
    }
    private Jx3Layout.Rect materialRect(String section,int row){
        var local=original.within(section,"Wnd_Special_Level",0,0);var area=expandedArea();var container=original.within("WndContainer_Special_Level","WndScroll_Special",0,0);
        return new Jx3Layout.Rect(area.x()+px(container.x()+local.x()),area.y()+px(container.y()+local.y()+row*original.number("Wnd_Special_Level","Height",54)),px(local.width()),px(local.height()));
    }
    private Jx3Layout.Rect expandedArea(){
        // Both mutually exclusive material views occupy the original expenditure region.
        // WndScroll coordinates cannot be summed like the Handle hierarchy in this adapter.
        var regular=rect("Handle_BarExpend");
        return new Jx3Layout.Rect(regular.x()-px(original.number("Handle_BarExpend","Left",82)),regular.y(),px(original.number("WndScroll_Special","Width",371)),regular.height());
    }
    private void rowImage(GuiGraphics g,String section,int row){
        var r=materialRect(section,row);Jx3OriginalImage.draw(g,"refine/"+section.toLowerCase(Locale.ROOT),original.number(section,"ImageType",0),original.number(section,"Alpha",255),r.x(),r.y(),r.width(),r.height(),.5f);
    }
    private void changeMaterial(int key,int wanted){
        if(pending)return;var group=materialGroups().stream().filter(value->value.key==key).findFirst().orElse(null);if(group==null)return;
        int target=Math.max(0,Math.min(wanted,Math.min(group.available,limit()-total()+group.count)));
        int difference=target-group.count;
        if(difference<0){
            int remaining=-difference;var cells=new ArrayList<>(group.addresses);Collections.reverse(cells);
            for(int address:cells){var old=selected.get(address);int amount=Math.min(remaining,old.count);if(amount==old.count)selected.remove(address);else selected.put(address,new Selection(old.count-amount,old.fingerprint));remaining-=amount;if(remaining==0)break;}
        }else if(difference>0){
            for(int address:RpgBagStorage.itemAddresses())if(menu.slots.get(address).isActive()&&materialKey(source(address))==key){int before=total();add(address,difference);difference-=total()-before;if(difference==0)break;}
        }
    }
    private Jx3OriginalButton materialButton(String section,int row,Runnable action){
        var r=materialRect(section,row);return addRenderableWidget(new Jx3OriginalButton(r.x(),r.y(),r.width(),r.height(),"refine/"+section.toLowerCase(Locale.ROOT),"",action));
    }
    private void syncMaterialControls(){
        var groups=!socketing&&!extraction&&limit()>16?materialGroups():List.<MaterialGroup>of();materialScroll=Math.min(materialScroll,Math.max(0,groups.size()-3));
        var visible=groups.subList(materialScroll,Math.min(groups.size(),materialScroll+3));var keys=visible.stream().map(MaterialGroup::key).toList();
        if(!keys.equals(visibleMaterialKeys)||panelX!=rowPanelX||panelY!=rowPanelY||rowScroll!=materialScroll){
            for(var row:materialRows){if(getFocused()==row.input)setFocused(null);removeWidget(row.input);removeWidget(row.reduce);removeWidget(row.increase);removeWidget(row.delete);}
            materialRows.clear();visibleMaterialKeys=keys;rowPanelX=panelX;rowPanelY=panelY;rowScroll=materialScroll;
            for(int i=0;i<visible.size();i++){
                var group=visible.get(i);var key=group.key;var input=addRenderableWidget(new Jx3OriginalNumberField(original,"Edit_StoneN",materialRect("Edit_StoneN",i)));
                input.setValue(Integer.toString(group.count));
                input.setResponder(value->{
                    if(updatingMaterialField||value.isEmpty())return;int number;try{number=Integer.parseInt(value);}catch(NumberFormatException invalid){return;}
                    changeMaterial(key,number);int actual=materialGroups().stream().filter(g->g.key==key).mapToInt(MaterialGroup::count).findFirst().orElse(0);
                    if(!value.isEmpty()&&number!=actual){updatingMaterialField=true;input.setValue(Integer.toString(actual));updatingMaterialField=false;}
                });
                var reduce=materialButton("Btn_Reduce",i,()->changeMaterial(key,materialCount(key)-1));
                var increase=materialButton("Btn_Increase",i,()->changeMaterial(key,materialCount(key)+1));
                var delete=materialButton("Btn_Delete",i,()->changeMaterial(key,0));
                materialRows.add(new MaterialRow(key,input,reduce,increase,delete));
            }
        }
        for(int i=0;i<materialRows.size();i++){
            var row=materialRows.get(i);var group=visible.get(i);row.input.active=!pending;
            if(!row.input.isFocused()&&!row.input.getValue().equals(Integer.toString(group.count))){updatingMaterialField=true;row.input.setValue(Integer.toString(group.count));updatingMaterialField=false;}
            row.reduce.active=!pending&&group.count>0;row.increase.active=!pending&&group.count<group.available&&total()<limit();row.delete.active=!pending;
        }
    }
    private int materialCount(int key){return materialGroups().stream().filter(g->g.key==key).mapToInt(MaterialGroup::count).findFirst().orElse(0);}
    private MaterialRow focusedMaterial(){return materialRows.stream().filter(row->row.input.isFocused()).findFirst().orElse(null);}
    private void blurMaterial(){
        for(var row:materialRows)if(row.input.isFocused()){
            if(row.input.getValue().isEmpty())changeMaterial(row.key,0);
            row.input.setFocused(false);if(getFocused()==row.input)setFocused(null);
        }
    }
    private void renderProperties(GuiGraphics g,ItemStack item,int level){
        var definition=RpgNativeEquipment.definition(item);if(definition==null)return;
        try{
            int current=Jx3RefiningAttributes.effectiveLevel(definition,saved().progress(position),0),next=Math.min(definition.integer("MaxStrengthLevel"),level+1);
            var attributes=Jx3EquipmentAssets.installed().attributes();var board=rect("Handle_EBarBoard");int y=board.y();
            for(var base:attributes.resolve(definition).attributes()){
                var old=Jx3RefiningAttributes.apply(rules(),base,current);var refined=Jx3RefiningAttributes.apply(rules(),base,next);String difference=attributes.strengthDifference(old,refined);if(difference.isBlank())continue;
                for(var line:attributes.describe(old)){
                    if(y+10>board.y()+board.height())return;
                    var text=RpgNativeEquipmentItem.attributeLine(line);text.append(RpgNativeEquipmentItem.attributeLine(new Jx3AttributeText.Fragment(Jx3UiSkin.originalText("STR_ADD_VALUE2","").replace("<D0>",difference),192)));
                    g.drawString(Jx3UiSkin.font(line.fontScheme()),text,board.x(),y,0xFFE7E4D8,false);y+=10;
                }
            }
        }catch(java.io.IOException|IllegalArgumentException unavailable){/* Keep the real item and source data intact. */}
    }
    @Override protected void renderContents(GuiGraphics g,int mx,int my,float partial){
        if(smallBag!=null)smallBag.update(pickerEntries());
        if(seenResult!=RpgClient.refiningResult){seenResult=RpgClient.refiningResult;if(seenResult.has("menu")&&seenResult.get("menu").getAsInt()==menu.containerId){pending=false;if(seenResult.get("accepted").getAsBoolean()){selected.clear();socketSelected.clear();coloredSelection=null;if(seenResult.has("kind")&&seenResult.get("kind").getAsString().equals("colored"))coloredPlan=0;}}}
        super.renderContents(g,mx,my,partial);
        boolean showItemTips=!slotStatesBlocked()&&smallBag==null&&stoneDrag==null;
        if(showItemTips)for(var hit:returnHits)if(hit.bounds.contains(mx,my))g.renderTooltip(font,hit.item,mx,my);
        if(showItemTips)for(var hit:materialHits)if(hit.bounds.contains(mx,my)&&!source(hit.address).isEmpty())g.renderTooltip(font,source(hit.address),mx,my);
        if(showItemTips){
            var hovered=equipmentPane.hit(mx,my,cangjian(),panelX-equipmentPane.width(),panelY);
            if(hovered==null&&!socketing&&!extraction&&rect("Box_EquipmentBox").contains(mx,my))hovered=position;
            if(hovered!=null){var item=menu.slots.get(menu.equipmentStart()+hovered.ordinal()).getItem();if(!item.isEmpty()){
                tooltipPosition=hovered;try{g.renderTooltip(font,item,mx,my);}finally{tooltipPosition=null;}
            }}
        }
        if(smallBag!=null&&pickerQuantity==null)smallBag.render(g,mx,my,partial);
        if(pickerQuantity!=null)pickerQuantity.render(g,mx,my,partial);
        if(bindingPopup!=null)bindingPopup.render(g,mx,my);
        if(!Jx3DesktopScreen.owns(this))renderStoneDrag(g,mx,my);
        if(confirmation!=null)confirmation.render(g,mx,my,partial);
    }
    void renderStoneDrag(GuiGraphics g,double x,double y){
        if(stoneDrag==null||!stoneDrag.started)return;
        g.flush();g.pose().pushPose();g.pose().translate(0,0,900);Jx3UiSkin.drawItemIcon(g,stoneDrag.item,(int)Math.round(x-stoneDrag.size/2d),(int)Math.round(y-stoneDrag.size/2d),stoneDrag.size);g.flush();g.pose().popPose();
    }
    void cancelStoneDrag(){stoneDrag=null;}
    boolean bagPress(int address,int button,double x,double y,int size){
        if(!menu.getCarried().isEmpty()||extraction)return false;
        var item=source(address);var stone=RpgNativeStone.definition(item);var material=RpgNativeStone.materialDefinition(item);
        if(socketing){
            if(weaponPosition()&&material!=null&&material.genre()==11){
                if(!pending){if(button==0)beginStoneDrag(address,-3,size,x,y);else if(button==1&&coloredSelection!=null&&coloredSelection.address==address)coloredSelection=null;}return true;
            }
            if(stone==null)return false;
            if(!pending){if(button==0)beginStoneDrag(address,-1,size,x,y);else if(button==1){var key=socketSelected.entrySet().stream().filter(row->row.getValue().address==address).map(Map.Entry::getKey).reduce((a,b)->b);key.ifPresent(socketSelected::remove);}}return true;
        }
        if(stone==null)return false;
        if(button==1)remove(address);else if(button==0)add(address,hasShiftDown()?limit():1);return true;
    }
    @Override protected void renderTooltip(GuiGraphics g,int mx,int my){if(bindingPopup==null&&smallBag==null&&stoneDrag==null)super.renderTooltip(g,mx,my);}
    private void add(int address,int amount){
        if(pending||amount<=0)return;var item=source(address);if(RpgNativeStone.definition(item)==null)return;
        var old=selected.get(address);int previous=old==null?0:old.count;int count=Math.min(item.getCount()-previous,Math.min(amount,limit()-total()));
        if(count>0)selected.put(address,new Selection(previous+count,item.save(new CompoundTag()).hashCode()));
    }
    private void remove(int address){var old=selected.get(address);if(old==null||pending)return;if(old.count<=1)selected.remove(address);else selected.put(address,new Selection(old.count-1,old.fingerprint));}
    private void fill(){
        if(pending||rules().atMaximum(position,saved().progress(position))||total()>=limit())return;
        var available=new ArrayList<Jx3RefiningPlanner.Source>();int order=0;
        for(int address:RpgBagStorage.itemAddresses()){
            var slot=menu.slots.get(address);var stone=RpgNativeStone.definition(slot.getItem());
            if(stone!=null&&slot.isActive())available.add(new Jx3RefiningPlanner.Source(address,order,stone.level(),stone.bound(),slot.getItem().getCount()));order++;
        }
        try{
            var plan=new Jx3RefiningPlanner(rules()).plan(position,saved().progress(position),available,false,true);
            if(plan.choices().isEmpty()){notice("STR_AUTO_FILL_DIAMOND_NOT_ENOUGH");return;}
            selected.clear();materialScroll=0;
            for(var choice:plan.choices())add(choice.address(),choice.count());
            if(plan.insufficient())notice("STR_AUTO_FILL_DIAMOND_FAILED");
        }catch(java.io.IOException|IllegalArgumentException unavailable){com.mojang.logging.LogUtils.getLogger().warn("Original automatic refining plan unavailable",unavailable);}
    }
    private void notice(String key){confirmation=new Jx3MessageDialog(Jx3UiSkin.originalText(key,""),Jx3UiSkin.originalText("STR_HOTKEY_SURE","确定"),null,width,height,()->confirmation=null,()->confirmation=null);}
    private void confirm(){
        var q=quote();if(pending||!affordable(q))return;var selectedSources=selected.entrySet().stream().map(entry->new RpgNetwork.RefineMaterial(entry.getKey(),entry.getValue().count,entry.getValue().fingerprint)).toList();
        var request=new RpgNetwork.RefineAttempt(menu.containerId,position,saved().revision,selectedSources);
        String message=Jx3UiSkin.originalText("SURE_STRING2","").replace("<D0>",String.format(Locale.ROOT,"%.2f",q.chance()*100d/Jx3RefiningRules.PROBABILITY_SCALE)).replace("<D1>",String.format(Locale.ROOT,"%.2f",100-q.chance()*100d/Jx3RefiningRules.PROBABILITY_SCALE)).replace("<D2>",Integer.toString(q.vigor())).replace("<D3>",Integer.toString(q.training()));
        var rich=Jx3AttributeText.format(message);if(rich.stream().allMatch(fragment->fragment.text().isBlank()))return;
        confirmation=new Jx3MessageDialog(rich,Jx3UiSkin.originalText("STR_HOTKEY_SURE","确定"),Jx3UiSkin.originalText("STR_HOTKEY_CANCEL","取消"),width,height,()->{confirmation=null;pending=true;RpgNetwork.CHANNEL.sendToServer(request);},()->confirmation=null);
    }
    private void confirmExtraction(){
        var quote=extractionQuote();if(pending||quote==null||RpgClient.inCombat()||RpgClient.state.get("copper").getAsLong()<quote.copper())return;
        var state=saved();var request=new RpgNetwork.RefineExtract(menu.containerId,position,state.revision);
        String name=Jx3UiSkin.originalText("REFINE_SLOT_NAME_"+(cangjian()&&position==Jx3EquipmentSlot.MELEE_WEAPON?"CANG_MELEE_WEAPON":position.name()),rules().box(position).name());
        var text=new ArrayList<Jx3AttributeText.Fragment>();
        text.add(new Jx3AttributeText.Fragment(Jx3UiSkin.originalText("STR_EQUIPBOX_EXTRACT_CONFIRM","").replace("<D0>",name),0));
        boolean orange=state.progress(position).level()>6;
        if(orange)text.add(new Jx3AttributeText.Fragment(Jx3UiSkin.originalText("STR_EQUIPBOX_CONFIRM_MAX",""),196));
        confirmation=new Jx3MessageDialog(text,Jx3UiSkin.originalText("STR_HOTKEY_SURE","确定"),Jx3UiSkin.originalText("STR_HOTKEY_CANCEL","取消"),width,height,
                ()->{confirmation=null;pending=true;RpgNetwork.CHANNEL.sendToServer(request);},()->confirmation=null);
        if(orange)confirmation.delay(5);
    }
    @Override protected boolean clickContents(double x,double y,int button){
        if(confirmation!=null){confirmation.click(x,y,button);modalRelease=true;return true;}
        if(bindingPopup!=null){if(!bindingPopup.click(x,y,button))bindingPopup=null;modalRelease=true;return true;}
        if(pickerQuantity!=null){pickerQuantity.clicked(x,y,button);modalRelease=true;return true;}
        if(smallBag!=null){smallBag.click(x,y,button);modalRelease=true;return true;}
        if(bagModalOpen())return super.clickContents(x,y,button);
        var focused=focusedMaterial();if(focused!=null&&!focused.input.isMouseOver(x,y))blurMaterial();
        for(var child:children())if(child instanceof EditBox edit&&edit.isFocused()&&!edit.isMouseOver(x,y)){edit.setFocused(false);if(getFocused()==edit)setFocused(null);}
        if(!bagModalOpen()&&!bagInteractionMode()){
            for(var hit:materialHits)if(hit.bounds.contains(x,y)){remove(hit.address);return true;}
            var chosen=equipmentPane.hit(x,y,cangjian(),panelX-equipmentPane.width(),panelY);
            if(chosen!=null){if(button==0&&!pending){position=chosen;selected.clear();socketSelected.clear();coloredSelection=null;coloredPlan=0;selectedSocket=0;materialScroll=0;if(!weaponPosition())weaponPlans=false;rebuildControls();}return true;}
            if(socketing){
                if(weaponPosition()&&clickColored(x,y,button))return true;
                for(var hole:rules().box(position).gems())if(socketRect("Image_SlotBg",hole.position()).contains(x,y)){
                    if(!pending){selectedSocket=hole.position();if(button==1)socketSelected.remove(selectedSocket);else if(button==0){var draft=socketSelected.get(selectedSocket);if(draft!=null)beginStoneDrag(draft.address,selectedSocket,socketRect("Box_Slot",selectedSocket).width(),x,y);else openPicker(socketRect("Box_Slot",selectedSocket),selectedSocket);}}return true;
                }
                for(int address:RpgBagStorage.itemAddresses()){
                    var slot=menu.slots.get(address);if(slot.isActive()&&RpgNativeStone.definition(slot.getItem())!=null&&x>=leftPos+slot.x&&x<leftPos+slot.x+16&&y>=topPos+slot.y&&y<topPos+slot.y+16){
                        if(!pending){if(button==0)beginStoneDrag(address,-1,20,x,y);else if(button==1){var key=socketSelected.entrySet().stream().filter(row->row.getValue().address==address).map(Map.Entry::getKey).reduce((a,b)->b);key.ifPresent(socketSelected::remove);}}return true;
                    }
                }
            }
            if(!socketing&&!extraction)for(int address:RpgBagStorage.itemAddresses()){
                var slot=menu.slots.get(address);if(slot.isActive()&&RpgNativeStone.definition(slot.getItem())!=null&&x>=leftPos+slot.x&&x<leftPos+slot.x+16&&y>=topPos+slot.y&&y<topPos+slot.y+16){if(button==1)remove(address);else if(button==0)add(address,hasShiftDown()?limit():1);return true;}
            }
            if(!socketing&&!extraction&&button==0&&!pending){
                if(limit()==16){for(int i=total();i<16;i++)if(rect("Box_BarExpend"+i).contains(x,y)){openPicker(rect("Box_BarExpend"+i),-1);return true;}}
                else if(expandedArea().contains(x,y)&&materialHits.stream().noneMatch(hit->hit.bounds.contains(x,y))&&children().stream().noneMatch(child->child.isMouseOver(x,y))){openPicker(expandedArea(),-1);return true;}
            }
        }
        if(inPanel(x,y)){
            for(var child:children())if(child instanceof AbstractWidget widget&&widget.isMouseOver(x,y)){
                for(var other:children())if(other instanceof EditBox edit&&other!=widget)edit.setFocused(false);
                if(widget.mouseClicked(x,y,button)){setFocused(widget);setDragging(button==0);}return true;
            }
            for(var child:children())if(child instanceof EditBox edit)edit.setFocused(false);setFocused(null);
            if(button==0&&y<panelY+px(33)&&x<panelX+px(340)){draggingPanel=true;panelDragX=x-panelX;panelDragY=y-panelY;}
            return true;
        }
        return super.clickContents(x,y,button);
    }
    @Override protected boolean releaseContents(double x,double y,int button){
        if(button==0&&socketing&&weaponPlans&&weaponPosition()&&!menu.getCarried().isEmpty())for(int i=1;i<=6;i++)if(colorRect("Box_Weapon",0,i).contains(x,y)){bindHeldWeapon(i);finishNativeBindingGesture();return true;}
        if(bindingPopup!=null){modalRelease=false;return true;}if(stoneDrag!=null&&button==0){finishStoneDrag(x,y);return true;}if(confirmation!=null){confirmation.release(x,y,button);return true;}if(pickerQuantity!=null){pickerQuantity.released(x,y,button);modalRelease=false;return true;}if(smallBag!=null){smallBag.release(x,y,button);modalRelease=false;return true;}if(modalRelease){modalRelease=false;return true;}if(draggingPanel){draggingPanel=false;var settings=HudSettings.get();settings.refiningPositioned=true;settings.refiningX=(panelX-equipmentPane.width())/(double)Math.max(1,width-equipmentPane.width()-panelWidth());settings.refiningY=panelY/(double)Math.max(1,height-px(original.height()));HudSettings.save();return true;}return super.releaseContents(x,y,button);
    }
    @Override protected boolean dragContents(double x,double y,int button,double dx,double dy){
        if(bindingPopup!=null)return true;
        if(stoneDrag!=null){if(button==0&&!stoneDrag.started&&Math.hypot(x-stoneDrag.x,y-stoneDrag.y)>3){stoneDrag.started=true;if(stoneDrag.origin>=0)socketSelected.remove(stoneDrag.origin);else if(stoneDrag.origin==-2)coloredSelection=null;}return true;}
        if(pickerQuantity!=null)return true;if(smallBag!=null){smallBag.drag(y);return true;}
        if(draggingPanel&&button==0){panelX=Math.max(equipmentPane.width(),Math.min(width-panelWidth(),(int)Math.round(x-panelDragX)));panelY=Math.max(0,Math.min(height-px(original.height()),(int)Math.round(y-panelDragY)));rebuildControls();return true;}return super.dragContents(x,y,button,dx,dy);
    }
    @Override public boolean keyPressed(int key,int scan,int modifiers){
        if(confirmation!=null)return confirmation.key(key);
        if(bindingPopup!=null){if(key==org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE)bindingPopup=null;return true;}
        if(stoneDrag!=null&&key==org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE){stoneDrag=null;return true;}
        if(pickerQuantity!=null)return pickerQuantity.key(key,scan,modifiers);
        if(smallBag!=null&&smallBag.key(key,scan,modifiers))return true;
        var focused=focusedMaterial();if(focused!=null){
            if(key==org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE||key==org.lwjgl.glfw.GLFW.GLFW_KEY_ENTER||key==org.lwjgl.glfw.GLFW.GLFW_KEY_KP_ENTER)blurMaterial();
            else focused.input.keyPressed(key,scan,modifiers);return true;
        }return super.keyPressed(key,scan,modifiers);
    }
    @Override public boolean charTyped(char value,int modifiers){if(confirmation!=null||bindingPopup!=null)return true;if(pickerQuantity!=null)return pickerQuantity.typed(value,modifiers);if(smallBag!=null)return smallBag.typed(value,modifiers);var focused=focusedMaterial();return focused==null?super.charTyped(value,modifiers):focused.input.charTyped(value,modifiers);}
    @Override public boolean textInputActive(){return super.textInputActive()||focusedMaterial()!=null||pickerQuantity!=null||smallBag!=null&&smallBag.focused();}
    @Override protected boolean scrollContents(double x,double y,double amount){if(bindingPopup!=null||pickerQuantity!=null||stoneDrag!=null)return true;if(smallBag!=null){smallBag.scroll(amount);return true;}if(inPanel(x,y)&&socketing)return true;if(inPanel(x,y)&&!extraction&&limit()>16){materialScroll=Math.max(0,materialScroll-(int)Math.signum(amount));return true;}return super.scrollContents(x,y,amount);}
    @Override boolean cameraBackground(double x,double y,int button){
        if(bindingPopup!=null||confirmation!=null||draggingPanel||smallBag!=null||pickerQuantity!=null||stoneDrag!=null)return false;double localX=viewport.local(x),localY=viewport.local(y);
        if(inPanel(localX,localY)){
            if(socketing&&weaponPosition()&&coloredInteractive(localX,localY))return false;
            if(equipmentPane.hit(localX,localY,cangjian(),panelX-equipmentPane.width(),panelY)!=null)return false;
            if(socketing)for(var hole:rules().box(position).gems())if(socketRect("Image_SlotBg",hole.position()).contains(localX,localY))return false;
            if(button!=1||rect("Box_EquipmentBox").contains(localX,localY)||rect("Text_EBarLv").contains(localX,localY))return false;
            for(var hit:materialHits)if(hit.bounds.contains(localX,localY))return false;
            for(var hit:returnHits)if(hit.bounds.contains(localX,localY))return false;
            for(var widget:children())if(widget.isMouseOver(localX,localY))return false;
            return true;
        }return super.cameraBackground(x,y,button);
    }
    @Override public boolean isPauseScreen(){return false;}
    Jx3Layout.Rect refineButton(){var r=rect("Btn_StartEBar");return new Jx3Layout.Rect(viewport.pixel(r.x()),viewport.pixel(r.y()),viewport.pixel(r.width()),viewport.pixel(r.height()));}
    Jx3Layout.Rect fillButton(){var r=rect("Btn_Fill");return new Jx3Layout.Rect(viewport.pixel(r.x()),viewport.pixel(r.y()),viewport.pixel(r.width()),viewport.pixel(r.height()));}
    Jx3Layout.Rect headerHit(){return new Jx3Layout.Rect(viewport.pixel(panelX+40),viewport.pixel(panelY+3),viewport.pixel(80),viewport.pixel(10));}
    Jx3Layout.Rect cameraHit(){return new Jx3Layout.Rect(viewport.pixel(panelX+40),viewport.pixel(panelY+180),viewport.pixel(20),viewport.pixel(10));}
    Jx3Layout.Rect confirmButton(boolean accept){var r=confirmation.button(accept);return new Jx3Layout.Rect(viewport.pixel(r.x()),viewport.pixel(r.y()),viewport.pixel(r.width()),viewport.pixel(r.height()));}
    int selectedCount(){return total();}
    void choosePosition(Jx3EquipmentSlot value){position=value;selected.clear();socketSelected.clear();coloredSelection=null;coloredPlan=0;selectedSocket=0;materialScroll=0;stoneDrag=null;smallBag=null;pickerQuantity=null;confirmation=null;bindingPopup=null;if(!weaponPosition())weaponPlans=false;rebuildControls();}
    Jx3Layout.Rect equipmentHit(){var r=rect("Box_EquipmentBox");return new Jx3Layout.Rect(viewport.pixel(r.x()),viewport.pixel(r.y()),viewport.pixel(r.width()),viewport.pixel(r.height()));}
    Jx3Layout.Rect positionHit(Jx3EquipmentSlot value){var r=equipmentPane.slot(value,cangjian(),panelX-equipmentPane.width(),panelY);return new Jx3Layout.Rect(viewport.pixel(r.x()),viewport.pixel(r.y()),viewport.pixel(r.width()),viewport.pixel(r.height()));}
    Jx3EquipmentSlot selectedPosition(){return position;}
    Jx3EquipmentSlot refiningTooltipPosition(ItemStack item){return tooltipPosition!=null&&ItemStack.matches(item,menu.slots.get(menu.equipmentStart()+tooltipPosition.ordinal()).getItem())?tooltipPosition:null;}
    int equipmentPositions(){return Jx3StrengthenGeometry.positions(cangjian()).size();}
    Jx3Layout.Rect materialControlHit(String section,int row){var r=materialRect(section,row);return new Jx3Layout.Rect(viewport.pixel(r.x()),viewport.pixel(r.y()),viewport.pixel(r.width()),viewport.pixel(r.height()));}
    Jx3Layout.Rect materialItemHit(int index){var r=materialHits.get(index).bounds;return new Jx3Layout.Rect(viewport.pixel(r.x()),viewport.pixel(r.y()),viewport.pixel(r.width()),viewport.pixel(r.height()));}
    int materialRowCount(){return materialRows.size();}
    int firstMaterialId(){var groups=materialGroups();return groups.isEmpty()?-1:RpgNativeStone.definition(groups.get(materialScroll).item).id();}
    int lastMaterialId(){var groups=materialGroups();return groups.isEmpty()?-1:RpgNativeStone.definition(groups.get(Math.min(groups.size()-1,materialScroll+2)).item).id();}
    String materialRowTitle(int row){var groups=materialGroups();return materialTitle(groups.get(materialScroll+row).item);}
    Map<Integer,Integer> selectedSources(){var result=new LinkedHashMap<Integer,Integer>();selected.forEach((address,value)->result.put(address,value.count));return Map.copyOf(result);}
    int confirmationOptions(){return confirmation==null?0:confirmation.options();}
    boolean materialRowsFit(){var last=materialRect("Btn_Increase",2);return last.y()+last.height()<=rect("Handle_EBarCostMoney").y();}
    Jx3Layout.Rect extractionButton(){var r=rect("Btn_Making_1");return new Jx3Layout.Rect(viewport.pixel(r.x()),viewport.pixel(r.y()),viewport.pixel(r.width()),viewport.pixel(r.height()));}
    Jx3Layout.Rect tabHit(boolean extract){var r=rect(extract?"CheckBox_EquipBoxExtract":"CheckBox_EquipBoxRefine");return new Jx3Layout.Rect(viewport.pixel(r.x()),viewport.pixel(r.y()),viewport.pixel(r.width()),viewport.pixel(r.height()));}
    boolean extracting(){return extraction;}
    boolean socketing(){return socketing;}
    boolean pickerOpen(){return smallBag!=null;}
    Set<Integer> pickerInUseAddresses(){return smallBag==null?Set.of():smallBag.inUseAddresses();}
    String pickerInUseFrame(int address){return smallBag==null?null:smallBag.inUseFrame(address);}
    boolean pickerPressed(){return smallBag!=null&&smallBag.pressed();}
    int pickerSize(){return smallBag==null?0:smallBag.size();}
    int pickerEnabled(){return smallBag==null?0:smallBag.enabledCount();}
    String pickerQuery(){return smallBag==null?"":smallBag.query();}
    Jx3Layout.Rect pickerEntryHit(int address){var r=smallBag.entryHit(address);return new Jx3Layout.Rect(viewport.pixel(r.x()),viewport.pixel(r.y()),viewport.pixel(r.width()),viewport.pixel(r.height()));}
    Jx3Layout.Rect pickerSearchHit(){var r=smallBag.searchHit();return new Jx3Layout.Rect(viewport.pixel(r.x()),viewport.pixel(r.y()),viewport.pixel(r.width()),viewport.pixel(r.height()));}
    Jx3Layout.Rect pickerThumbHit(){var r=smallBag.thumbHit();return new Jx3Layout.Rect(viewport.pixel(r.x()),viewport.pixel(r.y()),viewport.pixel(r.width()),viewport.pixel(r.height()));}
    boolean stoneDragging(){return stoneDrag!=null&&stoneDrag.started;}
    int stoneDragSize(){return stoneDrag==null?0:stoneDrag.size;}
    Jx3Layout.Rect refiningEmptyMaterialHit(){var r=limit()==16?rect("Box_BarExpend"+total()):expandedArea();return new Jx3Layout.Rect(viewport.pixel(r.x()),viewport.pixel(r.y()),viewport.pixel(r.width()),viewport.pixel(r.height()));}
    boolean pickerQuantityOpen(){return pickerQuantity!=null;}
    Jx3Layout.Rect socketTabHit(){var r=rect("CheckBox_EquipBoxSlot");return new Jx3Layout.Rect(viewport.pixel(r.x()),viewport.pixel(r.y()),viewport.pixel(r.width()),viewport.pixel(r.height()));}
    Jx3Layout.Rect socketApplyHit(){var r=socketRect("Btn_SlotApply",0);return new Jx3Layout.Rect(viewport.pixel(r.x()),viewport.pixel(r.y()),viewport.pixel(r.width()),viewport.pixel(r.height()));}
    Jx3Layout.Rect socketHoleHit(int index){var r=socketRect("Image_SlotBg",index);return new Jx3Layout.Rect(viewport.pixel(r.x()),viewport.pixel(r.y()),viewport.pixel(r.width()),viewport.pixel(r.height()));}
    int socketDraftCount(){return socketSelected.size();}
    private Jx3Layout.Rect coloredScreenHit(String name,int plan,int binding){var r=colorRect(name,plan,binding);return new Jx3Layout.Rect(viewport.pixel(r.x()),viewport.pixel(r.y()),viewport.pixel(r.width()),viewport.pixel(r.height()));}
    Jx3Layout.Rect coloredPlanHit(int plan){return coloredScreenHit("Box_Stone",plan,0);}
    Jx3Layout.Rect coloredMaterialHit(){return coloredScreenHit("Box_Diamond",0,0);}
    Jx3Layout.Rect coloredApplyHit(){return coloredScreenHit("Btn_StonePanel",0,0);}
    Jx3Layout.Rect weaponBindingToggleHit(){return coloredScreenHit("Handle_WeaponBd",0,0);}
    Jx3Layout.Rect weaponBindingHit(int index){return coloredScreenHit("Box_Weapon",0,index);}
    Jx3Layout.Rect weaponBindingStoneHit(int index){return coloredScreenHit("Box_Stone1",0,index);}
    boolean coloredDraft(){return coloredSelection!=null;}
    boolean bindingPopupOpen(){return bindingPopup!=null;}
    int coloredSelectedPlan(){return coloredPlan;}
    Jx3Layout.Rect bindingDeleteHit(){var r=bindingPopup.rowHit(Jx3UiSkin.originalText("STR_DELETE",""));return new Jx3Layout.Rect(viewport.pixel(r.x()),viewport.pixel(r.y()),viewport.pixel(r.width()),viewport.pixel(r.height()));}
    String coloredSelectionFrame(){return coloredPlan==0?null:colorAnimationFrame("Animate_StoneSel",animationEpoch);}
    String coloredBurstFrame(){return colorAnimationFrame("Animate_Diamond",coloredBurst);}
    boolean coloredApplyEnabled(){return coloredApply!=null&&coloredApply.active;}
    boolean socketApplyEnabled(){return socketApply!=null&&socketApply.active;}
    boolean confirmationEnabled(){return confirmation!=null&&confirmation.confirmEnabled();}
    int returnPreviewCount(){return returnHits.size();}
}
