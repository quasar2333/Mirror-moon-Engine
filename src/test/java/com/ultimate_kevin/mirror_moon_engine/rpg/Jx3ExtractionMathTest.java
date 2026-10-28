package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import java.util.List;
import org.junit.jupiter.api.Test;
import static com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3EquipmentSlot.*;
import static org.junit.jupiter.api.Assertions.*;

class Jx3ExtractionMathTest {
    private Jx3ExtractionMath math() throws Exception { return new Jx3ExtractionMath(Jx3RefiningRules.bundled()); }
    private Jx3RefiningRules.Progress progress(int level, int quality) { return new Jx3RefiningRules.Progress(level, quality); }
    private Jx3ExtractionMath.Material material(int id, int count) { return new Jx3ExtractionMath.Material(5,id,count); }

    @Test void firstWeaponLevelUsesOriginalReturnValueFeeAndCanonicalBoundMaterials() throws Exception {
        var q=math().quote(MELEE_WEAPON,progress(1,43900),false);
        assertEquals(27.716853417358006,q.value(),1e-12);
        assertEquals(2078,q.copper());
        assertEquals(List.of(material(24442,2),material(24443,1),material(24444,1)),q.materials());
    }

    @Test void savedOldSeasonProgressRemainsExtractableEvenWhenCurrentRefiningTreatsItAsZero() throws Exception {
        var p=progress(3,22000);
        assertEquals(0,Jx3RefiningRules.bundled().effectiveLevel(CHEST,p));
        var q=math().quote(CHEST,p,false);
        assertEquals(316.51737447603443,q.value(),1e-11);
        assertEquals(23738,q.copper());
        assertEquals(List.of(material(24442,1),material(24444,1),material(24445,1),material(24446,1)),q.materials());
    }

    @Test void orangeProgressUsesTheOriginalOrangeQualityAndCapsOnlyTheFee() throws Exception {
        var seventh=math().quote(MELEE_WEAPON,progress(7,43900),false);
        var eighth=math().quote(MELEE_WEAPON,progress(8,43900),false);
        assertEquals(16152.309468726697,seventh.value(),1e-9);
        assertEquals(1211423,seventh.copper());
        assertEquals(48406.11987887147,eighth.value(),1e-9);
        assertEquals(2617500,eighth.copper());
        assertEquals(List.of(material(24443,1),material(24447,2),material(24448,2),material(24449,3)),eighth.materials());
        assertEquals(eighth,math().quote(BIG_SWORD,progress(8,43900),false));
    }

    @Test void originalReturnConversionUsesOrderedCeilingRowsAndMergesRepeatedLevels() throws Exception {
        var math=math();
        assertEquals(List.of(material(24442,2),material(24443,2),material(24445,3)),math.materials(190));
        // Source row4370 follows row4550; the native map orders keys independently of file order.
        assertEquals(List.of(material(24445,1),material(24446,3),material(24447,2),material(24448,1)),math.materials(4370));
        assertEquals(List.of(material(24445,3),material(24446,1),material(24447,2),material(24448,1)),math.materials(4371));
        assertEquals(List.of(material(6413,2)),math.materials(0));
        assertEquals(List.of(material(6413,2)),math.materials(1));
        assertEquals(List.of(material(6413,1),material(24442,1)),math.materials(2));
    }

    @Test void extractionKeepsItsOriginalTwoPieceCurveSeparateFromRefiningChance() {
        assertEquals(.4870682949886105,Jx3ExtractionMath.qualityCoefficient(43900,4),1e-15);
        assertNotEquals(Jx3RefiningMath.qualityCoefficient(43900,4),Jx3ExtractionMath.qualityCoefficient(43900,4));
    }

    @Test void anEligibleDiscountCanProduceTheOriginalDamagedFiveElementStone() throws Exception {
        var q=math().quote(AMULET,progress(1,100),true);
        assertTrue(q.discounted());
        // The native conversion truncates the returned value before the ceiling lookup.
        assertTrue(q.value()>1&&q.value()<2);
        assertEquals(List.of(material(6413,2)),q.materials());
    }

    @Test void anEmptyInvalidOrAmmunitionSlotCannotBeExtracted() throws Exception {
        var math=math();
        assertThrows(IllegalArgumentException.class,()->math.quote(MELEE_WEAPON,progress(0,43900),false));
        assertThrows(IllegalArgumentException.class,()->math.quote(MELEE_WEAPON,progress(1,0),false));
        assertThrows(IllegalArgumentException.class,()->math.quote(CHEST,progress(7,43900),false));
        assertThrows(IllegalArgumentException.class,()->math.quote(ARROW,progress(1,43900),false));
    }
}
