package net.hfstack.realmguard.service.building;

public enum BuildingScanOutcome {
    SUCCESS,
    NO_SETTLEMENT,
    NOT_RULER,
    START_BLOCKED,
    LEAKED,
    LIMIT_EXCEEDED,
    OUTSIDE_TERRITORY,
    OVERLAP,
    UNKNOWN_TYPE,
    SCAN_MODE_NOT_ALLOWED,
    VOLUME_OUT_OF_RANGE,
    REQUIREMENTS_MISSING,
    PREVIEW_MISSING
}
