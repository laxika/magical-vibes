package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.LastKnownCardStats;
import com.github.laxika.magicalvibes.model.MovedCard;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService.LocatedCard;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import com.github.laxika.magicalvibes.testutil.TestStackDoor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.when;

/** Unit tests for {@link PutCardsIntoHandEffectHandler}: what its step records of the cards it put into a hand. */
@ExtendWith(MockitoExtension.class)
class PutCardsIntoHandEffectHandlerTest {

    @Mock private SubjectResolutionService subjectResolutionService;
    @Mock private GameLogService gameLogService;
    @Mock private GraveyardService graveyardService;
    @Mock private PermanentRemovalService permanentRemovalService;
    @Mock private GameQueryService gameQueryService;

    private final UUID playerId = UUID.randomUUID();
    private final PutCardsIntoHandEffect effect = PutCardsIntoHandEffect.targetFromYourGraveyard(null);
    private PutCardsIntoHandEffectHandler handler;
    private GameData gd;
    private Card card;
    private StackEntry entry;

    @BeforeEach
    void setUp() {
        gd = new GameData(UUID.randomUUID(), "test", playerId, "Player1");
        gd.orderedPlayerIds.add(playerId);
        gd.playerIdToName.put(playerId, "Player1");
        gd.playerHands.put(playerId, new ArrayList<>());
        handler = new PutCardsIntoHandEffectHandler(subjectResolutionService, gameLogService, graveyardService,
                permanentRemovalService, gameQueryService);
        card = new Card();
        card.setName("Lhurgoyf");
        entry = TestStackDoor.triggered(new Card(), playerId, "Morgue Burst", List.of(effect));
        when(subjectResolutionService.locatedCards(gd, entry, effect, effect.cards()))
                .thenReturn(List.of(new LocatedCard(card, Zone.GRAVEYARD, playerId)));
        when(gameQueryService.asInGraveyard(gd, List.of(card)))
                .thenReturn(List.of(new LastKnownCardStats(card.getId(), 3, 4, 4)));
    }

    @Test
    @DisplayName("Records a card returned from a graveyard with its stats taken before it left")
    void recordsTheCardAsItLastExistedInTheGraveyard() {
        doAnswer(invocation -> {
            gd.addCardToHand(playerId, card);
            return null;
        }).when(permanentRemovalService).addCardToHandFromGraveyard(gd, playerId, playerId, card);

        handler.resolve(gd, entry, effect);

        InOrder order = inOrder(gameQueryService, permanentRemovalService);
        order.verify(gameQueryService).asInGraveyard(gd, List.of(card));
        order.verify(permanentRemovalService).removeCardFromGraveyardById(gd, card.getId());
        var returned = entry.getResolutionResults().outcome(StepKind.RETURN);
        assertThat(returned.movedCards()).containsExactly(
                new MovedCard(card.getId(), card.getId(), Zone.HAND, playerId));
        assertThat(returned.lastKnownCard(card.getId())).contains(new LastKnownCardStats(card.getId(), 3, 4, 4));
    }

    @Test
    @DisplayName("Records nothing of a card that didn't get into a hand")
    void recordsNothingOfACardThatDidNotGetThere() {
        handler.resolve(gd, entry, effect);

        var returned = entry.getResolutionResults().outcome(StepKind.RETURN);
        assertThat(returned.objectIds()).isEmpty();
        assertThat(returned.lastKnownCard(card.getId())).isEmpty();
    }
}
