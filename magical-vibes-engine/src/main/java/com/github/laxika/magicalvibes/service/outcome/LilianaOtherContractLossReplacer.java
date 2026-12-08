package com.github.laxika.magicalvibes.service.outcome;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.ReplaceControllerLossWithExileAndReturnTransformedEffect;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.ExileAndReturnTransformedService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/** Handles Liliana's Other Contract's game-loss replacement. */
@Component
@Slf4j
public class LilianaOtherContractLossReplacer implements LossReplacer {

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final ExileAndReturnTransformedService exileAndReturnTransformedService;

    public LilianaOtherContractLossReplacer(
            GameQueryService gameQueryService,
            GameLogService gameLogService,
            @Lazy ExileAndReturnTransformedService exileAndReturnTransformedService) {
        this.gameQueryService = gameQueryService;
        this.gameLogService = gameLogService;
        this.exileAndReturnTransformedService = exileAndReturnTransformedService;
    }

    @Override
    public List<Permanent> sources(GameData gameData, UUID losingPlayerId, LossReason reason) {
        Permanent contract = gameQueryService.findControlledPermanentWithStaticEffect(
                gameData, losingPlayerId, ReplaceControllerLossWithExileAndReturnTransformedEffect.class);
        return contract == null || contract.isTransformed() ? List.of() : List.of(contract);
    }

    @Override
    public boolean replace(GameData gameData, UUID losingPlayerId, Permanent contract, LossReason reason) {
        if (!exileAndReturnTransformedService.exileAndReturnTransformed(
                gameData, contract.getId(), true)) {
            return false;
        }

        String playerName = gameData.playerIdToName.get(losingPlayerId);
        gameLogService.append(gameData, GameLog.builder().text(playerName + " would lose the game — ")
                .ref(FaceDownVisibility.ref(gameData, contract.getOriginalCard())).text(" returns transformed instead.")
                .build());
        log.info("Game {} - {} loss ({}) replaced by {}",
                gameData.id, playerName, reason, contract.getOriginalCard().getName());
        return true;
    }
}
