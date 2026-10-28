package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class Jx3TalentLayoutTest {
    private static List<SkillDefinition> group(String id,SkillUi.TalentKind kind){var s=new SkillDefinition();s.id="test:"+id;s.ui.talentKind=kind;s.growth.talentGroup=id;return List.of(s);}
    @Test void nativePageHasOneCoreFiveRegularAndThreeSharedPoolSlots(){var groups=new ArrayList<List<SkillDefinition>>();groups.add(group("core",SkillUi.TalentKind.CORE));for(int i=0;i<5;i++)groups.add(group("regular"+i,SkillUi.TalentKind.REGULAR));groups.add(group("mixed",SkillUi.TalentKind.MIXED));var pages=Jx3TalentLayout.pages(groups);assertEquals(1,pages.size());assertEquals(9,pages.get(0).cells().size());assertEquals(List.of(0,1,2),pages.get(0).cells().stream().filter(c->c.mixedIndex()>=0).map(Jx3TalentLayout.Cell::mixedIndex).toList());}
    @Test void allExtraCoreRegularMixedAndLegacyGroupsRemainReachable(){var groups=new ArrayList<List<SkillDefinition>>();for(var kind:SkillUi.TalentKind.values())for(int i=0;i<23;i++)groups.add(group(kind.name().toLowerCase()+i,kind));var pages=Jx3TalentLayout.pages(groups);var visible=new HashSet<String>();pages.forEach(p->p.cells().forEach(c->visible.add(c.group().key())));assertEquals(92,visible.size());assertEquals(26,pages.size());assertTrue(pages.stream().anyMatch(p->!p.modern()));}
}
