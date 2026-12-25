package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.effect.PlayCardFromHandByWordOfCommandEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.OutsideGameCards;
import com.github.laxika.magicalvibes.service.effect.normalfx.MasterOfPredicamentsEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.StrongholdGambitEffectHandler;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.planar.PlanarAbilityService;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** A card chosen in a hand is exchanged, guessed about, revealed with the other players' cards, played or paid. */
@Component
public class HandCardChoiceContinuation implements CardChoiceContinuation<CardChoiceContext> {

    private final MasterOfPredicamentsEffectHandler masterOfPredicamentsEffectHandler;
    private final StrongholdGambitEffectHandler strongholdGambitEffectHandler;
    private final PlayerInputService playerInputService;
    private final PlanarAbilityService planarAbilityService;
    private final GameLogService gameLogService;

    public HandCardChoiceContinuation(MasterOfPredicamentsEffectHandler masterOfPredicamentsEffectHandler,
                                      StrongholdGambitEffectHandler strongholdGambitEffectHandler,
                                      PlayerInputService playerInputService,
                                      @Lazy PlanarAbilityService planarAbilityService,
                                      GameLogService gameLogService) {
        this.masterOfPredicamentsEffectHandler = masterOfPredicamentsEffectHandler;
        this.strongholdGambitEffectHandler = strongholdGambitEffectHandler;
        this.playerInputService = playerInputService;
        this.planarAbilityService = planarAbilityService;
        this.gameLogService = gameLogService;
    }

    @Override
    public Set<Class<? extends CardChoiceContext>> contextTypes() {
        return Set.of(CardChoiceContext.ExchangeWithOutsideGameCard.class, CardChoiceContext.GuessManaValue.class,
                CardChoiceContext.ChooseSecretlyThenReveal.class, CardChoiceContext.ControlledPlayerPlays.class,
                CardChoiceContext.PlanarAbilityCost.class);
    }

    @Override
    public void validate(GameData gameData, Player player, CardChoiceContext context, List<Card> chosen) {
        // The outside card does not change zones until both sides of the exchange are chosen.
        if (context instanceof CardChoiceContext.ExchangeWithOutsideGameCard exchange
                && OutsideGameCards.view(gameData, player.getId()).stream()
                        .noneMatch(card -> card.getId().equals(exchange.outsideCard().getId()))) {
            throw new IllegalStateException("Chosen card is no longer available outside the game");
        }
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, CardChoiceContext context, List<Card> cards) {
        Card chosen = cards.getFirst();
        return switch (context) {
            case CardChoiceContext.ExchangeWithOutsideGameCard exchange -> {
                exchange(gameData, player, chosen, exchange.outsideCard());
                yield Epilogue.FINISH;
            }
            case CardChoiceContext.GuessManaValue guess -> {
                masterOfPredicamentsEffectHandler.beginGuess(gameData, player.getId(), chosen, guess);
                yield Epilogue.NEXT_PROMPT;
            }
            case CardChoiceContext.ChooseSecretlyThenReveal secret ->
                    strongholdGambitEffectHandler.completeChoice(gameData, player.getId(), chosen, secret)
                            ? Epilogue.NEXT_PROMPT : Epilogue.FINISH;
            case CardChoiceContext.ControlledPlayerPlays controlled -> {
                beginControlledPlay(gameData, player, controlled.playerId(), chosen);
                yield Epilogue.NONE;
            }
            case CardChoiceContext.PlanarAbilityCost cost -> {
                planarAbilityService.completeHandCardCostChoice(gameData, player, cost, chosen);
                yield Epilogue.NONE;
            }
            default -> throw new IllegalStateException("Not a hand card choice: " + context);
        };
    }

    private void exchange(GameData gameData, Player player, Card handCard, Card outsideCard) {
        UUID playerId = player.getId();
        OutsideGameCards.view(gameData, playerId).removeIf(card -> card.getId().equals(outsideCard.getId()));
        gameData.spendPlayFromOutsideGame(outsideCard.getId());
        gameData.playerHands.get(playerId).removeIf(card -> card.getId().equals(handCard.getId()));
        gameData.playerSideboards.computeIfAbsent(playerId, ignored -> new ArrayList<>()).add(handCard);
        gameData.spendPlayFromOutsideGame(handCard.getId());
        gameData.addCardToHand(playerId, outsideCard);
        gameLogService.append(gameData, GameLog.textCardText(gameData.playerIdToName.get(playerId) + " exchanges ",
                outsideCard, " for a card from their hand."));
    }

    /** The resolution that asked is set aside until the play and what it leads to are done. */
    private void beginControlledPlay(GameData gameData, Player player, UUID controlledPlayerId, Card chosen) {
        gameData.wordOfCommandPendingResolutionEntry = gameData.pendingEffectResolutionEntry;
        gameData.wordOfCommandPendingResolutionIndex = gameData.pendingEffectResolutionIndex;
        gameData.pendingEffectResolutionEntry = null;
        gameData.pendingEffectResolutionIndex = 0;
        gameData.wordOfCommandCardId = chosen.getId();
        gameData.wordOfCommandCastingCard = true;
        gameData.wordOfCommandAwaitingCardResolution = false;

        gameLogService.append(gameData, GameLog.textCardText(player.getUsername() + " chooses ", chosen, " from "
                + gameData.playerIdToName.getOrDefault(controlledPlayerId, "that player") + "'s hand."));
        gameData.pendingMayAbilities.addFirst(new PendingMayAbility(
                chosen, controlledPlayerId,
                List.of(new PlayCardFromHandByWordOfCommandEffect()),
                GameText.builder()
                        .text("Play ")
                        .ref(FaceDownVisibility.ref(gameData, chosen))
                        .text(" from hand.")
                        .build(), null, gameData.baseManaCostOf(chosen)));
        playerInputService.processNextMayAbility(gameData);
    }
}
