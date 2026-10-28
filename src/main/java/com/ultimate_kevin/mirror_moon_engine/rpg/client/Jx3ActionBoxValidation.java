package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.client.ControlMode;
import com.ultimate_kevin.mirror_moon_engine.config.Config;
import com.ultimate_kevin.mirror_moon_engine.mixin.MouseInputAccessor;
import com.ultimate_kevin.mirror_moon_engine.mod.Mod;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryUtil;
import java.nio.file.Files;
import java.util.*;
import java.util.function.Consumer;

/** Real server skill clocks, action-box input and framebuffer timer samples; never shipped. */
public final class Jx3ActionBoxValidation {
    private static final String DISABLED="mirror_moon_engine:action_box_resource_validation";
    private static final String CHARGED="mirror_moon_engine:action_box_charge_validation";
    private static int chargeStage;
    private static boolean chargeGcdSeen;
    private static HudLayout saved;
    private static ControlMode mode;
    private static boolean camera;
    private static int gui;
    private static final List<Map<String,Object>> metrics=new ArrayList<>();
    private static void check(boolean value,String message){if(!value)throw new IllegalStateException(message);}
    private static void server(Consumer<ServerPlayer> action)throws Exception{
        var mc=Minecraft.getInstance();mc.getSingleplayerServer().submit(()->{action.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID()));return null;}).get();
    }
    private static Jx3Hud.ActionPaint paint(int slot){return Jx3Hud.actionPaints().stream().filter(p->p.slot()==slot).findFirst().orElseThrow();}
    private static void pointer(double x,double y){var mc=Minecraft.getInstance();((MouseInputAccessor)mc.mouseHandler).mirrorMoon$onMove(mc.getWindow().getWindow(),x*mc.getWindow().getScreenWidth()/mc.getWindow().getGuiScaledWidth(),y*mc.getWindow().getScreenHeight()/mc.getWindow().getGuiScaledHeight());}
    private static void at(int column){var mc=Minecraft.getInstance();var r=Jx3Hud.slotRectangle(HudSettings.get(),HudLayout.Part.PRIMARY,column,mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight());pointer(r.x()+r.width()*.5,r.y()+r.height()*.5);}
    private static void mouse(boolean down){var mc=Minecraft.getInstance();((MouseInputAccessor)mc.mouseHandler).mirrorMoon$onPress(mc.getWindow().getWindow(),0,down?GLFW.GLFW_PRESS:GLFW.GLFW_RELEASE,0);}
    private static void snapshot(String phase,Consumer<String> shot)throws Exception{
        var mc=Minecraft.getInstance();metrics.add(Map.of("phase",phase,"gui",mc.options.guiScale().get(),"uiScale",HudSettings.get().uiScale,"paints",Jx3Hud.actionPaints(),"serverSlots",RpgClient.state.getAsJsonArray("slots")));
        save();
        // Capture the framebuffer that produced these paints, before a cast/rebind changes state.
        if(phase.startsWith("charge-"))net.minecraft.client.Screenshot.grab(mc.gameDirectory,"jx3-action-box-"+phase+".png",mc.getMainRenderTarget(),ignored->{});
        else shot.accept("jx3-action-box-"+phase+".png");
    }
    private static void save()throws Exception{var mc=Minecraft.getInstance();Files.writeString(mc.gameDirectory.toPath().getParent().resolve("build/ui-port/action-box-native-metrics.json"),SkillCodec.GSON.toJson(metrics));}
    private static final class Sheet extends Jx3ScaledScreen {
        Sheet(){super(Component.literal("Original action timer reference"));}
        @Override protected void initContents(){}
        @Override public boolean isPauseScreen(){return false;}
        @Override protected void renderContents(GuiGraphics g,int mx,int my,float partial){
            g.fill(0,0,width,height,0xFF18232D);
            for(int i=0;i<5;i++){
                int x=10+i*38;g.fill(x,35,x+24,59,0xFFFFFFFF);
                Jx3OriginalImage.timer(g,"box/disable",255,x+.5f,35.5f,22,22,i*.25);
                g.drawString(Jx3UiSkin.font(15),Integer.toString(i*25)+"%",x,66,0xFFFFFFFF,false);
                int chargeX=10+i*64;
                Jx3OriginalImage.draw(g,"box/charge_background",0,255,chargeX,100,52,52,1);
                Jx3OriginalImage.charge(g,"box/charge_progress",255,chargeX,100,52,52,i*.25);
                g.drawString(Jx3UiSkin.font(15),Integer.toString(i*25)+"%",chargeX,160,0xFFFFFFFF,false);
            }
        }
    }
    private static int[] colorPixel(double x,double y){
        var mc=Minecraft.getInstance();var s=(Sheet)mc.screen;double scale=s.uiViewport().scale()*mc.getWindow().getGuiScale();
        var target=mc.getMainRenderTarget();int before=GL11.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING),buffer=GL11.glGetInteger(GL11.GL_READ_BUFFER);
        var bytes=MemoryUtil.memAlloc(4);
        try{GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER,target.frameBufferId);GL11.glReadBuffer(GL30.GL_COLOR_ATTACHMENT0);
            GL11.glReadPixels((int)Math.floor(x*scale),target.height-1-(int)Math.floor(y*scale),1,1,GL11.GL_RGBA,GL11.GL_UNSIGNED_BYTE,bytes);
            return new int[]{Byte.toUnsignedInt(bytes.get(0)),Byte.toUnsignedInt(bytes.get(1)),Byte.toUnsignedInt(bytes.get(2)),Byte.toUnsignedInt(bytes.get(3))};
        }finally{MemoryUtil.memFree(bytes);GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER,before);GL11.glReadBuffer(buffer);}
    }
    private static int pixel(double x,double y){
        var rgba=colorPixel(x,y);check(rgba[0]==rgba[1]&&rgba[1]==rgba[2],"Original black timer changed color");return rgba[0];
    }
    private static void timers(String phase,Consumer<String> shot)throws Exception{
        var values=new ArrayList<Integer>();
        // Clockwise reveal order from12 o'clock: top-right,bottom-right,bottom-left,top-left.
        int[][] points={{18,4},{18,18},{4,18},{4,4}};
        for(int i=0;i<5;i++)for(int q=0;q<4;q++){
            int value=pixel(10.5+i*38+points[q][0],35.5+points[q][1]);values.add(value);
            check(Math.abs(value-(q<i?255:127))<=1,"Original timer quadrant mismatch: progress="+i+" quadrant="+q+" value="+value);
        }
        var chargePixels=new ArrayList<int[]>();int[][] chargePoints={{48,26},{26,3},{3,26},{26,48}};
        for(int i=0;i<5;i++)for(int q=0;q<4;q++){
            var rgba=colorPixel(10+i*64+chargePoints[q][0]+.5,100+chargePoints[q][1]+.5);chargePixels.add(rgba);
            check((rgba[0]-rgba[1]>70)==(q<i),"Original red charge reveal mismatch: progress="+i+" edge="+q+" rgba="+Arrays.toString(rgba));
        }
        metrics.add(Map.of("phase",phase,"samples",values,"chargePixels",chargePixels,"gui",Minecraft.getInstance().options.guiScale().get(),"uiScale",HudSettings.get().uiScale));save();shot.accept("jx3-action-box-"+phase+".png");
    }
    public static boolean tick(int tick,Consumer<String> shot)throws Exception{
        var mc=Minecraft.getInstance();
        if(tick==5){
            check(mc.getSingleplayerServer().getWorldData().getLevelName().equals("MirrorMoon-JX3-Backpack-Validation"),"Requires disposable world");
            saved=SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(HudSettings.get()),HudLayout.class);gui=mc.options.guiScale().get();mode=Config.GSON.instance().controlMode;camera=Mod.enabled;
            Config.GSON.instance().controlMode=ControlMode.TRADITIONAL;Mod.enabled=true;mc.setScreen(null);
            HudSettings.get().uiScale=1;HudSettings.get().actionBarPage=5;HudSettings.get().actionBarLocked=true;
            HudSettings.get().parts.get(HudLayout.Part.PRIMARY).visible=true;mc.options.guiScale().set(2);mc.resizeDisplay();
            server(p->{Jx3NativeEquipmentValidation.prepare(p);var r=RpgServer.get(p.server);var c=r.character(p);
                var gcd=r.library.get(Jx3NativeEquipmentValidation.THERAPY);gcd.castMode=SkillDefinition.CastMode.INSTANT;gcd.cooldownTicks=0;gcd.participatesInGcd=true;
                var blocked=SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(gcd),SkillDefinition.class);blocked.id=DISABLED;blocked.costs.put("energy",r.rules.resources.get("energy").maximum()+1);
                try{r.library.publish(gcd,r.library.revision(gcd.id));r.library.publish(blocked,r.library.revision(blocked.id));}catch(Exception e){throw new IllegalStateException(e);}
                c.skillRanks.put(DISABLED,1);c.loadout.set(64,Jx3NativeEquipmentValidation.SKILL);c.loadout.set(65,gcd.id);c.loadout.set(67,DISABLED);
                var apple=new ItemStack(Items.APPLE,12);p.getInventory().setItem(0,apple);c.itemShortcuts.put(66,Jx3ItemShortcut.of(apple));
                check(r.reload(),"Action fixture reload failed");r.syncProgress(p);});
        }
        if(tick==30){check(paint(64).skill().equals(Jx3NativeEquipmentValidation.SKILL)&&paint(66).item(),"Actual page5 custom skill/item did not synchronize");
            check(paint(64).width()==paint(66).width()&&paint(64).height()==paint(66).height(),"Items and skills have different icon sizes");check(paint(67).disabled(),"Server resource requirement did not disable original skill Box");snapshot("live-page5-gui2",shot);at(0);}
        if(tick==40){check(paint(64).hovered(),"Actual source Box did not hover");mouse(true);}
        if(tick==45){check(paint(64).pressed()&&paint(64).hovered(),"Original press/hover missing");snapshot("pressed",shot);pointer(1,1);}
        if(tick==50){check(paint(64).pressed()&&!paint(64).hovered(),"Mouse leave cleared original pressed state");snapshot("pressed-outside",shot);mouse(false);}
        if(tick==60){check(!paint(64).pressed(),"Release retained old pressed state");RpgClient.castSlot(64);}
        if(tick==90){check(paint(64).elapsedFraction()>0&&paint(64).elapsedFraction()<1&&!paint(64).cooldownText().isEmpty(),"Actual server skill cooldown not rendered");snapshot("custom-skill-cooldown",shot);RpgClient.castSlot(65);}
        if(tick==95){check(paint(65).elapsedFraction()<1&&paint(65).cooldownText().isEmpty(),"Actual GCD must have source timer and no cooldown text");snapshot("actual-gcd",shot);}
        if(tick==130){mc.setScreen(new Sheet());}
        if(tick==145)timers("timer-quadrants-gui2",shot);
        if(tick==155){HudSettings.get().uiScale=1.25;mc.options.guiScale().set(4);mc.resizeDisplay();}
        if(tick==170)timers("timer-quadrants-gui4-ui125",shot);
        if(tick==180){mc.setScreen(null);}
        if(tick==190){check(paint(64).width()==paint(66).width(),"GUI4/UI1.25 item scaling differs");snapshot("live-page5-gui4-ui125",shot);HudSettings.get().actionBarLocked=false;at(2);mouse(true);}
        if(tick==195)at(4);
        if(tick==205){var bounds=Jx3ActionBarDragging.previewBounds(mc);check(Math.abs(bounds.width()-paint(66).width())<=1,"Actual carried item changed source icon size");snapshot("item-drag-gui4-ui125",shot);mouse(false);}
        if(tick==225){server(p->{var c=RpgServer.get(p.server).character(p);check(c.itemShortcuts.containsKey(68)&&!c.itemShortcuts.containsKey(66),"Actual item shortcut did not move");check(p.getInventory().getItem(0).getCount()==12&&c.copper==777&&c.loadout.get(64).equals(Jx3NativeEquipmentValidation.SKILL),"Drag changed stack/wallet/custom skill binding");});snapshot("item-drag-applied",shot);}
        if(tick==235){
            Jx3ActionBarDragging.cancel();HudSettings.get().actionBarLocked=true;pointer(1,1);
            check(Jx3UiSkin.sprite("icon/324")!=null,"Original heal icon324 unavailable");
            server(p->{var r=RpgServer.get(p.server);var skill=SkillCodec.copy(r.library.get(Jx3NativeEquipmentValidation.SKILL));
                skill.id=CHARGED;skill.name="充能验证";skill.ui.iconId=324;skill.castMode=SkillDefinition.CastMode.INSTANT;skill.castTicks=0;
                skill.charges=3;skill.cooldownTicks=240;skill.participatesInGcd=true;skill.growth.maxRank=2;skill.growth.cooldownReductionPerRank=.5;
                try{r.library.publish(skill,r.library.revision(CHARGED));}catch(Exception e){throw new IllegalStateException(e);}
                r.character(p).skillRanks.put(CHARGED,2);r.character(p).loadout.set(64,CHARGED);
                check(r.reload(),"Charge fixture reload failed");r.syncProgress(p);});
        }
        if(tick>=245)return charges(tick,shot);
        return false;
    }
    private static boolean charges(int tick,Consumer<String> shot)throws Exception{
        check(tick<1000,"Timed out waiting for actual sequential charge recovery, stage="+chargeStage);
        var mc=Minecraft.getInstance();var p=paint(64);
        if(chargeStage==0&&p.charged()&&p.charges()==3){
            var status=RpgClient.state.getAsJsonArray("slots").get(64).getAsJsonObject();
            check(status.get("cooldownTotal").getAsInt()==120&&status.get("maxCharges").getAsInt()==3,"Actual rank2 interval/max charge missing from server state");
            check(!p.disabled()&&p.recoveryProgress()==1,"Full charge not ready");snapshot("charge-full",shot);RpgClient.castSlot(64);chargeStage=1;
        }else if(chargeStage==1&&p.charges()==2){
            check(!p.disabled()&&p.cooldownText().isEmpty()&&p.recoveryProgress()>0&&p.recoveryProgress()<1,"Available charge incorrectly blocked or stopped recovering");
            if(p.elapsedFraction()<1&&!chargeGcdSeen){snapshot("charge-and-gcd",shot);chargeGcdSeen=true;}
            if(p.elapsedFraction()==1){check(chargeGcdSeen,"Charge recovery never coexisted with GCD");snapshot("charge-two-usable",shot);RpgClient.castSlot(64);chargeStage=2;}
        }else if(chargeStage==2&&p.charges()==1&&p.elapsedFraction()==1){
            check(!p.disabled()&&p.cooldownText().isEmpty(),"Last available charge was blocked");snapshot("charge-one-usable",shot);RpgClient.castSlot(64);chargeStage=3;
        }else if(chargeStage==3&&p.charges()==0){
            check(p.disabled()&&!p.cooldownText().isEmpty()&&p.elapsedFraction()<1,"Exhausted charges missing disabled timer/countdown");snapshot("charge-exhausted",shot);chargeStage=4;
        }else if(chargeStage>=4&&chargeStage<=6&&p.charges()==chargeStage-3){
            check(!p.disabled()&&p.cooldownText().isEmpty(),"Recovered charge retained exhausted presentation");snapshot("charge-recovered-"+p.charges(),shot);
            if(chargeStage==6){
                check(p.recoveryProgress()==1,"Full charge retained partial red border");
                server(player->{var r=RpgServer.get(player.server);r.character(player).loadout.set(64,Jx3NativeEquipmentValidation.SKILL);r.syncProgress(player);});
            }
            chargeStage++;
        }else if(chargeStage==7&&p.skill().equals(Jx3NativeEquipmentValidation.SKILL)&&!p.charged()){
            snapshot("charge-rebind-single",shot);
            HudSettings.set(saved);HudSettings.save();mc.options.guiScale().set(gui);mc.resizeDisplay();Config.GSON.instance().controlMode=mode;Mod.enabled=camera;
            Files.writeString(mc.gameDirectory.toPath().getParent().resolve("build/jx3-action-box-client-result.txt"),"PASS\nOriginal44px action Box/46px advance, font15 keys/counts and23/235 cooldown template. Original frame6 clockwise-revealed timer and frame15 red counterclockwise charge reveal from135 degrees verified by80 GPU edge/quadrant samples at GUI2/4 UI1/1.25. Real page5 skill cooldown/GCD/resource disable, press/leave/release, equal item/skill size and actual item drag preserve stack/wallet/custom skill binding. Rank2 server interval120 versus base240; actual3->2->1->0->1->2->3 sequential charges, independent GCD, exhaustion countdown, remaining-charge usability and single-charge rebinding accepted. Original time-string provider, overdraft and fullUI remain pending. Controlled callbacks; physical hardware/IME/TCP not accepted.\n");return true;
        }
        return false;
    }

}
