package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.service.effect.ConditionEvaluationService;
import com.github.laxika.magicalvibes.service.cast.ActiveStaticEffectStubs;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.LibrarySearchParams;
import com.github.laxika.magicalvibes.model.MovedCard;
import com.github.laxika.magicalvibes.model.SearchLimits;
import com.github.laxika.magicalvibes.model.SearchPart;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.HasAllCardNamesEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.mock;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.lenient;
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
        ActiveStaticEffectStubs.stub(gameQueryService, mock(ConditionEvaluationService.class));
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
        return support.stillFindable(gd, limits, List.of(one, two, three), List.of(found), ownerId, true);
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
        assertThat(stillFindable(new SearchLimits(null, 2, false, null, SearchLimits.Together.ANYTHING, false)))
                .containsExactly(one, two);
        assertThat(stillFindable(new SearchLimits(null, 2, true, null, SearchLimits.Together.ANYTHING, false)))
                .containsExactly(two);
    }

    @Test
    @DisplayName("A total mana value leaves what the cards found before don't use up")
    void totalManaValue() {
        SearchLimits total = new SearchLimits(null, null, false, 4, SearchLimits.Together.ANYTHING, false);

        assertThat(stillFindable(total)).containsExactly(one, two, three);
        assertThat(stillFindable(total, two)).containsExactly(one);
        assertThat(stillFindable(total, one, three)).isEmpty();
    }

    @Test
    @DisplayName("Cards with different names: none that shares its name with one found before")
    void differentNames() {
        Card anotherOne = card("One", "{4}");
        SearchLimits names = SearchLimits.NONE.together(SearchLimits.Together.DIFFERENT_NAMES);

        assertThat(support.stillFindable(gd, names, List.of(anotherOne, two), List.of(one), ownerId, true))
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

    @Test
    @DisplayName("A card that can't enter the battlefield from the zone it is in isn't found by a search that puts it there")
    void barredCardIsNotFoundForTheBattlefield() {
        gd.playerDecks.put(ownerId, new ArrayList<>(List.of(one, two)));
        gd.playerGraveyards.put(ownerId, new ArrayList<>(List.of(three)));
        lenient().when(gameQueryService.isCardBlockedFromEnteringFromZone(gd, one, Zone.LIBRARY)).thenReturn(true);
        lenient().when(gameQueryService.isCardBlockedFromEnteringFromZone(gd, three, Zone.GRAVEYARD)).thenReturn(true);

        assertThat(stillFindable(SearchLimits.NONE.entering(true))).containsExactly(two);
        assertThat(stillFindable(SearchLimits.NONE)).containsExactly(one, two, three);
    }

    @Test
    @DisplayName("The next part offers its cards less those already found; a part left with none is passed over")
    void nextPartSkipsFoundCards() {
        gd.playerDecks.put(ownerId, new ArrayList<>(List.of(one, two, three)));

        LibrarySearchParams next = support.atNextPart(gd, params(List.of(one), part(false, one), part(false, one, two)));

        assertThat(next.cards()).containsExactly(two);
        assertThat(next.laterParts()).isEmpty();
        assertThat(next.canFailToFind()).isTrue();
        assertThat(support.atNextPart(gd, params(List.of(one, two), part(false, one, two))).cards()).isEmpty();
    }

    @Test
    @DisplayName("The only match in the graveyard is found unasked; among several, or with one in the library, one must be chosen")
    void graveyardMatchHasToBeFound() {
        gd.playerDecks.put(ownerId, new ArrayList<>(List.of(one)));
        gd.playerGraveyards.put(ownerId, new ArrayList<>(List.of(two, three)));

        LibrarySearchParams unasked = support.atNextPart(gd, params(List.of(), part(false, two)));
        assertThat(unasked.cards()).isEmpty();
        assertThat(unasked.found()).containsExactly(two);

        LibrarySearchParams several = support.atNextPart(gd, params(List.of(), part(false, two, three)));
        assertThat(several.cards()).containsExactly(two, three);
        assertThat(several.canFailToFind()).isFalse();

        assertThat(support.atNextPart(gd, params(List.of(), part(false, one, two))).canFailToFind()).isFalse();
        assertThat(support.atNextPart(gd, params(List.of(), part(false, one))).canFailToFind()).isTrue();
    }

    @Test
    @DisplayName("A part that may leave the public cards offers its only match in the graveyard")
    void optionalGraveyardMatchIsOffered() {
        gd.playerGraveyards.put(ownerId, new ArrayList<>(List.of(two)));
        SearchPart optional = new SearchPart(SearchLimits.NONE, List.of(two), 1, "Search for a card", true, true, false);

        LibrarySearchParams next = support.atNextPart(gd, params(List.of(), optional));

        assertThat(next.cards()).containsExactly(two);
        assertThat(next.canFailToFind()).isTrue();
    }

    @Test
    @DisplayName("A card with every card name is found in place of any card in the searcher's own library only")
    void everyNameStandsInOnlyInTheOwnLibrary() {
        Card everyName = card("Every Name", "{9}");
        everyName.addStaticEffect(new HasAllCardNamesEffect());
        SearchLimits cheap = new SearchLimits(null, 2, false, null, SearchLimits.Together.ANYTHING, false);
        gd.playerDecks.put(ownerId, new ArrayList<>(List.of(everyName)));

        assertThat(support.stillFindable(gd, cheap, List.of(everyName), List.of(), ownerId, true))
                .containsExactly(everyName);
        assertThat(support.stillFindable(gd, cheap, List.of(everyName), List.of(), ownerId, false)).isEmpty();

        gd.playerDecks.put(ownerId, new ArrayList<>());
        gd.playerGraveyards.put(ownerId, new ArrayList<>(List.of(everyName)));
        assertThat(support.stillFindable(gd, cheap, List.of(everyName), List.of(), ownerId, true)).isEmpty();
    }

    @Test
    @DisplayName("What was found in both zones is recorded with the zone each card is in")
    void recordsTheZoneOfEachFoundCard() {
        gd.playerDecks.put(ownerId, new ArrayList<>(List.of(one)));
        gd.playerGraveyards.put(ownerId, new ArrayList<>(List.of(two)));
        StackEntry entry = new StackEntry(StackEntryType.SORCERY_SPELL, three, ownerId, "Source", List.of());

        support.recordFound(gd, entry, params(List.of(one, two)));

        assertThat(entry.getResolutionResults().outcome(StepKind.SEARCH).movedCards()).containsExactly(
                new MovedCard(one.getId(), one.getId(), Zone.LIBRARY, ownerId),
                new MovedCard(two.getId(), two.getId(), Zone.GRAVEYARD, ownerId));
    }

    private LibrarySearchParams params(List<Card> found, SearchPart... parts) {
        return LibrarySearchParams.builder(ownerId, List.of()).found(found).laterParts(List.of(parts)).build();
    }

    private static SearchPart part(boolean onlyAfterFullPart, Card... cards) {
        return new SearchPart(SearchLimits.NONE, List.of(cards), 1, "Search your library for a card", true,
                false, onlyAfterFullPart);
    }
}
