package com.github.laxika.magicalvibes.model;

import java.util.UUID;

/**
 * An extra turn an effect gave a player (CR 500.7), waiting in {@link GameData#extraTurns} or under way as
 * {@link GameData#currentExtraTurn}. What the effect said about that turn goes with it, so it is lost when the turn is
 * skipped.
 *
 * @param sequence                the number a delayed ability about this turn names it by
 *                                ({@link DelayedReferents#duringExtraTurn})
 * @param skipsUntapStep          "skip the untap step of that turn" (Savor the Moment). It covers every untap step of
 *                                the turn, that of an additional beginning phase included (Sphinx of the Second Sun):
 *                                no ruling covers a turn with two of them
 * @param damageCantBePrevented   damage can't be prevented during the turn (Alchemist's Gambit)
 * @param powerUpAbilitiesDisabled Power-up abilities can't be activated during the turn (Kang the Conqueror)
 */
public record ExtraTurnGrant(long sequence, UUID playerId, boolean skipsUntapStep, boolean damageCantBePrevented,
                             boolean powerUpAbilitiesDisabled) {
}
