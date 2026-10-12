package com.ultimate_kevin.mirror_moon_engine.validation;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillDefinition;
import com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgServer;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import java.nio.file.*;

/** Dedicated localhost-only fixture. Clients act over the real Minecraft/Forge connection. */
public final class Jx3NetworkServerValidation {
    private static MinecraftServer server;
    private static String applied="";
    private static final String HEAL="mirror_moon_engine:jx3_network/heal",SLOW="mirror_moon_engine:jx3_network/slow";
    private static Path directory(){return Path.of(System.getProperty("mirrorMoon.networkValidation"));}
    private static void check(boolean value,String message){if(!value)throw new IllegalStateException(message);}
    @SubscribeEvent public static void started(ServerStartedEvent event){
        if(System.getProperty("mirrorMoon.networkValidation")==null)return;server=event.getServer();
        try{
            server.getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_NATURAL_REGENERATION).set(false,server);
            server.getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_DOMOBSPAWNING).set(false,server);
            var r=RpgServer.get(server);var heal=new SkillDefinition();heal.id=HEAL;heal.name="联机治疗验收";
            heal.targetMode=SkillDefinition.TargetMode.ALLY;heal.cooldownTicks=0;heal.gcdGroup=SkillDefinition.GcdGroup.NONE;
            heal.effects.get(0).type=SkillDefinition.EffectType.HEAL;heal.effects.get(0).amount=4;heal.effects.get(0).coefficient=0;heal.effects.get(0).canCrit=false;
            r.library.publish(heal,r.library.revision(HEAL));
            var slow=new SkillDefinition();slow.id=SLOW;slow.name="联机负面状态验收";slow.targetMode=SkillDefinition.TargetMode.SELF;
            slow.gcdGroup=SkillDefinition.GcdGroup.NONE;slow.effects.get(0).type=SkillDefinition.EffectType.SLOW;
            slow.effects.get(0).recipient=SkillDefinition.Recipient.CASTER;slow.effects.get(0).duration=1200;slow.effects.get(0).amount=.2;
            r.library.publish(slow,r.library.revision(SLOW));check(r.reload(),"Dedicated library reload failed");
            Files.createDirectories(directory());Files.writeString(directory().resolve("server-ready.txt"),"READY");
        }catch(Exception error){fail(error);}
    }
    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent event){
        if(server==null||!(event.getEntity() instanceof ServerPlayer p)||!p.getGameProfile().getName().startsWith("Jx3Network"))return;
        try{
            var r=RpgServer.get(server);var board=server.getScoreboard();var team=board.getPlayerTeam("jx3_network");if(team==null)team=board.addPlayerTeam("jx3_network");
            board.addPlayerToTeam(p.getScoreboardName(),team);r.trainingReset(p);r.setRole(p,"江湖","SWORD");r.equip(p,new RpgNetwork.Equip(0,HEAL));
            p.getInventory().clearContent();boolean first=p.getGameProfile().getName().endsWith("A");
            p.connection.teleport(first?.5:3.5,-60,.5,0,0);p.setHealth(first?20:12);
            if(first){p.getInventory().setItem(9,new ItemStack(Items.DIAMOND,23));p.getInventory().setItem(11,new ItemStack(Items.DIAMOND,13));}
            p.inventoryMenu.broadcastChanges();
        }catch(Exception error){fail(error);}
    }
    private static ServerPlayer player(String name){var p=server.getPlayerList().getPlayerByName(name);check(p!=null,"Missing real network player "+name);return p;}
    private static void fail(Exception error){try{Files.writeString(directory().resolve("server-result.txt"),"FAIL "+error);}catch(Exception ignored){}com.mojang.logging.LogUtils.getLogger().error("JX3 network server fixture failed",error);}
    @SubscribeEvent public static void tick(TickEvent.ServerTickEvent event){
        if(event.phase!=TickEvent.Phase.END||server==null)return;
        try{
            var request=directory().resolve("request.txt");if(!Files.isRegularFile(request))return;
            String action=Files.readString(request).trim();if(action.equals(applied))return;
            var a=player("Jx3NetworkA");var b=player("Jx3NetworkB");var r=RpgServer.get(server);
            switch(action){
                case "health" -> {b.setHealth(5);r.equip(b,new RpgNetwork.Equip(14,SLOW));r.cast(b,new RpgNetwork.Cast(14,-1,b.getX(),b.getY(),b.getZ()));}
                case "far" -> b.connection.teleport(1000.5,-60,.5,0,0);
                case "near" -> b.connection.teleport(3.5,-60,.5,0,0);
                case "finish" -> {
                    check(server.getPlayerList().getPlayers().size()==2&&server.getPlayerList().getPlayers().stream().noneMatch(p->p instanceof net.minecraftforge.common.util.FakePlayer),"Expected two real client connections");
                    check(a.getInventory().items.stream().filter(i->i.is(Items.DIAMOND)).mapToInt(ItemStack::getCount).sum()==36&&a.inventoryMenu.getCarried().isEmpty(),"Network bag lost/duplicated diamonds");
                    check(b.getInventory().items.stream().noneMatch(i->i.is(Items.DIAMOND)),"Network bag leaked diamonds to another player");
                    check(b.getHealth()==9,"Real client healing packet was not applied exactly once");
                    Files.writeString(directory().resolve("server-result.txt"),"PASS: normal production jar on installed dedicated Forge; two actual TCP client connections, no FakePlayer; real heal5to9; per-player inventory isolation; primary inventory exactly36 diamonds, empty carried stack.\n");
                }
                default -> throw new IllegalStateException("Unknown network fixture action");
            }
            applied=action;
        }catch(Exception error){fail(error);}
    }
}
