package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.network.chat.Component;
import java.util.Locale;

/** Original MiddleMap window around loaded world terrain; drag to pan and scroll to zoom. */
public final class Jx3MiddleMapScreen extends Jx3ScaledScreen {
    private final Jx3Layout original;
    private final Jx3MapTerrain terrain=new Jx3MapTerrain(false);
    private double centerX,centerZ,span=256,fit=1,left,top,startX,startY,dragCenterX,dragCenterZ;
    private static double pendingX,pendingZ;
    private static long pendingUntil;
    private boolean dragging,moved;
    private Jx3MapFlagEditor editor;
    private Jx3PopupMenu nearFlags;
    public Jx3MiddleMapScreen(){super(Component.literal("地图"));original=Jx3UiSkin.layout("middle_map");if(original==null)throw new IllegalStateException("缺少原地图布局");}
    public static void open(){
        if(Jx3DesktopScreen.available())Jx3DesktopScreen.open(com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgDesktopMenu.MAP);
        else net.minecraft.client.Minecraft.getInstance().setScreen(new Jx3MiddleMapScreen());
    }
    static void openAt(double x,double z){
        var mc=net.minecraft.client.Minecraft.getInstance();
        if(mc.screen instanceof Jx3DesktopScreen<?> desktop){
            desktop.show(com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgDesktopMenu.MAP);
            var map=(Jx3MiddleMapScreen)desktop.window(com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgDesktopMenu.MAP);map.centerX=x;map.centerZ=z;return;
        }
        if(mc.screen instanceof Jx3MiddleMapScreen map){map.centerX=x;map.centerZ=z;return;}
        pendingX=x;pendingZ=z;pendingUntil=System.nanoTime()+5_000_000_000L;open();
    }
    private static int half(int value){return (int)Math.round(value*.5);}
    private Jx3Layout.Rect rect(String name){var r=original.rectangle(name,0,0);return new Jx3Layout.Rect(half(r.x()),half(r.y()),half(r.width()),half(r.height()));}
    @Override protected void initContents(){
        closeEditor();
        font=Jx3UiSkin.font(18);fit=Math.min(1,Math.min((width-16)/(double)half(original.width()),(height-16)/(double)half(original.height())));
        left=(width-half(original.width())*fit)/2;top=(height-half(original.height())*fit)/2;
        if(centerX==0&&centerZ==0){centerX=minecraft.player.getX();centerZ=minecraft.player.getZ();}
        if(pendingUntil>System.nanoTime()){centerX=pendingX;centerZ=pendingZ;}pendingUntil=0;nearFlags=null;
        var close=rect("Btn_Close");addRenderableWidget(new Jx3OriginalButton(close.x(),close.y(),close.width(),close.height(),"middle_map/btn_close","",18,this::onClose));
        addRenderableWidget(new AbstractSliderButton(half(original.width())-125,half(original.height())-22,95,16,
                Component.literal("透明度 "+Math.round(HudSettings.get().mapOpacity/2.55)+"%"),HudSettings.get().mapOpacity/255d) {
            @Override protected void updateMessage(){setMessage(Component.literal("透明度 "+Math.round(value*100)+"%"));}
            @Override protected void applyValue(){HudSettings.get().mapOpacity=(int)Math.round(value*255);}
            @Override public void onRelease(double x,double y){super.onRelease(x,y);HudSettings.save();}
            @Override public boolean keyPressed(int key,int scan,int modifiers){boolean handled=super.keyPressed(key,scan,modifiers);if(handled)HudSettings.save();return handled;}
            @Override public void renderWidget(GuiGraphics g,int x,int y,float partial){
                // Keep the control readable over the HUD even when the map is fully transparent.
                g.fill(getX()-70,getY()-2,getX()+getWidth()+3,getY()+getHeight()+2,0xE51B393D);
                Jx3UiSkin.draw(g,"target_face/image_ts",getX(),getY()+5,getWidth(),5);
                Jx3UiSkin.drawState(g,"target_face/btn_ts",isHoveredOrFocused()?"hover":"normal",getX()+(int)Math.round(value*(getWidth()-8)),getY()+1,8,12);
                g.drawString(Jx3UiSkin.font(18),getMessage(),getX()-65,getY()+4,0xFFE4DEC9,false);
            }
        });
    }
    @Override public void tick(){terrain.sample(centerX,centerZ,span);if(editor!=null){if(!editor.validContext())closeEditor();else editor.tick();}}
    @Override protected void renderContents(GuiGraphics graphics,int mx,int my,float partial){
        graphics.pose().pushPose();graphics.pose().translate(left,top,0);graphics.pose().scale((float)fit,(float)fit,1);
        // Original PosType=9 flows these two matching halves into each row.
        int w=half(original.number("Image_Mbg2","Width",705)),h=half(original.number("Image_Mbg2","Height",422));
        float opacity=HudSettings.get().mapOpacity/255f;
        graphics.setColor(1,1,1,opacity);
        Jx3UiSkin.draw(graphics,"middle_map/image_mbg2",0,0,w,h);Jx3UiSkin.draw(graphics,"middle_map/image_mbg1",w,0,w,h);
        Jx3UiSkin.draw(graphics,"middle_map/image_mbg1_1",0,h,w,h);Jx3UiSkin.draw(graphics,"middle_map/image_mbg1_0",w,h,w,h);
        var clip=rect("Handle_Border");var map=rect("Image_Map");
        Jx3GuiGraphics.localScissor(graphics,clip.x(),clip.y(),clip.x()+clip.width(),clip.y()+clip.height());
        graphics.setColor(1,1,1,original.number("Image_Map","Alpha",171)/255f*opacity);
        terrain.draw(graphics,map.x(),map.y(),map.width(),map.height());graphics.setColor(1,1,1,1);
        Jx3Minimap.drawMarkers(graphics,terrain.projection(),map.x(),map.y(),map.width(),map.height(),false,editor==null?null:editor.preview());graphics.disableScissor();
        String biome=minecraft.level.getBiome(minecraft.player.blockPosition()).unwrapKey().map(key->Component.translatable("biome."+key.location().getNamespace()+"."+key.location().getPath()).getString()).orElse("地图");
        Jx3OriginalText.draw(graphics,original,"Text_Title",biome+String.format(Locale.ROOT,"  %.0f, %.0f",centerX,centerZ),0,0,0xFFFFFFFF);
        super.renderContents(graphics,(int)((mx-left)/fit),(int)((my-top)/fit),partial);graphics.pose().popPose();
        if(nearFlags!=null)nearFlags.render(graphics,mx,my);
        else if(editor!=null)editor.render(graphics,mx,my,partial);
        else if(clip.contains((mx-left)/fit,(my-top)/fit)){
            var flag=flagAt((mx-left)/fit,(my-top)/fit);String label=flag==null?"":flag.name();
            if(gatherAt((mx-left)/fit,(my-top)/fit))label=gatherName();
            if(!label.isEmpty())graphics.renderTooltip(Jx3UiSkin.font(18),Component.literal(label),mx,my);
        }
    }
    @Override protected boolean clickContents(double x,double y,int button){
        if(nearFlags!=null){var menu=nearFlags;if(!menu.click(x,y,button))nearFlags=null;return true;}
        if(editor!=null){if(editor.click(x,y,button))return true;closeEditor();}
        double canvasX=x,canvasY=y;
        x=(x-left)/fit;y=(y-top)/fit;
        if(super.clickContents(x,y,button))return true;
        var map=rect("Handle_Border");
        if(x>=map.x()&&x<map.x()+map.width()&&y>=map.y()&&y<map.y()+map.height()){
            if(button==1&&terrain.projection()!=null&&Jx3UiSkin.layout("map_flag_editor")!=null){
                var flag=flagAt(x,y);boolean gather=gatherAt(x,y);if(gather&&!Jx3MapFlags.leader())return true;
                var image=rect("Image_Map");var point=terrain.projection().world((x-image.x())/image.width()*128,(y-image.y())/image.height()*128);
                double wx=flag==null?point.x():flag.x(),wz=flag==null?point.z():flag.z();
                if(gather){var mark=gather();wx=mark.point().x;wz=mark.point().z;flag=null;}
                editor=new Jx3MapFlagEditor(this,width,height,canvasX,canvasY,wx,wz,flag,gather,gatherName());return true;
            }
            if(button==0){dragging=true;moved=false;startX=x;startY=y;dragCenterX=centerX;dragCenterZ=centerZ;return true;}
        }
        return false;
    }
    @Override protected boolean dragContents(double x,double y,int button,double dx,double dy){
        if(nearFlags!=null){nearFlags.drag(x,y,button);return true;}
        if(editor!=null&&editor.contains(x,y))return true;
        if(!dragging)return super.dragContents((x-left)/fit,(y-top)/fit,button,dx/fit,dy/fit);
        if(button!=0)return false;
        var map=rect("Image_Map");double deltaX=(x-left)/fit-startX,deltaY=(y-top)/fit-startY;
        moved|=Math.hypot(deltaX,deltaY)>3;
        if(moved){centerX=dragCenterX-deltaX/map.width()*span;centerZ=dragCenterZ-deltaY/map.height()*span;}return true;
    }
    @Override protected boolean releaseContents(double x,double y,int button){
        if(nearFlags!=null){nearFlags.release(button);return true;}
        if(editor!=null)return true;
        if(!dragging)return super.releaseContents((x-left)/fit,(y-top)/fit,button);
        if(button!=0)return false;dragging=false;
        if(!moved&&terrain.projection()!=null&&rect("Handle_Border").contains((x-left)/fit,(y-top)/fit)){
            var choices=new java.util.ArrayList<Jx3PopupMenu.Entry>();double mx=(x-left)/fit,my=(y-top)/fit;
            if(gatherAt(mx,my))choices.add(new Jx3PopupMenu.Entry(gatherName(),true,false,Jx3MapFlags.sprite(-1),false,java.util.List.of(),()->{Jx3MapGuide.track(com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgMapFlags.NEW,true);nearFlags=null;}));
            for(var flag:Jx3MapFlags.current())if(markerAt(mx,my,flag.x(),flag.z(),Jx3MapFlags.sprite(flag.type())))
                choices.add(new Jx3PopupMenu.Entry(flag.name(),true,false,Jx3MapFlags.sprite(flag.type()),false,java.util.List.of(),()->{Jx3MapGuide.track(flag.id(),false);nearFlags=null;}));
            if(choices.size()==1)choices.get(0).action().run();
            else if(!choices.isEmpty())nearFlags=Jx3PopupMenu.rich(choices.stream().map(entry->entry.withStyle(Jx3PopupMenu.MAP_FLAG_STYLE)).toList(),(int)x,(int)y,width,height);
            else{var map=rect("Image_Map");var point=terrain.projection().world((mx-map.x())/map.width()*128,(my-map.y())/map.height()*128);Jx3Minimap.ping(point.x(),point.z());}
        }
        return true;
    }
    @Override protected boolean scrollContents(double x,double y,double delta){
        if(nearFlags!=null){nearFlags.scroll(x,y,delta);return true;}
        if(editor!=null&&editor.contains(x,y))return true;
        var map=rect("Handle_Border");x=(x-left)/fit;y=(y-top)/fit;
        if(x<map.x()||x>=map.x()+map.width()||y<map.y()||y>=map.y()+map.height())return false;
        span=Math.max(64,Math.min(1024,span*Math.pow(2,-delta)));return true;
    }
    @Override public boolean keyPressed(int key,int scan,int modifiers){
        if(nearFlags!=null&&key==org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE){nearFlags=null;return true;}
        if(editor!=null){if(editor.key(key,scan,modifiers))return true;if(Jx3ScreenMovement.typing(this))return false;}
        if(key==org.lwjgl.glfw.GLFW.GLFW_KEY_HOME){centerX=minecraft.player.getX();centerZ=minecraft.player.getZ();return true;}
        if(com.ultimate_kevin.mirror_moon_engine.ClientInit.map.matches(key,scan)){onClose();return true;}return super.keyPressed(key,scan,modifiers);
    }
    @Override public boolean charTyped(char character,int modifiers){return editor!=null?editor.character(character,modifiers):super.charTyped(character,modifiers);}
    @Override public boolean isPauseScreen(){return false;}
    @Override public void removed(){closeEditor();terrain.close();super.removed();}
    Jx3Layout.Rect desktopBounds(){return new Jx3Layout.Rect(viewport.pixel(left),viewport.pixel(top),viewport.pixel(half(original.width())*fit),viewport.pixel(half(original.height())*fit));}
    boolean desktopContains(double x,double y){return nearFlags!=null&&nearFlags.contains(viewport.local(x),viewport.local(y))||editor!=null&&editor.contains(viewport.local(x),viewport.local(y))||desktopBounds().contains(x,y);}
    boolean desktopModal(){return editor!=null&&editor.modal();}
    void closeEditor(){editor=null;setFocused(null);}
    Jx3MapFlagEditor editor(){return editor;}
    private Jx3WorldMarks.Mark gather(){return Jx3WorldMarks.current().stream().filter(mark->mark.index()==11).findFirst().orElse(null);}
    private String gatherName(){var marks=RpgClient.partyState.getAsJsonArray("worldMarks");if(marks!=null)for(var v:marks){var m=v.getAsJsonObject();if(m.get("index").getAsInt()==11)return m.has("name")?m.get("name").getAsString():"集结点";}return "集结点";}
    private boolean markerAt(double x,double y,double wx,double wz,String key){
        if(terrain.projection()==null)return false;var p=terrain.projection().pixel(wx,wz);var r=rect("Image_Map");var sprite=Jx3UiSkin.sprite(key);if(sprite==null)return false;
        double cx=r.x()+p.x()/128*r.width(),cy=r.y()+p.z()/128*r.height();
        return Math.abs(x-cx)<=Math.max(4,sprite.width*.25)&&Math.abs(y-cy)<=Math.max(4,sprite.height*.25);
    }
    private com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgMapFlags.Flag flagAt(double x,double y){
        var flags=Jx3MapFlags.current();for(int i=flags.size()-1;i>=0;i--){var flag=flags.get(i);if(markerAt(x,y,flag.x(),flag.z(),Jx3MapFlags.sprite(flag.type())))return flag;}return null;
    }
    private boolean gatherAt(double x,double y){var mark=gather();return mark!=null&&markerAt(x,y,mark.point().x,mark.point().z,Jx3MapFlags.sprite(-1));}
    double visibleSpan(){return span;}
    Jx3Layout.Rect mapBounds(){var r=rect("Handle_Border");return new Jx3Layout.Rect((int)Math.round(screenCoordinate(left+r.x()*fit)),(int)Math.round(screenCoordinate(top+r.y()*fit)),(int)Math.round(screenCoordinate(r.width()*fit)),(int)Math.round(screenCoordinate(r.height()*fit)));}
    double centerX(){return centerX;}
    Jx3PopupMenu nearFlags(){return nearFlags;}
    Jx3Layout.Rect markerHit(double wx,double wz){var p=terrain.projection().pixel(wx,wz);var r=rect("Image_Map");return new Jx3Layout.Rect((int)Math.round(screenCoordinate(left+(r.x()+p.x()/128*r.width())*fit))-2,(int)Math.round(screenCoordinate(top+(r.y()+p.z()/128*r.height())*fit))-2,4,4);}
    Jx3Layout.Rect opacityHit(){var slider=children().stream().filter(AbstractSliderButton.class::isInstance).map(AbstractSliderButton.class::cast).findFirst().orElseThrow();return new Jx3Layout.Rect((int)Math.round(screenCoordinate(left+slider.getX()*fit)),(int)Math.round(screenCoordinate(top+slider.getY()*fit)),(int)Math.round(screenCoordinate(slider.getWidth()*fit)),(int)Math.round(screenCoordinate(slider.getHeight()*fit)));}
}
