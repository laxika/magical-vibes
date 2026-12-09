package com.github.laxika.magicalvibes.networking.model;

import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.layer.ModifierLine;

import java.util.Set;
import java.util.UUID;

/**
 * A {@link ModifierLine} as one viewer reads it: its source named for that viewer, so a face-down source is named only
 * to the players who may look at it (CR 708.5). The other components are the line's own.
 *
 * @param source the contributing effect's source as the viewer reads it
 */
public record ModifierLineView(String source, int power, int toughness,
                               Integer basePower, Integer baseToughness,
                               Set<Keyword> gainedKeywords, Set<Keyword> removedKeywords,
                               boolean losesAllAbilities, boolean switchesPt) {

    /** {@code line} as {@code viewerId}, or nobody in particular when null, reads it. */
    public static ModifierLineView of(ModifierLine line, UUID viewerId) {
        return new ModifierLineView(line.source().renderFor(viewerId), line.power(), line.toughness(),
                line.basePower(), line.baseToughness(), line.gainedKeywords(), line.removedKeywords(),
                line.losesAllAbilities(), line.switchesPt());
    }

    /** True when the line carries nothing displayable, as {@link ModifierLine#isEmpty()}. */
    public boolean isEmpty() {
        return power == 0 && toughness == 0 && basePower == null && baseToughness == null
                && gainedKeywords.isEmpty() && removedKeywords.isEmpty()
                && !losesAllAbilities && !switchesPt;
    }
}
