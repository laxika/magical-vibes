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
import static org.mockito.Mockito.verifyNoInteractions;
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

    private StackEntry foundInTheLibrary(PutCardsIntoLibraryEffect effect, Card found) {
        StackEntry entry = entry(effect);
        entry.recordStep(StepKind.SEARCH, StepOutcome.ofObjects(List.of(found.getId()), List.of(player2Id),
                List.of(new MovedCard(found.getId(), found.getId(), Zone.LIBRARY, player2Id))));
        when(subjectResolutionService.locatedCards(gd, entry, effect, effect.cards()))
                .thenReturn(List.of(new LocatedCard(found, Zone.LIBRARY, player2Id)));
        return entry;
    }

    @Test
    @DisplayName("A card a search found goes third from the top, the log naming no card")
    void putsAFoundCardThirdFromTheTop() {
        Card found = card("Dispel");
        Card first = card("Forest");
        Card second = card("Island");
        Card third = card("Swamp");
        gd.playerDecks.get(player2Id).addAll(List.of(first, second, third, found));
        var effect = PutCardsIntoLibraryEffect.nthFromTop(Subjects.foundThisWay(), 3);

        handler.resolve(gd, foundInTheLibrary(effect, found), effect);

        assertThat(gd.playerDecks.get(player2Id)).containsExactly(first, second, found, third);
        ArgumentCaptor<GameLogEntry> logged = ArgumentCaptor.forClass(GameLogEntry.class);
        verify(gameLogService).append(eq(gd), logged.capture());
        assertThat(logged.getValue().plainText()).contains("third from the top").doesNotContain("Dispel");
    }

    @Test
    @DisplayName("In a library with too few cards above it, that card goes on the bottom")
    void nthFromTopOfASmallLibraryIsItsBottom() {
        Card found = card("Dispel");
        Card other = card("Forest");
        gd.playerDecks.get(player2Id).addAll(List.of(found, other));
        var effect = PutCardsIntoLibraryEffect.nthFromTop(Subjects.foundThisWay(), 3);

        handler.resolve(gd, foundInTheLibrary(effect, found), effect);

        assertThat(gd.playerDecks.get(player2Id)).containsExactly(other, found);
    }

    @Test
    @DisplayName("When the target player who does the shuffling is an illegal target, no card moves")
    void anIllegalTargetPlayerShufflesNothing() {
        Card target = card("Grizzly Bears");
        gd.playerGraveyards.get(player2Id).add(target);
        var effect = PutCardsIntoLibraryEffect.shuffledIn(Subjects.targetCardsFromTargetPlayersGraveyard(null, 3))
                .alwaysShuffling(Subjects.targetPlayer());
        StackEntry entry = entry(effect);
        when(subjectResolutionService.locatedCards(gd, entry, effect, effect.cards()))
                .thenReturn(List.of(new LocatedCard(target, Zone.GRAVEYARD, player2Id)));
        when(subjectResolutionService.players(gd, entry, effect, effect.alwaysShuffled())).thenReturn(List.of());

        handler.resolve(gd, entry, effect);

        assertThat(gd.playerDecks.get(player2Id)).isEmpty();
        verifyNoInteractions(permanentRemovalService, gameLogService);
    }
}
