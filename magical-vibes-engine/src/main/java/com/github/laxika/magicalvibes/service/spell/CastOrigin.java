package com.github.laxika.magicalvibes.service.spell;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CastSource;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.Zone;

import java.util.List;

/**
 * Where a cast takes its card from (CR 601.2a), read once as the cast begins.
 *
 * @param castStart          what the cast's payments may change, as it begins
 * @param casterPool         the caster's mana pool
 * @param castSource         where the card is cast from
 * @param handCostIndex      the index of the caster's hand the spell itself takes, which hand-card costs leave out;
 *                           -1 when the spell is not in its caster's own hand
 * @param handEarly          a copy of the casting zone's cards with the card as it is cast in its place
 * @param physicalSourceCard the card as it is cast: as printed, with a static "cast as though" effect's
 *                           characteristics or with the granted Adventure its caster names
 * @param printedHandCard    the printed card in hand when the card is cast with other characteristics, else null
 */
record CastOrigin(SpellCastingService.CastStartState castStart, ManaPool casterPool, CastSource castSource,
                  int handCostIndex, List<Card> handEarly, Card physicalSourceCard, Card printedHandCard) {

    /** The zone the card is cast from. */
    Zone castSourceZone() {
        return castSource.zone();
    }

    /** Whether the card is cast from the command zone. */
    boolean commandCast() {
        return castSource instanceof CastSource.Command;
    }
}
