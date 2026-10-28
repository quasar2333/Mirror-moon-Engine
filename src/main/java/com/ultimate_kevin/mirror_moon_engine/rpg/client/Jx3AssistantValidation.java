package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.CastPreferences;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillCodec;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import org.lwjgl.glfw.GLFW;
import java.nio.file.Files;
import java.util.List;
import java.util.function.Consumer;

/** Original configuration callbacks in the existing owned disposable martial world. */
public final class Jx3AssistantValidation {
    private static final String PREFIX="mirror_moon_engine:jx3_martial_validation/",LEARN=PREFIX+"learn",OTHER=PREFIX+"longyin";
    private static double uiScale;
    private static int guiScale;
    private static String profile;
    private static boolean quickBefore;
    private static final com.google.gson.JsonArray samples=new com.google.gson.JsonArray();
    private static void check(boolean value,String message){if(!value)throw new IllegalStateException(message);}
    private static Jx3SkillScreen screen(){return (Jx3SkillScreen)Minecraft.getInstance().screen;}
    private static Jx3SkillAssistantPanel panel(){var panel=screen().assistant();check(panel!=null,"Original assistant panel was not opened");return panel;}
    private static void button(){
        var s=screen();var widget=s.children().stream().filter(w->w instanceof AbstractWidget a&&a.getMessage().getString().equals("武学助手")).map(w->(AbstractWidget)w).findFirst().orElseThrow();
        double x=s.screenCoordinate(widget.getX()+widget.getWidth()/2d),y=s.screenCoordinate(widget.getY()+widget.getHeight()/2d);
        check(s.mouseClicked(x,y,0),"Original assistant button missed its real widget");s.mouseReleased(x,y,0);
    }
    private static void click(Jx3SkillAssistantPanel.Rect rect){
        var s=screen();double x=s.screenCoordinate(rect.x()+rect.width()/2d),y=s.screenCoordinate(rect.y()+rect.height()/2d);
        check(s.mouseClicked(x,y,0),"Original assistant control rejected click");s.mouseReleased(x,y,0);
    }
    private static void movePanel(boolean bottom){
        var s=screen();var box=panel().bounds();double x=s.screenCoordinate(box.x()+box.width()/2d),y=s.screenCoordinate(box.y()+3);
        double targetX=x,targetY=s.screenCoordinate(bottom?s.height-box.height()+3:3);
        check(s.mouseClicked(x,y,0),"Original assistant title drag was not captured");s.mouseDragged(targetX,targetY,0,0,targetY-y);s.mouseReleased(targetX,targetY,0);
    }
    private static void sourceDrag(String id,int index,boolean release){
        var s=screen();var from=s.skillHit(id);var to=panel().slot(index);
        double x=from.x()+from.width()/2d,y=from.y()+from.height()/2d,tx=s.screenCoordinate(to.x()+to.width()/2d),ty=s.screenCoordinate(to.y()+to.height()/2d);
        check(s.mouseClicked(x,y,0),"Authored skill did not start dragging");s.mouseDragged(tx,ty,0,tx-x,ty-y);
        check(Math.abs(s.draggedIconSize()-to.width())<.001,"Assistant changed the source icon size while dragging");
        if(release)s.mouseReleased(tx,ty,0);
    }
    private static void panelDrag(int from,int to){
        var s=screen();var a=panel().slot(from);var b=panel().slot(to);
        double x=s.screenCoordinate(a.x()+a.width()/2d),y=s.screenCoordinate(a.y()+a.height()/2d),tx=s.screenCoordinate(b.x()+b.width()/2d),ty=s.screenCoordinate(b.y()+b.height()/2d);
        s.mouseClicked(x,y,0);s.mouseDragged(tx,ty,0,tx-x,ty-y);s.mouseReleased(tx,ty,0);
    }
    private static void plan(int number){var s=screen();var r=s.presetHit(number);s.mouseClicked(r.x()+r.width()/2d,r.y()+r.height()/2d,0);s.mouseReleased(r.x()+r.width()/2d,r.y()+r.height()/2d,0);}
    private static void sample(String name){
        var p=panel();var b=p.bounds();check(b.x()>=0&&b.y()>=0&&b.x()+b.width()<=screen().width+.001&&b.y()+b.height()<=screen().height+.001,"Original assistant clipped after resize");
        var sample=new com.google.gson.JsonObject();sample.addProperty("name",name);sample.addProperty("profile",p.profileKey());sample.add("queue",SkillCodec.GSON.toJsonTree(p.queue()));sample.add("bounds",SkillCodec.GSON.toJsonTree(b));sample.add("first",SkillCodec.GSON.toJsonTree(p.slot(0)));sample.add("last",SkillCodec.GSON.toJsonTree(p.slot(12)));sample.addProperty("guiScale",Minecraft.getInstance().getWindow().getGuiScale());sample.addProperty("uiScale",HudSettings.get().uiScale);samples.add(sample);
    }
    public static boolean tick(int tick,Consumer<String> shot)throws Exception{
        var mc=Minecraft.getInstance();
        if(tick==0){uiScale=HudSettings.get().uiScale;guiScale=mc.options.guiScale().get();HudSettings.get().uiScale=.75;mc.options.guiScale().set(2);mc.resizeDisplay();quickBefore=PlayerCastSettings.quickGroundCast(LEARN);button();profile=panel().profileKey();}
        if(tick==20){movePanel(true);}
        if(tick==35){sample("empty");shot.accept("jx3-assistant-empty-gui2.png");}
        if(tick==50){var r=panel().checkbox();click(new Jx3SkillAssistantPanel.Rect(r.x()+r.width()-3,r.y(),3,r.height()));check(PlayerCastSettings.get().assistant.customized(Jx3SkillAssistantPanel.owner()),"Original checkbox label did not toggle the local source choice");}
        if(tick==65){sourceDrag(LEARN,0,false);}
        if(tick==75){shot.accept("jx3-assistant-source-drag-gui2.png");}
        if(tick==90){var r=panel().slot(0);screen().mouseReleased(screen().screenCoordinate(r.x()+r.width()/2d),screen().screenCoordinate(r.y()+r.height()/2d),0);check(panel().queue().get(0).equals(LEARN),"Assistant drop equipped the wrong source skill");}
        if(tick==105){sourceDrag(OTHER,1,true);}
        if(tick==120){sample("two skills");shot.accept("jx3-assistant-two-skills-gui2.png");}
        if(tick==135){panelDrag(0,1);check(panel().held().equals(OTHER)&&panel().queue().get(1).equals(LEARN),"Source hand replacement did not retain the replaced skill");}
        if(tick==150){shot.accept("jx3-assistant-replaced-hand-gui2.png");}
        if(tick==165){click(panel().slot(0));check(panel().held().isEmpty()&&panel().queue().get(0).equals(OTHER),"Replaced skill could not be placed back into its empty cell");}
        if(tick==180){
            var s=screen();var r=panel().slot(0);double x=s.screenCoordinate(r.x()+r.width()/2d),y=s.screenCoordinate(r.y()+r.height()/2d),ty=s.screenCoordinate(panel().bounds().y()-20);
            s.mouseClicked(x,y,0);s.mouseDragged(x,ty,0,0,ty-y);s.mouseReleased(x,ty,0);
            check(panel().queue().get(0).isEmpty()&&panel().held().isEmpty(),"Dragging a local skill out did not remove it from the queue");
        }
        if(tick==195){click(panel().rect("Btn_Close"));check(screen().assistant()==null,"Original close button did not close the assistant");}
        if(tick==210){button();check(panel().queue().get(0).equals(LEARN)&&panel().queue().get(1).isEmpty(),"Close/reopen did not compact empty source cells");
            var saved=SkillCodec.GSON.fromJson(Files.readString(WorkshopFiles.ROOT.resolve("cast-preferences.json")),CastPreferences.class);saved.validate();check(saved.assistant.queue(profile).equals(List.of(LEARN)),"Actual persisted assistant queue differs from the source drop");}
        if(tick==225){HudSettings.get().uiScale=1.25;mc.options.guiScale().set(4);mc.resizeDisplay();}
        if(tick==245){sample("reopened GUI4");shot.accept("jx3-assistant-reopened-gui4.png");}
        if(tick==260){movePanel(false);}
        if(tick==275){plan(2);}
        if(tick==295){check(!panel().profileKey().equals(profile)&&panel().queue().stream().allMatch(String::isEmpty),"Another talent plan inherited the previous queue");sample("plan2");shot.accept("jx3-assistant-plan2-empty.png");}
        if(tick==310){plan(1);}
        if(tick==330){check(panel().profileKey().equals(profile)&&panel().queue().get(0).equals(LEARN),"Returning to the original talent plan lost its queue");sample("plan1 restored");shot.accept("jx3-assistant-plan1-restored.png");}
        if(tick==345){screen().keyPressed(GLFW.GLFW_KEY_ESCAPE,0,0);check(screen().assistant()==null,"Escape did not close only the assistant");}
        if(tick==365){
            check(mc.screen instanceof Jx3SkillScreen&&RpgClient.slot(87)!=null&&RpgClient.slot(87).id.equals(LEARN)&&RpgClient.state.get("cultivation").getAsLong()==86,"Local configuration changed the authoritative skill/loadout/payment state");
            check(PlayerCastSettings.quickGroundCast(LEARN)==quickBefore,"Opening the source assistant changed existing per-skill quick-cast preferences");
            HudSettings.get().uiScale=uiScale;mc.options.guiScale().set(guiScale);mc.resizeDisplay();
            var output=mc.gameDirectory.toPath().toAbsolutePath().normalize().getParent().resolve("build");Files.createDirectories(output.resolve("ui-port"));Files.writeString(output.resolve("ui-port/assistant-native-metrics.json"),SkillCodec.GSON.toJson(samples));
            Files.writeString(output.resolve("jx3-assistant-client-result.txt"),"PASS\nOriginal thirteen-slot assistant configuration; actual source button, checkbox label hit, local authored-skill drag with stable icon size, replaced-skill hand placement, discard, close/reopen compaction and persisted JSON, active-heart/talent-plan profile isolation, GUI2/4 bounds, Escape and unchanged server loadout/cultivation/quick-ground preferences checked. Automatic playback, native default priority/macros, full Hand/window independence and source rich checkbox tooltip remain incomplete. Controlled callbacks; physical input/IME and externalTCP not claimed.\n");return true;
        }
        return false;
    }
}
