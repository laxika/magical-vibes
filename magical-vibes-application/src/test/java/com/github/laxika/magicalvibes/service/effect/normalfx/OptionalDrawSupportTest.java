package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.effect.DiscardEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.service.DrawService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OptionalDrawSupportTest {

    @Mock
    private DrawService drawService;
    @Mock
    private AmountEvaluationService amountEvaluationService;
    @Mock
    private GameQueryService gameQueryService;
    @InjectMocks
    private OptionalDrawSupport support;

    private final UUID playerId = UUID.randomUUID();
    private GameData gameData;
    private StackEntry entry;

    @BeforeEach
    void setUp() {
        gameData = new GameData(UUID.randomUUID(), "test", playerId, "Alice");
        Card card = new Card();
        card.setName("Test");
        entry = new StackEntry(StackEntryType.ACTIVATED_ABILITY, card, playerId, "Test", new ArrayList<>());
        lenient().when(amountEvaluationService.evaluate(eq(gameData), any(), any())).thenReturn(2);
    }

    @Test
    @DisplayName("A player allowed one more draw can't choose to draw two cards")
    void everyCardMustBeDrawable() {
        when(drawService.isDrawPrevented(gameData, playerId, 1)).thenReturn(true);

        assertThat(support.cannotChooseToDraw(gameData, entry, new DrawCardEffect(2), playerId)).isTrue();
    }

    @Test
    @DisplayName("An impossible draw is recognized at the start of a sequence")
    void leadingDrawOfASequenceCounts() {
        when(drawService.isDrawPrevented(gameData, playerId, 1)).thenReturn(true);
        var loot = SequenceEffect.of(new DrawCardEffect(2), new DiscardEffect(1, Subjects.you()));

        assertThat(support.offersImpossibleDraw(gameData, entry, loot, playerId)).isTrue();
    }

    @Test
    @DisplayName("A draw anywhere in one offered action counts")
    void drawOfOneActionCounts() {
        when(drawService.isDrawPrevented(gameData, playerId, 1)).thenReturn(true);
        var refill = SequenceEffect.oneAction(new DiscardEffect(1, Subjects.you()), new DrawCardEffect(2));

        assertThat(support.offersImpossibleDraw(gameData, entry, refill, playerId)).isTrue();
        assertThat(support.offersImpossibleDraw(gameData, entry,
                SequenceEffect.of(refill, new DrawCardEffect(2)), playerId)).isTrue();
    }

    @Test
    @DisplayName("Drawing no cards is possible for a player who can't draw")
    void drawingNothingIsPossible() {
        when(amountEvaluationService.evaluate(eq(gameData), any(), any())).thenReturn(0);

        assertThat(support.cannotChooseToDraw(gameData, entry, new DrawCardEffect(0), playerId)).isFalse();
    }

    @Test
    @DisplayName("An action that starts with something else is not judged by a later draw")
    void laterDrawDoesNotCount() {
        var rummage = SequenceEffect.of(new DiscardEffect(1, Subjects.you()), new DrawCardEffect(2));

        assertThat(support.offersImpossibleDraw(gameData, entry, rummage, playerId)).isFalse();
    }

    @Test
    @DisplayName("\"Up to three cards\" can be chosen only as far as the player could draw them")
    void upToStopsAtTheLastDrawableCard() {
        when(drawService.isDrawPrevented(gameData, playerId, 0)).thenReturn(false);
        when(drawService.isDrawPrevented(gameData, playerId, 1)).thenReturn(true);

        assertThat(support.mostChoosable(gameData, playerId, 3)).isEqualTo(1);
    }

    @Test
    @DisplayName("A player nothing stops from drawing can choose the whole \"up to three cards\"")
    void upToIsWholeWithoutARestriction() {
        assertThat(support.mostChoosable(gameData, playerId, 3)).isEqualTo(3);
    }
}
