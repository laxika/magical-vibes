package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;

/**
 * A static effect that can prevent a spell from being cast based on cast-time card information.
 */
public interface SpellCastingRestrictionEffect extends CardEffect {

    boolean preventsCasting(GameData gameData, Card mostRecentSpell, Card candidateSpell);

    default boolean preventsCasting(GameData gameData, Permanent source, Card mostRecentSpell, Card candidateSpell) {
        return preventsCasting(gameData, mostRecentSpell, candidateSpell);
    }

    /** Restriction check after a spell's X value has been chosen. */
    default boolean preventsCasting(GameData gameData, Permanent source, Card mostRecentSpell, Card candidateSpell,
                                    Integer chosenX) {
        return preventsCasting(gameData, source, mostRecentSpell, candidateSpell);
    }

    default boolean preventsCastingFromTopOfLibrary(Card topCard, Card candidateSpell) {
        return false;
    }

    default boolean restrictsDefendingPlayerWhileSourceAttacking() {
        return false;
    }
}
