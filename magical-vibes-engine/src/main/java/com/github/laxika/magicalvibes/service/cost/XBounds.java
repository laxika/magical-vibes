package com.github.laxika.magicalvibes.service.cost;

/**
 * The least and the most the X of a cost may be ({@link CostHandler#xBounds}); {@code life} when it is paid in life.
 */
public record XBounds(int minimum, int maximum, boolean life) {

    /** The bounds of an X paid with objects or counters. */
    public XBounds(int minimum, int maximum) {
        this(minimum, maximum, false);
    }

    /** The bounds of an X both these and {@code other} bound. */
    public XBounds within(XBounds other) {
        return new XBounds(Math.max(minimum, other.minimum), Math.min(maximum, other.maximum), life || other.life);
    }
}
