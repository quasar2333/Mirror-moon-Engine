package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.google.gson.JsonObject;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;
import java.util.*;

/** NewSkillPanel's desktop recipe column. Coordinates and text schemes come from its original templates. */
final class Jx3RecipePanel {
    private record Cell(SkillRecipe recipe,Jx3Layout.Rect icon,Jx3Layout.Rect button) {}
    private final Jx3Layout source=Jx3UiSkin.layout("skills");
    private final String skillId;
    private final Runnable close;
    private final List<Cell> cells=new ArrayList<>();
    private JsonObject view;
    private UUID pending;
    private long requestedAt;
    private String stamp="",error="";
    private int x,y,width,height,scroll,contentHeight;
    private boolean moving,scrolling;
    private double grabX,grabY;
    private Jx3RecipeConfirmation confirmation;

    Jx3RecipePanel(String skill,int width,int height,int px,int py,Runnable close){
        skillId=skill;this.close=close;resize(width,height,px,py);refresh();
    }
    String skill(){return skillId;}
    Jx3Layout.Rect bounds(){return new Jx3Layout.Rect(x,y,119,249);}
    Jx3Layout.Rect closeHit(){return new Jx3Layout.Rect(x+104,y,15,15);}
    private Jx3Layout.Rect list(){return new Jx3Layout.Rect(x+2,y+33,108,208);}
    private Jx3Layout.Rect track(){return new Jx3Layout.Rect(x+111,y+33,5,208);}
    private int maximum(){return Math.max(0,contentHeight-list().height());}
    private Jx3Layout.Rect thumb(){var r=track();int h=Math.max(17,Math.round(r.height()*r.height()/(float)Math.max(r.height(),contentHeight)));return new Jx3Layout.Rect(r.x(),r.y()+(maximum()==0?0:(r.height()-h)*scroll/maximum()),r.width(),h);}
    boolean contains(double px,double py){return bounds().contains(px,py)||confirmation!=null&&confirmation.contains(px,py);}
    boolean busy(){return moving||scrolling||confirmation!=null;}
    boolean pending(){return pending!=null;}
    boolean ready(){return view!=null&&view.has("rows");}
    Jx3RecipeConfirmation confirmation(){return confirmation;}
    Jx3Layout.Rect iconHit(String id){return cells.stream().filter(c->c.recipe.id.equals(id)).findFirst().orElseThrow().icon;}
    Jx3Layout.Rect learnHit(String id){return cells.stream().filter(c->c.recipe.id.equals(id)).findFirst().orElseThrow().button;}
    void resize(int width,int height,int px,int py){this.width=width;this.height=height;x=Math.max(0,Math.min(width-119,px));y=Math.max(0,Math.min(height-249,py));confirmation=null;}
    private SkillDefinition definition(){return RpgClient.LIBRARY.get(skillId);}
    private String stateStamp(){return RpgClient.REVISIONS.get(skillId)+"|"+RpgClient.state.get("cultivation")+"|"+RpgClient.inCombat()+"|"+RpgClient.state.get("stats")+"|"+RpgClient.state.get("activeRecipes")+"|"+RpgClient.state.get("recipeRevisions")+"|"+(RpgClient.state.has("cast")&&RpgClient.state.getAsJsonObject("cast").has("id"));}
    void refresh(){
        var next=RpgClient.recipeView;
        if(pending!=null&&next.has("request")&&pending.toString().equals(next.get("request").getAsString())){view=next;pending=null;error=next.has("rows")?"":next.get("message").getAsString();}
        if(definition()==null){close.run();return;}
        if(pending!=null&&System.currentTimeMillis()-requestedAt>10000){pending=null;error="读取秘籍超时，请重新打开";}
        String current=stateStamp();
        if(pending==null&&!current.equals(stamp)){
            stamp=current;confirmation=null;pending=UUID.randomUUID();requestedAt=System.currentTimeMillis();
            if(RpgClient.connected())RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.RecipePreview(pending,skillId));else{pending=null;error="尚未连接技能系统";}
        }
    }
    private JsonObject row(String id){if(ready())for(var value:view.getAsJsonArray("rows")){var row=value.getAsJsonObject();if(id.equals(row.get("id").getAsString()))return row;}return null;}
    private String failure(SkillRecipe recipe,boolean learn){var row=row(recipe.id);return pending!=null?"正在读取秘籍":row==null?"秘籍资料尚未就绪":row.get(learn?"learnFailure":"toggleFailure").getAsString();}
    private void send(SkillRecipeChange request){confirmation=null;pending=request.request();requestedAt=System.currentTimeMillis();RpgNetwork.CHANNEL.sendToServer(request);}
    private void choose(SkillRecipe recipe,boolean learn){
        String failure=failure(recipe,learn);if(!failure.isEmpty()){RpgClient.notify(failure,false);return;}
        var row=row(recipe.id);var action=learn?SkillRecipeChange.Action.LEARN:row.get("active").getAsBoolean()?SkillRecipeChange.Action.DEACTIVATE:SkillRecipeChange.Action.ACTIVATE;
        var request=new SkillRecipeChange(UUID.randomUUID(),skillId,recipe.id,action,view.get("definitionRevision").getAsInt(),view.get("revision").getAsLong(),learn?row.get("cost").getAsLong():0);
        if(!learn){send(request);return;}
        confirmation=new Jx3RecipeConfirmation(recipe,request.cost(),width,height,()->send(request),()->confirmation=null);
        Jx3Tooltip.dismiss();
    }
    private Jx3Layout.Rect part(String section,String ancestor,int ox,int oy){
        var sprite=Jx3UiSkin.sprite("skills/"+section.toLowerCase(Locale.ROOT));
        var r=source.within(section,ancestor,sprite==null?0:sprite.width,sprite==null?0:sprite.height).scaled(.5);
        return new Jx3Layout.Rect(ox+r.x(),oy+r.y(),r.width(),r.height());
    }
    private void image(GuiGraphics g,String section,Jx3Layout.Rect r){Jx3OriginalImage.draw(g,"skills/"+section.toLowerCase(Locale.ROOT),source.number(section,"ImageType",0),source.number(section,"Alpha",255),r.x(),r.y(),r.width(),r.height(),.5f);}
    private void text(GuiGraphics g,String section,String value,Jx3Layout.Rect r){Jx3OriginalText.drawBox(g,source,section,value,r.x(),r.y(),r.width(),r.height(),0xFFFFFFFF);}
    void render(GuiGraphics g,int mx,int my,float dt){
        refresh();var skill=definition();if(skill==null)return;
        g.pose().pushPose();g.pose().translate(0,0,350);
        image(g,"Image_Glassmorphism_SkillTab",bounds());image(g,"Image_bgMiJi",new Jx3Layout.Rect(x,y+16,119,233));
        image(g,"Image_bgMiJi_Ornament",new Jx3Layout.Rect(x+46,y+212,73,37));
        image(g,"Image_Bg_SkillTab",new Jx3Layout.Rect(x,y,119,17));
        image(g,"Image_TextureR_SkillTab",part("Image_TextureR_SkillTab","Handle_Bg_SkillTab",x,y));
        image(g,"Image_TextureL_SkillTab",new Jx3Layout.Rect(x+33,y,86,17));
        text(g,"Text_Title_Miji",Jx3UiSkin.originalText("STR_KungFuTips4","招式配置"),new Jx3Layout.Rect(x,y+3,119,12));
        var close=closeHit();Jx3UiSkin.drawState(g,"skills/btn_closemiji",close.contains(mx,my)?"hover":"normal",close.x(),close.y(),close.width(),close.height());
        text(g,"Text_Mj",Jx3UiSkin.originalText("STR_KungFuMIJI","秘籍"),part("Text_Mj","Handle_Mj",x,y+20));
        text(g,"Text_Mj_Num","（"+(ready()?view.getAsJsonArray("active").size():0)+"/4）",part("Text_Mj_Num","Handle_Mj",x,y+20));
        cells.clear();var clip=list();Jx3GuiGraphics.localScissor(g,clip.x(),clip.y(),clip.x()+clip.width(),clip.y()+clip.height());
        var groups=new LinkedHashMap<String,List<SkillRecipe>>();for(var recipe:skill.recipes)groups.computeIfAbsent(recipe.group,unused->new ArrayList<>()).add(recipe);
        int cursor=0;
        for(var group:groups.entrySet()){
            text(g,"Text_ClassName",group.getKey(),part("Text_ClassName","Handle_ClassName",clip.x(),clip.y()+cursor-scroll));cursor+=10;
            for(int i=0;i<group.getValue().size();i++){
                var recipe=group.getValue().get(i);int ox=clip.x()+i%3*36,oy=clip.y()+cursor+i/3*42-scroll;
                var icon=part("Box_miji","Handle_mijiMod",ox,oy);var button=part("Handle_BtnMiji","Handle_mijiMod",ox,oy);
                if(icon.y()+icon.height()>clip.y()&&icon.y()<clip.y()+clip.height()){
                    if(!Jx3UiSkin.draw(g,"recipe_icon/"+recipe.iconId,icon.x(),icon.y(),icon.width(),icon.height()))Jx3UiSkin.draw(g,"recipe_icon/245",icon.x(),icon.y(),icon.width(),icon.height());
                    var data=row(recipe.id);boolean learned=data!=null&&data.get("learned").getAsBoolean(),active=data!=null&&data.get("active").getAsBoolean();
                    if(!learned)image(g,"Image_mijiDisable",part("Image_mijiDisable","Handle_mijiMod",ox,oy));
                    if(active){String frame=Jx3UiSkin.animationFrame("box/in_use",System.nanoTime()/1000000);if(frame!=null)Jx3UiSkin.draw(g,frame,icon.x(),icon.y(),icon.width(),icon.height());}
                    if(icon.contains(mx,my))Jx3UiSkin.draw(g,"box/mouse_over",icon.x(),icon.y(),icon.width(),icon.height());
                    if(!learned){image(g,!failure(recipe,true).isEmpty()?"Image_btnDisable":button.contains(mx,my)?"Image_btnHover":"Image_btnNormal",part("Image_btnNormal","Handle_BtnMiji",button.x(),button.y()));text(g,"Text_btnName",Jx3UiSkin.originalText("NEW_SKILL_RECIPE_OPEN","开启"),part("Text_btnName","Handle_BtnMiji",button.x(),button.y()));}
                    cells.add(new Cell(recipe,icon,button));
                }
            }
            cursor+=((group.getValue().size()+2)/3)*42;
        }
        contentHeight=cursor;scroll=Math.min(scroll,maximum());g.disableScissor();
        if(maximum()>0){var thumb=thumb();Jx3UiSkin.drawState(g,"skills/btn_mijiscroll",scrolling?"pressed":thumb.contains(mx,my)?"hover":"normal",thumb.x(),thumb.y(),thumb.width(),thumb.height());}
        if(!error.isEmpty())text(g,"Text_ClassName",error,new Jx3Layout.Rect(x+5,y+35,107,20));
        if(confirmation!=null)confirmation.render(g,mx,my,dt);
        else if(clip.contains(mx,my))for(var cell:cells)if(cell.icon.contains(mx,my)||cell.button.contains(mx,my)){
            var recipe=cell.recipe;var lines=new ArrayList<Component>();lines.add(Component.literal(recipe.name).withStyle(net.minecraft.ChatFormatting.YELLOW));
            if(!recipe.description.isEmpty())lines.add(Component.literal(recipe.description));recipe.effectText().forEach(value->lines.add(Component.literal(value)));
            var data=row(recipe.id);boolean learned=data!=null&&data.get("learned").getAsBoolean();
            String why=failure(recipe,!learned);lines.add(Component.literal(learned?data.get("active").getAsBoolean()?"已装备 · 点击卸下":"已研读 · 点击装备":"需要修为 "+recipe.learnCost+" · 开启后可以装备"));
            if(!why.isEmpty())lines.add(Component.literal(why).withStyle(net.minecraft.ChatFormatting.RED));
            Jx3Tooltip.skill(g,Jx3UiSkin.font(18),lines,mx,my,"recipe:"+skillId+":"+recipe.id);break;
        }
        g.pose().popPose();
    }
    boolean click(double px,double py,int button){
        if(confirmation!=null){if(!confirmation.contains(px,py))return false;confirmation.click(px,py,button);return true;}
        if(!contains(px,py))return false;
        if(button!=0)return true;
        if(closeHit().contains(px,py)){close.run();return true;}
        if(maximum()>0&&track().contains(px,py)){scrolling=true;grabY=thumb().contains(px,py)?py-thumb().y():thumb().height()/2d;drag(px,py,0);return true;}
        if(py<y+17){moving=true;grabX=px-x;grabY=py-y;return true;}
        if(list().contains(px,py))for(var cell:cells){var data=row(cell.recipe.id);boolean learned=data!=null&&data.get("learned").getAsBoolean();if(cell.icon.contains(px,py)||!learned&&cell.button.contains(px,py)){choose(cell.recipe,!learned);return true;}}
        return true;
    }
    boolean drag(double px,double py,int button){
        if(confirmation!=null)return true;
        if(button!=0)return false;
        if(moving){x=Math.max(0,Math.min(width-119,(int)Math.round(px-grabX)));y=Math.max(0,Math.min(height-249,(int)Math.round(py-grabY)));return true;}
        if(scrolling){scroll=Math.max(0,Math.min(maximum(),(int)Math.round((py-grabY-track().y())*maximum()/Math.max(1,track().height()-thumb().height()))));return true;}return false;
    }
    boolean release(double px,double py,int button){if(confirmation!=null){confirmation.release(px,py,button);return true;}boolean used=moving||scrolling;moving=false;scrolling=false;return used;}
    boolean scroll(double px,double py,double amount){if(!contains(px,py))return false;scroll=Math.max(0,Math.min(maximum(),scroll-(int)Math.round(amount*21)));return true;}
    boolean key(int key){if(confirmation!=null)return confirmation.key(key);if(key==GLFW.GLFW_KEY_ESCAPE){close.run();return true;}return false;}
}
