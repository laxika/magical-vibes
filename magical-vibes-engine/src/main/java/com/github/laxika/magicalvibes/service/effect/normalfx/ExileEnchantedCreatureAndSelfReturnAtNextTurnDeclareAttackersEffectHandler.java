package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardIsSelfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.trigger.StepTrigger;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileEnchantedCreatureAndSelfReturnAtNextTurnDeclareAttackersEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.PendingExileReturns;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Resolves Meandered Towershell's exile of itself and the enchanted creature, and makes the delayed ability that returns
 * them: an ordinary delayed ability about the exiled cards ({@code PendingExileReturns.returnAtNext}) whose effects put
 * the creature onto the battlefield tapped and attacking (CR 508.4), then the Aura attached to it.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class ExileEnchantedCreatureAndSelfReturnAtNextTurnDeclareAttackersEffectHandler
        implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final PermanentRemovalService permanentRemovalService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ExileEnchantedCreatureAndSelfReturnAtNextTurnDeclareAttackersEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        // The creature is the one that attacked when the trigger went on the stack, so moving or
        // destroying the Aura afterwards does not change which creature is exiled.
        Permanent enchanted = entry.getTriggeringPermanentId() == null
                ? null : gameQueryService.findPermanentById(gameData, entry.getTriggeringPermanentId());
        UUID enchantedControllerId = enchanted == null
                ? null : gameQueryService.findPermanentController(gameData, enchanted.getId());
        if (enchanted == null || enchantedControllerId == null) {
            return;
        }

        // The attack ability is granted to the creature, so the entry's source permanent is the
        // creature; the Aura is found by its card, wherever it is attached now.
        Permanent aura = entry.getCard() == null
                ? null : gameQueryService.findPermanentByCardId(gameData, entry.getCard().getId());
        List<Card> enchantedCards = enchanted.cardsLeavingBattlefield();
        List<Card> auraCards = aura == null ? List.of() : aura.cardsLeavingBattlefield();
        if (enchantedCards.isEmpty() || (aura != null && auraCards.isEmpty())) {
            return;
        }

        Card enchantedCard = enchantedCards.getFirst();
        if (aura != null && !permanentRemovalService.removePermanentToExile(gameData, aura)) {
            return;
        }
        if (!permanentRemovalService.removePermanentToExile(gameData, enchanted)) {
            return;
        }

        // "Return it to the battlefield under your control tapped and attacking at the beginning of the declare attackers
        // step on your next turn, then return [this Aura] to the battlefield under its owner's control attached to that
        // creature": one delayed ability about both cards. The Aura is the ability's own card (CardIsSelfPredicate); it
        // stays in exile when that creature didn't return or can't be enchanted by it (CR 303.4g).
        List<Card> exiled = new ArrayList<>(enchantedCards);
        if (aura != null) {
            exiled.addAll(auraCards);
        }
        PendingExileReturns.returnAtNext(gameData, enchantedControllerId, entry.getCard(), exiled,
                StepTrigger.Moment.DECLARE_ATTACKERS, enchantedControllerId, gameData.turnNumber,
                new PutCardsOntoBattlefieldEffect(Subjects.cardsThisWay(StepKind.EXILE,
                        new CardNotPredicate(new CardIsSelfPredicate())))
                        .underControlOf(Subjects.you())
                        .enteringTappedAndAttacking(),
                new PutCardsOntoBattlefieldEffect(Subjects.cardsThisWay(StepKind.EXILE, new CardIsSelfPredicate()))
                        .attachedTo(Subjects.returnedThisResolution()));

        permanentRemovalService.removeOrphanedAuras(gameData);
        gameLogService.append(gameData, GameLog.cardThen(enchantedCard, aura == null
                ? " is exiled. It returns at the beginning of its controller's next declare-attackers step."
                : " and " + auraCards.getFirst().getName()
                + " are exiled. They return at the beginning of their controller's next declare-attackers step."));
        log.info("Game {} - {} is exiled until the controller's next declare-attackers step",
                gameData.id, enchantedCard.getName());
    }
}
