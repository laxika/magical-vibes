package com.github.laxika.magicalvibes.model.effect;

import java.util.List;
import java.util.Objects;

/**
 * "That card perpetually gains offspring {1}": each card {@code cards} names gets offspring {@code cost} (CR 702.175a)
 * for as long as it is that card (digital only), in the store of perpetually granted abilities
 * ({@code GameData.perpetualAbilityGrants}), off its copiable values (CR 707.2). Both of offspring's abilities are
 * granted: the optional additional cost, which every cast path reads in whichever zone the card is cast from, and the
 * enters trigger that reads whether that cost was paid. A choice ("choose a white creature card in your hand") is the
 * {@code ChooseCardEffect} before it, over {@code Subjects.cardsThisWay(StepKind.CHOOSE)}.
 *
 * <p>A card with no kicker of its own gains the cost as one, offered and paid as a printed offspring is (not kicker,
 * CR 702.33d, so it doesn't kick the spell). A card that already has one gains another instance, paid separately and
 * triggering for its own payment only (CR 702.175b), as a single-payment additional mana cost.</p>
 *
 * @param cards the cards that gain it; a hand's or library's are named in no log (CR 400.2)
 * @param cost  the offspring cost
 */
public record PerpetuallyGrantOffspringEffect(CardSubject cards, String cost) implements CardEffect {

    public PerpetuallyGrantOffspringEffect {
        Objects.requireNonNull(cards, "cards");
        if (cost == null || cost.isBlank()) {
            throw new IllegalArgumentException("Offspring has a cost");
        }
    }

    @Override
    public List<CardSubject.TargetGraveyardCards> graveyardTargets() {
        return CardSubject.graveyardTargetsOf(cards);
    }

    @Override
    public TargetSpec targetSpec() {
        return cards.targetSpec();
    }
}
