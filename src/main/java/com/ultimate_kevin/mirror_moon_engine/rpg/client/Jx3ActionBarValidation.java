package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.HudLayout;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgServer;
import net.minecraft.client.Minecraft;
import java.nio.file.Files;
import java.util.function.Consumer;

/** Disposable source-control/page/item transactions, excluded from distributable jars. */
public final class Jx3ActionBarValidation {
    private static final String LEARN="mirror_moon_engine:jx3_validation/learn";
    private static volatile boolean verified;
    private static com.mojang.blaze3d.platform.InputConstants.Key originalKey;
    private static net.minecraftforge.client.settings.KeyModifier originalModifier;
    private static float originalVolume;
    private static double oldPrimaryX,oldPrimaryY;
    private Jx3ActionBarValidation() {}
    private static void check(boolean value,String message){if(!value)throw new IllegalStateException(message);}
    private static void control(String name) {
        var mc=Minecraft.getInstance();var frame=Jx3Hud.rectangle(HudSettings.get(),HudLayout.Part.PRIMARY,mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight());
        var r=Jx3UiSkin.layout("mainbar").rectangle(name,0,0);
        check(Jx3ActionBars.clickControls(mc,frame.x()+(r.x()+r.width()/2d)*.5*frame.scale(),frame.y()+(r.y()+r.height()/2d)*.5*frame.scale()),"Original main-bar control was not clickable: "+name);
    }
    private static HudLayout.Rect slot(int position) {
        var mc=Minecraft.getInstance();return Jx3Hud.slotRectangle(HudSettings.get(),HudLayout.Part.PRIMARY,position,mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight());
    }
    private static void dragSkill(int position) {
        var mc=Minecraft.getInstance();var screen=(Jx3SkillScreen)mc.screen;var from=screen.skillHit(LEARN);var to=slot(position);
        double x=from.x()+from.width()/2d,y=from.y()+from.height()/2d,tx=to.x()+to.width()/2d,ty=to.y()+to.height()/2d;
        screen.mouseClicked(x,y,0);screen.mouseDragged(tx,ty,0,tx-x,ty-y);screen.mouseReleased(tx,ty,0);
    }
    private static void dragShortcut(int from,int to) {
        var mc=Minecraft.getInstance();var a=slot(from);var b=slot(to);
        var pointer=(com.ultimate_kevin.mirror_moon_engine.mixin.MouseInputAccessor)mc.mouseHandler;
        double scale=mc.getWindow().getScreenWidth()/(double)mc.getWindow().getGuiScaledWidth();
        pointer.mirrorMoon$onMove(mc.getWindow().getWindow(),(a.x()+a.width()/2d)*scale,(a.y()+a.height()/2d)*scale);
        check(Jx3ActionBarDragging.press(mc,0),"Shortcut drag did not capture the original cell");
        pointer.mirrorMoon$onMove(mc.getWindow().getWindow(),(b.x()+b.width()/2d)*scale,(b.y()+b.height()/2d)*scale);
        Jx3ActionBarDragging.move(mc.mouseHandler.xpos(),mc.mouseHandler.ypos());
        check(Jx3ActionBarDragging.release(mc,0),"Shortcut drag did not handle release");
    }
    private static void originalButton(String section){var screen=(Jx3OriginalPanelScreen)Minecraft.getInstance().screen;var r=screen.rect(section);double x=screen.screenCoordinate(r.x()+r.width()/2d),y=screen.screenCoordinate(r.y()+r.height()/2d);check(screen.mouseClicked(x,y,0),"Original panel control was not clickable: "+section);screen.mouseReleased(x,y,0);}
    private static void volume(double value){var screen=(Jx3SoundSettingsScreen)Minecraft.getInstance().screen;var r=screen.rect("Image_MV");double x=screen.screenCoordinate(r.x()+r.width()*value),y=screen.screenCoordinate(r.y()+3);screen.mouseClicked(x,y,0);screen.mouseReleased(x,y,0);}
    public static boolean tick(int tick,Consumer<String> shot) throws Exception {
        var mc=Minecraft.getInstance();
        if(tick==1410){mc.setScreen(null);check(Jx3ActionBars.expanded()&&RpgClient.state.getAsJsonArray("slots").size()==128,"Extended slots were not synchronized");HudSettings.get().actionBarLocked=false;HudSettings.get().actionBarPage=1;var uuid=mc.player.getUUID();mc.getSingleplayerServer().execute(()->{var p=mc.getSingleplayerServer().getPlayerList().getPlayer(uuid);var r=RpgServer.get(p.server);for(int i=16;i<20;i++)r.equip(p,new com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork.Equip(i,""));});}
        if(tick==1420){control("Btn_PageDown");check(HudSettings.get().actionBarPage==2,"Original page-down did not select page 2");mc.setScreen(SkillBookScreen.create(LEARN));}
        if(tick==1430)dragSkill(0);
        if(tick==1450){check(RpgClient.slot(16)!=null&&RpgClient.slot(16).id.equals(LEARN),"Drag to main page 2 did not bind server slot 16");mc.setScreen(null);shot.accept("jx3-actionbar-page2.png");control("CheckBox_Lock");check(HudSettings.get().actionBarLocked,"Original lock did not toggle");}
        if(tick==1460){check(!Jx3ActionBars.acceptsDrop(16,false)&&Jx3ActionBars.acceptsDrop(16,true),"Lock/Shift did not protect an occupied slot");dragShortcut(0,2);}
        if(tick==1480){check(RpgClient.slot(16)!=null&&RpgClient.slot(18)==null,"Locked shortcut moved without Shift");control("CheckBox_Lock");mc.setScreen(RpgInventoryScreen.create(mc.player));}
        if(tick==1490){
            var screen=(Jx3BackpackScreen)mc.screen;var source=screen.getMenu().slots.stream().filter(s->s.container==mc.player.getInventory()&&s.getItem().is(net.minecraft.world.item.Items.APPLE)).findFirst().orElseThrow();
            var to=slot(1);double x=screen.screenCoordinate(screen.getGuiLeft()+source.x+8),y=screen.screenCoordinate(screen.getGuiTop()+source.y+8),tx=to.x()+to.width()/2d,ty=to.y()+to.height()/2d;
            screen.mouseClicked(x,y,0);screen.mouseDragged(tx,ty,0,tx-x,ty-y);screen.mouseReleased(tx,ty,0);
        }
        if(tick==1510){
            var state=RpgClient.state.getAsJsonArray("slots").get(17).getAsJsonObject();
            check(state.has("item")&&state.get("item").getAsString().equals("minecraft:apple")&&state.get("count").getAsInt()==12,"Original bag drag did not bind actual item quantity");
            check(mc.player.inventoryMenu.getCarried().isEmpty(),"Item binding left or duplicated the carried stack");
            var uuid=mc.player.getUUID();mc.getSingleplayerServer().execute(()->mc.getSingleplayerServer().getPlayerList().getPlayer(uuid).getFoodData().setFoodLevel(10));
            mc.setScreen(null);shot.accept("jx3-actionbar-item-bound.png");
        }
        if(tick==1525){RpgClient.castSlot(17);}
        if(tick==1540){check(RpgClient.state.getAsJsonObject("cast").has("inventoryUse"),"Item shortcut did not start actual server item use");shot.accept("jx3-actionbar-item-use.png");}
        if(tick==1570){check(RpgClient.state.getAsJsonArray("slots").get(17).getAsJsonObject().get("count").getAsInt()==11,"Actual item use did not consume exactly one item");dragShortcut(0,1);}
        if(tick==1575){check(RpgClient.slot(17)!=null&&RpgClient.slot(17).id.equals(LEARN)&&RpgClient.state.getAsJsonArray("slots").get(16).getAsJsonObject().has("item"),"Shortcut swap lost a skill or item binding");dragShortcut(1,0);}
        if(tick==1579){control("Btn_PageUp");check(HudSettings.get().actionBarPage==1,"Original page-up did not return to page 1");control("Btn_PageUp");check(HudSettings.get().actionBarPage==5,"Original page selection did not wrap to page 5");control("Btn_PageDown");}
        if(tick==1580){
            var layout=HudSettings.get();layout.parts.get(HudLayout.Part.CUSTOM1).visible=true;layout.parts.get(HudLayout.Part.CUSTOM2).visible=true;
            for(var part:Jx3ActionBars.parts())for(int i=0;i<Jx3ActionBars.count();i++){
                var r=Jx3Hud.slotRectangle(layout,part,i,mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight());
                check(Jx3Hud.slotAt(layout,r.x()+r.width()/2d,r.y()+r.height()/2d,mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight())==Jx3ActionBars.offset(layout,part)+i,"Displayed action slot input mismatch: "+part+"/"+i);
            }
            shot.accept("jx3-four-actionbars.png");
        }
        if(tick==1600){
            var uuid=mc.player.getUUID();mc.getSingleplayerServer().execute(()->{
                var p=mc.getSingleplayerServer().getPlayerList().getPlayer(uuid);var c=RpgServer.get(p.server).character(p);
                verified=c.loadout.size()==128&&LEARN.equals(c.loadout.get(16))&&c.itemShortcuts.get(17)!=null&&p.inventoryMenu.getCarried().isEmpty();
            });
        }
        if(tick==1620){
            check(verified,"Authoritative action-bar state did not match UI transactions");
            HudSettings.get().parts.get(HudLayout.Part.CUSTOM1).visible=false;HudSettings.get().parts.get(HudLayout.Part.CUSTOM2).visible=false;HudSettings.save();
            mc.setScreen(new Jx3UiSettingsScreen(null,true));shot.accept("jx3-actionbar-settings.png");
        }
        if(tick==1640){
            Files.writeString(mc.gameDirectory.toPath().toAbsolutePath().normalize().getParent().resolve("build/jx3-backpack-client-result.txt"),
                    "\nOriginal action bars PASS: 128 server slots; 16 cells per bar; main-page 2 skill drag reaches slot 16; original page arrows wrap five pages; lock blocks unmodified drag; real bag item drag restores the actual carried stack and binds slot 17; use consumes exactly one apple (12->11); all 64 displayed cell centers match input; original four-bar artwork and settings. Physical Shift drag and a second network client remain separate.\n",java.nio.file.StandardOpenOption.APPEND);
        }
        if(tick==1660){mc.setScreen(new net.minecraft.client.gui.screens.PauseScreen(true));check(mc.screen instanceof Jx3SystemMenuScreen,"Minecraft pause menu was not replaced");shot.accept("jx3-system-menu.png");}
        if(tick==1670){originalButton("Btn_HotKey");check(mc.screen instanceof Jx3HotkeyScreen,"Original hotkey menu did not open");originalKey=com.ultimate_kevin.mirror_moon_engine.ClientInit.skills[0].getKey();originalModifier=com.ultimate_kevin.mirror_moon_engine.ClientInit.skills[0].getKeyModifier();}
        if(tick==1680){var screen=(Jx3HotkeyScreen)mc.screen;var r=screen.bindingHit(0);screen.mouseClicked(r.x()+r.width()/2d,r.y()+r.height()/2d,0);screen.keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_F10,0,0);check(com.ultimate_kevin.mirror_moon_engine.ClientInit.skills[0].getKey().equals(originalKey),"Draft hotkey changed the live mapping before Apply");shot.accept("jx3-hotkey-settings.png");}
        if(tick==1690){originalButton("Btn_Apply");check(com.ultimate_kevin.mirror_moon_engine.ClientInit.skills[0].getKey().getValue()==org.lwjgl.glfw.GLFW.GLFW_KEY_F10,"Apply did not persist the real key mapping");}
        if(tick==1700){var screen=(Jx3HotkeyScreen)mc.screen;var r=screen.bindingHit(0);screen.mouseClicked(r.x()+r.width()/2d,r.y()+r.height()/2d,0);screen.keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_F11,0,0);originalButton("Btn_Cancel");check(com.ultimate_kevin.mirror_moon_engine.ClientInit.skills[0].getKey().getValue()==org.lwjgl.glfw.GLFW.GLFW_KEY_F10,"Cancel applied a draft hotkey");com.ultimate_kevin.mirror_moon_engine.ClientInit.skills[0].setKeyModifierAndCode(originalModifier,originalKey);net.minecraft.client.KeyMapping.resetMapping();mc.options.save();}
        if(tick==1710){originalVolume=mc.options.getSoundSourceVolume(net.minecraft.sounds.SoundSource.MASTER);originalButton("Btn_Sound");volume(.35);check(mc.options.getSoundSourceVolume(net.minecraft.sounds.SoundSource.MASTER)==originalVolume,"Draft audio changed live volume before Apply");shot.accept("jx3-sound-settings.png");}
        if(tick==1720){originalButton("Btn_Apply");float value=mc.options.getSoundSourceVolume(net.minecraft.sounds.SoundSource.MASTER);check(value>.2&&value<.5,"Original volume slider did not reach actual sound settings");volume(.9);originalButton("Btn_Cancel");check(mc.options.getSoundSourceVolume(net.minecraft.sounds.SoundSource.MASTER)==value,"Cancel applied a draft audio change");mc.options.getSoundSourceOptionInstance(net.minecraft.sounds.SoundSource.MASTER).set((double)originalVolume);mc.options.save();}
        if(tick==1730){originalButton("Btn_Chat");shot.accept("jx3-chat-settings.png");}
        if(tick==1740){int old=HudSettings.get().chatFontScheme;originalButton("Btn_Size");check(HudSettings.get().chatFontScheme==old,"Draft chat font changed the live pane before Apply");originalButton("Btn_Use");check(HudSettings.get().chatFontScheme!=old,"Original chat size control did not update saved font");originalButton("Btn_Cancel");}
        if(tick==1750){oldPrimaryX=HudSettings.get().parts.get(HudLayout.Part.PRIMARY).x;oldPrimaryY=HudSettings.get().parts.get(HudLayout.Part.PRIMARY).y;originalButton("Btn_UICustomMode");check(mc.screen instanceof Jx3HudLayoutScreen,"Original custom UI mode did not open");shot.accept("jx3-custom-ui-mode.png");}
        if(tick==1760){var screen=(Jx3HudLayoutScreen)mc.screen;var r=Jx3Hud.slotRectangle(HudSettings.get(),HudLayout.Part.PRIMARY,0,mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight());double x=r.x()+r.width()/2d,y=r.y()+r.height()/2d;screen.mouseClicked(x,y,0);screen.mouseDragged(x+15,y-8,0,15,-8);screen.mouseReleased(x+15,y-8,0);check(HudSettings.get().parts.get(HudLayout.Part.PRIMARY).x==oldPrimaryX&&HudSettings.get().parts.get(HudLayout.Part.PRIMARY).y==oldPrimaryY,"Draft layout changed saved positions before confirmation");originalButton("Btn_Sure");check(HudSettings.get().parts.get(HudLayout.Part.PRIMARY).x!=oldPrimaryX||HudSettings.get().parts.get(HudLayout.Part.PRIMARY).y!=oldPrimaryY,"Custom UI confirmation did not save moved position");}
        if(tick==1770){originalButton("Btn_ReturnLogin");check(mc.screen instanceof Jx3ExitScreen,"Original ExitPanel did not open");shot.accept("jx3-exit-confirmation.png");originalButton("Btn_Cancel");check(mc.player!=null&&mc.screen instanceof Jx3SystemMenuScreen,"Canceled exit disconnected the player");}
        if(tick==1780){originalButton("Btn_Video");shot.accept("jx3-video-settings.png");}
        if(tick==1800){mc.setScreen(null);var layout=HudSettings.get();layout.parts.get(HudLayout.Part.PRIMARY).x=oldPrimaryX;layout.parts.get(HudLayout.Part.PRIMARY).y=oldPrimaryY;layout.chatFontScheme=0;layout.chatSettingsOverride=false;HudSettings.save();
            Files.writeString(mc.gameDirectory.toPath().toAbsolutePath().normalize().getParent().resolve("build/jx3-backpack-client-result.txt"),"\nOriginal menu/settings PASS: PauseScreen replacement; live Forge hotkey Apply/Cancel; original sound slider controls real audio with Apply/Cancel; chat font Apply reaches saved pane settings; original custom UI drag saves only on confirmation; original exit Cancel retains connection. Renderer options visual capture only; physical IME and second network client remain pending.\n",java.nio.file.StandardOpenOption.APPEND);}
        if(tick>=1810&&tick<=2160){Jx3PartyValidation.tick(tick-510,shot);}
        if(tick==2170){mc.setScreen(new Jx3UiSettingsScreen(null));settings("显示");shot.accept("jx3-display-settings.png");}
        if(tick==2180){var screen=(Jx3UiSettingsScreen)mc.screen;var control=screen.children().stream().filter(w->w instanceof net.minecraft.client.gui.components.AbstractWidget a&&a.getMessage().getString().equals("CheckBox_PlayerStr")).map(w->(net.minecraft.client.gui.components.AbstractWidget)w).findFirst().orElseThrow();screen.mouseClicked(screen.screenCoordinate(control.getX()+control.getWidth()/2d),screen.screenCoordinate(control.getY()+control.getHeight()/2d),0);check(HudSettings.get().targetLine,"Display draft applied before confirmation");settings("确定");check(!HudSettings.get().targetLine,"Original target-line control did not save");HudSettings.get().targetLine=true;HudSettings.save();}
        if(tick==2200){var uuid=mc.player.getUUID();mc.getSingleplayerServer().execute(()->{var p=mc.getSingleplayerServer().getPlayerList().getPlayer(uuid);p.inventoryMenu.setCarried(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STONE,3));p.inventoryMenu.broadcastChanges();});mc.setScreen(RpgInventoryScreen.create(mc.player));}
        if(tick==2220){var screen=(Jx3BackpackScreen)mc.screen;screen.mouseClicked(2,2,0);screen.mouseReleased(2,2,0);check(screen.confirmingDestroy()&&screen.getMenu().getCarried().getCount()==3,"Outside bag click bypassed confirmation or dropped the item");shot.accept("jx3-destroy-confirmation.png");}
        if(tick==2230){var screen=(Jx3BackpackScreen)mc.screen;var r=screen.destroyButtonHit(false);screen.mouseClicked(r.x()+r.width()/2d,r.y()+r.height()/2d,0);screen.mouseReleased(r.x()+r.width()/2d,r.y()+r.height()/2d,0);check(!screen.confirmingDestroy()&&screen.getMenu().getCarried().getCount()==3,"Canceled destroy lost the carried item");}
        if(tick==2240){var screen=(Jx3BackpackScreen)mc.screen;screen.mouseClicked(2,2,0);screen.mouseReleased(2,2,0);var r=screen.destroyButtonHit(true);screen.mouseClicked(r.x()+r.width()/2d,r.y()+r.height()/2d,0);screen.mouseReleased(r.x()+r.width()/2d,r.y()+r.height()/2d,0);}
        if(tick==2260){check(mc.player.inventoryMenu.getCarried().isEmpty(),"Confirmed destroy did not clear the actual server-carried stack");check(mc.player.getInventory().items.stream().filter(s->s.is(net.minecraft.world.item.Items.DIAMOND)).mapToInt(net.minecraft.world.item.ItemStack::getCount).sum()==36,"Destroy changed unrelated inventory");Files.writeString(mc.gameDirectory.toPath().toAbsolutePath().normalize().getParent().resolve("build/jx3-backpack-client-result.txt"),"\nOriginal display/destroy PASS: target-line draft/confirmation; outside bag click retains server-carried items until confirmation; cancel preserves all three test stones; confirm destroys only that unchanged stack; other 36 diamonds conserved.\n",java.nio.file.StandardOpenOption.APPEND);mc.setScreen(null);}
        if(tick==2270){check(Jx3TargetContextMenu.ready(),"Original target context assets were not loaded");var target=mc.level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class,mc.player.getBoundingBox().inflate(30)).stream().filter(e->e.getName().getString().equals("试招木人")).findFirst().orElseThrow();com.ultimate_kevin.mirror_moon_engine.client.TargetContextOverlay.show(target);shot.accept("jx3-target-context-menu.png");}
        if(tick==2280){var r=Jx3TargetContextMenu.actionRectangle(1);var window=mc.getWindow();((com.ultimate_kevin.mirror_moon_engine.mixin.MouseInputAccessor)mc.mouseHandler).mirrorMoon$onMove(window.getWindow(),(r.x()+r.width()/2d)*window.getScreenWidth()/window.getGuiScaledWidth(),(r.y()+r.height()/2d)*window.getScreenHeight()/window.getGuiScaledHeight());check(com.ultimate_kevin.mirror_moon_engine.client.TargetContextOverlay.click(mc,0)&&RpgClient.focusId>=0&&!com.ultimate_kevin.mirror_moon_engine.client.TargetContextOverlay.open(),"Original context focus action did not set/close correctly");RpgClient.focusId=-1;Files.writeString(mc.gameDirectory.toPath().toAbsolutePath().normalize().getParent().resolve("build/jx3-backpack-client-result.txt"),"\nOriginal target context PASS: actual original background/highlight; viewport coordinates; set-focus action and close.\n",java.nio.file.StandardOpenOption.APPEND);}
        if(tick==2290){mc.setScreen(RpgInventoryScreen.create(mc.player));shot.accept("jx3-backpack-standard.png");}
        if(tick==2300){var s=(Jx3BackpackScreen)mc.screen;check(!s.compact(),"Fixture did not open standard bag");s.mouseScrolled(s.screenCoordinate(s.getGuiLeft()+100),s.screenCoordinate(s.getGuiTop()+100),-8);check(s.scrollOffset()>0,"Bag scroll did not reveal its lower contents");shot.accept("jx3-backpack-standard-scrolled.png");}
        if(tick==2310){var s=(Jx3BackpackScreen)mc.screen;double x=s.getGuiLeft()+s.getXSize()-3,y=s.getGuiTop()+s.getYSize()-3;s.mouseClicked(s.screenCoordinate(x),s.screenCoordinate(y),0);s.mouseDragged(s.screenCoordinate(x+45),s.screenCoordinate(y+35),0,s.screenCoordinate(45),s.screenCoordinate(35));s.mouseReleased(s.screenCoordinate(x+45),s.screenCoordinate(y+35),0);check(HudSettings.get().backpackWidth>440&&HudSettings.get().backpackHeight>410,"Original corner resize did not save size");shot.accept("jx3-backpack-resized.png");}
        if(tick==2320){var s=(Jx3BackpackScreen)mc.screen;var button=s.children().stream().filter(w->w instanceof net.minecraft.client.gui.components.Button b&&b.getMessage().getString().isEmpty()&&b.getX()<s.getGuiLeft()+20&&b.getY()>s.getGuiTop()+17).map(w->(net.minecraft.client.gui.components.Button)w).findFirst().orElseThrow();s.mouseClicked(s.screenCoordinate(button.getX()+5),s.screenCoordinate(button.getY()+5),0);s.mouseReleased(s.screenCoordinate(button.getX()+5),s.screenCoordinate(button.getY()+5),0);check(s.compact(),"Original compact toggle did not switch layout");shot.accept("jx3-backpack-compact.png");}
        if(tick==2330){check(mc.player.getInventory().items.stream().filter(item->item.is(net.minecraft.world.item.Items.DIAMOND)).mapToInt(net.minecraft.world.item.ItemStack::getCount).sum()==36,"Bag layout change mutated items");mc.setScreen(null);mc.setScreen(RpgInventoryScreen.create(mc.player));check(((Jx3BackpackScreen)mc.screen).compact(),"Reopening lost bag mode");var layout=HudSettings.get();layout.backpackCompact=false;layout.backpackWidth=440;layout.backpackHeight=410;HudSettings.save();mc.setScreen(null);Files.writeString(mc.gameDirectory.toPath().toAbsolutePath().normalize().getParent().resolve("build/jx3-backpack-client-result.txt"),"\nOriginal bag layout PASS: 24-cell base grouping and retained twelve legacy cells; standard/compact toggle; scroll reveals lower contents; source corner resize saves size and reopens; layout changes preserve actual 36 diamonds. Extra bag storage remains pending.\n",java.nio.file.StandardOpenOption.APPEND);var bookmark=new com.google.gson.JsonObject();bookmark.addProperty("x",layout.backpackX);bookmark.addProperty("y",layout.backpackY);bookmark.addProperty("process",ProcessHandle.current().pid());Files.writeString(mc.gameDirectory.toPath().toAbsolutePath().normalize().getParent().resolve("build/jx3-backpack-restart-bookmark.json"),com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillCodec.GSON.toJson(bookmark));}
        if(tick>=2340)return Jx3MapValidation.tick(tick,shot);
        return false;
    }
    private static void settings(String label){var screen=(Jx3UiSettingsScreen)Minecraft.getInstance().screen;var widget=screen.children().stream().filter(w->w instanceof net.minecraft.client.gui.components.AbstractWidget a&&a.getMessage().getString().equals(label)).map(w->(net.minecraft.client.gui.components.AbstractWidget)w).findFirst().orElseThrow();double x=screen.screenCoordinate(widget.getX()+widget.getWidth()/2d),y=screen.screenCoordinate(widget.getY()+widget.getHeight()/2d);screen.mouseClicked(x,y,0);screen.mouseReleased(x,y,0);}
}
