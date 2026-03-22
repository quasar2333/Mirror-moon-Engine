package com.ultimate_kevin.mirror_moon_engine.skill.model;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;

import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

final class SkillEnumCodecs {

    private SkillEnumCodecs() {
    }

    static <E> Codec<E> byName(E[] values, Function<E, String> nameGetter) {
        Map<String, E> lookup = Arrays.stream(values)
                .collect(Collectors.toUnmodifiableMap(nameGetter, Function.identity()));
        return Codec.STRING.comapFlatMap(
                name -> {
                    E value = lookup.get(name);
                    if (value == null) {
                        return DataResult.error(() -> "Unknown enum value: " + name);
                    }
                    return DataResult.success(value);
                },
                nameGetter
        );
    }
}
