package com.github.laxika.magicalvibes.service;

import com.github.laxika.magicalvibes.cards.a.AinokSurvivalist;
import com.github.laxika.magicalvibes.cards.a.AuguryRaven;
import com.github.laxika.magicalvibes.cards.e.ExaltedAngel;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.ControlPlayerEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.networking.model.GameLogEntryView;
import com.github.laxika.magicalvibes.networking.model.GameLogSegmentView;
import com.github.laxika.magicalvibes.networking.service.CardViewFactory;
import com.github.laxika.magicalvibes.networking.service.GameLogViewFactory;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.FakeConnection;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Who reads a face-down card's name in the log: a line written through {@link GameLogService#append} names a
 * face-down permanent, spell or card in exile only to the players who could look at it as it was written (CR 708.5,
 * 708.6, 406.3), including the player controlling that player (CR 724.4), and keeps that after the card is revealed
 * (CR 708.9).
 */
@CardUsed({AinokSurvivalist.class, AuguryRaven.class, ExaltedAngel.class, GrizzlyBears.class})
@DisplayName("Face-down cards in the log")
class FaceDownLogVisibilityTest extends BaseCardTest {

    private final GameLogService gameLogService = GameTestEngineContext.get().getBean(GameLogService.class);
    private final GameLogViewFactory views = new GameLogViewFactory(new CardViewFactory());
    private final ObjectMapper json = new JacksonConfig().objectMapper();

    @Nested
    @DisplayName("A face-down permanent")
    class FaceDownPermanent {

        @Test
        @DisplayName("Its controller's log names it and sends the card; the opponent's doesn't")
        void namedToItsControllerOnly() {
            Permanent angel = faceDown(player1, new ExaltedAngel());

            GameLogEntry line = append(GameLog.textCardText("Player2 targets ", angel.getCard(), "."));

            assertThat(views.create(line, player1.getId()).segments().get(1).card().name()).isEqualTo("Exalted Angel");
            assertThat(views.create(line, player2.getId()).segments())
                    .noneMatch(segment -> segment.card() != null)
                    .extracting(GameLogSegmentView::text)
                    .containsExactly("Player2 targets ", "a face-down permanent", ".");
            assertThat(line.plainText()).isEqualTo("Player2 targets a face-down permanent.");
        }

        @Test
        @DisplayName("The state messages carry the name to its controller and nothing of it to the opponent")
        void stateMessagesRenderedPerPlayer() {
            Permanent angel = faceDown(player1, new ExaltedAngel());
            harness.clearMessages();

            append(GameLog.textCardText("Player2 targets ", angel.getCard(), "."));

            assertThat(sentLogSegment(harness.getConn1()).get("card").get("name").asString())
                    .isEqualTo("Exalted Angel");
            assertThat(sentLogSegment(harness.getConn2()).get("text").asString())
                    .isEqualTo(Permanent.FACE_DOWN_PERMANENT);
            assertSentNothingOf(harness.getConn2(), angel.getCard());
        }

        @Test
        @DisplayName("A line written while it was face down still hides it after it turns face up")
        void lineKeepsItsVisibilityAfterTurningFaceUp() {
            Permanent angel = faceDown(player1, new ExaltedAngel());
            GameLogEntry line = append(GameLog.isDestroyed(angel.getCard()));

            angel.turnFaceUp();

            assertThat(views.create(line, player2.getId()).segments())
                    .extracting(GameLogSegmentView::text)
                    .containsExactly("A face-down permanent", " is destroyed.");
            assertThat(views.create(line, player1.getId()).segments().getFirst().card()).isNotNull();
        }

        @Test
        @DisplayName("A line written while it was face down still hides it after it leaves the battlefield")
        void lineKeepsItsVisibilityAfterLeaving() {
            Permanent angel = faceDown(player1, new ExaltedAngel());
            GameLogEntry line = append(GameLog.isDestroyed(angel.getCard()));

            gd.playerBattlefields.get(player1.getId()).remove(angel);

            List<GameLogEntryView> reconnectLog = GameTestEngineContext.get().getBean(GameViewProjectionFactory.class)
                    .getJoinGame(gd, player2.getId()).gameLog();
            assertThat(reconnectLog.getLast().segments())
                    .extracting(GameLogSegmentView::text)
                    .containsExactly("A face-down permanent", " is destroyed.");
            assertThat(views.create(line, player2.getId())).isEqualTo(reconnectLog.getLast());
        }

        @Test
        @DisplayName("A line written once it is face up names it to every player")
        void faceUpPermanentIsNamedToEveryone() {
            Permanent bears = addCreatureReady(player1, new GrizzlyBears());

            GameLogEntry line = append(GameLog.isDestroyed(bears.getCard()));

            assertThat(views.create(line, player2.getId()).segments().getFirst().card().name())
                    .isEqualTo("Grizzly Bears");
            assertThat(views.create(line, null).segments().getFirst().card()).isNotNull();
        }

        @Test
        @DisplayName("The player controlling its controller reads its name too")
        void mindControllerReadsTheName() {
            Permanent angel = faceDown(player1, new ExaltedAngel());
            controlPlayer(player2, player1);

            GameLogEntry line = append(GameLog.isDestroyed(angel.getCard()));

            assertThat(views.create(line, player2.getId()).segments().getFirst().card().name())
                    .isEqualTo("Exalted Angel");
            assertThat(line.plainText()).isEqualTo("A face-down permanent is destroyed.");
        }
    }

    @Test
    @DisplayName("A face-down spell is named only to the player who cast it")
    void faceDownSpellIsNamedToItsCaster() {
        Card survivalist = new AinokSurvivalist();
        harness.setHand(player1, List.of(survivalist));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castCreatureWithMorph(player1, 0);
        StackEntry spell = gd.stack.getLast();
        assertThat(spell.isCastFaceDown()).isTrue();

        GameLogEntry line = append(GameLog.textCardText("Player2 responds to ", survivalist, "."));

        assertThat(views.create(line, player1.getId()).segments().get(1).card().name())
                .isEqualTo("Ainok Survivalist");
        assertThat(views.create(line, player2.getId()).segments().get(1))
                .isEqualTo(GameLogSegmentView.text(StackEntry.FACE_DOWN_SPELL));
    }

    @Test
    @DisplayName("A card exiled face down is named only to the players allowed to look at it")
    void faceDownExiledCardIsNamedToItsViewers() {
        Card raven = new AuguryRaven();
        harness.setHand(player1, List.of(raven));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.foretell(player1, 0);

        GameLogEntry line = append(GameLog.cardThen(raven, " is in exile."));

        assertThat(views.create(line, player1.getId()).segments().getFirst().card().name())
                .isEqualTo("Augury Raven");
        assertThat(views.create(line, player2.getId()).segments())
                .extracting(GameLogSegmentView::text)
                .containsExactly("A face-down card", " is in exile.");
        assertThat(gd.gameLog.stream().map(GameLogEntry::plainText)).noneMatch(text -> text.contains("Augury Raven"));
    }

    @Test
    @DisplayName("A revealing line names the face-down card to every player")
    void revealingLineNamesItToEveryone() {
        Permanent angel = faceDown(player1, new ExaltedAngel());

        GameLogEntry line = appendRevealing(GameLog.isDestroyed(angel.getCard()));

        assertThat(views.create(line, player2.getId()).segments().getFirst().card().name())
                .isEqualTo("Exalted Angel");
    }

    private GameLogEntry append(GameLogEntry entry) {
        harness.inMutationScope(() -> gameLogService.append(gd, entry));
        return gd.gameLog.getLast();
    }

    private GameLogEntry appendRevealing(GameLogEntry entry) {
        harness.inMutationScope(() -> gameLogService.appendRevealing(gd, entry));
        return gd.gameLog.getLast();
    }

    private Permanent faceDown(Player player, Card card) {
        Permanent permanent = addCreatureReady(player, card);
        permanent.setFaceDown(2, 2, Set.of(CardType.CREATURE));
        return permanent;
    }

    /** The card segment of the "Player2 targets ..." line in the last state message {@code connection} was sent. */
    private JsonNode sentLogSegment(FakeConnection connection) {
        List<String> states = connection.getMessagesContaining("Player2 targets ");
        assertThat(states).isNotEmpty();
        JsonNode entries = json.readTree(states.getLast()).get("newLogEntries");
        return entries.get(entries.size() - 1).get("segments").get(1);
    }

    /** Nothing {@code connection} was sent names {@code card} or carries its id. */
    private void assertSentNothingOf(FakeConnection connection, Card card) {
        assertThat(connection.getSentMessages()).isNotEmpty()
                .noneMatch(message -> message.contains(card.getName()))
                .noneMatch(message -> message.contains(card.getId().toString()));
    }

    /** {@code controller} controls {@code controlled} (CR 724.1). */
    private void controlPlayer(Player controller, Player controlled) {
        harness.inMutationScope(() -> gd.putFloatingEffect(FloatingContinuousEffect.onPlayer("Mindslaver", null,
                controller.getId(), new ControlPlayerEffect(controller.getId(), false), controlled.getId(),
                Duration.THROUGH_AFFECTED_PLAYERS_NEXT_TURN)));
        assertThat(gd.mindControllerPlayerId()).isEqualTo(controller.getId());
    }
}
