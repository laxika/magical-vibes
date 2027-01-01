package com.github.laxika.magicalvibes.model.effect;

/**
 * "The owner of target spell or creature puts it on their choice of the top or bottom of their library": the owners of
 * the targets choose in turn order while everything is still where it was (CR 101.4, 608.2d), and the step after the
 * last answer moves them all ({@link PutOnLibraryEndsEffect}).
 */
public record PutTargetSpellOrCreatureOnTopOrBottomOfLibraryEffect() implements CardEffect {

    @Override
    public TargetSpec targetSpec() {
        return TargetSpec.benign(TargetPredicates.anyOf(
                TargetPredicates.creature(), TargetPredicates.spellOnStack()));
    }
}
