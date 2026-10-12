package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillDefinition;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgServer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import org.lwjgl.glfw.GLFW;
import java.nio.file.Files;
import java.util.function.Consumer;

/** Disposable server/client transactions through the original skill widgets; release exclusion required. */
public final class Jx3SkillValidation {
    private static final String LEARN="mirror_moon_engine:jx3_validation/learn",A="mirror_moon_engine:jx3_validation/talent_a",B="mirror_moon_engine:jx3_validation/talent_b",GROUP="jx3_validation";
    private static volatile boolean prepared,verified;
    private static volatile String serverFailure="";
    private static void check(boolean ok,String message){if(!ok)throw new IllegalStateException(message);}
    private static Jx3SkillScreen screen(){check(Minecraft.getInstance().screen instanceof Jx3SkillScreen,"Original NewSkillPanel factory was not used");return (Jx3SkillScreen)Minecraft.getInstance().screen;}
    private static SkillDefinition skill(String id,String name,boolean talent){
        var s=new SkillDefinition();s.id=id;s.name=name;s.category="A验收";s.description="原界面操作对应真实服务器学习和快捷栏数据。";
        s.growth.initiallyLearned=false;s.growth.learnCost=3;s.growth.rankCost=5;s.growth.maxRank=talent?1:2;
        if(talent){s.growth.talentGroup=GROUP;s.growth.talentLabel="验收奇穴";}
        return s;
    }
    private static void click(Jx3Layout.Rect r){var s=screen();double x=r.x()+r.width()/2d,y=r.y()+r.height()/2d;s.mouseClicked(x,y,0);s.mouseReleased(x,y,0);}
    private static void press(String label){
        var s=screen();var b=s.children().stream().filter(w->w instanceof Button button&&button.getMessage().getString().equals(label)).map(w->(Button)w).findFirst().orElseThrow();
        check(b.active,"Original skill control was disabled: "+label);
        s.mouseClicked(b.getX()+b.getWidth()/2d,b.getY()+b.getHeight()/2d,0);s.mouseReleased(b.getX()+b.getWidth()/2d,b.getY()+b.getHeight()/2d,0);
    }
    private static SkillDefinition definition(String id){var s=RpgClient.LIBRARY.get(id);check(s!=null,"Fixture skill did not synchronize: "+id);return s;}
    private static int rank(String id){return SkillBookScreen.rank(definition(id));}
    private static boolean active(String id){return SkillBookScreen.active(definition(id));}
    private static void contained(){check(screen().insideWindow(),"Original skill window clipped after resize");}

    public static boolean tick(int tick,Consumer<String> shot) throws Exception {
        var mc=Minecraft.getInstance();
        if(tick==800){
            var uuid=mc.player.getUUID();mc.getSingleplayerServer().execute(()->{
                try{
                    var p=mc.getSingleplayerServer().getPlayerList().getPlayer(uuid);var r=RpgServer.get(p.server);
                    for(var s:java.util.List.of(skill(LEARN,"原界面验收招式",false),skill(A,"甲奇穴",true),skill(B,"乙奇穴",true)))r.library.publish(s,r.library.revision(s.id));
                    var c=r.character(p);c.skillRanks.remove(LEARN);c.skillRanks.remove(A);c.skillRanks.remove(B);c.mastery.remove(LEARN);c.talents.remove(GROUP);c.talentPlans.clear();c.talentPlan=1;c.cultivation=100;
                    check(r.reload(),"Fixture library reload failed");r.grantProgress(p,0,0);prepared=true;
                }catch(Exception ex){serverFailure=ex.toString();}
            });
        }
        if(tick==840){
            check(prepared&&serverFailure.isEmpty(),"Skill fixture was not prepared: "+serverFailure);check(rank(LEARN)==0,"Learning fixture was already learned");
            mc.setScreen(SkillBookScreen.create(LEARN));contained();
        }
        if(tick==850){shot.accept("jx3-original-skill-panel.png");}
        if(tick==860){click(screen().skillLearnHit(LEARN));}
        if(tick==875){check(rank(LEARN)==1&&RpgClient.state.get("cultivation").getAsLong()==97,"Original plus widget did not learn/pay on the server: "+RpgClient.message);}
        if(tick==890){click(screen().skillLearnHit(LEARN));}
        if(tick==905){check(rank(LEARN)==2&&RpgClient.state.get("cultivation").getAsLong()==92,"Original plus widget did not upgrade/pay on the server: "+RpgClient.message);}
        if(tick==920){
            var s=screen();var hit=s.skillHit(LEARN);var bar=Jx3Hud.rectangle(HudSettings.get(),com.ultimate_kevin.mirror_moon_engine.rpg.model.HudLayout.Part.SECONDARY,s.width,s.height);
            double x=hit.x()+hit.width()/2d,y=hit.y()+hit.height()/2d,dx=bar.x()+(7*24+12)*bar.scale(),dy=bar.y()+12*bar.scale();
            s.mouseClicked(x,y,0);s.mouseDragged(dx,dy,0,dx-x,dy-y);s.mouseReleased(dx,dy,0);
        }
        if(tick==940){check(RpgClient.slot(15)!=null&&RpgClient.slot(15).id.equals(LEARN),"Original skill drag did not equip real server slot 15");shot.accept("jx3-original-skill-learned.png");}
        if(tick==950){click(screen().talentHit(GROUP));}
        if(tick==960){click(screen().choiceHit(A));}
        if(tick==975){check(rank(A)==1&&active(A)&&RpgClient.state.get("cultivation").getAsLong()==89,"Original talent picker did not learn/activate A");screen().keyPressed(GLFW.GLFW_KEY_ESCAPE,0,0);}
        if(tick==985){press("保存");}
        if(tick==1000){check(RpgClient.state.getAsJsonArray("talentPlans").asList().stream().anyMatch(v->v.getAsInt()==1),"Original preset save did not synchronize");}
        if(tick==1010){click(screen().talentHit(GROUP));}
        if(tick==1020){click(screen().choiceHit(B));}
        if(tick==1035){check(rank(B)==1&&active(B)&&!active(A)&&RpgClient.state.get("cultivation").getAsLong()==86,"Talent picker did not enforce server mutual exclusion");shot.accept("jx3-original-talent-picker.png");}
        if(tick==1045){screen().keyPressed(GLFW.GLFW_KEY_ESCAPE,0,0);}
        if(tick==1055){click(screen().presetHit(2));}
        if(tick==1070){press("保存");}
        if(tick==1085){check(RpgClient.state.get("talentPlan").getAsInt()==2,"Preset 2 did not save on the server");}
        if(tick==1095){click(screen().presetHit(1));}
        if(tick==1110){check(RpgClient.state.get("talentPlan").getAsInt()==1&&active(A)&&!active(B),"Original numbered preset button did not restore A atomically");}
        if(tick==1120){press("奇穴");}
        if(tick==1140){shot.accept("jx3-original-talents-restored.png");}
        if(tick==1150){GLFW.glfwSetWindowSize(mc.getWindow().getWindow(),960,600);mc.options.guiScale().set(3);mc.resizeDisplay();}
        if(tick==1170){contained();shot.accept("jx3-original-skills-960x600.png");}
        if(tick==1180){GLFW.glfwSetWindowSize(mc.getWindow().getWindow(),1260,720);mc.options.guiScale().set(4);mc.resizeDisplay();}
        if(tick==1200){contained();shot.accept("jx3-original-skills-scale4.png");}
        if(tick==1220){check(screen().keyPressed(GLFW.GLFW_KEY_P,0,0)&&mc.screen==null,"Original skill P close failed");}
        if(tick==1230){mc.setScreen(SkillBookScreen.create(LEARN));}
        if(tick==1250){check(rank(LEARN)==2&&active(A)&&!active(B)&&RpgClient.slot(15).id.equals(LEARN),"Skill reopen lost server choices/loadout");}
        if(tick==1260){
            var uuid=mc.player.getUUID();mc.getSingleplayerServer().execute(()->{
                var p=mc.getSingleplayerServer().getPlayerList().getPlayer(uuid);var r=RpgServer.get(p.server);var c=r.character(p);
                verified=r.skillRank(p,LEARN)==2&&r.skillRank(p,A)==1&&r.skillRank(p,B)==1&&c.cultivation==86&&c.talentPlan==1&&A.equals(c.talents.get(GROUP))
                        &&A.equals(c.talentPlans.get(1).get(GROUP))&&B.equals(c.talentPlans.get(2).get(GROUP))&&LEARN.equals(c.loadout.get(15))
                        &&p.getInventory().items.stream().filter(i->i.is(net.minecraft.world.item.Items.DIAMOND)).mapToInt(net.minecraft.world.item.ItemStack::getCount).sum()==36&&p.inventoryMenu.getCarried().isEmpty();
            });
        }
        if(tick==1290){
            check(verified,"Authoritative skill/preset/payment/backpack verification failed");
            Files.writeString(mc.gameDirectory.toPath().toAbsolutePath().normalize().getParent().resolve("build/jx3-backpack-client-result.txt"),
                    "\nOriginal skill stage PASS: NewSkillPanel assets/INI templates; original UITex v1/v2/check-box/preset art; real learning 0->1->2 with payments 100->97->92; drag to actual server slot 15; learn two alternatives 92->89->86 and enforce mutual exclusion; save original numbered presets 1/2 and atomically restore 1; reopen server state; 960x600 and 1260x720/GUI-scale4; server still conserved 36 diamonds.\nStill pending: physical input/IME, full application skill persistence, multiplayer, original game comparison, original school-specific backgrounds and special effects.\n",java.nio.file.StandardOpenOption.APPEND);
            if(Boolean.getBoolean("mirrorMoon.jx3Physical")){
                mc.options.guiScale().set(3);mc.resizeDisplay();mc.setScreen(RpgInventoryScreen.create(mc.player));
                mc.getWindow().setTitle("镜月 · 剑网三 UI 实测（独立测试存档）");
            }
            return !Boolean.getBoolean("mirrorMoon.jx3Party");
        }
        if(tick>=1300&&Boolean.getBoolean("mirrorMoon.jx3Party"))return Jx3PartyValidation.tick(tick,shot);
        return false;
    }
}
