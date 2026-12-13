package com.github.laxika.magicalvibes.handler;

import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.networking.Connection;
import com.github.laxika.magicalvibes.networking.message.ErrorMessage;
import com.github.laxika.magicalvibes.networking.message.ValidTargetsRequest;
import com.github.laxika.magicalvibes.networking.message.ValidTargetsResponse;
import com.github.laxika.magicalvibes.service.GameRegistry;
import com.github.laxika.magicalvibes.service.GameService;
import com.github.laxika.magicalvibes.service.target.ValidTargetService;
import com.github.laxika.magicalvibes.websocket.WebSocketSessionManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * {@link GameMessageHandler#handleValidTargetsRequest} for an ability whose source is named by ID, for a hand Adventure,
 * and for a card cast from exile, from the top of a library or from a graveyard named by ID.
 */
@ExtendWith(MockitoExtension.class)
class ValidTargetsRequestMessageTest {

    @Mock private GameService games;
    @Mock private GameRegistry registry;
    @Mock private WebSocketSessionManager sessions;
    @Mock private ValidTargetService validTargets;
    @Mock private Connection connection;
    @InjectMocks private GameMessageHandler handler;

    private Player player;
    private UUID opponentId;
    private GameData game;

    @BeforeEach
    void setUp() {
        when(connection.getId()).thenReturn("connection");
        lenient().when(connection.isOpen()).thenReturn(true);
        player = new Player(UUID.randomUUID(), "Player");
        opponentId = UUID.randomUUID();
        game = new GameData(UUID.randomUUID(), "Game", player.getId(), player.getUsername());
        game.playerBattlefields.put(player.getId(), new ArrayList<>());
        game.playerBattlefields.put(opponentId, new ArrayList<>());
        when(sessions.getPlayer("connection")).thenReturn(player);
        when(registry.getGameForPlayer(player.getId())).thenReturn(game);
    }

    private static ValidTargetsRequest abilityTargetsOf(UUID sourcePermanentId, int abilityIndex) {
        return new ValidTargetsRequest(null, 0, abilityIndex, List.of(), null, null, null, null, null, null,
                sourcePermanentId);
    }

    @Test
    @DisplayName("Enumerates the targets of another player's ability named by ID, not of the requester's permanent at that index")
    void enumeratesTargetsOfSourceNamedById() throws Exception {
        Permanent own = new Permanent(new Card());
        game.playerBattlefields.get(player.getId()).add(own);
        game.playerBattlefields.get(opponentId).add(new Permanent(new Card()));
        Permanent source = new Permanent(new Card());
        game.playerBattlefields.get(opponentId).add(source);
        ActivatedAbility ability = new ActivatedAbility(false, "{W}", List.of(), "Any player may activate this ability.")
                .withActivatableByAnyPlayer();
        ValidTargetsResponse response = new ValidTargetsResponse(List.of(), List.of(), 1, 1, "Select a target");
        when(games.findReachableAbilitySource(game, player, source.getId(), 0)).thenReturn(source);
        when(games.getEffectiveActivatedAbilities(game, source)).thenReturn(List.of(ability));
        when(validTargets.computeValidTargetsForAbility(game, source.getCard(), ability, player.getId(), 1,
                List.of(), null)).thenReturn(response);

        handler.handleValidTargetsRequest(connection, abilityTargetsOf(source.getId(), 0));

        verify(connection).sendMessage(response);
    }

    @Test
    @DisplayName("A source the requester can't activate is answered with an error")
    void unreachableSourceIsAnError() throws Exception {
        UUID sourceId = UUID.randomUUID();
        when(games.findReachableAbilitySource(game, player, sourceId, 0))
                .thenThrow(new IllegalStateException("You cannot activate that ability"));

        handler.handleValidTargetsRequest(connection, abilityTargetsOf(sourceId, 0));

        verify(connection).sendMessage(any(ErrorMessage.class));
        verifyNoInteractions(validTargets);
    }

    @Test
    @DisplayName("Enumerates the targets of the Adventure the requester casts a hand card as, a granted one included")
    void enumeratesTargetsOfHandAdventure() throws Exception {
        Card creature = new Card();
        creature.setName("Grizzly Bears");
        creature.setType(CardType.CREATURE);
        Card fetchHerbs = new Card();
        fetchHerbs.setName("Fetch Herbs");
        fetchHerbs.setType(CardType.SORCERY);
        Card adventure = creature.createRuntimeCopyWithFace(fetchHerbs);
        game.playerHands.put(player.getId(), new ArrayList<>(List.of(creature)));
        ValidTargetsResponse response = new ValidTargetsResponse(List.of(), List.of(), 1, 1, "Select a target");
        when(validTargets.adventureCastFace(game, player.getId(), creature)).thenReturn(adventure);
        when(validTargets.computeValidTargetsForSpell(game, adventure, player.getId(), List.of(), null, null, null))
                .thenReturn(response);

        handler.handleValidTargetsRequest(connection, new ValidTargetsRequest(0, null, null, List.of(), null, null,
                null, null, null, null, null, null, true));

        verify(connection).sendMessage(response);
    }

    @Test
    @DisplayName("An Adventure targets request for a hand card with no Adventure is answered with an error")
    void handCardWithoutAdventureIsAnError() throws Exception {
        Card creature = new Card();
        creature.setType(CardType.CREATURE);
        game.playerHands.put(player.getId(), new ArrayList<>(List.of(creature)));

        handler.handleValidTargetsRequest(connection, new ValidTargetsRequest(0, null, null, List.of(), null, null,
                null, null, null, null, null, null, true));

        verify(connection).sendMessage(any(ErrorMessage.class));
        verify(validTargets, never()).computeValidTargetsForSpell(any(), any(), any(), any(), any(), any(), any());
    }

    private static ValidTargetsRequest zoneCardTargetsOf(UUID cardId) {
        return new ValidTargetsRequest(0, null, null, List.of(), null, null, null, null, null, null, null, null, null,
                cardId);
    }

    private static Card sorcery() {
        Card card = new Card();
        card.setName("Raise Dead");
        card.setType(CardType.SORCERY);
        return card;
    }

    @Test
    @DisplayName("Enumerates the targets of an exiled card named by ID")
    void enumeratesTargetsOfExiledCard() throws Exception {
        Card exiled = sorcery();
        game.addToExile(player.getId(), exiled);
        ValidTargetsResponse response = new ValidTargetsResponse(List.of(), List.of(), 1, 1, "Select a target");
        when(validTargets.computeValidTargetsForSpell(game, exiled, player.getId(), List.of(), null, null, null))
                .thenReturn(response);

        handler.handleValidTargetsRequest(connection, zoneCardTargetsOf(exiled.getId()));

        verify(connection).sendMessage(response);
    }

    @Test
    @DisplayName("Enumerates the targets of the top card of a library named by ID, not of the requester's hand card")
    void enumeratesTargetsOfLibraryTopCard() throws Exception {
        Card top = sorcery();
        game.playerDecks.put(player.getId(), new ArrayList<>(List.of(top, new Card())));
        game.playerHands.put(player.getId(), new ArrayList<>(List.of(new Card())));
        ValidTargetsResponse response = new ValidTargetsResponse(List.of(), List.of(), 1, 1, "Select a target");
        when(validTargets.computeValidTargetsForSpell(game, top, player.getId(), List.of(), null, null, null))
                .thenReturn(response);

        handler.handleValidTargetsRequest(connection, zoneCardTargetsOf(top.getId()));

        verify(connection).sendMessage(response);
    }

    @Test
    @DisplayName("Enumerates the targets of a graveyard card named by ID")
    void enumeratesTargetsOfGraveyardCard() throws Exception {
        Card buried = sorcery();
        game.playerGraveyards.put(player.getId(), new ArrayList<>(List.of(buried)));
        ValidTargetsResponse response = new ValidTargetsResponse(List.of(), List.of(), 1, 1, "Select a target");
        when(validTargets.computeValidTargetsForSpell(game, buried, player.getId(), List.of(), null, null, null))
                .thenReturn(response);

        handler.handleValidTargetsRequest(connection, zoneCardTargetsOf(buried.getId()));

        verify(connection).sendMessage(response);
    }

    @Test
    @DisplayName("A card below the top of a library is answered with an error")
    void cardBelowTheLibraryTopIsAnError() throws Exception {
        Card below = sorcery();
        game.playerDecks.put(player.getId(), new ArrayList<>(List.of(new Card(), below)));

        handler.handleValidTargetsRequest(connection, zoneCardTargetsOf(below.getId()));

        verify(connection).sendMessage(any(ErrorMessage.class));
        verifyNoInteractions(validTargets);
    }
}
