package com.github.laxika.magicalvibes.service.effect.normalfx;

import static com.github.laxika.magicalvibes.testutil.TurnHistoryFixtures.castEarlierThisTurn;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.ApproachOfTheSecondSunEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ApproachOfTheSecondSunEffectHandlerTest {

    @Mock
    private WinGameEffectHandler winGameEffectHandler;

    @Mock
    private LifeSupport lifeSupport;

    @Mock
    private GameLogService gameLogService;

    @InjectMocks
    private ApproachOfTheSecondSunEffectHandler handler;

    private GameData gd;
    private UUID playerId;
    private UUID opponentId;

    @BeforeEach
    void setUp() {
        playerId = UUID.randomUUID();
        opponentId = UUID.randomUUID();
        gd = new GameData(UUID.randomUUID(), "test", playerId, "Player1");
        for (UUID id : List.of(playerId, opponentId)) {
            gd.playerIds.add(id);
            gd.orderedPlayerIds.add(id);
            gd.playerDecks.put(id, new ArrayList<>());
        }
    }

    @Test
    @DisplayName("Wins after gaining control of a spell an opponent cast from your hand when you've cast one other")
    void winsWithSpellAnOpponentCastFromYourHand() {
        castEarlierThisTurn(gd, playerId, approach());

        handler.resolve(gd, castByOpponentFromYourHand(), new ApproachOfTheSecondSunEffect());

        verify(winGameEffectHandler).resolve(any(), any(), any());
    }

    @Test
    @DisplayName("Doesn't win with a spell an opponent cast from your hand when you've cast no other")
    void doesNotWinWithoutAnotherCast() {
        handler.resolve(gd, castByOpponentFromYourHand(), new ApproachOfTheSecondSunEffect());

        verify(winGameEffectHandler, never()).resolve(any(), any(), any());
    }

    private StackEntry castByOpponentFromYourHand() {
        Card card = approach();
        StackEntry spell = new StackEntry(StackEntryType.SORCERY_SPELL, card, opponentId, card.getName(), List.of());
        spell.setSourceZone(Zone.HAND);
        spell.setOwnerIdOverride(playerId);
        spell.gainControl(playerId);
        gd.stack.add(spell);
        castEarlierThisTurn(gd, opponentId, card);
        return spell;
    }

    private static Card approach() {
        Card card = new Card();
        card.setName("Approach of the Second Sun");
        card.setType(CardType.SORCERY);
        return card;
    }
}
