package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import net.minecraft.world.phys.Vec3;
import java.util.*;

/** Shared authoritative, predicted and previewed paths, including different endpoint heights. */
public final class MovementTrajectory {
    public static final int MAX_TRAVEL_TICKS=6400;
    private MovementTrajectory() {}

    public static Vec3 endpoint(SkillDefinition.Movement movement,Vec3 origin,Vec3 aim,float yaw,float pitch,double distance,double separation) {
        distance=Math.max(0,Math.min(32,distance));
        if(movement.direction==SkillDefinition.TravelDirection.AIM)
            return origin.add(Vec3.directionFromRotation(pitch,yaw).scale(distance)).add(0,movement.verticalOffset,0);
        if(aim==null)return origin.add(Vec3.directionFromRotation(0,yaw).scale(distance)).add(0,movement.verticalOffset,0);
        var flat=aim.subtract(origin).multiply(1,0,1);
        double gap=Math.min(Math.max(0,separation),flat.length());
        var desired=aim.subtract(flat.normalize().scale(gap));
        if(movement.direction==SkillDefinition.TravelDirection.HORIZONTAL)desired=new Vec3(desired.x,origin.y,desired.z);
        desired=desired.add(0,movement.verticalOffset,0);
        var delta=desired.subtract(origin);
        return origin.add(delta.length()>distance?delta.normalize().scale(distance):delta);
    }
    public static double pathLength(SkillDefinition.Movement movement,double distance) {
        return pathLength(movement,Vec3.ZERO,new Vec3(Math.max(0,distance),0,0));
    }
    public static double pathLength(SkillDefinition.Movement movement,Vec3 origin,Vec3 end) {
        if(!movement.points.isEmpty())return length(nodes(movement,origin,end));
        return partialLength(movement,end.subtract(origin),1);
    }
    public static List<Vec3> nodes(SkillDefinition.Movement movement,Vec3 origin,Vec3 end){
        var result=new ArrayList<Vec3>();result.add(origin);
        Vec3 forward=end.subtract(origin).multiply(1,0,1).normalize();if(forward.lengthSqr()<1e-8)forward=new Vec3(0,0,1);
        Vec3 side=new Vec3(forward.z,0,-forward.x);
        for(var p:movement.points)result.add(origin.lerp(end,p.progress).add(side.scale(p.side)).add(0,p.height+4*p.progress*(1-p.progress)*movement.arcHeight,0));
        result.add(end);return result;
    }
    private static double length(List<Vec3> points){double n=0;for(int i=1;i<points.size();i++)n+=points.get(i-1).distanceTo(points.get(i));return n;}
    private static double distanceAt(SkillDefinition.Movement movement,double length,double age){
        if(movement.timing==SkillDefinition.TravelTiming.SPEED)return Math.max(0,Math.min(length,age*movement.speed/20));
        double t=Math.max(0,Math.min(1,age/Math.max(1,movement.ticks)));
        return length*switch(movement.curve){case LINEAR->t;case SMOOTH->t*t*(3-2*t);case EASE_IN->t*t;case EASE_OUT->1-(1-t)*(1-t);};
    }
    private static Vec3 along(List<Vec3> points,double distance){
        for(int i=1;i<points.size();i++){var a=points.get(i-1);var b=points.get(i);double span=a.distanceTo(b);if(span>1e-8&&distance<span)return a.lerp(b,distance/span);distance-=span;}
        return points.get(points.size()-1);
    }
    /** Include every corner crossed in this step so high speeds cannot cut across a wall. */
    public static List<Vec3> samples(SkillDefinition.Movement movement,Vec3 origin,Vec3 end,double fromAge,double toAge){
        if(movement.points.isEmpty()||movement.mode!=SkillDefinition.TravelMode.TRAVEL)return List.of(position(movement,origin,end,toAge));
        var points=nodes(movement,origin,end);double length=length(points),from=distanceAt(movement,length,fromAge),to=distanceAt(movement,length,toAge),distance=0;
        var result=new ArrayList<Vec3>();for(int i=1;i<points.size()-1;i++){distance+=points.get(i-1).distanceTo(points.get(i));if(distance>from+1e-8&&distance<to-1e-8)result.add(points.get(i));}
        result.add(along(points,to));return result;
    }
    private static double partialLength(SkillDefinition.Movement movement,Vec3 delta,double t) {
        double h=movement.arcHeight;
        if(h<1e-8)return delta.length()*t;
        double horizontal=delta.horizontalDistance(),initial=delta.y+4*h;
        return Math.max(0,(primitive(initial,horizontal)-primitive(initial-8*h*t,horizontal))/(8*h));
    }
    private static double primitive(double v,double horizontal) {
        if(horizontal<1e-8)return .5*v*Math.abs(v);
        double q=v/horizontal;
        double asinh=Math.copySign(Math.log(Math.abs(q)+Math.sqrt(q*q+1)),q);
        return .5*(v*Math.sqrt(horizontal*horizontal+v*v)+horizontal*horizontal*asinh);
    }
    public static int durationTicks(SkillDefinition.Movement movement,double distance) {
        return durationTicks(movement,Vec3.ZERO,new Vec3(Math.max(0,distance),0,0));
    }
    public static int durationTicks(SkillDefinition.Movement movement,Vec3 origin,Vec3 end) {
        if(movement.mode==SkillDefinition.TravelMode.TELEPORT)return 0;
        if(movement.mode==SkillDefinition.TravelMode.GLIDE)return Math.max(1,movement.ticks);
        return movement.timing==SkillDefinition.TravelTiming.DURATION?Math.max(1,movement.ticks):
                Math.max(1,(int)Math.ceil(pathLength(movement,origin,end)*20/movement.speed-1e-8));
    }
    public static SkillDefinition.Movement resolve(SkillDefinition.Movement source,double distance) {
        return resolve(source,Vec3.ZERO,new Vec3(Math.max(0,distance),0,0));
    }
    public static SkillDefinition.Movement resolve(SkillDefinition.Movement source,Vec3 origin,Vec3 end) {
        var result=SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(source),SkillDefinition.Movement.class);
        result.ticks=Math.max(1,durationTicks(source,origin,end));return result;
    }
    public static Vec3 position(SkillDefinition.Movement movement,Vec3 origin,Vec3 end,double age) {
        if(movement.mode==SkillDefinition.TravelMode.TELEPORT)return age<0?origin:end;
        if(age<=0)return origin;
        if(movement.mode==SkillDefinition.TravelMode.GLIDE)return origin.add(GlideMotion.velocity(0,movement).scale(Math.min(age,movement.ticks)));
        if(!movement.points.isEmpty()){var points=nodes(movement,origin,end);return along(points,distanceAt(movement,length(points),age));}
        double t;
        if(movement.timing==SkillDefinition.TravelTiming.SPEED){
            var delta=end.subtract(origin);double length=pathLength(movement,origin,end),travelled=age*movement.speed/20;
            if(travelled>=length)return end;
            if(movement.arcHeight<1e-8)t=length<1e-8?1:travelled/length;
            else {
                double low=0,high=1;
                for(int i=0;i<32;i++){double mid=(low+high)/2;if(partialLength(movement,delta,mid)<travelled)low=mid;else high=mid;}
                t=(low+high)/2;
            }
            return origin.lerp(end,t).add(0,4*t*(1-t)*movement.arcHeight,0);
        }
        t=Math.max(0,Math.min(1,age/Math.max(1,movement.ticks)));
        double progress=switch(movement.curve){case LINEAR->t;case SMOOTH->t*t*(3-2*t);case EASE_IN->t*t;case EASE_OUT->1-(1-t)*(1-t);};
        return origin.lerp(end,progress).add(0,4*t*(1-t)*movement.arcHeight,0);
    }
}
