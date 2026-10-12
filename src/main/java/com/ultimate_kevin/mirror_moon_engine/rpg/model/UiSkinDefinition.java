package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Locale;

/** Original atlas rectangles and border widths, without a dependency on client rendering. */
public final class UiSkinDefinition {
    public int format = 1;
    public String clientVersion = "";
    public String backpackLayout;
    public String backpackFont;
    public Map<String, String> layouts = new LinkedHashMap<>();
    public Map<String, String> meshes = new LinkedHashMap<>();
    public Map<String, String> particles = new LinkedHashMap<>();
    public Map<String, String> materialDefinitions = new LinkedHashMap<>();
    public Map<String, RuntimeDefault> runtimeDefaults = new LinkedHashMap<>();
    public Map<String, Sprite> sprites = new LinkedHashMap<>();
    public Map<String, String> roleSprites = new LinkedHashMap<>();

    public static final class RuntimeDefault {
        public String source, self, relative;
        public int width,height,x,y;
        public int[] background;
        public boolean showBackground=true;
        public Jx3Anchor anchor() { return new Jx3Anchor(Jx3Anchor.Point.valueOf(self),Jx3Anchor.Point.valueOf(relative),x,y); }
        public void validate() {
            if(source==null || !source.matches("[a-z0-9_.-]+:ui/source_layouts/[a-f0-9]{64}\\.lua")
                    || width<1 || height<1 || width>8192 || height>8192
                    || Math.abs((long)x)>8192 || Math.abs((long)y)>8192) throw new IllegalArgumentException("原运行默认配置无效");
            try { anchor(); } catch (RuntimeException failure) { throw new IllegalArgumentException("原运行默认锚点未支持",failure); }
            if(background!=null&&(background.length!=4||java.util.Arrays.stream(background).anyMatch(value->value<0||value>255)))
                throw new IllegalArgumentException("原运行背景颜色无效");
        }
    }

    /** Explicit resource aliases or exact original profession names; custom roles are not reassigned. */
    public String roleSprite(String name, String icon) {
        String configured = icon == null ? "" : icon.toLowerCase(Locale.ROOT);
        if (sprites.containsKey("role/" + configured)) return "role/" + configured;
        if (roleSprites.containsKey(configured)) return roleSprites.get(configured);
        if (name == null) return null;
        return roleSprites.getOrDefault(name, roleSprites.get(name.toLowerCase(Locale.ROOT)));
    }

    public static final class Sprite {
        public String texture;
        public int textureWidth, textureHeight, u, v, width, height;
        public int left, top, right, bottom;

        public void validate() {
            if (texture == null || !texture.matches("[a-z0-9_.-]+:textures/[a-z0-9_./-]+\\.png")
                    || texture.contains("..")) {
                throw new IllegalArgumentException("无效的界面纹理路径");
            }
            if (textureWidth < 1 || textureHeight < 1 || textureWidth > 8192 || textureHeight > 8192
                    || width < 1 || height < 1 || u < 0 || v < 0
                    || (long) u + width > textureWidth || (long) v + height > textureHeight) {
                throw new IllegalArgumentException("界面切片越出图集边界");
            }
            if (left < 0 || top < 0 || right < 0 || bottom < 0
                    || (long) left + right >= width || (long) top + bottom >= height) {
                throw new IllegalArgumentException("界面边框宽度无效");
            }
        }

        /** Small controls shrink both borders proportionally rather than invert the center. */
        public int[] horizontal(int destinationWidth) {
            return cuts(destinationWidth, left, right);
        }

        public int[] vertical(int destinationHeight) {
            return cuts(destinationHeight, top, bottom);
        }

        private static int[] cuts(int size, int first, int last) {
            if (size < 0) throw new IllegalArgumentException("控件尺寸不能为负数");
            int sum = first + last;
            if (sum > size) {
                int scaledFirst = (int) ((long) size * first / sum);
                return new int[]{0, scaledFirst, scaledFirst, size};
            }
            return new int[]{0, first, size - last, size};
        }
    }

    public void validate() {
        if (backpackFont != null && (!backpackFont.matches("[a-z0-9_.-]+:[a-z0-9_/.-]+") || backpackFont.contains(".."))) {
            throw new IllegalArgumentException("原字体标识无效");
        }
        if (backpackLayout != null && (!backpackLayout.matches("[a-z0-9_.-]+:ui/source_layouts/[a-f0-9]{64}\\.ini"))) {
            throw new IllegalArgumentException("背包原配置路径无效");
        }
        if (layouts == null || layouts.size() > 128) throw new IllegalArgumentException("原布局清单无效");
        layouts.forEach((name, path) -> {
            if (name == null || !name.matches("[a-z0-9_/]{1,80}") || path == null
                    || !path.matches("[a-z0-9_.-]+:ui/source_layouts/[a-f0-9]{64}\\.ini"))
                throw new IllegalArgumentException("原布局引用无效");
        });
        if (meshes == null || meshes.size() > 64) throw new IllegalArgumentException("原模型清单无效");
        if(runtimeDefaults==null || runtimeDefaults.size()>128)throw new IllegalArgumentException("原运行默认配置清单无效");
        runtimeDefaults.forEach((name,value)->{
            if(name==null || !name.matches("[a-z0-9_/]{1,80}") || value==null)throw new IllegalArgumentException("原运行默认配置名称无效");
            value.validate();
        });
        meshes.forEach((name, path) -> {
            if (name == null || !name.matches("[a-z0-9_/]{1,80}") || path == null
                    || !path.matches("[a-z0-9_.-]+:ui/source_layouts/[a-f0-9]{64}\\.mesh"))
                throw new IllegalArgumentException("原模型引用无效");
        });
        if (particles == null || particles.size() > 128) throw new IllegalArgumentException("原特效清单无效");
        particles.forEach((name, path) -> {
            if (name == null || !name.matches("[a-z0-9_/]{1,80}") || path == null
                    || !path.matches("[a-z0-9_.-]+:ui/source_layouts/[a-f0-9]{64}\\.pss"))
                throw new IllegalArgumentException("原特效引用无效");
        });
        if (materialDefinitions == null || materialDefinitions.size() > 128) throw new IllegalArgumentException("原材质定义清单无效");
        var materialKeys = new java.util.HashSet<String>();
        materialDefinitions.forEach((name, path) -> {
            if (name == null || name.isBlank() || name.length() > 260 || name.startsWith("/") || name.contains("\\")
                    || name.contains(":") || name.chars().anyMatch(c -> c < 32) || java.util.Arrays.asList(name.split("/", -1)).contains("..")
                    || !name.toLowerCase(Locale.ROOT).endsWith(".jsondef") || !materialKeys.add(name.toLowerCase(Locale.ROOT))
                    || path == null || !path.matches("[a-z0-9_.-]+:ui/source_layouts/[a-f0-9]{64}\\.jsondef"))
                throw new IllegalArgumentException("原材质定义引用无效");
        });
        if (format != 1 || sprites == null || sprites.isEmpty() || sprites.size() > 4096
                || clientVersion == null || clientVersion.isBlank() || clientVersion.length() > 160) {
            throw new IllegalArgumentException("界面资源清单格式或客户端版本无效");
        }
        sprites.forEach((name, sprite) -> {
            if (name == null || !name.matches("[a-z0-9_./:!-]+") || name.length() > 180 || sprite == null) {
                throw new IllegalArgumentException("界面切片名称无效");
            }
            sprite.validate();
        });
        if (roleSprites == null || roleSprites.size() > 256) throw new IllegalArgumentException("原职业对照表无效");
        roleSprites.forEach((name, sprite) -> {
            if (name == null || name.isBlank() || name.length() > 64 || name.chars().anyMatch(c -> c < 32)
                    || sprite == null || !sprites.containsKey(sprite))
                throw new IllegalArgumentException("原职业图标引用无效");
        });
    }
}
