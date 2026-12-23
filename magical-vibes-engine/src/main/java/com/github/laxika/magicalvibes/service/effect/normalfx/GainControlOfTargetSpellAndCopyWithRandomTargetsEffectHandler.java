package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.service.trigger.pipeline.TargetTriggers;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.GainControlOfTargetSpellAndCopyWithRandomTargetsEffect;
import com.github.laxika.magicalvibes.model.filter.StackEntryPredicate;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.target.TargetLegalityService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

@Component
@RequiredArgsConstructor
public class GainControlOfTargetSpellAndCopyWithRandomTargetsEffectHandler
        implements NormalEffectHandlerBean {

    private static final Set<StackEntryType> SPELL_TYPES = Set.of(
            StackEntryType.CREATURE_SPELL,
            StackEntryType.ENCHANTMENT_SPELL,
            StackEntryType.SORCERY_SPELL,
            StackEntryType.INSTANT_SPELL,
            StackEntryType.ARTIFACT_SPELL,
            StackEntryType.PLANESWALKER_SPELL,
            StackEntryType.BATTLE_SPELL);

    private final CopySupport copySupport;
    private final GameLogService gameLogService;
    private final TargetLegalityService targetLegalityService;
    private final PsychicBattleSupport psychicBattleSupport;
    private final TargetTriggers targetTriggers;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return GainControlOfTargetSpellAndCopyWithRandomTargetsEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        GainControlOfTargetSpellAndCopyWithRandomTargetsEffect chefEffect =
                (GainControlOfTargetSpellAndCopyWithRandomTargetsEffect) effect;
        StackEntry targetSpell = findTargetSpell(gameData, entry.getTargetId(), chefEffect.spellFilter(),
                entry.getControllerId());
        if (targetSpell == null || targetSpell.getCard() == null) {
            return;
        }

        UUID controllerId = entry.getControllerId();
        UUID ownerId = targetSpell.getOwnerId();
        targetSpell.setOwnerIdOverride(ownerId);
        targetSpell.gainControl(controllerId);

        Card copyCard = copySupport.createCopyCard(targetSpell);
        StackEntry copyEntry = copySupport.createCopyStackEntry(
                targetSpell, copyCard, controllerId, targetSpell.getTargetId());
        copyEntry.setTargetFilter(targetSpell.getTargetFilter());
        copyEntry.setTargetFilters(targetSpell.getTargetFilters());
        copyEntry.setTargetGroupSizes(targetSpell.getTargetGroupSizes());
        copyEntry.setPrimaryTargetStoredSeparately(targetSpell.isPrimaryTargetStoredSeparately());
        copyEntry.setNonTargeting(targetSpell.isNonTargeting());
        copySupport.addCopyToStack(gameData, copyEntry);

        List<UUID> previousTargetIds = psychicBattleSupport.targetIds(targetSpell);
        reselectTargetsAtRandom(gameData, targetSpell, controllerId);
        reselectTargetsAtRandom(gameData, copyEntry, controllerId);

        gameLogService.append(gameData, GameLog.builder()
                .card(entry.getCard())
                .text(" gains control of and copies ")
                .card(targetSpell.getCard())
                .text(".")
                .build());

        // The copy is put onto the stack with its targets; none of them was its target before.
        targetTriggers.checkChangedTargetTriggers(gameData, targetSpell, previousTargetIds);
        targetTriggers.checkChangedTargetTriggers(gameData, copyEntry, List.of());
    }

    private StackEntry findTargetSpell(GameData gameData, UUID targetId, StackEntryPredicate predicate,
                                       UUID controllerId) {
        if (targetId == null) {
            return null;
        }
        return gameData.stack.stream()
                .filter(stackEntry -> stackEntry.isIdentifiedBy(targetId))
                .filter(stackEntry -> SPELL_TYPES.contains(stackEntry.getEntryType()))
                .filter(stackEntry -> targetLegalityService.matchesStackEntryPredicate(
                        gameData, stackEntry, predicate, controllerId))
                .findFirst()
                .orElse(null);
    }

    /**
     * Reselects each target at random among those legal for its own instance of the word "target", except
     * {@code excludedControllerId} and their permanents. A target with no such legal target is unchanged.
     */
    private void reselectTargetsAtRandom(GameData gameData, StackEntry targetSpell, UUID excludedControllerId) {
        List<UUID> candidates = PsychicBattleSupport.collectCandidates(gameData, targetSpell).stream()
                .filter(targetId -> !isExcludedTarget(gameData, targetId, excludedControllerId))
                .toList();
        for (int position = 0; position < targetSpell.targetSlots().size(); position++) {
            Set<Integer> changed = Set.of(position);
            List<UUID> legalTargets = candidates.stream()
                    .filter(targetId -> psychicBattleSupport.canChangeTargetsTo(gameData, targetSpell, changed, targetId))
                    .toList();
            if (!legalTargets.isEmpty()) {
                psychicBattleSupport.replaceTarget(gameData, targetSpell, position, randomTarget(legalTargets));
            }
        }
    }

    private boolean isExcludedTarget(GameData gameData, UUID targetId, UUID excludedControllerId) {
        if (excludedControllerId.equals(targetId)) {
            return true;
        }
        return gameData.playerBattlefields.getOrDefault(excludedControllerId, List.of()).stream()
                .anyMatch(permanent -> permanent.getId().equals(targetId));
    }

    private UUID randomTarget(List<UUID> legalTargets) {
        return legalTargets.get(ThreadLocalRandom.current().nextInt(legalTargets.size()));
    }
}
