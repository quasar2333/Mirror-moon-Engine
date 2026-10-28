package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import java.util.*;

/** Server-authored NPC stock and item values. Currency is the character wallet, never client prices. */
public final class ShopDefinition {
    public int format=1;
    public String id="",name="";
    public List<Goods> goods=new ArrayList<>();
    public List<Value> values=new ArrayList<>();
    public int buybackLimit=20;

    public static final class Goods {
        public String key="",item="",tag="",category="";
        public int count=1,minimumLevel=1,stock=-1;
        public int buyStep=10,buyLimit=ShopMath.MAX_QUANTITY;
        public Map<String,List<String>> selectors=new LinkedHashMap<>();
        public Map<String,Integer> numericSelectors=new LinkedHashMap<>();
        public long copper,coin;
    }
    public static final class Value {
        public String item="";
        public long sellCopper,repairCopperPerDamage;
        public boolean junk;
        public long returnTicks;
    }
    public void validate() {
        if(format!=1||!identifier(id)||!text(name,64)||name.isBlank()||goods==null||goods.size()>128||values==null||values.size()>256
                ||buybackLimit<0||buybackLimit>20)throw new IllegalArgumentException("商店定义无效");
        var keys=new HashSet<String>();
        for(var g:goods){
            if(g==null||!text(g.key,48)||!g.key.matches("[a-z0-9_/-]{1,48}")||!keys.add(g.key)||!identifier(g.item)
                    ||g.tag==null||g.tag.length()>2048||!text(g.category,32)||g.count<1||g.count>64||g.minimumLevel<1||g.minimumLevel>10000
                    ||g.stock < -1||g.stock>1000000||g.buyStep<1||g.buyStep>ShopMath.MAX_QUANTITY||g.buyLimit<1||g.buyLimit>ShopMath.MAX_QUANTITY
                    ||!ShopMath.price(g.copper)||!ShopMath.price(g.coin))throw new IllegalArgumentException("商品标识、数量、价格或库存无效");
            Jx3ShopFilters.validate(g.selectors);
            Jx3ShopFilters.validateNumbers(g.numericSelectors);
        }
        var items=new HashSet<String>();
        for(var value:values){
            if(value==null||!identifier(value.item)||!items.add(value.item)||!ShopMath.price(value.sellCopper)
                    ||!ShopMath.price(value.repairCopperPerDamage)||value.returnTicks<0||value.returnTicks>20L*86400*365)
                throw new IllegalArgumentException("物品售出或修理规则无效");
        }
    }
    public Value value(String item){return values.stream().filter(v->v.item.equals(item)).findFirst().orElse(null);}
    private static boolean text(String value,int limit){return value!=null&&value.length()<=limit&&value.codePoints().noneMatch(Character::isISOControl);}
    public static boolean identifier(String value){return value!=null&&value.length()<=96&&value.matches("[a-z0-9_.-]+:[a-z0-9_./-]+")&&!value.contains("..");}
}
