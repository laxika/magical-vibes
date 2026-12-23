package com.github.laxika.magicalvibes.model.effect;

import java.util.UUID;

import com.github.laxika.magicalvibes.model.Ability;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

/**
 * Continuously grants a triggered ability to the permanents selected by {@code subject} (and,
 * for the multi-permanent scopes, {@code filter}). Added as a static ability.
 *
 * <p>{@code expirationCardId} names the exiled card a {@link Duration#WHILE_SOURCE_CARD_EXILED} grant depends on, or is
 * {@code null}.
 *
 * <p>{@code grantedAbility} is the granted ability — e.g. {@code (new TriggeredAbility(
 * Triggers.dealsDamageToOpponent(), new DrawCardEffect(1)), Subjects.sourceAndPaired())} for Tandem
 * Lookout's "each of those creatures has 'Whenever this creature deals damage to an opponent, draw
 * a card.'"
 *
 * <p>Unlike {@code GrantEffectToTargetEffect.untilEndOfTurn} the grant is not a one-shot
 * snapshot: it is recomputed by the layer system, so it turns on and off with its condition
 * (e.g. wrapped in {@code ConditionalEffect(new SourceIsPaired(), …)}).
 */
public record GrantTriggeredAbilityEffect(Ability grantedAbility,
                                          PermanentSubject subject,
                                          PermanentPredicate filter,
                                          UUID expirationCardId,
                                          CardEffect sameAbilityEarlierPart) implements SameAbilityPart {

    public GrantTriggeredAbilityEffect(Ability grantedAbility, PermanentSubject subject, PermanentPredicate filter,
                                       UUID expirationCardId) {
        this(grantedAbility, subject, filter, expirationCardId, null);
    }

    /** The grant of {@code grantedAbility}. */
    public GrantTriggeredAbilityEffect(Ability grantedAbility, PermanentSubject subject) {
        this(grantedAbility, subject, null, null);
    }

    /** The grant of {@code grantedAbility} to the permanents {@code filter} matches. */
    public GrantTriggeredAbilityEffect(Ability grantedAbility, PermanentSubject subject, PermanentPredicate filter) {
        this(grantedAbility, subject, filter, null);
    }

    /**
     * A floating grant that lasts for as long as the card {@code expirationCardId} remains exiled
     * ({@link Duration#WHILE_SOURCE_CARD_EXILED}): cipher's "for as long as this card is encoded on that creature"
     * (CR 702.99a, 702.99c).
     */
    public static GrantTriggeredAbilityEffect whileCardExiled(Ability grantedAbility, UUID expirationCardId) {
        return new GrantTriggeredAbilityEffect(grantedAbility, Subjects.target(), null, expirationCardId);
    }

    /**
     * This static grant as a later part of the same ability as {@code earlierPart} (see {@link SameAbilityPart}): a
     * station band's or a celebration ability's other abilities.
     */
    public GrantTriggeredAbilityEffect partOfSameAbilityAs(CardEffect earlierPart) {
        return new GrantTriggeredAbilityEffect(grantedAbility, subject, filter, expirationCardId, earlierPart);
    }

    /**
     * Whether the granted ability is ward: "Whenever this permanent becomes the target of a spell or ability an
     * opponent controls, counter that spell or ability unless that player pays [cost]" (CR 702.21a). A permanent that
     * loses ward loses it. A granted ability with exactly these words is always worded as ward; a printed "counter it
     * unless" ability that isn't ward is no grant and never asked.
     */
    public boolean grantsWard() {
        return grantedAbility instanceof TriggeredAbility ability
                && ability.hasWatchedTrigger(Triggers.becomesTargetOfOpponentSpellOrAbility())
                && ability.effects().size() == 1
                && ability.effects().getFirst().effect() instanceof UnlessPaysEffect unless
                && unless.ifNotPaid() instanceof CounterSpellEffect;
    }
}
