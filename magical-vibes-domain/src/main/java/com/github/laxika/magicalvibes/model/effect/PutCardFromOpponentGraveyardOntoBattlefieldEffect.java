package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;

/**
 * Puts a targeted card from an opponent's graveyard onto the battlefield under the controller's
 * control (tapped when {@code tapped=true}). The target must match {@link #filter}; when
 * {@link #requireManaValueEqualsX} is {@code true} its mana value must also equal the spell/ability's
 * X value, and after resolution that opponent mills X cards (Geth, Lord of the Vault). Ashen Powder
 * uses a plain creature filter with no mana-value constraint and no mill. A non-null
 * {@link #maxManaValue} adds an evaluated maximum mana-value restriction.
 */
public record PutCardFromOpponentGraveyardOntoBattlefieldEffect(
        boolean tapped, CardPredicate filter, boolean requireManaValueEqualsX,
        DynamicAmount maxManaValue, boolean upTo, boolean checkManaValueOnlyOnResolution) implements CardEffect {

    public PutCardFromOpponentGraveyardOntoBattlefieldEffect(boolean tapped, CardPredicate filter,
            boolean requireManaValueEqualsX, DynamicAmount maxManaValue, boolean upTo) {
        this(tapped, filter, requireManaValueEqualsX, maxManaValue, upTo, false);
    }

    public PutCardFromOpponentGraveyardOntoBattlefieldEffect() {
        this(false);
    }

    public PutCardFromOpponentGraveyardOntoBattlefieldEffect(boolean tapped) {
        this(tapped,
                new CardAnyOfPredicate(List.of(
                        new CardTypePredicate(CardType.ARTIFACT),
                        new CardTypePredicate(CardType.CREATURE))),
                true, null, false);
    }

    public PutCardFromOpponentGraveyardOntoBattlefieldEffect(
            boolean tapped, CardPredicate filter, boolean requireManaValueEqualsX) {
        this(tapped, filter, requireManaValueEqualsX, null, false);
    }

    public PutCardFromOpponentGraveyardOntoBattlefieldEffect(
            boolean tapped, CardPredicate filter, boolean requireManaValueEqualsX,
            DynamicAmount maxManaValue) {
        this(tapped, filter, requireManaValueEqualsX, maxManaValue, false);
    }

    /** "Up to one target card from an opponent's graveyard". */
    @Override
    public boolean hasOptionalTarget() {
        return upTo;
    }

    @Override public TargetSpec targetSpec() {
        return TargetSpec.benign(TargetPredicates.graveyardCards(filter, GraveyardSearchScope.OPPONENT_GRAVEYARD));
    }
}
