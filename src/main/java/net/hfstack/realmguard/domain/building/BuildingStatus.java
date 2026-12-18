package net.hfstack.realmguard.domain.building;

import com.mojang.serialization.Codec;

import java.util.Locale;

public enum BuildingStatus {
    ACTIVE,
    INOPERABLE;

    public static final Codec<BuildingStatus> CODEC = Codec.STRING.xmap(
            value -> valueOf(value.toUpperCase(Locale.ROOT)),
            value -> value.name().toLowerCase(Locale.ROOT)
    );
}
