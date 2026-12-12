package com.github.laxika.magicalvibes.model.effect;

import java.util.Objects;

/**
 * "Put that card into your hand", "return it to its owner's hand": each card {@link #cards()} names that is in a
 * graveyard ("a permanent card from among the cards milled this way", "that card" of a dies trigger), in exile, in the
 * command zone ("put your commander into your hand from the command zone"), revealed in a library ("then puts it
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
        if (cards.inHiddenZone()) {
            throw new IllegalArgumentException("The step names cards in a public zone or revealed ones: " + cards);
        }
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
