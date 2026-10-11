package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class SkillDeletionTest {
    @TempDir Path root;
    private SkillDefinition skill(String id){var s=new SkillDefinition();s.id="test:"+id;s.name="穿云";return s;}
    @Test void deletionSurvivesFreshLibraryAndRejectsStaleWrites()throws Exception{
        var library=new SkillLibrary(root.resolve("skills"));library.load();var s=skill("old");var other=skill("new");
        int original=library.publish(s,0);library.publish(other,0);
        assertThrows(IllegalArgumentException.class,()->library.delete(s.id,original-1));assertNotNull(library.get(s.id));
        int removed=library.delete(s.id,original);assertNull(library.get(s.id));assertNotNull(library.get(other.id));
        var fresh=new SkillLibrary(root.resolve("skills"));fresh.load();assertNull(fresh.get(s.id));assertEquals(removed,fresh.revision(s.id));
        assertNotNull(fresh.get(other.id));assertThrows(IllegalArgumentException.class,()->fresh.publish(s,original));
        try(var backups=Files.walk(root.resolve("skill_backups"))){var file=backups.filter(p->p.toString().endsWith(".json")).findFirst().orElseThrow();assertEquals(SkillCodec.encode(s),Files.readString(file));}
        int republished=fresh.publish(s,removed);assertTrue(republished>removed);
        var restored=new SkillLibrary(root.resolve("skills"));restored.load();assertNotNull(restored.get(s.id));assertFalse(restored.deletedRevisions().containsKey(s.id));
    }
    @Test void failedBackupPreservesActiveSkillAndFile()throws Exception{
        var library=new SkillLibrary(root.resolve("skills"));library.load();var s=skill("backup_failure");int revision=library.publish(s,0);
        Files.writeString(root.resolve("skill_backups"),"blocked");
        assertThrows(java.io.IOException.class,()->library.delete(s.id,revision));
        assertNotNull(library.get(s.id));assertEquals(revision,library.revision(s.id));
        var fresh=new SkillLibrary(root.resolve("skills"));fresh.load();assertNotNull(fresh.get(s.id));
    }
    @Test void failedDeletionRecordPreservesActiveSkill()throws Exception{
        var library=new SkillLibrary(root.resolve("skills"));library.load();var s=skill("manifest_failure");int revision=library.publish(s,0);
        Files.createDirectory(root.resolve("deleted_skills.json"));
        assertThrows(java.io.IOException.class,()->library.delete(s.id,revision));assertNotNull(library.get(s.id));assertEquals(revision,library.revision(s.id));
        assertTrue(Files.isRegularFile(root.resolve("skills/test/manifest_failure.json")));
    }
    @Test void bindingsAreRemovedForOfflineCharactersWithoutLosingOtherProgress(){
        var progress=new PlayerProgress();var rules=new RpgRules();String deleted="test:old";
        for(int i=0;i<2;i++){
            var c=progress.character(UUID.randomUUID(),rules);c.loadout.set(0,deleted);c.loadout.set(1,"test:keep");
            c.talents.put("old",deleted);c.talents.put("keep","test:keep");c.talentPlans.put(2,new HashMap<>(c.talents));
            c.clock=new SkillClock.Snapshot(Map.of(deleted,List.of(80L),"test:keep",List.of(90L)),30,40);
            c.resources.put("mana",7d);c.skillRanks.put(deleted,3);c.mastery.put(deleted,17);
            progress.removeSkillBindings(deleted);
            assertEquals("",c.loadout.get(0));assertEquals("test:keep",c.loadout.get(1));assertFalse(c.talents.containsValue(deleted));assertFalse(c.talentPlans.get(2).containsValue(deleted));
            assertFalse(c.clock.recovery().containsKey(deleted));assertEquals(List.of(90L),c.clock.recovery().get("test:keep"));assertEquals(30,c.clock.normalReady());assertEquals(40,c.clock.movementReady());
            assertEquals(7,c.resources.get("mana"));assertEquals(3,c.skillRanks.get(deleted));assertEquals(17,c.mastery.get(deleted));
        }
    }
}
