package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.mod.Mod;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.HudLayout;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillCodec;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgServer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.Villager;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryUtil;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

/** Independent framebuffer comparison of real full/low/partial server health and source name fitting. */
public final class Jx3UnitHudValidation {
    private static final String PREFIX="姓名对齐检查需要按原宽度省略显示";
    private static final String TEAM="jx3_ui_name52";
    private static final String LONG_TARGET="目标名称自动宽度校验甲乙丙丁戊己庚辛壬癸";
    private static HudLayout hud,probe;
    private static int gui,oldTarget,targetId;
    private static float health;
    private static boolean invulnerable;
    private static UUID target;
    private static String team;
    private static long copper;
    private static List<String> loadout;
    private static int actorId;
    private static UUID partyActor;
    private static final List<UUID> actors=new ArrayList<>();
    private static final List<Map<String,Object>> metrics=new ArrayList<>();
    private static final List<Roi> full=new ArrayList<>(),low=new ArrayList<>();
    record Roi(String unit,int x,int y,int height,double expectedEdge,int[] rgba) {}
    private static void check(boolean value,String message){if(!value)throw new IllegalStateException(message);}
    private static void server(Consumer<ServerPlayer> action)throws Exception {
        var mc=Minecraft.getInstance();mc.getSingleplayerServer().submit(()->{action.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID()));return null;}).get();
    }
    private static final class Probe extends Jx3ScaledScreen {
        Probe(){super(Component.literal("Original player and target HUD"));}
        @Override protected void initContents(){}
        @Override protected void renderContents(GuiGraphics g,int mx,int my,float partial){g.fill(0,0,width,height,0xFF16232F);Jx3Hud.render(g,partial,probe,false);
            g.drawString(Jx3UiSkin.font(187),"田田田",10,80,0xFFFFFFFF,false);}
        @Override public boolean isPauseScreen(){return false;}
    }
    private static void setHealth(float value)throws Exception {
        server(p->{p.setHealth(value);((LivingEntity)p.serverLevel().getEntity(target)).setHealth(value);});
    }
    private static int[] read(int x,int top,int width,int height){
        var framebuffer=Minecraft.getInstance().getMainRenderTarget();int before=GL11.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING),buffer=GL11.glGetInteger(GL11.GL_READ_BUFFER);
        var pixels=MemoryUtil.memAlloc(width*height*4);
        try{
            GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER,framebuffer.frameBufferId);GL11.glReadBuffer(GL30.GL_COLOR_ATTACHMENT0);
            GL11.glReadPixels(x,framebuffer.height-top-height,width,height,GL11.GL_RGBA,GL11.GL_UNSIGNED_BYTE,pixels);
            int[] result=new int[width*height*4];
            for(int row=0;row<height;row++)for(int column=0;column<width;column++)for(int channel=0;channel<4;channel++)
                result[(row*width+column)*4+channel]=Byte.toUnsignedInt(pixels.get(((height-1-row)*width+column)*4+channel));
            return result;
        }finally{MemoryUtil.memFree(pixels);GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER,before);GL11.glReadBuffer(buffer);}
    }
    private static List<Roi> capture(){
        var s=(Probe)Minecraft.getInstance().screen;double pixels=s.viewport.scale()*Minecraft.getInstance().getWindow().getGuiScale();
        var result=new ArrayList<Roi>();
        for(var part:List.of(HudLayout.Part.PLAYER,HudLayout.Part.TARGET)){
            String name=part==HudLayout.Part.PLAYER?"player":"target";var source=Jx3UiSkin.layout(name).rectangle("Image_Health",0,0);
            var frame=Jx3Hud.rectangleDesign(probe,part,s.width,s.height);
            double edge=(frame.x()+(source.x()+source.width()*13d/20)*.5*frame.scale())*pixels;
            int x=(int)Math.ceil(edge-.5)-1,y=(int)Math.floor((frame.y()+source.y()*.5*frame.scale())*pixels)-3;
            int height=(int)Math.ceil(source.height()*.5*frame.scale()*pixels)+6;
            result.add(new Roi(name,x,y,height,edge,read(x,y,2,height)));
        }
        return result;
    }
    private static int difference(int[] a,int[] b,int offset){int max=0;for(int c=0;c<3;c++)max=Math.max(max,Math.abs(a[offset+c]-b[offset+c]));return max;}
    private static boolean rgb(int[] data,int at,int color){return Math.abs(data[at]-(color>>16&255))<=2&&Math.abs(data[at+1]-(color>>8&255))<=2&&Math.abs(data[at+2]-(color&255))<=2;}
    private static int guiWhiteReference() {
        // The unchanged shader multiplies vertex RGB by lightmap and ColorModulator.
        // A direct white draw bypasses name/FontColor selection and measures that transform
        // in the same completed frame; RenderType has already cleared Sampler2 by tick time.
        var s=(Probe)Minecraft.getInstance().screen;double pixels=s.viewport.scale()*Minecraft.getInstance().getWindow().getGuiScale();
        var data=read((int)(8*pixels),(int)(78*pixels),(int)Math.ceil(32*pixels),(int)Math.ceil(14*pixels));
        int r=0,g=0,b=0,count=0;
        for(int i=0;i<data.length;i+=4)if(data[i]>200&&data[i+1]>200&&data[i+2]>200&&Math.abs(data[i]-data[i+1])<=2&&Math.abs(data[i+1]-data[i+2])<=2){
            r=Math.max(r,data[i]);g=Math.max(g,data[i+1]);b=Math.max(b,data[i+2]);count++;
        }
        check(count>20,"Independent white glyph calibration missing");return r<<16|g<<8|b;
    }
    private static int lit(int color,int light) {
        return (((color>>16&255)*(light>>16&255)+127)/255)<<16
                |(((color>>8&255)*(light>>8&255)+127)/255)<<8|((color&255)*(light&255)+127)/255;
    }
    private static void targetName(String phase,int expectedColor,boolean overflow,Consumer<String> shot)throws Exception {
        var mc=Minecraft.getInstance();var entity=(LivingEntity)Mod.lockOnTarget;check(entity!=null,"Real target name entity missing");
        var s=(Probe)mc.screen;double pixels=s.viewport.scale()*mc.getWindow().getGuiScale();
        var source=Jx3UiSkin.layout("target");var parent=source.rectangle("Handle_Name",0,0);
        var frame=Jx3Hud.rectangleDesign(probe,HudLayout.Part.TARGET,s.width,s.height);
        String name=entity.getDisplayName().getString();double width=Jx3UiSkin.font(187).getSplitter().stringWidth(name),height=Jx3UiSkin.fontHeight(187);
        double left=(frame.x()+(parent.x()*.5+(parent.width()*.5-width)*.5)*frame.scale())*pixels;
        double top=(frame.y()+(parent.y()*.5+(parent.height()*.5-height)*.5)*frame.scale())*pixels;
        double parentLeft=(frame.x()+parent.x()*.5*frame.scale())*pixels,parentRight=parentLeft+parent.width()*.5*frame.scale()*pixels;
        int x=(int)Math.floor(left)-2,y=(int)Math.floor(top)-2,w=(int)Math.ceil(width*frame.scale()*pixels)+4,h=(int)Math.ceil(height*frame.scale()*pixels)+4;
        var data=read(x,y,w,h);int colored=0,outside=0,outline=0,leftOutside=0,rightOutside=0;
        int light=guiWhiteReference(),framebufferColor=lit(expectedColor,light),framebufferOutline=lit(0x262626,light);
        for(int i=0;i<data.length;i+=4){
            if(rgb(data,i,framebufferColor)){colored++;double column=x+(i/4%w)+.5;if(column<parentLeft){outside++;leftOutside++;}else if(column>=parentRight){outside++;rightOutside++;}}
            if(rgb(data,i,framebufferOutline))outline++;
        }
        check(colored>20,"Original SetFontColor did not reach actual "+phase+" target glyph pixels: "+colored);
        check(outline>10,"Original target187 outline was lost in "+phase);
        if(overflow){check(name.equals(LONG_TARGET),"Real long target name did not synchronize");check(width>parent.width()*.5&&leftOutside>10&&rightOutside>10,"Implicit target name was incorrectly clipped or not centered: "+leftOutside+"/"+rightOutside);}
        check(Jx3OriginalText.line(source,"Text_Target",name,(float)width).text().equals(name),"Autosized target name unexpectedly ellipsized");
        metrics.add(Map.of("phase",phase,"font",187,"name",name,"measuredWidth",width,"parentWidth",parent.width()*.5,"colors",Map.of("sourceRgb",expectedColor&0xFFFFFF,"calibrationWhiteRgb",light,"expectedFramebufferRgb",framebufferColor),
                "matchingPixels",colored,"matchingPixelsOutsideParent",outside,"outlinePixels",outline,"outsideColumns",Map.of("left",leftOutside,"right",rightOutside)));
        Files.writeString(mc.gameDirectory.toPath().getParent().resolve("build/ui-port/unit-hud-native-metrics.json"),SkillCodec.GSON.toJson(metrics));
        shot.accept("jx3-unit-name-"+phase+".png");
    }
    private static void compare(String phase,Consumer<String> shot)throws Exception {
        var current=capture();var rows=new ArrayList<Map<String,Object>>();
        for(int i=0;i<current.size();i++){
            var p=current.get(i);var a=full.get(i);var b=low.get(i);int matching=0,eligible=0;
            for(int y=0;y<p.height();y++){
                int inside=y*8,outside=inside+4;
                if(difference(a.rgba(),b.rgba(),inside)>20&&difference(a.rgba(),b.rgba(),outside)>20){
                    eligible++;
                    if(difference(p.rgba(),a.rgba(),inside)<=3&&difference(p.rgba(),b.rgba(),outside)<=3)matching++;
                }
            }
            rows.add(Map.of("unit",p.unit(),"edge",p.expectedEdge(),"insideColumn",p.x(),"eligibleRows",eligible,"matchingRows",matching,"full",a,"low",b,"partial",p));
            check(matching>=2,"Fractional "+p.unit()+" health edge lost a framebuffer pixel: "+matching+"/"+eligible);
        }
        var s=(Probe)Minecraft.getInstance().screen;double pixels=s.viewport.scale()*Minecraft.getInstance().getWindow().getGuiScale();
        var name=Jx3UiSkin.layout("player").rectangle("Text_Player",0,0);int x=(int)Math.floor(name.x()*.5*pixels),y=(int)Math.floor(name.y()*.5*pixels);
        int w=(int)Math.ceil(name.width()*.5*pixels),h=(int)Math.ceil(name.height()*.5*pixels);var data=read(x,y,w,h);int yellow=0;
        int light=guiWhiteReference();for(int i=0;i<data.length;i+=4)if(rgb(data,i,lit(0xFFFF00,light)))yellow++;
        check(yellow>20,"Actual player name still renders with the parent default font/color");
        String fullName=Minecraft.getInstance().player.getDisplayName().getString();check(fullName.startsWith(PREFIX),"Real scoreboard prefix did not reach client name");
        var fitted=Jx3OriginalText.line(Jx3UiSkin.layout("player"),"Text_Player",fullName,name.width()*.5f);
        check(fitted.text().equals(PREFIX.substring(0,11)+"…"),"Original player190px name fitting changed: "+fitted.text());
        metrics.add(Map.of("phase",phase,"uiScale",HudSettings.get().uiScale,"guiScale",Minecraft.getInstance().options.guiScale().get(),"healthEdges",rows,"playerNameFont",16,"playerNameYellowPixels",yellow,"playerNameFitted",fitted.text(),"calibrationWhiteRgb",light));
        Files.writeString(Minecraft.getInstance().gameDirectory.toPath().getParent().resolve("build/ui-port/unit-hud-native-metrics.json"),SkillCodec.GSON.toJson(metrics));
        shot.accept("jx3-unit-hud-"+phase+".png");
    }
    public static boolean tick(int tick,Consumer<String> shot)throws Exception {
        var mc=Minecraft.getInstance();
        if(tick==20){
            hud=SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(HudSettings.get()),HudLayout.class);probe=SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(hud),HudLayout.class);probe.jx3LayoutVersion=5;
            for(var p:probe.parts.values())p.visible=false;
            for(var part:List.of(HudLayout.Part.PLAYER,HudLayout.Part.TARGET)){var p=probe.parts.get(part);p.visible=true;p.originalAnchor=false;p.scale=1;p.x=part==HudLayout.Part.PLAYER?0:.6;p.y=0;}
            gui=mc.options.guiScale().get();oldTarget=Mod.lockOnTarget==null?-1:Mod.lockOnTarget.getId();HudSettings.get().uiScale=1;probe.uiScale=1;mc.options.guiScale().set(2);mc.resizeDisplay();
            server(p->{check(p.getMaxHealth()==20,"HUD fixture requires the real20-health validation player");health=p.getHealth();invulnerable=p.isInvulnerable();p.setInvulnerable(true);
                var r=RpgServer.get(p.server);copper=r.character(p).copper;loadout=List.copyOf(r.character(p).loadout);
                team=p.getTeam()==null?null:p.getTeam().getName();var board=p.serverLevel().getScoreboard();var t=board.addPlayerTeam(TEAM);t.setPlayerPrefix(Component.literal(PREFIX));board.addPlayerToTeam(p.getScoreboardName(),t);
                var mob=new Villager(EntityType.VILLAGER,p.serverLevel());mob.moveTo(p.position().add(2,0,0));mob.setNoAi(true);mob.setInvulnerable(true);mob.setCustomName(Component.literal("血条浮点验证目标"));p.serverLevel().addFreshEntity(mob);target=mob.getUUID();targetId=mob.getId();p.setHealth(20);});
            mc.setScreen(new Probe());
        }
        if(tick==35){Mod.lockOnTarget=mc.level.getEntity(targetId);check(Mod.lockOnTarget!=null,"Actual target entity did not synchronize");}
        if(tick==45){full.clear();full.addAll(capture());shot.accept("jx3-unit-hud-full-gui2.png");setHealth(1);}
        if(tick==60){low.clear();low.addAll(capture());setHealth(13);}
        if(tick==75)compare("partial-gui2",shot);
        if(tick==85){mc.options.guiScale().set(4);mc.resizeDisplay();setHealth(20);}
        if(tick==100){full.clear();full.addAll(capture());setHealth(1);}
        if(tick==115){low.clear();low.addAll(capture());setHealth(13);}
        if(tick==130)compare("partial-gui4",shot);
        if(tick==140){HudSettings.get().uiScale=1.25;probe.uiScale=1.25;mc.resizeDisplay();setHealth(20);}
        if(tick==155){full.clear();full.addAll(capture());setHealth(1);}
        if(tick==170){low.clear();low.addAll(capture());setHealth(13);}
        if(tick==185)compare("partial-gui4-ui125",shot);
        if(tick==195)server(p->p.serverLevel().getEntity(target).setCustomName(Component.literal(LONG_TARGET)));
        if(tick==210)targetName("neutral-long",0xFFFF00,true,shot);
        if(tick==215)server(p->{var mob=new net.minecraft.world.entity.monster.Zombie(EntityType.ZOMBIE,p.serverLevel());mob.moveTo(p.position().add(3,0,0));mob.setNoAi(true);mob.setInvulnerable(true);mob.setCustomName(Component.literal("敌方姓名"));p.serverLevel().addFreshEntity(mob);actors.add(mob.getUUID());actorId=mob.getId();});
        if(tick==230){Mod.lockOnTarget=mc.level.getEntity(actorId);check(Mod.lockOnTarget!=null,"Real enemy entity did not synchronize");}
        if(tick==245)targetName("enemy",0xFF0000,false,shot);
        if(tick==250)server(p->{var mob=new Villager(EntityType.VILLAGER,p.serverLevel());mob.moveTo(p.position().add(4,0,0));mob.setNoAi(true);mob.setInvulnerable(true);mob.setCustomName(Component.literal("友方姓名"));p.serverLevel().addFreshEntity(mob);p.getScoreboard().addPlayerToTeam(mob.getScoreboardName(),p.getScoreboard().getPlayerTeam(TEAM));actors.add(mob.getUUID());actorId=mob.getId();});
        if(tick==265){Mod.lockOnTarget=mc.level.getEntity(actorId);check(Mod.lockOnTarget!=null&&mc.player.isAlliedTo(Mod.lockOnTarget),"Real allied entity/team did not synchronize");}
        if(tick==280)targetName("ally",0x00C848,false,shot);
        if(tick==285)server(p->{
            var member=new net.minecraftforge.common.util.FakePlayer(p.serverLevel(),new com.mojang.authlib.GameProfile(UUID.randomUUID(),"Jx3NameParty"));
            member.moveTo(p.getX()+5,p.getY(),p.getZ(),0,0);member.setNoGravity(true);member.setInvulnerable(true);
            p.connection.send(new net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket(net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket.Action.ADD_PLAYER,member));
            p.serverLevel().addNewPlayer(member);RpgServer.get(p.server).trainingReset(member);p.getScoreboard().addPlayerToTeam(member.getScoreboardName(),p.getScoreboard().getPlayerTeam(TEAM));
            actors.add(member.getUUID());partyActor=member.getUUID();actorId=member.getId();
            // This isolated probe bypasses normal target/watch input. Send the actual
            // server roster through the production packet instead of fabricating client state.
            RpgServer.get(p.server).sendParty(p);});
        if(tick==310){Mod.lockOnTarget=mc.level.getEntity(actorId);check(Mod.lockOnTarget!=null,"Real party entity did not synchronize");}
        if(tick==330){check(RpgClient.PARTY.stream().anyMatch(m->m.get("uuid").getAsString().equals(partyActor.toString())),"Real server party snapshot did not arrive");targetName("party",0x7E7EFF,false,shot);}
        if(tick==345){server(p->{var r=RpgServer.get(p.server);check(r.character(p).copper==copper&&r.character(p).loadout.equals(loadout),"HUD source geometry changed wallet/skill backend");
            p.setInvulnerable(invulnerable);p.setHealth(health);var mob=p.serverLevel().getEntity(target);if(mob!=null)mob.discard();
            for(var id:actors){var actor=p.serverLevel().getEntity(id);if(actor instanceof ServerPlayer member)r.logout(member);if(actor!=null)actor.discard();}
            p.connection.send(new net.minecraft.network.protocol.game.ClientboundPlayerInfoRemovePacket(List.of(partyActor)));
            var board=p.serverLevel().getScoreboard();board.removePlayerFromTeam(p.getScoreboardName());if(team!=null)board.addPlayerToTeam(p.getScoreboardName(),board.getPlayerTeam(team));board.removePlayerTeam(board.getPlayerTeam(TEAM));r.sendParty(p);});
            mc.setScreen(null);HudSettings.set(hud);HudSettings.save();mc.options.guiScale().set(gui);mc.resizeDisplay();Mod.lockOnTarget=oldTarget<0?null:mc.level.getEntity(oldTarget);}
        if(tick==365){check(RpgClient.PARTY.stream().noneMatch(m->m.get("uuid").getAsString().equals(partyActor.toString())),"Party fixture remained in restored roster");Files.writeString(mc.gameDirectory.toPath().getParent().resolve("build/jx3-unit-hud-client-result.txt"),"PASS\nReal server player/target20->1->13 health retains fractional framebuffer fill edge at GUI2/4 UI1/1.25;player child16 has190px ellipsis and original selfFFFF00 through the actual same-frame white glyph calibration. Actual target child187 long name autosizes wider than parent,with colored glyph pixels outside both parent limits and original gray outline. Real enemyFF0000,scoreboard ally00C848 and server-snapshot party7E7EFF glyph pixels pass after independent same-frame white glyph calibration. Wallet/custom skill loadout preserved;targets,roster and settings cleaned up. Original fake-ally/SM/camp predicates,cloud/shield states/avatar and full HUD/UI remain pending;this uses one native client plus server FakePlayer,not external TCP multiplayer.\n");return true;}
        return false;
    }
}
