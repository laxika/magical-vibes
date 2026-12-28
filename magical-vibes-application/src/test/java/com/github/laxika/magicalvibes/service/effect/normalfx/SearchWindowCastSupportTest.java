package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CastSource;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.model.IfNotCast;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.SpellFace;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.effect.EffectHandlerTestFixtures;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService.LocatedCard;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import com.github.laxika.magicalvibes.service.spell.CastSessionService;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import org.springframework.context.annotation.Lazy;

@ExtendWith(MockitoExtension.class)
@DisplayName("SearchWindowCastSupport")
class SearchWindowCastSupportTest {

    @Mock private InteractionHandlerRegistry interactionHandlerRegistry;
    @Mock private GameLogService gameLogService;
    @Mock private CastSessionService castSessionService;

    private SearchWindowCastSupport support;
    private GameData gd;
    private UUID player1Id;
    private UUID player2Id;
    private StackEntry entry;
    private final Card bolt = EffectHandlerTestFixtures.createInstantCard("Bolt");
    private final Card uncastable = EffectHandlerTestFixtures.createInstantCard("Uncastable");

    @BeforeEach
    void setUp() {
        support = new SearchWindowCastSupport(interactionHandlerRegistry, gameLogService);
        // Field-injected (@Lazy) in production.
        ReflectionTestUtils.setField(support, "castSessionService", castSessionService);
        var game = EffectHandlerTestFixtures.newTwoPlayerGameData(true);
        gd = game.gameData();
        player1Id = game.player1Id();
        player2Id = gd.orderedPlayerIds.stream().filter(id -> !id.equals(player1Id)).findFirst().orElseThrow();
        entry = EffectHandlerTestFixtures.createEntry(EffectHandlerTestFixtures.createCard("Source"), player1Id,
                List.of());
        entry.setResolvingEffectIndex(0);
    }

    private SearchWindowCastSupport.Offer offer(Card card, Zone zone, UUID ownerId) {
        return new SearchWindowCastSupport.Offer(new LocatedCard(card, zone, ownerId), Set.of(SpellFace.CARD));
    }

    private void offerBolt(Zone zone) {
        support.offer(gd, entry, player1Id, List.of(offer(bolt, zone, player2Id)), List.of(bolt, uncastable),
                "Cast?", 0);
    }

    @Test
    @DisplayName("The window offers the castable cards, shows the others too and may be declined")
    void asksForOneOfTheOffers() {
        offerBolt(Zone.LIBRARY);

        ArgumentCaptor<PendingInteraction> asked = ArgumentCaptor.forClass(PendingInteraction.class);
        verify(interactionHandlerRegistry).begin(eq(gd), asked.capture());
        var search = (PendingInteraction.LibrarySearch) asked.getValue();
        assertThat(search.params().cards()).containsExactly(bolt);
        assertThat(search.params().destination()).isEqualTo(LibrarySearchDestination.CHOOSE_FOR_STEP);
        assertThat(search.params().canFailToFind()).isTrue();
        verifyNoInteractions(castSessionService);
    }

    @Test
    @DisplayName("Nothing is asked when no card can be cast")
    void asksNothingWithoutAnOffer() {
        support.offer(gd, entry, player1Id, List.of(), List.of(uncastable), "Cast?", 0);

        verifyNoInteractions(interactionHandlerRegistry, castSessionService);
    }

    @Test
    @DisplayName("Choosing no card casts nothing and is logged")
    void decliningCastsNothing() {
        offerBolt(Zone.LIBRARY);
        answer(List.of());

        offerBolt(Zone.LIBRARY);

        verifyNoInteractions(castSessionService);
        verify(gameLogService).append(eq(gd), argThat((GameLogEntry line) -> line.plainText()
                .contains("declines to cast a spell.")));
    }

    @Test
    @DisplayName("The chosen card is cast from the library it is in, where it stays if it isn't cast")
    void castsFromTheLibrary() {
        offerBolt(Zone.LIBRARY);
        answer(List.of(bolt.getId()));

        offerBolt(Zone.LIBRARY);

        verify(castSessionService).castFromLibrary(eq(gd), any(Player.class), eq(player2Id), eq(bolt.getId()),
                argThat(cast -> followedBy(cast, IfNotCast.STAYS_IN_LIBRARY)), eq(true));
    }

    @Test
    @DisplayName("The chosen card is cast from exile, where it stays if it isn't cast")
    void castsFromExile() {
        offerBolt(Zone.EXILE);
        answer(List.of(bolt.getId()));

        offerBolt(Zone.EXILE);

        verify(castSessionService).castDuringResolution(eq(gd), any(Player.class), eq(bolt.getId()),
                argThat(cast -> followedBy(cast, IfNotCast.STAYS_EXILED)), eq(true));
    }

    private void answer(List<UUID> chosen) {
        entry.setProgress(entry.cardPicks(0).answered(chosen));
    }

    private boolean followedBy(CastSource.ResolutionCast cast, IfNotCast destination) {
        return "{0}".equals(cast.replacementManaCost()) && cast.faces().equals(Set.of(SpellFace.CARD))
                && cast.followUp().notCastDestination() == destination
                && player2Id.equals(cast.followUp().notCastZoneOwnerId());
    }
}
