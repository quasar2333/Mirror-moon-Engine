package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3AssistantSettings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Original configuration window. Its local queue never equips or casts a server skill. */
final class Jx3SkillAssistantPanel {
    record Rect(float x,float y,float width,float height){
        boolean contains(double px,double py){return px>=x&&px<x+width&&py>=y&&py<y+height;}
    }
    private final Jx3Layout source=Jx3UiSkin.layout("skill_assistant");
    private final Runnable close;
    private String profile;
    private final List<String> slots=new ArrayList<>();
    private int canvasWidth,canvasHeight,pressedSlot=-1;
    private float x,y;
    private boolean positioned,moving,dragging,closePressed,checkPressed;
    private double downX,downY,grabX,grabY;
    private String held="";

    Jx3SkillAssistantPanel(int width,int height,Runnable close){
        if(source==null)throw new IllegalStateException("原武学助手资源尚未加载");
        this.close=close;profile=profile();
        slots.addAll(PlayerCastSettings.get().assistant.queue(profile));
        while(slots.size()<Jx3AssistantSettings.SLOTS)slots.add("");
        resize(width,height);
    }

    static String owner(){
        var mc=Minecraft.getInstance();String server=mc.getCurrentServer()!=null?mc.getCurrentServer().ip:
                mc.getSingleplayerServer()!=null?mc.getSingleplayerServer().getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT).toAbsolutePath().normalize().toString():"disconnected";
        try{
            String hash=java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(server.getBytes(java.nio.charset.StandardCharsets.UTF_8))).substring(0,16);
            return mc.player.getUUID()+"/"+hash;
        }catch(java.security.NoSuchAlgorithmException error){throw new IllegalStateException(error);}
    }
    static String profile(){
        var mc=Minecraft.getInstance();var state=RpgClient.state.getAsJsonObject("kungfu");
        String heart=state==null?"":state.get("active").getAsString();
        var definition=RpgClient.LIBRARY.get(heart);int school=definition==null?0:definition.ui.schoolId;
        int plan=RpgClient.state.has("talentPlan")?RpgClient.state.get("talentPlan").getAsInt():1;
        return owner()+"/"+school+"/"+(heart.isEmpty()?"0":heart)+"/"+plan;
    }
    String profileKey(){return profile;}
    List<String> queue(){return List.copyOf(slots);}
    String held(){return held;}
    Rect bounds(){return new Rect(x,y,source.width()*.5f,source.height()*.5f);}
    Rect rect(String section){var r=source.rectangle(section,0,0);return new Rect(x+r.x()*.5f,y+r.y()*.5f,r.width()*.5f,r.height()*.5f);}
    Rect slot(int index){return rect("Box_Item"+(index+1));}
    Rect checkbox(){
        var box=rect("CheckBox_VK");var label=rect("Text_VK");
        float ink=Jx3UiSkin.font(source.number("Text_VK","FontScheme",18)).getSplitter().stringWidth(Jx3UiSkin.originalText("STR_SKILLGRAND_TIPS4","自定义配置"));
        return new Rect(box.x,box.y,Math.max(box.width,label.x+Math.max(label.width,ink)-box.x),Math.max(box.height,label.y+label.height-box.y));
    }
    private int slotAt(double px,double py){for(int i=0;i<slots.size();i++)if(slot(i).contains(px,py))return i;return -1;}
    boolean contains(double px,double py){return bounds().contains(px,py);}
    boolean busy(){return moving||dragging||!held.isEmpty();}
    void resize(int width,int height){
        canvasWidth=width;canvasHeight=height;
        if(!positioned){x=(width-bounds().width())/2;y=(height-bounds().height())/2;positioned=true;}
        x=Math.max(0,Math.min(width-bounds().width(),x));y=Math.max(0,Math.min(height-bounds().height(),y));
    }
    boolean save(){return PlayerCastSettings.assistantQueue(profile,slots);}
    void refreshProfile(){
        String next=profile();if(profile.equals(next))return;
        if(!save())return;
        profile=next;slots.clear();slots.addAll(PlayerCastSettings.get().assistant.queue(profile));
        while(slots.size()<Jx3AssistantSettings.SLOTS)slots.add("");
        held="";pressedSlot=-1;dragging=false;
    }
    boolean finish(){if(!save())return false;held="";close.run();return true;}
    boolean escape(){
        if(!held.isEmpty()){held="";pressedSlot=-1;dragging=false;save();return true;}
        finish();return true;
    }

    private void image(GuiGraphics g,String section){
        if(source.number(section,"LockShowAndHide",0)!=0)return;
        var r=rect(section);
        Jx3OriginalImage.draw(g,"skill_assistant/"+section.toLowerCase(Locale.ROOT),source.number(section,"ImageType",0),
                source.number(section,"Alpha",255),r.x,r.y,r.width,r.height,.5f);
    }
    private void text(GuiGraphics g,String section,String value){
        var at=rect(section);Jx3OriginalText.drawBox(g,source,section,value,at.x,at.y,at.width,at.height,0xFFFFFFFF);
    }
    private boolean equipped(String id){
        if(!RpgClient.state.has("slots"))return false;
        return RpgClient.state.getAsJsonArray("slots").asList().stream().anyMatch(v->id.equals(v.getAsJsonObject().get("id").getAsString()));
    }

    void render(GuiGraphics g,int mx,int my,float partial){
        g.flush();g.pose().pushPose();g.pose().translate(0,0,650);
        for(String section:List.of("Image_Bg_Glassmorphism","Image_Bg","Image_Bg_OrnamentCenterUp","Image_Bg_OrnamentCenterDown"))image(g,section);
        String title=Jx3UiSkin.originalText("STR_SERVER_3","武学助手");
        // Source AutoSize text uses its real font advance before alignment.
        var titleBox=rect("Text_Title");var titleFont=Jx3UiSkin.font(source.number("Text_Title","FontScheme",2));
        Jx3OriginalText.drawBox(g,source,"Text_Title",title,titleBox.x,titleBox.y,titleFont.getSplitter().stringWidth(title),titleBox.height,0xFFFFFFFF);
        boolean warning=false;
        for(int i=0;i<slots.size();i++){
            image(g,"Image_Box"+(i+1));
            String suffix=i==0?"":i==1?"_0":"_"+(i-1);
            var at=slot(i);var skill=RpgClient.LIBRARY.get(slots.get(i));
            if(skill!=null){SkillIcons.draw(g,skill,Math.round(at.x),Math.round(at.y),Math.round(at.width));warning|=!equipped(skill.id);}
            else image(g,"Image_None"+suffix);
            if(at.contains(mx,my))image(g,"Image_HighLight_1"+(i==0?"":i==1?"_0":"_"+(i-1)));
        }
        for(String section:source.names())if(section.startsWith("Image_Jiantou"))image(g,section);
        var closeBox=rect("Btn_Close");Jx3UiSkin.drawState(g,"skill_assistant/btn_close",closePressed?"pressed":closeBox.contains(mx,my)?"hover":"normal",
                Math.round(closeBox.x),Math.round(closeBox.y),Math.round(closeBox.width),Math.round(closeBox.height));
        var check=rect("CheckBox_VK");var checkHit=checkbox();boolean customized=PlayerCastSettings.get().assistant.customized(owner());
        Jx3UiSkin.drawState(g,"skill_assistant/checkbox_vk",checkPressed?"pressed":customized?(checkHit.contains(mx,my)?"checked_hover":"checked"):checkHit.contains(mx,my)?"hover":"normal",
                Math.round(check.x),Math.round(check.y),Math.round(source.number("CheckBox_VK","ImageWidth",20)*.5f),Math.round(source.number("CheckBox_VK","ImageHeight",20)*.5f));
        text(g,"Text_VK",Jx3UiSkin.originalText("STR_SKILLGRAND_TIPS4","自定义配置"));
        if(warning)text(g,"Text_Title_Tip1",Jx3UiSkin.originalText("STR_SKILLGRAND_TIPS1",""));
        if(!held.isEmpty()){
            var skill=RpgClient.LIBRARY.get(held);if(skill!=null){g.pose().pushPose();g.pose().translate(0,0,250);SkillIcons.draw(g,skill,Math.round((float)(mx-grabX)),Math.round((float)(my-grabY)),Math.round(slot(0).width));g.pose().popPose();}
        }else if(!moving){
            int hovered=slotAt(mx,my);
            if(hovered>=0){var skill=RpgClient.LIBRARY.get(slots.get(hovered));if(skill!=null)Jx3Tooltip.skill(g,Jx3UiSkin.font(18),
                    com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillTooltipText.basic(skill,SkillBookScreen.rank(skill),RpgClient.rules.resources).stream().<Component>map(Component::literal).toList(),mx,my,skill.id);}
            else if(checkHit.contains(mx,my))Jx3Tooltip.skill(g,Jx3UiSkin.font(18),List.of(Component.literal(Jx3UiSkin.originalText("STR_SKILLGRAND_TIPS2","").replace("/n","\n"))),mx,my,"assistant:customized");
        }
        g.pose().popPose();
    }

    boolean drop(String id,double px,double py){
        if(!contains(px,py))return false;
        int index=slotAt(px,py);var skill=RpgClient.LIBRARY.get(id);
        if(index<0)return true;
        if(skill==null||skill.kungfu.heart())return true;
        held=slots.set(index,id);grabX=slot(index).width/2;grabY=slot(index).height/2;save();return true;
    }

    boolean click(double px,double py,int button){
        if(button!=0)return contains(px,py)||!held.isEmpty();
        if(!held.isEmpty()){
            String id=held;held="";
            if(!drop(id,px,py))save();
            return true;
        }
        if(!contains(px,py))return false;
        if(rect("Btn_Close").contains(px,py)){closePressed=true;finish();return true;}
        if(checkbox().contains(px,py)){checkPressed=true;PlayerCastSettings.assistantCustomized(owner(),!PlayerCastSettings.get().assistant.customized(owner()));return true;}
        pressedSlot=slotAt(px,py);downX=px;downY=py;
        if(pressedSlot>=0){var at=slot(pressedSlot);grabX=px-at.x;grabY=py-at.y;return true;}
        if(py<y+source.number(source.root(),"DragAreaHeight",80)*.5){moving=true;grabX=px-x;grabY=py-y;}
        return true;
    }
    boolean drag(double px,double py,int button){
        if(button!=0)return false;
        if(moving){x=(float)Math.max(0,Math.min(canvasWidth-bounds().width(),px-grabX));y=(float)Math.max(0,Math.min(canvasHeight-bounds().height(),py-grabY));return true;}
        if(pressedSlot>=0&&Math.hypot(px-downX,py-downY)>3){held=slots.set(pressedSlot,"");pressedSlot=-1;dragging=!held.isEmpty();}
        return dragging||!held.isEmpty();
    }
    boolean release(double px,double py,int button){
        boolean consumed=moving||pressedSlot>=0||dragging||closePressed||checkPressed;
        moving=false;pressedSlot=-1;closePressed=false;checkPressed=false;
        if(button==0&&dragging){String id=held;held="";dragging=false;if(!drop(id,px,py))save();return true;}
        return consumed;
    }
}
