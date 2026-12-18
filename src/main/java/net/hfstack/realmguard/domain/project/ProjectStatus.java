package net.hfstack.realmguard.domain.project;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringIdentifiable;

public enum ProjectStatus implements StringIdentifiable {
    OPEN("open"),
    FUNDED("funded"),
    COMPLETED("completed"),
    CANCELLED("cancelled");

    public static final Codec<ProjectStatus> CODEC = StringIdentifiable.createCodec(ProjectStatus::values);

    private final String id;

    ProjectStatus(String id) {
        this.id = id;
    }

    @Override
    public String asString() {
        return id;
    }
}
