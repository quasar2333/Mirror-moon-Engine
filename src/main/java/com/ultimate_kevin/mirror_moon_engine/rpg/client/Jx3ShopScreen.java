package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.google.gson.JsonObject;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3BagSearch;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3ShopFilters;
import com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.*;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;
import java.util.*;

/** Original NewShop small variant alongside the real original bag, with server-owned wallet trading. */
public final class Jx3ShopScreen extends Jx3BackpackScreen<RpgShopMenu> {
    @Override Jx3Layout originalWindow(){return shop;}
    @Override protected boolean backpackVisible(){return !Jx3DesktopScreen.owns(this);}
    @Override boolean desktopModal(){return purchase!=null||confirm!=null||selectorPopup!=null||super.desktopModal();}
    @Override boolean desktopContains(double x,double y){return desktopModal()||inside(new Jx3Layout.Rect(shopX,shopY,385,313),viewport.local(x),viewport.local(y));}
    Jx3Layout.Rect desktopBounds(){return new Jx3Layout.Rect(viewport.pixel(shopX),viewport.pixel(shopY),viewport.pixel(385),viewport.pixel(313));}
    @Override protected Jx3PopupMenu activePopup(){return selectorPopup!=null?selectorPopup:super.activePopup();}
    @Override protected boolean slotStatesBlocked(){return purchase!=null||confirm!=null||super.slotStatesBlocked();}

    private record Entry(int index,ItemStack item,long copper,long coin,int level,int remaining,String category,long expires,int step,int limit,Map<String,List<String>> selectors,Map<String,Integer> numericSelectors,List<Jx3ShopItemCosts.Cost> costs,boolean affordable) {}
    private record Hit(Entry entry,Jx3Layout.Rect rect) {}
    private record FilterHit(String key,Jx3Layout.Rect body,Jx3Layout.Rect clear) {}
    private record FilterOption(String caption,String value,Jx3ShopFilters.Range range) {}
    private final Jx3Layout shop;
    private final List<Hit> hits=new ArrayList<>();
    private final List<Jx3ShopItemCosts.Hit> costHits=new ArrayList<>();
    private final List<AbstractWidget> services=new ArrayList<>();
    private final List<FilterHit> filterHits=new ArrayList<>();
    private final Map<String,Set<String>> selectedFilters=new LinkedHashMap<>();
    private final Map<String,Set<Jx3ShopFilters.Range>> selectedRanges=new LinkedHashMap<>();
    private final Map<String,List<FilterOption>> filterOptions=new LinkedHashMap<>();
    private Jx3PopupMenu selectorPopup;
    private String selectorKey="";
    private List<FilterOption> selectorOptions=List.of();
    private int shopX,shopY,page,tab,selection=-1,seenRevision;
    private String query="";
    private String filterSource="";
    private boolean filtersDirty=true;
    private boolean repairMode,pending,modalRelease,draggingShop;
    private double shopDragX,shopDragY;
    private EditBox shopSearch;
    private AbstractWidget buyButton,previousButton,nextButton;
    private Jx3ShopPurchaseDialog purchase;
    private Jx3ConfirmDialog confirm;
    private JsonObject seen;
    public Jx3ShopScreen(RpgShopMenu menu,Inventory inventory,Component title){
        super(menu,inventory,title);
        shop=Jx3UiSkin.layout("shop").withNumbers(Map.of("Wnd_Right",Map.of("Left",0),"Text_Title",Map.of("Width",770),"NewShop",Map.of("Width",770)));
    }
    @Override protected void initContents(){
        selectorPopup=null;draggingShop=false;
        var window=minecraft.getWindow();viewport=viewport.fitCanvas(window.getGuiScaledWidth(),window.getGuiScaledHeight(),backpackVisible()?710:385,330);width=viewport.width();height=viewport.height();
        var settings=HudSettings.get();shopX=settings.shopPositioned?(int)Math.round(Math.max(0,width-385)*settings.shopX):5;
        shopY=settings.shopPositioned?(int)Math.round(Math.max(0,height-313)*settings.shopY):Math.max(0,(height-313)/2-10);
        super.initContents();if(purchase!=null)purchase.resize(width,height);
    }
    @Override protected int maximumPanelWidth(){return Math.max(200,width-410);}
    private Jx3Layout.Rect rect(String section){var r=shop.rectangle(section,0,0);return new Jx3Layout.Rect(shopX+Math.round(r.x()/2f),shopY+Math.round(r.y()/2f),Math.round(r.width()/2f),Math.round(r.height()/2f));}
    private Jx3Layout.Rect template(String section,String parent,int x,int y){var r=shop.within(section,parent,0,0);return new Jx3Layout.Rect(x+Math.round(r.x()/2f),y+Math.round(r.y()/2f),Math.round(r.width()/2f),Math.round(r.height()/2f));}
    private static boolean inside(Jx3Layout.Rect r,double x,double y){return x>=r.x()&&y>=r.y()&&x<r.x()+r.width()&&y<r.y()+r.height();}
    private void image(GuiGraphics g,String section){var r=rect(section);Jx3UiSkin.draw(g,"shop/"+section.toLowerCase(Locale.ROOT),r.x(),r.y(),r.width(),r.height());}
    @Override protected void rebuildControls(){
        if(backpackVisible())leftPos=Math.max(405,Math.min(leftPos,width-imageWidth));super.rebuildControls();
        services.clear();control("Btn_Close","",this::onClose);control("CheckBox_Shop","商品",()->chooseTab(0)).selected(()->tab==0);service(control("CheckBox_BuyBack","回购",()->chooseTab(1))).selected(()->tab==1);service(control("CheckBox_AdvancedBuyBack","高级回购",()->chooseTab(2))).selected(()->tab==2);
        previousButton=control("Btn_PagePrev","",()->{page=Math.max(0,page-1);selection=-1;});nextButton=control("Btn_PageNext","",()->{page++;selection=-1;});
        service(control("Btn_Repair","",()->repairMode=!repairMode)).setTooltip(Tooltip.create(Component.literal("修理单件物品")));
        service(control("Btn_RepairAll","",()->send(RpgShopMenu.REPAIR_ALL,0,0,0))).setTooltip(Tooltip.create(Component.literal("修理全部装备与背包物品")));
        buyButton=control("Btn_Buy","购买",()->{var e=entries().stream().filter(v->v.index==selection).findFirst().orElse(null);if(e!=null)buy(e,hasShiftDown());});
        checkbox("CheckBox_Auto","Text_Auto","自动修理","autoRepair",RpgShopMenu.AUTO_REPAIR);
        checkbox("CheckBox_AutoSell","Text_AutoSell","自动售杂","autoSell",RpgShopMenu.AUTO_SELL);
        control("Btn_Search","",()->{page=0;selection=-1;clearTextFocus();});
        var r=rect("Edit_Search");
        shopSearch=new Jx3OriginalEditBox(shop,"Edit_Search",r,Component.literal("搜索商品"));
        shopSearch.setValue(query);query=shopSearch.getValue();shopSearch.setResponder(value->{query=value;page=0;selection=-1;filtersDirty=true;});addRenderableWidget(shopSearch);
    }
    private Jx3OriginalButton service(Jx3OriginalButton widget){services.add(widget);return widget;}
    private Jx3OriginalButton control(String section,String text,Runnable action){
        String child=switch(section){case "CheckBox_Shop"->"Text_BusinessTitle";case "CheckBox_BuyBack"->"Text_clloected";
            case "CheckBox_AdvancedBuyBack"->"Text_clloected_0";default->"Text_"+section.substring(section.indexOf('_')+1);};
        return sourceControl(section,shop.contains(child)?child:null,text,action);
    }
    private Jx3OriginalButton sourceControl(String section,String child,String text,Runnable action){
        var r=shop.rectangle(section,0,0);
        var button=Jx3OriginalButton.template(shop,"shop",section,child,shopX+r.x()*.5f,shopY+r.y()*.5f,text,action);
        addRenderableWidget(button);return button;
    }
    List<Jx3OriginalButton.Paint> shopButtonPaints(){return children().stream().filter(w->w instanceof Jx3OriginalButton b&&!b.sourceSection().isEmpty())
            .map(w->((Jx3OriginalButton)w).paint()).filter(Objects::nonNull).toList();}
    private void checkbox(String section,String labelSection,String text,String field,int action){
        services.add(sourceControl(section,labelSection,text,()->send(action,0,checked(field)?0:1,0)).selected(()->checked(field)));
    }
    private boolean checked(String field){return menu.snapshot.has(field)&&menu.snapshot.get(field).getAsBoolean();}
    private void chooseTab(int value){tab=value;page=0;selection=-1;repairMode=false;selectorPopup=null;filtersDirty=true;}
    private List<Entry> allEntries(){
        if(!menu.snapshot.has("goods"))return List.of();var result=new ArrayList<Entry>();var array=menu.snapshot.getAsJsonArray(tab==0?"goods":"buyback");int index=0;
        for(var value:array){var row=value.getAsJsonObject();
            try{
                var item=ItemStack.of(TagParser.parseTag(row.get("item").getAsString()));int remaining=tab==0?row.get("remaining").getAsInt():item.getCount();long expires=tab==0?0:row.get("expires").getAsLong();
                var selectors=new LinkedHashMap<String,List<String>>();
                if(tab==0&&row.has("selectors"))for(String key:Jx3ShopFilters.KEYS)if(row.getAsJsonObject("selectors").has(key)){
                    var values=new ArrayList<String>();for(var v:row.getAsJsonObject("selectors").getAsJsonArray(key))values.add(v.getAsString());selectors.put(key,List.copyOf(values));
                }
                var numericSelectors=new LinkedHashMap<String,Integer>();
                if(tab==0&&row.has("numericSelectors"))for(String key:Jx3ShopFilters.RANGE_KEYS)if(row.getAsJsonObject("numericSelectors").has(key))numericSelectors.put(key,row.getAsJsonObject("numericSelectors").get(key).getAsInt());
                var costs=new ArrayList<Jx3ShopItemCosts.Cost>();if(row.has("costs"))for(var raw:row.getAsJsonArray("costs")){var cost=raw.getAsJsonObject();costs.add(new Jx3ShopItemCosts.Cost(ItemStack.of(TagParser.parseTag(cost.get("item").getAsString())),cost.get("available").getAsInt()));}
                var e=new Entry(tab==0?index:row.get("index").getAsInt(),item,row.get("copper").getAsLong(),tab==0?row.get("coin").getAsLong():0,tab==0?row.get("level").getAsInt():1,remaining,tab==0?row.get("category").getAsString():"",expires,
                        row.has("buyStep")?row.get("buyStep").getAsInt():10,row.has("buyLimit")?row.get("buyLimit").getAsInt():9999,selectors,numericSelectors,List.copyOf(costs),!row.has("affordable")||row.get("affordable").getAsBoolean());
                if(tab==0||tab==1&&expires==0||tab==2&&expires>0)result.add(e);
            }catch(Exception failure){com.mojang.logging.LogUtils.getLogger().warn("Invalid server shop item",failure);}
            index++;
        }
        return result;
    }
    private List<Entry> searchEntries(){String needle=Jx3BagSearch.normalize(query);return allEntries().stream().filter(e->needle.isEmpty()||Jx3BagSearch.normalize(e.item.getHoverName().getString()+" "+e.category).contains(needle)).toList();}
    private List<Entry> entries(){return tab==0?facetEntries(""):searchEntries();}
    private List<Entry> facetEntries(String excluding){return searchEntries().stream().filter(e->Jx3ShopFilters.matches(e.selectors,selectedFilters,excluding)&&Jx3ShopFilters.matchesNumbers(e.numericSelectors,selectedRanges,excluding)).toList();}
    private void send(int action,int index,int amount,int fingerprint){
        if(pending||!menu.snapshot.has("revision"))return;pending=true;
        RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.ShopAction(menu.containerId,menu.snapshot.get("revision").getAsInt(),action,index,amount,fingerprint));
    }
    private void buy(Entry e,boolean batch){
        if(pending||e.remaining==0)return;
        clearTextFocus();
        int action=tab==0?RpgShopMenu.BUY:RpgShopMenu.BUYBACK;
        if(!batch){send(action,e.index,1,0);return;}
        int maximum=e.remaining<0?e.limit:Math.min(e.limit,e.remaining);
        purchase=new Jx3ShopPurchaseDialog(e.item,e.copper,e.coin,e.costs,maximum,e.step,width,height,amount->{purchase=null;send(action,e.index,amount,0);},()->purchase=null);
    }
    private static String filterTitle(String key){return switch(key){case "SchoolSelector"->"门派/流派";case "KungfuSelector"->"心法";case "EquipPosSelector"->"部位";case "AttriSelector"->"属性";case "QualitySelector"->"品质";case "RequireLevelSelector"->"等级";case "LevelSelector"->"品级";case "ScoreSelector"->"评分";case "SkillSelector"->"技艺";case "HaveReadSelector"->"阅读";case "CollectFurniture"->"家具收集";default->key;};}
    private boolean selected(String key,FilterOption option){return option.range==null?selectedFilters.getOrDefault(key,Set.of()).contains(option.value):selectedRanges.getOrDefault(key,Set.of()).contains(option.range);}
    private void refreshFilters(){
        if(tab!=0)return;
        String source=allEntries().stream().map(e->e.index+":"+e.item.getHoverName().getString()+":"+e.category+":"+e.selectors+":"+e.numericSelectors).toList().toString();
        if(!filtersDirty&&source.equals(filterSource))return;
        // Native UpdateSelector runs once per change. Re-generating every frame would repeatedly
        // coalesce retained ranges and change selections without an input event.
        filtersDirty=false;filterSource=source;filterOptions.clear();
        for(String key:Jx3ShopFilters.ORDER){var goods=facetEntries(key);var options=new ArrayList<FilterOption>();
            if(Jx3ShopFilters.RANGE_KEYS.contains(key)){
                var values=goods.stream().map(e->e.numericSelectors.get(key)).filter(Objects::nonNull).toList();
                var ranges=Jx3ShopFilters.ranges(values,selectedRanges.getOrDefault(key,Set.of()));var selected=new LinkedHashSet<Jx3ShopFilters.Range>();
                for(var option:ranges){if(option.selected())selected.add(option.range());options.add(new FilterOption(option.range().caption()+(key.equals("RequireLevelSelector")?"级":""),null,option.range()));}
                selectedRanges.put(key,selected);
            }else{
                // GenerateSelector retains chosen values even when another facet removes their goods.
                var values=new LinkedHashSet<>(Jx3ShopFilters.options(goods.stream().map(Entry::selectors).toList(),key));values.addAll(selectedFilters.getOrDefault(key,Set.of()));
                for(String value:values)options.add(new FilterOption(value,value,null));
            }
            filterOptions.put(key,List.copyOf(options));
        }
    }
    private int filters(GuiGraphics g,int mx,int my){
        filterHits.clear();if(tab!=0)return 0;var all=allEntries();var origin=rect("WndContainer_Filter");int x=origin.x(),y=origin.y(),rows=1;
        int cell=(shop.number("Wnd_FilterMod","Width",106)+1)/2,close=(shop.number("Wnd_Closed","Width",28)+1)/2,row=13;
        for(String key:Jx3ShopFilters.ORDER){var options=filterOptions.getOrDefault(key,List.of());
            var selected=options.stream().filter(o->selected(key,o)).findFirst();if(options.size()<2)continue;int used=cell+(selected.isEmpty()?0:close);
            if(x+used>origin.x()+origin.width()){x=origin.x();y+=row;rows++;}
            var bg=template("Image_BgFilter2","Wnd_FilterMod",x,y);Jx3UiSkin.draw(g,"shop/image_bgfilter2",bg.x(),bg.y(),bg.width(),bg.height());
            var arrow=template("Btn_Selector","Wnd_FilterMod",x,y);Jx3UiSkin.drawState(g,"shop/btn_selector",inside(bg,mx,my)?"hover":"normal",arrow.x(),arrow.y(),arrow.width(),arrow.height());
            // GenerateSelector keeps the first selected value in szTitle; further choices retain it.
            var label=template("Text_FilterCondition","Wnd_FilterMod",x,y);Jx3OriginalText.drawBox(g,shop,"Text_FilterCondition",selected.map(FilterOption::caption).orElse(filterTitle(key)),label.x(),label.y(),label.width(),label.height(),0xFFE0E1D5);
            Jx3Layout.Rect clear=null;if(selected.isPresent()){clear=template("Btn_colsed","Wnd_Closed",x+cell,y);Jx3UiSkin.drawState(g,"shop/btn_colsed",inside(clear,mx,my)?"hover":"normal",clear.x(),clear.y(),clear.width(),clear.height());}
            filterHits.add(new FilterHit(key,bg,clear));x+=used;
        }
        if(!filterHits.isEmpty()){
            // Flow uses the Wnd_Num container width20, not its wider Text_Num child.
            if(x+Math.round(shop.number("Wnd_Num","Width",20)/2f)>origin.x()+origin.width()){x=origin.x();y+=row;rows++;}
            var count=template("Text_Num","Wnd_Num",x,y);Jx3OriginalText.drawBox(g,shop,"Text_Num",entries().size()+"/"+all.size(),count.x(),count.y(),count.width(),count.height(),0xFFE0E1D5);
        }
        return (rows-1)*row;
    }
    private void openFilter(FilterHit hit){
        clearTextFocus();
        selectorKey=hit.key;selectorOptions=filterOptions.getOrDefault(selectorKey,List.of());
        selectorPopup=new Jx3PopupMenu(selectorOptions.stream().map(FilterOption::caption).toList(),hit.body.x(),hit.body.y()+hit.body.height(),hit.body.width(),false,width,height,index->selected(selectorKey,selectorOptions.get(index)));
    }
    private void clearTextFocus(){for(var child:children())if(child instanceof EditBox edit)edit.setFocused(false);setFocused(null);}
    static void item(GuiGraphics g,ItemStack item,Jx3Layout.Rect r){g.pose().pushPose();g.pose().translate(r.x(),r.y(),0);g.pose().scale(r.width()/16f,r.height()/16f,1);Jx3GuiGraphics.objectIcon(g,item,0,0,Jx3UiSkin.font(18));if(!item.isEmpty()){g.pose().pushPose();g.pose().translate(0,0,300);Jx3UiSkin.draw(g,Jx3UiSkin.itemQuality(item),-1,-1,18,18);g.pose().popPose();}g.pose().popPose();}
    static void money(GuiGraphics g,long copper,long coin,int x,int y,int width){
        var font=Jx3UiSkin.font(18);int cursor=x;
        long[] values={copper/100000000,copper/10000%10000,copper/100%100,copper%100};String[] icons={"brick","gold","silver","copper"};
        for(int i=0;i<values.length;i++)if(values[i]>0||i==3&&copper==0&&coin==0){String number=Long.toString(values[i]);g.drawString(font,number,cursor,y,0xFFE3D9BA,false);cursor+=font.width(number)+1;Jx3UiSkin.draw(g,"currency/"+icons[i],cursor,y,8,8);cursor+=10;}
        if(coin>0){String number=Long.toString(coin);g.drawString(font,font.plainSubstrByWidth(number,Math.max(1,width-10)),x,y+(copper>0?10:0),0xFFE3D9BA,false);Jx3UiSkin.draw(g,"backpack/image_coin",x+Math.min(width-9,font.width(number)+1),y+(copper>0?10:0),8,8);}
    }
    @Override protected void renderBg(GuiGraphics g,float partial,int mx,int my){
        super.renderBg(g,partial,mx,my);
        for(String section:List.of("Image_Glassmorphism_960x624_1","Image_TitleBg_960x624_1","Image_Bg_960x624_1","Image_Bg_960x624_1_Ornament","Image_TextureR_960x624_1","Image_TextureL_960x624_1","Image_Line","Image_SearchBg"))image(g,section);
        Jx3OriginalText.draw(g,shop,"Text_Title",menu.snapshot.has("name")?menu.snapshot.get("name").getAsString():title.getString(),shopX,shopY,0xFFE2E5D9);
        if(shopSearch.getValue().isEmpty()&&!shopSearch.isFocused())Jx3OriginalText.draw(g,shop,"Text_Placeholder",Jx3UiSkin.originalText("STR_ACHIVEMTNT_FIND_TIP","请输入名称"),shopX,shopY,0xFFF0F0F0);
        hits.clear();costHits.clear();refreshFilters();var entries=entries();int pages=Math.max(1,(entries.size()+19)/20);page=Math.min(page,pages-1);
        previousButton.active=page>0;nextButton.active=page+1<pages;
        var selected=entries.stream().filter(e->e.index==selection).findFirst().orElse(null);
        buyButton.active=!pending&&selected!=null&&selected.remaining!=0&&selected.affordable&&RpgClient.state.has("copper")&&RpgClient.state.get("copper").getAsLong()>=selected.copper
                &&RpgClient.state.has("coin")&&RpgClient.state.get("coin").getAsLong()>=selected.coin&&RpgClient.state.has("stats")&&RpgClient.state.getAsJsonObject("stats").get("level").getAsInt()>=selected.level;
        int filterOffset=filters(g,mx,my);var origin=rect("Handle_ListBox");
        double stride=Math.min(shop.number("Handle_ItemMod","Height",87)/2d,(origin.height()-filterOffset-shop.number("Image_Bg","Height",80)/2d)/4);
        for(int cell=0;cell<20&&page*20+cell<entries.size();cell++){
            var entry=entries.get(page*20+cell);int x=origin.x()+Math.round(cell%4*shop.number("Handle_ItemMod","Width",186)/2f),y=origin.y()+filterOffset+(int)Math.round(cell/4*stride);
            var background=template("Image_Bg","Handle_ItemMod",x,y);String state=entry.index==selection?"selected":inside(background,mx,my)?"hover":"normal";
            Jx3UiSkin.draw(g,"shop/item_"+state,background.x(),background.y(),background.width(),background.height());
            var icon=template("Box_Item","Handle_ItemMod",x,y);item(g,entry.item,icon);
            var name=template("Text_Name","Handle_ItemMod",x,y);Jx3OriginalText.drawBox(g,shop,"Text_Name",entry.item.getHoverName().getString(),name.x(),name.y(),name.width(),name.height(),0xFFE1DECB);
            var cost=template("Handle_Money","Handle_ItemMod",x,y);
            if(entry.costs.isEmpty())money(g,entry.copper,entry.coin,cost.x(),cost.y()+2,cost.width());
            else{var required=template("Handle_MoneyBuy","Handle_ItemMod",x,y);costHits.addAll(Jx3ShopItemCosts.draw(g,entry.costs,1,required.x(),required.y()+1,required.width(),shop.number("Text_MoneyBuy1","FontScheme",292),false));}
            if(entry.remaining>=0&&entry.coin==0)g.drawString(Jx3UiSkin.font(18),entry.remaining==0?"售罄":"余"+entry.remaining,cost.x(),cost.y()+(entry.costs.isEmpty()?11:0),entry.remaining==0?0xFFB67C73:0xFFB2C7C0,false);
            hits.add(new Hit(entry,background));
        }
        if(entries.isEmpty()){image(g,"Image_EmptyStateBG");Jx3OriginalText.draw(g,shop,"Text_Warnning","暂无物品",shopX,shopY,0xFFABB8B5);}
        Jx3OriginalText.draw(g,shop,"Text_NumPage",(page+1)+"/"+pages,shopX,shopY,0xFFE3DDC8);
        var balance=rect("HandleMoneyAll");
        if(menu.exchange()){var entry=selected!=null?selected:entries.stream().findFirst().orElse(null);if(entry!=null)costHits.addAll(Jx3ShopItemCosts.draw(g,entry.costs,1,balance.x(),balance.y()+2,balance.width(),18,true));}
        else money(g,RpgClient.state.has("copper")?RpgClient.state.get("copper").getAsLong():0,RpgClient.state.has("coin")?RpgClient.state.get("coin").getAsLong():0,balance.x(),balance.y()+2,balance.width());
    }
    @Override protected void renderContents(GuiGraphics g,int mx,int my,float partial){
        if(seen!=menu.snapshot){seen=menu.snapshot;pending=false;int next=seen.has("revision")?seen.get("revision").getAsInt():0;if(seenRevision!=0&&next!=seenRevision){purchase=null;confirm=null;}seenRevision=next;}
        for(var service:services)service.visible=service.active=!menu.exchange();
        super.renderContents(g,mx,my,partial);
        if(purchase!=null){purchase.render(g,mx,my,partial);return;}if(confirm!=null){confirm.render(g,mx,my,partial);return;}
        if(selectorPopup!=null){selectorPopup.render(g,mx,my);return;}
        if(!bagModalOpen())for(var hit:costHits)if(hit.contains(mx,my)){g.renderTooltip(Jx3UiSkin.font(18),hit.cost().item(),mx,my);return;}
        if(!bagModalOpen())for(var hit:hits)if(inside(hit.rect,mx,my)){g.renderTooltip(Jx3UiSkin.font(18),hit.entry.item,mx,my);break;}
    }
    @Override protected boolean clickContents(double x,double y,int button){
        if(purchase!=null){purchase.click(x,y,button);modalRelease=true;return true;}if(confirm!=null){confirm.click(x,y,button);modalRelease=true;return true;}
        if(selectorPopup!=null){int index=selectorPopup.itemAt(x,y);if(button==0&&index>=0){var option=selectorOptions.get(index);
            if(option.range==null){var selected=selectedFilters.computeIfAbsent(selectorKey,k->new LinkedHashSet<>());if(!selected.add(option.value))selected.remove(option.value);}
            else{var selected=selectedRanges.computeIfAbsent(selectorKey,k->new LinkedHashSet<>());if(!selected.add(option.range))selected.remove(option.range);}
            page=0;selection=-1;filtersDirty=true;}selectorPopup=null;modalRelease=true;return true;}
        if(bagModalOpen())return super.clickContents(x,y,button);
        if(button==0&&menu.getCarried().isEmpty()&&x>=shopX&&x<shopX+shop.number("NewShop","DragAreaWidth",773)*.5
                &&y>=shopY&&y<shopY+shop.number("NewShop","DragAreaHeight",60)*.5&&children().stream().noneMatch(w->w.isMouseOver(x,y))){
            draggingShop=true;shopDragX=x-shopX;shopDragY=y-shopY;return true;
        }
        if(button==0)for(var hit:filterHits){if(hit.clear!=null&&inside(hit.clear,x,y)){selectedFilters.remove(hit.key);selectedRanges.remove(hit.key);page=0;selection=-1;filtersDirty=true;return true;}if(inside(hit.body,x,y)){openFilter(hit);return true;}}
        for(var hit:hits)if(inside(hit.rect,x,y)){clearTextFocus();selection=hit.entry.index;if(button==1)buy(hit.entry,hasShiftDown());return true;}
        return super.clickContents(x,y,button);
    }
    @Override protected boolean releaseContents(double x,double y,int button){
        if(button==0&&draggingShop){draggingShop=false;var settings=HudSettings.get();settings.shopPositioned=true;settings.shopX=shopX/(double)Math.max(1,width-385);settings.shopY=shopY/(double)Math.max(1,height-313);HudSettings.save();return true;}
        if(modalRelease){modalRelease=false;if(purchase!=null)purchase.release(x,y,button);if(confirm!=null)confirm.release(x,y,button);return true;}return super.releaseContents(x,y,button);}
    @Override protected boolean dragContents(double x,double y,int button,double dx,double dy){
        if(purchase!=null||confirm!=null)return true;
        if(button==0&&draggingShop){shopX=(int)Math.max(0,Math.min(Math.max(0,width-385),x-shopDragX));shopY=(int)Math.max(0,Math.min(Math.max(0,height-313),y-shopDragY));rebuildControls();return true;}
        return super.dragContents(x,y,button,dx,dy);
    }
    @Override protected boolean hasClickedOutside(double x,double y,int left,int top,int button){return !(x>=shopX&&x<shopX+385&&y>=shopY&&y<shopY+313)&&(!backpackVisible()||super.hasClickedOutside(x,y,left,top,button));}
    boolean bagAction(Slot slot,int id,int button,ClickType type){
        if(!menu.shopOpen()||menu.exchange()||slot==null||!RpgBagStorage.isItemAddress(id)||bagInteractionMode()||!menu.getCarried().isEmpty()||type!=ClickType.PICKUP||button!=1&&!repairMode)return false;
        var stack=slot.getItem();if(stack.isEmpty())return true;int hash=stack.save(new CompoundTag()).hashCode();
        if(repairMode){send(RpgShopMenu.REPAIR,id,0,hash);repairMode=false;return true;}
        int amount=stack.getCount();Runnable sell=()->send(RpgShopMenu.SELL,id,amount,hash);
        if(stack.isEnchanted()||stack.getRarity()==net.minecraft.world.item.Rarity.EPIC){confirm=new Jx3ConfirmDialog("确认出售「"+stack.getHoverName().getString()+"」？",width,height,()->{confirm=null;sell.run();},()->confirm=null);}
        else sell.run();return true;
    }
    @Override protected void slotClicked(Slot slot,int id,int button,ClickType type){
        if(!bagAction(slot,id,button,type))super.slotClicked(slot,id,button,type);
    }
    @Override public boolean keyPressed(int key,int scan,int modifiers){
        if(purchase!=null)return purchase.key(key,scan,modifiers);if(confirm!=null)return confirm.key(key);
        if(selectorPopup!=null&&key==GLFW.GLFW_KEY_ESCAPE){selectorPopup=null;return true;}
        if(shopSearch!=null&&shopSearch.isFocused()&&key!=GLFW.GLFW_KEY_ESCAPE&&key!=GLFW.GLFW_KEY_TAB){
            if(key==GLFW.GLFW_KEY_ENTER){shopSearch.setFocused(false);setFocused(null);}else shopSearch.keyPressed(key,scan,modifiers);return true;
        }
        return super.keyPressed(key,scan,modifiers);
    }
    @Override public boolean charTyped(char value,int modifiers){return purchase!=null?purchase.typed(value,modifiers):confirm!=null||super.charTyped(value,modifiers);}
    @Override public boolean textInputActive(){return purchase!=null||shopSearch!=null&&shopSearch.isFocused()||super.textInputActive();}
    @Override boolean cameraBackground(double x,double y,int button){return purchase==null&&confirm==null&&selectorPopup==null&&hits.stream().noneMatch(h->inside(h.rect,viewport.local(x),viewport.local(y)))&&filterHits.stream().noneMatch(h->inside(h.body,viewport.local(x),viewport.local(y))||h.clear!=null&&inside(h.clear,viewport.local(x),viewport.local(y)))&&super.cameraBackground(x,y,button);}
    Jx3Layout.Rect goodsHit(int index){var r=hits.stream().filter(h->h.entry.index==index).findFirst().orElseThrow().rect;return new Jx3Layout.Rect(viewport.pixel(r.x()),viewport.pixel(r.y()),viewport.pixel(r.width()),viewport.pixel(r.height()));}
    EditBox purchaseInput(){return purchase==null?null:purchase.input();}
    void batchPurchase(int index){buy(entries().stream().filter(e->e.index==index).findFirst().orElseThrow(),true);}
    Jx3Layout.Rect shopControlHit(String section){var r=rect(section);return new Jx3Layout.Rect(viewport.pixel(r.x()),viewport.pixel(r.y()),viewport.pixel(r.width()),viewport.pixel(r.height()));}
    EditBox shopSearchInput(){return shopSearch;}
    Jx3Layout.Rect purchaseControlHit(String section){var r=purchase.controlHit(section);return new Jx3Layout.Rect(viewport.pixel(r.x()),viewport.pixel(r.y()),viewport.pixel(r.width()),viewport.pixel(r.height()));}
    Jx3Layout.Rect shopFilterHit(String key,boolean clear){var h=filterHits.stream().filter(f->f.key.equals(key)).findFirst().orElseThrow();var r=clear?h.clear:h.body;return new Jx3Layout.Rect(viewport.pixel(r.x()),viewport.pixel(r.y()),viewport.pixel(r.width()),viewport.pixel(r.height()));}
    Jx3Layout.Rect shopFilterChoiceHit(String label){int index=selectorOptions.stream().map(FilterOption::caption).toList().indexOf(label);if(index<0)throw new IllegalArgumentException(label);var r=selectorPopup.geometry();return new Jx3Layout.Rect(viewport.pixel(r.x()+r.padding()),viewport.pixel(r.itemY(index)),viewport.pixel(r.itemWidth()),viewport.pixel(r.rowHeight()));}
    List<String> shopFilterOptions(String key){return filterOptions.getOrDefault(key,List.of()).stream().map(FilterOption::caption).toList();}
    List<Integer> visibleGoodsIndices(){return hits.stream().map(h->h.entry.index).toList();}
    boolean merchantServicesHidden(){return !services.isEmpty()&&services.stream().noneMatch(w->w.visible);}
    Jx3Layout.Rect merchantCostHit(){var h=costHits.get(0);return new Jx3Layout.Rect(viewport.pixel(h.x()),viewport.pixel(h.y()),viewport.pixel(h.width()),viewport.pixel(8));}
}
