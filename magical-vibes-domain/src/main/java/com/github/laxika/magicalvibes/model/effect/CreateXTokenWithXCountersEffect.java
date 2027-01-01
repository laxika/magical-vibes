package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;


/**
 * Creates one token from a template and puts a dynamic number of counters on it. When
 * {@code entersWithCounters} is set ("the token enters with X +1/+1 counters on it") the amount is
 * evaluated before the token exists and the counters are on it as it enters, so enters-the-battlefield
 * triggers that look at its power see them; only {@link CounterType#PLUS_ONE_PLUS_ONE} is supported.
 */
public record CreateXTokenWithXCountersEffect(
        CreateTokenEffect tokenTemplate,
        DynamicAmount counterAmount,
        CounterType counterType,
        boolean entersWithCounters
) implements CardEffect, TokenCreatingEffect {

    @Override
    public DynamicAmount tokenAmount() {
        return tokenTemplate.amount();
    }

    @Override
    public CardType tokenType() {
        return tokenTemplate.tokenType();
    }

    @Override
    public int tokenPower() {
        return tokenTemplate.tokenPower();
    }

    @Override
    public int tokenToughness() {
        return tokenTemplate.tokenToughness();
    }

    public CreateXTokenWithXCountersEffect(CreateTokenEffect tokenTemplate, DynamicAmount counterAmount,
                                           CounterType counterType) {
        this(tokenTemplate, counterAmount, counterType, false);
    }
}
