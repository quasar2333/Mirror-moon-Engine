import os
from pathlib import Path
import tempfile
import unittest
from map_jx3_box import box_state_artwork

ROOT = Path(os.environ.get('JX3_MATERIAL_RESOURCES', '/nonexistent-original-client'))


@unittest.skipUnless((ROOT/'UI/Config/jx3_box.xml').is_file(), 'Requires original Box configuration')
class OriginalBoxSourceTest(unittest.TestCase):
    def test_original_fragment_has_both_rectangular_and_circular_roots_and_rectangular_in_use_is_group_two(self):
        raw = (ROOT/'UI/Config/jx3_box.xml').read_text()
        self.assertIn('<box>', raw)
        self.assertIn('<CicleBox>', raw)
        result = box_state_artwork(ROOT)
        state = result['boxStateSources']['box/in_use']
        self.assertEqual(('box','InUse',2,True,900),
                         (state['kind'],state['state'],state['frame'],state['animated'],state['durationMillis']))
        self.assertIn('UI/Config/jx3_box.xml', result['layouts'])

    def test_in_use_keeps_all_original_frames_including_the_last_and_all_durations(self):
        result = box_state_artwork(ROOT)
        frames = result['animations']['box/in_use']['frames']
        self.assertEqual([19,20,21,22,23,24,25,26,18],
                         [result['sprites'][f['sprite']]['originalFrame'] for f in frames])
        self.assertEqual([100]*9, [f['durationMillis'] for f in frames])
        self.assertTrue(all(result['sprites'][f['sprite']]['rect'][2:]==[48,48] for f in frames))

    def test_pointer_pressed_and_disabled_states_use_the_actual_original_box_frames(self):
        result = box_state_artwork(ROOT)
        self.assertEqual({'box/mouse_over':3,'box/no_object_mouse_over':3,'box/pressed':4,'box/disable':6},
                         {k:v['originalFrame'] for k,v in result['sprites'].items() if 'originalGroup' not in v})
        self.assertEqual(13,len(result['sprites']))

    def test_ambiguous_box_configuration_is_rejected_before_loading_artwork(self):
        with tempfile.TemporaryDirectory() as temporary:
            root=Path(temporary);p=root/'UI/Config/jx3_box.xml';p.parent.mkdir(parents=True)
            p.write_text('<box/><box/>')
            with self.assertRaisesRegex(ValueError,'ambiguous'):box_state_artwork(root)
            p.write_text('<!DOCTYPE box [<!ENTITY x SYSTEM "file:///untrusted">]><box/>')
            with self.assertRaisesRegex(ValueError,'Unsupported'):box_state_artwork(root)


if __name__ == '__main__':
    unittest.main()
