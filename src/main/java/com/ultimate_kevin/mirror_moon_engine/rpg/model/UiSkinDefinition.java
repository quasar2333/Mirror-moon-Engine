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
    public String backpackFilters;
    public String castStylesTable;
    public String skillGuideCatalog;
    public Map<String, OriginalFont> fontSchemes = new LinkedHashMap<>();
    public Map<String, Integer> fontColors = new LinkedHashMap<>();
    public Map<String, String> layouts = new LinkedHashMap<>();
    public Map<String, String> tweens = new LinkedHashMap<>();
    public Map<String, String> originalTexts = new LinkedHashMap<>();
    public Map<String, String> meshes = new LinkedHashMap<>();
    public Map<String, String> particles = new LinkedHashMap<>();
    public Map<String, String> materialDefinitions = new LinkedHashMap<>();
    public Map<String, RuntimeDefault> runtimeDefaults = new LinkedHashMap<>();
    public Map<String, Sprite> sprites = new LinkedHashMap<>();
    public Map<String, Animation> animations = new LinkedHashMap<>();
    public Map<String, String> roleSprites = new LinkedHashMap<>();
    public Map<String, String> itemSprites = new LinkedHashMap<>();
    public Map<String, Map<Integer,String>> presetLabels = new LinkedHashMap<>();
    public Map<String, String> presetTexts = new LinkedHashMap<>();
    public Jx3MartialCatalog martialCatalog = new Jx3MartialCatalog();

    public static final class OriginalFont {
        public String face;
        public float height;
        public int color = -1;
        public boolean vertical;
        public float verticalAdvance, columnWidth;
        public float lineHeight, ascent, baseline;
        public String borderFace;
        public int borderSize, borderColor = 0xFF000000;
        public int projectionSize, projectionColor = 0xFF000000;

        /** Native outlined layouts suppress projection; coordinates use the half-size source canvas. */
        public float projectionOffset() { return borderSize > 0 ? 0 : projectionSize * .5f; }
        public int projectionArgb(int bodyColor) {
            int alpha = (bodyColor & 0xFC000000) == 0 ? 255 : bodyColor >>> 24;
            return (projectionColor & 0xFFFFFF) | ((projectionColor >>> 24) * alpha / 255) << 24;
        }
    }

    public record Animation(java.util.List<Frame> frames) {
        public record Frame(String sprite,int durationMillis) {}
        public String frameAt(long elapsedMillis) {
            return frameAt(elapsedMillis,-1);
        }
        public String frameAt(long elapsedMillis,int loopCount) {
            long total=frames.stream().mapToLong(Frame::durationMillis).sum();
            if(loopCount>0&&elapsedMillis>=total*loopCount)return null;
            long elapsed=Math.max(0,elapsedMillis)%total;
            for(var frame:frames){if(elapsed<frame.durationMillis())return frame.sprite();elapsed-=frame.durationMillis();}
            return frames.get(0).sprite();
        }
    }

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
        if(tweens==null||tweens.size()>64)throw new IllegalArgumentException("原补间动画清单无效");
        tweens.forEach((name,path)->{
            if(name==null||!name.matches("[a-z0-9_/]{1,80}")||path==null||!path.matches("[a-z0-9_.-]+:ui/source_layouts/[a-f0-9]{64}\\.ini"))
                throw new IllegalArgumentException("原补间动画引用无效");
        });
        if(skillGuideCatalog!=null&&!skillGuideCatalog.matches("[a-z0-9_.-]+:ui/[a-z0-9_]+\\.json"))throw new IllegalArgumentException("原武学指导清单路径无效");
        if(castStylesTable!=null&&!castStylesTable.matches("[a-z0-9_.-]+:ui/source_layouts/[a-f0-9]{64}\\.tab"))throw new IllegalArgumentException("原运功条表路径无效");
        if(backpackFilters!=null&&!backpackFilters.matches("[a-z0-9_.-]+:ui/source_layouts/[a-f0-9]{64}\\.txt"))throw new IllegalArgumentException("原背包分类引用无效");
        if(animations==null||animations.size()>256)throw new IllegalArgumentException("原动画清单无效");
        animations.forEach((name,animation)->{
            if(name==null||!name.matches("[a-z0-9_/]{1,80}")||animation==null||animation.frames()==null||animation.frames().isEmpty()||animation.frames().size()>4096)throw new IllegalArgumentException("原动画帧清单无效");
            for(var frame:animation.frames())if(frame==null||frame.sprite()==null||!sprites.containsKey(frame.sprite())||frame.durationMillis()<1||frame.durationMillis()>60000)throw new IllegalArgumentException("原动画引用或时长无效");
        });
        if (fontColors == null || fontColors.size() > 1024 || fontColors.entrySet().stream().anyMatch(e -> e.getKey() == null || !e.getKey().matches("[a-zA-Z0-9_]{1,64}") || e.getValue() == null))
            throw new IllegalArgumentException("原字体颜色表无效");
        if (fontSchemes == null || fontSchemes.size() > 1024) throw new IllegalArgumentException("原字体方案清单无效");
        fontSchemes.forEach((scheme, font) -> {
            if (scheme == null || !scheme.matches("[0-9]{1,4}") || font == null || font.face == null
                    || !font.face.matches("[a-z0-9_.-]+:[a-z0-9_/.-]+") || font.face.contains("..")
                    || !Float.isFinite(font.height) || font.height < 1 || font.height > 64
                    || !Float.isFinite(font.verticalAdvance) || font.verticalAdvance < 0 || font.verticalAdvance > 128
                    || !Float.isFinite(font.columnWidth) || font.columnWidth < 0 || font.columnWidth > 128
                    || !Float.isFinite(font.lineHeight) || font.lineHeight < 0 || font.lineHeight > 128
                    || !Float.isFinite(font.ascent) || font.ascent < 0 || font.ascent > 128
                    || !Float.isFinite(font.baseline) || font.baseline < 0 || font.baseline > 128
                    || font.borderSize < 0 || font.borderSize > 4
                    || font.projectionSize < 0 || font.projectionSize > 4
                    || (font.borderSize > 0 && font.borderFace == null)
                    || (font.borderFace != null && (!font.borderFace.matches("[a-z0-9_.-]+:[a-z0-9_/.-]+") || font.borderFace.contains(".."))))
                throw new IllegalArgumentException("原字体方案无效");
        });
        if (backpackFont != null && (!backpackFont.matches("[a-z0-9_.-]+:[a-z0-9_/.-]+") || backpackFont.contains(".."))) {
            throw new IllegalArgumentException("原字体标识无效");
        }
        if (backpackLayout != null && (!backpackLayout.matches("[a-z0-9_.-]+:ui/source_layouts/[a-f0-9]{64}\\.ini"))) {
            throw new IllegalArgumentException("背包原配置路径无效");
        }
        if (layouts == null || layouts.size() > 128) throw new IllegalArgumentException("原布局清单无效");
        if(presetLabels==null||presetLabels.size()>16||presetTexts==null||presetTexts.size()>32)
            throw new IllegalArgumentException("原预设文字清单无效");
        presetLabels.forEach((key,values)->{
            if(key==null||key.length()>64||values==null||values.size()>64
                    ||values.entrySet().stream().anyMatch(e->e.getKey()==null||e.getKey()<0||e.getKey()>63
                    ||e.getValue()==null||e.getValue().length()>256))throw new IllegalArgumentException("原预设文字数组无效");
        });
        presetTexts.forEach((key,value)->{if(key==null||key.length()>64||value==null||value.length()>2048)
            throw new IllegalArgumentException("原预设文字无效");});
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
        // The combined original windows (including map flags) exceed 256 captions.
        if(originalTexts==null||originalTexts.size()>1024)throw new IllegalArgumentException("原文字表无效");
        originalTexts.forEach((key,value)->{if(key==null||key.length()>96||!key.matches("[A-Za-z0-9_]+(?:\\.[1-9][0-9]{0,2})?")||value==null||value.length()>256)throw new IllegalArgumentException("原文字键或内容无效");});
        // Original equipment uses 11,187 icon IDs in addition to the window artwork.
        if (format != 1 || sprites == null || sprites.isEmpty() || sprites.size() > 32768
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
        if (itemSprites == null || itemSprites.size() > 4096) throw new IllegalArgumentException("原物品图标对照表无效");
        itemSprites.forEach((item, sprite) -> {
            if (item == null || item.length() > 180 || !item.matches("[a-z0-9_.-]+:[a-z0-9_./-]+")
                    || item.contains("..") || sprite == null || !sprites.containsKey(sprite))
                throw new IllegalArgumentException("原物品图标引用无效");
        });
        if (martialCatalog == null) throw new IllegalArgumentException("缺少武学显示表");
        martialCatalog.validate(sprites);
    }
}
