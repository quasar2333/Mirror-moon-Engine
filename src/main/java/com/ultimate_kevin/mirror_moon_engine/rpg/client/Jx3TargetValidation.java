package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.mod.Mod;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillDefinition;
import com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgServer;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import java.nio.file.Files;
import java.util.UUID;
import java.util.function.Consumer;

/** Actual selection rendering and skill packets in the opt-in disposable world. */
public final class Jx3TargetValidation {
    private static final String SKILL="mirror_moon_engine:jx3_validation/selected_enemy";
    private static volatile boolean prepared,damageVerified;
    private static volatile String serverFailure="";
    private static UUID first,second;
    private static long markerFrames;
    private static long layerFrames;
    private static float firstWidth;
    private static float firstFacingScroll;
    private static int castWait;
    private static float beforeSkillHealth;
    private static boolean savedLine;
    private static boolean savedNpc, savedPlayer, savedEnemy, savedOther;
    private static int savedPage;
    private static int savedAngle, savedAlpha;
    private static double savedFacingScale;
    private static boolean savedHollow;
    private static boolean savedNameplates,savedDistance,savedPercent;
    private static double savedUiScale;
    private static int savedGuiScale;
    private static final com.google.gson.JsonArray captionSamples=new com.google.gson.JsonArray();
    private static long hiddenVanillaNamesBefore,hiddenVanillaNamesDenied;
    private static com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3HeadTopSettings savedHeadTop;
    private static java.util.concurrent.CompletableFuture<Void> headReload;
    private static int headReloadWait,headFontsBefore,headOwnedBefore;
    private static float largeCaptionWidth;
    private static double colorSavedMouseX,colorSavedMouseY;
    private static int colorBefore;
    private static float unspacedCaptionWidth;
    private static int unspacedCaptionGlyphs;
    private static String unspacedCaptionName;
    private static void check(boolean ok,String message){if(!ok)throw new IllegalStateException(message);}
    private static LivingEntity entity(UUID id){
        for(var candidate:Minecraft.getInstance().level.entitiesForRendering())
            if(candidate instanceof LivingEntity living&&candidate.getUUID().equals(id))return living;
        throw new IllegalStateException("Selection fixture not tracked: "+id);
    }
    private static void selected(UUID id){
        check(id.equals(Jx3TargetMarkers.renderedTarget()),"Original marker did not follow selected entity");
        check(id.equals(RpgWorldRenderer.renderedLineTarget()),"Existing target line did not follow selected entity");
        check(id.equals(Jx3FacingRenderer.renderedTarget()),"Original facing base did not follow selected entity");
        var caption=CombatNameplates.selectedCaption();
        check(caption!=null&&id.equals(caption.target())&&caption.outlined()==(HudSettings.get().headTop.border>0),"Selected original caption ignored its outline setting");
        check(caption.outlineColor()==HudSettings.get().headTop.color,"Selected caption did not receive the installed border color");
        check(HudSettings.get().nameplatePercent==caption.percentOutlined(),"Visible percentage did not submit its reference-matched dark outline");
        check(HudSettings.get().targetDistance==caption.name().endsWith("尺"),"Selected target distance was clipped or ignored its switch");
        check(HudSettings.get().nameplatePercent!=caption.percent().isEmpty(),"Selected health percentage ignored its switch");
        String completeName=entity(id).getDisplayName().getString();
        check(HudSettings.get().targetDistance?caption.name().startsWith(completeName+" · "):caption.name().equals(completeName),
                "World caption clipped the actual target name");
        var sample=new com.google.gson.JsonObject();sample.addProperty("target",id.toString());sample.addProperty("name",caption.name());
        sample.addProperty("percent",caption.percent());sample.addProperty("outlined",caption.outlined());sample.addProperty("percentOutlined",caption.percentOutlined());
        sample.addProperty("renderedFrame",caption.frame());sample.addProperty("uiScale",HudSettings.get().uiScale);
        sample.addProperty("guiScale",Minecraft.getInstance().getWindow().getGuiScale());captionSamples.add(sample);
        sample.addProperty("nameWidth",caption.nameWidth());sample.addProperty("fontSize",caption.fontSize());sample.addProperty("borderSize",caption.borderSize());
        sample.addProperty("barWidth",caption.barWidth());sample.addProperty("barHeight",caption.barHeight());sample.addProperty("barBorder",caption.barBorder());
        sample.addProperty("outlineColor",caption.outlineColor());
        sample.addProperty("span",caption.span());sample.addProperty("glyphs",caption.glyphs());
    }
    private static void clickPrimarySkill() throws ReflectiveOperationException {
        var mc=Minecraft.getInstance();
        var r=Jx3Hud.slotRectangle(HudSettings.get(),com.ultimate_kevin.mirror_moon_engine.rpg.model.HudLayout.Part.PRIMARY,0,mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight());
        var x=net.minecraftforge.fml.util.ObfuscationReflectionHelper.findField(net.minecraft.client.MouseHandler.class,"f_91507_");var y=net.minecraftforge.fml.util.ObfuscationReflectionHelper.findField(net.minecraft.client.MouseHandler.class,"f_91508_");x.setAccessible(true);y.setAccessible(true);
        double oldX=x.getDouble(mc.mouseHandler),oldY=y.getDouble(mc.mouseHandler);
        try{
            x.setDouble(mc.mouseHandler,(r.x()+r.width()/2d)*mc.getWindow().getScreenWidth()/mc.getWindow().getGuiScaledWidth());
            y.setDouble(mc.mouseHandler,(r.y()+r.height()/2d)*mc.getWindow().getScreenHeight()/mc.getWindow().getGuiScaledHeight());
            check(RpgHud.click(mc,0),"Original action bar did not accept the skill cell click");
        }finally{x.setDouble(mc.mouseHandler,oldX);y.setDouble(mc.mouseHandler,oldY);}
    }
    private static void settings(String label) {
        var screen = (Jx3ScaledScreen) Minecraft.getInstance().screen;
        var widget = screen.children().stream().filter(w -> w instanceof net.minecraft.client.gui.components.AbstractWidget a
                && a.getMessage().getString().equals(label)).map(w -> (net.minecraft.client.gui.components.AbstractWidget) w).findFirst().orElseThrow();
        double x = screen.screenCoordinate(widget.getX() + widget.getWidth() / 2d), y = screen.screenCoordinate(widget.getY() + widget.getHeight() / 2d);
        check(screen.mouseClicked(x, y, 0), "Selection settings control was not clickable: " + label);
        screen.mouseReleased(x, y, 0);
    }
    private static void slider(String label, double fraction) {
        var screen = (Jx3ScaledScreen) Minecraft.getInstance().screen;
        var widget = screen.children().stream().filter(w -> w instanceof net.minecraft.client.gui.components.AbstractSliderButton a
                && a.getMessage().getString().equals(label)).map(w -> (net.minecraft.client.gui.components.AbstractSliderButton) w).findFirst().orElseThrow();
        double x = screen.screenCoordinate(widget.getX() + 4 + fraction * (widget.getWidth() - 8)), y = screen.screenCoordinate(widget.getY() + widget.getHeight() / 2d);
        check(screen.mouseClicked(x, y, 0), "Original facing slider was not clickable: " + label);
        screen.mouseReleased(x, y, 0);
    }
    private static void selectionSettings() {
        Minecraft.getInstance().setScreen(new Jx3UiSettingsScreen(null));
        settings("界面开关");
    }
    private static void headSettings(){
        Minecraft.getInstance().setScreen(new Jx3UiSettingsScreen(null));settings(Jx3HeadTopSupport.label("Text_HeadTop"));
    }
    private static void headSlider(String label,double fraction){
        headSlider(label,fraction,true);
    }
    private static void headSlider(String label,double fraction,boolean release){
        var screen=(Jx3ScaledScreen)Minecraft.getInstance().screen;
        var widget=screen.children().stream().filter(w->w instanceof net.minecraft.client.gui.components.AbstractSliderButton a&&a.getMessage().getString().equals(label))
                .map(w->(net.minecraft.client.gui.components.AbstractSliderButton)w).findFirst().orElseThrow();
        double x=screen.screenCoordinate(widget.getX()+10+fraction*(widget.getWidth()-20)),y=screen.screenCoordinate(widget.getY()+widget.getHeight()/2d);
        check(screen.mouseClicked(x,y,0),"Original head-top slider was not clickable: "+label);if(release)screen.mouseReleased(x,y,0);
    }
    private static void headExtremes(boolean maximum){
        for(String control:new String[]{"Scroll_Size","Scroll_Boder","Scroll_PHHeight","Scroll_PHWidth","Scroll_PH"})headSlider(control,maximum?1:0);
    }
    private static void captionGeometry(int size,int border,int width,int height,int barBorder){
        selected(first);var caption=CombatNameplates.selectedCaption();
        check(caption.fontSize()==size&&caption.borderSize()==border&&caption.barWidth()==width&&caption.barHeight()==height&&caption.barBorder()==barBorder,"Applied head-top values did not reach the actual world render");
    }
    private static void colorOpen(){
        var screen=(Jx3UiSettingsScreen)Minecraft.getInstance().screen;var at=screen.colorControl();
        check(screen.mouseClicked(screen.screenCoordinate(at.x()+at.width()/2),screen.screenCoordinate(at.y()+at.height()/2),0),"Original border-color swatch rejected click");
        check(screen.colorPopup()!=null,"Original palette was not opened");
        check(screen.colorPopup().geometry().columns()==8&&screen.colorPopup().geometry().count()==43,"Original grayscale palette lost its eight-column order");
    }
    private static void colorHover(int index){
        var mc=Minecraft.getInstance();var screen=(Jx3UiSettingsScreen)mc.screen;var cell=screen.colorPopup().geometry().cell(index);
        double x=screen.screenCoordinate(cell.x()+cell.width()/2)*mc.getWindow().getScreenWidth()/mc.getWindow().getGuiScaledWidth();
        double y=screen.screenCoordinate(cell.y()+cell.height()/2)*mc.getWindow().getScreenHeight()/mc.getWindow().getGuiScaledHeight();
        ((com.ultimate_kevin.mirror_moon_engine.mixin.MouseInputAccessor)mc.mouseHandler).mirrorMoon$onMove(mc.getWindow().getWindow(),x,y);
    }
    private static void colorChoose(int index,int button){
        var screen=(Jx3UiSettingsScreen)Minecraft.getInstance().screen;var cell=screen.colorPopup().geometry().cell(index);
        screen.mouseClicked(screen.screenCoordinate(cell.x()+cell.width()/2),screen.screenCoordinate(cell.y()+cell.height()/2),button);
        screen.mouseReleased(screen.screenCoordinate(cell.x()+cell.width()/2),screen.screenCoordinate(cell.y()+cell.height()/2),button);
    }
    public static boolean tick(int tick,Consumer<String> shot) throws Exception {
        var mc=Minecraft.getInstance();
        tick-=castWait+headReloadWait;
        if(tick==771&&(headReload!=null&&!headReload.isDone()||mc.getOverlay()!=null)){check(++headReloadWait<600,"Head-top resource reload did not finish");return false;}
        if(tick==80){
            com.ultimate_kevin.mirror_moon_engine.ClientInit.primaryActionBinding.setDown(false);
            Mod.primaryAction.end();com.ultimate_kevin.mirror_moon_engine.client.WorldMouseInput.reset();
            var gcd=RpgClient.state.getAsJsonObject("gcd");
            if(gcd!=null&&gcd.get("attack").getAsDouble()>0){check(++castWait<=100,"Public cooldown never became ready for selected-skill validation");return false;}
            beforeSkillHealth=entity(first).getHealth();
        }
        // The selected cue must be reviewed in a clear view. Weather state from
        // another disposable driver can take many client ticks to interpolate.
        mc.level.setRainLevel(0);mc.level.setThunderLevel(0);
        if(tick==20){
            check(mc.getSingleplayerServer()!=null&&mc.getSingleplayerServer().getWorldData().getLevelName().equals("MirrorMoon-JX3-Backpack-Validation"),"Target driver requires its disposable world");
            savedLine=HudSettings.get().targetLine;savedPage=HudSettings.get().actionBarPage;
            savedNpc=HudSettings.get().targetMarkerNpc;savedPlayer=HudSettings.get().targetMarkerPlayer;
            savedEnemy=HudSettings.get().targetFacingEnemy;savedOther=HudSettings.get().targetFacingOther;
            savedAngle=HudSettings.get().targetFacingAngle;savedAlpha=HudSettings.get().targetFacingAlpha;
            savedFacingScale=HudSettings.get().targetFacingScale;savedHollow=HudSettings.get().targetFacingHollow;
            savedNameplates=HudSettings.get().nameplates;savedDistance=HudSettings.get().targetDistance;
            savedPercent=HudSettings.get().nameplatePercent;savedUiScale=HudSettings.get().uiScale;savedGuiScale=mc.options.guiScale().get();
            savedHeadTop=com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillCodec.GSON.fromJson(com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillCodec.GSON.toJson(HudSettings.get().headTop),com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3HeadTopSettings.class);
            HudSettings.get().headTop=new com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3HeadTopSettings();
            HudSettings.get().nameplates=true;HudSettings.get().targetDistance=true;HudSettings.get().nameplatePercent=true;
            HudSettings.get().targetFacingAngle=60;HudSettings.get().targetFacingAlpha=255;
            HudSettings.get().targetFacingScale=1;HudSettings.get().targetFacingHollow=false;
            HudSettings.get().targetMarkerNpc=true;HudSettings.get().targetMarkerPlayer=true;
            HudSettings.get().targetFacingEnemy=true;HudSettings.get().targetFacingOther=true;
            HudSettings.get().targetLine=true;HudSettings.get().actionBarPage=1;mc.options.hideGui=false;mc.setScreen(null);
            var uuid=mc.player.getUUID();mc.getSingleplayerServer().execute(()->{
                try{
                    var p=mc.getSingleplayerServer().getPlayerList().getPlayer(uuid);var r=RpgServer.get(p.server);
                    var a=p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.monster.Husk.class,p.getBoundingBox().inflate(20),e->e.getName().getString().equals("试招木人")).get(0);
                    p.serverLevel().setWeatherParameters(6000,0,false,false);a.setHealth(1024);first=a.getUUID();
                    for(var old:p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.monster.Husk.class,p.getBoundingBox().inflate(20),e->e.getName().getString().equals("选中切换验收木人")))old.discard();
                    var b=net.minecraft.world.entity.EntityType.HUSK.create(p.serverLevel());
                    b.moveTo(-3.5,p.getY(),6.5,180,0);b.setNoAi(true);b.setSilent(true);b.setPersistenceRequired();
                    b.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(1024);b.setHealth(1024);
                    b.setCustomName(net.minecraft.network.chat.Component.literal("选中切换验收木人"));p.serverLevel().addFreshEntity(b);second=b.getUUID();
                    var skill=new SkillDefinition();skill.id=SKILL;skill.name="选中目标兼容验收";skill.castMode=SkillDefinition.CastMode.CAST;
                    skill.castTicks=20;skill.cooldownTicks=100;skill.effects.get(0).damageKind=SkillDefinition.DamageKind.FIXED;
                    skill.effects.get(0).amount=12;skill.effects.get(0).coefficient=0;skill.effects.get(0).canCrit=false;
                    r.library.publish(skill,r.library.revision(SKILL));check(r.reload(),"Selection skill reload failed");
                    // The preceding martial driver leaves level 130 progression. Use a
                    // known level-one fixture so the combat level compression cannot
                    // change this exact twelve-point selected-target assertion.
                    r.setStats(p,new com.ultimate_kevin.mirror_moon_engine.rpg.model.CombatStats());r.trainingReset(p);
                    r.equip(p,new RpgNetwork.Equip(0,SKILL));prepared=true;
                }catch(Throwable failure){serverFailure=failure.toString();}
            });
        }
        if(tick==50){
            check(prepared&&serverFailure.isEmpty(),"Target fixture failed: "+serverFailure);
            check(Jx3TargetMarkers.ready(),"Genuine original target art is required; missing art is not a pass");
            check(Jx3SelectionRenderer.ready(),"Original mask/compiled selection-size curve/shader is required");
            check(Jx3FacingRenderer.ready(),"Original facing mesh/base profile/texture/shader is required");
            check(Jx3FacingRenderer.allLayersReady(),"All four original facing-layer textures are required");
            check(RpgClient.slot(0)!=null&&RpgClient.slot(0).id.equals(SKILL),"Existing skill system did not synchronize the custom fixture");
            Mod.lockOnTarget=entity(first);markerFrames=Jx3TargetMarkers.renderedFrames();layerFrames=Jx3SelectionRenderer.renderedLayers();
        }
        if(tick==65){selected(first);check(Jx3TargetMarkers.renderedFrames()>markerFrames,"Original marker submitted no frames");check(Jx3SelectionRenderer.renderedLayers()-layerFrames>=2,"Original mask layers were not rendered");check(Jx3FacingRenderer.lastDrawnLayers()==4,"All four original facing layers were not submitted");firstFacingScroll=Jx3FacingRenderer.lastScrollingV();firstWidth=Jx3SelectionRenderer.lastWidth();shot.accept("jx3-target-selected-line.png");}
        if(tick==70){HudSettings.get().targetLine=false;markerFrames=Jx3TargetMarkers.renderedFrames();}
        if(tick==78){check(RpgWorldRenderer.renderedLineTarget()==null,"Line toggle did not hide the line");check(first.equals(Jx3TargetMarkers.renderedTarget())&&Jx3TargetMarkers.renderedFrames()>markerFrames&&first.equals(Jx3FacingRenderer.renderedTarget()),"Line toggle incorrectly hid the original marker/facing cue");check(Math.abs(firstWidth-Jx3SelectionRenderer.lastWidth())>.001,"Original compiled selection-size samples did not animate");shot.accept("jx3-target-selected-no-line.png");}
        if(tick==80){HudSettings.get().targetLine=true;clickPrimarySkill();}
        if(tick==79){check(Jx3FacingRenderer.lastDrawnLayers()==4&&Math.abs(firstFacingScroll-Jx3FacingRenderer.lastScrollingV())>.001,"Original facing UV scroll did not advance");}
        if(tick==90){selected(first);check(RpgClient.state.has("cast")&&RpgClient.state.getAsJsonObject("cast").has("total"),"Original UI did not receive real custom-skill cast progress: "+RpgClient.message+" / "+RpgClient.state.get("cast"));shot.accept("jx3-target-custom-skill-casting.png");}
        if(tick==110){
            selected(first);check(Math.abs(beforeSkillHealth-entity(first).getHealth()-12)<.05&&entity(second).getHealth()==1024,
                    "Skill did not deal exactly twelve damage only to the selected enemy: before="+beforeSkillHealth+", after="+entity(first).getHealth()+", other="+entity(second).getHealth());
            check(RpgClient.state.getAsJsonArray("slots").get(0).getAsJsonObject().get("cooldown").getAsDouble()>0,"Existing skill cooldown did not synchronize");
            var uuid=mc.player.getUUID();mc.getSingleplayerServer().execute(()->{
                var p=mc.getSingleplayerServer().getPlayerList().getPlayer(uuid);var a=(LivingEntity)p.serverLevel().getEntity(first);var b=(LivingEntity)p.serverLevel().getEntity(second);
                damageVerified=a!=null&&b!=null&&a.getHealth()<1024&&b.getHealth()==1024;
            });shot.accept("jx3-target-custom-skill-cooldown.png");
        }
        if(tick==120){Mod.lockOnTarget=entity(second);}
        if(tick==135){selected(second);shot.accept("jx3-target-switched.png");}
        if(tick==145){mc.options.hideGui=true;}
        if(tick==160){check(Jx3TargetMarkers.renderedTarget()==null&&RpgWorldRenderer.renderedLineTarget()==null&&Jx3FacingRenderer.renderedTarget()==null,"Hidden HUD retained selection overlays");}
        if(tick==165){mc.options.hideGui=false;Mod.lockOnTarget=null;}
        if(tick==180){check(Jx3TargetMarkers.renderedTarget()==null&&RpgWorldRenderer.renderedLineTarget()==null&&Jx3FacingRenderer.renderedTarget()==null,"Deselection retained selection overlays");}
        if(tick==185){Mod.lockOnTarget=entity(second);mc.getSingleplayerServer().execute(()->{var e=mc.getSingleplayerServer().overworld().getEntity(second);if(e!=null)e.discard();});}
        if(tick==205){check(Jx3TargetMarkers.selectedTarget(mc)==null&&Jx3TargetMarkers.renderedTarget()==null&&RpgWorldRenderer.renderedLineTarget()==null,"Removed target retained selection overlays");}
        if(tick==210){Mod.lockOnTarget=mc.player;}
        if(tick==230){check(Jx3TargetMarkers.renderedTarget()==null&&RpgWorldRenderer.renderedLineTarget()==null,"Enemy selection overlays attached to self");Mod.lockOnTarget=entity(first);}
        if(tick==245){selected(first);check(damageVerified,"Authoritative selected-enemy damage verification failed");}
        if(tick==250){org.lwjgl.glfw.GLFW.glfwSetWindowSize(mc.getWindow().getWindow(),960,600);mc.options.guiScale().set(4);mc.resizeDisplay();}
        if(tick==275){selected(first);shot.accept("jx3-target-960x600-scale4.png");}
        if(tick==280){selectionSettings();}
        if(tick==285){shot.accept("jx3-target-original-switches.png");}
        if(tick==290){
            settings("CheckBox_Str");settings("CheckBox_FaceEnemy");
            check(HudSettings.get().targetMarkerNpc&&HudSettings.get().targetFacingEnemy,"Draft selection switches changed live state before Apply");
            settings("应用");mc.setScreen(null);
        }
        if(tick==305){check(Jx3TargetMarkers.renderedTarget()==null&&Jx3FacingRenderer.renderedTarget()==null&&first.equals(RpgWorldRenderer.renderedLineTarget()),"Original selection switches failed to hide their overlays independently of the line");}
        if(tick==310){selectionSettings();settings("CheckBox_Str");settings("CheckBox_FaceEnemy");settings("取消");}
        if(tick==325){check(!HudSettings.get().targetMarkerNpc&&!HudSettings.get().targetFacingEnemy,"Cancel committed selection switches");}
        if(tick==330){selectionSettings();settings("CheckBox_Str");settings("CheckBox_FaceEnemy");settings("应用");mc.setScreen(null);}
        if(tick==345){selected(first);}
        if(tick>=350&&tick<=410){
            int yaw=(tick-350)/15*90;
            if(yaw<360){
                var target=entity(first);
                target.yBodyRot=target.yBodyRotO=yaw;target.yHeadRot=target.yHeadRotO=yaw;target.setYRot(yaw);
                if((tick-350)%15==12){selected(first);check(Jx3FacingRenderer.lastDrawnLayers()==4,"Facing layer missing at body yaw "+yaw);shot.accept("jx3-target-facing-yaw-"+yaw+".png");}
            }
        }
        if(tick==415){
            check(Jx3TargetFaceScreen.ready(), "Original facing settings and all three original variants are required");
            selectionSettings();settings("面向设置");
            check(mc.screen instanceof Jx3TargetFaceScreen, "Original facing settings button did not open its window");
            settings("角度");settings("90°");slider("Scroll_Size", .5);slider("Scroll_TS", .5);settings("CBox_Hollow");
        }
        if(tick==420){shot.accept("jx3-target-original-face-settings.png");}
        if(tick==422){settings("角度");shot.accept("jx3-target-original-face-angle-menu.png");}
        if(tick==424){check(mc.screen.keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE,0,0),"Escape did not close the facing dropdown");check(mc.screen instanceof Jx3TargetFaceScreen,"Escape closed the whole facing window");}
        if(tick==425){settings("确定");
            check(HudSettings.get().targetFacingAngle==60&&HudSettings.get().targetFacingAlpha==255&&!HudSettings.get().targetFacingHollow,
                    "Child facing settings committed the parent draft early");settings("应用");mc.setScreen(null);
        }
        if(tick==440){selected(first);check(Jx3FacingRenderer.renderedAngle()==90&&Jx3FacingRenderer.lastDrawnLayers()==4&&HudSettings.get().targetFacingHollow
                &&HudSettings.get().targetFacingAlpha==128&&Math.abs(HudSettings.get().targetFacingScale-1.25)<.001,"Original facing controls did not apply");shot.accept("jx3-target-facing-90-hollow.png");}
        if(tick==445){selectionSettings();settings("面向设置");settings("角度");settings("30°");slider("Scroll_Size", 1d/3);slider("Scroll_TS", 1);settings("CBox_Solid");settings("确定");settings("应用");mc.setScreen(null);}
        if(tick==460){selected(first);check(Jx3FacingRenderer.renderedAngle()==30&&Jx3FacingRenderer.lastDrawnLayers()==4&&!HudSettings.get().targetFacingHollow&&HudSettings.get().targetFacingAlpha==255,
                "30-degree original facing profile did not render");shot.accept("jx3-target-facing-30-solid.png");}
        if(tick==465){selectionSettings();settings("面向设置");settings("角度");settings("90°");mc.screen.onClose();settings("取消");}
        if(tick==480){check(HudSettings.get().targetFacingAngle==30,"Closing facing settings committed its child draft");
            selectionSettings();settings("面向设置");settings("角度");settings("90°");settings("确定");settings("应用");mc.setScreen(null);
            HudSettings.get().targetFacingScale=1;HudSettings.get().targetFacingAlpha=255;HudSettings.get().targetFacingHollow=false;
            var target=entity(first);target.yBodyRot=target.yBodyRotO=180;target.yHeadRot=target.yHeadRotO=180;target.setYRot(180);
        }
        if(tick==495){selected(first);shot.accept("jx3-target-facing-90-solid.png");}
        if(tick==510){HudSettings.get().targetDistance=false;}
        if(tick==520){selected(first);shot.accept("jx3-target-caption-distance-off.png");}
        if(tick==530){HudSettings.get().targetDistance=true;HudSettings.get().nameplatePercent=false;}
        if(tick==540){selected(first);shot.accept("jx3-target-caption-percent-off.png");}
        if(tick==550){hiddenVanillaNamesBefore=CombatNameplates.vanillaNameTagSuppressions();HudSettings.get().nameplates=false;}
        if(tick==560){
            check(CombatNameplates.selectedCaption()==null,"Disabled nameplates retained a selected caption");
            hiddenVanillaNamesDenied=CombatNameplates.vanillaNameTagSuppressions()-hiddenVanillaNamesBefore;
            check(hiddenVanillaNamesDenied>0,"Disabled original nameplates allowed vanilla name-tag events through");
            shot.accept("jx3-target-caption-hidden.png");
        }
        if(tick==570){HudSettings.get().nameplates=true;HudSettings.get().nameplatePercent=true;HudSettings.get().uiScale=.75;mc.options.guiScale().set(2);mc.resizeDisplay();}
        if(tick==580){selected(first);shot.accept("jx3-target-caption-scale075-gui2.png");}
        if(tick==590){HudSettings.get().uiScale=1.25;mc.options.guiScale().set(4);mc.resizeDisplay();}
        if(tick==600){selected(first);shot.accept("jx3-target-caption-scale125-gui4.png");}
        if(tick==610){check(Jx3HeadTopSupport.ready(),"Original head-top tables were not embedded");headSettings();}
        if(tick==615){headSlider("Scroll_Size",1d/3,false);}
        if(tick==620){shot.accept("jx3-headtop-settings-open.png");}
        if(tick==635){headExtremes(true);settings("CheckBox_PHPercent");check(HudSettings.get().headTop.size==24&&HudSettings.get().nameplatePercent,"Head-top draft leaked before Apply");}
        if(tick==640){shot.accept("jx3-headtop-settings-draft.png");}
        if(tick==655){settings("取消");check(HudSettings.get().headTop.size==24,"Cancel changed installed captions");headSettings();headExtremes(true);settings("CheckBox_PHPercent");settings("应用");}
        if(tick==660){check(HudSettings.get().headTop.size==32&&!HudSettings.get().nameplatePercent,"Apply did not commit head-top draft");shot.accept("jx3-headtop-settings-applied.png");}
        if(tick==675){settings("确定");}
        if(tick==690){captionGeometry(32,4,200,40,2);largeCaptionWidth=CombatNameplates.selectedCaption().nameWidth();shot.accept("jx3-headtop-world-maximum.png");}
        if(tick==705){headSettings();headExtremes(false);settings("CheckBox_PHPercent");settings("确定");}
        if(tick==720){captionGeometry(20,0,50,5,1);check(CombatNameplates.selectedCaption().nameWidth()<largeCaptionWidth,"Caption size changed by matrix stretch instead of font metrics");shot.accept("jx3-headtop-world-minimum.png");}
        if(tick==735){
            headSettings();settings("综合");check(mc.screen.children().stream().noneMatch(w->w instanceof net.minecraft.client.gui.components.AbstractSliderButton a&&a.getMessage().getString().equals("Scroll_Size")),"Head-top controls remained on another page");settings(Jx3HeadTopSupport.label("Text_HeadTop"));
            headSlider("Scroll_Size",1d/3);check(mc.screen.keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_RIGHT,0,0),"Head-top slider rejected keyboard adjustment");
            headSlider("Scroll_Boder",.75);headSlider("Scroll_PHWidth",.5);headSlider("Scroll_PHHeight",.2);settings("确定");
        }
        if(tick==750){captionGeometry(25,3,125,12,1);shot.accept("jx3-headtop-world-integer-size.png");
            var path=WorkshopFiles.ROOT.resolve("hud-layout.json");var loaded=com.ultimate_kevin.mirror_moon_engine.rpg.model.HudLayoutMigration.read(Files.readString(path));
            check(loaded.headTop.size==25&&loaded.headTop.border==3&&loaded.headTop.width==125,"Head-top values did not survive saved preference reload");HudSettings.set(loaded);
        }
        if(tick==770){headFontsBefore=com.ultimate_kevin.mirror_moon_engine.rpg.client.font.Jx3FreeTypeFont.liveFonts();headOwnedBefore=Jx3HeadTopSupport.ownedFontSets();check(headOwnedBefore>0,"Dynamic caption fonts were never owned");headReload=mc.reloadResourcePacks();}
        if(tick==790){
            check(headReload!=null&&headReload.isDone()&&!headReload.isCompletedExceptionally(),"Original head-top resource reload failed");captionGeometry(25,3,125,12,1);
            int after=com.ultimate_kevin.mirror_moon_engine.rpg.client.font.Jx3FreeTypeFont.liveFonts(),owned=Jx3HeadTopSupport.ownedFontSets();
            check(after==headFontsBefore-headOwnedBefore+owned&&owned<=2,"Reload leaked the former caption sizes or outline faces");
            var report=new com.google.gson.JsonObject();report.addProperty("before",headFontsBefore);report.addProperty("oldOwned",headOwnedBefore);report.addProperty("after",after);report.addProperty("newOwned",owned);
            var path=mc.gameDirectory.toPath().toAbsolutePath().normalize().getParent().resolve("build/ui-port/headtop-font-reload-native-metrics.json");Files.createDirectories(path.getParent());Files.writeString(path,report.toString());shot.accept("jx3-headtop-world-after-reload.png");
        }
        if(tick==805){headSettings();settings("恢复默认");settings("应用");}
        if(tick==810){shot.accept("jx3-headtop-settings-default.png");}
        if(tick==840){captionGeometry(24,1,51,5,2);check(!HudSettings.get().nameplatePercent,"Original ShowHPValue default was not restored");shot.accept("jx3-headtop-world-default.png");}
        if(tick==825){settings("确定");}
        if(tick==850){
            colorSavedMouseX=mc.mouseHandler.xpos();colorSavedMouseY=mc.mouseHandler.ypos();colorBefore=HudSettings.get().headTop.color;
            check(Jx3HeadTopSupport.colorReady(),"Original color-panel sources were not embedded");headSettings();colorOpen();colorHover(42);
        }
        if(tick==860){
            var popup=((Jx3UiSettingsScreen)mc.screen).colorPopup();check(popup.hovered()==42&&popup.preview().equals("r=252, g=252, b=252."),"Original color preview lost the selected gray");shot.accept("jx3-color-table-gray252-gui4.png");
        }
        if(tick==875){
            colorChoose(42,1);check(((Jx3UiSettingsScreen)mc.screen).colorPopup()!=null,"Right click selected an original color");
            colorChoose(42,0);check(HudSettings.get().headTop.color==colorBefore,"Color draft leaked before Apply");settings("取消");check(HudSettings.get().headTop.color==colorBefore,"Cancel changed installed outline color");
            headSettings();colorOpen();check(mc.screen.keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE,0,0),"Palette rejected Escape");
            check(mc.screen instanceof Jx3UiSettingsScreen&&((Jx3UiSettingsScreen)mc.screen).colorPopup()==null,"Palette Escape closed the settings page");
            colorOpen();((Jx3UiSettingsScreen)mc.screen).mouseClicked(0,0,0);check(((Jx3UiSettingsScreen)mc.screen).colorPopup()==null,"Palette retained focus after outside click");colorOpen();colorHover(0);
        }
        if(tick==895){check(((Jx3UiSettingsScreen)mc.screen).colorPopup().hovered()==0,"Black palette cell did not hover");shot.accept("jx3-color-table-black-gui4.png");}
        if(tick==910){
            colorChoose(18,0);settings("应用");check(HudSettings.get().headTop.color==0x6C6C6C,"Apply did not commit original gray108");
            var loaded=com.ultimate_kevin.mirror_moon_engine.rpg.model.HudLayoutMigration.read(Files.readString(WorkshopFiles.ROOT.resolve("hud-layout.json")));
            check(loaded.headTop.color==0x6C6C6C,"Original outline color was not persisted");
        }
        if(tick==920){shot.accept("jx3-color-settings-applied-gray108.png");}
        if(tick==935){settings("确定");}
        if(tick==950){selected(first);check(CombatNameplates.selectedCaption().outlineColor()==0x6C6C6C,"Applied gray was not submitted to the caption outline");shot.accept("jx3-color-world-gray108.png");}
        if(tick==965){HudSettings.get().uiScale=.75;mc.options.guiScale().set(2);mc.resizeDisplay();headSettings();colorOpen();colorHover(18);}
        if(tick==980){check(((Jx3UiSettingsScreen)mc.screen).colorPopup().hovered()==18,"GUI2 palette hit did not share rendering scale");shot.accept("jx3-color-table-gray108-gui2.png");}
        if(tick==995){colorChoose(10,0);settings("应用");settings("确定");}
        if(tick==1010){selected(first);check(CombatNameplates.selectedCaption().outlineColor()==0x3C3C3C,"Original default gray60 was not rendered");shot.accept("jx3-color-world-gray60-gui2.png");}
        if(tick==1020){
            headSettings();settings("恢复默认");settings("应用");check(HudSettings.get().headTop.color==0x3C3C3C,"RestoreDefault did not read original border RGB");
            var screen=(Jx3UiSettingsScreen)mc.screen;var at=screen.colorControl();
            ((com.ultimate_kevin.mirror_moon_engine.mixin.MouseInputAccessor)mc.mouseHandler).mirrorMoon$onMove(mc.getWindow().getWindow(),
                    screen.screenCoordinate(at.x()+at.width()/2)*mc.getWindow().getScreenWidth()/mc.getWindow().getGuiScaledWidth(),
                    screen.screenCoordinate(at.y()+at.height()/2)*mc.getWindow().getScreenHeight()/mc.getWindow().getGuiScaledHeight());
        }
        if(tick==1035){shot.accept("jx3-color-settings-hex-tooltip-gui2.png");}
        if(tick==1050){settings("取消");}
        if(tick==1065){
            selected(first);var caption=CombatNameplates.selectedCaption();check(caption.span()==0,"Source default Span was not installed");
            unspacedCaptionWidth=caption.nameWidth();unspacedCaptionGlyphs=caption.glyphs();unspacedCaptionName=caption.name();
            headSettings();headSlider("Scroll_Span",1);check(HudSettings.get().headTop.span==0,"Span draft leaked before Apply");
        }
        if(tick==1075){shot.accept("jx3-caption-span-draft-gui2.png");}
        if(tick==1090){
            settings("取消");check(HudSettings.get().headTop.span==0,"Cancel changed installed Span");
            headSettings();headSlider("Scroll_Span",1);settings("应用");check(HudSettings.get().headTop.span==4,"Span slider did not apply original maximum");
            var loaded=com.ultimate_kevin.mirror_moon_engine.rpg.model.HudLayoutMigration.read(Files.readString(WorkshopFiles.ROOT.resolve("hud-layout.json")));
            check(loaded.headTop.span==4,"Original Span did not survive saved layout parsing");
        }
        if(tick==1105){shot.accept("jx3-caption-span-applied-gui2.png");}
        if(tick==1120){settings("确定");}
        if(tick==1135){captionSpacing(4);shot.accept("jx3-caption-span4-world-gui2.png");}
        if(tick==1150){mc.options.guiScale().set(4);mc.resizeDisplay();headSettings();headSlider("Scroll_Span",0);settings("应用");}
        if(tick==1160){shot.accept("jx3-caption-span0-settings-gui4.png");}
        if(tick==1175){settings("确定");}
        if(tick==1190){captionSpacing(0);shot.accept("jx3-caption-span0-world-gui4.png");}
        if(tick==1205){headSettings();headSlider("Scroll_Span",1);settings("确定");}
        if(tick==1220){captionSpacing(4);shot.accept("jx3-caption-span4-world-gui4.png");}
        if(tick==1235){headSettings();settings("恢复默认");settings("应用");check(HudSettings.get().headTop.span==0,"RestoreDefault lost original Span zero");}
        if(tick==1245){shot.accept("jx3-caption-span-default-settings-gui4.png");}
        if(tick==1260){settings("确定");}
        if(tick==1275){captionSpacing(0);shot.accept("jx3-caption-span-default-world-gui4.png");}
        if(tick==1300){
            ((com.ultimate_kevin.mirror_moon_engine.mixin.MouseInputAccessor)mc.mouseHandler).mirrorMoon$onMove(mc.getWindow().getWindow(),colorSavedMouseX,colorSavedMouseY);
            HudSettings.get().targetLine=savedLine;HudSettings.get().actionBarPage=savedPage;
            HudSettings.get().targetMarkerNpc=savedNpc;HudSettings.get().targetMarkerPlayer=savedPlayer;
            HudSettings.get().targetFacingEnemy=savedEnemy;HudSettings.get().targetFacingOther=savedOther;HudSettings.save();
            HudSettings.get().targetFacingAngle=savedAngle;HudSettings.get().targetFacingAlpha=savedAlpha;
            HudSettings.get().targetFacingScale=savedFacingScale;HudSettings.get().targetFacingHollow=savedHollow;HudSettings.save();
            HudSettings.get().nameplates=savedNameplates;HudSettings.get().targetDistance=savedDistance;HudSettings.get().nameplatePercent=savedPercent;
            HudSettings.get().headTop=savedHeadTop;
            HudSettings.get().uiScale=savedUiScale;mc.options.guiScale().set(savedGuiScale);mc.resizeDisplay();HudSettings.save();
            var report=mc.gameDirectory.toPath().toAbsolutePath().normalize().getParent().resolve("build/ui-port/nameplate-native-metrics.json");
            Files.createDirectories(report.getParent());Files.writeString(report,com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillCodec.GSON.toJson(captionSamples));
            var hidden=new com.google.gson.JsonObject();hidden.addProperty("nameplatesEnabled",false);hidden.addProperty("selectedCaptionAbsent",true);
            hidden.addProperty("vanillaNameTagEventsDenied",hiddenVanillaNamesDenied);
            Files.writeString(report.resolveSibling("nameplate-hidden-native-metrics.json"),com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillCodec.GSON.toJson(hidden));
            Files.writeString(mc.gameDirectory.toPath().toAbsolutePath().normalize().getParent().resolve("build/jx3-target-facing-four-layers-client-result.txt"),
                    "PASS\nOriginal target bitmap/opposite masks and 61-sample compiled size animation; four original facing mesh/texture layers, corrected local emitter translation, static source colors, source UV transforms/scroll and Reset/Continue clocks; clear-weather captures at body yaw 0/90/180/270; original TargetFaceSet angle dropdown with source 30/60/90 PSS and textures, size and 0-255 alpha sliders, solid/hollow switches, child and parent draft/apply/cancel; original selection checkbox callbacks independent of line; selected UUID; line on/off; switching/hidden HUD/deselection/removal/self exclusions; 960x600 GUI scale 4; original action-bar callback sent real custom-skill cast, authoritative selected-enemy damage, cast progress and cooldown. Original world caption uses its real outline atlas without Minecraft diagonal shadow; percentage retains the original14px face with source384 light fill/dark outline matching the supplied screenshot, long target names preserve distance, switches and GUI2/GUI4 scaling verified; disabling original nameplates still denies actual vanilla name-tag events. Gold emission/hollow extraction/size conversion are visual adaptations of the original textures, not recovered native FX formulas. Physical input, native emitter scheduling and unavailable native FX formulas remain unverified.\n");
            return true;
        }
        return false;
    }

    private static void captionSpacing(int expected){
        selected(first);var caption=CombatNameplates.selectedCaption();
        check(caption.span()==expected&&caption.glyphs()==unspacedCaptionGlyphs&&caption.name().equals(unspacedCaptionName),"Span fixture changed source name or glyph count");
        float width=unspacedCaptionWidth+Math.max(0,unspacedCaptionGlyphs-1)*expected*.5f;
        check(Math.abs(caption.nameWidth()-width)<.001,"Native caption spacing and centered extent disagree");
    }
}
