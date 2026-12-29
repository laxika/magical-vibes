package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.effect.CostEffect;

import java.util.List;

/**
 * Retrace (CR 702.81): "You may cast this card from your graveyard by discarding a land card in
 * addition to paying its other costs." Uses the card's normal mana cost plus the additional cost of
 * discarding a land card, and — unlike flashback — does not exile the card afterwards, so it goes to
 * the graveyard normally and can be retraced again (e.g. Cenn's Enlistment).
 */
public record Retrace() implements CastingOption {


    @Override
    public ManaCastingCost mana() {
        return null;
    }

    @Override
    public List<CostEffect> costs() {
        return List.of();
    }
}
