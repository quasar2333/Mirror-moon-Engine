package com.ultimate_kevin.mirror_moon_engine.rpg.runtime;

import com.mojang.brigadier.arguments.*;
import com.mojang.brigadier.context.CommandContext;
import com.ultimate_kevin.mirror_moon_engine.MirrorMoonEngine;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import net.minecraft.commands.Commands;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.*;

@Mod.EventBusSubscriber(modid=MirrorMoonEngine.MOD_ID)
public final class RpgCommands {
    private static final List<String> STATS=List.of("attack","spell","defense","constitution","strength","agility","intellect","spirit","critChance","critMultiplier","critResistance","playerResistance","fixedAttack","bossBonus","haste","tenacity","level","gcdTicks");
    @SubscribeEvent public static void register(RegisterCommandsEvent event) {
        var root=Commands.literal("mirror").executes(ctx->{ctx.getSource().sendSuccess(()->Component.literal("镜月：F7 技能工坊，P 武学，1–8 施法，Shift+1–8 第二栏，Shift+U 自定义界面，X 取消运功，反引号切换目标。C 角色，E 背包。管理员：/mirror demo、encounter、stats、reward、role、money、reload。"),false);return 1;});
        root.then(Commands.literal("demo").executes(RpgCommands::placeDummy));
        root.then(Commands.literal("dummy").executes(RpgCommands::placeDummy));
        root.then(RpgMapChat.command());
        root.then(RpgRecipeBooks.command());
        root.then(Commands.literal("shop").requires(s->s.hasPermission(2))
                .then(Commands.literal("bind").then(Commands.argument("npc",EntityArgument.entity())
                        .then(Commands.argument("id",net.minecraft.commands.arguments.ResourceLocationArgument.id())
                                .suggests((ctx,b)->SharedSuggestionProvider.suggest(RpgServer.get(ctx.getSource().getServer()).shops.ids(),b))
                                .executes(ctx->{
                                    var npc=EntityArgument.getEntity(ctx,"npc");var id=net.minecraft.commands.arguments.ResourceLocationArgument.getId(ctx,"id").toString();
                                    if(!(npc instanceof LivingEntity)||npc instanceof net.minecraft.world.entity.player.Player||RpgServer.get(ctx.getSource().getServer()).shops.get(id)==null){ctx.getSource().sendFailure(Component.literal("需要有效NPC与已加载的商店"));return 0;}
                                    npc.getTags().stream().filter(t->t.startsWith(RpgShops.TAG_PREFIX)).toList().forEach(npc::removeTag);
                                    npc.addTag(RpgShops.TAG_PREFIX+id);ctx.getSource().sendSuccess(()->Component.literal("已绑定商店「"+id+"」"),false);return 1;
                                })))));
        root.then(Commands.literal("encounter").requires(s->s.hasPermission(2)).executes(ctx->{
            var p=ctx.getSource().getPlayerOrException();var level=p.serverLevel();var npc=EntityType.HUSK.create(level);if(npc==null)return 0;
            var pos=p.position().add(Vec3.directionFromRotation(0,p.getYRot()).scale(7));npc.moveTo(pos.x,pos.y,pos.z,p.getYRot()+180,0);
            if(!level.noCollision(npc)){ctx.getSource().sendFailure(Component.literal("前方空间不足"));return 0;}
            npc.setNoAi(true);npc.setSilent(true);npc.getAttribute(Attributes.MAX_HEALTH).setBaseValue(500);npc.setHealth(500);npc.setCustomName(Component.literal("剑阁 · 试练守卫"));npc.setCustomNameVisible(true);npc.addTag("mirror_moon_training");
            if(!level.addFreshEntity(npc)){ctx.getSource().sendFailure(Component.literal("试练守卫未生成，请检查服务器的实体限制"));return 0;}var runtime=RpgServer.get(p.server);runtime.npcs.configure(npc,List.of("mirror_moon_engine:four_symbols","mirror_moon_engine:sword_vortex","mirror_moon_engine:mind_shield"));
            runtime.trainingReset(p);ctx.getSource().sendSuccess(()->Component.literal("试练守卫已就位；有读条、范围攻击和护盾。可用打断、轻功和防御招式应对。"),false);return 1;
        }));
        root.then(Commands.literal("npc_clear").requires(s->s.hasPermission(2)).then(Commands.argument("npc",EntityArgument.entity()).executes(ctx->{
            var entity=EntityArgument.getEntity(ctx,"npc");if(!(entity instanceof Mob mob)){ctx.getSource().sendFailure(Component.literal("需要选择 NPC"));return 0;}
            RpgServer.get(ctx.getSource().getServer()).npcs.configure(mob,List.of());ctx.getSource().sendSuccess(()->Component.literal("已清除 NPC 招式"),false);return 1;
        })));
        root.then(Commands.literal("clear_dummies").requires(s->s.hasPermission(2)).executes(ctx->{
            var source=ctx.getSource();var p=source.getPosition();int count=0;
            for(var e:source.getLevel().getEntitiesOfClass(LivingEntity.class,new net.minecraft.world.phys.AABB(p,p).inflate(64),e->e.getTags().contains("mirror_moon_training"))){e.discard();count++;}
            int total=count;source.sendSuccess(()->Component.literal("已清除 "+total+" 个练功木人"),false);return count;
        }));
        root.then(Commands.literal("reset").requires(s->s.hasPermission(2)).executes(ctx->{
            var p=ctx.getSource().getPlayerOrException();RpgServer.get(p.server).trainingReset(p);return 1;
        }));
        root.then(Commands.literal("reload").requires(s->s.hasPermission(2)).executes(ctx->{
            var server=RpgServer.get(ctx.getSource().getServer());
            if(!server.reload()){ctx.getSource().sendFailure(Component.literal("技能或商店重载失败，请检查服务器日志中的文件与错误。"));return 0;}
            ctx.getSource().sendSuccess(()->Component.literal("已重新读取世界技能与商店；数据包请使用原版 /reload。数值规则在工坊中发布。"),false);return 1;
        }));
        root.then(Commands.literal("stats").requires(s->s.hasPermission(2)).then(Commands.argument("players",EntityArgument.players())
            .then(Commands.argument("stat",StringArgumentType.word()).suggests((ctx,builder)->SharedSuggestionProvider.suggest(STATS,builder))
                .then(Commands.argument("value",DoubleArgumentType.doubleArg(0,1000000)).executes(ctx->{
                    String name=StringArgumentType.getString(ctx,"stat");if(!STATS.contains(name)){ctx.getSource().sendFailure(Component.literal("未知属性"));return 0;}
                    try{
                        var runtime=RpgServer.get(ctx.getSource().getServer());double value=DoubleArgumentType.getDouble(ctx,"value");
                        for(var p:EntityArgument.getPlayers(ctx,"players")){
                            var stats=SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(runtime.character(p).stats),CombatStats.class);
                            var field=CombatStats.class.getField(name);if(field.getType()==int.class)field.setInt(stats,(int)value);else field.setDouble(stats,value);
                            stats.validate();runtime.setStats(p,stats);
                        }
                        ctx.getSource().sendSuccess(()->Component.literal(name+" = "+value),false);return 1;
                    }catch(Exception ex){ctx.getSource().sendFailure(Component.literal("属性未修改："+ex.getMessage()));return 0;}
                })))));
        root.then(Commands.literal("money").requires(v->v.hasPermission(2)).then(Commands.argument("players",EntityArgument.players()).then(Commands.argument("copper",LongArgumentType.longArg(-1000000000000L,1000000000000L)).executes(ctx->{var runtime=RpgServer.get(ctx.getSource().getServer());for(var p:EntityArgument.getPlayers(ctx,"players"))runtime.grantCurrency(p,LongArgumentType.getLong(ctx,"copper"));return 1;}))));
        root.then(Commands.literal("reward").requires(v->v.hasPermission(2)).then(Commands.argument("players",EntityArgument.players()).then(Commands.argument("experience",LongArgumentType.longArg(0,1000000000L)).then(Commands.argument("cultivation",LongArgumentType.longArg(0,1000000000L)).executes(ctx->{var runtime=RpgServer.get(ctx.getSource().getServer());for(var p:EntityArgument.getPlayers(ctx,"players"))runtime.grantProgress(p,LongArgumentType.getLong(ctx,"experience"),LongArgumentType.getLong(ctx,"cultivation"));return 1;})))));
        root.then(Commands.literal("role").requires(v->v.hasPermission(2)).then(Commands.argument("players",EntityArgument.players()).then(Commands.argument("icon",StringArgumentType.word()).suggests((ctx,b)->SharedSuggestionProvider.suggest(java.util.Arrays.stream(SkillDefinition.VisualShape.values()).map(Enum::name),b)).then(Commands.argument("name",StringArgumentType.greedyString()).executes(ctx->{String icon=StringArgumentType.getString(ctx,"icon"),name=StringArgumentType.getString(ctx,"name");if(name.length()>20)return 0;try{SkillDefinition.VisualShape.valueOf(icon);}catch(Exception ex){return 0;}for(var p:EntityArgument.getPlayers(ctx,"players"))RpgServer.get(p.server).setRole(p,name,icon);return 1;})))));
        event.getDispatcher().register(root);
    }
    private static int placeDummy(CommandContext<CommandSourceStack> ctx)throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        var source=ctx.getSource();
        if(!source.hasPermission(2))return dummyFailure(source,"生成练功木人需要管理员权限。单人世界请开启作弊，多人服务器请联系服主。");
        var player=source.getPlayerOrException();var level=player.serverLevel();
        var dummy=EntityType.HUSK.create(level);
        if(dummy==null)return dummyFailure(source,"练功木人未创建，请检查服务器日志");
        Vec3 pos=player.position().add(Vec3.directionFromRotation(0,player.getYRot()).scale(5));dummy.moveTo(pos.x,pos.y,pos.z,player.getYRot()+180,0);
        if(!level.noCollision(dummy))return dummyFailure(source,"前方空间不足，请换一个开阔位置");
        dummy.setNoAi(true);dummy.setSilent(true);dummy.setPersistenceRequired();dummy.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);dummy.setHealth(1000);
        dummy.setCustomName(Component.literal("镜月 · 练功木人"));dummy.setCustomNameVisible(true);dummy.addTag("mirror_moon_training");
        if(!level.addFreshEntity(dummy))return dummyFailure(source,"练功木人未生成，请检查服务器的实体限制");
        RpgServer.get(player.server).trainingReset(player);
        var confirmation=Component.literal("已放置练功木人并恢复资源；/mirror clear_dummies 清除附近木人");
        source.sendSuccess(()->confirmation,false);RpgServer.get(player.server).result(player,true,"练功木人已就位");return 1;
    }
    private static int dummyFailure(CommandSourceStack source,String reason){
        source.sendFailure(Component.literal(reason));
        if(source.getEntity() instanceof net.minecraft.server.level.ServerPlayer player)RpgServer.get(player.server).result(player,false,reason);
        return 0;
    }
}
