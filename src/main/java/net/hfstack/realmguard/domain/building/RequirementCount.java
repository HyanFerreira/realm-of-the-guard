package net.hfstack.realmguard.domain.building;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.Objects;

public record RequirementCount(String requirement, int required, int observed) {
    public static final Codec<RequirementCount> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("requirement").forGetter(RequirementCount::requirement),
            Codec.INT.fieldOf("required").forGetter(RequirementCount::required),
            Codec.INT.fieldOf("observed").forGetter(RequirementCount::observed)
    ).apply(instance, RequirementCount::new));

    public RequirementCount {
        requirement = Objects.requireNonNull(requirement, "requirement");
        if (requirement.isBlank() || required < 1 || observed < 0) {
            throw new IllegalArgumentException("Invalid building requirement count");
        }
    }

    public boolean fulfilled() {
        return observed >= required;
    }
}
