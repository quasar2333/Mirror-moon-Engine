package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.HudLayout;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillCodec;
import java.nio.charset.Charset;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class Jx3BackpackLayoutTest {
    private static byte[] layout(String extra) {
        return ("[BigBagPanel]\nWidth=410\n; 原游戏注释\n[Handle_Bag_Compact]\nLeft=63\n[Box]\nWidth=40\n"
                + "[Edit_Search]\nWidth=118\n[Btn_CU]\n[Btn_Split]\n[Btn_Stack]\n" + extra)
                .getBytes(Charset.forName("GB18030"));
    }

    @Test void readsOriginalEncodingAndRepeatedSectionWithoutExecutingScripts() {
        var value = Jx3BackpackLayout.read(layout("[BigBagPanel]\nHeight=410\nOnClick=SomeEngineCall()\n"));
        assertEquals(410, value.number("BigBagPanel", "Width", 0));
        assertEquals(410, value.number("BigBagPanel", "Height", 0));
        assertEquals(63, value.number("Handle_Bag_Compact", "Left", 0));
        assertEquals(27, value.number("NotPresent", "Left", 27));
    }

    @Test void rejectsMissingLayoutAndInvalidCoordinates() {
        assertThrows(IllegalArgumentException.class, () -> Jx3BackpackLayout.read(new byte[0]));
        var value = Jx3BackpackLayout.read(layout("[BigBagPanel]\nLeft=-2147483648\n"));
        assertThrows(IllegalArgumentException.class, () -> value.number("BigBagPanel", "Left", 0));
        assertThrows(IllegalArgumentException.class, () -> Jx3BackpackLayout.read(new byte[4 * 1024 * 1024 + 1]));
    }

    @Test void oldSavedLayoutsGetDefaultsAndNewBackpackPositionSurvivesSave() {
        var old = SkillCodec.GSON.fromJson("{\"theme\":\"JADE\"}", HudLayout.class);
        old.validate();
        assertEquals(.75, old.backpackX);
        assertEquals(.1, old.characterX);
        old.backpackX=.22; old.backpackY=.67;
        old.characterX=.31; old.characterY=.62;
        var restored = SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(old), HudLayout.class);
        restored.validate();
        assertEquals(.22, restored.backpackX);
        assertEquals(.67, restored.backpackY);
        assertEquals(.31, restored.characterX);
        assertEquals(.62, restored.characterY);
        restored.backpackX=Double.NaN;
        assertThrows(IllegalArgumentException.class, restored::validate);
        restored.reset();
        assertDoesNotThrow(restored::validate);
        assertEquals(.75, restored.backpackX);
        restored.characterY=Double.POSITIVE_INFINITY;
        assertThrows(IllegalArgumentException.class, restored::validate);
    }
}
