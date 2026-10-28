package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import java.nio.charset.Charset;
import java.util.LinkedHashMap;
import java.util.Map;

/** Bounded reader for the position/alpha, single-step Once tweens in TrackingTip_Ani.ini. */
public final class Jx3Tween {
    public record Sample(double x, double y, double alpha) {
        public static final Sample IDENTITY = new Sample(0, 0, 1);
    }
    private record Track(double from, double to, double delay, double duration, double[] curve) {
        double at(double elapsed) {
            double t = elapsed < delay ? 0 : duration == 0 ? 1 : Math.min(1, (elapsed - delay) / duration);
            if (curve.length > 0) {
                double index = t * (curve.length - 1);
                int low = Math.min(curve.length - 1, (int) index), high = Math.min(curve.length - 1, low + 1);
                t = curve[low] + (curve[high] - curve[low]) * (index - low);
            }
            return from + (to - from) * t;
        }
    }
    private record Clip(double duration, Track x, Track y, Track alpha) {
        Sample at(double elapsed) {
            elapsed = Math.max(0, Math.min(duration, elapsed));
            return new Sample(x == null ? 0 : x.at(elapsed), y == null ? 0 : y.at(elapsed),
                    alpha == null ? 1 : alpha.at(elapsed) / 255);
        }
    }
    public static final Jx3Tween EMPTY = new Jx3Tween(Map.of());
    private final Map<String, Clip> clips;
    private Jx3Tween(Map<String, Clip> clips) { this.clips = Map.copyOf(clips); }

    public Sample sample(String name, double elapsedMillis) {
        if (!Double.isFinite(elapsedMillis)) throw new IllegalArgumentException("Invalid tween time");
        var clip = clips.get(name);
        return clip == null ? Sample.IDENTITY : clip.at(elapsedMillis);
    }
    public double duration(String name) { var clip = clips.get(name); return clip == null ? 0 : clip.duration(); }

    public static Jx3Tween read(byte[] bytes) {
        if (bytes.length == 0 || bytes.length > 65536) throw new IllegalArgumentException("Invalid original tween size");
        var sections = new LinkedHashMap<String, Map<String, String>>();
        Map<String, String> fields = null;
        for (String raw : new String(bytes, Charset.forName("GB18030")).split("[\r\n]+")) {
            String line = raw.strip();
            if (line.startsWith("[") && line.endsWith("]")) {
                String name = line.substring(1, line.length() - 1);
                if (!name.matches("[A-Za-z0-9_]{1,96}") || sections.containsKey(name) || sections.size() >= 128)
                    throw new IllegalArgumentException("Invalid original tween section");
                fields = new LinkedHashMap<>(); sections.put(name, fields);
            } else if (fields != null && !line.startsWith(";") && !line.startsWith("#")) {
                int equals = line.indexOf('=');
                if (equals > 0) fields.put(line.substring(0, equals).strip(), line.substring(equals + 1).strip());
            }
        }
        var clips = new LinkedHashMap<String, Clip>();
        for (var entry : sections.entrySet()) {
            var root = entry.getValue();
            if (!root.containsKey("StepCount")) continue;
            if (!root.getOrDefault("Type", "").equals("Tween") || !root.getOrDefault("TweenType", "").equals("Once")
                    || number(root, "StepCount", 0, 1) != 1)
                throw new IllegalArgumentException("Unsupported original tween profile");
            var step = sections.get(entry.getKey() + "_Step1");
            if (step == null) throw new IllegalArgumentException("Missing original tween step");
            for (String channel : new String[]{"Scale", "Rotate", "Size", "Distance"})
                if (number(step, channel + "Enable", 0, 1) != 0) throw new IllegalArgumentException("Unsupported tween channel");
            double duration = number(step, "TotalTime", 0, 60000);
            if(duration<=0)throw new IllegalArgumentException("Invalid original tween duration");
            boolean position = number(step, "PosEnable", 0, 1) == 1, alpha = number(step, "AlphaEnable", 0, 1) == 1;
            clips.put(entry.getKey(), new Clip(duration, position ? track(step, "Pos", "X", duration) : null,
                    position ? track(step, "Pos", "Y", duration) : null, alpha ? track(step, "Alpha", "", duration) : null));
        }
        if (clips.isEmpty()) throw new IllegalArgumentException("Missing original tween clips");
        return new Jx3Tween(clips);
    }
    private static Track track(Map<String, String> fields, String prefix, String axis, double total) {
        double from = number(fields, prefix + "From" + axis, 0, 8192), to = number(fields, prefix + "To" + axis, 0, 8192);
        double delay = number(fields, prefix + "DelayTime", 0, 60000), duration = number(fields, prefix + "Time", 0, 60000);
        if (delay < 0 || duration < 0 || delay + duration > total || prefix.equals("Alpha") && (from < 0 || from > 255 || to < 0 || to > 255))
            throw new IllegalArgumentException("Invalid original tween channel bounds");
        String raw = fields.getOrDefault(prefix + "Curve", "");
        double[] curve = new double[0];
        if (!raw.isBlank()) {
            String[] values = raw.split(",", -1);
            if (values.length < 2 || values.length > 256) throw new IllegalArgumentException("Invalid tween curve length");
            curve = new double[values.length];
            for (int i = 0; i < values.length; i++) {
                curve[i] = Double.parseDouble(values[i]);
                if (!Double.isFinite(curve[i]) || curve[i] < 0 || curve[i] > 1) throw new IllegalArgumentException("Invalid tween curve value");
            }
            if (curve[0] != 0 || curve[curve.length - 1] != 1) throw new IllegalArgumentException("Invalid tween curve endpoints");
        }
        return new Track(from, to, delay, duration, curve);
    }
    private static double number(Map<String, String> fields, String name, double fallback, double maximum) {
        double value = Double.parseDouble(fields.getOrDefault(name, Double.toString(fallback)));
        if (!Double.isFinite(value) || Math.abs(value) > maximum) throw new IllegalArgumentException("Invalid original tween number: " + name);
        return value;
    }
}
