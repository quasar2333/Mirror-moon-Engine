#!/usr/bin/env python3
"""Launch the opt-in, reobfuscated fixture in an isolated installed Forge client.

Install Forge 1.20.1-47.4.10 into --game-dir first. This never edits a normal
Minecraft launcher profile or world. Runtime files live outside macOS /tmp.
"""
import argparse
import json
import os
from pathlib import Path
import re
import shutil
import subprocess
import uuid
import zipfile

parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument('--game-dir', type=Path, default=Path.home()/'Library/Caches/MirrorMoonValidation/production-client')
parser.add_argument('--cache', type=Path, default=Path(os.environ.get('GRADLE_USER_HOME', str(Path.home()/'Library/Caches/MirrorMoon/gradle-ui-port')))/'caches')
parser.add_argument('--java', type=Path, default=Path(os.environ.get('JAVA_HOME', '/missing/JAVA_HOME'))/'bin/java')
parser.add_argument('--mode', choices=['uiMount', 'combatTarget', 'skillDeletion', 'mountVigor', 'skillQuickCast', 'embeddedUi', 'itemMenu', 'nativeStones', 'nativeRefining', 'refiningActions', 'nativeBank', 'nativeBankGroups', 'nativeBagGroups', 'nativeBagMax', 'nativeFontDensity', 'nativeUnitHud', 'nativeDamageShield', 'nativeBuffs', 'nativeBuffSettings', 'nativeRecipes', 'nativeRecipeBooks', 'nativeScreenLayers', 'nativeDesktop', 'nativeDesktopMap', 'nativeDesktopSkillDrag', 'nativeDesktopBank', 'nativeDesktopShop', 'nativeDesktopRefining', 'nativePartyReady', 'nativePartyAuthority', 'nativeTeamMark', 'nativeWorldMark', 'nativeMapGuide', 'nativeMapFlags', 'nativeMapMarker', 'nativeTargetPortrait', 'nativeEquipment', 'nativeCharacterBoxes', 'nativeOct18', 'nativeCompactParty', 'nativeActionBoxes', 'nativeActionLayout', 'nativeActionGrid', 'nativeCrafting', 'nativeLifeShortcuts', 'nativeCraftIntro', 'nativeFacingVariants', 'nativeActionDock', 'nativeActionDrag', 'nativeContainer', 'nativeShop', 'nativeChat', 'nativeTip', 'nativeTipStay', 'nativeBook', 'nativeText', 'nativeFeedback', 'nativeBoxes', 'nativeCultivation', 'nativeAssistant', 'nativeAssistantPlayback', 'nativeCastbar', 'nativeSkillGuide', 'nativeTalentApply', 'nativeTalentPlan', 'nativePresets', 'mixedHost', 'mixedPeer', 'shopHost', 'shopPeer', 'bankHost', 'bankPeer', 'kungfuHost', 'kungfuPeer', 'partyHost', 'partyPeer'], default='uiMount')
parser.add_argument('--network-root', type=Path, help='Shared local evidence directory for opt-in two-process UI tests')
args = parser.parse_args()
workspace = Path(__file__).resolve().parents[1]
root, cache = args.game_dir.resolve(), args.cache.resolve()
forge_id = '1.20.1-forge-47.4.10'
vanilla = json.loads((root/'versions/1.20.1/1.20.1.json').read_text())
forge = json.loads((root/'versions'/forge_id/(forge_id+'.json')).read_text())

def allowed(rules):
    if not rules:
        return True
    value = False
    for rule in rules:
        match = not rule.get('features')
        actual = {'name': 'osx', 'arch': os.uname().machine, 'version': os.uname().release}
        # Mojang names the ARM JVM architecture aarch64.
        if actual['arch'] == 'arm64':
            actual['arch'] = 'aarch64'
        match = match and all(re.search(pattern, actual.get(key, '')) is not None for key, pattern in rule.get('os', {}).items())
        if match:
            value = rule['action'] == 'allow'
    return value

libraries = {}
for lib in vanilla['libraries'] + forge['libraries']:
    if allowed(lib.get('rules')):
        parts = lib['name'].split(':')
        libraries[(parts[0], parts[1], parts[3] if len(parts)>3 else '')] = lib
# FML locates its built-in modules in libraryDirectory even when an installed
# version JSON only lists the bootstrap loader. Restore them from the same Forge cache.
for module in ('fmlcore', 'javafmllanguage', 'lowcodelanguage', 'mclanguage'):
    name = f'net.minecraftforge:{module}:1.20.1-47.4.10'
    parts = name.split(':')
    libraries.setdefault((parts[0], parts[1], ''), {'name': name, 'downloads': {'artifact': {
        'path': f'net/minecraftforge/{module}/{parts[2]}/{module}-{parts[2]}.jar'}}})
libraries.setdefault(('net.minecraftforge', 'forge', 'universal'), {
    'name': 'net.minecraftforge:forge:1.20.1-47.4.10:universal', 'downloads': {'artifact': {
        'path': 'net/minecraftforge/forge/1.20.1-47.4.10/forge-1.20.1-47.4.10-universal.jar'}}})
classpath = []
natives = root/'natives'
natives.mkdir(exist_ok=True)
for lib in libraries.values():
    artifact = lib.get('downloads', {}).get('artifact')
    if not artifact:
        continue
    target = root/'libraries'/artifact['path']
    if not target.exists():
        parts = lib['name'].split(':')
        matches = list((cache/'modules-2/files-2.1'/parts[0]/parts[1]/parts[2]).glob('*/'+target.name))
        if not matches:
            matches = list((cache/'forge_gradle').rglob(target.name))
        if not matches:
            raise RuntimeError('Missing installed/cached runtime library '+lib['name'])
        target.parent.mkdir(parents=True, exist_ok=True)
        shutil.copy2(matches[0], target)
    classpath.append(str(target))
    if 'natives-macos' in lib['name']:
        with zipfile.ZipFile(target) as archive:
            for name in archive.namelist():
                if name.endswith('.dylib'):
                    (natives/Path(name).name).write_bytes(archive.read(name))

values = {'version_name': forge_id, 'library_directory': str(root/'libraries'), 'classpath_separator': ':',
          'natives_directory': str(natives), 'launcher_name': 'MirrorMoonReleaseVerification', 'launcher_version': '1',
          'classpath': ':'.join(classpath), 'auth_player_name': 'ReleaseTester',
          'auth_uuid': uuid.uuid3(uuid.NAMESPACE_DNS, 'MirrorMoonReleaseVerification').hex,
          'game_directory': str(root), 'assets_root': str(cache/'forge_gradle/assets'), 'assets_index_name': '5',
          'auth_access_token': '0', 'clientid': '', 'auth_xuid': '', 'user_type': 'legacy', 'version_type': 'release'}
if args.mode == 'bankPeer':
    values['auth_player_name'] = 'Jx3Peer'
    values['auth_uuid'] = uuid.uuid3(uuid.NAMESPACE_DNS, 'MirrorMoonBankChatPeerVerification').hex
if args.mode == 'kungfuPeer':
    values['auth_player_name'] = 'Jx3HeartPeer'
    values['auth_uuid'] = uuid.uuid3(uuid.NAMESPACE_DNS, 'MirrorMoonKungfuPeerVerification').hex
if args.mode == 'mixedPeer':
    values['auth_player_name'] = 'Jx3MixedPeer'
    values['auth_uuid'] = uuid.uuid3(uuid.NAMESPACE_DNS, 'MirrorMoonMixedPeerVerification').hex
if args.mode == 'shopPeer':
    values['auth_player_name'] = 'Jx3ShopPeer'
    values['auth_uuid'] = uuid.uuid3(uuid.NAMESPACE_DNS, 'MirrorMoonShopPeerVerification').hex

if args.mode == 'partyPeer':
    values['auth_player_name'] = 'Jx3PartyPeer'
    values['auth_uuid'] = uuid.uuid3(uuid.NAMESPACE_DNS, 'MirrorMoonPartyPeerVerification').hex

def arguments(items):
    result = []
    for item in items:
        if isinstance(item, dict):
            if not allowed(item.get('rules')):
                continue
            item = item['value']
        for value in item if isinstance(item, list) else [item]:
            result.append(re.sub(r'\$\{([^}]+)\}', lambda m: values[m.group(1)], value))
    return result

version = re.search(r'^mod_version=(.+)$', (workspace/'gradle.properties').read_text(), re.M).group(1)
source = workspace/'build/libs'/('mirror_moon_validation-'+version+'.jar')
if not source.is_file() or not args.java.is_file():
    raise RuntimeError('Build the production fixture and set JAVA_HOME to Java 17 first')
mods = root/'mods'
mods.mkdir(exist_ok=True)
for previous in mods.glob('mirror_moon*.jar'):
    previous.unlink()
shutil.copy2(source, mods/source.name)
(root.parent/'build').mkdir(exist_ok=True)
properties = ['-Xmx3G', '-Dfile.encoding=UTF-8', '-DmirrorMoon.expansion=true',
              '-DmirrorMoon.forms=customer', '-DmirrorMoon.productionValidation=true', '-DmirrorMoon.'+args.mode+'=true']
if args.mode in ('nativeStones', 'nativeRefining', 'refiningActions', 'nativeBank', 'nativeBankGroups', 'nativeBagGroups', 'nativeBagMax', 'nativeFontDensity', 'nativeUnitHud', 'nativeDamageShield', 'nativeBuffs', 'nativeBuffSettings', 'nativeRecipes', 'nativeRecipeBooks', 'nativeScreenLayers', 'nativeDesktop', 'nativeDesktopMap', 'nativeDesktopSkillDrag', 'nativeDesktopBank', 'nativeDesktopShop', 'nativeDesktopRefining', 'nativePartyReady', 'nativePartyAuthority', 'nativeTeamMark', 'nativeWorldMark', 'nativeMapGuide', 'nativeMapFlags', 'nativeMapMarker', 'nativeTargetPortrait', 'nativeEquipment', 'nativeCharacterBoxes', 'nativeOct18', 'nativeCompactParty', 'nativeActionBoxes', 'nativeActionLayout', 'nativeActionGrid', 'nativeCrafting', 'nativeLifeShortcuts', 'nativeCraftIntro', 'nativeFacingVariants', 'nativeActionDock', 'nativeActionDrag', 'nativeContainer', 'nativeShop', 'nativeChat', 'nativeTip', 'nativeTipStay', 'nativeBook', 'nativeText'):
    focus = {'nativeStones':'jx3StoneOnly','nativeRefining':'jx3RefiningOnly','refiningActions':'jx3RefiningActionsOnly',
             'nativeEquipment':'jx3NativeEquipmentOnly','nativeCharacterBoxes':'jx3CharacterBoxesOnly','nativeOct18':'jx3Oct18Only','nativeCompactParty':'jx3CompactPartyOnly','nativeActionBoxes':'jx3ActionBoxesOnly','nativeActionLayout':'jx3ActionLayoutOnly','nativeActionGrid':'jx3ActionGridOnly','nativeCrafting':'jx3CraftingOnly','nativeLifeShortcuts':'jx3LifeShortcutsOnly','nativeCraftIntro':'jx3CraftIntroOnly','nativeFacingVariants':'jx3FacingVariantsOnly','nativeActionDock':'jx3ActionDockOnly','nativeActionDrag':'jx3ActionLayoutOnly','nativeUnitHud':'jx3UnitHudOnly','nativeDamageShield':'jx3DamageShieldOnly','nativeBuffs':'jx3BuffsOnly','nativeBuffSettings':'jx3BuffSettingsOnly','nativeRecipes':'jx3RecipesOnly','nativeRecipeBooks':'jx3RecipeBooksOnly','nativeScreenLayers':'jx3ScreenLayersOnly','nativeDesktop':'jx3DesktopOnly','nativeDesktopMap':'jx3DesktopMapOnly','nativeDesktopSkillDrag':'jx3DesktopSkillDragOnly','nativeDesktopBank':'jx3DesktopBankOnly','nativeDesktopShop':'jx3DesktopShopOnly','nativeDesktopRefining':'jx3DesktopRefiningOnly','nativePartyReady':'jx3PartyReadyOnly','nativePartyAuthority':'jx3PartyAuthorityOnly','nativeTeamMark':'jx3TeamMarkOnly','nativeWorldMark':'jx3WorldMarkOnly','nativeMapGuide':'jx3MapGuideOnly','nativeMapFlags':'jx3MapFlagsOnly','nativeMapMarker':'jx3MapMarkerOnly','nativeTargetPortrait':'jx3TargetPortraitOnly','nativeFontDensity':'jx3FontDensityOnly','nativeBagMax':'jx3BackpackMaxOnly','nativeBagGroups':'jx3BackpackGroupsOnly','nativeBankGroups':'jx3BankGroupsOnly','nativeBank':'jx3PersonalBankOnly','nativeContainer':'jx3ContainerOnly','nativeShop':'jx3ShopOnly','nativeChat':'jx3ChatOnly','nativeTip':'jx3TooltipOnly','nativeTipStay':'jx3TooltipStayOnly','nativeBook':'jx3BookOnly','nativeText':'jx3TextOnly'}[args.mode]
    properties += ['-DmirrorMoon.forms=jx3', '-DmirrorMoon.jx3EmbeddedOnly=true',
                   '-DmirrorMoon.' + focus + '=true', '-DmirrorMoon.productionValidation=true']
    if args.mode == 'nativeActionDrag': properties.append('-DmirrorMoon.jx3ActionLayoutDragOnly=true')
    if args.mode == 'nativeFacingVariants' and os.environ.get('MIRROR_MOON_FACING_MENU_ONLY') == '1': properties.append('-DmirrorMoon.jx3FacingMenuOnly=true')
    if args.mode == 'nativeLifeShortcuts' and os.environ.get('MIRROR_MOON_LIFE_SHORTCUT_TAIL') == '1': properties.append('-DmirrorMoon.jx3LifeShortcutsTailOnly=true')
if args.mode == 'embeddedUi':
    properties = ['-Xmx3G', '-Dfile.encoding=UTF-8', '-DmirrorMoon.forms=jx3',
                  '-DmirrorMoon.jx3EmbeddedOnly=true', '-DmirrorMoon.productionValidation=true']
if args.mode == 'nativeFeedback':
    properties = ['-Xmx3G', '-Dfile.encoding=UTF-8', '-DmirrorMoon.forms=jx3',
                  '-DmirrorMoon.jx3EmbeddedOnly=true', '-DmirrorMoon.jx3FeedbackOnly=true',
                  '-DmirrorMoon.productionValidation=true']
if args.mode == 'nativeBoxes':
    properties = ['-Xmx3G', '-Dfile.encoding=UTF-8', '-DmirrorMoon.forms=jx3',
                  '-DmirrorMoon.jx3EmbeddedOnly=true', '-DmirrorMoon.jx3InventoryBoxesOnly=true',
                  '-DmirrorMoon.productionValidation=true']
if args.mode == 'nativeCultivation':
    properties = ['-Xmx3G', '-Dfile.encoding=UTF-8', '-DmirrorMoon.forms=jx3',
                  '-DmirrorMoon.jx3EmbeddedOnly=true', '-DmirrorMoon.jx3MartialOnly=true',
                  '-DmirrorMoon.jx3CultivationOnly=true', '-DmirrorMoon.productionValidation=true']
if args.mode == 'nativeAssistant':
    properties = ['-Xmx3G', '-Dfile.encoding=UTF-8', '-DmirrorMoon.forms=jx3',
                  '-DmirrorMoon.jx3EmbeddedOnly=true', '-DmirrorMoon.jx3AssistantOnly=true',
                  '-DmirrorMoon.productionValidation=true']
if args.mode == 'nativePresets':
    properties = ['-Xmx3G', '-Dfile.encoding=UTF-8', '-DmirrorMoon.forms=jx3',
                  '-DmirrorMoon.jx3EmbeddedOnly=true', '-DmirrorMoon.jx3PresetsOnly=true',
                  '-DmirrorMoon.productionValidation=true']
if args.mode == 'nativeTalentPlan':
    properties = ['-Xmx3G', '-Dfile.encoding=UTF-8', '-DmirrorMoon.forms=jx3',
                  '-DmirrorMoon.jx3EmbeddedOnly=true', '-DmirrorMoon.jx3TalentPlanOnly=true',
                  '-DmirrorMoon.productionValidation=true']
if args.mode == 'nativeTalentApply':
    properties = ['-Xmx3G', '-Dfile.encoding=UTF-8', '-DmirrorMoon.forms=jx3',
                  '-DmirrorMoon.jx3EmbeddedOnly=true', '-DmirrorMoon.jx3TalentApplyOnly=true',
                  '-DmirrorMoon.productionValidation=true']
if args.mode == 'nativeSkillGuide':
    properties = ['-Xmx3G', '-Dfile.encoding=UTF-8', '-DmirrorMoon.forms=jx3',
                  '-DmirrorMoon.jx3EmbeddedOnly=true', '-DmirrorMoon.jx3SkillGuideOnly=true',
                  '-DmirrorMoon.productionValidation=true']
if args.mode == 'nativeCastbar':
    properties = ['-Xmx3G', '-Dfile.encoding=UTF-8', '-DmirrorMoon.forms=jx3',
                  '-DmirrorMoon.jx3EmbeddedOnly=true', '-DmirrorMoon.jx3CastbarOnly=true',
                  '-DmirrorMoon.productionValidation=true']
if args.mode == 'nativeAssistantPlayback':
    properties = ['-Xmx3G', '-Dfile.encoding=UTF-8', '-DmirrorMoon.forms=jx3',
                  '-DmirrorMoon.jx3EmbeddedOnly=true', '-DmirrorMoon.jx3AssistantPlaybackOnly=true',
                  '-DmirrorMoon.productionValidation=true']
if args.mode == 'itemMenu':
    properties = ['-Xmx3G', '-Dfile.encoding=UTF-8', '-DmirrorMoon.forms=jx3',
                  '-DmirrorMoon.jx3ItemMenuOnly=true', '-DmirrorMoon.productionValidation=true']
if args.mode in ('mixedHost', 'mixedPeer'):
    if args.network_root is None:
        raise RuntimeError('The mixed-talent TCP check requires --network-root')
    properties = ['-Xmx3G', '-Dfile.encoding=UTF-8', '-DmirrorMoon.productionValidation=true',
                  '-DmirrorMoon.jx3MixedNetwork=' + ('host' if args.mode == 'mixedHost' else 'peer'),
                  '-DmirrorMoon.jx3MixedNetworkRoot=' + str(args.network_root.resolve())]
    if args.mode == 'mixedHost':
        properties += ['-DmirrorMoon.forms=jx3', '-DmirrorMoon.jx3NetworkOnly=true']
if args.mode in ('shopHost', 'shopPeer'):
    if args.network_root is None:
        raise RuntimeError('The shop TCP check requires --network-root')
    properties = ['-Xmx3G', '-Dfile.encoding=UTF-8', '-DmirrorMoon.productionValidation=true',
                  '-DmirrorMoon.jx3ShopNetwork=' + ('host' if args.mode == 'shopHost' else 'peer'),
                  '-DmirrorMoon.jx3ShopNetworkRoot=' + str(args.network_root.resolve())]
    if args.mode == 'shopHost':
        properties += ['-DmirrorMoon.forms=jx3', '-DmirrorMoon.jx3NetworkOnly=true']
if args.mode in ('bankHost', 'bankPeer'):
    if args.network_root is None:
        raise RuntimeError('The bank/chat/party TCP check requires --network-root')
    properties = ['-Xmx3G', '-Dfile.encoding=UTF-8', '-DmirrorMoon.productionValidation=true',
                  '-DmirrorMoon.jx3Network=' + ('host' if args.mode == 'bankHost' else 'peer'),
                  '-DmirrorMoon.jx3ChatNetwork=true',
                  '-DmirrorMoon.jx3NetworkRoot=' + str(args.network_root.resolve())]
    if args.mode == 'bankHost':
        properties += ['-DmirrorMoon.forms=jx3', '-DmirrorMoon.jx3NetworkOnly=true']
if args.mode in ('partyHost', 'partyPeer'):
    if args.network_root is None:
        raise RuntimeError('The party TCP check requires --network-root')
    properties = ['-Xmx3G', '-Dfile.encoding=UTF-8', '-DmirrorMoon.productionValidation=true',
                  '-DmirrorMoon.jx3PartyNetwork=' + ('host' if args.mode == 'partyHost' else 'peer'),
                  '-DmirrorMoon.jx3PartyNetworkRoot=' + str(args.network_root.resolve())]
    if args.mode == 'partyHost':
        properties += ['-DmirrorMoon.forms=jx3', '-DmirrorMoon.jx3NetworkOnly=true']
if args.mode in ('kungfuHost', 'kungfuPeer'):
    if args.network_root is None:
        raise RuntimeError('The heart TCP check requires --network-root')
    properties = ['-Xmx3G', '-Dfile.encoding=UTF-8', '-DmirrorMoon.productionValidation=true',
                  '-DmirrorMoon.jx3KungfuNetwork=' + ('host' if args.mode == 'kungfuHost' else 'peer'),
                  '-DmirrorMoon.jx3KungfuNetworkRoot=' + str(args.network_root.resolve())]
    if args.mode == 'kungfuHost':
        properties += ['-DmirrorMoon.forms=jx3', '-DmirrorMoon.jx3NetworkOnly=true']
jvm = arguments(vanilla['arguments']['jvm']) + arguments(forge['arguments']['jvm'])
game = arguments(vanilla['arguments']['game']) + arguments(forge['arguments']['game']) + ['--width', '1440', '--height', '900']
print('Starting isolated production Forge with '+source.name, flush=True)
raise SystemExit(subprocess.call([str(args.java)] + properties + jvm + [forge['mainClass']] + game, cwd=root))
