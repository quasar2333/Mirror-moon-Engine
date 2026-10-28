"""Customer Oct18 artwork: preserve original pixels and bind search to magnifiers."""
import json
from pathlib import Path
import unittest
import zipfile

ROOT=Path(__file__).resolve().parents[1]

class FeedbackArtTests(unittest.TestCase):
    def test_only_manifest_changes_in_original_art_archive(self):
        before=ROOT/'local-jx3/jx3-ui-9976-runtime-target-portraits-v72-staging.zip'
        ref=json.loads((ROOT/'handoff/jx3/embedded-ui-reference.json').read_text())
        with zipfile.ZipFile(before) as a,zipfile.ZipFile(ROOT/ref['archive']) as b:
            self.assertEqual(set(a.namelist()),set(b.namelist()))
            changed=[name for name in a.namelist() if a.read(name)!=b.read(name)]
            self.assertEqual(['assets/mirror_moon_engine/ui/jx3_skin.json'],changed)
            old=json.loads(a.read(changed[0]));new=json.loads(b.read(changed[0]))
            keys=[key for key in old['sprites'] if old['sprites'][key]!=new['sprites'][key]]
            self.assertTrue(keys)
            self.assertTrue(all(key.startswith(('chat/checkbox_search','chat_recent/checkbox_search')) for key in keys))
            for key in keys:
                s=new['sprites'][key]
                self.assertEqual((22,22),(s['width'],s['height']))
                self.assertEqual(0,s['v'])
                self.assertIn(s['u'],[0,24,48,72])

if __name__=='__main__':unittest.main()
