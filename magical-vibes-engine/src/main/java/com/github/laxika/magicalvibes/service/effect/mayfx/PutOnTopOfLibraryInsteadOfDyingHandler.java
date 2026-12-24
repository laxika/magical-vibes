package com.github.laxika.magicalvibes.service.effect.mayfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.PutOnTopOfLibraryInsteadOfDyingEffect;
import com.github.laxika.magicalvibes.service.battlefield.DepartureService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.input.InputCompletionService;
import com.github.laxika.magicalvibes.service.input.PermanentChoiceHandlerService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@RequiredArgsConstructor
public class PutOnTopOfLibraryInsteadOfDyingHandler implements MayEffectHandlerBean {

    private final PermanentRemovalService permanentRemovalService;
    private final DepartureService departureService;
    private final InputCompletionService inputCompletionService;
    private final ObjectProvider<PermanentChoiceHandlerService> permanentChoiceHandlerServiceProvider;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return PutOnTopOfLibraryInsteadOfDyingEffect.class;
    }

    @Override
    public void handle(GameData gameData, Player player, boolean accepted, PendingMayAbility ability) {
        // Asked before anything left the battlefield: a stopped effect or choice completion that runs again, or the
        // pending departure batch, moves the creature by the recorded answer.
        UUID dyingId = ability.sourcePermanentId();
        boolean recorded = dyingId != null
                && (permanentRemovalService.recordRerunMayLibraryChoice(gameData, dyingId, accepted)
                        || departureService.recordMayLibraryAnswer(gameData, dyingId, accepted));
        if (recorded && gameData.pendingDeathReplacementChoiceReplay != null
                && !permanentRemovalService.awaitsDeathReplacementChoiceBeforeRerun(gameData)) {
            permanentChoiceHandlerServiceProvider.getObject().completeChoiceAgainAfterDeathReplacements(gameData);
            return;
        }
        inputCompletionService.sbaProcessMayAbilitiesThenAutoPass(gameData);
    }
}
