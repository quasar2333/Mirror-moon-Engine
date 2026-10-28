package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.client.ControlMode;
import com.ultimate_kevin.mirror_moon_engine.config.Config;
import com.ultimate_kevin.mirror_moon_engine.mixin.KeyboardInputAccessor;
import com.ultimate_kevin.mirror_moon_engine.mixin.MouseInputAccessor;
import com.ultimate_kevin.mirror_moon_engine.mod.Mod;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import org.lwjgl.glfw.GLFW;
import java.nio.file.Files;
import java.util.*;
import java.util.function.Consumer;

/** Disposable, installed Forge client acceptance; never included in the release. */
public final class Jx3CraftingValidation {
    private static int phase, entered, gui, professionStep, groupStep;
    private static BlockPos table;
    private static HudLayout saved;
    private static ControlMode mode;
    private static boolean camera;
    private static double startX, startZ;
    private static float yaw;
    private static int desktopMenuId;
    private static String groupRemembered;
    private static final List<Map<String,Object>> metrics = new ArrayList<>();
    private static void check(boolean ok, String why) { if (!ok) throw new IllegalStateException(why); }
    private static void next(int tick) { phase++; entered = tick; }
    private static void server(Consumer<ServerPlayer> action) throws Exception {
        var mc = Minecraft.getInstance(); mc.getSingleplayerServer().submit(() -> { action.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID())); return null; }).get();
    }
    private static Jx3DesktopScreen<?> desktop() { check(Minecraft.getInstance().screen instanceof Jx3DesktopScreen<?>, "Workstation did not open shared desktop"); return (Jx3DesktopScreen<?>) Minecraft.getInstance().screen; }
    private static Jx3CraftingScreen screen() { check(desktop().window(RpgDesktopMenu.CRAFTING) instanceof Jx3CraftingScreen, "Manufacturing window missing"); return (Jx3CraftingScreen) desktop().window(RpgDesktopMenu.CRAFTING); }
    private static Jx3LifeCraftScreen life() { check(desktop().window(RpgDesktopMenu.LIFE_CRAFT) instanceof Jx3LifeCraftScreen,"Life skills overview missing"); return (Jx3LifeCraftScreen)desktop().window(RpgDesktopMenu.LIFE_CRAFT); }
    private static void lifeEntry(int id) throws Exception {
        var field=Jx3LifeCraftScreen.class.getDeclaredField("hits");field.setAccessible(true);
        for(var hit:(List<?>)field.get(life())) {
            var method=hit.getClass().getDeclaredMethod("entry");method.setAccessible(true);
            var entry=(Jx3LifeCraftCatalog.Entry)method.invoke(hit);if(entry.id()!=id)continue;
            method=hit.getClass().getDeclaredMethod("hit");method.setAccessible(true);var r=(Jx3Layout.Rect)method.invoke(hit);
            var view=life().uiViewport();pointer(view.screen(r.x()+r.width()/2d),view.screen(r.y()+r.height()/2d));mouse(0,true);mouse(0,false);return;
        }
        throw new IllegalStateException("Life skill icon missing: "+id);
    }
    private static Jx3ScrollGeometry bar() throws Exception { var m=Jx3CraftingScreen.class.getDeclaredMethod("scrollbar");m.setAccessible(true);return (Jx3ScrollGeometry)m.invoke(screen()); }
    private static void tab(String name) { var b=screen().children().stream().filter(w->w instanceof Jx3OriginalButton button&&button.sourceSection().equals("CheckBox_CraftTitleMod")&&button.getMessage().getString().equals(name)).map(w->(Jx3OriginalButton)w).findFirst().orElseThrow();click(b.getX()+b.getWidth()/2d,b.getY()+b.getHeight()/2d); }
    private static int rowValue(Object row, String name) throws Exception {
        var method=row.getClass().getDeclaredMethod(name);method.setAccessible(true);return (int)method.invoke(row);
    }
    private static List<?> rows() throws Exception { return (List<?>)field("listRows"); }
    private static void group(int id) throws Exception {
        var values=rows();var method=Jx3CraftingScreen.class.getDeclaredMethod("row",int.class);method.setAccessible(true);
        for(int i=0;i<values.size();i++)if(rowValue(values.get(i),"recipe")<0&&rowValue(values.get(i),"group")==id){
            var r=(Jx3Layout.Rect)method.invoke(screen(),i);int top=(int)field("panelY")+75;
            check(r.y()>=top&&r.y()+r.height()<=top+153,"Group header not visible for native click: "+id);
            click(r.x()+30,r.y()+r.height()/2d);return;
        }
        throw new IllegalStateException("Original group header missing: "+id);
    }
    private static void childrenOnlyIn(int id) throws Exception {
        int children=0;for(var row:rows())if(rowValue(row,"recipe")>=0){check(rowValue(row,"group")==id,"Another group remained expanded");children++;}
        check(id<0?children==0:children>0,"Group visibility state incorrect");
    }
    private static void photo(String name) { var mc=Minecraft.getInstance();net.minecraft.client.Screenshot.grab(mc.gameDirectory,"jx3-crafting-"+name+".png",mc.getMainRenderTarget(),ignored->{}); }
    private static Object field(String name) throws Exception { var f = Jx3CraftingScreen.class.getDeclaredField(name); f.setAccessible(true); return f.get(screen()); }
    private static void pointer(double x, double y) { var mc = Minecraft.getInstance(); var w = mc.getWindow(); ((MouseInputAccessor) mc.mouseHandler).mirrorMoon$onMove(w.getWindow(), x*w.getScreenWidth()/w.getGuiScaledWidth(), y*w.getScreenHeight()/w.getGuiScaledHeight()); }
    private static void mouse(int button, boolean down) { var mc = Minecraft.getInstance(); ((MouseInputAccessor) mc.mouseHandler).mirrorMoon$onPress(mc.getWindow().getWindow(), button, down ? GLFW.GLFW_PRESS : GLFW.GLFW_RELEASE, 0); }
    private static void key(int key, boolean down) { var mc = Minecraft.getInstance(); ((KeyboardInputAccessor) mc.keyboardHandler).mirrorMoon$keyPress(mc.getWindow().getWindow(), key, 0, down ? GLFW.GLFW_PRESS : GLFW.GLFW_RELEASE, 0); }
    private static void click(double x, double y) { var view = screen().uiViewport(); pointer(view.screen(x), view.screen(y)); mouse(0, true); mouse(0, false); }
    private static void type(EditBox edit, String value) {
        edit.setValue(""); click(edit.getX()+3, edit.getY()+edit.getHeight()/2d);
        check(edit.isFocused(), "Original search/quantity failed to focus"); var mc = Minecraft.getInstance();
        for (int point : value.codePoints().toArray()) ((KeyboardInputAccessor) mc.keyboardHandler).mirrorMoon$charTyped(mc.getWindow().getWindow(), point, 0);
        check(edit.getValue().equals(value), "Native character callback missed original field: " + value);
    }
    private static void search(String value) throws Exception { type((EditBox) field("search"), value); }
    private static void row() throws Exception { click((int) field("panelX")+50, (int) field("panelY")+82); }
    private static void button(String section) {
        var b = screen().children().stream().filter(w -> w instanceof Jx3OriginalButton button && button.sourceSection().equals(section)).map(w -> (Jx3OriginalButton) w).findFirst().orElseThrow();
        click(b.getX()+b.getWidth()/2d, b.getY()+b.getHeight()/2d);
    }
    private static RpgBagStorage bag(ServerPlayer p) { return RpgServer.get(p.server).bags.get(p); }
    private static int count(ServerPlayer p, Item item) { int n=0; for (int address:RpgBagStorage.itemAddresses()) if (bag(p).enabled(address)&&bag(p).getItem(address).is(item)) n+=bag(p).getItem(address).getCount(); return n; }
    private static RpgCraftingMenu menu(ServerPlayer p) { check(p.containerMenu instanceof RpgCraftingMenu, "Server did not replace original CraftingMenu"); return (RpgCraftingMenu) p.containerMenu; }
    private static void clear(ServerPlayer p) { bag(p).clearContent(); RpgServer.get(p.server).character(p).lockedInventory.clear(); }
    private static void selected(String id) { check(screen().getMenu().selected()!=null&&screen().getMenu().selected().getId().toString().equals(id), "Search selection did not reach server: "+id); }
    private static void snapshot(String name) throws Exception {
        var mc=Minecraft.getInstance(); var menu=screen().getMenu(); metrics.add(Map.of("phase",name,"gui",mc.options.guiScale().get(),"uiScale",HudSettings.get().uiScale,"query",((EditBox)field("search")).getValue(),"selection",menu.selected()==null?"":menu.selected().getId().toString(),"remaining",menu.remaining(),"completed",menu.completed(),"problem",menu.problem()));
        Files.writeString(mc.gameDirectory.toPath().getParent().resolve("build/ui-port/crafting-native-metrics.json"),SkillCodec.GSON.toJson(metrics));
        net.minecraft.client.Screenshot.grab(mc.gameDirectory,"jx3-crafting-"+name+".png",mc.getMainRenderTarget(),ignored->{});
    }
    public static boolean tick(int tick, Consumer<String> shot) throws Exception {
        check(tick<2800,"Crafting workflow timed out at "+phase); var mc=Minecraft.getInstance(); if(phase>0&&tick-entered<24)return false;
        switch(phase) {
            case 0 -> { if(tick<10)return false; check(mc.getSingleplayerServer().getWorldData().getLevelName().equals("MirrorMoon-JX3-Backpack-Validation"),"Disposable world required");
                saved=SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(HudSettings.get()),HudLayout.class); gui=mc.options.guiScale().get(); mode=Config.GSON.instance().controlMode; camera=Mod.enabled;
                Config.GSON.instance().controlMode=ControlMode.TRADITIONAL; Mod.enabled=true; mc.setScreen(null); HudSettings.set(new HudLayout()); mc.options.guiScale().set(2); mc.resizeDisplay();
                server(p->{Jx3NativeEquipmentValidation.prepare(p);clear(p);bag(p).setItem(0,new ItemStack(Items.OAK_LOG,3));table=p.blockPosition().offset(2,0,0);p.serverLevel().setBlock(table,Blocks.CRAFTING_TABLE.defaultBlockState(),3);p.serverLevel().setWeatherParameters(6000,0,false,false);});
                var model=mc.getItemRenderer().getModel(new ItemStack(RpgBagRegistry.RECIPE_BOOK.get()),mc.level,mc.player,0);
                check(model.getParticleIcon().contents().name().toString().equals("mirror_moon_engine:gui/jx3/fdd118ecfbffb45b0962462186b0fbbbbbed711e8fe635cdc009ddbf455b4e24"),"Recipe book still resolves missing atlas sprite");next(tick); }
            case 1 -> {server(p->{p.openMenu(p.level().getBlockState(table).getMenuProvider(p.level(),table));menu(p);});next(tick);}
            case 2 -> {screen();search("minecraft:oak_planks");next(tick);}
            case 3 -> {row();next(tick);}
            case 4 -> {selected("minecraft:oak_planks");type((EditBox)field("quantity"),"2");button("Btn_Make");next(tick);}
            case 5 -> {if(screen().getMenu().remaining()>0)return false;server(p->{check(count(p,Items.OAK_LOG)==1&&count(p,Items.OAK_PLANKS)==8,"Batch consumed or produced incorrect counts");check(menu(p).completed()==2,"Batch count mismatch");RpgServer.get(p.server).character(p).lockedInventory.add(0);});snapshot("planks-gui2");type((EditBox)field("quantity"),"1");button("Btn_Make");next(tick);}
            case 6 -> {server(p->{check(menu(p).problem()==1&&count(p,Items.OAK_LOG)==1,"Locked materials were consumed");clear(p);for(int i=0;i<3;i++)bag(p).setItem(i,new ItemStack(Items.MILK_BUCKET));bag(p).setItem(3,new ItemStack(Items.WHEAT,3));bag(p).setItem(4,new ItemStack(Items.SUGAR,2));bag(p).setItem(5,new ItemStack(Items.EGG));});tab("烹饪");search("minecraft:cake");next(tick);}
            case 7 -> {row();next(tick);}
            case 8 -> {selected("minecraft:cake");button("Btn_Make");next(tick);}
            case 9 -> {server(p->{check(count(p,Items.CAKE)==1&&count(p,Items.BUCKET)==3&&count(p,Items.MILK_BUCKET)==0&&count(p,Items.WHEAT)==0,"Shaped recipe or returned buckets incorrect");});snapshot("cake-gui2");mc.options.guiScale().set(4);HudSettings.get().uiScale=1.25;mc.resizeDisplay();next(tick);}
            case 10 -> {snapshot("cake-gui4-ui125");server(p->{clear(p);for(int i=0;i<RpgBagStorage.BASE;i++)bag(p).setItem(RpgBagStorage.address(0,i),new ItemStack(Items.COBBLESTONE,64));bag(p).setItem(0,new ItemStack(Items.HONEY_BOTTLE,8));bag(p).setItem(1,ItemStack.EMPTY);});tab("梓匠");check(((EditBox)field("search")).getValue().isEmpty(),"Profession switch retained stale query");search("minecraft:honey_block");next(tick);}
            case 11 -> {row();next(tick);}
            case 12 -> {selected("minecraft:honey_block");button("Btn_Make");next(tick);}
            case 13 -> {server(p->{check(menu(p).problem()==2&&count(p,Items.HONEY_BOTTLE)==8&&count(p,Items.HONEY_BLOCK)==0&&count(p,Items.GLASS_BOTTLE)==0,"Failed remainder capacity check changed items");});snapshot("remainder-no-space");server(p->bag(p).setItem(2,ItemStack.EMPTY));button("Btn_Make");next(tick);}
            case 14 -> {server(p->{check(count(p,Items.HONEY_BLOCK)==1&&count(p,Items.GLASS_BOTTLE)==4&&count(p,Items.HONEY_BOTTLE)==4,"Honey recipe/remainders incorrect");});snapshot("remainder-success");startX=mc.player.getX();startZ=mc.player.getZ();key(GLFW.GLFW_KEY_W,true);next(tick);}
            case 15 -> {key(GLFW.GLFW_KEY_W,false);check(Math.hypot(mc.player.getX()-startX,mc.player.getZ()-startZ)>.02,"Crafting screen blocked movement");screen();yaw=Mod.yaw;pointer(mc.getWindow().getGuiScaledWidth()-10,8);mouse(1,true);next(tick);}
            case 16 -> {pointer(mc.getWindow().getGuiScaledWidth()-40,30);next(tick);}
            case 17 -> {mouse(1,false);check(Math.abs(Mod.yaw-yaw)>.01,"Crafting screen blocked camera drag");screen();
                server(p->{var menu=menu(p);check(!menu.clickMenuButton(p,RpgCraftingMenu.QUANTITY+1000),"Invalid amount accepted");menu.action(p,0,"minecraft:not_a_recipe",0);check(menu.selected().getId().toString().equals("minecraft:honey_block"),"Unknown recipe changed selection");menu.action(p,1,"",0);p.closeContainer();check(menu.remaining()==0,"Closing screen left queue running");});next(tick);}
            case 18 -> {server(p->{check(count(p,Items.HONEY_BOTTLE)==4&&count(p,Items.HONEY_BLOCK)==1,"Closed craft continued consuming materials");p.openMenu(p.level().getBlockState(table).getMenuProvider(p.level(),table));});next(tick);}
            case 19 -> {
                var names=List.of("梓匠","烹饪","缝纫","医术");
                if(professionStep==0){
                    check(Jx3CraftProfessions.manufacturing().stream().map(Jx3CraftProfessions.Profession::name).toList().equals(List.of("烹饪","缝纫","铸造","医术","梓匠")),"Original table order/names changed");
                    var counts=new TreeMap<Integer,Integer>();
                    for(var recipe:screen().getMenu().recipes()){
                        int id=Jx3CraftProfessions.profession(recipe,recipe.getResultItem(mc.level.registryAccess()));
                        check(Jx3CraftProfessions.manufacturing().stream().anyMatch(p->p.id()==id),"Unreachable recipe: "+recipe.getId());counts.merge(id,1,Integer::sum);
                        check(!Jx3CraftProfessions.groupName(id,Jx3CraftProfessions.group(id,recipe,recipe.getResultItem(mc.level.registryAccess()))).isBlank(),"Recipe group missing from original table");
                    }
                    check(counts.size()==5,"A manufacturing profession has no reachable recipes");
                    metrics.add(Map.of("phase","profession-coverage","counts",counts,"total",screen().getMenu().recipes().size()));
                }
                photo("profession-"+professionStep);
                if(++professionStep<names.size()){tab(names.get(professionStep));entered=tick;}else{tab("铸造");next(tick);}
            }
            case 20 -> {
                if(groupStep==0){childrenOnlyIn(30);photo("group-initial");group(30);}
                else if(groupStep==1){childrenOnlyIn(-1);photo("groups-collapsed");search("minecraft:wooden_sword");}
                else if(groupStep==2){check(rows().size()==1&&rowValue(rows().get(0),"recipe")>=0,"Search did not bypass collapsed groups");row();}
                else if(groupStep==3){selected("minecraft:wooden_sword");photo("groups-search");search("");}
                else if(groupStep==4){childrenOnlyIn(-1);photo("groups-search-cleared");button("CheckBox_Make");}
                else if(groupStep==5){check(rows().isEmpty()&&((List<?>)field("filtered")).isEmpty(),"Material filter left empty group headers");photo("groups-no-materials");button("CheckBox_Make");}
                else if(groupStep==6){childrenOnlyIn(-1);group(120);}
                else if(groupStep==7){childrenOnlyIn(120);check(screen().getMenu().selected()!=null,"Expanding group did not select first recipe");groupRemembered=screen().getMenu().selected().getId().toString();photo("group-products");tab("医术");}
                else if(groupStep==8){tab("铸造");}
                else {
                    selected(groupRemembered);childrenOnlyIn(120);photo("group-remembered");
                    var list=(List<?>)field("filtered");check(list.size()>11,"Forging profession lacks scrollable recipes");
                    for(var index:list)check(Jx3CraftProfessions.profession(screen().getMenu().recipes().get((Integer)index),screen().getMenu().recipes().get((Integer)index).getResultItem(mc.level.registryAccess()))==Jx3CraftProfessions.FORGING,"Profession leaked another recipe type");
                    var r=bar().thumb();check(r!=null,"Original scroll thumb missing");var v=screen().uiViewport();pointer(v.screen(r.x()+2),v.screen(r.y()+4));mouse(0,true);next(tick);break;
                }
                groupStep++;entered=tick;
            }
            case 21 -> {var r=bar().track();var v=screen().uiViewport();pointer(v.screen(r.x()+2),v.screen(r.y()+r.height()-2));next(tick);}
            case 22 -> {mouse(0,false);check((int)field("scroll")>0,"Native thumb drag did not scroll recipe list");photo("category-scroll");tab("梓匠");search("minecraft:oak_planks");server(p->{clear(p);bag(p).setItem(0,new ItemStack(Items.OAK_LOG,4));});next(tick);}
            case 23 -> {row();next(tick);}
            case 24 -> {selected("minecraft:oak_planks");button("CheckBox_MakeAll");button("Btn_Make");next(tick);}
            case 25 -> {if(screen().getMenu().remaining()>0)return false;server(p->{check(menu(p).completed()==4&&menu(p).problem()==0&&count(p,Items.OAK_LOG)==0&&count(p,Items.OAK_PLANKS)==16,"Make-all did not end cleanly at available count");});snapshot("make-all-complete");
                desktopMenuId=screen().getMenu().containerId;Jx3DesktopScreen.open(RpgDesktopMenu.CHARACTER);Jx3DesktopScreen.open(RpgDesktopMenu.SKILLS);next(tick);}
            case 26 -> {check(desktop().window(RpgDesktopMenu.BAG)!=null&&desktop().window(RpgDesktopMenu.CHARACTER)!=null&&desktop().window(RpgDesktopMenu.SKILLS)!=null,"Shared bag/character/skills missing");check(desktop().getMenu().containerId==desktopMenuId,"Opening peers replaced manufacturing menu");photo("shared-windows");
                desktop().show(RpgDesktopMenu.CRAFTING);server(p->{bag(p).setItem(0,new ItemStack(Items.OAK_LOG,4));menu(p).action(p,2,"",0);});button("Btn_Close");next(tick);}
            case 27 -> {check(desktop().window(RpgDesktopMenu.CRAFTING)==null&&desktop().window(RpgDesktopMenu.BAG)!=null&&desktop().window(RpgDesktopMenu.SKILLS)!=null,"Closing craft removed peer windows");
                server(p->{var m=menu(p);check(!m.craftingOpen()&&m.remaining()==0&&m.stillValid(p),"Closed crafting left queue or invalidated desktop");check(count(p,Items.OAK_LOG)==4,"Closed queue consumed materials");m.action(p,2,"",0);check(m.remaining()==0,"Stale craft packet restarted closed workstation");check(RpgRefining.open(RpgServer.get(p.server),p,Jx3EquipmentSlot.MELEE_WEAPON)&&p.containerMenu==m,"Refining replaced shared crafting desktop");});photo("craft-closed-peers-retained");next(tick);}
            case 28 -> {check(desktop().window(RpgDesktopMenu.REFINING)!=null,"Shared refining window missing");server(p->p.openMenu(p.level().getBlockState(table).getMenuProvider(p.level(),table)));next(tick);}
            case 29 -> {screen();check(desktop().window(RpgDesktopMenu.CHARACTER)!=null&&desktop().window(RpgDesktopMenu.SKILLS)!=null,"Reopening workbench lost previous normal windows");
                server(p->{var m=menu(p);m.action(p,0,"minecraft:oak_planks",0);m.action(p,2,"",0);p.teleportTo(table.getX()+25,p.getY(),table.getZ());m.broadcastChanges();check(!m.craftingOpen()&&m.remaining()==0&&m.stillValid(p),"Walking away did not close only manufacturing");});next(tick);}
            case 30 -> {check(desktop().window(RpgDesktopMenu.CRAFTING)==null&&desktop().window(RpgDesktopMenu.BAG)!=null&&desktop().window(RpgDesktopMenu.CHARACTER)!=null,"Distance closure lost normal windows");
                server(p->{check(count(p,Items.OAK_LOG)==4&&count(p,Items.OAK_PLANKS)==16,"Distance cancellation changed materials");check(RpgServer.get(p.server).character(p).copper==777,"Crafting changed RPG wallet");menu(p).action(p,1,"",0);check(menu(p).remaining()==0,"Distant craft request accepted");});photo("distant-workstation-peers-retained");
                desktop().onClose(); next(tick);}
            case 31 -> {key(GLFW.GLFW_KEY_I,true);key(GLFW.GLFW_KEY_I,false);next(tick);}
            case 32 -> {life();check(Jx3LifeCraftCatalog.entries().size()==12,"Original overview table incomplete");photo("life-overview-gui4");
                server(p->{clear(p);bag(p).setItem(0,new ItemStack(Items.OAK_PLANKS,2));bag(p).setItem(1,new ItemStack(Items.STICK,1));});lifeEntry(6);next(tick);}
            case 33 -> {screen();check((int)field("profession")==6&&life()!=null,"Overview did not open selected profession or preserve itself");search("minecraft:wooden_sword");next(tick);}
            case 34 -> {selected("minecraft:wooden_sword");button("Btn_Make");next(tick);}
            case 35 -> {server(p->{check(menu(p).craftingOpen()&&menu(p).problem()==4&&menu(p).remaining()==0,"Distant overview manufacturing was allowed or closed preview");check(count(p,Items.OAK_PLANKS)==2&&count(p,Items.STICK)==1&&count(p,Items.WOODEN_SWORD)==0,"Distant preview consumed materials");});snapshot("life-distant-preview");
                desktopMenuId=screen().getMenu().containerId;desktop().show(RpgDesktopMenu.LIFE_CRAFT);lifeEntry(15);
                check(screen().getMenu().containerId==desktopMenuId&&(int)field("profession")==15,"Overview changed shared menu while choosing profession");search("minecraft:oak_planks");
                server(p->{p.teleportTo(table.getX()+1,table.getY(),table.getZ()+1);clear(p);bag(p).setItem(0,new ItemStack(Items.OAK_LOG,3));});next(tick);}
            case 36 -> {selected("minecraft:oak_planks");button("Btn_Make");next(tick);}
            case 37 -> {server(p->{check(menu(p).completed()==1&&count(p,Items.OAK_LOG)==2&&count(p,Items.OAK_PLANKS)==4,"Overview manufacturing failed by actual table");p.serverLevel().setBlock(table,Blocks.AIR.defaultBlockState(),3);});snapshot("life-manufactured");button("Btn_Make");next(tick);}
            case 38 -> {server(p->{check(menu(p).problem()==4&&menu(p).remaining()==0&&count(p,Items.OAK_LOG)==2,"Removed workstation still manufactured");});snapshot("life-table-removed");button("Btn_Close");next(tick);}
            case 39 -> {life();check(desktop().window(RpgDesktopMenu.CRAFTING)==null,"Overview closing manufacturing failed");desktop().show(RpgDesktopMenu.LIFE_CRAFT);
                mc.options.guiScale().set(2);HudSettings.get().uiScale=1;mc.resizeDisplay();photo("life-overview-gui2");
                var r=life().desktopBounds();pointer(r.x()+30,r.y()+5);mouse(0,true);next(tick);}
            case 40 -> {var r=life().desktopBounds();pointer(r.x()+50,r.y()+15);next(tick);}
            case 41 -> {mouse(0,false);photo("life-overview-dragged");lifeEntry(1);check(desktop().front() instanceof Jx3LifeCraftScreen,"Unavailable gathering icon launched another window");
                server(p->{var before=p.containerMenu;RpgServer.get(p.server).openCrafting(p,999);check(before==p.containerMenu,"Unknown profession accepted");before.setCarried(new ItemStack(Items.DIAMOND));RpgServer.get(p.server).openCrafting(p,6);check(before==p.containerMenu&&before.getCarried().is(Items.DIAMOND),"Manufacturing opening lost carried item");before.setCarried(ItemStack.EMPTY);before.broadcastChanges();});
                key(GLFW.GLFW_KEY_I,true);key(GLFW.GLFW_KEY_I,false);next(tick);}
            case 42 -> {check(!(mc.screen instanceof Jx3DesktopScreen<?> d)||d.window(RpgDesktopMenu.LIFE_CRAFT)==null,"I key did not close overview");
                HudSettings.set(saved);HudSettings.save();mc.options.guiScale().set(gui);mc.resizeDisplay();Config.GSON.instance().controlMode=mode;Mod.enabled=camera;
                Files.writeString(mc.gameDirectory.toPath().getParent().resolve("build/jx3-crafting-client-result.txt"),"PASS\nLife skills overview I-key open/close, original three rows, 12 table entries, selected manufacturing profession, shared menu and overview retention, distant recipe preview with server rejection, actual nearby workstation manufacture, removed-table rejection without item loss, unknown profession and carried-item protection, GUI2/GUI4 and draggable overview. Original CraftBelongName groups, exclusive expansion, collapse, flat search and restored collapse state, empty craftable filter, first-item selection and per-profession remembered selection, variable-height scrolled hit testing. Original craft.txt manufacturing names/order, all five corresponding original backgrounds, exhaustive recipe routing coverage, search reset, native dragged scrollbar, shared bag/character/skills/refining menu, peer retention on close/distance/reopen, closed/distant craft packet rejection, clean make-all completion. Retained actual workstation, search/quantity callbacks, batch, locked material, shaped/remainder atomicity, GUI2/GUI4 UI1.25, movement/camera and recipe atlas acceptance. Controlled callbacks; not physical input/IME or external TCP.\n");return true;}

        }
        return false;
    }
}
