package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenForPlayerEffect;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class CreateTokenForPlayerEffectHandlerTest {

    @Mock
    private CreateTokenEffectHandler createTokenEffectHandler;

    private CreateTokenForPlayerEffectHandler handler;
    private GameData gameData;
    private UUID controllerId;
    private StackEntry entry;

    @BeforeEach
    void setUp() {
        controllerId = UUID.randomUUID();
        gameData = new GameData(UUID.randomUUID(), "test", controllerId, "Player1");
        gameData.playerIds.add(controllerId);
        handler = new CreateTokenForPlayerEffectHandler(createTokenEffectHandler);
        entry = new StackEntry(StackEntryType.SORCERY_SPELL, new Card(), controllerId, "Seize the Spotlight",
                List.of(), 0);
    }

    @Test
    @DisplayName("Creates the tokens for the named player through CreateTokenEffect's path")
    void createsForTheNamedPlayerThroughTheSharedPath() {
        UUID opponentId = UUID.randomUUID();
        gameData.playerIds.add(opponentId);
        CreateTokenEffect treasure = CreateTokenEffect.ofTreasureToken(1);

        handler.resolve(gameData, entry, new CreateTokenForPlayerEffect(opponentId, treasure));

        verify(createTokenEffectHandler).resolveForController(gameData, entry, treasure, opponentId);
    }

    @Test
    @DisplayName("Creates nothing for a player who is no longer in the game")
    void createsNothingForAPlayerWhoLeft() {
        handler.resolve(gameData, entry,
                new CreateTokenForPlayerEffect(UUID.randomUUID(), CreateTokenEffect.ofTreasureToken(1)));

        verify(createTokenEffectHandler, never()).resolveForController(any(), any(), any(), any());
    }
}
