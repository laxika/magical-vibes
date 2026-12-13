package com.github.laxika.magicalvibes.handler;

import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.AdventureCast;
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
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/** {@link GameMessageHandler#handleValidTargetsRequest} for an ability whose source is named by ID, and for a hand Adventure. */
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
    @DisplayName("Enumerates the targets of a hand card's Adventure when the request casts it as its Adventure")
    void enumeratesTargetsOfHandAdventure() throws Exception {
        Card adventurer = new Card();
        adventurer.setName("Bonecrusher Giant");
        adventurer.setType(CardType.CREATURE);
        Card stomp = new Card();
        stomp.setName("Stomp");
        stomp.setType(CardType.INSTANT);
        adventurer.setBackFaceCard(stomp);
        adventurer.addCastingOption(new AdventureCast("{1}{R}"));
        game.playerHands.put(player.getId(), new ArrayList<>(List.of(adventurer)));
        ValidTargetsResponse response = new ValidTargetsResponse(List.of(), List.of(), 1, 1, "Select a target");
        when(validTargets.computeValidTargetsForSpell(eq(game),
                argThat(card -> card != null && "Stomp".equals(card.getName())
                        && card.getId().equals(adventurer.getId())),
                eq(player.getId()), eq(List.of()), isNull(), isNull(), isNull())).thenReturn(response);

        handler.handleValidTargetsRequest(connection, new ValidTargetsRequest(0, null, null, List.of(), null, null,
                null, null, null, null, null, null, true));

        verify(connection).sendMessage(response);
    }
}
