package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3ItemShortcut;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import java.nio.file.Files;
import java.util.List;
import java.util.function.Consumer;
import org.lwjgl.glfw.GLFW;

/** Opt-in real ender-chest/menu/packet checks, confined to the disposable validation world. */
public final class Jx3PersonalBankValidation {
    private static volatile boolean prepared,saved,closed;
    private static volatile String failure="";
    private static net.minecraft.core.BlockPos position;
    private static int oldGuiScale;
    private static final java.util.List<java.util.Map<String,Object>> controlMetrics=new java.util.ArrayList<>();
    private static Jx3OriginalButton.Paint painted(String name,String label){return screen().bankButtonPaints().stream()
            .filter(p->p.section().equals(name)&&(label==null||p.label().equals(label))).findFirst().orElseThrow();}
    private static void near(double actual,double expected,String field){check(Math.abs(actual-expected)<.0001,field+": "+actual+" != "+expected);}
    private static void point(Jx3ControlLayout.Box box){
        var s=screen();var mc=Minecraft.getInstance();double x=s.screenCoordinate(box.x()+box.width()*.5),y=s.screenCoordinate(box.y()+box.height()*.5);
        ((com.ultimate_kevin.mirror_moon_engine.mixin.MouseInputAccessor)mc.mouseHandler).mirrorMoon$onMove(mc.getWindow().getWindow(),
                x*mc.getWindow().getScreenWidth()/mc.getWindow().getGuiScaledWidth(),y*mc.getWindow().getScreenHeight()/mc.getWindow().getGuiScaledHeight());
    }
    private static void clickBox(Jx3ControlLayout.Box r){clickAt(r.x()+r.width()*.5,r.y()+r.height()*.5,0);}
    private static void verifyControls(String stage)throws Exception {
        var s=screen();var r=s.bankBounds();var cu=painted("Btn_CU",null);var stack=painted("Btn_Stack",null);
        near(cu.bounds().x(),r.x()+31,"Source bank footer X");near(cu.bounds().y(),r.y()+r.height()-20,"Source bank footer Y");
        near(stack.bounds().x()-cu.bounds().x(),38,"Source bank footer interval");
        for(var p:List.of(cu,stack)){check(p.fontScheme()==18,"Bank footer font changed");check(p.text().equals(p.bounds()),"Bank footer bypassed authored Text child");near(p.text().height(),14,"Bank text height");}
        var tabs=s.bankButtonPaints().stream().filter(p->p.section().equals("CheckBox_FilterMain")).sorted(java.util.Comparator.comparingDouble(p->p.bounds().x())).toList();
        check(tabs.size()==9,"Bank main category count changed");double x=r.x()+30;
        for(var p:tabs){double advance=Jx3UiSkin.font(18).getSplitter().stringWidth(p.label());near(p.bounds().x(),x,"Bank category floating flow");
            near(p.bounds().width(),advance+10,"Bank AutoSize width");near(p.text().x(),x+3.5,"Bank category text X");
            near(p.image().y(),p.bounds().y()+5.5,"Bank highlight Y");near(p.image().height(),9.5,"Bank highlight height");x+=advance+10;}
        var selector=s.bankControlPaints().stream().filter(p->p.control().equals("Wnd_Selector")).findFirst().orElseThrow();
        near(selector.bounds().x(),r.x()+r.width()-89.5,"Bank selector Lua X");near(selector.bounds().y(),r.y()+39.5,"Bank selector original Y");
        near(selector.text().x(),selector.bounds().x()+1.5,"Bank selector parent text X");near(selector.text().y(),selector.bounds().y()+2,"Bank selector parent text Y");
        near(selector.text().width(),68.5,"Bank selector clipping width");near(selector.image().y(),selector.bounds().y()+2.5,"Bank selector arrow Y");
        var mainLine=s.bankControlPaints().stream().filter(p->p.control().equals("Image_Line")).findFirst().orElseThrow().image();
        var subLine=s.bankControlPaints().stream().filter(p->p.control().equals("Image_Line_1")).findFirst().orElseThrow().image();
        near(mainLine.width()-subLine.width(),84.5,"Bank-specific separator exclusion");near(subLine.height(),15.5,"Bank separator half-pixel height");
        controlMetrics.add(java.util.Map.of("stage",stage,"guiScale",Minecraft.getInstance().options.guiScale().get(),"uiScale",HudSettings.get().uiScale,
                "buttons",s.bankButtonPaints(),"controls",s.bankControlPaints()));
        Files.writeString(Minecraft.getInstance().gameDirectory.toPath().toAbsolutePath().normalize().getParent().resolve("build/ui-port/bank-control-native-metrics.json"),
                com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillCodec.GSON.toJson(controlMetrics));
    }
    private static Jx3PersonalBankScreen screen(){return (Jx3PersonalBankScreen)Minecraft.getInstance().screen;}
    private static RpgBankMenu menu(){return (RpgBankMenu)Minecraft.getInstance().player.containerMenu;}
    private static void check(boolean value,String message){if(!value)throw new IllegalStateException(message);}
    private static void clickAt(double x,double y,int button){var s=screen();x=s.screenCoordinate(x);y=s.screenCoordinate(y);check(s.mouseClicked(x,y,button),"Native click rejected");s.mouseReleased(x,y,button);}
    private static void click(int index,int button){var s=screen();var slot=menu().slots.get(index);check(slot.x>-9000&&slot.y>-9000,"Hidden slot "+index);clickAt(s.getGuiLeft()+slot.x+8,s.getGuiTop()+slot.y+8,button);}
    private static void button(String label,boolean bank){var s=screen();var widget=s.children().stream().filter(w->w instanceof AbstractWidget a&&a.getMessage().getString().equals(label)&&(a.getX()<s.getGuiLeft())==bank).map(w->(AbstractWidget)w).findFirst().orElseThrow();clickAt(widget.getX()+widget.getWidth()/2d,widget.getY()+widget.getHeight()/2d,0);}
    private static void revealBank(int index){var s=screen();var bounds=s.bankBounds();double x=s.screenCoordinate(bounds.x()+bounds.width()-25),y=s.screenCoordinate(bounds.y()+bounds.height()-47);s.mouseScrolled(x,y,1000);for(int attempt=0;attempt<200;attempt++){var slot=menu().slots.get(index);if(slot.x>-9000&&slot.y>-9000)return;s.mouseScrolled(x,y,-1);}throw new IllegalStateException("Cannot reveal bank slot "+index);}
    static void open(net.minecraft.server.level.ServerPlayer player){
        var state=player.serverLevel().getBlockState(position);
        state.use(player.serverLevel(),player,net.minecraft.world.InteractionHand.MAIN_HAND,
                new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(position),net.minecraft.core.Direction.UP,position,false));
        check(player.containerMenu instanceof RpgBankMenu,"Real ender block did not open the personal-bank menu");
    }
    public static boolean tick(int tick,Consumer<String> shot)throws Exception {
        var mc=Minecraft.getInstance();
        if(tick==20){
            controlMetrics.clear();
            check(mc.getSingleplayerServer().getWorldData().getLevelName().equals("MirrorMoon-JX3-Backpack-Validation"),"Bank driver requires disposable world");
            Files.deleteIfExists(mc.gameDirectory.toPath().toAbsolutePath().normalize().getParent().resolve("build/jx3-personal-bank-client-result.txt"));
            mc.setScreen(null);var id=mc.player.getUUID();mc.getSingleplayerServer().execute(()->{
                try{
                    var p=mc.getSingleplayerServer().getPlayerList().getPlayer(id);var r=RpgServer.get(p.server);p.closeContainer();p.getInventory().clearContent();
                    p.getInventory().setItem(0,new ItemStack(Items.DIAMOND_SWORD));p.getInventory().selected=0;p.getFoodData().setFoodLevel(10);
                    p.inventoryMenu.broadcastFullState();
                    var bag=r.bags.initialize(p);bag.clearContent();
                    var bags=List.of(RpgBagRegistry.TRAVELLER_BAG.get(),RpgBagRegistry.SMALL_BAG.get(),RpgBagRegistry.SOFT_SILK_BAG.get(),RpgBagRegistry.LANTERN_BAG.get(),RpgBagRegistry.SILK_BAG.get());
                    for(int index=0;index<5;index++)bag.setItem(index,new ItemStack(bags.get(index)));
                    bag.setItem(5,new ItemStack(Items.APPLE,12));r.character(p).itemShortcuts.put(0,Jx3ItemShortcut.of(bag.getItem(5)));r.character(p).loadout.set(0,"");
                    r.character(p).bankPackages=0;r.grantCurrency(p,312000-r.character(p).copper);r.banks.forget(p);
                    p.getPersistentData().getCompound(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG).remove(RpgBanks.KEY);
                    p.getEnderChestInventory().clearContent();var diamonds=new ItemStack(Items.DIAMOND,64);diamonds.getOrCreateTag().putString("bank","native protocol 21");p.getEnderChestInventory().setItem(26,diamonds);
                    position=p.blockPosition().offset(2,0,1);p.serverLevel().setBlock(position,Blocks.ENDER_CHEST.defaultBlockState(),3);p.serverLevel().setBlock(position.above(),Blocks.AIR.defaultBlockState(),3);
                    open(p);var nine=diamonds.copy();nine.setCount(9);r.banks.get(p).setItem(RpgBagStorage.address(0,27),nine);
                    check(p.getEnderChestInventory().isEmpty(),"Legacy ender contents duplicated");prepared=true;
                }catch(Throwable problem){failure=problem.toString();}
            });
        }
        if(tick==40){check(prepared&&failure.isEmpty(),"Bank fixture failed: "+failure);check(mc.screen instanceof Jx3PersonalBankScreen,"Opening packet did not select original bank screen");check(menu().purchased()==0&&menu().bankCapacity(0)==60,"Initial bank data did not synchronize");verifyControls("bank-open");shot.accept("jx3-personal-bank-original-open.png");}
        if(tick==42)point(painted("Btn_CU",null).bounds());
        if(tick==45){check(painted("Btn_CU",null).state().equals("hover"),"Original bank footer hover missed its source bounds");verifyControls("bank-footer-hover");shot.accept("jx3-bank-source-footer-hover.png");}
        if(tick==50)button("购",true);
        if(tick==60){screen().keyPressed(GLFW.GLFW_KEY_ESCAPE,0,0);check(menu().purchased()==0&&mc.screen instanceof Jx3PersonalBankScreen,"Cancel purchased package or closed bank");}
        // Five real original purchase controls and confirmation buttons.
        if(tick>=70&&tick<=190&&(tick-70)%30==0)button("购",true);
        if(tick>=75&&tick<=195&&(tick-75)%30==0){var r=screen().purchaseButton(true);clickAt(r.x()+r.width()/2d,r.y()+r.height()/2d,0);}
        if(tick>=90&&tick<=210&&(tick-90)%30==0){int expected=(tick-90)/30+1;check(menu().purchased()==expected,"Purchase did not synchronize count "+expected);}
        if(tick==215){check(RpgClient.state.get("copper").getAsLong()==50000,"Five expansions did not charge original copper prices");shot.accept("jx3-personal-bank-five-open-slots.png");}
        if(tick>=220&&tick<=300&&(tick-220)%20==0)click((tick-220)/20,0);
        if(tick>=225&&tick<=305&&(tick-225)%20==0)click(RpgBankMenu.BANK+RpgBagStorage.BAG_SLOTS+(tick-225)/20,0);
        int source=RpgBankMenu.BANK+RpgBagStorage.address(0,26);
        if(tick==320){check(menu().bankCapacities().equals(List.of(60,32,12,30,30,26))&&menu().getCarried().isEmpty(),"Actual equipped bank bag capacities failed");shot.accept("jx3-personal-bank-six-groups.png");revealBank(source);}
        if(tick==323)Jx3FeedbackValidation.hoverSlot(screen(),source);
        if(tick==325){Jx3FeedbackValidation.verifySlotBox(screen(),source,20,"bank-extended-base26");shot.accept("jx3-inventory-box-bank-cell40.png");}
        if(tick==326)Jx3FeedbackValidation.hoverSlot(screen(),RpgBankMenu.BANK+RpgBagStorage.BAG_SLOTS);
        if(tick==328){Jx3FeedbackValidation.verifySlotBox(screen(),RpgBankMenu.BANK+RpgBagStorage.BAG_SLOTS,22,"bank-bag-icon44");shot.accept("jx3-inventory-box-bank-bag44.png");}
        if(tick==330){screen().slotClicked(menu().slots.get(source),source,0,net.minecraft.world.inventory.ClickType.QUICK_MOVE);check(screen().bankQuantityInput()!=null,"Native Shift-left bank dispatch did not open dialog");screen().keyPressed(GLFW.GLFW_KEY_ESCAPE,0,0);}
        if(tick==335){screen().slotClicked(menu().slots.get(source),source,1,net.minecraft.world.inventory.ClickType.QUICK_MOVE);check(menu().getCarried().isEmpty()&&screen().bankQuantityInput()==null&&menu().slots.get(source).getItem().getCount()==64,"Shift-right withdrew bank contents");screen().slotClicked(menu().slots.get(source),source,0,net.minecraft.world.inventory.ClickType.QUICK_MOVE);}
        if(tick==345){check(screen().bankQuantityInput()!=null,"Original bank quantity dialog did not open");screen().bankQuantityInput().setValue("7");shot.accept("jx3-personal-bank-original-split.png");screen().keyPressed(GLFW.GLFW_KEY_ENTER,0,0);}
        if(tick==360){check(menu().getCarried().getCount()==7&&menu().slots.get(source).getItem().getCount()==57,"Actual bank packet21 split failed");click(0,0);}
        if(tick==375){click(0,1);}
        if(tick==390){check(menu().slots.get(source).getItem().getCount()==64&&menu().slots.get(0).getItem().isEmpty(),"Deposit did not restore identical 64 stack");click(source,1);}
        if(tick==405){check(menu().slots.get(0).getItem().getCount()==64&&menu().slots.get(source).getItem().isEmpty(),"Right-click withdrawal lost item stack");click(0,1);}
        if(tick==410)clickBox(painted("CheckBox_FilterMain","装备").bounds());
        if(tick==412){check(painted("CheckBox_FilterMain","装备").state().startsWith("checked"),"Bank category click did not select equipment");verifyControls("bank-equipment");shot.accept("jx3-bank-source-equipment.png");clickBox(painted("CheckBox_FilterMain","全部").bounds());}
        if(tick==414){var r=screen().bankBounds();clickAt(r.x()+r.width()-40,r.y()+49,0);check(screen().bankFilterPopup()!=null,"Bank source selector callback missed");}
        if(tick==416){var r=screen().bankFilterPopup().geometry();clickAt(r.x()+r.padding()+3,r.itemY(1)+3,0);}
        if(tick==418){check(screen().bankExtraFilter()==2,"Bank source selector did not choose limited items");verifyControls("bank-limited");shot.accept("jx3-bank-source-selector-clear.png");}
        if(tick==419){clickBox(painted("Btn_ClearFilter",null).bounds());check(screen().bankExtraFilter()==0&&screen().bankFilterPopup()==null,"Bank parent stole the clear-child click");}
        if(tick==420){button("堆叠",true);}
        if(tick==425){check(screen().bankSearch().getHeight()==9,"Original bank search height changed");Jx3EmbeddedValidation.originalSearch(screen().bankSearch(),10,"钻石",screen()::screenCoordinate);}
        if(tick==430)shot.accept("jx3-personal-bank-original-search-selection.png");
        if(tick==435){check(menu().bank().getItem(0).getCount()==64&&menu().bank().getItem(1).getCount()==9,"Original stacking did not conserve 73 diamonds");screen().bankSearch().setValue("钻石");shot.accept("jx3-personal-bank-search-stacked.png");oldGuiScale=mc.options.guiScale().get();mc.options.guiScale().set(4);mc.options.save();GLFW.glfwSetWindowSize(mc.getWindow().getWindow(),960,600);}
        if(tick==450){mc.resizeDisplay();}
        if(tick==460){int first=RpgBankMenu.BANK;revealBank(first);screen().slotClicked(menu().slots.get(first),first,0,net.minecraft.world.inventory.ClickType.QUICK_MOVE);check(screen().bankQuantityInput()!=null,"GUI4 Shift bank split failed");}
        if(tick==463)shot.accept("jx3-inventory-shift-personal-bank-gui4.png");
        if(tick==465){var bounds=screen().bankBounds();check(bounds.x()>=0&&bounds.y()>=0&&bounds.y()+bounds.height()<=screen().height&&screen().getGuiLeft()+screen().getXSize()<=screen().width,"Dual-pane bank clipped at GUI scale4");verifyControls("bank-gui4");shot.accept("jx3-personal-bank-960x600-scale4.png");var id=mc.player.getUUID();mc.getSingleplayerServer().execute(()->{
            try{var p=mc.getSingleplayerServer().getPlayerList().getPlayer(id);var r=RpgServer.get(p.server);p.saveWithoutId(new net.minecraft.nbt.CompoundTag());
                var root=p.getPersistentData().getCompound(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG).getCompound(RpgBanks.KEY);var restored=RpgBagStorage.load(root.getCompound("Data"));
                check(root.getBoolean("Initialized")&&restored.capacity(1)==32&&restored.getItem(0).getCount()+restored.getItem(1).getCount()==73,"Actual player NBT lost personal bank");saved=true;
            }catch(Throwable problem){failure=problem.toString();}
        });}
        if(tick==475){screen().keyPressed(GLFW.GLFW_KEY_ESCAPE,0,0);check(menu().getCarried().isEmpty()&&menu().bank().getItem(0).getCount()==64,"GUI4 split cancellation changed bank");}
        if(tick==485){check(saved&&failure.isEmpty(),"Personal bank save failed: "+failure);revealBank(RpgBankMenu.BANK+1);click(RpgBankMenu.BANK+1,0);}
        if(tick==500){check(menu().getCarried().getCount()==9,"Bank close cursor fixture changed");screen().onClose();}
        if(tick==520){check(mc.screen==null,"Personal bank close failed");var id=mc.player.getUUID();mc.getSingleplayerServer().execute(()->{
            try{var p=mc.getSingleplayerServer().getPlayerList().getPlayer(id);var r=RpgServer.get(p.server);check(r.bags.get(p).getItem(0).getCount()==9,"Close did not return cursor to actual bag");r.banks.forget(p);open(p);check(r.banks.get(p).getItem(0).getCount()==64&&r.character(p).bankPackages==5,"Close/reopen lost saved bank or purchased count");closed=true;}catch(Throwable problem){failure=problem.toString();}
        });}
        if(tick==540){check(closed&&failure.isEmpty()&&menu().purchased()==5,"Personal bank reload failed: "+failure);screen().onClose();RpgClient.castSlot(0);}
        if(tick==555)check(RpgClient.state.getAsJsonObject("cast").has("inventoryUse"),"Existing skill shortcut did not survive personal bank");
        if(tick==590){check(RpgClient.state.getAsJsonArray("slots").get(0).getAsJsonObject().get("count").getAsInt()==11,"Existing skill shortcut did not consume actual apple");mc.options.guiScale().set(oldGuiScale);mc.options.save();mc.resizeDisplay();
            Files.writeString(mc.gameDirectory.toPath().toAbsolutePath().normalize().getParent().resolve("build/jx3-personal-bank-client-result.txt"),"PASS\nProtocol "+com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork.protocolVersion()+" actual ender-block opening/menu/data/item/button packets; original bank frame and independent search; cancel and five copper-priced expansion confirmations; six groups with actual equipped capacities; source/menu-checked bank split21 and cursor transfer; native Shift QUICK_MOVE dispatch at GUI2/4 opens the original number dialog, cancellation and Shift-right do not withdraw; physical key state is not claimed; right-click deposit/withdrawal and stacking preserved 73 tagged diamonds; actual player NBT, close cursor return and reload; real960x600 GUI4 containment; existing skill shortcut consumed actual backpack apple. Base bank capacity60 remains an adapter limit; original base icon374 uses the verified original animalstuff43 texture; physical input/full original fidelity are not claimed.\n");return true;
        }
        return false;
    }
}
