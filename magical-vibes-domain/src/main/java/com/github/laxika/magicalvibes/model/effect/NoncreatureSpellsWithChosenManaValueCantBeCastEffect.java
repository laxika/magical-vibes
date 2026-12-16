package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.Permanent;

/** Static restriction used by Sanctum Prelate. */
public record NoncreatureSpellsWithChosenManaValueCantBeCastEffect()
        implements SpellCastingRestrictionEffect {

    @Override
    public boolean preventsCasting(GameData gameData, Card mostRecentSpell, Card candidateSpell) {
        return false;
    }

    @Override
    public boolean preventsCasting(GameData gameData, Permanent source, Card mostRecentSpell, Card candidateSpell) {
        return preventsCasting(gameData, source, mostRecentSpell, candidateSpell, null);
    }

    @Override
    public boolean preventsCasting(GameData gameData, Permanent source, Card mostRecentSpell, Card candidateSpell,
                                   Integer chosenX) {
        Integer chosenNumber = source == null ? null : source.getChosenNumber();
        if (chosenNumber == null || candidateSpell == null
                || candidateSpell.hasType(CardType.CREATURE)
                || candidateSpell.hasType(CardType.LAND)) {
            return false;
        }

        ManaCost manaCost = gameData.manaCostOf(candidateSpell);
        if (manaCost != null && manaCost.hasX()) {
            if (chosenX == null) {
                return false;
            }
            return gameData.manaValueOf(candidateSpell)
                    + chosenX * Math.max(1, manaCost.getXSymbolCount())
                    == chosenNumber;
        }
        return gameData.manaValueOf(candidateSpell) == chosenNumber;
    }
}
