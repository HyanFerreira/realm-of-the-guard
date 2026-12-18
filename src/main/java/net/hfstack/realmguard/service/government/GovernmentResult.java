package net.hfstack.realmguard.service.government;

import net.minecraft.text.Text;

import java.util.Objects;

public record GovernmentResult(boolean succeeded, Text feedback) {
    public GovernmentResult {
        Objects.requireNonNull(feedback, "feedback");
    }

    public static GovernmentResult success(Text feedback) {
        return new GovernmentResult(true, feedback);
    }

    public static GovernmentResult failure(Text feedback) {
        return new GovernmentResult(false, feedback);
    }
}
