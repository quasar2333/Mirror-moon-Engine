package com.ultimate_kevin.mirror_moon_engine.rpg.network;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillCodec;
import java.io.*;
import java.nio.*;
import java.nio.charset.*;
import java.util.zip.*;

/** Keeps C2S custom payloads under Minecraft's 32767-byte limit, with bounded inflation. */
public final class PacketJson {
    public static final int MAX_WIRE=30000;
    private PacketJson() {}
    public static byte[] pack(String json) {
        byte[] plain=json.getBytes(StandardCharsets.UTF_8);
        if(plain.length>SkillCodec.MAX_JSON_BYTES)throw new IllegalArgumentException("JSON 文本最多 256 KiB");
        try{
            var out=new ByteArrayOutputStream();
            try(var zip=new DeflaterOutputStream(out)){zip.write(plain);}
            if(out.size()>MAX_WIRE)throw new IllegalArgumentException("文本压缩后仍过长，请精简描述和效果名称");
            return out.toByteArray();
        }catch(IOException ex){throw new IllegalArgumentException("无法编码 JSON",ex);}
    }
    public static String unpack(byte[] bytes) {
        if(bytes.length>MAX_WIRE)throw new IllegalArgumentException("JSON 网络包过大");
        try(var in=new InflaterInputStream(new ByteArrayInputStream(bytes))){
            byte[] plain=in.readNBytes(SkillCodec.MAX_JSON_BYTES+1);
            if(plain.length>SkillCodec.MAX_JSON_BYTES)throw new IllegalArgumentException("JSON 解压后超出限制");
            return StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(plain)).toString();
        }catch(IOException ex){throw new IllegalArgumentException("JSON 网络包损坏",ex);}
    }
}
