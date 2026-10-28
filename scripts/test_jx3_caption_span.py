"""Check source Span controls and unchanged embedded art/font bytes."""
import hashlib
import json
import os
from pathlib import Path
import unittest
import zipfile
from jx3_ui_formats import read_layout
from read_jx3_headtop import tables
from embed_jx3_caption_span import PREFIX, CAPTIONS


class OriginalCaptionSpanTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.source = Path(os.environ['JX3_MATERIAL_RESOURCES'])
        cls.previous = Path(os.environ['JX3_CAPTION_BASE_PACK'])
        cls.pack = Path(os.environ['JX3_CAPTION_PACK'])

    def test_source_exposes_integer_span_independently_of_line_spacing(self):
        setting = tables(self.source/'UI/Config/Default/UISetting_HeadTop.lua')['scrolls']['Scroll_Span']
        self.assertEqual((0, 4, 0), (setting['start'], setting['step'], setting['default']))
        layout = read_layout(self.source/'UI/Config/Default/UISetting.ini')
        self.assertEqual('STR_TITLE_FONTSPACE', layout['Text_SpanT']['$Text'])
        ini = (self.source/'data/public/caption.ini').read_bytes().decode('gb18030')
        self.assertIn('Span=0', ini)
        self.assertIn('LineSpan=0', ini)

    def test_archive_changes_only_the_head_label_and_adds_original_config_bytes(self):
        head_path = PREFIX+'ui/jx3_headtop.json'
        with zipfile.ZipFile(self.previous) as old, zipfile.ZipFile(self.pack) as new:
            for name in old.namelist():
                if name != head_path:
                    self.assertEqual(old.read(name), new.read(name), name)
            before, after = json.loads(old.read(head_path)), json.loads(new.read(head_path))
            self.assertEqual('间距', after['labels'].pop('Text_SpanT'))
            self.assertEqual(before, after)
            for relative in CAPTIONS:
                raw = (self.source/relative).read_bytes()
                entry = PREFIX+'ui/source_layouts/'+hashlib.sha256(raw).hexdigest()+'.ini'
                self.assertEqual(raw, new.read(entry))

    def test_span_reuses_original_track_and_all_thumb_states(self):
        with zipfile.ZipFile(self.previous) as old, zipfile.ZipFile(self.pack) as new:
            a, b = [json.loads(archive.read(PREFIX+'ui/jx3_skin.json')) for archive in [old, new]]
            for alias in ['headtop/image_water_0', *['headtop/btn_splitwater_0_'+state for state in ['normal', 'hover', 'pressed', 'disabled']]]:
                self.assertEqual(a['sprites'][alias], b['sprites'][alias])


if __name__ == '__main__':
    unittest.main()
