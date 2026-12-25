package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GraveyardChoiceDestination;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.condition.Condition;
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
 *       Supports optional aura attachment via {@link #attachmentTarget} or
 *       {@link #chooseAuraAttachment}.</li>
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
 * @param sourceChosenSubtype  {@code true} to restrict matching cards to the creature type chosen
 *                             by the source permanent as it entered the battlefield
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
 * @param fromAnywhereThisTurn {@code true} to restrict returned cards to those put into the graveyard
 *                             from any zone this turn (e.g. Garna, the Bloodflame), read from the turn history
 *                             ({@code ZoneMoveHistory}); only meaningful when {@link #returnAll} is {@code true}
 * @param discardedOrCycledThisTurn {@code true} to restrict returned cards to those the controller cycled
 *                             or discarded this turn (e.g. Shadow of the Grave), read from the turn history
 *                             ({@code LibraryHistory}); only meaningful when {@link #returnAll} is {@code true}
 * @param discardedByOpponentThisTurn {@code true} to restrict returned cards to those the controller discarded
 *                             because of an opponent's spell or ability this turn (e.g. Pure Intentions);
 *                             only meaningful when {@link #returnAll} is {@code true}
 * @param targetPutIntoGraveyardFromBattlefieldThisTurn {@code true} to restrict the <b>targeted</b>
 *                             graveyard card to one that was put into that graveyard from the battlefield
 *                             this turn (e.g. Grim Return, Salvager of Ruin), read from the turn's
 *                             history ({@code DepartureHistory}); only meaningful when
 *                             {@link #targetGraveyard} is {@code true}
 * @param targetPutIntoGraveyardFromAnywhereThisTurn {@code true} to restrict the <b>targeted</b>
 *                             graveyard card to one that was put into a graveyard from anywhere this turn
 *                             (e.g. Night Nurse, Healer of Heroes), whose latest move this turn is that arrival
 *                             ({@code ZoneMoveHistory}, CR 400.7); only meaningful when {@link #targetGraveyard} is {@code true}
 * @param targetPutIntoGraveyardFromLibraryThisTurn {@code true} to restrict the <b>targeted</b>
 *                             graveyard card to one that was put into a graveyard from a library this turn,
 *                             its latest move this turn ({@code ZoneMoveHistory}, CR 400.7); only meaningful when {@link #targetGraveyard} is
 *                             {@code true}
 * @param targetMilledThisTurn {@code true} to restrict the <b>targeted</b> graveyard card to one milled
 *                             this turn (CR 701.17a, e.g. Tato Farmer), its latest move this turn
 *                             ({@code ZoneMoveHistory}, CR 400.7); only meaningful when
 *                             {@link #targetGraveyard} is {@code true}
 * @param targetDiscardedOrPutIntoGraveyardFromLibraryThisTurn {@code true} to restrict the <b>targeted</b>
 *                             graveyard card to one discarded or put into a graveyard from a library this turn
 * @param targetNotPutIntoGraveyardThisCombat {@code true} to exclude targeted graveyard cards put into
 *                             a graveyard during the current combat phase (e.g. Storrev, Devkarin Lich);
 *                             only meaningful when {@link #targetGraveyard} is {@code true}
 * @param attachmentTarget     when non-null, the returned card (typically an Aura) is attached to a
 *                             permanent matching this predicate after entering the battlefield; for a
 *                             single return, the controller chooses the permanent (e.g. Nomad Mythmaker),
 *                             while a mass return attaches each matching card when possible and leaves
 *                             cards with no legal attachment in the graveyard
 * @param chooseAuraAttachment changes nothing: a returned Aura's controller always chooses what it enchants as it
 *                             enters the battlefield, unless {@link #attachmentTarget} is set (CR 303.4f)
 * @param gainLifeEqualToManaValue {@code true} if the controller gains life equal to the returned
 *                             card's mana value after it is returned (e.g. Razor Hippogriff)
 * @param gainLifeEqualToReturnedToughness {@code true} if the controller gains life equal to the
 *                             returned permanent's effective toughness after it enters the battlefield
 * @param loseLifeEqualToManaValue {@code true} if the controller loses life equal to the returned
 *                             card's mana value after it is returned (e.g. Reanimate); only meaningful
 *                             on the pre-targeted path
 * @param attachTo             the permanent the returned card is attached to ("attached to this creature":
 *                             {@code source()}; "attached to that token": {@code triggering()}), or {@code null}. On the
 *                             search-and-choose path the controller gets a second "you may" prompt and the
 *                             equipment enters the battlefield first. On the pre-targeted Equipment path the
 *                             Equipment attaches without a prompt unless {@link #attachOptional} is set.
 *                             On the pre-targeted Aura battlefield path attachment is mandatory and prompt-free —
 *                             the Aura enters already attached to it, and the ability fizzles when
 *                             it is gone or the Aura can't legally enchant it (Hakim, Loreweaver)
 * @param attachOptional {@code true} when a pre-targeted Equipment returned with {@link #attachTo}
 *                             is attached only if its controller says yes to a second "you may"
 *                             prompt after it enters (e.g. Auriok Survivors); {@code false} attaches it
 *                             without a prompt (e.g. Magnetic Snuffler)
 * @param grantHaste           {@code true} to grant haste to the permanent when it enters the battlefield
 *                             (e.g. Postmortem Lunge)
 *                             ({@link #hasteUntilEndOfTurn} limits it to this turn)
 * @param grantHasteUntilNextTurn {@code true} to grant haste to the returned permanent until the
 *                             beginning of its controller's next turn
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
 * @param returnToHandAtEndStep {@code true} to schedule a pre-targeted returned permanent for return to
 *                             its owner's hand at the beginning of the next end step (Cauldron Dance)
 * @param returnToHandAtYourNextEndStep {@code true} to schedule a pre-targeted returned permanent for return
 *                             to its owner's hand at the beginning of the effect controller's next end
 *                             step, skipping other players' end steps (Greasefang, Okiba Boss)
 * @param requiresManaValueEqualsX {@code true} to restrict targeting to cards whose mana value equals
 *                             the spell's X value (e.g. Postmortem Lunge)
 * @param manaValueXOffset     offset added to X when {@link #requiresManaValueEqualsX} or
 *                             {@link #requiresManaValueAtMostX} is enabled (e.g. a target with
 *                             mana value X plus one or less than X)
 * @param requiresManaValueAtMostX {@code true} to restrict targeting to cards whose mana value is
 *                             less than or equal to the spell's X value (e.g. Profane Command)
 * @param grantColor           when non-null, permanently grants this color to the returned creature
 *                             "in addition to its other colors" (e.g. Rise from the Grave)
 * @param grantSubtype         when non-null, permanently grants this subtype to the returned creature
 *                             "in addition to its other types" (e.g. Rise from the Grave)
 * @param grantSubtypes        additional subtypes permanently granted to the returned creature
 *                             "in addition to its other types"
 * @param grantIndestructible  {@code true} to permanently grant indestructible to the returned
 *                             permanent (e.g. Fated Return)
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
 * @param randomCountAmount    optional dynamic replacement for {@link #randomCount}, evaluated
 *                             when the random return resolves (e.g. Reap the Past's X)
 * @param choosePermanentType  {@code true} to prompt the controller to choose a permanent type
 *                             at resolution time, then return all cards of that type from the
 *                             graveyard (e.g. Creeping Renaissance); implies {@code returnAll}
 * @param exileSourceFromGraveyard {@code true} to exile the source card from the controller's
 *                             graveyard before performing the return (e.g. Moldgraf Monstrosity);
 *                             ensures the source cannot be one of the randomly returned cards
 * @param enterAttacking       {@code true} if the returned permanent enters the battlefield attacking
 *                             (e.g. Warcry Phoenix); typically combined with {@link #enterTapped}
 * @param maxManaValueEqualsLifeGainedThisTurn {@code true} to restrict targeting to graveyard cards
 *                             whose mana value is less than or equal to the amount of life the
 *                             controller gained this turn (e.g. Moseo, Vein's New Dean); the cap is
 *                             read from {@code GameData.getLifeGainedThisTurn} at target-selection time
 * @param maxManaValueEqualsLifeLostThisTurn {@code true} to restrict targeting to graveyard cards
 *                             whose mana value is less than or equal to the amount of life the
 *                             controller lost this turn; the cap is read from
 *                             turn history ({@code LifeHistory}) at target-selection time
 * @param enterWithMannequinCounter {@code true} to put a mannequin counter on the returned permanent as
 *                             it enters the battlefield (e.g. Makeshift Mannequin). While a permanent has
 *                             a mannequin counter it gains "When this creature becomes the target of a
 *                             spell or ability, sacrifice it" (enforced in
 *                             {@code TargetTriggers}); only meaningful for {@code BATTLEFIELD}
 * @param grantSourceHasteIfSubtype when non-null, the source permanent (the one whose effect returned the
 *                             card) gains haste until end of turn if the returned card has this subtype
 *                             (e.g. Warren Pilferers — "If that card is a Goblin card, this creature gains
 *                             haste until end of turn"); only meaningful for {@code HAND} search-and-choose
 * @param greatestPower        {@code true} to restrict the (mandatory) search-and-choose to the matching
 *                             card(s) in the controller's graveyard with the greatest power; a single
 *                             greatest-power card is returned without a real decision, ties let the
 *                             controller pick one and cannot be declined (e.g. Desecrator Hag)
 * @param topmost              {@code true} to return the topmost matching card of the controller's
 *                             (ordered) graveyard with no choice at all (e.g. Shallow Grave — "Return
 *                             the top creature card of your graveyard to the battlefield"); nothing
 *                             happens when no card matches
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
 * @param exileIfDying         {@code true} to set the permanent's "if this creature would die, exile it
 *                             instead" replacement (e.g. Can't Stay Away); unlike
 *                             {@link #exileIfLeavesBattlefield}, this does not replace moves to hand or
 *                             library
 * @param plusOneCountersIfSubtype when non-null, the returned permanent enters with {@link #plusOneCounterCount}
 *                             +1/+1 counters only if the returned card has this subtype (e.g. Heroic Return — "If a
 *                             Hero enters this way, it enters with two additional +1/+1 counters on it"); when null,
 *                             {@link #plusOneCounterCount} alone is an unconditional rider; only meaningful for
 *                             {@code BATTLEFIELD}
 * @param counterIfExiledCostCardHasSubtype counter type put on the returned permanent after it enters, a
 *                             separate event (Soul Exchange's "put a +2/+2 counter on that creature"), when the
 *                             additional-cost card has {@link #plusOneCountersIfExiledCostCardHasSubtype};
 *                             pair with {@link #counterCountIfExiledCostCardHasSubtype}
 * @param counterCountIfExiledCostCardHasSubtype number of
 *                             {@link #counterIfExiledCostCardHasSubtype} counters to place when the
 *                             exiled additional-cost card has the configured subtype
 * @param plusOneCountersIfCardType when non-null, {@link #plusOneCounterCount} +1/+1 counters are put on
 *                             the returned permanent only if the card has that card type as it enters; use this for
 *                             riders such as Recommission's creature-only counter
 * @param plusOneCountersIfCondition when non-null, {@link #plusOneCounterCount} +1/+1 counters are put on
 *                             the returned permanent only if this condition is met as the effect resolves
 *                             (e.g. Necromantic Summons' spell mastery — "If there are two or more instant
 *                             and/or sorcery cards in your graveyard, that creature enters with two
 *                             additional +1/+1 counters on it"); combines with
 *                             {@link #plusOneCountersIfSubtype} as an AND when both are set
 * @param plusOneCounterCount  number of +1/+1 counters the returned permanent enters with ("returns ... with an
 *                             additional +1/+1 counter on it", "with X additional +1/+1 counters on it"), counted before
 *                             it enters, part of its one entry event (CR 122.6); {@code null} for none; gated by
 *                             {@link #plusOneCountersIfSubtype} / {@link #plusOneCountersIfCardType} /
 *                             {@link #plusOneCountersIfCondition} when
 *                             those fields are non-null
 * @param grantCumulativeUpkeepCost when non-null, the returned permanent gains that cumulative upkeep
 *                             cost as a persistent {@code Triggers.upkeep(ActivePlayer.YOU)} ability (e.g.
 *                             Dreams of the Dead — "That creature gains Cumulative upkeep {2}.")
 * @param createTokensIfSubtype when non-null, resolve {@link #createTokensEffect} after the returned
 *                             permanent enters if the returned card has this subtype
 * @param createTokensEffect token-creation effect for the {@link #createTokensIfSubtype} rider
 * @param enterWithCounter     when non-null, the returned permanent enters with {@link #enterWithCounterCount}
 *                             counters of that type (e.g. "with a finality counter on it");
 *                             only meaningful for {@code BATTLEFIELD}. Every counter field is an entry counter: "Return
 *                             it. Put a +1/+1 counter on it" is a separate event after the return, a
 *                             {@link PutCountersEffect} on {@link Subjects#returned()} in the next step (Miraculous
 *                             Recovery)
 * @param enterWithCounterCount number of {@link #enterWithCounter} counters to place; ignored when
 *                             {@code enterWithCounter} is null (defaults to {@code 0})
 * @param enterWithCounters     counter types to put on the returned permanent as it enters; one
 *                             counter of each type is placed
 * @param linkToSource         {@code true} to record the reanimated permanent on the source permanent's
 *                             {@code LinkedChoice.PUT_ONTO_BATTLEFIELD} (Diabolic Servitude), so a later
 *                             {@link RemoveLinkedPermanentEffect} trigger can still name "that creature"
 *                             after the ability that put it there has finished; only meaningful on the
 *                             pre-targeted {@code BATTLEFIELD} path
 * @param battlefieldIfCreatureElseHand {@code true} to route each returned card per its type — creature
 *                             cards go to the battlefield, everything else goes to the controller's hand
 *                             (e.g. Deadbridge Chant); only honoured on the {@link #returnAtRandom} path,
 *                             where it overrides {@link #destination}
 * @param battlefieldIfCreatureElseExile {@code true} to route each randomly selected card per its type — creature
 *                             cards go to the battlefield, everything else is exiled; only honoured on the
 *                             {@link #returnAtRandom} path, where it overrides {@link #destination}
 * @param shuffleGraveyardBeforeRandomSelection {@code true} to randomly reorder the controller's graveyard before
 *                             selecting random cards; only honoured on the {@link #returnAtRandom} path
 * @param dynamicMaxManaValue dynamic mana-value limit of the target. A death trigger's is evaluated as its
 *                             target is chosen, against the object that died as it last existed (Kodama of the
 *                             Center Tree's soulshift X), and the stack entry keeps it
 *                             ({@code StackEntry.graveyardTargetMaxManaValue}); otherwise it is evaluated as
 *                             the target is chosen and again as the ability resolves
 * @param unearth              {@code true} when the battlefield return is an unearth activation,
 *                             so the returned permanent can be recognized by effects that treat
 *                             unearth returns specially
 * @param grantOnDeathEffect   when non-null, the returned permanent gains this persistent
 *                             "when this dies" ability
 * @param battlefieldEffectGrants static effects continuously granted to each returned battlefield permanent: what it
 *                             "is" or "has" (color, types, base power and toughness, a keyword without a duration) as
 *                             it enters (CR 611.2e), the others once it is on the battlefield. A keyword it "gains"
 *                             indefinitely is {@link #grantKeywords}
 * @param perpetualBattlefieldEffectGrants static effects perpetually granted to each returned card's
 *                                          battlefield object, reapplied whenever that physical card enters
 *                                          the battlefield
 * @param perpetuallySetBasePowerToSourcePower when {@code true}, a returned battlefield permanent's base power
 *                                             is perpetually set to the resolving source permanent's effective power
 * @param eventCardIdsOnly       when {@code true}, restricts a resolution-time graveyard choice to cards whose
 *                               ids were recorded by a preceding event on the current stack entry
 * @param battlefieldEffectGrantDuration duration of the floating effects in
 *                                      {@link #battlefieldEffectGrants}; defaults to {@link Duration#PERMANENT}
 * @param targetGroup          positional graveyard-card target group resolved by this effect, or
 *                             {@code -1} when the effect uses the ordinary target path
 * @param requiresPowerAtMostSacrificedPower when {@code true}, only returns a creature card whose
 *                                           power is less than or equal to the effective power
 *                                           snapshotted from a sacrificed creature on the stack entry
 * @param hasteUntilEndOfTurn  {@code true} when {@link #grantHaste} lasts only until end of turn ("It gains
 *                             haste until end of turn", Shallow Grave) rather than indefinitely ("It gains
 *                             haste", Postmortem Lunge)
 * @param cards                with {@link #returnAll}, the cards to return instead of every matching card of the
 *                             searched graveyards: "return each card put into a graveyard this way" is
 *                             {@code Subjects.cardsThisWay(StepKind.DESTROY)} after the destroy step (each of those
 *                             cards still in a graveyard and matching {@link #filter} returns); {@code null} for the
 *                             searched graveyards
 * @param sacrificeAtYourNextEndStep with {@link #cards}, each returned permanent is sacrificed at the beginning of the
 *                             effect controller's next end step ("sacrifice it at the beginning of your next end
 *                             step", Come Back Wrong), not at the next end step of any player
 * @param attackRestriction    with {@link #enterAttacking}, what the returned permanent attacks when the effect says
 *                             ("tapped and attacking that player", CR 508.4); {@code null} for its controller's choice
 */
@Builder(toBuilder = true)
public record ReturnCardFromGraveyardEffect(
        GraveyardChoiceDestination destination,
        CardPredicate filter,
        boolean sourceChosenSubtype,
        GraveyardSearchScope source,
        boolean targetGraveyard,
        boolean mandatory,
        boolean upTo,
        boolean returnAll,
        boolean thisTurnOnly,
        boolean fromBattlefieldThisTurn,
        boolean fromAnywhereThisTurn,
        boolean discardedOrCycledThisTurn,
        boolean discardedByOpponentThisTurn,
        boolean targetPutIntoGraveyardFromBattlefieldThisTurn,
        boolean targetPutIntoGraveyardFromAnywhereThisTurn,
        boolean targetPutIntoGraveyardFromLibraryThisTurn,
        boolean targetMilledThisTurn,
        boolean targetDiscardedOrPutIntoGraveyardFromLibraryThisTurn,
        boolean targetNotPutIntoGraveyardThisCombat,
        PermanentPredicate attachmentTarget,
        boolean chooseAuraAttachment,
        boolean gainLifeEqualToManaValue,
        boolean gainLifeEqualToReturnedToughness,
        boolean loseLifeEqualToManaValue,
        PermanentSubject attachTo,
        boolean grantHaste,
        boolean grantHasteUntilNextTurn,
        Set<Keyword> grantKeywords,
        boolean exileAtEndStep,
        boolean exileAtYourNextEndStep,
        boolean sacrificeAtEndStep,
        boolean returnToHandAtEndStep,
        boolean requiresManaValueEqualsX,
        int manaValueXOffset,
        boolean requiresManaValueAtMostX,
        CardColor grantColor,
        CardSubtype grantSubtype,
        List<CardSubtype> grantSubtypes,
        boolean grantIndestructible,
        boolean enterTapped,
        boolean underOwnersControl,
        boolean returnAtRandom,
        int randomCount,
        boolean choosePermanentType,
        boolean exileSourceFromGraveyard,
        boolean enterAttacking,
        boolean maxManaValueEqualsLifeGainedThisTurn,
        boolean maxManaValueEqualsLifeLostThisTurn,
        boolean enterWithMannequinCounter,
        CardSubtype grantSourceHasteIfSubtype,
        boolean greatestPower,
        boolean topmost,
        boolean exileIfLeavesBattlefield,
        boolean exileIfDying,
        String grantCumulativeUpkeepCost,
        CardSubtype plusOneCountersIfSubtype,
        CardSubtype plusOneCountersIfExiledCostCardHasSubtype,
        CounterType counterIfExiledCostCardHasSubtype,
        int counterCountIfExiledCostCardHasSubtype,
        CardType plusOneCountersIfCardType,
        Condition plusOneCountersIfCondition,
        DynamicAmount plusOneCounterCount,
        CardSubtype createTokensIfSubtype,
        CreateTokenEffect createTokensEffect,
        CounterType enterWithCounter,
        int enterWithCounterCount,
        Set<CounterType> enterWithCounters,
        boolean linkToSource,
        boolean battlefieldIfCreatureElseHand,
        boolean battlefieldIfCreatureElseExile,
        boolean shuffleGraveyardBeforeRandomSelection,
        DynamicAmount dynamicMaxManaValue,
        boolean unearth,
        boolean exileAtNextUpkeep,
        List<CardEffect> battlefieldEffectGrants,
        List<CardEffect> perpetualBattlefieldEffectGrants,
        boolean perpetuallySetBasePowerToSourcePower,
        boolean eventCardIdsOnly,
        Duration battlefieldEffectGrantDuration,
        int targetGroup,
        CardEffect grantOnDeathEffect,
        DynamicAmount randomCountAmount,
        boolean requiresPowerAtMostSacrificedPower,
        boolean hasteUntilEndOfTurn,
        boolean returnToHandAtYourNextEndStep,
        boolean attachOptional,
        boolean sacrificeAtYourNextEndStep,
        CardSubject cards,
        AttackTargetRestriction attackRestriction) implements TargetCardGroupEffect {

    public ReturnCardFromGraveyardEffect {
        if (cards != null && !returnAll) {
            throw new IllegalArgumentException("A card subject names the cards a return-all returns");
        }
        if (sacrificeAtYourNextEndStep && cards == null) {
            throw new IllegalArgumentException("\"Sacrifice it at the beginning of your next end step\" is read by the "
                    + "card-subject return");
        }
    }
        public ReturnCardFromGraveyardEffect(
        GraveyardChoiceDestination destination,
        CardPredicate filter,
        boolean sourceChosenSubtype,
        GraveyardSearchScope source,
        boolean targetGraveyard,
        boolean mandatory,
        boolean upTo,
        boolean returnAll,
        boolean thisTurnOnly,
        boolean fromBattlefieldThisTurn,
        boolean fromAnywhereThisTurn,
        boolean discardedOrCycledThisTurn,
        boolean discardedByOpponentThisTurn,
        boolean targetPutIntoGraveyardFromBattlefieldThisTurn,
        boolean targetNotPutIntoGraveyardThisCombat,
        PermanentPredicate attachmentTarget,
        boolean chooseAuraAttachment,
        boolean gainLifeEqualToManaValue,
        boolean gainLifeEqualToReturnedToughness,
        boolean loseLifeEqualToManaValue,
        PermanentSubject attachTo,
        boolean grantHaste,
        boolean grantHasteUntilNextTurn,
        Set<Keyword> grantKeywords,
        boolean exileAtEndStep,
        boolean exileAtYourNextEndStep,
        boolean sacrificeAtEndStep,
        boolean returnToHandAtEndStep,
        boolean requiresManaValueEqualsX,
        int manaValueXOffset,
        boolean requiresManaValueAtMostX,
        CardColor grantColor,
        CardSubtype grantSubtype,
        List<CardSubtype> grantSubtypes,
        boolean grantIndestructible,
        boolean enterTapped,
        boolean underOwnersControl,
        boolean returnAtRandom,
        int randomCount,
        boolean choosePermanentType,
        boolean exileSourceFromGraveyard,
        boolean enterAttacking,
        boolean maxManaValueEqualsLifeGainedThisTurn,
        boolean enterWithMannequinCounter,
        CardSubtype grantSourceHasteIfSubtype,
        boolean greatestPower,
        boolean topmost,
        boolean exileIfLeavesBattlefield,
        boolean exileIfDying,
        String grantCumulativeUpkeepCost,
        CardSubtype plusOneCountersIfSubtype,
        CardSubtype plusOneCountersIfExiledCostCardHasSubtype,
        CounterType counterIfExiledCostCardHasSubtype,
        int counterCountIfExiledCostCardHasSubtype,
        CardType plusOneCountersIfCardType,
        Condition plusOneCountersIfCondition,
        DynamicAmount plusOneCounterCount,
        CardSubtype createTokensIfSubtype,
        CreateTokenEffect createTokensEffect,
        CounterType enterWithCounter,
        int enterWithCounterCount,
        Set<CounterType> enterWithCounters,
        boolean linkToSource,
        boolean battlefieldIfCreatureElseHand,
        boolean battlefieldIfCreatureElseExile,
        boolean shuffleGraveyardBeforeRandomSelection,
        DynamicAmount dynamicMaxManaValue,
        boolean unearth,
        boolean exileAtNextUpkeep,
        List<CardEffect> battlefieldEffectGrants,
        boolean eventCardIdsOnly,
        Duration battlefieldEffectGrantDuration,
        int targetGroup
) {
            this(destination, filter, sourceChosenSubtype, source, targetGraveyard, mandatory, upTo, returnAll, thisTurnOnly, fromBattlefieldThisTurn, fromAnywhereThisTurn, discardedOrCycledThisTurn, discardedByOpponentThisTurn, targetPutIntoGraveyardFromBattlefieldThisTurn, false, false, false, false, targetNotPutIntoGraveyardThisCombat, attachmentTarget, chooseAuraAttachment, gainLifeEqualToManaValue, gainLifeEqualToReturnedToughness, loseLifeEqualToManaValue, attachTo, grantHaste, grantHasteUntilNextTurn, grantKeywords, exileAtEndStep, exileAtYourNextEndStep, sacrificeAtEndStep, returnToHandAtEndStep, requiresManaValueEqualsX, manaValueXOffset, requiresManaValueAtMostX, grantColor, grantSubtype, grantSubtypes, grantIndestructible, enterTapped, underOwnersControl, returnAtRandom, randomCount, choosePermanentType, exileSourceFromGraveyard, enterAttacking, maxManaValueEqualsLifeGainedThisTurn, false, enterWithMannequinCounter, grantSourceHasteIfSubtype, greatestPower, topmost, exileIfLeavesBattlefield, exileIfDying, grantCumulativeUpkeepCost, plusOneCountersIfSubtype, plusOneCountersIfExiledCostCardHasSubtype, counterIfExiledCostCardHasSubtype, counterCountIfExiledCostCardHasSubtype, plusOneCountersIfCardType, plusOneCountersIfCondition, plusOneCounterCount, createTokensIfSubtype, createTokensEffect, enterWithCounter, enterWithCounterCount, enterWithCounters, linkToSource, battlefieldIfCreatureElseHand, battlefieldIfCreatureElseExile, shuffleGraveyardBeforeRandomSelection, dynamicMaxManaValue, unearth, exileAtNextUpkeep, battlefieldEffectGrants, List.of(), false, eventCardIdsOnly, battlefieldEffectGrantDuration, targetGroup, null, null, false, false, false, false, false, null, null);
        }

    /**
     * Partial builder class providing default values. Booleans default to {@code false},
     * objects to {@code null}, and {@code source} to {@code CONTROLLERS_GRAVEYARD}.
     */
    public static class ReturnCardFromGraveyardEffectBuilder {

        private GraveyardSearchScope source = GraveyardSearchScope.CONTROLLERS_GRAVEYARD;
        private int randomCount = 1;
        private Set<Keyword> grantKeywords = Set.of();
        private List<CardSubtype> grantSubtypes = List.of();
        private Set<CounterType> enterWithCounters = Set.of();
        private List<CardEffect> battlefieldEffectGrants = List.of();
        private List<CardEffect> perpetualBattlefieldEffectGrants = List.of();
        private Duration battlefieldEffectGrantDuration = Duration.PERMANENT;
        private int targetGroup = -1;

        /** The returned permanent enters attacking what {@code restriction} names ("attacking that player"). */
        public ReturnCardFromGraveyardEffectBuilder attacking(AttackTargetRestriction restriction) {
            this.enterAttacking = true;
            this.attackRestriction = restriction;
            return this;
        }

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

    /** Returns the effective mana-value bound for an X-based target restriction. */
    public int requiredManaValue(int xValue) {
        return xValue + ((requiresManaValueEqualsX || requiresManaValueAtMostX) ? manaValueXOffset : 0);
    }
}
