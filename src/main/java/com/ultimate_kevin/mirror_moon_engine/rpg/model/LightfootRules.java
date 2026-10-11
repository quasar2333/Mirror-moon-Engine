package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import java.util.*;

/** Input binds to ordinary editor-authored skills; movement, effects, animations and costs remain in those skills. */
public final class LightfootRules {
    public static final int MAX_STAGES=32,MAX_BRANCHES=16;
    public enum Input { SHIFT, DOUBLE_FORWARD }
    public enum Ground { AIRBORNE, GROUNDED, ANY }
    public static final class Branch {
        public String name="新分支",skill="",mountedSkill="";
        public Input input=Input.SHIFT;
        public Ground ground=Ground.AIRBORNE;
        public int fromStage=1,toStage=0;
        public boolean enabled=true,consumeStage=false;
        public boolean matches(Input key,int stage,boolean onGround){return enabled&&input==key&&stage>=fromStage&&(toStage==0||stage<=toStage)&&(ground==Ground.ANY||(ground==Ground.GROUNDED)==onGround);}
        public String skill(boolean mounted){return mounted?mountedSkill:skill;}
    }
    public boolean enabled=true,regenerateOnlyIdle=true,autoGlide=true;
    public String glide="mirror_moon_engine:lightfoot_sustain",mountedGlide="mirror_moon_engine:mounted_sustain";
    public int doubleTapTicks=7;
    public String resource="stamina",sprint="mirror_moon_engine:lightfoot_run",mountedSprint="mirror_moon_engine:lightfoot_run";
    public String mountedResource="mounted_stamina";
    public List<String> stages=new ArrayList<>(List.of("mirror_moon_engine:lightfoot_rise","mirror_moon_engine:lightfoot_soar","mirror_moon_engine:lightfoot_glide"));
    public List<String> mountedStages=new ArrayList<>(List.of("mirror_moon_engine:mounted_rise","mirror_moon_engine:mounted_soar","mirror_moon_engine:mounted_glide"));
    public List<Branch> branches=new ArrayList<>(List.of(defaultBranch("快速爬升",Input.SHIFT,"climb"),defaultBranch("空中突进",Input.DOUBLE_FORWARD,"surge")));
    private static Branch defaultBranch(String name,Input input,String suffix){var b=new Branch();b.name=name;b.input=input;b.skill="mirror_moon_engine:lightfoot_"+suffix;b.mountedSkill="mirror_moon_engine:mounted_"+suffix;return b;}
    public void validate(Map<String,RpgRules.Resource> resources){
        EconomyRules.check(doubleTapTicks,3,20);
        if(resource==null||!resource.matches("[a-z0-9_]{1,32}")||enabled&&!resources.containsKey(resource))throw new IllegalArgumentException("轻功需要已定义的气力资源");
        if(mountedResource==null||!mountedResource.matches("[a-z0-9_]{1,32}")||enabled&&!resources.containsKey(mountedResource)||mountedResource.equals(resource))throw new IllegalArgumentException("坐骑轻功需要与步行分开的气力资源");
        if(stages==null||mountedStages==null||stages.isEmpty()||stages.size()>MAX_STAGES||mountedStages.size()!=stages.size())throw new IllegalArgumentException("步行与坐骑轻功需要对应的 1–32 段招式");
        var ids=new ArrayList<>(stages);ids.addAll(mountedStages);ids.add(sprint);ids.add(mountedSprint);ids.add(glide);ids.add(mountedGlide);
        if(branches==null||branches.size()>MAX_BRANCHES)throw new IllegalArgumentException("轻功最多设置 16 个按键分支");
        for(var branch:branches){
            if(branch==null||branch.input==null||branch.ground==null||branch.name==null||branch.name.isBlank()||branch.name.length()>32)throw new IllegalArgumentException("分支名称或按键无效");
            EconomyRules.check(branch.fromStage,0,MAX_STAGES);EconomyRules.check(branch.toStage,0,MAX_STAGES);
            if(branch.toStage!=0&&branch.toStage<branch.fromStage)throw new IllegalArgumentException("分支段数范围颠倒");
            ids.add(branch.skill);ids.add(branch.mountedSkill);
        }
        for(String id:ids)if(id==null||!id.isEmpty()&&!id.matches("[a-z0-9_]{1,32}:[a-z0-9_/]{1,64}"))throw new IllegalArgumentException("轻功招式标识无效");
    }
    public String stage(boolean mounted,int index){return (mounted?mountedStages:stages).get(index);}
    public String resource(boolean mounted){return mounted?mountedResource:resource;}
    public boolean containsSkill(String id){return stages.contains(id)||mountedSkill(id)||sprint.equals(id)||glide.equals(id)||branches.stream().anyMatch(b->b.skill.equals(id));}
    public boolean mountedSkill(String id){return mountedSprint.equals(id)||mountedGlide.equals(id)||mountedStages.contains(id)||branches.stream().anyMatch(b->b.mountedSkill.equals(id));}
    public Map<String,Double> castCosts(SkillDefinition skill,boolean mounted){
        if(!mounted||!mountedSkill(skill.id))return skill.costs;
        var costs=new LinkedHashMap<>(skill.costs);
        for(String key:new ArrayList<>(costs.keySet()))if(mountedAlias(key))costs.merge(mountedResource,costs.remove(key),Double::sum);
        return costs;
    }
    /** Route legacy walking stamina and the mounted template pool; preserve other authored costs. */
    public SkillDefinition mountedCast(SkillDefinition source){
        if(!mountedSkill(source.id))return source;
        var copy=SkillCodec.copy(source);
        copy.costs=castCosts(source,true);
        for(var effect:copy.effects){
            if(effect.type==SkillDefinition.EffectType.DASH&&mountedAlias(effect.movement.upkeepResource))effect.movement.upkeepResource=mountedResource;
            if(effect.type==SkillDefinition.EffectType.RESOURCE&&effect.recipient==SkillDefinition.Recipient.CASTER&&mountedAlias(effect.key))effect.key=mountedResource;
        }
        return copy;
    }
    private boolean mountedAlias(String key){return !key.equals(mountedResource)&&(key.equals(resource)||key.equals("mounted_stamina"));}
}
