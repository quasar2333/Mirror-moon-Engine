package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3EquipmentSlot;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgNativeEquipment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;
import java.util.*;

/** Original try-on controls with an isolated MC actor; original JX3 character meshes remain pending. */
final class Jx3ExteriorPreview {
    private static final Map<Jx3EquipmentSlot,Integer> BOXES=Map.of(Jx3EquipmentSlot.MELEE_WEAPON,12,
            Jx3EquipmentSlot.HELM,1,Jx3EquipmentSlot.CHEST,2,Jx3EquipmentSlot.BANGLE,3,Jx3EquipmentSlot.WAIST,4,Jx3EquipmentSlot.BOOTS,5);
    private final Jx3Layout layout=Jx3UiSkin.layout("exterior_view");
    private final Runnable close;
    private final List<Jx3OriginalButton> buttons=new ArrayList<>();
    private final RemotePlayer actor;
    private final Map<Integer,ItemStack> items=new HashMap<>();
    private int left,top;
    private float yaw=180,zoom=1;
    private String itemName="";
    private boolean rotating;
    private static int px(int n){return (int)Math.round(n*.5);}
    static Jx3EquipmentSlot position(ItemStack item){
        var definition=RpgNativeEquipment.definition(item);if(definition==null)return null;
        // These are the six equipment families explicitly mapped by ExteriorView.lua.
        return definition.positions().stream().filter(BOXES::containsKey).findFirst().orElse(null);
    }
    Jx3ExteriorPreview(ItemStack item,int width,int height,Runnable close){
        this.close=close;var mc=Minecraft.getInstance();
        // The detached actor is a preview, not a world player with an overhead nameplate.
        var displayTeam=new net.minecraft.world.scores.PlayerTeam(new net.minecraft.world.scores.Scoreboard(),"jx3_exterior_preview");
        displayTeam.setNameTagVisibility(net.minecraft.world.scores.Team.Visibility.NEVER);
        actor=new RemotePlayer(mc.level,mc.player.getGameProfile()){
            @Override public net.minecraft.world.scores.PlayerTeam getTeam(){return displayTeam;}
        };
        reset();preview(item);resize(width,height);
    }
    private void reset(){
        var player=Minecraft.getInstance().player;
        for(var slot:EquipmentSlot.values())actor.setItemSlot(slot,player.getItemBySlot(slot).copy());
        actor.yBodyRot=actor.yHeadRot=actor.yBodyRotO=actor.yHeadRotO=180;actor.setYRot(180);actor.setXRot(0);
        items.clear();itemName="";yaw=180;zoom=1;
    }
    void preview(ItemStack stack){
        var slot=position(stack);if(slot==null)return;items.put(BOXES.get(slot),stack.copy());itemName=stack.getHoverName().getString();
        EquipmentSlot nativeSlot=switch(slot){case HELM->EquipmentSlot.HEAD;case CHEST->EquipmentSlot.CHEST;case BOOTS->EquipmentSlot.FEET;case MELEE_WEAPON->EquipmentSlot.MAINHAND;default->null;};
        if(nativeSlot!=null)actor.setItemSlot(nativeSlot,stack.copy());
    }
    void resize(int width,int height){
        left=Math.max(0,Math.min(width-px(layout.width()),px(layout.number(layout.root(),"Left",300))));
        top=Math.max(0,Math.min(height-px(layout.height()),px(layout.number(layout.root(),"Top",150))));
        buttons.clear();button("Btn_Close","",close);
        button("Btn_ReSet",Jx3UiSkin.originalText("STR_AUCTION_DEFAULT",""),this::reset);
        button("Btn_TurnLeft","",()->yaw+=30);button("Btn_TurnRight","",()->yaw-=30);
        var purchase=button("Btn_Sure",Jx3UiSkin.originalText("STR_BUYNOW",""),()->{});purchase.active=false;
    }
    private Jx3OriginalButton button(String section,String text,Runnable action){
        var r=hit(section);var b=new Jx3OriginalButton(r.x(),r.y(),r.width(),r.height(),"exterior_view/"+section.toLowerCase(Locale.ROOT),text,layout.number(section,"NormalFont",18),action);buttons.add(b);return b;
    }
    Jx3Layout.Rect hit(String section){var r=layout.rectangle(section,0,0);return new Jx3Layout.Rect(left+px(r.x()),top+px(r.y()),px(r.width()),px(r.height()));}
    boolean contains(double x,double y){return x>=left&&x<left+px(layout.width())&&y>=top&&y<top+px(layout.height());}
    private void image(GuiGraphics g,String name){var r=hit(name);g.setColor(1,1,1,layout.number(name,"Alpha",255)/255f);Jx3UiSkin.draw(g,"exterior_view/"+name.toLowerCase(Locale.ROOT),r.x(),r.y(),r.width(),r.height());g.setColor(1,1,1,1);}
    void render(GuiGraphics g,int mx,int my,float partial){
        g.flush();g.pose().pushPose();g.pose().translate(0,0,400);
        try{
            for(var name:layout.names())if(layout.value(name,"._WndType","").equals("Image")
                    &&layout.value(name,"._Parent","").equals("Handle_Bg_376x500")&&layout.number(name,"ImageType",0)!=16)image(g,name);
            var scene=hit("Scene_Role");Jx3GuiGraphics.localScissor(g,scene.x(),scene.y(),scene.x()+scene.width(),scene.y()+scene.height());
            try{g.flush();InventoryScreen.renderEntityInInventory(g,scene.x()+scene.width()/2,scene.y()+scene.height()-28,
                    (int)(90*zoom),new Quaternionf().rotationZ((float)Math.PI).rotateY((float)Math.toRadians(yaw-180)),null,actor);}
            finally{g.flush();g.disableScissor();}
            for(var box:items.entrySet()){
                var r=hit("Box_N"+box.getKey());g.pose().pushPose();g.pose().translate(r.x(),r.y(),200);g.pose().scale(r.width()/16f,r.height()/16f,1);
                Jx3GuiGraphics.objectIcon(g,box.getValue(),0,0,null);g.pose().popPose();
            }
            Jx3OriginalText.draw(g,layout,"Text_Title",Jx3UiSkin.originalText("STR_EXTERIORBOX_TRYONE2",""),left,top,0xFFFFFFFF);
            Jx3OriginalText.draw(g,layout,"Text_ItemName",itemName,left,top,0xFFFFFFFF);
            for(var b:buttons)b.render(g,mx,my,partial);
        }finally{g.flush();g.pose().popPose();}
    }
    boolean click(double x,double y,int button){
        for(var b:buttons)if(b.mouseClicked(x,y,button))return true;
        if(!contains(x,y))return false;
        rotating=button==0&&hit("Scene_Role").contains(x,y);return true;
    }
    boolean drag(double x,double y,int button,double dx,double dy){if(!rotating||button!=0)return false;yaw+=(float)dx*2;return true;}
    void release(double x,double y,int button){rotating=false;for(var b:buttons)b.mouseReleased(x,y,button);}
    boolean scroll(double x,double y,double delta){if(!contains(x,y))return false;zoom=Math.max(.5f,Math.min(1.5f,zoom+(float)delta*.05f));return true;}
    boolean key(int key){if(key==org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE){close.run();return true;}return false;}
    float angle(){return yaw;}
    ItemStack equipment(EquipmentSlot slot){return actor.getItemBySlot(slot).copy();}
}
