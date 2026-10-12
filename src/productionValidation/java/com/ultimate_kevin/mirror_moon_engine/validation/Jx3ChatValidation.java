package com.ultimate_kevin.mirror_moon_engine.validation;

import com.ultimate_kevin.mirror_moon_engine.rpg.client.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.HudLayout;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillCodec;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.network.chat.*;
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.lwjgl.glfw.GLFW;
import java.nio.file.*;
import java.util.function.Consumer;

/** Runs only in the disposable installation; observes actual server packets and canonical client chat. */
public final class Jx3ChatValidation {
    private static final String PUBLIC="中文发送验收七〇一",TEAM="队伍发送验收七〇二",REMOVED="删除后不可重新显示七〇三";
    private static volatile String received="";
    private static MessageSignature signature;
    private static boolean restartChecked;
    private static void defaultGeometry() {
        if(!Boolean.getBoolean("mirrorMoon.jx3LayoutDefaults"))return;
        var mc=Minecraft.getInstance();var layout=HudSettings.get();var source=Jx3UiSkin.runtimeDefault("chat");
        check(source!=null&&source.width==376&&source.height==140&&source.x==5&&source.y==-150,"Original runtime defaults were not read from the preserved Lua");
        check(source.background!=null&&source.background[3]==140,"Original runtime background alpha was lost");
        int w=mc.getWindow().getGuiScaledWidth(),h=mc.getWindow().getGuiScaledHeight();
        var chat=Jx3Hud.rectangle(layout,HudLayout.Part.CHAT,w,h);var input=Jx3ChatPane.inputRectangle(layout,w,h);
        check(chat.width()==188&&chat.height()==83&&chat.x()==3&&chat.y()==h-83-75,"Default chat root does not use its original bottom-left anchor: "+chat);
        check(input.width()==chat.width()&&input.x()==chat.x()+2&&input.y()==chat.y()+chat.height()+1,"Original EditBox.AdjustPos relationship was not applied: "+input);
        var player=Jx3Hud.rectangle(layout,HudLayout.Part.PLAYER,w,h);
        check(chat.y()>player.y()+player.height(),"Default chat overlaps the original player frame");
    }
    public static void restoreCustomChatForRestart() throws Exception {
        if(!Boolean.getBoolean("mirrorMoon.jx3LayoutDefaults"))return;
        HudSettings.get().parts.get(HudLayout.Part.CHAT).originalAnchor=false;
        check(HudSettings.save(),"Custom original-anchor override could not save at shutdown");
    }
    private static void check(boolean condition,String message){if(!condition)throw new IllegalStateException(message);}
    private static Path bookmark(){return Minecraft.getInstance().gameDirectory.toPath().toAbsolutePath().normalize().getParent().resolve("build/jx3-chat-restart.json");}
    private static Jx3ChatScreen screen(){check(Minecraft.getInstance().screen instanceof Jx3ChatScreen,"Original chat screen was not installed");return (Jx3ChatScreen)Minecraft.getInstance().screen;}
    private static boolean contains(String text,String channel){return RpgChat.nativeMessages().stream().anyMatch(e->e.message().content().getString().contains(text)&&(channel==null||e.channel().equals(channel)));}
    private static void click(net.minecraft.client.gui.components.AbstractWidget button){check(screen().mouseClicked(button.getX()+button.getWidth()/2.0,button.getY()+button.getHeight()/2.0,0),"Original button did not consume its actual mouse coordinate");screenIfOpenRelease();}
    private static void screenIfOpenRelease(){if(Minecraft.getInstance().screen instanceof Jx3ChatScreen s)s.mouseReleased(0,0,0);}
    private static void type(String text){for(char c:text.toCharArray())check(screen().charTyped(c,0),"Native Chinese charTyped input rejected "+c);}
    private static void contained(){var mc=Minecraft.getInstance();int w=mc.getWindow().getGuiScaledWidth(),h=mc.getWindow().getGuiScaledHeight();
        var pane=Jx3Hud.rectangle(HudSettings.get(),HudLayout.Part.CHAT,w,h);var input=Jx3ChatPane.inputRectangle(HudSettings.get(),w,h);
        for(var r:java.util.List.of(pane,input))check(r.x()>=0&&r.y()>=0&&r.x()+r.width()<=w&&r.y()+r.height()<=h,"Original chat geometry outside resized window");
        for(var widget:java.util.List.of(screen().messageInput(),screen().sendButton(),screen().channelButton()))
            check(widget.getX()>=0&&widget.getY()>=0&&widget.getX()+widget.getWidth()<=w&&widget.getY()+widget.getHeight()<=h,"Native original input/button outside resized window");
        String[] names={"Edit_Input","Btn_Enter","Btn_Channel"};
        var widgets=java.util.List.of(screen().messageInput(),screen().sendButton(),screen().channelButton());
        for(int i=0;i<names.length;i++) {
            var source=Jx3ChatPane.box("chat_input",names[i]);var widget=widgets.get(i);
            check(widget.getX()==input.x()+Math.round(source.x()*input.scale())
                    &&widget.getY()==input.y()+Math.round(source.y()*input.scale())
                    &&widget.getWidth()==Math.max(1,Math.round(source.width()*input.scale())),
                    "Native widget coordinates lagged behind actual original drawing: "+names[i]);
        }
    }
    @SubscribeEvent public static void serverChat(ServerChatEvent event){if(Boolean.getBoolean("mirrorMoon.jx3Chat")&&event.getUsername().equals("Jx3ReleaseTest"))received=event.getRawText();}
    public static void verifyRestart() throws Exception {
        if(restartChecked||!Boolean.getBoolean("mirrorMoon.jx3Chat"))return;restartChecked=true;
        if(!Files.isRegularFile(bookmark()))return;
        var saved=com.google.gson.JsonParser.parseString(Files.readString(bookmark())).getAsJsonObject();var current=HudSettings.get();var p=current.parts.get(HudLayout.Part.CHAT);
        check(current.chatChannel.equals(saved.get("channel").getAsString())&&Math.abs(p.x-saved.get("x").getAsDouble())<.000001
                &&Math.abs(p.y-saved.get("y").getAsDouble())<.000001&&Math.abs(p.scale-saved.get("scale").getAsDouble())<.000001,
                "Full application restart lost chat filter/position/scale");
        if(saved.has("originalAnchor"))check(p.originalAnchor==saved.get("originalAnchor").getAsBoolean(),"Full restart overwrote the user's custom chat anchor flag");
        com.mojang.logging.LogUtils.getLogger().info("Installed JX3 chat full application restart filter/position/scale PASS before fixture reset");
    }
    public static boolean tick(int tick,Consumer<String> shot) throws Exception {
        var mc=Minecraft.getInstance();
        if(tick==1660){
            mc.setScreen(null);mc.options.guiScale().set(3);mc.resizeDisplay();RpgChat.clear();mc.gui.getChat().clearMessages(true);RpgChat.choose("全部");
            if(Boolean.getBoolean("mirrorMoon.jx3LayoutDefaults")) {
                for(var part:java.util.List.of(HudLayout.Part.CHAT,HudLayout.Part.PLAYER,HudLayout.Part.TARGET))HudSettings.get().parts.get(part).originalAnchor=true;
            }
            mc.setScreen(new ChatScreen("原入口初始输入"));check(screen().messageInput().getValue().equals("原入口初始输入"),"Native T/slash chat screen replacement lost initial text");
            var uuid=mc.player.getUUID();mc.getSingleplayerServer().execute(()->{var p=mc.getSingleplayerServer().getPlayerList().getPlayer(uuid);
                if(p.getTeam()==null){var board=p.getScoreboard();var team=board.getPlayerTeam("jx3_chat_stage07");if(team==null)team=board.addPlayerTeam("jx3_chat_stage07");board.addPlayerToTeam(p.getScoreboardName(),team);}
                for(int i=0;i<40;i++)p.sendSystemMessage(Component.literal("服务器真实通知 "+i+" · 搜索词星河"));
            });
        }
        if(tick==1680){
            check(contains("服务器真实通知 39","系统"),"Actual server system message missing or incorrectly categorized");
            screen().messageInput().setValue("");type(PUBLIC);check(screen().messageInput().getValue().equals(PUBLIC),"Native input changed Chinese text");contained();defaultGeometry();shot.accept("jx3-original-chat-chinese-input.png");
        }
        if(tick==1690)click(screen().sendButton());
        if(tick==1710){
            check(PUBLIC.equals(received),"Send button did not deliver actual chat packet to server: "+received);
            check(contains(PUBLIC,"世界"),"Public server-confirmed chat did not return in original panel/categories: "+RpgChat.nativeMessages());
            mc.setScreen(new ChatScreen(""));click(screen().channelButton());type(TEAM);check(screen().messageInput().getValue().equals("/teammsg "+TEAM),"Team channel button did not target the actual team command");
        }
        if(tick==1720)click(screen().sendButton());
        if(tick==1740){
            check(contains(TEAM,"队伍"),"Actual team command message not received/categorized: "+RpgChat.nativeMessages());
            RpgChat.choose("全部");mc.setScreen(new ChatScreen(""));screen().toggleSearch();type("星河");check(Jx3ChatPane.query().equals("星河"),"Original search edit did not update real history filter");
            shot.accept("jx3-original-chat-search.png");
            signature=new MessageSignature(new byte[256]);mc.gui.getChat().addMessage(Component.literal(REMOVED),signature,null);
        }
        if(tick==1760){
            screen().searchInput().setValue("");screen().toggleSearch();
            var chat=Jx3Hud.rectangle(HudSettings.get(),HudLayout.Part.CHAT,screen().width,screen().height);var area=Jx3ChatPane.box("chat","Handle_Message");
            check(screen().mouseScrolled(chat.x()+(area.x()+2)*chat.scale(),chat.y()+(area.y()+2)*chat.scale(),1)&&Jx3ChatPane.scrollPosition()>0,"Original history did not scroll");
            int before=Jx3ChatPane.scrollPosition();screen().keyPressed(GLFW.GLFW_KEY_PAGE_UP,0,0);check(Jx3ChatPane.scrollPosition()>before,"Original page-up did not scroll older actual messages");shot.accept("jx3-original-chat-scrolled.png");
        }
        if(tick==1750){check(Jx3ChatPane.matchedMessageCount()==40,"Search did not filter exactly the 40 real server notifications");screen().searchInput().setValue("没有这一条真实消息");}
        if(tick==1755)check(Jx3ChatPane.matchedMessageCount()==0,"Search left unrelated messages in the original panel");
        if(tick==1780){
            Jx3ChatPane.resetScroll();mc.gui.getChat().addMessage(Component.literal("点击玩家").withStyle(s->s.withClickEvent(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND,"/msg Jx3ReleaseTest ")).withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT,Component.literal("真实文字链接")))));
        }
        if(tick==1800){
            var chat=Jx3Hud.rectangle(HudSettings.get(),HudLayout.Part.CHAT,screen().width,screen().height);var area=Jx3ChatPane.box("chat","Handle_Message");var font=Jx3UiSkin.backpackFont(mc.font);
            double x=chat.x()+(area.x()+2)*chat.scale(),y=chat.y()+(area.y()+area.height()-font.lineHeight/2.0)*chat.scale();
            var style=Jx3ChatPane.styleAt(x,y);check(style!=null&&style.getClickEvent()!=null,"Original resized history lost click style or hit position");
            check(screen().mouseClicked(x,y,0)&&screen().messageInput().getValue().equals("/msg Jx3ReleaseTest "),"Real chat link did not enter native command");
            mc.gui.getChat().deleteMessage(signature);
        }
        if(tick==1840){check(!contains(REMOVED,null),"Deleted native message was resurrected from a stale custom copy");screen().messageInput().setValue("缩放时保留的输入");GLFW.glfwSetWindowSize(mc.getWindow().getWindow(),960,600);mc.options.guiScale().set(4);mc.resizeDisplay();}
        if(tick==1860){contained();defaultGeometry();check(screen().messageInput().getValue().equals("缩放时保留的输入"),"Resize lost typed chat");shot.accept("jx3-original-chat-960x600-scale4.png");}
        if(tick==1880){GLFW.glfwSetWindowSize(mc.getWindow().getWindow(),1260,720);mc.options.guiScale().set(3);mc.resizeDisplay();}
        if(tick==1900){
            contained();screen().messageInput().setValue("");screen().keyPressed(GLFW.GLFW_KEY_UP,0,0);check(screen().messageInput().getValue().equals("/teammsg "+TEAM),"Native real sent-message history was lost");
            RpgChat.choose("队伍");RpgHud.move(HudSettings.get(),HudLayout.Part.CHAT,12,17,screen().width,screen().height);check(HudSettings.save(),"Chat layout did not save");
            var saved=SkillCodec.GSON.fromJson(Files.readString(WorkshopFiles.ROOT.resolve("hud-layout.json")),HudLayout.class);var placement=HudSettings.get().parts.get(HudLayout.Part.CHAT);
            check(saved.chatChannel.equals("队伍")&&saved.parts.get(HudLayout.Part.CHAT).x==placement.x&&saved.parts.get(HudLayout.Part.CHAT).y==placement.y,"Chat saved file lost real filter/drag location");
            check(!saved.parts.get(HudLayout.Part.CHAT).originalAnchor,"Dragging must release the original anchor instead of snapping back");
            var marker=new com.google.gson.JsonObject();marker.addProperty("channel",saved.chatChannel);marker.addProperty("x",placement.x);marker.addProperty("y",placement.y);marker.addProperty("scale",placement.scale);
            marker.addProperty("originalAnchor",placement.originalAnchor);Files.writeString(bookmark(),marker.toString());
            mc.setScreen(new ChatScreen(""));shot.accept("jx3-original-chat-team-filter.png");
        }
        if(tick==1930){
            if(Boolean.getBoolean("mirrorMoon.jx3LayoutDefaults")) {
                HudSettings.get().parts.get(HudLayout.Part.CHAT).originalAnchor=true;
                defaultGeometry();shot.accept("jx3-original-chat-runtime-default.png");
                Files.writeString(mc.gameDirectory.toPath().toAbsolutePath().normalize().getParent().resolve("build/jx3-backpack-client-result.txt"),
                    "\nOriginal runtime layout stage PASS: literal Lua default message376x140/root376x166 and bottom-left5/-150; Resize/UpdateHandleMsg source equations; EditBox width/offset4,1; original background alpha140; native default player/chat separation at both viewports. Custom drag released original anchor and saved separately. Full original game visual comparison remains pending.\n",StandardOpenOption.APPEND);
            }
            Files.writeString(mc.gameDirectory.toPath().toAbsolutePath().normalize().getParent().resolve("build/jx3-backpack-client-result.txt"),
                "\nOriginal chat stage PASS: original ChatPanel_Normal/EditBox INI and UITex art; native chat-entry replacement preserves initial text; Chinese char callbacks; send-button actual ServerChatEvent packet plus returned public message; actual teammsg returned category; real server system history/search; scroll/page-up; native styled message link click coordinates; native message deletion preserved; 960x600 GUI-scale4 and 1260x720 GUI-scale3, retained input; native sent-message history; filter/position save. Physical Windows IME, two TCP clients, full original channel popup/emotes/voice/links/report actions and pixel comparison remain pending. Full application chat restart needs the separately logged restart check.\n",StandardOpenOption.APPEND);
            return true;
        }
        if(tick==1910&&Boolean.getBoolean("mirrorMoon.jx3LayoutDefaults")) {
            screen().messageInput().setValue("/teammsg 位置变化时保留草稿");
            HudSettings.get().parts.get(HudLayout.Part.CHAT).originalAnchor=true;
        }
        if(tick==1915&&Boolean.getBoolean("mirrorMoon.jx3LayoutDefaults")) {
            contained();defaultGeometry();check(screen().messageInput().getValue().equals("/teammsg 位置变化时保留草稿"),"Changing the original anchor lost the draft");
            shot.accept("jx3-original-chat-anchor-draft.png");
        }
        if(tick==1920&&Boolean.getBoolean("mirrorMoon.jx3LayoutDefaults"))click(screen().sendButton());
        if(tick==1925&&Boolean.getBoolean("mirrorMoon.jx3LayoutDefaults"))check(contains("位置变化时保留草稿","队伍"),"Relocated send button did not send the real team message");
        return false;
    }
}
