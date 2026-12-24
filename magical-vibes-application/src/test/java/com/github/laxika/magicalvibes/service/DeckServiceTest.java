package com.github.laxika.magicalvibes.service;

import com.github.laxika.magicalvibes.cards.CardPrinting;
import org.junit.jupiter.api.DisplayName;
import com.github.laxika.magicalvibes.cards.CardCatalog;
import com.github.laxika.magicalvibes.entity.Deck;
import com.github.laxika.magicalvibes.model.*;
import com.github.laxika.magicalvibes.networking.message.SaveDeckRequest;
import com.github.laxika.magicalvibes.repository.DeckRepository;
import com.github.laxika.magicalvibes.webservice.DeckService;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;
import java.util.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class DeckServiceTest {
    private final DeckRepository repository = mock(DeckRepository.class);
    private final DeckValidationService validator = mock(DeckValidationService.class);
    private final CardCatalog catalog = mock(CardCatalog.class);
    private final DeckService service = new DeckService(repository, new ObjectMapper(), catalog, validator);

    @Test void savesInvalidDraftAndEditsSameOwnedDeck() {
        UUID user = UUID.randomUUID();
        var invalid = new DeckValidation(List.of("Select one commander"), null);
        when(validator.validate(any(), any())).thenReturn(invalid);
        when(repository.save(any())).thenAnswer(invocation -> {
            Deck saved = invocation.getArgument(0);
            when(repository.findById(saved.getId())).thenReturn(Optional.of(saved));
            return saved;
        });
        var saved = service.saveDeck(user, new SaveDeckRequest("Draft", List.of(), null, DeckFormat.COMMANDER, List.of(), List.of()));
        assertThat(saved.deck().validation().valid()).isFalse();
        var loaded = service.load(user, saved.deck().id());
        assertThat(loaded.name()).isEqualTo("Draft");
        assertThat(loaded.format()).isEqualTo(DeckFormat.COMMANDER);
        var edited = service.saveDeck(user, new SaveDeckRequest("Renamed", List.of(), loaded.id(), DeckFormat.MODERN, List.of(), List.of()));
        assertThat(edited.deck().id()).isEqualTo(saved.deck().id());
        assertThat(service.load(user, loaded.id()).name()).isEqualTo("Renamed");
    }

    @Test void cannotLoadOrOverwriteAnotherUsersDeck() {
        Deck deck = new Deck(UUID.randomUUID(), "Private", "[]");
        when(repository.findById(deck.getId())).thenReturn(Optional.of(deck));
        UUID outsider = UUID.randomUUID();
        String id = "custom-" + deck.getId();
        when(validator.validate(any(), any())).thenReturn(new DeckValidation(List.of(), null));
        assertThatThrownBy(() -> service.load(outsider, id)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.saveDeck(outsider, new SaveDeckRequest("Overwrite", List.of(), id, DeckFormat.CASUAL, List.of(), List.of())))
                .isInstanceOf(IllegalArgumentException.class);
        verify(repository, never()).save(any());
    }

    @Test void legacyDeckDefaultsToCasualWithoutSideboardOrCommander() {
        Deck deck = new Deck(UUID.randomUUID(), "Old deck", "[]"); deck.setSideboardJson(null);
        when(repository.findById(deck.getId())).thenReturn(Optional.of(deck));
        var loaded = service.load(deck.getUserId(), "custom-" + deck.getId());
        assertThat(loaded.format()).isEqualTo(DeckFormat.CASUAL);
        assertThat(loaded.sideboard()).isEmpty();
        assertThat(loaded.commanders()).isEmpty();
        var legacyRequest = new ObjectMapper().readValue("{\"name\":\"Old request\",\"entries\":[]}", SaveDeckRequest.class);
        assertThat(legacyRequest.format()).isEqualTo(DeckFormat.CASUAL);
    }

    private static final String FIRST = "{\"setCode\":\"M10\",\"collectorNumber\":\"1\",\"count\":1}";
    private static final String SECOND = "{\"setCode\":\"M10\",\"collectorNumber\":\"2\",\"count\":1}";
    private static SaveDeckRequest.DeckEntryInfo entry(String collectorNumber, int count) {
        return new SaveDeckRequest.DeckEntryInfo("M10", collectorNumber, count);
    }
    private void stubPrintings() {
        when(validator.validate(any(), any())).thenReturn(new DeckValidation(List.of(), null));
        when(catalog.findByCollectorNumber(any(), any())).thenAnswer(invocation -> {
            String number = invocation.getArgument(1);
            return new CardPrinting("M10", number, "Card", "Card", false, () -> {
                Card card = new Card(); card.setName("Card " + number); return card;
            });
        });
    }

    @Test
    @DisplayName("Both commanders of a deck are saved, loaded and resolved for the game")
    void savesAndLoadsTwoCommanders() {
        stubPrintings();
        List<Deck> stored = new ArrayList<>();
        when(repository.save(any())).thenAnswer(invocation -> { stored.add(invocation.getArgument(0)); return stored.getFirst(); });
        UUID user = UUID.randomUUID();
        var commanders = List.of(entry("1", 1), entry("2", 1));
        String id = service.saveDeck(user, new SaveDeckRequest("Partners", List.of(entry("3", 98)), null,
                DeckFormat.COMMANDER, List.of(), commanders)).deck().id();
        when(repository.findById(stored.getFirst().getId())).thenReturn(Optional.of(stored.getFirst()));

        assertThat(service.load(user, id).commanders()).isEqualTo(commanders);
        DeckDefinition definition = service.buildDefinition(id);
        assertThat(definition.commanders()).extracting(Card::getName).containsExactly("Card 1", "Card 2");
        assertThat(definition.mainDeck()).hasSize(98);
    }

    @Test
    @DisplayName("A deck stored with its one commander as a bare object still loads")
    void loadsOneCommanderStoredAsAnObject() {
        stubPrintings();
        Deck deck = new Deck(UUID.randomUUID(), "Old deck", "[]"); deck.setFormat(DeckFormat.COMMANDER);
        deck.setCommanderJson(FIRST);
        when(repository.findById(deck.getId())).thenReturn(Optional.of(deck));
        assertThat(service.load(deck.getUserId(), "custom-" + deck.getId()).commanders()).containsExactly(entry("1", 1));
        assertThat(service.buildDefinition("custom-" + deck.getId()).commanders()).extracting(Card::getName).containsExactly("Card 1");
    }

    @Test
    @DisplayName("A request names its commanders in a list, or one commander as older clients do")
    void readsBothRequestFormats() {
        ObjectMapper mapper = new ObjectMapper();
        assertThat(mapper.readValue("{\"name\":\"New\",\"commanders\":[" + FIRST + "," + SECOND + "]}", SaveDeckRequest.class)
                .commanders()).containsExactly(entry("1", 1), entry("2", 1));
        assertThat(mapper.readValue("{\"name\":\"Old\",\"commander\":" + FIRST + "}", SaveDeckRequest.class)
                .commanders()).containsExactly(entry("1", 1));
        assertThat(mapper.readValue("{\"name\":\"Old\",\"commander\":null}", SaveDeckRequest.class).commanders()).isEmpty();
        String written = mapper.writeValueAsString(new SaveDeckRequest("New", List.of(), null, DeckFormat.COMMANDER, List.of(),
                List.of(entry("1", 1))));
        assertThat(written).contains("\"commanders\":[").doesNotContain("\"commander\":");
    }

    @Test
    @DisplayName("A commander entry of more than one copy is refused")
    void refusesSeveralCopiesInOneCommanderEntry() {
        assertThatThrownBy(() -> service.validate(new SaveDeckRequest("Two", List.of(), null, DeckFormat.COMMANDER, List.of(),
                List.of(entry("1", 2))))).isInstanceOf(IllegalArgumentException.class);
    }

    private static final String CHOOSES_COLOR = "If Chooser is your commander, choose a color before the game begins. "
            + "Chooser is the chosen color.";

    @Test
    @DisplayName("The color chosen for a commander is saved, loaded and resolved with the deck, only for a card that asks for one")
    void savesTheColorChosenForACommander() {
        stubPrintings();
        when(catalog.findByCollectorNumber(any(), eq("1"))).thenReturn(new CardPrinting("M10", "1", "Chooser", "Card", false, () -> {
            Card card = new Card(); card.setName("Chooser"); card.setCardText(CHOOSES_COLOR); return card;
        }));
        List<Deck> stored = new ArrayList<>();
        when(repository.save(any())).thenAnswer(invocation -> { stored.add(invocation.getArgument(0)); return stored.getFirst(); });
        UUID user = UUID.randomUUID();
        var commanders = List.of(new SaveDeckRequest.DeckEntryInfo("M10", "1", 1, CardColor.RED),
                new SaveDeckRequest.DeckEntryInfo("M10", "2", 1, CardColor.BLUE));
        String id = service.saveDeck(user, new SaveDeckRequest("Chooser", List.of(entry("1", 1)), null,
                DeckFormat.COMMANDER, List.of(), commanders)).deck().id();
        when(repository.findById(stored.getFirst().getId())).thenReturn(Optional.of(stored.getFirst()));

        assertThat(service.load(user, id).commanders()).isEqualTo(commanders);
        DeckDefinition definition = service.buildDefinition(id);
        assertThat(definition.commanderColors()).containsOnly(Map.entry(definition.commanders().getFirst().getId(), CardColor.RED));
    }

    @Test
    @DisplayName("An entry without a chosen color is read, and written without the field")
    void entryWithoutAChosenColorKeepsTheOldFormat() {
        ObjectMapper mapper = new ObjectMapper();
        assertThat(mapper.readValue(FIRST, SaveDeckRequest.DeckEntryInfo.class)).isEqualTo(entry("1", 1));
        assertThat(mapper.writeValueAsString(entry("1", 1))).doesNotContain("chosenColor");
        assertThat(mapper.readValue(FIRST.replace("}", ",\"chosenColor\":\"GREEN\"}"), SaveDeckRequest.DeckEntryInfo.class).chosenColor())
                .isEqualTo(CardColor.GREEN);
    }
}
