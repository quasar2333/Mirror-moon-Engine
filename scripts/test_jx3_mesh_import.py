import hashlib
import json
from pathlib import Path
import tempfile
import unittest
import zipfile

from import_jx3_ui import build_pack


@unittest.skipUnless(all((Path(__file__).resolve().parent.parent / 'examples/acceptance' / name).is_file() for name in ('jx3-original-direction-arrow.mesh','jx3-original-target-brackets.dds')), '原资源不上传；先在本机提取，缺素材时跳过而非通过')
class OriginalMeshImportTest(unittest.TestCase):
    def test_native_mesh_is_preserved_and_not_treated_as_an_ini_or_generated_geometry(self):
        fixtures = Path(__file__).resolve().parent.parent / 'examples/acceptance'
        raw = (fixtures / 'jx3-original-direction-arrow.mesh').read_bytes()
        with tempfile.TemporaryDirectory() as folder:
            root = Path(folder)
            (root / 'arrow.mesh').write_bytes(raw)
            (root / 'original.dds').write_bytes((fixtures / 'jx3-original-target-brackets.dds').read_bytes())
            mapping = {'clientVersion':'actual-original-fixture',
                       'sprites':{'world/target_brackets':{'source':'original.dds'}},
                       'layouts':['arrow.mesh'], 'meshSources':{'selection/arrow':'arrow.mesh'}}
            pack = root / 'original.zip'
            build_pack(root, mapping, pack)
            with zipfile.ZipFile(pack) as z:
                skin = json.loads(z.read('assets/mirror_moon_engine/ui/jx3_skin.json'))
                resource = skin['meshes']['selection/arrow']
                self.assertTrue(resource.endswith('/'+hashlib.sha256(raw).hexdigest()+'.mesh'))
                self.assertEqual(raw, z.read('assets/'+resource.replace(':','/',1)))
                self.assertNotIn('selection/arrow', skin['layouts'])
            mapping['meshSources']['selection/arrow'] = 'not-preserved.mesh'
            with self.assertRaises(ValueError):
                build_pack(root, mapping, root/'invalid.zip')
            self.assertFalse((root/'invalid.zip').exists())
