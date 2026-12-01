package com.github.laxika.magicalvibes.service.effect.mayfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.PsychicBattleRetargetEffect;
import com.github.laxika.magicalvibes.service.effect.normalfx.PsychicBattleSupport;
import com.github.laxika.magicalvibes.service.input.InputCompletionService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class PsychicBattleRetargetHandler implements MayEffectHandlerBean {

    private final PsychicBattleSupport psychicBattleSupport;
    private final PlayerInputService playerInputService;
    private final InputCompletionService inputCompletionService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return PsychicBattleRetargetEffect.class;
    }

    @Override
    public void handle(GameData gameData, Player player, boolean accepted, PendingMayAbility ability) {
        PsychicBattleRetargetEffect retarget = ability.effects().stream()
                .filter(PsychicBattleRetargetEffect.class::isInstance)
                .map(PsychicBattleRetargetEffect.class::cast)
                .findFirst()
                .orElseThrow();

        StackEntry targetEntry = psychicBattleSupport.findTargetEntry(gameData, retarget.spellCardId());
        if (!accepted) {
            // Keeping this target would leave an earlier change sharing it (CR 115.3) or breaking a constraint
            // between the targets (CR 115.7d), so it still changes.
            if (targetEntry != null && psychicBattleSupport.mustChangeTarget(
                    gameData, targetEntry, retarget.targetIndex(), retarget.startTargets())) {
                psychicBattleSupport.beginPermanentChoice(
                        gameData, ability.sourceCard(), ability.controllerId(),
                        retarget.spellCardId(), retarget.targetIndex(), retarget.startTargets());
                return;
            }
            continueChoices(gameData, ability, retarget, retarget.targetIndex() + 1);
            return;
        }

        if (targetEntry == null) {
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        var validTargets = psychicBattleSupport.collectLegalAlternatives(
                gameData, targetEntry, retarget.targetIndex(), retarget.startTargets());
        if (validTargets.isEmpty()) {
            continueChoices(gameData, ability, retarget, retarget.targetIndex() + 1);
            return;
        }

        psychicBattleSupport.beginPermanentChoice(
                gameData, ability.sourceCard(), ability.controllerId(),
                retarget.spellCardId(), retarget.targetIndex(), retarget.startTargets());
    }

    private void continueChoices(GameData gameData, PendingMayAbility ability, PsychicBattleRetargetEffect retarget,
                                 int nextIndex) {
        boolean queued = psychicBattleSupport.queueNextChoice(
                gameData, ability.sourceCard(), ability.controllerId(),
                retarget.spellCardId(), nextIndex, retarget.startTargets());
        if (queued) {
            playerInputService.processNextMayAbility(gameData);
        } else {
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
        }
    }
}
