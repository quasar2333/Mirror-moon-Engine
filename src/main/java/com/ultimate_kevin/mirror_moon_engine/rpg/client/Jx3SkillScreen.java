package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.google.gson.JsonObject;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillDefinition;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillGrowth;
import com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;
import java.util.*;

/** Original NewSkillPanel templates, with authoritative learning/talent/loadout operations. */
public final class Jx3SkillScreen extends Screen {
    private record Row(String name,List<SkillDefinition> skills) {}
    private record Hit(SkillDefinition skill,Jx3Layout.Rect rect,boolean talent,boolean choice,Jx3Layout.Rect learn) {}
    private final List<Hit> hits=new ArrayList<>();
    private double scale,dragX,dragY,downX,downY;
    private int left,top,scroll,choiceScroll,selectedPlan;
    private boolean talentView,draggingWindow;
    private String selectedId="",dragId="",choiceKey="";
    private List<SkillDefinition> choices=List.of();
    private Jx3Layout.Rect choiceBounds;
    private Button savePlan,quickCast;

    public Jx3SkillScreen(String id){super(Component.literal("武学"));selectedId=id;selectedPlan=currentPlan();}
    private Jx3Layout source(){return Jx3UiSkin.layout("skills");}
    private int px(double value){return (int)Math.round(value*scale);}
    private static int currentPlan(){return RpgClient.state.has("talentPlan")?RpgClient.state.get("talentPlan").getAsInt():1;}
    private static int rank(SkillDefinition skill){return SkillBookScreen.rank(skill);}
    private static boolean active(SkillDefinition skill){return SkillBookScreen.active(skill);}
    private static String failure(SkillDefinition skill,String field){var entry=SkillBookScreen.learning(skill);return entry.has(field)?entry.get(field).getAsString():"";}
    private static boolean canLearn(SkillDefinition skill){return RpgClient.connected()&&rank(skill)<skill.growth.maxRank&&failure(skill,"learnFailure").isEmpty();}
    private static boolean savedPlan(int number){var saved=RpgClient.state.getAsJsonArray("talentPlans");return saved!=null&&saved.asList().stream().anyMatch(v->v.getAsInt()==number);}

    private Jx3Layout.Rect original(String section,String ancestor){
        var sprite=Jx3UiSkin.sprite("skills/"+section.toLowerCase(Locale.ROOT));
        return source().within(section,ancestor,sprite==null?0:sprite.width,sprite==null?0:sprite.height);
    }
    private Jx3Layout.Rect position(String section){
        var sprite=Jx3UiSkin.sprite("skills/"+section.toLowerCase(Locale.ROOT));
        var r=source().rectangle(section,sprite==null?0:sprite.width,sprite==null?0:sprite.height);
        return new Jx3Layout.Rect(left+px(r.x()),top+px(r.y()),px(r.width()),px(r.height()));
    }
    private Jx3Layout.Rect translated(Jx3Layout.Rect r,int x,int y){return new Jx3Layout.Rect(left+px(x+r.x()),top+px(y+r.y()),px(r.width()),px(r.height()));}
    private static boolean contains(Jx3Layout.Rect r,double x,double y){return r!=null&&x>=r.x()&&x<r.x()+r.width()&&y>=r.y()&&y<r.y()+r.height();}

    @Override protected void init(){
        scale=Math.max(.05,Math.min(.5,Math.min((width-8d)/source().width(),(height-52d)/source().height())));
        left=(width-px(source().width()))/2;top=Math.max(2,(height-px(source().height())-45)/2);
        clearWidgets();font=Jx3UiSkin.backpackFont(minecraft.font);
        control("Btn_Close","",this::onClose);
        control("CheckBox_Kungfu","武学",()->{talentView=false;scroll=0;closeChoices();});
        control("CheckBox_QiXue","奇穴",()->{talentView=true;scroll=0;closeChoices();});
        savePlan=control("Btn_QiXueChekList","保存",()->sendPlan(selectedPlan,true));
        quickCast=control("Btn_SkillGrand","快捷施法",()->{var s=RpgClient.LIBRARY.get(selectedId);if(s!=null)PlayerCastSettings.setQuickGroundCast(s.id,!PlayerCastSettings.quickGroundCast(s.id));});
        control("Btn_skillGuild","修炼",()->{var s=RpgClient.LIBRARY.get(selectedId);if(s!=null&&canLearn(s))learn(s,false);});
        tick();
    }

    private Button control(String section,String text,Runnable action){
        var r=position(section);
        return addRenderableWidget(new Button(r.x(),r.y(),r.width(),r.height(),Component.literal(text),ignored->action.run(),n->n.get()){
            private boolean pressed;
            @Override public boolean mouseClicked(double x,double y,int button){boolean result=super.mouseClicked(x,y,button);pressed=result;return result;}
            @Override public boolean mouseReleased(double x,double y,int button){pressed=false;return super.mouseReleased(x,y,button);}
            @Override protected void renderWidget(GuiGraphics g,int mx,int my,float dt){
                String state=!active?"disabled":pressed?"pressed":isHoveredOrFocused()?"hover":"normal";
                if(section.equals("CheckBox_Kungfu")&&!talentView||section.equals("CheckBox_QiXue")&&talentView)state=isHoveredOrFocused()?"checked_hover":"checked";
                Jx3UiSkin.drawState(g,"skills/"+section.toLowerCase(Locale.ROOT),state,getX(),getY(),getWidth(),getHeight());
                g.drawCenteredString(font,getMessage(),getX()+getWidth()/2,getY()+(getHeight()-font.lineHeight)/2,active?0xFFE4DEC9:0xFF979A93);
            }
        });
    }

    @Override public void tick(){
        if(savePlan==null)return;
        savePlan.active=RpgClient.connected();
        var s=RpgClient.LIBRARY.get(selectedId);
        quickCast.active=s!=null&&s.targetMode==SkillDefinition.TargetMode.GROUND;
        quickCast.setMessage(Component.literal(quickCast.active?"快："+(PlayerCastSettings.quickGroundCast(s.id)?"开":"关"):"快捷施法"));
        for(var child:children())if(child instanceof Button b&&b.getMessage().getString().equals("修炼"))b.active=s!=null&&canLearn(s);
    }
    private void sendPlan(int number,boolean save){if(RpgClient.connected())RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.TalentPlan(number,save));}
    private void learn(SkillDefinition skill,boolean select){if(RpgClient.connected())RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.Learn(skill.id,select));}
    private void closeChoices(){choiceKey="";choices=List.of();choiceBounds=null;choiceScroll=0;}

    private List<Row> rows(){
        var grouped=new LinkedHashMap<String,List<SkillDefinition>>();
        RpgClient.LIBRARY.values().stream().filter(s->talentView==!s.growth.talentGroup.isEmpty())
                .sorted(Comparator.comparingInt((SkillDefinition s)->talentView?s.growth.talentTier:0).thenComparing(s->s.category).thenComparing(s->s.name))
                .forEach(s->grouped.computeIfAbsent(talentView?s.growth.talentKey():s.category,k->new ArrayList<>()).add(s));
        var result=new ArrayList<Row>();
        grouped.forEach((name,list)->{for(int i=0;i<list.size();i+=10)result.add(new Row(talentView?(list.get(0).growth.talentLabel.isEmpty()?list.get(0).category:list.get(0).growth.talentLabel):name,list.subList(i,Math.min(list.size(),i+10))));});
        return result;
    }
    private List<List<SkillDefinition>> talentGroups(){
        var groups=new LinkedHashMap<String,List<SkillDefinition>>();
        RpgClient.LIBRARY.values().stream().filter(s->!s.growth.talentGroup.isEmpty())
                .sorted(Comparator.comparingInt((SkillDefinition s)->s.growth.talentTier).thenComparing(s->s.growth.talentGroup).thenComparing(s->s.name))
                .forEach(s->groups.computeIfAbsent(s.growth.talentKey(),k->new ArrayList<>()).add(s));
        return new ArrayList<>(groups.values());
    }

    private void image(GuiGraphics g,String section,int x,int y,int w,int h){
        g.setColor(1,1,1,source().number(section,"Alpha",255)/255f);
        Jx3UiSkin.draw(g,"skills/"+section.toLowerCase(Locale.ROOT),x,y,w,h);g.setColor(1,1,1,1);
    }
    private void image(GuiGraphics g,String section){var r=position(section);image(g,section,r.x(),r.y(),r.width(),r.height());}
    private void templateImage(GuiGraphics g,String section,String ancestor,int x,int y){var r=translated(original(section,ancestor),x,y);image(g,section,r.x(),r.y(),r.width(),r.height());}
    private void templateText(GuiGraphics g,String section,String ancestor,int x,int y,String text,int color){
        var r=translated(original(section,ancestor),x,y);
        var visible=font.plainSubstrByWidth(text,Math.max(1,r.width()));
        int align=source().number(section,"HAlign",0),vertical=source().number(section,"VAlign",0);
        g.drawString(font,visible,r.x()+(align==1?(r.width()-font.width(visible))/2:align==2?r.width()-font.width(visible):0),
                r.y()+(vertical==1?(r.height()-font.lineHeight)/2:0),color,false);
    }

    private int viewportBottom(){return position("Page_Qixue").y()-px(12);}
    private void catalog(GuiGraphics g,int mx,int my){
        var origin=source().rectangle("Handle_SkillList",0,0);int rowHeight=source().number("Handle_Kungfu","Height",92);
        var viewport=position("Handle_SkillList");int bottom=viewportBottom();
        int available=Math.max(1,bottom-viewport.y());int visible=Math.max(1,(int)Math.ceil(available/(double)px(rowHeight)));
        var rows=rows();scroll=Math.max(0,Math.min(scroll,Math.max(0,rows.size()-visible+1)));
        g.enableScissor(viewport.x(),viewport.y(),viewport.x()+viewport.width(),bottom);
        for(int row=scroll;row<Math.min(rows.size(),scroll+visible);row++){
            var entry=rows.get(row);int x=origin.x(),y=origin.y()+(row-scroll)*rowHeight;
            templateImage(g,"Image_KungfuName","Handle_Kungfu",x,y);
            String label=entry.name();int labelY=top+px(y+10);
            for(int at=0;at<Math.min(4,label.length());at++)g.drawString(font,label.substring(at,at+1),left+px(x+5),labelY+at*font.lineHeight,0xFFD7D4C1,false);
            for(int column=0;column<entry.skills().size();column++){
                var s=entry.skills().get(column);int sx=x+source().number("Handle_Kungfu_All","Left",34)+column*source().number("Handle_SkillMod","Width",89),sy=y+source().number("Handle_Kungfu_All","Top",5);
                templateImage(g,"Image_SkillModBg2","Handle_SkillMod",sx,sy);
                var icon=translated(original("Box_SkillIcon","Handle_SkillMod"),sx,sy);SkillIcons.draw(g,s,icon.x(),icon.y(),icon.width());
                if(rank(s)<1)g.fill(icon.x(),icon.y(),icon.x()+icon.width(),icon.y()+icon.height(),0xA0000000);
                templateText(g,"Text_SkillName","Handle_SkillMod",sx,sy,s.name,0xFFDEDACA);
                templateText(g,"Text_SkillLevel","Handle_SkillMod",sx,sy,rank(s)>0?rank(s)+"重":"",0xFFEEE7CB);
                Jx3Layout.Rect add=null;
                if(canLearn(s)){templateImage(g,"Image_AddPonit","Handle_SkillMod",sx,sy);add=translated(original("Image_AddPonit","Handle_SkillMod"),sx,sy);}
                if(icon.y()+icon.height()<=bottom)hits.add(new Hit(s,icon,false,false,add));
            }
        }
        g.disableScissor();
    }

    private void talents(GuiGraphics g,int mx,int my){
        image(g,"Image_QixueName");
        var groupOrigin=source().rectangle("Handle_QXList_HX",0,0);
        var groups=talentGroups();int columns=Math.min(10,groups.size());
        for(int i=0;i<columns;i++){
            var group=groups.get(i);var skill=group.stream().filter(s->active(s)&&rank(s)>0).findFirst().orElse(group.get(0));
            int x=groupOrigin.x()+i*source().number("Handle_QixueMod","Width",88),y=groupOrigin.y();
            templateImage(g,"Image_TaoLuBg_L","Handle_QixueMod",x,y);
            var icon=translated(original("Box_SkillIcon_Qixue","Handle_QixueMod"),x,y);SkillIcons.draw(g,skill,icon.x(),icon.y(),icon.width());
            if(rank(skill)<1)templateImage(g,"Image_NotCurrentPlane_L","Handle_QixueMod",x,y);
            if(contains(icon,mx,my))templateImage(g,"Image_Hover_L","Handle_QixueMod",x,y);
            templateText(g,"Text_SkillName_Qixue","Handle_QixueMod",x,y,skill.name,0xFFE4DECC);
            hits.add(new Hit(skill,icon,true,false,null));
        }
        if(groups.isEmpty()){
            var r=position("Handle_QXList_HX");g.drawString(font,"暂无奇穴",r.x(),r.y()+px(20),0xFFAAA99F,false);
        }
        templateText(g,"Text_QixueCLTitle","NewSkillPanel",0,0,"方案",0xFFD6D2BD);
        var origin=source().rectangle("Handle_QixueCheckList",0,0);
        // The original Lua repeats Handle_CT1 horizontally for the preset numbers.
        int start=origin.x()+source().number("Wnd_QixueCLTitle","Width",70);
        for(int i=1;i<=5;i++){
            int x=start+(i-1)*source().number("Handle_CT1","Width",25),y=origin.y();
            var hit=translated(original("Image_CL1Normal","Handle_CT1"),x,y);
            templateImage(g,selectedPlan==i?"Image_CL1Down":contains(hit,mx,my)?"Image_CL1Over":savedPlan(i)?"Image_CL1Normal":"Image_CL1Disable","Handle_CT1",x,y);
            templateText(g,"Text_New_0","Handle_CT1",x,y,Integer.toString(i),0xFFE7E1CC);
            if(currentPlan()==i)templateImage(g,"Image_CL1Current","Handle_CT1",x,y);
        }
    }

    private Jx3Layout.Rect planHit(int i){
        var origin=source().rectangle("Handle_QixueCheckList",0,0);
        int x=origin.x()+source().number("Wnd_QixueCLTitle","Width",70)+(i-1)*source().number("Handle_CT1","Width",25);
        return translated(original("Image_CL1Normal","Handle_CT1"),x,origin.y());
    }

    private void openChoices(SkillDefinition skill){
        choices=talentGroups().stream().filter(list->list.get(0).growth.talentKey().equals(skill.growth.talentKey())).findFirst().orElse(List.of());
        choiceKey=skill.growth.talentKey();choiceScroll=0;
        var hit=hits.stream().filter(h->h.talent()&&h.skill().growth.talentKey().equals(choiceKey)).findFirst().orElse(null);
        int w=px(source().number("Wnd_QiXue","Width",88)),h=px(Math.min(364,choices.size()*92+28));
        int x=hit==null?left+px(60):hit.rect().x()-px(20),y=hit==null?top+px(164):hit.rect().y()-h-px(6);
        choiceBounds=new Jx3Layout.Rect(Math.max(0,Math.min(width-w,x)),Math.max(top+px(33),y),w,h);
    }

    private void choicePopup(GuiGraphics g,int mx,int my){
        if(choiceBounds==null)return;
        var bounds=choiceBounds;
        g.pose().pushPose();g.pose().translate(0,0,400);
        image(g,"Image_Gather_BG",bounds.x(),bounds.y(),bounds.width(),bounds.height());
        int count=Math.min(3,choices.size()),rowHeight=source().number("Wnd_QiXueMod","Height",92);
        choiceScroll=Math.max(0,Math.min(choiceScroll,Math.max(0,choices.size()-count)));
        for(int i=0;i<count;i++){
            var s=choices.get(choiceScroll+i);
            int x=(int)Math.round((bounds.x()-left)/scale)+source().number("Wnd_QiXueList","Left",3);
            int y=(int)Math.round((bounds.y()-top)/scale)+source().number("Wnd_QiXueList","Top",14)+i*rowHeight;
            templateImage(g,"Image_TaoLuBg","Wnd_QiXueMod",x,y);
            if(rank(s)>0&&active(s)){
                var selected=translated(original("Image_Pre","Wnd_QiXueMod"),x,y);
                Jx3UiSkin.draw(g,"skills/image_pre",selected.x(),selected.y(),selected.width(),selected.height());
            }
            var icon=translated(original("Box_GatherIcon","Wnd_QiXueMod"),x,y);SkillIcons.draw(g,s,icon.x(),icon.y(),icon.width());
            if(rank(s)<1)templateImage(g,"Image_lock_Taolu","Wnd_QiXueMod",x,y);
            if(contains(icon,mx,my))templateImage(g,"Image_Hover","Wnd_QiXueMod",x,y);
            templateText(g,"Text_GatherName","Wnd_QiXueMod",x,y,s.name,0xFFE3DCCB);
            hits.add(new Hit(s,icon,true,true,null));
        }
        g.pose().popPose();
    }

    @Override public void render(GuiGraphics g,int mx,int my,float dt){
        renderBackground(g);hits.clear();
        for(String section:List.of("Image_Bg_960x624","Image_TitleBg_960x624","Image_TextureL_960x624","Image_TextureR_960x624","Image_Line"))image(g,section);
        var ornament=position("Image_Bg_960x624_Ornament");image(g,"Image_Bg_960x624_Ornament",left+px(source().width())-ornament.width(),top+px(source().height())-ornament.height(),ornament.width(),ornament.height());
        templateText(g,"Text_SkillTitle","NewSkillPanel",0,0,"武学",0xFFF0E6CD);
        catalog(g,mx,my);talents(g,mx,my);
        if(RpgClient.state.has("cultivation")){var r=position("Text_Xiuwei");g.drawString(font,"修为 "+RpgClient.state.get("cultivation").getAsLong(),left+px(source().width()-230),top+px(source().height()-22),0xFFE4DBC1,false);}
        super.render(g,mx,my,dt);choicePopup(g,mx,my);
        if(!dragId.isEmpty()){
            var skill=RpgClient.LIBRARY.get(dragId);if(skill!=null){g.pose().pushPose();g.pose().translate(0,0,450);SkillIcons.draw(g,skill,mx-11,my-11,22);g.pose().popPose();}
        }else{
            var hit=hits.stream().filter(h->contains(h.rect(),mx,my)&&(choiceBounds==null||h.choice())).reduce((a,b)->b).orElse(null);
            if(hit!=null)tooltip(g,hit.skill(),mx,my);
        }
    }

    private void tooltip(GuiGraphics g,SkillDefinition skill,int x,int y){
        int r=rank(skill);var effective=SkillGrowth.atRank(skill,Math.max(1,r));
        var lines=new ArrayList<Component>();lines.add(Component.literal(skill.name+" · "+(r>0?r+"重":"未学会")));
        if(!skill.description.isEmpty())lines.add(Component.literal(skill.description));
        lines.add(Component.literal("运功 "+effective.castTicks/20d+"秒  调息 "+effective.cooldownTicks/20d+"秒"));
        lines.add(Component.literal("距离 "+effective.range+"尺"));
        if(!skill.costs.isEmpty())lines.add(Component.literal("消耗 "+skill.costs));
        if(!skill.growth.talentGroup.isEmpty())lines.add(Component.literal(active(skill)&&r>0?"当前奇穴":"同层只能选择一个奇穴"));
        String reason=failure(skill,"learnFailure");
        if(r<skill.growth.maxRank)lines.add(Component.literal(reason.isEmpty()?"可修炼 · 需要修为 "+skill.growth.costFor(r+1):reason));
        g.renderComponentTooltip(font,lines,x,y);
    }

    @Override public boolean mouseClicked(double x,double y,int button){
        if(choiceBounds!=null){
            var choice=hits.stream().filter(h->h.choice()&&contains(h.rect(),x,y)).findFirst().orElse(null);
            if(choice!=null&&button==0){selectedId=choice.skill().id;if(rank(choice.skill())<1){if(canLearn(choice.skill()))learn(choice.skill(),false);}else learn(choice.skill(),true);return true;}
            if(!contains(choiceBounds,x,y)){closeChoices();return true;}
            return true;
        }
        if(button==0){
            for(int i=1;i<=5;i++)if(contains(planHit(i),x,y)){selectedPlan=i;sendPlan(i,false);return true;}
            if(super.mouseClicked(x,y,button))return true;
        }
        var hit=hits.stream().filter(h->!h.choice()&&(contains(h.rect(),x,y)||contains(h.learn(),x,y))).findFirst().orElse(null);
        if(hit!=null){
            selectedId=hit.skill().id;tick();
            if(hit.talent()){if(button==0||button==1)openChoices(hit.skill());return true;}
            if(button==0&&contains(hit.learn(),x,y)){if(canLearn(hit.skill()))learn(hit.skill(),false);return true;}
            if(button==0&&rank(hit.skill())>0&&active(hit.skill())){dragId=hit.skill().id;downX=x;downY=y;}
            return true;
        }
        if(button==0&&x>=left&&x<left+px(source().width()-40)&&y>=top&&y<top+px(33)){draggingWindow=true;dragX=x-left;dragY=y-top;return true;}
        return false;
    }

    @Override public boolean mouseDragged(double x,double y,int button,double dx,double dy){
        if(draggingWindow){
            int nextX=Math.max(0,Math.min(width-px(source().width()),(int)Math.round(x-dragX)));
            int nextY=Math.max(0,Math.min(height-px(source().height()),(int)Math.round(y-dragY)));
            int mx=nextX-left,my=nextY-top;left=nextX;top=nextY;
            for(var c:children())if(c instanceof Button b){b.setX(b.getX()+mx);b.setY(b.getY()+my);}
            return true;
        }
        return !dragId.isEmpty()||super.mouseDragged(x,y,button,dx,dy);
    }
    @Override public boolean mouseReleased(double x,double y,int button){
        if(draggingWindow){draggingWindow=false;return true;}
        if(!dragId.isEmpty()){
            int slot=Jx3Hud.slotAt(HudSettings.get(),x,y,width,height);
            if(slot>=0&&Math.hypot(x-downX,y-downY)>3&&RpgClient.connected())RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.Equip(slot,dragId));
            dragId="";return true;
        }
        return super.mouseReleased(x,y,button);
    }
    @Override public boolean mouseScrolled(double x,double y,double amount){
        if(choiceBounds!=null){if(contains(choiceBounds,x,y))choiceScroll=Math.max(0,Math.min(Math.max(0,choices.size()-3),choiceScroll+(amount<0?1:-1)));return true;}
        var viewport=position("Handle_SkillList");if(x>=viewport.x()&&x<viewport.x()+viewport.width()&&y>=viewport.y()&&y<viewportBottom()){scroll=Math.max(0,Math.min(Math.max(0,rows().size()-1),scroll+(amount<0?1:-1)));return true;}
        return super.mouseScrolled(x,y,amount);
    }
    @Override public boolean keyPressed(int key,int scan,int mods){
        if(key==GLFW.GLFW_KEY_ESCAPE&&!choiceKey.isEmpty()){closeChoices();return true;}
        if(key==GLFW.GLFW_KEY_P){onClose();return true;}
        return super.keyPressed(key,scan,mods);
    }
    @Override public boolean isPauseScreen(){return false;}

    public Jx3Layout.Rect skillHit(String id){return hits.stream().filter(h->!h.talent()&&h.skill().id.equals(id)).map(Hit::rect).findFirst().orElseThrow();}
    public Jx3Layout.Rect skillLearnHit(String id){return hits.stream().filter(h->h.skill().id.equals(id)).map(Hit::learn).filter(Objects::nonNull).findFirst().orElseThrow();}
    public Jx3Layout.Rect talentHit(String key){return hits.stream().filter(h->h.talent()&&!h.choice()&&h.skill().growth.talentKey().equals(key)).map(Hit::rect).findFirst().orElseThrow();}
    public Jx3Layout.Rect choiceHit(String id){return hits.stream().filter(h->h.choice()&&h.skill().id.equals(id)).map(Hit::rect).findFirst().orElseThrow();}
    public boolean insideWindow(){return left>=0&&top>=0&&left+px(source().width())<=width&&top+px(source().height())<=height;}
    public Jx3Layout.Rect presetHit(int number){return planHit(number);}
}
