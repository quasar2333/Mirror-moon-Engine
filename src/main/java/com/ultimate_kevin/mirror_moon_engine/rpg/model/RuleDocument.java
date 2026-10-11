package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import com.ultimate_kevin.mirror_moon_engine.rpg.asset.BedrockModel;
import java.io.IOException;
import java.nio.file.*;

public final class RuleDocument {
    public int formatVersion=1;
    public RpgRules combat=new RpgRules();
    public EconomyRules economy=new EconomyRules();
    public void validate(){if(formatVersion!=1||combat==null||economy==null)throw new IllegalArgumentException("规则文档版本无效");combat.validate();economy.validate();}
    public static RuleDocument decode(String json) {
        if(json==null||json.getBytes(java.nio.charset.StandardCharsets.UTF_8).length>SkillCodec.MAX_JSON_BYTES)throw new IllegalArgumentException("规则文档过大");
        var tree=BedrockModel.json(json);var doc=SkillCodec.GSON.fromJson(tree,RuleDocument.class);
        if(tree.isJsonObject()&&tree.getAsJsonObject().has("combat")&&tree.getAsJsonObject().get("combat").isJsonObject()&&tree.getAsJsonObject().getAsJsonObject("combat").has("resources")
                &&!tree.getAsJsonObject().getAsJsonObject("combat").has("lightfoot")&&doc.combat!=null&&doc.combat.resources!=null)
            doc.combat.resources.putIfAbsent("stamina",new RpgRules.Resource("气力",100,100,12));
        if(tree.isJsonObject()&&doc.combat!=null&&doc.combat.resources!=null&&doc.combat.lightfoot!=null){
            var combat=tree.getAsJsonObject().getAsJsonObject("combat");
            var lightfoot=combat==null?null:combat.getAsJsonObject("lightfoot");
            if(lightfoot==null||!lightfoot.has("mountedResource")){
                var walking=doc.combat.resources.get(doc.combat.lightfoot.resource);
                var mounted=walking==null?new RpgRules.Resource("坐骑气力",100,100,12):new RpgRules.Resource("坐骑气力",walking.maximum(),walking.initial(),walking.regenerationPerSecond());
                doc.combat.resources.putIfAbsent(doc.combat.lightfoot.mountedResource,mounted);
            }
        }
        doc.validate();return doc;
    }
    public String encode(){return SkillCodec.GSON.toJson(this);}
    public void save(Path path)throws IOException {
        validate();Files.createDirectories(path.getParent());Path tmp=Files.createTempFile(path.getParent(),".rules-",".tmp");
        try{Files.writeString(tmp,encode());try{Files.move(tmp,path,StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);}catch(AtomicMoveNotSupportedException ex){Files.move(tmp,path,StandardCopyOption.REPLACE_EXISTING);}}finally{Files.deleteIfExists(tmp);}
    }
    public static RuleDocument load(Path path)throws IOException {
        if(!Files.exists(path)){var doc=new RuleDocument();doc.save(path);return doc;}
        if(Files.size(path)>SkillCodec.MAX_JSON_BYTES)throw new IOException("规则文档过大");return decode(Files.readString(path));
    }
}
