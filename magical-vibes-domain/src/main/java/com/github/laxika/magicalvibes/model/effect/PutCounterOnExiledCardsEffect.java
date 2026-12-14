package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.StepKind;

import java.util.Objects;

/**
 * "... with a [name] counter on it" / "and put a [name] counter on each of them" after an exile step, or "put two time
 * counters on target card in exile": each card {@code cards} names that is in exile gets {@code count}
 * {@code counter} counters, in the one store for counters on exiled cards ({@code GameData.exiledCardCounters}). A
 * card that has left exile since is a new object (CR 400.7) and gets none; a step that exiled nothing names nothing
 * (Altaïr Ibn-La'Ahad, The Animus, Rex, Cyber-Hound, Grolnok, the Omnivore, Pako, Arcane Retriever, Karn, Scion of
 * Urza). A fetch counter also makes the effect's controller the card's exiler (Pako's "cards exiled with fetch counters
 * by you"). {@code cards} may be a target ({@link Subjects#targetExiledCard}), then the effect declares it.
 *
 * @param cards        which cards
 * @param counter      the kind of counter
 * @param count        how many each card gets
 * @param gainsSuspend "if it doesn't have suspend, it gains suspend" (time counters only): each card that got the
 *                     counters has suspend for as long as it stays exiled (Soovril, Patient Antiquarian)
 */
public record PutCounterOnExiledCardsEffect(CardSubject cards, CounterType counter, int count, boolean gainsSuspend)
        implements CardEffect {

    public PutCounterOnExiledCardsEffect {
        Objects.requireNonNull(cards, "cards");
        Objects.requireNonNull(counter, "counter");
        if (cards.declaresTarget() && !(cards instanceof CardSubject.TargetExiledCard)) {
            throw new IllegalArgumentException("A target card has to be a target card in exile: " + cards);
        }
        if (count < 1) {
            throw new IllegalArgumentException("At least one counter: " + count);
        }
        if (gainsSuspend && counter != CounterType.TIME) {
            throw new IllegalArgumentException("Only a card with time counters gains suspend: " + counter);
        }
    }

    /** {@code count} {@code counter} counters on each card. */
    public PutCounterOnExiledCardsEffect(CardSubject cards, CounterType counter, int count) {
        this(cards, counter, count, false);
    }

    /** One counter on each card. */
    public PutCounterOnExiledCardsEffect(CardSubject cards, CounterType counter) {
        this(cards, counter, 1);
    }

    /** "Put [count] refine counters on it" of the cards the exile step before it exiled. */
    public static PutCounterOnExiledCardsEffect refineOnCardsExiledThisWay(int count) {
        return new PutCounterOnExiledCardsEffect(
                Subjects.cardsThisWay(StepKind.EXILE), CounterType.REFINE, count);
    }

    /** "Put a [counter] counter on it" of the cards the exile step before it exiled. */
    public static PutCounterOnExiledCardsEffect onCardsExiledThisWay(CounterType counter) {
        return new PutCounterOnExiledCardsEffect(Subjects.cardsThisWay(StepKind.EXILE), counter);
    }

    /** "Put [count] time counters on [cards]. If it doesn't have suspend, it gains suspend." */
    public static PutCounterOnExiledCardsEffect timeCountersGainingSuspend(CardSubject cards, int count) {
        return new PutCounterOnExiledCardsEffect(cards, CounterType.TIME, count, true);
    }

    @Override
    public TargetSpec targetSpec() {
        return cards.targetSpec();
    }

    @Override
    public boolean targetsAllExiledCardsInAbility() {
        return cards instanceof CardSubject.TargetExiledCard target && !target.exiledWithSource();
    }
}
