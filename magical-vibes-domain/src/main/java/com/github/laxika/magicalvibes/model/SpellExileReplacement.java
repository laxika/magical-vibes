package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.effect.ExileTriggeringSpellEffect;
import com.github.laxika.magicalvibes.model.effect.TriggeringSpellExile;
import java.util.UUID;

/**
 * One replacement effect a resolved {@link ExileTriggeringSpellEffect} trigger created for a still-resolving
 * instant or sorcery spell: "exile it instead of putting it into a graveyard as it resolves". A spell keeps one
 * per trigger that marked it, and its controller picks among them and the spell's other graveyard replacements
 * as it resolves (CR 616.1).
 *
 * @param exile               how the spell is exiled
 * @param sourcePermanentId   the trigger's source permanent; the card is exiled with it for
 *                            {@link TriggeringSpellExile#TRACKED_BY_SOURCE}
 * @param sourceCard          the trigger's source card, which names the option and is the source of
 *                            {@link TriggeringSpellExile#RETURN_TO_HAND_AT_NEXT_END_STEP}'s delayed return
 * @param suspendTimeCounters time counters put on the exiled card for {@link TriggeringSpellExile#SUSPENDED}
 */
public record SpellExileReplacement(TriggeringSpellExile exile, UUID sourcePermanentId, Card sourceCard,
                                    int suspendTimeCounters) {

    public SpellExileReplacement {
        if (exile == null) {
            throw new IllegalArgumentException("exile cannot be null");
        }
        if (exile == TriggeringSpellExile.TRACKED_BY_SOURCE && sourcePermanentId == null) {
            throw new IllegalArgumentException("a source-tracked exile needs its source permanent");
        }
    }
}
