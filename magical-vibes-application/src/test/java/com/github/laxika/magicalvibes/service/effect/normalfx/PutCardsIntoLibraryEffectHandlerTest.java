package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.model.MovedCard;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService.LocatedCard;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import com.github.laxika.magicalvibes.testutil.TestStackDoor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Unit tests for {@link PutCardsIntoLibraryEffectHandler}: which library cards it moves and what its step records. */
@ExtendWith(MockitoExtension.class)
class PutCardsIntoLibraryEffectHandlerTest {

    @Mock private SubjectResolutionService subjectResolutionService;
    @Mock private GraveyardService graveyardService;
    @Mock private PermanentRemovalService permanentRemovalService;
    @Mock private InteractionHandlerRegistry interactionHandlerRegistry;
    @Mock private GameLogService gameLogService;
    @Mock private GameQueryService gameQueryService;

    private PutCardsIntoLibraryEffectHandler handler;
    private GameData gd;
    private UUID player1Id;
    private UUID player2Id;

    @BeforeEach
    void setUp() {
        player1Id = UUID.randomUUID();
        player2Id = UUID.randomUUID();
        gd = new GameData(UUID.randomUUID(), "test", player1Id, "Player1");
        gd.orderedPlayerIds.add(player1Id);
        gd.orderedPlayerIds.add(player2Id);
        gd.playerIdToName.put(player1Id, "Player1");
        gd.playerIdToName.put(player2Id, "Player2");
        gd.playerDecks.put(player2Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerGraveyards.put(player2Id, Collections.synchronizedList(new ArrayList<>()));
        handler = new PutCardsIntoLibraryEffectHandler(subjectResolutionService, graveyardService,
                permanentRemovalService, interactionHandlerRegistry, gameLogService, gameQueryService);
    }

    private static Card card(String name) {
        Card card = new Card();
        card.setName(name);
        return card;
    }

    private StackEntry entry(PutCardsIntoLibraryEffect effect) {
        return TestStackDoor.triggered(card("Jace, the Mind Sculptor"), player1Id, "Jace, the Mind Sculptor",
                List.of(effect));
    }

    @Test
    @DisplayName("A card looked at in a library goes to its bottom, the log naming no card")
    void movesALookedAtLibraryCardWithoutNamingIt() {
        Card top = card("Dispel");
        Card next = card("Khalni Garden");
        gd.playerDecks.get(player2Id).addAll(List.of(top, next));
        var effect = PutCardsIntoLibraryEffect.onBottom(Subjects.cardsThisWay(StepKind.LOOK));
        StackEntry entry = entry(effect);
        entry.recordStep(StepKind.LOOK, StepOutcome.ofObjects(List.of(top.getId()), List.of(player2Id),
                List.of(new MovedCard(top.getId(), top.getId(), Zone.LIBRARY, player2Id))));
        when(subjectResolutionService.locatedCards(gd, entry, effect, effect.cards()))
                .thenReturn(List.of(new LocatedCard(top, Zone.LIBRARY, player2Id)));

        handler.resolve(gd, entry, effect);

        assertThat(gd.playerDecks.get(player2Id)).containsExactly(next, top);
        ArgumentCaptor<GameLogEntry> logged = ArgumentCaptor.forClass(GameLogEntry.class);
        verify(gameLogService).append(eq(gd), logged.capture());
        assertThat(logged.getValue().plainText()).doesNotContain("Dispel");
    }

    @Test
    @DisplayName("A library card no step revealed or looked at stays where it is")
    void leavesAnUnseenLibraryCard() {
        Card top = card("Dispel");
        Card next = card("Khalni Garden");
        gd.playerDecks.get(player2Id).addAll(List.of(top, next));
        var effect = PutCardsIntoLibraryEffect.onBottom(Subjects.cardsThisWay(StepKind.LOOK));
        StackEntry entry = entry(effect);
        when(subjectResolutionService.locatedCards(gd, entry, effect, effect.cards()))
                .thenReturn(List.of(new LocatedCard(top, Zone.LIBRARY, player2Id)));

        handler.resolve(gd, entry, effect);

        assertThat(gd.playerDecks.get(player2Id)).containsExactly(top, next);
        assertThat(entry.getResolutionResults().outcome(StepKind.PUT_INTO_LIBRARY).objectIds()).isEmpty();
    }

    @Test
    @DisplayName("Records each card put into a library as it is there, for a later step to find")
    void recordsTheCardsInTheirLibrary() {
        Card discarded = card("Grizzly Bears");
        gd.playerGraveyards.get(player2Id).add(discarded);
        var effect = PutCardsIntoLibraryEffect.onTop(Subjects.cardsThisWay(StepKind.DISCARD));
        StackEntry entry = entry(effect);
        when(subjectResolutionService.locatedCards(gd, entry, effect, effect.cards()))
                .thenReturn(List.of(new LocatedCard(discarded, Zone.GRAVEYARD, player2Id)));
        when(gameQueryService.asInGraveyard(eq(gd), any())).thenReturn(List.of());

        handler.resolve(gd, entry, effect);

        assertThat(gd.playerDecks.get(player2Id)).containsExactly(discarded);
        var put = entry.getResolutionResults().outcome(StepKind.PUT_INTO_LIBRARY);
        assertThat(put.objectIds()).containsExactly(discarded.getId());
        assertThat(put.movedCards()).containsExactly(
                new MovedCard(discarded.getId(), discarded.getId(), Zone.LIBRARY, player2Id));
    }
}
