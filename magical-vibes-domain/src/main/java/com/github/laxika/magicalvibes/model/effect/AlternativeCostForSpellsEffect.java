package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTappedPredicate;

import java.util.List;

import java.util.Set;

/**
 * Static effect from a permanent on the battlefield that allows the controller
 * to pay an alternative mana cost for spells matching the given predicate.
 * This is an alternative cost per CR 118.9.
 * (e.g. Rooftop Storm: "You may pay {0} rather than pay the mana cost for Zombie creature spells you cast.")
 * (e.g. Jodah, Archmage Eternal: "You may pay {W}{U}{B}{R}{G} rather than pay the mana cost for spells you cast.")
 * A null filter matches all spells.
 *
 * <p>{@code manaValueCapCounter} (nullable) restricts the alternative cost to spells whose mana value
 * is at most the number of that counter on the source permanent — "a spell you cast with mana value X
 * or less, where X is the number of time counters on this enchantment" (As Foretold, {@code CounterType.TIME}).
 * {@code manaValueCapAmount} provides the cap from a dynamic game-state amount, such as the
 * number of lands controlled by the caster (Fires of Invention). Only one cap form is normally set.
 * {@code oncePerTurn} limits the source to a single use of the alternative cost each turn.
 * {@code controllerTurnOnly} restricts the alternative cost to the source controller's turn.
 * {@code allowedZones} optionally restricts the alternative cost to casts from specific zones.
 *
 * <p>{@code fromHandOnly} restricts the alternative cost to spells cast from the controller's hand —
 * "you may cast spells from your hand without paying their mana costs" (Omniscience). Sources without
 * this restriction (Rooftop Storm, Jodah, As Foretold) apply regardless of the zone cast from unless
 * {@code allowedZones} restricts them.
 *
 * <p>{@code appliesToAllPlayers} offers the alternative cost to every player rather than only the
 * source's controller — "Any player may cast creature spells with mana value 3 or less without
 * paying their mana costs" (Aluren).
 *
 * <p>{@code genericEqualToManaValue} makes the alternative cost generic mana equal to the spell's own
 * mana value rather than the fixed {@code manaCost} string — "You may pay {X} rather than pay the mana
 * cost for Samurai spells you cast, where X is that spell's mana value" (Kentaro, the Smiling Cat).
 * Callers must resolve the cost through {@link #manaCostFor(int)} instead of reading {@code manaCost}.
 * A card-carried effect created by {@link #perpetualZeroCostForThisSpell()} applies only to that
 * card while it is cast and is ignored as a battlefield permission after the card enters.
 * Non-mana alternatives can use {@link #payEnergy(int, CardPredicate)} for a fixed energy payment.
 *
 * <p>{@code firstSpellOfCasterTurnOnly} restricts the alternative cost to the first spell its caster casts
 * during the caster's own turn, counted per player rather than per source permanent: "The first spell each
 * player casts during each of their turns may be cast without paying its mana cost" (Weftwalking). Several
 * sources carrying this restriction still allow only one such spell per player each turn.
 *
 * <p>{@code castKeyword} names the keyword ability whose cost this is, when the grant gives the spell that ability
 * rather than a plain alternative cost: a cast paying it is a cast with that keyword. {@link Keyword#WARP} casts the
 * permanent with warp ({@link #warp}); {@link Keyword#WEB_SLINGING} is a cast using web-slinging ({@link #webSlinging}).
 * {@code null} for a plain alternative cost.
 */
public record AlternativeCostForSpellsEffect(String manaCost, CardPredicate filter,
                                             CounterType manaValueCapCounter, boolean oncePerTurn,
                                             boolean fromHandOnly, boolean appliesToAllPlayers,
                                             boolean genericEqualToManaValue, boolean controllerTurnOnly,
                                             Set<Zone> allowedZones, CostEffect nonManaCost,
                                             DynamicAmount manaValueCapAmount, Keyword castKeyword,
                                             boolean appliesToSpellItself, boolean firstSpellOfCasterTurnOnly)
        implements CardEffect {

    public AlternativeCostForSpellsEffect(String manaCost, CardPredicate filter,
                                          CounterType manaValueCapCounter, boolean oncePerTurn,
                                          boolean fromHandOnly, boolean appliesToAllPlayers,
                                          boolean genericEqualToManaValue, boolean controllerTurnOnly,
                                          Set<Zone> allowedZones, CostEffect nonManaCost,
                                          DynamicAmount manaValueCapAmount, boolean castsWithWarp,
                                          boolean appliesToSpellItself) {
        this(manaCost, filter, manaValueCapCounter, oncePerTurn, fromHandOnly, appliesToAllPlayers,
                genericEqualToManaValue, controllerTurnOnly, allowedZones, nonManaCost,
                manaValueCapAmount, castsWithWarp ? Keyword.WARP : null, appliesToSpellItself, false);
    }

    public AlternativeCostForSpellsEffect(String manaCost, CardPredicate filter,
                                          CounterType manaValueCapCounter, boolean oncePerTurn,
                                          boolean fromHandOnly, boolean appliesToAllPlayers,
                                          boolean genericEqualToManaValue, boolean controllerTurnOnly,
                                          Set<Zone> allowedZones, CostEffect nonManaCost,
                                          DynamicAmount manaValueCapAmount) {
        this(manaCost, filter, manaValueCapCounter, oncePerTurn, fromHandOnly, appliesToAllPlayers,
                genericEqualToManaValue, controllerTurnOnly, allowedZones, nonManaCost,
                manaValueCapAmount, false, false);
    }

    public AlternativeCostForSpellsEffect(String manaCost, CardPredicate filter,
                                          CounterType manaValueCapCounter, boolean oncePerTurn,
                                          boolean fromHandOnly, boolean appliesToAllPlayers,
                                          boolean genericEqualToManaValue, boolean controllerTurnOnly,
                                          Set<Zone> allowedZones, CostEffect nonManaCost,
                                          DynamicAmount manaValueCapAmount, boolean castsWithWarp) {
        this(manaCost, filter, manaValueCapCounter, oncePerTurn, fromHandOnly, appliesToAllPlayers,
                genericEqualToManaValue, controllerTurnOnly, allowedZones, nonManaCost,
                manaValueCapAmount, castsWithWarp, false);
    }

    public AlternativeCostForSpellsEffect(String manaCost, CardPredicate filter, CounterType manaValueCapCounter,
                                          boolean oncePerTurn, boolean fromHandOnly, boolean appliesToAllPlayers,
                                          boolean genericEqualToManaValue, boolean controllerTurnOnly) {
        this(manaCost, filter, manaValueCapCounter, oncePerTurn, fromHandOnly, appliesToAllPlayers,
                genericEqualToManaValue, controllerTurnOnly, null, null, null, false, false);
    }

    public AlternativeCostForSpellsEffect(String manaCost, CardPredicate filter) {
        this(manaCost, filter, null, false, false, false, false, false, null, null, null, false, false);
    }

    public AlternativeCostForSpellsEffect(String manaCost, CardPredicate filter,
                                          CounterType manaValueCapCounter, boolean oncePerTurn) {
        this(manaCost, filter, manaValueCapCounter, oncePerTurn, false, false, false, false, null, null, null,
                false, false);
    }

    public AlternativeCostForSpellsEffect(String manaCost, CardPredicate filter,
                                          CounterType manaValueCapCounter, boolean oncePerTurn,
                                          boolean fromHandOnly) {
        this(manaCost, filter, manaValueCapCounter, oncePerTurn, fromHandOnly, false, false, false, null, null,
                null, false, false);
    }

    public AlternativeCostForSpellsEffect(String manaCost, CardPredicate filter,
                                          CounterType manaValueCapCounter, boolean oncePerTurn,
                                          boolean fromHandOnly, boolean appliesToAllPlayers) {
        this(manaCost, filter, manaValueCapCounter, oncePerTurn, fromHandOnly, appliesToAllPlayers,
                false, false, null, null, null, false, false);
    }

    public AlternativeCostForSpellsEffect(String manaCost, CardPredicate filter,
                                          CounterType manaValueCapCounter, boolean oncePerTurn,
                                          boolean fromHandOnly, boolean appliesToAllPlayers,
                                          boolean genericEqualToManaValue, boolean controllerTurnOnly,
                                          Set<Zone> allowedZones) {
        this(manaCost, filter, manaValueCapCounter, oncePerTurn, fromHandOnly, appliesToAllPlayers,
                genericEqualToManaValue, controllerTurnOnly, allowedZones, null, null, false, false);
    }

    /**
     * The alternative mana cost string actually payable for a spell with the given mana value:
     * generic mana equal to that mana value when {@code genericEqualToManaValue} is set, otherwise
     * the fixed printed cost.
     */
    public String manaCostFor(int spellManaValue) {
        return genericEqualToManaValue ? "{" + spellManaValue + "}" : manaCost;
    }

    /** Whether a cast paying this cost casts the permanent with warp ({@link #warp}). */
    public boolean castsWithWarp() {
        return castKeyword == Keyword.WARP;
    }

    /**
     * Whether this is a web-slinging cost the source gives matching spells ({@link #webSlinging}): a cast paying it is
     * a cast using web-slinging.
     */
    public boolean grantsWebSlinging() {
        return castKeyword == Keyword.WEB_SLINGING;
    }

    /**
     * An alternative cost of generic mana equal to the spell's own mana value, for spells matching
     * the filter (Kentaro, the Smiling Cat).
     */
    public static AlternativeCostForSpellsEffect genericEqualToManaValue(CardPredicate filter) {
        return new AlternativeCostForSpellsEffect("{0}", filter, null, false, false, false,
                true, false, null, null, null, false, false);
    }

    /** A zero alternative cost usable once during each turn of the source controller. */
    public static AlternativeCostForSpellsEffect onceDuringControllerTurn(CardPredicate filter) {
        return new AlternativeCostForSpellsEffect("{0}", filter, null, true, false, false, false, true,
                Set.of(Zone.HAND, Zone.LIBRARY), null, null);
    }

    /** Once during each controller turn, pay life equal to the spell's mana value instead. */
    public static AlternativeCostForSpellsEffect payLifeEqualToManaValueOnceDuringControllerTurn(
            CardPredicate filter) {
        return new AlternativeCostForSpellsEffect(null, filter, null, true, false, false, false, true,
                null, new PayLifeEqualToSpellManaValueCost(), null);
    }

    /** An alternative cost paid with a fixed number of the controller's energy counters. */
    public static AlternativeCostForSpellsEffect payEnergy(int amount, CardPredicate filter) {
        return new AlternativeCostForSpellsEffect(null, filter, null, false, false, false,
                false, false, null, new PayEnergyCost(amount), null, false, false);
    }

    /** An alternative cost that is paid by collecting evidence rather than paying mana. */
    public static AlternativeCostForSpellsEffect collectEvidence(int minimumManaValue,
                                                                  CardPredicate filter) {
        return new AlternativeCostForSpellsEffect(null, filter, null, false, false, false,
                false, false, null, new CollectEvidenceCost(minimumManaValue), null, false, false);
    }

    /**
     * An alternative cost of discarding a card matching {@code discardPredicate}, described to the player as
     * {@code label}, offered to every spell's controller when {@code appliesToAllPlayers} ("Rather than pay the mana
     * cost for a spell, its controller may discard a card that shares a color with that spell": Dream Halls, with
     * {@link com.github.laxika.magicalvibes.model.filter.CardSharesColorWithSpellPredicate}), otherwise only to the
     * source's controller. A cast from hand names it among the card's alternative costs
     * ({@code HandAlternativeCost.Source.GRANTED_DISCARD}) and its request carries the card it discards.
     */
    public static AlternativeCostForSpellsEffect discardCard(CardPredicate discardPredicate, String label,
                                                             boolean appliesToAllPlayers) {
        return new AlternativeCostForSpellsEffect(null, null, null, false, false, appliesToAllPlayers,
                false, false, null, new DiscardCardTypeCost(discardPredicate, label, false, 1), null, false, false);
    }

    /** A zero alternative cost for spells whose mana value is at most a dynamic amount. */
    public static AlternativeCostForSpellsEffect zeroManaValueAtMost(CardPredicate filter,
                                                                     DynamicAmount cap) {
        return new AlternativeCostForSpellsEffect("{0}", filter, null, false, false, false,
                false, true, null, null, cap, false, false);
    }

    /** An alternative cost from hand that casts the resulting permanent with Warp. */
    public static AlternativeCostForSpellsEffect warp(String manaCost, CardPredicate filter) {
        return new AlternativeCostForSpellsEffect(manaCost, filter, null, false, true, false,
                false, false, Set.of(Zone.HAND), null, null, true, false);
    }

    /**
     * A zero alternative cost for the first spell each player casts during their own turn, counted per player
     * (Weftwalking).
     */
    public static AlternativeCostForSpellsEffect firstSpellOfEachPlayersTurnForFree() {
        return new AlternativeCostForSpellsEffect("{0}", null, null, false, false, true,
                false, true, null, null, null, null, false, true);
    }

    /**
     * "Each [spell matching {@code filter}] you cast has web-slinging {@code manaCost}" (Amazing Spider-Man): the spell
     * may be cast by paying {@code manaCost} and returning a tapped creature its caster controls to its owner's hand
     * rather than paying its mana cost (CR 702.188a). A cast from hand names it among the card's alternative costs
     * ({@code HandAlternativeCost.Source.GRANTED_WEB_SLINGING}), and a cast paying it is a cast using web-slinging.
     */
    public static AlternativeCostForSpellsEffect webSlinging(String manaCost, CardPredicate filter) {
        return new AlternativeCostForSpellsEffect(manaCost, filter, null, false, false, false, false, false, null,
                ReturnPermanentToHandCost.youControl(new PermanentAllOfPredicate(List.of(
                        new PermanentIsCreaturePredicate(), new PermanentIsTappedPredicate())),
                        "tapped creature you control"),
                null, Keyword.WEB_SLINGING, false, false);
    }

    /** A perpetual "you may pay {0} rather than pay this spell's mana cost" ability. */
    public static AlternativeCostForSpellsEffect perpetualZeroCostForThisSpell() {
        return new AlternativeCostForSpellsEffect("{0}", null, null, false, false, false,
                false, false, null, null, null, false, true);
    }
}
