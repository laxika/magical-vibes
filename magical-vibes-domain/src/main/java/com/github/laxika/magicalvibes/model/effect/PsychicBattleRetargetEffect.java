package com.github.laxika.magicalvibes.model.effect;

import java.util.List;
import java.util.UUID;

/**
 * The "Change the target of ...?" prompt for the target at {@code targetIndex}, one step of a per-target retarget
 * sequence (CR 115.7d) that started with {@code startTargets}.
 */
public record PsychicBattleRetargetEffect(UUID spellCardId, int targetIndex, List<UUID> startTargets)
        implements CardEffect {

    public PsychicBattleRetargetEffect {
        startTargets = List.copyOf(startTargets);
    }
}
