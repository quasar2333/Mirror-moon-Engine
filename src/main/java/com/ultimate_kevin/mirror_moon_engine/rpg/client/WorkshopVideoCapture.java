package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.ultimate_kevin.mirror_moon_engine.MirrorMoonEngine;
import com.ultimate_kevin.mirror_moon_engine.mod.Mod;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgServer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.*;
import net.minecraft.world.level.levelgen.presets.*;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.loading.FMLEnvironment;
import org.lwjgl.glfw.GLFW;

import java.io.*;
import java.nio.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;

/** Continuous framebuffer recording and actual UI/network actions, confined to a development world. */
@net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid=MirrorMoonEngine.MOD_ID,value=Dist.CLIENT)
public final class WorkshopVideoCapture {
    private static final String SESSION=Long.toString(System.currentTimeMillis(),36);
    private static final String WORLD="MirrorMoon-RPG-Video-"+SESSION;
    private static final String ID="mirror_moon_engine:v_"+SESSION.substring(SESSION.length()-4);
    private static final int FPS=20, END=Boolean.getBoolean("mirrorMoon.videoV2")?164:151;
    private record Step(double at,String text,Runnable action) {}
    private record Frame(long index,byte[] data) {}
    private record Drag(Screen screen,double x0,double y0,double x1,double y1,long start,long end) {}
    private static final List<Step> steps=new ArrayList<>();
    private static final BlockingQueue<Frame> frames=new ArrayBlockingQueue<>(5);
    private static boolean opened,prepared,ready,recording,done,published,hit,enemyHit,interrupted,interruptRequested,healed;
    private static volatile boolean finished;
    private static volatile Throwable failure;
    private static int launchTicks,clientTicks,nextStep,width,height;
    private static long start,captured=-1,clickAt;
    private static double cursorX=-1,cursorY=-1;
    private static EditBox typing;private static String textToType="";private static int typed;
    private static Drag dragging;
    private static SkillEditorScreen editor;
    private static Path directory,icon;
    private static Process encoder;

    private static boolean enabled(){return !FMLEnvironment.production&&System.getProperty("mirrorMoon.video")!=null;}
    private static void log(String text){com.mojang.logging.LogUtils.getLogger().info("RPG video: {}",text);}
    private static double elapsed(){return (System.nanoTime()-start)/1e9;}
    private static Path project(String relative){return Minecraft.getInstance().gameDirectory.toPath().toAbsolutePath().normalize().getParent().resolve(relative);}
    private static void stage(double at,String caption,Runnable action){steps.add(new Step(at,caption,action));}

    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event){
        if(!enabled()||event.phase!=TickEvent.Phase.END||done)return;
        var mc=Minecraft.getInstance();
        if(!opened&&mc.screen!=null&&(mc.screen instanceof TitleScreen||mc.screen.getClass().getSimpleName().equals("AccessibilityOnboardingScreen"))&&mc.getOverlay()==null&&++launchTicks>35){
            opened=true;var flow=mc.createWorldOpenFlows();var path=mc.gameDirectory.toPath().resolve("saves/"+WORLD+"/level.dat");
            if(Files.exists(path))flow.loadLevel(mc.screen,WORLD);
            else{
                var rules=new GameRules();rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(false,null);
                rules.getRule(GameRules.RULE_DAYLIGHT).set(false,null);rules.getRule(GameRules.RULE_NATURAL_REGENERATION).set(false,null);
                flow.createFreshLevel(WORLD,new LevelSettings(WORLD,GameType.SURVIVAL,false,net.minecraft.world.Difficulty.NORMAL,true,rules,WorldDataConfiguration.DEFAULT),
                    new WorldOptions(20260930L,false,false),registries->registries.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions());
            }
        }
        if(mc.player==null||!RpgClient.ready||mc.getSingleplayerServer()==null)return;
        try{
            if(!prepared){prepared=true;prepareWorld();return;}
            if(!ready)return;
            if(!recording){if(++clientTicks<40)return;startRecording();buildSequence();recording=true;log("continuous capture started: "+width+"x"+height+" @ "+FPS+" fps");}
            clientTicks++;
            if(typing!=null&&clientTicks%2==0){
                if(typed<textToType.length())typing.charTyped(textToType.charAt(typed++),0);
                else typing=null;
            }
            if(dragging!=null){var d=dragging;double t=Math.min(1,(System.nanoTime()-d.start)/(double)(d.end-d.start));double x=d.x0+(d.x1-d.x0)*t,y=d.y0+(d.y1-d.y0)*t;
                d.screen.mouseDragged(x,y,0,x-cursorX,y-cursorY);cursorX=x;cursorY=y;
                if(t>=1){d.screen.mouseReleased(x,y,0);dragging=null;}
            }
            if(Mod.lockOnTarget==null)for(var e:mc.level.entitiesForRendering())if(e.getName().getString().equals("试剑 · 练功木人")){Mod.lockOnTarget=e;break;}
            if(Mod.lockOnTarget!=null&&clientTicks%10==0)RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.Watch(Mod.lockOnTarget.getId(),RpgClient.focusId));
            double time=elapsed();
            while(nextStep<steps.size()&&time>=steps.get(nextStep).at){var s=steps.get(nextStep++);log(String.format(Locale.ROOT,"%06.2fs %s",time,s.text.replace('\n',' ')));s.action.run();}
            if(!Boolean.getBoolean("mirrorMoon.videoV2")&&time>=140&&!interruptRequested&&Mod.lockOnTarget!=null){
                var watch=RpgClient.WATCHED.get(Mod.lockOnTarget.getId());
                if(watch!=null&&watch.has("cast")&&watch.getAsJsonObject("cast").has("total")){interruptRequested=true;RpgClient.castSlot(12);log("interrupt sent during a real NPC cast");}
            }
            if(interruptRequested&&!interrupted&&time<144&&Mod.lockOnTarget!=null){
                var watch=RpgClient.WATCHED.get(Mod.lockOnTarget.getId());
                if(watch!=null&&watch.has("buffs")&&watch.getAsJsonArray("buffs").asList().stream().anyMatch(b->b.getAsJsonObject().get("type").getAsString().equals("SILENCE"))
                        &&(!watch.has("cast")||!watch.getAsJsonObject("cast").has("total"))){interrupted=true;log("NPC interruption and silence acknowledged");}
            }
            if(time>=END)finish();
        }catch(Throwable ex){failure=ex;log("FAILED: "+ex);if(recording)finish();else done=true;}
    }

    private static void prepareWorld()throws Exception{
        var mc=Minecraft.getInstance();mc.options.pauseOnLostFocus=false;mc.options.framerateLimit().set(60);
        mc.getTutorial().setStep(net.minecraft.client.tutorial.TutorialSteps.NONE);HudSettings.set(new HudLayout());
        Mod.setEnabled(mc,true);Mod.yaw=0;Mod.pitch=45;Mod.zoom=2;
        var uuid=mc.player.getUUID();mc.getSingleplayerServer().execute(()->{
            var p=mc.getSingleplayerServer().getPlayerList().getPlayer(uuid);var level=p.serverLevel();level.setDayTime(6000);level.setWeatherParameters(0,0,false,false);
            var old=new ArrayList<net.minecraft.world.entity.Entity>();level.getEntities().getAll().forEach(old::add);old.forEach(e->{if(e.getTags().contains("mirror_moon_video"))e.discard();});
            int y=-60;
            for(int x=-12;x<=12;x++)for(int z=-10;z<=20;z++){
                var block=Math.abs(x)==12||z==-10||z==20?Blocks.CHISELED_DEEPSLATE:Math.abs(x)<4?((x+z)%2==0?Blocks.SMOOTH_SANDSTONE:Blocks.CUT_SANDSTONE):Blocks.POLISHED_DEEPSLATE;
                level.setBlock(new BlockPos(x,y-1,z),block.defaultBlockState(),3);
            }
            for(int x:new int[]{-10,10})for(int z:new int[]{-8,8,18}){
                for(int dy=0;dy<3;dy++)level.setBlock(new BlockPos(x,y+dy,z),Blocks.DARK_OAK_LOG.defaultBlockState(),3);
                level.setBlock(new BlockPos(x,y+3,z),Blocks.LANTERN.defaultBlockState(),3);
            }
            p.getAttribute(Attributes.MAX_HEALTH).setBaseValue(120);p.connection.teleport(.5,y,.5,0,0);
            var runtime=RpgServer.get(p.server);runtime.trainingReset(p);p.setHealth(100);var stats=runtime.character(p).stats;stats.level=15;runtime.setStats(p,stats);runtime.grantProgress(p,0,500);runtime.grantCurrency(p,234567);
            if(Boolean.getBoolean("mirrorMoon.videoV2")){p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_SWORD));var forms=WorkshopFiles.examples().stream().filter(f->f.id.contains(":forms/")).toList();int[] loadout={0,1,6,10,15,20,40,42,45,23,31,35,36,37,38,39};for(int i=0;i<loadout.length;i++)runtime.equip(p,new RpgNetwork.Equip(i,forms.get(loadout[i]).id));}
            var dummy=net.minecraft.world.entity.EntityType.HUSK.create(level);dummy.moveTo(.5,y,6.5,180,0);dummy.setNoAi(true);dummy.setSilent(true);dummy.setPersistenceRequired();
            dummy.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);dummy.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);dummy.setHealth(1000);
            dummy.addTag("mirror_moon_video");dummy.setCustomName(net.minecraft.network.chat.Component.literal("试剑 · 练功木人"));dummy.setCustomNameVisible(true);level.addFreshEntity(dummy);
            mc.execute(()->{ready=true;log("dedicated training courtyard ready");});
        });
        directory=Path.of(System.getProperty("mirrorMoon.video")).toAbsolutePath().getParent();Files.createDirectories(directory);
        icon=directory.resolve("jade-sword-custom-icon.png");
        try(var in=mc.getResourceManager().getResourceOrThrow(new net.minecraft.resources.ResourceLocation(MirrorMoonEngine.MOD_ID,"textures/gui/skills.png")).open();var atlas=NativeImage.read(in);var tile=new NativeImage(256,256,false)){
            atlas.resizeSubRectTo(0,0,atlas.getWidth()/4,atlas.getHeight()/4,tile);tile.writeToFile(icon);
        }
    }

    private static void buildSequence(){
        if(Boolean.getBoolean("mirrorMoon.videoV2")){buildAuthoringSequence();return;}
        var mc=Minecraft.getInstance();
        stage(0,"镜月 2.1.0 · 从创作到战斗\nForge 1.20.1 连续实机录屏 · 自动演示操作",()->RpgClient.messageUntil=0);
        stage(5,"01 创作一招\nF7 打开工坊，从四象轮回复制一个可运行的技能",()->{editor=new SkillEditorScreen();mc.setScreen(editor);});
        stage(8,"复制示例，保留可用的技能结构\n为新技能设置独立标识、名称与说明",()->click(145,475));
        stage(10,"新技能使用独立标识\n原有招式不会被覆盖",()->type("唯一标识",ID));
        stage(13,"给新招式命名：青玉破阵\n下面将持续使用并测试这一招",()->type("招式名称","青玉破阵"));
        stage(16,"填写给玩家阅读的技能说明\n招式名称、分类和说明都可以自由编辑",()->type("技能说明","自创剑气：人物动作、青玉剑特效与可配置伤害。"));
        stage(20,"02 配置实际伤害\n基础伤害 8，攻击系数 0.5；第二个节点保留战意获取",()->{click(789,107);type("基础数值 / 比例","8");});
        stage(22,"伤害节点保留真实的服务器结算\n数值与动作时间轴分别编辑",()->type("攻击 / 法强系数","0.5"));
        stage(24,"配置施放规则\n读条 2.4 秒、调息 5 秒，敌方单体、16 格范围",()->{click(739,107);type("运功 / 秒","2.4");});
        stage(26,"调息、资源、目标和移动许可均可调整\n这里保留一招清晰的单体剑气",()->type("调息 / 秒","5"));
        stage(29,"03 热导入特效模型\n拖入 jade-blade.zip，青玉剑与动画立即进入预览",()->{click(838,107);drop(project("examples/workshop/jade-blade.zip"));});
        stage(32,"调整剑气主色和辅色\n模型预览无需重启客户端",()->type("主色 / HEX","5BE7CF"));
        stage(34,"保留金色高光与青玉剑气\n特效形态、缩放、挂点和动画可独立调整",()->type("辅色 / HEX","EAD694"));
        stage(37,"04 进入人物动作工坊\n在游戏内选择骨骼、修改关键帧",()->{click(889,107);click(789,371);require(mc.screen instanceof AnimationEditorScreen,"动作工坊未打开");});
        stage(40,"热导入人物模型与四段动画\n拖入 martial-actor.zip，骨架和动作立即可编辑",()->drop(project("examples/workshop/martial-actor.zip")));
        stage(44,"旋转 3D 预览，检查人物与骨架\n拖动视图；滚轮也可缩放",()->drag(470,235,525,250,2));
        stage(48,"把时间轴定位到 0.25 秒\n选中右臂的旋转轨道",()->click(354,471));
        stage(50,"修改右臂 X 旋转为 -75 度\n三个分量共同确定当前骨骼姿态",()->vector(0,"-75"));
        stage(52,"修改右臂 Y 旋转为 20 度\n下一步保存为真实动画关键帧",()->vector(1,"20"));
        stage(54,"修改右臂 Z 旋转为 10 度\n支持旋转、位移和缩放三条轨道",()->vector(2,"10"));
        stage(56,"添加当前关键帧\n角色预览和时间轴立即更新",()->click(850,356));
        stage(58,"打开骨骼命中盒预览\n可以观察命中区域随骨骼运动",()->click(521,376));
        stage(60,"将刚添加的关键帧拖到 0.35 秒\n直接调整动作节奏，保留帧的插值设置",()->drag(354,471,393,471,2));
        stage(64,"播放修改后的动作\n观察模型、骨架和命中盒一起运动",()->click(248,376));
        stage(67,"检查播放与裁剪设置\n速度、循环、淡入淡出和上半身播放均可调整",()->click(832,102));
        stage(69,"把动作速度设为 1.15 倍\n这些设置将随技能一起上传到服务器",()->type("播放速度","1.15"));
        stage(72,"检查人物骨骼映射\n自定义骨骼可以对应玩家的头、躯干和四肢",()->click(888,102));
        stage(75,"查看并调整骨骼命中盒\n本招仍使用单体剑气；骨骼范围可用于近战招式",()->{click(942,102);type("宽度 / 格","1.4");});
        stage(78,"应用动作到技能草稿\n动作工坊生成可发布的模型与动画资源",()->{click(900,39);require(mc.screen==editor,"动作应用失败");});
        stage(81,"05 导入自定义技能图标\n拖入 jade-sword-custom-icon.png，预览和动作条使用同一图标",()->{click(838,107);drop(icon);});
        stage(84,"保存草稿并导出完整技能包\n技能、特效模型、人物动作和图标一起打包",()->{click(805,32);click(694,107);click(850,453);});
        stage(88,"06 发布到服务器\n上传全部关联资源，服务器校验后同步给客户端",()->click(882,32));
        stage(92,"服务器发布确认\n现在用刚创建的青玉破阵进行配招和战斗",()->{published=RpgClient.PUBLISH_ACK.getOrDefault(ID,0)>0&&RpgClient.LIBRARY.containsKey(ID);require(published,"技能发布未确认");mc.setScreen(new SkillBookScreen());type("搜索武学","青玉破阵");});
        stage(95,"07 拖动配招\n把青玉破阵拖入主技能栏第 8 槽",()->drag(102,157,653,470,2));
        stage(99,"返回练功场，锁定目标并设置焦点\n右上显示目标状态，左侧焦点用于持续观察",()->{click(935,39);RpgClient.focusId=Mod.lockOnTarget.getId();RpgClient.messageUntil=0;require(RpgClient.slot(7)!=null&&ID.equals(RpgClient.slot(7).id),"技能装备未确认");});
        stage(102,"08 施放刚创作的青玉破阵\n实际读条、人物动作、青玉剑气和服务器伤害结算",()->RpgClient.castSlot(7));
        stage(107,"命中后检查目标生命和战斗记录\n这次伤害来自刚发布的技能定义",()->{var target=(net.minecraft.world.entity.LivingEntity)Mod.lockOnTarget;hit=target.getHealth()<1000;require(hit,"自创技能未造成伤害");log("custom skill damage acknowledged: target health="+target.getHealth());});
        stage(109,"09 代表技能：风来吴山\n引导、持续范围伤害、旋风与人物动作",()->RpgClient.castSlot(2));
        stage(116,"代表技能：风袖低昂\n治疗、莲花特效与人物动作，恢复训练伤势",()->RpgClient.castSlot(3));
        stage(121,"10 自定义战斗界面\nShift+U 打开布局，直接拖动实际 HUD",()->mc.setScreen(new HudLayoutScreen()));
        stage(123,"拖动角色面板\n保存位置使用相对坐标，适应不同窗口尺寸",()->{var r=HudSettings.get().rect(HudLayout.Part.PLAYER,mc.screen.width,mc.screen.height);dragRaw(r.x()+8,r.y()+10,r.x()+24,r.y()+24,2);});
        stage(126,"放大角色面板并切换鎏金主题\n面板也可以单独隐藏",()->{mc.screen.mouseScrolled(cursorX,cursorY,2);int toolbar=Math.max(6,mc.screen.width/2-146);clickRaw(toolbar+201,17);});
        stage(129,"保存自定义界面\n布局、缩放和主题保存在本地",()->{int toolbar=Math.max(6,mc.screen.width/2-146);clickRaw(toolbar+29,17);});
        stage(132,"11 把同一招赋予 NPC\n打开服务器武学，选择刚发布的青玉破阵",()->{editor=new SkillEditorScreen();mc.setScreen(editor);click(105,76);type("搜索招式","青玉破阵");});
        stage(134,"选中青玉破阵\n准备让木人使用相同的伤害、动作、图标和特效",()->click(106,146));
        stage(136,"赋予选中的 NPC 并返回战斗\n敌方也由服务器执行同一套技能规则",()->{click(418,329);editor.keyPressed(GLFW.GLFW_KEY_F7,0,0);RpgClient.messageUntil=0;});
        stage(138,"靠近敌方，观察其真实读条\n进入打断距离；目标与焦点持续显示技能状态",()->{var uuid=mc.player.getUUID();int target=Mod.lockOnTarget.getId();mc.getSingleplayerServer().execute(()->{var p=mc.getSingleplayerServer().getPlayerList().getPlayer(uuid);var e=p.level().getEntity(target);p.setDeltaMovement(Vec3.ZERO);p.connection.teleport(e.getX(),e.getY(),e.getZ()-3,0,0);});});
        stage(140,"12 敌方施法与打断\n先观察实际受伤，再在下一次读条中用崩打断",()->{});
        stage(144,"检查敌方打断与沉默回执\n读条停止，沉默状态由服务器同步",()->{enemyHit=mc.player.getHealth()<120;require(enemyHit,"NPC 未造成伤害");require(interrupted,"NPC 打断未确认");RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.NpcEquip(Mod.lockOnTarget.getId(),"",true));log("NPC damage acknowledged: player health="+mc.player.getHealth());});
        stage(147,"创作 → 导入 → 改帧 → 发布 → 装备 → 战斗\n同一自创技能已造成伤害；敌方施法与打断、HUD 保存均已验证",()->{RpgClient.messageUntil=0;log("CREATION TO COMBAT CHECKS PASSED");});
    }

    private static void buildAuthoringSequence(){
        var mc=Minecraft.getInstance();
        var forms=WorkshopFiles.examples().stream().filter(f->f.id.contains(":forms/")).toList();
        stage(0,"clear transient notices",()->{RpgClient.messageUntil=0;mc.getToasts().clear();Mod.yaw=-25;Mod.pitch=33;});
        stage(3,"open editable crescent",()->{editor=new SkillEditorScreen(forms.get(0));mc.setScreen(editor);});
        stage(6,"copy form",()->click(145,484));
        stage(8,"identity",()->type("唯一标识",ID));
        stage(12,"name",()->type("招式名称","流光惊雷"));
        stage(14,"description",()->type("技能说明","挥剑命中接落雷，残血时为自己回复生命。"));
        stage(17,"projectile damage",()->{press("事件");type("基础数值 / 比例","16");});
        stage(19,"damage coefficient",()->type("攻击 / 法强系数","0.4"));
        stage(21,"open form library",()->click(475,376));
        stage(23,"thunder forms",()->click(301,130));
        stage(25,"append thunder on hit",()->click(180,194));
        stage(27,"open another module",()->click(475,376));
        stage(29,"support forms",()->click(778,130));
        stage(31,"append self healing on hit",()->click(180,194));
        stage(33,"delay healing",()->type("触发延迟 / 秒","0.8"));
        stage(35,"delay healing motion",()->{click(258,470);type("触发延迟 / 秒","0.8");});
        stage(37,"condition inspector",()->{click(406,470);click(815,503);click(789,148);require(mc.screen instanceof EventRulesScreen,"条件工坊未打开");});
        stage(39,"health condition",()->type("生命至多 / %","90"));
        stage(41,"apply condition",()->click(928,39));
        stage(43,"open visual inspector",()->{press("外观");click(790,473);require(mc.screen instanceof VisualEditorScreen,"表现工坊未打开");});
        stage(45,"material choice",()->click(817,182));
        stage(47,"RGB material",()->click(107,152));
        stage(49,"apply material",()->click(928,39));
        stage(51,"open player animation workshop",()->{press("动作");click(789,371);require(mc.screen instanceof AnimationEditorScreen,"人物动作工坊未打开");});
        stage(53,"import complete actor and clips",()->drop(project("examples/workshop/form-actor.zip")));
        stage(56,"select attack frame",()->click(354,471));
        stage(58,"edit right arm rotation",()->vector(0,"-75"));
        stage(60,"edit right arm yaw",()->vector(1,"20"));
        stage(62,"write keyframe",()->click(850,356));
        stage(64,"play edited animation",()->click(248,376));
        stage(66,"apply player animation",()->{click(900,39);require(mc.screen==editor,"人物动作应用失败");});
        stage(68,"inspect shared 3D scene",()->{click(591,85);require(mc.screen instanceof WorkshopPreviewScreen,"三维预演未打开");});
        stage(70,"set caster fixture health",()->type("自身生命 / %","80"));
        stage(72,"pause and inspect",()->press("暂停"));
        stage(74,"orbit unified scene",()->drag(430,240,485,260,2));
        stage(77,"inspect collision and path",()->{press("碰撞范围");press("轨迹");});
        stage(79,"scrub event timeline",()->click(315,519));
        stage(82,"advance one frame",()->press("+1帧"));
        stage(84,"return to editable document",()->press("返回工坊"));
        stage(86,"open growth rules",()->{click(890,107);click(786,154);require(mc.screen instanceof GrowthEditorScreen,"成长编辑未打开");});
        stage(88,"configure three ranks",()->type("最高重数","3"));
        stage(90,"configure mastery per rank",()->type("每重熟练度","1"));
        stage(92,"configure damage growth",()->type("每重伤害提高 / %","15"));
        stage(94,"apply growth",()->press("应用成长"));
        stage(96,"open generic release requirements",()->{click(687,107);press("编辑组合释放条件");});
        stage(98,"add level gate",()->{press("+ 添加条件组");type("下限 0","10");});
        stage(101,"add stack gate",()->{press("+ 添加条件");type("关联标识 1","thunder_intent");});
        stage(103,"require three intent stacks",()->type("下限 1","3"));
        stage(105,"pay successful stack requirement",()->{click(779,274);press("应用条件");});
        stage(107,"save and export complete editable resources",()->{click(805,32);click(850,482);});
        stage(109,"publish through server validation",()->click(882,32));
        stage(112,"verify published graph and equip",()->{published=RpgClient.PUBLISH_ACK.getOrDefault(ID,0)>0&&RpgClient.LIBRARY.containsKey(ID);require(published,"组合技能发布未确认");require(RpgClient.LIBRARY.get(ID).effects.size()==5,"组合事件缺失");click(590,329);});
        stage(114,"learn editable intent builder",()->{mc.setScreen(new SkillBookScreen());type("搜索武学","追月剑诀");});
        stage(116,"select intent builder",()->click(166,148));
        stage(118,"learn through server",()->press("学习招式"));
        stage(120,"drag learned skill to second slot",()->drag(166,148,221,470,1));
        stage(122,"first intent-generating hit",()->{require(RpgClient.slot(0)!=null&&RpgClient.slot(0).id.equals(ID),"自创技能装备未确认");require(RpgClient.slot(1)!=null&&RpgClient.slot(1).id.equals("mirror_moon_engine:growth/crescent"),"学习后拖动装备未确认");mc.setScreen(null);RpgClient.castSlot(1);RpgClient.messageUntil=0;});
        stage(126,"second intent-generating hit",()->RpgClient.castSlot(1));
        stage(130,"third intent-generating hit",()->RpgClient.castSlot(1));
        stage(134,"cast authored conditional skill",()->{require(RpgClient.state.getAsJsonArray("buffs").asList().stream().anyMatch(v->v.getAsJsonObject().get("key").getAsString().equals("thunder_intent")&&v.getAsJsonObject().get("stacks").getAsInt()==3),"三层雷意未积累");RpgClient.castSlot(0);RpgClient.messageUntil=0;});
        stage(138,"verify damage healing and stack payment",()->{hit=((net.minecraft.world.entity.LivingEntity)Mod.lockOnTarget).getHealth()<960;healed=mc.player.getHealth()>100;require(hit&&healed,"组合伤害或条件治疗未生效");require(RpgClient.state.getAsJsonArray("buffs").asList().stream().noneMatch(v->v.getAsJsonObject().get("key").getAsString().equals("thunder_intent")),"前置状态未消耗");log("AUTHORING TO COMBAT VERIFIED; damage="+hit+", heal="+healed+", stack payment=true");mc.setScreen(new SkillBookScreen());type("搜索武学","流光惊雷");});
        stage(141,"select authored growth skill",()->click(166,148));
        stage(143,"upgrade authored skill",()->press("升至 "));
        stage(146,"verify second rank and inspect talents",()->{require(SkillBookScreen.rank(RpgClient.LIBRARY.get(ID))==2,"自创技能升重未确认");press("奇穴");type("搜索武学","");});
        stage(149,"live character portrait and equipment",()->{mc.setScreen(new CharacterScreen());});
        stage(152,"open native inventory with RPG controls",()->press("打开背包"));
        stage(155,"organize actual inventory",()->press("整理"));
        stage(158,"inspect configurable combat layout",()->mc.setScreen(new HudLayoutScreen()));
        stage(161,"return to completed combat scene",()->{mc.setScreen(null);RpgClient.messageUntil=0;log("CREATION GROWTH AND COMBAT CHECKS PASSED");});
    }

    private static void press(String label){var buttons=Minecraft.getInstance().screen.children().stream().filter(c->c instanceof net.minecraft.client.gui.components.Button).map(c->(net.minecraft.client.gui.components.Button)c).toList();var button=buttons.stream().filter(b->b.getMessage().getString().equals(label)).findFirst().orElseGet(()->buttons.stream().filter(b->b.getMessage().getString().startsWith(label)).findFirst().orElseThrow(()->new IllegalArgumentException("找不到按钮 "+label)));require(button.active,"按钮不可用 "+label);if(Minecraft.getInstance().screen instanceof RpgInventoryScreen||Minecraft.getInstance().screen instanceof net.minecraft.client.gui.screens.ChatScreen)clickRaw(button.getX()+button.getWidth()/2d,button.getY()+button.getHeight()/2d);else click(button.getX()+button.getWidth()/2d,button.getY()+button.getHeight()/2d);}
    private static void require(boolean test,String message){if(!test)throw new IllegalStateException(message);}
    private static void drop(Path path){Minecraft.getInstance().screen.onFilesDrop(List.of(path));}
    private static void type(String name,String value){
        var screen=Minecraft.getInstance().screen;
        var field=screen.children().stream().filter(c->c instanceof EditBox e&&e.getMessage().getString().equals(name)).map(c->(EditBox)c).findFirst().orElseThrow(()->new IllegalArgumentException("找不到字段 "+name));
        focusType(field,value);
    }
    private static void vector(int index,String value){var fields=Minecraft.getInstance().screen.children().stream().filter(c->c instanceof EditBox).map(c->(EditBox)c).toList();focusType(fields.get(index),value);}
    private static void focusType(EditBox field,String value){
        var screen=Minecraft.getInstance().screen;screen.setFocused(field);field.setFocused(true);field.setValue("");typing=field;textToType=value;typed=0;
        double s=screen instanceof SkillEditorScreen?Math.min(screen.width/940.0,screen.height/560.0):Math.min(screen.width/1000.0,screen.height/600.0);
        int w=screen instanceof SkillEditorScreen?940:1000,h=screen instanceof SkillEditorScreen?560:600;
        cursorX=(screen.width-w*s)/2+(field.getX()+8)*s;cursorY=(screen.height-h*s)/2+(field.getY()+10)*s;clickAt=System.nanoTime();
    }
    private static double[] point(double x,double y){var screen=Minecraft.getInstance().screen;int w=screen instanceof SkillEditorScreen?940:screen instanceof EffectPalette<?>?740:1000,h=screen instanceof SkillEditorScreen?560:screen instanceof EffectPalette<?>?520:600;double s=Math.min(screen.width/(double)w,screen.height/(double)h);return new double[]{(screen.width-w*s)/2+x*s,(screen.height-h*s)/2+y*s};}
    private static void click(double x,double y){var p=point(x,y);clickRaw(p[0],p[1]);}
    private static void clickRaw(double x,double y){var screen=Minecraft.getInstance().screen;cursorX=x;cursorY=y;clickAt=System.nanoTime();screen.mouseClicked(x,y,0);screen.mouseReleased(x,y,0);}
    private static void drag(double x0,double y0,double x1,double y1,double seconds){var a=point(x0,y0);var b=point(x1,y1);dragRaw(a[0],a[1],b[0],b[1],seconds);}
    private static void dragRaw(double x0,double y0,double x1,double y1,double seconds){var screen=Minecraft.getInstance().screen;cursorX=x0;cursorY=y0;screen.mouseClicked(x0,y0,0);long now=System.nanoTime();dragging=new Drag(screen,x0,y0,x1,y1,now,now+(long)(seconds*1e9));}

    @SubscribeEvent public static void screenCursor(ScreenEvent.Render.Post event){if(enabled()&&recording&&!done)cursor(event.getGuiGraphics());}
    @SubscribeEvent public static void worldCursor(RenderGuiEvent.Post event){if(enabled()&&recording&&!done&&Minecraft.getInstance().screen==null)cursor(event.getGuiGraphics());}
    private static void cursor(GuiGraphics g){
        if(Minecraft.getInstance().screen==null||cursorX<0)return;
        int x=(int)cursorX,y=(int)cursorY;g.pose().pushPose();g.pose().translate(0,0,1000);
        for(int i=0;i<11;i++)g.fill(x,y+i,x+1+i/2,y+i+1,0xFF07101B);
        for(int i=0;i<8;i++)g.fill(x+1,y+1+i,x+2+i/2,y+2+i,0xFFFFE7A1);
        double age=(System.nanoTime()-clickAt)/1e9;if(age<.65)WorkshopTheme.ring(g,x+3,y+4,(float)(4+age*12),(float)(4+age*12),0,0xC0F4D99A);
        g.pose().popPose();
    }

    private static void startRecording()throws Exception{
        var target=Minecraft.getInstance().getMainRenderTarget();width=target.width;height=target.height;start=System.nanoTime();
        var output=Path.of(System.getProperty("mirrorMoon.video"));
        encoder=new ProcessBuilder(System.getProperty("mirrorMoon.ffmpeg"),"-hide_banner","-y","-f","rawvideo","-pixel_format","rgba","-video_size",width+"x"+height,"-framerate",""+FPS,"-i","pipe:0","-an","-c:v","libx264","-preset","veryfast","-crf","18","-pix_fmt","yuv420p","-movflags","+faststart",output.toString())
            .redirectError(directory.resolve("capture-encoder.log").toFile()).redirectOutput(ProcessBuilder.Redirect.DISCARD).start();
        var writer=new Thread(()->{
            try(var out=new BufferedOutputStream(encoder.getOutputStream(),1<<20)){
                long count=0;byte[] last=null;
                while(!finished||!frames.isEmpty()){
                    Frame frame=frames.poll(200,TimeUnit.MILLISECONDS);if(frame==null)continue;
                    if(last==null)last=frame.data;
                    while(count<frame.index){out.write(last);count++;}
                    out.write(frame.data);count++;last=frame.data;
                }
                log("video frames encoded: "+count+", duration="+count/(double)FPS+" seconds");
            }catch(Throwable ex){failure=ex;log("encoder write failed: "+ex);}
            try{int code=encoder.waitFor();log("encoder exit="+code);if(code!=0)failure=new IOException("ffmpeg exit "+code);}catch(InterruptedException ex){Thread.currentThread().interrupt();}
        if(Boolean.getBoolean("mirrorMoon.videoV2"))Minecraft.getInstance().execute(()->Minecraft.getInstance().stop());
        },"MirrorMoon-Video-Writer");writer.setDaemon(true);writer.start();
    }
    @SubscribeEvent public static void render(TickEvent.RenderTickEvent event){
        if(!enabled()||event.phase!=TickEvent.Phase.END||!recording||done||failure!=null)return;
        long index=(long)(elapsed()*FPS);if(index<=captured||frames.remainingCapacity()==0)return;
        try(var screenshot=Screenshot.takeScreenshot(Minecraft.getInstance().getMainRenderTarget())){
            require(screenshot.getWidth()==width&&screenshot.getHeight()==height,"录制期间窗口尺寸改变");
            byte[] data=new byte[width*height*4];ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN).asIntBuffer().put(screenshot.getPixelsRGBA());
            if(frames.offer(new Frame(index,data)))captured=index;
        }catch(Throwable ex){failure=ex;log("frame capture failed: "+ex);}
    }
    private static void finish(){
        if(done)return;done=true;finished=true;
        try{
            String result=failure==null&&published&&hit&&(Boolean.getBoolean("mirrorMoon.videoV2")?healed:enemyHit&&interrupted)?"PASS":"FAIL";
            Files.writeString(directory.resolve("capture-result.txt"),result+"\npublished="+published+"\ncustomSkillDamage="+hit+"\nselfHealing="+healed+"\nnpcDamage="+enemyHit+"\ninterrupt="+interrupted+"\nfailure="+failure+"\n");
            log("RECORDING FINISHED: "+result);
        }catch(IOException ex){log("video metadata failed: "+ex);}
    }
}
