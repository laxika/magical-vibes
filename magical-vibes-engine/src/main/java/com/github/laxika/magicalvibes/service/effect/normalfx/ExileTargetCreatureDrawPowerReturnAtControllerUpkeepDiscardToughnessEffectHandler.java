package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTargetCreatureDrawPowerReturnAtControllerUpkeepDiscardToughnessEffect;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.effect.DiscardEffect;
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
import java.util.UUID;

/** Resolves Vanish into Memory's exile, draw, and delayed return sequence. */
@Slf4j
@Component
@RequiredArgsConstructor
public class ExileTargetCreatureDrawPowerReturnAtControllerUpkeepDiscardToughnessEffectHandler
        implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final PermanentRemovalService permanentRemovalService;
    private final GameLogService gameLogService;
    private final PlayerInteractionSupport playerInteractionSupport;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ExileTargetCreatureDrawPowerReturnAtControllerUpkeepDiscardToughnessEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        UUID targetId = entry.targetsForEffect(effect).stream().findFirst().orElse(entry.getTargetId());
        if (targetId == null) {
            return;
        }

        Permanent target = gameQueryService.findPermanentById(gameData, targetId);
        if (target == null) {
            return;
        }

        int power = Math.max(0, gameQueryService.getEffectivePower(gameData, target));
        UUID currentControllerId = gameQueryService.findPermanentController(gameData, targetId);
        UUID ownerId = gameData.stolenCreatures.getOrDefault(targetId, currentControllerId);
        List<Card> cards = target.cardsLeavingBattlefield();
        if (cards.isEmpty() || ownerId == null || !permanentRemovalService.removePermanentToExile(gameData, target)) {
            return;
        }

        Card card = cards.getFirst();
        // "At the beginning of your next upkeep, return that card to the battlefield under its owner's control. If you
        // do, discard cards equal to that creature's toughness": the toughness it has as it returns (ruling).
        PendingExileReturns.returnAtNext(gameData, entry.getControllerId(), entry.getCard(), cards,
                StepTrigger.Moment.UPKEEP, entry.getControllerId(), -1,
                new PutCardsOntoBattlefieldEffect(Subjects.cardsThisWay(StepKind.EXILE)),
                new DiscardEffect(AmountThisWay.returnedToughness(), Subjects.you()));
        permanentRemovalService.removeOrphanedAuras(gameData);

        gameLogService.append(gameData, GameLog.cardThen(card,
                " is exiled. It will return at the beginning of the controller's next upkeep."));
        log.info("Game {} - {} exiles {}; it will return at the controller's next upkeep",
                gameData.id, entry.getCard().getName(), card.getName());

        playerInteractionSupport.applyDrawCards(gameData, entry.getControllerId(), power);
    }
}
