package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.BattlefieldEntryCard;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.GrantColorEffect;
import com.github.laxika.magicalvibes.model.effect.GrantSubtypeEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnDelayedGraveyardCardUnderControlEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryBatchSupport;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.testutil.TestStackDoor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReturnDelayedGraveyardCardUnderControlEffectHandlerTest {

    @Mock
    private GameQueryService gameQueryService;
    @Mock
    private GameLogService gameLogService;
    @Mock
    private BattlefieldEntryBatchSupport battlefieldEntryBatchSupport;
    @InjectMocks
    private ReturnDelayedGraveyardCardUnderControlEffectHandler handler;

    private GameData gd;
    private UUID player1Id;
    private UUID player2Id;
    private Card dyingCard;

    @BeforeEach
    void setUp() {
        player1Id = UUID.randomUUID();
        player2Id = UUID.randomUUID();
        gd = new GameData(UUID.randomUUID(), "test", player1Id, "Player1");
        dyingCard = new Card();
        dyingCard.setName("Dying creature");
    }

    private StackEntry delayedReturn(ReturnDelayedGraveyardCardUnderControlEffect effect) {
        Card source = new Card();
        source.setName("Source");
        StackEntry entry = TestStackDoor.triggered(source, player1Id, "Source", new ArrayList<>(List.of(effect)));
        entry.setTriggeringCard(dyingCard.getId(), -1);
        return entry;
    }

    private void cardIsInPlayer2sGraveyard() {
        when(gameQueryService.findCardInGraveyardById(gd, dyingCard.getId())).thenReturn(dyingCard);
        when(gameQueryService.findGraveyardOwnerById(gd, dyingCard.getId())).thenReturn(player2Id);
    }

    @SuppressWarnings("unchecked")
    private BattlefieldEntryCard enteredCard() {
        ArgumentCaptor<List<BattlefieldEntryCard>> batch = ArgumentCaptor.forClass(List.class);
        verify(battlefieldEntryBatchSupport).begin(eq(gd), batch.capture());
        assertThat(batch.getValue()).hasSize(1);
        return batch.getValue().getFirst();
    }

    @Test
    @DisplayName("The card enters through the entry batch under the return's controller, recorded as returned")
    void entersThroughTheBatchUnderTheReturnController() {
        cardIsInPlayer2sGraveyard();
        var effect = new ReturnDelayedGraveyardCardUnderControlEffect(player1Id, null, 0, null, null);

        handler.resolve(gd, delayedReturn(effect), effect);

        BattlefieldEntryCard entered = enteredCard();
        assertThat(entered.card()).isSameAs(dyingCard);
        assertThat(entered.controllerId()).isEqualTo(player1Id);
        assertThat(entered.zoneOwnerId()).isEqualTo(player2Id);
        assertThat(entered.origin()).isEqualTo(Zone.GRAVEYARD);
        assertThat(entered.preparedPermanent()).isNull();
        assertThat(entered.recordsStep()).isEqualTo(StepKind.RETURN);
        assertThat(entered.entering().counter()).isNull();
        assertThat(entered.entering().grants()).isEmpty();
    }

    @Test
    @DisplayName("The return's counters and colour and subtype grants enter with the card")
    void countersAndGrantsEnterWithTheCard() {
        cardIsInPlayer2sGraveyard();
        var effect = new ReturnDelayedGraveyardCardUnderControlEffect(player1Id, CounterType.PLUS_ONE_PLUS_ONE, 1,
                CardColor.BLACK, CardSubtype.ZOMBIE);

        handler.resolve(gd, delayedReturn(effect), effect);

        var entering = enteredCard().entering();
        assertThat(entering.counter()).isEqualTo(CounterType.PLUS_ONE_PLUS_ONE);
        assertThat(entering.counterCount()).isEqualTo(1);
        assertThat(entering.grants()).containsExactly(
                new GrantColorEffect(CardColor.BLACK, Subjects.target()),
                new GrantSubtypeEffect(CardSubtype.ZOMBIE, Subjects.target()));
    }

    @Test
    @DisplayName("Nothing returns once the card has left every graveyard")
    void nothingReturnsWhenTheCardIsGone() {
        var effect = new ReturnDelayedGraveyardCardUnderControlEffect(player1Id, null, 0, null, null);

        handler.resolve(gd, delayedReturn(effect), effect);

        verify(battlefieldEntryBatchSupport, never()).begin(any(), anyList());
    }

    @Test
    @DisplayName("A card that left the graveyard and went back is a new object and doesn't return (CR 400.7)")
    void newGraveyardObjectDoesNotReturn() {
        when(gameQueryService.findCardInGraveyardById(gd, dyingCard.getId())).thenReturn(dyingCard);
        var effect = new ReturnDelayedGraveyardCardUnderControlEffect(player1Id, null, 0, null, null);
        StackEntry entry = delayedReturn(effect);
        entry.setTriggeringCard(dyingCard.getId(), 7);

        handler.resolve(gd, entry, effect);

        verify(battlefieldEntryBatchSupport, never()).begin(any(), anyList());
    }

    @Test
    @DisplayName("A card that can't enter from the graveyard stays there and the log says so")
    void blockedCardStaysInTheGraveyard() {
        when(gameQueryService.findCardInGraveyardById(gd, dyingCard.getId())).thenReturn(dyingCard);
        when(gameQueryService.isCardBlockedFromEnteringFromZone(gd, dyingCard, Zone.GRAVEYARD)).thenReturn(true);
        var effect = new ReturnDelayedGraveyardCardUnderControlEffect(player1Id, null, 0, null, null);

        handler.resolve(gd, delayedReturn(effect), effect);

        verify(battlefieldEntryBatchSupport, never()).begin(any(), anyList());
        verify(gameLogService).append(eq(gd), any(GameLogEntry.class));
    }
}
