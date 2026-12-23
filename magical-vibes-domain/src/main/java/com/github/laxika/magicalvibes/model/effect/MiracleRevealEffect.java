package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.MiracleCost;

/**
 * Marker for the draw-time "you may reveal this card for its miracle ability" choice
 * (CR 702.94a). Queued as a {@code PendingMayAbility} from {@code DrawService} when the
 * drawn card has a native or granted miracle ability and is the first card drawn this turn.
 */
public record MiracleRevealEffect(MiracleCost cost) implements CardEffect {

    @Override
    public boolean pausesDrawInstruction() {
        return true;
    }
}
