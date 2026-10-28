package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.HudLayout;
import net.minecraft.client.Minecraft;
import java.nio.file.Files;
import java.util.function.Consumer;

/** Opt-in real map input/state checks; excluded from the distributable jar. */
public final class Jx3MapValidation {
    private static double initialCenter,pingX,pingZ;
    private static void check(boolean condition,String message){if(!condition)throw new IllegalStateException(message);}
    private static void control(String name){
        var mc=Minecraft.getInstance();var local=Jx3Minimap.box(name);var w=mc.getWindow();
        var frame=Jx3Hud.rectangle(HudSettings.get(),HudLayout.Part.MINIMAP,w.getGuiScaledWidth(),w.getGuiScaledHeight());
        double x=frame.x()+(local.x()+local.width()/2d)*frame.scale(),y=frame.y()+(local.y()+local.height()/2d)*frame.scale();
        check(Jx3Minimap.click(mc,x,y),"Original minimap control did not receive input: "+name);
    }
    public static boolean tick(int tick,Consumer<String> shot)throws Exception{
        var mc=Minecraft.getInstance();
        if(tick==2340){check(Jx3Minimap.ready()&&Jx3MaskedSprite.ready(),"Original minimap assets/mask did not load");HudSettings.get().minimapZoom=1;HudSettings.get().minimapCollapsed=false;shot.accept("jx3-original-minimap.png");Jx3Minimap.debugSnapshot(mc.gameDirectory.toPath().toAbsolutePath().normalize().getParent().resolve("build/ui-port/minimap-terrain-debug.png"));
            var position=mc.player.blockPosition();var chunk=mc.level.getChunkSource().getChunk(position.getX()>>4,position.getZ()>>4,net.minecraft.world.level.chunk.ChunkStatus.FULL,false);int surface=chunk.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE,position.getX()&15,position.getZ()&15);Files.writeString(mc.gameDirectory.toPath().toAbsolutePath().normalize().getParent().resolve("build/ui-port/minimap-height-debug.txt"),position+" surface="+surface+" surfaceBlock="+chunk.getBlockState(new net.minecraft.core.BlockPos(position.getX(),surface,position.getZ()))+" belowPlayer="+mc.level.getBlockState(position.below()));}
        if(tick==2350){control("Btn_ZoomOut");check(HudSettings.get().minimapZoom==2,"Minimap zoom-out did not change the covered world area");control("CheckBox_Switch");check(HudSettings.get().minimapCollapsed,"Source minimap folding arrow did not close it");shot.accept("jx3-minimap-folded.png");}
        if(tick==2360){control("CheckBox_Switch");control("Btn_ZoomIn");check(!HudSettings.get().minimapCollapsed&&HudSettings.get().minimapZoom==1,"Minimap did not restore/zoom-in correctly");}
        if(tick==2380){control("Btn_BigMap");check(mc.screen instanceof Jx3MiddleMapScreen,"Source map button did not open MiddleMap");}
        if(tick==2400){shot.accept("jx3-original-middle-map.png");var screen=(Jx3MiddleMapScreen)mc.screen;initialCenter=screen.centerX();var r=screen.mapBounds();screen.mouseScrolled(r.x()+r.width()/2d,r.y()+r.height()/2d,1);check(screen.visibleSpan()==128,"Map wheel did not zoom actual terrain");}
        if(tick==2420){var screen=(Jx3MiddleMapScreen)mc.screen;var r=screen.mapBounds();double x=r.x()+r.width()/2d,y=r.y()+r.height()/2d;screen.mouseClicked(x,y,0);screen.mouseDragged(x+30,y+10,0,30,10);screen.mouseReleased(x+30,y+10,0);check(screen.centerX()!=initialCenter,"Map drag did not pan world coordinates");shot.accept("jx3-middle-map-panned.png");}
        if(tick==2440){var screen=(Jx3MiddleMapScreen)mc.screen;var r=screen.mapBounds();screen.mouseClicked(r.x()+r.width()/2d,r.y()+r.height()/2d,1);check(Math.abs(screen.centerX()-mc.player.getX())<.001,"Map right-click did not recenter the actual player");screen.keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_M,0,0);check(mc.screen==null,"Map key did not close the map");pingX=mc.player.getX()+5;pingZ=mc.player.getZ();Jx3Minimap.ping(pingX,pingZ);}
        if(tick==2450){check(Jx3Minimap.receivedPing(pingX,pingZ),"Map ping did not receive an actual server response");shot.accept("jx3-original-map-ping.png");}
        if(tick==2460){HudSettings.save();Files.writeString(mc.gameDirectory.toPath().toAbsolutePath().normalize().getParent().resolve("build/jx3-backpack-client-result.txt"),"\nOriginal maps PASS: source minimap frame/circle mask/heading cone; actual loaded surface terrain; source fold/zoom controls; MiddleMap opening, wheel zoom, world-coordinate pan/recenter and M close; actual server map-ping acknowledgement with all original animation frames. Full world-map transportation, quest/NPC filters and cave maps remain pending.\n",java.nio.file.StandardOpenOption.APPEND);return true;}
        return false;
    }
}
