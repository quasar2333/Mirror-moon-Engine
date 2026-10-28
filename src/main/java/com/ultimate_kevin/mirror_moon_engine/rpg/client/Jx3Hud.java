package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.google.gson.*;
import com.ultimate_kevin.mirror_moon_engine.mod.Mod;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.entity.LivingEntity;
import java.util.*;
import static com.ultimate_kevin.mirror_moon_engine.rpg.model.HudLayout.Part.*;

/** Original unit/cast artwork and action-bar widgets, backed by the existing server skill runtime. */
public final class Jx3Hud {
    private Jx3Hud() {}
    private static int px(int value) { return (int)Math.round(value*.5); }
    private static double elapsed() { return Math.max(0,Math.min(20,(System.nanoTime()-RpgClient.stateReceived)/1e9*20)); }

    public static boolean replaces(net.minecraft.resources.ResourceLocation overlay) {
        if(Jx3ChatPane.ready()&&net.minecraftforge.client.gui.overlay.VanillaGuiOverlay.CHAT_PANEL.id().equals(overlay))return true;
        for(var item:List.of(net.minecraftforge.client.gui.overlay.VanillaGuiOverlay.HOTBAR,
                net.minecraftforge.client.gui.overlay.VanillaGuiOverlay.PLAYER_HEALTH,
                net.minecraftforge.client.gui.overlay.VanillaGuiOverlay.ARMOR_LEVEL,
                net.minecraftforge.client.gui.overlay.VanillaGuiOverlay.FOOD_LEVEL,
                net.minecraftforge.client.gui.overlay.VanillaGuiOverlay.AIR_LEVEL,
                net.minecraftforge.client.gui.overlay.VanillaGuiOverlay.EXPERIENCE_BAR,
                net.minecraftforge.client.gui.overlay.VanillaGuiOverlay.MOUNT_HEALTH,
                net.minecraftforge.client.gui.overlay.VanillaGuiOverlay.JUMP_BAR,
                net.minecraftforge.client.gui.overlay.VanillaGuiOverlay.CROSSHAIR,
                net.minecraftforge.client.gui.overlay.VanillaGuiOverlay.ITEM_NAME,
                net.minecraftforge.client.gui.overlay.VanillaGuiOverlay.POTION_ICONS))
            if(item.id().equals(overlay))return true;
        return false;
    }

    public static HudLayout.Rect rectangle(HudLayout layout,HudLayout.Part part,int screenWidth,int screenHeight) {
        var view=Jx3UiMetrics.viewport(screenWidth,screenHeight,layout.uiScale);
        return view.screen(rectangleDesign(layout,part,view.width(),view.height()));
    }

    public static HudLayout.Rect rectangleDesign(HudLayout layout,HudLayout.Part part,int screenWidth,int screenHeight) {
        var base=rectangleBase(layout,part,screenWidth,screenHeight);
        return Jx3Buffs.PARTS.contains(part)?Jx3Buffs.fitFrame(layout,part,base,screenWidth,screenHeight):base;
    }

    private static HudLayout.Rect rectangleBase(HudLayout layout,HudLayout.Part part,int screenWidth,int screenHeight) {
        if(part==SECONDARY&&layout.parts.get(part).originalAnchor)
            return Jx3ActionBarGeometry.secondary(rectangleBase(layout,PRIMARY,screenWidth,screenHeight),Jx3ActionBars.count(),layout.parts.get(part).scale,screenWidth,screenHeight,Jx3ActionBarGeometry.top(layout));
        String name=switch(part){case PLAYER->"player";case TARGET,FOCUS->"target";case BUFFS,DEBUFFS,TARGET_BUFFS,TARGET_DEBUFFS->Jx3Buffs.layout(part);case CAST->"cast";case PARTY->"raid";case CHAT->"chat";default->"";};
        var original=Jx3UiSkin.layout(name);
        int w,h;
        if(Jx3Buffs.PARTS.contains(part)){w=Jx3Buffs.width(layout,part);h=Jx3Buffs.height(layout,part);}
        else if(part==MINIMAP&&Jx3Minimap.ready()){w=130;h=140;}
        else if(part==PARTY&&layout.partyCompact&&Jx3CompactParty.ready()){w=Jx3CompactParty.designWidth();h=Jx3CompactParty.designHeight();}
        else if(part==CHAT&&Jx3ChatPane.ready()){w=Jx3ChatPane.designWidth();h=Jx3ChatPane.designHeight();}
        else if(original!=null){w=px(original.width());h=px(original.height());}
        else if(part==PRIMARY){w=Jx3ActionBars.mainWidth();h=Jx3ActionBars.mainHeight();}
        else if(Jx3ActionBars.parts().contains(part)){var grid=Jx3ActionBars.grid(layout,part);w=grid.width();h=grid.height();}
        else if(part==GCD&&Jx3UiSkin.layout("target")!=null){w=113;h=22;}
        else if(EnumSet.of(RESOURCES,RESOURCE2,RESOURCE3,RESOURCE4,MOUNT_RESOURCE).contains(part)&&Jx3UiSkin.layout("target")!=null){w=113;h=10;}
        else return layout.rect(part,screenWidth,screenHeight);
        if(part==PARTY&&!layout.partyCompact&&Jx3PartyFrames.ready())h=Math.max(h,Jx3PartyFrames.designHeight());
        var p=layout.parts.get(part);
        int reserved=part==CHAT&&Jx3ChatPane.ready()?Jx3ChatPane.reserveDesignHeight():0;
        float scale=(float)Math.min(p.scale,Math.min(screenWidth/(double)Math.max(1,w),screenHeight/(double)Math.max(1,h+reserved)));
        int rw=(int)Math.ceil(w*scale),rh=(int)Math.ceil(h*scale);
        Jx3Anchor anchor=null;
        if(p.originalAnchor) {
            var defaults=Jx3UiSkin.runtimeDefault(name);
            anchor=defaults==null?(original==null?null:original.anchor()):defaults.anchor();
            if(part==PRIMARY)anchor=Jx3ActionBarGeometry.MAIN;
            if(part==CUSTOM1||part==CUSTOM2)anchor=new Jx3Anchor(Jx3Anchor.Point.BOTTOMCENTER,Jx3Anchor.Point.BOTTOMCENTER,26,part==CUSTOM1?-118:-166);
        }
        if(anchor!=null) {
            var at=anchor.position(screenWidth,screenHeight,rw,rh,(int)Math.ceil(reserved*scale),scale*.5);
            return new HudLayout.Rect(at.x(),at.y(),rw,rh,scale);
        }
        return new HudLayout.Rect((int)Math.round(Math.max(0,screenWidth-rw)*p.x),
                (int)Math.round(Math.max(0,screenHeight-rh-(int)Math.ceil(reserved*scale))*p.y),rw,rh,scale);
    }

    private static void originalDefaults(HudLayout layout,int width,int height) {
        if(layout.jx3LayoutVersion>=6)return;
        int previousVersion=layout.jx3LayoutVersion;
        // Player.lua DefaultAnchor TOPLEFT (5,13); Target12.ini TOPLEFT (480,13).
        if(layout.jx3LayoutVersion<1){
            position(layout,PLAYER,px(5),px(13),width,height);
            position(layout,TARGET,px(480),px(13),width,height);
            layout.parts.get(PLAYER).originalAnchor=Jx3UiSkin.layout("player").anchor()!=null;
            layout.parts.get(TARGET).originalAnchor=Jx3UiSkin.layout("target").anchor()!=null;
            layout.parts.get(PRIMARY).x=.5;layout.parts.get(PRIMARY).y=.98;
            layout.parts.get(SECONDARY).x=.5;layout.parts.get(SECONDARY).y=.85;
            layout.parts.get(PRIMARY).originalAnchor=true;layout.parts.get(SECONDARY).originalAnchor=true;
            layout.parts.get(CAST).x=.5;layout.parts.get(CAST).y=.72;
            layout.jx3LayoutVersion=1;
        }
        // RaidPanel.lua defaults: TOPLEFT (20,240); its handles determine the dynamic height.
        if(layout.jx3LayoutVersion<2&&Jx3PartyFrames.ready()){position(layout,PARTY,px(20),px(240),width,height);layout.jx3LayoutVersion=2;}
        if(layout.jx3LayoutVersion<3&&Jx3ChatPane.ready()) {
            position(layout,CHAT,px(20),px(520),width,height);
            layout.parts.get(CHAT).originalAnchor=Jx3UiSkin.runtimeDefault("chat")!=null;
            layout.jx3LayoutVersion=3;
        }
        // Existing saved user positions remain authoritative during this schema upgrade.
        if(layout.jx3LayoutVersion==3)layout.jx3LayoutVersion=4;
        if(layout.jx3LayoutVersion<5){
            var main=layout.parts.get(PRIMARY);var second=layout.parts.get(SECONDARY);
            if(main.x==.5&&main.y==.98&&second.x==.5&&second.y==.85){
                main.y=1;
                main.originalAnchor=true;second.originalAnchor=true;
                var frame=rectangleDesign(layout,PRIMARY,width,height);
                position(layout,SECONDARY,frame.x()+Jx3ActionBars.originX(PRIMARY),frame.y()+Jx3ActionBars.originY(layout,PRIMARY)-24,width,height);
            }
            layout.jx3LayoutVersion=5;
        }
        if(layout.jx3LayoutVersion<6&&Jx3UiSkin.layout("target_buffs")!=null){
            for(var part:List.of(DEBUFFS,TARGET_BUFFS,TARGET_DEBUFFS))layout.parts.get(part).originalAnchor=true;
            var own=layout.parts.get(BUFFS);if(own.x==.025&&own.y==.23)own.originalAnchor=true;
            layout.jx3LayoutVersion=6;
        }
        if(previousVersion!=layout.jx3LayoutVersion&&layout==HudSettings.get())HudSettings.save();
    }

    public static void moveDesign(HudLayout layout,HudLayout.Part part,double x,double y,int width,int height) {
        layout.parts.get(part).originalAnchor=false;
        position(layout,part,x,y,width,height);
    }

    private static void position(HudLayout layout,HudLayout.Part part,double x,double y,int width,int height) {
        var rect=rectangleBase(layout,part,width,height);var p=layout.parts.get(part);
        p.x=Math.max(0,Math.min(1,x/(double)Math.max(1,width-rect.width())));
        int reserved=part==CHAT&&Jx3ChatPane.ready()?(int)Math.ceil(Jx3ChatPane.reserveDesignHeight()*rect.scale()):0;
        p.y=Math.max(0,Math.min(1,y/(double)Math.max(1,height-rect.height()-reserved)));
    }

    private static long normalFrames,editorFrames;
    private static final List<String> castPasses=new ArrayList<>();
    static List<String> castPasses(){return List.copyOf(castPasses);}
    static void beginFrame(){castPasses.clear();}
    private static HudLayout editedLayout;
    private static float editorCanvasScale;
    private static final EnumSet<HudLayout.Part> editorParts=EnumSet.noneOf(HudLayout.Part.class);
    record ActionPaint(int slot,String skill,boolean item,double x,double y,double width,double height,
                       double elapsedFraction,int cooldownFont,String cooldownText,boolean disabled,boolean pressed,boolean hovered,
                       int charges,boolean charged,double recoveryProgress) {}
    private static final List<ActionPaint> actionPaints=new ArrayList<>();
    static List<ActionPaint> actionPaints(){return List.copyOf(actionPaints);}
    static long normalFrames(){return normalFrames;}
    static long editorFrames(){return editorFrames;}
    static HudLayout editedLayout(){return editedLayout;}
    static float editorCanvasScale(){return editorCanvasScale;}
    static Set<HudLayout.Part> editorParts(){return Set.copyOf(editorParts);}

    public static void render(GuiGraphics output,float partial,HudLayout layout,boolean edit) {
        if(output instanceof Jx3GuiGraphics canvas){renderDesign(canvas,partial,layout,edit);return;}
        var view=Jx3UiMetrics.viewport(output.guiWidth(),output.guiHeight(),layout.uiScale);
        var graphics=Jx3GuiGraphics.canvas(output,view);
        boolean tips = Minecraft.getInstance().screen == null && !edit;
        if (tips) Jx3Tooltip.begin(null, view.width(), view.height());
        try { renderDesign(graphics,partial,layout,edit); if (tips) Jx3Tooltip.finish(graphics); }
        finally { graphics.flush(); }
    }

    private static void renderDesign(GuiGraphics g,float partial,HudLayout layout,boolean edit) {
        actionPaints.clear();Jx3Buffs.beginFrame();
        if(edit){editorFrames++;editedLayout=layout;editorCanvasScale=g.pose().last().pose().m00();editorParts.clear();}else normalFrames++;
        var mc=Minecraft.getInstance();if(mc.player==null||mc.level==null)return;
        originalDefaults(layout,g.guiWidth(),g.guiHeight());
        int hoveredSlot=-1;
        if(!edit&&mc.screen==null&&Mod.isCameraActive(mc)&&!Mod.isCameraControlHeld()
                &&!com.ultimate_kevin.mirror_moon_engine.client.TargetContextOverlay.open()){
            double x=mc.mouseHandler.xpos()*g.guiWidth()/mc.getWindow().getScreenWidth();
            double y=mc.mouseHandler.ypos()*g.guiHeight()/mc.getWindow().getScreenHeight();
            hoveredSlot=slotAtDesign(layout,x,y,g.guiWidth(),g.guiHeight());
        }
        // ChatPanel_Normal is parented to Lowest2; RaidPanel belongs to Normal.
        for(var part:List.of(CHAT,PLAYER,TARGET,FOCUS,PRIMARY,SECONDARY,CUSTOM1,CUSTOM2,BUFFS,DEBUFFS,TARGET_BUFFS,TARGET_DEBUFFS,PARTY,GCD,RESOURCES,RESOURCE2,RESOURCE3,RESOURCE4,MOUNT_RESOURCE,MINIMAP,CAST)) {
            if(!layout.parts.get(part).visible||part==SECONDARY&&!layout.showSecondBar)continue;
            if(part==CAST&&!edit&&Jx3ScreenLayers.promotesCast(mc.screen))continue;
            if(part==CHAT&&(!Jx3ChatPane.ready()||mc.screen instanceof Jx3ChatScreen))continue;
            if(edit)editorParts.add(part);
            if(part==CAST&&RpgClient.state.has("cast")&&RpgClient.state.getAsJsonObject("cast").has("total"))Jx3ScreenLayers.nextLayer(g);
            var rect=rectangleDesign(layout,part,g.guiWidth(),g.guiHeight());
            g.pose().pushPose();g.pose().translate(rect.x(),rect.y(),0);g.pose().scale(rect.scale(),rect.scale(),1);
            switch(part) {
                case PLAYER->unit(g,mc.player,RpgClient.state,"player",false);
                case TARGET->{if(Mod.lockOnTarget instanceof LivingEntity e&&e.isAlive())unit(g,e,RpgClient.WATCHED.get(e.getId()),"target",true);}
                case FOCUS->{if(mc.level.getEntity(RpgClient.focusId) instanceof LivingEntity e&&e.isAlive()){unit(g,e,RpgClient.WATCHED.get(e.getId()),"target",true);Jx3Buffs.focus(g,RpgClient.WATCHED.get(e.getId()),layout);}}
                case PRIMARY,SECONDARY,CUSTOM1,CUSTOM2->{
                    if(part==PRIMARY)Jx3ActionBars.renderMain(g,layout);
                    g.pose().pushPose();g.pose().translate(Jx3ActionBars.originX(part),Jx3ActionBars.originY(layout,part),0);
                    actionBar(g,part,layout,hoveredSlot,edit);
                    g.pose().popPose();
                }
                case CAST->cast(g,RpgClient.state.getAsJsonObject("cast"),edit?"editor":"hud");
                case BUFFS,DEBUFFS,TARGET_BUFFS,TARGET_DEBUFFS->Jx3Buffs.render(g,part,layout);
                case PARTY->{if(layout.partyCompact)Jx3CompactParty.render(g,edit,layout.partyKungfuIcon);else Jx3PartyFrames.render(g,edit);}
                case CHAT->Jx3ChatPane.render(g,edit);
                case MINIMAP->Jx3Minimap.render(g,edit);
                case GCD->globalCooldown(g,edit);
                case RESOURCES,RESOURCE2,RESOURCE3,RESOURCE4,MOUNT_RESOURCE->resource(g,part,edit);
                default->{}
            }
            g.pose().popPose();
        }
        if(!edit)Jx3Notifications.gameResult(g);
        if(mc.screen==null&&Mod.isCameraActive(mc)) {
            double x=mc.mouseHandler.xpos()*g.guiWidth()/mc.getWindow().getScreenWidth();
            double y=mc.mouseHandler.ypos()*g.guiHeight()/mc.getWindow().getScreenHeight();
            int slot=slotAtDesign(layout,x,y,g.guiWidth(),g.guiHeight());
            if(!Jx3ActionBars.heartTooltip(g,layout,x,y)){
                if(slot>=0&&RpgClient.slot(slot)!=null)tooltip(g,RpgClient.slot(slot),(int)x,(int)y);
                else if(slot>=0&&Jx3ActionBars.lifeCraft(slot)!=null)g.renderComponentTooltip(Jx3UiSkin.font(18),List.of(Component.literal(Jx3ActionBars.lifeCraft(slot).name()),Component.literal("生活技艺 · 点击打开制造界面")),(int)x,(int)y);
                else if(slot>=0&&!Jx3ActionBars.item(slot).isEmpty())g.renderTooltip(Jx3UiSkin.font(18),Jx3ActionBars.item(slot),(int)x,(int)y);
                else if(!Jx3Buffs.tooltip(g,layout,x,y))Jx3PartyFrames.tooltip(g,layout,x,y);
            }
        }
    }

    private static Jx3ControlLayout.Box box(String layout,String section) {
        var source=Jx3UiSkin.layout(layout);var sprite=Jx3UiSkin.sprite(layout+"/"+section.toLowerCase(Locale.ROOT));
        var r=source.rectangle(section,sprite==null?0:sprite.width,sprite==null?0:sprite.height);
        return new Jx3ControlLayout.Box(r.x()*.5,r.y()*.5,r.width()*.5,r.height()*.5);
    }

    private static void image(GuiGraphics g,String layout,String section) {
        var r=box(layout,section);var source=Jx3UiSkin.layout(layout);
        Jx3OriginalImage.draw(g,layout+"/"+section.toLowerCase(Locale.ROOT),source.number(section,"ImageType",0),source.number(section,"Alpha",255),
                (float)r.x(),(float)r.y(),(float)r.width(),(float)r.height(),.5f);
    }

    private static void progress(GuiGraphics g,String layout,String section,double fraction) {
        var r=box(layout,section);
        Jx3OriginalImage.percentage(g,layout+"/"+section.toLowerCase(Locale.ROOT),Jx3UiSkin.layout(layout).number(section,"Alpha",255),
                (float)r.x(),(float)r.y(),(float)r.width(),(float)r.height(),fraction);
    }

    private static void text(GuiGraphics g,String text,int x,int y,int color) {
        g.drawString(Jx3UiSkin.backpackFont(Minecraft.getInstance().font),text,x,y,color,false);
    }

    private static void unit(GuiGraphics g,LivingEntity entity,JsonObject state,String layout,boolean target) {
        String[] frames=target?new String[]{"Image_TarRedManaBg1","Image_TarRedManaBg2","Image_TarRedManaBg3"}
                :new String[]{"Image_Back1","Image_Back2","Image_Back3"};
        for(String frame:frames)image(g,layout,frame);
        unitPortrait(g,entity,state,layout,target);
        var shield=Jx3DamageShield.resolve(entity.getHealth(),entity.getMaxHealth(),state==null?null:state.getAsJsonArray("buffs"));
        // Original child order: the absorption fill is behind health, using the same denominator.
        if(shield.visible())progress(g,layout,"Image_DefenseShield",shield.combinedFraction());
        progress(g,layout,"Image_Health",shield.healthFraction());
        var mana=RpgClient.rules.resources.get("mana");var resources=state==null?null:state.getAsJsonObject("resources");
        if(mana!=null)progress(g,layout,"Image_Mana",resources!=null&&resources.has("mana")?resources.get("mana").getAsDouble()/mana.maximum():0);
        var original=Jx3UiSkin.layout(layout);
        String name=entity.getDisplayName().getString(),nameSection=target?"Text_Target":"Text_Player";
        var nameBox=target?Jx3UnitNameLayout.target(original,
                Jx3UiSkin.font(original.number(nameSection,"FontScheme",0)).getSplitter().stringWidth(name),
                Jx3UiSkin.fontHeight(original.number(nameSection,"FontScheme",0))):box(layout,nameSection);
        Jx3OriginalText.drawColoredLineBox(g,original,nameSection,name,(float)nameBox.x(),(float)nameBox.y(),
                (float)nameBox.width(),(float)nameBox.height(),nameColor(entity));
        Jx3OriginalText.draw(g,original,"Text_Health",(int)Math.ceil(entity.getHealth())+" / "+(int)Math.ceil(entity.getMaxHealth()),0,0,0xFFFFFFFF);
        if(mana!=null&&resources!=null&&resources.has("mana"))Jx3OriginalText.draw(g,original,"Text_Mana",
                String.format(Locale.ROOT,"%.0f / %.0f",resources.get("mana").getAsDouble(),mana.maximum()),0,0,0xFFFFFFFF);
        if(target){if(HudSettings.get().targetDistance)text(g,String.format(Locale.ROOT,"%.1f尺",Minecraft.getInstance().player.distanceTo(entity)),149,35,0xFFE5E1D2);}
        else {
            var menuBox=box("player","Btn_RoleChange");
            var mc=Minecraft.getInstance();var window=mc.getWindow();
            var playerFrame=rectangle(HudSettings.get(),PLAYER,window.getGuiScaledWidth(),window.getGuiScaledHeight());
            double pointerX=(mc.mouseHandler.xpos()*window.getGuiScaledWidth()/window.getScreenWidth()-playerFrame.x())/playerFrame.scale();
            double pointerY=(mc.mouseHandler.ypos()*window.getGuiScaledHeight()/window.getScreenHeight()-playerFrame.y())/playerFrame.scale();
            boolean hover=menuBox.contains(pointerX,pointerY);
            Jx3OriginalImage.draw(g,"player/btn_rolechange_"+(hover?"hover":"normal"),0,255,
                    (float)menuBox.x(),(float)menuBox.y(),(float)menuBox.width(),(float)menuBox.height(),.5f);
            int level=state!=null&&state.has("stats")?state.getAsJsonObject("stats").get("level").getAsInt():1;
            Jx3OriginalText.draw(g,original,"Text_Level",Integer.toString(level),0,0,0xFFEEE1B0);
        }
        Jx3TeamMarks.draw(g,entity.getUUID().toString(),layout,null);
        if(shield.visible()) {
            var light=box(layout,"Image_DefenseShieldLight");
            double shift=box(layout,"Image_DefenseShield").width()*(1-shield.combinedFraction());
            // UpdateHFData/UpdateLM shift the original light handle, retaining its child offset/alpha.
            Jx3OriginalImage.draw(g,layout+"/image_defenseshieldlight",original.number("Image_DefenseShieldLight","ImageType",0),
                    original.number("Image_DefenseShieldLight","Alpha",255),(float)(light.x()-shift),(float)light.y(),
                    (float)light.width(),(float)light.height(),.5f);
        }
    }

    private static void unitPortrait(GuiGraphics g,LivingEntity entity,JsonObject state,String layout,boolean target) {
        if(target&&!(entity instanceof net.minecraft.world.entity.player.Player)){
            // UpdateHead chooses this original species fallback when no model portrait file exists.
            // Target12 places Image_Target before health/mana and Handle_Name.
            int frame=Jx3NpcPortrait.frame(Jx3NpcPortrait.species(entity),
                    !Minecraft.getInstance().player.isAlliedTo(entity)&&entity instanceof net.minecraft.world.entity.monster.Monster);
            var r=box(layout,"Image_Target");var source=Jx3UiSkin.layout(layout);
            Jx3OriginalImage.draw(g,"target/portrait/npc_"+frame,source.number("Image_Target","ImageType",0),
                    source.number("Image_Target","Alpha",255),(float)r.x(),(float)r.y(),(float)r.width(),(float)r.height(),.5f);
            return;
        }
        var avatar=box("player","Image_School");
        String role=state!=null&&state.has("role")?state.get("role").getAsString():"";
        String roleIcon=state!=null&&state.has("roleIcon")?state.get("roleIcon").getAsString():"";
        String school=Jx3UiSkin.roleSprite(role,roleIcon);
        if(school!=null)Jx3OriginalImage.draw(g,school,0,255,(float)avatar.x()-(target?8:0),(float)avatar.y(),
                (float)avatar.width(),(float)avatar.height(),.5f);
        else if(!target)image(g,"player","Image_School");
        else {
            // Player miniature avatar/root layout remains pending original TargetCommon data.
            var bounds=box("player","Handle_Avatar");g.flush();var matrix=g.pose().last().pose();
            var first=matrix.transformPosition(new org.joml.Vector3f((float)bounds.x()-8,(float)bounds.y(),0));
            var last=matrix.transformPosition(new org.joml.Vector3f((float)(bounds.x()-8+bounds.width()),(float)(bounds.y()+bounds.height()),0));
            g.enableScissor((int)Math.floor(first.x),(int)Math.floor(first.y),(int)Math.ceil(last.x),(int)Math.ceil(last.y));
            InventoryScreen.renderEntityInInventoryFollowsAngle(g,23,41,18,.15f,.03f,entity);g.disableScissor();
        }
    }

    private static int nameColor(LivingEntity entity) {
        var player=Minecraft.getInstance().player;
        boolean self=entity.getUUID().equals(player.getUUID());
        boolean party=entity instanceof net.minecraft.world.entity.player.Player&&RpgClient.PARTY.stream()
                .anyMatch(member->member.has("uuid")&&member.get("uuid").getAsString().equals(entity.getUUID().toString()));
        boolean ally=player.isAlliedTo(entity),enemy=!ally&&entity instanceof net.minecraft.world.entity.monster.Monster;
        // Existing world/team relations drive the original colors. JX3's fake-ally and SM
        // predicates have no corresponding server state yet; do not invent those flags.
        return Jx3ForceNameColor.resolve(self,party,false,enemy,!ally&&!enemy,ally,false);
    }

    private static void actionBar(GuiGraphics g,HudLayout.Part part,HudLayout layout,int hoveredSlot,boolean edit) {
        int offset=Jx3ActionBars.offset(layout,part);
        boolean background=edit||Jx3ActionBars.background(layout,part);
        var grid=Jx3ActionBars.grid(layout,part);
        if(background)for(int row=0;row<grid.rows();row++){
            Jx3OriginalImage.draw(g,"actionbar/row_left",0,255,0,row*24,1,24,.5f);
            Jx3OriginalImage.draw(g,"actionbar/row_right",0,255,1+grid.rowCount(row)*Jx3ActionBars.STEP,row*24,1,24,.5f);
        }
        var slots=RpgClient.state.getAsJsonArray("slots");
        for(int i=0;i<grid.count();i++) {
            int column=grid.column(i),y=grid.rowY(i);
            int index=offset+i,x=1+column*Jx3ActionBars.STEP;var skill=RpgClient.slot(index);
            var box=Jx3ActionBoxLayout.object(column).offset(0,y);
            var status=slots!=null&&index<slots.size()?slots.get(index).getAsJsonObject():null;
            if(skill!=null&&status!=null&&(!status.has("id")||!skill.id.equals(status.get("id").getAsString())))status=null;
            var item=skill==null?Jx3ActionBars.item(index):net.minecraft.world.item.ItemStack.EMPTY;
            var lifeCraft=Jx3ActionBars.lifeCraft(index);
            int count=status!=null&&status.has("count")?status.get("count").getAsInt():item.getCount();
            if(!background&&skill==null&&item.isEmpty()&&lifeCraft==null)continue;
            if(background)Jx3OriginalImage.draw(g,"actionbar/slot_background",0,255,x,y,23,24,.5f);
            g.pose().pushPose();g.pose().translate(box.x(),box.y(),0);
            if(lifeCraft!=null)Jx3UiSkin.draw(g,lifeCraft.shortcutSprite(),0,0,22,22);
            else if(skill!=null)SkillIcons.draw(g,skill,0,0,22);
            else if(!item.isEmpty()){
                g.pose().scale(22/16f,22/16f,1);Jx3GuiGraphics.objectIcon(g,item,0,0,null);
            }
            g.flush();g.pose().popPose();
            Jx3SkillCooldown cooldown=null;
            if(skill!=null&&status!=null){
                cooldown=Jx3SkillCooldown.resolve(status.has("maxCharges")?status.get("maxCharges").getAsInt():skill.charges,
                        status.get("charges").getAsInt(),status.get("cooldown").getAsDouble(),
                        status.has("cooldownTotal")?status.get("cooldownTotal").getAsDouble():skill.cooldownTicks,
                        status.get("gcd").getAsDouble(),status.has("gcdTotal")?status.get("gcdTotal").getAsDouble():30,elapsed());
            }
            boolean disabled=skill!=null?(cooldown==null||cooldown.exhausted()||!RpgHud.hasCastResources(skill)||!RpgHud.castReady(skill)):!item.isEmpty()&&count==0;
            boolean pressed=Jx3ActionBarDragging.pressedSlot()==index,hovered=hoveredSlot==index;
            if(disabled)actionState(g,"box/disable",box);
            double elapsedFraction=cooldown==null?1:cooldown.maskProgress();int font=23;String cooldownText="";
            int charges=cooldown==null?0:cooldown.charges();boolean charged=cooldown!=null&&cooldown.charged();
            if(cooldown!=null){
                if(cooldown.countdownTicks()>0){
                    // Keep the existing time formatter until its original provider is recovered.
                    cooldownText=String.format(Locale.ROOT,cooldown.countdownTicks()>40?"%.0f":"%.1f",cooldown.countdownTicks()/20);
                    font=Jx3ActionBoxLayout.cooldownFont(cooldown.countdownTicks());
                }
                if(elapsedFraction<1)Jx3OriginalImage.timer(g,"box/disable",255,(float)box.x(),(float)box.y(),22,22,elapsedFraction);
                if(charged){
                    actionState(g,"box/charge_background",box);
                    Jx3OriginalImage.charge(g,"box/charge_progress",255,(float)box.x(),(float)box.y(),22,22,cooldown.recoveryProgress());
                }
            }
            if(pressed)actionState(g,"box/pressed",box);
            if(hovered)actionState(g,skill!=null||!item.isEmpty()||lifeCraft!=null?"box/mouse_over":"box/no_object_mouse_over",box);
            if(!item.isEmpty()&&count>1)Jx3ActionBoxLayout.text(g,"Count",Integer.toString(count),Jx3ActionBoxLayout.count(column).offset(0,y),15);
            if(charged)Jx3ActionBoxLayout.charges(g,Integer.toString(charges),box);
            if(!cooldownText.isEmpty())Jx3ActionBoxLayout.text(g,"Cooldown",cooldownText,Jx3ActionBoxLayout.cooldownText(column).offset(0,y),font);
            String key=layout.numberKeys&&i<8&&offset<80?Integer.toString(i+1):RpgHud.binding(offset<80?i:index);
            Jx3ActionBoxLayout.text(g,"Key",key,Jx3ActionBoxLayout.key(column).offset(0,y),15);
            if(Boolean.getBoolean("mirrorMoon.productionValidation")){
                var matrix=g.pose().last().pose();var a=matrix.transformPosition(new org.joml.Vector3f((float)box.x(),(float)box.y(),0));
                var b=matrix.transformPosition(new org.joml.Vector3f((float)(box.x()+box.width()),(float)(box.y()+box.height()),0));
                actionPaints.add(new ActionPaint(index,skill==null?"":skill.id,!item.isEmpty(),a.x,a.y,b.x-a.x,b.y-a.y,
                        Math.max(0,Math.min(1,elapsedFraction)),font,cooldownText,disabled,pressed,hovered,
                        charges,charged,cooldown==null?1:cooldown.recoveryProgress()));
            }
        }
    }

    private static void actionState(GuiGraphics g,String sprite,Jx3ControlLayout.Box box){
        Jx3OriginalImage.draw(g,sprite,0,255,(float)box.x(),(float)box.y(),(float)box.width(),(float)box.height(),.5f);
    }

    public static void renderScreenCast(GuiGraphics output){
        if(!Jx3ScreenLayers.promotesCast(Minecraft.getInstance().screen))return;
        var layout=HudSettings.get();var view=Jx3UiMetrics.viewport(output.guiWidth(),output.guiHeight(),layout.uiScale);
        var graphics=Jx3GuiGraphics.canvas(output,view);var rect=rectangleDesign(layout,CAST,view.width(),view.height());
        graphics.pose().pushPose();graphics.pose().translate(rect.x(),rect.y(),0);graphics.pose().scale(rect.scale(),rect.scale(),1);
        try{cast(graphics,RpgClient.state.getAsJsonObject("cast"),"screen");}finally{graphics.flush();graphics.pose().popPose();}
    }

    private static void cast(GuiGraphics g,JsonObject cast,String pass) {
        if(Boolean.getBoolean("mirrorMoon.productionValidation")&&cast!=null&&cast.has("total")&&cast.get("total").getAsDouble()>0)castPasses.add(pass);
        Jx3CastBarRenderer.render(g,cast,elapsed());
    }

    private static void progressStrip(GuiGraphics g,String label,double fraction,String value) {
        if(Jx3UiSkin.layout("target")==null)return;
        Jx3UiSkin.draw(g,"target/image_barbg",0,1,113,7);
        int filled=(int)Math.round(110*Math.max(0,Math.min(1,fraction)));
        if(filled>0){
            g.flush();var matrix=g.pose().last().pose();
            var a=matrix.transformPosition(new org.joml.Vector3f(1,3,0));var b=matrix.transformPosition(new org.joml.Vector3f(1+filled,6,0));
            g.enableScissor((int)Math.floor(a.x),(int)Math.floor(a.y),(int)Math.ceil(b.x),(int)Math.ceil(b.y));
            Jx3UiSkin.draw(g,"target/image_barprogress",1,3,110,3);g.disableScissor();
        }
        var font=Jx3UiSkin.font(372);
        int valueWidth=font.width(value);
        g.drawString(font,font.plainSubstrByWidth(label,Math.max(1,113-valueWidth-8)),3,1,0xFFFFFFFF,false);
        g.drawString(font,value,110-valueWidth,1,0xFFFFFFFF,false);
    }

    private static void globalCooldown(GuiGraphics g,boolean edit) {
        var clocks=RpgClient.state.getAsJsonObject("gcd");
        if(clocks==null&&!edit||Jx3UiSkin.layout("cast")==null)return;
        double total=clocks==null?30:clocks.get("total").getAsDouble();
        for(int i=0;i<2;i++) {
            String key=i==0?"attack":"movement";
            double remaining=clocks==null?(i==0?18:8):Math.max(0,clocks.get(key).getAsDouble()-elapsed());
            if(remaining<=0&&!edit)continue;
            g.pose().pushPose();g.pose().translate(0,i*11,0);
            progressStrip(g,i==0?"攻击公共冷却":"位移公共冷却",remaining/Math.max(1,total),remaining<=0?"就绪":String.format(Locale.ROOT,"%.1f秒",remaining/20));
            g.pose().popPose();
        }
    }

    private static void resource(GuiGraphics g,HudLayout.Part part,boolean edit) {
        if(part==MOUNT_RESOURCE&&!edit&&!RpgHud.partActive(part))return;
        String key=RpgHud.resourceKey(part);
        var definition=RpgClient.rules.resources.get(key);
        if(definition==null)return;
        var resources=RpgClient.state.getAsJsonObject("resources");
        double value=resources!=null&&resources.has(key)?resources.get(key).getAsDouble():0;
        progressStrip(g,definition.name(),value/Math.max(1,definition.maximum()),String.format(Locale.ROOT,"%.0f / %.0f",value,definition.maximum()));
    }

    public static int slotAt(HudLayout layout,double mouseX,double mouseY,int width,int height) {
        var view=Jx3UiMetrics.viewport(width,height,layout.uiScale);
        return slotAtDesign(layout,view.local(mouseX),view.local(mouseY),view.width(),view.height());
    }

    public static int slotAtDesign(HudLayout layout,double mouseX,double mouseY,int width,int height) {
        for(var part:Jx3ActionBars.parts()) {
            if(!Jx3ActionBars.shown(layout,part))continue;
            var r=rectangleDesign(layout,part,width,height);
            double x=(mouseX-r.x())/r.scale()-Jx3ActionBars.originX(part),y=(mouseY-r.y())/r.scale()-Jx3ActionBars.originY(layout,part);
            int column=Jx3ActionBars.grid(layout,part).indexAt(x,y);
            if(column>=0){int slot=column+Jx3ActionBars.offset(layout,part);if(Jx3ActionBars.background(layout,part)||Jx3ActionBars.occupied(slot))return slot;}
        }
        return -1;
    }

    public static HudLayout.Rect slotRectangle(HudLayout layout,HudLayout.Part part,int position,int width,int height) {
        var view=Jx3UiMetrics.viewport(width,height,layout.uiScale);
        var frame=rectangleDesign(layout,part,view.width(),view.height());
        var grid=Jx3ActionBars.grid(layout,part);
        return view.screen(new HudLayout.Rect(frame.x()+Math.round((Jx3ActionBars.originX(part)+1+grid.column(position)*Jx3ActionBars.STEP)*frame.scale()),
                frame.y()+Math.round((Jx3ActionBars.originY(layout,part)+grid.rowY(position))*frame.scale()),Math.round(Jx3ActionBars.STEP*frame.scale()),
                Math.round(Jx3ActionBars.CELL*frame.scale()),frame.scale()));
    }

    public static boolean clickUnits(Minecraft mc,double mouseX,double mouseY) {return clickUnits(mc,mouseX,mouseY,0);}

    public static boolean clickUnits(Minecraft mc,double mouseX,double mouseY,int button) {
        var layout=HudSettings.get();
        var playerFrame=rectangle(layout,PLAYER,mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight());
        double x=(mouseX-playerFrame.x())/playerFrame.scale(),y=(mouseY-playerFrame.y())/playerFrame.scale();
        if(layout.parts.get(PLAYER).visible&&(button==0&&box("player","Btn_RoleChange").contains(x,y)
                ||button==1&&playerFrame.contains(mouseX,mouseY))){
            Jx3PartyUi.playerOptions(mouseX,mouseY);return true;
        }
        if(button!=0)return false;
        var rect=rectangle(layout,FOCUS,mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight());
        if(layout.parts.get(FOCUS).visible&&rect.contains(mouseX,mouseY)&&mc.level.getEntity(RpgClient.focusId) instanceof LivingEntity entity&&entity.isAlive()) {
            Mod.lockOnTarget=entity;return true;
        }
        return false;
    }

    public static void tooltip(GuiGraphics g,SkillDefinition skill,int mouseX,int mouseY) {
        if(Jx3UiSkin.has("tip/image_bg")){
            var lines=new java.util.ArrayList<net.minecraft.network.chat.Component>();
            ClientSkillRecipes.tooltip(skill,SkillBookScreen.rank(skill))
                    .forEach(text->lines.add(net.minecraft.network.chat.Component.literal(text)));
            lines.set(0,lines.get(0).copy().withStyle(net.minecraft.ChatFormatting.YELLOW));
            Jx3Tooltip.skill(g,Jx3UiSkin.font(18),lines,mouseX,mouseY,skill.id);return;
        }
        var font=Jx3UiSkin.backpackFont(Minecraft.getInstance().font);int width=Math.min(220,g.guiWidth()-12);
        var lines=font.split(net.minecraft.network.chat.Component.literal(skill.description),width-14);int count=Math.min(lines.size(),Math.max(1,(g.guiHeight()-70)/10));
        int height=44+count*10,x=Math.max(4,Math.min(g.guiWidth()-width-4,mouseX-width/2)),y=Math.max(4,mouseY-height-8);
        g.pose().pushPose();g.pose().translate(0,0,500);Jx3UiSkin.draw(g,"tooltip/image_bg",x,y,width,height);
        text(g,skill.name,x+7,y+6,0xFFE9D289);text(g,"距离 "+skill.range+"尺  调息 "+skill.cooldownTicks/20.0+"秒",x+7,y+21,0xFFDDE1DC);
        for(int i=0;i<count;i++)g.drawString(font,lines.get(i),x+7,y+35+i*10,0xFFDDE1DC,false);
        g.pose().popPose();
    }
}
