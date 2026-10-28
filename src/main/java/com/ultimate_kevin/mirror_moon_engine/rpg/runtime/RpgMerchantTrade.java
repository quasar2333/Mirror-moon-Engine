package com.ultimate_kevin.mirror_moon_engine.rpg.runtime;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.MerchantOffer;
import java.util.*;

/** Plan both required item types and every result in copied enabled bag cells before committing. */
public final class RpgMerchantTrade {
    public static final int MAX_BATCH=64;
    public record Plan(Map<Integer,ItemStack> cells,String failure) {public boolean valid(){return failure.isEmpty();}}
    private RpgMerchantTrade() {}
    private static boolean matches(MerchantOffer offer,ItemStack stack,boolean first){
        if(stack.isEmpty())return false;
        var a=offer.getCostA();var b=offer.getCostB();var copy=stack.copy();copy.setCount(first?a.getCount():b.getCount());
        return first?offer.satisfiedBy(copy,b.copy()):offer.satisfiedBy(a.copy(),copy);
    }
    public static int available(RpgBagStorage bag,Set<Integer> locked,MerchantOffer offer,boolean first){
        if((first?offer.getCostA():offer.getCostB()).isEmpty())return 0;
        return RpgBagStorage.itemAddresses().stream().filter(i->bag.enabled(i)&&!locked.contains(i)).map(bag::getItem).filter(s->matches(offer,s,first)).mapToInt(ItemStack::getCount).sum();
    }
    public static Plan plan(RpgBagStorage bag,Set<Integer> locked,MerchantOffer offer,int amount){
        if(amount<1||amount>MAX_BATCH)return new Plan(Map.of(),"购买数量无效");
        if(offer.isOutOfStock()||amount>offer.getMaxUses()-offer.getUses())return new Plan(Map.of(),"商品库存不足");
        var result=offer.getResult();var a=offer.getCostA();var b=offer.getCostB();
        if(result.isEmpty()||a.isEmpty()||a.getCount()>64||b.getCount()>64||result.getCount()>64)return new Plan(Map.of(),"商品资料无效");
        var cells=new LinkedHashMap<Integer,ItemStack>();
        for(int address:RpgBagStorage.itemAddresses())if(bag.enabled(address)&&!locked.contains(address))cells.put(address,bag.getItem(address).copy());
        int needA=a.getCount()*amount,needB=b.getCount()*amount;
        // Spend cells matching only one ingredient before the shared cells. This also handles
        // overlapping NBT predicates and two prices requiring the same item without double spending.
        for(int pass=0;pass<2;pass++)for(var stack:cells.values()){
            boolean ma=matches(offer,stack,true),mb=!b.isEmpty()&&matches(offer,stack,false);
            if(pass==0&&ma==mb||pass==1&&!(ma&&mb))continue;
            if(ma){int moved=Math.min(needA,stack.getCount());stack.shrink(moved);needA-=moved;}
            if(mb){int moved=Math.min(needB,stack.getCount());stack.shrink(moved);needB-=moved;}
        }
        if(needA>0||needB>0)return new Plan(Map.of(),"购买所需物品不足，锁定格内物品不参与消耗");
        int remaining=result.getCount()*amount;
        for(int pass=0;pass<2&&remaining>0;pass++)for(var entry:cells.entrySet()){
            var old=entry.getValue();if(pass==0&&(old.isEmpty()||!ItemStack.isSameItemSameTags(old,result))||pass==1&&!old.isEmpty())continue;
            int moved=Math.min(remaining,Math.max(0,result.getMaxStackSize()-old.getCount()));if(moved==0)continue;
            var next=result.copy();next.setCount(old.getCount()+moved);entry.setValue(next);remaining-=moved;if(remaining==0)break;
        }
        if(remaining>0)return new Plan(Map.of(),"背包空间不足");
        cells.entrySet().removeIf(e->ItemStack.matches(e.getValue(),bag.getItem(e.getKey())));
        return new Plan(Collections.unmodifiableMap(cells),"");
    }
}
