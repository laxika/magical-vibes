package com.github.laxika.magicalvibes.networking.service;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.model.GameLogSegment;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.networking.model.GameLogEntryView;
import com.github.laxika.magicalvibes.networking.model.GameLogSegmentView;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * {@link GameLogViewFactory} renders each log line for its reader: a card segment is sent as the card only to a player
 * who could look at it when the line was written (CR 708.5, 406.3), and as its public label to everybody else.
 */
@DisplayName("GameLogViewFactory")
class GameLogViewFactoryTest {

    private final GameLogViewFactory factory = new GameLogViewFactory(new CardViewFactory());
    private final UUID controllerId = UUID.randomUUID();
    private final UUID opponentId = UUID.randomUUID();

    @Nested
    @DisplayName("A card every player may look at")
    class VisibleCard {

        @Test
        @DisplayName("Is sent as the card to every player and to a viewer who is no player")
        void sentAsCardToEveryone() {
            Card bears = card("Grizzly Bears");
            GameLogEntry line = GameLog.isDestroyed(bears);

            for (UUID viewerId : new UUID[]{controllerId, opponentId, null}) {
                GameLogSegmentView segment = factory.create(line, viewerId, (shown, view) -> view).segments().getFirst();
                assertThat(segment.type()).isEqualTo("card");
                assertThat(segment.card().id()).isEqualTo(bears.getId());
            }
        }

        @Test
        @DisplayName("Is described, not sent as a card, when it has no name")
        void namelessCardIsDescribed() {
            Card nameless = card(null);
            GameLogEntry line = GameLog.textCardText("It copies ", nameless, ".");

            assertThat(factory.create(line, controllerId, (shown, view) -> view).segments())
                    .containsExactly(GameLogSegmentView.text("It copies "),
                            GameLogSegmentView.text(Permanent.NAMELESS_PERMANENT), GameLogSegmentView.text("."));
        }
    }

    @Nested
    @DisplayName("A hidden card")
    class HiddenCard {

        @Test
        @DisplayName("Is sent as the card to a player who may look at it")
        void sentAsCardToALooker() {
            Card angel = card("Exalted Angel");
            GameLogEntry line = hidden("Player2 targets ", angel, ".");

            GameLogSegmentView segment = factory.create(line, controllerId, (shown, view) -> view).segments().get(1);

            assertThat(segment.type()).isEqualTo("card");
            assertThat(segment.card().name()).isEqualTo("Exalted Angel");
        }

        @Test
        @DisplayName("Is only its public label to another player and to a viewer who is no player")
        void publicLabelToOthers() {
            Card angel = card("Exalted Angel");
            GameLogEntry line = hidden("Player2 targets ", angel, ".");

            for (UUID viewerId : new UUID[]{opponentId, null}) {
                assertThat(factory.create(line, viewerId, (shown, view) -> view).segments()).containsExactly(
                        GameLogSegmentView.text("Player2 targets "),
                        GameLogSegmentView.text(Permanent.FACE_DOWN_PERMANENT),
                        GameLogSegmentView.text("."));
            }
        }

        @Test
        @DisplayName("Its public label is capitalized at the start of the line")
        void capitalizedAtLineStart() {
            GameLogEntry line = new GameLogEntry(List.of(segment(card("Exalted Angel")),
                    new GameLogSegment.Text(" is destroyed.")));

            assertThat(factory.create(line, opponentId, (shown, view) -> view).segments().getFirst())
                    .isEqualTo(GameLogSegmentView.text("A face-down permanent"));
            assertThat(line.plainText()).isEqualTo("A face-down permanent is destroyed.");
        }

        @Test
        @DisplayName("Its public label is capitalized after a sentence ends, not in the middle of one")
        void capitalizedAfterSentenceEnd() {
            GameLogEntry afterSentence = hidden("Bears dies. ", card("Exalted Angel"), " survives.");
            GameLogEntry midSentence = hidden("Shock targets ", card("Exalted Angel"), ".");

            assertThat(factory.create(afterSentence, opponentId, (shown, view) -> view).segments().get(1).text())
                    .isEqualTo("A face-down permanent");
            assertThat(factory.create(midSentence, opponentId, (shown, view) -> view).segments().get(1).text())
                    .isEqualTo("a face-down permanent");
        }
    }

    @Test
    @DisplayName("Every line of a log is rendered for the one viewer, in order")
    void createAllRendersEachLineForTheViewer() {
        Card angel = card("Exalted Angel");
        List<GameLogEntry> log = List.of(GameLogEntry.text("Turn 1."), hidden("Player2 targets ", angel, "."));

        List<GameLogEntryView> opponentLog = factory.createAll(log, opponentId, (card, view) -> view);
        List<GameLogEntryView> controllerLog = factory.createAll(log, controllerId, (card, view) -> view);

        assertThat(opponentLog).containsExactly(factory.create(log.get(0), opponentId, (shown, view) -> view),
                factory.create(log.get(1), opponentId, (shown, view) -> view));
        assertThat(opponentLog.get(1).segments()).noneMatch(segment -> segment.card() != null);
        assertThat(controllerLog.get(1).segments().get(1).card().name()).isEqualTo("Exalted Angel");
    }

    @Test
    @DisplayName("A line's plain text is its public form")
    void plainTextIsPublic() {
        GameLogEntry line = hidden("Player2 targets ", card("Exalted Angel"), ".");

        assertThat(line.plainText()).isEqualTo("Player2 targets a face-down permanent.");
        assertThat(line.renderFor(controllerId)).isEqualTo("Player2 targets Exalted Angel.");
    }

    /** "{prefix}{card}{suffix}", with {@code card} a face-down permanent only the controller may look at. */
    private GameLogEntry hidden(String prefix, Card card, String suffix) {
        return new GameLogEntry(List.of(new GameLogSegment.Text(prefix), segment(card),
                new GameLogSegment.Text(suffix)));
    }

    private GameLogSegment.CardSegment segment(Card card) {
        return new GameLogSegment.CardSegment(
                new GameText.ObjectRef(card, Permanent.FACE_DOWN_PERMANENT, Set.of(controllerId)));
    }

    private static Card card(String name) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.CREATURE);
        return card;
    }
}
