package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import java.util.List;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;

import java.util.Objects;

/**
 * "Put that card into your hand", "return it to its owner's hand": each card {@link #cards()} names that is in a
 * graveyard ("a permanent card from among the cards milled this way", "that card" of a dies trigger), in exile, in the
 * command zone ("put your commander into your hand from the command zone"), revealed or looked at in a library ("then puts it
 * into their hand": {@code Subjects.cardsThisWay(StepKind.REVEAL)}, Duskmantle Seer), or outside the game ("you put
 * that card into your hand" of cards revealed from outside the game, Extrapolate the Impossible), is put into its
 * owner's hand (CR 400.3). It follows a step that exiled the cards and, usually, a step that may have moved them on, read as
 * {@code Subjects.cardsThisWay(StepKind.EXILE, filter)}: "you may cast it without paying its mana cost … If you don't,
 * put that card into your hand" after a free {@link CastCardEffect} (Breaching Dragonstorm,
 * Bre of Clan Stoutarm, Solstice Revelations: a cast card has left exile, so it is not named, CR 400.7), or the
 * declined half of "put that card onto the battlefield or into your hand" (Ketria, Illuna, Apex of Wishes). A card the
 * subject finds in another zone stays there.
 *
 * <p>A {@code StepKind.RETURN} step: the cards it put into a hand, their owners, each one's hand entry, so "discard those
 * cards at the beginning of the next end step" is {@code RegisterDelayedStepTriggerEffect.aboutPutIntoHand(...,
 * DiscardSpecificCardEffect.of(Subjects.cardsThisWay(StepKind.RETURN)))}.
 *
 * @param cards the cards put into their owners' hands
 */
public record PutCardsIntoHandEffect(CardSubject cards) implements CardEffect {

    public PutCardsIntoHandEffect {
        Objects.requireNonNull(cards, "cards");
        if (cards.inHiddenZone() && !cards.lookedAt()) {
            throw new IllegalArgumentException("The step names cards in a public zone or revealed ones: " + cards);
        }
    }

    /** "Return target [card] from your graveyard to your hand"; {@code filter} is {@code null} for any card. */
    public static PutCardsIntoHandEffect targetFromYourGraveyard(CardPredicate filter) {
        return new PutCardsIntoHandEffect(Subjects.targetCard(filter, GraveyardSearchScope.CONTROLLERS_GRAVEYARD));
    }

    /** "Return all [cards] from your graveyard to your hand": every card of it matching {@code filter}. */
    public static PutCardsIntoHandEffect allFromYourGraveyard(CardPredicate filter) {
        return new PutCardsIntoHandEffect(Subjects.cardsInYourGraveyard(filter));
    }

    /**
     * "Return up to {@code max} [cards] from your graveyard to your hand": you choose among those matching
     * {@code filter} ({@code null} for any) as the effect resolves ({@code what} names them: "creature cards"), then
     * they are put into your hand together.
     */
    public static SequenceEffect upToFromYourGraveyard(DynamicAmount max, CardPredicate filter, String what) {
        return chosenFromYourGraveyard(
                ChooseCardEffect.upTo(Subjects.cardsInYourGraveyard(filter), max, fromGraveyard(what)));
    }

    /**
     * "Return {@code count} [cards] from your graveyard to your hand": {@link #upToFromYourGraveyard} that many, all
     * of them unasked when there are no more.
     */
    public static SequenceEffect fromYourGraveyard(DynamicAmount count, CardPredicate filter, String what) {
        return chosenFromYourGraveyard(
                ChooseCardEffect.exactly(Subjects.cardsInYourGraveyard(filter), count, fromGraveyard(what)));
    }

    /**
     * "Put a card exiled with this into its owner's hand": you choose one of {@code cards}, which are in a public zone
     * ({@code Subjects.exiledWithSource()}), from a list of them, unasked when there is only one.
     */
    public static SequenceEffect oneOf(CardSubject cards) {
        String prompt = "Choose one of these cards to put into its owner's hand.";
        return SequenceEffect.of(
                ChooseCardEffect.oneOf(cards, "one of those cards").pickingInWholeList(prompt, prompt),
                new PutCardsIntoHandEffect(Subjects.cardsThisWay(StepKind.CHOOSE)));
    }

    /** The cards of your graveyard {@code choice} chooses, put into your hand together. */
    public static SequenceEffect chosenFromYourGraveyard(ChooseCardEffect choice) {
        return SequenceEffect.of(choice, new PutCardsIntoHandEffect(Subjects.cardsThisWay(StepKind.CHOOSE)));
    }

    private static String fromGraveyard(String what) {
        return what + " from your graveyard to return to your hand";
    }

    @Override
    public List<CardSubject.TargetGraveyardCards> graveyardTargets() {
        return CardSubject.graveyardTargetsOf(cards);
    }

    /** Moves only its target cards, so with none chosen ("up to N", CR 601.2c) it does nothing. */
    @Override
    public boolean actsOnlyOnItsTargets() {
        return !graveyardTargets().isEmpty();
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
