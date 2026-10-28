package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import java.util.*;

/** Original HX/CG/MIX and OLD containers, with pages for additional authored groups. */
public final class Jx3TalentLayout {
    public record Group(String key,SkillUi.TalentKind kind,List<SkillDefinition> skills) {}
    public record Cell(Group group,String container,int column,int mixedIndex) {}
    public record Page(List<Cell> cells,boolean modern) {}
    private Jx3TalentLayout() {}
    public static List<Page> pages(List<List<SkillDefinition>> groups){
        var byKind=new EnumMap<SkillUi.TalentKind,List<Group>>(SkillUi.TalentKind.class);
        for(var kind:SkillUi.TalentKind.values())byKind.put(kind,new ArrayList<>());
        for(var skills:groups){var first=skills.get(0);byKind.get(first.ui.talentKind).add(new Group(first.growth.talentKey(),first.ui.talentKind,List.copyOf(skills)));}
        var pages=new ArrayList<Page>();
        int modern=Math.max(byKind.get(SkillUi.TalentKind.CORE).size(),Math.max((byKind.get(SkillUi.TalentKind.REGULAR).size()+4)/5,byKind.get(SkillUi.TalentKind.MIXED).size()));
        for(int i=0;i<modern;i++){
            var cells=new ArrayList<Cell>();add(cells,byKind.get(SkillUi.TalentKind.CORE),i,1,"Handle_QXList_HX");
            add(cells,byKind.get(SkillUi.TalentKind.REGULAR),i,5,"Handle_QXList_CG");
            var mixed=byKind.get(SkillUi.TalentKind.MIXED);if(i<mixed.size())for(int n=0;n<3;n++)cells.add(new Cell(mixed.get(i),"Handle_QXList_MIX",n,n));
            pages.add(new Page(List.copyOf(cells),true));
        }
        var old=byKind.get(SkillUi.TalentKind.LEGACY);
        for(int i=0;i<(old.size()+9)/10;i++){var cells=new ArrayList<Cell>();add(cells,old,i,10,"Handle_QXList_OLD");pages.add(new Page(List.copyOf(cells),false));}
        return List.copyOf(pages);
    }
    private static void add(List<Cell> cells,List<Group> groups,int page,int capacity,String container){
        for(int i=page*capacity;i<Math.min(groups.size(),(page+1)*capacity);i++)cells.add(new Cell(groups.get(i),container,i-page*capacity,-1));
    }
}
