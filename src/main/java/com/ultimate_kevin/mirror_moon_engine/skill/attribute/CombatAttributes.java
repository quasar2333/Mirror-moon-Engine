package com.ultimate_kevin.mirror_moon_engine.skill.attribute;

import net.minecraft.nbt.NbtCompound;

/**
 * 战斗属性容器 — 管理角色的攻击力、法强、暴击、蓝量等运行时属性
 */
public class CombatAttributes {

    // 攻击属性（当前值 = 基础值 + 修改器）
    private float attackPower = 10.0f;
    private float spellPower = 10.0f;
    private float defense = 0.0f;

    // 基础值（存档持久化，修改器不影响）
    private float baseAttackPower = 10.0f;
    private float baseSpellPower = 10.0f;
    private float baseDefense = 0.0f;
    private float baseCriticalRate = 0.1f;
    private float baseCriticalDamage = 0.5f;

    // 暴击属性
    private float criticalRate = 0.1f;
    private float criticalDamage = 0.5f;
    private float criticalDamageResist = 0f;

    // 生命值
    private float maxHealth = 20.0f;

    // 蓝量
    private float maxMana = 100.0f;
    private float currentMana = 100.0f;
    private float manaRegen = 2.0f;

    // ——— Getter/Setter ———

    public float getAttackPower() { return attackPower; }
    public void setAttackPower(float attackPower) { this.attackPower = Math.max(0, attackPower); }
    public float getBaseAttackPower() { return baseAttackPower; }
    public void setBaseAttackPower(float v) { this.baseAttackPower = Math.max(0, v); this.attackPower = v; }

    public float getSpellPower() { return spellPower; }
    public void setSpellPower(float spellPower) { this.spellPower = Math.max(0, spellPower); }
    public float getBaseSpellPower() { return baseSpellPower; }
    public void setBaseSpellPower(float v) { this.baseSpellPower = Math.max(0, v); this.spellPower = v; }

    public float getDefense() { return defense; }
    public void setDefense(float defense) { this.defense = Math.max(0, defense); }
    public float getBaseDefense() { return baseDefense; }
    public void setBaseDefense(float v) { this.baseDefense = Math.max(0, v); this.defense = v; }

    public float getCriticalRate() { return criticalRate; }
    public void setCriticalRate(float criticalRate) { this.criticalRate = Math.max(0, Math.min(1.0f, criticalRate)); }
    public float getBaseCriticalRate() { return baseCriticalRate; }

    public float getCriticalDamage() { return criticalDamage; }
    public void setCriticalDamage(float criticalDamage) { this.criticalDamage = Math.max(0, criticalDamage); }
    public float getBaseCriticalDamage() { return baseCriticalDamage; }

    public float getCriticalDamageResist() { return criticalDamageResist; }
    public void setCriticalDamageResist(float criticalDamageResist) { this.criticalDamageResist = Math.max(0, criticalDamageResist); }

    public float getMaxHealth() { return maxHealth; }
    public void setMaxHealth(float maxHealth) { this.maxHealth = Math.max(1, maxHealth); }

    public float getMaxMana() { return maxMana; }
    public void setMaxMana(float maxMana) { this.maxMana = Math.max(0, maxMana); }

    public float getCurrentMana() { return currentMana; }
    public void setCurrentMana(float currentMana) { this.currentMana = Math.max(0, Math.min(currentMana, maxMana)); }

    public float getManaRegen() { return manaRegen; }
    public void setManaRegen(float manaRegen) { this.manaRegen = Math.max(0, manaRegen); }

    // ——— 运行时操作 ———

    /** 是否有足够蓝量 */
    public boolean hasEnoughMana(int cost) {
        return currentMana >= cost;
    }

    /** 消耗蓝量，返回是否成功 */
    public boolean consumeMana(int cost) {
        if (cost <= 0) return true;
        if (currentMana < cost) return false;
        currentMana -= cost;
        return true;
    }

    /** 每 tick 执行一次蓝量恢复（每秒 = 20 tick） */
    public void tickManaRegen() {
        if (currentMana < maxMana && manaRegen > 0) {
            currentMana = Math.min(maxMana, currentMana + manaRegen / 20.0f);
        }
    }

    // ——— NBT 序列化 ———

    public NbtCompound toNbt() {
        NbtCompound nbt = new NbtCompound();
        nbt.putFloat("attackPower", attackPower);
        nbt.putFloat("spellPower", spellPower);
        nbt.putFloat("defense", defense);
        nbt.putFloat("criticalRate", criticalRate);
        nbt.putFloat("criticalDamage", criticalDamage);
        nbt.putFloat("criticalDamageResist", criticalDamageResist);
        nbt.putFloat("maxHealth", maxHealth);
        nbt.putFloat("maxMana", maxMana);
        nbt.putFloat("currentMana", currentMana);
        nbt.putFloat("manaRegen", manaRegen);
        return nbt;
    }

    public void readFromNbt(NbtCompound nbt) {
        if (nbt == null) return;
        attackPower = nbt.getFloat("attackPower");
        spellPower = nbt.getFloat("spellPower");
        defense = nbt.getFloat("defense");
        criticalRate = nbt.contains("criticalRate") ? nbt.getFloat("criticalRate") : 0.1f;
        criticalDamage = nbt.contains("criticalDamage") ? nbt.getFloat("criticalDamage") : 0.5f;
        criticalDamageResist = nbt.contains("criticalDamageResist") ? nbt.getFloat("criticalDamageResist") : 0f;
        maxHealth = nbt.getFloat("maxHealth");
        maxMana = nbt.getFloat("maxMana");
        currentMana = nbt.getFloat("currentMana");
        manaRegen = nbt.getFloat("manaRegen");
    }

    /** 从另一个属性容器复制数据 */
    public void copyFrom(CombatAttributes other) {
        if (other == null) return;
        this.attackPower = other.attackPower;
        this.spellPower = other.spellPower;
        this.defense = other.defense;
        this.criticalRate = other.criticalRate;
        this.criticalDamage = other.criticalDamage;
        this.criticalDamageResist = other.criticalDamageResist;
        this.maxHealth = other.maxHealth;
        this.maxMana = other.maxMana;
        this.currentMana = other.currentMana;
        this.manaRegen = other.manaRegen;
    }
}
