package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.EffectResolution;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.Zone;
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

    private List<UUID> collectValidTargets(GameData gameData, StackEntry targetSpell, boolean includeCurrentTarget) {
        UUID currentTargetId = targetSpell.getTargetId();
        List<UUID> candidates = new ArrayList<>();

        if (targetSpell.getTargetZone() == Zone.STACK) {
            for (StackEntry se : gameData.stack) {
                if (targetSpell.isIdentifiedBy(se.getTargetableId())) continue;
                candidates.add(se.getTargetableId());
            }
        } else if (targetSpell.getTargetZone() == Zone.GRAVEYARD) {
            for (UUID playerId : gameData.orderedPlayerIds) {
                gameData.playerGraveyards.getOrDefault(playerId, List.of())
                        .forEach(card -> candidates.add(card.getId()));
            }
        } else {
            gameData.forEachPermanent((playerId, permanent) -> candidates.add(permanent.getId()));
            candidates.addAll(gameData.orderedPlayerIds);
        }

        List<UUID> validTargets = new ArrayList<>();
        for (UUID candidate : candidates) {
            if (!includeCurrentTarget && candidate.equals(currentTargetId)) {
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

        Card spellCard = targetSpell.getCard();

        if (EffectResolution.needsSpellTarget(spellCard)) {
            return targetLegalityService.checkSpellTargetOnStack(gameData, candidateTargetId, spellCard.getTargetFilter(), spellControllerId).isEmpty();
        }

        if (targetSpell.getTargetZone() == Zone.GRAVEYARD) {
            return targetLegalityService.checkGraveyardRetargetCandidate(gameData, spellCard, candidateTargetId, spellControllerId).isEmpty();
        }

        return targetLegalityService.checkSpellTargeting(gameData, spellCard, candidateTargetId, null,
                spellControllerId, EffectResolution.needsTarget(spellCard),
                targetSpell.getXValue(), targetSpell.isKicked(), targetSpell.isMadness()).isEmpty();
    }

    private boolean isValidNewTargetForAbility(GameData gameData, StackEntry abilityEntry, UUID candidateTargetId) {
        return validTargetService.computeNewTargetsForAbility(gameData, abilityEntry, null, abilityEntry.getControllerId())
                .allTargetIds().contains(candidateTargetId);
    }
}
