package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.AllowCastTargetCardFromGraveyardThisTurnEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;
import com.github.laxika.magicalvibes.model.effect.Duration;

@Slf4j
@Component
@RequiredArgsConstructor
public class AllowCastTargetCardFromGraveyardThisTurnEffectHandler implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final SubjectResolutionService subjectResolutionService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return AllowCastTargetCardFromGraveyardThisTurnEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var permission = (AllowCastTargetCardFromGraveyardThisTurnEffect) effect;
        UUID controllerId = entry.getControllerId();
        if (permission.cards() != null) {
            for (var located : subjectResolutionService.locatedCards(gameData, entry, effect, permission.cards())) {
                if (located.zone() == Zone.GRAVEYARD && controllerId.equals(located.ownerId())) {
                    grant(gameData, entry, permission, located.card());
                }
            }
            return;
        }

        List<UUID> targetCardIds = !entry.getTargetCardIds().isEmpty()
                ? entry.getTargetCardIds()
                : entry.getTargetId() == null ? List.of() : List.of(entry.getTargetId());

        for (UUID targetCardId : targetCardIds) {
            Card targetCard = gameQueryService.findCardInGraveyardById(gameData, targetCardId);
            if (targetCard == null) {
                gameLogService.append(gameData, GameLog.text(entry.getDescription()
                        + " fizzles (target no longer in graveyard)."));
                continue;
            }

            UUID graveyardOwnerId = gameQueryService.findGraveyardOwnerById(gameData, targetCard.getId());
            boolean validScope = graveyardOwnerId != null && switch (permission.scope()) {
                case OPPONENT_GRAVEYARD -> !graveyardOwnerId.equals(controllerId);
                case CONTROLLERS_GRAVEYARD -> graveyardOwnerId.equals(controllerId);
                case ALL_GRAVEYARDS, THAT_PLAYERS_GRAVEYARD -> true;
            };
            if (!validScope || !predicateEvaluationService.matchesCardPredicate(
                    targetCard, permission.filter(), null, gameData)) {
                gameLogService.append(gameData, GameLog.text(entry.getDescription()
                        + " fizzles (target is no longer legal)."));
                continue;
            }

            grant(gameData, entry, permission, targetCard);
        }
    }

    private void grant(GameData gameData, StackEntry entry, AllowCastTargetCardFromGraveyardThisTurnEffect permission,
                       Card card) {
        UUID controllerId = entry.getControllerId();
        // The card stays in the graveyard; the permission and the exile replacement both hold
        // until the permission's duration ends, so the controller may cast it whenever timing allows.
        if (permission.adventureOnly()) {
            gameData.addCardEffect(entry, new GameData.GraveyardAdventureCastPermission(controllerId),
                    card.getId(), Zone.GRAVEYARD, permission.duration());
        } else {
            gameData.addCardEffect(entry, new GameData.GraveyardCardPlayGrant(controllerId, permission.entersTapped()),
                    card.getId(), Zone.GRAVEYARD, permission.duration());
        }
        if (permission.exileInsteadOfGraveyard()) {
            gameData.exileInsteadOfGraveyard(entry, card.getId());
        }

        gameLogService.append(gameData, GameLog.builder()
                .text(gameData.playerIdToName.get(controllerId) + " may cast ")
                .card(card)
                .text(" from their graveyard" + (permission.adventureOnly() ? " as an Adventure" : "")
                        + (Duration.UNTIL_END_OF_TURN.equals(permission.duration())
                        ? " this turn." : " until the end of their next turn."))
                .build());
        log.info("Game {} - {} may cast {} from their graveyard this turn",
                gameData.id, gameData.playerIdToName.get(controllerId), card.getName());
    }
}
