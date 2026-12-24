package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.replacement.DrawEvent;
import com.github.laxika.magicalvibes.model.replacement.DrawInstructionEvent;

import java.util.UUID;

/** What waits in {@code GameData.pendingCardDraws} behind an open draw choice. */
public sealed interface PendingCardDraw {

    /** One draw of an instruction already under way. */
    record OneDraw(DrawEvent draw) implements PendingCardDraw {
    }

    /**
     * A whole draw instruction that hasn't started: the effects that modify its number of cards apply only once it is
     * performed.
     */
    record Instruction(DrawInstructionEvent instruction) implements PendingCardDraw {
    }

    /** The 1 life {@code source}'s replacement makes {@code playerId} lose (Blood Scrivener) once its draws are done. */
    record LifeLoss(UUID playerId, String source) implements PendingCardDraw {
    }
}
