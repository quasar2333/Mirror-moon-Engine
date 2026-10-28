package com.ultimate_kevin.mirror_moon_engine.rpg.client.font;

import com.google.gson.JsonParser;
import com.sun.jna.NativeLibrary;
import java.io.IOException;
import java.nio.file.Files;
import java.util.HexFormat;
import java.util.Locale;
import java.security.MessageDigest;

/** Native code comes from the mod's classpath, never from a selectable resource pack. */
final class Jx3FreeTypeResources {
    private Jx3FreeTypeResources() {}

    static NativeLibrary load() {
        try (var input = Jx3FreeTypeResources.class.getResourceAsStream(
                "/assets/mirror_moon_engine/native/freetype/runtime.json")) {
            if (input == null) throw new IOException("Missing embedded FreeType runtime");
            var manifest = JsonParser.parseString(new String(input.readNBytes(65537), java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
            String os = System.getProperty("os.name").toLowerCase(Locale.ROOT);
            String arch = System.getProperty("os.arch").toLowerCase(Locale.ROOT);
            String platform = os.contains("mac") ? "macos" : os.contains("win") ? "windows" : os.contains("linux") ? "linux" : "unsupported";
            arch = switch (arch) { case "aarch64", "arm64" -> "arm64"; case "amd64", "x86_64" -> "x64"; case "x86", "i386", "i686" -> "x86"; case "arm", "arm32" -> "arm32"; default -> arch; };
            var entry = manifest.getAsJsonObject("platforms").getAsJsonObject(platform + "-" + arch);
            if (entry == null) throw new IOException("Unsupported FreeType platform: " + platform + "-" + arch);
            String resource = entry.get("resource").getAsString();
            String expected = entry.get("sha256").getAsString();
            if (!resource.matches("native/freetype/[a-z0-9_./-]+") || resource.contains("..") || !expected.matches("[a-f0-9]{64}"))
                throw new IOException("Invalid embedded FreeType runtime manifest");
            byte[] bytes;
            try (var library = Jx3FreeTypeResources.class.getResourceAsStream("/assets/mirror_moon_engine/" + resource)) {
                if (library == null) throw new IOException("Missing embedded FreeType library");
                bytes = library.readNBytes(16 * 1024 * 1024 + 1);
            }
            if (bytes.length > 16 * 1024 * 1024 || !HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes)).equals(expected))
                throw new IOException("Embedded FreeType library hash mismatch");
            var directory = Files.createTempDirectory("mirror-moon-font-");
            directory.toFile().deleteOnExit();
            var target = directory.resolve(resource.substring(resource.lastIndexOf('/') + 1));
            Files.write(target, bytes);
            target.toFile().deleteOnExit();
            return NativeLibrary.getInstance(target.toAbsolutePath().toString());
        } catch (IOException | java.security.GeneralSecurityException error) {
            throw new IllegalStateException("Cannot load embedded font renderer", error);
        }
    }
}
