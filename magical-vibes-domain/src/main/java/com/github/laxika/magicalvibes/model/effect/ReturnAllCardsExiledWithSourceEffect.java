package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;

import java.util.Objects;
import java.util.Set;

/**
 * Returns all cards exiled with the source permanent (tracked via
 * {@code GameData.exiledCards} by source permanent ID) to the battlefield. Used as a
 * death trigger by cards like Helvault whose abilities accumulate exiled cards and
 * release them when the source is put into a graveyard from the battlefield, and as a
 * sacrifice ability by Endless Sands and Cold Storage. With {@link #cards()} it puts the cards a
 * card subject names in exile onto the battlefield instead ({@link #putOntoBattlefield}).
 *
 * @param underControllerControl when {@code true} the cards return under the ability
 *        controller's control ("under your control", Cold Storage); when {@code false}
 *        under their owners' control (Helvault, Endless Sands).
 * @param filter optional predicate restricting which exiled cards return; {@code null} returns all
 *        cards
 * @param turnFaceUp when {@code true}, turn every card exiled with the source face up before
 *        returning the matching cards (Pyxis of Pandemonium)
 * @param grantedKeywords keywords granted indefinitely to each card returned to the battlefield
 * @param basePower optional permanent base-power override for each returned permanent
 * @param baseToughness optional permanent base-toughness override for each returned permanent
 * @param grantedSubtype optional subtype added to each returned permanent
 * @param enteringCounterType optional counter put on each returned permanent as it enters
 * @param enterTapped whether returned permanents enter tapped
 * @param useLinkedSource whether the cards are those exiled with the permanent the source is linked to (its
 *        {@code LinkedChoice.CREATOR} as the source last existed), not with the source itself
 * @param sacrificeAtEndStep whether returned permanents are sacrificed at the beginning of the next end step
 * @param enterFaceDown whether returned permanents enter face down as 2/2 artifact creatures;
 *                      {@code grantedSubtype}, when present, is included among their face-down subtypes
 * @param cards the cards put onto the battlefield instead of those exiled with the source, each one the subject
 *        names that is in exile; {@code null} for the cards exiled with the source
 */
public record ReturnAllCardsExiledWithSourceEffect(boolean underControllerControl,
                                                   CardPredicate filter,
                                                   boolean turnFaceUp,
                                                   Set<Keyword> grantedKeywords,
                                                   Integer basePower,
                                                   Integer baseToughness,
                                                   CardSubtype grantedSubtype,
                                                   CounterType enteringCounterType,
                                                   boolean enterTapped, boolean useLinkedSource,
                                                   boolean sacrificeAtEndStep,
                                                   boolean enterFaceDown,
                                                   CardSubject cards) implements CardEffect {

    public ReturnAllCardsExiledWithSourceEffect {
        if (cards != null && cards.declaresTarget()) {
            throw new IllegalArgumentException("The step names the cards an earlier step moved: " + cards);
        }
    }

    /**
     * "Put [those cards] onto the battlefield" under your control: each card {@code cards} names that is in exile,
     * entering together (an Aura asks what it enchants, CR 303.4f, and stays in exile with nothing to enchant,
     * CR 303.4g). "Put all artifact cards exiled this way onto the battlefield" is
     * {@code cardsThisWay(StepKind.EXILE, artifact)} (Tezzeret, Master of the Bridge).
     */
    public static ReturnAllCardsExiledWithSourceEffect putOntoBattlefield(CardSubject cards) {
        return new ReturnAllCardsExiledWithSourceEffect(true, null, false, Set.of(), null, null, null, null,
                false, false, false, false, Objects.requireNonNull(cards, "cards"));
    }

    /** "Return [those cards] to the battlefield under their owners' control": each card {@code cards} names in exile. */
    public static ReturnAllCardsExiledWithSourceEffect returnToBattlefield(CardSubject cards) {
        return new ReturnAllCardsExiledWithSourceEffect(false, null, false, Set.of(), null, null, null, null,
                false, false, false, false, Objects.requireNonNull(cards, "cards"));
    }

    public ReturnAllCardsExiledWithSourceEffect() {
        this(false, null, false, Set.of(), null, null, null, null, false, false, false, false, null);
    }

    public ReturnAllCardsExiledWithSourceEffect(boolean underControllerControl) {
        this(underControllerControl, null, false, Set.of(), null, null, null, null, false, false, false, false, null);
    }

    public ReturnAllCardsExiledWithSourceEffect(CardPredicate filter) {
        this(false, filter, false, Set.of(), null, null, null, null, false, false, false, false, null);
    }

    public ReturnAllCardsExiledWithSourceEffect(boolean underControllerControl,
                                                CardPredicate filter,
                                                boolean turnFaceUp) {
        this(underControllerControl, filter, turnFaceUp, Set.of(), null, null, null, null, false, false, false, false, null);
    }

    public ReturnAllCardsExiledWithSourceEffect(boolean underControllerControl,
                                                CardPredicate filter,
                                                boolean turnFaceUp,
                                                Set<Keyword> grantedKeywords) {
        this(underControllerControl, filter, turnFaceUp, grantedKeywords,
                null, null, null, null, false, false, false, false, null);
    }
    public ReturnAllCardsExiledWithSourceEffect(boolean underControllerControl, CardPredicate filter,
            boolean turnFaceUp, Set<Keyword> grantedKeywords, boolean enterTapped, boolean useLinkedSource) {
        this(underControllerControl, filter, turnFaceUp, grantedKeywords, null, null, null, null,
                enterTapped, useLinkedSource, false, false, null);
    }

    public ReturnAllCardsExiledWithSourceEffect(boolean underControllerControl, CardPredicate filter,
            boolean turnFaceUp, Set<Keyword> grantedKeywords, boolean enterTapped, boolean useLinkedSource,
            boolean sacrificeAtEndStep) {
        this(underControllerControl, filter, turnFaceUp, grantedKeywords, null, null, null, null,
                enterTapped, useLinkedSource, sacrificeAtEndStep, false, null);
    }

    public ReturnAllCardsExiledWithSourceEffect(boolean underControllerControl, CardPredicate filter,
            boolean turnFaceUp, Set<Keyword> grantedKeywords, Integer basePower, Integer baseToughness,
            CardSubtype grantedSubtype, CounterType enteringCounterType) {
        this(underControllerControl, filter, turnFaceUp, grantedKeywords, basePower, baseToughness,
                grantedSubtype, enteringCounterType, false, false, false, false, null);
    }

    public ReturnAllCardsExiledWithSourceEffect(boolean underControllerControl, CardPredicate filter,
            boolean turnFaceUp, Set<Keyword> grantedKeywords, Integer basePower, Integer baseToughness,
            CardSubtype grantedSubtype, CounterType enteringCounterType, boolean enterTapped,
            boolean useLinkedSource) {
        this(underControllerControl, filter, turnFaceUp, grantedKeywords, basePower, baseToughness,
                grantedSubtype, enteringCounterType, enterTapped, useLinkedSource, false, false, null);
    }

    public ReturnAllCardsExiledWithSourceEffect(boolean underControllerControl, CardPredicate filter,
            boolean turnFaceUp, Set<Keyword> grantedKeywords, Integer basePower, Integer baseToughness,
            CardSubtype grantedSubtype, CounterType enteringCounterType, boolean enterTapped,
            boolean useLinkedSource, boolean sacrificeAtEndStep) {
        this(underControllerControl, filter, turnFaceUp, grantedKeywords, basePower, baseToughness,
                grantedSubtype, enteringCounterType, enterTapped, useLinkedSource,
                sacrificeAtEndStep, false, null);
    }

    /** Returns matching source-tracked cards under your control as face-down 2/2 Cybermen. */
    public static ReturnAllCardsExiledWithSourceEffect faceDownUnderControllerControl(
            CardPredicate filter, CardSubtype subtype) {
        return new ReturnAllCardsExiledWithSourceEffect(
                true, filter, false, Set.of(), null, null, subtype, null,
                false, false, false, true, null);
    }
}
