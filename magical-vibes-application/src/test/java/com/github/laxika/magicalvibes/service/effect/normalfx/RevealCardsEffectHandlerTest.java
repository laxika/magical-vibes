package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.RevealCardsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService.LocatedCard;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/** {@link RevealCardsEffectHandler}: who reveals what, and what the step records. */
@ExtendWith(MockitoExtension.class)
class RevealCardsEffectHandlerTest {

    @Mock private SubjectResolutionService subjectResolutionService;
    @Mock private GameLogService gameLogService;

    private RevealCardsEffectHandler handler;
    private GameData gd;
    private UUID player1Id;
    private UUID player2Id;
    private StackEntry entry;
    private Card forest;
    private Card island;

    @BeforeEach
    void setUp() {
        handler = new RevealCardsEffectHandler(subjectResolutionService, gameLogService);
        player1Id = UUID.randomUUID();
        player2Id = UUID.randomUUID();
        gd = new GameData(UUID.randomUUID(), "test", player1Id, "Player1");
        gd.playerIdToName.put(player1Id, "Player1");
        gd.playerIdToName.put(player2Id, "Player2");
        entry = new StackEntry(StackEntryType.SORCERY_SPELL, new Card(), player1Id, "Source", List.of());
        forest = named("Forest");
        island = named("Island");
    }

    @Test
    @DisplayName("Each owner reveals theirs in a log line of their own, and the cards are recorded where they are")
    void eachOwnerRevealsTheirs() {
        var effect = new RevealCardsEffect(Subjects.foundThisWay());
        when(subjectResolutionService.locatedCards(gd, entry, effect, effect.cards())).thenReturn(List.of(
                new LocatedCard(forest, Zone.LIBRARY, player2Id), new LocatedCard(island, Zone.LIBRARY, player1Id)));

        handler.resolve(gd, entry, effect);

        verify(gameLogService).append(eq(gd), argThat((GameLogEntry line) ->
                line.plainText().equals("Player2 reveals Forest.")));
        verify(gameLogService).append(eq(gd), argThat((GameLogEntry line) ->
                line.plainText().equals("Player1 reveals Island.")));
        var outcome = entry.getResolutionResults().outcome(StepKind.REVEAL);
        assertThat(outcome.objectIds()).containsExactly(forest.getId(), island.getId());
        assertThat(outcome.playerIds()).containsExactly(player2Id, player1Id);
    }

    @Test
    @DisplayName("A named player reveals another player's cards")
    void aNamedPlayerReveals() {
        var effect = new RevealCardsEffect(Subjects.foundThisWay(), Subjects.you());
        when(subjectResolutionService.player(gd, entry, effect, Subjects.you())).thenReturn(player1Id);
        when(subjectResolutionService.locatedCards(gd, entry, effect, effect.cards())).thenReturn(List.of(
                new LocatedCard(forest, Zone.LIBRARY, player2Id), new LocatedCard(island, Zone.LIBRARY, player2Id)));

        handler.resolve(gd, entry, effect);

        verify(gameLogService).append(eq(gd), argThat((GameLogEntry line) ->
                line.plainText().equals("Player1 reveals Forest, Island.")));
        assertThat(entry.getResolutionResults().outcome(StepKind.REVEAL).playerIds()).containsExactly(player1Id);
    }

    @Test
    @DisplayName("With no card to reveal nothing is logged and an earlier reveal is over")
    void nothingToReveal() {
        var effect = new RevealCardsEffect(Subjects.foundThisWay());
        entry.recordStep(StepKind.REVEAL, StepOutcome.ofObjects(List.of(UUID.randomUUID()), List.of(player1Id)));
        when(subjectResolutionService.locatedCards(gd, entry, effect, effect.cards())).thenReturn(List.of());

        handler.resolve(gd, entry, effect);

        verifyNoInteractions(gameLogService);
        assertThat(entry.getResolutionResults().outcome(StepKind.REVEAL).happened()).isFalse();
    }

    private static Card named(String name) {
        Card card = new Card();
        card.setName(name);
        return card;
    }
}
