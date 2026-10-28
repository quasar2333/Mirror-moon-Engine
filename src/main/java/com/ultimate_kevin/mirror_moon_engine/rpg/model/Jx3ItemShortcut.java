package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;

/** A bag item reference that survives sorting, consumption and durability changes. */
public record Jx3ItemShortcut(String item, String fingerprint, String name) {
    public static Jx3ItemShortcut of(ItemStack stack) {
        if(stack.isEmpty())throw new IllegalArgumentException("不能绑定空物品");
        return new Jx3ItemShortcut(ForgeRegistries.ITEMS.getKey(stack.getItem()).toString(),key(stack),stack.getHoverName().getString());
    }
    public static String key(ItemStack stack) {
        var tag=stack.getTag()==null?null:stack.getTag().copy();
        if(tag!=null){tag.remove("Damage");tag.remove("RepairCost");}
        String value=ForgeRegistries.ITEMS.getKey(stack.getItem())+"\n"+(tag==null||tag.isEmpty()?"":tag.toString());
        try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));}
        catch(java.security.NoSuchAlgorithmException impossible){throw new IllegalStateException(impossible);}
    }
    public boolean matches(ItemStack stack) { return !stack.isEmpty()&&item.equals(ForgeRegistries.ITEMS.getKey(stack.getItem()).toString())&&fingerprint.equals(key(stack)); }
    public boolean valid() { return item!=null&&item.matches("[a-z0-9_.-]+:[a-z0-9_/.-]+")&&item.length()<=100
            &&fingerprint!=null&&fingerprint.matches("[a-f0-9]{64}")&&name!=null&&name.length()<=256; }
}
