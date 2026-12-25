package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.ChosenOpponentFollowUp;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GainControlOfTargetEffect;
import com.github.laxika.magicalvibes.service.battlefield.CreatureControlService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.input.choice.Epilogue;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** "An opponent gains control of ...": the chosen opponent gains control of the permanents for good. */
@Component
@RequiredArgsConstructor
public class ChosenOpponentGainsControlContinuation
        implements ChosenOpponentContinuation<ChosenOpponentFollowUp.GainControlOfPermanents> {

    private final CreatureControlService creatureControlService;
    private final GameQueryService gameQueryService;

    @Override
    public Class<ChosenOpponentFollowUp.GainControlOfPermanents> followUpType() {
        return ChosenOpponentFollowUp.GainControlOfPermanents.class;
    }

    @Override
    public void continueWithOpponent(GameData gameData, UUID opponentId,
                                     ChosenOpponentFollowUp.GainControlOfPermanents followUp) {
        if (opponentId == null) {
            return;
        }
        List<Permanent> permanents = followUp.permanentIds().stream()
                .map(id -> gameQueryService.findPermanentById(gameData, id))
                .filter(Objects::nonNull)
                .toList();
        creatureControlService.applyControlEffects(gameData, opponentId, permanents,
                new GainControlOfTargetEffect(Duration.PERMANENT), Duration.PERMANENT, null, followUp.sourceCardName());
    }

    @Override
    public Epilogue epilogue() {
        return Epilogue.FINISH;
    }
}
