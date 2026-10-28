package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Editable wire/document format. Only validated, copied definitions enter the runtime. */
public final class SkillDefinition {
    public int format = 1;
    public String id = "mirror_moon_engine:untitled";
    public String name = "新招式";
    public String description = "";
    public String category = "自创";
    public String icon = "";
    public int iconIndex = 0;
    public SkillUi ui = new SkillUi();
    public SkillKungfu kungfu = new SkillKungfu();
    public List<SkillRecipe> recipes = new ArrayList<>();
    public Motion motion = new Motion();
    public Hitbox hitbox = new Hitbox();
    public CastMode castMode = CastMode.INSTANT;
    public TargetMode targetMode = TargetMode.ENEMY;
    public GroundCast groundCast = GroundCast.MANUAL;
    public MountPolicy mountPolicy = MountPolicy.ALLOW;
    public Shape shape = Shape.SINGLE;
    public GcdGroup gcdGroup = GcdGroup.NORMAL;
    public boolean participatesInGcd = true;
    public int castTicks = 0;
    /** Standing casts absorb residual movement during startup, then enforce their anchor. */
    public int stationaryGraceTicks = 6;
    public int durationTicks = 20;
    public int cooldownTicks = 40;
    public int charges = 1;
    public double range = 16;
    public double radius = 3;
    public double angle = 90;
    /** Rotation of the area relative to the caster, independent of its opening angle. */
    public double angleOffset = 0;
    public int maxTargets = 6;
    public boolean allowMovement = false;
    public boolean requireFacing = false;
    public boolean interruptible = true;
    public boolean hasteAffectsPulses = true;
    public Map<String, Double> costs = new LinkedHashMap<>();
    public String requiresBuff = "";
    public String forbidsBuff = "";
    public boolean consumeRequiredBuff = true;
    public SkillRequirements castRequirements = new SkillRequirements();
    public SkillGrowth growth = new SkillGrowth();
    public Visual visual = new Visual();
    public List<Effect> effects = new ArrayList<>();
    public SkillDefinition() { effects.add(new Effect()); }
    public List<String> modelAssets(){var ids=new java.util.LinkedHashSet<String>();ids.add(visual.asset);ids.add(motion.asset);for(var fx:effects){if(fx.style!=null)ids.add(fx.style.asset);if(fx.motion!=null)ids.add(fx.motion.asset);if(fx.boneMotion!=null)ids.add(fx.boneMotion.asset);}ids.remove("");return new ArrayList<>(ids);}
    /** Displacement skills use the actor's independent movement clock. NONE remains a legacy alias. */
    public GcdGroup cooldownGroup() {
        if(!participatesInGcd || gcdGroup==GcdGroup.NONE)return GcdGroup.NONE;
        return gcdGroup==GcdGroup.MOVEMENT || effects.stream().anyMatch(f->f.type==EffectType.DASH)?GcdGroup.MOVEMENT:GcdGroup.NORMAL;
    }

    public enum CastMode { INSTANT, CAST, CHANNEL }
    public enum TargetMode { ENEMY, ALLY, SELF, GROUND, DIRECTION }
    public enum GroundCast { MANUAL, TARGET_FEET }
    public enum MountPolicy { ALLOW, ON_FOOT, MOUNTED }
    public enum Shape { SINGLE, SPHERE, CONE, LINE, BONE }
    public enum GcdGroup { NORMAL, MOVEMENT, NONE }
    public enum Recipient { TARGETS, CASTER }
    public enum DamageKind { PHYSICAL, SPELL, FIXED }
    public enum MagicSchool { GENERIC, SOLAR, NEUTRAL, LUNAR, POISON }
    public enum EffectType {
        DAMAGE, HEAL, DOT, HOT, SLOW, SPEED, STUN, KNOCKDOWN, KNOCKBACK,
        SILENCE, DISARM, SHIELD, INVULNERABLE, CONTROL_IMMUNITY, DASH, INTERRUPT,
        HEALING_REDUCTION, RESISTANCE, VULNERABILITY, RESOURCE, RESET_COOLDOWN,
        BUFF, REMOVE_BUFF, PARTICLE, SOUND, PROJECTILE, COMMAND, ANIMATION, MOUNT
    }
    public enum VisualShape { SWORD, RING, LOTUS, VORTEX, SHIELD, TRAIL, BURST, BEAM,
        CRESCENT, CROSS_SLASH, THRUST, SWORD_RAIN, ORBIT, LIGHTNING, CHAIN,
        FIREBALL, FLAME_WAVE, METEOR, ICE_SPIKE, FROST_NOVA, TORNADO,
        SHOCKWAVE, ROCK_SPIRE, RUNE, HEAL_WISP, DOME, TETHER, PORTAL }
    public enum Anchor { CENTER, CASTER, TARGET }
    public enum Trigger { TIMELINE, ON_HIT, ON_END, ON_CRIT, ON_ARRIVE }
    public enum TravelMode { TRAVEL, TELEPORT, GLIDE }
    public enum TravelTiming { SPEED, DURATION }
    public enum TravelCurve { LINEAR, SMOOTH, EASE_IN, EASE_OUT }
    public enum TravelDirection { HORIZONTAL, TARGET, AIM }
    public enum MountAction { SUMMON, NEARBY, DISMOUNT }
    public static final String RIDING_BUFF="mirror_moon_engine:riding";
    public static final class Mount {
        public MountAction action=MountAction.SUMMON;
        public String entity="minecraft:horse",name="坐骑";
        public double radius=6;
        public int lifetimeTicks=12000;
        public boolean requireGround=true;
    }
    public enum TargetPolicy { INHERIT, LOCKED, CENTER_CASTER, CENTER_HIT, NEAREST_ENEMY, NEAREST_ALLY, LOWEST_HEALTH_ALLY }
    public enum ConditionSubject { CASTER, RECIPIENT, HIT_TARGET }
    public enum Trajectory { STATIC, FORWARD, SEEK, ARC, ORBIT, RETURN }
    public enum Material { JADE, FIRE, FROST, ARCANE, RAINBOW }

    /** A trimmed clip, retargeted to the six vanilla player body parts. Times are seconds. */
    public static final class Motion {
        public String asset = "", animation = "";
        public double speed = 1, trimStart = 0, trimEnd = 0, blendIn = .12, blendOut = .18;
        public boolean upperBodyOnly = false, additive = false;
        public Map<String,String> bones = new LinkedHashMap<>(Map.of(
                "head","head", "body","body", "right_arm","right_arm", "left_arm","left_arm",
                "right_leg","right_leg", "left_leg","left_leg"));
    }
    /** A server evaluated oriented collider following an animated bone. Dimensions are in blocks. */
    public static final class Hitbox {
        public String bone = "right_arm";
        public double x = 0, y = 0, z = 0, width = 1, height = 1, depth = 1;
    }

    public static final class Effect {
        public EffectType type = EffectType.DAMAGE;
        public Recipient recipient = Recipient.TARGETS;
        public DamageKind damageKind = DamageKind.SPELL;
        public MagicSchool magicSchool = MagicSchool.GENERIC;
        public int at = 0;
        public int duration = 0;
        public int interval = 20;
        public int repeatFor = 0;
        public double amount = 6;
        public double coefficient = 0.5;
        public double fixedCoefficient = 0;
        public boolean canCrit = true;
        public double criticalChanceBonus;
        public String key = "";
        public int maxStacks = 1;
        public boolean refreshDuration = true;
        /** Beneficial persistent effects may be dismissed by their recipient; harmful effects never may. */
        public boolean cancelable = true;
        public VisualShape visual = VisualShape.BURST;
        /** ON_HIT refers to an earlier DAMAGE/PROJECTILE event; -1 listens to every earlier hit. */
        public Trigger trigger = Trigger.TIMELINE;
        public int source = -1;
        public int sourceMin = 0;
        public boolean once = false;
        public double area = 0;
        public Visual style = null;
        public String command = "";
        public Selection selection = new Selection();
        public Condition condition = new Condition();
        public Motion motion = null;
        public Motion boneMotion = null;
        public Hitbox hitbox = null;
        public boolean animateRecipient = false;
        public Movement movement = new Movement();
        public Mount mount = new Mount();
    }

    /** Displacement is authored independently from its visual trail and character clip. */
    public static final class Movement {
        public TravelMode mode = TravelMode.TRAVEL;
        public TravelTiming timing = TravelTiming.SPEED;
        public TravelCurve curve = TravelCurve.LINEAR;
        public TravelDirection direction = TravelDirection.HORIZONTAL;
        /** Blocks per second along the path; ticks is only authored in DURATION mode. */
        public double speed = 32;
        public int ticks = 5;
        public double arcHeight = 0;
        public double verticalOffset = 0;
        /** Interior points relative to the cast's origin/end: progress along it, lateral/up offsets in blocks. */
        public List<PathPoint> points = new ArrayList<>();
        public double stepHeight = .6;
        public boolean faceTravel = true;
        /** Continuous movement is steered with the forward key and camera; costs are per second. */
        public double sinkSpeed = 1.2,turnRate = 160,upkeepCost = 0;
        public String upkeepResource = "stamina";
        public boolean requireForward = true;
        /** Allows an authored movement event to replace an earlier movement, e.g. lightfoot stages. */
        public boolean chain = false;
        public boolean matchAnimation = true;
    }
    public static final class PathPoint {
        public double progress=.5,side=0,height=0;
        public PathPoint(){}
        public PathPoint(double progress,double side,double height){this.progress=progress;this.side=side;this.height=height;}
    }

    /** A module can choose its own targets without changing the parent skill's selection. */
    public static final class Selection {
        public TargetPolicy policy=TargetPolicy.INHERIT;
        public Shape shape=Shape.SPHERE;
        public double range=16,radius=3,angle=90;
        public double angleOffset=0;
        public int maxTargets=6;
        public boolean excludePrimary=false;
    }
    /** All predicates are ANDed. Multiple events with opposite predicates form editable branches. */
    public static final class Condition {
        public ConditionSubject subject=ConditionSubject.RECIPIENT;
        public double chance=1,healthMin=0,healthMax=1,distanceMin=0,distanceMax=64;
        public String requiresBuff="",forbidsBuff="",resource="",entityTag="",branch="";
        public double resourceMin=0;
        public SkillRequirements requirements=new SkillRequirements();
    }

    public static final class Visual {
        public Anchor anchor=Anchor.CENTER;
        public double offsetX,offsetY,offsetZ;
        public VisualShape shape = VisualShape.SWORD;
        public String color = "72D8CB";
        public String accent = "F4D99A";
        public double scale = 1;
        public double endScale = 1, width = 3, thickness = .3, length = 8, speed = 16;
        public double rotation = 0, spin = 0, arcHeight = 2, opacity = .85, glow = 1;
        public double spread = 25;
        public int count = 1, lifeTicks = 20;
        public boolean piercing = false;
        public Trajectory trajectory = Trajectory.STATIC;
        public Material material = Material.JADE;
        public String asset = "";
        public String animation = "";
        public String sound = "minecraft:entity.evoker.cast_spell";
    }
}
