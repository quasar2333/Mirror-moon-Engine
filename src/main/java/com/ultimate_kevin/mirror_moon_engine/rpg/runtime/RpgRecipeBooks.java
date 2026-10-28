package com.ultimate_kevin.mirror_moon_engine.rpg.runtime;

import com.mojang.brigadier.arguments.*;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.*;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;

/** Operator/reward authoring entry point; readers need no command permissions. */
public final class RpgRecipeBooks {
    private RpgRecipeBooks() {}
    public static LiteralArgumentBuilder<CommandSourceStack> command(){
        return Commands.literal("recipe_book").requires(source->source.hasPermission(2))
                .then(Commands.argument("players",EntityArgument.players())
                        .then(Commands.argument("skill",net.minecraft.commands.arguments.ResourceLocationArgument.id())
                                .suggests((ctx,b)->SharedSuggestionProvider.suggest(RpgServer.get(ctx.getSource().getServer()).library.all().stream().filter(s->!s.recipes.isEmpty()).map(s->s.id),b))
                                .then(Commands.argument("recipe",StringArgumentType.string())
                                        .suggests((ctx,b)->{
                                            var skill=RpgServer.get(ctx.getSource().getServer()).library.get(net.minecraft.commands.arguments.ResourceLocationArgument.getId(ctx,"skill").toString());
                                            return SharedSuggestionProvider.suggest(skill==null?java.util.stream.Stream.empty():skill.recipes.stream().map(r->StringArgumentType.escapeIfRequired(r.id)),b);
                                        }).executes(ctx->give(ctx,1))
                                        .then(Commands.argument("count",IntegerArgumentType.integer(1,64)).executes(ctx->give(ctx,IntegerArgumentType.getInteger(ctx,"count")))))));
    }
    private static int give(CommandContext<CommandSourceStack> ctx,int count)throws com.mojang.brigadier.exceptions.CommandSyntaxException{
        var runtime=RpgServer.get(ctx.getSource().getServer());var skill=runtime.library.get(net.minecraft.commands.arguments.ResourceLocationArgument.getId(ctx,"skill").toString());
        String id=StringArgumentType.getString(ctx,"recipe");
        var recipe=skill==null?null:skill.recipes.stream().filter(r->r.id.equals(id)).findFirst().orElse(null);
        if(recipe==null){ctx.getSource().sendFailure(Component.literal("招式或秘籍不存在，请先发布技能定义"));return 0;}
        var players=EntityArgument.getPlayers(ctx,"players");
        for(var player:players){
            var stack=RpgRecipeBookItem.create(skill,recipe,count);
            if(RpgInventoryAccess.rpg(player))runtime.bags.get(player).insert(stack);else player.getInventory().add(stack);
            if(!stack.isEmpty())player.drop(stack,false);
            RpgInventoryAccess.changed(player);
        }
        ctx.getSource().sendSuccess(()->Component.literal("已发放「"+recipe.name+"」×"+count+"，共 "+players.size()+" 人；背包已满的余量掉落在玩家身边"),false);
        return players.size();
    }
}
