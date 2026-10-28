package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.client.ControlMode;
import com.ultimate_kevin.mirror_moon_engine.config.Config;
import com.ultimate_kevin.mirror_moon_engine.mixin.KeyboardInputAccessor;
import com.ultimate_kevin.mirror_moon_engine.mixin.MouseInputAccessor;
import com.ultimate_kevin.mirror_moon_engine.mod.Mod;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.*;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.Enchantments;
import org.lwjgl.glfw.GLFW;
import java.nio.file.Files;
import java.util.*;
import java.util.function.Consumer;
import static com.ultimate_kevin.mirror_moon_engine.rpg.client.Jx3KungfuValidation.*;

/** Actual native controls and server inventories; all fixtures are opt-in and excluded from releases. */
public final class Jx3PresetValidation {
    static final String TALENT="mirror_moon_engine:jx3_preset_talent";
    private static SkillDefinition originalFeeTalent;
    private static PlayerProgress.Character beforeNativeFee;
    private static int oldScale;
    private static HudLayout oldHud;
    private static ControlMode oldMode;
    private static boolean oldCamera;
    private static List<ItemStack> gearOne,gearTwo;
    private static double walkX,walkZ;
    private static float yaw;
    private static final List<EquipmentSlot> SLOTS=List.of(EquipmentSlot.HEAD,EquipmentSlot.CHEST,EquipmentSlot.LEGS,EquipmentSlot.FEET,EquipmentSlot.MAINHAND,EquipmentSlot.OFFHAND);
    private static void check(boolean pass,String message){if(!pass)throw new IllegalStateException(message);}
    private static void server(Consumer<net.minecraft.server.level.ServerPlayer> action)throws Exception{var mc=Minecraft.getInstance();mc.getSingleplayerServer().submit(()->{action.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID()));return null;}).get();}
    private static ItemStack item(Item kind,String owner){var stack=new ItemStack(kind);stack.getOrCreateTag().putString("preset_owner",owner);if(stack.isDamageableItem())stack.setDamageValue(9);return stack;}
    private static List<ItemStack> worn(net.minecraft.server.level.ServerPlayer p){return SLOTS.stream().map(s->p.getItemBySlot(s).copy()).toList();}
    private static boolean sameWorn(net.minecraft.server.level.ServerPlayer p,List<ItemStack> expected){for(int i=0;i<SLOTS.size();i++)if(!ItemStack.matches(expected.get(i),p.getItemBySlot(SLOTS.get(i))))return false;return true;}
    private static void pointer(double x,double y){var mc=Minecraft.getInstance();var mouse=(MouseInputAccessor)mc.mouseHandler;double px=x*mc.getWindow().getScreenWidth()/mc.getWindow().getGuiScaledWidth(),py=y*mc.getWindow().getScreenHeight()/mc.getWindow().getGuiScaledHeight();mouse.mirrorMoon$onMove(mc.getWindow().getWindow(),px,py);mouse.mirrorMoon$onMove(mc.getWindow().getWindow(),px,py);}
    private static void mouse(int button,boolean down){var mc=Minecraft.getInstance();((MouseInputAccessor)mc.mouseHandler).mirrorMoon$onPress(mc.getWindow().getWindow(),button,down?GLFW.GLFW_PRESS:GLFW.GLFW_RELEASE,0);}
    static void key(int key,boolean down){var mc=Minecraft.getInstance();((KeyboardInputAccessor)mc.keyboardHandler).mirrorMoon$keyPress(mc.getWindow().getWindow(),key,0,down?GLFW.GLFW_PRESS:GLFW.GLFW_RELEASE,0);}
    private static void click(Jx3Layout.Rect r){Jx3MainbarValidation.click(r,0);}
    private static Jx3CharacterScreen character(){check(Minecraft.getInstance().screen instanceof Jx3CharacterScreen,"Actual character window missing");return (Jx3CharacterScreen)Minecraft.getInstance().screen;}
    private static Jx3KungfuBindingScreen binding(){check(Minecraft.getInstance().screen instanceof Jx3KungfuBindingScreen,"Actual full preset window missing");return (Jx3KungfuBindingScreen)Minecraft.getInstance().screen;}
    private static Jx3KungfuPopupScreen popup(){check(Minecraft.getInstance().screen instanceof Jx3KungfuPopupScreen,"Actual mainbar preset list missing");return (Jx3KungfuPopupScreen)Minecraft.getInstance().screen;}
    static void preparePreset(net.minecraft.server.level.ServerPlayer p){
        prepare(p);var r=RpgServer.get(p.server);var c=r.character(p);c.skillRanks.put(B,1);seedEquipmentAndTalent(p);c.loadout.set(64,MEMBER);check(r.reload(),"Preset fixture library reload failed");r.syncProgress(p);
    }
    static void seedEquipmentAndTalent(net.minecraft.server.level.ServerPlayer p){
        var r=RpgServer.get(p.server);var c=r.character(p);c.stats.level=130;c.talents.clear();c.talentPlans.clear();c.heartTalentPlans.clear();
        var talent=new SkillDefinition();talent.id=TALENT;talent.name="预设回归奇穴";talent.growth.talentGroup="preset_native";talent.ui.iconId=633;talent.ui.schoolId=1;talent.ui.mountKungfuId=10026;
        try{r.library.publish(talent,r.library.revision(talent.id));}catch(Exception failure){throw new IllegalStateException(failure);}
        c.talentPlans.put(5,new LinkedHashMap<>(Map.of(talent.growth.talentKey(),talent.id)));
        p.getPersistentData().getCompound(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG).remove(RpgEquipmentSets.KEY);
        var helm=item(Items.DIAMOND_HELMET,p.getUUID()+":one");helm.enchant(Enchantments.UNBREAKING,2);
        p.setItemSlot(EquipmentSlot.HEAD,helm);p.setItemSlot(EquipmentSlot.MAINHAND,item(Items.DIAMOND_SWORD,p.getUUID()+":one-hand"));gearOne=worn(p);
        var change=RpgEquipmentSets.prepare(p,2,1,0);check(change.valid(),change.failure());change.commit().run();
        p.setItemSlot(EquipmentSlot.HEAD,item(Items.IRON_HELMET,p.getUUID()+":two"));p.setItemSlot(EquipmentSlot.MAINHAND,item(Items.GOLDEN_SWORD,p.getUUID()+":two-hand"));gearTwo=worn(p);
        change=RpgEquipmentSets.prepare(p,1,2,1);check(change.valid(),change.failure());change.commit().run();
    }
    public static boolean tick(int tick,Consumer<String> shot)throws Exception{
        var mc=Minecraft.getInstance();
        if(tick==20){oldScale=mc.options.guiScale().get();oldHud=SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(HudSettings.get()),HudLayout.class);oldMode=Config.GSON.instance().controlMode;oldCamera=Mod.enabled;Mod.enabled=true;Config.GSON.instance().controlMode=ControlMode.TRADITIONAL;if(mc.screen!=null)mc.screen.onClose();mc.options.guiScale().set(2);mc.resizeDisplay();HudSettings.get().actionBarPage=1;HudSettings.get().numberKeys=true;server(Jx3PresetValidation::preparePreset);Files.deleteIfExists(mc.gameDirectory.toPath().getParent().resolve("build/jx3-presets-client-result.txt"));}
        if(tick==55){check(Jx3CombatPresets.equipmentActive()==1&&Jx3KungfuBindingScreen.ready(),"Equipment/original text did not synchronize");mc.setScreen(new Jx3CharacterScreen(mc.player));}
        if(tick==65)shot.accept("jx3-presets-character-set-one-gui2.png");
        if(tick==70)click(character().equipmentHit(2));
        if(tick==90){check(Jx3CombatPresets.equipmentActive()==2&&mc.player.getItemBySlot(EquipmentSlot.HEAD).is(Items.IRON_HELMET),"Original character tab did not switch real server equipment");shot.accept("jx3-presets-character-set-two-gui2.png");}
        if(tick==95)click(character().equipmentHit(1));
        if(tick==115){check(Jx3CombatPresets.equipmentActive()==1,"Character tab did not restore set one");server(p->check(sameWorn(p,gearOne),"Character switch changed original item NBT"));mc.screen.onClose();}
        if(tick==120)Jx3MainbarValidation.click(Jx3MainbarValidation.control("Btn_setting"),0);
        if(tick==130){binding();yaw=Mod.yaw;pointer(2,mc.getWindow().getGuiScaledHeight()/2d);mouse(1,true);pointer(30,mc.getWindow().getGuiScaledHeight()/2d-18);check(Jx3ScreenCamera.dragging(),"Full presets blocked background camera");}
        if(tick==134){mouse(1,false);check(!Jx3ScreenCamera.dragging()&&Math.abs(net.minecraft.util.Mth.wrapDegrees(Mod.yaw-yaw))>.1,"Full presets camera did not rotate/release");}
        if(tick==135){shot.accept("jx3-presets-original-full-window-gui2.png");walkX=mc.player.getX();walkZ=mc.player.getZ();key(GLFW.GLFW_KEY_W,true);}
        if(tick==140){key(GLFW.GLFW_KEY_W,false);check(Math.hypot(mc.player.getX()-walkX,mc.player.getZ()-walkZ)>.1,"Full presets blocked movement");click(binding().planHit(6));}
        if(tick==145)click(binding().planHeartHit(A));
        if(tick==150)click(binding().talentHit(2));
        if(tick==152){check(binding().draft().talent()==2,"Empty per-heart numbered plan was incorrectly disabled");click(binding().talentHit(5));}
        if(tick==155)click(binding().equipmentHit(2));
        if(tick==160)click(binding().nameHit());
        if(tick==165)shot.accept("jx3-presets-original-six-name-menu.png");
        if(tick==170)click(binding().pageChoiceHit(5));
        if(tick==175)click(binding().presetPageHit());
        if(tick==180)shot.accept("jx3-presets-original-page-menu.png");
        if(tick==185)click(binding().pageChoiceHit(4));
        if(tick==190)shot.accept("jx3-presets-sixth-plan-draft.png");
        if(tick==195){check(binding().draft().equals(new CombatPreset(A,2,5,5,5)),"Native reference controls did not compose exact five-field tuple");server(p->{var c=RpgServer.get(p.server).character(p);check(c.activeKungfu.isEmpty()&&c.combatPresets.isEmpty()&&c.talents.isEmpty()&&RpgEquipmentSets.active(p)==1,"Editing preset changed live gameplay");});}
        if(tick==200)click(binding().saveHit());
        if(tick==220){check(Jx3CombatPresets.preset(6).equals(new CombatPreset(A,2,5,5,5))&&Jx3CombatPresets.talentCost(6)==0&&Jx3CombatPresets.talentFailure(6).isEmpty(),"Actual save message26 or custom-plan quote not acknowledged");shot.accept("jx3-presets-sixth-plan-saved.png");click(binding().closeHit());}
        if(tick==225)Jx3MainbarValidation.click(Jx3MainbarValidation.control("Box_Kungfu"),1);
        if(tick==230)shot.accept("jx3-presets-native-mainbar-plan-six.png");
        if(tick==235)click(popup().presetHit(6));
        if(tick==255){check(mc.screen==null&&active().equals(A)&&Jx3CombatPresets.equipmentActive()==2&&HudSettings.get().actionBarPage==5&&Jx3ActionBars.boundSlot(0)==64,"Actual combined apply message28 did not update heart/gear/page");server(p->{var r=RpgServer.get(p.server);var c=r.character(p);check(sameWorn(p,gearTwo)&&c.talentPlan==5&&c.talents.equals(c.talentPlans.get(5)),"Combined apply did not use real gear/talent references");});shot.accept("jx3-presets-applied-sixth-plan.png");}
        if(tick==260){key(GLFW.GLFW_KEY_1,true);key(GLFW.GLFW_KEY_1,false);}
        if(tick==265){check(RpgClient.state.getAsJsonObject("cast").has("id"),"Combined page5 key1 did not cast real custom skill");shot.accept("jx3-presets-page-five-custom-readbar.png");}
        if(tick==285)Jx3MainbarValidation.click(Jx3MainbarValidation.control("Btn_PageDown"),0);
        if(tick==300)check(mc.player.getHealth()==13&&HudSettings.get().actionBarPage==1,"Combined cast/manual paging was overwritten by periodic preset state");
        if(tick==301)Jx3MainbarValidation.click(Jx3MainbarValidation.control("Btn_PageUp"),0);
        if(tick==305){mc.options.guiScale().set(4);mc.resizeDisplay();Jx3MainbarValidation.click(Jx3MainbarValidation.control("Btn_setting"),0);}
        if(tick==320)click(binding().planHit(6));
        if(tick==335)shot.accept("jx3-presets-original-full-window-gui4.png");
        if(tick==340)click(binding().deleteHit());
        if(tick==345)shot.accept("jx3-presets-original-delete-confirm.png");
        if(tick==350)click(binding().confirmHit(false));
        if(tick==365){check(!Jx3CombatPresets.preset(6).empty(),"Cancel deleted the saved plan");click(binding().deleteHit());}
        if(tick==380)click(binding().confirmHit(true));
        if(tick==400){check(Jx3CombatPresets.preset(6).empty()&&active().equals(A)&&Jx3CombatPresets.equipmentActive()==2&&HudSettings.get().actionBarPage==5,"Delete failed or changed active gameplay");shot.accept("jx3-presets-deleted-plan-live-state-retained.png");click(binding().closeHit());}
        if(tick==410)mc.setScreen(new Jx3CharacterScreen(mc.player));
        if(tick==420)shot.accept("jx3-presets-character-four-tabs-gui4.png");
        if(tick==425)click(character().equipmentHit(3));
        if(tick==445){check(Jx3CombatPresets.equipmentActive()==3&&mc.player.getMainHandItem().isEmpty(),"Third real set did not become empty worn equipment");click(character().equipmentHit(2));}
        if(tick==470){check(Jx3CombatPresets.equipmentActive()==2,"Second real set did not restore");click(character().equipmentHit(4));}
        if(tick==495){check(Jx3CombatPresets.equipmentActive()==4&&mc.player.getMainHandItem().isEmpty(),"Fourth native tab failed");click(character().equipmentHit(2));}
        if(tick==525){
            check(Jx3CombatPresets.equipmentActive()==2,"Final worn set not restored");
            server(p->{var r=RpgServer.get(p.server);var c=r.character(p);check(c.combatPresets.isEmpty()&&c.activeKungfu.equals(A)&&c.talentPlan==5&&c.loadout.get(0).equals(MEMBER)&&c.loadout.get(64).equals(MEMBER),"Preset operation changed unrelated skills or lost committed state");check(sameWorn(p,gearTwo)&&RpgEquipmentSets.occupied(p).equals(List.of(2,2,0,0)),"Native tab roundtrip lost/duplicated equipment NBT");check(c.copper==987&&c.coin==42&&c.cultivation==777&&r.bags.get(p).getItem(0).getCount()==7&&r.bags.get(p).getItem(0).getTag().getString("heart_owner").equals(p.getUUID().toString()),"Preset operation changed wallet or bag NBT");var data=p.server.overworld().getDataStorage().computeIfAbsent(PlayerProgress::load,PlayerProgress::new,PlayerProgress.KEY);var saved=PlayerProgress.load(data.save(new CompoundTag())).character(p.getUUID(),r.rules);check(saved.combatPresets.isEmpty()&&saved.presetPage==5&&saved.activeKungfu.equals(A),"Actual SavedData lost combined selection");});
            mc.screen.onClose();server(p->{
                var r=RpgServer.get(p.server);var c=r.character(p);
                originalFeeTalent=SkillCodec.decode(SkillCodec.encode(r.library.get(TALENT)));
                beforeNativeFee=SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(c),PlayerProgress.Character.class);
                var first=SkillCodec.decode(SkillCodec.encode(originalFeeTalent));first.ui.originalSkillId=24896;first.kungfu.required=A;
                var second=SkillCodec.decode(SkillCodec.encode(first));second.id=TALENT+"_native_second";second.name="原费用回归奇穴";second.ui.originalSkillId=30654;
                try{r.library.publish(first,r.library.revision(first.id));r.library.publish(second,r.library.revision(second.id));}catch(Exception failure){throw new IllegalStateException(failure);}
                check(r.reload(),"Native preset fee definitions did not reload");
                c.heartTalentPlans.get(A).plans.put(2,new LinkedHashMap<>(Map.of(first.growth.talentKey(),second.id)));
                c.talentPlans.put(2,new LinkedHashMap<>(Map.of(first.growth.talentKey(),first.id)));
                c.combatPresets.put(6,new CombatPreset(A,1,2,3,4));c.combatPresetRevision++;c.cultivation=299;r.syncProgress(p);
            });
        }
        if(tick==550){check(Jx3CombatPresets.talentCost(6)==300&&!Jx3CombatPresets.talentFailure(6).isEmpty(),"Native preset source300/insufficient quote missing");Jx3MainbarValidation.click(Jx3MainbarValidation.control("Box_Kungfu"),1);var hit=popup().presetHit(6);pointer(hit.x()+hit.width()/2d,hit.y()+hit.height()/2d);}
        if(tick==555)shot.accept("jx3-presets-native-fee-insufficient-tooltip-gui4.png");
        if(tick==560){click(popup().presetHit(6));com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork.CHANNEL.sendToServer(new com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork.CombatPresetApply(6,Jx3CombatPresets.revision(),A,RpgClient.REVISIONS.get(A),Jx3CombatPresets.equipmentRevision()));}
        if(tick==580)server(p->{var r=RpgServer.get(p.server);var c=r.character(p);check(c.cultivation==299&&c.talentPlan==5&&c.talents.containsValue(TALENT)&&sameWorn(p,gearTwo)&&RpgEquipmentSets.active(p)==2,"Insufficient fee changed plan/wallet/equipment");c.cultivation=777;r.syncProgress(p);});
        if(tick==600){check(Jx3CombatPresets.talentCost(6)==300&&Jx3CombatPresets.talentFailure(6).isEmpty(),"Funded original fee quote did not refresh");Jx3MainbarValidation.click(Jx3MainbarValidation.control("Box_Kungfu"),1);var hit=popup().presetHit(6);pointer(hit.x()+hit.width()/2d,hit.y()+hit.height()/2d);}
        if(tick==605)shot.accept("jx3-presets-native-fee-300-tooltip-gui4.png");
        if(tick==610)click(popup().presetHit(6));
        if(tick==635){check(Jx3CombatPresets.equipmentActive()==1&&HudSettings.get().actionBarPage==3&&Jx3CombatPresets.talentCost(6)==0,"Native combined fee/gear/page did not commit or same-plan fee did not clear");server(p->{var c=RpgServer.get(p.server).character(p);check(c.cultivation==477&&c.talentPlan==2&&c.talents.containsValue(TALENT+"_native_second")&&c.heartTalentPlans.get(A).current==2&&sameWorn(p,gearOne),"Actual original point fee or heart-owned target differs");});shot.accept("jx3-presets-native-fee-committed-gui4.png");}
        if(tick==650)Jx3MainbarValidation.click(Jx3MainbarValidation.control("Box_Kungfu"),1);
        if(tick==655)click(popup().presetHit(6));
        if(tick==680){
            server(p->{var r=RpgServer.get(p.server);var c=r.character(p);check(c.cultivation==477&&c.talentPlan==2&&sameWorn(p,gearOne),"Unchanged preset charged again or changed equipment");var data=p.server.overworld().getDataStorage().computeIfAbsent(PlayerProgress::load,PlayerProgress::new,PlayerProgress.KEY);var saved=PlayerProgress.load(data.save(new CompoundTag())).character(p.getUUID(),r.rules);check(saved.heartTalentPlans.get(A).current==2&&saved.heartTalentPlans.get(A).plans.get(2).containsValue(TALENT+"_native_second")&&saved.cultivation==477,"Native fee/heart plan did not persist");});
            server(p->{var r=RpgServer.get(p.server);r.logout(p);var c=r.character(p);
                try{r.library.publish(originalFeeTalent,r.library.revision(TALENT));r.library.delete(TALENT+"_native_second",r.library.revision(TALENT+"_native_second"));
                    for(var field:PlayerProgress.Character.class.getFields())field.set(c,field.get(beforeNativeFee));
                }catch(Exception failure){throw new IllegalStateException(failure);}
                r.login(p);check(r.reload(),"Native fee fixture definitions did not restore");r.syncProgress(p);
                check(r.library.get(TALENT).ui.originalSkillId==originalFeeTalent.ui.originalSkillId&&r.library.get(TALENT+"_native_second")==null,"Native fee bindings leaked into another validation mode");
            });
            if(mc.screen!=null)mc.screen.onClose();HudSettings.set(oldHud);HudSettings.save();Config.GSON.instance().controlMode=oldMode;Mod.enabled=oldCamera;mc.options.guiScale().set(oldScale);mc.resizeDisplay();
            Files.writeString(mc.gameDirectory.toPath().getParent().resolve("build/jx3-presets-client-result.txt"),"PASS\nProtocol40 actual native GUI2/4 ActionBarBind six-slot/five-field controls, all five per-heart plan references including empty2, save26/apply28, four real equipment pages27 and NBT, custom page5 key1 CAST/readbar/heal10->13, movement/camera, cancel/delete and SavedData. Native fee quote300 is shown in the popup; wallet299 disables the client intent and rejects a forced real packet without changing plan/gear; funded777 commits target heart-owned plan2 despite conflicting legacy plan2, deducts300 to477 and switches gear/page3; reapplying unchanged plan costs0. Real per-heart books and fees persist. Original HLSL/fidelity, remaining talent-changing entry fees, full UI, physical hardware/IME and current externalTCP remain pending.\n");return true;
        }
        return false;
    }
}
