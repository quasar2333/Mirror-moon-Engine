package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.MirrorMoonEngine;
import com.ultimate_kevin.mirror_moon_engine.mod.Mod;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgServer;
import net.minecraft.client.*;
import net.minecraft.client.gui.screens.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.*;
import net.minecraft.world.level.levelgen.*;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.loading.FMLEnvironment;
import java.nio.file.*;
import java.util.*;

/** Opt-in full catalog render exercise in a disposable development world, excluded from release jars. */
@net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid=MirrorMoonEngine.MOD_ID,value=Dist.CLIENT)
public final class FormPreviewCapture {
    private static final String WORLD="MirrorMoon-Form-Validation";
    private static boolean opened,started,done;private static int ticks,worldTicks,index=-1,finishFrames;private static String capture;private static int renderWait;
    private static List<SkillDefinition> forms;private static int y;private static SkillDefinition current;
    private static String world(){return switch(System.getProperty("mirrorMoon.forms","")){case "studio"->"MirrorMoon-Studio-Validation";case "jx3"->"MirrorMoon-JX3-Backpack-Validation";case "feedback"->"MirrorMoon-Feedback-Validation";case "customer"->Boolean.getBoolean("mirrorMoon.uiMount")?"MirrorMoon-UI-Mount-Validation":Boolean.getBoolean("mirrorMoon.combatTarget")?"MirrorMoon-Combat-Target-Validation":Boolean.getBoolean("mirrorMoon.skillDeletion")?"MirrorMoon-Deletion-Validation":Boolean.getBoolean("mirrorMoon.modelDummy")?"MirrorMoon-Model-Validation":"MirrorMoon-Customer-Validation";default->WORLD;};}
    private static boolean enabled(){return System.getProperty("mirrorMoon.forms")!=null&&(!FMLEnvironment.production||Boolean.getBoolean("mirrorMoon.productionValidation"));}
    private static void log(String m){com.mojang.logging.LogUtils.getLogger().info("Form validation: {}",m);}
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent e){
        if(!enabled()||e.phase!=TickEvent.Phase.END||done)return;var mc=Minecraft.getInstance();
        if(!opened&&mc.screen!=null&&(mc.screen instanceof TitleScreen||mc.screen.getClass().getSimpleName().equals("AccessibilityOnboardingScreen"))&&mc.getOverlay()==null&&++ticks>40){
            opened=true;forms=WorkshopFiles.examples().stream().filter(s->s.id.contains(":forms/")).toList();
            if(!Set.of("world","quick","studio","feedback","customer","jx3").contains(System.getProperty("mirrorMoon.forms"))){mc.setScreen(new SkillEditorScreen(forms.get(0)));shot("forms-workshop-offline.png");done=true;return;}
            var flow=mc.createWorldOpenFlows();if(Files.exists(mc.gameDirectory.toPath().resolve("saves/"+world()+"/level.dat")))flow.loadLevel(mc.screen,world());
            else{var rules=new GameRules();rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(false,null);rules.getRule(GameRules.RULE_DAYLIGHT).set(false,null);flow.createFreshLevel(world(),new LevelSettings(world(),GameType.SURVIVAL,false,net.minecraft.world.Difficulty.NORMAL,true,rules,WorldDataConfiguration.DEFAULT),new WorldOptions(20260930L,false,false),r->r.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions());}
        }
        if(mc.player==null||!RpgClient.ready||mc.getSingleplayerServer()==null)return;
        if(!started){started=true;mc.options.pauseOnLostFocus=false;mc.getTutorial().setStep(net.minecraft.client.tutorial.TutorialSteps.NONE);Mod.setEnabled(mc,true);Mod.yaw=-25;Mod.pitch=33;Mod.zoom=2;if(!System.getProperty("mirrorMoon.forms").equals("jx3"))HudSettings.set(new HudLayout());
            var uuid=mc.player.getUUID();mc.getSingleplayerServer().execute(()->{var server=mc.getSingleplayerServer();var p=server.getPlayerList().getPlayer(uuid);var level=p.serverLevel();level.setDayTime(6000);y=level.getHeight(Heightmap.Types.MOTION_BLOCKING,0,0);p.connection.teleport(.5,y,.5,0,0);
                for(var old:level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class,p.getBoundingBox().inflate(40),m->m.getName().getString().contains("试招木人")||m.getName().getString().equals("快捷施法与高度木人")))old.discard();
                for(int xx=-9;xx<=9;xx++)for(int zz=-4;zz<=14;zz++)level.setBlock(new net.minecraft.core.BlockPos(xx,y-1,zz),(xx>=-2&&xx<=2?net.minecraft.world.level.block.Blocks.SMOOTH_SANDSTONE:net.minecraft.world.level.block.Blocks.DEEPSLATE_TILES).defaultBlockState(),3);
                var dummy=net.minecraft.world.entity.EntityType.HUSK.create(level);dummy.moveTo(.5,y,6.5,180,0);dummy.setNoAi(true);dummy.setSilent(true);dummy.setPersistenceRequired();dummy.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(1024);dummy.setHealth(1024);dummy.setCustomName(net.minecraft.network.chat.Component.literal("试招木人"));dummy.setCustomNameVisible(true);level.addFreshEntity(dummy);var runtime=RpgServer.get(server);runtime.trainingReset(p);int[] loadout={0,1,6,10,15,20,40,42,45,23,31,35,36,37,38,39};for(int i=0;i<loadout.length;i++)runtime.equip(p,new RpgNetwork.Equip(i,forms.get(loadout[i]).id));log("prepared, catalog="+forms.size());
            });
        }
        worldTicks++;
        if(System.getProperty("mirrorMoon.forms").equals("jx3")){try{done=Jx3BackpackValidation.tick(worldTicks,FormPreviewCapture::shot);}catch(Throwable failure){log("JX3 BACKPACK CHECK FAILED tick="+worldTicks+": "+failure);shot("jx3-backpack-failure.png");done=true;try{Files.writeString(mc.gameDirectory.toPath().toAbsolutePath().normalize().getParent().resolve("build/jx3-backpack-client-result.txt"),"FAIL tick="+worldTicks+": "+failure);}catch(Exception ignored){}}return;}
        if(Set.of("feedback","customer").contains(System.getProperty("mirrorMoon.forms"))){
            try{done=System.getProperty("mirrorMoon.forms").equals("customer")?CustomerFeedbackValidation.tick(worldTicks,y,FormPreviewCapture::shot):FeedbackValidation.tick(worldTicks,y,FormPreviewCapture::shot);}
            catch(Throwable failure){log("FEEDBACK CLIENT CHECK FAILED tick="+worldTicks+": "+failure);shot("feedback-client-failure.png");done=true;try{Files.writeString(mc.gameDirectory.toPath().toAbsolutePath().normalize().getParent().resolve("build/"+System.getProperty("mirrorMoon.forms")+"-client-result.txt"),"FAIL tick="+worldTicks+": "+failure);}catch(Exception ignored){}}
            return;
        }
        if(System.getProperty("mirrorMoon.forms").equals("studio")){
            mc.getToasts().clear();
            if(worldTicks==25){var uuid=mc.player.getUUID();mc.getSingleplayerServer().execute(()->{var p=mc.getSingleplayerServer().getPlayerList().getPlayer(uuid);var runtime=RpgServer.get(p.server);var stats=runtime.character(p).stats;stats.level=15;runtime.setStats(p,stats);runtime.character(p).skillRanks.keySet().removeIf(k->k.contains(":growth/"));runtime.character(p).mastery.clear();runtime.character(p).talents.clear();runtime.character(p).talentPlans.clear();runtime.character(p).lockedInventory.clear();runtime.grantCurrency(p,234567-runtime.character(p).copper);runtime.grantProgress(p,0,500);p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_SWORD));p.getInventory().clearContent();p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_SWORD));p.getInventory().setItem(9,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND,23));p.getInventory().setItem(11,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND,13));p.getInventory().setItem(12,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.APPLE,12));p.getInventory().setItem(15,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.POTION));p.getInventory().setItem(19,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_CHESTPLATE));p.inventoryMenu.broadcastChanges();});}
            if(worldTicks==55){log("studio shaders="+EffectShaders.ready());mc.setScreen(new WorkshopPreviewScreen(new SkillEditorScreen(forms.get(50)),forms.get(50),()->{}));shot("studio-preview.png");}
            if(worldTicks==65)shot("studio-preview-impact.png");
            if(worldTicks==90){var skill=RpgClient.LIBRARY.get("mirror_moon_engine:growth/thunder");mc.setScreen(new RequirementsScreen(new SkillEditorScreen(skill),"释放条件",skill.castRequirements,true,v->{}));shot("studio-requirements.png");}
            if(worldTicks==120){var skill=RpgClient.LIBRARY.get("mirror_moon_engine:growth/crescent");mc.setScreen(new GrowthEditorScreen(new SkillEditorScreen(skill),skill.growth,v->{}));shot("studio-growth.png");}
            if(worldTicks==150){mc.setScreen(new SkillBookScreen());shot("studio-skill-book.png");}
            if(worldTicks==180){mc.setScreen(new CharacterScreen());shot("studio-character.png");}
            if(worldTicks==210){mc.setScreen(RpgInventoryScreen.create(mc.player));shot("studio-inventory.png");}
            if(worldTicks==240){mc.setScreen(new VisualEditorScreen(new SkillEditorScreen(forms.get(42)),forms.get(42).visual,v->{}));shot("studio-material.png");}
            if(worldTicks==275){mc.setScreen(new HudLayoutScreen());shot("studio-hud-layout.png");}
            if(worldTicks==310){mc.setScreen(null);shot("studio-world.png");}
            if(worldTicks>=340)try{studioActions();}catch(Throwable failure){log("STUDIO UI CHECK FAILED tick="+worldTicks+": "+failure+"; buttons="+mc.screen.children().stream().filter(c->c instanceof net.minecraft.client.gui.components.Button).map(c->((net.minecraft.client.gui.components.Button)c).getMessage().getString()).toList());shot("studio-ui-failure.png");done=true;try{Files.writeString(mc.gameDirectory.toPath().toAbsolutePath().normalize().getParent().resolve("build/studio-ui-result.txt"),"FAIL: "+failure);}catch(Exception ignored){}}return;
        }

        if(worldTicks==55){for(var entity:mc.level.entitiesForRendering())if(entity.getName().getString().equals("试招木人"))Mod.lockOnTarget=entity;log("shaders loaded="+EffectShaders.ready()+", jade UI="+EffectShaders.uiReady());mc.setScreen(new SkillEditorScreen(forms.get(50)));shot("forms-workshop.png");}
        if(worldTicks==66)shot("forms-workshop-impact.png");
        if(worldTicks==90){mc.setScreen(new FormLibraryScreen(mc.screen,forms.get(50),s->{}));shot("forms-library.png");}
        if(worldTicks==120){mc.setScreen(new VisualEditorScreen(new SkillEditorScreen(forms.get(0)),forms.get(0).visual,v->{}));shot("forms-visual-editor.png");}
        if(worldTicks==150){mc.setScreen(new AnimationEditorScreen(new SkillEditorScreen(forms.get(0)),forms.get(0).motion,forms.get(0).hitbox,(motion,box)->{}));shot("forms-player-animation.png");}
        if(worldTicks==175){mc.setScreen(new EventRulesScreen(new SkillEditorScreen(WorkshopFiles.recipes().get(51)),WorkshopFiles.recipes().get(51),0,f->{}));shot("forms-event-rules.png");}
        if(worldTicks==205){mc.setScreen(new SkillEditorScreen(WorkshopFiles.recipes().get(96)));shot("forms-recipe-workshop.png");}
        if(worldTicks<240)return;
        int phase=(worldTicks-240)%100,slot=(worldTicks-240)/100;
        if(slot>=(System.getProperty("mirrorMoon.forms").equals("quick")?3:forms.size())){if(!done){done=true;mc.setScreen(new SkillBookScreen());shot("forms-skill-book.png");try{Path result=mc.gameDirectory.toPath().toAbsolutePath().normalize().getParent().resolve("build/forms-validation-result.txt");Files.createDirectories(result.getParent());Files.writeString(result,"RENDERED "+(System.getProperty("mirrorMoon.forms").equals("quick")?3:forms.size())+" presets; five effect shaders="+EffectShaders.ready()+"; jade UI shader="+EffectShaders.uiReady()+"; screenshots in run-forge/screenshots. Visual review and gameplay tests are separate gates.\n");}catch(Exception ex){log("result file failed: "+ex.getMessage());}log("CATALOG RENDER EXERCISE COMPLETE");}return;}
        if(phase==0){index=System.getProperty("mirrorMoon.forms").equals("quick")?new int[]{0,42,50}[slot]:slot;current=forms.get(index);var form=current;mc.setScreen(null);SkillEffects.clear();PlayerAnimations.clear();var uuid=mc.player.getUUID();mc.getSingleplayerServer().execute(()->{var server=mc.getSingleplayerServer();var p=server.getPlayerList().getPlayer(uuid);var runtime=RpgServer.get(server);runtime.trainingReset(p);p.setHealth(10);p.connection.teleport(.5,y,.5,0,0);p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND,form.category.contains("剑")?new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_SWORD):net.minecraft.world.item.ItemStack.EMPTY);runtime.equip(p,new RpgNetwork.Equip(0,form.id));for(var mob:p.serverLevel().getEntitiesOfClass(net.minecraft.world.entity.Mob.class,p.getBoundingBox().inflate(20),m->m.getName().getString().equals("试招木人"))){mob.setHealth(mob.getMaxHealth());mob.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);mob.moveTo(.5,y,6.5,180,0);}});}
        if(phase==5){mc.getToasts().clear();try{var timer=net.minecraft.client.gui.Gui.class.getDeclaredField("toolHighlightTimer");timer.setAccessible(true);timer.setInt(mc.gui,0);}catch(ReflectiveOperationException ignored){}RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.Cast(0,Mod.lockOnTarget==null?-1:Mod.lockOnTarget.getId(),.5,y,6.5));log("cast "+current.id);}
        boolean projectile=current.effects.stream().anyMatch(fx->fx.type==SkillDefinition.EffectType.PROJECTILE);
        if(phase==(projectile?12:20))shot("form-"+current.id.substring(current.id.lastIndexOf('/')+1)+".png");
        if(index==50&&phase==16)shot("forms-combo-impact.png");
    }
    private static void check(boolean condition,String message){if(!condition)throw new IllegalStateException(message);}
    private static void field(String label,String value){var screen=Minecraft.getInstance().screen;var input=screen.children().stream().filter(c->c instanceof net.minecraft.client.gui.components.EditBox e&&e.getMessage().getString().equals(label)).map(c->(net.minecraft.client.gui.components.EditBox)c).findFirst().orElseThrow();screen.setFocused(input);input.setFocused(true);input.setValue(value);}
    private static double[] xy(double x,double y){var screen=Minecraft.getInstance().screen;if(!(screen instanceof WorkshopScreen))return new double[]{x,y};double scale=Math.min(screen.width/1000d,screen.height/600d);return new double[]{(screen.width-1000*scale)/2+x*scale,(screen.height-600*scale)/2+y*scale};}
    private static void click(double x,double y){var screen=Minecraft.getInstance().screen;var point=xy(x,y);screen.mouseClicked(point[0],point[1],0);screen.mouseReleased(point[0],point[1],0);}
    private static void press(String label){var button=Minecraft.getInstance().screen.children().stream().filter(c->c instanceof net.minecraft.client.gui.components.Button b&&b.getMessage().getString().startsWith(label)).map(c->(net.minecraft.client.gui.components.Button)c).findFirst().orElseThrow(()->new IllegalStateException("Button missing: "+label));check(button.active,"Button disabled: "+label);click(button.getX()+button.getWidth()/2d,button.getY()+button.getHeight()/2d);}
    private static void drag(double x,double y,double endX,double endY){var screen=Minecraft.getInstance().screen;var a=xy(x,y);var b=xy(endX,endY);screen.mouseClicked(a[0],a[1],0);screen.mouseDragged(b[0],b[1],0,b[0]-a[0],b[1]-a[1]);screen.mouseReleased(b[0],b[1],0);}
    private static void slot(int index){var mc=Minecraft.getInstance();var screen=(net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?>)mc.screen;var filter=screen.children().stream().filter(c->c instanceof net.minecraft.client.gui.components.EditBox).map(c->(net.minecraft.client.gui.components.EditBox)c).findFirst().orElseThrow();var slot=screen.getMenu().slots.stream().filter(s->s.container==mc.player.getInventory()&&s.getContainerSlot()==index).findFirst().orElseThrow();click(screen.getGuiLeft()+slot.x+8,screen.getGuiTop()+slot.y+8);}
    private static void studioActions()throws Exception{var mc=Minecraft.getInstance();String crescent="mirror_moon_engine:growth/crescent",thunder="mirror_moon_engine:growth/thunder";
        if(worldTicks==340){for(var entity:mc.level.entitiesForRendering())if(entity.getName().getString().equals("试招木人"))Mod.lockOnTarget=entity;mc.setScreen(new SkillBookScreen());field("搜索武学","追月剑诀");}
        if(worldTicks==345)click(165,147);if(worldTicks==350)press("学习招式");
        if(worldTicks==360)check(SkillBookScreen.rank(RpgClient.LIBRARY.get(crescent))==1,"Learning acknowledgement missing");
        if(worldTicks==365)drag(166,148,149,470);
        if(worldTicks==375){check(RpgClient.slot(0)!=null&&RpgClient.slot(0).id.equals(crescent),"Drag equip failed");mc.setScreen(null);}
        if(worldTicks==380||worldTicks==460||worldTicks==540)RpgClient.castSlot(0);
        if(worldTicks==560){mc.setScreen(new SkillBookScreen());field("搜索武学","追月剑诀");}
        if(worldTicks==565)click(165,147);if(worldTicks==575)press("升至 ");
        if(worldTicks==585){check(SkillBookScreen.rank(RpgClient.LIBRARY.get(crescent))==2,"Rank upgrade acknowledgement missing");shot("studio-ranked-skill.png");}
        if(worldTicks==590)field("搜索武学","玄雷剑诀");if(worldTicks==595)click(165,147);if(worldTicks==600)press("学习招式");
        if(worldTicks==610)drag(166,148,221,470);
        if(worldTicks==625){check(RpgClient.slot(1)!=null&&RpgClient.slot(1).id.equals(thunder),"Thunder equip failed");check(RpgClient.state.getAsJsonArray("buffs").asList().stream().anyMatch(v->v.getAsJsonObject().get("key").getAsString().equals("thunder_intent")&&v.getAsJsonObject().get("stacks").getAsInt()==3),"Hit-generated three-layer intent missing");mc.setScreen(null);RpgClient.castSlot(1);}
        if(worldTicks==640){check(RpgClient.state.getAsJsonArray("buffs").asList().stream().noneMatch(v->v.getAsJsonObject().get("key").getAsString().equals("thunder_intent")),"Root stack payment failed");shot("studio-earned-thunder.png");}
        if(worldTicks==660){mc.setScreen(new SkillBookScreen());press("奇穴");field("搜索武学","炎浪");}
        if(worldTicks==665)click(165,147);if(worldTicks==670)press("学习招式");if(worldTicks==680)press("保存到方案 1");
        if(worldTicks==690)field("搜索武学","霜华");if(worldTicks==695)click(222,147);if(worldTicks==700)press("学习招式");if(worldTicks==710)press("保存到方案 2");if(worldTicks==720)press("方案 1");
        if(worldTicks==735){check(SkillBookScreen.active(RpgClient.LIBRARY.get("mirror_moon_engine:growth/flame")),"Saved talent plan did not restore flame");check(!SkillBookScreen.active(RpgClient.LIBRARY.get("mirror_moon_engine:growth/frost")),"Inactive alternative stayed active");field("搜索武学","");shot("studio-talents.png");}
        if(worldTicks==760){mc.setScreen(RpgInventoryScreen.create(mc.player));field("搜索物品","diamond");check(mc.screen.keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_E,0,0)&&mc.screen instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?>,"Search E closed inventory");field("搜索物品","");press("锁定");}
        if(worldTicks==770)slot(9);if(worldTicks==785)press("整理");
        if(worldTicks==795){check(mc.player.getInventory().getItem(9).is(net.minecraft.world.item.Items.DIAMOND)&&mc.player.getInventory().getItem(9).getCount()==23,"Sort moved locked stack");slot(9);}
        if(worldTicks==805){press("锁定");press("堆叠");}
        if(worldTicks==820){int count=0,stacks=0;for(int i=9;i<36;i++)if(mc.player.getInventory().getItem(i).is(net.minecraft.world.item.Items.DIAMOND)){count+=mc.player.getInventory().getItem(i).getCount();stacks++;}check(count==36&&stacks==1,"Stack conservation failed count="+count+", stacks="+stacks);press("拆分");}
        if(worldTicks==830){for(int i=9;i<36;i++)if(mc.player.getInventory().getItem(i).is(net.minecraft.world.item.Items.DIAMOND)){slot(i);break;}}
        if(worldTicks==840){check(((net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?>)mc.screen).getMenu().getCarried().getCount()==18,"Native split did not pick up half");press("拆分");for(int i=9;i<36;i++)if(mc.player.getInventory().getItem(i).isEmpty()){slot(i);break;}}
        if(worldTicks==850){check(((net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?>)mc.screen).getMenu().getCarried().isEmpty(),"Split placement left cursor stack");press("整理");}
        if(worldTicks==865){check(mc.player.getInventory().items.stream().filter(stack->stack.is(net.minecraft.world.item.Items.DIAMOND)).mapToInt(net.minecraft.world.item.ItemStack::getCount).sum()==36,"Inventory UI lost items");shot("studio-inventory-organized.png");}
        if(worldTicks==885){mc.setScreen(new ChatScreen(""));press("队伍");check(mc.screen.children().stream().filter(c->c instanceof net.minecraft.client.gui.components.EditBox).map(c->(net.minecraft.client.gui.components.EditBox)c).anyMatch(e->e.getValue().startsWith("/teammsg ")),"Team channel did not set native input prefix");shot("studio-chat.png");}
        if(worldTicks==910){mc.setScreen(new WorkshopPreviewScreen(new SkillEditorScreen(forms.get(50)),forms.get(50),()->{}));field("自身生命 / %","80");press("暂停");press("碰撞范围");press("轨迹");drag(430,240,480,260);var point=xy(400,250);mc.screen.mouseScrolled(point[0],point[1],1);click(265,520);shot("studio-preview-inspection.png");}
        if(worldTicks==940){press("+1帧");shot("studio-preview-stepped.png");}
        if(worldTicks==970){done=true;Files.writeString(mc.gameDirectory.toPath().toAbsolutePath().normalize().getParent().resolve("build/studio-ui-result.txt"),"PASS\nUI input and real server acknowledgements: learned; drag-equipped; three casts generated intent; rank upgrade; three-stack root payment; independent talent presets saved/restored; inventory search E; lock/sort/stack/split conserved items; native team input; preview orbit/zoom/collision/path/scrub/step.\n");log("STUDIO UI CHECKS PASSED");}
    }
    private static void shot(String name){capture=name;renderWait=0;}
    @SubscribeEvent public static void render(TickEvent.RenderTickEvent e){if(!enabled()||e.phase!=TickEvent.Phase.END)return;var mc=Minecraft.getInstance();if(Set.of("feedback","customer").contains(System.getProperty("mirrorMoon.forms")))FeedbackRecorder.frame();if(done&&capture==null&&!Boolean.getBoolean("mirrorMoon.jx3Physical")&&++finishFrames==120){mc.stop();return;}if(capture==null||++renderWait<3)return;String name=capture;capture=null;Screenshot.grab(mc.gameDirectory,name,mc.getMainRenderTarget(),c->log("captured "+name));}
}
