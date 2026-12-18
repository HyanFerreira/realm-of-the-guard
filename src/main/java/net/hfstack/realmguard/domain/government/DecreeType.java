package net.hfstack.realmguard.domain.government;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringIdentifiable;

public enum DecreeType implements StringIdentifiable {
    MILITARY_SERVICE("military_service", CouncilRole.ARMAMENTS, -5),
    FESTIVAL("festival", CouncilRole.CEREMONIES, 10);

    public static final Codec<DecreeType> CODEC = StringIdentifiable.createCodec(DecreeType::values);

    private final String id;
    private final CouncilRole requiredRole;
    private final int loyaltyDelta;

    DecreeType(String id, CouncilRole requiredRole, int loyaltyDelta) {
        this.id = id;
        this.requiredRole = requiredRole;
        this.loyaltyDelta = loyaltyDelta;
    }

    public CouncilRole requiredRole() {
        return requiredRole;
    }

    public int loyaltyDelta() {
        return loyaltyDelta;
    }

    @Override
    public String asString() {
        return id;
    }
}
