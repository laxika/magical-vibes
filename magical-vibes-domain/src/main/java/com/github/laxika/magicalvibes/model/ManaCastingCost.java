package com.github.laxika.magicalvibes.model;

/**
 * The mana a casting option is cast for (e.g. "{G}" for Ancient Grudge's flashback).
 */
public record ManaCastingCost(String manaCost, boolean treasureManaOnly) {

    public ManaCastingCost(String manaCost) {
        this(manaCost, false);
    }

    /** A mana cost that may be paid only with mana produced by Treasures. */
    public static ManaCastingCost treasureOnly(String manaCost) {
        return new ManaCastingCost(manaCost, true);
    }
}
