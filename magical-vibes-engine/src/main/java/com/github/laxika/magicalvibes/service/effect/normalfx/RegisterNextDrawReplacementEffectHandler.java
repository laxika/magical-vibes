package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.RegisterNextDrawReplacementEffect;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Registers a {@link RegisterNextDrawReplacementEffect}: one floating effect on each player its drawer names, lasting
 * until end of turn, whose payload carries the ability's last-known source card, its target and the X paid for it.
 * {@code DrawService} applies and ends it.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RegisterNextDrawReplacementEffectHandler implements NormalEffectHandlerBean {

    private final GameLogService gameLogService;
    private final SubjectResolutionService subjectResolutionService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return RegisterNextDrawReplacementEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var register = (RegisterNextDrawReplacementEffect) effect;
        if (entry.getCard() == null) {
            return;
        }
        RegisterNextDrawReplacementEffect bound = register.bound(entry.getCard(),
                register.targetSpec().declaredTarget() != null ? entry.getTargetId() : null, entry.getXValue());
        for (UUID drawerId : subjectResolutionService.players(gameData, entry, register, register.drawer())) {
            gameData.addFloatingEffect(FloatingContinuousEffect.onPlayer(entry.getCard().getName(),
                    entry.getSourcePermanentId(), entry.getControllerId(), bound, drawerId,
                    Duration.UNTIL_END_OF_TURN));
            String playerName = gameData.playerIdToName.get(drawerId);
            gameLogService.append(gameData, GameLog.builder()
                    .text("The next time " + playerName + " would draw a card this turn, ")
                    .card(entry.getCard())
                    .text("'s replacement applies instead.")
                    .build());
            log.info("Game {} - {} registers {}'s next-draw replacement", gameData.id, playerName,
                    entry.getCard().getName());
        }
    }
}
