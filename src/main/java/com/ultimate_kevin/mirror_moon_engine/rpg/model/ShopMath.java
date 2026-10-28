package com.ultimate_kevin.mirror_moon_engine.rpg.model;

/** Bounded quotes keep every balance/quantity failure ahead of inventory mutations. */
public final class ShopMath {
    public static final long MAX_BALANCE=1000000000000L,MAX_PRICE=1000000000L;
    public static final int MAX_QUANTITY=9999;
    public record Quote(boolean valid,long copper,long coin,int items,String failure) {}
    private ShopMath() {}
    public static boolean price(long value){return value>=0&&value<=MAX_PRICE;}
    public static Quote buy(long copper,long coin,long unitCopper,long unitCoin,int count,int quantity,int remaining){
        if(copper<0||copper>MAX_BALANCE||coin<0||coin>MAX_BALANCE||!price(unitCopper)||!price(unitCoin)
                ||count<1||count>64||quantity<1||quantity>MAX_QUANTITY||remaining < -1)return bad("购买数量或价格无效");
        if(remaining>=0&&quantity>remaining)return bad("商品已售罄或库存不足");
        long costCopper=unitCopper*quantity,costCoin=unitCoin*quantity;
        if(costCopper>copper||costCoin>coin)return bad("货币不足");
        return new Quote(true,costCopper,costCoin,count*quantity,"");
    }
    public static Quote sell(long balance,long unit,int quantity){
        if(balance<0||balance>MAX_BALANCE||!price(unit)||unit==0||quantity<1||quantity>MAX_QUANTITY)return bad("该物品不能出售");
        long total=unit*quantity;
        if(total>MAX_BALANCE-balance)return bad("货币已达上限");
        return new Quote(true,total,0,quantity,"");
    }
    private static Quote bad(String reason){return new Quote(false,0,0,0,reason);}
}
