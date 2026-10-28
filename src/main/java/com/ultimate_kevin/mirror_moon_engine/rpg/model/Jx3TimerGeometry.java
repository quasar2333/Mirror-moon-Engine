package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import java.util.ArrayList;
import java.util.List;

/** KGUI ImageType5: a remaining sector ending at the clockwise elapsed-time ray. */
public final class Jx3TimerGeometry {
    public record Point(float x,float y) {}
    public record Triangle(Point a,Point b,Point c) {}
    private Jx3TimerGeometry() {}

    /** KGUI REVERSE_TIMER_SHOW: reveal counterclockwise from Box.lua's 135-degree ray. */
    public static List<Triangle> charge(float width,float height,double progress) {
        if(!Float.isFinite(width)||!Float.isFinite(height)||width<0||height<0||!Double.isFinite(progress))
            throw new IllegalArgumentException("Invalid original charge rectangle/progress");
        if(width==0||height==0||progress<=0)return List.of();
        double start=Math.PI*.75,turn=Math.PI*2,span=Math.min(1,progress)*turn;
        double corner=Math.atan2(width,height);
        var offsets=new ArrayList<Double>();
        for(double angle:new double[]{corner,Math.PI-corner,Math.PI+corner,turn-corner}){
            double offset=(start-angle+turn)%turn;
            if(offset>1e-7&&offset<span-1e-7)offsets.add(offset);
        }
        offsets.sort(Double::compare);offsets.add(span);
        var center=new Point(width*.5f,height*.5f);var last=ray(width,height,start);
        var triangles=new ArrayList<Triangle>();
        for(double offset:offsets){
            var next=ray(width,height,start-offset);triangles.add(new Triangle(last,next,center));last=next;
        }
        return List.copyOf(triangles);
    }

    private static Point ray(float width,float height,double angle){
        double dx=Math.sin(angle),dy=-Math.cos(angle);
        double distance=Math.min(dx==0?Double.POSITIVE_INFINITY:width*.5/Math.abs(dx),
                dy==0?Double.POSITIVE_INFINITY:height*.5/Math.abs(dy));
        return new Point((float)Math.max(0,Math.min(width,width*.5+dx*distance)),
                (float)Math.max(0,Math.min(height,height*.5+dy*distance)));
    }

    public static List<Triangle> remaining(float width,float height,double elapsedFraction) {
        if(!Float.isFinite(width)||!Float.isFinite(height)||width<0||height<0||!Double.isFinite(elapsedFraction))
            throw new IllegalArgumentException("Invalid original timer rectangle/progress");
        if(width==0||height==0||elapsedFraction>=1)return List.of();
        double angle=(1-Math.max(0,elapsedFraction))*Math.PI*2;
        double corner=Math.atan2(width,height);
        double[] angles={corner,Math.PI-corner,Math.PI+corner,Math.PI*2-corner};
        Point[] corners={new Point(0,0),new Point(0,height),new Point(width,height),new Point(width,0)};
        var center=new Point(width*.5f,height*.5f);
        var points=new ArrayList<Point>();points.add(new Point(center.x(),0));
        for(int i=0;i<corners.length;i++)if(angles[i]<=angle+1e-7)points.add(corners[i]);
        if(elapsedFraction<=0)points.add(new Point(center.x(),0));
        else{
            double dx=-Math.sin(angle),dy=-Math.cos(angle);
            double distance=Math.min(dx==0?Double.POSITIVE_INFINITY:width*.5/Math.abs(dx),
                    dy==0?Double.POSITIVE_INFINITY:height*.5/Math.abs(dy));
            points.add(new Point((float)(center.x()+dx*distance),(float)(center.y()+dy*distance)));
        }
        var triangles=new ArrayList<Triangle>();
        for(int i=1;i<points.size();i++)triangles.add(new Triangle(points.get(i-1),points.get(i),center));
        return List.copyOf(triangles);
    }
}
