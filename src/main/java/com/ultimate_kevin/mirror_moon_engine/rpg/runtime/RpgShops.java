package com.ultimate_kevin.mirror_moon_engine.rpg.runtime;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.registries.ForgeRegistries;
import java.nio.file.*;
import java.util.*;

/** Original shop intent over server-owned catalog, copper/coin wallet and actual RPG storage. */
public final class RpgShops {
    public static final String TAG_PREFIX="mirror_moon_shop:";
    public record Catalog(ShopDefinition definition,List<ItemStack> items) {}
    private final RpgServer runtime;
    public final Path directory;
    public final RpgShopStock stock;
    private Map<String,Catalog> catalogs=Map.of();
    public RpgShops(RpgServer runtime,Path directory){
        this.runtime=runtime;this.directory=directory;
        stock=runtime.server.overworld().getDataStorage().computeIfAbsent(RpgShopStock::load,RpgShopStock::new,RpgShopStock.KEY);
    }
    public void reload()throws Exception{
        var result=new LinkedHashMap<String,Catalog>();
        if(Files.isDirectory(directory))try(var files=Files.walk(directory)){
            var paths=files.filter(p->p.toString().endsWith(".json")).sorted().toList();
            if(paths.size()>128)throw new IllegalArgumentException("商店数量超过限制");
            for(var path:paths){
                if(Files.size(path)>32768)throw new IllegalArgumentException("商店定义过大");
                var text=Files.readString(path);var definition=SkillCodec.GSON.fromJson(text,ShopDefinition.class);definition.validate();
                if(SkillCodec.GSON.toJson(definition).length()>32768)throw new IllegalArgumentException("商店定义过大");
                var items=new ArrayList<ItemStack>();
                for(var g:definition.goods){
                    var id=new ResourceLocation(g.item);
                    if(!ForgeRegistries.ITEMS.containsKey(id))throw new IllegalArgumentException("商店物品不存在："+g.item);
                    var item=new ItemStack(ForgeRegistries.ITEMS.getValue(id),g.count);
                    if(item.isEmpty())throw new IllegalArgumentException("商店不能提供空物品");
                    if(!g.tag.isEmpty())item.setTag(TagParser.parseTag(g.tag));
                    items.add(item);
                }
                var previous=catalogs.get(definition.id);
                var next=previous!=null&&SkillCodec.GSON.toJson(previous.definition()).equals(SkillCodec.GSON.toJson(definition))?previous:new Catalog(definition,List.copyOf(items));
                if(result.putIfAbsent(definition.id,next)!=null)throw new IllegalArgumentException("商店标识重复");
            }
        }
        catalogs=Map.copyOf(result);
    }
    public Catalog get(String id){return catalogs.get(id);}
    public List<String> ids(){return catalogs.keySet().stream().sorted().toList();}
    public String binding(LivingEntity npc){return npc.getTags().stream().filter(t->t.startsWith(TAG_PREFIX)).map(t->t.substring(TAG_PREFIX.length())).findFirst().orElse("");}
    public boolean open(ServerPlayer player,LivingEntity npc){
        String id=binding(npc);var catalog=get(id);
        if(catalog==null){runtime.result(player,false,"此商人的商品定义尚未加载");return false;}
        if(!RpgNetwork.available(player)||npc==player||npc instanceof net.minecraft.world.entity.player.Player||!npc.isAlive()||npc.isRemoved()||npc.level()!=player.level()||player.distanceToSqr(npc)>64
                ||!player.isAlive()||player.isSpectator()||!(player.containerMenu==player.inventoryMenu||player.containerMenu instanceof RpgCharacterMenu)||!player.containerMenu.getCarried().isEmpty()||!player.inventoryMenu.getCarried().isEmpty())return false;
        var bag=runtime.bags.initialize(player);
        NetworkHooks.openScreen(player,new SimpleMenuProvider((menu,inventory,ignored)->new RpgShopMenu(menu,inventory,bag,npc,catalog,runtime),
                net.minecraft.network.chat.Component.literal(catalog.definition.name)),data->data.writeInt(npc.getId()));
        ((RpgShopMenu)player.containerMenu).automatic(player);((RpgShopMenu)player.containerMenu).sendSnapshot(player);runtime.syncProgress(player);return true;
    }
    public void request(ServerPlayer player,int menu,int revision,int action,int index,int amount,int fingerprint){
        if(!(player.containerMenu instanceof RpgShopMenu shop)||menu!=shop.containerId||!shop.stillValid(player))return;
        shop.operate(player,revision,action,index,amount,fingerprint);
    }
}
