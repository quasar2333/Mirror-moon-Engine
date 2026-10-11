package com.ultimate_kevin.mirror_moon_engine.rpg.asset;

import java.io.*;
import java.nio.*;
import java.nio.file.*;
import java.security.*;
import java.util.HexFormat;

/** A PNG can be hot imported and shared using the same bounded resource transport as models. */
public record SkillIcon(byte[] png, int width, int height) {
    public static final int MAX_BYTES=256*1024;
    public static SkillIcon decode(byte[] bytes) throws IOException {
        if(bytes==null||bytes.length<33||bytes.length>MAX_BYTES)throw new IOException("图标 PNG 不能超过 256 KiB");
        ByteBuffer b=ByteBuffer.wrap(bytes).order(ByteOrder.BIG_ENDIAN);
        if(b.getLong()!=0x89504e470d0a1a0aL||b.getInt()!=13||b.getInt()!=0x49484452)throw new IOException("需要有效的 PNG 图标");
        int w=b.getInt(),h=b.getInt();if(w<16||w>512||h<16||h>512)throw new IOException("图标尺寸应为 16–512 像素");
        var image=javax.imageio.ImageIO.read(new ByteArrayInputStream(bytes));
        if(image==null||image.getWidth()!=w||image.getHeight()!=h)throw new IOException("PNG 图标损坏");
        return new SkillIcon(bytes.clone(),w,h);
    }
    public String id(){try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(png));}catch(NoSuchAlgorithmException ex){throw new IllegalStateException(ex);}}
    public void save(Path directory) throws IOException {
        Files.createDirectories(directory);Path file=directory.resolve(id()+".png"),temp=Files.createTempFile(directory,".icon-",".tmp");
        try{Files.write(temp,png);try{Files.move(temp,file,StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);}catch(AtomicMoveNotSupportedException ex){Files.move(temp,file,StandardCopyOption.REPLACE_EXISTING);}}finally{Files.deleteIfExists(temp);}
    }
    public static SkillIcon read(Path path)throws IOException{if(Files.size(path)>MAX_BYTES)throw new IOException("图标文件过大");return decode(Files.readAllBytes(path));}
}
