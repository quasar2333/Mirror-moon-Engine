package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3CastBar;
import org.junit.jupiter.api.Test;
import java.nio.charset.Charset;
import static org.junit.jupiter.api.Assertions.*;

class Jx3CastBarTest {
    private static final String HEADER = "ID\tComment\tHandleMod\tTextName\tImageProgress\tHandleGCD\tImageDelay\tHandleDevide\tHandleDevideM\tHandleSpecial\r\n";
    private static final String COMMON = "1\t通用\tHandle_Common\tText_Name\tImage_Progress\tHandle_CommonGCD\tImage_GODelayPro\tHandle_CODivide\tHandle_COM\tHandle_ComSpecial\r\n";
    private static Jx3CastBar read(String rows) { return Jx3CastBar.read((HEADER + rows).getBytes(Charset.forName("GB18030"))); }

    @Test void schoolSelectionUsesTheCastSkillsSchoolAndKeepsUnknownSchoolsGeneric() {
        var source = read(COMMON + "13\t\tHandle_TianCe\tText_ProgressTC\tImage_ProgressTC\tHandle_TCGCD\tImage_TCDelayPro\tHandle_TCDivide\tHandle_TCM\t\r\n");
        assertEquals("Text_ProgressTC", source.forSchool("天策").text());
        assertEquals("Handle_Common", source.forSchool("自定义门派").handle());
        assertEquals("Handle_Common", source.forSchool(null).handle());
    }

    @Test void normalSchoolsDoNotSelectTheSpecialGaiBangOrCangYunTemplates() {
        var source = read(COMMON + "2\t\tHandle_GaiBang\tText_GBName\tImage_GBProgress\t\t\t\t\t\r\n"
                + "16\t\tHandle_GaiBang_Nomal\tText_GBName_N\tImage_GBProgress_N\t\t\t\t\t\r\n"
                + "3\t\tHandle_CangYun_Ground\t\tImage_Bar1\t\t\t\t\t\r\n"
                + "5\t\tHandle_CangYun_Common\tText_ProgressBar\tImage_ProgressBar\t\t\t\t\t\r\n");
        assertEquals("Handle_GaiBang_Nomal", source.forSchool("丐帮").handle());
        assertEquals("Handle_CangYun_Common", source.forSchool("苍云").handle());
        assertEquals(5, source.styles().size());
    }

    @Test void channelFillReversesButTheCombinedLabelStillShowsElapsedAndTotalSeconds() {
        var prepare = Jx3CastBar.progress("龙吟", 15, 80, false);
        var channel = Jx3CastBar.progress("龙吟", 15, 80, true);
        assertEquals(.1875, prepare.percentage());
        assertEquals(.8125, channel.percentage());
        assertEquals("龙吟 (0.75/4.00)", prepare.text());
        assertEquals(prepare.text(), channel.text());
    }

    @Test void lateSnapshotsCannotOverfillOrShowNegativeElapsedTime() {
        assertEquals("治疗 (0.00/1.00)", Jx3CastBar.progress("治疗", -8, 20, false).text());
        assertEquals(1, Jx3CastBar.progress("治疗", 35, 20, false).percentage());
        assertEquals(0, Jx3CastBar.progress("治疗", 35, 20, true).percentage());
        assertThrows(IllegalArgumentException.class, () -> Jx3CastBar.progress("治疗", 0, 0, false));
        assertThrows(IllegalArgumentException.class, () -> Jx3CastBar.progress("治疗", Double.NaN, 20, false));
    }

    @Test void duplicateRowsMissingCommonAndMalformedColumnsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> read(COMMON + COMMON));
        assertThrows(IllegalArgumentException.class, () -> read("0\t\t\t\t\t\t\t\t\t\r\n"));
        assertThrows(IllegalArgumentException.class, () -> read(COMMON + "13\tHandle_TianCe\r\n"));
    }
}
