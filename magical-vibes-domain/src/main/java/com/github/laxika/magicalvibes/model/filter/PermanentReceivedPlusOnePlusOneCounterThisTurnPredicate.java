package com.github.laxika.magicalvibes.model.filter;

public record PermanentReceivedPlusOnePlusOneCounterThisTurnPredicate(boolean byController)
        implements PermanentHistoryPredicate {

    public PermanentReceivedPlusOnePlusOneCounterThisTurnPredicate() {
        this(false);
    }
}
