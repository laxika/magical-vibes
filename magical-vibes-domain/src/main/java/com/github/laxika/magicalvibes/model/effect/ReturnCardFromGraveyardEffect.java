package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GraveyardChoiceDestination;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSharesCardTypeWithImprintedCardPredicate;
import java.util.List;
import lombok.Builder;

/**
 * "Return target [card] from a graveyard to your hand / to the battlefield": the card was targeted as the spell was
 * cast or the ability was put on the stack. A card nobody targets ("return this card", "return all", "return a card",
 * "at random") is {@link PutCardsOntoBattlefieldEffect}, {@link PutCardsIntoHandEffect} or
 * {@link PutCardsIntoLibraryEffect} of a {@link CardSubject}, and so is what happens to the returned card besides ("it
 * gains haste", "exile it at the beginning of the next end step", "attached to", "you gain life equal to"), with the
 * steps after them.
 *
 * <p>Use {@code ReturnCardFromGraveyardEffect.builder()} to construct instances. {@code destination} and
 * {@code targetGraveyard(true)} are required; {@code source} defaults to {@code CONTROLLERS_GRAVEYARD}, booleans to
 * {@code false}, objects to {@code null}.
 *
 * @param destination          where the returned card goes
 * @param filter               predicate restricting which graveyard cards qualify; {@code null} means any card
 * @param source               which graveyards the target may be in
 * @param targetGraveyard      always {@code true}
 * @param upTo                 {@code true} when the graveyard target is "up to one"
 * @param enterTapped          {@code true} if the returned permanent enters the battlefield tapped
 * @param underOwnersControl   {@code true} to put the returned card onto the battlefield under its owner's control
 *                             rather than the spell controller's
 * @param plusOneCounterCount  number of +1/+1 counters the returned permanent enters with ("returns ... with an
 *                             additional +1/+1 counter on it", "with X additional +1/+1 counters on it"), counted before
 *                             it enters, part of its one entry event (CR 122.6); {@code null} for none
 * @param enterWithCounter     when non-null, the returned permanent enters with {@link #enterWithCounterCount}
 *                             counters of that type (e.g. "with a finality counter on it");
 *                             only meaningful for {@code BATTLEFIELD}. Every counter field is an entry counter: "Return
 *                             it. Put a +1/+1 counter on it" is a separate event after the return, a
 *                             {@link PutCountersEffect} on {@link Subjects#returned()} in the next step (Miraculous
 *                             Recovery)
 * @param enterWithCounterCount number of {@link #enterWithCounter} counters to place; ignored when
 *                             {@code enterWithCounter} is null (defaults to {@code 0})
 * @param targetGroup          positional graveyard-card target group resolved by this effect, or
 *                             {@code -1} when the effect uses the ordinary target path
 */
@Builder(toBuilder = true)
public record ReturnCardFromGraveyardEffect(
        GraveyardChoiceDestination destination,
        CardPredicate filter,
        GraveyardSearchScope source,
        boolean targetGraveyard,
        boolean upTo,
        boolean enterTapped,
        boolean underOwnersControl,
        DynamicAmount plusOneCounterCount,
        CounterType enterWithCounter,
        int enterWithCounterCount,
        int targetGroup) implements TargetCardGroupEffect {

    public ReturnCardFromGraveyardEffect {
        if (!targetGraveyard) {
            throw new IllegalArgumentException("A card nobody targets is moved by a verb over a card subject");
        }
    }

    /**
     * Partial builder class providing default values. Booleans default to {@code false},
     * objects to {@code null}, and {@code source} to {@code CONTROLLERS_GRAVEYARD}.
     */
    public static class ReturnCardFromGraveyardEffectBuilder {

        private GraveyardSearchScope source = GraveyardSearchScope.CONTROLLERS_GRAVEYARD;
        private int targetGroup = -1;

        /** The returned permanent enters with this fixed number of +1/+1 counters. */
        public ReturnCardFromGraveyardEffectBuilder plusOneCounterCount(int count) {
            return plusOneCounterCount(new Fixed(count));
        }

        /** The returned permanent enters with {@code count} +1/+1 counters, counted before it enters. */
        public ReturnCardFromGraveyardEffectBuilder plusOneCounterCount(DynamicAmount count) {
            this.plusOneCounterCount = count;
            return this;
        }
    }

    /** "Up to one target card from your graveyard". */
    @Override
    public boolean hasOptionalTarget() {
        return upTo;
    }

    @Override
    public TargetSpec targetSpec() {
        // The declared scope is source(): it is the one place the own/opponent/all narrowing lives, so the kept
        // validator and every enumeration path read the same value. Include filter() here as well: this effect is
        // often wrapped in a cost/follow-up effect, where the class-specific validator is not visited.
        // The card exiled to pay Holistic Wisdom's cost is chosen after the ability is announced.
        // Its type is therefore a resolution condition, not a target restriction.
        TargetPredicate graveyardTarget = filter == null
                || filter instanceof CardSharesCardTypeWithImprintedCardPredicate
                ? TargetPredicates.graveyardCard(source)
                : TargetPredicates.graveyardCards(filter, source);
        if (targetGroup >= 0) {
            return TargetSpec.benign(TargetPredicates.anyOf(graveyardTarget, TargetPredicates.anyTarget()));
        }
        return TargetSpec.benign(graveyardTarget);
    }

    @Override
    public List<Integer> targetGroups() {
        return targetGroup < 0 ? List.of() : List.of(targetGroup);
    }
}
