package com.github.laxika.magicalvibes.model.rules;

import java.util.UUID;

/**
 * What a {@link TurnHistory} records happening to spells and abilities on the stack apart from their being cast or
 * activated: the crimes committed with them (CR 700.13, {@link ActionEvent.CrimeCommitted}) and the spells countered
 * (CR 701.6a, {@link SpellEvent.SpellCountered}).
 */
public final class StackHistory {

    private StackHistory() {
    }

    /** Whether {@code playerId} committed a crime (CR 700.13). */
    public static boolean committedCrime(TurnHistory history, UUID playerId) {
        return playerId != null && history.events(ActionEvent.CrimeCommitted.class)
                .anyMatch(crime -> playerId.equals(crime.playerId()));
    }

    /**
     * Whether a creature spell {@code playerId} controlled was countered by a spell or ability one of their opponents
     * controlled (Summoning Trap).
     */
    public static boolean creatureSpellCounteredByOpponent(TurnHistory history, UUID playerId) {
        return playerId != null && history.events(SpellEvent.SpellCountered.class)
                .anyMatch(countered -> countered.creatureSpell()
                        && playerId.equals(countered.spellControllerId())
                        && countered.counteringPlayerId() != null
                        && !playerId.equals(countered.counteringPlayerId()));
    }
}
