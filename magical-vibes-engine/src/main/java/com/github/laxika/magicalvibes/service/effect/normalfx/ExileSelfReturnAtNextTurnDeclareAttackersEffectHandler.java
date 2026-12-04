package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.MakeCreatureUnblockableEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.StepTrigger;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileSelfReturnAtNextTurnDeclareAttackersEffect;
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
 * Exiles the source permanent and makes the delayed ability that returns it tapped and attacking at the beginning of
 * the next declare attackers step of the player it returns for: an ordinary delayed ability about the exiled cards
 * ({@code PendingExileReturns.returnAtNext}) whose effects are {@code PutCardsOntoBattlefieldEffect} over
 * {@code cardsThisWay(EXILE)} entering tapped and attacking (CR 508.4) and, for Noctis, "it can't be blocked that
 * combat" over {@code returnedThisResolution()}.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class ExileSelfReturnAtNextTurnDeclareAttackersEffectHandler implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final PermanentRemovalService permanentRemovalService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ExileSelfReturnAtNextTurnDeclareAttackersEffect.class;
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

        var exileSelf = (ExileSelfReturnAtNextTurnDeclareAttackersEffect) effect;
        UUID controllerId = entry.getControllerId();
        UUID ownerId = gameData.stolenCreatures.getOrDefault(self.getId(),
                gameQueryService.findPermanentController(gameData, self.getId()));
        // "Under your control ... on your next turn" (Meandering Towershell) or "under its owner's control ... at the
        // beginning of that player's next declare attackers step" (Noctis's Warp-Strike).
        UUID returningPlayerId = exileSelf.underOwnersControl() && ownerId != null ? ownerId : controllerId;
        List<Card> cards = self.cardsLeavingBattlefield();
        Card card = cards.getFirst();
        permanentRemovalService.removePermanentToExile(gameData, self);

        List<CardEffect> returnEffects = new ArrayList<>();
        returnEffects.add(new PutCardsOntoBattlefieldEffect(Subjects.cardsThisWay(StepKind.EXILE))
                .underControlOf(exileSelf.underOwnersControl() ? null : Subjects.you())
                .enteringTappedAndAttacking());
        if (exileSelf.returnCantBeBlocked()) {
            returnEffects.add(MakeCreatureUnblockableEffect.of(Subjects.returnedThisResolution(),
                    Duration.UNTIL_END_OF_COMBAT));
        }
        PendingExileReturns.returnAtNext(gameData, controllerId, card, cards,
                StepTrigger.Moment.DECLARE_ATTACKERS, returningPlayerId,
                // "On your next turn" waits past this one; "that player's next declare attackers step" is the first
                // to begin, an additional combat's this turn included.
                exileSelf.underOwnersControl() ? -1 : gameData.turnNumber,
                returnEffects.toArray(CardEffect[]::new));

        permanentRemovalService.removeOrphanedAuras(gameData);
        gameLogService.append(gameData, GameLog.cardThen(card,
                " is exiled. It returns tapped and attacking at the beginning of "
                        + gameData.playerIdToName.get(returningPlayerId) + "'s next declare-attackers step."));
        log.info("Game {} - {} exiles itself until its controller's next declare-attackers step",
                gameData.id, card.getName());
    }
}
