package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.google.gson.JsonObject;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillDefinition;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillGrowth;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3MartialCatalog;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3TalentAppearance;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillUi;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.TalentPlanChange;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.TalentRecommendation;
import com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;
import java.util.*;

/** Original NewSkillPanel templates, with authoritative learning/talent/loadout operations. */
public final class Jx3SkillScreen extends Jx3ScaledScreen {
    private record Row(String name,int background,boolean sectioned,List<SkillDefinition> head,List<SkillDefinition> mid) {}
    private record Hit(SkillDefinition skill,Jx3Layout.Rect rect,boolean talent,boolean choice,Jx3Layout.Rect learn) {}
    private final List<Hit> hits=new ArrayList<>();
    private double scale,dragX,dragY,downX,downY;
    private int dragSize;
    private double dragOffsetX,dragOffsetY;
    private int left,top,scroll,choiceScroll,selectedPlan,talentPage,choiceVisible=3;
    private boolean mixedPopup;
    private final LinkedHashSet<String> mixedDraft=new LinkedHashSet<>();
    private List<String> mixedExpected=List.of();
    private Jx3Layout.Rect mixedSubmit;
    private Jx3MessageDialog mixedConfirmation;
    private String choiceConfirmationStamp="";
    private UUID pendingTalent;
    private Jx3MessageDialog planConfirmation;
    private JsonObject planView;
    private UUID previewRequest,pendingPlan;
    private String observedPage="",observedPlanStamp="";
    private boolean draggingWindow;
    private Jx3MartialCatalog.Page page=new Jx3MartialCatalog.Page(0,false);
    private int heartId,pageStart;
    private String observedActiveHeart=activeHeart();
    private boolean firstInit=true;
    private HeartMenu heartMenu;
    private List<Integer> heartChoices=List.of();
    private String selectedId="",dragId="",choiceKey="";
    private List<SkillDefinition> choices=List.of();
    private Jx3Layout.Rect choiceBounds;
    private Button savePlan,assistantButton,activateHeart,guideButton;
    private Jx3SkillAssistantPanel assistant;
    private Jx3SkillGuidePanel guide;
    private Jx3RecipePanel recipes;
    private final Map<String,Jx3Layout.Rect> recipeHits=new LinkedHashMap<>();
    private boolean requestedRecipes;
    Jx3RecipePanel recipes(){return recipes;}
    public static Jx3SkillScreen forRecipes(String skill){var screen=new Jx3SkillScreen(skill);screen.requestedRecipes=true;return screen;}
    private void openRecipes(String skill){
        var definition=RpgClient.LIBRARY.get(skill);
        if(definition==null||definition.recipes.isEmpty())return;
        closeChoices();heartMenu=null;planConfirmation=null;Jx3Tooltip.dismiss();
        recipes=new Jx3RecipePanel(skill,width,height,left+px(source().width())-119,top+24,()->recipes=null);
    }
    Jx3SkillAssistantPanel assistant(){return assistant;}
    Jx3SkillGuidePanel guide(){return guide;}
    record TalentPaint(int frame,boolean empty,boolean levelLocked,boolean colorLocked) {}
    private final Map<String,TalentPaint> talentPaints=new HashMap<>();
    record CultivationRect(float x,float y,float width,float height) {
        boolean contains(double px,double py){return px>=x&&px<x+width&&py>=y&&py<y+height;}
    }
    record CultivationPaint(long current,long maximum,double percentage,String text,CultivationRect bar,
                            CultivationRect number,float labelRight,float numberAdvance) {}
    private CultivationPaint cultivationPaint;
    CultivationPaint cultivationPaint(){return cultivationPaint;}

    public Jx3SkillScreen(String id){super(Component.literal("武学"));selectedId=id;selectedPlan=currentPlan();}
    private Jx3Layout source(){return Jx3UiSkin.layout("skills");}
    private Jx3MartialCatalog catalog(){return Jx3UiSkin.martialCatalog();}
    private boolean belongs(SkillDefinition skill){return catalog().belongs(skill,page,heartId);}
    // Fit the entire canvas, including its font. Internal geometry stays at the source half scale.
    @Override protected int minimumCanvasWidth(){return (int)Math.ceil(Math.max(source().width()+(guide==null?0:Jx3UiSkin.layout("skill_guide").width()-2),assistant==null?0:Jx3UiSkin.layout("skill_assistant").width())/2d)+8;}
    @Override protected int minimumCanvasHeight(){return (int)Math.ceil(Math.max(source().height(),guide==null?0:Jx3UiSkin.layout("skill_guide").height())/2d)+52;}
    private int px(double value){return (int)Math.round(value*scale);}
    private static int currentPlan(){return RpgClient.state.has("talentPlan")?RpgClient.state.get("talentPlan").getAsInt():1;}
    private static int rank(SkillDefinition skill){return SkillBookScreen.rank(skill);}
    private static boolean active(SkillDefinition skill){return SkillBookScreen.active(skill);}
    private boolean selectedTalent(SkillDefinition skill){return displayedSelections().containsValue(skill.id);}
    private static String failure(SkillDefinition skill,String field){var entry=SkillBookScreen.learning(skill);return entry.has(field)?entry.get(field).getAsString():"";}
    private static boolean canLearn(SkillDefinition skill){return RpgClient.connected()&&rank(skill)<skill.growth.maxRank&&failure(skill,skill.growth.talentChoices==3?"learnFailure":"talentLearnFailure").isEmpty();}
    private String pageHeart(){var heart=heartDefinition(heartId);return heart==null?"":heart.id;}
    private int pageCurrentPlan(){
        if(pageHeart().equals(activeHeart()))return currentPlan();
        var heart=heartState(heartDefinition(heartId));return heart.has("talentPlan")?heart.get("talentPlan").getAsInt():1;
    }
    private boolean plansAvailable(){return characterLevel()>=(RpgClient.state.has("talentPlanLevel")?RpgClient.state.get("talentPlanLevel").getAsInt():80);}
    private boolean editingPlan(){return pageHeart().equals(activeHeart())&&selectedPlan==pageCurrentPlan();}
    private static Map<String,String> selectionMap(JsonObject values){
        var result=new LinkedHashMap<String,String>();if(values!=null)values.entrySet().forEach(e->result.put(e.getKey(),e.getValue().getAsString()));return result;
    }
    private Map<String,String> displayedSelections(){
        if(planView!=null)return selectionMap(planView.getAsJsonObject("selections"));
        return editingPlan()?selectionMap(RpgClient.state.getAsJsonObject("talentSelections")):Map.of();
    }
    private void previewPlan(int number){
        selectedPlan=number;planView=null;planConfirmation=null;closeChoices();
        if(RpgClient.connected()){
            previewRequest=UUID.randomUUID();RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.TalentPlanPreview(previewRequest,pageHeart(),number));
        }
    }
    private String planStamp(){
        return activeHeart()+"|"+currentPlan()+"|"+RpgClient.state.get("talentPlanStamps")+"|"+RpgClient.state.get("cultivation")
                +"|"+characterLevel()+"|"+RpgClient.inCombat()+"|"+RpgClient.state.get("cast")+"|"+RpgClient.REVISIONS.hashCode()
                +"|"+(minecraft.player!=null&&minecraft.player.isPassenger());
    }
    private String planFailure(){return planView==null?"正在读取武学方案":planView.get("failure").getAsString();}
    private void enablePlan(){
        if(planView==null||!planFailure().isEmpty()||pendingPlan!=null)return;
        var revisions=new LinkedHashMap<String,Integer>();planView.getAsJsonObject("revisions").entrySet().forEach(e->revisions.put(e.getKey(),e.getValue().getAsInt()));
        var request=new TalentPlanChange(UUID.randomUUID(),pageHeart(),planView.get("currentPlan").getAsInt(),selectedPlan,
                planView.get("current").getAsString(),planView.get("target").getAsString(),planView.get("cost").getAsLong(),revisions,false);
        String message=Jx3UiSkin.originalText("CHANGE_TALENT_SET_MSG","").replace("<D0>",Integer.toString(selectedPlan)).replace("<D1>",Long.toString(request.cost()));
        planConfirmation=new Jx3MessageDialog(message,Jx3UiSkin.originalText("STR_HOTKEY_SURE","确定"),Jx3UiSkin.originalText("STR_HOTKEY_CANCEL","取消"),width,height,()->{
            planConfirmation=null;pendingPlan=request.requestId();
            RpgNetwork.CHANNEL.sendToServer(new TalentPlanChange(request.requestId(),request.heart(),request.from(),request.to(),request.current(),request.target(),request.cost(),request.revisions(),PlayerCastSettings.get().autoReplaceTalents));
        },()->planConfirmation=null,new Jx3MessageDialog.CheckOption(Jx3UiSkin.originalText("NEW_SKILL_SELECT_AUTO_REPLACE_TALENT",""),
                ()->PlayerCastSettings.get().autoReplaceTalents,PlayerCastSettings::autoReplaceTalents),new Jx3Layout.Rect(left,top,px(source().width()),px(source().height())));
        Jx3Tooltip.dismiss();
    }

    private Jx3Layout.Rect original(String section,String ancestor){
        var sprite=Jx3UiSkin.sprite("skills/"+section.toLowerCase(Locale.ROOT));
        return source().within(section,ancestor,sprite==null?0:sprite.width,sprite==null?0:sprite.height);
    }
    private Jx3Layout.Rect position(String section){
        var sprite=Jx3UiSkin.sprite("skills/"+section.toLowerCase(Locale.ROOT));
        var r=source().rectangle(section,sprite==null?0:sprite.width,sprite==null?0:sprite.height).scaled(scale);
        return new Jx3Layout.Rect(left+r.x(),top+r.y(),r.width(),r.height());
    }
    private Jx3Layout.Rect translated(Jx3Layout.Rect r,int x,int y){var placed=new Jx3Layout.Rect(x+r.x(),y+r.y(),r.width(),r.height()).scaled(scale);return new Jx3Layout.Rect(left+placed.x(),top+placed.y(),placed.width(),placed.height());}
    private static boolean contains(Jx3Layout.Rect r,double x,double y){return r!=null&&x>=r.x()&&x<r.x()+r.width()&&y>=r.y()&&y<r.y()+r.height();}

    @Override protected void initContents(){
        scale=Math.max(.05,Math.min(.5,Math.min((width-8d)/source().width(),(height-52d)/source().height())));
        left=(width-px(source().width()+(guide==null?0:Jx3UiSkin.layout("skill_guide").width()-2)))/2;top=Math.max(2,(height-px(source().height())-45)/2);
        clearWidgets();font=Jx3UiSkin.backpackFont(minecraft.font);
        if(firstInit){
            var selected=RpgClient.LIBRARY.get(selectedId);
            if(selected==null)selected=RpgClient.LIBRARY.get(activeHeart());
            if(selected!=null){boolean monster=selected.ui.page==com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillUi.Page.MONSTER;page=new Jx3MartialCatalog.Page(monster?0:selected.ui.schoolId,monster);heartId=selected.ui.mountKungfuId;}
            int selectedPage=catalog().pages(RpgClient.LIBRARY.values()).indexOf(page);
            pageStart=Math.max(0,selectedPage-4);
            firstInit=false;
        }
        control("Btn_Close","",this::onClose);
        schoolControls();
        savePlan=control("Btn_QiXueChekList",Jx3UiSkin.originalText("STR_MOUNT_KUNGFU","启用"),this::enablePlan);
        assistantButton=control("Btn_SkillGrand",Jx3UiSkin.originalText("STR_SERVER_3","武学助手"),this::openAssistant);
        guideButton=control("Btn_skillGuild",Jx3UiSkin.originalText("STR_SKILL_WUXUEZHIDAO","武学指导"),this::openGuide);
        tick();
        if(assistant!=null)assistant.resize(width,height);
        if(guide!=null)guide.resize(width,height,left+px(source().width()),top);
        if(recipes!=null)recipes.resize(width,height,left+px(source().width())-119,top+24);
        if(requestedRecipes){requestedRecipes=false;openRecipes(selectedId);}
    }

    private Button control(String section,String text,Runnable action){
        var r=position(section);
        return addRenderableWidget(new Button(r.x(),r.y(),r.width(),r.height(),Component.literal(text),ignored->action.run(),n->n.get()){
            private boolean pressed;
            @Override public boolean mouseClicked(double x,double y,int button){boolean result=super.mouseClicked(x,y,button);pressed=result;return result;}
            @Override public boolean mouseReleased(double x,double y,int button){pressed=false;return super.mouseReleased(x,y,button);}
            @Override protected void renderWidget(GuiGraphics g,int mx,int my,float dt){
                String state=!active?"disabled":pressed?"pressed":isHoveredOrFocused()?"hover":"normal";
                Jx3UiSkin.drawState(g,"skills/"+section.toLowerCase(Locale.ROOT),state,getX(),getY(),getWidth(),getHeight());
                if(section.equals("Btn_Start_Kungfu")){
                    templateText(g,"Text_Start_Kungfu","NewSkillPanel",0,0,getMessage().getString(),active?0xFFE4DEC9:0xFF979A93);
                    return;
                }
                if(section.equals("Btn_SkillGrand")){
                    templateText(g,"Text_Auto","NewSkillPanel",0,0,getMessage().getString(),active?0xFFE4DEC9:0xFF979A93);return;
                }
                if(section.equals("Btn_skillGuild")){
                    templateText(g,"Text_skillGuild","NewSkillPanel",0,0,getMessage().getString(),active?0xFFE4DEC9:0xFF979A93);return;
                }
                if(section.equals("Btn_QiXueChekList")){
                    templateText(g,"Text_QiXueCL","NewSkillPanel",0,0,getMessage().getString(),active?0xFFE4DEC9:0xFF979A93);return;
                }
                int scheme=source().number(section,"NormalFont",18);var face=Jx3UiSkin.font(scheme);
                g.drawString(face,getMessage().getString(),getX()+(getWidth()-face.width(getMessage()))/2f,
                        getY()+(getHeight()-Jx3UiSkin.fontHeight(scheme))/2f,active?0xFFE4DEC9:0xFF979A93,false);
            }
        });
    }

    @Override public void tick(){
        if(savePlan==null)return;
        if(recipes!=null)recipes.refresh();
        if(mixedConfirmation!=null&&!choiceConfirmationStamp.equals(choiceStamp()))closeChoices();
        if(pendingTalent!=null&&RpgClient.talentResult.has("request")&&pendingTalent.toString().equals(RpgClient.talentResult.get("request").getAsString()))pendingTalent=null;
        if(assistant!=null){if(RpgClient.state.has("combat")&&RpgClient.state.get("combat").getAsBoolean())assistant.finish();else assistant.refreshProfile();}
        if(!observedActiveHeart.equals(activeHeart())){
            observedActiveHeart=activeHeart();var mounted=RpgClient.LIBRARY.get(observedActiveHeart);
            if(mounted!=null&&mounted.kungfu.heart()){page=new Jx3MartialCatalog.Page(mounted.ui.schoolId,false);heartId=mounted.kungfu.mountId;scroll=0;talentPage=0;closeChoices();heartMenu=null;refreshControls();return;}
        }
        String nextPage=page.toString()+"|"+heartId+"|"+pageHeart(),nextStamp=planStamp();
        if(!nextPage.equals(observedPage)){
            observedPage=nextPage;observedPlanStamp=nextStamp;previewPlan(pageCurrentPlan());
        }else if(!nextStamp.equals(observedPlanStamp)){
            observedPlanStamp=nextStamp;previewPlan(selectedPlan);
        }
        var response=RpgClient.talentPlanView;
        if(previewRequest!=null&&response.has("request")&&previewRequest.toString().equals(response.get("request").getAsString())){
            if(pageHeart().equals(response.get("heart").getAsString())&&selectedPlan==response.get("number").getAsInt())planView=response;
            previewRequest=null;
        }
        if(pendingPlan!=null&&RpgClient.talentResult.has("request")&&pendingPlan.toString().equals(RpgClient.talentResult.get("request").getAsString()))pendingPlan=null;
        savePlan.active=RpgClient.connected()&&pendingPlan==null&&planView!=null&&planFailure().isEmpty();
        savePlan.visible=!talentGroups().isEmpty()&&plansAvailable();
        assistantButton.active=RpgClient.connected()&&Jx3UiSkin.layout("skill_assistant")!=null;
        guideButton.active=RpgClient.connected()&&Jx3UiSkin.layout("skill_guide")!=null&&Jx3UiSkin.skillGuide()!=null;
        if(guide!=null)guide.refresh();
        if(activateHeart!=null){var heart=heartDefinition(heartId);activateHeart.visible=heart!=null&&!heart.id.equals(activeHeart());activateHeart.active=heart!=null&&heartFailure(heart).isEmpty()&&RpgClient.connected();}
    }
    private void closeGuide(){guide=null;init(minecraft,minecraft.getWindow().getGuiScaledWidth(),minecraft.getWindow().getGuiScaledHeight());}
    private void openGuide(){
        if(guide!=null){guide.refresh();return;}
        closeChoices();heartMenu=null;Jx3Tooltip.dismiss();
        guide=new Jx3SkillGuidePanel(width,height,left+px(source().width()),top,this::closeGuide);
        init(minecraft,minecraft.getWindow().getGuiScaledWidth(),minecraft.getWindow().getGuiScaledHeight());
    }
    private void openAssistant(){
        if(assistant!=null)return;
        if(RpgClient.state.has("combat")&&RpgClient.state.get("combat").getAsBoolean()){
            RpgClient.notify(Jx3UiSkin.originalText("STR_MOBILE_SKILL_GRAND_ERROR","战斗中不能配置武学助手"),false);return;
        }
        closeChoices();heartMenu=null;Jx3Tooltip.dismiss();
        assistant=new Jx3SkillAssistantPanel(width,height,()->{assistant=null;init(minecraft,minecraft.getWindow().getGuiScaledWidth(),minecraft.getWindow().getGuiScaledHeight());});
        init(minecraft,minecraft.getWindow().getGuiScaledWidth(),minecraft.getWindow().getGuiScaledHeight());
    }
    private String choiceStamp(){return activeHeart()+"|"+currentPlan()+"|"+RpgClient.state.get("talentSelections")+"|"+RpgClient.state.get("cultivation")+"|"+RpgClient.libraryChanges;}
    private TalentRecommendation choiceRequest(List<String> ids,long cost){
        var versions=new LinkedHashMap<String,Integer>();versions.put(activeHeart(),RpgClient.REVISIONS.getOrDefault(activeHeart(),0));ids.forEach(id->versions.put(id,RpgClient.REVISIONS.getOrDefault(id,0)));
        return new TalentRecommendation(UUID.randomUUID(),activeHeart(),currentPlan(),TalentRecommendation.fingerprint(selectionMap(RpgClient.state.getAsJsonObject("talentSelections"))),cost,ids,versions,false);
    }
    private void submitChoice(TalentRecommendation request){
        closeChoices();pendingTalent=request.requestId();
        RpgNetwork.CHANNEL.sendToServer(new TalentRecommendation(request.requestId(),request.heart(),request.plan(),request.selections(),request.cost(),request.chosen(),request.revisions(),PlayerCastSettings.get().autoReplaceTalents));
    }
    private void learn(SkillDefinition skill,boolean select){
        if(!RpgClient.connected())return;
        String reason=failure(skill,select?"selectFailure":"talentLearnFailure");
        if(!reason.isEmpty()){RpgClient.notify(reason,false);return;}
        if(skill.ui.originalSkillId>0&&skill.growth.talentChoices==1&&!skill.growth.talentGroup.isEmpty()){
            if(pendingTalent!=null||select&&selectedTalent(skill))return;
            var prices=SkillBookScreen.learning(skill);long cost=prices.get(select?"selectCost":"learnTotalCost").getAsLong();var request=choiceRequest(List.of(skill.id),cost);
            String message=Jx3UiSkin.originalText(cost>0?"NEW_SKILL_SELECT_TALENT":"NEW_SKILL_SELECT_TALENT_NO_COST","").replace("<D0>",skill.name).replace("<D1>",Long.toString(cost));
            choiceConfirmationStamp=choiceStamp();
            mixedConfirmation=new Jx3MessageDialog(message,Jx3UiSkin.originalText("STR_HOTKEY_SURE","确定"),Jx3UiSkin.originalText("STR_HOTKEY_CANCEL","取消"),width,height,()->submitChoice(request),()->mixedConfirmation=null,
                    new Jx3MessageDialog.CheckOption(Jx3UiSkin.originalText("NEW_SKILL_SELECT_AUTO_REPLACE_TALENT",""),()->PlayerCastSettings.get().autoReplaceTalents,PlayerCastSettings::autoReplaceTalents),new Jx3Layout.Rect(left,top,px(source().width()),px(source().height())));
            Jx3Tooltip.dismiss();return;
        }
        if(RpgClient.connected())RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.Learn(skill.id,select));
    }
    private void closeChoices(){mixedConfirmation=null;mixedPopup=false;mixedSubmit=null;mixedDraft.clear();choiceKey="";choices=List.of();choiceBounds=null;choiceScroll=0;}

    private String pageName(Jx3MartialCatalog.Page value){return value.monster()?"百战":catalog().school(value.schoolId());}
    private String heartName(int id){var heart=catalog().heart(id);return heart==null?"心法 "+id:heart.name;}
    private static String activeHeart(){var state=RpgClient.state.getAsJsonObject("kungfu");return state==null?"":state.get("active").getAsString();}
    private SkillDefinition heartDefinition(int id){
        var found=RpgClient.LIBRARY.values().stream().filter(s->s.kungfu.heart()&&s.kungfu.mountId==id&&s.ui.schoolId==page.schoolId()&&!page.monster()).toList();
        return found.size()==1?found.get(0):null;
    }
    private JsonObject heartState(SkillDefinition heart){
        var state=RpgClient.state.getAsJsonObject("kungfu");var hearts=state==null?null:state.getAsJsonObject("hearts");return heart==null||hearts==null||!hearts.has(heart.id)?new JsonObject():hearts.getAsJsonObject(heart.id);
    }
    private String heartFailure(SkillDefinition heart){var state=heartState(heart);if(state.has("revision")&&state.get("revision").getAsInt()!=RpgClient.REVISIONS.getOrDefault(heart.id,-1))return "心法资料已更新，请重新载入武学";return state.has("failure")?state.get("failure").getAsString():"尚未收到此心法状态";}
    private void activateHeart(int id){
        var heart=heartDefinition(id);var state=heartState(heart);
        if(heart!=null&&RpgClient.connected()&&heartFailure(heart).isEmpty()&&state.has("revision"))RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.ActivateKungfu(heart.id,activeHeart(),RpgClient.REVISIONS.getOrDefault(heart.id,-1)));
    }
    private void selectPage(Jx3MartialCatalog.Page value){
        page=value;heartId=catalog().heartIds(RpgClient.LIBRARY.values(),page).get(0);scroll=0;closeChoices();heartMenu=null;refreshControls();
    }
    private void refreshControls(){
        clearWidgets();control("Btn_Close","",this::onClose);schoolControls();
        savePlan=control("Btn_QiXueChekList",Jx3UiSkin.originalText("STR_MOUNT_KUNGFU","启用"),this::enablePlan);
        assistantButton=control("Btn_SkillGrand",Jx3UiSkin.originalText("STR_SERVER_3","武学助手"),this::openAssistant);
        guideButton=control("Btn_skillGuild",Jx3UiSkin.originalText("STR_SKILL_WUXUEZHIDAO","武学指导"),this::openGuide);tick();
    }
    private void schoolControls(){
        var pages=catalog().pages(RpgClient.LIBRARY.values());
        var origin=source().rectangle("Wnd_SchoolList",0,0);
        int step=source().number("Wnd_SchoolTitleMod","Width",124),limit=Math.max(1,source().number("WndContainer_KungfuList","Left",723)/step);
        pageStart=Math.max(0,Math.min(pageStart,Math.max(0,pages.size()-limit)));
        for(int i=pageStart;i<Math.min(pages.size(),pageStart+limit);i++){
            var value=pages.get(i);
            addRenderableWidget(new Jx3OriginalButton(left+px(origin.x()+(i-pageStart)*step),top+px(origin.y()),px(step),px(32),
                    "skills/checkbox_schooltitlemod",pageName(value),18,()->selectPage(value)).selected(()->page.equals(value)));
        }
        var selector=position("Wnd_KungfuMod");
        addRenderableWidget(new Button(selector.x(),selector.y(),position("Btn_Start_Kungfu").x()-selector.x(),selector.height(),Component.literal(heartName(heartId)),ignored->{
            heartChoices=catalog().heartIds(RpgClient.LIBRARY.values(),page);
            heartMenu=new HeartMenu();
        },n->n.get()){
            @Override protected void renderWidget(GuiGraphics g,int mx,int my,float dt){
                var definition=heartDefinition(heartId);image(g,definition!=null&&definition.id.equals(activeHeart())?"Image_BgFilter_Normal":"Image_BgFilter");image(g,"Btn_Selector");
                var heart=catalog().heart(heartId);String role=heart==null?null:Jx3UiSkin.roleSprite(catalog().school(heart.schoolId),"");
                var icon=position("Image_KungfuMod");
                if(heart!=null&&Jx3UiSkin.has("icon/"+heart.iconId))Jx3UiSkin.draw(g,"icon/"+heart.iconId,icon.x(),icon.y(),icon.width(),icon.height());
                else if(role!=null)Jx3UiSkin.draw(g,role,icon.x(),icon.y(),icon.width(),icon.height());
                if(definition!=null&&rank(definition)<1)Jx3UiSkin.draw(g,"skills/image_kf_lock",icon.x(),icon.y(),icon.width(),icon.height());
                templateText(g,"Text_KungfuNameMod","NewSkillPanel",0,0,heartName(heartId),0xFFE4DEC9);
            }
        });
        activateHeart=control("Btn_Start_Kungfu","启用",()->activateHeart(heartId));
    }

    private final class HeartMenu {
        final int rowHeight=px(source().number("Wnd_MobileKf","Height",36));
        final int padding=px(source().number("WndContainer_MobileSelect","FlexPaddingTop",4));
        final Jx3Layout.Rect bounds;
        final int visible;
        int first;
        HeartMenu(){
            var r=position("WndContainer_MobileSelect");int w=px(source().number("Wnd_MobileKf","Width",222));
            visible=Math.max(1,Math.min(heartChoices.size(),(height-Math.min(r.y(),height-rowHeight)-padding-px(5))/Math.max(1,rowHeight)));
            int h=visible*rowHeight+padding+px(5);bounds=new Jx3Layout.Rect(Math.max(0,Math.min(width-w,r.x())),Math.max(0,Math.min(height-h,r.y())),w,h);
            first=Math.max(0,Math.min(heartChoices.indexOf(heartId),heartChoices.size()-visible));
        }
        Jx3Layout.Rect row(int index){return new Jx3Layout.Rect(bounds.x(),bounds.y()+padding+(index-first)*rowHeight,bounds.width(),rowHeight);}
        Jx3Layout.Rect part(String section,int index){var r=original(section,"Wnd_MobileKf");var row=row(index);return new Jx3Layout.Rect(row.x()+px(r.x()),row.y()+px(r.y()),px(r.width()),px(r.height()));}
        int itemAt(double x,double y){if(!contains(bounds,x,y))return -1;int row=(int)((y-bounds.y()-padding)/Math.max(1,rowHeight));return y<bounds.y()+padding||row<0||row>=visible?-1:first+row;}
        void render(GuiGraphics g,int mx,int my){
            g.pose().pushPose();g.pose().translate(0,0,500);
            // Common.UITex frame33 center RGB(21,26,31); keep underlying widget text out of the list.
            g.fill(bounds.x(),bounds.y(),bounds.x()+bounds.width(),bounds.y()+bounds.height(),0xFF151A1F);
            Jx3UiSkin.draw(g,"skills/image_bg",bounds.x(),bounds.y(),bounds.width(),bounds.height());
            for(int i=first;i<first+visible;i++){
                int id=heartChoices.get(i);var row=row(i);var definition=heartDefinition(id);
                if(id==heartId||contains(row,mx,my))Jx3UiSkin.draw(g,"popup/image_over",row.x(),row.y(),row.width(),row.height());
                var icon=part("Image_KungfuMod_1",i);var heart=catalog().heart(id);String sprite=heart!=null&&Jx3UiSkin.has("icon/"+heart.iconId)?"icon/"+heart.iconId:Jx3UiSkin.roleSprite(catalog().school(page.schoolId()),"");
                if(sprite!=null)Jx3UiSkin.draw(g,sprite,icon.x(),icon.y(),icon.width(),icon.height());
                if(definition!=null&&rank(definition)<1)Jx3UiSkin.draw(g,"skills/image_kf_lock",icon.x(),icon.y(),icon.width(),icon.height());
                var label=part("Text_KFTitle",i);Jx3OriginalText.drawBox(g,source(),"Text_KFTitle",heartName(id),label.x(),label.y(),label.width(),label.height(),0xFFE4DEC9);
                if(definition!=null&&!definition.id.equals(activeHeart())){
                    var button=part("Btn_Start_Kungfu_Mod",i);String failure=heartFailure(definition);
                    Jx3UiSkin.drawState(g,"skills/btn_start_kungfu_mod",!failure.isEmpty()?"disabled":contains(button,mx,my)?"hover":"normal",button.x(),button.y(),button.width(),button.height());
                    var text=part("Text_Start_Kungfu_2",i);
                    Jx3OriginalText.drawBox(g,source(),"Text_Start_Kungfu_2","启用",text.x(),text.y(),text.width(),text.height(),failure.isEmpty()?0xFFE4DEC9:0xFF979A93);
                    if(contains(button,mx,my)&&!failure.isEmpty())Jx3Tooltip.skill(g,font,List.of(Component.literal(failure)),mx,my,"kungfu:"+definition.id);
                }
            }
            g.pose().popPose();
        }
    }

    private List<Row> rows(){
        var grouped=new LinkedHashMap<String,List<SkillDefinition>>();
        var heart=catalog().heart(heartId);
        RpgClient.LIBRARY.values().stream().filter(this::belongs).filter(s->!s.kungfu.heart()&&s.growth.talentGroup.isEmpty())
                .sorted(Comparator.comparingInt((SkillDefinition s)->heart!=null&&heart.groups.contains(s.ui.kungfuId)?heart.groups.indexOf(s.ui.kungfuId):99)
                        .thenComparing(s->s.category).thenComparingInt(s->s.ui.order).thenComparing(s->s.name))
                .forEach(s->grouped.computeIfAbsent(s.ui.kungfuId>0?Integer.toString(s.ui.kungfuId):s.category,k->new ArrayList<>()).add(s));
        var result=new ArrayList<Row>();
        grouped.forEach((name,list)->{
            var first=list.get(0);boolean sectioned=heart!=null&&heart.sectioned&&first.ui.kungfuId>0;
            int background=heart!=null&&heart.groups.contains(first.ui.kungfuId)?heart.groups.indexOf(first.ui.kungfuId):result.size()%4;
            var head=sectioned?list.stream().filter(s->s.ui.section==0).toList():list;
            var mid=sectioned?list.stream().filter(s->s.ui.section==1).toList():List.<SkillDefinition>of();
            int count=sectioned?5:10,rows=Math.max((head.size()+count-1)/count,(mid.size()+4)/5);
            for(int i=0;i<rows;i++)result.add(new Row(catalog().group(first),background,sectioned,
                    head.subList(Math.min(i*count,head.size()),Math.min((i+1)*count,head.size())),
                    mid.subList(Math.min(i*5,mid.size()),Math.min((i+1)*5,mid.size()))));
        });
        return result;
    }
    private List<List<SkillDefinition>> talentGroups(){
        var groups=new LinkedHashMap<String,List<SkillDefinition>>();
        RpgClient.LIBRARY.values().stream().filter(this::belongs).filter(s->!s.growth.talentGroup.isEmpty())
                .sorted(Comparator.comparingInt((SkillDefinition s)->s.growth.talentTier).thenComparingInt(s->s.ui.order).thenComparing(s->s.growth.talentGroup).thenComparing(s->s.name))
                .forEach(s->groups.computeIfAbsent(s.growth.talentKey(),k->new ArrayList<>()).add(s));
        return new ArrayList<>(groups.values());
    }

    private void image(GuiGraphics g,String section,int x,int y,int w,int h){
        g.setColor(1,1,1,source().number(section,"Alpha",255)/255f);
        Jx3UiSkin.draw(g,"skills/"+section.toLowerCase(Locale.ROOT),x,y,w,h);g.setColor(1,1,1,1);
    }
    private void image(GuiGraphics g,String section){var r=position(section);image(g,section,r.x(),r.y(),r.width(),r.height());}
    private void templateImage(GuiGraphics g,String section,String ancestor,int x,int y){var r=translated(original(section,ancestor),x,y);image(g,section,r.x(),r.y(),r.width(),r.height());}
    private int talentColorImage(GuiGraphics g,String section,String ancestor,int x,int y,int color){
        int frame=Jx3TalentAppearance.frame(color);if(frame<0)return -1;
        var r=translated(original(section,ancestor),x,y);
        return Jx3UiSkin.draw(g,"skills/talent_color_"+color,r.x(),r.y(),r.width(),r.height())?frame:-1;
    }
    private int coreColor(){
        int color=0;
        for(var group:talentGroups())for(var skill:group)
            if(skill.ui.talentKind==SkillUi.TalentKind.CORE&&rank(skill)>0&&selectedTalent(skill))color=skill.ui.talentColor;
        return color;
    }
    private int characterLevel(){var stats=RpgClient.state.getAsJsonObject("stats");return stats==null?1:stats.get("level").getAsInt();}
    private void templateText(GuiGraphics g,String section,String ancestor,int x,int y,String text,int color){
        var r=translated(original(section,ancestor),x,y);
        if(section.equals("Text_SkillName")||section.equals("Text_SkillName_Qixue"))
            Jx3OriginalText.drawEllipsizedBox(g,source(),section,text,r.x(),r.y(),r.width(),r.height(),color);
        else Jx3OriginalText.drawBox(g,source(),section,text,r.x(),r.y(),r.width(),r.height(),color);
    }

    private void cultivation(GuiGraphics g) {
        cultivationPaint=null;
        if(page.monster()||!RpgClient.state.has("cultivation"))return;
        long current=RpgClient.state.get("cultivation").getAsLong();
        long maximum=com.ultimate_kevin.mirror_moon_engine.rpg.model.RpgRules.MAX_CULTIVATION;
        double percentage=current/(double)maximum;
        var background=cultivationRect("Image_BgBar");
        Jx3OriginalImage.draw(g,"skills/image_bgbar",source().number("Image_BgBar","ImageType",11),
                source().number("Image_BgBar","Alpha",255),background.x(),background.y(),background.width(),background.height(),(float)scale);
        var bar=cultivationRect("Image_BarProgress");
        Jx3OriginalImage.percentage(g,"skills/image_barprogress",source().number("Image_BarProgress","Alpha",255),
                bar.x(),bar.y(),bar.width(),bar.height(),percentage);
        String text=current+"/"+maximum;
        cultivationText(g,"Text_Xiuwei",Jx3UiSkin.originalText("STR_SKILL_XIUWEI","修为"));
        var number=cultivationRect("Text_XiuweiNumber");var label=cultivationRect("Text_Xiuwei");
        float advance=Jx3UiSkin.font(source().number("Text_XiuweiNumber","FontScheme",18)).getSplitter().stringWidth(text);
        // The custom backend permits longer values than the original placeholder. Use the
        // unused right side of the same original bar before entering the reserved label box.
        float labelRight=label.x()+label.width();
        float right=Math.min(bar.x()+bar.width(),Math.max(number.x()+number.width(),labelRight+advance));
        number=new CultivationRect(number.x(),number.y(),right-number.x(),number.height());
        Jx3OriginalText.drawBox(g,source(),"Text_XiuweiNumber",text,number.x(),number.y(),number.width(),number.height(),0xFFE4DBC1);
        cultivationPaint=new CultivationPaint(current,maximum,percentage,text,bar,number,labelRight,advance);
    }

    private CultivationRect cultivationRect(String section){
        var r=source().rectangle(section,0,0);
        return new CultivationRect((float)(left+r.x()*scale),(float)(top+r.y()*scale),
                (float)(r.width()*scale),(float)(r.height()*scale));
    }
    private void cultivationText(GuiGraphics g,String section,String text){
        var r=cultivationRect(section);
        Jx3OriginalText.drawBox(g,source(),section,text,r.x(),r.y(),r.width(),r.height(),0xFFE4DBC1);
    }
    CultivationRect cultivationTipHit(){return cultivationRect("Handle_XiuweiTip");}

    private int viewportBottom(){return position("Page_Qixue").y()-px(12);}
    private void background(GuiGraphics g,int slot,Jx3Layout.Rect bounds){
        var heart=catalog().heart(heartId);
        if(heart==null||slot<0||slot>=heart.backgrounds.size())return;
        var sprite=heart.backgrounds.get(slot);
        if(!sprite.isEmpty()){g.setColor(1,1,1,heart.alpha/255f);Jx3UiSkin.draw(g,sprite,bounds.x(),bounds.y(),bounds.width(),bounds.height());g.setColor(1,1,1,1);}
    }
    private void catalog(GuiGraphics g,int mx,int my){
        var origin=source().rectangle("Handle_SkillList",0,0);int rowHeight=source().number("Handle_Kungfu","Height",92);
        var viewport=position("Handle_SkillList");int bottom=viewportBottom();
        int available=Math.max(1,bottom-viewport.y());int visible=Math.max(1,(int)Math.ceil(available/(double)px(rowHeight)));
        var rows=rows();scroll=Math.max(0,Math.min(scroll,Math.max(0,rows.size()-visible+1)));
        Jx3GuiGraphics.localScissor(g,viewport.x(),viewport.y(),viewport.x()+viewport.width(),bottom);
        for(int row=scroll;row<Math.min(rows.size(),scroll+visible);row++){
            var entry=rows.get(row);int x=origin.x(),y=origin.y()+(row-scroll)*rowHeight;
            background(g,entry.background(),translated(original("Image_BGKungfu","Handle_Kungfu"),x,y));
            templateImage(g,"Image_KungfuName","Handle_Kungfu",x,y);
            templateText(g,"Text_KungFuName","Handle_Kungfu",x,y,entry.name(),0xFFD7D4C1);
            for(int side=0;side<(entry.sectioned()?2:1);side++){
              var list=side==0?entry.head():entry.mid();var originPart=original(entry.sectioned()?(side==0?"Handle_Kungfu_Head":"Handle_Kungfu_Mid"):"Handle_Kungfu_All","Handle_Kungfu");
              for(int column=0;column<list.size();column++){
                var s=list.get(column);int sx=x+originPart.x()+column*source().number("Handle_SkillMod","Width",89),sy=y+originPart.y();
                templateImage(g,"Image_SkillModBg2","Handle_SkillMod",sx,sy);
                var icon=translated(original("Box_SkillIcon","Handle_SkillMod"),sx,sy);SkillIcons.draw(g,s,icon.x(),icon.y(),icon.width());
                if(rank(s)<1)g.fill(icon.x(),icon.y(),icon.x()+icon.width(),icon.y()+icon.height(),0xA0000000);
                templateText(g,"Text_SkillName","Handle_SkillMod",sx,sy,s.name,0xFFDEDACA);
                templateText(g,"Text_SkillLevel","Handle_SkillMod",sx,sy,rank(s)>0?rank(s)+"重":"",0xFFEEE7CB);
                Jx3Layout.Rect add=null;
                if(canLearn(s)){templateImage(g,"Image_AddPonit","Handle_SkillMod",sx,sy);add=translated(original("Image_AddPonit","Handle_SkillMod"),sx,sy);}
                if(icon.y()+icon.height()<=bottom)hits.add(new Hit(s,icon,false,false,add));
                if(!s.recipes.isEmpty()&&icon.y()>=viewport.y()&&icon.y()+icon.height()<=bottom){templateImage(g,"Image_ChangeMiji","Handle_SkillMod",sx,sy);recipeHits.put(s.id,translated(original("Image_ChangeMiji","Handle_SkillMod"),sx,sy));}
              }
            }
        }
        g.disableScissor();
    }

    private void talents(GuiGraphics g,int mx,int my){
        if(talentGroups().isEmpty())return;
        background(g,4,position("Image_BGQixue"));
        image(g,"Image_QixueName");
        templateText(g,"Text_QiXueName_22","NewSkillPanel",0,0,"奇穴",0xFFE4DECC);
        var pages=com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3TalentLayout.pages(talentGroups());
        talentPage=Math.max(0,Math.min(talentPage,pages.size()-1));var page=pages.get(talentPage);
        if(page.modern()){image(g,"Image_BGTaoLu");image(g,"Image_QixueMix");}
        int currentCoreColor=coreColor();
        for(var cell:page.cells()){
            var group=cell.group().skills();var selected=selectedMixed(cell.group().key());
            var skill=cell.mixedIndex()<0?group.stream().filter(v->selectedTalent(v)&&rank(v)>0).findFirst().orElse(group.get(0)):
                    cell.mixedIndex()<selected.size()?RpgClient.LIBRARY.getOrDefault(selected.get(cell.mixedIndex()),group.get(0)):group.get(0);
            boolean empty=cell.mixedIndex()>=0?cell.mixedIndex()>=selected.size():group.stream().noneMatch(s->rank(s)>0&&selectedTalent(s));
            int minimum=group.stream().mapToInt(s->s.growth.minimumLevel).min().orElse(1);
            boolean levelLocked=characterLevel()<minimum;
            var origin=source().rectangle(cell.container(),0,0);
            int x=origin.x()+cell.column()*source().number("Handle_QixueMod","Width",88),y=origin.y();
            int frame=talentColorImage(g,"Image_TaoLuBg_L","Handle_QixueMod",x,y,
                    Jx3TalentAppearance.displayedColor(skill,currentCoreColor,!empty));
            var icon=translated(original("Box_SkillIcon_Qixue","Handle_QixueMod"),x,y);
            if(empty)templateImage(g,levelLocked?"Image_NotOpen_Qixue":"Image_Open_Qixue","Handle_QixueMod",x,y);
            else SkillIcons.draw(g,skill,icon.x(),icon.y(),icon.width());
            if(!empty&&(rank(skill)<1||!active(skill)))templateImage(g,"Image_NotCurrentPlane_L","Handle_QixueMod",x,y);
            if(contains(icon,mx,my))templateImage(g,"Image_Hover_L","Handle_QixueMod",x,y);
            String label=empty?(skill.growth.talentLabel.isEmpty()?"未选择":skill.growth.talentLabel):skill.name;
            templateText(g,"Text_SkillName_Qixue","Handle_QixueMod",x,y,label,0xFFE4DECC);
            if(empty&&levelLocked)templateText(g,"Text_Qixue_NextLevel","Handle_QixueMod",x,y,minimum+"级开启",0xFFE4DECC);
            talentPaints.put(cell.group().key(),new TalentPaint(frame,empty,levelLocked,false));
            hits.add(new Hit(skill,icon,true,false,null));
        }
        if(pages.size()>1){var r=position("Page_Qixue");g.drawString(font,"奇穴 "+(talentPage+1)+"/"+pages.size()+" · 滚轮切换",r.x()+px(680),r.y()+px(6),0xFFE0D9BF,false);}
        if(plansAvailable())templateText(g,"Text_QixueCLTitle","NewSkillPanel",0,0,"方案",0xFFD6D2BD);
        var origin=source().rectangle("Handle_QixueCheckList",0,0);
        // The original Lua repeats Handle_CT1 horizontally for the preset numbers.
        int start=origin.x()+source().number("Wnd_QixueCLTitle","Width",70);
        for(int i=1;i<=5;i++){
            int x=start+(i-1)*source().number("Handle_CT1","Width",25),y=origin.y();
            var hit=translated(original("Image_CL1Normal","Handle_CT1"),x,y);
            templateImage(g,!plansAvailable()?"Image_CL1Disable":selectedPlan==i?"Image_CL1Down":contains(hit,mx,my)?"Image_CL1Over":"Image_CL1Normal","Handle_CT1",x,y);
            templateText(g,"Text_New_0","Handle_CT1",x,y,Integer.toString(i),0xFFE7E1CC);
            if(pageCurrentPlan()==i)templateImage(g,"Image_CL1Current","Handle_CT1",x,y);
        }
    }

    private Jx3Layout.Rect planHit(int i){
        var origin=source().rectangle("Handle_QixueCheckList",0,0);
        int x=origin.x()+source().number("Wnd_QixueCLTitle","Width",70)+(i-1)*source().number("Handle_CT1","Width",25);
        return translated(original("Image_CL1Normal","Handle_CT1"),x,origin.y());
    }

    private List<String> selectedMixed(String key){
        var values=displayedSelections();
        var selected=new ArrayList<String>();
        if(values.containsKey(key))selected.add(values.get(key));
        for(int i=0;i<3;i++)if(values.containsKey(key+"#"+i)){String id=values.get(key+"#"+i);if(!selected.contains(id))selected.add(id);}
        return selected;
    }
    private void openChoices(SkillDefinition skill){
        if(!editingPlan()){RpgClient.notify("请先启用此武学方案",false);return;}
        choices=talentGroups().stream().filter(list->list.get(0).growth.talentKey().equals(skill.growth.talentKey())).findFirst().orElse(List.of());
        choiceKey=skill.growth.talentKey();choiceScroll=0;mixedPopup=skill.growth.talentChoices==3;mixedSubmit=null;
        if(mixedPopup){
            mixedExpected=List.copyOf(selectedMixed(choiceKey));mixedDraft.clear();mixedDraft.addAll(mixedExpected);
            var r=position("Wnd_QiXue_Mix");choiceBounds=new Jx3Layout.Rect(Math.max(0,Math.min(width-r.width(),r.x())),Math.max(0,Math.min(height-r.height(),r.y())),r.width(),r.height());
            choiceVisible=12;return;
        }
        var hit=hits.stream().filter(h->h.talent()&&h.skill().growth.talentKey().equals(choiceKey)).findFirst().orElse(null);
        int w=px(source().number("Wnd_QiXue","Width",88));
        choiceVisible=Math.max(1,Math.min(choices.size(),(height-px(70))/Math.max(1,px(92))));
        int h=px(choiceVisible*92+28),x=hit==null?left+px(60):hit.rect().x()-px(20),y=hit==null?top+px(33):hit.rect().y()-h-px(6);
        choiceBounds=new Jx3Layout.Rect(Math.max(0,Math.min(width-w,x)),Math.max(0,Math.min(height-h,y)),w,h);
    }

    private void choicePopup(GuiGraphics g,int mx,int my){
        if(choiceBounds==null)return;
        if(mixedPopup){mixedChoicePopup(g,mx,my);return;}
        var bounds=choiceBounds;
        g.pose().pushPose();g.pose().translate(0,0,400);
        image(g,"Image_Gather_BG",bounds.x(),bounds.y(),bounds.width(),bounds.height());
        int count=Math.min(choiceVisible,choices.size()),rowHeight=source().number("Wnd_QiXueMod","Height",92);
        choiceScroll=Math.max(0,Math.min(choiceScroll,Math.max(0,choices.size()-count)));
        int currentCoreColor=coreColor();
        for(int i=0;i<count;i++){
            var s=choices.get(choiceScroll+i);
            int x=(int)Math.round((bounds.x()-left)/scale)+source().number("Wnd_QiXueList","Left",3);
            int y=(int)Math.round((bounds.y()-top)/scale)+source().number("Wnd_QiXueList","Top",14)+i*rowHeight;
            int frame=talentColorImage(g,"Image_TaoLuBg","Wnd_QiXueMod",x,y,s.ui.talentColor);
            if(rank(s)>0&&selectedTalent(s)){
                var selected=translated(original("Image_Pre","Wnd_QiXueMod"),x,y);
                Jx3UiSkin.draw(g,"skills/image_pre",selected.x(),selected.y(),selected.width(),selected.height());
            }
            var icon=translated(original("Box_GatherIcon","Wnd_QiXueMod"),x,y);SkillIcons.draw(g,s,icon.x(),icon.y(),icon.width());
            boolean colorLocked=!Jx3TalentAppearance.matchingCore(s,currentCoreColor);
            boolean levelLocked=characterLevel()<s.growth.minimumLevel;
            if(colorLocked||rank(s)<1&&!canLearn(s))templateImage(g,"Image_lock_Taolu","Wnd_QiXueMod",x,y);
            if(contains(icon,mx,my))templateImage(g,"Image_Hover","Wnd_QiXueMod",x,y);
            templateText(g,"Text_GatherName","Wnd_QiXueMod",x,y,s.name,0xFFE3DCCB);
            talentPaints.put("choice:"+s.id,new TalentPaint(frame,false,levelLocked,colorLocked));
            hits.add(new Hit(s,icon,true,true,null));
        }
        g.pose().popPose();
    }

    private void mixedChoicePopup(GuiGraphics g,int mx,int my){
        int x=(int)Math.round((choiceBounds.x()-left)/scale),y=(int)Math.round((choiceBounds.y()-top)/scale);
        g.pose().pushPose();g.pose().translate(0,0,400);
        templateImage(g,"Image_Gather_BG_Mix","Wnd_QiXue_Mix",x,y);
        var header=translated(original("Handle_Tip","Wnd_QiXue_Mix"),x,y);
        Jx3OriginalText.drawBox(g,source(),"Text_Changged_Numb","已选择 "+mixedDraft.size()+"/3",header.x(),header.y(),header.width(),header.height(),0xFFE9E2CD);
        int rows=Math.max(1,(choiceVisible+2)/3);choiceScroll=Math.max(0,Math.min(choiceScroll,Math.max(0,(choices.size()+2)/3-rows)));
        for(int i=0;i<Math.min(choiceVisible,choices.size()-choiceScroll*3);i++){
            var skill=choices.get(choiceScroll*3+i);int cx=x+14+(i%3)*78,cy=y+42+(i/3)*source().number("Wnd_QiXueMod","Height",92);
            int frame=talentColorImage(g,"Image_TaoLuBg","Wnd_QiXueMod",cx,cy,skill.ui.talentColor);
            var icon=translated(original("Box_GatherIcon","Wnd_QiXueMod"),cx,cy);SkillIcons.draw(g,skill,icon.x(),icon.y(),icon.width());
            if(mixedDraft.contains(skill.id)){var r=translated(original("Image_Pre","Wnd_QiXueMod"),cx,cy);Jx3UiSkin.draw(g,"skills/image_pre",r.x(),r.y(),r.width(),r.height());}
            if(rank(skill)<1&&!canLearn(skill))templateImage(g,"Image_lock_Taolu","Wnd_QiXueMod",cx,cy);
            if(mixedDraft.contains(skill.id)||contains(icon,mx,my))templateImage(g,"Image_Hover","Wnd_QiXueMod",cx,cy);
            templateText(g,"Text_GatherName","Wnd_QiXueMod",cx,cy,skill.name,0xFFE3DCCB);
            talentPaints.put("choice:"+skill.id,new TalentPaint(frame,false,characterLevel()<skill.growth.minimumLevel,false));
            hits.add(new Hit(skill,icon,true,true,null));
        }
        mixedSubmit=translated(original("Btn_Submit","Wnd_QiXue_Mix"),x,y);
        boolean ready=mixedDraft.size()==3;Jx3UiSkin.drawState(g,"skills/btn_submit",ready?contains(mixedSubmit,mx,my)?"hover":"normal":"disabled",mixedSubmit.x(),mixedSubmit.y(),mixedSubmit.width(),mixedSubmit.height());
        var face=Jx3UiSkin.font(18);g.drawString(face,"确定",mixedSubmit.x()+(mixedSubmit.width()-face.width("确定"))/2,mixedSubmit.y()+(mixedSubmit.height()-Math.round(Jx3UiSkin.fontHeight(18)))/2,ready?0xFFFFFFFF:0xFF919691,false);
        g.pose().popPose();
    }

    @Override protected void renderContents(GuiGraphics g,int mx,int my,float dt){
        hits.clear();talentPaints.clear();recipeHits.clear();
        for(String section:List.of("Image_Bg_960x624","Image_TitleBg_960x624","Image_TextureL_960x624","Image_TextureR_960x624","Image_Line"))image(g,section);
        var ornament=position("Image_Bg_960x624_Ornament");image(g,"Image_Bg_960x624_Ornament",left+px(source().width())-ornament.width(),top+px(source().height())-ornament.height(),ornament.width(),ornament.height());
        templateText(g,"Text_SkillTitle","NewSkillPanel",0,0,"武学",0xFFF0E6CD);
        catalog(g,mx,my);talents(g,mx,my);
        cultivation(g);
        super.renderContents(g,mx,my,dt);choicePopup(g,mx,my);
        if(planConfirmation!=null){planConfirmation.render(g,mx,my,dt);return;}
        if(mixedConfirmation!=null){mixedConfirmation.render(g,mx,my,dt);return;}
        if(heartMenu!=null){heartMenu.render(g,mx,my);return;}
        if(cultivationPaint!=null&&choiceBounds==null&&cultivationTipHit().contains(mx,my)){
            String description=Jx3UiSkin.originalText("STR_XIUWEISHUOMING","");
            if(!description.isEmpty())Jx3Tooltip.skill(g,font,List.of(Component.literal(description)),mx,my,"martial:cultivation");
        }
        if(activateHeart!=null&&activateHeart.visible&&activateHeart.isMouseOver(mx,my)){var heart=heartDefinition(heartId);if(heart!=null&&!heartFailure(heart).isEmpty())Jx3Tooltip.skill(g,font,List.of(Component.literal(heartFailure(heart))),mx,my,"kungfu:"+heart.id);}
        if(savePlan.visible&&savePlan.isMouseOver(mx,my)&&!planFailure().isEmpty())Jx3Tooltip.skill(g,font,List.of(Component.literal(planFailure())),mx,my,"talent:enable");
        if(rows().isEmpty()){var r=position("Handle_SkillList");g.drawString(Jx3UiSkin.font(18),"尚未配置此页的技能",r.x()+px(34),r.y()+px(20),0xFFB5B4A9,false);}
        if(assistant!=null)assistant.render(g,mx,my,dt);
        if(guide!=null)guide.render(g,mx,my,dt);
        if(recipes!=null){recipes.render(g,mx,my,dt);if(recipes!=null&&(recipes.contains(mx,my)||recipes.busy()))return;}
        if(!dragId.isEmpty()){
            if(!Jx3DesktopScreen.owns(this))renderDraggedSkill(g,mx,my);
        }else{
            if(guide!=null&&(guide.contains(mx,my)||guide.busy()))return;
            if(assistant!=null&&(assistant.contains(mx,my)||assistant.busy()))return;
            var hit=hits.stream().filter(h->contains(h.rect(),mx,my)&&(choiceBounds==null||h.choice())).reduce((a,b)->b).orElse(null);
            if(hit!=null)tooltip(g,hit.skill(),mx,my);
        }
    }

    private void tooltip(GuiGraphics g,SkillDefinition skill,int x,int y){
        int r=rank(skill);
        var lines=new ArrayList<Component>();
        ClientSkillRecipes.tooltip(skill,r)
                .forEach(text->lines.add(Component.literal(text)));
        if(!skill.growth.talentGroup.isEmpty())lines.add(Component.literal(active(skill)&&r>0?"当前奇穴":skill.growth.talentChoices==3?"在混选池选择三个奇穴并确定":"同层只能选择一个奇穴"));
        if(!Jx3TalentAppearance.matchingCore(skill,coreColor()))lines.add(Component.literal("颜色与当前核心奇穴不同"));
        String reason=failure(skill,"learnFailure");
        var prices=SkillBookScreen.learning(skill);long total=prices.has("learnTotalCost")?prices.get("learnTotalCost").getAsLong():skill.growth.costFor(r+1);
        if(skill.growth.talentChoices!=3&&!failure(skill,"talentLearnFailure").isEmpty())reason=failure(skill,"talentLearnFailure");
        if(r<skill.growth.maxRank)lines.add(Component.literal(reason.isEmpty()?"可修炼 · 需要修为 "+total:reason));
        if(!skill.growth.talentGroup.isEmpty()&&skill.growth.talentChoices==1&&r>0&&!selectedTalent(skill)){
            String why=failure(skill,"selectFailure");long price=prices.has("selectCost")?prices.get("selectCost").getAsLong():0;
            if(!why.isEmpty())lines.add(Component.literal(why));else if(price>0)lines.add(Component.literal("启用需要修为 "+price));
        }
        Jx3Tooltip.skill(g,font,lines,x,y,skill.id);
    }

    @Override protected boolean clickContents(double x,double y,int button){
        if(recipes!=null&&recipes.click(x,y,button))return true;
        if(planConfirmation!=null){if(!planConfirmation.contains(x,y))return false;planConfirmation.click(x,y,button);return true;}
        if(guide!=null&&guide.confirmation()!=null)return guide.click(x,y,button);
        if(mixedConfirmation!=null){mixedConfirmation.click(x,y,button);return true;}
        if(guide!=null&&guide.click(x,y,button))return true;
        if(assistant!=null&&assistant.click(x,y,button))return true;
        if(heartMenu!=null){
            int row=heartMenu.itemAt(x,y);
            if(button==0&&row>=0){if(contains(heartMenu.part("Btn_Start_Kungfu_Mod",row),x,y)&&heartDefinition(heartChoices.get(row))!=null)activateHeart(heartChoices.get(row));else{heartId=heartChoices.get(row);scroll=0;closeChoices();}}
            heartMenu=null;tick();return true;
        }
        if(choiceBounds!=null){
            var choice=hits.stream().filter(h->h.choice()&&contains(h.rect(),x,y)).findFirst().orElse(null);
            if(mixedPopup&&button==0&&contains(mixedSubmit,x,y)){
                if(mixedDraft.size()==3&&RpgClient.connected()){
                    var request=new RpgNetwork.MixedTalents(choiceKey,mixedExpected,List.copyOf(mixedDraft));
                    long cost;
                    try{cost=Jx3TalentPrices.total(List.copyOf(mixedDraft));}
                    catch(IllegalArgumentException|IllegalStateException invalid){RpgClient.notify(invalid.getMessage(),false);return true;}
                    if(cost>RpgClient.state.get("cultivation").getAsLong()){RpgClient.notify("修为不足以学习并更换混选奇穴",false);return true;}
                    var nativeRequest=activeHeart().isEmpty()?null:choiceRequest(List.copyOf(mixedDraft),cost);
                    String message=Jx3UiSkin.originalText(cost>0?"NEW_MIX_SKILL_SELECT_TALENT":"NEW_MIX_SKILL_SELECT_TALENT_NO_COST","").replace("<D0>",Long.toString(cost));
                    choiceConfirmationStamp=choiceStamp();
                    mixedConfirmation=new Jx3MessageDialog(message,Jx3UiSkin.originalText("STR_HOTKEY_SURE","确定"),Jx3UiSkin.originalText("STR_HOTKEY_CANCEL","取消"),width,height,()->{if(nativeRequest!=null)submitChoice(nativeRequest);else{RpgNetwork.CHANNEL.sendToServer(request);closeChoices();}},()->mixedConfirmation=null,null,new Jx3Layout.Rect(left,top,px(source().width()),px(source().height())));
                }return true;
            }
            if(choice!=null&&button==0&&mixedPopup){String id=choice.skill().id;if(mixedDraft.contains(id))mixedDraft.remove(id);else if(mixedDraft.size()<3&&(rank(choice.skill())>0||canLearn(choice.skill())))mixedDraft.add(id);return true;}
            if(choice!=null&&button==0){selectedId=choice.skill().id;if(rank(choice.skill())<1){if(canLearn(choice.skill()))learn(choice.skill(),false);}else learn(choice.skill(),true);return true;}
            if(!contains(choiceBounds,x,y)){closeChoices();return true;}
            return true;
        }
        if(button==0){
            if(!talentGroups().isEmpty())for(int i=1;i<=5;i++)if(contains(planHit(i),x,y)){if(plansAvailable()&&pendingPlan==null)previewPlan(i);return true;}
            if(super.clickContents(x,y,button))return true;
        }
        if(button==0)for(var entry:recipeHits.entrySet())if(entry.getValue().contains(x,y)){openRecipes(entry.getKey());return true;}
        var hit=hits.stream().filter(h->!h.choice()&&(contains(h.rect(),x,y)||contains(h.learn(),x,y))).findFirst().orElse(null);
        if(hit!=null){
            selectedId=hit.skill().id;tick();
            if(button==1&&!hit.skill().recipes.isEmpty()&&(!hit.talent()||hasShiftDown())){openRecipes(hit.skill().id);return true;}
            if(hit.talent()){if(button==0||button==1)openChoices(hit.skill());return true;}
            if(button==0&&contains(hit.learn(),x,y)){if(canLearn(hit.skill()))learn(hit.skill(),false);return true;}
            if(button==0&&rank(hit.skill())>0&&active(hit.skill())&&minecraft.player.containerMenu.getCarried().isEmpty()){dragId=hit.skill().id;downX=x;downY=y;dragSize=hit.rect().width();dragOffsetX=x-hit.rect().x();dragOffsetY=y-hit.rect().y();}
            return true;
        }
        if(button==0&&x>=left&&x<left+px(source().width()-40)&&y>=top&&y<top+px(33)){draggingWindow=true;dragX=x-left;dragY=y-top;return true;}
        return false;
    }

    @Override protected boolean dragContents(double x,double y,int button,double dx,double dy){
        if(recipes!=null&&recipes.drag(x,y,button))return true;
        if(planConfirmation!=null)return true;
        if(mixedConfirmation!=null)return true;
        if(guide!=null&&guide.drag(x,y,button))return true;
        if(assistant!=null&&assistant.drag(x,y,button))return true;
        if(draggingWindow){
            int nextX=Math.max(0,Math.min(width-px(source().width()),(int)Math.round(x-dragX)));
            int nextY=Math.max(0,Math.min(height-px(source().height()),(int)Math.round(y-dragY)));
            int mx=nextX-left,my=nextY-top;left=nextX;top=nextY;
            for(var c:children())if(c instanceof net.minecraft.client.gui.components.AbstractWidget b){b.setX(b.getX()+mx);b.setY(b.getY()+my);}
            if(guide!=null)guide.resize(width,height,left+px(source().width()),top);
            return true;
        }
        return !dragId.isEmpty()||super.dragContents(x,y,button,dx,dy);
    }
    @Override protected boolean releaseContents(double x,double y,int button){
        if(recipes!=null&&recipes.release(x,y,button))return true;
        if(planConfirmation!=null){planConfirmation.release(x,y,button);return true;}
        if(mixedConfirmation!=null){mixedConfirmation.release(x,y,button);return true;}
        if(guide!=null&&guide.release(x,y,button))return true;
        if(draggingWindow){draggingWindow=false;return true;}
        if(!dragId.isEmpty()){
            if(assistant!=null&&Math.hypot(x-downX,y-downY)>3&&assistant.drop(dragId,x,y)){dragId="";return true;}
            int slot=Jx3Hud.slotAtDesign(HudSettings.get(),x,y,width,height);
            if(slot>=0&&Math.hypot(x-downX,y-downY)>3&&RpgClient.connected()){if(Jx3ActionBars.acceptsDrop(slot,hasShiftDown()))RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.Equip(slot,dragId));else RpgClient.notify("快捷栏已锁定，按住 Shift 可更改已有快捷项",false);}
            dragId="";return true;
        }
        if(assistant!=null&&assistant.release(x,y,button))return true;
        return super.releaseContents(x,y,button);
    }
    @Override protected boolean scrollContents(double x,double y,double amount){
        if(recipes!=null&&recipes.scroll(x,y,amount))return true;
        if(planConfirmation!=null)return true;
        if(mixedConfirmation!=null)return true;
        if(guide!=null&&guide.scroll(x,y,amount))return true;
        if(assistant!=null&&(assistant.contains(x,y)||assistant.busy()))return true;
        if(heartMenu!=null){heartMenu.first=Math.max(0,Math.min(heartChoices.size()-heartMenu.visible,heartMenu.first+(amount<0?1:-1)));return true;}
        if(contains(position("Wnd_SchoolList"),x,y)){pageStart+=amount<0?1:-1;refreshControls();return true;}
        if(choiceBounds!=null){if(contains(choiceBounds,x,y))choiceScroll=Math.max(0,Math.min(Math.max(0,mixedPopup?(choices.size()+2)/3-4:choices.size()-choiceVisible),choiceScroll+(amount<0?1:-1)));return true;}
        if(contains(position("Page_Qixue"),x,y)&&talentPageCount()>1){talentPage=Math.floorMod(talentPage+(amount<0?1:-1),talentPageCount());return true;}
        var viewport=position("Handle_SkillList");if(x>=viewport.x()&&x<viewport.x()+viewport.width()&&y>=viewport.y()&&y<viewportBottom()){scroll=Math.max(0,Math.min(Math.max(0,rows().size()-1),scroll+(amount<0?1:-1)));return true;}
        return super.scrollContents(x,y,amount);
    }
    boolean draggingSkill(){return !dragId.isEmpty();}
    void cancelSkillDrag(){dragId="";}
    void renderDraggedSkill(GuiGraphics graphics,double x,double y){
        var skill=RpgClient.LIBRARY.get(dragId);if(skill==null)return;
        graphics.pose().pushPose();graphics.pose().translate(0,0,900);
        SkillIcons.draw(graphics,skill,(int)Math.round(x-dragOffsetX),(int)Math.round(y-dragOffsetY),dragSize);
        graphics.flush();graphics.pose().popPose();
    }
    Jx3Layout.Rect desktopBounds(){return screenRectangle(new Jx3Layout.Rect(left,top,px(source().width()),px(source().height())));}
    boolean desktopModal(){return planConfirmation!=null||mixedConfirmation!=null||heartMenu!=null||choiceBounds!=null||recipes!=null&&recipes.confirmation()!=null||guide!=null&&guide.confirmation()!=null;}
    boolean desktopContains(double x,double y){
        x=viewport.local(x);y=viewport.local(y);
        return planConfirmation!=null||mixedConfirmation!=null||heartMenu!=null||choiceBounds!=null
                ||recipes!=null&&recipes.contains(x,y)||guide!=null&&guide.contains(x,y)||assistant!=null&&assistant.contains(x,y)
                ||x>=left&&x<left+px(source().width())&&y>=top&&y<top+px(source().height());
    }
    @Override public boolean keyPressed(int key,int scan,int mods){
        if(recipes!=null&&recipes.key(key))return true;
        if(planConfirmation!=null&&planConfirmation.key(key))return true;
        if(mixedConfirmation!=null)return mixedConfirmation.key(key);
        if(guide!=null&&guide.key(key))return true;
        if(key==GLFW.GLFW_KEY_ESCAPE&&assistant!=null)return assistant.escape();
        if(key==GLFW.GLFW_KEY_ESCAPE&&heartMenu!=null){heartMenu=null;return true;}
        if(key==GLFW.GLFW_KEY_ESCAPE&&!choiceKey.isEmpty()){closeChoices();return true;}
        if(key==GLFW.GLFW_KEY_P){onClose();return true;}
        return super.keyPressed(key,scan,mods);
    }
    @Override public boolean isPauseScreen(){return false;}
    @Override public void removed(){if(assistant!=null)assistant.save();super.removed();}

    public Jx3Layout.Rect skillHit(String id){return screenRectangle(hits.stream().filter(h->!h.talent()&&h.skill().id.equals(id)).map(Hit::rect).findFirst().orElseThrow());}
    public Jx3Layout.Rect skillLearnHit(String id){return screenRectangle(hits.stream().filter(h->h.skill().id.equals(id)).map(Hit::learn).filter(Objects::nonNull).findFirst().orElseThrow());}
    public Jx3Layout.Rect talentHit(String key){return screenRectangle(hits.stream().filter(h->h.talent()&&!h.choice()&&h.skill().growth.talentKey().equals(key)).map(Hit::rect).findFirst().orElseThrow());}
    public Jx3Layout.Rect choiceHit(String id){return screenRectangle(hits.stream().filter(h->h.choice()&&h.skill().id.equals(id)).map(Hit::rect).findFirst().orElseThrow());}
    Jx3Layout.Rect mixedSubmitHit(){return screenRectangle(mixedSubmit);}
    Jx3Layout.Rect talentAreaHit(){return screenRectangle(position("Page_Qixue"));}
    TalentPaint talentPaint(String key){return talentPaints.get(key);}
    Jx3Layout.Rect mixedConfirmationHit(boolean confirm){return screenRectangle(mixedConfirmation.button(confirm));}
    Jx3MessageDialog planConfirmation(){return planConfirmation;}
    boolean planPreviewReady(){return planView!=null;}
    int previewedPlan(){return selectedPlan;}
    boolean planPending(){return pendingPlan!=null;}
    Jx3Layout.Rect enablePlanHit(){return screenRectangle(position("Btn_QiXueChekList"));}
    int talentPageCount(){return com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3TalentLayout.pages(talentGroups()).size();}
    int draggedIconSize(){return dragSize;}
    public boolean insideWindow(){return left>=0&&top>=0&&left+px(source().width())<=width&&top+px(source().height())<=height;}
    public Jx3Layout.Rect presetHit(int number){return screenRectangle(planHit(number));}
    public Jx3Layout.Rect schoolHit(String label){
        return children().stream().filter(w->w instanceof Jx3OriginalButton b&&b.getMessage().getString().equals(label)).map(w->{var b=(Jx3OriginalButton)w;return screenRectangle(new Jx3Layout.Rect(b.getX(),b.getY(),b.getWidth(),b.getHeight()));}).findFirst().orElseThrow();
    }
    public Jx3Layout.Rect heartHit(){return screenRectangle(position("Wnd_KungfuMod"));}
    public Jx3Layout.Rect heartChoiceHit(int row){var r=heartMenu.row(row);return screenRectangle(new Jx3Layout.Rect(r.x()+px(57),r.y(),px(103),r.height()));}
    public Jx3Layout.Rect heartActivationHit(){return screenRectangle(position("Btn_Start_Kungfu"));}
    public boolean heartActivationEnabled(){return activateHeart!=null&&activateHeart.visible&&activateHeart.active;}
    public Jx3Layout.Rect heartChoiceActivationHit(int row){return screenRectangle(heartMenu.part("Btn_Start_Kungfu_Mod",row));}
    public String selectedHeart(){return heartName(heartId);}
    public boolean hasVisibleSkill(String id){return hits.stream().anyMatch(hit->hit.skill().id.equals(id));}
}
