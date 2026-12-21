package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.text.GameText;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("GameLog")
class GameLogTest {

    @Nested
    @DisplayName("Appending GameText to a line")
    class AppendingGameText {

        private final UUID controller = UUID.randomUUID();
        private final Card angel = card("Exalted Angel");

        @Test
        @DisplayName("A reference to a named card becomes a card segment that keeps who may look at it")
        void namedReferenceBecomesACardSegment() {
            GameText.ObjectRef ref = new GameText.ObjectRef(angel, "a face-down permanent", Set.of(controller));

            GameLogEntry line = GameLog.builder().text("Alice chooses \"")
                    .text(GameText.builder().text("Exile ").ref(ref).build()).text("\".").build();

            assertThat(line.segments()).contains(new GameLogSegment.CardSegment(ref));
            assertThat(line.renderFor(controller)).isEqualTo("Alice chooses \"Exile Exalted Angel\".");
            assertThat(line.plainText()).isEqualTo("Alice chooses \"Exile a face-down permanent\".");
        }

        @Test
        @DisplayName("A reference appended on its own becomes a card segment, as inside a text")
        void referenceAppendedOnItsOwn() {
            GameText.ObjectRef ref = new GameText.ObjectRef(angel, "a face-down permanent", Set.of(controller));

            GameLogEntry line = GameLog.builder().ref(ref).text(" phases out.").build();

            assertThat(line).isEqualTo(GameLog.builder().text(GameText.of(ref)).text(" phases out.").build());
            assertThat(line.renderFor(controller)).isEqualTo("Exalted Angel phases out.");
            assertThat(line.plainText()).isEqualTo("A face-down permanent phases out.");
        }

        @Test
        @DisplayName("A reference read as something other than its card's name is logged by its public label")
        void describedReferenceIsLoggedByItsPublicLabel() {
            GameText.ObjectRef description = new GameText.ObjectRef(angel, "Exalted Angel's ability",
                    "an ability of a face-down card", Set.of(controller));

            GameLogEntry line = GameLog.builder().text(GameText.of(description)).build();

            assertThat(line.segments()).containsExactly(new GameLogSegment.Text("an ability of a face-down card"));
        }
    }

    @Nested
    @DisplayName("Appending a list of cards")
    class AppendingCards {

        @Test
        @DisplayName("Each card becomes a card segment, separated by commas")
        void cardsAreSeparatedByCommas() {
            GameLogEntry line = GameLog.builder().text("Returns ")
                    .cards(java.util.List.of(card("Shock"), card("Opt"), card("Duress"))).text(".").build();

            assertThat(line.plainText()).isEqualTo("Returns Shock, Opt, Duress.");
        }

        @Test
        @DisplayName("No cards append nothing")
        void noCardsAppendNothing() {
            GameLogEntry line = GameLog.builder().text("Returns").cards(java.util.List.of()).build();

            assertThat(line.plainText()).isEqualTo("Returns");
        }
    }

    private static Card card(String name) {
        Card card = new Card();
        card.setName(name);
        return card;
    }
}
