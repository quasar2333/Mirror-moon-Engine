package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import java.nio.file.*;

public final class HudSettings {
    private static HudLayout layout;private static final Path FILE=WorkshopFiles.ROOT.resolve("hud-layout.json");
    private HudSettings(){}
    public static HudLayout get(){if(layout==null){layout=new HudLayout();if(Files.isRegularFile(FILE))try{if(Files.size(FILE)>16384)throw new IllegalArgumentException("布局文件过大");var loaded=SkillCodec.GSON.fromJson(Files.readString(FILE),HudLayout.class);loaded.validate();layout=loaded;}catch(Exception ex){RpgClient.notify("界面布局无法读取，已使用默认布局",false);}}return layout;}
    public static void set(HudLayout value){value.validate();layout=value;}
    public static boolean save(){try{get().validate();Files.createDirectories(FILE.getParent());Path tmp=Files.createTempFile(FILE.getParent(),".hud-",".tmp");try{Files.writeString(tmp,SkillCodec.GSON.toJson(get()));try{Files.move(tmp,FILE,StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);}catch(AtomicMoveNotSupportedException ex){Files.move(tmp,FILE,StandardCopyOption.REPLACE_EXISTING);}}finally{Files.deleteIfExists(tmp);}return true;}catch(Exception ex){RpgClient.notify("布局保存失败："+ex.getMessage(),false);return false;}}
}
