package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.mixin.KeyboardInputAccessor;
import com.ultimate_kevin.mirror_moon_engine.mixin.MouseInputAccessor;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import net.minecraft.client.Minecraft;
import net.minecraft.ChatFormatting;
import net.minecraft.client.GuiMessageTag;
import net.minecraft.network.chat.*;
import net.minecraft.core.registries.Registries;
import net.minecraftforge.client.event.ClientChatReceivedEvent;
import java.nio.file.Files;
import java.util.*;
import java.util.function.Consumer;
import org.lwjgl.glfw.GLFW;

/** Real original controls and canonical deletion/scroll/style, in the disposable native world. */
public final class Jx3ChatValidation {
    private static final String DRAFT="保留未发送草稿";
    private static MessageSignature signature;
    private static int guiScale;
    private static double chatX,chatY,chatScale;
    private static boolean chatAnchor;
    private static final String ORIGINAL_MESSAGE="/mirror map [QA_ORIGINAL_EDIT] 原聊天输入发送";
    private static volatile boolean popupPrepared;
    private static volatile String popupFailure="";
    private static String popupChoice;
    private static int popupOffset;
    private static int scrollRows;
    private static Jx3PopupMenu mixedMenu;
    private static int mixedChoice=-1,mixedChecks;
    private static double historyBeforeMenu,checksScale;
    private static boolean checksSingle,checksMulti;
    private static int checksWidth,checksColumn;
    private static void mouse(boolean down){var mc=Minecraft.getInstance();((MouseInputAccessor)mc.mouseHandler).mirrorMoon$onPress(mc.getWindow().getWindow(),0,down?GLFW.GLFW_PRESS:GLFW.GLFW_RELEASE,0);}
    private static void railPointer(boolean thumb,double fraction){var s=screen();var r=thumb?s.commandScrollThumb():s.commandScrollTrack();check(r!=null,"Original completion rail missing");pointer(s.screenCoordinate(r.x()+r.width()/2),s.screenCoordinate(r.y()+r.height()*fraction));}
    private static void scrollBounds(){
        var s=screen();var rail=s.commandScrollTrack();var thumb=s.commandScrollThumb();var box=s.commandPopupBounds();
        check(rail!=null&&thumb!=null&&box!=null,"Original completion rail geometry missing");
        check(Math.abs(rail.x()+rail.width()-(box.x()+box.width()))<1.1&&Math.abs(rail.height()-box.height())<1.1,"Original rail escaped final padded menu");
        check(thumb.y()>=rail.y()-.001&&thumb.y()+thumb.height()<=rail.y()+rail.height()+.001,"Original thumb escaped rail");
        scrollRows=s.commandPageRows();
        check(s.commandScrollMaximum()==((s.commandCandidateCount()-scrollRows)*24+9)/10,"Original scroll range did not use ceil(content overflow/10)");
        check(Math.abs(thumb.height()/rail.height()-8d/(s.commandScrollMaximum()+8))<.0001,"Original page8/maximum auto-resize thumb ratio differs");
    }
    private static void scrollbarTick(int tick,Consumer<String> shot){
        var mc=Minecraft.getInstance();
        if(tick==600){var p=HudSettings.get().parts.get(HudLayout.Part.CHAT);p.scale=.75;p.x=.62;p.y=.12;p.originalAnchor=false;mc.options.guiScale().set(2);mc.resizeDisplay();screen().messageInput().setValue("/mirror_ui_popup_qa ");}
        if(tick==610)completion().showSuggestions(false);
        if(tick==620){scrollBounds();check(Math.abs(screen().commandScrollTrack().width()-.75)<.0001,"Narrow source rail lost 0.75 scale");shot.accept("jx3-chat-popup-original-rail-scale075-gui2.png");}
        if(tick==625){railPointer(true,.5);mouse(true);check(screen().commandScrollDragging(),"Native press missed transparent original thumb");}
        if(tick==630){var s=screen();var r=s.commandScrollTrack();pointer(s.screenCoordinate(r.x()-30),s.screenCoordinate(r.y()+r.height()+40));}
        if(tick==635){check(screen().commandCandidateOffset()==screen().commandCandidateCount()-scrollRows,"Outside native thumb drag did not clamp to last candidate page");shot.accept("jx3-chat-popup-original-thumb-bottom-outside.png");mouse(false);check(!screen().commandScrollDragging(),"Outside release left completion drag active");}
        if(tick==640){popupChoice=screen().commandSelectedCandidate();key(GLFW.GLFW_KEY_DOWN);check(!screen().commandSelectedCandidate().equals(popupChoice),"Thumb drag broke native keyboard selection");}
        if(tick==645){railPointer(false,0);mouse(true);mouse(false);}
        if(tick==650){check(screen().commandCandidateOffset()==0,"Track click above thumb did not page upward");railPointer(false,.999);mouse(true);mouse(false);}
        if(tick==655){check(screen().commandScrollPosition()==Math.min(8,screen().commandScrollMaximum())&&screen().commandPixelOffset()==Math.min(8,screen().commandScrollMaximum())*10,"Original track click did not advance by source page8");check(screen().messageInput().getValue().equals("/mirror_ui_popup_qa "),"Rail input committed a candidate");shot.accept("jx3-chat-popup-original-track-page.png");railPointer(true,.5);mouse(true);}
        if(tick==660){var p=HudSettings.get().parts.get(HudLayout.Part.CHAT);p.scale=1.25;mc.options.guiScale().set(4);mc.resizeDisplay();}
        if(tick==665){check(!screen().commandScrollDragging(),"GUI resize retained stale completion drag capture");mouse(false);completion().showSuggestions(false);}
        if(tick==675){scrollBounds();check(Math.abs(screen().commandScrollTrack().width()-1.25)<.0001,"Narrow source rail lost 1.25 scale");shot.accept("jx3-chat-popup-original-rail-scale125-gui4.png");railPointer(true,.5);mouse(true);}
        if(tick==680){var s=screen();var r=s.commandScrollTrack();pointer(s.screenCoordinate(r.x()+30),s.screenCoordinate(r.y()-40));}
        if(tick==685){check(screen().commandCandidateOffset()==0,"GUI4 outside thumb drag did not reach first page");mouse(false);scrollBounds();shot.accept("jx3-chat-popup-original-thumb-top-outside-gui4.png");}
        if(tick==690){railPointer(true,.5);mouse(true);}
        if(tick==695){screen().toggleSearch();check(!screen().commandScrollDragging()&&screen().commandScrollTrack()==null,"Search focus retained transparent rail capture");mouse(false);key(GLFW.GLFW_KEY_ESCAPE);screen().messageInput().setValue("/mirror m");}
        if(tick==705)completion().showSuggestions(false);
        if(tick==715){check(screen().commandVisibleCandidates().contains("map")&&screen().commandScrollTrack()==null,"Short menu retained an unnecessary rail");candidate("map");}
        if(tick==725){check(screen().messageInput().getValue().equals("/mirror map"),"Completion click failed after rail capture/focus/resize");screen().messageInput().setValue(DRAFT);}
        if(tick==860){var p=HudSettings.get().parts.get(HudLayout.Part.CHAT);p.x=chatX;p.y=chatY;p.scale=chatScale;p.originalAnchor=chatAnchor;mc.options.guiScale().set(guiScale);mc.resizeDisplay();}
        if(tick==875){draft();shot.accept("jx3-chat-popup-original-restored-draft.png");}
        if(tick>=730)pixelScrollTick(tick,shot);
    }
    private static void pixelScrollTick(int tick,Consumer<String> shot){
        var mc=Minecraft.getInstance();
        if(tick==730){var p=HudSettings.get().parts.get(HudLayout.Part.CHAT);p.scale=.75;p.x=.62;p.y=.12;mc.options.guiScale().set(2);mc.resizeDisplay();screen().messageInput().setValue("/mirror_ui_popup_qa ");}
        if(tick==735)completion().showSuggestions(false);
        if(tick==745){var s=screen();var r=s.commandCandidateHit(s.commandVisibleCandidates().get(0));pointer(s.screenCoordinate(r.x()+r.width()/2d),s.screenCoordinate(r.y()+r.height()/2d));}
        if(tick==750){((MouseInputAccessor)mc.mouseHandler).mirrorMoon$onScroll(mc.getWindow().getWindow(),0,-.4);check(screen().commandPixelOffset()==0,"Fractional wheel prematurely moved a source step");}
        if(tick==755){((MouseInputAccessor)mc.mouseHandler).mirrorMoon$onScroll(mc.getWindow().getWindow(),0,-.6);partialRows();}
        if(tick==760){partialRows();shot.accept("jx3-chat-popup-pixel-partial-scale075-gui2.png");}
        if(tick==765){var s=screen();popupChoice=s.commandVisibleCandidates().get(s.commandVisibleCandidates().size()-1);var r=s.commandCandidateHit(popupChoice);pointer(s.screenCoordinate(r.x()+r.width()/2d),s.screenCoordinate(r.y()+r.height()/2d));}
        if(tick==770){check(screen().commandSelectedCandidate().equals(popupChoice)&&screen().commandPixelOffset()==10,"Partial last-row hover snapped content or selected another label");shot.accept("jx3-chat-popup-pixel-partial-hover.png");candidate(popupChoice);}
        if(tick==780){check(screen().messageInput().getValue().equals("/mirror_ui_popup_qa "+popupChoice),"GUI2 partial-row click committed the wrong real candidate");screen().messageInput().setValue("/mirror_ui_popup_qa ");pointer(2,mc.getWindow().getGuiScaledHeight()-2);}
        if(tick==790)completion().showSuggestions(false);
        if(tick==795){var s=screen();var r=s.commandCandidateHit(s.commandVisibleCandidates().get(0));pointer(s.screenCoordinate(r.x()+r.width()/2d),s.screenCoordinate(r.y()+r.height()/2d));((MouseInputAccessor)mc.mouseHandler).mirrorMoon$onScroll(mc.getWindow().getWindow(),0,-1);check(s.commandPixelOffset()==10,"Keyboard fixture lost partial offset");key(GLFW.GLFW_KEY_UP);}
        if(tick==800){check(screen().commandSelectedCandidate().equals("候选_29")&&screen().commandScrollPosition()==screen().commandScrollMaximum(),"Keyboard wrap did not reveal last pixel-scrolled candidate");key(GLFW.GLFW_KEY_DOWN);}
        if(tick==805){check(screen().commandSelectedCandidate().startsWith("候选_00_")&&screen().commandPixelOffset()==0,"Keyboard wrap did not fully reveal first partial candidate");shot.accept("jx3-chat-popup-pixel-keyboard-reveal.png");}
        if(tick==810){var p=HudSettings.get().parts.get(HudLayout.Part.CHAT);p.scale=1.25;mc.options.guiScale().set(4);mc.resizeDisplay();screen().messageInput().setValue("/mirror_ui_popup_qa ");}
        if(tick==820)completion().showSuggestions(false);
        if(tick==825){var s=screen();var r=s.commandCandidateHit(s.commandVisibleCandidates().get(0));pointer(s.screenCoordinate(r.x()+r.width()/2d),s.screenCoordinate(r.y()+r.height()/2d));((MouseInputAccessor)mc.mouseHandler).mirrorMoon$onScroll(mc.getWindow().getWindow(),0,-1);}
        if(tick==830){partialRows();shot.accept("jx3-chat-popup-pixel-partial-scale125-gui4.png");}
        if(tick==835){var s=screen();popupChoice=s.commandVisibleCandidates().get(s.commandVisibleCandidates().size()-1);candidate(popupChoice);}
        if(tick==840){check(screen().messageInput().getValue().equals("/mirror_ui_popup_qa "+popupChoice),"GUI4 partial-row click committed the wrong real candidate");screen().messageInput().setValue(DRAFT);}
    }
    private static void partialRows(){
        var s=screen();check(s.commandPixelOffset()==10&&s.commandCandidateOffset()==0,"Source10px offset snapped to a native row");
        var labels=s.commandVisibleCandidates();check(labels.size()==s.commandPageRows()+1,"Both clipped edge rows were not included");
        var first=s.commandCandidateHit(labels.get(0));var last=s.commandCandidateHit(labels.get(labels.size()-1));var middle=s.commandCandidateHit(labels.get(1));
        check(first!=null&&last!=null&&middle!=null&&first.height()>0&&last.height()>0&&first.height()<middle.height()&&last.height()<middle.height(),"Partial edge hit regions were not clipped with the rendered group");
        scrollBounds();
    }
    private static void menuPointer(Jx3PopupMenu menu,String label){
        var r=menu.rowHit(label);check(r!=null&&r.height()>0,"Clipped menu row missing: "+label);var s=screen();pointer(s.screenCoordinate(r.x()+r.width()/2d),s.screenCoordinate(r.y()+r.height()/2d));
    }
    private static void contactsMenuTick(int tick,Consumer<String> shot){
        var mc=Minecraft.getInstance();
        if(tick==880){
            for(int i=0;i<50;i++)deliver(ChatType.MSG_COMMAND_INCOMING,"MenuContact_"+String.format(Locale.ROOT,"%02d",i),null,Component.literal("Original long-contact menu fixture"),null);
            mc.options.guiScale().set(4);mc.resizeDisplay();tab(1,1);
        }
        if(tick==895){var s=screen();var menu=s.popupMenu();check(menu!=null&&menu.geometry().rows()==RpgChat.contacts().size()&&menu.scrollMaximum()>0,"Contact menu still slices the canonical list");check(menu.geometry().y()>=0&&menu.geometry().y()+menu.geometry().height()<=s.height,"Long original menu escaped screen height");menuPointer(menu,menu.visibleLabels().get(0));shot.accept("jx3-common-popup-long-contacts-gui4.png");}
        if(tick==900)((MouseInputAccessor)mc.mouseHandler).mirrorMoon$onScroll(mc.getWindow().getWindow(),0,-1);
        if(tick==910){var menu=screen().popupMenu();check(menu.sourceOffset()==10&&menu.geometry().rows()==RpgChat.contacts().size(),"Contact scroll rebuilt/truncated rows or lost source step");var labels=menu.visibleLabels();popupChoice=labels.get(labels.size()-1);menuPointer(menu,popupChoice);shot.accept("jx3-common-popup-partial-contact-gui4.png");}
        if(tick==915){mouse(true);mouse(false);}
        if(tick==925){check(screen().popupMenu()==null&&RpgChat.selectedContact().name().equals(popupChoice),"Clipped contact click selected another canonical action");draft();tab(1,1);}
        if(tick==935){var menu=screen().popupMenu();var r=menu.scrollThumb();check(r!=null,"Contact source rail missing");var s=screen();pointer(s.screenCoordinate(r.x()+r.width()/2),s.screenCoordinate(r.y()+r.height()/2));mouse(true);check(menu.dragging(),"Contact thumb press did not capture");}
        if(tick==940){var menu=screen().popupMenu();var r=menu.scrollTrack();var s=screen();pointer(s.screenCoordinate(r.x()-20),s.screenCoordinate(r.y()+r.height()+30));}
        if(tick==950){var menu=screen().popupMenu();check(menu.scrollPosition()==menu.scrollMaximum(),"Contact outside thumb drag did not reach final group");mouse(false);check(!menu.dragging(),"Contact outside release retained capture");shot.accept("jx3-common-popup-contacts-last-page.png");key(GLFW.GLFW_KEY_ESCAPE);draft();}
        if(tick==960){Jx3PartyUi.clear();Jx3PartyUi.sync();String icon=Jx3UiSkin.roleSprite("tiance","");check(icon!=null&&Jx3UiSkin.has(icon),"Original role header icon missing");var rows=new ArrayList<Jx3PopupMenu.Entry>();
            rows.add(Jx3PopupMenu.Entry.header("QA original menu",icon));rows.add(Jx3PopupMenu.Entry.separator());
            rows.add(Jx3PopupMenu.Entry.item("QA disabled",false,()->mixedChoice=-999));
            rows.add(Jx3PopupMenu.Entry.check("QA checked",true,true,()->mixedChecks++));
            var children=new ArrayList<Jx3PopupMenu.Entry>();for(int i=0;i<40;i++){int number=i;children.add(Jx3PopupMenu.Entry.item("QA child "+i,true,()->mixedChoice=1000+number));}
            rows.add(Jx3PopupMenu.Entry.child("QA children",children));
            for(int i=0;i<40;i++){int number=i;rows.add(Jx3PopupMenu.Entry.item("QA item "+i,true,()->mixedChoice=number));}
            mixedMenu=Jx3PopupMenu.rich(rows,35,70,screen().width,screen().height);mixedChoice=-1;mixedChecks=0;historyBeforeMenu=Jx3ChatPane.scrollPosition();
            try{var field=Jx3PartyUi.class.getDeclaredField("menu");field.setAccessible(true);field.set(null,mixedMenu);}catch(ReflectiveOperationException error){throw new IllegalStateException(error);}
        }
        if(tick==970){check(Jx3PartyUi.active()&&mixedMenu.scrollMaximum()>0,"Mixed original overlay menu missing");menuPointer(mixedMenu,"QA disabled");mouse(true);mouse(false);check(mixedChoice==-1,"Disabled menu action fired");menuPointer(mixedMenu,"QA checked");mouse(true);mouse(false);check(mixedChecks==1,"Checked action did not fire exactly once");shot.accept("jx3-common-popup-source-icon-check-divider.png");}
        if(tick==975){menuPointer(mixedMenu,"QA checked");((MouseInputAccessor)mc.mouseHandler).mirrorMoon$onScroll(mc.getWindow().getWindow(),0,-1);}
        if(tick==985){check(mixedMenu.sourceOffset()==10&&Jx3ChatPane.scrollPosition()==historyBeforeMenu,"Overlay wheel scrolled the background or lost source stride");menuPointer(mixedMenu,"QA children");}
        if(tick==995){check(mixedMenu.childMenu()!=null&&mixedMenu.childMenu().scrollMaximum()>0,"Source child menu did not open/bound its height");var child=mixedMenu.childMenu();menuPointer(child,child.visibleLabels().get(0));((MouseInputAccessor)mc.mouseHandler).mirrorMoon$onScroll(mc.getWindow().getWindow(),0,-1);}
        if(tick==1005){var child=mixedMenu.childMenu();check(child!=null&&child.sourceOffset()==10&&mixedMenu.sourceOffset()==10,"Child scroll changed parent indices/offset");var labels=child.visibleLabels();popupChoice=labels.get(labels.size()-1);menuPointer(child,popupChoice);shot.accept("jx3-common-popup-scrolled-child-partial.png");}
        if(tick==1010){mouse(true);mouse(false);}
        if(tick==1020){check(mixedChoice==1000+Integer.parseInt(popupChoice.substring("QA child ".length())),"Scrolled child invoked another action");var r=mixedMenu.scrollThumb();var s=screen();pointer(s.screenCoordinate(r.x()+r.width()/2),s.screenCoordinate(r.y()+r.height()/2));mouse(true);}
        if(tick==1025){var r=mixedMenu.scrollTrack();var s=screen();pointer(s.screenCoordinate(r.x()-20),s.screenCoordinate(r.y()+r.height()+30));}
        if(tick==1035){check(mixedMenu.scrollPosition()==mixedMenu.scrollMaximum(),"Overlay native drag did not reach end");mouse(false);check(!mixedMenu.dragging(),"Overlay release retained capture");menuPointer(mixedMenu,"QA item 39");shot.accept("jx3-common-popup-rich-last-row.png");}
        if(tick==1040){mouse(true);mouse(false);check(mixedChoice==39,"Rich menu stable final action index changed");key(GLFW.GLFW_KEY_ESCAPE);check(!Jx3PartyUi.active(),"Overlay menu Escape failed");draft();}
        if(tick==1050){mc.options.guiScale().set(guiScale);mc.resizeDisplay();shot.accept("jx3-common-popup-restored-draft.png");}
    }
    private static void installCheckMenu(boolean dynamic){
        var rows=List.of(Jx3PopupMenu.Entry.header("QA default icon","popup/image_icon"),
                Jx3PopupMenu.Entry.header("QA role icon",Jx3UiSkin.roleSprite("tiance","")),
                Jx3PopupMenu.Entry.check("QA single",false,true,()->{checksSingle=!checksSingle;if(!dynamic)installCheckMenu(true);}),
                Jx3PopupMenu.Entry.multiCheck("QA multi",false,true,()->{checksMulti=!checksMulti;if(!dynamic)installCheckMenu(true);}));
        mixedMenu=dynamic?Jx3PopupMenu.rich(rows,60,75,screen().width,screen().height,index->index==2&&checksSingle||index==3&&checksMulti)
                :Jx3PopupMenu.rich(rows,60,75,screen().width,screen().height);
        try{var field=Jx3PartyUi.class.getDeclaredField("menu");field.setAccessible(true);field.set(null,mixedMenu);}catch(ReflectiveOperationException error){throw new IllegalStateException(error);}
    }
    private static void checksMenuTick(int tick,Consumer<String> shot){
        var mc=Minecraft.getInstance();
        if(tick==1065){checksScale=HudSettings.get().uiScale;HudSettings.get().uiScale=.75;mc.options.guiScale().set(2);mc.resizeDisplay();checksSingle=false;checksMulti=false;Jx3PartyUi.clear();Jx3PartyUi.sync();installCheckMenu(false);}
        if(tick==1080){
            for(String name:List.of("image_icon","image_mcheck","image_color","image_colorbg","image_color_bg","image_cover","image_pushinfo"))check(Jx3UiSkin.has("popup/"+name),"Original popup sprite missing: "+name);
            check(Jx3UiSkin.sprite("popup/image_icon").width==18,"Default icon source frame differs");
            check(mixedMenu.checkColumnWidth()==12&&!checksSingle&&!checksMulti,"Unchecked static rows lost the original indicator column");
            checksWidth=mixedMenu.geometry().width();checksColumn=mixedMenu.checkColumnWidth();shot.accept("jx3-popup-check-original-unchecked-scale075-gui2.png");
        }
        if(tick==1090){menuPointer(mixedMenu,"QA single");mouse(true);mouse(false);}
        if(tick==1100){check(checksSingle&&!checksMulti&&mixedMenu.geometry().width()==checksWidth&&mixedMenu.checkColumnWidth()==checksColumn,"Single check changed source text column/panel extent");shot.accept("jx3-popup-check-original-single-on.png");}
        if(tick==1110){var retained=mixedMenu;menuPointer(mixedMenu,"QA multi");mouse(true);mouse(false);check(mixedMenu==retained&&checksMulti&&checksSingle,"Dynamic multi-check rebuilt the menu or failed its callback");shot.accept("jx3-popup-check-original-multi-on.png");}
        if(tick==1120){HudSettings.get().uiScale=1.25;mc.options.guiScale().set(4);mc.resizeDisplay();installCheckMenu(true);}
        if(tick==1130){check(mixedMenu.checkColumnWidth()==checksColumn&&mixedMenu.geometry().width()==checksWidth&&checksSingle&&checksMulti,"Original checkbox layout changed under global scale/GUI4");shot.accept("jx3-popup-check-original-scale125-gui4.png");}
        if(tick==1140){var retained=mixedMenu;menuPointer(mixedMenu,"QA multi");mouse(true);mouse(false);check(mixedMenu==retained&&!checksMulti&&checksSingle,"Dynamic multi-check clear changed the menu or single state");}
        if(tick==1150)shot.accept("jx3-popup-check-original-multi-off-gui4.png");
        if(tick==1160){key(GLFW.GLFW_KEY_ESCAPE);check(!Jx3PartyUi.active(),"Check menu did not close with Escape");draft();}
        if(tick==1170){HudSettings.get().uiScale=checksScale;mc.options.guiScale().set(guiScale);mc.resizeDisplay();}
        if(tick==1180){draft();shot.accept("jx3-popup-check-original-restored-draft.png");}
    }
    private static void check(boolean value,String message){if(!value)throw new IllegalStateException(message);}
    private static Jx3ChatScreen screen(){check(Minecraft.getInstance().screen instanceof Jx3ChatScreen,"Original chat screen missing");return (Jx3ChatScreen)Minecraft.getInstance().screen;}
    private static void pointer(double x,double y){
        var mc=Minecraft.getInstance();var window=mc.getWindow();
        x*=window.getScreenWidth()/(double)window.getGuiScaledWidth();y*=window.getScreenHeight()/(double)window.getGuiScaledHeight();
        GLFW.glfwSetCursorPos(window.getWindow(),x,y);((MouseInputAccessor)mc.mouseHandler).mirrorMoon$onMove(window.getWindow(),x,y);
    }
    private static void click(double x,double y,int button){
        var mc=Minecraft.getInstance();pointer(x,y);
        ((MouseInputAccessor)mc.mouseHandler).mirrorMoon$onPress(mc.getWindow().getWindow(),button,GLFW.GLFW_PRESS,0);
        ((MouseInputAccessor)mc.mouseHandler).mirrorMoon$onPress(mc.getWindow().getWindow(),button,GLFW.GLFW_RELEASE,0);
    }
    private static void key(int key){
        var mc=Minecraft.getInstance();var input=(KeyboardInputAccessor)mc.keyboardHandler;
        input.mirrorMoon$keyPress(mc.getWindow().getWindow(),key,GLFW.glfwGetKeyScancode(key),GLFW.GLFW_PRESS,0);
        input.mirrorMoon$keyPress(mc.getWindow().getWindow(),key,GLFW.glfwGetKeyScancode(key),GLFW.GLFW_RELEASE,0);
    }
    private static void tab(int index,int button){
        var mc=Minecraft.getInstance();var window=mc.getWindow();var pane=Jx3Hud.rectangle(HudSettings.get(),HudLayout.Part.CHAT,window.getGuiScaledWidth(),window.getGuiScaledHeight());var tab=Jx3ChatPane.tabBox(index);
        click(pane.x()+(tab.x()+tab.width()/2d)*pane.scale(),pane.y()+(tab.y()+tab.height()/2d)*pane.scale(),button);
    }
    private static void menu(int index){var s=screen();var r=s.popupGeometry();check(r!=null,"Original popup missing");click(s.screenCoordinate(r.x()+r.width()/2d),s.screenCoordinate(r.itemY(index)+r.rowHeight()/2d),0);}
    private static void control(net.minecraft.client.gui.components.AbstractWidget widget){var s=screen();click(s.widgetScreenX(widget,widget.getX()+widget.getWidth()/2d),s.widgetScreenY(widget,widget.getY()+widget.getHeight()/2d),0);}
    private static void deliver(net.minecraft.resources.ResourceKey<ChatType> type,String name,String target,Component text,MessageSignature stamp){
        var mc=Minecraft.getInstance();var bound=ChatType.bind(type,mc.level.registryAccess(),Component.literal(name));
        if(target!=null)bound=bound.withTargetName(Component.literal(target));
        RpgChat.receive(new ClientChatReceivedEvent(bound,text,UUID.nameUUIDFromBytes(name.getBytes(java.nio.charset.StandardCharsets.UTF_8))));
        mc.gui.getChat().addMessage(text,stamp,GuiMessageTag.system());
    }
    private static void system(Component text){RpgChat.receive(new ClientChatReceivedEvent.System(null,text,false));Minecraft.getInstance().gui.getChat().addMessage(text);}
    private static void draft(){check(Jx3ChatInput.parse(screen().messageInput().getValue()).body().equals(DRAFT),"Original header/menu lost the unsent draft");}
    private static com.ultimate_kevin.mirror_moon_engine.mixin.EditBoxSelectionAccessor messageState(){return (com.ultimate_kevin.mirror_moon_engine.mixin.EditBoxSelectionAccessor)(Object)screen().messageInput();}
    private static net.minecraft.client.gui.components.CommandSuggestions completion(){return ((com.ultimate_kevin.mirror_moon_engine.mixin.ChatScreenAccessor)(Object)screen()).mirrorMoon$getSuggestions();}
    private static void type(String text){var mc=Minecraft.getInstance();var keyboard=(KeyboardInputAccessor)mc.keyboardHandler;text.codePoints().forEach(c->keyboard.mirrorMoon$charTyped(mc.getWindow().getWindow(),c,0));}
    private static void candidate(String text){var s=screen();var hit=s.commandCandidateHit(text);check(hit!=null,"Original candidate row is hidden: "+text);click(s.screenCoordinate(hit.x()+hit.width()/2d),s.screenCoordinate(hit.y()+hit.height()/2d),0);}
    private static void popupBounds(){var s=screen();var r=s.commandPopupBounds();check(r!=null&&r.x()>=0&&r.y()>=0&&r.x()+r.width()<=s.width&&r.y()+r.height()<=s.height,"Original completion panel escaped viewport");}
    private static void preparePopupCommand(){
        var mc=Minecraft.getInstance();var id=mc.player.getUUID();mc.getSingleplayerServer().execute(()->{
            try{
                var server=mc.getSingleplayerServer();
                server.getCommands().getDispatcher().register(net.minecraft.commands.Commands.literal("mirror_ui_popup_qa")
                        .then(net.minecraft.commands.Commands.argument("choice",com.mojang.brigadier.arguments.StringArgumentType.greedyString())
                                .suggests((context,builder)->{
                                    for(int i=0;i<30;i++)builder.suggest("候选_"+String.format(java.util.Locale.ROOT,"%02d",i)+(i==0?"_"+"边界".repeat(90):""),new com.mojang.brigadier.LiteralMessage("候选说明："+i));
                                    return builder.buildFuture();
                                }).executes(context->1)));
                server.getCommands().sendCommands(server.getPlayerList().getPlayer(id));popupPrepared=true;
            }catch(Throwable problem){popupFailure=problem.toString();}
        });
    }
    private static void popupTick(int tick,Consumer<String> shot){
        var mc=Minecraft.getInstance();
        if(tick==440){check(popupPrepared&&popupFailure.isEmpty(),"Real completion fixture failed: "+popupFailure);var p=HudSettings.get().parts.get(HudLayout.Part.CHAT);p.scale=.75;p.x=.62;p.y=.12;p.originalAnchor=false;screen().messageInput().setValue("/mirror_ui_popup_qa ");}
        if(tick==455){completion().showSuggestions(false);}
        if(tick==460){check(screen().commandCandidateCount()==30,"Actual server completion choices missing");popupBounds();shot.accept("jx3-chat-popup-original-server-candidates.png");}
        if(tick==465){var s=screen();var r=s.commandCandidateHit(s.commandVisibleCandidates().get(0));pointer(s.screenCoordinate(r.x()+r.width()/2d),s.screenCoordinate(r.y()+r.height()/2d));}
        if(tick==468){check(Jx3Tooltip.lastFrame()!=null&&Jx3Tooltip.lastFrame().rows()>1,"Clipped candidate text and server description did not use original tooltip");shot.accept("jx3-chat-popup-original-long-label-tooltip.png");popupOffset=screen().commandPixelOffset();}
        if(tick==472)((MouseInputAccessor)mc.mouseHandler).mirrorMoon$onScroll(mc.getWindow().getWindow(),0,-1);
        if(tick==475){check(screen().commandPixelOffset()==popupOffset+10,"Scaled candidate wheel did not move by source10px");popupBounds();shot.accept("jx3-chat-popup-original-scrolled-tooltip.png");popupChoice=screen().commandVisibleCandidates().get(1);candidate(popupChoice);}
        if(tick==480){check(screen().messageInput().getValue().equals("/mirror_ui_popup_qa "+popupChoice),"Original candidate mouse selection changed actual replacement");completion().hide();screen().messageInput().setValue("/mirror map ");completion().setAllowSuggestions(false);}
        if(tick==490){check(screen().commandCandidateCount()==0,"Usage retained a stale candidate list");popupBounds();shot.accept("jx3-chat-popup-original-command-usage.png");}
        if(tick==500){screen().messageInput().setValue("/mirror this_is_not_a_command");completion().setAllowSuggestions(false);}
        if(tick==510){popupBounds();shot.accept("jx3-chat-popup-original-command-error.png");}
        if(tick==520){var p=HudSettings.get().parts.get(HudLayout.Part.CHAT);p.scale=1.25;p.x=.1;p.y=.35;mc.options.guiScale().set(4);mc.resizeDisplay();screen().messageInput().setValue("/mirror m");}
        if(tick==530)completion().showSuggestions(false);
        if(tick==535){check(screen().commandVisibleCandidates().contains("map"),"Original map argument row missing");popupBounds();shot.accept("jx3-chat-popup-original-arguments-scale125-gui4.png");}
        if(tick==540)candidate("map");
        if(tick==550){check(screen().messageInput().getValue().equals("/mirror map"),"GUI4 original argument mouse click failed");screen().messageInput().setValue("/");}
        if(tick==560)completion().showSuggestions(false);
        if(tick==570){check(screen().commandCandidateCount()>10,"Native command tree missing many root candidates");popupChoice=screen().commandSelectedCandidate();key(GLFW.GLFW_KEY_DOWN);check(!screen().commandSelectedCandidate().equals(popupChoice),"Original highlight lost native keyboard selection");key(GLFW.GLFW_KEY_UP);check(screen().commandSelectedCandidate().equals(popupChoice),"Original native selection did not return");shot.accept("jx3-chat-popup-original-keyboard-selection.png");}
        if(tick==580)key(GLFW.GLFW_KEY_TAB);
        if(tick==590){check(screen().messageInput().getValue().equals("/"+popupChoice),"Original root candidate Tab changed replacement");screen().toggleSearch();check(screen().commandPopupBounds()==null&&messageState().mirrorMoon$suggestion()==null,"Search focus left original command popup/ghost");key(GLFW.GLFW_KEY_ESCAPE);screen().messageInput().setValue(DRAFT);}
        if(tick>=600)scrollbarTick(tick,shot);
    }
    private static void messageTick(int tick,Consumer<String> shot){
        var mc=Minecraft.getInstance();
        if(tick==260){
            var edit=screen().messageInput();check(edit instanceof Jx3OriginalEditBox,"Chat input still uses native painting");
            check(((Jx3OriginalEditBox)edit).backgroundColor("FocusBgColor")==0x14F0F0F0&&((Jx3OriginalEditBox)edit).backgroundColor("SelectBgColor")==0xFF595959,"Original chat input backgrounds differ from source palette");
            var part=HudSettings.get().parts.get(HudLayout.Part.CHAT);chatX=part.x;chatY=part.y;chatScale=part.scale;chatAnchor=part.originalAnchor;
            tab(5,0);control(edit);edit.setValue("");type("汉字".repeat(70));
            check(edit.getValue().equals("汉字".repeat(64)),"Original128 chat limit/Unicode callbacks differ");
            check(messageState().mirrorMoon$displayPos()>0&&edit.getScreenX(edit.getValue().length())<=edit.getX()+edit.getWidth(),"Chat caret/completion anchor escaped visible text");
            edit.moveCursorTo(0);edit.setHighlightPos(2);type("词");check(edit.getValue().length()==127&&edit.getValue().startsWith("词汉字"),"Chat selection replacement lost Unicode");
            edit.setValue("短句");check(messageState().mirrorMoon$displayPos()==0,"Short chat input lost its leading glyph");edit.setCursorPosition(0);edit.setHighlightPos(2);
        }
        if(tick==270)shot.accept("jx3-chat-message-original-selection.png");
        if(tick==280){var part=HudSettings.get().parts.get(HudLayout.Part.CHAT);part.scale=.75;part.x=.6;part.y=.2;part.originalAnchor=false;screen().messageInput().setValue("/mirr");}
        if(tick==290){completion().showSuggestions(false);check("or".equals(messageState().mirrorMoon$suggestion()),"Real mirror command ghost completion missing");}
        if(tick==295)shot.accept("jx3-chat-message-command-ghost-scale075.png");
        if(tick==297){screen().toggleSearch();check(messageState().mirrorMoon$suggestion()==null,"Search focus left a command ghost");type("搜");check(screen().searchInput().getValue().equals("搜"),"Scaled search focus/hit differs");screen().searchInput().setValue("");key(GLFW.GLFW_KEY_ESCAPE);check(screen().messageInput().getValue().equals("/mirr"),"Search focus changed the command draft");}
        if(tick==300){completion().showSuggestions(false);key(GLFW.GLFW_KEY_ESCAPE);check(mc.screen instanceof Jx3ChatScreen,"Completion Escape closed the chat");completion().showSuggestions(false);}
        if(tick==310){key(GLFW.GLFW_KEY_TAB);check(screen().messageInput().getValue().equals("/mirror"),"Native Tab did not commit mirror completion");}
        if(tick==320){var part=HudSettings.get().parts.get(HudLayout.Part.CHAT);part.scale=1.25;part.x=.1;part.y=.35;screen().messageInput().setValue("/mirror m");}
        if(tick==330){completion().showSuggestions(false);check("ap".equals(messageState().mirrorMoon$suggestion()),"Real map argument ghost completion missing");}
        if(tick==335)shot.accept("jx3-chat-message-command-ghost-scale125.png");
        if(tick==340){key(GLFW.GLFW_KEY_TAB);check(screen().messageInput().getValue().equals("/mirror map"),"Native Tab did not commit map argument");type(" [QA_ORIGINAL_EDIT] 原聊天输入发送");}
        if(tick==350){
            check(screen().messageInput().getValue().equals(ORIGINAL_MESSAGE),"Completion changed actual command text");
            var painted=new StringBuilder();boolean[] styled={false};messageState().mirrorMoon$formatter().apply(ORIGINAL_MESSAGE,0).accept((index,style,point)->{painted.appendCodePoint(point);styled[0]|=style.getColor()!=null;return true;});
            check(painted.toString().equals(ORIGINAL_MESSAGE)&&styled[0],"Native command formatter lost characters/styles");
            screen().messageInput().setCursorPosition(20);screen().messageInput().setHighlightPos(23);mc.options.guiScale().set(2);mc.resizeDisplay();
        }
        if(tick==360){check(screen().messageInput().getValue().equals(ORIGINAL_MESSAGE)&&screen().messageInput().getCursorPosition()==20&&messageState().mirrorMoon$highlightPos()==23,"GUI2 resize lost formatted chat draft/selection");shot.accept("jx3-chat-message-command-selected-gui2.png");}
        if(tick==370)control(screen().sendButton());
        if(tick==390){check(RpgChat.nativeMessages().stream().anyMatch(m->m.channel().equals("地图")&&m.message().content().getString().contains("[QA_ORIGINAL_EDIT]")),"Original input did not send actual server map command");mc.setScreen(new Jx3ChatScreen(""));screen().messageInput().setValue(DRAFT);preparePopupCommand();}
        if(tick==400){key(GLFW.GLFW_KEY_UP);check(screen().messageInput().getValue().equals(ORIGINAL_MESSAGE),"Original input lost real sent-command history");}
        if(tick==410){key(GLFW.GLFW_KEY_DOWN);draft();mc.options.guiScale().set(4);mc.resizeDisplay();}
        if(tick==415){draft();shot.accept("jx3-chat-message-history-gui4.png");}
        if(tick==420){var part=HudSettings.get().parts.get(HudLayout.Part.CHAT);part.x=chatX;part.y=chatY;part.scale=chatScale;part.originalAnchor=chatAnchor;}
        if(tick==425){draft();control(screen().messageInput());shot.accept("jx3-chat-message-restored-frame-gui4.png");}
        if(tick==430){mc.options.guiScale().set(guiScale);mc.resizeDisplay();}
    }
    public static boolean tick(int tick,Consumer<String> shot)throws Exception{
        var mc=Minecraft.getInstance();
        if(tick==20){
            check(Jx3UiSkin.layout("chat_recent")!=null&&Jx3UiSkin.has("popup/image_check"),"Original recent layout/check art missing");
            check(mc.getSingleplayerServer()!=null&&mc.getSingleplayerServer().getWorldData().getLevelName().equals("MirrorMoon-JX3-Backpack-Validation"),"Chat fixture requires its disposable world");
            HudSettings.set(new HudLayout());HudSettings.save();RpgChat.clear();mc.gui.getChat().clearMessages(false);
            Files.deleteIfExists(mc.gameDirectory.toPath().toAbsolutePath().normalize().getParent().resolve("build/jx3-chat-client-result.txt"));
        }
        if(tick==30){
            for(int i=0;i<30;i++)deliver(ChatType.CHAT,"Dev",null,Component.literal("[QA_WORLD] 第"+i+"条世界消息，原聊天窗口长历史与中文检索。"),null);
            system(Component.literal("[QA_SYSTEM] 系统消息"));RpgChat.add("[QA_COMBAT] 真实战斗分类", "战斗");
            byte[] bytes=new byte[256];bytes[0]=7;signature=new MessageSignature(bytes);
            deliver(ChatType.MSG_COMMAND_INCOMING,"Alice",null,Component.literal("[QA_ALICE] 同一联系人来信").withStyle(ChatFormatting.AQUA),signature);
            deliver(ChatType.MSG_COMMAND_OUTGOING,"Dev","Alice",Component.literal("[QA_ALICE] 同一联系人回信"),null);
            deliver(ChatType.MSG_COMMAND_INCOMING,"Alice",null,Component.literal("重复文本"),null);
            deliver(ChatType.MSG_COMMAND_INCOMING,"Bob",null,Component.literal("重复文本"),null);
            deliver(ChatType.MSG_COMMAND_INCOMING,"Bob",null,Component.literal("[QA_BOB] 另一会话"),null);
            deliver(com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgMapChat.TYPE,"Dev",null,Component.literal("[QA_MAP] 地图分类"),null);
            mc.setScreen(new Jx3ChatScreen(""));screen().messageInput().setValue(DRAFT);
        }
        if(tick==45){
            check(RpgChat.contacts().size()==2&&RpgChat.contacts().get(0).name().equals("Bob"),"Recent contacts did not merge both directions/order native arrivals");
            for(int i=0;i<6;i++){var tab=Jx3ChatPane.tabBox(i);check(tab.x()+tab.width()<=Jx3ChatPane.box("chat","CheckBox_Search").x(),"Six original tabs cover the search button");}
            tab(1,0);
        }
        if(tick==55){check(RpgChat.selectedContact().name().equals("Bob")&&Jx3ChatPane.matchedMessageCount()==2,"Recent page displayed another contact/world messages");draft();tab(1,1);}
        if(tick==60){check(screen().popupGeometry().rows()==2,"Contact popup missing real conversations");shot.accept("jx3-chat-original-recent-contacts.png");}
        if(tick==65)menu(1);
        if(tick==75){check(RpgChat.selectedContact().name().equals("Alice")&&Jx3ChatPane.matchedMessageCount()==3,"Contact selection did not isolate all Alice messages");draft();tab(4,1);}
        if(tick==80){check(screen().popupGeometry().rows()==6,"Common channel group menu missing");menu(0);check(HudSettings.get().chatCommonChannels.contains("世界"),"Common check did not persist selected channel");shot.accept("jx3-chat-original-common-checks.png");}
        if(tick==90){key(GLFW.GLFW_KEY_ESCAPE);check(mc.screen instanceof Jx3ChatScreen&&screen().popupGeometry()==null,"Popup Escape closed the chat/draft");draft();}
        if(tick==100){check(Jx3ChatPane.matchedMessageCount()==36,"Common filter did not include world/private/system or exclude map/combat");tab(5,0);}
        if(tick==110){check(Jx3ChatPane.matchedMessageCount()==1,"Map page displayed a world message");draft();control(screen().channelButton());}
        if(tick==115){check(screen().popupGeometry().rows()==4,"Original sending channel menu missing");menu(1);draft();check(screen().messageInput().getValue().startsWith("/mirror map "),"Map send header missing");}
        if(tick==120){screen().messageInput().setValue("[QA_NATIVE_MAP] 原发送按钮提交服务器地图聊天");control(screen().channelButton());menu(1);control(screen().sendButton());}
        if(tick==140){
            check(RpgChat.nativeMessages().stream().anyMatch(m->m.channel().equals("地图")&&m.message().content().getString().contains("[QA_NATIVE_MAP]")),"Actual native command/send button did not receive server-scoped map chat");
            mc.setScreen(new Jx3ChatScreen(""));screen().messageInput().setValue(DRAFT);tab(2,0);
        }
        if(tick==150){check(Jx3ChatPane.matchedMessageCount()==1,"Combat page lost its authoritative feedback");tab(0,0);screen().toggleSearch();screen().searchInput().setValue("第29条");}
        if(tick==152){var s=screen();var edit=s.searchInput();Jx3EmbeddedValidation.originalSearch(edit,-1,"第29条",x->s.widgetScreenX(edit,x),y->s.widgetScreenY(edit,y));}
        if(tick==155)shot.accept("jx3-chat-original-search-selection.png");
        if(tick==160){check(Jx3ChatPane.matchedMessageCount()==1,"Chinese search did not use canonical text");shot.accept("jx3-chat-original-search.png");screen().searchInput().setValue("");screen().toggleSearch();}
        if(tick==170){
            var area=Jx3ChatPane.box("chat","Handle_Message");var pane=Jx3Hud.rectangle(HudSettings.get(),HudLayout.Part.CHAT,mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight());
            pointer(pane.x()+(area.x()+10)*pane.scale(),pane.y()+(area.y()+10)*pane.scale());((MouseInputAccessor)mc.mouseHandler).mirrorMoon$onScroll(mc.getWindow().getWindow(),0,20);
            check(Jx3ChatPane.scrollPosition()>0,"Actual mouse wheel did not scroll original history");
        }
        if(tick==180){
            var gear=Jx3ChatPane.box("chat","Btn_ChatSetting");var pane=Jx3Hud.rectangle(HudSettings.get(),HudLayout.Part.CHAT,mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight());
            screen().messageInput().setCursorPosition(3);screen().messageInput().setHighlightPos(1);
            click(pane.x()+(gear.x()+gear.width()/2d)*pane.scale(),pane.y()+(gear.y()+gear.height()/2d)*pane.scale(),0);
            check(mc.screen instanceof Jx3ChatSettingsScreen,"Original gear did not open chat settings");
        }
        if(tick==190){mc.screen.onClose();draft();check(screen().messageInput().getCursorPosition()==3&&((com.ultimate_kevin.mirror_moon_engine.mixin.EditBoxSelectionAccessor)screen().messageInput()).mirrorMoon$highlightPos()==1,"Settings return lost draft caret/selection");guiScale=mc.options.guiScale().get();mc.options.guiScale().set(4);mc.resizeDisplay();}
        if(tick==205){draft();check(screen().messageInput().getCursorPosition()==3,"GUI4 resize lost caret");tab(1,0);mc.gui.getChat().deleteMessage(signature);}
        if(tick==225){
            check(RpgChat.selectedContact().name().equals("Alice"),"Recent selection changed after resize");
            var rows=RpgChat.nativeMessages();check(rows.stream().noneMatch(m->m.message().content().getString().contains("同一联系人来信")),"Deleted source text was revived from a cached history");
            check(rows.stream().anyMatch(m->m.channel().equals("密聊")&&m.contact().equals(RpgChat.contactKey())&&m.message().content().getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents t&&t.getKey().equals("chat.deleted_marker")),"Native deletion marker lost the private conversation");
            shot.accept("jx3-chat-original-gui4-deleted-message.png");tab(4,1);
        }
        if(tick==235){check(screen().popupGeometry().x()>=0&&screen().popupGeometry().y()>=0&&screen().popupGeometry().x()+screen().popupGeometry().width()<=screen().width,"GUI4 popup escaped canvas");menu(0);key(GLFW.GLFW_KEY_ESCAPE);}
        if(tick==245){check(!HudSettings.get().chatCommonChannels.contains("世界"),"Second common click did not clear saved channel");var saved=HudLayoutMigration.read(Files.readString(WorkshopFiles.ROOT.resolve("hud-layout.json")));check(saved.chatChannel.equals("常用")&&saved.chatCommonChannels.equals(HudSettings.get().chatCommonChannels),"Common page/settings did not survive actual JSON");mc.options.guiScale().set(guiScale);mc.resizeDisplay();shot.accept("jx3-chat-original-six-tabs.png");}
        if(tick>=260)messageTick(tick,shot);
        if(tick>=440)popupTick(tick,shot);
        if(tick>=880)contactsMenuTick(tick,shot);
        if(tick>=1065)checksMenuTick(tick,shot);
        if(tick==1190){
            Files.writeString(mc.gameDirectory.toPath().toAbsolutePath().normalize().getParent().resolve("build/jx3-chat-client-result.txt"),"PASS\nOriginal v50 popup source sprites, default18px icon, unchecked check-column reservation, CHECK/MULTI source-node selection, dynamic independent single/multi toggle without rebuild, global0.75/1.25 scale and GUI2/4 layout/restoration passed. Original Image_Select art remains unavailable; no invented replacement. Shared PopupMenu original height cap, stable full-contact indices,10px clipped contact selection/rail outside-release, source icon/check/divider/disabled entries, nested independent partial-scroll/action and overlay wheel/capture/Escape passed. Fixture overlay actions are controlled GUI checks, not an actual party TCP roundtrip. Original transparent WndNewScrollBar rail: source2px width, right-edge/full padded height, proportional thumb, native press/drag outside both ends, release/page clicks, keyboard cooperation,0.75/1.25 scale and GUI2/4 capture cancellation, search-focus cleanup and short-menu auto-hide. Candidate item group uses source10px steps and page8 with partial-row clipping, hit regions and native keyboard reveal; other original scroll surfaces remain pending. Original PopupMenuPanel candidate/usage/error surfaces; real30-entry integrated-server provider with descriptions and long label, source bounds, transformed wheel and mouse commit,0.75/1.25 panes and GUI4 argument click; native root keyboard cycle/Tab and search focus cleanup.\nOriginal Edit_Input font162/white20/gray4; native128-character Unicode editing and short-value scroll reset; native command formatter, inline ghost, Escape/Tab for real mirror/map, actual map delivery, sent-history Up/Down, shared0.75/1.25 widget/background transform and GUI2/4 draft/caret/selection. Controlled callbacks do not claim physical keyboard or IME.\nOriginal normal/recent layout and six nonoverlapping tabs; canonical duplicate-text context mapping, recent contact/direction merge and isolation; original contact/send/check menus and modal Escape; common saved group filtering; actual server map command from send button; Chinese search, wheel history, gear/settings draft/caret return, GUI4/native hit and private deletion marker without resurrecting text. Synthetic offline signature checks exercise canonical deletion only; actual TCP scope/private roundtrip is a separate required run. Persistent local private history, voice/social contact services, exact source channel colors and source time headers remain pending.\n");return true;
        }
        return false;
    }
}
