package com.github.laxika.magicalvibes.service.effect;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GraveyardChoiceDestination;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.effect.DredgeEffect;
import com.github.laxika.magicalvibes.model.replacement.DrawEvent;
import com.github.laxika.magicalvibes.service.DrawService;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import com.github.laxika.magicalvibes.service.input.InputCompletionService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.ObjectProvider;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DredgeSupportTest {

    private final GameQueryService gameQueryService = mock(GameQueryService.class);
    private final GraveyardService graveyardService = mock(GraveyardService.class);
    private final PermanentRemovalService permanentRemovalService = mock(PermanentRemovalService.class);
    private final DrawService drawService = mock(DrawService.class);
    private final InteractionHandlerRegistry interactionHandlerRegistry = mock(InteractionHandlerRegistry.class);
    private final DredgeSupport dredgeSupport = new DredgeSupport(graveyardService, gameQueryService,
            providing(permanentRemovalService), mock(GameLogService.class),
            providing(mock(InputCompletionService.class)), providing(drawService),
            providing(interactionHandlerRegistry));

    private final Player player = new Player(UUID.randomUUID(), "Alice");
    private final DrawEvent draw = DrawEvent.of(player.getId(), Set.of());
    private GameData gameData;
    private Card thug;
    private Card troll;

    @BeforeEach
    void setUp() {
        gameData = new GameData(UUID.randomUUID(), "test", player.getId(), "Alice");
        gameData.playerIdToName.put(player.getId(), "Alice");
        thug = dredger("Thug", 1);
        troll = dredger("Troll", 3);
        gameData.playerGraveyards.put(player.getId(), new ArrayList<>(List.of(new Card(), thug, troll)));
        libraryOf(3);
    }

    @SuppressWarnings("unchecked")
    private static <T> ObjectProvider<T> providing(T bean) {
        ObjectProvider<T> provider = mock(ObjectProvider.class);
        when(provider.getObject()).thenReturn(bean);
        return provider;
    }

    private Card dredger(String name, int count) {
        Card card = new Card();
        card.setName(name);
        when(gameQueryService.getEffectiveGraveyardStaticEffects(gameData, card))
                .thenReturn(List.of(new DredgeEffect(count)));
        return card;
    }

    private void libraryOf(int cards) {
        List<Card> library = new ArrayList<>();
        for (int i = 0; i < cards; i++) {
            library.add(new Card());
        }
        gameData.playerDecks.put(player.getId(), library);
    }

    @Test
    @DisplayName("Only a card whose dredge number the library can cover, and that hasn't been declined, can dredge")
    void dredgeCardsAreThoseThatCanStillApply() {
        assertThat(dredgeSupport.dredgeCards(gameData, draw)).containsExactly(thug, troll);
        assertThat(dredgeSupport.dredgeCards(gameData, draw.declining(DredgeSupport.key(thug)))).containsExactly(troll);

        libraryOf(2);

        assertThat(dredgeSupport.dredgeCards(gameData, draw)).containsExactly(thug);
    }

    @Test
    @DisplayName("The offer is an optional graveyard choice among the cards that can dredge, for that draw")
    void offerIsAGraveyardChoice() {
        dredgeSupport.offer(gameData, draw);

        ArgumentCaptor<PendingInteraction> asked = ArgumentCaptor.forClass(PendingInteraction.class);
        verify(interactionHandlerRegistry).begin(eq(gameData), asked.capture());
        assertThat(asked.getValue()).isInstanceOfSatisfying(PendingInteraction.GraveyardChoice.class, choice -> {
            assertThat(choice.destination()).isEqualTo(GraveyardChoiceDestination.DREDGE);
            assertThat(choice.validIndices()).containsExactly(1, 2);
            assertThat(choice.mandatory()).isFalse();
            assertThat(choice.draw()).isEqualTo(draw);
        });
    }

    @Test
    @DisplayName("Declining goes on with the same draw, no card's dredge applying to it any more")
    void decliningDeclinesEveryDredge() {
        dredgeSupport.handleChoice(gameData, player, draw, -1);

        ArgumentCaptor<DrawEvent> continued = ArgumentCaptor.forClass(DrawEvent.class);
        verify(drawService).draw(eq(gameData), continued.capture());
        assertThat(continued.getValue().appliedKeys()).isEmpty();
        assertThat(continued.getValue().declinedKeys())
                .containsExactlyInAnyOrder(DredgeSupport.key(thug), DredgeSupport.key(troll));
    }

    @Test
    @DisplayName("Picking a card mills its dredge number and returns it to the hand")
    void pickingDredges() {
        dredgeSupport.handleChoice(gameData, player, draw, 2);

        verify(graveyardService).resolveMillPlayer(gameData, player.getId(), 3);
        verify(permanentRemovalService).addCardToHandFromGraveyard(gameData, player.getId(), player.getId(), troll);
    }
}
