package com.github.laxika.magicalvibes.model.amount;

import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.StepKind;

import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;

import java.util.Objects;
import java.util.Set;

/**
 * "That many", "that much", "equal to the number of cards [drawn | milled | discarded] this way", "equal to the damage
 * dealt this way": the amount the most recent {@code kind} step of the resolving entry recorded on its resolution
 * scratchpad ({@code StackEntry.getResolutionResults().outcome(kind).amount()}; what each kind counts is listed on
 * {@link StepKind}). 0 when no such step ran or it did nothing, and outside a resolution. The answer is read once, as
 * the reading effect is applied (CR 608.2h).
 *
 * <p>With a {@link Stat} other than {@link Stat#AMOUNT} it is "the sacrificed creature's power", "that creature's
 * toughness", "its mana value": the total of that stat over the permanents the most recent {@link StepKind#SACRIFICE}
 * step sacrificed, as each last existed on the battlefield (CR 608.2h, its {@code DepartureResult}), each counted as at
 * least 0; a permanent that wasn't a creature has no power or toughness and counts 0. Only a sacrifice step records
 * those for every way it sacrifices, so a stat is read from one, or from an {@link StepKind#EXILE} step: "the
 * exiled card's toughness", "that card's mana value" is the total over what it exiled, each as it last existed in the
 * zone it left (CR 608.2h): a card exiled from a graveyard as the step recorded it there (a power that counts the
 * graveyards changes as the card leaves; a reflexive "when you do" ability reads it as it is in exile, where that
 * ability expects it), an exiled permanent as it last existed on the battlefield, a card exiled from
 * a library or a hand as it is now in exile. A stat's total is at least 0 (CR 107.1b), unless {@code negativeKept}
 * ({@link #keepingNegative()}): an effect that sets a creature's power or toughness to it uses a negative value as it
 * is ("create a token whose power is equal to that card's power", Ritual of the Returned, Soul Separator).
 *
 * <p>{@link Stat#COLORS} over a sacrifice or destroy step is "the number of colors that creature was": the colors of
 * each permanent it removed, as it last existed on the battlefield ({@link #sacrificedColors()}).
 *
 * <p>{@link Stat#DIED}, {@code filter} and {@code yours} count only some of what a removal step that records its
 * departures removed (a sacrifice step, or the destroy step of {@code DestroyTargetPermanentEffect}): "for each
 * creature that died this way" counts those put into a graveyard
 * (CR 700.4: one a replacement exiled instead was destroyed but didn't die), "for each nontoken creature destroyed this
 * way" those that, as they last existed on the battlefield, match {@code filter}, and "the number of creatures you
 * controlled that were destroyed this way" those the amount's controller controlled as they left (CR 608.2h). The
 * amount's controller is the effect's controller, or the player an effect evaluates its amount for ("each player loses
 * life equal to the number of creatures they controlled that were destroyed this way", Deadly Tempest; "for each
 * creature destroyed this way, its controller creates a token"). Such a destroy step also records the last-known
 * power, toughness and mana value of what it destroyed ("the total mana value of permanents destroyed this way",
 * Convert to Slime). An exile step records each exiled permanent's last controller, so {@code yours} also reads one:
 * "the total power of creatures they controlled that were exiled this way" (Oversimplify), "for each creature exiled
 * this way, its controller draws a card" (Martyr's Cry); a card it exiled from any other zone is the amount's
 * controller's when they own it: "the card you own exiled this way" after "each player exiles the top card of their
 * library" (Triple Triad, {@link #manaValueExiledByYou()}).
 *
 * <p>A return to hand records each permanent as it last existed on the battlefield: "counters equal to that
 * creature's power" after "return another creature you control to its owner's hand" (First Responder, CR 608.2h), and
 * each card it put there from a graveyard as it last existed in that graveyard ({@link #returnedPower()}). A
 * put onto the battlefield is read from each permanent it put there as it is now, one that isn't a creature having no
 * power or toughness ({@link #returnedToughness()}, Vanish into Memory). Its count with {@code yours} is "for each card
 * returned to your hand this way" ({@link #cardsReturnedToYourHand()}, Paradoxical Outcome): the cards the step put into
 * the amount's controller's hand, each card of a melded permanent counted and a token, which is no card, not.
 *
 * <p>A card choice's {@link Stat#MANA_VALUE} ({@link #chosenManaValue()}), {@link Stat#POWER} and {@link Stat#TOUGHNESS}
 * ({@link #chosenToughness()}) total the chosen cards, each as it is now wherever it went: "you gain life equal to that
 * creature card's toughness" of a card chosen from a revealed hand is read while it is still in that hand (Talara's
 * Bane's ruling). A permanent choice's ({@code ChoosePermanentsEffect}, its {@link StepKind#CHOOSE} or, kept apart,
 * {@link StepKind#CHOOSE_APART} outcome) totals the chosen permanents as they are on the battlefield now, one that isn't
 * a creature having no power or toughness ({@link #chosenPermanentsPower}: "the total power of those creatures",
 * Benthic Anomaly). A library search's ({@link #searchedManaValue()}) totals the cards it found the same way. A put into a
 * library ({@link #putIntoLibraryPower()}) totals the cards it put there, a card put from a graveyard as the step
 * recorded it there before it left (CR 608.2h: "damage equal to that card's power" is the power it had in the graveyard,
 * Dead Reckoning's ruling), any other as it is now.
 *
 * <p>A mill step's {@link Stat#MANA_VALUE} is "the total mana value of cards milled this way" ({@link #milledManaValue()}),
 * or with a {@code cardFilter} "its mana value" of the matching cards milled this way ({@link #milledManaValue(CardPredicate)}),
 * each as it is in the public zone it went to (CR 701.17c): a card a replacement put into a hidden zone wasn't recorded;
 * its {@link Stat#POWER} and {@link Stat#TOUGHNESS} are read the same way.
 *
 * <p>{@link Aggregate#GREATEST} ({@link #greatest()}) reads the greatest of a power, toughness or mana value instead of
 * their total: "the greatest mana value among the milled cards" ({@link #greatestMilledManaValue()}, Heretic's
 * Punishment), 0 when the step recorded nothing. {@link Aggregate#DIFFERENCE} ({@link #difference()}) over a choice reads
 * how far the greatest and the least are apart (Spry and Mighty).
 * A mill step's {@code cardFilter} count is "for each creature card milled this way" ({@link #milledCards}), a milled
 * card a replacement exiled instead included (CR 701.17c), and its {@link Stat#IN_GRAVEYARD} count "for each creature
 * card put into a graveyard this way" ({@link #milledIntoGraveyard}), only the milled cards now in a graveyard.
 *
 * <p>A reveal step keeps its cards where they are: {@link Stat#MANA_VALUE} over one is "the total mana value of all
 * cards revealed this way", {@link Stat#POWER} and {@link Stat#TOUGHNESS} "that card's power" and toughness (a
 * {@code cardFilter} counts only the matching cards: "that card" after a reveal until one), each card as it is now, and {@code yours} only those from the amount's controller's library
 * ("each player ... loses life equal to that card's mana value", Duskmantle Seer). Over a payment step {@code yours} is
 * what the amount's controller paid ("the amount of mana they paid this way", Liege of the Hollows), over a discard
 * step how many cards they discarded ("each player discards their hand, then draws that many cards", evaluated for
 * each player), and {@link Stat#MOST_BY_A_PLAYER} over either the most any one player has ("the greatest number of
 * cards a player discarded this way", Windfall). A discard step's {@code cardFilter} count is "for each land card
 * discarded this way" ({@link #discardedCards}), its {@link Stat#POWER} "that card's power" ({@link #discardedPower()})
 * and its {@link Stat#MANA_VALUE} "that card's mana value" ({@link #discardedManaValue()}) (its {@link Stat#TOUGHNESS}
 * likewise), each discarded card as it is now wherever it went.
 *
 * <p>A damage step's count with a {@code filter} is "for each creature dealt damage this way"
 * ({@link #permanentsDealtDamage}): the permanents it dealt damage to that match the filter as they are now.
 *
 * <p>{@code includesUnremoved} ({@link #includingUnremoved()}) widens a count over a destroy step that records its
 * departures to every permanent its instruction applied to, those that weren't destroyed (indestructible, regenerated,
 * a shield counter) included: "for each of those permanents, its controller creates …" (Soul of Emancipation), "the
 * controller of each of those artifacts gains life equal to its mana value" (Seeds of Innocence: one that stayed is
 * read with its mana value as it is). A target
 * that was illegal as the step resolved was never applied to and doesn't count.
 *
 * @param kind               the kind of step read
 * @param stat               what is read from it
 * @param filter             only the removed permanents (the permanents a damage step dealt damage to) that match it
 *                           count; {@code null} for all of them
 * @param yours              only the removed permanents the amount's controller controlled count
 * @param includesUnremoved  every permanent the destroy step applied to counts, not only those it destroyed
 * @param negativeKept       a negative power or toughness total is the amount, for an effect that sets a power or
 *                           toughness to it
 * @param cardFilter         "for each land card exiled [discarded, milled] this way" ({@link #exiledCards},
 *                           {@link #discardedCards}, {@link #milledCards}): only the exiled, discarded or milled cards that
 *                           match it count, each judged as the card is now (as {@code HappenedThisWay.toACard} judges
 *                           them); {@code null} for all of them
 * @param manaColors         "for each {B} or {R} spent this way" ({@link #manaPaid(ManaColor...)}): only the mana of
 *                           these types a payment step paid counts; empty for all of it
 * @param aggregate          how a power, toughness or mana value over several objects is read: their total or the
 *                           greatest of them
 */
public record AmountThisWay(StepKind kind, Stat stat, PermanentPredicate filter, boolean yours,
                            boolean includesUnremoved, boolean negativeKept, CardPredicate cardFilter,
                            Set<ManaColor> manaColors, Aggregate aggregate)
        implements DynamicAmount {

    /** How {@link AmountThisWay} reads a power, toughness or mana value over several objects. */
    public enum Aggregate {
        /** Their total: "the total mana value of cards milled this way", "that card's power" of one card. */
        TOTAL,
        /** The greatest of them: "the greatest mana value among the milled cards"; 0 over nothing. */
        GREATEST,
        /**
         * How much greater the greatest of them is than the least: "the difference between the chosen creatures' powers",
         * a negative power as it is; 0 over fewer than two.
         */
        DIFFERENCE
    }

    /** The kinds whose step records cards, a stat read from each card it recorded. */
    private static final Set<StepKind> CARD_KINDS = Set.of(StepKind.MILL, StepKind.CHOOSE, StepKind.CHOOSE_APART,
            StepKind.SEARCH, StepKind.DISCARD, StepKind.PUT_INTO_LIBRARY);

    /** What {@link AmountThisWay} reads from the step. */
    public enum Stat {
        /** The step's amount ({@code StepOutcome.amount()}), or how many of what it removed count. */
        AMOUNT,
        /** How many of the permanents the step removed died: were put into a graveyard from the battlefield. */
        DIED,
        /** The last-known power of what the step sacrificed, destroyed or exiled. */
        POWER,
        /** The last-known toughness of what the step sacrificed, destroyed or exiled. */
        TOUGHNESS,
        /** The last-known mana value of what the step sacrificed, destroyed or exiled. */
        MANA_VALUE,
        /**
         * The number of colors of what the step sacrificed or destroyed, each as it last existed on the battlefield: "the
         * number of colors that creature was".
         */
        COLORS,
                /** How many of the cards the step exiled are still exiled, in the same stay (CR 400.7). */
        STILL_EXILED,
        /** How many of the cards the step exiled came from a hand. */
        FROM_HAND,
        /**
         * How many of the cards the step milled are in a graveyard: "put into a graveyard this way", which leaves out
         * a milled card a replacement exiled instead.
         */
        IN_GRAVEYARD,
        /**
         * The greatest part of the step's amount any one player has ({@code StepOutcome.amountByPlayer()}): "the
         * greatest number of cards a player discarded this way".
         */
        MOST_BY_A_PLAYER,
        /**
         * How many of the permanents a choice of which to pay for asked the amount's controller about that they didn't
         * pay for ({@code ChoosePermanentsEffect.PaidFor}), counted as they were asked: one that left while they paid
         * still counts.
         */
        NOT_PAID_FOR,
        /**
         * The most of the cards the step revealed that have different names (CR 201.2b): "if you reveal three cards with
         * different names".
         */
        DIFFERENT_NAMES
    }

    public AmountThisWay {
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(stat, "stat");
        manaColors = manaColors == null ? Set.of() : Set.copyOf(manaColors);
        aggregate = aggregate == null ? Aggregate.TOTAL : aggregate;
        if (!manaColors.isEmpty() && (kind != StepKind.PAY_MANA || stat != Stat.AMOUNT || yours)) {
            throw new IllegalArgumentException("Only a mana payment step's amount is read by mana type: " + kind);
        }
        boolean removal = kind == StepKind.SACRIFICE || kind == StepKind.DESTROY;
        boolean objectStat = stat == Stat.POWER || stat == Stat.TOUGHNESS || stat == Stat.MANA_VALUE;
        if (objectStat && !removal && kind != StepKind.EXILE && kind != StepKind.RETURN && kind != StepKind.REVEAL
                && kind != StepKind.CAST && !CARD_KINDS.contains(kind)
                && !(kind == StepKind.PUT_INTO_GRAVEYARD && cardFilter != null)) {
            throw new IllegalArgumentException(
                    "Only a step that records the objects it acted on has their " + stat + ": " + kind);
        }
        if (aggregate == Aggregate.GREATEST && (!objectStat || negativeKept)) {
            throw new IllegalArgumentException("Only a power, toughness or mana value has a greatest: " + stat);
        }
        if (aggregate == Aggregate.DIFFERENCE && (!objectStat || kind != StepKind.CHOOSE && kind != StepKind.CHOOSE_APART)) {
            throw new IllegalArgumentException(
                    "Only a power, toughness or mana value of what was chosen has a difference: " + kind + " " + stat);
        }
        boolean damagedPermanents = kind == StepKind.DEAL_DAMAGE && stat == Stat.AMOUNT && filter != null && !yours;
        boolean exiledPermanents = kind == StepKind.EXILE && stat == Stat.AMOUNT && filter != null && !yours
                && cardFilter == null;
        if ((stat == Stat.DIED || stat == Stat.COLORS || filter != null) && !removal && !damagedPermanents
                && !exiledPermanents) {
            throw new IllegalArgumentException("Only a sacrifice or destroy step records what it removed, its colors "
                    + "and whether it died, a damage step's count of the permanents dealt damage and an exile step's "
                    + "count of the permanents it exiled: " + kind);
        }
        boolean byPlayer = kind == StepKind.PAY_MANA || kind == StepKind.PAY_ENERGY || kind == StepKind.PAY_LIFE
                || kind == StepKind.SHUFFLE_INTO_LIBRARY || kind == StepKind.DISCARD || kind == StepKind.DRAW
                || kind == StepKind.CHOOSE_NUMBER;
        boolean perPlayer = kind == StepKind.REVEAL || byPlayer;
        if (stat == Stat.MOST_BY_A_PLAYER && (!byPlayer || yours || filter != null || cardFilter != null
                || !manaColors.isEmpty())) {
            throw new IllegalArgumentException("Only a step counted per player has a greatest part: " + kind);
        }
        boolean tapped = kind == StepKind.TAP && stat == Stat.AMOUNT;
        if (yours && !removal && !perPlayer && !tapped && !(kind == StepKind.RETURN && stat == Stat.AMOUNT)
                && !(kind == StepKind.CAST && stat == Stat.MANA_VALUE)
                && (kind != StepKind.EXILE || cardFilter != null
                || stat == Stat.STILL_EXILED || stat == Stat.FROM_HAND)) {
            throw new IllegalArgumentException(
                    "Only a removal, tap, return, reveal, cast, payment, shuffle, discard, draw or number step records whose "
                            + "what it acted on was: " + kind + " " + stat);
        }
        if (includesUnremoved && (kind != StepKind.DESTROY || stat == Stat.DIED)) {
            throw new IllegalArgumentException(
                    "Only a destroy step's count or stat covers what it didn't destroy: " + kind + " " + stat);
        }
        if (cardFilter != null && kind != StepKind.REVEAL
                && (kind != StepKind.EXILE && kind != StepKind.DISCARD || stat != Stat.AMOUNT || yours)
                && (kind != StepKind.PUT_INTO_GRAVEYARD || yours || !objectStat)
                && (kind != StepKind.MILL || yours || !objectStat && stat != Stat.AMOUNT
                && stat != Stat.IN_GRAVEYARD)) {
            throw new IllegalArgumentException("Only an exile, discard or mill step's count, a mill or graveyard"
                    + " step's stat or a reveal step is filtered as cards: " + kind + " " + stat);
        }
        if (stat == Stat.IN_GRAVEYARD && kind != StepKind.MILL) {
            throw new IllegalArgumentException("Only a mill step counts the cards it put into a graveyard: " + kind);
        }
        if (stat == Stat.STILL_EXILED && kind != StepKind.EXILE) {
            throw new IllegalArgumentException("Only an exile step's cards can still be exiled: " + kind);
        }
        if (stat == Stat.FROM_HAND && kind != StepKind.EXILE) {
            throw new IllegalArgumentException("Only an exile step counts the cards from a hand: " + kind);
        }
        if (stat == Stat.NOT_PAID_FOR && (kind != StepKind.CHOOSE || yours || filter != null || cardFilter != null)) {
            throw new IllegalArgumentException("Only a choice of which to pay for counts what wasn't paid for: "
                    + kind);
        }
        if (stat == Stat.DIFFERENT_NAMES && (kind != StepKind.REVEAL || yours || filter != null || cardFilter != null)) {
            throw new IllegalArgumentException("Only a reveal step's cards are counted by their names: " + kind);
        }
        if (negativeKept && stat != Stat.POWER && stat != Stat.TOUGHNESS) {
            throw new IllegalArgumentException("Only a power or toughness can be negative: " + stat);
        }
    }

    /** The total of a stat. */
    public AmountThisWay(StepKind kind, Stat stat, PermanentPredicate filter, boolean yours,
                         boolean includesUnremoved, boolean negativeKept, CardPredicate cardFilter,
                         Set<ManaColor> manaColors) {
        this(kind, stat, filter, yours, includesUnremoved, negativeKept, cardFilter, manaColors, Aggregate.TOTAL);
    }

    /** The amount over every mana type. */
    public AmountThisWay(StepKind kind, Stat stat, PermanentPredicate filter, boolean yours,
                         boolean includesUnremoved, boolean negativeKept, CardPredicate cardFilter) {
        this(kind, stat, filter, yours, includesUnremoved, negativeKept, cardFilter, Set.of());
    }

    /** The amount over every card or removed permanent the other components count. */
    public AmountThisWay(StepKind kind, Stat stat, PermanentPredicate filter, boolean yours,
                         boolean includesUnremoved, boolean negativeKept) {
        this(kind, stat, filter, yours, includesUnremoved, negativeKept, null);
    }

    /** The amount over the removed permanents that count, a negative total read as 0. */
    public AmountThisWay(StepKind kind, Stat stat, PermanentPredicate filter, boolean yours,
                         boolean includesUnremoved) {
        this(kind, stat, filter, yours, includesUnremoved, false);
    }

    /** The amount over only the removed permanents matching {@code filter}, or those the amount's controller controlled. */
    public AmountThisWay(StepKind kind, Stat stat, PermanentPredicate filter, boolean yours) {
        this(kind, stat, filter, yours, false);
    }

    /** The {@code stat} of everything the most recent {@code kind} step recorded. */
    public AmountThisWay(StepKind kind, Stat stat) {
        this(kind, stat, null, false);
    }

    /** The amount the most recent {@code kind} step recorded. */
    public AmountThisWay(StepKind kind) {
        this(kind, Stat.AMOUNT);
    }

    /** "For each creature that died this way": how many of what the most recent removal step removed died. */
    public static AmountThisWay died(StepKind kind) {
        return new AmountThisWay(kind, Stat.DIED);
    }

    /**
     * "For each creature dealt damage this way" (Shellshock): how many of the permanents the most recent
     * {@link StepKind#DEAL_DAMAGE} step dealt damage to match {@code filter}, each counted once and judged as it is now
     * (a permanent dealt lethal damage is still on the battlefield until state-based actions are checked, CR 704.3); a
     * permanent the damage was redirected to counts, one whose damage was all prevented was dealt none and doesn't.
     */
    public static AmountThisWay permanentsDealtDamage(PermanentPredicate filter) {
        return new AmountThisWay(StepKind.DEAL_DAMAGE, Stat.AMOUNT, Objects.requireNonNull(filter, "filter"), false,
                false, false);
    }

    /**
     * "For each nontoken creature destroyed this way": this amount over only the removed permanents matching it. Over an
     * exile step's count it is "for each nontoken creature exiled this way" (Declaration in Stone): the permanents the
     * step exiled from the battlefield that match it as they last existed there (CR 608.2h), a card exiled from another
     * zone never.
     */
    public AmountThisWay matching(PermanentPredicate filter) {
        return new AmountThisWay(kind, stat, Objects.requireNonNull(filter, "filter"), yours, includesUnremoved,
                negativeKept);
    }

    /**
     * "The number of creatures you controlled that were destroyed [exiled, tapped] this way": this amount over only the
     * removed or tapped permanents the amount's controller controlled.
     */
    public AmountThisWay controlledByYou() {
        return new AmountThisWay(kind, stat, filter, true, includesUnremoved, negativeKept);
    }

    /**
     * "For each of those permanents" after a destroy step: this amount over every permanent the step's instruction
     * applied to, those it didn't destroy included.
     */
    public AmountThisWay includingUnremoved() {
        return new AmountThisWay(kind, stat, filter, yours, true, negativeKept);
    }

    /**
     * "Create a token whose power is equal to that card's power": this power or toughness total as it is, a negative
     * one included, for an effect that sets a creature's power or toughness to it (CR 107.1b).
     */
    public AmountThisWay keepingNegative() {
        return new AmountThisWay(kind, stat, filter, yours, includesUnremoved, true, cardFilter);
    }

    /**
     * "The greatest mana value among the milled cards": the greatest of this power, toughness or mana value over what
     * the step recorded, instead of their total.
     */
    public AmountThisWay greatest() {
        return new AmountThisWay(kind, stat, filter, yours, includesUnremoved, negativeKept, cardFilter, manaColors,
                Aggregate.GREATEST);
    }

    /** "The difference between the chosen creatures' powers": the greatest of this stat over what was chosen less the least. */
    public AmountThisWay difference() {
        return new AmountThisWay(kind, stat, filter, yours, includesUnremoved, negativeKept, cardFilter, manaColors,
                Aggregate.DIFFERENCE);
    }

    /** "The greatest mana value among cards exiled this way"; 0 when none was. */
    public static AmountThisWay greatestExiledManaValue() {
        return exiledManaValue().greatest();
    }

    /**
     * "For each blue card exiled this way", "the number of noncreature cards exiled this way": how many cards matching
     * {@code filter} the most recent exile step exiled.
     */
    public static AmountThisWay exiledCards(CardPredicate filter) {
        return new AmountThisWay(StepKind.EXILE, Stat.AMOUNT, null, false, false, false,
                Objects.requireNonNull(filter, "filter"));
    }

    /** "The total mana value of permanents destroyed this way": the last-known mana value of what a destroy step destroyed. */
    public static AmountThisWay destroyedManaValue() {
        return new AmountThisWay(StepKind.DESTROY, Stat.MANA_VALUE);
    }

    /** "The sacrificed creature's power": the last-known power of what the most recent sacrifice step sacrificed. */
    public static AmountThisWay sacrificedPower() {
        return new AmountThisWay(StepKind.SACRIFICE, Stat.POWER);
    }

    /** "That creature's toughness" after a sacrifice step. */
    public static AmountThisWay sacrificedToughness() {
        return new AmountThisWay(StepKind.SACRIFICE, Stat.TOUGHNESS);
    }

    /**
     * "Where X is the number of colors that creature was" after a sacrifice step: the colors of the sacrificed
     * permanent as it last existed on the battlefield (CR 608.2h), Bound.
     */
    public static AmountThisWay sacrificedColors() {
        return new AmountThisWay(StepKind.SACRIFICE, Stat.COLORS);
    }

    /** "Its mana value" after a sacrifice step. */
    public static AmountThisWay sacrificedManaValue() {
        return new AmountThisWay(StepKind.SACRIFICE, Stat.MANA_VALUE);
    }

    /** "If you reveal three cards with different names": how many of the revealed cards have different names. */
    public static AmountThisWay revealedDifferentNames() {
        return new AmountThisWay(StepKind.REVEAL, Stat.DIFFERENT_NAMES);
    }

    /** "For each of those cards that are still exiled": the exile step's cards that haven't left exile since. */
    public static AmountThisWay stillExiled() {
        return new AmountThisWay(StepKind.EXILE, Stat.STILL_EXILED);
    }

    /**
     * "Then draws cards equal to the greatest number of cards a player discarded this way" (Windfall): the most any
     * one player discarded in the most recent discard step.
     */
    public static AmountThisWay greatestDiscardedByAPlayer() {
        return new AmountThisWay(StepKind.DISCARD, Stat.MOST_BY_A_PLAYER);
    }

    /**
     * "Then draws that many cards" after "each player discards their hand" (Incendiary Command, Dark Deal): how many
     * cards the amount's controller discarded in the most recent discard step.
     */
    public static AmountThisWay discardedByYou() {
        return new AmountThisWay(StepKind.DISCARD).controlledByYou();
    }

    /**
     * "You gain 3 life for each land card discarded this way" (Gerrard's Verdict): how many cards matching
     * {@code filter} the most recent discard step discarded, each judged as the card is now, wherever it went.
     */
    public static AmountThisWay discardedCards(CardPredicate filter) {
        return new AmountThisWay(StepKind.DISCARD, Stat.AMOUNT, null, false, false, false,
                Objects.requireNonNull(filter, "filter"));
    }

    /**
     * "Damage equal to that card's power" after "if you discard a creature card this way" (Cragganwick Cremator): the
     * total power of the cards the most recent discard step discarded, each as it is now wherever it went.
     */
    public static AmountThisWay discardedPower() {
        return new AmountThisWay(StepKind.DISCARD, Stat.POWER);
    }

    /**
     * "Damage equal to that card's mana value" after "when you discard a card this way" (Narset of the Ancient Way,
     * Argentum Masticore): the total mana value of the cards the most recent discard step discarded, each as it is now
     * wherever it went.
     */
    public static AmountThisWay discardedManaValue() {
        return new AmountThisWay(StepKind.DISCARD, Stat.MANA_VALUE);
    }

    /** "For each card exiled from their hand this way": the exile step's cards that came from a hand. */
    public static AmountThisWay exiledFromHand() {
        return new AmountThisWay(StepKind.EXILE, Stat.FROM_HAND);
    }

    /** "The total mana value of all cards revealed this way" after a reveal step. */
    public static AmountThisWay revealedManaValue() {
        return new AmountThisWay(StepKind.REVEAL, Stat.MANA_VALUE);
    }

    /** "That card's mana value" in "each player reveals the top card of their library": the player's own cards'. */
    public static AmountThisWay manaValueRevealedByYou() {
        return revealedManaValue().controlledByYou();
    }

    /** "The number of nonland cards revealed this way": how many matching {@code filter} the reveal step showed. */
    public static AmountThisWay revealedCards(CardPredicate filter) {
        return revealed(Stat.AMOUNT, filter);
    }

    /**
     * "The total mana value of cards milled this way", "the milled card's mana value", "the total mana value of those
     * cards" after a mill step: of every card it milled that is in a public zone (CR 701.17c).
     */
    public static AmountThisWay milledManaValue() {
        return new AmountThisWay(StepKind.MILL, Stat.MANA_VALUE);
    }

    /**
     * "For each creature card milled this way" (Necron Monolith, Gorging Vulture): how many cards matching
     * {@code filter} the most recent mill step milled, each judged as it is where it went, a card a replacement
     * put into exile or a library instead included.
     */
    public static AmountThisWay milledCards(CardPredicate filter) {
        return new AmountThisWay(StepKind.MILL, Stat.AMOUNT, null, false, false, false,
                Objects.requireNonNull(filter, "filter"));
    }

    /**
     * "For each creature card put into a graveyard [your graveyard] this way" after a mill step (Dread Summons, Song of
     * Blood, Coerced Confession): how many cards matching {@code filter} the most recent mill step milled that are in a
     * graveyard, so a milled card a replacement exiled instead doesn't count.
     */
    public static AmountThisWay milledIntoGraveyard(CardPredicate filter) {
        return new AmountThisWay(StepKind.MILL, Stat.IN_GRAVEYARD, null, false, false, false,
                Objects.requireNonNull(filter, "filter"));
    }

    /**
     * "Deals damage ... equal to the greatest mana value among the milled cards" (Heretic's Punishment): the greatest
     * mana value of the cards the most recent mill step milled; 0 when it milled none.
     */
    public static AmountThisWay greatestMilledManaValue() {
        return milledManaValue().greatest();
    }

    /** "Its mana value" after "if a card [with the chosen name] was milled this way": of the milled cards matching {@code filter}. */
    public static AmountThisWay milledManaValue(CardPredicate filter) {
        return new AmountThisWay(StepKind.MILL, Stat.MANA_VALUE, null, false, false, false,
                Objects.requireNonNull(filter, "filter"));
    }

    /**
     * "The greatest power among creature cards put into your graveyard this way" (Discerning Taste): of the cards the
     * {@link StepKind#PUT_INTO_GRAVEYARD} step put there that {@code filter} matches, 0 when there is none.
     */
    public static AmountThisWay greatestPowerPutIntoGraveyard(CardPredicate filter) {
        return new AmountThisWay(StepKind.PUT_INTO_GRAVEYARD, Stat.POWER, null, false, false, false,
                Objects.requireNonNull(filter, "filter"), Set.of(), Aggregate.GREATEST);
    }

    /** "That card's power" after a reveal step: of the revealed cards matching {@code filter}. */
    public static AmountThisWay revealedPower(CardPredicate filter) {
        return revealed(Stat.POWER, filter);
    }

    /** "That card's toughness" after a reveal step: of the revealed cards matching {@code filter}. */
    public static AmountThisWay revealedToughness(CardPredicate filter) {
        return revealed(Stat.TOUGHNESS, filter);
    }

    private static AmountThisWay revealed(Stat stat, CardPredicate filter) {
        return new AmountThisWay(StepKind.REVEAL, stat, null, false, false, false,
                Objects.requireNonNull(filter, "filter"));
    }

    /** "The total amount of mana paid this way" after a payment step. */
    public static AmountThisWay manaPaid() {
        return new AmountThisWay(StepKind.PAY_MANA);
    }

    /**
     * "For each {B} or {R} spent this way" after a mana payment step: the mana of those types it paid (Balduvian
     * Fallen's cumulative upkeep).
     */
    public static AmountThisWay manaPaid(ManaColor... colors) {
        if (colors.length == 0) {
            throw new IllegalArgumentException("Name the mana types counted, or use manaPaid()");
        }
        return new AmountThisWay(StepKind.PAY_MANA, Stat.AMOUNT, null, false, false, false, null, Set.of(colors));
    }

    /** "That many", "the amount of {E} paid this way" after an energy payment step. */
    public static AmountThisWay energyPaid() {
        return new AmountThisWay(StepKind.PAY_ENERGY);
    }

    /** "That many", "the life paid this way" after a life payment step. */
    public static AmountThisWay lifePaid() {
        return new AmountThisWay(StepKind.PAY_LIFE);
    }

    /** "The amount of mana they paid this way": what the amount's controller paid. */
    public static AmountThisWay manaPaidByYou() {
        return manaPaid().controlledByYou();
    }

    /**
     * "For each card less than two a player draws this way" (Truce): how many cards the amount's controller drew in the
     * most recent draw step, a draw replaced by something else not among them.
     */
    public static AmountThisWay cardsYouDrew() {
        return new AmountThisWay(StepKind.DRAW).controlledByYou();
    }

    /** "Their number", "the number of items they revealed": the number the amount's controller chose secretly. */
    public static AmountThisWay numberYouChose() {
        return new AmountThisWay(StepKind.CHOOSE_NUMBER).controlledByYou();
    }

    /** "The highest number" the players of the most recent secret choice of numbers chose. */
    public static AmountThisWay highestNumberChosen() {
        return new AmountThisWay(StepKind.CHOOSE_NUMBER, Stat.MOST_BY_A_PLAYER);
    }

    /** "Then draws that many cards" after a shuffle-into-library step: what the amount's controller shuffled away. */
    public static AmountThisWay shuffledAwayByYou() {
        return new AmountThisWay(StepKind.SHUFFLE_INTO_LIBRARY).controlledByYou();
    }

    /**
     * "Where X is the noted number": the number the most recent note step noted ({@code NoteAmountEffect}), in the
     * resolution that noted it or in a delayed ability that resolution made (CR 603.7a), which keeps the number as it
     * was noted (CR 608.2h).
     */
    public static AmountThisWay noted() {
        return new AmountThisWay(StepKind.NOTE);
    }


    /**
     * "For each [object] they didn't pay for" after a choice of which to pay for ({@code ChoosePermanentsEffect
     * .eachChoosesWhichToPayFor}): how many of the objects the amount's controller was asked about they didn't pay
     * for, counted as they were asked (Fade Away's ruling: a creature sacrificed for mana while paying still counts).
     * Evaluated for each player ("each player sacrifices a permanent for each", {@code countPerSacrificingPlayer}).
     */
    public static AmountThisWay notPaidFor() {
        return new AmountThisWay(StepKind.CHOOSE, Stat.NOT_PAID_FOR);
    }

    /** "The exiled creature card's power" after an exile step. */
    public static AmountThisWay exiledPower() {
        return new AmountThisWay(StepKind.EXILE, Stat.POWER);
    }

    /** "The exiled card's toughness" after an exile step. */
    public static AmountThisWay exiledToughness() {
        return new AmountThisWay(StepKind.EXILE, Stat.TOUGHNESS);
    }

    /**
     * "Discard cards equal to that creature's toughness" after "return that card to the battlefield": the toughness of
     * what the most recent {@link StepKind#RETURN} step put onto the battlefield, as it is there now; one that didn't
     * enter, or entered as a noncreature permanent, counts 0. After "return target creature card from your graveyard to
     * your hand" it is that card's as it last existed in the graveyard (CR 608.2h).
     */
    public static AmountThisWay returnedToughness() {
        return new AmountThisWay(StepKind.RETURN, Stat.TOUGHNESS);
    }

    /**
     * "Damage equal to that card's power" after "return target creature card from your graveyard to your hand": the power
     * of what the most recent {@link StepKind#RETURN} step returned, a card put into a hand from a graveyard as it last
     * existed there (CR 608.2h); 0 when nothing was returned.
     */
    public static AmountThisWay returnedPower() {
        return new AmountThisWay(StepKind.RETURN, Stat.POWER);
    }

    /**
     * "Equal or lesser mana value" than "that permanent" after "return target permanent card to the battlefield": the
     * mana value of what the most recent {@link StepKind#RETURN} step put onto the battlefield, as it is there now
     * (Jailbreak), or of the card it put into a hand; one that didn't move counts 0.
     */
    public static AmountThisWay returnedManaValue() {
        return new AmountThisWay(StepKind.RETURN, Stat.MANA_VALUE);
    }

    /**
     * "Draw a card for each card returned to your hand this way": how many cards the most recent {@link StepKind#RETURN}
     * step put into the amount's controller's hand. A permanent its controller doesn't own goes to its owner's hand and
     * isn't counted; a melded permanent is two cards; a token is no card.
     */
    public static AmountThisWay cardsReturnedToYourHand() {
        return new AmountThisWay(StepKind.RETURN, Stat.AMOUNT, null, true);
    }

    /**
     * "Where X is the mana value of that card" after a card choice ({@code ChooseCardEffect}): the total mana value of
     * the cards the most recent {@link StepKind#CHOOSE} step chose, each as it is now wherever it went (O-Kagachi Made
     * Manifest's card returned to a hand).
     */
    public static AmountThisWay chosenManaValue() {
        return new AmountThisWay(StepKind.CHOOSE, Stat.MANA_VALUE);
    }

    /**
     * "You gain life equal to that creature card's toughness" after a card choice (Talara's Bane): the total toughness of
     * the cards the most recent {@link StepKind#CHOOSE} step chose, each as it is now wherever it went; a card that isn't
     * a creature has none (0).
     */
    public static AmountThisWay chosenToughness() {
        return new AmountThisWay(StepKind.CHOOSE, Stat.TOUGHNESS);
    }

    /**
     * "The total power of those creatures" after a choice of permanents ({@code ChoosePermanentsEffect}): the total power
     * of the permanents the most recent {@code kind} step chose ({@link StepKind#CHOOSE}, or {@link StepKind#CHOOSE_APART}
     * when a later choice follows), each as it is on the battlefield now; a negative total is kept, for an effect that sets
     * a power to it (CR 107.1b; Benthic Anomaly).
     */
    public static AmountThisWay chosenPermanentsPower(StepKind kind) {
        return chosenPermanents(kind, Stat.POWER);
    }

    /** "The total toughness of those creatures": {@link #chosenPermanentsPower}'s toughness. */
    public static AmountThisWay chosenPermanentsToughness(StepKind kind) {
        return chosenPermanents(kind, Stat.TOUGHNESS);
    }

    private static AmountThisWay chosenPermanents(StepKind kind, Stat stat) {
        if (kind != StepKind.CHOOSE && kind != StepKind.CHOOSE_APART) {
            throw new IllegalArgumentException("Only a choice chooses permanents: " + kind);
        }
        return new AmountThisWay(kind, stat).keepingNegative();
    }

    /**
     * "Damage equal to that card's power" after "put target creature card from your graveyard on top of your library"
     * (Dead Reckoning): the total power of the cards the most recent {@link StepKind#PUT_INTO_LIBRARY} step put there, a
     * card from a graveyard as it last existed there (CR 608.2h).
     */
    public static AmountThisWay putIntoLibraryPower() {
        return new AmountThisWay(StepKind.PUT_INTO_LIBRARY, Stat.POWER);
    }

    /**
     * "You gain life equal to its mana value" after "search ... for a card and exile it" (Seek): the total mana value of
     * the cards the most recent {@link StepKind#SEARCH} step found, each as it is now wherever the search put it.
     */
    public static AmountThisWay searchedManaValue() {
        return new AmountThisWay(StepKind.SEARCH, Stat.MANA_VALUE);
    }

    /**
     * "The card you own exiled this way" after "each player exiles the top card of their library" (Triple Triad): the
     * mana value of the cards the most recent exile step exiled that the amount's controller owns (a permanent it
     * exiled: controlled as it left).
     */
    public static AmountThisWay manaValueExiledByYou() {
        return exiledManaValue().controlledByYou();
    }

    /**
     * "Each player who owns a spell you cast this way loses life equal to its mana value" (Kefka, Dancing Mad), evaluated
     * for each player: the total mana value of the spells cast during this resolution whose cards the amount's controller
     * owns, each as the spell it is on the stack.
     */
    public static AmountThisWay manaValueOfYourSpellsCast() {
        return new AmountThisWay(StepKind.CAST, Stat.MANA_VALUE).controlledByYou();
    }

    /** "The exiled card's mana value", "that card's mana value" after an exile step. */
    public static AmountThisWay exiledManaValue() {
        return new AmountThisWay(StepKind.EXILE, Stat.MANA_VALUE);
    }
}
