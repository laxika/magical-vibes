package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.LibrarySearchParams;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.ReverseMiracleCast;
import com.github.laxika.magicalvibes.model.effect.MayCastForReverseMiracleCostEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class ReverseMiracleSupportTest {

    @Mock
    private GameLogService gameLogService;
    @Mock
    private InteractionHandlerRegistry interactionHandlerRegistry;
    @InjectMocks
    private ReverseMiracleSupport support;

    private final Player player = new Player(UUID.randomUUID(), "Alice");
    private final Card other = new Card();
    private final Card bottom = new Card();
    private GameData gd;
    private PendingInteraction.LibrarySearch search;

    @BeforeEach
    void setUp() {
        gd = new GameData(UUID.randomUUID(), "test", player.getId(), player.getUsername());
        gd.playerDecks.put(player.getId(), new ArrayList<>(List.of(other, bottom)));
        bottom.setName("Bottom");
        search = new PendingInteraction.LibrarySearch(
                LibrarySearchParams.builder(player.getId(), List.of(other)).build(), GameText.plain("Search."), true);
    }

    @Test
    @DisplayName("The offer to cast the bottom card keeps the search it interrupts, which a decline then makes")
    void declinedOfferMakesItsSearch() {
        bottom.addCastingOption(new ReverseMiracleCast("{B}"));

        assertThat(support.offerBeforeSearch(gd, player.getId(), search, "Alice searches.")).isTrue();
        verifyNoInteractions(interactionHandlerRegistry);
        var offer = (MayCastForReverseMiracleCostEffect) gd.pendingMayAbilities.getFirst().effects().getFirst();
        support.handleChoice(gd, player, false, bottom, offer.search());

        verify(interactionHandlerRegistry).begin(gd, search);
    }

    @Test
    @DisplayName("Nothing is offered when the bottom card has no reverse miracle")
    void noOfferWithoutReverseMiracle() {
        assertThat(support.offerBeforeSearch(gd, player.getId(), search, "Alice searches.")).isFalse();

        assertThat(gd.pendingMayAbilities).isEmpty();
    }
}
