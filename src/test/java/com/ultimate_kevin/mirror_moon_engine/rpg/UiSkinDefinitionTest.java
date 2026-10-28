package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.UiSkinDefinition;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class UiSkinDefinitionTest {
    @Test void fontBordersRetainLegacyDefaultsAndRejectMissingOrUnsafeProviders(){
        var codec=com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillCodec.GSON;
        var font=codec.fromJson("{\"face\":\"mirror_moon_engine:original\",\"height\":7.5}",UiSkinDefinition.OriginalFont.class);
        var definition=skin();definition.fontSchemes.put("7",font);
        assertEquals(0,font.borderSize);assertNull(font.borderFace);assertDoesNotThrow(definition::validate);
        font.borderSize=2;assertThrows(IllegalArgumentException.class,definition::validate);
        font.borderFace="mirror_moon_engine:original_border2";assertDoesNotThrow(definition::validate);
        font.borderSize=5;assertThrows(IllegalArgumentException.class,definition::validate);font.borderSize=2;
        font.borderFace="mirror_moon_engine:../border";assertThrows(IllegalArgumentException.class,definition::validate);
    }
    @Test void originalVerticalFontMetadataSurvivesLoadingAndLegacyDefinitionsStayHorizontal(){
        var codec=com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillCodec.GSON;
        var old=codec.fromJson("{\"face\":\"mirror_moon_engine:legacy\",\"height\":7.5}",UiSkinDefinition.OriginalFont.class);
        assertFalse(old.vertical);assertEquals(0,old.verticalAdvance);
        var font=codec.fromJson("{\"face\":\"mirror_moon_engine:original\",\"height\":7.5,\"vertical\":true,\"verticalAdvance\":7.5,\"columnWidth\":8,\"lineHeight\":8.5,\"ascent\":6.73828125,\"baseline\":7}",UiSkinDefinition.OriginalFont.class);
        var definition=skin();definition.fontSchemes.put("42",font);assertDoesNotThrow(definition::validate);
        assertTrue(font.vertical);assertEquals(8,font.columnWidth);
        assertEquals(8.5,font.lineHeight);assertEquals(7,font.baseline);
        font.baseline=Float.NaN;assertThrows(IllegalArgumentException.class,definition::validate);font.baseline=7;
        font.columnWidth=Float.NaN;assertThrows(IllegalArgumentException.class,definition::validate);
    }
    @Test void originalDialogCaptionsFitWithinABoundedCombinedTable(){
        var definition=skin();
        for(int index=0;index<1024;index++)definition.originalTexts.put("STR_DIALOG_"+index,"原文");
        assertDoesNotThrow(definition::validate);
        definition.originalTexts.put("STR_OVER_LIMIT","原文");
        assertThrows(IllegalArgumentException.class,definition::validate);
    }
    @Test void originalLuaArrayTextKeysRetainCaseAndBoundedNumericIndices(){
        var definition=skin();definition.originalTexts.put("tRaidMenuCheck.1","队伍一");definition.originalTexts.put("STR_ACCEPT","接受");
        assertDoesNotThrow(definition::validate);
        for(String key:java.util.List.of("tRaidMenuCheck.0","tRaidMenuCheck.-1","tRaidMenuCheck.1000","tRaidMenuCheck..1","../STR_ACCEPT","bad/key")){
            definition.originalTexts.put(key,"无效");assertThrows(IllegalArgumentException.class,definition::validate,key);definition.originalTexts.remove(key);
        }
    }
    @Test void actualEmbeddedSkinPassesRuntimeValidationWithOriginalTeamDialogAndStrings()throws Exception{
        try(var stream=getClass().getResourceAsStream("/assets/mirror_moon_engine/ui/jx3_skin.json")){
            assertNotNull(stream,"Production UI was not embedded on the test classpath");
            var definition=com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillCodec.GSON.fromJson(new java.io.InputStreamReader(stream,java.nio.charset.StandardCharsets.UTF_8),UiSkinDefinition.class);
            assertDoesNotThrow(definition::validate);assertEquals("队伍五",definition.originalTexts.get("tRaidMenuCheck.5"));assertTrue(definition.layouts.containsKey("message_box"));assertTrue(definition.sprites.containsKey("popup/image_child"));
            assertTrue(definition.originalTexts.size()>256);assertEquals("普通标记",definition.originalTexts.get("STR_NORMALMARK"));assertTrue(definition.layouts.containsKey("map_flag_editor"));
        }
    }
    @Test void itemAliasesAreOptionalAndRequireExactSafeIdsAndExistingSprites() {
        var definition=skin();definition.validate();
        definition.itemSprites.put("minecraft:apple","panel");definition.validate();
        definition.itemSprites.put("minecraft:Apple","panel");
        assertThrows(IllegalArgumentException.class,definition::validate);
        definition.itemSprites.remove("minecraft:Apple");definition.itemSprites.put("minecraft:../apple","panel");
        assertThrows(IllegalArgumentException.class,definition::validate);
        definition.itemSprites.remove("minecraft:../apple");definition.itemSprites.put("minecraft:apple","missing");
        assertThrows(IllegalArgumentException.class,definition::validate);
        definition.itemSprites=null;assertThrows(IllegalArgumentException.class,definition::validate);
    }
    @Test void runtimeDefaultsRequireAPreservedLuaAndVerifiedAnchorAndColorBounds() {
        var definition=skin();var value=new UiSkinDefinition.RuntimeDefault();
        value.source="mirror_moon_engine:ui/source_layouts/"+"a".repeat(64)+".lua";
        value.width=376;value.height=140;value.self="BOTTOMLEFT";value.relative="BOTTOMLEFT";value.x=5;value.y=-150;
        value.background=new int[]{0,0,0,140};definition.runtimeDefaults.put("chat",value);definition.validate();
        value.background[3]=256;assertThrows(IllegalArgumentException.class,definition::validate);
        value.background[3]=140;value.self="UNVERIFIED";assertThrows(IllegalArgumentException.class,definition::validate);
        value.self="BOTTOMLEFT";value.source="mirror_moon_engine:ui/../outside.lua";assertThrows(IllegalArgumentException.class,definition::validate);
    }
    @Test void optionalOriginalParticleReferencesUseHashedFilesAndSafeOriginalMaterialNames() {
        var value = skin();
        value.particles.put("target/brackets", "mirror_moon_engine:ui/source_layouts/" + "a".repeat(64) + ".pss");
        value.materialDefinitions.put("data/材质/原定义.jsondef", "mirror_moon_engine:ui/source_layouts/" + "b".repeat(64) + ".jsondef");
        value.validate();
        value.particles.put("bad", "mirror_moon_engine:ui/../outside.pss");
        assertThrows(IllegalArgumentException.class, value::validate);
        value.particles.remove("bad");
        value.materialDefinitions.put("../outside.jsondef", "mirror_moon_engine:ui/source_layouts/" + "b".repeat(64) + ".jsondef");
        assertThrows(IllegalArgumentException.class, value::validate);
    }
    @Test void originalMaterialPathAliasesCannotCollideAfterCaseNormalization() {
        var value = skin();
        value.materialDefinitions.put("data/原定义.jsondef", "mirror_moon_engine:ui/source_layouts/" + "a".repeat(64) + ".jsondef");
        value.materialDefinitions.put("DATA/原定义.jsondef", "mirror_moon_engine:ui/source_layouts/" + "b".repeat(64) + ".jsondef");
        assertThrows(IllegalArgumentException.class, value::validate);
    }
    private static UiSkinDefinition skin() {
        var definition = new UiSkinDefinition();
        definition.clientVersion = "test-fixture";
        var sprite = new UiSkinDefinition.Sprite();
        sprite.texture = "mirror_moon_engine:textures/gui/jx3/atlas.png";
        sprite.textureWidth = 128;
        sprite.textureHeight = 64;
        sprite.u = 16;
        sprite.v = 8;
        sprite.width = 40;
        sprite.height = 24;
        sprite.left = 7;
        sprite.right = 5;
        sprite.top = 4;
        sprite.bottom = 4;
        definition.sprites.put("panel", sprite);
        return definition;
    }

    @Test void keepsOriginalBorderWidthsWhenControlExpands() {
        var definition = skin();
        definition.validate();
        var sprite = definition.sprites.get("panel");
        assertArrayEquals(new int[]{0, 7, 195, 200}, sprite.horizontal(200));
        assertArrayEquals(new int[]{0, 4, 96, 100}, sprite.vertical(100));
    }

    @Test void tinyControlsKeepBordersInsideDestinationAndDoNotInvert() {
        var sprite = skin().sprites.get("panel");
        assertArrayEquals(new int[]{0, 3, 3, 6}, sprite.horizontal(6));
        assertArrayEquals(new int[]{0, 0, 0, 0}, sprite.vertical(0));
        assertThrows(IllegalArgumentException.class, () -> sprite.horizontal(-1));
    }

    @Test void rejectsWrongAtlasSizeOutOfBoundsAndOverflow() {
        var definition = skin();
        var sprite = definition.sprites.get("panel");
        sprite.u = 120;
        assertThrows(IllegalArgumentException.class, definition::validate);
        sprite.u = Integer.MAX_VALUE;
        assertThrows(IllegalArgumentException.class, definition::validate);
        sprite.u = 16;
        sprite.textureHeight = 8193;
        assertThrows(IllegalArgumentException.class, definition::validate);
    }

    @Test void rejectsInvalidPathsEmptyManifestAndBordersWithoutCenter() {
        var definition = skin();
        var sprite = definition.sprites.get("panel");
        sprite.texture = "mirror_moon_engine:textures/../outside.png";
        assertThrows(IllegalArgumentException.class, definition::validate);
        sprite.texture = "mirror_moon_engine:textures/gui/jx3/atlas.png";
        sprite.left = 35;
        assertThrows(IllegalArgumentException.class, definition::validate);
        definition.sprites.clear();
        assertThrows(IllegalArgumentException.class, definition::validate);
    }

    @Test void namedLayoutsAndFontsCannotEscapeThePack() {
        var definition=skin();
        definition.layouts.put("player","mirror_moon_engine:ui/source_layouts/"+"a".repeat(64)+".ini");
        definition.validate();
        definition.layouts.put("target","mirror_moon_engine:ui/../outside.ini");
        assertThrows(IllegalArgumentException.class,definition::validate);
        definition.layouts.remove("target");
        definition.backpackFont="mirror_moon_engine:../outside";
        assertThrows(IllegalArgumentException.class,definition::validate);
    }
    @Test void originalMeshesAreOptionalAndCanOnlyReferencePreservedMeshFiles() {
        var definition=skin();definition.validate();
        definition.meshes.put("selection/arrow","mirror_moon_engine:ui/source_layouts/"+"a".repeat(64)+".mesh");
        definition.validate();
        definition.meshes.put("selection/arrow","mirror_moon_engine:ui/../outside.mesh");
        assertThrows(IllegalArgumentException.class,definition::validate);
    }
    @Test void keepsPunctuationInOriginalSectionNamesWithoutChangingResourcePaths() {
        var definition=skin();definition.sprites.put("skills/image_changemiji_0!",definition.sprites.get("panel"));
        assertDoesNotThrow(definition::validate);
    }
    @Test void professionUsesExactOriginalNamesOrExplicitAliasesWithoutFabricatingCustomRoles() {
        var definition=skin();definition.roleSprites.put("江湖","panel");definition.roleSprites.put("jianghu","panel");
        definition.validate();
        assertEquals("panel",definition.roleSprite("江湖","SWORD"));
        assertEquals("panel",definition.roleSprite("实际职业","JIANGHU"));
        assertNull(definition.roleSprite("实际职业","SWORD"));
        assertNull(definition.roleSprite(null,null));
        definition.sprites.put("role/custom",definition.sprites.get("panel"));
        assertEquals("role/custom",definition.roleSprite("江湖","CUSTOM"));
    }
    @Test void missingProfessionTexturesOrCorruptAliasesAreRejected() {
        var definition=skin();definition.roleSprites.put("少林","role/missing");
        assertThrows(IllegalArgumentException.class,definition::validate);
        definition.roleSprites.clear();definition.roleSprites.put("少林\n其他","panel");
        assertThrows(IllegalArgumentException.class,definition::validate);
        definition.roleSprites=null;assertThrows(IllegalArgumentException.class,definition::validate);
    }
}
