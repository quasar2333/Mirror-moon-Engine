package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.AABB;
import java.util.TreeSet;

/** Sample the whole body along each travel step, on both sides of the connection. */
public final class MovementSweep {
    private MovementSweep() {}

    public static Vec3 safePosition(Entity actor,Vec3 end) {
        return sweep(actor,end,0,false).point;
    }
    public record Result(Vec3 point,boolean blocked,boolean grounded){}
    public static boolean supported(Entity actor){return !actor.level().noCollision(actor,actor.getBoundingBox().move(0,-.08,0));}
    /** Step only from supported ground. Actual voxel tops determine the rise, including 1/16 paths. */
    public static Result sweep(Entity actor,Vec3 end,double stepHeight,boolean followGround) {
        return sweep(actor,actor.position(),end,stepHeight,followGround);
    }
    public static Result path(Entity actor,java.util.List<Vec3> points,double offset,double stepHeight,boolean followGround){
        Vec3 start=actor.position();Result result=new Result(start,false,supportedAt(actor,start));
        for(var base:points){result=sweep(actor,start,base.add(0,offset,0),stepHeight,followGround);if(result.blocked())return result;start=result.point();offset=start.y-base.y;}
        return result;
    }
    private static Result sweep(Entity actor,Vec3 origin,Vec3 end,double stepHeight,boolean followGround){
        Vec3 safe=origin,delta=end.subtract(origin);double offset=0;
        int steps=Math.max(1,(int)Math.ceil(delta.length()/.15));
        for(int i=1;i<=steps;i++){
            Vec3 next=origin.add(delta.scale(i/(double)steps)).add(0,offset,0);
            boolean supported=followGround&&supportedAt(actor,safe);
            if(!clear(actor,next)){
                if(!supported||stepHeight<=0)return new Result(safe,true,supported);
                var box=actor.getBoundingBox().move(next.subtract(actor.position()));boolean stepped=false;
                for(double top:tops(actor,box.expandTowards(0,stepHeight,0),box)){
                    double rise=top-next.y;
                    if(rise<=1e-7||rise>stepHeight+1e-7)continue;
                    var raised=next.add(0,rise,0);var lift=new Vec3(safe.x,raised.y,safe.z);
                    if(clear(actor,raised)&&clearVertical(actor,safe,lift)){offset+=rise;next=raised;stepped=true;break;}
                }
                if(!stepped)return new Result(safe,true,supported);
            }else if(supported&&stepHeight>0){
                var box=actor.getBoundingBox().move(next.subtract(actor.position()));
                var tops=tops(actor,box.expandTowards(0,-stepHeight,0),box);
                for(double top:tops.descendingSet())if(top<=next.y+1e-7&&next.y-top<=stepHeight+1e-7){
                    var settled=new Vec3(next.x,top,next.z);if(clear(actor,settled)){offset+=top-next.y;next=settled;break;}
                }
            }
            safe=next;
        }
        return new Result(safe,false,supportedAt(actor,safe));
    }
    private static boolean supportedAt(Entity actor,Vec3 point){return !actor.level().noCollision(actor,actor.getBoundingBox().move(point.subtract(actor.position())).move(0,-.08,0));}
    private static TreeSet<Double> tops(Entity actor,AABB search,AABB footprint){
        var result=new TreeSet<Double>();
        for(var shape:actor.level().getBlockCollisions(actor,search))for(var box:shape.toAabbs())
            if(box.maxX>footprint.minX+1e-7&&box.minX<footprint.maxX-1e-7&&box.maxZ>footprint.minZ+1e-7&&box.minZ<footprint.maxZ-1e-7)result.add(box.maxY);
        return result;
    }
    private static boolean clearVertical(Entity actor,Vec3 from,Vec3 to){int n=Math.max(1,(int)Math.ceil((to.y-from.y)/.05));for(int i=1;i<=n;i++)if(!clear(actor,from.lerp(to,i/(double)n)))return false;return true;}
    private static boolean clear(Entity actor,Vec3 next){
        var shift=next.subtract(actor.position());
        if(!clearBox(actor,actor.getBoundingBox().move(shift)))return false;
        for(var rider:actor.getIndirectPassengers())if(!clearBox(rider,rider.getBoundingBox().move(shift)))return false;
        return true;
    }
    private static boolean clearBox(Entity actor,AABB box){
        var min=BlockPos.containing(box.minX,box.minY,box.minZ);var max=BlockPos.containing(box.maxX-1e-7,box.maxY,box.maxZ-1e-7);
        if(!actor.level().getWorldBorder().isWithinBounds(min)||!actor.level().getWorldBorder().isWithinBounds(max))return false;
        for(int x=min.getX()>>4;x<=max.getX()>>4;x++)for(int z=min.getZ()>>4;z<=max.getZ()>>4;z++)if(!actor.level().hasChunk(x,z))return false;
        return actor.level().noCollision(actor,box);
    }
}
