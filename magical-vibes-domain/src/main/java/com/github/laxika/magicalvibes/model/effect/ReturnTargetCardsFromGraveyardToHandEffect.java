package com.github.laxika.magicalvibes.model.effect;


import java.util.List;

/**
 * "Return up to two target creature cards from your graveyard to your hand. If this spell was bargained, you may put one
 * of those cards with mana value 4 or less onto the battlefield instead of putting it into your hand". The cards leave
 * the graveyard together, wherever each goes, so it is not a step for each place; a plain "return up to two target
 * creature cards from your graveyard to your hand" is {@link PutCardsIntoHandEffect}.
 *
 * @param targets                          the target cards, in your graveyard
 * @param bargainedBattlefieldMaxManaValue the greatest mana value the card put onto the battlefield instead may have
 */
public record ReturnTargetCardsFromGraveyardToHandEffect(CardSubject.TargetGraveyardCards targets,
                                                         int bargainedBattlefieldMaxManaValue) implements CardEffect {

    public ReturnTargetCardsFromGraveyardToHandEffect {
        if (bargainedBattlefieldMaxManaValue < 0) {
            throw new IllegalArgumentException("bargainedBattlefieldMaxManaValue cannot be negative");
        }
    }

    /** Returns only its target cards, so with none chosen ("up to N", CR 601.2c) it does nothing. */
    @Override
    public boolean actsOnlyOnItsTargets() {
        return true;
    }

    @Override
    public List<CardSubject.TargetGraveyardCards> graveyardTargets() {
        return List.of(targets);
    }
}
