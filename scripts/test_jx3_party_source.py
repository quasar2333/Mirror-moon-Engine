"""Original team controls and labels, inspected without executing client Lua."""
import os
from pathlib import Path
import unittest
from analyze_jx3_lua51 import Reader
from map_jx3_presets import original_party_strings

ROOT=Path(os.environ['JX3_MATERIAL_RESOURCES']) if os.environ.get('JX3_MATERIAL_RESOURCES') else None


@unittest.skipUnless(ROOT is not None,'Original private client resources are required')
class OriginalPartySourceTests(unittest.TestCase):
    def reader(self,name):
        r=Reader((ROOT/name).read_bytes());r.function();return r

    def test_group_names_are_five_literal_setlist_strings_and_native_actions_are_preserved(self):
        result=original_party_strings(ROOT)
        self.assertFalse(result['luaExecuted'])
        self.assertEqual({1:'队伍一',2:'队伍二',3:'队伍三',4:'队伍四',5:'队伍五'},result['fields']['tRaidMenuCheck'])
        self.assertEqual('移交队长',result['fields']['STR_TEAMMATE_CHANGE_PARTY_LEADER'])
        self.assertEqual('开除队友',result['fields']['STR_TEAMMATE_KICKOUT_MENBER'])
        self.assertEqual('移动至小队',result['fields']['STR_RAID_MENU_CHANG_GROUP'])
        self.assertIn('<link 0>',result['fields']['STR_PLAYER_INVITE_PARTY'])

    def test_raid_member_menu_checks_leader_before_adding_group_controls(self):
        r=self.reader('UI/Config/Default/RaidPanel.lua')
        f=next(f for f in r.prototypes if f['definition']=='OnItemRButtonClick')
        for key in ['GetAuthorityInfo','TEAM_AUTHORITY_TYPE','LEADER','InsertChangeGroupMenu','InsertTeammateMenu','PopupMenu']:
            self.assertIn(key,f['stringConstants'])
        self.assertLess(f['stringConstants'].index('LEADER'),f['stringConstants'].index('InsertChangeGroupMenu'))
        leave=self.reader('UI/Config/Default/Teammate.lua')
        f=next(f for f in leave.prototypes if f['definition']=='LeaveTeam')
        self.assertIn('STR_LEAVE_TEAM_SURE',f['stringConstants'])
        self.assertIn('MessageBox',f['globalReads'])

    def test_disabled_popup_rows_use_original_font_scheme_161(self):
        r=self.reader('UI/Script/PopupMenu.lua');code,k=r.bytecode[0]
        pc=next(pc for pc,v in enumerate(code) if v&63==7 and k[v>>14]=='POPUPMENU_DISABLE_FONT')
        declaration=code[pc-1]
        self.assertEqual(1,declaration&63)
        self.assertEqual((code[pc]>>6)&255,(declaration>>6)&255)
        self.assertEqual(161,k[declaration>>14])


if __name__=='__main__':unittest.main()
