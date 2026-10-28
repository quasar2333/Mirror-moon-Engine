package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import java.util.ArrayList;
import java.util.List;

/** Plain Text AutoSize, explicit image bounds and ContainerType=1 horizontal flow. */
final class Jx3ControlLayout {
    record Box(double x,double y,double width,double height) {
        Box {
            if(!Double.isFinite(x)||!Double.isFinite(y)||!Double.isFinite(width)||!Double.isFinite(height)
                    ||Math.abs(x)>16384||Math.abs(y)>16384||width<0||height<0||width>16384||height>16384)
                throw new IllegalArgumentException("Invalid original control bounds");
        }
        boolean contains(double px,double py){return px>=x&&py>=y&&px<x+width&&py<y+height;}
        Box offset(double dx,double dy){return new Box(x+dx,y+dy,width,height);}
        Box half(){return new Box(x*.5,y*.5,width*.5,height*.5);}
    }
    record Control(Box bounds,Box image,Box text,int fontScheme) {}
    record Flow(List<Box> items,double width,double height) {}

    private Jx3ControlLayout() {}

    static int fontScheme(Jx3Layout source,String control,String text,String state) {
        String field=state.equals("disabled")?"DisableFont":state.equals("pressed")?"MouseDownFont":
                state.contains("hover")?"MouseOverFont":state.startsWith("checked")?"CheckFont":
                source.value(control,"._WndType","").equals("WndCheckBox")?"UncheckFont":"NormalFont";
        int override=source.number(control,field,-1);
        return override<0?source.number(text,"FontScheme",0):override;
    }

    static Box within(Jx3Layout source,String section,String ancestor) {
        var r=source.within(section,ancestor,0,0);
        return new Box(r.x(),r.y(),r.width(),r.height());
    }

    static Box image(Jx3Layout source,String control) {
        return new Box(source.decimal(control,"ImageRelX",0),source.decimal(control,"ImageRelY",0),
                source.decimal(control,"ImageWidth",source.number(control,"Width",0)),
                source.decimal(control,"ImageHeight",source.number(control,"Height",0)));
    }

    /** Measurements are the original font extent in source pixels, before canvas scaling. */
    static Control plainText(Jx3Layout source,String control,String text,double measuredWidth,double measuredHeight) {
        var textBox=within(source,text,control);
        if(source.number(text,"AutoSize",0)!=0)
            textBox=new Box(textBox.x(),textBox.y(),measuredWidth,measuredHeight);
        double width=source.number(control,"Width",0),height=source.number(control,"Height",0);
        String stretch=source.value(control,"StretchAnchorArgs","");
        String target=source.value(control,"StretchAnchorDst","");
        if(!target.isBlank()&&!stretch.isBlank()) {
            if(!target.equals(","+text))throw new IllegalArgumentException("Unsupported original control stretch target");
            var stretched=stretch(source,control,new Box(0,0,width,height),textBox.width(),textBox.height());
            width=stretched.width();height=stretched.height();
        }
        return new Control(new Box(0,0,width,height),image(source,control),textBox,
                source.number(text,"FontScheme",0));
    }

    static Box stretch(Jx3Layout source,String section,Box original,double targetWidth,double targetHeight) {
        var args=source.value(section,"StretchAnchorArgs","").split(",",-1);
        if(args.length!=4||!List.of("true","false").contains(args[0])||!List.of("true","false").contains(args[2]))
            throw new IllegalArgumentException("Invalid original control stretch arguments");
        return new Box(original.x(),original.y(),Boolean.parseBoolean(args[0])?targetWidth+Double.parseDouble(args[1]):original.width(),
                Boolean.parseBoolean(args[2])?targetHeight+Double.parseDouble(args[3]):original.height());
    }

    /** No rounding, gaps or forced wrap before the first visible item, as in KWndContainer. */
    static Flow horizontal(double width,List<Box> sizes) {
        if(!Double.isFinite(width)||width<=0||width>16384)throw new IllegalArgumentException("Invalid original container width");
        var positions=new ArrayList<Box>();
        double x=0,y=0,rowHeight=0,extent=0;
        boolean first=true;
        for(var size:sizes) {
            if(!first&&x+size.width()>width){x=0;y+=rowHeight;rowHeight=0;}
            positions.add(new Box(x,y,size.width(),size.height()));
            x+=size.width();rowHeight=Math.max(rowHeight,size.height());extent=Math.max(extent,x);first=false;
        }
        return new Flow(List.copyOf(positions),extent,y+rowHeight);
    }
}
