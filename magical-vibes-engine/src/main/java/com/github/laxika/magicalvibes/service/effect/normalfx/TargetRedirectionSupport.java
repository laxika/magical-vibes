package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.service.target.TargetLegalityService;
import com.github.laxika.magicalvibes.service.target.ValidTargetService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Shared target-redirection helpers used by every "normal" retarget effect handler.
 *
 * <p>Extracted verbatim from {@code TargetRedirectionResolutionService}; behavior is identical.
 */
@Component
@RequiredArgsConstructor
public class TargetRedirectionSupport {

    private final TargetLegalityService targetLegalityService;
    private final ValidTargetService validTargetService;

    public List<UUID> collectValidNewTargets(GameData gameData, StackEntry targetSpell) {
        return collectValidTargets(gameData, targetSpell, false);
    }

    public List<UUID> collectValidTargetsIncludingCurrent(GameData gameData, StackEntry targetSpell) {
        return collectValidTargets(gameData, targetSpell, true);
    }

    /**
     * The target of {@code entry}, which has a single target ({@link StackEntry#isSingleTarget}), wherever the entry
     * keeps it: a graveyard card may be recorded only among its target cards.
     */
    public UUID onlyTarget(StackEntry entry) {
        return entry.targetAt(entry.targetSlots().getFirst());
    }

    /**
     * Makes {@code newTargetId} the target of {@code entry}, whose only target is {@code currentTargetId}.
     *
     * @return whether the target changed: a card that left its zone and came back is another target (CR 400.7)
     */
    public boolean changeOnlyTarget(GameData gameData, StackEntry entry, UUID currentTargetId, UUID newTargetId) {
        if (newTargetId.equals(currentTargetId)
                && !targetLegalityService.isReturnedToItsZone(gameData, entry, newTargetId)) {
            return false;
        }
        PsychicBattleSupport.replaceTargets(gameData, entry, currentTargetId, newTargetId);
        return true;
    }

    private List<UUID> collectValidTargets(GameData gameData, StackEntry targetSpell, boolean includeCurrentTarget) {
        UUID currentTargetId = targetSpell.getTargetId();
        List<UUID> validTargets = new ArrayList<>();
        for (UUID candidate : PsychicBattleSupport.collectCandidates(gameData, targetSpell)) {
            if (!includeCurrentTarget && candidate.equals(currentTargetId)
                    && !targetLegalityService.isReturnedToItsZone(gameData, targetSpell, candidate)) {
                continue;
            }
            if (isValidNewTargetForSpell(gameData, targetSpell, candidate)) {
                validTargets.add(candidate);
            }
        }
        return validTargets;
    }

    public boolean isValidNewTargetForSpell(GameData gameData, StackEntry targetSpell, UUID candidateTargetId) {
        return isValidNewTargetForSpell(gameData, targetSpell, candidateTargetId, targetSpell.getControllerId());
    }

    /**
     * Checks a candidate target for a spell, or for a copy of it, evaluating "you control" style
     * restrictions from {@code spellControllerId}'s point of view (the copy's controller).
     */
    public boolean isValidNewTargetForSpell(GameData gameData, StackEntry targetSpell, UUID candidateTargetId,
                                            UUID spellControllerId) {
        if (targetSpell.getEntryType() == StackEntryType.ACTIVATED_ABILITY
                || targetSpell.getEntryType() == StackEntryType.TRIGGERED_ABILITY) {
            return isValidNewTargetForAbility(gameData, targetSpell, candidateTargetId);
        }

        StackEntry judged = targetSpell;
        if (!spellControllerId.equals(targetSpell.getControllerId())) {
            judged = new StackEntry(targetSpell);
            judged.gainControl(spellControllerId);
        }
        return targetLegalityService.isLegalNewTarget(gameData, judged, 0, candidateTargetId);
    }

    private boolean isValidNewTargetForAbility(GameData gameData, StackEntry abilityEntry, UUID candidateTargetId) {
        return validTargetService.computeNewTargetsForAbility(gameData, abilityEntry, null, abilityEntry.getControllerId())
                .allTargetIds().contains(candidateTargetId);
    }
}
