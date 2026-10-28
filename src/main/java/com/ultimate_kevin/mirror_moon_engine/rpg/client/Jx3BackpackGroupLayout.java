package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3BagGeometry;
import java.util.ArrayList;
import java.util.List;

/** BigBagPanel.UpdateSize and its own normal/compact templates, in original pixels. */
final class Jx3BackpackGroupLayout {
    record Group(int bag,int y,int bodyHeight) {}
    record Flow(Jx3BagGeometry.Content content,List<Group> groups) {}
    record Parts(Jx3ControlLayout.Box background,Jx3ControlLayout.Box header,
                 Jx3ControlLayout.Box caption,Jx3ControlLayout.Box headerHit,Jx3ControlLayout.Box arrow) {}

    private Jx3BackpackGroupLayout() {}

    static Flow arrange(Jx3Layout source,int frameWidth,boolean compact,List<Integer> capacities,List<Boolean> open) {
        if(capacities.size()!=open.size())throw new IllegalArgumentException("Invalid backpack groups");
        int cellWidth=source.number("Handle_Mode","Width",45),cellHeight=source.number("Handle_Mode","Height",45);
        int width=frameWidth-63-19+(compact?2:-13),gap=source.number("Handle_Bag_Normal","RowSpacing",5);
        if(cellWidth<1||cellHeight<1||width<cellWidth||gap<0)throw new IllegalArgumentException("Invalid backpack geometry");
        int columns=width/cellWidth,y=0,flat=0;
        var cells=new ArrayList<Jx3BagGeometry.Cell>();var headers=new ArrayList<Jx3BagGeometry.Header>();
        var groups=new ArrayList<Group>();
        for(int bag=0;bag<capacities.size();bag++) {
            int count=capacities.get(bag);if(count<0||count>288)throw new IllegalArgumentException("Invalid backpack capacity");
            if(count==0)continue;
            if(compact) {
                if(open.get(bag))for(int index=0;index<count;index++,flat++)
                    cells.add(new Jx3BagGeometry.Cell(bag,index,flat%columns*cellWidth,flat/columns*cellHeight));
                continue;
            }
            if(!headers.isEmpty())y+=gap;
            headers.add(new Jx3BagGeometry.Header(bag,y));
            var content=Jx3ControlLayout.within(source,"Handle_Bag_Content"+(bag+1),"Handle_Bag"+(bag+1));
            int itemHeight=open.get(bag)?((count+columns-1)/columns)*cellHeight:0;
            if(open.get(bag))for(int index=0;index<count;index++)
                cells.add(new Jx3BagGeometry.Cell(bag,index,(int)content.x()+index%columns*cellWidth,
                        y+(int)content.y()+index/columns*cellHeight));
            int bodyHeight=open.get(bag)?itemHeight+43:40;
            groups.add(new Group(bag,y,bodyHeight));y+=bodyHeight;
        }
        if(compact)y=((flat+columns-1)/columns)*cellHeight;
        return new Flow(new Jx3BagGeometry.Content(List.copyOf(cells),List.copyOf(headers),y,columns),List.copyOf(groups));
    }

    static Parts parts(Jx3Layout source,int frameWidth,Group group) {
        String suffix=Integer.toString(group.bag()+1),parent="Handle_Bag"+suffix;
        var background=Jx3ControlLayout.within(source,"Image_BgB"+suffix,parent);
        var header=Jx3ControlLayout.within(source,"Image_Bg"+suffix+"_1",parent);
        var caption=Jx3ControlLayout.within(source,"Text_Bag"+suffix,parent);
        var hit=Jx3ControlLayout.within(source,"Handle_ImgBg"+suffix,parent);
        var arrow=Jx3ControlLayout.within(source,"Image_Check"+suffix,parent);
        return new Parts(new Jx3ControlLayout.Box(background.x(),background.y(),frameWidth-82,group.bodyHeight()),header,caption,
                new Jx3ControlLayout.Box(hit.x(),hit.y(),frameWidth-82,25),
                new Jx3ControlLayout.Box(frameWidth-105,3,arrow.width(),arrow.height()));
    }

    static Jx3ControlLayout.Box viewport(Jx3Layout source,int width,int height,boolean compact) {
        var origin=Jx3ControlLayout.within(source,compact?"Handle_Bag_Compact":"Handle_Bag_Normal",source.root());
        return new Jx3ControlLayout.Box(origin.x(),origin.y(),width-82+(compact?2:0),Math.max(1,height-112-60));
    }
}
