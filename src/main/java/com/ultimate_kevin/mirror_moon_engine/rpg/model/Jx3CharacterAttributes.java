package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import java.util.*;

/** CharInfoMore's source group order and current server-backed attribute rows. */
public final class Jx3CharacterAttributes {
    public enum Group {
        BASIS("MSG_BASIS","基础"), ATTACK("MSG_ATTACK_GROUP","伤害"),
        SURVIVE("MSG_SURVIVE","生存"), OTHER("MSG_OTHER","其他");
        public final String caption, fallback;
        Group(String caption,String fallback){this.caption=caption;this.fallback=fallback;}
    }
    public enum Row {
        VITALITY(Group.BASIS,"MSG_VITALITY","体质"), SPIRIT(Group.BASIS,"MSG_SPIRIT","根骨"),
        STRENGTH(Group.BASIS,"MSG_STRENGTH","力道"), AGILITY(Group.BASIS,"MSG_AGILITY","身法"), SPUNK(Group.BASIS,"MSG_SPUNK","元气"),
        THERAPY(Group.ATTACK,"MSG_THERAPY","治疗量"), PHYSICAL_ATTACK(Group.ATTACK,"MSG_ATTACK_TITLE","攻击力"),
        MAGIC_ATTACK(Group.ATTACK,"MSG_MAGIC_ATTACK","内功攻击力"), CRITICAL(Group.ATTACK,"MSG_CRITICALSTRIKE_TITLE","会心"),
        CRITICAL_DAMAGE(Group.ATTACK,"MSG_CRITICALSTRIKE_DAMAGE_TITLE","会心效果"), HASTE(Group.ATTACK,"MSG_SPEED_TITLE","加速"),
        MAGIC_CRITICAL(Group.ATTACK,"MSG_MAGIC_CRITICALSTRIKE","内功会心"), MAGIC_CRITICAL_DAMAGE(Group.ATTACK,"MSG_MAGIC_CRITICALSTRIKE_DAMAGE","内功会心效果"),
        PHYSICAL_OVERCOME(Group.ATTACK,"MSG_OVERCOME_PHYSICS","外功破防"), SOLAR_OVERCOME(Group.ATTACK,"MSG_OVERCOME_SOLAR_MAGIC","阳性内功破防"),
        NEUTRAL_OVERCOME(Group.ATTACK,"MSG_OVERCOME_NEUTRAL_MAGIC","混元内功破防"), LUNAR_OVERCOME(Group.ATTACK,"MSG_OVERCOME_LUNAR_MAGIC","阴性内功破防"),
        POISON_OVERCOME(Group.ATTACK,"MSG_OVERCOME_POISON","毒破防"), STRAIN(Group.ATTACK,"MSG_STRAIN","无双"),
        PHYSICAL_DEFENSE(Group.SURVIVE,"MSG_PHYSICS_SHIELD_TITLE","外功防御"), MAGIC_DEFENSE(Group.SURVIVE,"MSG_MAGIC_SHIELD","内功防御"),
        TENACITY(Group.OTHER,"","韧性"), GCD(Group.OTHER,"","公共冷却");
        public final Group group;
        public final String caption, fallback;
        Row(Group group,String caption,String fallback){this.group=group;this.caption=caption;this.fallback=fallback;}
        public String key(){return name();}
        public double value(CombatStats stats,RpgRules rules,double armor){
            return switch(this){
                case VITALITY->stats.constitution;case SPIRIT->stats.spirit;case STRENGTH->stats.strength;
                case AGILITY->stats.agility;case SPUNK->stats.intellect;
                case THERAPY->stats.power(SkillDefinition.DamageKind.SPELL,rules)+stats.healingPower;
                case PHYSICAL_ATTACK->stats.power(SkillDefinition.DamageKind.PHYSICAL,rules);
                case MAGIC_ATTACK->stats.power(SkillDefinition.DamageKind.SPELL,rules);
                case CRITICAL->stats.criticalChance(rules);case CRITICAL_DAMAGE->stats.criticalMultiplier(Jx3EquipmentRatings.School.PHYSICAL);
                case MAGIC_CRITICAL->stats.criticalChance(rules,Jx3EquipmentRatings.School.MAGIC);
                case MAGIC_CRITICAL_DAMAGE->stats.criticalMultiplier(Jx3EquipmentRatings.School.MAGIC);
                case PHYSICAL_OVERCOME->stats.overcome(Jx3EquipmentRatings.School.PHYSICAL);case SOLAR_OVERCOME->stats.overcome(Jx3EquipmentRatings.School.SOLAR);
                case NEUTRAL_OVERCOME->stats.overcome(Jx3EquipmentRatings.School.NEUTRAL);case LUNAR_OVERCOME->stats.overcome(Jx3EquipmentRatings.School.LUNAR);
                case POISON_OVERCOME->stats.overcome(Jx3EquipmentRatings.School.POISON);case STRAIN->stats.strain();case HASTE->stats.haste;
                case PHYSICAL_DEFENSE->stats.defense(SkillDefinition.DamageKind.PHYSICAL)+armor;
                case MAGIC_DEFENSE->stats.defense(SkillDefinition.DamageKind.SPELL)+armor;
                case TENACITY->stats.tenacity;case GCD->rules.gcd(stats)/20d;
            };
        }
        public String format(double value){
            return switch(this){
                case CRITICAL,CRITICAL_DAMAGE,MAGIC_CRITICAL,MAGIC_CRITICAL_DAMAGE,PHYSICAL_OVERCOME,SOLAR_OVERCOME,NEUTRAL_OVERCOME,LUNAR_OVERCOME,POISON_OVERCOME,STRAIN,TENACITY->String.format(Locale.ROOT,"%.1f%%",value*100);
                case HASTE->String.format(Locale.ROOT,"%.0f",value);
                case GCD->String.format(Locale.ROOT,"%.2f秒",value);
                default->String.format(Locale.ROOT,"%.1f",value);
            };
        }
    }
    public record Line(Group group,Row row) {
        public boolean heading(){return row==null;}
    }
    public static final Set<String> DEFAULT_SELECTION=Collections.unmodifiableSet(new LinkedHashSet<>(Arrays.stream(Row.values()).filter(r->r!=Row.PHYSICAL_ATTACK&&r.ordinal()<Row.MAGIC_CRITICAL.ordinal()||r.group==Group.SURVIVE||r.group==Group.OTHER).map(Row::key).toList()));
    private static final Set<String> KEYS=Arrays.stream(Row.values()).map(Row::key).collect(java.util.stream.Collectors.toUnmodifiableSet());
    private Jx3CharacterAttributes(){}
    public static void validate(Set<String> selection){
        if(selection==null||selection.size()>Row.values().length||selection.stream().anyMatch(Objects::isNull)||!KEYS.containsAll(selection))throw new IllegalArgumentException("角色属性显示设置无效");
    }
    public static List<Row> selected(Set<String> selection){validate(selection);return Arrays.stream(Row.values()).filter(row->selection.contains(row.key())).toList();}
    public static List<Line> details(){
        var result=new ArrayList<Line>();for(var group:Group.values()){
            result.add(new Line(group,null));for(var row:Row.values())if(row.group==group)result.add(new Line(group,row));
        }return List.copyOf(result);
    }
    /** CharInfoMore.UpdateAttrState, original Button4.UITex frames. */
    public static int checkboxFrame(boolean checked,boolean hovered){return checked?(hovered?1:0):(hovered?5:4);}
}
