package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GraveyardChoiceDestination;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSharesCardTypeWithImprintedCardPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import java.util.List;
import java.util.Set;
import lombok.Builder;

/**
 * Unified effect for returning one or more cards from a graveyard to the controller's hand or
 * battlefield. Handles all graveyard-return patterns: choose one, return all, pre-targeted,
 * cross-graveyard search, aura attachment, equipment attachment to source, and life gain.
 *
 * <p>Resolution is handled by {@code ReturnCardFromGraveyardEffectHandler}, which selects one of
 * three paths:</p>
 * <ol>
 *   <li><b>Pre-targeted</b> — the card was targeted during casting or ability activation
 *       ({@link #targetGraveyard} is {@code true} and the stack entry has a graveyard target).
 *       Supports optional aura attachment via {@link #attachmentTarget}.</li>
 *   <li><b>Return all</b> — returns every matching card without player choice
 *       ({@link #returnAll} is {@code true}). Optionally restricted to cards that entered the
 *       graveyard from the battlefield this turn via {@link #thisTurnOnly}.</li>
 *   <li><b>Search and choose</b> — prompts the controller to pick a card at resolution time.
 *       Searches either the controller's graveyard or all graveyards based on {@link #source}.
 *       Supports optional attachment of an Equipment via {@link #attachTo}.</li>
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
 * @param thisTurnOnly         {@code true} to restrict returned cards to <b>creature</b> cards put into the
 *                             graveyard from the battlefield this turn (e.g. Faith's Reward, No Rest for the
 *                             Wicked), read from the turn's history ({@code DepartureHistory}); only
 *                             meaningful when {@link #returnAll} is {@code true}
 * @param fromBattlefieldThisTurn {@code true} to restrict returned cards to <b>all</b> cards (any type) put
 *                             into the graveyard from the battlefield this turn (e.g. Twilight Shepherd);
 *                             read from the turn's history ({@code DepartureHistory}); only
 *                             meaningful when {@link #returnAll} is {@code true}
 * @param targetPutIntoGraveyardFromBattlefieldThisTurn {@code true} to restrict the <b>targeted</b>
 *                             graveyard card to one that was put into that graveyard from the battlefield
 *                             this turn (e.g. Grim Return, Salvager of Ruin), read from the turn's
 *                             history ({@code DepartureHistory}); only meaningful when
 *                             {@link #targetGraveyard} is {@code true}
 * @param attachmentTarget     when non-null, the returned card (typically an Aura) is attached to a
 *                             permanent matching this predicate after entering the battlefield; for a
 *                             single return, the controller chooses the permanent (e.g. Nomad Mythmaker),
 *                             while a mass return attaches each matching card when possible and leaves
 *                             cards with no legal attachment in the graveyard
 * @param gainLifeEqualToManaValue {@code true} if the controller gains life equal to the returned
 *                             card's mana value after it is returned (e.g. Razor Hippogriff)
 * @param attachTo             the permanent the returned card is attached to ("attached to this creature":
 *                             {@code source()}; "attached to that token": {@code triggering()}), or {@code null}. On the
 *                             search-and-choose path the controller gets a second "you may" prompt and the
 *                             equipment enters the battlefield first. On the pre-targeted Equipment path the
 *                             Equipment attaches without a prompt.
 *                             On the pre-targeted Aura battlefield path attachment is mandatory and prompt-free —
 *                             the Aura enters already attached to it, and the ability fizzles when
 *                             it is gone or the Aura can't legally enchant it (Hakim, Loreweaver)
 * @param grantHaste           {@code true} to grant haste to the permanent when it enters the battlefield
 *                             (e.g. Postmortem Lunge)
 *                             ({@link #hasteUntilEndOfTurn} limits it to this turn)
 * @param grantKeywords        keywords granted indefinitely to the returned permanent (e.g. Kheru
 *                             Lich Lord)
 * @param exileAtEndStep       {@code true} to schedule the permanent for exile at the beginning of the
 *                             next end step (Unearth, Postmortem Lunge, Shallow Grave). Unearth's extra
 *                             "exile it instead if it would leave the battlefield" clause is the separate
 *                             {@link #exileIfLeavesBattlefield} flag — Shallow Grave has no such clause
 * @param exileAtYourNextEndStep {@code true} to schedule the permanent for exile at the beginning of
 *                             its controller's next end step (e.g. Coalstoke Gearhulk)
 * @param sacrificeAtEndStep   {@code true} to schedule the permanent for sacrifice at the beginning of the
 *                             next end step (Apprentice Necromancer)
 * @param requiresManaValueEqualsX {@code true} to restrict targeting to cards whose mana value equals
 *                             the spell's X value (e.g. Postmortem Lunge)
 * @param requiresManaValueAtMostX {@code true} to restrict targeting to cards whose mana value is
 *                             less than or equal to the spell's X value (e.g. Profane Command)
 * @param grantColor           when non-null, permanently grants this color to the returned creature
 *                             "in addition to its other colors" (e.g. Rise from the Grave)
 * @param grantSubtype         when non-null, permanently grants this subtype to the returned creature
 *                             "in addition to its other types" (e.g. Rise from the Grave)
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
 * @param enterAttacking       {@code true} if the returned permanent enters the battlefield attacking
 *                             (e.g. Warcry Phoenix); typically combined with {@link #enterTapped}
 * @param maxManaValueEqualsLifeGainedThisTurn {@code true} to restrict targeting to graveyard cards
 *                             whose mana value is less than or equal to the amount of life the
 *                             controller gained this turn (e.g. Moseo, Vein's New Dean); the cap is
 *                             read from {@code GameData.getLifeGainedThisTurn} at target-selection time
 * @param exileIfLeavesBattlefield {@code true} to set the permanent's exile-if-leaves-battlefield
 *                             replacement (e.g. Dreams of the Dead — "If the creature would leave the
 *                             battlefield, exile it instead of putting it anywhere else"; also Unearth's
 *                             CR 702.84a rider, where it pairs with {@link #exileAtEndStep}). The replacement
 *                             comes from this effect, not from an ability of the permanent, so it survives the
 *                             permanent losing its abilities. When the permanent instead <em>gains</em> the
 *                             ability ("It gains 'If this creature would leave the battlefield, exile it
 *                             instead …'", Geth, Thane of Contracts), grant
 *                             {@code ExileIfLeavesBattlefieldEffect.grantedToReturned()} through
 *                             {@link #battlefieldEffectGrants}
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
 * @param dynamicMaxManaValue dynamic mana-value limit of the target. A death trigger's is evaluated as its
 *                             target is chosen, against the object that died as it last existed (Kodama of the
 *                             Center Tree's soulshift X), and the stack entry keeps it
 *                             ({@code StackEntry.graveyardTargetMaxManaValue}); otherwise it is evaluated as
 *                             the target is chosen and again as the ability resolves
 * @param battlefieldEffectGrants static effects continuously granted to each returned battlefield permanent: what it
 *                             "is" or "has" (color, types, base power and toughness, a keyword without a duration) as
 *                             it enters (CR 611.2e), the others once it is on the battlefield. A keyword it "gains"
 *                             indefinitely is {@link #grantKeywords}
 * @param eventCardIdsOnly       when {@code true}, restricts a resolution-time graveyard choice to cards whose
 *                               ids were recorded by a preceding event on the current stack entry
 * @param battlefieldEffectGrantDuration duration of the floating effects in
 *                                      {@link #battlefieldEffectGrants}; defaults to {@link Duration#PERMANENT}
 * @param targetGroup          positional graveyard-card target group resolved by this effect, or
 *                             {@code -1} when the effect uses the ordinary target path
 * @param hasteUntilEndOfTurn  {@code true} when {@link #grantHaste} lasts only until end of turn ("It gains
 *                             haste until end of turn", Shallow Grave) rather than indefinitely ("It gains
 *                             haste", Postmortem Lunge)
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
        boolean thisTurnOnly,
        boolean fromBattlefieldThisTurn,
        boolean targetPutIntoGraveyardFromBattlefieldThisTurn,
        PermanentPredicate attachmentTarget,
        boolean gainLifeEqualToManaValue,
        PermanentSubject attachTo,
        boolean grantHaste,
        Set<Keyword> grantKeywords,
        boolean exileAtEndStep,
        boolean exileAtYourNextEndStep,
        boolean sacrificeAtEndStep,
        boolean requiresManaValueEqualsX,
        boolean requiresManaValueAtMostX,
        CardColor grantColor,
        CardSubtype grantSubtype,
        boolean enterTapped,
        boolean underOwnersControl,
        boolean returnAtRandom,
        int randomCount,
        boolean enterAttacking,
        boolean maxManaValueEqualsLifeGainedThisTurn,
        boolean exileIfLeavesBattlefield,
        DynamicAmount plusOneCounterCount,
        CounterType enterWithCounter,
        int enterWithCounterCount,
        DynamicAmount dynamicMaxManaValue,
        List<CardEffect> battlefieldEffectGrants,
        boolean eventCardIdsOnly,
        Duration battlefieldEffectGrantDuration,
        int targetGroup,
        boolean hasteUntilEndOfTurn,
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
        private Set<Keyword> grantKeywords = Set.of();
        private List<CardEffect> battlefieldEffectGrants = List.of();
        private Duration battlefieldEffectGrantDuration = Duration.PERMANENT;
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
