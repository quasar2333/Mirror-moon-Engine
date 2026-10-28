package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3MapProjection;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;

/** Actual loaded surface terrain. Reading the map never loads or generates a chunk. */
final class Jx3MapTerrain implements AutoCloseable {
    private static final int SIZE=128;
    private final boolean circular;
    private NativeImage mask,working;
    private DynamicTexture texture;
    private ResourceLocation location,maskLocation;
    private Jx3MapProjection sampling,published;
    private int cursor;
    private String dimension="";
    Jx3MapTerrain(boolean circular){this.circular=circular;}

    void sample(double x,double z,double span){
        var mc=Minecraft.getInstance();if(mc.level==null)return;
        String current=mc.level.dimension().location().toString();
        if(!dimension.equals(current)){close();dimension=current;}
        if(texture==null){
            working=new NativeImage(SIZE,SIZE,true);texture=new DynamicTexture(new NativeImage(SIZE,SIZE,true));
            location=mc.getTextureManager().register("jx3_surface_map",texture);
        }
        if(circular&&!loadMask())return;
        if(sampling==null||cursor==0)sampling=new Jx3MapProjection(x,z,span,SIZE,SIZE);
        var pos=new BlockPos.MutableBlockPos();
        int end=Math.min(SIZE*SIZE,cursor+1024);
        for(;cursor<end;cursor++){
            int px=cursor%SIZE,py=cursor/SIZE;
            var point=sampling.world(px+.5,py+.5);int wx=(int)Math.floor(point.x()),wz=(int)Math.floor(point.z());
            var chunk=mc.level.getChunkSource().getChunk(wx>>4,wz>>4,ChunkStatus.FULL,false);
            int alpha=circular?alpha(px/(double)SIZE,py/(double)SIZE):255;
            int color=0;
            if(chunk!=null&&alpha>0){
                int y=chunk.getHeight(Heightmap.Types.WORLD_SURFACE,wx&15,wz&15);
                if(y>=mc.level.getMinBuildHeight()){
                    pos.set(wx,y,wz);int rgb=chunk.getBlockState(pos).getMapColor(mc.level,pos).col;
                    color=alpha<<24|(rgb&255)<<16|(rgb&0xFF00)|(rgb>>16&255);
                }
            }
            working.setPixelRGBA(px,py,color);
        }
        if(cursor==SIZE*SIZE){texture.getPixels().copyFrom(working);texture.upload();published=sampling;cursor=0;}
    }
    private boolean loadMask(){
        var sprite=Jx3UiSkin.sprite("minimap/mask");if(sprite==null)return false;
        var next=new ResourceLocation(sprite.texture);
        if(mask!=null&&next.equals(maskLocation))return true;
        if(mask!=null)mask.close();mask=null;
        try(var stream=Minecraft.getInstance().getResourceManager().getResourceOrThrow(next).open()){
            mask=NativeImage.read(stream);maskLocation=next;return true;
        }catch(java.io.IOException ex){return false;}
    }
    int alpha(double x,double y){
        if(!circular)return 255;
        if(x<0||x>=1||y<0||y>=1||!loadMask())return 0;
        var sprite=Jx3UiSkin.sprite("minimap/mask");
        return mask.getPixelRGBA(sprite.u+Math.min(sprite.width-1,(int)(x*sprite.width)),sprite.v+Math.min(sprite.height-1,(int)(y*sprite.height)))>>>24;
    }
    Jx3MapProjection projection(){return published;}
    void draw(GuiGraphics graphics,int x,int y,int width,int height){
        if(published!=null)graphics.blit(location,x,y,width,height,0,0,SIZE,SIZE,SIZE,SIZE);
    }
    void debugSnapshot(java.nio.file.Path path)throws java.io.IOException{if(texture!=null&&published!=null)texture.getPixels().writeToFile(path);}
    @Override public void close(){
        if(location!=null)Minecraft.getInstance().getTextureManager().release(location);
        if(working!=null)working.close();if(mask!=null)mask.close();
        texture=null;location=null;working=null;mask=null;sampling=null;published=null;cursor=0;
    }
}
