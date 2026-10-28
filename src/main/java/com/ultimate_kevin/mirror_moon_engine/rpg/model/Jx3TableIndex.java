package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Indexes original item tables without retaining hundreds of thousands of decoded rows. */
public final class Jx3TableIndex {
    private static final int MAX_BYTES = 64 * 1024 * 1024;
    private static final int MAX_ID = 1_000_000;
    private final byte[] bytes;
    private final Charset charset;
    private final List<String> columns;
    private int[] starts = new int[1024], lengths = new int[1024];
    private int size;

    public Jx3TableIndex(InputStream input, Charset charset, String identityColumn) throws IOException {
        this.charset = charset;
        bytes = input.readNBytes(MAX_BYTES + 1);
        if (bytes.length > MAX_BYTES) throw new IllegalArgumentException("Original table exceeds the read limit");
        int start = 0;
        boolean quoted = false, fieldStart = true;
        List<String> header = null;
        for (int i = 0; i <= bytes.length; i++) {
            int value = i == bytes.length ? '\n' : bytes[i] & 255;
            if (value == '"') {
                if (quoted && i + 1 < bytes.length && bytes[i + 1] == '"') { i++; continue; }
                if (quoted || fieldStart) quoted = !quoted;
                fieldStart = false;
            } else if (!quoted && value == '\t') fieldStart = true;
            else if (!quoted && value == '\n') {
                int end = i;
                if (end > start && bytes[end - 1] == '\r') end--;
                if (end > start) {
                    if (header == null) {
                        header = fields(new String(bytes, start, end - start, charset));
                        if (header.isEmpty() || !header.get(0).equals(identityColumn)
                                || header.stream().distinct().count() != header.size())
                            throw new IllegalArgumentException("Unexpected original table columns");
                    } else index(start, end - start);
                }
                start = i + 1; fieldStart = true;
            } else fieldStart = false;
        }
        if (quoted || header == null) throw new IllegalArgumentException("Truncated original table");
        columns = List.copyOf(header);
    }

    private void index(int offset, int length) {
        int end = offset;
        while (end < offset + length && bytes[end] != '\t') end++;
        String identity = new String(bytes, offset, end - offset, java.nio.charset.StandardCharsets.US_ASCII);
        if (identity.length() > 1 && identity.charAt(0) == '"' && identity.charAt(identity.length() - 1) == '"')
            identity = identity.substring(1, identity.length() - 1);
        if (!identity.matches("[0-9]{1,7}")) throw new IllegalArgumentException("Invalid original table identity");
        int id = Integer.parseInt(identity);
        if (id > MAX_ID) throw new IllegalArgumentException("Original table identity exceeds the bound");
        if (id >= starts.length) {
            int capacity = Math.min(MAX_ID + 1, Math.max(id + 1, starts.length * 2));
            starts = Arrays.copyOf(starts, capacity); lengths = Arrays.copyOf(lengths, capacity);
        }
        if (lengths[id] != 0) throw new IllegalArgumentException("Duplicate original table identity: " + id);
        starts[id] = offset; lengths[id] = length; size++;
    }

    public int size() { return size; }
    public List<String> columns() { return columns; }
    public Map<String, String> row(int id) {
        if (id < 0 || id >= lengths.length || lengths[id] == 0) return Map.of();
        var values = fields(new String(bytes, starts[id], lengths[id], charset));
        if (values.size() != columns.size()) throw new IllegalArgumentException("Original table row has different columns: " + id);
        var result = new LinkedHashMap<String, String>();
        for (int i = 0; i < columns.size(); i++) result.put(columns.get(i), values.get(i));
        return Map.copyOf(result);
    }

    static List<String> fields(String text) {
        var values = new ArrayList<String>(); var field = new StringBuilder();
        boolean quoted = false, fieldStart = true;
        for (int i = 0; i < text.length(); i++) {
            char value = text.charAt(i);
            if (value == '"' && (quoted || fieldStart)) {
                if (quoted && i + 1 < text.length() && text.charAt(i + 1) == '"') {field.append('"'); i++;}
                else quoted = !quoted;
                fieldStart = false;
            } else if (!quoted && value == '\t') {
                values.add(field.toString()); field.setLength(0); fieldStart = true;
            } else {field.append(value); fieldStart = false;}
        }
        if (quoted) throw new IllegalArgumentException("Truncated quoted original field");
        values.add(field.toString()); return values;
    }
}
