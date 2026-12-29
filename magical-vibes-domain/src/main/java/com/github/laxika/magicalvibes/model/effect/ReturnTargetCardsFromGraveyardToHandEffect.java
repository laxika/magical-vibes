package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;

import java.util.Arrays;
import java.util.List;

/**
 * Returns target cards from a graveyard to their owner's hand, where the text does more with them than that. A plain
 * "return up to two target creature cards from your graveyard to your hand" is {@link PutCardsIntoHandEffect} over
 * {@link Subjects#targetGraveyardCards}.
 *
 * <ul>
 *   <li>{@link #fromOneGraveyard}: an activated ability's targets by their positions, beside a target of another of its
 *       effects ("return two target cards from an opponent's graveyard to their hand. Destroy target attacking
 *       creature").</li>
 *   <li>{@link #upToBargained}: "if this spell was bargained, you may put one of those cards with mana value 4 or less
 *       onto the battlefield instead of putting it into your hand". The cards leave the graveyard together, wherever
 *       each goes, so it is not a step for each place.</li>
 * </ul>
 *
 * @param filter                           which cards in your graveyard; {@code null} for any, and where the ability's
 *                                         own target filters say which
 * @param maxTargets                       how many may be chosen at most
 * @param targetGroups                     the positions of the ability's targets that are these cards, all of them in
 *                                         one graveyard; empty for cards the effect itself describes
 * @param bargainedBattlefieldMaxManaValue the greatest mana value a card put onto the battlefield instead may have;
 *                                         {@code null} for none
 */
public record ReturnTargetCardsFromGraveyardToHandEffect(CardPredicate filter, int maxTargets, List<Integer> targetGroups,
                                                         Integer bargainedBattlefieldMaxManaValue)
        implements TargetCardGroupEffect {

    public ReturnTargetCardsFromGraveyardToHandEffect {
        targetGroups = List.copyOf(targetGroups);
        if (bargainedBattlefieldMaxManaValue != null && bargainedBattlefieldMaxManaValue < 0) {
            throw new IllegalArgumentException("bargainedBattlefieldMaxManaValue cannot be negative");
        }
    }

    /** The cards an activated ability targets at the positions {@code targetGroups}, all from one graveyard. */
    public static ReturnTargetCardsFromGraveyardToHandEffect fromOneGraveyard(int... targetGroups) {
        return new ReturnTargetCardsFromGraveyardToHandEffect(null, targetGroups.length,
                Arrays.stream(targetGroups).boxed().toList(), null);
    }

    /**
     * Up to {@code maxTargets} cards of your graveyard, of which you may put one with mana value {@code maxManaValue} or
     * less onto the battlefield if the spell was bargained.
     */
    public static ReturnTargetCardsFromGraveyardToHandEffect upToBargained(CardPredicate filter, int maxTargets,
                                                                           int maxManaValue) {
        return new ReturnTargetCardsFromGraveyardToHandEffect(filter, maxTargets, List.of(), maxManaValue);
    }

    @Override
    public boolean targetGroupsMustShareGraveyard() {
        return !targetGroups.isEmpty();
    }

    /** Returns only its target cards, so with none chosen ("up to N", CR 601.2c) it does nothing. */
    @Override
    public boolean actsOnlyOnItsTargets() {
        return true;
    }

    /**
     * The target cards, in its controller's graveyard; none for an activated ability whose own target groups
     * ({@code targetGroups}) are these cards.
     */
    @Override
    public List<CardSubject.TargetGraveyardCards> graveyardTargets() {
        return targetGroups.isEmpty() ? List.of(CardSubject.TargetGraveyardCards.upTo(filter,
                GraveyardSearchScope.CONTROLLERS_GRAVEYARD, new Fixed(maxTargets))) : List.of();
    }
}
