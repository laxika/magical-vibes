package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.ChosenOpponentFollowUp;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileSelfAndReturnUnderOpponentControlEffect;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.input.choice.Epilogue;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Resolves a source permanent's immediate return under a chosen opponent's control. */
@Component
@RequiredArgsConstructor
public class ExileSelfAndReturnUnderOpponentControlEffectHandler implements NormalEffectHandlerBean,
        ChosenOpponentContinuation<ChosenOpponentFollowUp.ReturnSourceUnderTheirControl> {

    private final GameQueryService gameQueryService;
    private final ChosenOpponentSupport chosenOpponentSupport;
    private final FlickerEffectHandler flickerEffectHandler;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ExileSelfAndReturnUnderOpponentControlEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        UUID sourcePermanentId = entry.getSourcePermanentId();
        if (sourcePermanentId == null || gameQueryService.findPermanentById(gameData, sourcePermanentId) == null) {
            return;
        }

        List<UUID> opponents = ChoosePlayerEffectHandler.opponents(gameData, entry.getControllerId());
        if (opponents.size() == 1) {
            flickerEffectHandler.flickerSelfUnderControl(gameData, entry, opponents.getFirst());
        } else if (!opponents.isEmpty()) {
            chosenOpponentSupport.askThen(gameData, entry.getControllerId(), opponents,
                    entry.getCard().getName() + " — choose an opponent.",
                    new ChosenOpponentFollowUp.ReturnSourceUnderTheirControl());
        }
    }

    @Override
    public Class<ChosenOpponentFollowUp.ReturnSourceUnderTheirControl> followUpType() {
        return ChosenOpponentFollowUp.ReturnSourceUnderTheirControl.class;
    }

    @Override
    public void continueWithOpponent(GameData gameData, UUID opponentId,
                                     ChosenOpponentFollowUp.ReturnSourceUnderTheirControl followUp) {
        flickerEffectHandler.flickerSelfUnderControl(gameData, gameData.pendingEffectResolutionEntry, opponentId);
    }

    @Override
    public Epilogue epilogue() {
        return Epilogue.FINISH;
    }
}
