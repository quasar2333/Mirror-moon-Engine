package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/** Bounds apply to files and packets alike; malformed drafts never mutate the live library. */
public final class SkillCodec {
    public static final int MAX_JSON_BYTES = 256 * 1024;
    public static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping()
            .registerTypeAdapter(net.minecraft.world.phys.Vec3.class,new CoordinateAdapter().nullSafe()).create();
    private static final Pattern ID = Pattern.compile("[a-z0-9_]{1,32}:[a-z0-9_/]{1,64}");
    private SkillCodec() {}

    /** Minecraft field names differ in production. Coordinates have an explicit, stable wire schema. */
    private static final class CoordinateAdapter extends com.google.gson.TypeAdapter<net.minecraft.world.phys.Vec3> {
        @Override public void write(com.google.gson.stream.JsonWriter writer,net.minecraft.world.phys.Vec3 point)throws java.io.IOException {
            writer.beginObject().name("x").value(point.x).name("y").value(point.y).name("z").value(point.z).endObject();
        }
        @Override public net.minecraft.world.phys.Vec3 read(com.google.gson.stream.JsonReader reader)throws java.io.IOException {
            var point=com.google.gson.JsonParser.parseReader(reader).getAsJsonObject();
            if(!point.has("x")||!point.has("y")||!point.has("z"))throw new com.google.gson.JsonParseException("坐标需要 x、y、z");
            double x=point.get("x").getAsDouble(),y=point.get("y").getAsDouble(),z=point.get("z").getAsDouble();
            if(!Double.isFinite(x)||!Double.isFinite(y)||!Double.isFinite(z))throw new com.google.gson.JsonParseException("坐标必须为有限数值");
            return new net.minecraft.world.phys.Vec3(x,y,z);
        }
    }

    public static String encode(SkillDefinition skill) { return GSON.toJson(skill); }
    public static SkillDefinition copy(SkillDefinition skill) { return decode(encode(skill)); }

    public static SkillDefinition decode(String json) {
        if (json == null || json.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > MAX_JSON_BYTES)
            throw new IllegalArgumentException("技能文件不能超过 256 KiB");
        int depth = 0; boolean quoted = false, escaped = false;
        for (char c : json.toCharArray()) {
            if (escaped) { escaped = false; continue; }
            if (quoted && c == '\\') { escaped = true; continue; }
            if (c == '"') { quoted = !quoted; continue; }
            if (!quoted && (c == '{' || c == '[') && ++depth > 16)
                throw new IllegalArgumentException("技能数据嵌套过深");
            if (!quoted && (c == '}' || c == ']')) depth--;
        }
        try {
            SkillDefinition result = GSON.fromJson(json, SkillDefinition.class);
            var tree=com.google.gson.JsonParser.parseString(json);
            if(result!=null&&tree.isJsonObject()){
                var object=tree.getAsJsonObject();legacyScale(result.visual,object.get("visual"));
                if(!object.has("participatesInGcd")&&result.gcdGroup==SkillDefinition.GcdGroup.NONE){result.participatesInGcd=false;result.gcdGroup=SkillDefinition.GcdGroup.NORMAL;}
                if(result.effects!=null&&object.has("effects")&&object.get("effects").isJsonArray())for(int i=0;i<Math.min(result.effects.size(),object.getAsJsonArray("effects").size());i++){
                    var fx=result.effects.get(i);var node=object.getAsJsonArray("effects").get(i);if(fx!=null&&node.isJsonObject())legacyScale(fx.style,node.getAsJsonObject().get("style"));
                    if(fx!=null&&fx.type==SkillDefinition.EffectType.DASH&&fx.movement!=null&&node.isJsonObject()){
                        var path=node.getAsJsonObject().get("movement");
                        if(path!=null&&path.isJsonObject()&&!path.getAsJsonObject().has("speed")){
                            // Retain the authored displacement duration and curve in older saves.
                            fx.movement.timing=SkillDefinition.TravelTiming.DURATION;
                            fx.movement.speed=Math.max(.25,fx.amount*20/Math.max(1,fx.movement.ticks));
                        }
                    }
                }
            }
            List<String> errors = validate(result);
            if (!errors.isEmpty()) throw new IllegalArgumentException(String.join("；", errors));
            return result;
        } catch (com.google.gson.JsonParseException e) {
            throw new IllegalArgumentException("技能 JSON 无法读取：" + e.getMessage(), e);
        }
    }
    private static void legacyScale(SkillDefinition.Visual visual,com.google.gson.JsonElement node){if(visual!=null&&node!=null&&node.isJsonObject()&&!node.getAsJsonObject().has("endScale"))visual.endScale=visual.scale;}

    public static List<String> validate(SkillDefinition s) {
        List<String> e = new ArrayList<>();
        if (s == null) { e.add("缺少技能定义"); return e; }
        if (s.format != 1) e.add("不支持的技能格式版本");
        if (s.id == null || !ID.matcher(s.id).matches() || s.id.endsWith("/") || s.id.contains(":/") || s.id.contains("//")) e.add("标识需为命名空间:小写英文名称");
        text(e, "名称", s.name, 64, false); text(e, "说明", s.description, 1200, true);
        text(e, "分类", s.category, 40, false);
        if(s.icon==null||!s.icon.isEmpty()&&!s.icon.matches("[a-f0-9]{64}"))e.add("图标资源编号无效");
        number(e,"内置图标",s.iconIndex,0,15);
        if (s.ui == null || !s.ui.valid()) e.add("武学显示归属无效");
        if (s.kungfu == null || !s.kungfu.valid(s)) e.add("心法定义或招式所属心法无效");
        motion(e,s.motion,"人物：");
        if(s.hitbox==null)e.add("缺少命中盒参数");
        else {
            text(e,"命中骨骼",s.hitbox.bone,96,false);
            number(e,"命中盒X",s.hitbox.x,-16,16);number(e,"命中盒Y",s.hitbox.y,-16,16);number(e,"命中盒Z",s.hitbox.z,-16,16);
            number(e,"命中盒宽",s.hitbox.width,.05,16);number(e,"命中盒高",s.hitbox.height,.05,16);number(e,"命中盒深",s.hitbox.depth,.05,16);
            if(s.shape==SkillDefinition.Shape.BONE&&(s.motion==null||s.motion.asset.isEmpty()))e.add("骨骼命中需要先导入人物动作");
        }
        if (s.castMode == null || s.targetMode == null || s.shape == null || s.gcdGroup == null || s.groundCast == null || s.mountPolicy == null) e.add("请选择施法、目标、范围与公共冷却类型");
        number(e,"运功时间",s.castTicks,0,1200);number(e,"读条起手宽限",s.stationaryGraceTicks,0,20); number(e,"动作时长",s.durationTicks,1,1200);
        number(e,"调息",s.cooldownTicks,0,72000);
        number(e,"充能",s.charges,1,8); number(e,"距离",s.range,0,64);
        number(e,"半径",s.radius,0,32); number(e,"夹角",s.angle,1,360);
        number(e,"范围旋转角度",s.angleOffset,-360,360);
        number(e,"目标上限",s.maxTargets,1,32);
        if (s.castMode == SkillDefinition.CastMode.CAST && s.castTicks < 1) e.add("读条技能需要运功时间");
        text(e,"前置状态",s.requiresBuff,64,true); text(e,"禁止状态",s.forbidsBuff,64,true);
        if(SkillDefinition.RIDING_BUFF.equals(s.requiresBuff)&&s.consumeRequiredBuff)e.add("骑乘状态由实际上下坐骑维护，不可消耗；请关闭消耗前置状态");
        if(s.castRequirements==null)e.add("缺少释放条件");else e.addAll(s.castRequirements.validate("释放："));
        if(s.growth==null)e.add("缺少招式成长配置");else e.addAll(s.growth.validate());
        e.addAll(SkillRecipe.validate(s.recipes));
        if(s.ui!=null&&s.growth!=null&&((s.ui.talentKind==SkillUi.TalentKind.MIXED)!=(s.growth.talentChoices==3)
                ||s.growth.talentChoices==3&&s.growth.talentGroup.isEmpty()))e.add("混选显示必须对应同一三选奇穴池");
        if (s.costs == null || s.costs.size() > 4) e.add("资源消耗最多 4 项");
        else s.costs.forEach((k,v) -> { text(e,"资源名",k,32,false); if(v == null) e.add("资源数值缺失"); else number(e,"资源消耗",v,0,10000); });
        visual(e,s.visual,"表现：");
        if (s.effects == null || s.effects.isEmpty() && (s.kungfu == null || !s.kungfu.heart()) || s.effects != null && s.effects.size() > 64) e.add("时间轴需要 1–64 个效果；心法定义使用空时间轴");
        else for (int i=0;i<s.effects.size();i++) {
            var fx = s.effects.get(i); String p = "效果 " + (i+1) + "：";
            if(fx == null) { e.add(p+"数据缺失"); continue; }
            if(fx.type == null || fx.recipient == null || fx.damageKind == null || fx.magicSchool == null || fx.visual == null || fx.trigger == null) e.add(p+"类型无效");
            number(e,p+"时刻 / 触发延迟",fx.at,0,s.durationTicks-1); number(e,p+"持续",fx.duration,0,12000);
            number(e,p+"间隔",fx.interval,1,1200); number(e,p+"数值",fx.amount,-10000,100000);
            number(e,p+"重复时长",fx.repeatFor,0,s.durationTicks-fx.at);
            number(e,p+"属性系数",fx.coefficient,0,100); number(e,p+"固定系数",fx.fixedCoefficient,0,100);
            number(e,p+"会心几率加成",fx.criticalChanceBonus,0,1);
            number(e,p+"层数",fx.maxStacks,1,32); text(e,p+"关联标识",fx.key,96,true);
            number(e,p+"命中扩散半径",fx.area,0,32);
            number(e,p+"模块来源起点",fx.sourceMin,0,i);
            if(fx.style!=null)visual(e,fx.style,p);
            if(fx.selection==null)e.add(p+"缺少目标选择");
            else {var t=fx.selection;if(t.policy==null||t.shape==null)e.add(p+"目标策略无效");number(e,p+"选择距离",t.range,0,64);number(e,p+"选择半径",t.radius,0,32);number(e,p+"选择角度",t.angle,1,360);number(e,p+"范围旋转",t.angleOffset,-360,360);number(e,p+"选择上限",t.maxTargets,1,32);
                if(t.shape==SkillDefinition.Shape.BONE&&t.policy!=SkillDefinition.TargetPolicy.INHERIT&&(fx.boneMotion==null?s.motion==null||s.motion.asset.isEmpty():fx.boneMotion.asset.isEmpty()))e.add(p+"骨骼事件需要人物动作");}
            if(fx.condition==null)e.add(p+"缺少条件参数");
            else {var c=fx.condition;if(c.subject==null)e.add(p+"条件对象无效");number(e,p+"触发几率",c.chance,0,1);number(e,p+"生命下限",c.healthMin,0,1);number(e,p+"生命上限",c.healthMax,0,1);if(c.healthMin>c.healthMax)e.add(p+"生命条件上下限颠倒");number(e,p+"距离下限",c.distanceMin,0,64);number(e,p+"距离上限",c.distanceMax,0,64);if(c.distanceMin>c.distanceMax)e.add(p+"距离条件上下限颠倒");number(e,p+"资源门槛",c.resourceMin,0,10000);text(e,p+"需要状态",c.requiresBuff,64,true);text(e,p+"禁止状态",c.forbidsBuff,64,true);text(e,p+"条件资源",c.resource,32,true);text(e,p+"实体标签",c.entityTag,64,true);text(e,p+"互斥分支组",c.branch,32,true);}
            if(fx.condition!=null){if(fx.condition.requirements==null)e.add(p+"缺少组合条件");else e.addAll(fx.condition.requirements.validate(p));}
            if(fx.motion!=null)motion(e,fx.motion,p);
            if(fx.boneMotion!=null)motion(e,fx.boneMotion,p);
            if(fx.hitbox!=null){var h=fx.hitbox;text(e,p+"骨骼",h.bone,96,false);number(e,p+"碰撞X",h.x,-16,16);number(e,p+"碰撞Y",h.y,-16,16);number(e,p+"碰撞Z",h.z,-16,16);number(e,p+"碰撞宽",h.width,.05,16);number(e,p+"碰撞高",h.height,.05,16);number(e,p+"碰撞深",h.depth,.05,16);}
            text(e,p+"指令",fx.command,256,true);
            if(fx.trigger==SkillDefinition.Trigger.ON_HIT||fx.trigger==SkillDefinition.Trigger.ON_CRIT) {
                if(fx.source < -1 || fx.source >= i)e.add(p+"命中来源必须是之前的伤害 / 飞行物事件");
                else if(fx.source>=0 && !hitSource(s.effects.get(fx.source)))e.add(p+"命中来源必须造成伤害");
                else if(fx.source==-1 && fx.sourceMin>=0&&fx.sourceMin<=i&&s.effects.subList(fx.sourceMin,i).stream().noneMatch(SkillCodec::hitSource))e.add(p+"前方没有可触发命中的事件");
            }
            if(fx.type==SkillDefinition.EffectType.PROJECTILE && fx.recipient==SkillDefinition.Recipient.CASTER)e.add(p+"飞行物应作用于命中目标");
            if(fx.type==SkillDefinition.EffectType.COMMAND && (fx.command==null || fx.command.isBlank() || fx.command.startsWith("/") || fx.command.chars().anyMatch(c->c<32)))e.add(p+"请输入不带斜杠的单行服务器指令");
            if (fx.type != SkillDefinition.EffectType.RESOURCE && fx.amount < 0) e.add(p+"此效果数值不可为负");
            if (switch(fx.type == null ? SkillDefinition.EffectType.DAMAGE : fx.type) {
                case SLOW, HEALING_REDUCTION, RESISTANCE -> true; default -> false;
            } && fx.amount > 0.95) e.add(p+"比例应在 0–0.95 之间");
            if (fx.type == SkillDefinition.EffectType.DASH && fx.amount > 32) e.add(p+"位移距离最多 32 格");
            if(fx.type==SkillDefinition.EffectType.DASH){
                if(fx.movement==null)e.add(p+"缺少位移轨迹");
                else {var m=fx.movement;if(m.mode==null||m.curve==null||m.timing==null||m.direction==null)e.add(p+"位移模式或速度曲线无效");number(e,p+"位移时长",m.ticks,1,m.mode==SkillDefinition.TravelMode.GLIDE?1200:200);number(e,p+"跨台阶高度",m.stepHeight,0,1.25);number(e,p+"滑翔下沉速度",m.sinkSpeed,0,20);number(e,p+"滑翔转向速度",m.turnRate,1,720);number(e,p+"持续消耗",m.upkeepCost,0,10000);if(m.upkeepResource==null||!m.upkeepResource.matches("[a-z0-9_]{1,32}"))e.add(p+"持续消耗资源无效");number(e,p+"弹道速度",m.speed,.25,640);number(e,p+"抛物线高度",m.arcHeight,0,12);number(e,p+"高度变化",m.verticalOffset,-32,32);if(m.points==null||m.points.size()>16)e.add(p+"路径点最多 16 个");else for(var point:m.points){if(point==null){e.add(p+"路径点无效");continue;}number(e,p+"路径进度",point.progress,0,1);number(e,p+"路径左右偏移",point.side,-32,32);number(e,p+"路径高度偏移",point.height,-32,32);}}
            }
            if(fx.type==SkillDefinition.EffectType.MOUNT){
                if(fx.recipient!=SkillDefinition.Recipient.CASTER)e.add(p+"骑乘操作只能作用于施法者");
                if(fx.mount==null||fx.mount.action==null)e.add(p+"缺少坐骑设置");
                else {var m=fx.mount;if(m.entity==null||!m.entity.matches("[a-z0-9_.-]+:[a-z0-9_./-]+"))e.add(p+"坐骑类型需为命名空间:名称");text(e,p+"坐骑名称",m.name,32,false);number(e,p+"寻找坐骑范围",m.radius,1,32);number(e,p+"召唤保留时间",m.lifetimeTicks,20,72000);}
            }
            if((fx.type==SkillDefinition.EffectType.BUFF||fx.type==SkillDefinition.EffectType.REMOVE_BUFF)&&SkillDefinition.RIDING_BUFF.equals(fx.key))e.add(p+"骑乘状态由实际上下坐骑自动维护，请使用骑乘效果");
            if(fx.trigger==SkillDefinition.Trigger.ON_ARRIVE){
                if(fx.source< -1||fx.source>=i)e.add(p+"抵达来源必须是之前的位移事件");
                else if(fx.source>=0&&s.effects.get(fx.source).type!=SkillDefinition.EffectType.DASH)e.add(p+"抵达来源必须是位移事件");
                else if(fx.source==-1&&fx.sourceMin>=0&&fx.sourceMin<=i&&s.effects.subList(fx.sourceMin,i).stream().noneMatch(f->f.type==SkillDefinition.EffectType.DASH))e.add(p+"前方没有可触发抵达的位移事件");
            }
            if ((fx.type == SkillDefinition.EffectType.BUFF || fx.type == SkillDefinition.EffectType.REMOVE_BUFF
                    || fx.type == SkillDefinition.EffectType.RESET_COOLDOWN || fx.type == SkillDefinition.EffectType.RESOURCE)
                    && (fx.key == null || fx.key.isBlank())) e.add(p+"需要关联标识");
        }
        return e;
    }
    private static void motion(List<String> e,SkillDefinition.Motion motion,String p){
        if(motion==null)e.add(p+"缺少人物动作参数");
        else {
            if(motion.asset==null||!motion.asset.isEmpty()&&!motion.asset.matches("[a-f0-9]{64}"))e.add("人物动作资源编号无效");
            text(e,"人物动画",motion.animation,96,true);
            number(e,"动作速度",motion.speed,.05,8);number(e,"动作起点",motion.trimStart,0,600);number(e,"动作终点",motion.trimEnd,0,600);
            number(e,"动作淡入",motion.blendIn,0,3);number(e,"动作淡出",motion.blendOut,0,3);
            if(motion.trimEnd>0&&motion.trimEnd<=motion.trimStart)e.add("动作终点必须晚于起点");
            if(motion.bones==null||motion.bones.size()>6)e.add("人物骨骼映射最多六项");
            else motion.bones.forEach((k,v)->{if(!java.util.Set.of("head","body","right_arm","left_arm","right_leg","left_leg").contains(k))e.add("未知人物部位："+k);text(e,"骨骼映射",v,96,true);});
        }
    }
    private static boolean hitSource(SkillDefinition.Effect fx) {
        return fx!=null&&(fx.type==SkillDefinition.EffectType.DAMAGE||fx.type==SkillDefinition.EffectType.PROJECTILE);
    }
    private static void visual(List<String> e,SkillDefinition.Visual v,String p) {
        if(v==null){e.add(p+"缺少视觉参数");return;}
        if(v.shape==null||v.anchor==null||v.trajectory==null||v.material==null)e.add(p+"无效的形态、挂点、轨迹或材质");
        number(e,p+"X偏移",v.offsetX,-16,16);number(e,p+"Y偏移",v.offsetY,-16,16);number(e,p+"Z偏移",v.offsetZ,-16,16);
        if(v.color==null||!v.color.matches("[0-9a-fA-F]{6}")||v.accent==null||!v.accent.matches("[0-9a-fA-F]{6}"))e.add(p+"颜色需为六位十六进制");
        number(e,p+"开始缩放",v.scale,.05,16);number(e,p+"结束缩放",v.endScale,.05,16);
        number(e,p+"宽度",v.width,.1,32);number(e,p+"厚度",v.thickness,.01,8);number(e,p+"长度",v.length,.1,64);
        number(e,p+"速度",v.speed,.1,128);number(e,p+"旋转",v.rotation,-360,360);number(e,p+"自转",v.spin,-720,720);
        number(e,p+"弧线高度",v.arcHeight,0,32);number(e,p+"透明度",v.opacity,0,1);number(e,p+"辉光",v.glow,0,3);
        number(e,p+"数量",v.count,1,12);number(e,p+"扩散角",v.spread,0,180);number(e,p+"视觉寿命",v.lifeTicks,1,1200);
        if(v.asset==null||!v.asset.matches("[a-z0-9_-]{0,64}"))e.add(p+"资源包名称无效");
        text(e,p+"动画",v.animation,96,true);text(e,p+"音效",v.sound,128,true);
        if(v.sound!=null&&!v.sound.isEmpty()&&!v.sound.matches("[a-z0-9_.-]+:[a-z0-9_./-]+"))e.add(p+"音效需为命名空间:名称");
    }
    private static void text(List<String> e,String name,String v,int max,boolean empty) {
        if(v == null || v.length()>max || (!empty && v.isBlank())) e.add(name+"为空或超过 "+max+" 字");
    }
    private static void number(List<String> e,String name,double v,double min,double max) {
        if(!Double.isFinite(v) || v<min || v>max) e.add(name+"应在 "+min+"–"+max+" 之间");
    }
}
