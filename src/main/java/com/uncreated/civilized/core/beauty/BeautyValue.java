package com.uncreated.civilized.core.beauty;

public record BeautyValue(float value, int maxContribution) {
    public static final BeautyValue NONE = new BeautyValue(0, 0);
}
