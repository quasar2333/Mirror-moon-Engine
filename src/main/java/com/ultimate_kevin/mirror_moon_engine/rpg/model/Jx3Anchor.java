package com.ultimate_kevin.mirror_moon_engine.rpg.model;

/** Verified original top-left/bottom-left anchors; source offsets remain source pixels. */
public record Jx3Anchor(Point self,Point relative,int x,int y) {
    public enum Point { TOPLEFT,BOTTOMLEFT }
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
        int px=(int)Math.round(x*sourceScale);
        int py=(relative==Point.BOTTOMLEFT?viewportHeight:0)-(self==Point.BOTTOMLEFT?height:0)+(int)Math.round(y*sourceScale);
        return new Position(Math.max(0,Math.min(Math.max(0,viewportWidth-width),px)),
                Math.max(0,Math.min(Math.max(0,viewportHeight-height-reserve),py)));
    }
}
