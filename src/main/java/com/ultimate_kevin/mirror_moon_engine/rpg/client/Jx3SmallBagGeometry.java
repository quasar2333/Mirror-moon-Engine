package com.ultimate_kevin.mirror_moon_engine.rpg.client;

/** SmallBagPanel.Init/AdjustBagSize/GetFrameAbsPos: five columns, three-line height cap and arrow anchoring. */
public record Jx3SmallBagGeometry(Jx3Layout layout,int x,int y,int width,int height,int listHeight,boolean downward,int arrowX) {
    public static Jx3SmallBagGeometry of(Jx3Layout source,int count,Jx3Layout.Rect anchor,int canvasWidth,int canvasHeight) {
        if(count<0||count>10000)throw new IllegalArgumentException("Invalid native small bag count");
        int rows=Math.max(1,(count+4)/5),base=source.number("Handle_Box","Height",75),step=source.number("Handle_Mode","Height",67);
        int title=source.number("Wnd_Title","Height",30),arrow=source.number("Image_ArrowUp","Height",13);
        int list=Math.min(base+(rows-1)*step,base*3+title/2)+1;
        int padding=source.number("WndContainer_Total","Top",53)-arrow;
        int bottom=source.number("WndContainer_Total","Height",105)-source.number("WndScroll_Box","Height",75)-title;
        int background=padding+list+title+bottom,total=background+arrow*2;
        int width=Math.round(source.width()*.5f),height=Math.round(total*.5f);
        int wanted=anchor.x()+anchor.width()/2-width/2,x=Math.max(0,Math.min(canvasWidth-width,wanted));
        int y=Math.max(0,anchor.y()+anchor.height());boolean down=y+height<=canvasHeight;
        if(!down)y=anchor.y()-height;
        var changes=new java.util.LinkedHashMap<String,java.util.Map<String,Integer>>();
        changes.put("Handle_Box",java.util.Map.of("Height",list));changes.put("WndScroll_Box",java.util.Map.of("Height",list));
        changes.put("Wnd_Title",java.util.Map.of("Top",list));changes.put("Image_BagBg",java.util.Map.of("Height",background));
        changes.put("Image_ArrowDown",java.util.Map.of("Top",arrow+background));
        int arrowX=x==wanted?x+Math.round(source.rectangle("Image_ArrowUp",0,0).x()*.5f):anchor.x()+anchor.width()/2;
        return new Jx3SmallBagGeometry(source.withNumbers(changes),x,y,width,height,Math.round(list*.5f),down,arrowX);
    }
}
