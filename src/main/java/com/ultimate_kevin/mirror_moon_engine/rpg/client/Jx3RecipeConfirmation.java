package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillRecipe;
import net.minecraft.client.gui.GuiGraphics;
import org.lwjgl.glfw.GLFW;
import java.util.*;

/** The original RecipeOpenSure window for spending cultivation to learn one recipe. */
final class Jx3RecipeConfirmation {
    private final Jx3Layout source=Jx3UiSkin.layout("recipe_open");
    private final SkillRecipe recipe;
    private final long cost;
    private final Runnable accept,decline;
    private final int x,y;
    private String pressed="";
    Jx3RecipeConfirmation(SkillRecipe recipe,long cost,int width,int height,Runnable accept,Runnable decline){
        this.recipe=recipe;this.cost=cost;this.accept=accept;this.decline=decline;
        x=(width-(source.width()+1)/2)/2;y=(height-(source.height()+1)/2)/2;
    }
    Jx3Layout.Rect bounds(){return new Jx3Layout.Rect(x,y,(source.width()+1)/2,(source.height()+1)/2);}
    boolean contains(double px,double py){return bounds().contains(px,py);}
    private Jx3Layout.Rect rect(String section){var r=source.rectangle(section,0,0).scaled(.5);return new Jx3Layout.Rect(x+r.x(),y+r.y(),r.width(),r.height());}
    Jx3Layout.Rect button(boolean confirm){return rect(confirm?"Btn_Sure":"Btn_Cancel");}
    private void text(GuiGraphics g,String section,String value){var r=rect(section);Jx3OriginalText.drawBox(g,source,section,value,r.x(),r.y(),r.width(),r.height(),0xFFFFFFFF);}
    void render(GuiGraphics g,int mx,int my,float dt){
        if(Jx3ScreenLayers.defer(g,source,()->render(g,mx,my,dt)))return;
        g.pose().pushPose();g.pose().translate(0,0,600);
        for(String section:List.of("Image_bgSure","Image_bgSure_OrnamentCenterUp","Image_bgSure_OrnamentCenterDown")){
            var r=rect(section);Jx3OriginalImage.draw(g,"recipe_open/"+section.toLowerCase(Locale.ROOT),source.number(section,"ImageType",0),255,r.x(),r.y(),r.width(),r.height(),.5f);
        }
        var icon=rect("Box_miji");Jx3UiSkin.draw(g,Jx3UiSkin.has("recipe_icon/"+recipe.iconId)?"recipe_icon/"+recipe.iconId:"recipe_icon/245",icon.x(),icon.y(),icon.width(),icon.height());
        var content=rect("Handle_Content");String message=Jx3UiSkin.originalText("NEW_SKILL_RECIPE_OPEN_TIP","").replace("<link 0>",Long.toString(cost));
        var font=Jx3UiSkin.font(0);g.drawString(font,message,content.x()+(content.width()-font.width(message))/2f,content.y(),0xFFE7E2D4,false);
        text(g,"Text_nameOfMiji","【"+recipe.name+"】");
        text(g,"Text_OurNum",Jx3UiSkin.originalText("NEW_SKILL_RECIPE_OPEN_CURRENT_EXAMPRINT","")+(RpgClient.state.has("cultivation")?RpgClient.state.get("cultivation").getAsLong():0));
        for(String section:List.of("Btn_Sure","Btn_Cancel","Btn_Close")){var r=rect(section);Jx3UiSkin.drawState(g,"recipe_open/"+section.toLowerCase(Locale.ROOT),pressed.equals(section)?"pressed":r.contains(mx,my)?"hover":"normal",r.x(),r.y(),r.width(),r.height());}
        text(g,"Text_SureBuy",Jx3UiSkin.originalText("STR_HOTKEY_SURE","确定"));text(g,"Text_ Exit",Jx3UiSkin.originalText("STR_HOTKEY_CANCEL","取消"));
        g.pose().popPose();
    }
    boolean click(double px,double py,int button){if(button!=0)return contains(px,py);for(String section:List.of("Btn_Sure","Btn_Cancel","Btn_Close"))if(rect(section).contains(px,py)){pressed=section;return true;}return contains(px,py);}
    void release(double px,double py,int button){String clicked=pressed;pressed="";if(button==0&&!clicked.isEmpty()&&rect(clicked).contains(px,py)){if(clicked.equals("Btn_Sure"))accept.run();else decline.run();}}
    boolean key(int key){if(key==GLFW.GLFW_KEY_ESCAPE){decline.run();return true;}if(key==GLFW.GLFW_KEY_ENTER||key==GLFW.GLFW_KEY_KP_ENTER){accept.run();return true;}return false;}
}
