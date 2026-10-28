package com.ultimate_kevin.mirror_moon_engine.rpg.model;

/** ColorTablePanel.lua's cell gaps and edge reversal, preserving half-pixel coordinates. */
public record Jx3ColorTableGeometry(Rect bounds, double cellX, double cellY, double cellWidth,
                                  double cellHeight, double stepX, double stepY, int columns, int count) {
    public record Rect(double x,double y,double width,double height) {
        public boolean contains(double px,double py){return px>=x&&px<x+width&&py>=y&&py<y+height;}
    }
    public Jx3ColorTableGeometry {
        if(bounds==null||!Double.isFinite(bounds.x)||!Double.isFinite(bounds.y)||!positive(bounds.width)||!positive(bounds.height)
                ||!Double.isFinite(cellX)||!Double.isFinite(cellY)||!positive(cellWidth)||!positive(cellHeight)
                ||!positive(stepX)||!positive(stepY)||cellWidth>stepX||cellHeight>stepY||columns<1||columns>32||count<1||count>256)
            throw new IllegalArgumentException("原颜色面板几何无效");
    }
    private static boolean positive(double value){return Double.isFinite(value)&&value>0;}
    public static Rect place(double x,double y,double width,double height,double screenWidth,double screenHeight){
        if(!Double.isFinite(x)||!Double.isFinite(y)||!positive(width)||!positive(height)||!positive(screenWidth)||!positive(screenHeight))
            throw new IllegalArgumentException("原颜色面板位置无效");
        return new Rect(axis(x,width,screenWidth),axis(y,height,screenHeight),width,height);
    }
    private static double axis(double origin,double size,double available){return origin+size>available?(origin-size<0?available-size:origin-size):origin;}
    public Rect cell(int index){
        if(index<0||index>=count)throw new IndexOutOfBoundsException(index);
        return new Rect(bounds.x+cellX+(index%columns)*stepX,bounds.y+cellY+(index/columns)*stepY,cellWidth,cellHeight);
    }
    public int itemAt(double x,double y){
        if(!bounds.contains(x,y))return -1;
        int column=(int)Math.floor((x-bounds.x-cellX)/stepX),row=(int)Math.floor((y-bounds.y-cellY)/stepY);
        if(column<0||column>=columns||row<0||row>(count-1)/columns)return -1;
        int index=row*columns+column;return index<count&&cell(index).contains(x,y)?index:-1;
    }
}
