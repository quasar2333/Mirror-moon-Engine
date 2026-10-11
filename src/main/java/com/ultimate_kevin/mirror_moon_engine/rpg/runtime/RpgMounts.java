package com.ultimate_kevin.mirror_moon_engine.rpg.runtime;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillDefinition;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.MovementSweep;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.registries.ForgeRegistries;
import java.util.*;

/** One summoned mount per character, saved with the world; stale unloaded mounts retire on load. */
public final class RpgMounts extends SavedData {
    public static final String KEY="mirror_moon_mounts",OWNER="mirror_moon_mount_owner",PROTECTED="mirror_moon_rpg_mount";
    private record Owned(UUID entity,long expires) {}
    private final Map<UUID,Owned> owned=new HashMap<>();
    private final Map<UUID,Entity> loaded=new HashMap<>();
    public static RpgMounts load(CompoundTag root){
        var result=new RpgMounts();var list=root.getList("mounts",Tag.TAG_COMPOUND);
        for(int i=0;i<list.size();i++){var row=list.getCompound(i);if(row.hasUUID("owner")&&row.hasUUID("entity"))result.owned.put(row.getUUID("owner"),new Owned(row.getUUID("entity"),row.getLong("expires")));}
        return result;
    }
    @Override public CompoundTag save(CompoundTag root){var list=new ListTag();owned.forEach((owner,value)->{var row=new CompoundTag();row.putUUID("owner",owner);row.putUUID("entity",value.entity);row.putLong("expires",value.expires);list.add(row);});root.put("mounts",list);return root;}
    public void track(Entity entity,long tick){
        if(protectedMount(entity))protect(entity);
        if(!entity.getPersistentData().hasUUID(OWNER))return;
        var value=owned.get(entity.getPersistentData().getUUID(OWNER));
        if(value==null||!value.entity.equals(entity.getUUID())||value.expires<=tick){retire(entity);return;}
        loaded.put(entity.getUUID(),entity);
    }
    /** Only mounts actually adopted by the RPG system, including old summoned mounts. */
    public static boolean protectedMount(Entity entity){return entity instanceof LivingEntity&&(entity.getPersistentData().getBoolean(PROTECTED)||entity.getPersistentData().hasUUID(OWNER));}
    private static void protect(Entity entity){
        entity.getPersistentData().putBoolean(PROTECTED,true);entity.setInvulnerable(true);
        if(entity.level() instanceof net.minecraft.server.level.ServerLevel level)
            for(var player:level.players())if(player.distanceToSqr(entity)<128*128)sync(entity,player);
    }
    public static void sync(Entity entity,ServerPlayer viewer){
        if(protectedMount(entity))com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork.send(viewer,"mount_meta",Map.of("entity",entity.getId(),"uuid",entity.getUUID().toString()));
    }
    private static void retire(Entity entity){entity.ejectPassengers();entity.discard();}
    public void tick(long tick){
        var expired=owned.entrySet().stream().filter(e->e.getValue().expires<=tick).toList();
        for(var row:expired){var entity=loaded.remove(row.getValue().entity);if(entity!=null&&!entity.isRemoved())retire(entity);owned.remove(row.getKey());setDirty();}
        loaded.values().removeIf(Entity::isRemoved);
    }
    private Entity ownedMount(ServerPlayer player){var record=owned.get(player.getUUID());return record==null?null:loaded.get(record.entity);}
    private static boolean supported(Entity entity){return entity instanceof Mob&&(entity instanceof AbstractHorse||entity instanceof Saddleable);}
    private static boolean available(ServerPlayer player,Entity entity){
        if(!supported(entity)||!entity.isAlive()||entity.isRemoved()||!entity.getPassengers().isEmpty())return false;
        if(entity.getPersistentData().hasUUID(OWNER)&&!entity.getPersistentData().getUUID(OWNER).equals(player.getUUID()))return false;
        return !(entity instanceof AbstractHorse horse)||horse.getOwnerUUID()==null||horse.getOwnerUUID().equals(player.getUUID());
    }
    private static boolean fits(ServerPlayer player,Entity mount){
        var level=player.serverLevel();var at=mount.position();
        var rider=player.getBoundingBox().move(at.subtract(player.position())).move(0,mount.getPassengersRidingOffset()+player.getMyRidingOffset(),0);
        var box=mount.getBoundingBox().minmax(rider);
        return level.getWorldBorder().isWithinBounds(box)&&level.hasChunkAt(mount.blockPosition())&&!level.getBlockCollisions(mount,box).iterator().hasNext();
    }
    private Entity nearby(ServerPlayer player,SkillDefinition.Mount settings){
        return player.serverLevel().getEntities(player,player.getBoundingBox().inflate(settings.radius),e->available(player,e)&&e.getType()==ForgeRegistries.ENTITY_TYPES.getValue(new ResourceLocation(settings.entity))&&e.distanceToSqr(player)<=settings.radius*settings.radius&&player.hasLineOfSight(e)&&fits(player,e)).stream().min(Comparator.comparingDouble(e->e.distanceToSqr(player))).orElse(null);
    }
    private static Entity create(ServerPlayer player,SkillDefinition.Mount settings){var type=ForgeRegistries.ENTITY_TYPES.getValue(new ResourceLocation(settings.entity));return type==null?null:type.create(player.serverLevel());}
    public String failure(ServerPlayer player,SkillDefinition.Mount settings){
        if(settings.action==SkillDefinition.MountAction.DISMOUNT)return player.isPassenger()?"":"当前没有骑乘坐骑";
        if(player.isPassenger())return "请先下坐骑再召唤或换乘";
        if(RpgServer.traveling(player))return "请先结束位移再上坐骑";
        if(settings.requireGround&&!MovementSweep.supported(player))return "需要落地后才能上坐骑";
        if(settings.action==SkillDefinition.MountAction.NEARBY)return nearby(player,settings)==null?"范围内没有可骑乘且未被占用的对应坐骑":"";
        var current=ownedMount(player);if(current!=null&&!current.getPassengers().isEmpty())return "召唤的坐骑正在被骑乘";
        var candidate=create(player,settings);if(!supported(candidate))return "请选择马、驴、骡、骆驼或支持鞍具的坐骑类型";
        candidate.moveTo(player.getX(),player.getY(),player.getZ(),player.getYRot(),0);
        return fits(player,candidate)?"":"这里没有容纳坐骑和人物的空间";
    }
    public String apply(ServerPlayer player,SkillDefinition.Mount settings,long tick){
        var reason=failure(player,settings);if(!reason.isEmpty())return reason;
        if(settings.action==SkillDefinition.MountAction.DISMOUNT){player.stopRiding();player.fallDistance=0;return "";}
        boolean summoned=settings.action==SkillDefinition.MountAction.SUMMON;
        Entity entity=summoned?create(player,settings):nearby(player,settings);if(entity==null)return "坐骑已离开范围，请再试一次";
        if(summoned){entity.moveTo(player.getX(),player.getY(),player.getZ(),player.getYRot(),0);entity.setCustomName(Component.literal(settings.name));((Mob)entity).setPersistenceRequired();}
        if(entity instanceof AbstractHorse horse){horse.setAge(0);horse.setTamed(true);horse.setOwnerUUID(player.getUUID());horse.equipSaddle(SoundSource.NEUTRAL);}
        else if(entity instanceof Saddleable saddle)saddle.equipSaddle(SoundSource.NEUTRAL);
        if(summoned&&!player.serverLevel().addFreshEntity(entity))return "无法召唤坐骑";
        if(!player.startRiding(entity,true)){if(summoned)entity.discard();return "这类实体无法骑乘";}
        entity.positionRider(player);player.fallDistance=0;
        if(summoned){
            var old=ownedMount(player);if(old!=null&&old!=entity&&!old.isRemoved())retire(old);
            entity.getPersistentData().putUUID(OWNER,player.getUUID());owned.put(player.getUUID(),new Owned(entity.getUUID(),tick+settings.lifetimeTicks));loaded.put(entity.getUUID(),entity);setDirty();
        }
        protect(entity);
        return "";
    }
}
