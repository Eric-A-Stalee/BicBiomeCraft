package com.bicbiomecraft.data;

/**
 * Result of zone boundary blending at a world position.
 *
 * When a position is deep inside a zone region, {@code secondary} is null and
 * {@code blendRatio} is 0. When near a zone boundary, {@code secondary} is the
 * neighboring zone type and {@code blendRatio} indicates how much of the neighbor
 * should bleed in (0.0 = pure primary, approaching 0.5 = half-half at the boundary).
 *
 * Used by {@link ZoneResolver#getZoneWithBlend} to produce gradual transitions
 * between zone regions instead of hard cutovers.
 */
public class ZoneBlendResult {

    private final ZoneType primary;
    private final ZoneType secondary;
    private final double blendRatio;

    public ZoneBlendResult(ZoneType primary, ZoneType secondary, double blendRatio) {
        this.primary = primary;
        this.secondary = secondary;
        this.blendRatio = blendRatio;
    }

    /** The zone type that owns this region. */
    public ZoneType primary() {
        return primary;
    }

    /** The neighboring zone type bleeding in, or null if deep inside a region. */
    public ZoneType secondary() {
        return secondary;
    }

    /**
     * Blend ratio: 0.0 = pure primary, up to ~0.5 = right at the boundary.
     * In the transition strip, this determines the probability that a given
     * column uses the secondary zone's surface instead of the primary's.
     */
    public double blendRatio() {
        return blendRatio;
    }

    /** Whether this position is in a transition strip between two zones. */
    public boolean isBlending() {
        return secondary != null && blendRatio > 0.01;
    }
}
