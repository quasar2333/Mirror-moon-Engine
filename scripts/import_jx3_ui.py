"""Package extracted original UI images and atlas rectangles for Minecraft 1.20.1.

This does not unpack a JX3 client or invent missing artwork. A mapping must name
real extracted files and the rectangles from their original atlas configuration.
"""
import argparse
import hashlib
import io
import json
import re
import tempfile
import zipfile
from pathlib import Path
from PIL import Image

NAMESPACE = "mirror_moon_engine"
MAX_IMAGE = 32 * 1024 * 1024
MAX_LAYOUT = 8 * 1024 * 1024
# The native equipment catalog alone references 11,187 distinct icon IDs.
MAX_SPRITES = 32768
# BakedGlyph subtracts 3 from sheet Y. Minecraft 1.20.1's TTF provider applies
# shift Y to both the bitmap bounds and bearing, so 1.5 restores the line-box origin.
# Four samples match the default 100% UI's 4 physical pixels per design unit on Retina.
FONT_SHIFT = [0, 1.5]
FONT_OVERSAMPLE = 4


def inside(root, relative):
    if not isinstance(relative, str) or not relative.strip():
        raise ValueError("原资源路径不能为空")
    path = (root / relative).resolve()
    if not path.is_relative_to(root.resolve()) or not path.is_file():
        raise ValueError(f"原资源不存在或越出提取目录：{relative}")
    return path


def digest(data):
    return hashlib.sha256(data).hexdigest()


def integer(value, name):
    if type(value) is not int:
        raise ValueError(f"{name} 必须是整数")
    return value


def png_bytes(path):
    if path.stat().st_size > MAX_IMAGE:
        raise ValueError(f"纹理文件过大：{path.name}")
    original = path.read_bytes()
    if original[:2] == b'Hx':
        from jx3_crunch import decode
        image_source = decode(original)
    else:
        image_source = Image.open(io.BytesIO(original))
    with image_source as image:
        width, height = image.size
        if not 1 <= width <= 8192 or not 1 <= height <= 8192:
            raise ValueError(f"纹理尺寸不支持：{width}x{height}")
        if getattr(image, "n_frames", 1) != 1:
            raise ValueError("动画图像必须先记录逐帧切片")
        rgba = image.convert("RGBA")
        # Minecraft NativeImage accepts 8-bit RGB/RGBA PNG. Compatible PNGs are
        # copied byte for byte; palette and other source formats keep RGBA pixels.
        copied = image.format == "PNG" and image.mode in {"RGB", "RGBA"}
        if copied:
            result = original
        else:
            output = io.BytesIO()
            rgba.save(output, format="PNG")
            result = output.getvalue()
        with Image.open(io.BytesIO(result)) as decoded:
            if decoded.size != image.size or decoded.convert("RGBA").tobytes() != rgba.tobytes():
                raise ValueError("格式转换改变了原图像素或透明度")
    return original, result, width, height, copied


def build_pack(root, mapping, output):
    root, output = Path(root).resolve(), Path(output).resolve()
    version = mapping.get("clientVersion")
    sprites = mapping.get("sprites")
    if not isinstance(version, str) or not version.strip() or len(version) > 160:
        raise ValueError("必须记录实际客户端版本")
    if not isinstance(sprites, dict) or not 1 <= len(sprites) <= MAX_SPRITES:
        raise ValueError("没有可导入的原界面切片")
    if output.exists():
        raise FileExistsError("输出资源包已存在；请使用新文件名保留上一版")
    entries, textures, imported, records = {}, {}, {}, []
    for name, item in sorted(sprites.items()):
        if not re.fullmatch(r"[a-z0-9_./:!-]{1,180}", name) or not isinstance(item, dict):
            raise ValueError(f"无效的切片名称：{name}")
        source = item.get("source")
        path = inside(root, source)
        if path not in textures:
            raw, png, tw, th, copied = png_bytes(path)
            texture_path = f"textures/gui/jx3/{digest(png)}.png"
            textures[path] = (texture_path, tw, th)
            entries[f"assets/{NAMESPACE}/{texture_path}"] = png
            records.append({"source": source, "sourceSha256": digest(raw),
                            "texture": f"{NAMESPACE}:{texture_path}", "textureSha256": digest(png),
                            "width": tw, "height": th, "byteIdentical": copied,
                            "rgbaPixelsPreserved": True})
        texture_path, tw, th = textures[path]
        rect = item.get("rect", [0, 0, tw, th])
        border = item.get("border", [0, 0, 0, 0])
        if not isinstance(rect, list) or len(rect) != 4 or not isinstance(border, list) or len(border) != 4:
            raise ValueError(f"{name} 的原图矩形或边框记录无效")
        u, v, width, height = [integer(n, name) for n in rect]
        left, top, right, bottom = [integer(n, name) for n in border]
        if min(u, v) < 0 or min(width, height) < 1 or u + width > tw or v + height > th:
            raise ValueError(f"{name} 的切片越出原图")
        if min(border) < 0 or left + right >= width or top + bottom >= height:
            raise ValueError(f"{name} 的边框挤占整个切片")
        imported[name] = {"texture": f"{NAMESPACE}:{texture_path}",
                          "textureWidth": tw, "textureHeight": th,
                          "u": u, "v": v, "width": width, "height": height,
                          "left": left, "top": top, "right": right, "bottom": bottom}
    layouts = []
    for relative in mapping.get("layouts", []):
        path = inside(root, relative)
        if path.suffix.lower() not in {".ini", ".txt", ".tab", ".xml", ".lua", ".json", ".uitex", ".pss", ".mesh", ".jsondef"} or path.stat().st_size > MAX_LAYOUT:
            raise ValueError(f"布局配置格式或大小不支持：{relative}")
        data = path.read_bytes()
        target = f"ui/source_layouts/{digest(data)}{path.suffix.lower()}"
        entries[f"assets/{NAMESPACE}/{target}"] = data
        layouts.append({"source": relative, "sha256": digest(data), "preservedAt": target})
    provenance = {"format": 1, "clientVersion": version, "artworkOrigin": "extracted-client",
                  "images": records, "originalLayouts": layouts, "mapping": mapping,
                  "note": "原配置作为迁移依据保留；资源包不会执行剑网三脚本。"}
    definition = {"format": 1, "clientVersion": version, "sprites": imported}
    catalog = mapping.get('martialCatalog')
    if catalog is not None:
        if not isinstance(catalog, dict) or set(catalog) != {'schools', 'hearts', 'groups'}:
            raise ValueError('原武学表清单无效')
        for heart in catalog['hearts'].values():
            if len(heart['backgrounds']) != 5 or any(name and name not in imported for name in heart['backgrounds']):
                raise ValueError('原心法背景必须引用已导入的原图')
        definition['martialCatalog'] = catalog
    filter_source=mapping.get('backpackFiltersSource')
    if filter_source:
        preserved=next((item for item in layouts if item['source']==filter_source),None)
        if preserved is None or not preserved['preservedAt'].endswith('.txt'):
            raise ValueError('原背包分类表必须按原字节保存')
        definition['backpackFilters']=f"{NAMESPACE}:{preserved['preservedAt']}"
    for name,sprite in mapping.get('itemIcons',{}).items():
        if not re.fullmatch(r'[a-z0-9_]{1,64}',name) or sprite not in imported:
            raise ValueError('原包物品图标映射无效')
        image=imported[sprite]
        if image['u']!=0 or image['v']!=0 or image['width']!=image['textureWidth'] or image['height']!=image['textureHeight']:
            raise ValueError('物品模型必须使用完整的原图标')
        # Minecraft's item atlas scans textures/item, while UI PNGs are loaded directly.
        # Preserve the very same PNG bytes in the item atlas directory as well.
        original_path=image['texture'].split(':',1)[1]
        item_path='textures/item/jx3/'+Path(original_path).name
        entries[f'assets/{NAMESPACE}/{item_path}']=entries[f'assets/{NAMESPACE}/{original_path}']
        entries[f'assets/{NAMESPACE}/models/item/{name}.json']=json.dumps({'parent':'minecraft:item/generated',
                'textures':{'layer0':f'{NAMESPACE}:'+item_path.removeprefix('textures/').removesuffix('.png')}}).encode('utf-8')
    item_sprites = mapping.get('itemSprites', {})
    if not isinstance(item_sprites, dict) or len(item_sprites) > 4096:
        raise ValueError('原物品图标对照表无效')
    for item, sprite in item_sprites.items():
        if not isinstance(item, str) or len(item) > 180 or not re.fullmatch(r'[a-z0-9_.-]+:[a-z0-9_./-]+', item) or '..' in item or not isinstance(sprite, str) or sprite not in imported:
            raise ValueError('原物品图标引用无效')
    definition['itemSprites'] = item_sprites
    roles = mapping.get('roleSprites', {})
    if not isinstance(roles, dict) or len(roles) > 256:
        raise ValueError('原职业图标对照表无效')
    for role, sprite in roles.items():
        if not isinstance(role, str) or not role.strip() or not 1 <= len(role) <= 64 or any(ord(c) < 32 for c in role) or not isinstance(sprite, str) or sprite not in imported:
            raise ValueError('原职业图标引用无效')
    definition['roleSprites'] = roles
    font_source = mapping.get("backpackFontSource")
    if font_source:
        font = inside(root, font_source)
        if font.suffix.lower() != '.ttf' or not 0 < font.stat().st_size <= MAX_IMAGE:
            raise ValueError("原字体格式或大小不支持")
        raw = font.read_bytes()
        if raw[:4] not in (b'\x00\x01\x00\x00', b'OTTO'):
            raise ValueError("字体头部无效")
        font_path = f"font/{digest(raw)}.ttf"
        entries[f"assets/{NAMESPACE}/{font_path}"] = raw
        default_font = mapping.get('fontSchemes', {}).get('0', {})
        default_size = default_font.get('providerSize', 8) if default_font.get('source', '').casefold() == font_source.casefold() else 8
        entries[f"assets/{NAMESPACE}/font/jx3_original_hei.json"] = json.dumps({"providers": [
            {"type":"ttf", "file":f"{NAMESPACE}:{digest(raw)}.ttf", "shift":FONT_SHIFT, "size":default_size, "oversample":FONT_OVERSAMPLE},
            {"type":"reference", "id":"minecraft:include/unifont"}
        ]}).encode('utf-8')
        definition["backpackFont"] = f"{NAMESPACE}:jx3_original_hei"
        provenance["fonts"] = [{"source":font_source, "sha256":digest(raw), "preservedAt":font_path, "byteIdentical":True}]
    definition['fontSchemes'] = {}
    schemes = mapping.get('fontSchemes', {})
    if not isinstance(schemes, dict) or len(schemes) > 1024:
        raise ValueError('原字体方案清单无效')
    cached_fonts = {}
    for name, scheme in schemes.items():
        if not re.fullmatch(r'[0-9]{1,4}', name) or not isinstance(scheme, dict):
            raise ValueError('原字体方案名称无效')
        height = scheme.get('height')
        if not isinstance(height, (int, float)) or not 1 <= height <= 64:
            raise ValueError('原字体方案字号无效')
        font = inside(root, scheme.get('source'))
        if font.suffix.lower() != '.ttf' or not 0 < font.stat().st_size <= MAX_IMAGE:
            raise ValueError('原字体方案文件无效')
        if font not in cached_fonts:
            raw = font.read_bytes()
            if raw[:4] not in (b'\x00\x01\x00\x00', b'OTTO'):
                raise ValueError('原字体头部无效')
            font_hash = digest(raw)
            font_path = f'font/{font_hash}.ttf'
            entries[f'assets/{NAMESPACE}/{font_path}'] = raw
            cached_fonts[font] = (font_hash, font_path)
        font_hash, font_path = cached_fonts[font]
        face = f'jx3_{font_hash[:16]}_{str(height).replace(".", "_")}'
        provider_size = scheme.get('providerSize', height)
        if type(provider_size) not in (int, float) or not 1 <= provider_size <= 128:
            raise ValueError('Invalid original font provider size')
        entries[f'assets/{NAMESPACE}/font/{face}.json'] = json.dumps({'providers': [
            {'type': 'ttf', 'file': f'{NAMESPACE}:{font_hash}.ttf', 'shift': FONT_SHIFT,
             'size': provider_size, 'oversample': FONT_OVERSAMPLE},
            {'type': 'reference', 'id': 'minecraft:include/unifont'}
        ]}).encode('utf-8')
        definition['fontSchemes'][name] = {'face': f'{NAMESPACE}:{face}', 'height': height, 'color': scheme.get('color', -1)}
        vertical = scheme.get('vertical', False)
        if type(vertical) is not bool:
            raise ValueError('Invalid original font orientation')
        definition['fontSchemes'][name]['vertical'] = vertical
        for metric in ('verticalAdvance', 'columnWidth', 'lineHeight', 'ascent', 'baseline'):
            value = scheme.get(metric, 0)
            if type(value) not in (int, float) or not 0 <= value <= 128:
                raise ValueError('Invalid original vertical font metric')
            definition['fontSchemes'][name][metric] = value
        fonts = provenance.setdefault('fonts', [])
        if not any(item['sha256'] == font_hash for item in fonts):
            fonts.append({'source': scheme['source'], 'sha256': font_hash,
                          'preservedAt': font_path, 'byteIdentical': True})
    definition['fontColors'] = mapping.get('fontColors', {})
    preset_strings = mapping.get('originalPresetStrings', {})
    preset_fields = preset_strings.get('fields', {})
    definition['presetLabels'] = {key:value for key,value in preset_fields.items() if isinstance(value,dict)}
    definition['presetTexts'] = {key:value for key,value in preset_fields.items() if isinstance(value,str)}
    definition['originalTexts'] = dict(mapping.get('originalCharacterStrings', {}).get('fields', {}))
    for key, value in mapping.get('originalPartyStrings', {}).get('fields', {}).items():
        if isinstance(value, dict):
            definition['originalTexts'].update({key+'.'+str(index): label for index, label in value.items()})
        else:
            definition['originalTexts'][key] = value
    definition['originalTexts'].update(mapping.get('originalItemMenuStrings', {}).get('fields', {}))
    for key, value in mapping.get('originalRefiningStrings', {}).get('fields', {}).items():
        if isinstance(value, dict):
            definition['originalTexts'].update({key+'.'+str(index): label for index, label in value.items()})
        else:
            definition['originalTexts'][key] = value
    if mapping.get('originalRefiningStrings'):
        provenance['originalRefiningStrings'] = mapping['originalRefiningStrings']
    definition['animations'] = mapping.get('animations', {})
    if not isinstance(definition['animations'], dict) or len(definition['animations']) > 256:
        raise ValueError('原动画清单无效')
    for name, animation in definition['animations'].items():
        frames = animation.get('frames', []) if isinstance(animation, dict) else []
        if not re.fullmatch(r'[a-z0-9_/]{1,80}', name) or not 1 <= len(frames) <= 4096:
            raise ValueError('原动画帧清单无效')
        for frame in frames:
            if frame.get('sprite') not in definition['sprites'] or type(frame.get('durationMillis')) is not int or not 1 <= frame['durationMillis'] <= 60000:
                raise ValueError('原动画引用或时长无效')
    if not isinstance(definition['fontColors'], dict) or len(definition['fontColors']) > 1024:
        raise ValueError('原字体颜色表无效')
    for name, color in definition['fontColors'].items():
        if not re.fullmatch(r'[a-zA-Z0-9_]{1,64}', name) or not isinstance(color, int) or not -(1 << 31) <= color < (1 << 31):
            raise ValueError('原字体颜色值无效')
    if mapping.get("backpackLayoutSource"):
        source = mapping["backpackLayoutSource"]
        preserved = next((item for item in layouts if item["source"] == source), None)
        if preserved is None:
            raise ValueError("背包原配置必须原样保存在资源包中")
        definition["backpackLayout"] = f"{NAMESPACE}:{preserved['preservedAt']}"
    definition['layouts'] = {}
    for name, source in mapping.get('layoutSources', {}).items():
        if not re.fullmatch(r'[a-z0-9_/]{1,80}', name):
            raise ValueError('原布局名称无效')
        preserved = next((item for item in layouts if item['source'] == source), None)
        if preserved is None:
            raise ValueError('原布局没有保存在资源包中：' + source)
        definition['layouts'][name] = f"{NAMESPACE}:{preserved['preservedAt']}"
    definition['runtimeDefaults'] = {}
    defaults = mapping.get('runtimeDefaultSources', {})
    if not isinstance(defaults, dict) or len(defaults) > 128:
        raise ValueError('原运行默认配置清单无效')
    for name, item in defaults.items():
        if not isinstance(name, str) or not re.fullmatch(r'[a-z0-9_/]{1,80}', name) or not isinstance(item, dict):
            raise ValueError('原运行默认配置名称无效')
        source = item.get('source')
        preserved = next((value for value in layouts if value['source'] == source), None)
        if preserved is None or not preserved['preservedAt'].endswith('.lua'):
            raise ValueError('原默认配置Lua必须按原字节保存在包中')
        from analyze_jx3_lua51 import inspect as inspect_lua
        if any(not isinstance(item.get(key),str) or not re.fullmatch(r'[A-Za-z_][A-Za-z0-9_]{0,79}',item[key]) for key in ['sizeTable','anchorTable']):
            raise ValueError('原默认配置表名无效')
        declarations = inspect_lua(inside(root, source))['functions'][0]['literalGlobalTables']
        size, anchor = declarations.get(item.get('sizeTable')), declarations.get(item.get('anchorTable'))
        if not isinstance(size, dict) or not isinstance(anchor, dict) or set(size) != {'w','h'} or set(anchor) != {'s','r','x','y'}:
            raise ValueError('原默认配置不是已核实的连续字面表声明')
        values = [size['w'],size['h'],anchor['x'],anchor['y']]
        if any(type(v) not in (int,float) or not -8192 <= v <= 8192 or v != int(v) for v in values):
            raise ValueError('原默认配置坐标不是有界整数')
        if min(size['w'],size['h']) < 1 or anchor['s'] not in {'TOPLEFT','BOTTOMLEFT'} or anchor['r'] not in {'TOPLEFT','BOTTOMLEFT'}:
            raise ValueError('原默认配置尺寸或锚点尚未支持')
        definition['runtimeDefaults'][name] = {'source':f"{NAMESPACE}:{preserved['preservedAt']}",
            'width':int(size['w']),'height':int(size['h']),'self':anchor['s'],'relative':anchor['r'],
            'x':int(anchor['x']),'y':int(anchor['y'])}
        if item.get('backgroundTable'):
            background=declarations.get(item['backgroundTable'])
            if not isinstance(background,dict) or set(background)!={'bBgShow','rBg','gBg','bBg','aBg'} or type(background['bBgShow']) is not bool:
                raise ValueError('原聊天背景不是已核实的字面表声明')
            rgba=[background[key] for key in ['rBg','gBg','bBg','aBg']]
            if any(type(v) not in (int,float) or not 0<=v<=255 or v!=int(v) for v in rgba):
                raise ValueError('原聊天背景颜色无效')
            definition['runtimeDefaults'][name].update(background=[int(v) for v in rgba],showBackground=background['bBgShow'])
    definition['meshes'] = {}
    mesh_sources = mapping.get('meshSources', {})
    if not isinstance(mesh_sources, dict) or len(mesh_sources) > 64:
        raise ValueError('原模型对照表无效')
    for name, source in mesh_sources.items():
        if not isinstance(name, str) or not re.fullmatch(r'[a-z0-9_/]{1,80}', name):
            raise ValueError('原模型名称无效')
        preserved = next((item for item in layouts if item['source'] == source), None)
        if preserved is None or not preserved['preservedAt'].endswith('.mesh'):
            raise ValueError('原模型必须按字节保存在资源包中')
        definition['meshes'][name] = f"{NAMESPACE}:{preserved['preservedAt']}"
    definition['particles'] = {}
    particle_sources = mapping.get('particleSources', {})
    if not isinstance(particle_sources, dict) or len(particle_sources) > 128:
        raise ValueError('原特效对照表无效')
    for name, source in particle_sources.items():
        if not isinstance(name, str) or not re.fullmatch(r'[a-z0-9_/]{1,80}', name):
            raise ValueError('原特效名称无效')
        preserved = next((item for item in layouts if item['source'] == source), None)
        if preserved is None or not preserved['preservedAt'].endswith('.pss'):
            raise ValueError('原特效必须按原字节保存在资源包中')
        definition['particles'][name] = f"{NAMESPACE}:{preserved['preservedAt']}"
    definition['materialDefinitions'] = {}
    material_sources = mapping.get('materialDefinitionSources', {})
    if not isinstance(material_sources, dict) or len(material_sources) > 128:
        raise ValueError('原材质定义对照表无效')
    material_names = set()
    for name, source in material_sources.items():
        if not isinstance(name, str) or not name or len(name) > 260 or name.startswith('/') or ':' in name or '\\' in name or '..' in name.split('/') or any(ord(c) < 32 for c in name):
            raise ValueError('原材质定义名称无效')
        if not isinstance(source, str) or name.casefold() != source.casefold() or not name.lower().endswith('.jsondef') or name.casefold() in material_names:
            raise ValueError('原材质定义必须保留原资源路径且不能重复')
        material_names.add(name.casefold())
        preserved = next((item for item in layouts if item['source'] == source), None)
        if preserved is None or not preserved['preservedAt'].endswith('.jsondef'):
            raise ValueError('原材质定义必须按原字节保存在资源包中')
        definition['materialDefinitions'][name] = f"{NAMESPACE}:{preserved['preservedAt']}"
    equipment_tables = mapping.get('equipmentDataTables', [])
    if equipment_tables:
        allowed = {'settings/item/Custom_Weapon.tab', 'settings/item/Custom_Armor.tab',
                   'settings/item/Custom_Trinket.tab', 'UI/Scheme/Case/Item.txt'}
        if not isinstance(equipment_tables, list) or len(equipment_tables) != 4 or {r.get('path') for r in equipment_tables} != allowed:
            raise ValueError('原装备数据表必须是四份已校验的原表')
        sources = {}
        for table in equipment_tables:
            path = inside(root, table['path']); raw = path.read_bytes()
            if not 0 < len(raw) <= 64 * 1024 * 1024 or len(raw) != table['bytes'] or digest(raw) != table['sha256']:
                raise ValueError('原装备数据表大小或哈希已改变')
            target = 'ui/item_data/' + digest(raw) + path.suffix.lower()
            entries[f'assets/{NAMESPACE}/{target}'] = raw
            sources[table['path']] = {'resource': target, 'sha256': digest(raw), 'bytes': len(raw)}
        unresolved = mapping.get('equipmentUnresolvedIcons', [])
        manifest = {'format': 1, 'sources': sources, 'unresolvedIcons': unresolved,
                    'missingUiIds': mapping.get('equipmentMissingUiIds', []), 'defaultIconId': 572}
        attribute_tables = mapping.get('equipmentAttributeTables', [])
        if attribute_tables:
            if not isinstance(attribute_tables, list) or len(attribute_tables) != 2 or {r.get('path') for r in attribute_tables} != {'settings/item/Attrib.tab', 'UI/Scheme/Case/attribute.txt'}:
                raise ValueError('原装备属性必须是已校验的两张原表')
            attribute_sources = {}
            for table in attribute_tables:
                path = inside(root, table['path']); raw = path.read_bytes()
                if not 0 < len(raw) <= MAX_LAYOUT or len(raw) != table['bytes'] or digest(raw) != table['sha256']:
                    raise ValueError('原装备属性表大小或哈希已改变')
                target = 'ui/item_data/' + digest(raw) + path.suffix.lower()
                entries[f'assets/{NAMESPACE}/{target}'] = raw
                attribute_sources[table['path']] = {'resource': target, 'sha256': digest(raw), 'bytes': len(raw)}
            manifest['attributeSources'] = attribute_sources
            manifest['attributeFontSchemes'] = {key: definition['fontSchemes'][key] for key in ('100', '105', '106', '192')}
            provenance['originalEquipmentAttributeTables'] = attribute_tables
        rating_source = mapping.get('equipmentRatingSource')
        if rating_source is not None:
            if rating_source.get('path') != 'UI/Config/Default/CharInfoMore.lua':
                raise ValueError('Unknown original rating source')
            path=inside(root,rating_source['path']);raw=path.read_bytes()
            if not 0 < len(raw) <= 262144 or len(raw) != rating_source['bytes'] or digest(raw) != rating_source['sha256'] or digest(raw) != '39660c283ba909628d513ec59381f25ec3d58001749c5d46a5bfdd4ee712298f':
                raise ValueError('Original rating source does not match the implemented formulas')
            target='ui/item_data/'+digest(raw)+'.lua';entries[f'assets/{NAMESPACE}/{target}']=raw
            manifest['ratingSource']={'resource':target,'sha256':digest(raw),'bytes':len(raw)}
            provenance['originalEquipmentRatingSource']=rating_source
        entries[f'assets/{NAMESPACE}/ui/jx3_equipment_sources.json'] = json.dumps(manifest, ensure_ascii=False, indent=2).encode('utf-8')
        provenance['originalEquipmentTables'] = equipment_tables
        # Native icons also follow each original stack in standard item rendering.
        # The property contains only an icon ID derived from the bundled tables.
        models, stone_models = [], []
        item_textures = set()
        for name, sprite in imported.items():
            if not re.fullmatch(r'(equipment|stone)/[0-9]+', name):
                continue
            identity = int(name.split('/')[1])
            # These original equipment atlases are individual complete images.
            if sprite['u'] or sprite['v'] or sprite['width'] != sprite['textureWidth'] or sprite['height'] != sprite['textureHeight']:
                raise ValueError('原装备物品模型不能把图集其他区域当作整张图标')
            texture = sprite['texture'].replace(':textures/', ':', 1).removesuffix('.png')
            item_textures.add(texture)
            material = name.startswith('stone/')
            model = f'item/jx3_stone/{identity}' if material else f'item/jx3_equipment/{identity}'
            entries[f'assets/{NAMESPACE}/models/{model}.json'] = json.dumps({'parent': 'minecraft:item/generated', 'textures': {'layer0': texture}}).encode('utf-8')
            property_name = 'original_stone_icon' if material else 'original_equipment_icon'
            (stone_models if material else models).append({'predicate': {f'{NAMESPACE}:{property_name}': identity}, 'model': f'{NAMESPACE}:{model}'})
        if 'equipment/572' not in imported:
            raise ValueError('缺少原Item.txt默认图标572')
        root_model = {'parent': f'{NAMESPACE}:item/jx3_equipment/572',
                      'overrides': sorted(models, key=lambda m: m['predicate'][f'{NAMESPACE}:original_equipment_icon'])}
        entries[f'assets/{NAMESPACE}/models/item/native_equipment.json'] = json.dumps(root_model).encode('utf-8')
        if stone_models:
            entries[f'assets/{NAMESPACE}/models/item/native_stone.json'] = json.dumps({
                'parent': f'{NAMESPACE}:item/jx3_equipment/572',
                'overrides': sorted(stone_models, key=lambda m: m['predicate'][f'{NAMESPACE}:original_stone_icon'])
            }).encode('utf-8')
        # Model layer references do not add textures outside block/item directories
        # to Minecraft's block atlas. Register exactly these original icon images;
        # loading the entire UI directory would also stitch fonts and backgrounds.
        entries['assets/minecraft/atlases/blocks.json'] = json.dumps({'sources': [
            {'type': 'minecraft:single', 'resource': texture} for texture in sorted(item_textures)
        ]}).encode('utf-8')
    entries[f"assets/{NAMESPACE}/ui/jx3_skin.json"] = json.dumps(definition, ensure_ascii=False, indent=2).encode("utf-8")
    entries[f"assets/{NAMESPACE}/ui/jx3_provenance.json"] = json.dumps(provenance, ensure_ascii=False, indent=2).encode("utf-8")
    entries["pack.mcmeta"] = json.dumps({"pack": {"pack_format": 15,
                                      "description": f"剑网三原UI · {version} · 镜月"}}, ensure_ascii=False).encode("utf-8")
    output.parent.mkdir(parents=True, exist_ok=True)
    # Build completely before creating the final path. Invalid mappings leave no
    # half-written pack, and existing packs are never silently replaced.
    with tempfile.TemporaryDirectory(prefix="jx3-pack-", dir=output.parent) as temporary:
        staging = Path(temporary) / "pack.zip"
        with zipfile.ZipFile(staging, "w", compression=zipfile.ZIP_DEFLATED) as archive:
            for path, data in sorted(entries.items()):
                entry = zipfile.ZipInfo(path, date_time=(1980, 1, 1, 0, 0, 0))
                entry.compress_type = zipfile.ZIP_DEFLATED
                archive.writestr(entry, data)
        with output.open("xb") as destination, staging.open("rb") as source:
            import shutil
            shutil.copyfileobj(source, destination)
    return {"clientVersion": version, "images": len(records), "sprites": len(imported),
            "layouts": len(layouts), "sha256": digest(output.read_bytes())}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--source", required=True, type=Path, help="实际提取出来的原资源目录")
    parser.add_argument("--mapping", required=True, type=Path, help="原图、图集矩形与边框记录JSON")
    parser.add_argument("--output", required=True, type=Path, help="新的Minecraft资源包ZIP")
    args = parser.parse_args()
    mapping = json.loads(args.mapping.read_text(encoding="utf-8-sig"))
    result = build_pack(args.source, mapping, args.output)
    print(json.dumps(result, ensure_ascii=False, indent=2))


if __name__ == "__main__":
    main()
