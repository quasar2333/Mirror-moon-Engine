import io
import json
import tempfile
import unittest
import zipfile
from pathlib import Path
from PIL import Image
from import_jx3_ui import build_pack


class OriginalUiImportTest(unittest.TestCase):
    def test_merging_original_item_and_party_labels_keeps_source_mapping_independent(self):
        self.mapping['originalCharacterStrings']={'fields':{'STR_PROPERTY_INFO':'属性'}}
        self.mapping['originalPartyStrings']={'fields':{'tRaidMenuCheck':{1:'队伍一'}}}
        self.mapping['originalItemMenuStrings']={'fields':{'USE':'使用','EQUIP_VIEW':'装备预览'}}
        output=self.root/'labels.zip';build_pack(self.source,self.mapping,output)
        with zipfile.ZipFile(output) as pack:
            definition=json.loads(pack.read('assets/mirror_moon_engine/ui/jx3_skin.json'))
            provenance=json.loads(pack.read('assets/mirror_moon_engine/ui/jx3_provenance.json'))
            self.assertEqual({'STR_PROPERTY_INFO':'属性','tRaidMenuCheck.1':'队伍一','USE':'使用','EQUIP_VIEW':'装备预览'},definition['originalTexts'])
            self.assertEqual({'STR_PROPERTY_INFO':'属性'},provenance['mapping']['originalCharacterStrings']['fields'])
            self.assertEqual({'STR_PROPERTY_INFO':'属性'},self.mapping['originalCharacterStrings']['fields'])
    def setUp(self):
        self.temporary = tempfile.TemporaryDirectory()
        self.addCleanup(self.temporary.cleanup)
        self.root = Path(self.temporary.name)
        self.source = self.root / "extracted"
        self.source.mkdir()
        image = Image.new("RGBA", (16, 12))
        image.putdata([(x * 15, y * 20, 73, (x + y) * 9) for y in range(12) for x in range(16)])
        image.save(self.source / "测试原图.png")
        image.save(self.source / "测试原图.tga")
        (self.source / "Backpack.ini").write_bytes(b"[frame]\r\nWidth=16\r\n")
        (self.source / "Atlas.UITex").write_bytes(b"UI\x00\x00\xff\x01\x00\x00")
        self.mapping = {"clientVersion": "fixture-only", "sprites": {
            "panel": {"source": "测试原图.png", "rect": [0, 0, 16, 12], "border": [2, 2, 3, 3]}},
            "layouts": ["Backpack.ini", "Atlas.UITex"]}

    def test_png_is_byte_identical_and_layout_is_preserved(self):
        output = self.root / "pack.zip"
        result = build_pack(self.source, self.mapping, output)
        self.assertEqual(1, result["sprites"])
        with zipfile.ZipFile(output) as pack:
            provenance = json.loads(pack.read("assets/mirror_moon_engine/ui/jx3_provenance.json"))
            record = provenance["images"][0]
            texture = "assets/" + record["texture"].replace(":", "/", 1)
            self.assertEqual((self.source / "测试原图.png").read_bytes(), pack.read(texture))
            for original in provenance["originalLayouts"]:
                layout = "assets/mirror_moon_engine/" + original["preservedAt"]
                self.assertEqual((self.source / original["source"]).read_bytes(), pack.read(layout))
            self.assertTrue(record["byteIdentical"])

    def test_original_item_model_points_to_the_imported_complete_icon(self):
        self.mapping['itemIcons']={'traveller_bag':'panel'}
        output=self.root/'bag-model.zip';build_pack(self.source,self.mapping,output)
        with zipfile.ZipFile(output) as pack:
            model=json.loads(pack.read('assets/mirror_moon_engine/models/item/traveller_bag.json'))
            self.assertEqual('minecraft:item/generated',model['parent'])
            texture=model['textures']['layer0'];self.assertTrue(texture.startswith('mirror_moon_engine:'))
            self.assertTrue(texture.split(':')[1].startswith('item/jx3/'))
            self.assertIn('assets/mirror_moon_engine/textures/'+texture.split(':')[1]+'.png',pack.namelist())

    def test_ui_item_alias_preserves_atlas_rectangle_without_overriding_world_models(self):
        self.mapping['sprites']['panel']['rect']=[2,3,8,6]
        self.mapping['sprites']['panel']['border']=[0,0,0,0]
        self.mapping['itemSprites']={'minecraft:apple':'panel'}
        output=self.root/'ui-items.zip';build_pack(self.source,self.mapping,output)
        with zipfile.ZipFile(output) as pack:
            skin=json.loads(pack.read('assets/mirror_moon_engine/ui/jx3_skin.json'))
            self.assertEqual({'minecraft:apple':'panel'},skin['itemSprites'])
            self.assertEqual((2,3,8,6),tuple(skin['sprites']['panel'][k] for k in ['u','v','width','height']))
            self.assertFalse(any(n.startswith('assets/minecraft/') for n in pack.namelist()))
            self.assertFalse(any('/models/' in n for n in pack.namelist()))

    def test_ui_item_alias_rejects_unknown_sprite_and_invalid_registry_id(self):
        for aliases in [{'minecraft:apple':'missing'},{'minecraft:../apple':'panel'},
                        {'minecraft:Apple':'panel'},{'apple':'panel'},None]:
            self.mapping['itemSprites']=aliases
            with self.assertRaises(ValueError):build_pack(self.source,self.mapping,self.root/'bad-ui-items.zip')
            self.assertFalse((self.root/'bad-ui-items.zip').exists())

    def test_original_item_model_rejects_partial_atlas_and_invalid_item_name(self):
        self.mapping['itemIcons']={'traveller_bag':'panel'};self.mapping['sprites']['panel']['rect']=[0,0,8,12]
        with self.assertRaises(ValueError):build_pack(self.source,self.mapping,self.root/'partial-icon.zip')
        self.mapping['sprites']['panel']['rect']=[0,0,16,12];self.mapping['itemIcons']={'../bag':'panel'}
        with self.assertRaises(ValueError):build_pack(self.source,self.mapping,self.root/'bad-model.zip')

    def test_font_schemes_keep_original_bytes_and_distinct_sizes(self):
        raw = b'\x00\x01\x00\x00original-font-fixture'
        (self.source / 'Original.ttf').write_bytes(raw)
        self.mapping['fontSchemes'] = {'0': {'source': 'Original.ttf', 'height': 8},
                                       '10': {'source': 'Original.ttf', 'height': 9,
                                              'vertical': True, 'verticalAdvance': 9, 'columnWidth': 9.5,
                                              'providerSize': 10.125, 'lineHeight': 10.5, 'ascent': 8.0859375, 'baseline': 8.5}}
        output = self.root / 'fonts.zip'
        build_pack(self.source, self.mapping, output)
        with zipfile.ZipFile(output) as pack:
            manifest = json.loads(pack.read('assets/mirror_moon_engine/ui/jx3_skin.json'))
            for scheme, height in [('0', 8), ('10', 9)]:
                font = manifest['fontSchemes'][scheme]
                self.assertEqual(height, font['height'])
                provider = json.loads(pack.read('assets/mirror_moon_engine/font/' + font['face'].split(':')[1] + '.json'))['providers'][0]
                self.assertEqual(10.125 if scheme == '10' else height, provider['size'])
                self.assertEqual([0, 1.5], provider['shift'])
                self.assertEqual(4, provider['oversample'])
                self.assertEqual(raw, pack.read('assets/mirror_moon_engine/font/' + provider['file'].split(':')[1]))
            self.assertNotEqual(manifest['fontSchemes']['0']['face'], manifest['fontSchemes']['10']['face'])
            self.assertFalse(manifest['fontSchemes']['0']['vertical'])
            self.assertTrue(manifest['fontSchemes']['10']['vertical'])
            self.assertEqual(9, manifest['fontSchemes']['10']['verticalAdvance'])
            self.assertEqual(9.5, manifest['fontSchemes']['10']['columnWidth'])
            self.assertEqual(10.5, manifest['fontSchemes']['10']['lineHeight'])
            self.assertEqual(8.5, manifest['fontSchemes']['10']['baseline'])

    def test_tga_conversion_preserves_every_rgba_pixel(self):
        self.mapping["sprites"]["panel"]["source"] = "测试原图.tga"
        output = self.root / "converted.zip"
        build_pack(self.source, self.mapping, output)
        with zipfile.ZipFile(output) as pack:
            provenance = json.loads(pack.read("assets/mirror_moon_engine/ui/jx3_provenance.json"))
            record = provenance["images"][0]
            with Image.open(self.source / "测试原图.tga") as original, Image.open(io.BytesIO(pack.read(
                    "assets/" + record["texture"].replace(":", "/", 1)))) as imported:
                self.assertEqual(original.convert("RGBA").tobytes(), imported.convert("RGBA").tobytes())
            self.assertFalse(record["byteIdentical"])

    def test_invalid_mapping_leaves_no_pack_and_cannot_escape_source(self):
        output = self.root / "invalid.zip"
        self.mapping["sprites"]["panel"]["rect"] = [12, 0, 16, 12]
        with self.assertRaises(ValueError):
            build_pack(self.source, self.mapping, output)
        self.assertFalse(output.exists())
        (self.root / "outside.png").write_bytes((self.source / "测试原图.png").read_bytes())
        self.mapping["sprites"]["panel"] = {"source": "../outside.png"}
        with self.assertRaises(ValueError):
            build_pack(self.source, self.mapping, output)
        self.assertFalse(output.exists())

    def test_dds_conversion_preserves_decoded_colors_and_alpha(self):
        with Image.open(self.source / "测试原图.png") as image:
            image.convert('RGBA').save(self.source / 'original.dds', format='DDS')
        self.mapping['sprites']['panel']['source']='original.dds'
        output=self.root/'dds.zip'
        build_pack(self.source,self.mapping,output)
        with zipfile.ZipFile(output) as pack:
            record=json.loads(pack.read('assets/mirror_moon_engine/ui/jx3_provenance.json'))['images'][0]
            with Image.open(self.source/'original.dds') as original, Image.open(io.BytesIO(pack.read('assets/'+record['texture'].replace(':','/',1)))) as imported:
                self.assertEqual(original.convert('RGBA').tobytes(),imported.convert('RGBA').tobytes())
            self.assertTrue(record['rgbaPixelsPreserved'])

    def test_same_inputs_build_same_pack_and_never_overwrite_existing(self):
        first, second = self.root / "first.zip", self.root / "second.zip"
        one = build_pack(self.source, self.mapping, first)
        two = build_pack(self.source, self.mapping, second)
        self.assertEqual(one["sha256"], two["sha256"])
        before = first.read_bytes()
        with self.assertRaises(FileExistsError):
            build_pack(self.source, self.mapping, first)
        self.assertEqual(before, first.read_bytes())

    def test_animation_keeps_all_frames_and_source_durations(self):
        self.mapping['animations'] = {'ping': {'frames': [
            {'sprite': 'panel', 'durationMillis': 100}, {'sprite': 'panel', 'durationMillis': 250}]}}
        output = self.root / 'animation.zip'
        build_pack(self.source, self.mapping, output)
        with zipfile.ZipFile(output) as pack:
            manifest = json.loads(pack.read('assets/mirror_moon_engine/ui/jx3_skin.json'))
            self.assertEqual(self.mapping['animations'], manifest['animations'])

    def test_animation_rejects_missing_sprites_and_invalid_durations(self):
        for sprite, duration in [('missing', 100), ('panel', 0), ('panel', -1), ('panel', 60001)]:
            with self.subTest(sprite=sprite, duration=duration):
                self.mapping['animations'] = {'ping': {'frames': [{'sprite': sprite, 'durationMillis': duration}]}}
                output = self.root / 'invalid-animation.zip'
                with self.assertRaises(ValueError):
                    build_pack(self.source, self.mapping, output)
                self.assertFalse(output.exists())

    def test_font_keeps_source_bytes_and_uses_minecraft_font_loader_prefix(self):
        font=b'\x00\x01\x00\x00' + b'font metadata fixture'
        (self.source/'Original.ttf').write_bytes(font)
        self.mapping['backpackFontSource']='Original.ttf'
        output=self.root/'font.zip'
        build_pack(self.source,self.mapping,output)
        with zipfile.ZipFile(output) as pack:
            face=json.loads(pack.read('assets/mirror_moon_engine/font/jx3_original_hei.json'))['providers'][0]
            namespace,path=face['file'].split(':',1)
            self.assertEqual([0, 1.5], face['shift'])
            self.assertEqual(4, face['oversample'])
            # TrueTypeGlyphProviderDefinition adds the font/ directory itself.
            self.assertEqual(font,pack.read('assets/'+namespace+'/font/'+path))
            provenance=json.loads(pack.read('assets/mirror_moon_engine/ui/jx3_provenance.json'))
            self.assertTrue(provenance['fonts'][0]['byteIdentical'])

    def test_named_layout_points_to_byte_identical_preserved_original(self):
        self.mapping['layoutSources'] = {'player': 'Backpack.ini'}
        output = self.root / 'named-layout.zip'
        build_pack(self.source, self.mapping, output)
        with zipfile.ZipFile(output) as archive:
            manifest = json.loads(archive.read('assets/mirror_moon_engine/ui/jx3_skin.json'))
            reference = manifest['layouts']['player'].split(':', 1)[1]
            self.assertEqual((self.source / 'Backpack.ini').read_bytes(), archive.read('assets/mirror_moon_engine/' + reference))

    def test_profession_map_preserves_chinese_names_and_requires_real_sprites(self):
        self.mapping['roleSprites']={'少林':'panel','shaolin':'panel'}
        output=self.root/'profession.zip'
        build_pack(self.source,self.mapping,output)
        with zipfile.ZipFile(output) as archive:
            manifest=json.loads(archive.read('assets/mirror_moon_engine/ui/jx3_skin.json'))
            self.assertEqual(self.mapping['roleSprites'],manifest['roleSprites'])
        self.mapping['roleSprites']={'少林':'missing'}
        with self.assertRaises(ValueError):build_pack(self.source,self.mapping,self.root/'missing.zip')
        self.assertFalse((self.root/'missing.zip').exists())

    def test_corrupt_profession_alias_or_non_string_texture_is_rejected(self):
        for roles in ({'少林\n其他':'panel'},{'少林':[]},{' ':'panel'}):
            self.mapping['roleSprites']=roles
            with self.assertRaises(ValueError):build_pack(self.source,self.mapping,self.root/'corrupt.zip')
            self.assertFalse((self.root/'corrupt.zip').exists())


if __name__ == "__main__":
    unittest.main()
