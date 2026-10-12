package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.HudLayout;
import net.minecraftforge.client.event.ClientChatReceivedEvent;
import java.util.*;
import static com.ultimate_kevin.mirror_moon_engine.rpg.client.WorkshopTheme.*;

/** A bounded view of real signed chat and server-confirmed combat outcomes. */
public final class RpgChat {
    private record Message(net.minecraft.network.chat.Component text,String channel,long time){}
    private static final Deque<Message> history=new ArrayDeque<>();
    private static final String[] CHANNELS={"全部","世界","队伍","战斗","系统"};
    private static String channel="全部";
    public record NativeMessage(net.minecraft.client.GuiMessage message,String channel) {}
    private record Pending(String text,String channel,long time,int guiTick) {}
    private static final Deque<Pending> pending=new ArrayDeque<>();
    private static final Map<net.minecraft.client.GuiMessage,String> categories=new IdentityHashMap<>();
    private RpgChat(){}
    public static void receive(ClientChatReceivedEvent event){
        var mc=Minecraft.getInstance();if(mc.level==null)return;
        String type=event.getBoundChatType()==null?"":Optional.ofNullable(mc.level.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.CHAT_TYPE).getKey(event.getBoundChatType().chatType())).map(k->k.getPath()).orElse("");
        String category=event.isSystem()?"系统":type.contains("team")?"队伍":"世界";
        add(event.getMessage().copy(),category);
        // ForgeHooksClient supplies the already-decorated displayed component.
        remember(event.getMessage().getString(),category);
    }
    public static void add(String text,String category){
        var component=net.minecraft.network.chat.Component.literal(text);add(component,category);
        if(Jx3ChatPane.ready()){var decorated=net.minecraft.network.chat.Component.literal("["+category+"] ").append(component);
            remember(decorated.getString(),category);Minecraft.getInstance().gui.getChat().addMessage(decorated);}
    }
    private static void remember(String text,String category){pending.addLast(new Pending(text,category,System.currentTimeMillis(),Minecraft.getInstance().gui.getGuiTicks()));while(pending.size()>128)pending.removeFirst();}
    /** Native components and deletion markers are read afresh, never rendered from stale copies. */
    public static List<NativeMessage> nativeMessages(){
        var originals=((com.ultimate_kevin.mirror_moon_engine.mixin.ChatComponentAccessor)Minecraft.getInstance().gui.getChat()).mirrorMoon$getMessages();
        var current=Collections.newSetFromMap(new IdentityHashMap<net.minecraft.client.GuiMessage,Boolean>());current.addAll(originals);
        categories.keySet().removeIf(message->!current.contains(message));
        pending.removeIf(value->System.currentTimeMillis()-value.time>2000);
        var result=new ArrayList<NativeMessage>();
        // Classify oldest first, matching arrival order even when messages have equal text.
        for(int i=originals.size()-1;i>=0;i--){var message=originals.get(i);
            if(categories.containsKey(message))continue;String category="系统";
            for(var iterator=pending.iterator();iterator.hasNext();){var value=iterator.next();if(message.addedTime()==value.guiTick&&message.content().getString().equals(value.text)){category=value.channel;iterator.remove();break;}}
            categories.put(message,category);
        }
        for(var message:originals)result.add(new NativeMessage(message,categories.get(message)));
        return result;
    }
    public static List<String> channels(){return List.of(CHANNELS);}
    public static String selected(){return HudSettings.get().chatChannel;}
    public static void choose(String value){if(!channels().contains(value))throw new IllegalArgumentException("聊天频道无效");channel=value;HudSettings.get().chatChannel=value;HudSettings.save();Jx3ChatPane.resetScroll();}
    private static void add(net.minecraft.network.chat.Component text,String category){history.addFirst(new Message(text,category,System.currentTimeMillis()));while(history.size()>128)history.removeLast();}
    public static void clear(){history.clear();pending.clear();categories.clear();Jx3ChatPane.clear();}
    public static void render(GuiGraphics g,boolean edit){boolean open=Minecraft.getInstance().screen instanceof ChatScreen;g.fillGradient(0,0,250,98,open?0xEB0B161E:0x8B0B161E,0x50111D24);frame(g,0,0,250,98,0x60405460);
        for(int i=0;i<CHANNELS.length;i++){int x=4+i*48;boolean chosen=channel.equals(CHANNELS[i]);if(chosen)g.fill(x,3,x+45,16,0x70577662);text(g,CHANNELS[i],x+9,6,chosen?GOLD:MUTED);}
        int y=80,count=0;for(var m:history){if(!channel.equals("全部")&&!channel.equals(m.channel)||!open&&System.currentTimeMillis()-m.time>45000)continue;
            var lines=UiFonts.get().split(net.minecraft.network.chat.Component.literal("["+m.channel+"] ").append(m.text),239);for(int i=lines.size()-1;i>=0&&count<5;i--){g.drawString(UiFonts.get(),lines.get(i),6,y, m.channel.equals("战斗")?JADE:TEXT,false);y-=12;count++;}if(count>=5)break;}
        if(count==0)text(g,edit?"频道消息 / 战斗反馈":"T 发言 · 点击频道切换",8,39,MUTED);
    }
    public static boolean click(Minecraft mc,double mx,double my){var layout=HudSettings.get();if(!layout.parts.get(HudLayout.Part.CHAT).visible)return false;var r=layout.rect(HudLayout.Part.CHAT,mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight());double x=(mx-r.x())/r.scale(),y=(my-r.y())/r.scale();if(x<0||x>250||y<0||y>98)return false;if(y<=18)select(x);else mc.setScreen(new ChatScreen(channel.equals("队伍")?"/teammsg ":""));return true;}
    public static void select(double x){int index=(int)((x-4)/48);if(index>=0&&index<CHANNELS.length)channel=CHANNELS[index];}
    /** The full native history retains signed-message actions, links, scrolling and command completion. */
    public static void attach(ChatScreen screen,net.minecraftforge.client.event.ScreenEvent.Init.Post event){int y=8,x=Math.max(8,screen.width-254);for(int i=0;i<CHANNELS.length;i++){String name=CHANNELS[i];event.addListener(button(x+i*48,y,45,14,name,false,()->{channel=name;screen.children().stream().filter(c->c instanceof net.minecraft.client.gui.components.EditBox).map(c->(net.minecraft.client.gui.components.EditBox)c).findFirst().ifPresent(input->{String value=input.getValue();if(name.equals("队伍")&&!value.startsWith("/"))input.setValue("/teammsg "+value);else if(!name.equals("队伍")&&value.startsWith("/teammsg "))input.setValue(value.substring(9));screen.setFocused(input);input.setFocused(true);});}));}}
}
