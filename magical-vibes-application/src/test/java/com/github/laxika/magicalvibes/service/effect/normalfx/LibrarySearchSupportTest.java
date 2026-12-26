package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.SearchLimits;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.EnumSet;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

/** What a search with given {@link SearchLimits} can still find. */
@ExtendWith(MockitoExtension.class)
class LibrarySearchSupportTest {

    @Mock
    private GameLogService gameLogService;
    @Mock
    private InteractionHandlerRegistry interactionHandlerRegistry;
    @Mock
    private GameQueryService gameQueryService;

    private final UUID ownerId = UUID.randomUUID();
    private final Card one = card("One", "{G}");
    private final Card two = card("Two", "{1}{G}");
    private final Card three = card("Three", "{2}{G}");
    private LibrarySearchSupport support;
    private GameData gd;

    @BeforeEach
    void setUp() {
        support = new LibrarySearchSupport(gameLogService, interactionHandlerRegistry, gameQueryService);
        gd = new GameData(UUID.randomUUID(), "test", ownerId, "Player");
    }

    private static Card card(String name, String manaCost) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.CREATURE);
        card.setManaCost(manaCost);
        return card;
    }

    private List<Card> stillFindable(SearchLimits limits, Card... found) {
        return support.stillFindable(gd, limits, List.of(one, two, three), List.of(found), ownerId);
    }

    @Test
    @DisplayName("Without limits every card not found yet can be found, in library order")
    void withoutLimits() {
        assertThat(stillFindable(SearchLimits.NONE)).containsExactly(one, two, three);
        assertThat(stillFindable(SearchLimits.NONE, two)).containsExactly(one, three);
    }

    @Test
    @DisplayName("A mana value bound is a maximum, or the exact mana value")
    void manaValueBound() {
        assertThat(stillFindable(new SearchLimits(null, 2, false, null, SearchLimits.Together.ANYTHING)))
                .containsExactly(one, two);
        assertThat(stillFindable(new SearchLimits(null, 2, true, null, SearchLimits.Together.ANYTHING)))
                .containsExactly(two);
    }

    @Test
    @DisplayName("A total mana value leaves what the cards found before don't use up")
    void totalManaValue() {
        SearchLimits total = new SearchLimits(null, null, false, 4, SearchLimits.Together.ANYTHING);

        assertThat(stillFindable(total)).containsExactly(one, two, three);
        assertThat(stillFindable(total, two)).containsExactly(one);
        assertThat(stillFindable(total, one, three)).isEmpty();
    }

    @Test
    @DisplayName("Cards with different names: none that shares its name with one found before")
    void differentNames() {
        Card anotherOne = card("One", "{4}");
        SearchLimits names = SearchLimits.NONE.together(SearchLimits.Together.DIFFERENT_NAMES);

        assertThat(support.stillFindable(gd, names, List.of(anotherOne, two), List.of(one), ownerId))
                .containsExactly(two);
    }

    @Test
    @DisplayName("Cards that share a land type: only those with a type of the card found before")
    void sharedLandType() {
        when(gameQueryService.landTypesOf(one)).thenReturn(EnumSet.of(CardSubtype.FOREST));
        when(gameQueryService.landTypesOf(two)).thenReturn(EnumSet.of(CardSubtype.PLAINS));
        when(gameQueryService.landTypesOf(three)).thenReturn(EnumSet.of(
                CardSubtype.PLAINS, CardSubtype.FOREST));
        SearchLimits shared = SearchLimits.NONE.together(SearchLimits.Together.SHARED_LAND_TYPE);

        assertThat(stillFindable(shared, one)).containsExactly(three);
    }
}
