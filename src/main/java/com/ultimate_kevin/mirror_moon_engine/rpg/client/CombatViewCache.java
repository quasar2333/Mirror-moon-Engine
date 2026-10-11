package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.mod.Mod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.LivingEntity;
import java.util.*;

/** Visibility belongs to simulation ticks, not to every camera frame or every name-tag event. */
public final class CombatViewCache {
    private static ClientLevel level;
    private static long sampled=-100,scans,sightChecks;
    private static List<LivingEntity> visible=List.of(),enemies=List.of(),plates=List.of();
    private static Set<Integer> ids=Set.of();
    private static int target=-1,focus=-1;
    private CombatViewCache(){}
    private static void update(){
        var mc=Minecraft.getInstance();if(mc.level==null||mc.player==null){level=null;visible=enemies=plates=List.of();ids=Set.of();return;}
        long tick=mc.level.getGameTime();boolean refresh=level!=mc.level||tick<sampled||tick-sampled>=5;
        if(refresh){level=mc.level;sampled=tick;scans++;var list=new ArrayList<LivingEntity>();
            for(var e:mc.level.getEntitiesOfClass(LivingEntity.class,mc.player.getBoundingBox().inflate(48),e->e!=mc.player&&e.isAlive()&&!e.isRemoved()&&!e.isInvisibleTo(mc.player)&&mc.player.distanceToSqr(e)<48*48)){
                sightChecks++;if(mc.player.hasLineOfSight(e))list.add(e);
            }
            list.sort(Comparator.comparingDouble(e->mc.player.distanceToSqr(e)));visible=List.copyOf(list);
            var keys=new HashSet<Integer>();list.forEach(e->keys.add(e.getId()));ids=Set.copyOf(keys);
            enemies=list.stream().filter(e->mc.player.distanceToSqr(e)<=24*24&&!mc.player.isAlliedTo(e)&&!RpgClient.protectedMount(e)).limit(5).toList();
        }
        int selected=Mod.lockOnTarget==null?-1:Mod.lockOnTarget.getId();
        if(refresh||target!=selected||focus!=RpgClient.focusId){target=selected;focus=RpgClient.focusId;
            plates=visible.stream().sorted(Comparator.<LivingEntity>comparingInt(e->e.getId()==target||e.getId()==focus?0:1).thenComparingDouble(e->mc.player.distanceToSqr(e))).limit(24).toList();
        }
    }
    private static boolean valid(LivingEntity e){var mc=Minecraft.getInstance();return mc.player!=null&&e.isAlive()&&!e.isRemoved()&&e.level()==mc.level&&!e.isInvisibleTo(mc.player)&&mc.player.distanceToSqr(e)<48*48;}
    public static boolean visible(LivingEntity e){update();return ids.contains(e.getId())&&valid(e);}
    public static List<LivingEntity> enemies(){update();return enemies.stream().filter(CombatViewCache::valid).filter(e->!RpgClient.protectedMount(e)).toList();}
    public static List<LivingEntity> nameplates(){update();return plates.stream().filter(CombatViewCache::valid).toList();}
    public static long scans(){return scans;}
    public static long sightChecks(){return sightChecks;}
}
