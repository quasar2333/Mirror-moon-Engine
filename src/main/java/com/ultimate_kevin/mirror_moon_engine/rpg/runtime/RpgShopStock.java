package com.ultimate_kevin.mirror_moon_engine.rpg.runtime;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.saveddata.SavedData;
import java.util.*;

/** Finite stock belongs to the world/NPC, not the requesting player's client. */
public final class RpgShopStock extends SavedData {
    public static final String KEY="mirror_moon_shop_stock";
    private final Map<String,Integer> remaining=new HashMap<>();
    public int remaining(String key,int initial){return initial<0?-1:Math.max(0,Math.min(initial,remaining.getOrDefault(key,initial)));}
    public void take(String key,int initial,int count){
        if(initial<0)return;
        int current=remaining(key,initial);
        if(count<1||count>current)throw new IllegalArgumentException("商品库存已改变");
        remaining.put(key,current-count);setDirty();
    }
    public static RpgShopStock load(CompoundTag root){
        var data=new RpgShopStock();var stocks=root.getCompound("Stock");
        for(String key:stocks.getAllKeys())if(key.length()<=256&&stocks.getInt(key)>=0&&stocks.getInt(key)<=1000000)data.remaining.put(key,stocks.getInt(key));
        return data;
    }
    @Override public CompoundTag save(CompoundTag root){var stocks=new CompoundTag();remaining.forEach(stocks::putInt);root.put("Stock",stocks);return root;}
}
