package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import java.util.List;

/** BigBagPanel's CorrectSize, VPriorityMaxPanel and PerfectMaxPanel, in source pixels. */
final class Jx3BackpackFit {
    record Size(int width,int height) {}
    private Jx3BackpackFit() {}

    static boolean scrolls(Jx3Layout source,Size size,boolean compact,List<Integer> capacities,List<Boolean> open){
        return Jx3BackpackGroupLayout.arrange(source,size.width(),compact,capacities,open).content().height()>size.height()-172;
    }

    static Size update(Jx3Layout source,Size before,int width,int height,boolean compact,List<Integer> capacities,List<Boolean> open){
        width=Math.max(compact?575:594,Math.min(1124,width));height=Math.max(624,height);
        if(!scrolls(source,before,compact,capacities,open)&&before.height()<height)height=before.height();
        return new Size(width,height);
    }

    static Size correct(Jx3Layout source,Size size,boolean compact,List<Integer> capacities,List<Boolean> open){
        var flow=Jx3BackpackGroupLayout.arrange(source,size.width(),compact,capacities,open);
        int columns=flow.content().columns(),width=compact?columns*45+80:Math.min(capacities.get(0),columns)*45+98;
        int height=size.height();
        if(!scrolls(source,size,compact,capacities,open)){
            int bottom=compact&&flow.content().cells().isEmpty()?0:112+flow.content().height();
            if(bottom+60<height)height=bottom+62;
        }
        return update(source,size,width,height,compact,capacities,open);
    }

    private static Size vertical(Jx3Layout source,Size start,int screenWidth,int screenHeight,boolean compact,List<Integer> capacities,List<Boolean> open){
        Size size=start;int lastHeight=start.height();
        for(int height=start.height();height<=screenHeight-50;height+=22){
            if(!scrolls(source,size,compact,capacities,open))return correct(source,size,compact,capacities,open);
            size=update(source,size,start.width(),height,compact,capacities,open);lastHeight=height;
        }
        for(int width=start.width();width<=screenWidth-50;width+=22){
            if(!scrolls(source,size,compact,capacities,open))return correct(source,size,compact,capacities,open);
            size=update(source,size,width,lastHeight,compact,capacities,open);
        }
        return size;
    }

    static Size maximum(Jx3Layout source,Size start,int screenWidth,int screenHeight,boolean compact,List<Integer> capacities,List<Boolean> open){
        Size size=vertical(source,start,screenWidth,screenHeight,compact,capacities,open);
        if(size.width()/(double)size.height()>=.618)return size;
        for(int width=compact?575:594;width<=1124;width+=45){
            size=update(source,size,width,size.height(),compact,capacities,open);
            size=vertical(source,size,screenWidth,screenHeight,compact,capacities,open);
            if(size.width()/(double)size.height()>=.618)break;
        }
        return size;
    }
}
