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
 * Unified effect for returning one or more cards from a graveyard to the controller's hand or
 * battlefield. Handles all graveyard-return patterns: choose one, return all, pre-targeted,
 * cross-graveyard search. What happens to the returned card besides ("it gains haste", "exile it at the beginning of
 * the next end step", "attached to", "you gain life equal to") is said with {@link PutCardsOntoBattlefieldEffect} or
 * {@link PutCardsIntoHandEffect} and the steps after them, not here.
 *
 * <p>Resolution is handled by {@code ReturnCardFromGraveyardEffectHandler}, which selects one of
 * three paths:</p>
 * <ol>
 *   <li><b>Pre-targeted</b> — the card was targeted during casting or ability activation
 *       ({@link #targetGraveyard} is {@code true} and the stack entry has a graveyard target).</li>
 *   <li><b>Return all</b> — returns every matching card without player choice
 *       ({@link #returnAll} is {@code true}).</li>
 *   <li><b>Search and choose</b> — prompts the controller to pick a card at resolution time.
 *       Searches either the controller's graveyard or all graveyards based on {@link #source}.</li>
 *   <li><b>Return at random</b> — returns a random matching card from the controller's graveyard
 *       without player choice ({@link #returnAtRandom} is {@code true}).</li>
 * </ol>
 *
 * <p>Use {@code ReturnCardFromGraveyardEffect.builder()} to construct instances. Only
 * {@code destination} is required; all other fields have sensible defaults ({@code source}
 * defaults to {@code CONTROLLERS_GRAVEYARD}, booleans to {@code false}, objects to {@code null}).</p>
 *
 * @param destination          where the returned card goes — {@code HAND} or {@code BATTLEFIELD}
 * @param filter               predicate restricting which graveyard cards qualify (e.g.
 *                             {@code CardTypePredicate(CREATURE)}, {@code CardSubtypePredicate(EQUIPMENT)});
 *                             {@code null} means any card
 * @param source               which graveyards to search — {@code CONTROLLERS_GRAVEYARD} (default),
 *                             {@code ALL_GRAVEYARDS}, or {@code OPPONENT_GRAVEYARD}
 * @param targetGraveyard      {@code true} if the card in the graveyard is targeted at cast/activation
 *                             time (enables {@link #canTargetGraveyard()}); {@code false} if the choice
 *                             happens at resolution time
 * @param upTo                 {@code true} when the graveyard target is "up to one" (optional at cast time,
 *                             e.g. Yawgmoth's Vile Offering). Default {@code false} means the graveyard
 *                             target is mandatory (e.g. Raise Dead, Crawl from the Cellar) even when the
 *                             spell also has optional permanent target groups
 * @param mandatory            {@code true} when a resolution-time graveyard choice cannot be declined
 * @param returnAll            {@code true} to return all matching cards without player choice;
 *                             {@code false} to let the controller pick one
 * @param enterTapped          {@code true} if the returned permanent enters the battlefield tapped
 *                             (e.g. Reassembling Skeleton)
 * @param underOwnersControl   {@code true} to put each returned card onto the battlefield under
 *                             its owner's control (the player whose graveyard it was in) rather
 *                             than the spell controller's control (e.g. Open the Vaults)
 * @param returnAtRandom       {@code true} to return a random matching card instead of letting
 *                             the controller choose (e.g. Charmbreaker Devils)
 * @param randomCount          when {@link #returnAtRandom} is {@code true}, the number of random
 *                             cards to return (defaults to {@code 1}); capped at the number of
 *                             matching cards available (e.g. Make a Wish returns 2 at random)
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
 * @param cards                with {@link #returnAll}, the cards to return instead of every matching card of the
 *                             searched graveyards: "return each card put into a graveyard this way" is
 *                             {@code Subjects.cardsThisWay(StepKind.DESTROY)} after the destroy step (each of those
 *                             cards still in a graveyard and matching {@link #filter} returns); {@code null} for the
 *                             searched graveyards
 */
@Builder(toBuilder = true)
public record ReturnCardFromGraveyardEffect(
        GraveyardChoiceDestination destination,
        CardPredicate filter,
        GraveyardSearchScope source,
        boolean targetGraveyard,
        boolean mandatory,
        boolean upTo,
        boolean returnAll,
        boolean enterTapped,
        boolean underOwnersControl,
        boolean returnAtRandom,
        int randomCount,
        DynamicAmount plusOneCounterCount,
        CounterType enterWithCounter,
        int enterWithCounterCount,
        int targetGroup,
        CardSubject cards) implements TargetCardGroupEffect {

    public ReturnCardFromGraveyardEffect {
        if (cards != null && !returnAll) {
            throw new IllegalArgumentException("A card subject names the cards a return-all returns");
        }
    }

    /**
     * Partial builder class providing default values. Booleans default to {@code false},
     * objects to {@code null}, and {@code source} to {@code CONTROLLERS_GRAVEYARD}.
     */
    public static class ReturnCardFromGraveyardEffectBuilder {

        private GraveyardSearchScope source = GraveyardSearchScope.CONTROLLERS_GRAVEYARD;
        private int randomCount = 1;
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
        return targetGraveyard && upTo;
    }

    @Override
    public TargetSpec targetSpec() {
        // Only the targeted-graveyard variant participates in cast/activation-time targeting; the
        // resolution-time variants pick their card later. The declared scope is source(): it is the
        // one place the own/opponent/all narrowing lives, so the kept validator and every
        // enumeration path read the same value. Include filter() here as well: this effect is often
        // wrapped in a cost/follow-up effect, where the class-specific validator is not visited.
        if (!targetGraveyard) {
            return TargetSpec.NONE;
        }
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
