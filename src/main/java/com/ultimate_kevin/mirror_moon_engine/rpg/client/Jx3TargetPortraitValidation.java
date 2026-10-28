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
import net.minecraft.world.entity.Mob;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryUtil;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

/** Actual HUD output versus independently chosen original frame/bounds and source child order. */
public final class Jx3TargetPortraitValidation {
    private static final int REFERENCE_Y=90,BASELINE_Y=180;
    private static final String LONG_NAME="目标名称覆盖头像层级校验甲乙丙丁戊己庚辛";
    private record Case(String name,EntityType<?> type,int frame) {}
    private static final List<Case> CASES=List.of(
            new Case("humanoid",EntityType.VILLAGER,47),new Case("hostile-humanoid",EntityType.PILLAGER,57),
            new Case("undead",EntityType.ZOMBIE,54),new Case("beast",EntityType.SHEEP,50),
            new Case("mechanical",EntityType.IRON_GOLEM,52),new Case("ghost",EntityType.VEX,67),
            new Case("critter",EntityType.BAT,65),new Case("unknown",EntityType.SLIME,64));
    private static final List<UUID> created=new ArrayList<>();
    private static final List<Map<String,Object>> metrics=new ArrayList<>();
    private static HudLayout saved,probe;
    private static int gui,oldTarget,actorId,expectedFrame;
    private static boolean layer,invulnerable;
    private static long copper;
    private static List<String> loadout;
    private static void check(boolean value,String message){if(!value)throw new IllegalStateException(message);}
    private static void server(Consumer<ServerPlayer> action)throws Exception {
        var mc=Minecraft.getInstance();mc.getSingleplayerServer().submit(()->{action.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID()));return null;}).get();
    }
    private static void spawn(Case c,String name)throws Exception {
        expectedFrame=c.frame();
        server(p->{var entity=c.type().create(p.serverLevel());check(entity instanceof Mob,"Portrait fixture is not a mob");
            var mob=(Mob)entity;mob.moveTo(p.position().add(3,0,0));mob.setNoAi(true);mob.setNoGravity(true);mob.setInvulnerable(true);
            mob.setCustomName(Component.literal(name));p.serverLevel().addFreshEntity(mob);actorId=mob.getId();created.add(mob.getUUID());});
    }
    private static void select(){Mod.lockOnTarget=Minecraft.getInstance().level.getEntity(actorId);check(Mod.lockOnTarget instanceof LivingEntity,"Actual portrait target did not synchronize");}
    private static final class Probe extends Jx3ScaledScreen {
        Probe(){super(Component.literal("Original NPC portrait reference"));}
        @Override protected void initContents(){}
        @Override public boolean isPauseScreen(){return false;}
        @Override protected void renderContents(GuiGraphics g,int mx,int my,float partial){
            g.fill(0,0,width,height,0xFF16232F);Jx3Hud.render(g,partial,probe,false);
            reference(g,REFERENCE_Y,layer);if(layer)reference(g,BASELINE_Y,false);
        }
    }
    private static void sourceImage(GuiGraphics g,String section,String sprite) {
        var source=Jx3UiSkin.layout("target");var art=Jx3UiSkin.sprite(sprite);
        var r=source.rectangle(section,art.width,art.height);
        Jx3OriginalImage.draw(g,sprite,source.number(section,"ImageType",0),source.number(section,"Alpha",255),
                r.x()*.5f,r.y()*.5f,r.width()*.5f,r.height()*.5f,.5f);
    }
    private static void reference(GuiGraphics g,int dy,boolean name) {
        var s=(Probe)Minecraft.getInstance().screen;var frame=Jx3Hud.rectangleDesign(probe,HudLayout.Part.TARGET,s.width,s.height);
        g.pose().pushPose();g.pose().translate(frame.x(),frame.y()+dy,0);g.pose().scale(frame.scale(),frame.scale(),1);
        for(String part:List.of("Image_TarRedManaBg1","Image_TarRedManaBg2","Image_TarRedManaBg3"))sourceImage(g,part,"target/"+part.toLowerCase(java.util.Locale.ROOT));
        // Expected frames come from the case's literal original table value, not the selector under test.
        sourceImage(g,"Image_Target","target/portrait/npc_"+expectedFrame);
        if(name&&Mod.lockOnTarget instanceof LivingEntity entity){
            var r=Jx3UiSkin.layout("target").rectangle("Handle_Name",0,0);String text=entity.getDisplayName().getString();
            double measured=Jx3UiSkin.font(187).getSplitter().stringWidth(text);
            float x=(float)(Math.floor((r.x()*.5+(r.width()*.5-measured)*.5)*2)*.5);
            float y=(float)(Math.floor((r.y()*.5+(r.height()*.5-Jx3UiSkin.fontHeight(187))*.5)*2)*.5);
            // Draw text after the independent source portrait, matching the original INI order.
            g.drawString(Jx3UiSkin.font(187),text,x,y,0xFFFFFF00,false);
        }
        g.pose().popPose();
    }
    private static int[] read(int x,int top,int width,int height){
        var target=Minecraft.getInstance().getMainRenderTarget();int before=GL11.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING),buffer=GL11.glGetInteger(GL11.GL_READ_BUFFER);
        var bytes=MemoryUtil.memAlloc(width*height*4);
        try{
            GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER,target.frameBufferId);GL11.glReadBuffer(GL30.GL_COLOR_ATTACHMENT0);
            GL11.glReadPixels(x,target.height-top-height,width,height,GL11.GL_RGBA,GL11.GL_UNSIGNED_BYTE,bytes);
            int[] data=new int[width*height*4];for(int row=0;row<height;row++)for(int column=0;column<width;column++)for(int c=0;c<4;c++)
                data[(row*width+column)*4+c]=Byte.toUnsignedInt(bytes.get(((height-1-row)*width+column)*4+c));return data;
        }finally{MemoryUtil.memFree(bytes);GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER,before);GL11.glReadBuffer(buffer);}
    }
    private static int diff(int[] a,int[] b,int i){int delta=0;for(int c=0;c<4;c++)delta=Math.max(delta,Math.abs(a[i+c]-b[i+c]));return delta;}
    private static void compare(String phase,Consumer<String> shot)throws Exception {
        var mc=Minecraft.getInstance();var s=(Probe)mc.screen;var frame=Jx3Hud.rectangleDesign(probe,HudLayout.Part.TARGET,s.width,s.height);
        double pixels=s.viewport.scale()*mc.getWindow().getGuiScale();var r=Jx3UiSkin.layout("target").rectangle("Image_Target",0,0);
        double top=layer?16:r.y()*.5,height=layer?4:r.height()*.5;
        int x=(int)Math.floor((frame.x()+r.x()*.5*frame.scale())*pixels),y=(int)Math.floor((frame.y()+top*frame.scale())*pixels);
        int w=(int)Math.ceil(r.width()*.5*frame.scale()*pixels),h=(int)Math.ceil(height*frame.scale()*pixels),offset=(int)Math.round(REFERENCE_Y*pixels);
        var actual=read(x,y,w,h);var expected=read(x,y+offset,w,h);int bad=0,max=0,named=0;
        for(int i=0;i<actual.length;i+=4){int error=diff(actual,expected,i);max=Math.max(max,error);if(error>2)bad++;}
        if(layer){var baseline=read(x,y+(int)Math.round(BASELINE_Y*pixels),w,h);
            for(int i=0;i<expected.length;i+=4)if(diff(expected,baseline,i)>10&&expected[i]>220&&expected[i+1]>220&&expected[i+2]<30)named++;
            check(named>20,"Long name did not produce independent foreground pixels over portrait");}
        metrics.add(Map.of("phase",phase,"expectedFrame",expectedFrame,"uiScale",HudSettings.get().uiScale,"guiScale",mc.options.guiScale().get(),
                "roi",List.of(x,y,w,h),"referenceOffset",offset,"comparedPixels",w*h,"badPixels",bad,"maxChannelError",max,"nameForegroundPixels",named));
        Files.writeString(mc.gameDirectory.toPath().getParent().resolve("build/ui-port/target-portrait-native-metrics.json"),SkillCodec.GSON.toJson(metrics));
        check(bad==0,"Original portrait frame/bounds/layer mismatch in "+phase+": "+bad+" pixels,max="+max);
        shot.accept("jx3-target-portrait-"+phase+".png");
    }
    public static boolean tick(int tick,Consumer<String> shot)throws Exception {
        var mc=Minecraft.getInstance();
        if(tick==20){
            saved=SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(HudSettings.get()),HudLayout.class);probe=SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(saved),HudLayout.class);probe.jx3LayoutVersion=5;
            for(var p:probe.parts.values())p.visible=false;var target=probe.parts.get(HudLayout.Part.TARGET);target.visible=true;target.originalAnchor=false;target.x=0;target.y=0;target.scale=1;
            gui=mc.options.guiScale().get();oldTarget=Mod.lockOnTarget==null?-1:Mod.lockOnTarget.getId();HudSettings.get().uiScale=1;probe.uiScale=1;mc.options.guiScale().set(2);mc.resizeDisplay();
            server(p->{invulnerable=p.isInvulnerable();p.setInvulnerable(true);var r=RpgServer.get(p.server);copper=r.character(p).copper;loadout=List.copyOf(r.character(p).loadout);});
            spawn(CASES.get(0),"头像校验");mc.setScreen(new Probe());
        }
        for(int i=0;i<CASES.size();i++){
            int start=20+i*30;var c=CASES.get(i);
            if(i>0&&tick==start)spawn(c,"头像校验");
            if(tick==start+10)select();
            if(tick==start+25)compare(c.name()+"-gui2",shot);
        }
        if(tick==270){mc.options.guiScale().set(4);mc.resizeDisplay();}
        if(tick==285)compare("unknown-gui4",shot);
        if(tick==300){HudSettings.get().uiScale=1.25;probe.uiScale=1.25;mc.resizeDisplay();}
        if(tick==315)compare("unknown-ui125-gui4",shot);
        if(tick==330){layer=true;spawn(CASES.get(0),LONG_NAME);}
        if(tick==340)select();
        if(tick==355)compare("name-front-ui125-gui4",shot);
        if(tick==370){HudSettings.get().uiScale=1;probe.uiScale=1;mc.options.guiScale().set(2);mc.resizeDisplay();}
        if(tick==385)compare("name-front-gui2",shot);
        if(tick==400){server(p->{var r=RpgServer.get(p.server);check(r.character(p).copper==copper&&r.character(p).loadout.equals(loadout),"Portrait UI changed existing wallet/skills");
            for(var id:created){var entity=p.serverLevel().getEntity(id);if(entity!=null)entity.discard();}p.setInvulnerable(invulnerable);});
            mc.setScreen(null);HudSettings.set(saved);HudSettings.save();mc.options.guiScale().set(gui);mc.resizeDisplay();Mod.lockOnTarget=oldTarget<0?null:mc.level.getEntity(oldTarget);}
        if(tick==420){Files.writeString(mc.gameDirectory.toPath().getParent().resolve("build/jx3-target-portrait-client-result.txt"),
                "PASS\nEight actual server NPC types select original47/57/54/50/52/67/65/64 frames in original20,32,55,55 control. Actual HUD RGBA matches independently chosen original source reference at GUI2/4 UI1/1.25. Long-name foreground matches source image-before-name order over the portrait at both scales. Wallet/custom skill loadout preserved;entities/settings restored. Original model-specific portrait files,player miniature avatar,full NPC definitions/relations and complete UI/hardware/TCP remain pending.\n");return true;}
        return false;
    }
}
