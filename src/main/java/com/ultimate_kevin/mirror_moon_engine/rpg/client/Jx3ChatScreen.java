package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.mixin.ChatScreenAccessor;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.HudLayout;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3ChatInput;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3ChatPages;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.CommandSuggestions;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;
import java.util.List;

/** Original ChatPanel/EditBox artwork. Native chat signing, commands and history remain authoritative. */
public final class Jx3ChatScreen extends ChatScreen {
    private com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3Viewport viewport;
    private EditBox search;
    private Jx3OriginalButton channelButton, sendButton, clearSearch;
    private boolean searching;
    private HudLayout.Rect previousPane,previousInput;
    private Jx3PopupMenu popup;
    private java.util.List<String> popupLabels=java.util.List.of();
    private java.util.List<Runnable> popupActions=java.util.List.of();
    private boolean popupChecks;
    private int popupX,popupY;
    private final Screen completionCanvas=new Screen(Component.empty()){};
    private int completionRows;
    private final Jx3CommandPopup commandPopup=new Jx3CommandPopup();

    public Jx3ChatScreen(String initial) { super(initial.isEmpty()?RpgChat.initialInput():initial); }
    public com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3Viewport uiViewport(){return viewport;}
    private CommandSuggestions suggestions() { return ((ChatScreenAccessor)(Object)this).mirrorMoon$getSuggestions(); }
    public EditBox messageInput() { return input; }
    public EditBox searchInput() { return search; }
    public Jx3OriginalButton sendButton() { return sendButton; }
    public Jx3OriginalButton channelButton() { return channelButton; }

    private HudLayout.Rect frame() { return Jx3ChatPane.inputRectangleDesign(HudSettings.get(), width, height); }
    private HudLayout.Rect chat() { return Jx3Hud.rectangleDesign(HudSettings.get(), HudLayout.Part.CHAT, width, height); }
    private int[] at(String layout,String section) {
        var r=Jx3ChatPane.box(layout,section);
        return new int[]{r.x(),r.y(),Math.max(1,r.width()),Math.max(1,r.height())};
    }
    private HudLayout.Rect widgetFrame(net.minecraft.client.gui.components.AbstractWidget widget){return widget==search||widget==clearSearch?chat():frame();}
    public double widgetScreenX(net.minecraft.client.gui.components.AbstractWidget widget,double x){var frame=widgetFrame(widget);return viewport.screen(frame.x()+x*frame.scale());}
    public double widgetScreenY(net.minecraft.client.gui.components.AbstractWidget widget,double y){var frame=widgetFrame(widget);return viewport.screen(frame.y()+y*frame.scale());}
    private double localX(HudLayout.Rect frame,double x){return (viewport.local(x)-frame.x())/frame.scale();}
    private double localY(HudLayout.Rect frame,double y){return (viewport.local(y)-frame.y())/frame.scale();}
    private void syncCompletionCanvas(){
        var frame=frame();completionCanvas.width=Math.max(1,Math.round((width-frame.x())/frame.scale()));
        // Native suggestions anchor to height-12. Keep that anchor directly above the source input row.
        completionCanvas.height=input.getY()+12;
    }
    private int completionRows(){return Math.max(1,Math.min(10,(int)((frame().y()/frame().scale()+input.getY()-10)/12)));}
    private void replaceSuggestions(){
        completionRows=completionRows();
        ((ChatScreenAccessor)(Object)this).mirrorMoon$setSuggestions(new CommandSuggestions(minecraft,completionCanvas,input,font,false,false,1,completionRows,true,0xD0000000));
    }

    @Override protected void init() {
        if(!Jx3ChatPane.ready()){super.init();return;}
        String draft=input==null?null:input.getValue();
        int cursor=input==null?0:input.getCursorPosition(),selection=input==null?0:((com.ultimate_kevin.mirror_moon_engine.mixin.EditBoxSelectionAccessor)input).mirrorMoon$highlightPos();
        closePopup();
        var window=minecraft.getWindow();
        viewport=Jx3UiMetrics.viewport(window.getGuiScaledWidth(),window.getGuiScaledHeight(),HudSettings.get().uiScale);
        width=viewport.width();height=viewport.height();
        Jx3ChatPane.setSearchVisible(searching);
        font=Jx3UiSkin.font(Jx3UiSkin.layout("chat_input").number("Edit_Input","FontScheme",162));
        super.init(); // Initializes the real sent-message history before replacing its input geometry.
        String value=draft==null?input.getValue():draft; removeWidget(input);
        int[] r=at("chat_input","Edit_Input");
        input=new Jx3OriginalEditBox(Jx3UiSkin.layout("chat_input"),"Edit_Input",new Jx3Layout.Rect(r[0],r[1],r[2],r[3]),Component.literal("聊天内容"));
        input.setCanLoseFocus(true);input.setValue(value);
        if(draft!=null){input.setCursorPosition(cursor);input.setHighlightPos(selection);}
        addWidget(input);
        syncCompletionCanvas();
        replaceSuggestions();
        input.setResponder(text->{suggestions().setAllowSuggestions(input.isFocused());suggestions().updateCommandInfo();refreshChannel();});
        suggestions().updateCommandInfo();
        r=at("chat_input","Btn_Channel");
        channelButton=addWidget(new Jx3OriginalButton(r[0],r[1],r[2],r[3],"chat_input/btn_channel","世界",this::toggleSendChannel));
        r=at("chat_input","Btn_Enter");
        sendButton=addWidget(new Jx3OriginalButton(r[0],r[1],r[2],r[3],"chat_input/btn_enter","",this::submit));
        r=at("chat","Edit_Search");
        search=addWidget(new Jx3OriginalEditBox(Jx3UiSkin.layout("chat"),"Edit_Search",new Jx3Layout.Rect(r[0],r[1],r[2],r[3]),Component.literal("搜索聊天记录")));
        search.setHint(Component.literal("搜索聊天记录"));
        search.setValue(Jx3ChatPane.query());Jx3ChatPane.setQuery(search.getValue());search.setResponder(Jx3ChatPane::setQuery);
        r=at("chat","Btn_ClearSearch");
        clearSearch=addWidget(new Jx3OriginalButton(r[0],r[1],r[2],r[3],"chat/btn_clearsearch","",()->search.setValue("")));
        refreshSearch();refreshChannel();setInitialFocus(searching?search:input);
        previousPane=chat();previousInput=frame();
    }

    private void place(net.minecraft.client.gui.components.AbstractWidget widget,String layout,String section) {
        int[] r=at(layout,section);widget.setX(r[0]);widget.setY(r[1]);widget.setWidth(r[2]);widget.setHeight(r[3]);
    }
    /** Moving/resizing the original frames updates the existing edits, preserving draft/caret/history. */
    private void syncGeometry() {
        if(input==null||search==null||!Jx3ChatPane.ready())return;
        var pane=chat();var bounds=frame();
        if(pane.equals(previousPane)&&bounds.equals(previousInput))return;
        place(input,"chat_input","Edit_Input");place(channelButton,"chat_input","Btn_Channel");
        place(sendButton,"chat_input","Btn_Enter");place(search,"chat","Edit_Search");
        place(clearSearch,"chat","Btn_ClearSearch");
        previousPane=pane;previousInput=bounds;syncCompletionCanvas();if(completionRows!=completionRows())replaceSuggestions();suggestions().updateCommandInfo();
    }

    private void refreshChannel() {
        if(channelButton!=null){String channel=Jx3ChatInput.parse(input.getValue()).channel();channelButton.setMessage(Component.literal(channel));channelButton.active=!channel.equals("命令");}
    }
    /** The original popup selects a sending header independently of the displayed message page. */
    public void toggleSendChannel() {
        var names=java.util.List.of("世界","地图","队伍","密聊");
        openPopup(names,names.stream().map(name->(Runnable)()->{if(name.equals("密聊"))showTargets();else setSendChannel(name,"");}).toList(),false,-1);
    }
    private void setSendChannel(String channel,String target){input.setValue(Jx3ChatInput.switchChannel(input.getValue(),channel,target));setFocused(input);input.setFocused(true);refreshChannel();}
    public void pageChanged(String page){
        if(page.equals("最近")){var contact=RpgChat.selectedContact();if(contact!=null&&!contact.target().isEmpty())setSendChannel("密聊",contact.target());}
        else if(Jx3ChatInput.parse(input.getValue()).body().isEmpty()&&!Jx3ChatInput.parse(input.getValue()).channel().equals("命令"))input.setValue(RpgChat.initialInput());
        syncGeometry();
    }
    public void showContacts(){
        var contacts=RpgChat.contacts();
        if(contacts.isEmpty()){openPopup(java.util.List.of("暂无私聊"),java.util.List.of(()->{}),false,1);return;}
        openPopup(contacts.stream().map(RpgChat.Contact::name).toList(),contacts.stream().map(contact->(Runnable)()->{
            if(RpgChat.chooseContact(contact.key())){RpgChat.choose("最近");pageChanged("最近");}
        }).toList(),false,1);
    }
    private void showTargets(){
        var targets=new java.util.LinkedHashMap<String,String>();
        for(var contact:RpgChat.contacts())if(!contact.target().isEmpty())targets.put(contact.target(),contact.name());
        for(var info:minecraft.getConnection().getOnlinePlayers())if(!info.getProfile().getId().equals(minecraft.player.getUUID()))targets.putIfAbsent(info.getProfile().getName(),info.getProfile().getName());
        if(targets.isEmpty()){openPopup(java.util.List.of("暂无可选对象"),java.util.List.of(()->{}),false,-1);return;}
        openPopup(java.util.List.copyOf(targets.values()),targets.keySet().stream().map(target->(Runnable)()->setSendChannel("密聊",target)).toList(),false,-1);
    }
    public void showCommonFilter(){
        var channels=Jx3ChatPages.CHANNELS;
        openPopup(channels,channels.stream().map(channel->(Runnable)()->RpgChat.toggleCommon(channel)).toList(),true,4);
    }
    private void openPopup(java.util.List<String> labels,java.util.List<Runnable> actions,boolean checks,int tab){
        popupLabels=java.util.List.copyOf(labels);popupActions=java.util.List.copyOf(actions);popupChecks=checks;
        if(tab<0){var frame=frame();popupX=frame.x()+Math.round(channelButton.getX()*frame.scale());popupY=frame.y()+Math.round((channelButton.getY()+channelButton.getHeight())*frame.scale());}
        else {var r=Jx3ChatPane.tabBox(tab);var pane=chat();popupX=pane.x()+Math.round(r.x()*pane.scale());popupY=pane.y()+Math.round((r.y()+r.height())*pane.scale());}
        rebuildPopup();
    }
    private void rebuildPopup(){
        popup=new Jx3PopupMenu(popupLabels,popupX,popupY,0,false,width,height,popupChecks?index->HudSettings.get().chatCommonChannels.contains(popupLabels.get(index)):null);
    }
    private void closePopup(){popup=null;popupLabels=java.util.List.of();popupActions=java.util.List.of();}
    Jx3PopupMenu popupMenu(){return popup;}
    public com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3PopupGeometry popupGeometry(){return popup==null?null:popup.geometry();}
    public void submit() {
        if(handleChatInput(input.getValue(),true))minecraft.setScreen(null);
    }
    public void toggleSearch() {searching=!searching;refreshSearch();focusEdit(searching?search:input);}
    private void focusEdit(EditBox edit){
        setFocused(edit);suggestions().setAllowSuggestions(edit==input);
        if(edit!=input){input.setSuggestion(null);commandPopup.clear();}else suggestions().updateCommandInfo();
    }
    Jx3Layout.Rect commandPopupBounds(){return commandPopup.bounds();}
    Jx3Layout.Rect commandCandidateHit(String text){return commandPopup.rowHit(text);}
    List<String> commandVisibleCandidates(){return commandPopup.visible();}
    int commandCandidateCount(){return commandPopup.count();}
    int commandCandidateOffset(){return commandPopup.offset();}
    String commandSelectedCandidate(){return commandPopup.selected();}
    com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3ScrollGeometry.Rect commandScrollTrack(){return commandPopup.scrollTrack();}
    com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3ScrollGeometry.Rect commandScrollThumb(){return commandPopup.scrollThumb();}
    boolean commandScrollDragging(){return commandPopup.dragging();}
    int commandPageRows(){return commandPopup.pageRows();}
    int commandPixelOffset(){return commandPopup.pixelOffset();}
    int commandScrollPosition(){return commandPopup.scrollPosition();}
    int commandScrollMaximum(){return commandPopup.scrollMaximum();}
    private void refreshSearch(){Jx3ChatPane.setSearchVisible(searching);search.setVisible(searching);clearSearch.visible=searching;}
    @Override public void removed(){commandPopup.clear();Jx3ChatPane.setSearchVisible(false);super.removed();}
    @Override public void tick(){if(!Jx3ChatPane.ready()){minecraft.setScreen(new ChatScreen(input.getValue()));return;}syncGeometry();super.tick();if(search!=null)search.tick();}
    @Override public void resize(Minecraft mc,int width,int height){commandPopup.clear();int cursor=input.getCursorPosition(),selection=((com.ultimate_kevin.mirror_moon_engine.mixin.EditBoxSelectionAccessor)input).mirrorMoon$highlightPos();super.resize(mc,width,height);input.setCursorPosition(cursor);input.setHighlightPos(selection);if(search!=null){refreshSearch();if(searching)setFocused(search);}}
    @Override public boolean keyPressed(int key,int scan,int modifiers) {
        if(popup!=null){if(key==GLFW.GLFW_KEY_ESCAPE)closePopup();return true;}
        if(searching&&search.isFocused()){
            if(key==GLFW.GLFW_KEY_ESCAPE){toggleSearch();return true;}
            if(key==GLFW.GLFW_KEY_ENTER||key==GLFW.GLFW_KEY_KP_ENTER)return true;
            return search.keyPressed(key,scan,modifiers);
        }
        if(key==GLFW.GLFW_KEY_PAGE_UP||key==GLFW.GLFW_KEY_PAGE_DOWN){Jx3ChatPane.page(key==GLFW.GLFW_KEY_PAGE_UP);return true;}
        boolean handled=super.keyPressed(key,scan,modifiers);
        if(handled&&input.isFocused()&&(key==GLFW.GLFW_KEY_UP||key==GLFW.GLFW_KEY_DOWN))commandPopup.revealSelection();
        return handled;
    }
    @Override public boolean mouseClicked(double x,double y,int button) {
        if(!Jx3ChatPane.ready())return false;
        syncGeometry();
        double localX=viewport.local(x),localY=viewport.local(y);
        if(Jx3Tooltip.press(this,localX,localY,button))return true;
        if(popup!=null){
            if(popup.pressScroll(localX,localY,button))return true;
            int row=popup.itemAt(localX,localY);
            if(button==0&&row>=0){var action=popupActions.get(row);if(!popupChecks)closePopup();action.run();}
            else closePopup();
            return true;
        }
        if(input.isFocused()&&commandPopup.click(suggestions(),input,frame(),width,height,localX,localY,button))return true;
        for(var widget:java.util.List.of(search,clearSearch,channelButton,sendButton,input)){
            var frame=widgetFrame(widget);
            if(widget.mouseClicked(localX(frame,x),localY(frame,y),button)){
                if(widget instanceof EditBox edit){focusEdit(edit);setDragging(button==0);}return true;
            }
        }
        if(Jx3ChatPane.click(x,y,button))return true;
        var style=Jx3ChatPane.styleAt(x,y);
        return button==0&&style!=null&&handleComponentClicked(style);
    }
    @Override public boolean charTyped(char value,int modifiers){return popup!=null||super.charTyped(value,modifiers);}
    @Override public boolean mouseScrolled(double x,double y,double amount){if(!Jx3ChatPane.ready())return false;if(Jx3Tooltip.scroll(this,viewport.local(x),viewport.local(y),amount))return true;if(popup!=null){popup.scroll(viewport.local(x),viewport.local(y),amount);return true;}return input.isFocused()&&commandPopup.scroll(suggestions(),input,frame(),width,height,viewport.local(x),viewport.local(y),amount)||Jx3ChatPane.scroll(x,y,amount);}
    @Override public boolean mouseDragged(double x,double y,int button,double dx,double dy){
        if(Jx3Tooltip.drag(this,button))return true;
        if(popup!=null){popup.drag(viewport.local(x),viewport.local(y),button);return true;}
        if(commandPopup.drag(suggestions(),input,frame(),width,height,viewport.local(x),viewport.local(y),button))return true;
        if(!Jx3ChatPane.ready())return false;if(Jx3ChatPane.drag(x,y,button))return true;
        var frame=getFocused()==search?chat():frame();
        return super.mouseDragged(localX(frame,x),localY(frame,y),button,viewport.local(dx)/frame.scale(),viewport.local(dy)/frame.scale());
    }
    @Override public boolean mouseReleased(double x,double y,int button){
        if(Jx3Tooltip.release(this,button)||commandPopup.release(button)||popup!=null&&popup.release(button))return true;Jx3ChatPane.release();var frame=getFocused()==search?chat():frame();
        return super.mouseReleased(localX(frame,x),localY(frame,y),button);
    }
    public double screenCoordinate(double coordinate) { return viewport.screen(coordinate); }
    @Override public void render(GuiGraphics output,int mouseX,int mouseY,float dt) {
        if(!Jx3ChatPane.ready())return;
        var graphics=Jx3GuiGraphics.canvas(output,viewport);
        try { renderCanvas(graphics,(int)viewport.local(mouseX),(int)viewport.local(mouseY),mouseX,mouseY,dt); }
        finally { graphics.flush(); }
    }
    private void renderCanvas(GuiGraphics g,int mx,int my,int screenX,int screenY,float dt) {
        if(!Jx3ChatPane.ready())return;
        syncGeometry();
        var pane=chat();g.pose().pushPose();g.pose().translate(pane.x(),pane.y(),0);g.pose().scale(pane.scale(),pane.scale(),1);
        Jx3ChatPane.render(g,false);if(searching){
            Jx3ChatPane.image(g,"chat","Image_SearchBg","normal");Jx3ChatPane.image(g,"chat","Image_SearchAreaBg","normal");
            search.render(g,(int)((mx-pane.x())/pane.scale()),(int)((my-pane.y())/pane.scale()),dt);
            clearSearch.render(g,(int)((mx-pane.x())/pane.scale()),(int)((my-pane.y())/pane.scale()),dt);
        }g.pose().popPose();
        var f=frame();g.pose().pushPose();g.pose().translate(f.x(),f.y(),0);g.pose().scale(f.scale(),f.scale(),1);
        Jx3ChatPane.image(g,"chat_input","Image_BgC","normal");
        int inputX=(int)((mx-f.x())/f.scale()),inputY=(int)((my-f.y())/f.scale());
        input.render(g,inputX,inputY,dt);channelButton.render(g,inputX,inputY,dt);sendButton.render(g,inputX,inputY,dt);
        g.pose().popPose();
        if(input.isFocused())commandPopup.render(g,suggestions(),input,f,width,height,mx,my);else commandPopup.clear();
        var style=Jx3ChatPane.styleAt(screenX,screenY);if(style!=null&&style.getHoverEvent()!=null)g.renderComponentHoverEffect(font,style,mx,my);
        if(popup!=null)popup.render(g,mx,my);
    }
}
