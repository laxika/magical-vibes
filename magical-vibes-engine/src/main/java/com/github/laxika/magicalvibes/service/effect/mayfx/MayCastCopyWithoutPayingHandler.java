package com.github.laxika.magicalvibes.service.effect.mayfx;

import com.github.laxika.magicalvibes.service.effect.normalfx.ExileNormalCostCopySupport;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.MayCastCopyWithoutPayingManaCostEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.exile.ExileService;
import com.github.laxika.magicalvibes.service.input.InputCompletionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;


@Component
@RequiredArgsConstructor
public class MayCastCopyWithoutPayingHandler implements MayEffectHandlerBean {

    private final GameLogService gameLogService;
    private final ExileNormalCostCopySupport exileNormalCostCopySupport;
    private final InputCompletionService inputCompletionService;
    private final ExileService exileService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return MayCastCopyWithoutPayingManaCostEffect.class;
    }

    @Override
    public void handle(GameData gameData, Player player, boolean accepted, PendingMayAbility ability) {
        Card copy = ability.sourceCard();
        if (!accepted) {
            gameData.removeFromExile(copy.getId());
            gameLogService.append(gameData,
                    GameLog.textCardText(player.getUsername() + " declines to cast the copy of ", copy, "."));
            inputCompletionService.finish(gameData);
            return;
        }

        // Copies offered by some effects are already in exile; a copy that was not yet placed there is
        // exiled now, so it is only held in exile once it is actually going to be cast.
        if (gameData.findExiledCard(copy.getId()) == null) {
            exileService.exileCard(gameData, player.getId(), copy);
        }
        exileNormalCostCopySupport.castCopyThroughSession(gameData, player, copy,
                GameData.ResolutionCastFollowUp.UNDO_IF_NOT_CAST, "{0}", " can't be cast and ceases to exist.");
    }
}
