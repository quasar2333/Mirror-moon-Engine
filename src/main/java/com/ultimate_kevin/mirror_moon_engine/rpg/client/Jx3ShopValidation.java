package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.mixin.KeyboardInputAccessor;
import com.ultimate_kevin.mirror_moon_engine.mixin.MouseInputAccessor;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.*;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import org.lwjgl.glfw.GLFW;
import java.nio.file.Files;
import java.util.UUID;
import java.util.function.Consumer;

/** Opt-in installed-client NPC/menu/transaction verification in the disposable world only. */
public final class Jx3ShopValidation {
    private static final String ID="mirror_moon_engine:jx3_shop_validation";
    private static volatile String failure="";
    private static volatile boolean prepared,saved;
    private static volatile int npcId;
    private static UUID npcUuid;
    private static int oldScale;
    private static double startX,startZ;
    private static float yaw;
    private static final java.util.List<java.util.Map<String,Object>> controlMetrics=new java.util.ArrayList<>();
    private static final java.util.List<java.util.Map<String,Object>> modalTipMetrics=new java.util.ArrayList<>();
    private static void modalTipMetric(String stage)throws Exception {
        var mc=Minecraft.getInstance();var frame=Jx3Tooltip.lastFrame();
        modalTipMetrics.add(java.util.Map.of("stage",stage,"hasTip",frame!=null,"itemTip",frame!=null&&frame.item(),"staying",Jx3Tooltip.staying(),
                "source",frame==null?"":frame.source(),"purchaseOpen",screen().purchaseInput()!=null));
        Files.writeString(mc.gameDirectory.toPath().getParent().resolve("build/ui-port/modal-tooltip-native-metrics.json"),SkillCodec.GSON.toJson(modalTipMetrics));
    }
    private static Jx3OriginalButton.Paint painted(String name){return screen().shopButtonPaints().stream().filter(p->p.section().equals(name)).findFirst().orElseThrow();}
    private static void near(double actual,double expected,String field){check(Math.abs(actual-expected)<.0001,field+": "+actual+" != "+expected);}
    private static void verifyControls(String stage)throws Exception {
        var buy=painted("Btn_Buy");near(buy.bounds().width(),49,"Original shop button width");near(buy.bounds().height(),16,"Original shop button height");
        check(buy.bounds().equals(buy.text()),"Shop purchase text no longer uses its authored child rectangle");
        check(buy.fontScheme()==(buy.state().equals("disabled")?161:162),"Shop purchase state ignored original button font");
        var first=painted("CheckBox_Shop");var second=painted("CheckBox_BuyBack");
        near(second.bounds().y()-first.bounds().y(),.5,"Shop tabs lost source odd Y difference");
        for(String name:java.util.List.of("CheckBox_Shop","CheckBox_BuyBack","CheckBox_AdvancedBuyBack")){
            var p=painted(name);check(p.bounds().equals(p.text()),"Shop tab text bypassed its authored rectangle");check(p.fontScheme()==18,"Shop tab font changed");}
        for(String name:java.util.List.of("CheckBox_Auto","CheckBox_AutoSell")){
            var p=painted(name);near(p.image().width(),10,"Shop checkbox image stretched to control width");near(p.image().height(),10,"Shop checkbox image height");
            near(p.text().x()-p.bounds().x(),13,"Shop checkbox child text X");near(p.text().height(),10,"Shop checkbox child text height");}
        controlMetrics.add(java.util.Map.of("stage",stage,"guiScale",Minecraft.getInstance().options.guiScale().get(),"uiScale",HudSettings.get().uiScale,"buttons",screen().shopButtonPaints()));
        Files.writeString(Minecraft.getInstance().gameDirectory.toPath().toAbsolutePath().normalize().getParent().resolve("build/ui-port/shop-control-native-metrics.json"),SkillCodec.GSON.toJson(controlMetrics));
    }
    private static void check(boolean value,String message){if(!value)throw new IllegalStateException(message);}
    private static Jx3ShopScreen screen(){check(Minecraft.getInstance().screen instanceof Jx3ShopScreen,"Original shop screen missing");return (Jx3ShopScreen)Minecraft.getInstance().screen;}
    private static RpgShopMenu menu(){return (RpgShopMenu)screen().getMenu();}
    private static void pointer(double x,double y){var mc=Minecraft.getInstance();((MouseInputAccessor)mc.mouseHandler).mirrorMoon$onMove(mc.getWindow().getWindow(),x*mc.getWindow().getScreenWidth()/mc.getWindow().getGuiScaledWidth(),y*mc.getWindow().getScreenHeight()/mc.getWindow().getGuiScaledHeight());}
    private static void mouse(int button,int action){var mc=Minecraft.getInstance();((MouseInputAccessor)mc.mouseHandler).mirrorMoon$onPress(mc.getWindow().getWindow(),button,action,0);}
    private static void click(Jx3Layout.Rect r,int button){pointer(r.x()+r.width()/2d,r.y()+r.height()/2d);mouse(button,GLFW.GLFW_PRESS);mouse(button,GLFW.GLFW_RELEASE);}
    private static void control(String name){click(screen().shopControlHit(name),0);}
    private static void key(int key,int action){var mc=Minecraft.getInstance();((KeyboardInputAccessor)mc.keyboardHandler).mirrorMoon$keyPress(mc.getWindow().getWindow(),key,0,action,0);}
    private static void text(String value){var mc=Minecraft.getInstance();value.codePoints().forEach(c->((KeyboardInputAccessor)mc.keyboardHandler).mirrorMoon$charTyped(mc.getWindow().getWindow(),c,0));}
    private static void quantity(String value){check(screen().purchaseInput()!=null,"Original purchase dialog missing");key(GLFW.GLFW_KEY_BACKSPACE,GLFW.GLFW_PRESS);key(GLFW.GLFW_KEY_BACKSPACE,GLFW.GLFW_RELEASE);text(value);}
    private static void enter(){key(GLFW.GLFW_KEY_ENTER,GLFW.GLFW_PRESS);key(GLFW.GLFW_KEY_ENTER,GLFW.GLFW_RELEASE);}
    private static void bagClick(int cell,int button){var s=screen();var slot=menu().slots.get(RpgBagStorage.address(0,cell));check(slot.x>-9000,"Bag slot hidden: "+cell);click(new Jx3Layout.Rect((int)s.screenCoordinate(s.getGuiLeft()+slot.x),(int)s.screenCoordinate(s.getGuiTop()+slot.y),(int)s.screenCoordinate(16),(int)s.screenCoordinate(16)),button);}
    private static long copper(){return RpgClient.state.get("copper").getAsLong();}
    private static int count(Item item){return RpgBagStorage.itemAddresses().stream().map(a->menu().slots.get(a).getItem()).filter(s->s.is(item)).mapToInt(ItemStack::getCount).sum();}
    private static void open(){var mc=Minecraft.getInstance();var npc=mc.level.getEntity(npcId);check(npc!=null,"Shop NPC did not synchronize");mc.gameMode.interact(mc.player,npc,InteractionHand.MAIN_HAND);}
    private static void server(java.util.function.Consumer<net.minecraft.server.level.ServerPlayer> task){var mc=Minecraft.getInstance();var id=mc.player.getUUID();mc.getSingleplayerServer().execute(()->{try{task.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(id));}catch(Throwable problem){failure=problem.toString();}});}
    public static boolean tick(int tick,Consumer<String> shot)throws Exception{
        var mc=Minecraft.getInstance();
        if(tick==20){
            modalTipMetrics.clear();
            controlMetrics.clear();
            check(mc.getSingleplayerServer().getWorldData().getLevelName().equals("MirrorMoon-JX3-Backpack-Validation"),"Shop driver requires disposable world");
            Files.deleteIfExists(mc.gameDirectory.toPath().toAbsolutePath().normalize().getParent().resolve("build/jx3-shop-client-result.txt"));oldScale=mc.options.guiScale().get();mc.options.guiScale().set(2);mc.resizeDisplay();mc.setScreen(null);
            server(p->{try{
                var r=RpgServer.get(p.server);p.closeContainer();p.getInventory().clearContent();var bag=r.bags.initialize(p);bag.clearContent();bag.swapBag(1,new ItemStack(RpgBagRegistry.TRAVELLER_BAG.get()));
                var c=r.character(p);c.copper=1000;c.coin=50;c.shopBuyback.clear();c.shopAutoRepair=false;c.shopAutoSell=false;c.lockedInventory.clear();
                var diamond=new ItemStack(Items.DIAMOND,7);diamond.getOrCreateTag().putString("owner",p.getUUID().toString());bag.setItem(RpgBagStorage.address(0,23),diamond);
                var sword=new ItemStack(Items.IRON_SWORD);sword.setDamageValue(10);sword.getOrCreateTag().putString("owner",p.getUUID().toString());bag.setItem(RpgBagStorage.address(0,22),sword);bag.setItem(RpgBagStorage.address(0,21),new ItemStack(Items.ROTTEN_FLESH,5));
                var chest=new ItemStack(Items.IRON_CHESTPLATE);chest.setDamageValue(5);p.setItemSlot(EquipmentSlot.CHEST,chest);
                var d=new ShopDefinition();d.id=ID;d.name="商店";var types=java.util.List.of("small_bag","traveller_bag","silk_bag","soft_silk_bag","lantern_bag");
                for(int i=0;i<21;i++){var g=new ShopDefinition.Goods();g.key="offer"+i;g.item="mirror_moon_engine:"+types.get(i%5);g.copper=i==0?3:5+i;g.stock=i==0?5:-1;g.category=i%2==0?"行囊":"包裹";
                    g.selectors.put("SchoolSelector",java.util.List.of(i%2==0?"天策":"纯阳"));g.selectors.put("KungfuSelector",java.util.List.of(i%2==0?"傲血战意":"紫霞功"));g.selectors.put("EquipPosSelector",java.util.List.of("包裹"));
                    g.selectors.put("AttriSelector",java.util.List.of(i%2==0?"外功":"内功"));g.selectors.put("QualitySelector",java.util.List.of(i%3==0?"珍奇":"卓越"));
                    g.selectors.put("SkillSelector",java.util.List.of(i%2==0?"锻造":"缝纫"));g.selectors.put("HaveReadSelector",java.util.List.of(i%3==0?"已阅读":"未阅读"));g.selectors.put("CollectFurniture",java.util.List.of(i%4==0?"已收集":"未收集"));
                    g.numericSelectors.put("RequireLevelSelector",i+1);g.numericSelectors.put("LevelSelector",(i+1)*10);g.numericSelectors.put("ScoreSelector",100+i*10);if(i==1){g.buyStep=3;g.buyLimit=7;}d.goods.add(g);}
                for(var name:java.util.List.of("diamond","iron_sword","iron_chestplate","rotten_flesh")){var v=new ShopDefinition.Value();v.item="minecraft:"+name;v.sellCopper=name.equals("diamond")?2:1;v.returnTicks=name.equals("diamond")?120:0;v.repairCopperPerDamage=name.equals("iron_sword")?2:name.equals("iron_chestplate")?3:0;v.junk=name.equals("rotten_flesh");d.values.add(v);}
                Files.createDirectories(r.shops.directory);Files.writeString(r.shops.directory.resolve("jx3_shop_validation.json"),SkillCodec.GSON.toJson(d));r.shops.reload();
                var npc=EntityType.VILLAGER.create(p.serverLevel());npc.setPos(p.getX()+2.5,p.getY(),p.getZ());npc.setNoAi(true);npc.setNoGravity(true);npc.setPersistenceRequired();npc.setCustomName(Component.literal("商店验收"));npc.addTag(RpgShops.TAG_PREFIX+ID);p.serverLevel().addFreshEntity(npc);npcId=npc.getId();npcUuid=npc.getUUID();r.syncProgress(p);prepared=true;
            }catch(Exception ex){throw new IllegalStateException(ex);}});
        }
        if(tick==55){check(prepared&&failure.isEmpty(),"Shop fixture failed: "+failure);open();}
        if(tick==80){check(menu().snapshot.getAsJsonArray("goods").size()==21,"NPC catalog did not synchronize");check(menu().capacities().equals(java.util.List.of(60,32,0,0,0,0)),"Actual shop bag capacities changed");verifyControls("shop-disabled-gui2");shot.accept("jx3-shop-original-gui2.png");}
        if(tick==82)control("Btn_PageNext");
        if(tick==85){screen().goodsHit(20);control("Btn_PagePrev");}
        if(tick==86)click(screen().goodsHit(0),0);
        if(tick==88){check(!painted("Btn_Buy").state().equals("disabled"),"Selecting goods did not enable original purchase button");verifyControls("shop-enabled-gui2");shot.accept("jx3-shop-source-buy-enabled.png");}
        if(tick==90)click(screen().goodsHit(0),1);
        if(tick==99)Jx3FeedbackValidation.hoverSlot(screen(),RpgBagStorage.address(0,23));
        if(tick==102){Jx3FeedbackValidation.verifySlotBox(screen(),RpgBagStorage.address(0,23),20,"shop-bag-cell40");shot.accept("jx3-inventory-box-shop-bag40.png");}
        if(tick==105){check(copper()==997&&count(RpgBagRegistry.SMALL_BAG.get())==1,"Normal right-click did not buy one actual item");screen().batchPurchase(0);}
        if(tick==107){check(screen().purchaseInput()!=null&&Jx3Tooltip.lastFrame()==null,"Purchase dialog retained its underlying bag tooltip");modalTipMetric("purchase-blocks-parent");}
        if(tick==108){
            check(screen().purchaseInput() instanceof Jx3OriginalNumberField,"Purchase still uses its obsolete manual edit renderer");
            screen().purchaseInput().setValue("0".repeat(31)+"1");text("1");
            check(screen().purchaseInput().getValue().equals("0".repeat(31)+"1"),"Purchase lost its original 32-digit limit");
            check(((com.ultimate_kevin.mirror_moon_engine.mixin.EditBoxSelectionAccessor)(Object)screen().purchaseInput()).mirrorMoon$displayPos()>0,"Long numeric edit did not scroll inside its original rectangle");
        }
        if(tick==110)shot.accept("jx3-shop-original-numeric-scroll.png");
        if(tick==109){var at=screen().purchaseControlHit("Box_Item");pointer(at.x()+at.width()/2d,at.y()+at.height()/2d);}
        if(tick==111){check(Jx3Tooltip.lastFrame()!=null&&Jx3Tooltip.lastFrame().item(),"Purchase dialog lost its own item tooltip");modalTipMetric("purchase-owned-item-tooltip");shot.accept("jx3-shop-purchase-owned-item-tooltip.png");}
        if(tick==115){screen().purchaseInput().setValue("1");screen().purchaseInput().setHighlightPos(0);quantity("3");shot.accept("jx3-shop-original-quantity.png");}
        if(tick==120)enter();
        if(tick==140){check(copper()==988&&count(RpgBagRegistry.SMALL_BAG.get())==4,"Batch purchase lost items or wallet value");check(menu().snapshot.getAsJsonArray("goods").get(0).getAsJsonObject().get("remaining").getAsInt()==1,"Finite NPC stock changed incorrectly");control("Btn_RepairAll");}
        if(tick==165){check(copper()==953&&menu().slots.get(RpgBagStorage.address(0,22)).getItem().getDamageValue()==0,"Repair-all failed");bagClick(23,1);}
        if(tick==190){check(copper()==967&&count(Items.DIAMOND)==0&&menu().snapshot.getAsJsonArray("buyback").size()==1,"Sale failed or duplicated exact source item");control("CheckBox_AdvancedBuyBack");}
        if(tick==200){screen().batchPurchase(0);}
        if(tick==210){quantity("3");enter();}
        if(tick==235){check(copper()==961&&count(Items.DIAMOND)==3,"Partial timed buyback failed");var item=RpgBagStorage.itemAddresses().stream().map(a->menu().slots.get(a).getItem()).filter(s->s.is(Items.DIAMOND)).findFirst().orElseThrow();check(item.getTag().getString("owner").equals(mc.player.getUUID().toString()),"Native buyback lost exact NBT");screen().batchPurchase(0);quantity("2");mc.options.guiScale().set(4);mc.resizeDisplay();}
        if(tick==250){check(screen().purchaseInput().getValue().equals("2"),"GUI resize lost quantity draft");shot.accept("jx3-shop-quantity-gui4.png");}
        if(tick==255){key(GLFW.GLFW_KEY_ESCAPE,GLFW.GLFW_PRESS);key(GLFW.GLFW_KEY_ESCAPE,GLFW.GLFW_RELEASE);mc.options.guiScale().set(2);mc.resizeDisplay();}
        if(tick==330){check(menu().snapshot.getAsJsonArray("buyback").isEmpty()&&copper()==961,"Timed buyback expiry charged or returned items");shot.accept("jx3-shop-expired-buyback.png");control("CheckBox_AutoSell");}
        if(tick==355){check(copper()==966&&count(Items.ROTTEN_FLESH)==0&&menu().snapshot.get("autoSell").getAsBoolean(),"Automatic junk sale failed");control("CheckBox_Auto");}
        if(tick==375){check(menu().snapshot.get("autoRepair").getAsBoolean(),"Auto repair setting failed");verifyControls("shop-checked-services");check(painted("CheckBox_Auto").state().startsWith("checked")&&painted("CheckBox_AutoSell").state().startsWith("checked"),"Shop checkbox server values not reflected by original states");shot.accept("jx3-shop-source-services-checked.png");screen().onClose();server(p->{var r=RpgServer.get(p.server);r.bags.get(p).getItem(RpgBagStorage.address(0,22)).setDamageValue(4);});}
        if(tick==400)open();
        if(tick==425){check(copper()==958&&menu().slots.get(RpgBagStorage.address(0,22)).getItem().getDamageValue()==0,"Reopening merchant did not perform enabled repair");control("CheckBox_Shop");click(screen().shopControlHit("Edit_Search"),0);text("行囊");}
        if(tick==430)Jx3EmbeddedValidation.originalSearch(screen().shopSearchInput(),18,"行囊",screen()::screenCoordinate);
        if(tick==432)shot.accept("jx3-shop-original-search-selection.png");
        if(tick==435){check(screen().shopSearchInput().getValue().equals("行囊"),"Native Chinese shop search lost input");shot.accept("jx3-shop-search.png");key(GLFW.GLFW_KEY_ENTER,GLFW.GLFW_PRESS);key(GLFW.GLFW_KEY_ENTER,GLFW.GLFW_RELEASE);startX=mc.player.getX();startZ=mc.player.getZ();key(mc.options.keyUp.getKey().getValue(),GLFW.GLFW_PRESS);}
        if(tick==443){key(mc.options.keyUp.getKey().getValue(),GLFW.GLFW_RELEASE);check(Math.hypot(mc.player.getX()-startX,mc.player.getZ()-startZ)>.1,"Shop blocked character movement");yaw=com.ultimate_kevin.mirror_moon_engine.mod.Mod.yaw;pointer(2,40);pointer(2,40);mouse(1,GLFW.GLFW_PRESS);pointer(26,28);}
        if(tick==450){check(Jx3ScreenCamera.dragging()&&Math.abs(com.ultimate_kevin.mirror_moon_engine.mod.Mod.yaw-yaw)>.1,"Shop blocked background camera drag");mouse(1,GLFW.GLFW_RELEASE);mc.options.guiScale().set(4);mc.resizeDisplay();}
        if(tick==465){verifyControls("shop-gui4");shot.accept("jx3-shop-original-gui4.png");}
        if(tick==470){screen().shopSearchInput().setValue("");}
        if(tick==480)click(screen().shopFilterHit("SchoolSelector",false),0);
        if(tick==485)click(screen().shopFilterChoiceHit("天策"),0);
        if(tick==495){check(screen().visibleGoodsIndices().equals(java.util.stream.IntStream.range(0,21).filter(i->i%2==0).boxed().toList()),"Native school selector failed");click(screen().shopFilterHit("QualitySelector",false),0);}
        if(tick==500)click(screen().shopFilterChoiceHit("珍奇"),0);
        if(tick==510){check(screen().visibleGoodsIndices().equals(java.util.List.of(0,6,12,18)),"Cross-selector AND failed");shot.accept("jx3-shop-selectors-combined.png");click(screen().shopFilterHit("SchoolSelector",false),0);}
        if(tick==515)click(screen().shopFilterChoiceHit("纯阳"),0);
        if(tick==525){check(screen().visibleGoodsIndices().equals(java.util.List.of(0,3,6,9,12,15,18)),"Within-selector OR failed");check(!screen().textInputActive(),"Selector click left search keyboard focus active");click(screen().shopFilterHit("QualitySelector",true),0);}
        if(tick==540){check(screen().visibleGoodsIndices().size()==20,"Clearing quality did not restore first page");click(screen().shopFilterHit("SchoolSelector",true),0);}
        if(tick==560){check(screen().visibleGoodsIndices().size()==20,"Clearing school failed");screen().batchPurchase(1);}
        if(tick==570){click(screen().purchaseControlHit("Btn_MoreStep"),0);check(screen().purchaseInput().getValue().equals("3"),"To-step did not reach threshold");}
        if(tick==580){click(screen().purchaseControlHit("Btn_MoreStep"),0);check(screen().purchaseInput().getValue().equals("6"),"Add-step did not add configured amount");}
        if(tick==590){click(screen().purchaseControlHit("Btn_MoreStep"),0);check(screen().purchaseInput().getValue().equals("7"),"Step exceeded purchase maximum");shot.accept("jx3-shop-original-step-limit.png");}
        if(tick==600)enter();
        if(tick==625){check(copper()==916&&count(RpgBagRegistry.TRAVELLER_BAG.get())==7,"Step submission failed to buy exact actual quantity");var m=menu();com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork.CHANNEL.sendToServer(new com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork.ShopAction(m.containerId,m.snapshot.get("revision").getAsInt(),RpgShopMenu.BUY,1,8,0));}
        if(tick==650){check(copper()==916&&count(RpgBagRegistry.TRAVELLER_BAG.get())==7&&RpgClient.message.contains("上限"),"Server accepted over-limit purchase");shot.accept("jx3-shop-selectors-after-limit.png");}
        if(tick==660)screen().batchPurchase(1);
        if(tick==670){quantity("9999");check(screen().purchaseInput().getValue().equals("7"),"Typed quantity was not clamped to native maximum");}
        if(tick==672){screen().purchaseInput().setValue("99999999999999999999999999999999");check(screen().purchaseInput().getValue().equals("7"),"Original long numeric paste overflowed instead of clamping to maximum");}
        if(tick==675){quantity("0");check(screen().purchaseInput().getValue().equals("1"),"Typed zero was not clamped to native minimum");}
        if(tick==680){key(GLFW.GLFW_KEY_BACKSPACE,GLFW.GLFW_PRESS);key(GLFW.GLFW_KEY_BACKSPACE,GLFW.GLFW_RELEASE);check(screen().purchaseInput().getValue().isEmpty(),"Quantity cannot be cleared for editing");key(GLFW.GLFW_KEY_ESCAPE,GLFW.GLFW_PRESS);key(GLFW.GLFW_KEY_ESCAPE,GLFW.GLFW_RELEASE);}
        if(tick==700){check(screen().shopFilterOptions("RequireLevelSelector").equals(java.util.List.of("1~3级","4~6级","7~9级","10~12级","13~15级","16~18级","19~21级")),"Native21-value grouping differs");click(screen().shopFilterHit("RequireLevelSelector",false),0);}
        if(tick==705)click(screen().shopFilterChoiceHit("4~6级"),0);
        if(tick==715){check(screen().visibleGoodsIndices().equals(java.util.List.of(3,4,5)),"Inclusive level range failed");check(screen().shopFilterOptions("LevelSelector").equals(java.util.List.of("40","50","60")),"Other facet did not update numeric options");click(screen().shopFilterHit("SchoolSelector",false),0);}
        if(tick==720)click(screen().shopFilterChoiceHit("天策"),0);
        if(tick==735){check(screen().visibleGoodsIndices().equals(java.util.List.of(4)),"Range and discrete AND failed");shot.accept("jx3-shop-range-faceted.png");}
        if(tick==740)click(screen().shopFilterHit("RequireLevelSelector",true),0);
        if(tick==745){check(screen().visibleGoodsIndices().size()==11,"Clearing native range failed");click(screen().shopFilterHit("SchoolSelector",true),0);}
        if(tick==755)click(screen().shopFilterHit("RequireLevelSelector",false),0);
        if(tick==760)click(screen().shopFilterChoiceHit("4~6级"),0);
        if(tick==770)click(screen().shopFilterHit("RequireLevelSelector",false),0);
        if(tick==775)click(screen().shopFilterChoiceHit("19~21级"),0);
        if(tick==785){check(screen().visibleGoodsIndices().equals(java.util.List.of(3,4,5,18,19,20)),"Multiple numeric ranges did not combine with OR");shot.accept("jx3-shop-range-multiple.png");}
        if(tick==790)click(screen().shopFilterHit("RequireLevelSelector",true),0);
        if(tick==795)click(screen().shopFilterHit("HaveReadSelector",false),0);
        if(tick==800)click(screen().shopFilterChoiceHit("未阅读"),0);
        if(tick==810){check(screen().visibleGoodsIndices().size()==14,"Original read-state selector failed");click(screen().shopFilterHit("SkillSelector",false),0);}
        if(tick==815)click(screen().shopFilterChoiceHit("缝纫"),0);
        if(tick==825){check(screen().visibleGoodsIndices().equals(java.util.List.of(1,5,7,11,13,17,19)),"Skill/read cross-filter failed");click(screen().shopFilterHit("SkillSelector",true),0);}
        if(tick==835)click(screen().shopFilterHit("HaveReadSelector",true),0);
        if(tick==845)click(screen().shopFilterHit("CollectFurniture",false),0);
        if(tick==850)click(screen().shopFilterChoiceHit("已收集"),0);
        if(tick==860){check(screen().visibleGoodsIndices().equals(java.util.List.of(0,4,8,12,16,20)),"Original collected-state selector failed");click(screen().shopFilterHit("CollectFurniture",false),0);}
        if(tick==865)click(screen().shopFilterChoiceHit("未收集"),0);
        if(tick==875){check(screen().visibleGoodsIndices().size()==20,"Collection selector OR failed");click(screen().shopFilterHit("CollectFurniture",true),0);}
        if(tick==885)click(screen().shopFilterHit("ScoreSelector",false),0);
        if(tick==890)click(screen().shopFilterChoiceHit("100~120"),0);
        if(tick==900){check(screen().visibleGoodsIndices().equals(java.util.List.of(0,1,2)),"Score range failed");click(screen().shopFilterHit("LevelSelector",false),0);}
        if(tick==905)click(screen().shopFilterChoiceHit("20"),0);
        if(tick==915){check(screen().visibleGoodsIndices().equals(java.util.List.of(1)),"Item-level and score intersection failed");shot.accept("jx3-shop-score-item-level.png");}
        if(tick==920)click(screen().shopFilterHit("LevelSelector",true),0);
        if(tick==925)click(screen().shopFilterHit("ScoreSelector",true),0);
        if(tick==940){check(screen().visibleGoodsIndices().size()==20&&copper()==916,"Filtering or quantity cancel changed wallet/catalog");mc.options.guiScale().set(2);mc.resizeDisplay();}
        if(tick==955){check(screen().shopFilterOptions("RequireLevelSelector").size()==7,"GUI resize lost native range options");shot.accept("jx3-shop-all-filter-types-gui2.png");}
        if(tick==980){screen().onClose();server(p->{
            var r=RpgServer.get(p.server);var data=p.server.overworld().getDataStorage().computeIfAbsent(PlayerProgress::load,PlayerProgress::new,PlayerProgress.KEY);
            var restored=PlayerProgress.load(data.save(new CompoundTag())).character(p.getUUID(),r.rules);check(restored.copper==916&&restored.shopAutoRepair&&restored.shopAutoSell&&restored.shopBuyback.size()==1,"NPC wallet/settings/history did not survive NBT");
            check(RpgShopStock.load(r.shops.stock.save(new CompoundTag())).remaining(npcUuid+"/"+ID+"/offer0",5)==1,"NPC stock NBT changed");
            r.character(p).shopAutoRepair=false;r.character(p).shopAutoSell=false;var npc=p.serverLevel().getEntity(npcUuid);if(npc!=null)npc.discard();r.syncProgress(p);saved=true;
        });}
        if(tick==1010){check(saved&&failure.isEmpty(),"Native shop persistence failed: "+failure);mc.options.guiScale().set(oldScale);mc.resizeDisplay();Files.writeString(mc.gameDirectory.toPath().toAbsolutePath().normalize().getParent().resolve("build/jx3-shop-client-result.txt"),
                "PASS\nProtocol "+com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork.protocolVersion()+"; actual NPC interaction/opening packets, original NewShop small770x625 and ItemBuySure art, 20-cell4x5 paging, real60+32 bag. Normal mouse callbacks bought one and submitted batch3; copper1000->997->988, stock5->1; repair35; sale and partial timed buyback preserve exact NBT; expiry does not refund; auto junk sale5 and persisted auto repair8 on reopen; Chinese character callbacks, GUI2/4 draft preservation, movement/camera; native11-type selectors, faceted options, inclusive/multiple ranges,21-values->7buckets, score/item-level intersection, read/skill/collection filters and clears; quantity step1->3->6->7, typed9999->7/0->1/empty edit/cancel, limit7; exact purchase7/copper958->916, over-limit rejected; live character/stock NBT. Batch-entry helper bypasses physical Shift only. Catalog/metadata/prices are authored test adapters, not original game item/progression/economy data. Physical hardware and TCP shop transactions are not claimed by this single-client run.\n");return true;}
        return false;
    }
}
