package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.PendingKarnRestart;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.GameStatus;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.KarnRestartGameEffect;
import com.github.laxika.magicalvibes.model.event.GameEventAudience;
import com.github.laxika.magicalvibes.model.event.GameEventFact;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.PhysicalCards;
import com.github.laxika.magicalvibes.service.event.GameMutationCoordinator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Component
@RequiredArgsConstructor
public class KarnRestartGameEffectHandler implements NormalEffectHandlerBean {
    @org.springframework.beans.factory.annotation.Autowired
    @org.springframework.context.annotation.Lazy
    private com.github.laxika.magicalvibes.service.planar.PlanechaseService planechaseService;


    private final GameLogService gameLogService;
    private final GameMutationCoordinator mutationCoordinator;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return KarnRestartGameEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        UUID controllerId = entry.getControllerId();
        UUID sourcePermanentId = entry.getSourcePermanentId();
        String controllerName = gameData.playerIdToName.get(controllerId);

        // The cards go into the new game as themselves: a Bombardment's Missile change ends with the game it was made in.
        for (var bombardment : gameData.floatingEffectsOfTypes(
                com.github.laxika.magicalvibes.model.effect.BombardmentEffect.class)) {
            gameData.restoreBombardmentCards(
                    ((com.github.laxika.magicalvibes.model.effect.BombardmentEffect) bombardment.effect()).originalCards());
        }

        // Non-Aura permanent cards exiled with Karn
        List<Card> karnExiledCards = new ArrayList<>();
        if (sourcePermanentId != null) {
            List<Card> pool = gameData.getCardsExiledWith(sourcePermanentId, entry.getCard());
            for (Card card : pool) {
                boolean isAura = card.getSubtypes().contains(CardSubtype.AURA);
                boolean isPermanent = !card.hasType(CardType.INSTANT)
                        && !card.hasType(CardType.SORCERY);
                if (isPermanent && !isAura) {
                    karnExiledCards.add(card);
                }
            }
        }

        String logEntry = controllerName + " restarts the game with Karn Liberated!";
        gameLogService.append(gameData, GameLog.text(logEntry));
        log.info("Game {} - {} restarts the game with Karn Liberated ({} cards saved)",
                gameData.id, controllerName, karnExiledCards.size());

        // All cards involved in the game are involved in the new one, in whichever zone, phased-out permanents
        // included (CR 728.2). Those Karn exempts are not in their owners' decks (CR 728.5).
        Map<UUID, Card> cards = PhysicalCards.collect(gameData);
        Map<UUID, UUID> owners = new HashMap<>();
        cards.values().forEach(card -> {
            UUID owner = gameData.ownerOf(card);
            owners.put(card.getId(), owner != null ? owner : PhysicalCards.ownerByZone(gameData, card));
        });
        Map<UUID, List<Card>> commandZones = new HashMap<>();
        gameData.playerCommandZones.forEach((playerId, zone) -> commandZones.put(playerId, List.copyOf(zone)));

        gameData.restartGame(karnExiledCards);

        karnExiledCards.forEach(card -> cards.remove(card.getId()));
        for (UUID playerId : gameData.orderedPlayerIds) {
            List<Card> deck = new ArrayList<>(cards.values().stream()
                    .filter(card -> playerId.equals(owners.get(card.getId()))).toList());
            List<Card> commandZone = new ArrayList<>(commandZones.getOrDefault(playerId, List.of()));
            for (Card commander : gameData.playerCommanders.getOrDefault(playerId, List.of())) {
                gameData.commanderTaxByCardId.put(commander.getId(), 0);
                // Each player puts their commander into the command zone before they shuffle (CR 903.6).
                if (deck.removeIf(card -> card.getId().equals(commander.getId()))) {
                    commandZone.add(commander);
                }
            }
            Set<UUID> startingDeck = ConcurrentHashMap.newKeySet();
            deck.forEach(card -> startingDeck.add(card.getId()));
            commandZone.forEach(card -> startingDeck.add(card.getId()));
            gameData.startingDeckCardIds.put(playerId, startingDeck);
            gameData.startingDeckSizes.put(playerId,
                    deck.size() + (int) commandZone.stream().filter(card -> gameData.isCommander(card.getId())).count());

            Collections.shuffle(deck);
            gameData.playerDecks.put(playerId, deck);
            gameData.playerCommandZones.put(playerId, commandZone);
            gameData.playerHands.put(playerId, new ArrayList<>());
            gameData.playerGraveyards.put(playerId, new ArrayList<>());
            gameData.playerBattlefields.put(playerId, gameData.newBattlefieldList());
            gameData.playerManaPools.put(playerId, new ManaPool());
            gameData.playerLifeTotals.put(playerId, gameData.startingLife());
            drawOpeningHand(gameData, playerId);
        }

        // CR 728.1a
        gameData.startingPlayerId = controllerId;

        // Karn's cards enter once the pregame procedure is complete (CR 728.4): MulliganService.continueStartGame.
        gameData.queueInteraction(new PendingKarnRestart(karnExiledCards, controllerId));

        for (UUID playerId : gameData.orderedPlayerIds) {
            gameData.mulliganCounts.put(playerId, 0);
            gameData.playerMulliganDecisionIds.put(playerId, UUID.randomUUID());
        }
        if (gameData.planechase != null) planechaseService.restart(gameData);
        gameData.status = GameStatus.MULLIGAN;

        gameLogService.append(gameData, GameLog.text("Mulligan phase — decide to keep or mulligan."));
        mutationCoordinator.emit(gameData,
                new GameEventFact.StateInvalidated(
                        GameEventFact.StateSection.PRIVATE_PLAYER_VIEW),
                GameEventAudience.allPlayers());

        // Kick off the new mulligan round for message-driven clients (AI players decide on
        // MULLIGAN_RESOLVED; without this the restarted game waits forever on their answer)
        mutationCoordinator.emit(gameData,
                new GameEventFact.MulliganResolved(controllerId, false, 0),
                GameEventAudience.allPlayers());
        for (UUID playerId : gameData.orderedPlayerIds) {
            mutationCoordinator.emit(gameData,
                    new GameEventFact.DecisionRequested(
                            gameData.playerMulliganDecisionIds.get(playerId),
                            playerId,
                            GameEventFact.DecisionKind.MULLIGAN),
                    GameEventAudience.player(playerId));
        }
    }

    /** Draws {@code playerId}'s first seven cards; a player who has fewer loses in the first upkeep (CR 728.3). */
    private void drawOpeningHand(GameData gameData, UUID playerId) {
        List<Card> deck = gameData.playerDecks.get(playerId);
        int toDraw = Math.min(7, deck.size());
        if (toDraw < 7) {
            gameData.playersAttemptedDrawFromEmptyLibrary.add(playerId);
        }
        for (int i = 0; i < toDraw; i++) {
            gameData.addCardToHand(playerId, deck.removeFirst());
        }
        gameLogService.append(gameData, GameLog.text(gameData.playerIdToName.get(playerId) + " draws 7 cards."));
    }
}
