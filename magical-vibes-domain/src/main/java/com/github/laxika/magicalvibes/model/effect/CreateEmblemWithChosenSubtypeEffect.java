package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.Keyword;

import java.util.Set;

/**
 * Creates an emblem whose static effect applies to creatures of the type an earlier
 * {@link ChooseSubtypeAtResolutionEffect} step of the resolution chose.
 */
public record CreateEmblemWithChosenSubtypeEffect(
        int powerBoost,
        int toughnessBoost,
        Set<Keyword> grantedKeywords,
        String reminderText
) implements CardEffect {

    public CreateEmblemWithChosenSubtypeEffect {
        grantedKeywords = Set.copyOf(grantedKeywords);
    }
}
