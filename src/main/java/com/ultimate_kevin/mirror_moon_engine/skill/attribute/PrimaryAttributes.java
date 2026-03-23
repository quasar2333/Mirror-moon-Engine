package com.ultimate_kevin.mirror_moon_engine.skill.attribute;

/**
 * 一级属性数据类 — 体质、力量、敏捷、智力、精神
 * 一级属性通过派生规则影响二级战斗属性
 */
public class PrimaryAttributes {

    private float constitution = 10.0f;  // 体质 → 生命值
    private float strength = 10.0f;      // 力量 → 攻击力、破防
    private float agility = 10.0f;       // 敏捷 → 暴击
    private float intellect = 10.0f;     // 智力 → 法术强度、破防
    private float spirit = 10.0f;        // 精神 → 暴击、治疗

    // ——— Getter / Setter ———

    public float getConstitution() { return constitution; }
    public void setConstitution(float v) { this.constitution = Math.max(0, v); }

    public float getStrength() { return strength; }
    public void setStrength(float v) { this.strength = Math.max(0, v); }

    public float getAgility() { return agility; }
    public void setAgility(float v) { this.agility = Math.max(0, v); }

    public float getIntellect() { return intellect; }
    public void setIntellect(float v) { this.intellect = Math.max(0, v); }

    public float getSpirit() { return spirit; }
    public void setSpirit(float v) { this.spirit = Math.max(0, v); }

    /** 按属性名获取值 */
    public float get(String name) {
        return switch (name) {
            case "constitution" -> constitution;
            case "strength" -> strength;
            case "agility" -> agility;
            case "intellect" -> intellect;
            case "spirit" -> spirit;
            default -> 0f;
        };
    }

    /** 按属性名设置值 */
    public void set(String name, float value) {
        switch (name) {
            case "constitution" -> setConstitution(value);
            case "strength" -> setStrength(value);
            case "agility" -> setAgility(value);
            case "intellect" -> setIntellect(value);
            case "spirit" -> setSpirit(value);
        }
    }

    public void copyFrom(PrimaryAttributes other) {
        if (other == null) return;
        this.constitution = other.constitution;
        this.strength = other.strength;
        this.agility = other.agility;
        this.intellect = other.intellect;
        this.spirit = other.spirit;
    }
}
