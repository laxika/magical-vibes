package com.github.laxika.magicalvibes.service.outcome;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.ReplaceControllerLossWithExileAndLifeTotalEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.battlefield.StaticAbilitiesInForce.InForce;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.normalfx.LifeSupport;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * "If you would lose the game, instead exile this permanent and your life total becomes N" (The Golden Throne's 1,
 * Exquisite Archangel's starting life total): one source per permanent with
 * {@link ReplaceControllerLossWithExileAndLifeTotalEffect} its controller controls, face up and with its abilities.
 * Every loss reason is replaced (Golden Throne rulings); the player chooses among several sources with the other loss
 * replacements (CR 616.1).
 */
@Component
@Slf4j
public class ExileSourceAndSetLifeTotalLossReplacer implements LossReplacer {

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final LifeSupport lifeSupport;
    private final PermanentRemovalService permanentRemovalService;
    private final AmountEvaluationService amountEvaluationService;

    public ExileSourceAndSetLifeTotalLossReplacer(GameQueryService gameQueryService,
                                                  GameLogService gameLogService,
                                                  LifeSupport lifeSupport,
                                                  @Lazy PermanentRemovalService permanentRemovalService,
                                                  @Lazy AmountEvaluationService amountEvaluationService) {
        this.gameQueryService = gameQueryService;
        this.gameLogService = gameLogService;
        this.lifeSupport = lifeSupport;
        this.permanentRemovalService = permanentRemovalService;
        this.amountEvaluationService = amountEvaluationService;
    }

    @Override
    public List<Permanent> sources(GameData gameData, UUID losingPlayerId, LossReason reason) {
        return gameQueryService.staticAbilitiesInForce()
                .controlledBy(gameData, losingPlayerId, ReplaceControllerLossWithExileAndLifeTotalEffect.class).stream()
                .map(InForce::permanent)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
    }

    @Override
    public boolean replace(GameData gameData, UUID losingPlayerId, Permanent source, LossReason reason) {
        ReplaceControllerLossWithExileAndLifeTotalEffect replacement = gameQueryService.staticAbilitiesInForce()
                .of(gameData, source, ReplaceControllerLossWithExileAndLifeTotalEffect.class).stream()
                .findFirst().orElse(null);
        if (replacement == null) {
            return false;
        }
        int lifeTotal = amountEvaluationService.evaluate(gameData, replacement.lifeTotal(),
                AmountContext.forStaticEffect(source, losingPlayerId));
        if (LossReplacer.askBeforeLifeTotal(lifeSupport, gameData, losingPlayerId, reason, lifeTotal, source)) {
            return true;
        }
        String playerName = gameData.playerIdToName.get(losingPlayerId);
        GameText sourceName = GameText.of(FaceDownVisibility.ref(gameData, source));
        if (!permanentRemovalService.removePermanentToExile(gameData, source)) {
            return false;
        }
        permanentRemovalService.removeOrphanedAuras(gameData);

        gameLogService.append(gameData, GameLog.builder().text(playerName + " would lose the game — ").text(sourceName)
                .text(" is exiled instead.").build());
        lifeSupport.applySetLifeTotal(gameData, losingPlayerId, lifeTotal);
        gameLogService.append(gameData, GameLog.text(
                playerName + "'s life total becomes " + gameData.getLife(losingPlayerId) + "."));
        log.info("Game {} - {} loss ({}) replaced by {}", gameData.id, playerName, reason, sourceName);
        return true;
    }
}
