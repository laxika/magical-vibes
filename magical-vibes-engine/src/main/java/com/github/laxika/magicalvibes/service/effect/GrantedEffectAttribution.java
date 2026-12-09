package com.github.laxika.magicalvibes.service.effect;

import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.text.GameText;

/**
 * Display-only source attribution for an effect granted to a permanent by a continuous effect.
 * The effect instance is kept internal to the engine and is never serialized.
 *
 * @param source the source that granted it, a face-down one named only to the players who may look at it
 *               (CR 708.5), rendered for each viewer as the view is projected
 * @param effect the granted effect
 */
public record GrantedEffectAttribution(GameText source, CardEffect effect) {
}
