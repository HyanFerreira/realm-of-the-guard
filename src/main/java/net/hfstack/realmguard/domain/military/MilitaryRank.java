package net.hfstack.realmguard.domain.military;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringIdentifiable;

public enum MilitaryRank implements StringIdentifiable {
    RECRUIT("recruit"),
    SOLDIER("soldier"),
    ARCHER("archer"),
    VETERAN("veteran"),
    SERGEANT("sergeant"),
    CAPTAIN("captain"),
    ROYAL_GUARD("royal_guard"),
    MARSHAL("marshal");

    public static final Codec<MilitaryRank> CODEC = StringIdentifiable.createCodec(MilitaryRank::values);

    private final String id;

    MilitaryRank(String id) {
        this.id = id;
    }

    @Override
    public String asString() {
        return id;
    }
}
