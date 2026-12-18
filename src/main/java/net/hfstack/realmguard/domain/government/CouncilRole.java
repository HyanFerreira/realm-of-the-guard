package net.hfstack.realmguard.domain.government;

import com.mojang.serialization.Codec;
import net.minecraft.util.Identifier;
import net.minecraft.util.StringIdentifiable;

import java.util.Set;

public enum CouncilRole implements StringIdentifiable {
    PROVISIONS("provisions", Set.of("farmer", "butcher")),
    ARMAMENTS("armaments", Set.of("armorer", "weaponsmith")),
    RECORDS("records", Set.of("librarian")),
    CEREMONIES("ceremonies", Set.of("cleric")),
    EXPANSION("expansion", Set.of("cartographer")),
    WORKS("works", Set.of("mason"));

    public static final Codec<CouncilRole> CODEC = StringIdentifiable.createCodec(CouncilRole::values);

    private final String id;
    private final Set<String> professionPaths;

    CouncilRole(String id, Set<String> professionPaths) {
        this.id = id;
        this.professionPaths = professionPaths;
    }

    public boolean accepts(Identifier professionId) {
        return professionId.getNamespace().equals("minecraft") && professionPaths.contains(professionId.getPath());
    }

    @Override
    public String asString() {
        return id;
    }
}
