package com.github.laxika.magicalvibes.model.amount;

import com.github.laxika.magicalvibes.model.ManaColor;

/**
 * Count of {@code color} mana symbols in the mana costs of all permanents the controller controls (chroma: Springjack
 * Shepherd, Primalcrux). Hybrid and Phyrexian symbols of that color each count once (see
 * {@link com.github.laxika.magicalvibes.model.ManaCost#countColorSymbols}); generic and {@code X} symbols never count.
 * {@link Devotion} counts devotion increases too.
 */
public record ColorManaSymbolsAmongControlledPermanents(ManaColor color) implements DynamicAmount {
}
