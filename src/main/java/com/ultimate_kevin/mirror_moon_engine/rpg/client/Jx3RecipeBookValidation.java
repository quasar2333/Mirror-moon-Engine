package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.*;
import org.lwjgl.glfw.GLFW;
import java.nio.file.Files;
import java.util.function.Function;
import java.util.function.Consumer;

/** One native batch for physical books, authoritative interruption and existing item use. */
public final class Jx3RecipeBookValidation {
    private static final String ID="mirror_moon_engine:jx3_recipe_book_validation";
    private static int phase,entered;
    private static void check(boolean ok,String message){if(!ok)throw new IllegalStateException(message);}
    private static <T>T server(Function<ServerPlayer,T> work)throws Exception{
        var mc=Minecraft.getInstance();return mc.getSingleplayerServer().submit(()->work.apply(mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID()))).get();
    }
    private static Jx3BackpackScreen<?> bag(){return (Jx3BackpackScreen<?>)Minecraft.getInstance().screen;}
    private static void next(int tick){phase++;entered=tick;}
    private static void click(int slot,int button){
        var screen=bag();var item=screen.getMenu().slots.get(slot);
        double x=screen.screenCoordinate(screen.getGuiLeft()+item.x+8),y=screen.screenCoordinate(screen.getGuiTop()+item.y+8);
        check(screen.mouseClicked(x,y,button),"Book bag click rejected");screen.mouseReleased(x,y,button);
    }
    private static boolean busy()throws Exception{return server(p->RpgServer.get(p.server).consumables.busy(p));}
    private static boolean learned(String id)throws Exception{return server(p->RpgServer.get(p.server).character(p).recipes.view(ID).learned.contains(id));}
    private static int count(int slot)throws Exception{return server(p->RpgServer.get(p.server).bags.get(p).getItem(slot).getCount());}
    private static boolean prepare(ServerPlayer p){
        check(p.server.getWorldData().getLevelName().equals("MirrorMoon-JX3-Backpack-Validation"),"Requires owned disposable world");
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);p.removeAllEffects();
        var r=RpgServer.get(p.server);var s=new SkillDefinition();s.id=ID;s.name="书卷研习";s.category="书卷研习";s.ui.iconId=632;s.ui.order=0;s.cooldownTicks=100;
        for(int i=0;i<2;i++){var recipe=new SkillRecipe();recipe.id="r"+i;recipe.name=i==0?"书卷研习·调息残页":"书卷研习·距离残页";recipe.learnCost=500;recipe.minimumLevel=10;s.recipes.add(recipe);}
        s.recipes.get(0).cooldownReduction=20;s.recipes.get(1).rangeBonus=2;
        try{r.library.publish(s,r.library.revision(ID));}catch(Exception e){throw new IllegalStateException(e);}
        var c=r.character(p);c.enabled=true;c.stats.level=130;c.cultivation=0;c.skillRanks.put(ID,1);c.recipes.books.remove(ID);
        var storage=r.bags.initialize(p);storage.clearContent();check(p.server.getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(2),"mirror recipe_book @s "+ID+" r0 2")==1,"Recipe book command failed");
        check(p.server.getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(2),"mirror recipe_book @s "+ID+" r1")==1,"Recipe book command default quantity failed");
        storage.setItem(2,new ItemStack(Items.HONEY_BOTTLE,2));storage.setItem(3,new ItemStack(Items.DIAMOND,17));
        r.trainingReset(p);p.getFoodData().setFoodLevel(10);check(r.reload(),"Book fixture reload failed");r.syncProgress(p);return true;
    }
    public static boolean tick(int tick,Consumer<String> shot)throws Exception{
        check(tick<1500,"Recipe book native batch timed out, phase "+phase);
        var mc=Minecraft.getInstance();
        switch(phase){
            case 0->{if(tick<10)return false;server(Jx3RecipeBookValidation::prepare);mc.options.guiScale().set(2);HudSettings.get().uiScale=.9;mc.resizeDisplay();mc.setScreen(new InventoryScreen(mc.player));next(tick);}
            case 1->{
                if(!(mc.screen instanceof Jx3BackpackScreen<?>)||tick-entered<20)return false;
                check(bag().getMenu() instanceof RpgBagMenu,"Book did not open real RPG bag");
                var stack=bag().getMenu().slots.get(0).getItem();check(stack.getItem() instanceof RpgRecipeBookItem,"New book registry did not synchronize");
                check("recipe_icon/245".equals(Jx3UiSkin.itemSprite(stack)),"Book lacks original source icon");
                check(bag().matchesFilter(stack,"书卷研习",6,4,0)&&!bag().matchesFilter(stack,"不存在的书",0,0,0),"Book category/search missing");
                var rect=bag().searchHit();bag().mouseClicked(rect.x()+5,rect.y()+4,0);bag().mouseReleased(rect.x()+5,rect.y()+4,0);
                for(char c:"调息残页".toCharArray())bag().charTyped(c,0);
                check(bag().searchText().equals("调息残页"),"Search typing failed");next(tick);
            }
            case 2->{if(tick-entered<10)return false;shot.accept("jx3-recipe-book-search.png");bag().selectSearchAll();bag().keyPressed(GLFW.GLFW_KEY_BACKSPACE,0,0);bag().keyPressed(GLFW.GLFW_KEY_ENTER,0,0);next(tick);}
            case 3->{if(tick-entered<5)return false;click(0,1);next(tick);}
            case 4->{
                if(!busy()||!RpgClient.state.getAsJsonObject("cast").has("inventoryUse"))return false;
                check(count(0)==2&&!learned("r0"),"Book consumed/learned before progress finished");shot.accept("jx3-recipe-book-reading.png");
                ((com.ultimate_kevin.mirror_moon_engine.mixin.KeyboardInputAccessor)mc.keyboardHandler).mirrorMoon$keyPress(mc.getWindow().getWindow(),mc.options.keyUp.getKey().getValue(),0,GLFW.GLFW_PRESS,0);next(tick);
            }
            case 5->{
                if(tick-entered<10)return false;
                ((com.ultimate_kevin.mirror_moon_engine.mixin.KeyboardInputAccessor)mc.keyboardHandler).mirrorMoon$keyPress(mc.getWindow().getWindow(),mc.options.keyUp.getKey().getValue(),0,GLFW.GLFW_RELEASE,0);
                check(!busy()&&count(0)==2&&!learned("r0"),"Walking did not interrupt without consuming book");next(tick);
            }
            case 6->{if(tick-entered<10)return false;click(0,1);next(tick);}
            case 7->{if(!busy())return false;next(tick);}
            case 8->{
                if(busy())return false;
                check(learned("r0")&&count(0)==1,"Completed reading did not learn/consume exactly once");
                server(p->{var r=RpgServer.get(p.server);var c=r.character(p);check(c.cultivation==0&&c.recipes.active(r.library.get(ID)).isEmpty(),"Physical book charged cultivation or auto-equipped");check(!r.consumables.begin(p,0),"Learned book could be consumed again");return true;});
                click(1,1);next(tick);
            }
            case 9->{if(!busy())return false;server(p->{var storage=RpgServer.get(p.server).bags.get(p);storage.setItem(1,storage.getItem(1).copy());return true;});next(tick);}
            case 10->{if(tick-entered<6||busy())return false;check(!learned("r1")&&count(1)==1,"Replacing source stack learned/consumed book");click(1,1);next(tick);}
            case 11->{if(!busy())return false;server(p->{RpgServer.get(p.server).character(p).stats.level=1;return true;});next(tick);}
            case 12->{if(tick-entered<6||busy())return false;check(!learned("r1")&&count(1)==1,"Changed level bypassed book eligibility");server(p->{RpgServer.get(p.server).character(p).stats.level=130;return true;});click(1,1);next(tick);}
            case 13->{
                if(!busy())return false;
                server(p->{var r=RpgServer.get(p.server);var s=SkillCodec.copy(r.library.get(ID));s.recipes.get(1).name="书卷研习·修订残页";try{r.library.publish(s,r.library.revision(ID));}catch(Exception e){throw new IllegalStateException(e);}return true;});next(tick);
            }
            case 14->{if(tick-entered<6||busy())return false;check(!learned("r1")&&count(1)==1,"Stale definition read committed");click(2,1);next(tick);}
            case 15->{if(!busy())return false;next(tick);}
            case 16->{
                if(busy())return false;check(count(2)==1,"Existing drink consumed wrong quantity");
                server(p->{var r=RpgServer.get(p.server);boolean bottle=false;for(int i=0;i<p.getInventory().getContainerSize();i++)if(p.getInventory().getItem(i).is(Items.GLASS_BOTTLE))bottle=true;
                    for(int i=0;i<RpgBagStorage.TOTAL;i++)if(r.bags.get(p).getItem(i).is(Items.GLASS_BOTTLE))bottle=true;
                    check(bottle&&r.bags.get(p).getItem(3).getCount()==17,"Native drink container conservation failed");return true;});
                bag().onClose();mc.setScreen(Jx3SkillScreen.forRecipes(ID));next(tick);
            }
            case 17->{
                if(!(mc.screen instanceof Jx3SkillScreen s)||s.recipes()==null||!s.recipes().ready()||s.recipes().pending())return false;
                var row=RpgClient.recipeView.getAsJsonArray("rows").get(0).getAsJsonObject();check(row.get("learned").getAsBoolean()&&!row.get("active").getAsBoolean(),"Book learn not reflected in martial panel");
                shot.accept("jx3-recipe-book-learned.png");next(tick);
            }
            case 18->{
                if(tick-entered<5)return false;var s=(Jx3SkillScreen)mc.screen;var rect=s.recipes().iconHit("r0");double x=s.screenCoordinate(rect.x()+rect.width()/2d),y=s.screenCoordinate(rect.y()+rect.height()/2d);s.mouseClicked(x,y,0);s.mouseReleased(x,y,0);next(tick);
            }
            case 19->{
                if(!ClientSkillRecipes.active(ID).contains("r0"))return false;
                server(p->{var r=RpgServer.get(p.server);check(SkillRecipes.effective(r.character(p),r.library.get(ID)).cooldownTicks==80,"Read book does not affect existing skill backend");return true;});
                shot.accept("jx3-recipe-book-equipped.png");next(tick);
            }
            case 20->{
                if(tick-entered<5)return false;mc.setScreen(null);
                Files.writeString(mc.gameDirectory.toPath().getParent().resolve("build/jx3-recipe-books-client-result.txt"),"PASS\nOriginal book icon/search, real bag right-click and synchronized reading bar, walking interruption, exactly one consumption/no cultivation/no auto-equip, duplicate rejection, changed stack/level/definition interruptions, native honey/bottle conservation, learned panel and equipped skill cooldown verified in owned disposable world.\n");return true;
            }
        }
        return false;
    }
}
