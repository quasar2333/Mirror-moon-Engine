package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.mixin.MouseInputAccessor;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.*;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;
import java.nio.file.Files;
import java.util.*;
import java.util.function.Consumer;

/** Native preview/enable widgets and real packets40/41 in the owned disposable world. */
public final class Jx3TalentPlanValidation {
    private static final String PREFIX="mirror_moon_engine:jx3_plan_enable/",POOL="jx3_plan_enable";
    private static final List<String> created=new ArrayList<>(),skills=new ArrayList<>();
    private static final com.google.gson.JsonArray samples=new com.google.gson.JsonArray();
    private static PlayerProgress.Character original;
    private static String heart;
    private static double originalScale,walkX,walkZ;
    private static int originalGui;
    private static boolean originalReplace;
    private static float originalHealth,cameraYaw;
    private static com.ultimate_kevin.mirror_moon_engine.client.ControlMode originalMode;
    private static TalentPlanChange stale;
    private static java.util.concurrent.CompletableFuture<Void> messageReload;
    private static int messageFontsBefore,messageReloadHidden=-1,messageReloadShot=-1;
    private static void check(boolean value,String failure){if(!value)throw new IllegalStateException(failure);}
    private static Jx3SkillScreen screen(){return (Jx3SkillScreen)Minecraft.getInstance().screen;}
    private static Jx3MessageDialog dialog(){var value=screen().planConfirmation();check(value!=null,"Original plan confirmation missing");return value;}
    private static void server(Consumer<net.minecraft.server.level.ServerPlayer> work)throws Exception{
        var mc=Minecraft.getInstance();mc.getSingleplayerServer().submit(()->{work.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID()));return null;}).get();
    }
    private static void pointer(double x,double y){
        var mc=Minecraft.getInstance();var w=mc.getWindow();
        ((MouseInputAccessor)mc.mouseHandler).mirrorMoon$onMove(w.getWindow(),x*w.getScreenWidth()/w.getGuiScaledWidth(),y*w.getScreenHeight()/w.getGuiScaledHeight());
    }
    private static void mouse(int button,boolean down){var mc=Minecraft.getInstance();((MouseInputAccessor)mc.mouseHandler).mirrorMoon$onPress(mc.getWindow().getWindow(),button,down?GLFW.GLFW_PRESS:GLFW.GLFW_RELEASE,0);}
    private static void click(Jx3Layout.Rect screenRect){pointer(screenRect.x()+screenRect.width()/2d,screenRect.y()+screenRect.height()/2d);mouse(0,true);mouse(0,false);}
    private static void localClick(Jx3Layout.Rect rect){click(new Jx3Layout.Rect((int)Math.round(screen().screenCoordinate(rect.x())),(int)Math.round(screen().screenCoordinate(rect.y())),
            (int)Math.round(screen().screenCoordinate(rect.width())),(int)Math.round(screen().screenCoordinate(rect.height()))));}
    private static com.google.gson.JsonObject glassUniforms(){
        try{
            var field=Jx3Glass.class.getDeclaredField("filter");field.setAccessible(true);
            var shader=(net.minecraft.client.renderer.ShaderInstance)field.get(null);
            int program=shader.getId(),components=0,size=0;
            try(var stack=org.lwjgl.system.MemoryStack.stackPush()){
                var count=stack.mallocInt(1);var type=stack.mallocInt(1);
                for(int i=0;i<org.lwjgl.opengl.GL20.glGetProgrami(program,org.lwjgl.opengl.GL20.GL_ACTIVE_UNIFORMS);i++){
                    String name=org.lwjgl.opengl.GL20.glGetActiveUniform(program,i,256,count,type);
                    if(name.equals("Taps[0]")||name.equals("Taps")){
                        size=count.get(0);components=type.get(0)==org.lwjgl.opengl.GL20.GL_FLOAT?1:type.get(0)==org.lwjgl.opengl.GL20.GL_FLOAT_VEC4?4:0;break;
                    }
                }
                check(components>0&&size*components>=Jx3BlurKernel.TAPS*4-1&&size*components<=64,"UI filter tap uniform has unexpected GPU shape");
                var expected=Jx3BlurKernel.gaussian(Jx3Glass.snapshot().height(),true);
                var values=new float[64];var value=stack.mallocFloat(components);int mismatches=0;
                for(int i=0;i<size;i++){
                    int location=org.lwjgl.opengl.GL20.glGetUniformLocation(program,"Taps["+i+"]");
                    check(location>=0,"UI filter GPU tap is missing");org.lwjgl.opengl.GL20.glGetUniformfv(program,location,value);
                    for(int c=0;c<components;c++){
                        int at=i*components+c;values[at]=value.get(c);
                        if(at<Jx3BlurKernel.TAPS*4&&Math.abs(values[at]-expected[at])>0.000001f)mismatches++;
                    }
                }
                var result=new com.google.gson.JsonObject();result.addProperty("components",components);result.addProperty("arrayLength",size);
                result.addProperty("mismatches",mismatches);result.addProperty("glError",org.lwjgl.opengl.GL11.glGetError());
                result.add("actual",SkillCodec.GSON.toJsonTree(values));result.add("expected",SkillCodec.GSON.toJsonTree(expected));
                result.add("pixels",glassPixels(expected));
                var out=Minecraft.getInstance().gameDirectory.toPath().toAbsolutePath().normalize().getParent().resolve("build/ui-port/glass-uniform-native-metrics.json");
                Files.createDirectories(out.getParent());Files.writeString(out,SkillCodec.GSON.toJson(result));
                check(mismatches==0,"UI filter GPU taps differ from the requested native kernel: "+mismatches);
                check(result.get("glError").getAsInt()==0,"UI filter raised an OpenGL error");
                return result;
            }
        }catch(ReflectiveOperationException|java.io.IOException error){throw new IllegalStateException(error);}
    }
    private static com.google.gson.JsonObject glassPixels(float[] taps)throws ReflectiveOperationException{
        var first=Jx3Glass.class.getDeclaredField("first");first.setAccessible(true);
        var second=Jx3Glass.class.getDeclaredField("second");second.setAccessible(true);
        var input=(com.mojang.blaze3d.pipeline.TextureTarget)first.get(null);
        var output=(com.mojang.blaze3d.pipeline.TextureTarget)second.get(null);
        int previous=org.lwjgl.opengl.GL11.glGetInteger(org.lwjgl.opengl.GL30.GL_READ_FRAMEBUFFER_BINDING);
        int readBuffer=org.lwjgl.opengl.GL11.glGetInteger(org.lwjgl.opengl.GL11.GL_READ_BUFFER);
        float maxError=0,maxChannel=0;var points=new com.google.gson.JsonArray();
        try(var stack=org.lwjgl.system.MemoryStack.stackPush()){
            var column=stack.malloc(16*4);var actual=stack.malloc(4);
            for(int point=0;point<8;point++){
                int x=(point+1)*input.width/9,y=(point%3+1)*input.height/4;
                org.lwjgl.opengl.GL30.glBindFramebuffer(org.lwjgl.opengl.GL30.GL_READ_FRAMEBUFFER,input.frameBufferId);
                org.lwjgl.opengl.GL11.glReadBuffer(org.lwjgl.opengl.GL30.GL_COLOR_ATTACHMENT0);
                org.lwjgl.opengl.GL11.glReadPixels(x,y-7,1,16,org.lwjgl.opengl.GL11.GL_RGBA,org.lwjgl.opengl.GL11.GL_UNSIGNED_BYTE,column);
                org.lwjgl.opengl.GL30.glBindFramebuffer(org.lwjgl.opengl.GL30.GL_READ_FRAMEBUFFER,output.frameBufferId);
                org.lwjgl.opengl.GL11.glReadBuffer(org.lwjgl.opengl.GL30.GL_COLOR_ATTACHMENT0);
                org.lwjgl.opengl.GL11.glReadPixels(x,y,1,1,org.lwjgl.opengl.GL11.GL_RGBA,org.lwjgl.opengl.GL11.GL_UNSIGNED_BYTE,actual);
                var row=new com.google.gson.JsonObject();row.addProperty("x",x);row.addProperty("y",y);
                var wanted=new float[3];var got=new float[3];
                for(int channel=0;channel<3;channel++){
                    float value=0;
                    for(int tap=0;tap<Jx3BlurKernel.TAPS;tap++){
                        int dy=Math.round(taps[tap*4+1]*input.height);
                        value+=(column.get((dy+7)*4+channel)&255)/255f*taps[tap*4+2];
                    }
                    wanted[channel]=Math.min(1,Math.max(0,value));got[channel]=(actual.get(channel)&255)/255f;
                    maxError=Math.max(maxError,Math.abs(wanted[channel]-got[channel]));maxChannel=Math.max(maxChannel,got[channel]);
                }
                row.add("expected",SkillCodec.GSON.toJsonTree(wanted));row.add("actual",SkillCodec.GSON.toJsonTree(got));points.add(row);
            }
        }finally{
            org.lwjgl.opengl.GL30.glBindFramebuffer(org.lwjgl.opengl.GL30.GL_READ_FRAMEBUFFER,previous);
            org.lwjgl.opengl.GL11.glReadBuffer(readBuffer);
        }
        var result=new com.google.gson.JsonObject();result.addProperty("maxError",maxError);result.addProperty("maxChannel",maxChannel);result.add("points",points);
        check(maxChannel>.01f,"UI filter produced a black texture for the visible test scene");
        check(maxError<=2f/255,"UI filter GPU pixels disagree with the final vertical convolution: "+maxError);
        return result;
    }
    private static void sample(String name,Consumer<String> shot){
        var row=new com.google.gson.JsonObject();row.addProperty("name",name);row.addProperty("guiScale",Minecraft.getInstance().getWindow().getGuiScale());
        row.addProperty("uiScale",HudSettings.get().uiScale);row.addProperty("preview",screen().previewedPlan());row.add("view",RpgClient.talentPlanView.deepCopy());
        row.add("result",RpgClient.talentResult.deepCopy());row.addProperty("cultivation",RpgClient.state.get("cultivation").getAsLong());
        row.add("glass",SkillCodec.GSON.toJsonTree(Jx3Glass.snapshot()));
        if(screen().planConfirmation()!=null){row.add("yes",SkillCodec.GSON.toJsonTree(dialog().button(true)));row.add("checkbox",SkillCodec.GSON.toJsonTree(dialog().checkbox()));
            row.add("background",SkillCodec.GSON.toJsonTree(dialog().backgroundPaint()));
            check(dialog().backgroundPaint().get(0).quads().size()==9,"Original MessageBox background was flattened instead of sliced");
            var glass=Jx3Glass.snapshot();check(glass.captures()>0&&glass.maskDraws()>0&&glass.filterPasses()==glass.captures()*5&&glass.stateFailures()==0,"Original mask/filter surface did not render or leaked GL state");
            row.add("glassUniforms",glassUniforms());}
        samples.add(row);shot.accept("jx3-talent-plan-"+name+".png");
    }
    private static void prepare(net.minecraft.server.level.ServerPlayer p){
        check(p.server.getWorldData().getLevelName().equals("MirrorMoon-JX3-Backpack-Validation"),"Plan fixture requires disposable world");
        var r=RpgServer.get(p.server);var c=r.character(p);original=SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(c),PlayerProgress.Character.class);originalHealth=p.getHealth();
        var existing=r.library.all().stream().filter(s->s.kungfu.heart()&&s.ui.schoolId==1&&s.kungfu.mountId==10026).findFirst().orElse(null);
        var h=existing==null?Jx3KungfuValidation.heart(PREFIX+"heart",10026,true):existing;heart=h.id;
        try{
            if(existing==null){r.library.publish(h,r.library.revision(h.id));created.add(h.id);}
            for(int i=0;i<2;i++){
                var s=new SkillDefinition();s.id=PREFIX+"talent_"+i;s.ui.schoolId=1;s.ui.mountKungfuId=10026;s.ui.originalSkillId=i==0?24896:30654;s.kungfu.required=heart;
                var metadata=Jx3UiSkin.skillGuide().skills.get(s.ui.originalSkillId);s.name=metadata==null?"原奇穴"+i:metadata.name();if(metadata!=null)s.ui.iconId=metadata.iconId();
                s.growth.talentGroup=POOL;s.ui.talentKind=SkillUi.TalentKind.REGULAR;s.ui.order=i;s.targetMode=SkillDefinition.TargetMode.SELF;
                s.costs.clear();s.participatesInGcd=false;s.cooldownTicks=100;s.durationTicks=1;
                var effect=s.effects.get(0);effect.type=SkillDefinition.EffectType.HEAL;effect.recipient=SkillDefinition.Recipient.CASTER;effect.amount=2;effect.coefficient=0;effect.canCrit=false;
                r.library.publish(s,r.library.revision(s.id));created.add(s.id);skills.add(s.id);
            }
        }catch(Exception error){throw new IllegalStateException(error);}
        c.activeKungfu=heart;c.stats.level=130;c.cultivation=1000;c.talentPlan=1;c.heartTalentPlans.clear();c.talentPlans.clear();c.talents.clear();
        c.talents.put(POOL,skills.get(0));c.talentPlans.put(2,new LinkedHashMap<>(Map.of(POOL,skills.get(1))));c.skillRanks.put(heart,1);
        skills.forEach(id->c.skillRanks.put(id,1));c.loadout=Jx3ActionBarSlots.empty();c.itemShortcuts.clear();c.loadout.set(0,skills.get(0));c.loadout.set(127,skills.get(0));
        r.trainingReset(p);check(r.reload(),"Plan fixture reload failed");r.syncProgress(p);
    }
    private static TalentPlanChange quoted(){
        var v=RpgClient.talentPlanView;var versions=new LinkedHashMap<String,Integer>();v.getAsJsonObject("revisions").entrySet().forEach(e->versions.put(e.getKey(),e.getValue().getAsInt()));
        return new TalentPlanChange(UUID.randomUUID(),heart,v.get("currentPlan").getAsInt(),v.get("number").getAsInt(),v.get("current").getAsString(),v.get("target").getAsString(),v.get("cost").getAsLong(),versions,true);
    }
    private static final class MessageTextProbe extends Jx3ScaledScreen {
        private Jx3MessageDialog message;
        private Jx3MessageText.Flow styles;
        MessageTextProbe(){super(net.minecraft.network.chat.Component.literal("Original MessageBox FontScheme runs"));}
        @Override protected void initContents(){
            message=new Jx3MessageDialog(List.of(new Jx3AttributeText.Fragment(Jx3UiSkin.originalText("STR_EQUIPBOX_EXTRACT_CONFIRM","").replace("<D0>","武器"),0),
                    new Jx3AttributeText.Fragment(Jx3UiSkin.originalText("STR_EQUIPBOX_CONFIRM_MAX",""),196)),
                    Jx3UiSkin.originalText("STR_HOTKEY_SURE","确定"),Jx3UiSkin.originalText("STR_HOTKEY_CANCEL","取消"),width,height,()->{},()->{});
            styles=Jx3MessageText.layout(List.of(new Jx3AttributeText.Fragment("原投影 ABC01 · ",18),
                    new Jx3AttributeText.Fragment("原描边 剑网三",224)),Math.max(1,width-40),.5f);
        }
        void verify(String name)throws Exception{
            var schemes=message.textPaint().rows().stream().flatMap(row->row.parts().stream()).map(Jx3MessageText.Part::scheme).collect(java.util.stream.Collectors.toSet());
            check(schemes.containsAll(Set.of(0,196)),"Original mixed MessageBox lost its source font schemes");
            check(Jx3UiSkin.fontMetrics(Jx3UiSkin.font(18)).projectionOffset()>0&&Jx3UiSkin.borderFont(Jx3UiSkin.font(224))!=null,"Original mixed-run styles are unavailable");
            var row=new com.google.gson.JsonObject();row.addProperty("name",name);row.addProperty("guiScale",Minecraft.getInstance().getWindow().getGuiScale());
            row.addProperty("uiScale",HudSettings.get().uiScale);row.add("schemes",SkillCodec.GSON.toJsonTree(schemes));
            var geometry=new com.google.gson.JsonArray();
            for(var line:message.textPaint().rows()){
                var item=new com.google.gson.JsonObject();item.addProperty("width",line.width());item.addProperty("height",line.height());
                var runs=new com.google.gson.JsonArray();float measured=0;
                for(var part:line.parts()){
                    float actual=Jx3UiSkin.font(part.scheme()).getSplitter().stringWidth(part.text());
                    check(Math.abs(actual-part.width())<.00001,"Rich layout and actual original glyph advances disagree");measured+=actual;
                    var run=new com.google.gson.JsonObject();run.addProperty("scheme",part.scheme());run.addProperty("width",actual);runs.add(run);
                }
                check(Math.abs(measured-line.width())<.00001,"Rich line width was rounded before alignment");item.add("runs",runs);geometry.add(item);
            }
            row.add("lines",geometry);row.add("glyphAtlas",glyphAtlas());samples.add(row);
        }
        private com.google.gson.JsonObject glyphAtlas()throws Exception{
            var result=new com.google.gson.JsonObject();var fonts=new LinkedHashMap<String,net.minecraft.client.gui.Font>();
            fonts.put("18.body",Jx3UiSkin.font(18));fonts.put("224.body",Jx3UiSkin.font(224));fonts.put("224.border",Jx3UiSkin.borderFont(Jx3UiSkin.font(224)));
            fonts.put("minecraft.default",Minecraft.getInstance().font);
            for(var entry:fonts.entrySet()){
                var set=((com.ultimate_kevin.mirror_moon_engine.mixin.FontAccessor)entry.getValue()).mirrorMoon$getFontSet(new net.minecraft.resources.ResourceLocation("minecraft","default"));
                var font=new com.google.gson.JsonObject();var glyphs=new com.google.gson.JsonArray();
                for(int character:"原投影 ABC01 · 描边剑网三😀".codePoints().distinct().toArray()){
                    var glyph=new com.google.gson.JsonObject();glyph.addProperty("character",new String(Character.toChars(character)));glyph.addProperty("codepoint",character);
                    var info=set.getGlyphInfo(character,false);var baked=set.getGlyph(character);glyph.addProperty("advance",info.getAdvance());
                    if(baked instanceof com.ultimate_kevin.mirror_moon_engine.rpg.client.font.Jx3BakedGlyph original){glyph.addProperty("atlasX",original.atlasX());glyph.addProperty("atlasY",original.atlasY());}
                    var fields=new com.google.gson.JsonObject();var values=new com.google.gson.JsonArray();
                    for(var field:net.minecraft.client.gui.font.glyphs.BakedGlyph.class.getDeclaredFields())if(field.getType()==float.class){
                        field.setAccessible(true);float value=field.getFloat(baked);fields.addProperty(field.getName(),value);values.add(value);
                    }
                    glyph.add("bakedFields",fields);glyph.add("bakedValues",values);
                    info.bake(sheet->{
                        glyph.addProperty("pixelWidth",sheet.getPixelWidth());glyph.addProperty("pixelHeight",sheet.getPixelHeight());glyph.addProperty("oversample",sheet.getOversample());
                        for(var field:sheet.getClass().getDeclaredFields())if(field.getType()==com.ultimate_kevin.mirror_moon_engine.rpg.client.font.Jx3FreeTypeFont.Raster.class){
                            try{
                                field.setAccessible(true);var raster=(com.ultimate_kevin.mirror_moon_engine.rpg.client.font.Jx3FreeTypeFont.Raster)field.get(sheet);
                                glyph.addProperty("rasterSha256",java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(raster.pixels())));
                                glyph.addProperty("rasterLeft",raster.left());glyph.addProperty("rasterTop",raster.top());
                            }catch(Exception failure){throw new IllegalStateException(failure);}
                        }
                        return baked;
                    });glyphs.add(glyph);
                }
                font.add("glyphs",glyphs);var textures=new com.google.gson.JsonArray();
                int bound=org.lwjgl.opengl.GL11.glGetInteger(org.lwjgl.opengl.GL11.GL_TEXTURE_BINDING_2D);
                try{
                    for(var field:net.minecraft.client.gui.font.FontSet.class.getDeclaredFields()){
                        field.setAccessible(true);var value=field.get(set);
                        if(value instanceof List<?> list)for(var candidate:list)if(candidate instanceof net.minecraft.client.gui.font.FontTexture texture){
                            org.lwjgl.opengl.GL11.glBindTexture(org.lwjgl.opengl.GL11.GL_TEXTURE_2D,texture.getId());
                            var item=new com.google.gson.JsonObject();item.addProperty("id",texture.getId());
                            var flags=new com.google.gson.JsonObject();
                            for(var flag:net.minecraft.client.gui.font.FontTexture.class.getDeclaredFields())if(flag.getType()==boolean.class){flag.setAccessible(true);flags.addProperty(flag.getName(),flag.getBoolean(texture));}
                            item.add("flags",flags);
                            item.addProperty("minFilter",org.lwjgl.opengl.GL11.glGetTexParameteri(org.lwjgl.opengl.GL11.GL_TEXTURE_2D,org.lwjgl.opengl.GL11.GL_TEXTURE_MIN_FILTER));
                            item.addProperty("magFilter",org.lwjgl.opengl.GL11.glGetTexParameteri(org.lwjgl.opengl.GL11.GL_TEXTURE_2D,org.lwjgl.opengl.GL11.GL_TEXTURE_MAG_FILTER));textures.add(item);
                        }
                    }
                }finally{org.lwjgl.opengl.GL11.glBindTexture(org.lwjgl.opengl.GL11.GL_TEXTURE_2D,bound);}
                font.add("textures",textures);result.add(entry.getKey(),font);
            }
            return result;
        }
        @Override protected void renderContents(net.minecraft.client.gui.GuiGraphics g,int x,int y,float partial){
            g.fill(12,20,width-12,height-20,0xF025343A);
            g.fill(20,48,width-20,88,0xFF85959D);Jx3MessageText.draw(g,styles,20,60,width-40);
            message.render(g,x,y,partial);
        }
        @Override public boolean isPauseScreen(){return false;}
    }
    public static boolean tick(int tick,Consumer<String> shot)throws Exception{
        var mc=Minecraft.getInstance();
        if(tick==0){
            originalScale=HudSettings.get().uiScale;originalGui=mc.options.guiScale().get();originalReplace=PlayerCastSettings.get().autoReplaceTalents;
            originalMode=com.ultimate_kevin.mirror_moon_engine.config.Config.GSON.instance().controlMode;
            check(PlayerCastSettings.autoReplaceTalents(false),"Cannot save checkbox preference");HudSettings.get().uiScale=.75;mc.options.guiScale().set(2);mc.resizeDisplay();server(Jx3TalentPlanValidation::prepare);
        }
        if(tick==20)mc.setScreen(new Jx3SkillScreen(heart));
        if(tick==35){check(screen().planPreviewReady(),"Current plan preview did not arrive");sample("current-gui2",shot);}
        if(tick==45)click(screen().presetHit(2));
        if(tick==55){check(screen().planPreviewReady()&&screen().previewedPlan()==2,"Number click did not preview plan2");
            server(p->{var c=RpgServer.get(p.server).character(p);check(c.talentPlan==1&&c.cultivation==1000&&c.talents.get(POOL).equals(skills.get(0))&&c.heartTalentPlans.isEmpty(),"Preview mutated the plan, wallet or saved books");});sample("preview-only-gui2",shot);}
        if(tick==60)click(screen().enablePlanHit());
        if(tick==70){check(dialog().checkbox()!=null&&RpgClient.talentPlanView.get("cost").getAsLong()==300,"Original fee or checkbox missing");sample("confirm-300-gui2",shot);}
        if(tick==72){
            com.ultimate_kevin.mirror_moon_engine.config.Config.GSON.instance().controlMode=com.ultimate_kevin.mirror_moon_engine.client.ControlMode.TRADITIONAL;
            cameraYaw=com.ultimate_kevin.mirror_moon_engine.mod.Mod.yaw;walkX=mc.player.getX();walkZ=mc.player.getZ();pointer(2,60);pointer(2,60);mouse(1,true);pointer(28,47);
            check(Jx3ScreenCamera.dragging(),"Plan confirmation captured background camera gesture");
            ((com.ultimate_kevin.mirror_moon_engine.mixin.KeyboardInputAccessor)mc.keyboardHandler).mirrorMoon$keyPress(mc.getWindow().getWindow(),mc.options.keyUp.getKey().getValue(),0,GLFW.GLFW_PRESS,0);
        }
        if(tick==78){check(Math.abs(net.minecraft.util.Mth.wrapDegrees(com.ultimate_kevin.mirror_moon_engine.mod.Mod.yaw-cameraYaw))>.1&&Math.hypot(mc.player.getX()-walkX,mc.player.getZ()-walkZ)>.1,"Plan confirmation blocked camera or movement");mouse(1,false);
            ((com.ultimate_kevin.mirror_moon_engine.mixin.KeyboardInputAccessor)mc.keyboardHandler).mirrorMoon$keyPress(mc.getWindow().getWindow(),mc.options.keyUp.getKey().getValue(),0,GLFW.GLFW_RELEASE,0);}
        if(tick==80)localClick(dialog().button(false));
        if(tick==90){check(screen().planConfirmation()==null,"Cancel left plan confirmation open");server(p->{var c=RpgServer.get(p.server).character(p);check(c.cultivation==1000&&c.talentPlan==1&&c.heartTalentPlans.isEmpty(),"Cancel mutated data");});}
        if(tick==100)click(screen().enablePlanHit());
        if(tick==110)localClick(dialog().button(true));
        if(tick==125){check(!screen().planPending()&&RpgClient.talentResult.get("accepted").getAsBoolean(),"Plan enable did not receive a successful correlated result");
            server(p->{var c=RpgServer.get(p.server).character(p);check(c.talentPlan==2&&c.cultivation==700&&c.talents.get(POOL).equals(skills.get(1))&&c.loadout.get(0).equals(skills.get(0)),"Unchecked enable commit differs");
                check(c.heartTalentPlans.get(heart).plans.get(1).get(POOL).equals(skills.get(0)),"Automatic saving lost plan1");});sample("unchecked-enabled-gui2",shot);
            RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.Equip(0,skills.get(1)));RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.Equip(127,skills.get(1)));}
        if(tick==135)click(screen().presetHit(1));
        if(tick==150)click(screen().enablePlanHit());
        if(tick==160){localClick(dialog().checkbox());check(PlayerCastSettings.get().autoReplaceTalents,"Auto-replace checkbox callback failed");}
        if(tick==170)localClick(dialog().button(true));
        if(tick==185){server(p->{var r=RpgServer.get(p.server);var c=r.character(p);check(c.talentPlan==1&&c.cultivation==400&&c.loadout.get(0).equals(skills.get(0))&&c.loadout.get(127).equals(skills.get(0)),"Checked native-fee switch did not replace every shortcut");r.trainingReset(p);p.setHealth(10);});sample("checked-enabled-gui2",shot);}
        if(tick==195)RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.Cast(0,-1,0,0,0));
        if(tick==210)server(p->{var c=RpgServer.get(p.server).character(p);check(p.getHealth()==12&&c.clock.recovery().containsKey(skills.get(0)),"New shortcut did not use the existing custom skill runtime");});
        if(tick==220)click(screen().presetHit(2));
        if(tick==235){stale=quoted();click(screen().enablePlanHit());dialog();}
        if(tick==245)server(p->{var r=RpgServer.get(p.server);r.character(p).heartTalentPlans.get(heart).plans.put(2,new LinkedHashMap<>(Map.of(POOL,skills.get(0))));r.syncProgress(p);});
        if(tick==255)check(screen().planConfirmation()==null,"Changed saved target did not auto-close old confirmation");
        if(tick==260)RpgNetwork.CHANNEL.sendToServer(stale);
        if(tick==275){check(!RpgClient.talentResult.get("accepted").getAsBoolean(),"Server accepted a stale quoted target");server(p->{var c=RpgServer.get(p.server).character(p);check(c.cultivation==400&&c.talentPlan==1,"Stale quote partially committed");});sample("stale-rejected-gui2",shot);}
        if(tick==285)server(p->{var r=RpgServer.get(p.server);var c=r.character(p);c.cultivation=100;c.heartTalentPlans.get(heart).plans.put(2,new LinkedHashMap<>(Map.of(POOL,skills.get(1))));r.syncProgress(p);});
        if(tick==305){check(screen().planPreviewReady()&&!RpgClient.talentPlanView.get("failure").getAsString().isEmpty(),"Insufficient wallet did not disable the quote");click(screen().enablePlanHit());check(screen().planConfirmation()==null,"Disabled quote opened a confirmation");sample("insufficient-gui2",shot);}
        if(tick==320){HudSettings.get().uiScale=1.25;mc.options.guiScale().set(4);mc.resizeDisplay();server(p->{var r=RpgServer.get(p.server);r.character(p).cultivation=1000;r.syncProgress(p);});}
        if(tick==345)click(screen().enablePlanHit());
        if(tick==355){dialog();sample("confirm-300-gui4",shot);}
        if(tick==365)localClick(dialog().button(false));
        if(tick==380){
            mc.setScreen(null);server(p->{var r=RpgServer.get(p.server);r.logout(p);var c=r.character(p);
                try{for(String id:created)r.library.delete(id,r.library.revision(id));for(var field:PlayerProgress.Character.class.getFields())field.set(c,field.get(original));}catch(Exception error){throw new IllegalStateException(error);}
                r.login(p);p.setHealth(originalHealth);r.reload();r.syncProgress(p);});
            PlayerCastSettings.autoReplaceTalents(originalReplace);HudSettings.get().uiScale=originalScale;mc.options.guiScale().set(originalGui);mc.resizeDisplay();com.ultimate_kevin.mirror_moon_engine.config.Config.GSON.instance().controlMode=originalMode;
        }
        if(tick==390){HudSettings.get().uiScale=.75;mc.options.guiScale().set(2);mc.resizeDisplay();mc.setScreen(new MessageTextProbe());}
        if(tick==400){((MessageTextProbe)mc.screen).verify("message-rich-gui2");shot.accept("jx3-message-rich-fonts-gui2.png");}
        if(tick==410){HudSettings.get().uiScale=1.25;mc.options.guiScale().set(4);mc.resizeDisplay();}
        if(tick==420){((MessageTextProbe)mc.screen).verify("message-rich-gui4");shot.accept("jx3-message-rich-fonts-gui4.png");}
        if(tick==430){messageFontsBefore=com.ultimate_kevin.mirror_moon_engine.rpg.client.font.Jx3FreeTypeFont.liveFonts();messageReload=mc.reloadResourcePacks();}
        if(tick>430&&messageReload!=null&&messageReload.isDone()){
            messageReload.join();messageReload=null;
            check(com.ultimate_kevin.mirror_moon_engine.rpg.client.font.Jx3FreeTypeFont.liveFonts()==messageFontsBefore,"Mixed MessageBox resource reload leaked or dropped fonts");
            messageReloadHidden=tick;
        }
        if(messageReloadHidden>=0&&mc.getOverlay()!=null)messageReloadHidden=tick;
        if(messageReloadHidden>=0&&tick>=messageReloadHidden+8&&messageReloadShot<0){
            ((MessageTextProbe)mc.screen).verify("message-rich-after-reload");shot.accept("jx3-message-rich-fonts-after-reload.png");messageReloadShot=tick;
        }
        if(messageReloadShot>=0&&tick>=messageReloadShot+10){
            mc.setScreen(null);HudSettings.get().uiScale=originalScale;mc.options.guiScale().set(originalGui);mc.resizeDisplay();
            var out=mc.gameDirectory.toPath().toAbsolutePath().normalize().getParent().resolve("build");Files.createDirectories(out.resolve("ui-port"));
            Files.writeString(out.resolve("ui-port/talent-plan-native-metrics.json"),SkillCodec.GSON.toJson(samples));
            Files.writeString(out.resolve("jx3-talent-plan-client-result.txt"),"PASS\nActual original numbered preview and enable/MessageBox callbacks, real packets40/41, source300 fee, shortcut replacement, stale/insufficient rejection and custom heal/cooldown. GPU constants and eight-point pixels pass at GUI2/4. Original mixed FontScheme0/196 line widths, projection/outline runs and resource reload pass with stable native font count at GUI2/4. Physical hardware/IME, externalTCP and full visual/UI acceptance remain pending.\n");return true;}
        if(tick>2400)throw new IllegalStateException("Mixed MessageBox resource reload did not finish");
        return false;
    }
}
