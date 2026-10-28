package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.mixin.ContainerInputAccessor;
import com.ultimate_kevin.mirror_moon_engine.mixin.InventorySlotAccessor;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import java.util.*;

/** Original CharacterPanel/CharInfo/CharInfoMore geometry, live equipment and stats. */
public final class Jx3CharacterScreen<T extends net.minecraft.world.inventory.AbstractContainerMenu> extends Jx3ScaledContainerScreen<T> {
    private final int[][] origins;
    private double dragX, dragY;
    private boolean more, dragging;
    private int statScroll,detailScroll;
    private boolean detailDragging;
    private double detailDragOffset;
    private final Map<Jx3CharacterAttributes.Row,Jx3Layout.Rect> detailHits=new EnumMap<>(Jx3CharacterAttributes.Row.class);
    private boolean cangjian;
    private Jx3CharacterGeometry geometry;
    private final Map<Slot,Jx3ControlLayout.Box> slotBounds=new IdentityHashMap<>();
    private int pressedBox=-1,drawingSlot=-1,nativeHoverFills,nativeDistributionFills;
    private double boxMouseX,boxMouseY;
    private boolean renderingOriginalSlots;
    private double carriedWidth=22,carriedHeight=22;
    record BoxPaint(int slot,String sprite,Jx3ControlLayout.Box bounds,int order) {}
    record IconPaint(int slot,String sprite,int count,float x,float y,float width,float height) {}
    private final List<BoxPaint> boxPaints=new ArrayList<>();
    private final List<IconPaint> iconPaints=new ArrayList<>();
    List<BoxPaint> boxPaints(){return List.copyOf(boxPaints);}
    List<IconPaint> iconPaints(){return List.copyOf(iconPaints);}
    int suppressedNativeHoverFills(){return nativeHoverFills;}
    int suppressedNativeDistributionFills(){return nativeDistributionFills;}
    @Override public int getSlotColor(int slot){nativeHoverFills++;return 0;}
    public void suppressNativeDistributionFill(){nativeDistributionFills++;}
    public void beginOriginalSlot(Slot slot){drawingSlot=slot.index;}
    public void endOriginalSlot(){drawingSlot=-1;}
    Jx3ControlLayout.Box originalSlotBounds(Slot slot){return slotBounds.get(slot);}
    public float originalSlotShiftX(Slot slot){var b=slotBounds.get(slot);return b==null?0:Jx3EquipmentBoxLayout.shift(b.x(),b.width(),slot.x);}
    public float originalSlotShiftY(Slot slot){var b=slotBounds.get(slot);return b==null?0:Jx3EquipmentBoxLayout.shift(b.y(),b.height(),slot.y);}
    Jx3ControlLayout.Box originalIconBounds(int x,int y){
        var box=drawingSlot>=0?slotBounds.get(menu.slots.get(drawingSlot)):null;
        double width=box==null?carriedWidth:box.width(),height=box==null?carriedHeight:box.height();
        return new Jx3ControlLayout.Box(x+8-width*.5,y+8-height*.5,width,height);
    }
    void recordOriginalIcon(GuiGraphics graphics,net.minecraft.world.item.ItemStack item,Jx3ControlLayout.Box box){
        if(!Boolean.getBoolean("mirrorMoon.productionValidation"))return;
        var matrix=graphics.pose().last().pose();var at=matrix.transformPosition(new org.joml.Vector3f((float)box.x(),(float)box.y(),0));
        iconPaints.add(new IconPaint(drawingSlot,Jx3UiSkin.itemSprite(item),item.getCount(),at.x,at.y,(float)box.width()*matrix.m00(),(float)box.height()*matrix.m11()));
    }
    public void renderOriginalSlotStates(GuiGraphics graphics,Slot slot){
        var box=slotBounds.get(slot);if(box==null||!slot.isActive()||dragging)return;
        boolean hovered=slot.isHighlightable()&&children().stream().noneMatch(w->w.isMouseOver(boxMouseX,boxMouseY))
                &&box.contains(boxMouseX-leftPos,boxMouseY-topPos);
        boolean pressed=pressedBox==slot.index||((ContainerInputAccessor)(Object)this).mirrorMoon$isQuickCrafting()&&quickCraftSlots.contains(slot);
        if(!pressed&&!hovered)return;
        graphics.flush();graphics.pose().pushPose();
        graphics.pose().translate(-originalSlotShiftX(slot),-originalSlotShiftY(slot),310);
        try{
            if(pressed)drawBoxState(graphics,slot,box,"box/pressed",0);
            if(hovered)drawBoxState(graphics,slot,box,slot.hasItem()?"box/mouse_over":"box/no_object_mouse_over",1);
        }finally{graphics.flush();graphics.pose().popPose();}
    }
    private void drawBoxState(GuiGraphics graphics,Slot slot,Jx3ControlLayout.Box box,String sprite,int order){
        Jx3OriginalImage.draw(graphics,sprite,0,255,(float)box.x(),(float)box.y(),(float)box.width(),(float)box.height(),.5f);
        boxPaints.add(new BoxPaint(slot.index,sprite,box.offset(leftPos,topPos),order));
    }

    @SuppressWarnings("unchecked")
    public Jx3CharacterScreen(Player player) {
        this((T)player.inventoryMenu,player.getInventory(),Component.literal("角色"));
    }
    public Jx3CharacterScreen(T menu,net.minecraft.world.entity.player.Inventory inventory,Component title) {
        super(menu,inventory,title);
        origins=Jx3BackpackScreen.originalSlots(menu);
    }

    private int px(double value) {return (int)Math.round(value*.5);}
    private Jx3Layout source(String panel){return geometry==null?Jx3UiSkin.layout(panel):switch(panel){case "charinfo"->geometry.information();case "charinfomore"->geometry.details();default->Jx3UiSkin.layout(panel);};}
    private String text(String key,String fallback){return Jx3UiSkin.originalText(key,fallback);}
    private Jx3Layout.Rect rect(String panel,String section) {
        var source=source(panel);
        var sprite=Jx3UiSkin.sprite(panel+"/"+section.toLowerCase(Locale.ROOT));
        var original=source.rectangle(section,sprite==null?0:sprite.width,sprite==null?0:sprite.height);
        return new Jx3Layout.Rect(px(original.x()),px(original.y()),px(original.width()),px(original.height()));
    }

    @Override protected void initContents() {
        detailHits.clear();detailDragging=false;pressedBox=-1;drawingSlot=-1;
        geometry=Jx3CharacterGeometry.of(Jx3UiSkin.layout("character"),Jx3UiSkin.layout("charinfo"),Jx3UiSkin.layout("charinfomore"),more);
        var window=minecraft.getWindow();
        viewport=viewport.fitCanvas(window.getGuiScaledWidth(),window.getGuiScaledHeight(),(geometry.width()+1)/2,(geometry.height()+1)/2);
        width=viewport.width();height=viewport.height();
        imageWidth=px(geometry.width());imageHeight=px(geometry.height());
        super.initContents();font=Jx3UiSkin.backpackFont(minecraft.font);
        leftPos=(int)Math.round(Math.max(0,width-imageWidth)*HudSettings.get().characterX);
        topPos=(int)Math.round(Math.max(0,height-imageHeight)*HudSettings.get().characterY);
        slotBounds.clear();
        for(var slot:menu.slots){var access=(InventorySlotAccessor)slot;access.mirrorMoon$setX(-10000);access.mirrorMoon$setY(-10000);}
        var heart=RpgClient.state.has("kungfu")?RpgClient.state.getAsJsonObject("kungfu"):null;
        var skill=heart==null?null:RpgClient.LIBRARY.get(heart.get("active").getAsString());
        cangjian=skill!=null&&skill.ui.schoolId==6||RpgClient.state.has("role")&&RpgClient.state.get("role").getAsString().equals("藏剑");
        if(menu instanceof com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgCharacterMenu characterMenu){
            for(var position:Jx3EquipmentSlot.values())if(position!=Jx3EquipmentSlot.BIG_SWORD||cangjian)
                bind(menu.slots.get(characterMenu.equipmentStart()+position.ordinal()),position.box(cangjian));
        }else{
            bind(menu.slots.get(5),"Box_Helm");bind(menu.slots.get(6),"Box_Chest");
            bind(menu.slots.get(7),"Box_Pants");bind(menu.slots.get(8),"Box_Boots");
            menu.slots.stream().filter(s->s.container==minecraft.player.getInventory()&&s.getContainerSlot()==minecraft.player.getInventory().selected)
                    .findFirst().ifPresent(s->bind(s,"Box_MeleeWeapon"));
            bind(menu.slots.get(45),"Box_RangeWeapon");
        }
        clearWidgets();
        control("character","Btn_Close",0,"",this::onClose);
        control("character","CheckBox_StrengthenPage",0,text("STR_STRENGTHEN_1","强化"),()->Jx3DesktopScreen.openRefining(Jx3EquipmentSlot.MELEE_WEAPON));
        for(int n=1;n<=4;n++)equipmentControl(n);
        control("charinfo","Btn_More",geometry.informationX(),text("STR_HELPER_MORE","详细"),()->{more=!more;init(minecraft,width,height);});
        if(more){
            control("charinfomore","Btn_Close",geometry.detailsX(),"",()->{more=false;detailDragging=false;init(minecraft,width,height);});
            control("charinfomore","Btn_Up1",geometry.detailsX(),"",()->scrollDetails(-13));
            control("charinfomore","Btn_Down1",geometry.detailsX(),"",()->scrollDetails(13));
        }
    }

    private void bind(Slot slot,String section) {
        var r=Jx3EquipmentBoxLayout.bounds(source("character"),section);var access=(InventorySlotAccessor)slot;
        access.mirrorMoon$setX(Jx3EquipmentBoxLayout.nativeOrigin(r.x(),r.width()));
        access.mirrorMoon$setY(Jx3EquipmentBoxLayout.nativeOrigin(r.y(),r.height()));
        slotBounds.put(slot,r);
    }
    private void equipmentControl(int number){
        String section="CheckBox_PageNum"+number;var r=rect("character",section);
        addRenderableWidget(new Button(leftPos+r.x(),topPos+r.y(),r.width(),r.height(),Component.literal(Integer.toString(number)),ignored->Jx3CombatPresets.equipment(number),narration->narration.get()){
            @Override protected void renderWidget(GuiGraphics g,int mx,int my,float partial){
                boolean selected=Jx3CombatPresets.equipmentActive()==number;
                Jx3UiSkin.drawState(g,"character/"+section.toLowerCase(Locale.ROOT),!Jx3CombatPresets.equipmentAvailable()?"disabled":selected?"checked":isHoveredOrFocused()?"hover":"normal",getX(),getY(),getWidth(),getHeight());
                var text=rect("character","Text_PageNum"+number);
                Jx3OriginalText.drawBox(g,Jx3UiSkin.layout("character"),"Text_PageNum"+number,Integer.toString(number),leftPos+text.x(),topPos+text.y(),text.width(),text.height(),0xFFE4DEC9);
            }
        });
    }

    private void control(String panel,String section,int offset,String label,Runnable action) {
        var r=rect(panel,section);
        addRenderableWidget(new Button(leftPos+px(offset)+r.x(),topPos+r.y(),r.width(),r.height(),Component.literal(label),ignored->action.run(),narration->narration.get()) {
            private boolean pressed;
            @Override public boolean mouseClicked(double x,double y,int button){boolean result=super.mouseClicked(x,y,button);pressed=result;return result;}
            @Override public boolean mouseReleased(double x,double y,int button){pressed=false;return super.mouseReleased(x,y,button);}
            @Override protected void renderWidget(GuiGraphics g,int mx,int my,float dt){
                Jx3UiSkin.drawState(g,panel+"/"+section.toLowerCase(Locale.ROOT),!active?"disabled":pressed?"pressed":isHoveredOrFocused()?"hover":"normal",getX(),getY(),getWidth(),getHeight());
                if(!getMessage().getString().isEmpty())Jx3OriginalText.drawBox(g,source(panel),"Text_More",getMessage().getString(),getX(),getY(),getWidth(),getHeight(),0xFFE6E1D3);
            }
        });
    }

    private void image(GuiGraphics g,String panel,String section,int offset) {
        var layout=source(panel);String sprite=panel+"/"+section.toLowerCase(Locale.ROOT);var art=Jx3UiSkin.sprite(sprite);
        if(art==null)return;var r=layout.rectangle(section,art.width,art.height);
        Jx3OriginalImage.draw(g,sprite,layout.number(section,"ImageType",0),layout.number(section,"Alpha",255),
                leftPos+offset*.5f+r.x()*.5f,topPos+r.y()*.5f,(layout.number(section,"AutoSize",0)!=0?art.width:r.width())*.5f,
                (layout.number(section,"AutoSize",0)!=0?art.height:r.height())*.5f,.5f);
    }
    private void label(GuiGraphics g,String panel,String section,int offset,String text,int color) {
        Jx3OriginalText.draw(g,source(panel),section,text,leftPos+px(offset),topPos,color);
    }
    private String caption(Jx3CharacterAttributes.Row row){return row.caption.isEmpty()?row.fallback:text(row.caption,row.fallback);}
    private List<Jx3CharacterAttributes.Row> selectedAttributes(){return Jx3CharacterAttributes.selected(HudSettings.get().characterAttributes);}
    private com.google.gson.JsonObject equipmentScore(){
        var attributes=RpgClient.state.getAsJsonObject("equipmentAttributes");
        var score=attributes==null?null:attributes.getAsJsonObject("score");
        return score!=null&&score.has("available")&&score.get("available").getAsBoolean()?score:null;
    }
    private Jx3Layout.Rect scoreRect(String section){var r=rect("charinfo",section);return new Jx3Layout.Rect(leftPos+px(geometry.informationX())+r.x(),topPos+r.y(),r.width(),r.height());}
    private void scoreTooltip(GuiGraphics graphics,int x,int y){
        var score=equipmentScore();if(score==null)return;
        boolean total=scoreRect("Image_Equipment").contains(x,y)||scoreRect("Text_Score").contains(x,y);
        var lines=new ArrayList<Component>();String colon=text("STR_COLON","：");
        if(total)lines.add(Component.literal(text("STR_ITEM_H_ITEM_SCORE","装备分数<D0>").replace("<D0>",score.get("total").getAsString())));
        String[] keys={"base","strength","mounts"},captions={"STR_EQUIP_BASE_SCORES","STR_EQUIP_STRENGTH_SCORES","STR_EQUIP_STONE_SCORES"};
        for(int i=0;i<3;i++)if(total||scoreRect("Image_EquipSorce"+(i+1)).contains(x,y))lines.add(Component.literal(text(captions[i],"")+colon+score.get(keys[i]).getAsString()));
        if(!lines.isEmpty())graphics.renderComponentTooltip(Jx3UiSkin.font(18),lines,x,y);
    }
    private Jx3Layout.Rect detailContent(){var r=rect("charinfomore","Handle_Message");return new Jx3Layout.Rect(leftPos+px(geometry.detailsX())+r.x(),topPos+r.y(),r.width(),r.height());}
    private Jx3Layout.Rect detailTrack(){var r=rect("charinfomore","Scroll_List1");return new Jx3Layout.Rect(leftPos+px(geometry.detailsX())+r.x(),topPos+r.y(),r.width(),r.height());}
    private int detailHeight(){var l=source("charinfomore");return Jx3CharacterAttributes.Row.values().length*px(l.number("Handle_Property","Height",26))+Jx3CharacterAttributes.Group.values().length*(px(l.number("Handle_Text","Height",20))+px(l.number("Handle_Divide","Height",8)));}
    private int detailLimit(){return Math.max(0,detailHeight()-detailContent().height());}
    private void scrollDetails(int pixels){detailScroll=Math.max(0,Math.min(detailLimit(),detailScroll+pixels));}
    private Jx3Layout.Rect detailThumb(){var r=detailTrack();int h=Math.min(r.height(),px(source("charinfomore").number("Btn_Scroll","Height",60)));return new Jx3Layout.Rect(r.x(),r.y()+(int)Math.round((r.height()-h)*detailScroll/(double)Math.max(1,detailLimit())),px(source("charinfomore").number("Btn_Scroll","Width",12)),h);}
    private void detailLabel(GuiGraphics g,String section,String ancestor,String value,int x,int y,int color){
        var l=source("charinfomore");var r=l.within(section,ancestor,0,0);
        Jx3OriginalText.drawBox(g,l,section,value,x+px(r.x()),y+px(r.y()),px(r.width()),px(r.height()),color);
    }
    private void detailImage(GuiGraphics g,String section,String ancestor,int x,int y){
        var r=source("charinfomore").within(section,ancestor,0,0);Jx3UiSkin.draw(g,"charinfomore/"+section.toLowerCase(Locale.ROOT),x+px(r.x()),y+px(r.y()),px(r.width()),px(r.height()));
    }
    private void renderDetails(GuiGraphics g,CombatStats stats,double armor,int mx,int my){
        detailHits.clear();scrollDetails(0);var l=source("charinfomore");var content=detailContent();var track=detailTrack();int y=content.y()-detailScroll;
        Jx3GuiGraphics.localScissor(g,content.x(),content.y(),track.x(),content.y()+content.height());
        try{
            for(var line:Jx3CharacterAttributes.details()){
                if(line.heading()){
                    detailLabel(g,"Text_GroupName","Handle_Text",text(line.group().caption,line.group().fallback),content.x(),y,0xFFE1DFC9);
                    y+=px(l.number("Handle_Text","Height",20));detailImage(g,"Image_Divide","Handle_Divide",content.x()+px(l.number("Handle_Divide","Left",0)),y);y+=px(l.number("Handle_Divide","Height",8));continue;
                }
                var row=line.row();int h=px(l.number("Handle_Property","Height",26));var hit=new Jx3Layout.Rect(content.x(),Math.max(y,content.y()),Math.max(0,track.x()-content.x()),Math.max(0,Math.min(y+h,content.y()+content.height())-Math.max(y,content.y())));
                boolean hovered=hit.height()>0&&hit.contains(mx,my),checked=HudSettings.get().characterAttributes.contains(row.key());
                if(hit.height()>0)detailHits.put(row,hit);
                if(hovered)detailImage(g,"Image_HightLight","Handle_Property",content.x(),y);
                var check=l.within("Image_Check","Handle_Property",20,20);
                Jx3UiSkin.draw(g,"charinfomore/check_"+Jx3CharacterAttributes.checkboxFrame(checked,hovered),content.x()+px(check.x()),y+px(check.y()),px(check.width()),px(check.height()));
                detailLabel(g,"Text_ClassInfoLabel","Handle_Property",caption(row),content.x(),y,0xFFCBC9BA);
                detailLabel(g,"Text_ClassInfoValue","Handle_Property",row.format(row.value(stats,RpgClient.rules,armor)),content.x(),y,0xFFE1DFC9);y+=h;
            }
        }finally{g.flush();g.disableScissor();}
        if(detailLimit()>0){var thumb=detailThumb();Jx3UiSkin.drawState(g,"charinfomore/btn_scroll",detailDragging?"pressed":thumb.contains(mx,my)?"hover":"normal",thumb.x(),thumb.y(),thumb.width(),thumb.height());}
    }

    @Override protected void renderBg(GuiGraphics g,float dt,int mx,int my) {
        for(String name:List.of("Image_Bg_376x500","Image_Bg_Title_376x500","Image_Bg_376x500_Ornament"))image(g,"character",name,0);
        int informationX=geometry.informationX(),detailsX=geometry.detailsX();
        for(String name:List.of("Image_Bg_Title_228x500","Image_Bg_228x500","Image_Bg_Title_228x500_Ornament","Image_Bg","Image_Bg_6","Image_ClassBg"))image(g,"charinfo",name,informationX);
        if(more)for(String name:List.of("Image_Bg_Title_228x500","Image_Bg_228x500","Image_Bg_Title_228x500_Ornament"))image(g,"charinfomore",name,detailsX);
        for(var position:Jx3EquipmentSlot.values()){
            if(position==Jx3EquipmentSlot.BIG_SWORD&&!cangjian)continue;
            String name=position.image;
            if(cangjian)name=switch(position){case MELEE_WEAPON->"Image_LightSword";case RANGE_WEAPON->"Image_RangeWeaponCJ";case ARROW->"Image_AmmoPouchCJ";default->name;};
            image(g,"character",name,0);
        }
        var player=minecraft.player;
        g.flush();InventoryScreen.renderEntityInInventoryFollowsAngle(g,leftPos+px(189),topPos+px(427),px(135),.15f,.03f,player);
        label(g,"character","Text_Playername",0,player.getName().getString(),0xFFEFE9D9);
        var stats=RpgClient.state.getAsJsonObject("stats");if(stats==null)return;
        var derived=SkillCodec.GSON.fromJson(stats,CombatStats.class);
        label(g,"character","Text_Lv",0,text("TIP_LEVEL_WHAT","等级<D0>").replace("<D0>",Integer.toString(derived.level)),0xFFE7D998);
        label(g,"charinfo","Text_Title",informationX,text("STR_PROPERTY_INFO","属性"),0xFFF1E4C5);
        var score=equipmentScore();
        if(score!=null){
            var r=scoreRect("Image_Equipment");Jx3UiSkin.draw(g,"charinfo/score_badge_"+score.get("badgeFrame").getAsInt(),r.x(),r.y(),r.width(),r.height());
            String[] parts={"base","strength","mounts"};
            for(int i=0;i<3;i++){image(g,"charinfo","Image_EquipSorce"+(i+1),informationX);if(score.get(parts[i]).getAsInt()>0)image(g,"charinfo","Image_EquipSorce"+(i+1)+"_1",informationX);}
        }
        label(g,"charinfo","Text_Score",informationX,score!=null&&score.get("total").getAsInt()>0?score.get("total").getAsString():"",0xFFDDD8C1);
        label(g,"charinfo","Text_Equipmentscore",informationX,text("STR_EQUIPMENTSCORE","装备分数"),0xFFEAE2C7);
        label(g,"charinfo","Text_T1",informationX,text("STR_ATTACK_SCORE_TITLE","攻击"),0xFFCFCABB);
        label(g,"charinfo","Text_AttackValue",informationX,String.format(Locale.ROOT,"%.1f",derived.power(SkillDefinition.DamageKind.PHYSICAL,RpgClient.rules)),0xFFE1DFC9);
        label(g,"charinfo","Text_T2",informationX,text("STR_SHOUYU","守御"),0xFFCFCABB);
        label(g,"charinfo","Text_ToughValue",informationX,String.format(Locale.ROOT,"%.1f",derived.defense(SkillDefinition.DamageKind.PHYSICAL)+minecraft.player.getArmorValue()*RpgClient.rules.vanillaArmorToDefense),0xFFE1DFC9);
        label(g,"charinfo","Text_Class",informationX,text("STR_ANIMALS_ATTRIBUTE","属性"),0xFFE1DFC9);
        double armor=minecraft.player.getArmorValue()*RpgClient.rules.vanillaArmorToDefense;
        var rows=selectedAttributes();statScroll=Math.max(0,Math.min(statScroll,Math.max(0,rows.size()-7)));
        var name=rect("charinfo","Text_ClassInfoLabel");var value=rect("charinfo","Text_ClassInfoValue");
        int rowHeight=px(Jx3UiSkin.layout("charinfo").number("Handle_Item","Height",30));
        for(int i=statScroll;i<Math.min(rows.size(),statScroll+7);i++){
            var row=rows.get(i);int y=topPos+name.y()+(i-statScroll)*rowHeight;
            Jx3OriginalText.drawBox(g,source("charinfo"),"Text_ClassInfoLabel",caption(row),leftPos+px(informationX)+name.x(),y,name.width(),name.height(),0xFFCBC9BA);
            Jx3OriginalText.drawBox(g,source("charinfo"),"Text_ClassInfoValue",row.format(row.value(derived,RpgClient.rules,armor)),leftPos+px(informationX)+value.x(),y,value.width(),value.height(),0xFFE1DFC9);
        }
        if(more){label(g,"charinfomore","Text_Title",detailsX,text("STR_PROPERTY_INFO2","详细属性"),0xFFF1E4C5);renderDetails(g,derived,armor,mx,my);}
    }
    @Override protected void renderLabels(GuiGraphics g,int x,int y) {}
    @Override protected boolean isHovering(int x,int y,int w,int h,double mx,double my) {
        if(w==16&&h==16)for(var entry:slotBounds.entrySet())if(entry.getKey().x==x&&entry.getKey().y==y){
            var box=entry.getValue();
            if(renderingOriginalSlots){mx=boxMouseX;my=boxMouseY;}
            return box.contains(mx-leftPos,my-topPos);
        }
        return super.isHovering(x,y,w,h,mx,my);
    }
    @Override protected void renderContents(GuiGraphics g,int x,int y,float dt){
        var window=minecraft.getWindow();
        boxMouseX=viewport.local(minecraft.mouseHandler.xpos()*window.getGuiScaledWidth()/window.getScreenWidth());
        boxMouseY=viewport.local(minecraft.mouseHandler.ypos()*window.getGuiScaledHeight()/window.getScreenHeight());
        if(Jx3DesktopScreen.background())boxMouseX=boxMouseY=-10000;
        boxPaints.clear();iconPaints.clear();nativeHoverFills=0;nativeDistributionFills=0;
        renderingOriginalSlots=true;
        try{super.renderContents(g,x,y,dt);}finally{renderingOriginalSlots=false;drawingSlot=-1;}
        renderTooltip(g,x,y);scoreTooltip(g,x,y);
    }
    @Override protected boolean clickContents(double x,double y,int button) {
        if(button==0){pressedBox=-1;
            if(children().stream().noneMatch(w->w.isMouseOver(x,y)))for(var e:slotBounds.entrySet())
                if(e.getKey().isActive()&&e.getValue().contains(x-leftPos,y-topPos)){pressedBox=e.getKey().index;break;}}
        if(more&&button==0){
            for(var entry:detailHits.entrySet())if(entry.getValue().contains(x,y)){
                var selected=HudSettings.get().characterAttributes;String key=entry.getKey().key();if(!selected.remove(key))selected.add(key);HudSettings.save();statScroll=Math.min(statScroll,Math.max(0,selected.size()-7));return true;
            }
            var track=detailTrack();if(detailLimit()>0&&track.contains(x,y)){var thumb=detailThumb();detailDragOffset=thumb.contains(x,y)?y-thumb.y():thumb.height()/2d;detailDragging=true;dragContents(x,y,button,0,0);return true;}
        }
        if(button==0&&menu.getCarried().isEmpty()&&children().stream().noneMatch(w->w.isMouseOver(x,y))&&x>=leftPos&&x<leftPos+px(310)&&y>=topPos&&y<topPos+px(30)){
            dragging=true;dragX=x-leftPos;dragY=y-topPos;return true;
        }
        ((ContainerInputAccessor)(Object)this).mirrorMoon$setLastClickTime(0);return super.clickContents(x,y,button);
    }
    @Override protected boolean dragContents(double x,double y,int button,double dx,double dy) {
        if(detailDragging){var track=detailTrack();var thumb=detailThumb();detailScroll=(int)Math.round(Math.max(0,Math.min(1,(y-detailDragOffset-track.y())/Math.max(1,track.height()-thumb.height())))*detailLimit());return true;}
        if(!dragging)return super.dragContents(x,y,button,dx,dy);
        HudSettings.get().characterX=Math.max(0,Math.min(1,(x-dragX)/Math.max(1,width-imageWidth)));
        HudSettings.get().characterY=Math.max(0,Math.min(1,(y-dragY)/Math.max(1,height-imageHeight)));
        init(minecraft,width,height);return true;
    }
    @Override protected boolean releaseContents(double x,double y,int button){if(detailDragging){detailDragging=false;return true;}if(dragging){dragging=false;HudSettings.save();return true;}return super.releaseContents(x,y,button);}
    @Override protected void releasePointer(int button){if(button==0)pressedBox=-1;}
    @Override protected void slotClicked(Slot slot,int id,int button,net.minecraft.world.inventory.ClickType type){
        if(type==net.minecraft.world.inventory.ClickType.PICKUP&&slot!=null&&slot.hasItem()){
            var box=slotBounds.get(slot);if(box!=null){carriedWidth=box.width();carriedHeight=box.height();}}
        super.slotClicked(slot,id,button,type);
    }
    @Override protected boolean scrollContents(double x,double y,double amount){if(more&&x>=leftPos+px(geometry.detailsX())&&x<leftPos+imageWidth){scrollDetails(amount<0?13:-13);return true;}if(x>=leftPos+px(geometry.informationX())&&x<leftPos+px(geometry.detailsX())){statScroll=Math.max(0,Math.min(Math.max(0,selectedAttributes().size()-7),statScroll+(amount<0?1:-1)));return true;}return super.scrollContents(x,y,amount);}
    double carriedWidth(){return carriedWidth;}
    double carriedHeight(){return carriedHeight;}
    boolean desktopContains(double x,double y){x=viewport.local(x);y=viewport.local(y);return x>=leftPos&&x<leftPos+imageWidth&&y>=topPos&&y<topPos+imageHeight;}
    @Override public boolean keyPressed(int key,int scan,int mods){if(key==org.lwjgl.glfw.GLFW.GLFW_KEY_C){onClose();return true;}return super.keyPressed(key,scan,mods);}
    @Override public void removed(){detailDragging=false;pressedBox=-1;drawingSlot=-1;detailHits.clear();for(int i=0;i<origins.length;i++){var access=(InventorySlotAccessor)menu.slots.get(i);access.mirrorMoon$setX(origins[i][0]);access.mirrorMoon$setY(origins[i][1]);}super.removed();}
    Jx3Layout.Rect equipmentHit(int number){var r=rect("character","CheckBox_PageNum"+number);return new Jx3Layout.Rect(viewport.pixel(leftPos+r.x()),viewport.pixel(topPos+r.y()),viewport.pixel(r.width()),viewport.pixel(r.height()));}
    Jx3Layout.Rect equipmentSlotHit(Jx3EquipmentSlot position){var r=rect("character",position.box(cangjian));return new Jx3Layout.Rect(viewport.pixel(leftPos+r.x()),viewport.pixel(topPos+r.y()),viewport.pixel(r.width()),viewport.pixel(r.height()));}
    Jx3Layout.Rect moreHit(){var r=rect("charinfo","Btn_More");return new Jx3Layout.Rect(viewport.pixel(leftPos+px(geometry.informationX())+r.x()),viewport.pixel(topPos+r.y()),viewport.pixel(r.width()),viewport.pixel(r.height()));}
    Jx3Layout.Rect scoreHit(){var r=scoreRect("Image_Equipment");return new Jx3Layout.Rect(viewport.pixel(r.x()),viewport.pixel(r.y()),viewport.pixel(r.width()),viewport.pixel(r.height()));}
    Jx3CharacterGeometry characterGeometry(){return geometry;}
    Jx3Layout.Rect attributeHit(Jx3CharacterAttributes.Row row){var r=detailHits.get(row);if(r==null)throw new IllegalArgumentException("Attribute row is outside viewport");return new Jx3Layout.Rect(viewport.pixel(r.x()),viewport.pixel(r.y()),viewport.pixel(r.width()),viewport.pixel(r.height()));}
    Jx3Layout.Rect attributeThumbHit(){var r=detailThumb();return new Jx3Layout.Rect(viewport.pixel(r.x()),viewport.pixel(r.y()),viewport.pixel(r.width()),viewport.pixel(r.height()));}
    int attributeScroll(){return detailScroll;}
    List<String> selectedAttributeKeys(){return selectedAttributes().stream().map(Jx3CharacterAttributes.Row::key).toList();}
}
