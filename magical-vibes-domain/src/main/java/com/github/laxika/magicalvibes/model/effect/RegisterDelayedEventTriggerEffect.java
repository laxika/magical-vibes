package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.condition.Condition;

import java.util.List;
import java.util.Objects;

/**
 * "When [event], [effects]": a delayed triggered ability on an event (CR 603.7a), the event sibling of
 * {@link RegisterDelayedStepTriggerEffect}. It is made about one of two things:
 * <ul>
 *   <li>what an exile step of the same resolution exiled ({@code permanent} {@code null}): its effects name those cards
 *       as a later step of the resolution would ({@code Subjects.cardsThisWay(EXILE)}), each only in the stay it was
 *       exiled to (CR 603.7c); none is made when the step exiled nothing;</li>
 *   <li>"that creature", the permanent {@code permanent} names as this resolves ({@link #aboutWhenSourceLeaves}, …):
 *       "when this artifact leaves the battlefield this turn, destroy that creature". Its effects name that permanent
 *       as {@code Subjects.triggering()}, and of several ("exile those tokens when this creature leaves the
 *       battlefield") all of them as {@code Subjects.triggeringAll()}; they don't affect one once it has left the
 *       battlefield, even if it came back (CR 603.7c, 400.7). None is made when {@code permanent} names none.</li>
 *   <li>the leaving or the dying of the permanent {@code permanent} names ({@link Event#PERMANENT_LEAVES},
 *       {@link #whenLeaves}, {@link #whenLeavesThisTurn}; {@link Event#PERMANENT_DIES}, {@link #whenDies}): "when that
 *       creature leaves the battlefield this turn, sacrifice this creature", "when that creature dies, draw a card".
 *       One is made about each permanent it names ("when that token leaves the battlefield" after a creation a
 *       doubler made two of), and its effects' "this" is the ability's source (CR 603.7e); none is made when
 *       {@code permanent} names none. Its effects also name what the resolution exiled, each card only in that stay
 *       ({@code Subjects.cardsThisWay(EXILE)}): the cards of its exile step ("when that token leaves the battlefield,
 *       put the exiled card into your hand"), or with none the ability's own card its cost exiled ("return this card
 *       to the battlefield when that token dies").</li>
 * </ul>
 * None is made when its event can no longer happen: the source left the battlefield before this resolved (CR 603.7a).
 * One whose event already happened before this resolved ("becomes untapped") waits for the next time (CR 603.7a).
 *
 * @param event     what it waits for
 * @param effects   what it does
 * @param permanent "that creature" it is about, as this resolves: the target another effect of the ability declares
 *                  ({@code Subjects.target()}; this one declares none), or the permanent an earlier step put onto the
 *                  battlefield ({@code Subjects.returned()}), or those an earlier step created
 *                  ({@code Subjects.createdThisResolution()}); {@code null} for one about the exile step
 * @param thisTurn  whether it has the stated duration "this turn": it ends with the turn if it hasn't triggered;
 *                  without it, it triggers only the next time its event occurs (CR 603.7b)
 * @param interveningIf the "if" after its trigger condition ("when that creature dies, if it has an egg counter on
 *                  it"), checked as it triggers and again as it resolves (CR 603.4); {@code null} for none
 */
public record RegisterDelayedEventTriggerEffect(Event event, List<CardEffect> effects, PermanentSubject permanent,
                                                boolean thisTurn, Condition interveningIf) implements CardEffect {

    /** The events a delayed ability waits for. */
    public enum Event {
        /** "When this artifact leaves the battlefield": the next time, whenever that is (CR 603.7b). */
        SOURCE_LEAVES,
        /**
         * "When this creature leaves the battlefield or becomes untapped", whichever happens first (Merieke Ri Berit,
         * Giant Oyster). Only for one about a permanent.
         */
        SOURCE_LEAVES_OR_UNTAPS,
        /**
         * "When this creature becomes untapped or you lose control of this creature", whichever happens first; its
         * leaving the battlefield loses you control of it too (Coffin Queen). Only for one about a permanent.
         */
        SOURCE_UNTAPS_OR_CONTROL_LOST,
        /**
         * "When an exiled card enters under your control this way": the next time a card an exile until the source
         * leaves the battlefield returned enters under the ability's controller's control; the entering permanent is
         * {@code Subjects.triggering()}.
         */
        EXILED_CARD_RETURNS,
        /**
         * "When you cast a spell this way": the next time this turn the ability's controller casts one of the exiled
         * cards, which is {@code Subjects.triggeringCard()}.
         */
        YOU_CAST_EXILED_CARD,
        /**
         * "When that creature leaves the battlefield": the next time the permanent the ability is about leaves (Kjeldoran
         * Elite Guard, Runesword). Only for one about a permanent; its effects' "this" is the ability's source.
         */
        PERMANENT_LEAVES,
        /**
         * "When that creature dies": the next time the permanent the ability is about is put into a graveyard from the
         * battlefield (CR 700.4). Only for one about a permanent; its effects' "this" is the ability's source, and
         * that creature is its triggering permanent as it last existed on the battlefield (CR 603.10a).
         */
        PERMANENT_DIES;

        /** Whether this is an event of the permanent the ability is about, not of its source. */
        public boolean ofPermanent() {
            return this == PERMANENT_LEAVES || this == PERMANENT_DIES;
        }

        /** Whether this is an event of the ability's source permanent. */
        public boolean ofSource() {
            return this == SOURCE_LEAVES || this == SOURCE_LEAVES_OR_UNTAPS || this == SOURCE_UNTAPS_OR_CONTROL_LOST;
        }
    }

    public RegisterDelayedEventTriggerEffect {
        Objects.requireNonNull(event, "event");
        effects = List.copyOf(effects);
        if (permanent != null && !event.ofSource() && !event.ofPermanent()) {
            throw new IllegalArgumentException("Only an ability on an event of its source is about a permanent: "
                    + event);
        }
        if (permanent == null && (event == Event.SOURCE_LEAVES_OR_UNTAPS
                || event == Event.SOURCE_UNTAPS_OR_CONTROL_LOST || event.ofPermanent())) {
            throw new IllegalArgumentException("An ability on an untap or a permanent's leaving is about a permanent: "
                    + event);
        }
        if (thisTurn && permanent == null) {
            throw new IllegalArgumentException("Only an ability about a permanent lasts this turn: " + event);
        }
    }

    /** {@code event}, about {@code permanent} (or the exile step when {@code null}), with no intervening "if". */
    public RegisterDelayedEventTriggerEffect(Event event, List<CardEffect> effects, PermanentSubject permanent,
                                             boolean thisTurn) {
        this(event, effects, permanent, thisTurn, null);
    }

    /** {@code effects} on {@code event}, about the exile step. */
    public RegisterDelayedEventTriggerEffect(Event event, List<CardEffect> effects) {
        this(event, effects, null, false);
    }

    /** "When this [permanent] leaves the battlefield, [effects]", about the exile step. */
    public static RegisterDelayedEventTriggerEffect whenSourceLeaves(CardEffect... effects) {
        return new RegisterDelayedEventTriggerEffect(Event.SOURCE_LEAVES, List.of(effects));
    }

    /** "When an exiled card enters under your control this way, [effects]." */
    public static RegisterDelayedEventTriggerEffect whenExiledCardReturns(CardEffect... effects) {
        return new RegisterDelayedEventTriggerEffect(Event.EXILED_CARD_RETURNS, List.of(effects));
    }

    /** "When you cast a spell this way, [effects]." */
    public static RegisterDelayedEventTriggerEffect whenYouCastExiledCard(CardEffect... effects) {
        return new RegisterDelayedEventTriggerEffect(Event.YOU_CAST_EXILED_CARD, List.of(effects));
    }

    /**
     * "Exile those tokens when this creature leaves the battlefield" (Stangg, Mysterio, Master of Illusion), about the
     * permanents {@code permanent} names ({@code Subjects.createdThisResolution()}), with no stated duration
     * (CR 603.7b): its effects name them as {@code Subjects.triggeringAll()}.
     */
    public static RegisterDelayedEventTriggerEffect aboutWhenSourceLeaves(PermanentSubject permanent,
                                                                         CardEffect... effects) {
        return new RegisterDelayedEventTriggerEffect(Event.SOURCE_LEAVES, List.of(effects),
                Objects.requireNonNull(permanent, "permanent"), false);
    }

    /**
     * "When this [permanent] leaves the battlefield this turn, [effects] that creature" (War Barge, Phantasmal Mount),
     * about the permanent {@code permanent} names.
     */
    public static RegisterDelayedEventTriggerEffect aboutWhenSourceLeavesThisTurn(PermanentSubject permanent,
                                                                                 CardEffect... effects) {
        return new RegisterDelayedEventTriggerEffect(Event.SOURCE_LEAVES, List.of(effects),
                Objects.requireNonNull(permanent, "permanent"), true);
    }

    /**
     * "When that token leaves the battlefield, [effects]" (Stangg's "sacrifice Stangg", Splintering Wind, Mechtitan
     * Core), one about each permanent {@code permanent} names as this resolves ({@code Subjects.createdThisResolution()}),
     * with no stated duration (CR 603.7b).
     */
    public static RegisterDelayedEventTriggerEffect whenLeaves(PermanentSubject permanent, CardEffect... effects) {
        return new RegisterDelayedEventTriggerEffect(Event.PERMANENT_LEAVES, List.of(effects),
                Objects.requireNonNull(permanent, "permanent"), false);
    }

    /**
     * "When that creature leaves the battlefield this turn, [effects]" (Kjeldoran Elite Guard's "sacrifice this
     * creature"), about the permanent {@code permanent} names as this resolves.
     */
    public static RegisterDelayedEventTriggerEffect whenLeavesThisTurn(PermanentSubject permanent,
                                                                       CardEffect... effects) {
        return new RegisterDelayedEventTriggerEffect(Event.PERMANENT_LEAVES, List.of(effects),
                Objects.requireNonNull(permanent, "permanent"), true);
    }

    /**
     * "When that creature dies, if [condition], [effects]" (Xira, the Golden Sting's "if it has an egg counter on it":
     * {@code TriggeringPermanentMatches}, read as the creature last existed), about the permanent {@code permanent}
     * names as this resolves, with no stated duration (CR 603.7b); {@code interveningIf} {@code null} for none.
     */
    public static RegisterDelayedEventTriggerEffect whenDies(PermanentSubject permanent, Condition interveningIf,
                                                             CardEffect... effects) {
        return new RegisterDelayedEventTriggerEffect(Event.PERMANENT_DIES, List.of(effects),
                Objects.requireNonNull(permanent, "permanent"), false, interveningIf);
    }

    /**
     * "When that creature dies this turn, [effects]" (Golden Guardian: {@code Subjects.source()}), about the permanent
     * {@code permanent} names as this resolves; the card it became is {@code Subjects.triggeringCards()}.
     */
    public static RegisterDelayedEventTriggerEffect whenDiesThisTurn(PermanentSubject permanent,
                                                                     CardEffect... effects) {
        return new RegisterDelayedEventTriggerEffect(Event.PERMANENT_DIES, List.of(effects),
                Objects.requireNonNull(permanent, "permanent"), true);
    }

    /**
     * "When this creature leaves the battlefield or becomes untapped, [effects] that creature" (Merieke Ri Berit,
     * Giant Oyster), about the permanent {@code permanent} names, with no stated duration.
     */
    public static RegisterDelayedEventTriggerEffect aboutWhenSourceLeavesOrUntaps(PermanentSubject permanent,
                                                                                 CardEffect... effects) {
        return new RegisterDelayedEventTriggerEffect(Event.SOURCE_LEAVES_OR_UNTAPS, List.of(effects),
                Objects.requireNonNull(permanent, "permanent"), false);
    }

    /**
     * "When this creature becomes untapped or you lose control of this creature, [effects] that creature" (Coffin
     * Queen), about the permanent {@code permanent} names, with no stated duration.
     */
    public static RegisterDelayedEventTriggerEffect aboutWhenSourceUntapsOrControlLost(PermanentSubject permanent,
                                                                                      CardEffect... effects) {
        return new RegisterDelayedEventTriggerEffect(Event.SOURCE_UNTAPS_OR_CONTROL_LOST, List.of(effects),
                Objects.requireNonNull(permanent, "permanent"), false);
    }
}
