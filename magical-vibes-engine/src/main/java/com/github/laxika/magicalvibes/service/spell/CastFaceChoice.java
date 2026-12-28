package com.github.laxika.magicalvibes.service.spell;

import com.github.laxika.magicalvibes.model.Card;


/**
 * The face a cast puts on the stack and the permission it is cast under. Only that face is evaluated to see whether
 * it can be cast (CR 712.8c).
 *
 * @param physicalHandCard                the card in the casting zone as it is cast
 * @param castingFaceDown                 whether the card is cast face down for its morph or disguise cost
 * @param selectingModalBackFace          whether a modal double-faced card's back face is cast
 * @param castingTransformedByEffect      whether the effect casting it casts it transformed
 * @param castingTransformedAlternateCost whether the card is cast transformed, by its cost or by an effect
 * @param castingAftermathHalf            whether an aftermath half is cast from a graveyard
 * @param handCardForTiming               the face whose timing and restrictions the cast is checked against
 * @param sourceUse                       the use of the permission a cast from outside the hand is made under, or
 *                                        null
 * @param sourceFreePlay                  whether that permission lets the card be cast without paying its mana cost
 */
record CastFaceChoice(Card physicalHandCard, boolean castingFaceDown, boolean selectingModalBackFace, boolean castingTransformedByEffect,
                      boolean castingTransformedAlternateCost, boolean castingAftermathHalf, Card handCardForTiming,
                      SpellCastingService.SourceCastUse sourceUse, boolean sourceFreePlay) {
}
