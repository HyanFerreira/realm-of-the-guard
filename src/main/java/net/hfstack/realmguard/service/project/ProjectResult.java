package net.hfstack.realmguard.service.project;

import net.hfstack.realmguard.domain.project.SettlementProjectRecord;
import net.minecraft.text.Text;

import java.util.Objects;
import java.util.Optional;

public record ProjectResult(boolean succeeded, Text feedback, SettlementProjectRecord project) {
    public ProjectResult {
        Objects.requireNonNull(feedback, "feedback");
    }

    public Optional<SettlementProjectRecord> record() {
        return Optional.ofNullable(project);
    }

    public static ProjectResult success(Text feedback, SettlementProjectRecord project) {
        return new ProjectResult(true, feedback, Objects.requireNonNull(project, "project"));
    }

    public static ProjectResult failure(Text feedback) {
        return new ProjectResult(false, feedback, null);
    }
}
