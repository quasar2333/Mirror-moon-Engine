package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.google.gson.JsonObject;
import com.ultimate_kevin.mirror_moon_engine.mod.Mod;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgServer;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.*;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;
import java.nio.file.*;
import java.util.*;
import java.util.function.Consumer;

/** Real server entities and snapshots; separate actual-client multiplayer acceptance is still required. */
public final class Jx3PartyValidation {
    private static final List<ServerPlayer> created=new ArrayList<>();
    private static UUID nearUUID;
    private static volatile int equipSource=-1;
    private static volatile boolean prepared,serverVerified;
    private static volatile String failure="";
    private static void check(boolean value,String message){if(!value)throw new IllegalStateException(message);}
    private static ServerPlayer member(ServerPlayer viewer,ServerLevel level,String name,double x,float health){
        var player=new net.minecraftforge.common.util.FakePlayer(level,new com.mojang.authlib.GameProfile(UUID.randomUUID(),name));
        player.moveTo(x,level==viewer.level()?viewer.getY():128,viewer.getZ(),0,0);player.setNoGravity(true);
        if(level==viewer.level())viewer.connection.send(new net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket(
                net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket.Action.ADD_PLAYER,player));
        level.addNewPlayer(player);var r=RpgServer.get(viewer.server);r.trainingReset(player);player.setHealth(health);r.setRole(player,"江湖","SWORD");created.add(player);return player;
    }
    private static JsonObject near(){return RpgClient.PARTY.stream().filter(v->v.get("uuid").getAsString().equals(nearUUID.toString())||v.get("account").getAsString().equals("Jx3Near")).findFirst().orElseThrow();}
    private static void mouseNear(boolean click){
        var mc=Minecraft.getInstance();int index=RpgClient.PARTY.indexOf(near());var box=Jx3PartyFrames.cell(index);
        var rect=Jx3Hud.rectangle(HudSettings.get(),HudLayout.Part.PARTY,mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight());
        double x=rect.x()+(box.x()+box.width()/2d)*rect.scale(),y=rect.y()+(box.y()+box.height()/2d)*rect.scale();
        ((com.ultimate_kevin.mirror_moon_engine.mixin.MouseInputAccessor)mc.mouseHandler).mirrorMoon$onMove(mc.getWindow().getWindow(),
                x*mc.getWindow().getScreenWidth()/mc.getWindow().getGuiScaledWidth(),y*mc.getWindow().getScreenHeight()/mc.getWindow().getGuiScaledHeight());
        if(click)check(RpgHud.click(mc,0),"Original raid cell input was not consumed");
    }
    private static void contained(){
        var mc=Minecraft.getInstance();var r=Jx3Hud.rectangle(HudSettings.get(),HudLayout.Part.PARTY,mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight());
        var last=Jx3PartyFrames.cell(24);
        check(r.x()>=0&&r.y()>=0&&r.x()+r.width()<=mc.getWindow().getGuiScaledWidth()&&r.y()+r.height()<=mc.getWindow().getGuiScaledHeight(),"Raid window extended beyond viewport");
        check((last.y()+last.height())*r.scale()<=r.height()+.001,"Raid template last row exceeded declared hit bounds");
    }
    public static boolean tick(int tick,Consumer<String> shot) throws Exception {
        var mc=Minecraft.getInstance();
        if(tick==1300){
            mc.setScreen(null);mc.options.guiScale().set(3);mc.resizeDisplay();Mod.lockOnTarget=null;
            HudSettings.get().parts.get(HudLayout.Part.PARTY).visible=true;
            var uuid=mc.player.getUUID();mc.getSingleplayerServer().execute(()->{
                try{
                    var viewer=mc.getSingleplayerServer().getPlayerList().getPlayer(uuid);var board=viewer.getScoreboard();
                    var previous=board.getPlayerTeam("jx3_validate");if(previous!=null)board.removePlayerTeam(previous);
                    var team=board.addPlayerTeam("jx3_validate");board.addPlayerToTeam(viewer.getScoreboardName(),team);
                    var near=member(viewer,viewer.serverLevel(),"Jx3Near",viewer.getX()+3,12);nearUUID=near.getUUID();
                    RpgServer.get(viewer.server).setRole(near,"少林","SWORD");
                    member(viewer,viewer.serverLevel(),"Jx3Far",viewer.getX()+1000,7);
                    member(viewer,viewer.server.getLevel(net.minecraft.world.level.Level.NETHER),"Jx3Other",0,9);
                    for(var player:created)board.addPlayerToTeam(player.getScoreboardName(),team);board.addPlayerToTeam("Jx3Offline",team);
                    var r=RpgServer.get(viewer.server);var s=new SkillDefinition();s.id="mirror_moon_engine:jx3_validation/party_slow";s.name="团队状态验收";
                    s.targetMode=SkillDefinition.TargetMode.SELF;s.requireFacing=false;s.range=16;s.costs.clear();s.gcdGroup=SkillDefinition.GcdGroup.NONE;
                    s.effects.get(0).type=SkillDefinition.EffectType.SLOW;s.effects.get(0).recipient=SkillDefinition.Recipient.CASTER;s.effects.get(0).duration=300;s.effects.get(0).amount=.2;
                    r.library.publish(s,r.library.revision(s.id));check(r.reload(),"Party test library reload failed");r.equip(near,new RpgNetwork.Equip(14,s.id));prepared=true;
                }catch(Exception error){failure=error.toString();}
            });
        }
        if(tick==1340){check(prepared&&failure.isEmpty(),"Party server preparation failed: "+failure);check(Jx3PartyFrames.ready()&&RpgClient.PARTY.size()==5,"Real party snapshot did not synchronize");
            check("role/force_1".equals(Jx3UiSkin.roleSprite(near().get("role").getAsString(),near().get("roleIcon").getAsString()))
                    &&Jx3UiSkin.has("role/force_1"),"Actual Shaolin role did not resolve to its original ForceUI frame");
            check(Jx3UiSkin.roleSprite("实际职业","SWORD")==null,"Unmapped custom role was assigned an unrelated school icon");
            contained();shot.accept("jx3-original-raid-members.png");}
        if(tick==1350){mouseNear(true);check(Mod.lockOnTarget!=null&&Mod.lockOnTarget.getUUID().equals(nearUUID),"Original raid click did not select its actual player entity");}
        if(tick==1360){var uuid=mc.player.getUUID();mc.getSingleplayerServer().execute(()->{var viewer=mc.getSingleplayerServer().getPlayerList().getPlayer(uuid);created.get(0).setHealth(5);var r=RpgServer.get(viewer.server);r.setRole(created.get(0),"纯阳","SWORD");r.watch(viewer,created.get(0).getId(),-1);});}
        if(tick==1380){
            check(near().get("health").getAsFloat()==5,"Actual teammate health change did not reach the original cell");
            check("role/force_4".equals(Jx3UiSkin.roleSprite(near().get("role").getAsString(),near().get("roleIcon").getAsString())),"Server profession change did not synchronize to the original icon");
            // A negative effect cannot harm an allied player. Use a legitimate self-effect on the
            // actual teammate instead of weakening friendly-fire checks to make this fixture pass.
            mc.getSingleplayerServer().execute(()->{var player=created.get(0);RpgServer.get(player.server).cast(player,
                    new RpgNetwork.Cast(14,-1,player.getX(),player.getY(),player.getZ()));});
        }
        if(tick==1400){check(near().getAsJsonArray("buffs").asList().stream().map(com.google.gson.JsonElement::getAsJsonObject).anyMatch(b->b.get("type").getAsString().equals("SLOW")),"Real server skill debuff did not synchronize to teammate UI: "+RpgClient.message);mouseNear(false);shot.accept("jx3-original-raid-selected-debuff.png");}
        if(tick==1420){GLFW.glfwSetWindowSize(mc.getWindow().getWindow(),960,600);mc.options.guiScale().set(4);mc.resizeDisplay();}
        if(tick==1440){contained();mouseNear(false);shot.accept("jx3-original-raid-scale4.png");}
        if(tick==1460){mc.getSingleplayerServer().execute(()->{var player=created.get(0);RpgServer.get(player.server).logout(player);player.discard();});}
        if(tick==1480){check(!near().get("online").getAsBoolean()&&near().get("entity").getAsInt()==-1,"Offline teammate kept a stale live entity ID");Mod.lockOnTarget=null;mouseNear(true);check(Mod.lockOnTarget==null,"Offline original cell selected a stale/reused entity");shot.accept("jx3-original-raid-offline.png");}
        if(tick==1500){
            var uuid=mc.player.getUUID();mc.getSingleplayerServer().execute(()->{
                var viewer=mc.getSingleplayerServer().getPlayerList().getPlayer(uuid);var r=RpgServer.get(viewer.server);var board=viewer.getScoreboard();board.removePlayerTeam(board.getPlayerTeam("jx3_validate"));
                for(var player:created){r.logout(player);player.discard();}
                serverVerified=viewer.getInventory().items.stream().filter(i->i.is(net.minecraft.world.item.Items.DIAMOND)).mapToInt(net.minecraft.world.item.ItemStack::getCount).sum()==36&&viewer.inventoryMenu.getCarried().isEmpty();
            });
        }
        if(tick==1530){
            check(serverVerified&&RpgClient.PARTY.isEmpty(),"Party cleanup/synchronization or inventory conservation failed");
            Files.writeString(mc.gameDirectory.toPath().toAbsolutePath().normalize().getParent().resolve("build/jx3-backpack-client-result.txt"),
                    "\nOriginal raid stage PASS: RaidPanel/RaidPanelItem original artwork/layout; five real server roster entries including distant/offline/other-dimension members; actual tracked-player selection through game input callback; real health 12->5; real skill SLOW debuff and tooltip; original ForceUI school icons follow server role Shaolin->Chunyang; unmapped custom role cannot inherit an unrelated school icon; viewport/scale4 bounds; offline entry cannot select a stale entity; leaving team clears roster; server conserved 36 diamonds.\nStill pending: full original Kungfu skill/role binding, selecting unloaded distant players, actual two-client multiplayer, original-game comparison and full original raid management controls.\n",StandardOpenOption.APPEND);
            return false;
        }
        if(tick==1540){var uuid=mc.player.getUUID();mc.getSingleplayerServer().execute(()->{
            var p=mc.getSingleplayerServer().getPlayerList().getPlayer(uuid);
            for(int i=9;i<36;i++)if(p.getInventory().getItem(i).isEmpty()){
                equipSource=i;p.getInventory().setItem(i,p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST));
                p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST,net.minecraft.world.item.ItemStack.EMPTY);p.inventoryMenu.broadcastChanges();break;
            }
        });}
        if(tick==1560){
            check(equipSource>=9&&mc.player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).isEmpty(),"Right-click armor fixture did not synchronize");
            mc.setScreen(RpgInventoryScreen.create(mc.player));var s=(Jx3BackpackScreen)mc.screen;
            var slot=s.getMenu().slots.stream().filter(v->v.container==mc.player.getInventory()&&v.getContainerSlot()==equipSource).findFirst().orElseThrow();
            double x=s.screenCoordinate(s.getGuiLeft()+slot.x+8),y=s.screenCoordinate(s.getGuiTop()+slot.y+8);s.mouseClicked(x,y,1);s.mouseReleased(x,y,1);
        }
        if(tick==1590){
            check(mc.player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).is(net.minecraft.world.item.Items.IRON_CHESTPLATE)
                    &&mc.player.getInventory().getItem(equipSource).isEmpty()&&((Jx3BackpackScreen)mc.screen).getMenu().getCarried().isEmpty(),"Original right-click did not equip the actual server armor: "+RpgClient.message);
            mc.setScreen(CharacterScreen.create());shot.accept("jx3-original-right-click-equipped.png");
        }
        if(tick==1620){
            var uuid=mc.player.getUUID();mc.getSingleplayerServer().execute(()->{var p=mc.getSingleplayerServer().getPlayerList().getPlayer(uuid);
                int armor=p.getInventory().items.stream().filter(i->i.is(net.minecraft.world.item.Items.IRON_CHESTPLATE)).mapToInt(net.minecraft.world.item.ItemStack::getCount).sum()
                        +p.getInventory().armor.stream().filter(i->i.is(net.minecraft.world.item.Items.IRON_CHESTPLATE)).mapToInt(net.minecraft.world.item.ItemStack::getCount).sum();
                serverVerified=armor==1&&p.getInventory().items.stream().filter(i->i.is(net.minecraft.world.item.Items.DIAMOND)).mapToInt(net.minecraft.world.item.ItemStack::getCount).sum()==36&&p.inventoryMenu.getCarried().isEmpty();
            });
        }
        if(tick==1650){check(serverVerified,"Right-click equip lost/duplicated armor or bag items");
            Files.writeString(mc.gameDirectory.toPath().toAbsolutePath().normalize().getParent().resolve("build/jx3-backpack-client-result.txt"),
                    "\nOriginal right-click equipment stage PASS: source DoItemRButtonClick/OnUseItem behavior; native original bag right-click packet equipped actual chest armor; original character panel shows it; server has exactly one chestplate and 36 diamonds, empty carried stack. Books, consumables, context menu and full original bag click behavior remain pending.\n",StandardOpenOption.APPEND);return true;
        }
        return false;
    }
}
