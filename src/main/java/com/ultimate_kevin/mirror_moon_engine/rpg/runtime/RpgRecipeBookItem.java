package com.ultimate_kevin.mirror_moon_engine.rpg.runtime;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import java.util.List;

/** A physical reference to a server-authored recipe. Item display data never grants effects. */
public final class RpgRecipeBookItem extends Item {
    public static final String TAG="MirrorMoonRecipeBook";
    // Adapter duration, not a claimed original JX3 timing value.
    public static final int READ_TICKS=100;
    public record Binding(String skill,String recipe) {}
    public RpgRecipeBookItem(){super(new Item.Properties().stacksTo(64).rarity(Rarity.UNCOMMON));}
    public static Binding binding(ItemStack stack){
        if(stack.isEmpty()||!(stack.getItem() instanceof RpgRecipeBookItem)||!stack.hasTag())return null;
        var tag=stack.getTag().getCompound(TAG);String skill=tag.getString("skill"),recipe=tag.getString("recipe");
        return SkillKungfu.identifier(skill)&&SkillRecipe.identifier(recipe)?new Binding(skill,recipe):null;
    }
    public static ItemStack create(SkillDefinition skill,SkillRecipe recipe,int count){
        if(!skill.recipes.contains(recipe)||count<1||count>64)throw new IllegalArgumentException("秘籍物品参数无效");
        var stack=new ItemStack(RpgBagRegistry.RECIPE_BOOK.get(),count);var tag=new CompoundTag();
        tag.putString("skill",skill.id);tag.putString("recipe",recipe.id);
        tag.putString("name",recipe.name);tag.putString("skillName",skill.name);
        stack.getOrCreateTag().put(TAG,tag);return stack;
    }
    private static String caption(ItemStack stack,String key,String fallback){
        if(binding(stack)==null)return fallback;
        String text=stack.getTag().getCompound(TAG).getString(key);
        return text.isBlank()||text.length()>96||text.codePoints().anyMatch(Character::isISOControl)?fallback:text;
    }
    @Override public Component getName(ItemStack stack){return Component.literal(caption(stack,"name","武学秘籍"));}
    @Override public void appendHoverText(ItemStack stack,@org.jetbrains.annotations.Nullable net.minecraft.world.level.Level level,List<Component> lines,TooltipFlag flag){
        var binding=binding(stack);
        if(binding==null){lines.add(Component.literal("秘籍资料缺失，无法研读").withStyle(net.minecraft.ChatFormatting.RED));return;}
        lines.add(Component.literal("对应招式："+caption(stack,"skillName",binding.skill())));
        lines.add(Component.literal("右键研读，读完消耗一本。移动或受击中断。"));
        lines.add(Component.literal("领悟后在武学中装备，每招最多四本。").withStyle(net.minecraft.ChatFormatting.GRAY));
        if(flag.isAdvanced())lines.add(Component.literal(binding.skill()+" / "+binding.recipe()).withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
    }
    @Override public net.minecraft.world.InteractionResultHolder<ItemStack> use(net.minecraft.world.level.Level level,net.minecraft.world.entity.player.Player player,net.minecraft.world.InteractionHand hand){
        var stack=player.getItemInHand(hand);
        if(hand!=net.minecraft.world.InteractionHand.MAIN_HAND)return net.minecraft.world.InteractionResultHolder.pass(stack);
        if(player instanceof net.minecraft.server.level.ServerPlayer serverPlayer){
            int slot=RpgInventoryAccess.rpg(serverPlayer)?RpgInventoryAccess.HAND:serverPlayer.getInventory().selected;
            if(!RpgServer.get(serverPlayer.server).consumables.begin(serverPlayer,slot))return net.minecraft.world.InteractionResultHolder.fail(stack);
        }
        return net.minecraft.world.InteractionResultHolder.sidedSuccess(stack,level.isClientSide);
    }
}
