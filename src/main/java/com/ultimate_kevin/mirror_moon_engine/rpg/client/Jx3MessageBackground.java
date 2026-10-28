package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3ImageSlices;
import java.util.*;

/** Original MessageBox background sizing, atlas AutoSize and contained ornaments. */
final class Jx3MessageBackground {
    private Jx3MessageBackground() {}
    static final List<String> SECTIONS=List.of("Image_Bg","Image_Bg_OrnamentCenterUp","Image_Bg_OrnamentCenterDown");
    record Frame(int width,int height) {}
    record Image(String section,int imageType,int alpha,int sourceWidth,int sourceHeight,
                 float x,float y,float width,float height) {
        List<Jx3ImageSlices.Quad> quads(){return Jx3ImageSlices.plan(imageType,sourceWidth,sourceHeight,width,height,.5f);}
    }
    static List<Image> plan(Jx3Layout source,Map<String,Frame> frames,int left,int top,int width,int height){
        var changes=new LinkedHashMap<String,Map<String,Integer>>();
        // MessageBox's total height already includes Wnd_All's original +20 stretch.
        changes.put("Image_Bg",Map.of("Width",width*2+56,"Height",height*2));
        for(String section:SECTIONS){
            var frame=frames.get(section);
            if(frame!=null&&source.number(section,"AutoSize",0)!=0)changes.put(section,Map.of("Width",frame.width(),"Height",frame.height()));
        }
        var layout=source.withNumbers(changes);var background=layout.rectangle("Image_Bg",0,0);
        var result=new ArrayList<Image>();
        for(String section:SECTIONS){
            var frame=frames.get(section);if(frame==null||source.number(section,"LockShowAndHide",0)!=0)continue;
            var r=layout.rectangle(section,frame.width(),frame.height());
            // Original MessageBox tests both corners with Image_Bg.PtInItem before Show.
            if(!section.equals("Image_Bg")&&(r.x()<background.x()||r.y()<background.y()
                    ||r.x()+r.width()>background.x()+background.width()||r.y()+r.height()>background.y()+background.height()))continue;
            result.add(new Image(section,source.number(section,"ImageType",0),source.number(section,"Alpha",255),frame.width(),frame.height(),
                    left+r.x()*.5f,top+r.y()*.5f,r.width()*.5f,r.height()*.5f));
        }
        return List.copyOf(result);
    }
}
