package com.ultimate_kevin.mirror_moon_engine.rpg.model;

/** Utility casts identified by the literal skill table in original WorldMark.lua. */
public final class WorldMarkSkills {
    public static final int GATHER=11,CLEAR_GATHER=12;
    private static final int[] IDS={4906,4871,4872,4873,4874,4875,9313,9314,9315,9316,9317,36064};
    private WorldMarkSkills() {}
    public static boolean valid(int index){return index>=0&&index<=CLEAR_GATHER;}
    public static boolean ground(int index){return index>=1&&index<=GATHER;}
    public static int originalSkill(int index){return index>=0&&index<IDS.length?IDS[index]:0;}
    public static SkillDefinition definition(int index){
        if(index<0||index>=IDS.length)throw new IllegalArgumentException("World mark skill index");
        var skill=new SkillDefinition();
        skill.id="mirror_moon_engine:jx3_world_mark_"+IDS[index];
        skill.name=index==0?"清除世界标记":index==GATHER?"集结标记":"世界标记";
        skill.targetMode=ground(index)?SkillDefinition.TargetMode.GROUND:SkillDefinition.TargetMode.SELF;
        skill.allowMovement=true;skill.participatesInGcd=false;skill.cooldownTicks=0;
        skill.durationTicks=1;skill.range=64;skill.effects.clear();
        return skill;
    }
}
