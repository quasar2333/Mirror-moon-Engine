package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import net.minecraft.world.phys.*;
import java.util.*;
import static com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillDefinition.*;

/** Deterministic single-target authoring fixture. Uses the runtime's predicates and swept geometry. */
public final class SkillRehearsal {
    public static final class Scenario {
        public double distance=6, health=1, casterHealth=1, mana=100, energy=100,stamina=100;
        public Map<String,Double> resources=new LinkedHashMap<>();
        public int level=130, rank=1;
        public boolean critical;
        public String casterBuffs="",targetBuffs="",tags="",skillRanks="",heldItem="minecraft:iron_sword";
    }
    public record Flight(int event,Visual style,float yaw,Vec3 origin,Vec3 aim,double at,double hit) {}
    public record Trace(double[] starts,double[] hits,String[] reasons,List<Flight> flights,int length,String gate) {}
    private record Task(double tick,int event,int signal,int source) {}
    private SkillRehearsal() {}
    public static Map<String,Integer> buffs(String text) {
        Map<String,Integer> result=new LinkedHashMap<>();
        for(String entry:text.split("[,，;；]")){var pair=entry.trim().split("=",2);if(pair[0].isEmpty())continue;int count=1;
            if(pair.length==2)try{count=Integer.parseInt(pair[1].trim());}catch(NumberFormatException ignored){}
            result.put(pair[0].trim(),Math.max(0,Math.min(32,count)));
        }return result;
    }
    public static SkillRequirements.Context context(Scenario s,Map<String,Integer> buffs,double health,String currentSkill) {
        return new SkillRequirements.Context(){
            public int buffStacks(String key){return buffs.getOrDefault(key,0);}
            public double resource(String key){return key.equals("mana")?s.mana:key.equals("energy")?s.energy:key.equals("stamina")?s.stamina:s.resources.getOrDefault(key,0d);}
            public double healthRatio(){return health;}public int level(){return s.level;}public int rank(String id){return id.equals(currentSkill)?s.rank:Math.min(10,buffs(s.skillRanks).getOrDefault(id,0));}
            public boolean tag(String key){return Arrays.asList(s.tags.split("[,，]\\s*")).contains(key);}
            public String heldItem(){return s.heldItem;}public double distance(){return s.distance;}
        };
    }
    public static Trace evaluate(SkillDefinition skill,Scenario s) {
        double[] starts=new double[skill.effects.size()],hits=new double[starts.length];String[] reasons=new String[starts.length];
        Arrays.fill(starts,Double.NaN);Arrays.fill(hits,Double.NaN);Arrays.fill(reasons,"等待触发来源");
        var caster=buffs(s.casterBuffs);var target=buffs(s.targetBuffs);var casterExpiry=new HashMap<String,Double>();var targetExpiry=new HashMap<String,Double>();var casterState=SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(s),Scenario.class);var targetState=SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(s),Scenario.class);var casterContext=context(casterState,caster,s.casterHealth,skill.id);
        String gate=skill.castRequirements.failure(casterContext);
        if(!skill.requiresBuff.isEmpty()&&casterContext.buffStacks(skill.requiresBuff)<1)gate="需要状态「"+skill.requiresBuff+"」";
        if(!skill.forbidsBuff.isEmpty()&&casterContext.buffStacks(skill.forbidsBuff)>0)gate="禁止状态「"+skill.forbidsBuff+"」";
        if(s.rank<1)gate="尚未学会招式";else if(s.level<skill.growth.minimumLevel)gate="角色等级不足";
        for(var cost:skill.costs.entrySet())if(casterContext.resource(cost.getKey())<cost.getValue())gate="资源不足「"+cost.getKey()+"」";
        if(!gate.isEmpty()){Arrays.fill(reasons,"释放条件未满足");return new Trace(starts,hits,reasons,List.of(),Math.max(20,skill.durationTicks),gate);}
        for(var entry:skill.castRequirements.consumedBuffs(casterContext).entrySet())caster.computeIfPresent(entry.getKey(),(k,v)->Math.max(0,v-entry.getValue()));
        if(skill.consumeRequiredBuff&&!skill.requiresBuff.isEmpty())caster.remove(skill.requiresBuff);
        skill.costs.forEach((key,value)->{if(key.equals("mana"))casterState.mana-=value;else if(key.equals("energy"))casterState.energy-=value;else if(key.equals("stamina"))casterState.stamina-=value;else casterState.resources.computeIfPresent(key,(k,v)->v-value);});
        var queue=new PriorityQueue<Task>(Comparator.comparingDouble(Task::tick).thenComparingInt(Task::signal).thenComparingInt(Task::event));
        int cast=skill.castMode==CastMode.CAST?skill.castTicks:0,length=cast+skill.durationTicks+20;
        for(int i=0;i<starts.length;i++){var fx=skill.effects.get(i);if(fx.trigger==Trigger.TIMELINE||fx.trigger==Trigger.ON_END){double at=cast+fx.at+(fx.trigger==Trigger.ON_END?skill.durationTicks:0);queue.add(new Task(at,i,0,-1));}}
        var flights=new ArrayList<Flight>();var once=new HashSet<Integer>();var branches=new HashMap<String,Integer>();
        int budget=4096,activeMovement=-1;double movingUntil=-1;
        while(!queue.isEmpty()&&--budget>0){Task task=queue.remove();if(task.tick>2400)continue;casterExpiry.entrySet().removeIf(e->{if(e.getValue()<=task.tick){caster.remove(e.getKey());return true;}return false;});targetExpiry.entrySet().removeIf(e->{if(e.getValue()<=task.tick){target.remove(e.getKey());return true;}return false;});int i=task.event;var fx=skill.effects.get(i);
            if(task.signal==1){if(!Double.isFinite(hits[i]))hits[i]=task.tick;
                for(int j=i+1;j<starts.length;j++){var next=skill.effects.get(j);if((next.trigger==Trigger.ON_HIT||next.trigger==Trigger.ON_CRIT&&s.critical&&fx.canCrit&&fx.damageKind!=DamageKind.FIXED)&&
                    (next.source==i||next.source<0&&i>=next.sourceMin))queue.add(new Task(task.tick+next.at,j,0,i));}continue;}
            if(task.signal==2){
                if(task.event!=activeMovement)continue;
                for(int j=i+1;j<starts.length;j++){var next=skill.effects.get(j);
                    if(next.trigger==Trigger.ON_ARRIVE&&(next.source==i||next.source<0&&i>=next.sourceMin))queue.add(new Task(task.tick+next.at,j,0,-1));
                }continue;
            }
            if(fx.type==EffectType.DASH&&task.tick<movingUntil&&!fx.movement.chain){reasons[i]="已有位移尚未结束";continue;}
            if(fx.once&&(fx.trigger==Trigger.ON_HIT||fx.trigger==Trigger.ON_CRIT||fx.trigger==Trigger.ON_ARRIVE)&&once.contains(i))continue;
            boolean toCaster=fx.recipient==Recipient.CASTER||skill.targetMode==TargetMode.SELF&&fx.selection.policy==TargetPolicy.INHERIT&&fx.trigger==Trigger.TIMELINE;
            var condition=fx.condition;boolean onCaster=condition.subject==ConditionSubject.CASTER||condition.subject==ConditionSubject.RECIPIENT&&toCaster;
            var subject=onCaster?caster:target;double hp=onCaster?s.casterHealth:s.health;var fixture=SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(onCaster?casterState:targetState),Scenario.class);if(onCaster)fixture.distance=0;var c=context(fixture,subject,hp,skill.id);
            double roll=new Random(31L*i+task.source+Double.doubleToLongBits(task.tick)).nextDouble();
            Map<String,Double> resources=new LinkedHashMap<>(fixture.resources);resources.put("mana",fixture.mana);resources.put("energy",fixture.energy);resources.put("stamina",fixture.stamina);
            String failure=condition.subject==ConditionSubject.HIT_TARGET&&task.source<0?"缺少命中者":"";
            if(!ConditionRules.matches(condition,hp,fixture.distance,resources,subject.entrySet().stream().filter(e->e.getValue()>0).map(Map.Entry::getKey).collect(java.util.stream.Collectors.toSet()),new HashSet<>(Arrays.asList(s.tags.split("[,，]\\s*"))),roll))failure="基础条件未满足";
            if(!condition.requirements.matches(c))failure=condition.requirements.failure(c);
            String branch=condition.branch+":"+onCaster;
            if(!condition.branch.isEmpty()&&branches.containsKey(branch)&&branches.get(branch)!=i)failure="互斥分支已执行";
            if(!failure.isEmpty()){if(!Double.isFinite(starts[i]))reasons[i]=failure;continue;}
            if(!condition.branch.isEmpty())branches.putIfAbsent(branch,i);once.add(i);if(!Double.isFinite(starts[i]))starts[i]=task.tick;reasons[i]="条件满足";
            for(var entry:condition.requirements.consumedBuffs(c).entrySet())subject.computeIfPresent(entry.getKey(),(k,v)->Math.max(0,v-entry.getValue()));
            Visual style=fx.style==null?skill.visual:fx.style;
            length=Math.max(length,(int)task.tick+Math.max(12,style.lifeTicks)+fx.repeatFor+12);
            var recipient=toCaster?caster:target;var expiry=toCaster?casterExpiry:targetExpiry;var recipientState=toCaster?casterState:targetState;
            if(fx.type==EffectType.BUFF){boolean exists=recipient.containsKey(fx.key);recipient.merge(fx.key,1,(a,b)->Math.min(fx.maxStacks,a+b));if(!exists||fx.refreshDuration)expiry.put(fx.key,task.tick+Math.max(1,fx.duration));}
            if(fx.type==EffectType.REMOVE_BUFF){recipient.remove(fx.key);expiry.remove(fx.key);}
            if(fx.type==EffectType.RESOURCE){if(fx.key.equals("mana"))recipientState.mana=Math.max(0,Math.min(1000000,recipientState.mana+fx.amount));else if(fx.key.equals("energy"))recipientState.energy=Math.max(0,Math.min(1000000,recipientState.energy+fx.amount));else if(fx.key.equals("stamina"))recipientState.stamina=Math.max(0,Math.min(1000000,recipientState.stamina+fx.amount));else recipientState.resources.merge(fx.key,fx.amount,(a,b)->Math.max(0,Math.min(1000000,a+b)));}
            if(fx.type==EffectType.DASH){
                var origin=casterAt(skill,starts,task.tick,s.distance);activeMovement=i;
                movingUntil=task.tick+MovementTrajectory.durationTicks(fx.movement,origin,endpoint(skill,fx,origin,s.distance));
                queue.add(new Task(movingUntil,i,2,-1));length=Math.max(length,(int)movingUntil+12);
            }
            if(fx.type==EffectType.DAMAGE)queue.add(new Task(task.tick,i,1,task.source));
            if(fx.type==EffectType.PROJECTILE)for(int n=0;n<Math.min(12,Math.max(1,style.count));n++){
                Visual v=SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(style),Visual.class);v.count=1;if(v.trajectory==Trajectory.STATIC)v.trajectory=Trajectory.FORWARD;
                float yaw=(float)((n-(style.count-1)/2.0)*style.spread);
                Vec3 origin=casterAt(skill,starts,task.tick,s.distance).add(0,1,0).add(new Vec3(v.offsetX,v.offsetY,v.offsetZ).yRot((float)Math.toRadians(-yaw)));
                Vec3 aim=new Vec3(0,1,s.distance),previous=origin;double hit=Double.NaN;
                AABB box=new AABB(-.3,0,s.distance-.3,.3,1.95,s.distance+.3);
                if(v.speed>0&&v.length>0)for(int t=0;t<=Math.min(1200,v.lifeTicks);t++){Vec3 point=EffectTrajectory.position(v,origin,aim,yaw,t);double size=EffectTrajectory.scale(v,t,v.lifeTicks);
                    if(EffectCollision.intersects(box,previous,point,v.width*size*.5,Math.max(.05,v.thickness*size*.5))){hit=task.tick+t;break;}previous=point;}
                flights.add(new Flight(i,v,yaw,origin,aim,task.tick,hit));if(Double.isFinite(hit))queue.add(new Task(hit,i,1,task.source));
            }
            if(fx.repeatFor>0&&task.tick<starts[i]+fx.repeatFor-Math.max(1,fx.interval))queue.add(new Task(task.tick+Math.max(1,fx.interval),i,0,task.source));
        }
        return new Trace(starts,hits,reasons,List.copyOf(flights),Math.min(2400,Math.max(1,length)),gate);
    }
    public static Vec3 casterAt(SkillDefinition skill,double[] starts,double frame,double distance){
        Vec3 result=Vec3.ZERO;var order=new ArrayList<Integer>();
        for(int i=0;i<skill.effects.size();i++)if(skill.effects.get(i).type==EffectType.DASH&&Double.isFinite(starts[i])&&frame>=starts[i])order.add(i);
        order.sort(Comparator.comparingDouble(i->starts[i]));
        for(int n=0;n<order.size();n++){int i=order.get(n);var fx=skill.effects.get(i);double age=(n+1<order.size()?starts[order.get(n+1)]:frame)-starts[i];
            Vec3 end=endpoint(skill,fx,result,distance);result=MovementTrajectory.position(fx.movement,result,end,age);
        }return result;
    }
    public static Vec3 endpoint(SkillDefinition skill,Effect fx,Vec3 origin,double distance){
        boolean locked=skill.targetMode==TargetMode.ENEMY||skill.targetMode==TargetMode.ALLY;
        var aim=locked||skill.targetMode==TargetMode.GROUND?new Vec3(0,0,distance):null;
        return MovementTrajectory.endpoint(fx.movement,origin,aim,0,0,fx.amount,locked?1.2:0);
    }
    public static Movement resolvedMovement(SkillDefinition skill,double[] starts,int event,double distance){
        var fx=skill.effects.get(event);var origin=casterAt(skill,starts,starts[event],distance);
        return MovementTrajectory.resolve(fx.movement,origin,endpoint(skill,fx,origin,distance));
    }
}
