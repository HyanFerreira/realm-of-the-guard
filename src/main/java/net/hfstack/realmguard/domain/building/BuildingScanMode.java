package net.hfstack.realmguard.domain.building;

import com.mojang.serialization.Codec;

import java.util.Locale;

public enum BuildingScanMode {
    AUTOMATIC,
    MANUAL;

    public static final Codec<BuildingScanMode> CODEC = Codec.STRING.xmap(
            value -> valueOf(value.toUpperCase(Locale.ROOT)),
            value -> value.name().toLowerCase(Locale.ROOT)
    );
}
