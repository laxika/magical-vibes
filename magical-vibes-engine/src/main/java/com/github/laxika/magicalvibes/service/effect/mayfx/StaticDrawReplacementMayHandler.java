package com.github.laxika.magicalvibes.service.effect.mayfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.DrawReplacementEffect;
import com.github.laxika.magicalvibes.service.DrawService;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.input.InputCompletionService;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

/**
 * The drawing player's answer to an optional static draw replacement ({@link DrawReplacementEffect}, "if you would
 * draw a card, you may [effects] instead") that {@code DrawService} offered for their draw; the draw goes on as {@link
 * DrawService#answerStaticDrawReplacement} says.
 */
@Component
public class StaticDrawReplacementMayHandler implements MayEffectHandlerBean {

    private final DrawService drawService;
    private final GameLogService gameLogService;
    private final InputCompletionService inputCompletionService;

    public StaticDrawReplacementMayHandler(@Lazy DrawService drawService, GameLogService gameLogService,
                                           @Lazy InputCompletionService inputCompletionService) {
        this.drawService = drawService;
        this.gameLogService = gameLogService;
        this.inputCompletionService = inputCompletionService;
    }

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return DrawReplacementEffect.class;
    }

    @Override
    public void handle(GameData gameData, Player player, boolean accepted, PendingMayAbility ability) {
        if (!accepted) {
            gameLogService.append(gameData, GameLog.textCardText(player.getUsername() + " declines to use ",
                    ability.sourceCard(), "."));
        }
        drawService.answerStaticDrawReplacement(gameData, ability.controllerId(), accepted, ability);
        inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
    }
}
