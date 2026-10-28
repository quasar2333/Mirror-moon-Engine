package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import java.io.ByteArrayInputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipInputStream;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Element;

/** Reads four constant mesh layers from the original facing PSS's embedded editor data.
 * Native emitter scheduling and material formulas are outside this reader.
 */
public record Jx3FacingProfile(String meshPath, float sizeX, float sizeY, float sizeZ,
                               float rotationY, Jx3SelectionCurves.Color color,
                               float translationX, float translationY, float translationZ,
                               float lifetimeSeconds, boolean resetUv) {
    public record Point(float x, float z) {}

    public Point point(Jx3StaticMesh.Vertex vertex, float bodyYaw, float units) {
        // Rotate the mesh inside its emitter, then place that emitter in the
        // target's local space. The native translation is not a mesh vertex:
        // rotating it again by -90 degrees puts the edge ornament beside the
        // fan. Mirror source Z when attaching to Minecraft's forward basis.
        double angle = Math.toRadians(-rotationY);
        // The source size values are percentages: -325.12 * 210 / 100
        // agrees with its original -682.752 mesh bound. Translation is in
        // source units, so it must not be multiplied by this percentage.
        float x = vertex.x() * sizeX / 100;
        float z = vertex.z() * sizeZ / 100;
        double placedX = (x * Math.cos(angle) + z * Math.sin(angle) + translationX) * units;
        double placedZ = (-x * Math.sin(angle) + z * Math.cos(angle) - translationZ) * units;
        double attachment = Math.toRadians(-bodyYaw);
        return new Point((float) (placedX * Math.cos(attachment) + placedZ * Math.sin(attachment)),
                (float) (-placedX * Math.sin(attachment) + placedZ * Math.cos(attachment)));
    }

    public float unitsForLength(Jx3StaticMesh mesh, float length) {
        float extent = 0;
        for (int i = 0; i < mesh.vertexCount(); i++) extent = Math.max(extent, -mesh.vertex(i).x() * sizeX / 100);
        if (!Float.isFinite(length) || length <= 0 || extent <= 0) throw invalid("面向模型范围");
        return length / extent;
    }

    public static Jx3FacingProfile read(byte[] original) throws Exception {
        return readLayers(original).get(0);
    }

    public static List<Jx3FacingProfile> readLayers(byte[] original) throws Exception {
        if (original == null || original.length < 32 || original.length > 4 * 1024 * 1024) throw invalid("面向PSS大小");
        var data = ByteBuffer.wrap(original).order(ByteOrder.LITTLE_ENDIAN);
        int primary = data.getInt(8), count = data.getInt(12);
        if (data.getInt(0) != 0x00524150 || data.getInt(4) != 0x10001 || count != 9
                || primary < 16 + count * 12 || primary > original.length - 8
                || data.getInt(primary) != 0x4b434150 || data.getInt(primary + 4) != original.length - primary - 8)
            throw invalid("面向PSS/编辑数据结构");
        int cursor = 16 + count * 12;
        for (int i = 0; i < count; i++) {
            int kind = data.getInt(16 + i * 12), offset = data.getInt(20 + i * 12), size = data.getInt(24 + i * 12);
            if (kind < 0 || kind > 2 || offset != cursor || size <= 0 || size > primary - offset) throw invalid("面向PSS分段边界");
            cursor = offset + size;
        }
        if (cursor != primary) throw invalid("面向PSS主体边界");
        byte[] xml;
        try (var zip = new ZipInputStream(new ByteArrayInputStream(original, primary + 8, original.length - primary - 8))) {
            var entry = zip.getNextEntry();
            if (entry == null || !entry.getName().equals("PSEF")) throw invalid("面向编辑数据名称");
            xml = zip.readNBytes(2 * 1024 * 1024 + 1);
            if (xml.length > 2 * 1024 * 1024 || zip.getNextEntry() != null) throw invalid("面向编辑数据边界");
        }
        var factory = DocumentBuilderFactory.newInstance();
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
        factory.setXIncludeAware(false);
        factory.setExpandEntityReferences(false);
        var root = factory.newDocumentBuilder().parse(new ByteArrayInputStream(xml)).getDocumentElement();
        var emitters = children(root, "Emitter");
        if (!root.getTagName().equals("DataStorage") || emitters.size() < 4 || emitters.size() > 5)
            throw invalid("面向编辑图层结构");
        // Hollow 30/90 keep one disabled editor layer. The compiled PSS has
        // only four material/emitter pairs; retain their active source order.
        if (emitters.stream().anyMatch(e -> !List.of("0", "1").contains(e.getAttribute("IsShowEmitter"))))
            throw invalid("面向图层启用标记");
        emitters = emitters.stream().filter(e -> e.getAttribute("IsShowEmitter").equals("1")).toList();
        if (emitters.size() != 4) throw invalid("面向四层结构");
        var layers = new ArrayList<Jx3FacingProfile>();
        for (var emitter : emitters) layers.add(layer(emitter));
        return List.copyOf(layers);
    }

    private static Jx3FacingProfile layer(Element base) {
        if (!List.of("箭头", "光").contains(base.getAttribute("Name")) || !base.getAttribute("FaceType").equals("Follow Emitter (Mesh)")
                || !base.getAttribute("BlendType").equals("InvsrcAlpha")) throw invalid("未核实的面向图层");
        String uvMode = base.getAttribute("UVMotionType");
        if (!List.of("Continue", "Reset").contains(uvMode)) throw invalid("未核实的面向UV时间模式");
        var life = children(module(base, "Particle LifeTime"), "Element");
        if (life.size() != 2 || !life.get(0).getAttribute("IsRandomized").equals("0")) throw invalid("面向寿命结构");
        var branches = children(life.get(0), "Element");
        if (branches.size() != 2) throw invalid("面向寿命分支");
        float lifetime = constant(branches.get(0));
        if (lifetime <= 0) throw invalid("面向粒子寿命");
        var size = children(module(base, "Particle Size"), "Element");
        if (size.size() != 2 || number(children(size.get(0), "PEVariant").get(0)) != 0) throw invalid("面向尺寸模式");
        float[] dimensions = randomizedVector(size.get(1), 3);
        for (float dimension : dimensions) if (dimension <= 0) throw invalid("面向尺寸");
        var rotation = children(module(base, "Emitter Rotation"), "Element");
        if (rotation.size() != 1) throw invalid("面向旋转结构");
        float[] angles = distributedVector(rotation.get(0), 3);
        if (angles[0] != 0 || angles[2] != 0) throw invalid("未支持的面向倾斜");
        float[] translation = {0, 0, 0};
        if (children(base, "Module").stream().anyMatch(e -> e.getAttribute("ModuleType").equals("Emitter Translation"))) {
            var parts = children(module(base, "Emitter Translation"), "Element");
            if (parts.size() != 2) throw invalid("面向平移结构");
            translation = randomizedVector(parts.get(0), 3);
            if (translation[1] != 0) throw invalid("未支持的面向高度位移");
        }
        var color = children(module(base, "Particle Color LifeTime"), "Element");
        if (color.size() != 1) throw invalid("面向颜色结构");
        float[] rgba = randomizedVector(color.get(0), 4);
        for (float value : rgba) if (value < 0 || value > 1) throw invalid("面向颜色范围");
        var type = module(base, "Particle Type");
        if (!type.getAttribute("ActiveType").equals("Particle Type Mesh")) throw invalid("面向模型模式");
        var meshType = children(type, "Element").stream().filter(e -> e.getAttribute("Type").equals("Particle Type Mesh")).findFirst().orElseThrow();
        var meshParts = children(meshType, "Element");
        int active = (int) number(children(meshParts.get(0), "PEVariant").get(0));
        var profiles = children(meshParts.get(1), "Element");
        if (active != 10 || profiles.size() != 12) throw invalid("未核实的面向模型配置");
        var path = children(children(profiles.get(active), "Element").get(0), "PEVariant").get(0).getAttribute("Value");
        if (!path.equalsIgnoreCase("data/source/other/hd特效/其他/mesh/j_角色箭头02.mesh")) throw invalid("面向原模型路径");
        return new Jx3FacingProfile(path, dimensions[0], dimensions[1], dimensions[2], angles[1],
                new Jx3SelectionCurves.Color(rgba[0], rgba[1], rgba[2], rgba[3]),
                translation[0], translation[1], translation[2], lifetime, uvMode.equals("Reset"));
    }

    private static Element module(Element emitter, String name) {
        // Original hollow variants retain disabled size presets next to the
        // one active preset. Their presence must not mask the enabled module.
        var modules = children(emitter, "Module").stream().filter(e -> e.getAttribute("ModuleType").equals(name) && e.getAttribute("Enable").equals("1")).toList();
        if (modules.size() != 1 || !modules.get(0).getAttribute("Enable").equals("1")) throw invalid("面向模块缺失：" + name);
        var values = children(modules.get(0), "EMData");
        if (values.size() != 1) throw invalid("面向模块结构");
        return values.get(0);
    }
    private static float[] randomizedVector(Element vector, int dimension) {
        var channels = children(vector, "Element");
        if (channels.size() != dimension) throw invalid("面向向量维度");
        float[] values = new float[dimension];
        for (int i = 0; i < dimension; i++) {
            var channel = channels.get(i);
            var branches = children(channel, "Element");
            if (!channel.getAttribute("IsRandomized").equals("0") || branches.size() != 2) throw invalid("未支持的随机面向参数");
            values[i] = constant(branches.get(0));
        }
        return values;
    }
    private static float[] distributedVector(Element vector, int dimension) {
        var channels = children(vector, "Element");
        if (channels.size() != dimension) throw invalid("面向旋转维度");
        float[] values = new float[dimension];
        for (int i = 0; i < dimension; i++) values[i] = constant(channels.get(i));
        return values;
    }
    private static float constant(Element distribution) {
        var keys = children(distribution, "KeyPoint");
        if (keys.size() != 1) throw invalid("未支持的面向参数动画");
        // A single editor key is constant even when its time was moved. The
        // original second layer's sole alpha key is at 764, not zero.
        long time = Long.parseLong(keys.get(0).getAttribute("Time"));
        if (time < 0 || time > 480000) throw invalid("面向常量时间");
        var values = children(keys.get(0), "Value");
        if (values.size() != 1) throw invalid("面向常量结构");
        return number(values.get(0));
    }
    private static float number(Element element) {
        float value = Float.parseFloat(element.getAttribute("Value"));
        if (!Float.isFinite(value) || Math.abs(value) > 10000) throw invalid("面向数值");
        return value;
    }
    private static List<Element> children(Element parent, String name) {
        var result = new ArrayList<Element>();
        for (var node = parent.getFirstChild(); node != null; node = node.getNextSibling())
            if (node instanceof Element element && element.getTagName().equals(name)) result.add(element);
        return result;
    }
    private static IllegalArgumentException invalid(String reason) { return new IllegalArgumentException(reason); }
}
