package net.hfstack.realmguard.catalog;

import net.hfstack.realmguard.domain.building.BuildingScanMode;

import java.util.Locale;

public enum BuildingAllowedScanMode {
    AUTOMATIC,
    MANUAL,
    EITHER;

    public static BuildingAllowedScanMode parse(String value) {
        return valueOf(value.toUpperCase(Locale.ROOT));
    }

    public boolean permits(BuildingScanMode mode) {
        return this == EITHER || name().equals(mode.name());
    }
}
