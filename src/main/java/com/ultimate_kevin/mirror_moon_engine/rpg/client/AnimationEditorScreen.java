package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.rpg.asset.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.mojang.math.Axis;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;
import java.nio.file.*;
import java.util.*;
import java.util.function.*;
import static com.ultimate_kevin.mirror_moon_engine.rpg.client.WorkshopTheme.*;

/** A deliberately small keyframe studio: select bone, scrub, pose, add a key and play. */
public final class AnimationEditorScreen extends WorkshopScreen {
    private final Screen parent;
    private final BiConsumer<SkillDefinition.Motion,SkillDefinition.Hitbox> apply;
    private SkillDefinition.Motion motion;
    private SkillDefinition.Hitbox hitbox;
    private AnimationDocument document;
    private ClientAssets.Loaded previewAsset;
    private String bone="right_arm",channel="rotation",interpolation="catmullrom",baseline,error="";
    private int page,tab;
    private float time,yaw=25,pitch=-12,zoom=75,dragKey=-1;
    private boolean playing,showRig=true,dragView,showHitbox;
    private long nanos=System.nanoTime();
    private final Deque<String> undo=new ArrayDeque<>(),redo=new ArrayDeque<>();
    private final List<String[]> labels=new ArrayList<>();
    private final Map<String,String> errors=new LinkedHashMap<>();
    private final EditBox[] vector=new EditBox[3];
    public AnimationEditorScreen(Screen parent,SkillDefinition.Motion original,SkillDefinition.Hitbox originalHitbox,BiConsumer<SkillDefinition.Motion,SkillDefinition.Hitbox> apply){
        this(parent,original,originalHitbox,apply,false);
    }
    public static AnimationEditorScreen playerTemplate(Screen parent,SkillDefinition.Motion motion,SkillDefinition.Hitbox hitbox,BiConsumer<SkillDefinition.Motion,SkillDefinition.Hitbox> apply){return new AnimationEditorScreen(parent,motion,hitbox,apply,true);}
    private AnimationEditorScreen(Screen parent,SkillDefinition.Motion original,SkillDefinition.Hitbox originalHitbox,BiConsumer<SkillDefinition.Motion,SkillDefinition.Hitbox> apply,boolean template){
        super("镜月 · 动作工坊");this.parent=parent;this.apply=apply;motion=SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(original),SkillDefinition.Motion.class);hitbox=SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(originalHitbox),SkillDefinition.Hitbox.class);
        var asset=ClientAssets.get(template||motion.asset.isEmpty()?HumanoidRig.ID:motion.asset);
        if(asset==null)throw new IllegalArgumentException("请先导入人物模型与动画");
        if(template){var bundle=AnimationDocument.playerTemplate(asset.bundle());try{asset=ClientAssets.install(bundle);}catch(java.io.IOException ex){throw new IllegalArgumentException("无法创建玩家骨架模板："+ex.getMessage(),ex);}motion.animation="animation.custom.player";motion.trimStart=motion.trimEnd=0;motion.bones=MotionBindings.infer(bundle.model());hitbox.bone="right_arm";}
        load(asset);baseline=snapshot();
    }
    private void load(ClientAssets.Loaded asset){document=new AnimationDocument(asset.bundle());previewAsset=asset;motion.asset=asset.bundle().id();if(!document.clips().contains(motion.animation))motion.animation=document.clips().stream().findFirst().orElse("");if(motion.animation.isEmpty()){document.createClip("animation.custom.cast",1);motion.animation="animation.custom.cast";}
        if(!asset.bundle().model().bones.containsKey(bone))bone=asset.bundle().model().bones.keySet().stream().findFirst().orElse("head");time=0;playing=false;}
    private float length(){return document.model().animations.get(motion.animation).length();}
    private String snapshot(){return SkillCodec.GSON.toJson(List.of(document.json(),SkillCodec.GSON.toJson(motion),SkillCodec.GSON.toJson(hitbox)));}
    private void restore(String json){var array=com.google.gson.JsonParser.parseString(json).getAsJsonArray();document.restore(array.get(0).getAsString());motion=SkillCodec.GSON.fromJson(array.get(1).getAsString(),SkillDefinition.Motion.class);hitbox=SkillCodec.GSON.fromJson(array.get(2).getAsString(),SkillDefinition.Hitbox.class);refreshPreview();rebuildWidgets();}
    private void checkpoint(){String s=snapshot();if(undo.isEmpty()||!undo.peek().equals(s)){undo.push(s);if(undo.size()>64)undo.removeLast();}redo.clear();}
    private void undo(){if(!undo.isEmpty()){redo.push(snapshot());restore(undo.pop());}}
    private void redo(){if(!redo.isEmpty()){undo.push(snapshot());restore(redo.pop());}}
    private void refreshPreview(){try{var b=document.commit();previewAsset=new ClientAssets.Loaded(b,previewAsset.texture());error="";}catch(Exception ex){error=ex.getMessage();}}
    @Override protected void init(){super.init();labels.clear();errors.clear();
        addRenderableWidget(button(30,26,96,26,"返回技能",false,this::onClose));addRenderableWidget(button(695,26,65,26,"撤销",false,this::undo));addRenderableWidget(button(768,26,65,26,"重做",false,this::redo));addRenderableWidget(button(841,26,130,26,"应用到技能",true,this::commit));
        addRenderableWidget(button(216,365,65,23,playing?"暂停":"播放",false,()->{playing=!playing;rebuildWidgets();}));addRenderableWidget(button(288,365,65,23,"归零",false,()->{time=0;playing=false;rebuildWidgets();}));
        addRenderableWidget(button(362,365,102,23,"骨架 · "+(showRig?"显示":"隐藏"),false,()->{showRig=!showRig;rebuildWidgets();}));addRenderableWidget(button(471,365,108,23,"命中盒 · "+(showHitbox?"显示":"隐藏"),false,()->{showHitbox=!showHitbox;rebuildWidgets();}));
        addRenderableWidget(button(588,365,135,23,"导入人物 / 动画",true,this::choose));
        addRenderableWidget(button(30,512,62,23,"上一页",false,()->{page=Math.max(0,page-1);rebuildWidgets();}));addRenderableWidget(button(113,512,62,23,"下一页",false,()->{page=Math.min((document.model().bones.size()-1)/15,page+1);rebuildWidgets();}));
        String[] tabs={"关键帧","播放","映射","命中"};for(int i=0;i<tabs.length;i++){int v=i;addRenderableWidget(button(752+i*55,91,52,22,tabs[i],tab==i,()->{tab=v;rebuildWidgets();}));}
        if(tab==0){
            label("选中骨骼",760,134);label(bone,760,150);String[] names={"旋转 / 度","位移 / 像素","缩放 / 倍率"};String[] channels={"rotation","position","scale"};
            for(int i=0;i<3;i++){int n=i;addRenderableWidget(button(758+i*72,178,68,24,names[i].split(" /")[0],channel.equals(channels[i]),()->{channel=channels[n];rebuildWidgets();}));}
            label(names[Arrays.asList(channels).indexOf(channel)],760,220);var value=document.sample(motion.animation,bone,channel,time);float[] coords={value.x(),value.y(),value.z()};
            for(int i=0;i<3;i++){label(new String[]{"X","Y","Z"}[i],760+i*72,244);vector[i]=edit(font,758+i*72,260,66,23,"关键帧分量");vector[i].setValue(String.format(Locale.ROOT,"%.2f",coords[i]));addRenderableWidget(vector[i]);}
            addRenderableWidget(button(758,302,210,26,"插值 · "+interpolation,false,()->{interpolation=switch(interpolation){case "linear"->"catmullrom";case "catmullrom"->"step";default->"linear";};rebuildWidgets();}));
            addRenderableWidget(button(758,341,210,29,"◆ 添加 / 更新当前关键帧",true,this::key));
            addRenderableWidget(button(758,380,100,24,"删除当前帧",false,()->{checkpoint();document.remove(motion.animation,bone,channel,time);refreshPreview();rebuildWidgets();}));
            addRenderableWidget(button(867,380,101,24,"复制到下一帧",false,()->{checkpoint();var v=document.sample(motion.animation,bone,channel,time);time=Math.min(length(),time+.05f);document.set(motion.animation,bone,channel,time,v,interpolation);refreshPreview();rebuildWidgets();}));
            label("选择骨骼 → 拖动时间 → 调整 X/Y/Z",758,440);label("点击添加关键帧，再播放查看动作。",758,459);label("拖动 ◆ 可以调整帧的时间。",758,479);
        }else if(tab==1){
            addRenderableWidget(button(758,134,210,24,"动画 · "+shortName(motion.animation),false,()->{var clips=document.clips();motion.animation=clips.get((clips.indexOf(motion.animation)+1)%clips.size());time=0;rebuildWidgets();}));
            num(758,181,210,"动画长度 / 秒",length(),v->{document.duration(motion.animation,v);refreshPreview();});
            num(758,231,99,"播放速度",motion.speed,v->motion.speed=v);num(869,231,99,"裁剪起点 / 秒",motion.trimStart,v->motion.trimStart=v);
            num(758,281,99,"裁剪终点 / 秒",motion.trimEnd,v->motion.trimEnd=v);num(869,281,99,"淡入 / 秒",motion.blendIn,v->motion.blendIn=v);
            num(758,331,99,"淡出 / 秒",motion.blendOut,v->motion.blendOut=v);
            addRenderableWidget(button(758,390,100,25,"循环 · "+(document.model().animations.get(motion.animation).loop()?"开":"关"),false,()->{checkpoint();document.loop(motion.animation,!document.model().animations.get(motion.animation).loop());refreshPreview();rebuildWidgets();}));
            addRenderableWidget(button(868,390,100,25,"上半身 · "+(motion.upperBodyOnly?"开":"关"),false,()->{checkpoint();motion.upperBodyOnly=!motion.upperBodyOnly;rebuildWidgets();}));
            addRenderableWidget(button(758,428,100,25,"叠加 · "+(motion.additive?"开":"关"),false,()->{checkpoint();motion.additive=!motion.additive;rebuildWidgets();}));
            addRenderableWidget(button(868,428,100,25,"新建动画",false,()->{checkpoint();String id="animation.custom."+Long.toString(System.currentTimeMillis(),36);document.createClip(id,1);motion.animation=id;time=0;refreshPreview();rebuildWidgets();}));
            label("裁剪终点为 0 时使用动画末尾。",758,483);
        }else if(tab==2){
            String[] parts={"head","body","right_arm","left_arm","right_leg","left_leg"},names={"头部","躯干","右臂","左臂","右腿","左腿"};var bones=new ArrayList<>(document.model().bones.keySet());bones.add(0,"");
            for(int i=0;i<parts.length;i++){String part=parts[i];label(names[i],758,136+i*57);addRenderableWidget(button(758,150+i*57,210,26,motion.bones.getOrDefault(part,"").isBlank()?"不映射":motion.bones.get(part),false,()->{checkpoint();motion.bones.put(part,bones.get((bones.indexOf(motion.bones.get(part))+1)%bones.size()));rebuildWidgets();}));}
            addRenderableWidget(button(758,474,210,24,"按名称自动匹配玩家部位",false,()->{checkpoint();motion.bones=MotionBindings.infer(document.model());rebuildWidgets();}));
            label("保留模型原有骨架，缺失部位可手动选择。",758,514);
        }else{
            var names=new ArrayList<>(document.model().bones.keySet());label("绑定骨骼",758,134);addRenderableWidget(button(758,150,210,26,hitbox.bone,false,()->{checkpoint();hitbox.bone=names.get((names.indexOf(hitbox.bone)+1)%names.size());rebuildWidgets();}));
            num(758,197,99,"偏移 X / 格",hitbox.x,v->hitbox.x=v);num(869,197,99,"偏移 Y / 格",hitbox.y,v->hitbox.y=v);num(758,248,99,"偏移 Z / 格",hitbox.z,v->hitbox.z=v);
            num(869,248,99,"宽度 / 格",hitbox.width,v->hitbox.width=v);num(758,299,99,"高度 / 格",hitbox.height,v->hitbox.height=v);num(869,299,99,"深度 / 格",hitbox.depth,v->hitbox.depth=v);
            label("技能范围选择「骨骼」后启用。",758,391);label("服务器按动画和骨骼计算命中。",758,410);
        }
    }
    private void label(String s,int x,int y){labels.add(new String[]{s,""+x,""+y});}
    private void num(int x,int y,int w,String label,double value,DoubleConsumer set){label(label,x,y);var b=edit(font,x,y+17,w,23,label);b.setValue(String.format(Locale.ROOT,"%.2f",value));b.setResponder(v->{try{double n=Double.parseDouble(v);if(!Double.isFinite(n))throw new IllegalArgumentException();checkpoint();set.accept(n);errors.remove(label);error=errors.isEmpty()?"":errors.values().iterator().next();}catch(Exception ex){error="请输入有效的 "+label;errors.put(label,error);}});addRenderableWidget(b);}
    private static String shortName(String name){int dot=name.lastIndexOf('.');return dot>=0?name.substring(dot+1):name;}
    private void key(){try{var value=new BedrockModel.Vec(Float.parseFloat(vector[0].getValue()),Float.parseFloat(vector[1].getValue()),Float.parseFloat(vector[2].getValue()));checkpoint();document.set(motion.animation,bone,channel,time,value,interpolation);refreshPreview();rebuildWidgets();}catch(Exception ex){error=ex.getMessage();}}
    private void commit(){try{if(!errors.isEmpty())throw new IllegalArgumentException(errors.values().iterator().next());var probe=new SkillDefinition();probe.motion=motion;probe.hitbox=hitbox;var errors=SkillCodec.validate(probe);if(!errors.isEmpty())throw new IllegalArgumentException(errors.get(0));var clip=document.model().animations.get(motion.animation);if(motion.trimStart>=clip.length()||motion.trimEnd>clip.length())throw new IllegalArgumentException("裁剪超出动画长度");var bundle=document.commit();ClientAssets.install(bundle);motion.asset=bundle.id();apply.accept(motion,hitbox);minecraft.setScreen(parent);RpgClient.notify("人物动作与关键帧已应用；保存并发布技能即可使用",true);}catch(Exception ex){error=ex.getMessage();}}
    @Override protected void canvas(GuiGraphics g,int mx,int my,float partial){
        long now=System.nanoTime();if(playing)time=(time+(now-nanos)/1e9f*(float)motion.speed)%Math.max(.05f,length());nanos=now;
        title(g,"动 作 工 坊",158,28);text(g,"BONE ANIMATION · 在游戏里完成动作",315,34,MUTED);divider(g,24,64,952);
        panel(g,24,82,164,463);panel(g,202,82,535,316);panel(g,202,410,535,135);panel(g,746,82,230,463);
        text(g,"骨骼层级",35,94,GOLD);text(g,document.model().bones.size()+" 根",137,94,MUTED);divider(g,34,113,143);
        var bones=new ArrayList<>(document.model().bones.values());for(int i=page*15;i<Math.min(bones.size(),page*15+15);i++){var b=bones.get(i);int y=125+(i-page*15)*24;boolean selected=b.name().equals(bone);if(selected){g.fillGradient(30,y,181,y+22,0xB0436252,0x203C6C5A);diamond(g,37,y+10,2,GOLD);}text(g,font.plainSubstrByWidth((b.parent().isEmpty()?"":"  └ ")+b.name(),132),43,y+7,selected?GOLD:TEXT);}
        text(g,shortName(motion.animation),218,97,GOLD);text(g,"拖动旋转 · 滚轮缩放",566,97,MUTED);
        scissor(g,210,116,729,357);g.fillGradient(210,116,729,357,0xD0142A33,0xD009151E);
        for(int i=-7;i<=7;i++)line(g,470+i*18,236,470+i*55,356,0xFF29434B);for(int i=0;i<7;i++)line(g,212,239+i*i*3,728,239+i*i*3,0xFF29434B);
        ring(g,470,331,79,21,0,BRONZE);ring(g,470,331,92,25,0,0xFF365954);
        g.flush();g.pose().pushPose();g.pose().translate(469,338,120);g.pose().scale(zoom,-zoom,zoom);g.pose().mulPose(Axis.XP.rotationDegrees(pitch));g.pose().mulPose(Axis.YP.rotationDegrees(yaw));
        com.mojang.blaze3d.systems.RenderSystem.enableDepthTest();com.mojang.blaze3d.platform.Lighting.setupForEntityInInventory();AssetRenderer.render(previewAsset,motion.animation,time,g.pose(),minecraft.renderBuffers().bufferSource(),15728880);minecraft.renderBuffers().bufferSource().endBatch();
        if(showRig||showHitbox)try{RigPreview.render(g,previewAsset.bundle().model(),motion.animation,time,showRig?bone:"",showHitbox?hitbox:null);}catch(IllegalArgumentException ex){error=ex.getMessage();}
        g.pose().popPose();g.disableScissor();com.mojang.blaze3d.platform.Lighting.setupFor3DItems();
        text(g,String.format(Locale.ROOT,"%.2f / %.2f s",time,length()),615,337,JADE);
        text(g,"关键帧时间轴",218,422,GOLD);text(g,bone+" · "+channel,400,422,MUTED);
        String[] channels={"rotation","position","scale"},names={"旋转","位移","缩放"};int[] colors={GOLD,JADE,0xFFC5ABE7};
        for(int r=0;r<3;r++){int y=460+r*24;text(g,names[r],218,y+5,colors[r]);g.fill(258,y,722,y+22,r%2==0?0xFF152731:0xFF12222C);for(float key:document.times(motion.animation,bone,channels[r]))diamond(g,258+(int)(key/length()*462),y+11,4,colors[r]);}
        for(int i=0;i<=8;i++){int x=258+i*58;line(g,x,453,x,534,0xFF31434B);text(g,String.format(Locale.ROOT,"%.1f",length()*i/8),x-4,443,MUTED);}
        int play=258+(int)(time/length()*462);line(g,play,451,play,534,JADE);diamond(g,play,453,3,JADE);
        for(var l:labels)text(g,l[0],Integer.parseInt(l[1]),Integer.parseInt(l[2]),MUTED);
        text(g,error.isEmpty()?"空格播放 · Ctrl+Z 撤销 · 选骨骼、定时间、加关键帧 · 应用后可立即预览":font.plainSubstrByWidth(error,920),30,567,error.isEmpty()?MUTED:RED);
    }
    @Override public boolean mouseClicked(double x,double y,int button){double mx=vx(x),my=vy(y);if(button==0&&mx>=30&&mx<184&&my>=125&&my<486){int i=page*15+(int)((my-125)/24);var names=new ArrayList<>(document.model().bones.keySet());if(i<names.size()){bone=names.get(i);playing=false;rebuildWidgets();return true;}}
        if(button==0&&mx>=258&&mx<=722&&my>=453&&my<=535){int r=Math.max(0,Math.min(2,(int)((my-460)/24)));channel=new String[]{"rotation","position","scale"}[r];float desired=(float)((mx-258)/462*length());var times=document.times(motion.animation,bone,channel);dragKey=times.stream().filter(t->Math.abs(t-desired)/length()*462<9).findFirst().orElse(-1f);if(dragKey>=0){checkpoint();time=dragKey;}else time=Math.max(0,Math.min(length(),Math.round(desired*20)/20f));playing=false;rebuildWidgets();return true;}
        if(mx>=210&&mx<729&&my>=116&&my<357){dragView=true;return true;}return super.mouseClicked(x,y,button);}
    @Override public boolean mouseDragged(double x,double y,int button,double dx,double dy){if(dragView){yaw+=dx/scale*.6f;pitch=Math.max(-70,Math.min(60,pitch+(float)(dy/scale*.4)));return true;}if(dragKey>=0){float next=Math.max(0,Math.min(length(),Math.round((vx(x)-258)/462*length()*20)/20f));document.move(motion.animation,bone,channel,dragKey,next);dragKey=next;time=next;refreshPreview();return true;}return super.mouseDragged(x,y,button,dx,dy);}
    @Override public boolean mouseReleased(double x,double y,int button){if(dragView||dragKey>=0){dragView=false;dragKey=-1;rebuildWidgets();return true;}return super.mouseReleased(x,y,button);}
    @Override public boolean mouseScrolled(double x,double y,double amount){if(vx(x)>202&&vx(x)<737){zoom=Math.max(25,Math.min(150,zoom+(float)amount*5));return true;}if(vx(x)<190){page=Math.max(0,Math.min((document.model().bones.size()-1)/15,page+(amount<0?1:-1)));return true;}return super.mouseScrolled(x,y,amount);}
    @Override public boolean keyPressed(int key,int scan,int mods){if(hasControlDown()&&key==GLFW.GLFW_KEY_Z){if(hasShiftDown())redo();else undo();return true;}if(key==GLFW.GLFW_KEY_SPACE&&!(getFocused() instanceof EditBox)){playing=!playing;rebuildWidgets();return true;}return super.keyPressed(key,scan,mods);}
    private void choose(){String selected=org.lwjgl.util.tinyfd.TinyFileDialogs.tinyfd_openFileDialog("导入人物 .bbmodel、Bedrock 模型、动画与 PNG","",null,"人物资源",true);if(selected!=null)onFilesDrop(Arrays.stream(selected.split("\\|",-1)).map(Path::of).toList());}
    @Override public void onFilesDrop(List<Path> paths){try{var b=paths.size()==1&&paths.get(0).toString().endsWith(".animation.json")?ClientAssets.importAnimation(paths.get(0),document.commit()):ClientAssets.importFiles(paths);load(ClientAssets.get(b.id()));motion.trimStart=0;motion.trimEnd=0;motion.bones=MotionBindings.infer(b.model());undo.clear();redo.clear();page=0;rebuildWidgets();}catch(Exception ex){error=ex.getMessage();}}
    @Override public void onClose(){if(!snapshot().equals(baseline))minecraft.setScreen(new ConfirmScreen(yes->{minecraft.setScreen(yes?parent:this);},Component.literal("放弃动作修改？"),Component.literal("点击应用后，动作会保存到技能草稿。")));else minecraft.setScreen(parent);}
}
