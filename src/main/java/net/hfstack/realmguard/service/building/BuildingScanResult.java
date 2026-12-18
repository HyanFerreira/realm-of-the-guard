package net.hfstack.realmguard.service.building;

import net.minecraft.text.Text;

import java.util.Objects;
import java.util.Optional;

public record BuildingScanResult(BuildingScanOutcome outcome, BuildingScanCandidate candidate, Text feedback) {
    public BuildingScanResult {
        Objects.requireNonNull(outcome, "outcome");
        Objects.requireNonNull(feedback, "feedback");
    }

    public boolean succeeded() {
        return outcome == BuildingScanOutcome.SUCCESS;
    }

    public Optional<BuildingScanCandidate> candidateOptional() {
        return Optional.ofNullable(candidate);
    }

    public static BuildingScanResult success(BuildingScanCandidate candidate, Text feedback) {
        return new BuildingScanResult(BuildingScanOutcome.SUCCESS, Objects.requireNonNull(candidate), feedback);
    }

    public static BuildingScanResult failure(BuildingScanOutcome outcome, Text feedback) {
        if (outcome == BuildingScanOutcome.SUCCESS) {
            throw new IllegalArgumentException("Use success for successful building scans");
        }
        return new BuildingScanResult(outcome, null, feedback);
    }
}
