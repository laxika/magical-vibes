package com.github.laxika.magicalvibes.model;

/**
 * The foretell cost of a foretold card (CR 702.143a): {@code manaCost}, or, when {@code manaCost} is {@code null}, its
 * mana cost reduced by {@code genericReduction} generic mana. That one is read for the face the card is cast as, as only
 * the characteristics of the face being cast are evaluated: a split card's half (CR 709.3a), the prototype mana cost
 * (CR 719.3a), a modal double-faced card's back face (CR 712.8c).
 */
public record ForetellCost(ManaCost manaCost, int genericReduction) {

    /** A foretell cost that is {@code manaCost}, however the card is cast. */
    public static ForetellCost of(ManaCost manaCost) {
        return new ForetellCost(manaCost, 0);
    }

    /** "Its foretell cost is its mana cost reduced by {genericReduction}." */
    public static ForetellCost reducedManaCost(int genericReduction) {
        return new ForetellCost(null, genericReduction);
    }

    /** What a cast of {@code face} pays, or {@code null} when that face has no mana cost to reduce (CR 118.6). */
    public ManaCost forFace(GameData gameData, Card face) {
        if (manaCost != null) {
            return manaCost;
        }
        String ownManaCost = gameData.baseManaCostOf(face);
        return ownManaCost == null ? null : new ManaCost(ownManaCost)
                .reducedBy(new ManaCost("{" + genericReduction + "}")).withoutUnusedReduction();
    }
}
