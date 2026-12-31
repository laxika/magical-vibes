package com.github.laxika.magicalvibes.model.condition;

import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;

import java.util.Objects;

/**
 * "If you do", "if [a card is drawn | it was sacrificed | that spell is countered | damage is dealt] this way": the
 * most recent {@code kind} step of the resolving entry did something, as it recorded on the entry's resolution
 * scratchpad ({@code StackEntry.getResolutionResults().outcome(kind)}). The steps run in the order written
 * (CR 608.2c), so the step this reads came before. A step that did nothing (a draw that was replaced, a permanent
 * that regenerated or is indestructible, an uncounterable spell, damage that was prevented) fails the condition, and
 * so does an entry with no such step. A permanent counts wherever it ended up: a creature sacrificed into exile
 * instead of the graveyard was still sacrificed. Use it with a {@code ConditionalEffect} after that step, since it
 * is only meaningful as the entry resolves; "if you don't" is a {@link NotCondition} of it.
 *
 * <p>{@code minimum} is how much the step must have done: 1 for "if you do", the written number for "when you draw
 * four cards this way" ({@link #atLeast}): a step that did less than it was told, a library running out, did not do
 * the written action (The Royal Scions' ruling: fewer than four cards drawn don't trigger its "when you do").
 *
 * <p>{@code minimumAmount} is a minimum counted as the condition is judged ({@link #atLeast(StepKind, DynamicAmount)}):
 * "sacrifice that many nontoken permanents. If you can't" is a sacrifice step that sacrificed fewer than the event's
 * value (Lich); a minimum of 0 or less is always met. {@code minimum} is then 1 and unread.
 *
 * <p>{@code filter} is "if a [Dinosaur | nonred permanent] is dealt damage this way", "if you sacrifice an Island this
 * way" ({@link #toA}): one of the permanents the step recorded, as it is on the battlefield now, matches it
 * ({@code minimum} is then 1). A permanent a sacrifice, destroy or exile step removed is judged as it last existed on the
 * battlefield, with its layered characteristics (CR 608.2h).
 *
 * <p>{@code cardFilter} is "if it was a creature card", "when you exile a nonland card this way", "if a land card is
 * discarded this way" ({@link #toACard}): one of the cards an {@link StepKind#EXILE} step exiled from a graveyard, a
 * library or a hand, or a {@link StepKind#DISCARD} step discarded, matches it, judged as the card is now wherever it
 * went (a card keeps its characteristics in a graveyard or exile; CR 608.2h); a permanent an exile step exiled as the
 * card it became in exile ("if the exiled card is a God card", Deicide). A milled or chosen card is judged the same
 * way ("if a creature card was milled this way"), and so is a revealed card ("if no creature cards were revealed this
 * way") and a card a {@link StepKind#RETURN} step returned to a hand ("if it's a Zombie card", Cemetery Recruitment); a
 * permanent a return step put onto the battlefield is judged as a permanent ({@link #toA}). A card a
 * {@link StepKind#SEARCH} step found is judged as it is now wherever the search put it, the battlefield included ("if
 * it's an instant or sorcery card", Oriq Loremage; "if it has mana value less than the sacrificed permanent's",
 * Anchor to Reality, whose X the filter reads). A card a {@link StepKind#CONJURE} step conjured into a hand, a library, a
 * graveyard or exile is judged as it is now in that zone ("if it has mana value 3 or less, you may put it onto the
 * battlefield", Viconia, Disciple of Rebirth); a permanent conjured onto the battlefield is judged as a permanent
 * ({@link #toA}).
 *
 * <p>{@code player} is "if a player is dealt damage this way", "if you win the bidding" ({@link #toAPlayer}): one of the
 * players the step recorded has that relation to the controller ({@link PlayerRelation#ANY} for any player), whatever
 * the step's amount.
 *
 * <p>{@code died} is "if that creature dies this way", "if that artifact is put into a graveyard this way"
 * ({@link #died}): a permanent the most recent {@link StepKind#DESTROY} or {@link StepKind#SACRIFICE} step removed was put
 * into a graveyard from the battlefield (CR 700.4), as its departure recorded it. One a replacement exiled or returned to
 * a hand instead was destroyed or sacrificed but didn't die; a token put into a graveyard died before it ceased to exist
 * (the Tuktuk Scrapper ruling). With a {@code filter} the permanent that died must
 * match it as it last existed on the battlefield ("if a white creature dies this way").
 *
 * <p>{@code shared} is "if two cards that share a card type are discarded this way" (Rowdy Crew), "if two cards that
 * share all their card types were milled this way" (Demonic Covenant) ({@link #twoSharing}): two of the cards the step
 * recorded, judged as each is now wherever it went like a {@code cardFilter}, have a card type in common, or exactly the
 * same card types. Only card types count, not supertypes or subtypes (both cards' rulings; CR 205.2a lists the card
 * types).
 *
 * @param kind       the kind of step read
 * @param minimum    the least amount the step must have recorded; at least 1
 * @param filter     a permanent the step recorded must match it; {@code null} for any outcome
 * @param cardFilter a card the step exiled or discarded must match it; {@code null} for any outcome
 * @param player     a player the step recorded must have this relation to the controller; {@code null} for any outcome
 * @param died       a permanent the step removed must have died; only for a destroy or sacrifice step
 * @param shared     how two of the step's cards must share their card types; {@code null} for any outcome
 * @param minimumAmount the least amount the step must have recorded, counted as it is judged; {@code null} for
 *                   {@code minimum}
 */
public record HappenedThisWay(StepKind kind, int minimum, PermanentPredicate filter, CardPredicate cardFilter,
                              PlayerRelation player, boolean died, SharedTypes shared, DynamicAmount minimumAmount)
        implements ResolutionCondition {

    /** How two cards a step recorded share their card types ({@link #twoSharing}). */
    public enum SharedTypes {
        /** "Two cards that share a card type": at least one card type in common. */
        A_CARD_TYPE,
        /** "Two cards that share all their card types": exactly the same card types. */
        ALL_CARD_TYPES
    }

    public HappenedThisWay {
        Objects.requireNonNull(kind, "kind");
        if (minimum < 1) {
            throw new IllegalArgumentException("A step happened if it did at least 1: " + minimum);
        }
        if ((filter != null || cardFilter != null) && minimum != 1) {
            throw new IllegalArgumentException("A filtered step result counts no minimum: " + minimum);
        }
        if ((filter != null || cardFilter != null) && player != null) {
            throw new IllegalArgumentException("A step result is filtered as permanents, cards or players, one of them");
        }
        if (player != null && minimum != 1) {
            throw new IllegalArgumentException("A step result filtered by its players counts no minimum: " + minimum);
        }
        if (filter != null && cardFilter != null) {
            throw new IllegalArgumentException("A step result is filtered as permanents or as cards, not both");
        }
        if (died && (kind != StepKind.DESTROY && kind != StepKind.SACRIFICE || minimum != 1 || cardFilter != null
                || player != null)) {
            throw new IllegalArgumentException("Only a destroy or sacrifice step's permanents die this way: " + kind);
        }
        if (cardFilter != null && kind != StepKind.EXILE && kind != StepKind.DISCARD && kind != StepKind.MILL
                && kind != StepKind.CHOOSE && kind != StepKind.REVEAL && kind != StepKind.RETURN
                && kind != StepKind.SEARCH && kind != StepKind.CONJURE) {
            throw new IllegalArgumentException(
                    "Only an exile, discard, mill, choose, reveal, return, search or conjure step's cards are judged by"
                            + " a card filter: " + kind);
        }
        if (shared != null && (minimum != 1 || filter != null || cardFilter != null || player != null || died
                || kind != StepKind.EXILE && kind != StepKind.DISCARD && kind != StepKind.MILL
                && kind != StepKind.CHOOSE && kind != StepKind.REVEAL && kind != StepKind.RETURN
                && kind != StepKind.SEARCH)) {
            throw new IllegalArgumentException("Only the cards of an exile, discard, mill, choose, reveal, return or"
                    + " search step share card types, unfiltered: " + kind);
        }
        if (minimumAmount != null && (minimum != 1 || filter != null || cardFilter != null || player != null || died
                || shared != null)) {
            throw new IllegalArgumentException("A counted minimum reads the step's amount alone: " + minimumAmount);
        }
    }

    public HappenedThisWay(StepKind kind, int minimum, PermanentPredicate filter, CardPredicate cardFilter,
                           PlayerRelation player, boolean died, SharedTypes shared) {
        this(kind, minimum, filter, cardFilter, player, died, shared, null);
    }

    public HappenedThisWay(StepKind kind, int minimum, PermanentPredicate filter, CardPredicate cardFilter,
                           PlayerRelation player, boolean died) {
        this(kind, minimum, filter, cardFilter, player, died, null);
    }

    public HappenedThisWay(StepKind kind, int minimum, PermanentPredicate filter, CardPredicate cardFilter,
                           PlayerRelation player) {
        this(kind, minimum, filter, cardFilter, player, false);
    }

    public HappenedThisWay(StepKind kind, int minimum, PermanentPredicate filter, CardPredicate cardFilter) {
        this(kind, minimum, filter, cardFilter, null);
    }

    public HappenedThisWay(StepKind kind, int minimum, PermanentPredicate filter) {
        this(kind, minimum, filter, null);
    }

    public HappenedThisWay(StepKind kind, int minimum) {
        this(kind, minimum, null);
    }

    /**
     * "If it was a creature card", "if a creature card was exiled this way", "when you exile a nonland card this way",
     * "if a creature card was discarded this way": the most recent {@code kind} step (an exile or discard step) exiled
     * or discarded a card that matches {@code filter}.
     */
    public static HappenedThisWay toACard(StepKind kind, CardPredicate filter) {
        return new HappenedThisWay(kind, 1, null, Objects.requireNonNull(filter, "filter"));
    }

    /**
     * "If two cards that share a card type are discarded this way", "if two cards that share all their card types were
     * milled this way": two of the cards the most recent {@code kind} step recorded share their card types as
     * {@code shared} says.
     */
    public static HappenedThisWay twoSharing(StepKind kind, SharedTypes shared) {
        return new HappenedThisWay(kind, 1, null, null, null, false, Objects.requireNonNull(shared, "shared"));
    }

    /**
     * "If a Dinosaur is dealt damage this way", "if the sacrificed creature was a Hamster": the most recent
     * {@code kind} step recorded a permanent that, on the battlefield now or as a sacrificed, destroyed or returned
     * one last existed, matches {@code filter} ("if another Desert was returned this way", Arid Archway).
     */
    public static HappenedThisWay toA(StepKind kind, PermanentPredicate filter) {
        return new HappenedThisWay(kind, 1, Objects.requireNonNull(filter, "filter"));
    }

    /**
     * "If a player is dealt damage this way" ({@code ANY}), "if you win the bidding" ({@code SELF}): the most recent
     * {@code kind} step recorded a player who has {@code relation} to the controller.
     */
    public static HappenedThisWay toAPlayer(StepKind kind, PlayerRelation relation) {
        return new HappenedThisWay(kind, 1, null, null, Objects.requireNonNull(relation, "relation"));
    }

    /** "If you do": the most recent {@code kind} step did anything. */
    public HappenedThisWay(StepKind kind) {
        this(kind, 1);
    }

    /** "When you mill four cards this way": the most recent {@code kind} step did at least {@code minimum}. */
    public static HappenedThisWay atLeast(StepKind kind, int minimum) {
        return new HappenedThisWay(kind, minimum);
    }

    /**
     * The most recent {@code kind} step did at least {@code minimum}, counted as the condition is judged: "sacrifice that
     * many nontoken permanents. If you can't" is {@code NotCondition(atLeast(SACRIFICE, new EventValue()))} (Lich).
     */
    public static HappenedThisWay atLeast(StepKind kind, DynamicAmount minimum) {
        return new HappenedThisWay(kind, 1, null, null, null, false, null, Objects.requireNonNull(minimum, "minimum"));
    }

    /** "If you do", "if you find a card this way" after a library search: it found a card. */
    public static HappenedThisWay searched() {
        return new HappenedThisWay(StepKind.SEARCH);
    }

    /** "If you do" after an exile step: it exiled something. */
    public static HappenedThisWay exiled() {
        return new HappenedThisWay(StepKind.EXILE);
    }

    /** "If you can't" after "turn this creature face up" ({@link StepKind#TURN_FACE_UP}), negated: it turned one up. */
    public static HappenedThisWay turnedFaceUp() {
        return new HappenedThisWay(StepKind.TURN_FACE_UP);
    }

    /** "If you do" after a return-to-hand step: it returned something. */
    public static HappenedThisWay returned() {
        return new HappenedThisWay(StepKind.RETURN);
    }

    /** "If you do" after a token step: it created a token. */
    public static HappenedThisWay created() {
        return new HappenedThisWay(StepKind.CREATE_TOKEN);
    }

    /** "If you do" after a discard step: it discarded a card. */
    public static HappenedThisWay discarded() {
        return new HappenedThisWay(StepKind.DISCARD);
    }

    /** "If you do" after a draw step: it drew a card. */
    public static HappenedThisWay drew() {
        return new HappenedThisWay(StepKind.DRAW);
    }

    /** "If you do" / "if it was sacrificed this way" after a sacrifice step. */
    public static HappenedThisWay sacrificed() {
        return new HappenedThisWay(StepKind.SACRIFICE);
    }

    /** "Remove a counter from it. If you do": the most recent remove-counters step removed at least one counter. */
    public static HappenedThisWay removedCounters() {
        return new HappenedThisWay(StepKind.REMOVE_COUNTERS);
    }

    /**
     * "If that creature dies this way", "if that artifact is put into a graveyard this way" after a destroy or sacrifice
     * step: a permanent it removed was put into a graveyard from the battlefield (CR 700.4).
     */
    public static HappenedThisWay died(StepKind kind) {
        return new HappenedThisWay(kind, 1, null, null, null, true);
    }

    /**
     * "If a white creature dies this way" after a destroy or sacrifice step: a permanent it removed that, as it last
     * existed on the battlefield, matches {@code filter} died (CR 700.4, 608.2h).
     */
    public static HappenedThisWay died(StepKind kind, PermanentPredicate filter) {
        return new HappenedThisWay(kind, 1, Objects.requireNonNull(filter, "filter"), null, null, true);
    }

    /** "If it was destroyed this way" after a destroy step. */
    public static HappenedThisWay destroyed() {
        return new HappenedThisWay(StepKind.DESTROY);
    }

    /** "If that spell is countered this way" after a counter step. */
    public static HappenedThisWay countered() {
        return new HappenedThisWay(StepKind.COUNTER_SPELL);
    }

    /** "If you copy a spell this way"; "if you don't" is {@code new NotCondition(copied())}. */
    public static HappenedThisWay copied() {
        return new HappenedThisWay(StepKind.COPY_SPELL);
    }

    /**
     * "If you cast it" after a {@code CastCardEffect} step: a spell was cast during the resolution; "if you don't cast
     * it" is its {@link NotCondition}.
     */
    public static HappenedThisWay cast() {
        return new HappenedThisWay(StepKind.CAST);
    }

    /** "You may behold a [quality]. If you do" after a {@code BeholdEffect} step: the player beheld (CR 701.4a). */
    public static HappenedThisWay beheld() {
        return new HappenedThisWay(StepKind.BEHOLD);
    }

    /**
     * "You may collect evidence N. If you do / When you do" after a {@code CollectEvidenceEffect} step: the player
     * collected evidence, evidence 0 included (CR 701.59a).
     */
    public static HappenedThisWay collectedEvidence() {
        return new HappenedThisWay(StepKind.COLLECT_EVIDENCE);
    }

    /** "You may forage. If you do / When you do" after a {@code ForageEffect} step: the player foraged (CR 701.61a). */
    public static HappenedThisWay foraged() {
        return new HappenedThisWay(StepKind.FORAGE);
    }

    /**
     * "You may abandon this scheme. If you do" after the scheme's {@code SacrificeSelfEffect}: the scheme was abandoned
     * (CR 701.33b), which it can't be once it is no longer face up (CR 701.33a).
     */
    public static HappenedThisWay abandoned() {
        return new HappenedThisWay(StepKind.ABANDON);
    }

    /**
     * "You may suspect one of them. If you do" after a {@code SuspectEffect} step: a creature became suspected, which
     * one already suspected can't again (CR 701.60d).
     */
    public static HappenedThisWay suspected() {
        return new HappenedThisWay(StepKind.SUSPECT);
    }

    /** "Transform [convert] this. If you do / When you do" after a transform step: the source transformed. */
    public static HappenedThisWay transformed() {
        return new HappenedThisWay(StepKind.TRANSFORM);
    }

    @Override
    public String conditionName() {
        return died ? "died this way" : shared != null ? "two cards " + sharing() + " " + verb() + " this way"
                : verb() + " this way";
    }

    @Override
    public String conditionNotMetReason() {
        return died ? "nothing died this way" : shared != null ? "no two cards " + sharing() + " " + verb() + " this way"
                : "nothing was " + verb() + " this way";
    }

    private String sharing() {
        return shared == SharedTypes.A_CARD_TYPE ? "sharing a card type" : "sharing all their card types";
    }

    private String verb() {
        return switch (kind) {
            case DRAW -> "drawn";
            case DISCARD -> "discarded";
            case MILL -> "milled";
            case EXILE -> "exiled";
            case DESTROY -> "destroyed";
            case SACRIFICE -> "sacrificed";
            case RETURN -> "returned";
            case CREATE_TOKEN -> "created";
            case DEAL_DAMAGE -> "dealt damage";
            case GAIN_LIFE -> "gained";
            case LOSE_LIFE -> "lost";
            case PUT_COUNTERS -> "given counters";
            case REMOVE_COUNTERS -> "stripped of counters";
            case COUNTER_SPELL -> "countered";
            case COPY_SPELL -> "copied";
            case MANIFEST -> "manifested";
            case TRANSFORM -> "transformed";
            case PUT_INTO_GRAVEYARD -> "put into a graveyard";
            case SEEK -> "sought";
            case CHOOSE, CHOOSE_APART -> "chosen";
            case CHOOSE_OPTION -> "chosen as an option";
            case CHOOSE_NUMBER -> "chosen as a number";
            case NAME -> "named";
            case REVEAL -> "revealed";
            case PAY_MANA, PAY_ENERGY, PAY_LIFE -> "paid";
            case SHUFFLE_INTO_LIBRARY -> "shuffled into a library";
            case PUT_INTO_LIBRARY -> "put into a library";
            case NOTE -> "noted";
            case GAIN_CONTROL -> "taken over";
            case VOTE -> "voted";
            case CONJURE -> "conjured";
            case TAP -> "tapped";
            case GOAD -> "goaded";
            case TURN_FACE_UP -> "turned face up";
            case SUSPECT -> "suspected";
            case SEARCH -> "found";
            case BID -> "bid";
            case ATTACH -> "attached";
            case UNATTACH -> "unattached";
            case FLIP -> "won in a flip";
            case CAST -> "cast";
            case BEHOLD -> "beheld";
            case COLLECT_EVIDENCE -> "collected as evidence";
            case FORAGE -> "foraged";
            case ABANDON -> "abandoned";
            case LOOK -> "looked at";
        };
    }
}
