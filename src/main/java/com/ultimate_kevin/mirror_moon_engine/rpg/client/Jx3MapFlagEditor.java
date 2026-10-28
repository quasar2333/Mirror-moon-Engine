package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgMapFlags;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;
import java.util.*;

/** MiddleMapFlagEditor's original two pages, anchored beside the clicked map position. */
final class Jx3MapFlagEditor {
    private final Jx3MiddleMapScreen host;
    private final Jx3Layout source;
    private final UUID id;
    private final String dimension,party;
    private final long revision,partyRevision;
    private final double worldX,worldZ;
    private final boolean existingTeam;
    private final int left,top;
    private final Jx3OriginalEditBox normalName,teamName;
    private boolean team;
    private int type;
    private Jx3MessageDialog confirmation;

    Jx3MapFlagEditor(Jx3MiddleMapScreen host,int width,int height,double x,double y,double worldX,double worldZ,RpgMapFlags.Flag flag,boolean gather,String gatherName){
        this.host=host;existingTeam=gather;team=gather;
        source=gather?Jx3UiSkin.layout("map_flag_editor").withNumbers(Map.of("CheckBox_TeamMark",Map.of("Left",8))):Jx3UiSkin.layout("map_flag_editor");
        left=(int)Math.max(0,Math.min(width-half(source.width()),x+5));top=(int)Math.max(0,Math.min(height-half(source.height()),y+5));
        dimension=Jx3MapFlags.dimension();party=Jx3MapFlags.team();revision=Jx3MapFlags.revision();partyRevision=Jx3MapFlags.teamRevision();
        this.worldX=worldX;this.worldZ=worldZ;id=flag==null?RpgMapFlags.NEW:flag.id();
        type=flag==null?11:flag.type();if(flag==null)while(type<=15&&!Jx3MapFlags.available(type,id))type++;if(type>15)type=1;
        normalName=edit("Edit_Name",flag==null?text("MIDDLEMAP_NEW_FLAG","常驻标记点"):flag.name());
        teamName=edit("Edit_Name_T",gather?gatherName:text("MIDDLEMAP_NEW_TEAM_FLAG","集结点"));focus();
    }
    private static int half(int value){return (int)Math.round(value*.5);}
    private static String text(String key,String fallback){return Jx3UiSkin.originalText(key,fallback);}
    private Jx3Layout.Rect local(String name){
        var sprite=Jx3UiSkin.sprite("map_flag_editor/"+name.toLowerCase(Locale.ROOT));
        var r=source.rectangle(name,sprite==null?0:sprite.width,sprite==null?0:sprite.height);
        int w=r.width(),h=r.height();if(source.number(name,"AutoSize",0)==1&&sprite!=null){if(w==0)w=sprite.width;if(h==0)h=sprite.height;}
        return new Jx3Layout.Rect(left+half(r.x()),top+half(r.y()),half(w),half(h));
    }
    private Jx3OriginalEditBox edit(String section,String value){var box=new Jx3OriginalEditBox(source,section,local(section),Component.literal("标记名称"));box.setValue(value);box.setFilter(RpgMapFlags::validName);return box;}
    private Jx3OriginalEditBox edit(){return team?teamName:normalName;}
    private void focus(){normalName.setFocused(false);teamName.setFocused(false);host.setFocused(edit());edit().setFocused(true);edit().setCursorPosition(edit().getValue().length());edit().setHighlightPos(0);}
    boolean modal(){return confirmation!=null;}
    Jx3MapFlags.Preview preview(){return new Jx3MapFlags.Preview(id,existingTeam||team,team?-1:type,worldX,worldZ);}
    boolean contains(double x,double y){return confirmation!=null||new Jx3Layout.Rect(left,top,half(source.width()),half(source.height())).contains(x,y);}
    boolean validContext(){return dimension.equals(Jx3MapFlags.dimension())&&(!team||Jx3MapFlags.leader()&&party.equals(Jx3MapFlags.team())&&partyRevision==Jx3MapFlags.teamRevision());}
    private boolean under(String section,String ancestor){String node=section;for(int i=0;i<20;i++){if(node.equals(ancestor))return true;node=source.value(node,"._Parent","");if(node.isEmpty())break;}return false;}
    private boolean visible(String section){
        if(source.number(section,"LockShowAndHide",0)!=0)return false;
        if(under(section,"CheckBox_NormalMark")&&existingTeam)return false;
        if(under(section,"CheckBox_TeamMark")&&!Jx3MapFlags.leader())return false;
        return (!under(section,"WndPage_NormalMark")||!team)&&(!under(section,"WndPage_TeamMark")||team);
    }
    private boolean enabled(String name){
        if(name.equals("Btn_Send"))return type<=6&&!party.isEmpty();
        if(name.matches("CheckBox_L[1-5]"))return Jx3MapFlags.available(10+Integer.parseInt(name.substring(10)),id);
        return true;
    }
    private boolean selected(String name){return name.equals("CheckBox_NormalMark")&&!team||name.equals("CheckBox_TeamMark")&&team||name.equals("CheckBox_T")||name.equals(type>=11?"CheckBox_L"+(type-10):"CheckBox_"+type);}
    private String hovered(double x,double y){for(String name:source.names())if(visible(name)&&local(name).contains(x,y)){
        String kind=source.value(name,"._WndType","");if(kind.equals("WndButton")||kind.equals("WndCheckBox"))return name;
    }return "";}
    void render(GuiGraphics g,int mx,int my,float partial){
        g.pose().pushPose();g.pose().translate(0,0,450);
        for(String name:source.names())if(visible(name)&&source.value(name,"._WndType","").equals("Image")){
            // Original Lua hides the colored temporary icon when that type is already occupied.
            if(name.matches("Image_Flag[1-5]_L")&&!Jx3MapFlags.available(10+Integer.parseInt(name.substring(10,11)),id))continue;
            var r=local(name);Jx3OriginalImage.draw(g,"map_flag_editor/"+name.toLowerCase(Locale.ROOT),source.number(name,"ImageType",0),source.number(name,"Alpha",255),r.x(),r.y(),r.width(),r.height(),.5f);
        }
        for(String name:source.names())if(visible(name)){
            String kind=source.value(name,"._WndType","");var r=local(name);
            if(kind.equals("WndButton")||kind.equals("WndCheckBox")){
                boolean over=r.contains(mx,my),selected=kind.equals("WndCheckBox")&&selected(name);
                String state=!enabled(name)?"disabled":selected?(over?"checked_hover":"checked"):(over?"hover":"normal");
                Jx3UiSkin.drawState(g,"map_flag_editor/"+name.toLowerCase(Locale.ROOT),state,r.x(),r.y(),r.width(),r.height());
            }else if(kind.equals("Text")){
                String key=source.value(name,"$Text","");Jx3OriginalText.drawBox(g,source,name,text(key,key),r.x(),r.y(),r.width(),r.height(),0xFFFFFFFF);
            }
        }
        edit().render(g,mx,my,partial);g.flush();g.pose().popPose();
        if(confirmation!=null)confirmation.render(g,mx,my,partial);
        else for(String name:source.names())if(visible(name)&&local(name).contains(mx,my)){
            String key=source.value(name,"$Tip","");
            if(!key.isEmpty()){Jx3HelpTooltip.render(g,text(key,""),mx,my);break;}
        }
    }
    void tick(){edit().tick();}
    boolean click(double x,double y,int button){
        if(confirmation!=null){confirmation.click(x,y,button);return true;}
        if(!contains(x,y))return false;
        if(button!=0)return true;
        boolean input=edit().mouseClicked(x,y,button);edit().setFocused(input);host.setFocused(input?edit():null);
        if(input)return true;
        String name=hovered(x,y);if(!enabled(name))return true;
        switch(name){
            case "Btn_Close"->host.closeEditor();
            case "CheckBox_NormalMark"->{team=false;focus();}
            case "CheckBox_TeamMark"->{team=true;focus();}
            case "Btn_Save","Btn_Save_T"->save(false);
            case "Btn_Send"->save(true);
            case "Btn_Del","Btn_Del_T"->{if(team&&existingTeam)request(RpgMapFlags.Action.GATHER_DELETE);else if(!id.equals(RpgMapFlags.NEW))request(RpgMapFlags.Action.DELETE);host.closeEditor();}
            case "Btn_Delete","Btn_Delete_L","Btn_Delete_T"->{
                var action=name.equals("Btn_Delete_T")?RpgMapFlags.Action.GATHER_DELETE:name.equals("Btn_Delete_L")?RpgMapFlags.Action.CLEAR_TEMP:RpgMapFlags.Action.CLEAR_NORMAL;
                String category=name.equals("Btn_Delete_T")?"团队":name.equals("Btn_Delete_L")?"临时":"常驻";
                confirmation=new Jx3MessageDialog(text("STR_DELETE_MAP_MARK_CONFIRM","请确认是否删除当前地图所有的<D0>标记").replace("<D0>",category),"确定","取消",host.uiViewport().width(),host.uiViewport().height(),()->{request(action);host.closeEditor();},()->confirmation=null);
            }
            default->{if(name.matches("CheckBox_L[1-5]")){type=10+Integer.parseInt(name.substring(10));focus();}else if(name.matches("CheckBox_[1-6]")){type=Integer.parseInt(name.substring(9));focus();}}
        }
        return true;
    }
    private void request(RpgMapFlags.Action action){Jx3MapFlags.request(action,id,type,edit().getValue(),dimension,worldX,worldZ,revision,party,partyRevision);}
    private void save(boolean share){request(team?RpgMapFlags.Action.GATHER_SAVE:share?RpgMapFlags.Action.SHARE:RpgMapFlags.Action.SAVE);host.closeEditor();}
    boolean key(int key,int scan,int modifiers){
        if(confirmation!=null){confirmation.key(key);return true;}
        if(key==GLFW.GLFW_KEY_ESCAPE){host.closeEditor();return true;}
        if(edit().isFocused()&&(key==GLFW.GLFW_KEY_ENTER||key==GLFW.GLFW_KEY_KP_ENTER)){save(false);return true;}
        return edit().isFocused()&&edit().keyPressed(key,scan,modifiers);
    }
    boolean character(char character,int modifiers){return confirmation==null&&edit().isFocused()&&edit().charTyped(character,modifiers);}
    Jx3Layout.Rect hit(String section){return local(section);}
}
