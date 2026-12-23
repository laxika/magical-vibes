package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.service.trigger.pipeline.TargetTriggers;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChangeAllTargetsOfTargetSpellToSourceEffect;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

@Component
@RequiredArgsConstructor
public class ChangeAllTargetsOfTargetSpellToSourceEffectHandler implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final PsychicBattleSupport psychicBattleSupport;
    private final TargetTriggers targetTriggers;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ChangeAllTargetsOfTargetSpellToSourceEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        StackEntry targetSpell = gameQueryService.findStackEntryByCardId(gameData, entry.getTargetId());
        if (targetSpell == null || entry.getSourcePermanentId() == null) {
            return;
        }

        Permanent sourcePermanent = gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId());
        if (sourcePermanent == null || !gameQueryService.isCreature(gameData, sourcePermanent)) {
            return;
        }

        List<UUID> targetIds = psychicBattleSupport.targetIds(targetSpell);
        if (targetIds.isEmpty() || targetIds.stream().distinct().count() != 1) {
            return;
        }

        Permanent currentTarget = gameQueryService.findPermanentById(gameData, targetIds.getFirst());
        Set<Integer> positions = IntStream.range(0, targetIds.size()).boxed().collect(Collectors.toSet());
        if (currentTarget == null || currentTarget == sourcePermanent
                || !gameQueryService.isCreature(gameData, currentTarget)
                || !psychicBattleSupport.canChangeTargetsTo(
                        gameData, targetSpell, positions, sourcePermanent.getId())) {
            return;
        }
        positions.forEach(position ->
                psychicBattleSupport.replaceTarget(gameData, targetSpell, position, sourcePermanent.getId()));
        targetTriggers.checkChangedTargetTriggers(gameData, targetSpell, targetIds);
    }
}
