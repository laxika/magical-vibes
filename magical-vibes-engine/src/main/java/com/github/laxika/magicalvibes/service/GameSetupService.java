package com.github.laxika.magicalvibes.service;

import com.github.laxika.magicalvibes.cards.CardCatalog;
import com.github.laxika.magicalvibes.cards.PrebuiltDeck;
import com.github.laxika.magicalvibes.cards.RandomDeckGenerator;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameRandom;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.model.GameStatus;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.event.GameEventAudience;
import com.github.laxika.magicalvibes.model.event.GameEventFact;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.service.event.GameMutationCoordinator;
import com.github.laxika.magicalvibes.service.trigger.pipeline.RulesEventPipeline;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Protocol-agnostic game bootstrap: registering a new game, seating players, and running the
 * opening sequence (deck shuffle, opening hands, mulligan phase, coin toss). This is engine-owned
 * game state logic — no lobby DTOs, connections, or wire messages. The backend {@code LobbyService}
 * wraps these calls to produce its lobby views; the AI and test harness call them directly.
 *
 * <p>Custom (user-built) decks are resolved through the optional {@link CustomDeckSource}; when none
 * is present only {@link PrebuiltDeck}s are available, which is all the AI and tests need.
 */
@Slf4j
@Service
public class GameSetupService {
    @org.springframework.beans.factory.annotation.Autowired
    private DeckValidationService deckValidationService;

    @org.springframework.beans.factory.annotation.Autowired
    @org.springframework.context.annotation.Lazy
    private com.github.laxika.magicalvibes.service.planar.PlanechaseService planechaseService;

    private final GameRegistry gameRegistry;
    private final GameSeeds gameSeeds;
    private final ObjectProvider<CustomDeckSource> customDeckSourceProvider;
    private final GameMutationCoordinator mutationCoordinator;
    private final GameLogService gameLogService;
    private final CardCatalog cardCatalog;
    private final RandomDeckGenerator randomDeckGenerator;
    private final RulesEventPipeline rulesEventPipeline;

    public GameSetupService(GameRegistry gameRegistry,
                            GameSeeds gameSeeds,
                            ObjectProvider<CustomDeckSource> customDeckSourceProvider,
                            GameMutationCoordinator mutationCoordinator,
                            GameLogService gameLogService,
                            CardCatalog cardCatalog,
                            RandomDeckGenerator randomDeckGenerator,
                            @Lazy RulesEventPipeline rulesEventPipeline) {
        this.gameRegistry = gameRegistry;
        this.gameSeeds = gameSeeds;
        this.customDeckSourceProvider = customDeckSourceProvider;
        this.mutationCoordinator = mutationCoordinator;
        this.gameLogService = gameLogService;
        this.cardCatalog = cardCatalog;
        this.randomDeckGenerator = randomDeckGenerator;
        this.rulesEventPipeline = rulesEventPipeline;
    }

    /**
     * Creates and registers a new game seated with its creator. Returns the registered
     * {@link GameData} so callers can build their own presentation/DTOs from it.
     */
    public GameData createGame(String gameName, Player player, String deckId) {
        return createGame(gameName, player, deckId, false, null);
    }

    public GameData createGame(String gameName, Player player, String deckId, boolean allRandom) {
        return createGame(gameName, player, deckId, allRandom, null);
    }

    /**
     * Creates and registers a new game. When {@code allRandom} is set, the game runs in the
     * "All Random" mode: every player's deck choice is ignored and replaced with a freshly
     * generated {@link RandomDeckGenerator} deck. {@code randomSetCode} restricts the random decks
     * to a single set (by set code); {@code null} means all sets. It is only consulted when
     * {@code allRandom} is set.
     */
    public GameData createGame(String gameName, Player player, String deckId, boolean allRandom, String randomSetCode) {
        return createGame(gameName, player, deckId, allRandom, randomSetCode, false);
    }

    public GameData createGame(String gameName, Player player, String deckId, boolean allRandom,
                               String randomSetCode, boolean planechase) {
        return createGame(gameName, player, deckId, allRandom, randomSetCode, planechase, com.github.laxika.magicalvibes.model.DeckFormat.CASUAL);
    }

    public GameData createGame(String gameName, Player player, String deckId, boolean allRandom,
            String randomSetCode, boolean planechase, com.github.laxika.magicalvibes.model.DeckFormat format) {
        if (allRandom && format != com.github.laxika.magicalvibes.model.DeckFormat.CASUAL)
            throw new IllegalArgumentException("All Random requires Casual format");
        if (planechase && format == com.github.laxika.magicalvibes.model.DeckFormat.COMMANDER)
            throw new IllegalArgumentException("Commander with Planechase is not supported");
        GameRandom random = gameSeeds.newGameRandom();
        var accepted = allRandom ? null : validatedDeck(deckId, format, random);
        UUID gameId = UUID.randomUUID();

        if (allRandom) {
            deckId = RandomDeckGenerator.RANDOM_DECK_ID;
        }

        GameData gameData = new GameData(gameId, gameName, player.getId(), player.getUsername());
        gameData.random = random;
        gameData.setRulesEventListener(rulesEventPipeline::process);
        gameData.setHeldTriggerDoor(rulesEventPipeline::putHeld);
        String selectedDeckId = deckId;
        mutationCoordinator.mutate(gameData, () -> {
            gameData.format = format;
            if (accepted != null) gameData.acceptedDecks.put(player.getId(), accepted);
            gameData.allRandom = allRandom;
            if (planechase) planechaseService.initializeDeck(gameData);
            gameData.randomSetCode = allRandom ? randomSetCode : null;
            gameData.playerIds.add(player.getId());
            gameData.orderedPlayerIds.add(player.getId());
            gameData.playerNames.add(player.getUsername());
            gameData.playerIdToName.put(player.getId(), player.getUsername());
            gameData.playerDeckChoices.put(player.getId(), selectedDeckId);
            gameRegistry.register(gameData);
            mutationCoordinator.emit(gameData,
                    new GameEventFact.StateInvalidated(
                            GameEventFact.StateSection.GAME_STATUS));
        });

        log.info("Game created: id={}, name='{}', creator={}, seed={}", gameId, gameName, player.getUsername(),
                gameData.random.seed());
        return gameData;
    }

    /**
     * Seats a player into an existing game. Once the game has two players, the opening sequence
     * runs and the game advances to the mulligan phase.
     */
    public void joinGame(GameData gameData, Player player, String deckId) {
        joinGame(gameData, player, deckId, null);
    }

    public void joinGame(GameData gameData, Player player, String deckId,
                         com.github.laxika.magicalvibes.model.DeckDefinition acceptedDeck) {
        String requestedDeckId = deckId;
        if (!mutationCoordinator.isInAction(gameData)) {
            mutationCoordinator.mutate(gameData, () -> joinGame(gameData, player, requestedDeckId, acceptedDeck));
            return;
        }
        synchronized (gameData) {
            if (gameData.status != GameStatus.WAITING) {
                throw new IllegalStateException("Game is not accepting players");
            }

            if (gameData.playerIds.contains(player.getId())) {
                throw new IllegalStateException("You are already in this game");
            }

            if (gameData.allRandom) {
                deckId = RandomDeckGenerator.RANDOM_DECK_ID;
            }

            if (!gameData.allRandom) gameData.acceptedDecks.put(player.getId(), acceptedDeck == null ? validatedDeck(deckId, gameData.format, gameData.random) : acceptedDeck);

            gameData.playerIds.add(player.getId());
            gameData.orderedPlayerIds.add(player.getId());
            gameData.playerNames.add(player.getUsername());
            gameData.playerIdToName.put(player.getId(), player.getUsername());
            gameData.playerDeckChoices.put(player.getId(), deckId);

            if (gameData.playerIds.size() >= 2) {
                initializeGame(gameData);
            }

            mutationCoordinator.emit(gameData,
                    new GameEventFact.StateInvalidated(Set.of(
                            GameEventFact.StateSection.GAME_STATUS,
                            GameEventFact.StateSection.PRIVATE_PLAYER_VIEW,
                            GameEventFact.StateSection.GAME_LOG)));

            log.info("User {} joined game {}, status={}", player.getUsername(), gameData.id, gameData.status);
        }
    }

    private void initializeGame(GameData gameData) {
        for (UUID playerId : gameData.orderedPlayerIds) {
            String deckId = gameData.playerDeckChoices.get(playerId);
            var definition = gameData.acceptedDecks.get(playerId);
            List<Card> deck = definition == null ? resolveDeck(deckId, gameData.randomSetCode, gameData.random) : new ArrayList<>(definition.mainDeck());
            List<Card> sideboard = definition == null ? resolveSideboard(deckId) : new ArrayList<>(definition.sideboard());
            List<Card> commanders = definition == null ? List.of() : definition.commanders();
            if (java.util.stream.Stream.concat(deck.stream(), sideboard.stream())
                    .anyMatch(card -> card.getType() != null && card.getType().isPlanar())) {
                throw new IllegalArgumentException("Planar cards belong in the planar deck");
            }

            // Conspiracies start the game face up in the command zone rather than in the library.
            // Their "at the beginning of your end step" ability that functions from the command zone is the
            // engine's zone-independent marker, so this also
            // keeps future conspiracy implementations out of the opening hand automatically.
            List<Card> commandZoneCards = deck.stream()
                    .filter(card -> !card.getTriggeredAbilities(Triggers.endStep(ActivePlayer.YOU), Zone.COMMAND).isEmpty())
                    .toList();
            deck.removeAll(commandZoneCards);

            Set<UUID> startingDeckCardIds = ConcurrentHashMap.newKeySet();
            deck.forEach(card -> startingDeckCardIds.add(card.getId()));
            commandZoneCards.forEach(card -> startingDeckCardIds.add(card.getId()));
            commanders.forEach(card -> startingDeckCardIds.add(card.getId()));
            gameData.startingDeckCardIds.put(playerId, startingDeckCardIds);

            // Stamp card ownership: each card is owned by the player whose deck it started in.
            // Preserved across zone changes; used to evaluate "a spell you don't own".
            // Then freeze: from here on the Card objects are shared with AI simulation copies
            // and must never be mutated (runtime state lives on Permanent/StackEntry/GameData).
            for (Card card : deck) {
                card.setOwnerId(playerId);
                card.freeze();
            }
            for (Card card : commandZoneCards) {
                card.setOwnerId(playerId);
                card.freeze();
            }
            for (Card card : sideboard) {
                card.setOwnerId(playerId);
                card.freeze();
            }

            gameData.random.shuffle(deck);
            gameData.startingDeckSizes.put(playerId, deck.size() + commanders.size());
            gameData.playerSideboards.put(playerId, sideboard);
            gameData.mulliganCounts.put(playerId, 0);
            gameData.playerBattlefields.put(playerId, gameData.newBattlefieldList());
            gameData.playerGraveyards.put(playerId, new ArrayList<>());
            gameData.playerCommandZones.put(playerId, new ArrayList<>(commandZoneCards));
            gameData.playerCommanders.put(playerId, new ArrayList<>());
            gameData.playerManaPools.put(playerId, new ManaPool());
            gameData.playerLifeTotals.put(playerId, gameData.startingLife());
            for (Card commander : commanders) {
                commander.setOwnerId(playerId);
                commander.freeze();
                gameData.addCommander(playerId, commander);
                var color = definition.commanderColors().get(commander.getId());
                if (color != null && commander.choosesColorAsCommander()) {
                    gameData.commanderColorChoices.put(commander.getId(), color);
                }
                gameData.playerCommandZones.get(playerId).add(commander);
            }

            List<Card> hand = drawOpeningHand(gameData, playerId, deck);
            gameData.playerDecks.put(playerId, deck);
            gameData.playerHands.put(playerId, hand);
            gameData.playerMulliganDecisionIds.put(playerId, UUID.randomUUID());

            Set<TurnStep> defaultStops = ConcurrentHashMap.newKeySet();
            defaultStops.add(TurnStep.PRECOMBAT_MAIN);
            defaultStops.add(TurnStep.POSTCOMBAT_MAIN);
            gameData.playerAutoStopSteps.put(playerId, defaultStops);
        }

        gameData.status = GameStatus.MULLIGAN;

        gameLogService.append(gameData, GameLogEntry.text("Game started!"));
        for (UUID playerId : gameData.orderedPlayerIds) {
            String deckIdForLog = gameData.playerDeckChoices.get(playerId);
            String deckName;
            if (RandomDeckGenerator.RANDOM_DECK_ID.equals(deckIdForLog)) {
                deckName = "a randomly generated deck";
            } else if (isCustomDeck(deckIdForLog)) {
                deckName = "a custom deck";
            } else {
                deckName = PrebuiltDeck.findById(deckIdForLog).getDisplayName();
            }
            String playerName = gameData.playerIdToName.get(playerId);
            gameLogService.append(
                    gameData,
                    GameLogEntry.text(playerName + " is playing with " + deckName + "."));
            // The choice is revealed as the commander is put into the command zone (CR 903.4b)
            for (Card commander : gameData.playerCommanders.get(playerId)) {
                var color = gameData.commanderColorChoices.get(commander.getId());
                if (color != null) {
                    gameLogService.append(gameData, GameLogEntry.text(playerName + " chose "
                            + color.name().toLowerCase(java.util.Locale.ROOT) + " as the color of " + commander.getName() + "."));
                }
            }
        }

        UUID startingPlayerId = gameData.random.pick(gameData.orderedPlayerIds);
        String startingPlayerName = gameData.playerIdToName.get(startingPlayerId);
        gameData.startingPlayerId = startingPlayerId;

        gameLogService.append(
                gameData,
                GameLogEntry.text(startingPlayerName + " wins the coin toss and goes first!"));
        gameLogService.append(
                gameData,
                GameLogEntry.text("Mulligan phase — decide to keep or mulligan."));

        for (UUID playerId : gameData.orderedPlayerIds) {
            mutationCoordinator.emit(gameData,
                    new GameEventFact.DecisionRequested(
                            gameData.playerMulliganDecisionIds.get(playerId),
                            playerId,
                            GameEventFact.DecisionKind.MULLIGAN),
                    GameEventAudience.player(playerId));
        }

        log.info("Game {} - Mulligan phase begins. Starting player: {}", gameData.id, startingPlayerName);
    }

    /** Initializes pregame play from transferred libraries rather than submitted decks. */
    public void initializeSubgame(GameData game, java.util.Map<UUID, List<Card>> decks) {
        game.setRulesEventListener(rulesEventPipeline::process);
        game.setHeldTriggerDoor(rulesEventPipeline::putHeld);
        for (UUID player : game.orderedPlayerIds) {
            List<Card> deck = new ArrayList<>(decks.get(player));
            deck.forEach(card -> game.subgameCards.put(card.getId(), card));
            Set<UUID> startingDeckCardIds = ConcurrentHashMap.newKeySet();
            deck.forEach(card -> startingDeckCardIds.add(card.getId()));
            game.startingDeckCardIds.put(player, startingDeckCardIds);
            game.random.shuffle(deck);
            game.startingDeckSizes.put(player, deck.size());
            game.playerBattlefields.put(player, game.newBattlefieldList());
            game.playerGraveyards.put(player, new ArrayList<>());
            game.playerCommandZones.put(player, new ArrayList<>());
            game.playerCommanders.put(player, new ArrayList<>());
            game.playerManaPools.put(player, new com.github.laxika.magicalvibes.model.ManaPool());
            game.playerLifeTotals.put(player, game.startingLife());
            game.mulliganCounts.put(player, 0);
            game.playerHands.put(player, drawOpeningHand(game, player, deck));
            game.playerDecks.put(player, deck);
            game.playerMulliganDecisionIds.put(player, UUID.randomUUID());
        }
        game.startingPlayerId = game.random.pick(game.orderedPlayerIds);
        game.status = GameStatus.MULLIGAN;
        gameLogService.append(game, GameLogEntry.text("Subgame started. Decide whether to keep your opening hand."));
        for (UUID player : game.orderedPlayerIds) {
            mutationCoordinator.emit(game, new GameEventFact.DecisionRequested(
                    game.playerMulliganDecisionIds.get(player), player, GameEventFact.DecisionKind.MULLIGAN),
                    GameEventAudience.player(player));
        }
    }

    private List<Card> drawOpeningHand(GameData game, UUID player, List<Card> deck) {
        int count = Math.min(7, deck.size());
        if (count < 7) game.playersAttemptedDrawFromEmptyLibrary.add(player);
        List<Card> hand = new ArrayList<>(deck.subList(0, count));
        deck.subList(0, count).clear();
        return hand;
    }

    /** The deck {@code deckId} names, chosen before there is a game: a random deck doesn't follow from a game's seed. */
    public com.github.laxika.magicalvibes.model.DeckDefinition validatedDeck(String deckId, com.github.laxika.magicalvibes.model.DeckFormat format) {
        return validatedDeck(deckId, format, GameRandom.unpredictable());
    }

    private com.github.laxika.magicalvibes.model.DeckDefinition validatedDeck(String deckId, com.github.laxika.magicalvibes.model.DeckFormat format,
                                                                              GameRandom random) {
        CustomDeckSource source = customDeckSourceProvider.getIfAvailable();
        var definition = source != null && source.isCustomDeck(deckId) ? source.buildDefinition(deckId)
                : new com.github.laxika.magicalvibes.model.DeckDefinition(resolveDeck(deckId, null, random), resolveSideboard(deckId), List.of());
        if (deckValidationService != null) deckValidationService.validate(definition, format).requireValid();
        return definition;
    }

    private boolean isCustomDeck(String deckId) {
        CustomDeckSource source = customDeckSourceProvider.getIfAvailable();
        return source != null && source.isCustomDeck(deckId);
    }

    private List<Card> resolveDeck(String deckId, String randomSetCode, GameRandom random) {
        if (RandomDeckGenerator.RANDOM_DECK_ID.equals(deckId)) {
            return randomDeckGenerator.generate(random.generator(), randomSetCode).cards();
        }
        CustomDeckSource source = customDeckSourceProvider.getIfAvailable();
        if (source != null && source.isCustomDeck(deckId)) {
            return source.buildCustomDeck(deckId);
        }
        return PrebuiltDeck.findById(deckId).buildDeck(cardCatalog);
    }

    private List<Card> resolveSideboard(String deckId) {
        if (RandomDeckGenerator.RANDOM_DECK_ID.equals(deckId)) {
            return new ArrayList<>();
        }
        CustomDeckSource source = customDeckSourceProvider.getIfAvailable();
        if (source != null && source.isCustomDeck(deckId)) {
            return new ArrayList<>(source.buildCustomSideboard(deckId));
        }
        return PrebuiltDeck.findById(deckId).buildSideboard(cardCatalog);
    }
}
