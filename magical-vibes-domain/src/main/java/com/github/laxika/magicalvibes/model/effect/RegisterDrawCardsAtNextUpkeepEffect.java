package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.Fixed;

/**
 * "That player draws {@code count} cards at the beginning of the next turn's upkeep", where the player is the owner of
 * the graveyard this entry's targeted cards are in (Lodestone Bauble), or, with no card targeted, the player chosen
 * anyway (its ruling), which the engine takes to be the entry's controller. Must be listed before any effect that moves
 * those cards out of the graveyard. Any other delayed draw is
 * {@code RegisterDelayedStepTriggerEffect.atNextTurnsUpkeep(DrawCardEffect…)}, with the drawer bound by
 * {@code ofThatPlayer}.
 *
 * @param count the number of cards drawn at the next upkeep
 */
public record RegisterDrawCardsAtNextUpkeepEffect(int count) implements CardDrawingEffect {

    /** "That player draws {@code count} cards at the beginning of the next turn's upkeep" (Lodestone Bauble). */
    public static RegisterDrawCardsAtNextUpkeepEffect targetGraveyardOwner(int count) {
        return new RegisterDrawCardsAtNextUpkeepEffect(count);
    }

    @Override
    public DynamicAmount drawnCardAmount() {
        return new Fixed(count);
    }
}
