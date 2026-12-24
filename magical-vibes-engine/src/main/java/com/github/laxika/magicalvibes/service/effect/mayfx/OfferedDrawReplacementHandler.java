package com.github.laxika.magicalvibes.service.effect.mayfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.OfferedDrawReplacementEffect;
import com.github.laxika.magicalvibes.service.DrawService;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.effect.replacement.draw.PayloadDrawReplacements;
import com.github.laxika.magicalvibes.service.input.InputCompletionService;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

/** The drawing player's answer to an optional replacement ("you may [effects] instead") offered for their draw. */
@Component
public class OfferedDrawReplacementHandler implements MayEffectHandlerBean {

    private final DrawService drawService;
    private final PayloadDrawReplacements payloadDrawReplacements;
    private final GameLogService gameLogService;
    private final InputCompletionService inputCompletionService;

    public OfferedDrawReplacementHandler(@Lazy DrawService drawService,
                                         @Lazy PayloadDrawReplacements payloadDrawReplacements,
                                         GameLogService gameLogService,
                                         @Lazy InputCompletionService inputCompletionService) {
        this.drawService = drawService;
        this.payloadDrawReplacements = payloadDrawReplacements;
        this.gameLogService = gameLogService;
        this.inputCompletionService = inputCompletionService;
    }

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return OfferedDrawReplacementEffect.class;
    }

    @Override
    public void handle(GameData gameData, Player player, boolean accepted, PendingMayAbility ability) {
        var offered = (OfferedDrawReplacementEffect) ability.effects().getFirst();
        if (accepted) {
            payloadDrawReplacements.applyOffered(gameData, ability, offered);
        } else {
            gameLogService.append(gameData, GameLog.textCardText(player.getUsername() + " declines to use ",
                    ability.sourceCard(), "."));
            drawService.draw(gameData, offered.draw().declining(offered.key()));
        }
        inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
    }
}
