package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileSelfReturnAtNextUpkeepWithHasteEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.StepTrigger;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.PendingExileReturns;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Resolves {@link ExileSelfReturnAtNextUpkeepWithHasteEffect} by exiling the source permanent and making the delayed
 * ability that returns it to the battlefield under its owner's control at the beginning of the next upkeep of the
 * ability's controller ("your next upkeep", not its owner's), where it gains haste for as long as it remains there
 * (Obzedat's ruling). No-op when the source already left the battlefield.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class ExileSelfReturnAtNextUpkeepWithHasteEffectHandler implements NormalEffectHandlerBean {

    private static final PutCardsOntoBattlefieldEffect RETURN_WITH_HASTE =
            new PutCardsOntoBattlefieldEffect(Subjects.cardsThisWay(StepKind.EXILE))
                    .enteringWith(new GrantKeywordEffect(Keyword.HASTE, Subjects.target()));

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final PermanentRemovalService permanentRemovalService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ExileSelfReturnAtNextUpkeepWithHasteEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        if (entry.getSourcePermanentId() == null) {
            return;
        }

        Permanent self = gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId());
        if (self == null) {
            return;
        }

        List<Card> cards = self.cardsLeavingBattlefield();
        Card card = cards.getFirst();
        permanentRemovalService.removePermanentToExile(gameData, self);

        PendingExileReturns.returnAtNext(gameData, entry.getControllerId(), entry.getCard(), cards,
                StepTrigger.Moment.UPKEEP, entry.getControllerId(), -1, RETURN_WITH_HASTE);

        permanentRemovalService.removeOrphanedAuras(gameData);
        gameLogService.append(gameData, GameLog.cardThen(card,
                " is exiled. It returns at the beginning of your next upkeep with haste."));
        log.info("Game {} - {} exiles itself until its controller's next upkeep", gameData.id, card.getName());
    }
}
