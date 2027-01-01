package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * "You may have this creature enter as a copy of any [type label] on the battlefield [, except ...]" (Clone): a
 * replacement effect (CR 614.1c) on a card entering the battlefield. Everything here applies only when its controller
 * chooses something to copy; a permanent that copies nothing enters as itself.
 *
 * @param filter                the permanents it may copy, or {@code null} when it copies a card in a graveyard
 * @param cardFilter            the cards in any graveyard it may copy, or {@code null} when it copies a permanent
 * @param typeLabel             what it copies, as the prompts name it ("creature you control")
 * @param exceptions            the exceptions that always apply, part of the copy's copiable values (CR 707.9b)
 * @param conditionalExceptions the exceptions that apply only when something is so as it enters (CR 707.9f)
 * @param entersTapped          "enter tapped as a copy"
 * @param counters              the counters the copy enters with beside those its copied abilities give it
 * @param lastsOneTurn          whether it is a copy only until end of turn (Cursed Mirror)
 * @param reflexiveEffects      "when you do, ..." about the copied permanent, as the target of these effects, which the
 *                              ability doesn't target (Wall of Stolen Identity)
 */
public record CopyPermanentOnEnterEffect(
        PermanentPredicate filter,
        CardPredicate cardFilter,
        String typeLabel,
        CopyExceptions exceptions,
        List<ConditionalExceptions> conditionalExceptions,
        boolean entersTapped,
        List<EntryCounters> counters,
        boolean lastsOneTurn,
        List<CardEffect> reflexiveEffects
) implements ReplacementEffect {

    /** What has to be so, as the copy enters, for one of its exceptions to apply. */
    public enum When {
        ALWAYS,
        /** "If it's a creature": the copy itself, not what it copies (CR 707.9f). */
        COPY_IS_CREATURE,
        /** "If it's a planeswalker": the copy itself, not what it copies (CR 707.9f). */
        COPY_IS_PLANESWALKER,
        /** "If you control that creature." */
        YOU_CONTROL_THE_COPIED,
        /** "If that creature doesn't have vanishing." */
        COPIED_LACKS_VANISHING,
        /** "If this creature was embalmed." */
        EMBALMED
    }

    /** "Except [exceptions] if [when]". */
    public record ConditionalExceptions(When when, CopyExceptions exceptions) {

        public ConditionalExceptions {
            Objects.requireNonNull(when, "when");
            exceptions.requireFixedPowerToughness();
        }
    }

    /** "Except it enters with [amount] additional [type] counters on it if [when]". */
    public record EntryCounters(When when, CounterType type, DynamicAmount amount) {

        public EntryCounters {
            Objects.requireNonNull(when, "when");
            Objects.requireNonNull(type, "type");
            Objects.requireNonNull(amount, "amount");
        }
    }

    public CopyPermanentOnEnterEffect {
        if ((filter == null) == (cardFilter == null)) {
            throw new IllegalArgumentException("A copy is of a permanent or of a card in a graveyard");
        }
        exceptions.requireFixedPowerToughness();
        conditionalExceptions = List.copyOf(conditionalExceptions);
        counters = List.copyOf(counters);
        reflexiveEffects = List.copyOf(reflexiveEffects);
    }

    /** "You may have this permanent enter as a copy of any [type label] on the battlefield." */
    public static CopyPermanentOnEnterEffect of(PermanentPredicate filter, String typeLabel) {
        return new CopyPermanentOnEnterEffect(filter, null, typeLabel, CopyExceptions.NONE, List.of(), false,
                List.of(), false, List.of());
    }

    /** "You may have this permanent enter as a copy of any [type label] in a graveyard." */
    public static CopyPermanentOnEnterEffect ofGraveyardCard(CardPredicate cardFilter, String typeLabel) {
        return new CopyPermanentOnEnterEffect(null, cardFilter, typeLabel, CopyExceptions.NONE, List.of(), false,
                List.of(), false, List.of());
    }

    /** This copy "except ..." ({@link CopyExceptions}). */
    public CopyPermanentOnEnterEffect except(CopyExceptions exceptions) {
        return new CopyPermanentOnEnterEffect(filter, cardFilter, typeLabel, exceptions, conditionalExceptions,
                entersTapped, counters, lastsOneTurn, reflexiveEffects);
    }

    /** This copy, also "except ... if [when]". */
    public CopyPermanentOnEnterEffect exceptWhen(When when, CopyExceptions exceptions) {
        return new CopyPermanentOnEnterEffect(filter, cardFilter, typeLabel, this.exceptions,
                and(conditionalExceptions, new ConditionalExceptions(when, exceptions)), entersTapped, counters,
                lastsOneTurn, reflexiveEffects);
    }

    /** "Enter tapped as a copy." */
    public CopyPermanentOnEnterEffect tapped() {
        return new CopyPermanentOnEnterEffect(filter, cardFilter, typeLabel, exceptions, conditionalExceptions, true,
                counters, lastsOneTurn, reflexiveEffects);
    }

    /** "Except it enters with [amount] additional [type] counters on it." */
    public CopyPermanentOnEnterEffect withCounters(CounterType type, DynamicAmount amount) {
        return withCounters(new EntryCounters(When.ALWAYS, type, amount));
    }

    /** "Except it enters with [amount] additional [type] counters on it if [when]." */
    public CopyPermanentOnEnterEffect withCountersWhen(When when, CounterType type, int amount) {
        return withCounters(new EntryCounters(when, type, new Fixed(amount)));
    }

    private CopyPermanentOnEnterEffect withCounters(EntryCounters more) {
        return new CopyPermanentOnEnterEffect(filter, cardFilter, typeLabel, exceptions, conditionalExceptions,
                entersTapped, and(counters, more), lastsOneTurn, reflexiveEffects);
    }

    /** "It becomes a copy until end of turn." */
    public CopyPermanentOnEnterEffect untilEndOfTurn() {
        return new CopyPermanentOnEnterEffect(filter, cardFilter, typeLabel, exceptions, conditionalExceptions,
                entersTapped, counters, true, reflexiveEffects);
    }

    /** "When you do, [effects]", which name the copied permanent {@code Subjects.target()}. */
    public CopyPermanentOnEnterEffect whenYouDo(CardEffect... effects) {
        if (filter == null) {
            throw new IllegalArgumentException("Only a copied permanent is affected by the reflexive ability");
        }
        return new CopyPermanentOnEnterEffect(filter, null, typeLabel, exceptions, conditionalExceptions,
                entersTapped, counters, lastsOneTurn, List.of(effects));
    }

    private static <T> List<T> and(List<T> present, T more) {
        List<T> all = new ArrayList<>(present);
        all.add(more);
        return all;
    }
}
