package com.ultimate_kevin.mirror_moon_engine.rpg.model;

/** ActionBar.Init: columns=ceil(Size/Line), row-major cells, with a cap at each actual row end. */
public record Jx3ActionBarGrid(int count,int lines) {
    public Jx3ActionBarGrid {
        if(count<1||count>16||lines<1||lines>16)throw new IllegalArgumentException("快捷栏行数或格子数量无效");
    }
    public int columns(){return (count+lines-1)/lines;}
    public int rows(){return (count+columns()-1)/columns();}
    public int width(){return Jx3ActionBarGeometry.width(columns());}
    public int height(){return rows()*Jx3ActionBarGeometry.HEIGHT;}
    public int row(int index){check(index);return index/columns();}
    public int column(int index){check(index);return index%columns();}
    public int rowCount(int row){if(row<0||row>=rows())throw new IllegalArgumentException("Invalid action row");return Math.min(columns(),count-row*columns());}
    public int rowY(int index){return row(index)*Jx3ActionBarGeometry.HEIGHT;}
    public int indexAt(double x,double y){
        int row=(int)Math.floor(y/Jx3ActionBarGeometry.HEIGHT);
        int column=(int)Math.floor((x-1.5)/Jx3ActionBarGeometry.STEP);
        if(row<0||row>=rows()||column<0||column>=rowCount(row))return -1;
        double localX=x-Jx3ActionBarGeometry.objectX(column),localY=y-row*Jx3ActionBarGeometry.HEIGHT;
        return localX>=0&&localX<22&&localY>=1&&localY<23?row*columns()+column:-1;
    }
    private void check(int index){if(index<0||index>=count)throw new IllegalArgumentException("Hidden action slot");}
}
