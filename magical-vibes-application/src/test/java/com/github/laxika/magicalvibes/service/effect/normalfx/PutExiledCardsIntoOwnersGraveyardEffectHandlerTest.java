package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.PutExiledCardsIntoOwnersGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService.LocatedCard;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PutExiledCardsIntoOwnersGraveyardEffectHandlerTest {

    @Mock private SubjectResolutionService subjectResolutionService;
    @Mock private GraveyardService graveyardService;
    @Mock private GameLogService gameLogService;

    private PutExiledCardsIntoOwnersGraveyardEffectHandler handler;
    private GameData gd;
    private UUID ownerId;
    private StackEntry entry;
    private final PutExiledCardsIntoOwnersGraveyardEffect effect =
            new PutExiledCardsIntoOwnersGraveyardEffect(Subjects.cardsThisWay(StepKind.CHOOSE));

    @BeforeEach
    void setUp() {
        handler = new PutExiledCardsIntoOwnersGraveyardEffectHandler(
                subjectResolutionService, graveyardService, gameLogService);
        ownerId = UUID.randomUUID();
        gd = new GameData(UUID.randomUUID(), "test", ownerId, "Player1");
        gd.playerIdToName.put(ownerId, "Player1");
        entry = new StackEntry(StackEntryType.SORCERY_SPELL, new Card(), ownerId, "Source", List.of(effect));
    }

    @Test
    @DisplayName("Puts a card named in a hand into its owner's graveyard from the hand and records it")
    void putsAHandCardIntoTheGraveyard() {
        Card card = new Card();
        gd.playerHands.put(ownerId, new ArrayList<>(List.of(card)));
        when(subjectResolutionService.locatedCards(gd, entry, effect, effect.cards()))
                .thenReturn(List.of(new LocatedCard(card, Zone.HAND, ownerId)));
        when(graveyardService.addCardToGraveyard(gd, ownerId, card, Zone.HAND)).thenReturn(true);

        handler.resolve(gd, entry, effect);

        assertThat(gd.playerHands.get(ownerId)).isEmpty();
        verify(graveyardService).addCardToGraveyard(gd, ownerId, card, Zone.HAND);
        assertThat(entry.getResolutionResults().outcome(StepKind.PUT_INTO_GRAVEYARD).objectIds())
                .containsExactly(card.getId());
    }

    @Test
    @DisplayName("Leaves a card it no longer finds in that hand where it is")
    void cardMissingFromTheHandIsNotMoved() {
        Card card = new Card();
        gd.playerHands.put(ownerId, new ArrayList<>());
        when(subjectResolutionService.locatedCards(gd, entry, effect, effect.cards()))
                .thenReturn(List.of(new LocatedCard(card, Zone.HAND, ownerId)));

        handler.resolve(gd, entry, effect);

        verify(graveyardService, never()).addCardToGraveyard(eq(gd), any(), any(), any(Zone.class));
        assertThat(entry.getResolutionResults().outcome(StepKind.PUT_INTO_GRAVEYARD).objectIds()).isEmpty();
    }

    @Test
    @DisplayName("Doesn't move a card named in a graveyard")
    void graveyardCardIsNotMoved() {
        Card card = new Card();
        when(subjectResolutionService.locatedCards(gd, entry, effect, effect.cards()))
                .thenReturn(List.of(new LocatedCard(card, Zone.GRAVEYARD, ownerId)));

        handler.resolve(gd, entry, effect);

        verify(graveyardService, never()).addCardToGraveyard(eq(gd), any(), any(), any(Zone.class));
    }

    @Test
    @DisplayName("Cards named in one library go to the graveyard together, and only those that got there are recorded")
    void libraryCardsAreOneEvent() {
        Card first = new Card();
        Card replaced = new Card();
        gd.playerDecks.put(ownerId, new ArrayList<>(List.of(first, replaced)));
        when(subjectResolutionService.locatedCards(gd, entry, effect, effect.cards())).thenReturn(List.of(
                new LocatedCard(first, Zone.LIBRARY, ownerId), new LocatedCard(replaced, Zone.LIBRARY, ownerId)));
        when(graveyardService.addCardsFromLibraryToGraveyard(gd, ownerId, List.of(first, replaced)))
                .thenReturn(List.of(first));

        handler.resolve(gd, entry, effect);

        verify(graveyardService).addCardsFromLibraryToGraveyard(gd, ownerId, List.of(first, replaced));
        verify(graveyardService, never()).addCardToGraveyard(eq(gd), any(), any(), any(Zone.class));
        assertThat(entry.getResolutionResults().outcome(StepKind.PUT_INTO_GRAVEYARD).objectIds())
                .containsExactly(first.getId());
    }
}
