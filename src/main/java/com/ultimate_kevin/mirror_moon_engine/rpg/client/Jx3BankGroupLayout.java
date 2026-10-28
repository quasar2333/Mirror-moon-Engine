package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3BagGeometry;
import java.util.ArrayList;
import java.util.List;

/** BigBankPanel's own group templates and UpdateSize constants, in source pixels. */
final class Jx3BankGroupLayout {
    record Group(int bag,int y,int bodyHeight) {}
    record Flow(Jx3BagGeometry.Content content,List<Group> groups) {}
    record Parts(Jx3ControlLayout.Box background,Jx3ControlLayout.Box header,
                 Jx3ControlLayout.Box caption,Jx3ControlLayout.Box headerHit,Jx3ControlLayout.Box arrow) {}

    private Jx3BankGroupLayout() {}

    static Flow arrange(Jx3Layout source,int frameWidth,boolean compact,List<Integer> capacities,List<Boolean> open) {
        if(capacities.size()!=open.size())throw new IllegalArgumentException("Invalid bank groups");
        int groupWidth=frameWidth-63-19;
        String cell=compact?"Handle_Compact_Mod":"Handle_Mode";
        int cellWidth=source.number(cell,"Width",45),cellHeight=source.number(cell,"Height",compact?40:45);
        int gap=source.number("Handle_Bag","RowSpacing",5);
        if(groupWidth<cellWidth||cellWidth<1||cellHeight<1||gap<0)throw new IllegalArgumentException("Invalid bank cell geometry");
        int columns=Math.max(1,(groupWidth-(compact?0:13))/cellWidth),y=0,flat=0;
        var cells=new ArrayList<Jx3BagGeometry.Cell>();var headers=new ArrayList<Jx3BagGeometry.Header>();
        var groups=new ArrayList<Group>();
        var content=Jx3ControlLayout.within(source,"Handle_Bag_Content","Handle_Normal_Mod");
        int rowGap=source.number("Handle_Bag_Content","RowSpacing",0);
        for(int bag=0;bag<capacities.size();bag++) {
            int count=capacities.get(bag);
            if(count<0||count>288)throw new IllegalArgumentException("Invalid bank capacity");
            if(count==0)continue;
            if(compact) {
                if(open.get(bag))for(int index=0;index<count;index++,flat++)
                    cells.add(new Jx3BagGeometry.Cell(bag,index,flat%columns*cellWidth,flat/columns*(cellHeight+gap)));
                continue;
            }
            if(!headers.isEmpty())y+=gap;
            headers.add(new Jx3BagGeometry.Header(bag,y));
            int rows=(count+columns-1)/columns;
            int itemHeight=open.get(bag)?(rows-1)*(cellHeight+rowGap)+cellHeight:0;
            if(open.get(bag))for(int index=0;index<count;index++)
                cells.add(new Jx3BagGeometry.Cell(bag,index,(int)content.x()+index%columns*cellWidth,
                        y+(int)content.y()+index/columns*(cellHeight+rowGap)));
            int bodyHeight=itemHeight+35;
            groups.add(new Group(bag,y,bodyHeight));
            y+=Math.max(bodyHeight,Math.max(source.number("Text_Bag","Height",25),
                    open.get(bag)?(int)content.y()+itemHeight:0));
        }
        if(compact)y=flat==0?0:((flat-1)/columns)*(cellHeight+gap)+cellHeight;
        return new Flow(new Jx3BagGeometry.Content(List.copyOf(cells),List.copyOf(headers),y,columns),List.copyOf(groups));
    }

    static Parts parts(Jx3Layout source,int frameWidth,Group group) {
        int width=frameWidth-63-19;
        var background=Jx3ControlLayout.within(source,"Image_BgBag","Handle_Normal_Mod");
        var header=Jx3ControlLayout.within(source,"Image_Bg1","Handle_Normal_Mod");
        var hit=Jx3ControlLayout.within(source,"Handle_ImgBg","Handle_Normal_Mod");
        var text=Jx3ControlLayout.within(source,"Text_Bag","Handle_Normal_Mod");
        var arrow=Jx3ControlLayout.within(source,"Image_Check1","Handle_Normal_Mod");
        return new Parts(new Jx3ControlLayout.Box(background.x(),background.y(),width,group.bodyHeight()),
                new Jx3ControlLayout.Box(header.x(),header.y(),width,24),text,
                new Jx3ControlLayout.Box(hit.x(),hit.y(),width,24),
                new Jx3ControlLayout.Box(frameWidth-42-source.number("WndScroll_Bag","Left",63),arrow.y(),arrow.width(),arrow.height()));
    }

    /** KItemBox RIGHT_BOTTOM=8: subtract the measured text extent, with zero default offsets. */
    static Jx3ControlLayout.Box counter(Jx3ControlLayout.Box box,double textWidth,double textHeight) {
        return new Jx3ControlLayout.Box(box.x()+box.width()-textWidth,box.y()+box.height()-textHeight,textWidth,textHeight);
    }
}
