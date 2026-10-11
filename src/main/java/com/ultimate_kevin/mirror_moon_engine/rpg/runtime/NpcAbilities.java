package com.ultimate_kevin.mirror_moon_engine.rpg.runtime;

import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import java.util.*;

/** Explicitly assigned encounters persist on the mob, so unloading a chunk preserves their skills. */
public final class NpcAbilities {
    private static final String KEY="mirror_moon_rpg_skills";
    private final RpgServer runtime;
    private final Map<UUID,Mob> mobs=new HashMap<>();
    private final Map<UUID,Integer> cursor=new HashMap<>();
    NpcAbilities(RpgServer runtime){this.runtime=runtime;}
    public static boolean configured(Mob mob){return mob.getPersistentData().contains(KEY,9);}
    public List<String> skills(Mob mob){var tag=mob.getPersistentData().getList(KEY,8);var ids=new ArrayList<String>();for(int i=0;i<Math.min(8,tag.size());i++)ids.add(tag.getString(i));return ids;}
    public void track(Mob mob){if(configured(mob)){var ids=skills(mob);var valid=ids.stream().filter(id->runtime.library.get(id)!=null).toList();if(valid.size()!=ids.size()){configure(mob,valid);return;}mobs.put(mob.getUUID(),mob);runtime.initializeNpc(mob);}}
    public void removeSkill(String id){for(var mob:new ArrayList<>(mobs.values())){var ids=skills(mob);if(ids.removeIf(id::equals))configure(mob,ids);}}
    public void configure(Mob mob,List<String> ids){
        if(ids.size()>8||ids.stream().anyMatch(id->runtime.library.get(id)==null))throw new IllegalArgumentException("NPC 最多装备 8 个已发布招式");
        runtime.clearNpc(mob);var tag=new ListTag();new LinkedHashSet<>(ids).forEach(id->tag.add(StringTag.valueOf(id)));
        if(tag.isEmpty()){mob.getPersistentData().remove(KEY);mobs.remove(mob.getUUID());cursor.remove(mob.getUUID());}
        else{mob.getPersistentData().put(KEY,tag);mob.setPersistenceRequired();track(mob);}
    }
    public void request(ServerPlayer player,int entity,String id,boolean clear){
        if(!player.hasPermissions(2)){runtime.result(player,false,"配置 NPC 招式需要管理员权限");return;}
        var e=player.level().getEntity(entity);if(!(e instanceof Mob mob)||player.distanceToSqr(mob)>32*32||!player.hasLineOfSight(mob)){runtime.result(player,false,"先选中 32 格内可见的 NPC");return;}
        try{var ids=clear?new ArrayList<String>():skills(mob);if(!clear&&!ids.contains(id))ids.add(id);configure(mob,ids);runtime.result(player,true,clear?"已清除 NPC 招式":"NPC 已装备 "+ids.size()+" 个招式");}catch(Exception ex){runtime.result(player,false,ex.getMessage());}
    }
    public void tick(long tick){
        if(tick%5!=0)return;
        mobs.values().removeIf(m->m.isRemoved()||!m.isAlive());cursor.keySet().retainAll(mobs.keySet());
        for(var mob:new ArrayList<>(mobs.values())){
            if(runtime.casting(mob)){mob.getNavigation().stop();continue;}
            var target=mob.getTarget();
            if(target==null||!target.isAlive()||target.level()!=mob.level()||target.distanceToSqr(mob)>32*32){
                target=mob.level().getEntitiesOfClass(ServerPlayer.class,mob.getBoundingBox().inflate(16),p->!p.isCreative()&&!p.isSpectator()&&p.isAlive()&&!mob.isAlliedTo(p)&&mob.hasLineOfSight(p)).stream().min(Comparator.comparingDouble(mob::distanceToSqr)).orElse(null);
                mob.setTarget(target);
            }
            if(target==null)continue;var ids=skills(mob);if(ids.isEmpty())continue;int start=cursor.getOrDefault(mob.getUUID(),0);
            for(int n=0;n<ids.size();n++){int index=(start+n)%ids.size();var s=runtime.library.get(ids.get(index));if(s!=null&&runtime.castNpc(mob,s,s.targetMode==com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillDefinition.TargetMode.ALLY?mob:target)){cursor.put(mob.getUUID(),(index+1)%ids.size());break;}}
        }
    }
}
