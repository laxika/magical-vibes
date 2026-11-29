package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.GameData;

import java.util.Set;

/**
 * Static effect: players can't cast a spell that shares a color with the most recently cast spell
 * this turn. Colorless spells have no colors to share.
 */
public record CantCastSpellsSharingColorWithMostRecentSpellEffect()
        implements SpellCastingRestrictionEffect {

    @Override
    public boolean preventsCasting(GameData gameData, Card mostRecentSpell, Card candidateSpell) {
        if (mostRecentSpell == null || candidateSpell == null) {
            return false;
        }
        Set<CardColor> candidateColors = gameData.colorsOf(candidateSpell);
        return gameData.colorsOf(mostRecentSpell).stream().anyMatch(candidateColors::contains);
    }
}
