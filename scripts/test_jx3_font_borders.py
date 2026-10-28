"""Compare every outline scheme against source and preserve all original asset bytes."""
import hashlib
import json
import os
from pathlib import Path
import unittest
import zipfile
from jx3_ui_formats import read_layout
from map_jx3_fonts import font_colors

ROOT = Path(os.environ['JX3_MATERIAL_RESOURCES']) if os.environ.get('JX3_MATERIAL_RESOURCES') else None
BASE, PACK = os.environ.get('JX3_BORDER_BASE_PACK'), os.environ.get('JX3_BORDER_PACK')


@unittest.skipUnless(ROOT and BASE and PACK, 'Original source and both outline archives required')
class OriginalFontBorderTests(unittest.TestCase):
    def test_all_original_outline_sizes_colors_and_body_metrics_are_preserved(self):
        styles, colors = read_layout(ROOT/'UI/Scheme/Elem/font.ini'), font_colors(ROOT)
        expected = {n for n, f in styles.items() if n.isdecimal() and int(f.get('BorderSize', '0')) > 0}
        self.assertEqual(83, len(expected))
        with zipfile.ZipFile(BASE) as before, zipfile.ZipFile(PACK) as after:
            path = 'assets/mirror_moon_engine/ui/jx3_skin.json'
            old, new = json.loads(before.read(path)), json.loads(after.read(path))
            self.assertEqual(expected, {n for n, f in new['fontSchemes'].items() if f.get('borderSize', 0) > 0})
            for n, previous in old['fontSchemes'].items():
                value = dict(new['fontSchemes'][n])
                if n in expected:
                    self.assertEqual(int(styles[n]['BorderSize']), value.pop('borderSize'))
                    self.assertEqual(colors[styles[n]['BorderColor'].casefold()], value.pop('borderColor'))
                    self.assertTrue(value.pop('borderFace').endswith('_border'+styles[n]['BorderSize']))
                self.assertEqual(previous, value, n)

    def test_outline_providers_share_original_ttf_size_oversampling_and_verified_bytes(self):
        with zipfile.ZipFile(PACK) as archive:
            definition = json.loads(archive.read('assets/mirror_moon_engine/ui/jx3_skin.json'))
            faces = json.loads(archive.read('assets/mirror_moon_engine/ui/jx3_native_fonts.json'))['faces']
            for scheme in definition['fontSchemes'].values():
                if not scheme.get('borderSize'):
                    continue
                def provider(face):
                    return json.loads(archive.read('assets/mirror_moon_engine/font/'+face.split(':')[1]+'.json'))['providers'][0]
                body, outline = provider(scheme['face']), provider(scheme['borderFace'])
                alias = outline.pop('file')
                self.assertEqual({k:v for k,v in body.items() if k != 'file'}, outline)
                descriptor = faces[alias]
                self.assertEqual(body['file'], descriptor['source'])
                self.assertEqual(scheme['borderSize'], descriptor['border'])
                raw = archive.read('assets/mirror_moon_engine/font/'+descriptor['source'].split(':')[1])
                self.assertEqual(descriptor['sha256'], hashlib.sha256(raw).hexdigest())
                self.assertEqual(faces[body['file']], {k:v for k,v in descriptor.items() if k not in ('source', 'border')})

    def test_only_two_metadata_entries_and_new_outline_provider_jsons_change(self):
        allowed = {'assets/mirror_moon_engine/ui/jx3_skin.json', 'assets/mirror_moon_engine/ui/jx3_native_fonts.json'}
        with zipfile.ZipFile(BASE) as before, zipfile.ZipFile(PACK) as after:
            self.assertEqual(allowed, {n for n in before.namelist() if before.read(n) != after.read(n)})
            additions = set(after.namelist()) - set(before.namelist())
            self.assertTrue(additions)
            self.assertTrue(all(n.startswith('assets/mirror_moon_engine/font/') and '_border' in n and n.endswith('.json') for n in additions))
            self.assertEqual(4, sum(n.endswith('.ttf') for n in after.namelist()))


if __name__ == '__main__':
    unittest.main()
