package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import java.util.ArrayList;
import java.util.List;

/** BigBagPanel's 45-pixel cells, separate bag headers and scrollable content. */
public final class Jx3BagGeometry {
    public record Cell(int bag, int index, int x, int y) {}
    public record Header(int bag, int y) {}
    public record Content(List<Cell> cells, List<Header> headers, int height, int columns) {}

    private Jx3BagGeometry() {}

    /** Native Resize: content starts at (10,30), background adds 43, rows separate by 5. */
    public static Content original(int width,int cellSize,boolean compact,List<Integer> capacities,List<Boolean> open) {
        if(compact) {
            if(capacities.size()!=open.size())throw new IllegalArgumentException("Invalid original compact geometry");
            var shown=new ArrayList<Integer>();
            for(int group=0;group<capacities.size();group++)shown.add(open.get(group)?capacities.get(group):0);
            return arrange(width+2,cellSize,0,true,shown,open);
        }
        if(width<cellSize||capacities.size()!=open.size())throw new IllegalArgumentException("Invalid original bag geometry");
        int columns=Math.max(1,(width-13)/cellSize),y=0;
        var cells=new ArrayList<Cell>();var headers=new ArrayList<Header>();
        for(int bag=0;bag<capacities.size();bag++) {
            int count=capacities.get(bag);if(count<0||count>288)throw new IllegalArgumentException("Invalid bag capacity");
            if(count==0)continue;headers.add(new Header(bag,y));
            if(open.get(bag)) {
                for(int index=0;index<count;index++)cells.add(new Cell(bag,index,10+index%columns*cellSize,y+30+index/columns*cellSize));
                y+=(count+columns-1)/columns*cellSize+43;
            } else y+=40;
            y+=5;
        }
        return new Content(List.copyOf(cells),List.copyOf(headers),y,columns);
    }

    public static Content arrange(int width, int cellSize, int headerHeight, boolean compact,
                                  List<Integer> capacities, List<Boolean> open) {
        if (width < cellSize || cellSize < 1 || headerHeight < 0 || capacities.size() != open.size()) {
            throw new IllegalArgumentException("Invalid bag geometry");
        }
        int columns = Math.max(1, width / cellSize), y = 0, flat = 0;
        var cells = new ArrayList<Cell>();
        var headers = new ArrayList<Header>();
        for (int bag = 0; bag < capacities.size(); bag++) {
            int count = capacities.get(bag);
            if (count < 0 || count > 288) throw new IllegalArgumentException("Invalid bag capacity");
            if (compact) {
                for (int index = 0; index < count; index++, flat++) {
                    cells.add(new Cell(bag, index, flat % columns * cellSize, flat / columns * cellSize));
                }
            } else if (count > 0) {
                headers.add(new Header(bag, y));
                y += headerHeight;
                if (open.get(bag)) {
                    for (int index = 0; index < count; index++) {
                        cells.add(new Cell(bag, index, index % columns * cellSize, y + index / columns * cellSize));
                    }
                    y += (count + columns - 1) / columns * cellSize;
                }
                y += 5;
            }
        }
        if (compact) y = (flat + columns - 1) / columns * cellSize;
        return new Content(List.copyOf(cells), List.copyOf(headers), y, columns);
    }
}
