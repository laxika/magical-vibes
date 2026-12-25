package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardChoiceContext;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.CardRevealService;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryService;
import com.github.laxika.magicalvibes.service.cast.CastingPermissionService;
import com.github.laxika.magicalvibes.service.effect.normalfx.ApplejackFamilyGatheringEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.ChooseSuspendedCardAndRemoveTimeCountersEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.DrawAndLoseLifeEqualToChosenCommanderManaValueEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.ExileSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.RemoveTimeCounterFromExiledCardEffectHandler;
import com.github.laxika.magicalvibes.service.exile.ExileService;
import com.github.laxika.magicalvibes.service.planar.PlanechaseService;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * A card chosen from those offered in a hand, library, planar deck, command zone, exile or outside the game is used by
 * the ability or entry that offered it.
 */
@Component
public class OfferedCardContinuation implements CardChoiceContinuation<CardChoiceContext> {

    private final ApplejackFamilyGatheringEffectHandler toyTokenHandler;
    private final DrawAndLoseLifeEqualToChosenCommanderManaValueEffectHandler commanderManaValueHandler;
    private final RemoveTimeCounterFromExiledCardEffectHandler removeTimeCounterHandler;
    private final ExileService exileService;
    private final ExileSupport exileSupport;
    private final CardRevealService cardRevealService;
    private final BattlefieldEntryService battlefieldEntryService;
    private final PlanechaseService planechaseService;
    private final GameLogService gameLogService;

    public OfferedCardContinuation(
            ApplejackFamilyGatheringEffectHandler toyTokenHandler,
            DrawAndLoseLifeEqualToChosenCommanderManaValueEffectHandler commanderManaValueHandler,
            RemoveTimeCounterFromExiledCardEffectHandler removeTimeCounterHandler,
            ExileService exileService, ExileSupport exileSupport, CardRevealService cardRevealService,
            BattlefieldEntryService battlefieldEntryService, @Lazy PlanechaseService planechaseService,
            GameLogService gameLogService) {
        this.toyTokenHandler = toyTokenHandler;
        this.commanderManaValueHandler = commanderManaValueHandler;
        this.removeTimeCounterHandler = removeTimeCounterHandler;
        this.exileService = exileService;
        this.exileSupport = exileSupport;
        this.cardRevealService = cardRevealService;
        this.battlefieldEntryService = battlefieldEntryService;
        this.planechaseService = planechaseService;
        this.gameLogService = gameLogService;
    }

    @Override
    public Set<Class<? extends CardChoiceContext>> contextTypes() {
        return Set.of(CardChoiceContext.MakeTokenOfOutsideGameToy.class, CardChoiceContext.Heist.class,
                CardChoiceContext.OrderTopPlanarCards.class, CardChoiceContext.RevealAsLandEnters.class,
                CardChoiceContext.DrawAndLoseLifeByManaValue.class, CardChoiceContext.RemoveTimeCounters.class);
    }

    @Override
    public void validate(GameData gameData, Player player, CardChoiceContext context, List<Card> cards) {
        UUID playerId = player.getId();
        UUID cardId = cards.getFirst().getId();
        boolean available = switch (context) {
            case CardChoiceContext.MakeTokenOfOutsideGameToy ignored -> gameData.pendingEffectResolutionEntry != null
                    && holds(gameData.playerSideboards.get(playerId), cardId);
            case CardChoiceContext.Heist heist -> holds(gameData.playerDecks.get(heist.libraryOwnerId()), cardId);
            case CardChoiceContext.OrderTopPlanarCards ignored -> gameData.planechase != null;
            case CardChoiceContext.RevealAsLandEnters ignored -> holds(gameData.playerHands.get(playerId), cardId);
            case CardChoiceContext.DrawAndLoseLifeByManaValue ignored ->
                    commanderManaValueHandler.isEligible(gameData, playerId, cardId);
            case CardChoiceContext.RemoveTimeCounters ignored -> {
                ExiledCardEntry exiled = gameData.findExiledCard(cardId);
                yield exiled != null && ChooseSuspendedCardAndRemoveTimeCountersEffectHandler.isChoosable(
                        gameData, exiled, playerId);
            }
            default -> true;
        };
        if (!available) {
            throw new IllegalStateException("Chosen card is no longer available");
        }
    }

    private static boolean holds(List<Card> zone, UUID cardId) {
        return zone != null && zone.stream().anyMatch(card -> card.getId().equals(cardId));
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, CardChoiceContext context, List<Card> cards) {
        Card chosen = cards.getFirst();
        switch (context) {
            case CardChoiceContext.MakeTokenOfOutsideGameToy ignored -> {
                gameData.playerSideboards.get(player.getId()).remove(chosen);
                toyTokenHandler.completeChoice(gameData, chosen);
            }
            case CardChoiceContext.Heist heist -> heist(gameData, player, chosen, heist.libraryOwnerId());
            case CardChoiceContext.OrderTopPlanarCards order -> {
                gameData.planechase.deck.add(chosen);
                order.topCards().stream().filter(card -> !card.getId().equals(chosen.getId()))
                        .forEach(card -> gameData.planechase.deck.add(0, card));
                gameLogService.append(gameData, GameLog.text(player.getUsername()
                        + " puts one planar card on the bottom and one on top, then planeswalks."));
                planechaseService.continuePlaneswalk(gameData);
            }
            case CardChoiceContext.RevealAsLandEnters reveal -> revealAsLandEnters(
                    gameData, player, chosen, reveal.ability());
            case CardChoiceContext.DrawAndLoseLifeByManaValue ignored ->
                    commanderManaValueHandler.completeChoice(gameData, player.getId(), chosen.getId());
            case CardChoiceContext.RemoveTimeCounters remove -> {
                for (int i = 0; i < remove.amount(); i++) {
                    removeTimeCounterHandler.removeTimeCounter(gameData, chosen.getId());
                }
            }
            default -> throw new IllegalStateException("Not a choice of an offered card: " + context);
        }
        return Epilogue.FINISH;
    }

    /** The card is hidden from every other player, so the log names none (CR 400.2). */
    private void heist(GameData gameData, Player player, Card chosen, UUID libraryOwnerId) {
        UUID playerId = player.getId();
        gameData.playerDecks.get(libraryOwnerId).removeIf(card -> card.getId().equals(chosen.getId()));
        exileService.exileCardFaceDown(gameData, libraryOwnerId, chosen, null, playerId);
        exileSupport.grantPlayWhileExiled(gameData, chosen.getId(), playerId);
        gameData.updateExilePlayPermission(chosen.getId(),
                granted -> CastingPermissionService.castOnly(chosen, granted).withAnyManaType(true));
        gameLogService.append(gameData, GameLog.text(gameData.playerIdToName.get(playerId)
                + " heists a card from " + gameData.playerIdToName.get(libraryOwnerId) + "'s library."));
    }

    private void revealAsLandEnters(GameData gameData, Player player, Card chosen, PendingMayAbility ability) {
        cardRevealService.revealMatchingHandCardsToAllPlayers(gameData, player.getId(), List.of(chosen));
        gameLogService.append(gameData, GameLog.builder().text(player.getUsername() + " reveals ")
                .card(chosen).text(" — ").card(ability.sourceCard()).text(" enters untapped.").build());
        battlefieldEntryService.processAnsweredLandEntry(gameData, ability);
    }
}
