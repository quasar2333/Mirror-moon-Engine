package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import java.io.*;
import java.nio.*;
import java.nio.file.*;
import java.util.concurrent.*;

/** Opt-in silent, uncaptioned native render capture, excluded from the release. */
public final class FeedbackRecorder {
    private record Frame(long index,byte[] data){}
    private static final BlockingQueue<Frame> frames=new ArrayBlockingQueue<>(3);
    private static volatile boolean finished;
    private static boolean started;
    private static long start,last=-1;
    private static int width,height;
    private FeedbackRecorder(){}
    public static void start()throws Exception {
        String path=System.getProperty("mirrorMoon.feedbackVideo");if(path==null||started)return;
        Path output=Path.of(path).toAbsolutePath();Files.createDirectories(output.getParent());
        var target=Minecraft.getInstance().getMainRenderTarget();width=target.width;height=target.height;
        var encoder=new ProcessBuilder(System.getProperty("mirrorMoon.ffmpeg"),"-hide_banner","-y","-f","rawvideo","-pixel_format","rgba","-video_size",width+"x"+height,"-framerate","30","-i","pipe:0","-an","-vf","scale=1440:-2","-c:v","libx264","-preset","veryfast","-crf","18","-pix_fmt","yuv420p","-movflags","+faststart",output.toString())
                .redirectError(output.resolveSibling("shader-encoder.log").toFile()).redirectOutput(ProcessBuilder.Redirect.DISCARD).start();
        var writer=new Thread(()->{
            try(var pipe=new BufferedOutputStream(encoder.getOutputStream(),1<<20)){
                long index=0;byte[] previous=null;
                while(!finished||!frames.isEmpty()){
                    var frame=frames.poll(100,TimeUnit.MILLISECONDS);if(frame==null)continue;if(previous==null)previous=frame.data;
                    while(index<frame.index){pipe.write(previous);index++;}pipe.write(frame.data);index++;previous=frame.data;
                }
            }catch(Exception ex){com.mojang.logging.LogUtils.getLogger().error("Feedback capture write failed",ex);}
            try{int code=encoder.waitFor();Files.writeString(output.resolveSibling("shader-video-result.txt"),code==0?"PASS: silent native render capture, no added captions.\n":"FAIL: encoder exit "+code);}
            catch(Exception ex){com.mojang.logging.LogUtils.getLogger().error("Feedback encoder failed",ex);}
        },"MirrorMoon-Feedback-Video");writer.setDaemon(true);writer.start();start=System.nanoTime();started=true;
    }
    public static void frame() {
        if(!started||finished||frames.remainingCapacity()==0)return;long index=(System.nanoTime()-start)*30/1000000000L;if(index<=last)return;
        try(var image=Screenshot.takeScreenshot(Minecraft.getInstance().getMainRenderTarget())){
            if(image.getWidth()!=width||image.getHeight()!=height){finish();return;}
            byte[] bytes=new byte[width*height*4];ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).asIntBuffer().put(image.getPixelsRGBA());
            if(frames.offer(new Frame(index,bytes)))last=index;
        }
    }
    public static void finish(){finished=true;}
}
