package com.ultimate_kevin.mirror_moon_engine.rpg.model;

/** Original nine-point anchors; source offsets remain source pixels. */
public record Jx3Anchor(Point self,Point relative,int x,int y) {
    public enum Point {
        TOPLEFT(0,0),TOPCENTER(.5,0),TOPRIGHT(1,0),
        CENTERLEFT(0,.5),LEFTCENTER(0,.5),CENTER(.5,.5),CENTERRIGHT(1,.5),RIGHTCENTER(1,.5),
        BOTTOMLEFT(0,1),BOTTOMCENTER(.5,1),BOTTOMRIGHT(1,1);
        public final double horizontal,vertical;
        Point(double horizontal,double vertical){this.horizontal=horizontal;this.vertical=vertical;}
    }
    public record Position(int x,int y) {}
    public static Jx3Anchor parse(String value) {
        String[] fields=value.split(",",-1);
        if(fields.length!=4)throw new IllegalArgumentException("原锚点参数数量无效");
        return new Jx3Anchor(Point.valueOf(fields[0].strip()),Point.valueOf(fields[1].strip()),
                Integer.parseInt(fields[2].strip()),Integer.parseInt(fields[3].strip()));
    }
    public Jx3Anchor {
        if(self==null || relative==null || Math.abs((long)x)>8192 || Math.abs((long)y)>8192)
            throw new IllegalArgumentException("原锚点无效");
    }
    public Position position(int viewportWidth,int viewportHeight,int width,int height,int reserve,double sourceScale) {
        if(viewportWidth<1 || viewportHeight<1 || width<1 || height<1 || reserve<0 || !Double.isFinite(sourceScale) || sourceScale<=0)
            throw new IllegalArgumentException("原锚点窗口参数无效");
        var at=relativePosition(viewportWidth,viewportHeight,width,height,sourceScale);
        int px=at.x(),py=at.y();
        return new Position(Math.max(0,Math.min(Math.max(0,viewportWidth-width),px)),
                Math.max(0,Math.min(Math.max(0,viewportHeight-height-reserve),py)));
    }
    public Position relativePosition(int relativeWidth,int relativeHeight,int width,int height,double sourceScale) {
        return new Position((int)Math.round(relative.horizontal*relativeWidth-self.horizontal*width+x*sourceScale),
                (int)Math.round(relative.vertical*relativeHeight-self.vertical*height+y*sourceScale));
    }
}
