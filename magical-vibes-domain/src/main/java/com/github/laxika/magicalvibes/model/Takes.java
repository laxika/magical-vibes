package com.github.laxika.magicalvibes.model;

/**
 * How many objects of one kind (permanents, hand cards or graveyard cards) a cost's payment may name: what a
 * {@link CostId} declares for its payments, and what the engine lists for each cost a cast may pay under its
 * {@link CostKey}.
 */
public enum Takes {

    /** None: the cost takes no object of this kind. */
    NONE,

    /** At most one. */
    ONE,

    /** Any number. */
    ANY;

    /** Whether a payment naming {@code count} objects of this kind fits. */
    public boolean allows(int count) {
        return switch (this) {
            case NONE -> count == 0;
            case ONE -> count <= 1;
            case ANY -> true;
        };
    }
}
