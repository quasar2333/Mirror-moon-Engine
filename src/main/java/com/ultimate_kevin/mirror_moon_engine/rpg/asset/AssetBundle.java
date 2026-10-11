package com.ultimate_kevin.mirror_moon_engine.rpg.asset;

import java.io.*;
import java.nio.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.*;
import java.util.*;

/** A content-addressed package, with no executable files or filesystem paths inside. */
public record AssetBundle(String name,String geometry,String animation,byte[] texture,BedrockModel model) {
    public static final int MAX_BYTES=3*1024*1024,CHUNK_BYTES=24000;
    public static AssetBundle create(String name,String geometry,String animation,byte[] texture) {
        if(name==null||name.isBlank()||name.length()>64)throw new IllegalArgumentException("资源名称需为 1–64 字");
        if(texture==null||texture.length<33||texture.length>1024*1024)throw new IllegalArgumentException("PNG 应小于 1 MiB");
        ByteBuffer h=ByteBuffer.wrap(texture).order(ByteOrder.BIG_ENDIAN);
        if(h.getLong()!=0x89504e470d0a1a0aL||h.getInt()!=13||h.getInt()!=0x49484452)throw new IllegalArgumentException("需要有效的 PNG 贴图");
        int w=h.getInt(),height=h.getInt();if(w<1||height<1||w>1024||height>1024)throw new IllegalArgumentException("贴图最大 1024 × 1024");
        try {
            var decoded=javax.imageio.ImageIO.read(new ByteArrayInputStream(texture));
            if(decoded==null||decoded.getWidth()!=w||decoded.getHeight()!=height)throw new IllegalArgumentException("PNG 不能解码");
        }catch(IOException ex){throw new IllegalArgumentException("PNG 不能解码",ex);}
        var model=BedrockModel.parse(geometry,animation);
        // Geometry declares the UV coordinate grid. A higher-density PNG uses the
        // same normalized coordinates; it need not have that grid's pixel size.
        return new AssetBundle(name,geometry,animation==null?"":animation,texture.clone(),model);
    }
    public byte[] encode() {
        try {
            var bytes=new ByteArrayOutputStream();var out=new DataOutputStream(bytes);out.writeInt(0x4D4D4101);
            field(out,name.getBytes(StandardCharsets.UTF_8));field(out,geometry.getBytes(StandardCharsets.UTF_8));field(out,animation.getBytes(StandardCharsets.UTF_8));field(out,texture);out.flush();
            if(bytes.size()>MAX_BYTES)throw new IllegalArgumentException("资源包最多 3 MiB");return bytes.toByteArray();
        }catch(IOException ex){throw new UncheckedIOException(ex);}
    }
    public String id(){return hash(encode());}
    public static String hash(byte[] bytes){try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));}catch(NoSuchAlgorithmException ex){throw new IllegalStateException(ex);}}
    public static boolean validId(String id){return id!=null&&id.matches("[a-f0-9]{64}");}
    public static AssetBundle decode(byte[] bytes) {
        if(bytes.length>MAX_BYTES)throw new IllegalArgumentException("资源包过大");
        try {
            var in=new DataInputStream(new ByteArrayInputStream(bytes));if(in.readInt()!=0x4D4D4101)throw new IOException("资源包版本不支持");
            String name=new String(field(in,256),StandardCharsets.UTF_8),geo=new String(field(in,1024*1024),StandardCharsets.UTF_8),animation=new String(field(in,1024*1024),StandardCharsets.UTF_8);byte[] png=field(in,1024*1024);
            if(in.available()!=0)throw new IOException("资源包含多余内容");return create(name,geo,animation,png);
        }catch(IOException ex){throw new IllegalArgumentException("资源包损坏："+ex.getMessage(),ex);}
    }
    public static AssetBundle read(Path path)throws IOException {if(Files.size(path)>MAX_BYTES)throw new IOException("资源包过大");return decode(Files.readAllBytes(path));}
    public void save(Path directory)throws IOException {
        Files.createDirectories(directory);Path target=directory.resolve(id()+".mma");
        if(Files.isRegularFile(target)&&Files.size(target)<=MAX_BYTES&&hash(Files.readAllBytes(target)).equals(id()))return;
        Path tmp=Files.createTempFile(directory,".asset-",".tmp");
        try{Files.write(tmp,encode());try{Files.move(tmp,target,StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);}catch(AtomicMoveNotSupportedException ex){Files.move(tmp,target,StandardCopyOption.REPLACE_EXISTING);}}finally{Files.deleteIfExists(tmp);}
    }
    private static void field(DataOutputStream out,byte[] b)throws IOException {out.writeInt(b.length);out.write(b);}
    private static byte[] field(DataInputStream in,int max)throws IOException {int n=in.readInt();if(n<0||n>max||n>in.available())throw new IOException("长度字段无效");return in.readNBytes(n);}
}
