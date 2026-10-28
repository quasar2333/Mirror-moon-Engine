package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.mixin.MouseInputAccessor;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.*;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;
import java.nio.file.Files;
import java.util.List;
import java.util.function.Consumer;

/** Original heart controls plus real server progression, casts and persistence. Excluded from release. */
public final class Jx3KungfuValidation {
    static final String A="mirror_moon_engine:jx3_heart_a",B="mirror_moon_engine:jx3_heart_b",MEMBER="mirror_moon_engine:jx3_heart_member",LEGACY="mirror_moon_engine:jx3_heart_legacy";
    private static int oldScale,staleRevision;
    private static void check(boolean value,String message){if(!value)throw new IllegalStateException(message);}
    static SkillDefinition heart(String id,int mount,boolean learned){var s=new SkillDefinition();s.id=id;s.name=mount==10026?"傲血战意":"铁牢律";s.ui.schoolId=1;s.ui.mountKungfuId=mount;s.ui.iconId=mount==10026?633:632;s.kungfu.mountId=mount;s.effects.clear();s.targetMode=SkillDefinition.TargetMode.SELF;s.participatesInGcd=false;s.cooldownTicks=100;s.growth.initiallyLearned=learned;s.growth.learnCost=17;s.growth.minimumLevel=10;return s;}
    static void prepare(net.minecraft.server.level.ServerPlayer p){
        var r=RpgServer.get(p.server);var a=heart(A,10026,true);var b=heart(B,10062,false);var member=new SkillDefinition();member.id=MEMBER;member.name="心法自定义运功";member.ui.schoolId=1;member.ui.mountKungfuId=10026;member.ui.kungfuId=10017;member.ui.iconId=633;member.kungfu.required=A;member.castMode=SkillDefinition.CastMode.CAST;member.castTicks=20;member.durationTicks=1;member.targetMode=SkillDefinition.TargetMode.SELF;member.participatesInGcd=false;member.cooldownTicks=100;var fx=member.effects.get(0);fx.type=SkillDefinition.EffectType.HEAL;fx.recipient=SkillDefinition.Recipient.CASTER;fx.amount=3;fx.coefficient=0;fx.canCrit=false;
        var legacy=SkillCodec.copy(member);legacy.id=LEGACY;legacy.name="原有自定义治疗";legacy.kungfu.required="";legacy.ui.mountKungfuId=10062;legacy.castMode=SkillDefinition.CastMode.INSTANT;legacy.castTicks=0;legacy.effects.get(0).amount=2;
        try{for(var s:List.of(a,b,member,legacy))r.library.publish(s,r.library.revision(s.id));}catch(Exception ex){throw new IllegalStateException(ex);}
        var c=r.character(p);c.activeKungfu="";c.kungfuBarPages.clear();c.combatPresets.clear();c.combatPresetRevision=0;c.presetPage=0;c.presetPageSequence=0;c.stats.level=20;c.skillRanks.remove(A);c.skillRanks.put(B,0);c.cultivation=777;c.copper=987;c.coin=42;c.loadout=Jx3ActionBarSlots.empty();c.itemShortcuts.clear();c.loadout.set(0,MEMBER);p.getInventory().clearContent();p.getPersistentData().getCompound(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG).remove(RpgEquipmentSets.KEY);var bag=r.bags.initialize(p);bag.clearContent();var item=new ItemStack(Items.APPLE,7);item.getOrCreateTag().putString("heart_owner",p.getUUID().toString());bag.setItem(0,item);
        p.server.getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_NATURAL_REGENERATION).set(false,p.server);r.trainingReset(p);p.setHealth(10);check(r.reload(),"Heart fixture reload failed");r.syncProgress(p);
    }
    private static void server(Consumer<net.minecraft.server.level.ServerPlayer> action)throws Exception{var mc=Minecraft.getInstance();mc.getSingleplayerServer().submit(()->{action.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID()));return null;}).get();}
    private static Jx3SkillScreen screen(){check(Minecraft.getInstance().screen instanceof Jx3SkillScreen,"Original martial window missing");return (Jx3SkillScreen)Minecraft.getInstance().screen;}
    static String active(){return RpgClient.state.getAsJsonObject("kungfu").get("active").getAsString();}
    static void click(Jx3Layout.Rect r){var mc=Minecraft.getInstance();((MouseInputAccessor)mc.mouseHandler).mirrorMoon$onMove(mc.getWindow().getWindow(),(r.x()+r.width()/2d)*mc.getWindow().getScreenWidth()/mc.getWindow().getGuiScaledWidth(),(r.y()+r.height()/2d)*mc.getWindow().getScreenHeight()/mc.getWindow().getGuiScaledHeight());((MouseInputAccessor)mc.mouseHandler).mirrorMoon$onPress(mc.getWindow().getWindow(),0,GLFW.GLFW_PRESS,0);((MouseInputAccessor)mc.mouseHandler).mirrorMoon$onPress(mc.getWindow().getWindow(),0,GLFW.GLFW_RELEASE,0);}
    public static boolean tick(int tick,Consumer<String> shot)throws Exception{
        var mc=Minecraft.getInstance();
        if(tick==20){oldScale=mc.options.guiScale().get();if(mc.screen!=null)mc.screen.onClose();mc.options.guiScale().set(2);mc.resizeDisplay();server(Jx3KungfuValidation::prepare);}
        if(tick==55)mc.setScreen(new Jx3SkillScreen(A));
        if(tick==65){check(screen().heartActivationEnabled()&&active().isEmpty(),"Learned heart activation not available");shot.accept("jx3-heart-available-gui2.png");}
        if(tick==70)click(screen().heartActivationHit());
        if(tick==90){check(active().equals(A)&&!screen().heartActivationEnabled(),"Original activation did not acknowledge current heart");click(screen().heartHit());}
        if(tick==100)shot.accept("jx3-heart-original-card-list-locked.png");
        if(tick==105)click(screen().heartChoiceHit(1));
        if(tick==110){check(screen().selectedHeart().equals("铁牢律")&&!screen().heartActivationEnabled()&&active().equals(A),"Browsing/unlearned heart changed active server heart");click(screen().heartActivationHit());}
        if(tick==120)server(p->{var r=RpgServer.get(p.server);check(r.learn(p,B,false)&&r.character(p).activeKungfu.equals(A),"Learning auto-equipped or failed the second heart");});
        if(tick==135)shot.accept("jx3-heart-learned-can-activate.png");
        if(tick==140){check(screen().heartActivationEnabled()&&RpgClient.state.get("cultivation").getAsLong()==760,"Learned heart not synchronized");click(screen().heartActivationHit());}
        if(tick==160)check(active().equals(B)&&screen().selectedHeart().equals("铁牢律")&&!SkillBookScreen.active(RpgClient.LIBRARY.get(MEMBER)),"Actual mount did not update heart/member state");
        if(tick==165)RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.Cast(0,-1,0,0,0));
        if(tick==175){check(mc.player.getHealth()==10,"Inactive member executed");RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.Equip(0,LEGACY));}
        if(tick==185)RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.Cast(0,-1,0,0,0));
        if(tick==205){check(mc.player.getHealth()==12,"Old custom skill no longer works under another heart");click(screen().heartHit());}
        if(tick==215)click(screen().heartChoiceActivationHit(0));
        if(tick==235){check(active().equals(A)&&screen().selectedHeart().equals("傲血战意"),"Popup activation did not select actual mounted heart");RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.Equip(0,MEMBER));}
        if(tick==250)RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.Cast(0,-1,0,0,0));
        if(tick==255){check(RpgClient.state.getAsJsonObject("cast").has("id"),"Custom member cast did not produce actual read bar");RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.ActivateKungfu(B,A,RpgClient.REVISIONS.get(B)));shot.accept("jx3-heart-custom-skill-readbar.png");}
        if(tick==265)check(active().equals(A)&&RpgClient.state.getAsJsonObject("cast").has("id"),"Switch request interrupted or bypassed cast");
        if(tick==285)check(mc.player.getHealth()==15,"Actual member did not finish configured custom healing");
        if(tick==290)RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.ActivateKungfu(B,A,RpgClient.REVISIONS.get(B)));
        if(tick==310){check(active().equals(B)&&!SkillBookScreen.active(RpgClient.LIBRARY.get(MEMBER)),"Member remained active under other heart");server(p->{var c=RpgServer.get(p.server).character(p);check(c.clock.recovery().get(MEMBER).size()==1&&c.loadout.get(0).equals(MEMBER),"Heart switch reset cooldown/loadout");});mc.options.guiScale().set(4);mc.resizeDisplay();mc.setScreen(new Jx3SkillScreen(""));}
        if(tick==325){check(screen().selectedHeart().equals("铁牢律"),"Reopen did not choose actual mounted heart");click(screen().heartHit());}
        if(tick==330)shot.accept("jx3-heart-current-card-list-gui4.png");
        if(tick==335){click(screen().heartChoiceHit(0));staleRevision=RpgClient.REVISIONS.get(A);}
        if(tick==340)server(p->{var r=RpgServer.get(p.server);var updated=SkillCodec.copy(r.library.get(A));updated.description="Changed authoritative heart revision";try{r.library.publish(updated,r.library.revision(A));}catch(Exception ex){throw new IllegalStateException(ex);}r.syncProgress(p);});
        if(tick==345)RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.ActivateKungfu(A,B,staleRevision));
        if(tick==355){check(active().equals(B)&&!screen().heartActivationEnabled(),"Stale displayed heart revision remained usable");RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.RequestLibrary());}
        if(tick==375){check(screen().heartActivationEnabled(),"Refreshed heart definition not available");click(screen().heartActivationHit());}
        if(tick==395){check(active().equals(A)&&screen().selectedHeart().equals("傲血战意"),"Refreshed native activation failed");shot.accept("jx3-heart-current-gui4.png");}
        if(tick==405){server(p->{var r=RpgServer.get(p.server);var c=r.character(p);var data=p.server.overworld().getDataStorage().computeIfAbsent(PlayerProgress::load,PlayerProgress::new,PlayerProgress.KEY);var saved=PlayerProgress.load(data.save(new net.minecraft.nbt.CompoundTag())).character(p.getUUID(),r.rules);check(saved.activeKungfu.equals(A)&&saved.skillRanks.get(B)==1&&saved.clock.recovery().containsKey(A),"Heart state/learning/clock did not persist");check(c.cultivation==760&&c.copper==987&&c.coin==42&&r.bags.get(p).getItem(0).getCount()==7&&r.bags.get(p).getItem(0).getTag().getString("heart_owner").equals(p.getUUID().toString()),"Heart UI changed currencies or bag NBT");});mc.screen.onClose();mc.options.guiScale().set(oldScale);mc.resizeDisplay();Files.writeString(mc.gameDirectory.toPath().getParent().resolve("build/jx3-kungfu-client-result.txt"),"PASS\nProtocol "+RpgNetwork.protocolVersion()+" original heart header and36px card list, source lock/icon/start/current states, native GUI2/4 callbacks. Browsing does not equip; actual learned-heart activation, learning777->760 without auto-equip, popup activation and reopen actual heart; explicit member rejected while inactive, legacy UI-only custom skill heals10->12, active member CAST/readbar heals12->15, switching rejected during cast, member cooldown/loadout conserved, stale displayed revision rejected and refresh enabled; SavedData UUID/learning/clock and wallet/bag NBT retained. Authored custom-skill heart definitions, not original server stats/passives/quests/action-bar presets; physical input and TCP not claimed by this run.\n");return true;}
        return false;
    }
}
