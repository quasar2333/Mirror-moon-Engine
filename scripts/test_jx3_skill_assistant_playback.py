import json,os,unittest,zipfile
from pathlib import Path
from analyze_jx3_lua51 import Reader
from jx3_ui_formats import read_uitex,read_layout

class AssistantPlaybackSourceTest(unittest.TestCase):
    def test_original_empty_and_hover_overlay_images_start_hidden_and_have_no_lua_show_override(self):
        root=Path(os.environ['JX3_MATERIAL_RESOURCES']);layout=read_layout(root/'UI/Config/Default/MobileSkillGrandPanel.ini')
        overlays=[n for n in layout if n.startswith('Image_None') or n.startswith('Image_HighLight')]
        self.assertEqual(26,len(overlays))
        r=Reader((root/'UI/Config/Default/MobileSkillGrandPanel.lua').read_bytes());r.function();strings={s for p in r.prototypes for s in p['stringConstants']}
        for name in overlays:
            self.assertEqual('1',layout[name]['LockShowAndHide']);self.assertNotIn(name,strings)
        self.assertEqual('0',layout['Image_Box1']['LockShowAndHide'])

    def test_custom_loop_and_default_priority_use_their_actual_root_closure_bindings(self):
        root=Path(os.environ['JX3_MATERIAL_RESOURCES'])
        r=Reader((root/'UI/Config/Default/MobileSkillGrandPanel.lua').read_bytes());r.function()
        code,constants=r.bytecode[0];children=[i for i,f in enumerate(r.prototypes) if f['depth']==1]
        for pc,i in enumerate(code):
            if i&63==36 and r.prototypes[children[i>>14]]['definition']=='UseCustomSkill':
                bindings=code[pc+1:pc+8]
                self.assertEqual((0,21),(bindings[4]&63,bindings[4]>>23&511))
                self.assertEqual((0,22),(bindings[6]&63,bindings[6]>>23&511))
                break
        else:self.fail('Source playback closure missing')
        self.assertIn(146.0,r.prototypes[0]['numberConstants'])
        default=next(p for p in r.prototypes if p['definition']=='GetDefaultSkill');self.assertIn('nAutoPriority',default['stringConstants'])

    def test_previous_art_and_fonts_are_byte_exact(self):
        with zipfile.ZipFile(os.environ['JX3_ASSISTANT_BASE_PACK']) as old,zipfile.ZipFile(os.environ['JX3_ASSISTANT_PACK']) as new:
            skin='assets/mirror_moon_engine/ui/jx3_skin.json'
            for name in old.namelist():
                if name!=skin:self.assertEqual(old.read(name),new.read(name),name)
            before,after=json.loads(old.read(skin)),json.loads(new.read(skin))
            for group in ['sprites','animations']:
                for k,v in before[group].items():self.assertEqual(v,after[group][k])
            for group in ['layouts','fonts','originalTexts']:self.assertEqual(before.get(group),after.get(group))

    def test_gear_uses_every_original_group_six_frame_and_duration(self):
        root=Path(os.environ['JX3_MATERIAL_RESOURCES']);files={p.relative_to(root).as_posix().lower():p for p in root.rglob('*') if p.is_file()}
        atlas=read_uitex(files['ui/image/uicommon/newskills5.uitex'])
        with zipfile.ZipFile(os.environ['JX3_ASSISTANT_PACK']) as z:
            skin=json.loads(z.read('assets/mirror_moon_engine/ui/jx3_skin.json'));frames=skin['animations']['mainbar/assistant_gear']['frames']
            self.assertEqual(11,len(frames))
            for actual,source in zip(frames,atlas['animationGroups'][6]):
                self.assertEqual(source['duration'],actual['durationMillis'])
                sprite=skin['sprites'][actual['sprite']];self.assertEqual(atlas['frames'][source['frame']], [sprite[k] for k in ['u','v','width','height']])

if __name__=='__main__':unittest.main()
