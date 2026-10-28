package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class Jx3MartialCatalogTest {
    @Test void oldDefinitionsKeepTheirGameplayAndRemainInJianghu() {
        var skill=SkillCodec.GSON.fromJson("{\"name\":\"旧招式\",\"category\":\"枪法\",\"cooldownTicks\":91}",SkillDefinition.class);
        var catalog=new Jx3MartialCatalog();
        assertTrue(catalog.belongs(skill,new Jx3MartialCatalog.Page(0,false),0));
        assertEquals(91,skill.cooldownTicks);assertEquals("枪法",catalog.group(skill));
        assertEquals(0,skill.ui.iconId);
    }
    @Test void schoolHeartStyleAndMonsterContentsStaySeparateFromTalents() {
        var school=new SkillDefinition();school.ui.schoolId=1;school.ui.mountKungfuId=10026;
        var style=new SkillDefinition();style.ui.schoolId=999;style.growth.talentGroup="alternative";
        var monster=new SkillDefinition();monster.ui.page=SkillUi.Page.MONSTER;monster.ui.mountKungfuId=77;
        var catalog=new Jx3MartialCatalog();
        var all=List.of(school,style,monster);
        assertEquals(List.of(new Jx3MartialCatalog.Page(0,false),new Jx3MartialCatalog.Page(1,false),new Jx3MartialCatalog.Page(999,false),new Jx3MartialCatalog.Page(0,true)),catalog.pages(all));
        assertFalse(catalog.belongs(style,new Jx3MartialCatalog.Page(0,true),0));
        assertTrue(catalog.belongs(monster,new Jx3MartialCatalog.Page(0,true),77));
        assertFalse(catalog.belongs(monster,new Jx3MartialCatalog.Page(0,true),78));
        assertFalse(catalog.belongs(school,new Jx3MartialCatalog.Page(1,false),10062));
        assertEquals(List.of(10026),catalog.heartIds(all,new Jx3MartialCatalog.Page(1,false)));
    }
    @Test void malformedPresentationIsRejectedWithoutChangingTheSkillFormat() {
        var skill=new SkillDefinition();assertTrue(SkillCodec.validate(skill).isEmpty());
        skill.ui.section=2;assertFalse(SkillCodec.validate(skill).isEmpty());
        skill.ui=new SkillUi();skill.ui.page=null;assertFalse(SkillCodec.validate(skill).isEmpty());
        skill.ui=null;assertFalse(SkillCodec.validate(skill).isEmpty());
        assertEquals(1,skill.format);
    }
    @Test void backgroundReferencesMustExistInThePackAndCannotBorrowMissingArt() {
        var catalog=new Jx3MartialCatalog();catalog.schools.put("0","江湖");
        var heart=new Jx3MartialCatalog.Heart();heart.name="江湖";heart.alpha=120;
        heart.backgrounds=List.of("missing","","","","");catalog.hearts.put("0",heart);
        assertThrows(IllegalArgumentException.class,()->catalog.validate(Map.of()));
        heart.backgrounds=List.of("","","","","");assertDoesNotThrow(()->catalog.validate(Map.of()));
    }
}
