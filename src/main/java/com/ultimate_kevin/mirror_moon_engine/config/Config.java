package com.ultimate_kevin.mirror_moon_engine.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.ultimate_kevin.mirror_moon_engine.client.ControlMode;
import net.minecraft.util.Mth;
import net.minecraftforge.fml.loading.FMLPaths;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** Keeps the original JSON keys and defaults across the loader migration. */
public final class Config {
    public static final Store GSON = new Store();
    public boolean onStartup = false;
    public boolean force = false;
    public boolean scrollWheelZoom = true;
    public boolean dynamicCamera = false;
    public ControlMode controlMode = ControlMode.JOYSTICK;
    public float turnSpeed = 0.4F;
    public boolean ortho = false;
    public float zoomFactor = 1.0F;
    public float moveFactor_v3 = 0.5F;

    public ControlMode controls() { return controlMode == null ? ControlMode.JOYSTICK : controlMode; }
    public float characterTurnSpeed() { return Float.isFinite(turnSpeed) ? Mth.clamp(turnSpeed,0.15F,0.8F) : 0.4F; }
    public float cameraDistanceScale() { return Float.isFinite(zoomFactor) ? Mth.clamp(zoomFactor,1.0F,1.5F) : 1.0F; }
    public float cameraFollowSpeed() { return Float.isFinite(moveFactor_v3) ? Mth.clamp(moveFactor_v3,0.1F,2.0F) : 0.5F; }

    public static final class Store {
        private final Gson codec = new GsonBuilder().setPrettyPrinting().create();
        private Config current = new Config();
        public Config instance() { return current; }
        public Config copy() { return codec.fromJson(codec.toJson(current),Config.class); }
        private Path path() { return FMLPaths.CONFIGDIR.get().resolve("mirror_moon_engine.json"); }
        public void load() {
            if(!Files.exists(path())) return;
            try {
                Config loaded = codec.fromJson(Files.readString(path()),Config.class);
                if(loaded != null) current=loaded;
            } catch(Exception ex) {
                com.mojang.logging.LogUtils.getLogger().warn("Cannot read camera preferences; preserving original file",ex);
            }
        }
        public void save() { save(current); }
        public void save(Config value) {
            try {
                Files.createDirectories(path().getParent());
                Path temp = Files.createTempFile(path().getParent(),"mirror-moon-",".tmp");
                Files.writeString(temp,codec.toJson(value));
                try { Files.move(temp,path(),StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE); }
                catch(java.nio.file.AtomicMoveNotSupportedException ex) { Files.move(temp,path(),StandardCopyOption.REPLACE_EXISTING); }
                current=value;
            } catch(java.io.IOException ex) {
                throw new IllegalStateException("无法保存镜头设置",ex);
            }
        }
    }
}
