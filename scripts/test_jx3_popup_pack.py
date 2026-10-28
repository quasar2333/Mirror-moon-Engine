"""Validate the real incremental menu pack without changing its original assets."""
import io
import hashlib
import json
import os
from pathlib import Path
import unittest
import zipfile
from PIL import Image
from import_jx3_ui import png_bytes
from map_jx3_backpack import mapping
from map_jx3_fonts import font_schemes

ROOT = Path(os.environ['JX3_MATERIAL_RESOURCES']) if os.environ.get('JX3_MATERIAL_RESOURCES') else None
BASE = Path(os.environ['JX3_POPUP_BASE_PACK']) if os.environ.get('JX3_POPUP_BASE_PACK') else None
PACK = Path(os.environ['JX3_POPUP_EXTENDED_PACK']) if os.environ.get('JX3_POPUP_EXTENDED_PACK') else None
SKIN = 'assets/mirror_moon_engine/ui/jx3_skin.json'
PROVENANCE = 'assets/mirror_moon_engine/ui/jx3_provenance.json'

@unittest.skipUnless(ROOT and BASE and PACK, 'Original source and both verified pack paths required')
class OriginalPopupPackTests(unittest.TestCase):
    def test_every_resolvable_popup_sprite_is_present_and_missing_selection_stays_explicit(self):
        expected = mapping(ROOT, 'UI/Config/Default/PopupMenuPanel/PopupMenuPanel.ini', '1.5.0.9976', 'popup')
        with zipfile.ZipFile(PACK) as archive:
            skin = json.loads(archive.read(SKIN))
            provenance = json.loads(archive.read(PROVENANCE))
            self.assertTrue(set(expected['sprites']).issubset(skin['sprites']))
            self.assertEqual(expected['unresolvedOptionalReferences'], provenance['popupSourceCoverage']['unresolved'])
            self.assertNotIn('popup/image_select', skin['sprites'])

    def test_previous_assets_fonts_animations_and_sprite_rectangles_are_unchanged(self):
        with zipfile.ZipFile(BASE) as before, zipfile.ZipFile(PACK) as after:
            for name in before.namelist():
                if name.startswith('assets/mirror_moon_engine/font/') and name.endswith('.json'):
                    a, b = json.loads(before.read(name)), json.loads(after.read(name))
                    if a != b:
                        for provider in a['providers']:
                            if provider['type'] == 'ttf':
                                target = next(p for p in b['providers'] if p['type'] == 'ttf')
                                provider['size'] = target['size']
                        self.assertEqual(a, b)
                elif name not in {SKIN, PROVENANCE}:
                    self.assertEqual(before.read(name), after.read(name), name)
            a, b = json.loads(before.read(SKIN)), json.loads(after.read(SKIN))
            for name, value in a.items():
                if name == 'fontSchemes':
                    self.assertEqual(set(value), set(b[name]))
                    expected = font_schemes(ROOT)
                    metrics = {'verticalAdvance', 'columnWidth', 'lineHeight', 'ascent', 'baseline'}
                    for scheme, fields in value.items():
                        for field, previous in fields.items():
                            if field not in metrics | {'face', 'height'}:
                                self.assertEqual(previous, b[name][scheme][field])
                        for field in metrics | {'height'}:
                            self.assertEqual(expected[scheme][field], b[name][scheme][field])
                        source = expected[scheme]
                        digest = hashlib.sha256((ROOT/source['source']).read_bytes()).hexdigest()
                        face = 'mirror_moon_engine:jx3_' + digest[:16] + '_' + str(source['height']).replace('.', '_')
                        self.assertEqual(face, b[name][scheme]['face'])
                        self.assertLessEqual(set(b[name][scheme]), set(fields) | {'vertical'} | metrics)
                elif name != 'sprites':
                    self.assertEqual(value, b[name], name)
            for name, value in a['sprites'].items():
                self.assertEqual(value, b['sprites'][name], name)

    def test_fontid_corrections_reuse_providers_without_changing_any_original_font_or_art(self):
        expected = font_schemes(ROOT)
        with zipfile.ZipFile(BASE) as before, zipfile.ZipFile(PACK) as after:
            self.assertEqual(before.namelist(), after.namelist())
            changed = [name for name in before.namelist() if before.read(name) != after.read(name)]
            self.assertEqual([SKIN], changed)
            previous = json.loads(before.read(SKIN))['fontSchemes']
            current = json.loads(after.read(SKIN))['fontSchemes']
            self.assertEqual(58, sum(previous[key] != value for key, value in current.items()))
            for name, font in current.items():
                provider = json.loads(after.read('assets/mirror_moon_engine/font/' + font['face'].split(':')[1] + '.json'))
                self.assertEqual(expected[name]['providerSize'], provider['providers'][0]['size'])

    def test_default_icon_and_multi_check_keep_original_atlas_pixels(self):
        expected = mapping(ROOT, 'UI/Config/Default/PopupMenuPanel/PopupMenuPanel.ini', '1.5.0.9976', 'popup')
        with zipfile.ZipFile(PACK) as archive:
            skin = json.loads(archive.read(SKIN))
            for name in ['popup/image_icon', 'popup/image_mcheck']:
                source = expected['sprites'][name]
                _, png, width, height, _ = png_bytes(ROOT / source['source'])
                sprite = skin['sprites'][name]
                namespace, path = sprite['texture'].split(':', 1)
                with Image.open(io.BytesIO(png)) as original, Image.open(io.BytesIO(archive.read('assets/' + namespace + '/' + path))) as imported:
                    self.assertEqual(original.convert('RGBA').tobytes(), imported.convert('RGBA').tobytes())
                self.assertEqual(source['rect'], [sprite[key] for key in ['u', 'v', 'width', 'height']])
                self.assertEqual((width, height), (sprite['textureWidth'], sprite['textureHeight']))

if __name__ == '__main__':
    unittest.main()
