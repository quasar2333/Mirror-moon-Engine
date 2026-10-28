package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;

/** A quoted intent over authored skill IDs. Original teaching IDs never cross this boundary. */
public record TalentRecommendation(UUID requestId, String heart, int plan, String selections, long cost,
                                   List<String> chosen, Map<String, Integer> revisions, boolean replaceShortcuts) {
    public static final int MAX_CHOICES = 48;
    public TalentRecommendation {
        chosen = List.copyOf(chosen); revisions = Map.copyOf(revisions);
        var expected = new HashSet<>(chosen); expected.add(heart);
        if (requestId == null || !SkillKungfu.identifier(heart) || plan < 1 || plan > 5
                || selections == null || !selections.matches("[a-f0-9]{64}") || cost < 0 || cost > MAX_CHOICES * 1_000_000_000L
                || chosen.isEmpty() || chosen.size() > MAX_CHOICES || new HashSet<>(chosen).size() != chosen.size()
                || chosen.stream().anyMatch(id -> !SkillKungfu.identifier(id)) || !revisions.keySet().equals(expected)
                || revisions.values().stream().anyMatch(value -> value < 0)) throw new IllegalArgumentException("奇穴推荐请求无效");
    }
    public static String fingerprint(Map<String, String> values) {
        if (values == null || values.size() > 4096) throw new IllegalArgumentException("奇穴快照无效");
        try {
            var digest = MessageDigest.getInstance("SHA-256");
            for (var entry : new TreeMap<>(values).entrySet()) {
                for (String value : List.of(entry.getKey(), entry.getValue())) {
                    var bytes = value.getBytes(StandardCharsets.UTF_8);
                    digest.update(ByteBuffer.allocate(4).putInt(bytes.length).array()); digest.update(bytes);
                }
            }
            return HexFormat.of().formatHex(digest.digest());
        } catch (NoSuchAlgorithmException unavailable) { throw new IllegalStateException(unavailable); }
    }
}
