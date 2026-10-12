package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.mixin.ChatScreenAccessor;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.HudLayout;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.CommandSuggestions;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/** Original ChatPanel/EditBox artwork. Native chat signing, commands and history remain authoritative. */
public final class Jx3ChatScreen extends ChatScreen {
    private EditBox search;
    private Jx3OriginalButton channelButton, sendButton, clearSearch;
    private boolean searching;
    private HudLayout.Rect previousPane,previousInput;

    public Jx3ChatScreen(String initial) { super(initial); }
    private CommandSuggestions suggestions() { return ((ChatScreenAccessor)(Object)this).mirrorMoon$getSuggestions(); }
    public EditBox messageInput() { return input; }
    public EditBox searchInput() { return search; }
    public Jx3OriginalButton sendButton() { return sendButton; }
    public Jx3OriginalButton channelButton() { return channelButton; }

    private HudLayout.Rect frame() { return Jx3ChatPane.inputRectangle(HudSettings.get(), width, height); }
    private HudLayout.Rect chat() { return Jx3Hud.rectangle(HudSettings.get(), HudLayout.Part.CHAT, width, height); }
    private int[] at(HudLayout.Rect frame,String layout,String section) {
        var r=Jx3ChatPane.box(layout,section);
        return new int[]{frame.x()+Math.round(r.x()*frame.scale()), frame.y()+Math.round(r.y()*frame.scale()),
                Math.max(1,Math.round(r.width()*frame.scale())),Math.max(1,Math.round(r.height()*frame.scale()))};
    }

    @Override protected void init() {
        if(!Jx3ChatPane.ready()){super.init();return;}
        Jx3ChatPane.setSearchVisible(searching);
        font=Jx3UiSkin.backpackFont(minecraft.font);
        super.init(); // Initializes the real sent-message history before replacing its input geometry.
        String value=input.getValue(); removeWidget(input);
        int[] r=at(frame(),"chat_input","Edit_Input");
        input=new EditBox(font,r[0],r[1],r[2],Math.max(font.lineHeight,r[3]),Component.literal("聊天内容"));
        input.setMaxLength(Jx3UiSkin.layout("chat_input").number("Edit_Input","MaxLen",128));
        input.setBordered(false);input.setCanLoseFocus(true);input.setTextColor(0xFFFFFF);input.setValue(value);
        addWidget(input);
        ((ChatScreenAccessor)(Object)this).mirrorMoon$setSuggestions(new CommandSuggestions(minecraft,this,input,font,false,false,1,10,true,0xD0000000));
        input.setResponder(text->{suggestions().setAllowSuggestions(true);suggestions().updateCommandInfo();refreshChannel();});
        suggestions().updateCommandInfo();
        r=at(frame(),"chat_input","Btn_Channel");
        channelButton=addWidget(new Jx3OriginalButton(r[0],r[1],r[2],r[3],"chat_input/btn_channel","世界",this::toggleSendChannel));
        r=at(frame(),"chat_input","Btn_Enter");
        sendButton=addWidget(new Jx3OriginalButton(r[0],r[1],r[2],r[3],"chat_input/btn_enter","",this::submit));
        r=at(chat(),"chat","Edit_Search");
        search=addWidget(new EditBox(font,r[0],r[1],r[2],Math.max(font.lineHeight,r[3]),Component.literal("搜索聊天记录")));
        search.setBordered(false);search.setMaxLength(128);search.setValue(Jx3ChatPane.query());search.setResponder(Jx3ChatPane::setQuery);
        r=at(chat(),"chat","Btn_ClearSearch");
        clearSearch=addWidget(new Jx3OriginalButton(r[0],r[1],r[2],r[3],"chat/btn_clearsearch","",()->search.setValue("")));
        refreshSearch();refreshChannel();setInitialFocus(searching?search:input);
        previousPane=chat();previousInput=frame();
    }

    private void place(net.minecraft.client.gui.components.AbstractWidget widget,HudLayout.Rect bounds,String layout,String section) {
        int[] r=at(bounds,layout,section);widget.setX(r[0]);widget.setY(r[1]);widget.setWidth(r[2]);
        widget.setHeight(widget instanceof EditBox?Math.max(font.lineHeight,r[3]):r[3]);
    }
    /** Moving/resizing the original frames updates the existing edits, preserving draft/caret/history. */
    private void syncGeometry() {
        if(input==null||search==null||!Jx3ChatPane.ready())return;
        var pane=chat();var bounds=frame();
        if(pane.equals(previousPane)&&bounds.equals(previousInput))return;
        place(input,bounds,"chat_input","Edit_Input");place(channelButton,bounds,"chat_input","Btn_Channel");
        place(sendButton,bounds,"chat_input","Btn_Enter");place(search,pane,"chat","Edit_Search");
        place(clearSearch,pane,"chat","Btn_ClearSearch");
        previousPane=pane;previousInput=bounds;suggestions().updateCommandInfo();
    }

    private void refreshChannel() {
        if(channelButton!=null)channelButton.setMessage(Component.literal(input.getValue().startsWith("/teammsg ")?"队伍":"世界"));
    }
    /** Only channels that the current server implements can send. The original full popup remains pending. */
    public void toggleSendChannel() {
        String value=input.getValue();
        if(value.startsWith("/teammsg "))input.setValue(value.substring(9));
        else if(!value.startsWith("/"))input.setValue("/teammsg "+value);
        setFocused(input);input.setFocused(true);refreshChannel();
    }
    public void submit() {
        if(handleChatInput(input.getValue(),true))minecraft.setScreen(null);
    }
    public void toggleSearch() {searching=!searching;refreshSearch();setFocused(searching?search:input);}
    private void refreshSearch(){Jx3ChatPane.setSearchVisible(searching);search.setVisible(searching);clearSearch.visible=searching;}
    @Override public void removed(){Jx3ChatPane.setSearchVisible(false);super.removed();}
    @Override public void tick(){if(!Jx3ChatPane.ready()){minecraft.setScreen(new ChatScreen(input.getValue()));return;}syncGeometry();super.tick();if(search!=null)search.tick();}
    @Override public void resize(Minecraft mc,int width,int height){super.resize(mc,width,height);if(search!=null){refreshSearch();if(searching)setFocused(search);}}
    @Override public boolean keyPressed(int key,int scan,int modifiers) {
        if(searching&&search.isFocused()){
            if(key==GLFW.GLFW_KEY_ESCAPE){toggleSearch();return true;}
            if(key==GLFW.GLFW_KEY_ENTER||key==GLFW.GLFW_KEY_KP_ENTER)return true;
            return search.keyPressed(key,scan,modifiers);
        }
        if(key==GLFW.GLFW_KEY_PAGE_UP||key==GLFW.GLFW_KEY_PAGE_DOWN){Jx3ChatPane.page(key==GLFW.GLFW_KEY_PAGE_UP);return true;}
        return super.keyPressed(key,scan,modifiers);
    }
    @Override public boolean mouseClicked(double x,double y,int button) {
        if(!Jx3ChatPane.ready())return false;
        syncGeometry();
        if(suggestions().mouseClicked(x,y,button))return true;
        for(var widget:java.util.List.of(search,clearSearch,channelButton,sendButton,input))if(widget.mouseClicked(x,y,button)){
            if(widget instanceof EditBox){setFocused(widget);setDragging(button==0);}return true;
        }
        if(Jx3ChatPane.click(x,y,button))return true;
        var style=Jx3ChatPane.styleAt(x,y);
        return button==0&&style!=null&&handleComponentClicked(style);
    }
    @Override public boolean mouseScrolled(double x,double y,double amount){return Jx3ChatPane.ready()&&(suggestions().mouseScrolled(amount)||Jx3ChatPane.scroll(x,y,amount));}
    @Override public boolean mouseDragged(double x,double y,int button,double dx,double dy){return Jx3ChatPane.ready()&&(Jx3ChatPane.drag(x,y,button)||super.mouseDragged(x,y,button,dx,dy));}
    @Override public boolean mouseReleased(double x,double y,int button){Jx3ChatPane.release();return super.mouseReleased(x,y,button);}
    @Override public void render(GuiGraphics g,int mx,int my,float dt) {
        if(!Jx3ChatPane.ready())return;
        syncGeometry();
        var pane=chat();g.pose().pushPose();g.pose().translate(pane.x(),pane.y(),0);g.pose().scale(pane.scale(),pane.scale(),1);
        Jx3ChatPane.render(g,false);if(searching){Jx3ChatPane.image(g,"chat","Image_SearchBg","normal");Jx3ChatPane.image(g,"chat","Image_SearchAreaBg","normal");}g.pose().popPose();
        var f=frame();g.pose().pushPose();g.pose().translate(f.x(),f.y(),0);g.pose().scale(f.scale(),f.scale(),1);
        Jx3ChatPane.image(g,"chat_input","Image_BgC","normal");g.pose().popPose();
        input.render(g,mx,my,dt);channelButton.render(g,mx,my,dt);sendButton.render(g,mx,my,dt);
        if(searching){search.render(g,mx,my,dt);clearSearch.render(g,mx,my,dt);}
        suggestions().render(g,mx,my);
        var style=Jx3ChatPane.styleAt(mx,my);if(style!=null&&style.getHoverEvent()!=null)g.renderComponentHoverEffect(font,style,mx,my);
    }
}
