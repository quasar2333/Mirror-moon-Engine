package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ShopMathTest {
    @Test void batchQuoteChecksBothCurrenciesAndStockBeforeReturningAmounts(){
        var quote=ShopMath.buy(100,20,3,2,4,7,10);
        assertTrue(quote.valid());assertEquals(21,quote.copper());assertEquals(14,quote.coin());assertEquals(28,quote.items());
        assertFalse(ShopMath.buy(20,20,3,2,4,7,10).valid());
        assertFalse(ShopMath.buy(100,13,3,2,4,7,10).valid());
        assertFalse(ShopMath.buy(100,20,3,2,4,7,6).valid());
    }
    @Test void limitsRejectNegativeOversizedAndOverflowingRequests(){
        for(int count:new int[]{-1,0,10000,Integer.MAX_VALUE})assertFalse(ShopMath.buy(100,100,1,1,1,count,-1).valid());
        assertFalse(ShopMath.buy(Long.MAX_VALUE,0,1,0,1,1,-1).valid());
        assertFalse(ShopMath.buy(ShopMath.MAX_BALANCE,0,ShopMath.MAX_PRICE,0,64,9999,-1).valid());
        assertFalse(ShopMath.buy(100,0,-1,0,1,1,-1).valid());
        assertTrue(ShopMath.buy(0,0,0,0,64,9999,-1).valid());
    }
    @Test void sellingNeverClampsAwayEarnedCurrencyOrAdmitsUnpricedItems(){
        assertEquals(60,ShopMath.sell(100,3,20).copper());
        assertFalse(ShopMath.sell(ShopMath.MAX_BALANCE-2,3,1).valid());
        assertFalse(ShopMath.sell(100,0,1).valid());
        assertFalse(ShopMath.sell(100,1,Integer.MAX_VALUE).valid());
    }
    @Test void stockDefinitionsRejectDuplicateIdsAndUnboundedNbt(){
        var shop=new ShopDefinition();shop.id="test:vendor";shop.name="商人";
        var goods=new ShopDefinition.Goods();goods.key="bag";goods.item="test:bag";shop.goods.add(goods);assertDoesNotThrow(shop::validate);
        shop.goods.add(goods);assertThrows(IllegalArgumentException.class,shop::validate);shop.goods.remove(1);
        goods.tag="x".repeat(2049);assertThrows(IllegalArgumentException.class,shop::validate);goods.tag="";
        var value=new ShopDefinition.Value();value.item="test:bag";value.sellCopper=3;shop.values.add(value);assertDoesNotThrow(shop::validate);
        shop.values.add(value);assertThrows(IllegalArgumentException.class,shop::validate);
    }
}
