package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.CastPreferences;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillCodec;
import java.io.IOException;
import java.nio.file.*;

/** Persist each player's skill choices without publishing or changing the server skill. */
public final class PlayerCastSettings {
    private static final Path FILE=WorkshopFiles.ROOT.resolve("cast-preferences.json");
    private static CastPreferences preferences;
    private PlayerCastSettings(){}

    public static CastPreferences get(){
        if(preferences==null){
            preferences=new CastPreferences();
            if(Files.isRegularFile(FILE))try{
                if(Files.size(FILE)>524288)throw new IOException("文件过大");
                var saved=SkillCodec.GSON.fromJson(Files.readString(FILE),CastPreferences.class);saved.validate();preferences=saved;
            }catch(Exception ex){RpgClient.notify("技能施法设置无法读取，已使用默认设置",false);}
            else{
                preferences.defaultQuickGroundCast=HudSettings.get().quickGroundCast;
                try{write(preferences);}catch(Exception ex){RpgClient.notify("技能施法设置保存失败："+ex.getMessage(),false);}
            }
        }
        return preferences;
    }
    public static boolean quickGroundCast(String skillId){return get().quickGroundCast(skillId);}
    static boolean autoReplaceTalents(boolean enabled){
        try{
            var updated=SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(get()),CastPreferences.class);
            updated.autoReplaceTalents=enabled;updated.validate();write(updated);preferences=updated;return true;
        }catch(Exception error){RpgClient.notify("武学设置保存失败："+error.getMessage(),false);return false;}
    }
    static boolean teachingMonitor(boolean enabled){
        try{
            var updated=SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(get()),CastPreferences.class);
            updated.teachingMonitor=enabled;updated.validate();write(updated);preferences=updated;return true;
        }catch(Exception error){RpgClient.notify("武学指导设置保存失败："+error.getMessage(),false);return false;}
    }
    static boolean assistantCustomized(String character,boolean enabled){
        return updateAssistant(value->value.setCustomized(character,enabled));
    }
    static boolean assistantQueue(String profile,java.util.List<String> queue){
        return updateAssistant(value->value.setQueue(profile,queue));
    }
    private static boolean updateAssistant(java.util.function.Consumer<com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3AssistantSettings> change){
        try{
            var updated=SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(get()),CastPreferences.class);
            change.accept(updated.assistant);updated.validate();write(updated);preferences=updated;return true;
        }catch(Exception error){RpgClient.notify("武学助手配置保存失败："+error.getMessage(),false);return false;}
    }
    public static boolean setQuickGroundCast(String skillId,boolean enabled){
        try{
            var updated=SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(get()),CastPreferences.class);
            updated.quickGroundCastBySkill.put(skillId,enabled);updated.validate();write(updated);preferences=updated;
            RpgClient.aimingSlot=-1;return true;
        }catch(Exception ex){RpgClient.notify("技能施法设置保存失败："+ex.getMessage(),false);return false;}
    }
    private static void write(CastPreferences value)throws IOException{
        value.validate();Files.createDirectories(FILE.getParent());Path temporary=Files.createTempFile(FILE.getParent(),".cast-",".tmp");
        try{
            Files.writeString(temporary,SkillCodec.GSON.toJson(value));
            try{Files.move(temporary,FILE,StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);}
            catch(AtomicMoveNotSupportedException ex){Files.move(temporary,FILE,StandardCopyOption.REPLACE_EXISTING);}
        }finally{Files.deleteIfExists(temporary);}
    }
}
