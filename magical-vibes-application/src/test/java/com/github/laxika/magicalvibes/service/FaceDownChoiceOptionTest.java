package com.github.laxika.magicalvibes.service;

import com.github.laxika.magicalvibes.cards.a.AinokSurvivalist;
import com.github.laxika.magicalvibes.cards.b.BirdsOfParadise;
import com.github.laxika.magicalvibes.cards.e.ExaltedAngel;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.k.KayaGhostAssassin;
import com.github.laxika.magicalvibes.cards.s.SilentArbiter;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.ControlPlayerEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.FakeConnection;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * List choices whose options name face-down permanents: each option names one only to a player who may look at it
 * (CR 708.5), so that player can tell their face-down permanents apart (CR 708.6), and is masked and numbered apart for
 * everyone else. An answer is the label its sender was shown and picks the option by its key. Player 1 controls two
 * face-down permanents of different cards throughout.
 */
@CardUsed({AinokSurvivalist.class, BirdsOfParadise.class, ExaltedAngel.class, GrizzlyBears.class,
        KayaGhostAssassin.class, SilentArbiter.class})
@DisplayName("Face-down permanents in list choice options")
class FaceDownChoiceOptionTest extends BaseCardTest {

    private static final String MASKED = "a face-down permanent";

    private Permanent angel;
    private Permanent survivalist;

    @BeforeEach
    void twoFaceDownPermanents() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        angel = faceDown(player1, new ExaltedAngel());
        survivalist = faceDown(player1, new AinokSurvivalist());
        harness.clearMessages();
    }

    @Nested
    @DisplayName("A death replacement choice whose options name face-down sources")
    class DeathReplacement {

        @Test
        @DisplayName("Names each source to its controller, and masks and numbers them for the other player")
        void namesSourcesToTheControllerAndMasksThemForOthers() {
            Permanent bears = addCreatureReady(player1, new GrizzlyBears());
            askDeathReplacement(player1, bears, angel, survivalist);

            assertThat(harness.optionLabels(player1))
                    .containsExactly("Exile it with Exalted Angel", "Exile it with Ainok Survivalist");
            assertThat(harness.optionLabels(player2))
                    .containsExactly("Exile it with " + MASKED + " (1)", "Exile it with " + MASKED + " (2)");
            assertThat(harness.promptText(player1))
                    .isEqualTo("Choose which replacement effect applies to Grizzly Bears dying.");
            assertThat(harness.getConn1().getMessagesContaining("Exile it with Ainok Survivalist")).isNotEmpty();
            assertHiddenFrom(player2, angel.getCard(), survivalist.getCard());
        }

        @Test
        @DisplayName("The controller's answer by name picks the permanent it names")
        void controllersAnswerByNamePicksThatPermanent() {
            Permanent bears = addCreatureReady(player1, new GrizzlyBears());
            askDeathReplacement(player1, bears, angel, survivalist);

            harness.handleListChoice(player1, "Exile it with Ainok Survivalist");

            assertThat(gd.chosenDeathReplacementsForRerun.get(bears.getId()).sourcePermanentId())
                    .isEqualTo(survivalist.getId());
        }

        @Test
        @DisplayName("Another player's answer by the numbered label they were shown picks that permanent")
        void otherPlayersNumberedAnswerPicksThatPermanent() {
            Permanent bears = addCreatureReady(player2, new GrizzlyBears());
            askDeathReplacement(player2, bears, angel, survivalist);

            assertThat(harness.getConn2().getMessagesContaining("Exile it with " + MASKED + " (2)")).isNotEmpty();
            harness.handleListChoice(player2, "Exile it with " + MASKED + " (2)");

            assertThat(gd.chosenDeathReplacementsForRerun.get(bears.getId()).sourcePermanentId())
                    .isEqualTo(survivalist.getId());
            assertHiddenFrom(player2, angel.getCard(), survivalist.getCard());
        }

        @Test
        @DisplayName("A name the answering player wasn't shown is rejected")
        void otherPlayerCannotAnswerByAHiddenName() {
            Permanent bears = addCreatureReady(player2, new GrizzlyBears());
            askDeathReplacement(player2, bears, angel, survivalist);

            assertThatThrownBy(() -> harness.handleListChoice(player2, "Exile it with Ainok Survivalist"))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThat(gd.chosenDeathReplacementsForRerun).doesNotContainKey(bears.getId());
        }

        @Test
        @DisplayName("The log line of the choice names the source only to its controller")
        void logLineNamesTheSourceOnlyToItsController() {
            Permanent bears = addCreatureReady(player1, new GrizzlyBears());
            askDeathReplacement(player1, bears, angel, survivalist);

            harness.handleListChoice(player1, "Exile it with Ainok Survivalist");

            GameLogEntry line = gd.gameLog.stream()
                    .filter(entry -> entry.plainText().contains("as the replacement effect")).findFirst().orElseThrow();
            assertThat(line.renderFor(player1.getId())).contains("chooses \"Exile it with Ainok Survivalist\"");
            assertThat(line.plainText()).contains("chooses \"Exile it with " + MASKED + "\"");
            assertHiddenFrom(player2, angel.getCard(), survivalist.getCard());
        }

        @Test
        @DisplayName("A mind controller is sent the names they may look at and answers by them")
        void mindControllerAnswersByTheNamesTheyWereShown() {
            Permanent arbiter = faceDown(player2, new SilentArbiter());
            Permanent bears = addCreatureReady(player1, new GrizzlyBears());
            harness.inMutationScope(() -> gd.putFloatingEffect(FloatingContinuousEffect.onPlayer("Mindslaver", null,
                    player2.getId(), new ControlPlayerEffect(player2.getId(), false), player1.getId(),
                    Duration.THROUGH_AFFECTED_PLAYERS_NEXT_TURN)));
            harness.clearMessages();
            askDeathReplacement(player1, bears, arbiter, angel);

            assertThat(harness.getConn2().getMessagesContaining("Exile it with Silent Arbiter")).isNotEmpty();
            assertThat(harness.optionLabels(player1)).contains("Exile it with " + MASKED);

            harness.handleListChoice(player2, "Exile it with Silent Arbiter");

            assertThat(gd.chosenDeathReplacementsForRerun.get(bears.getId()).sourcePermanentId())
                    .isEqualTo(arbiter.getId());
        }
    }

    @Nested
    @DisplayName("A mode choice whose modes name a face-down permanent")
    class FlickerModes {

        @Test
        @DisplayName("Kaya's modes name its controller's face-down target to them, and the log line stays public")
        void kayaModesNameTheFaceDownTargetToItsController() {
            Permanent kaya = harness.addToBattlefieldAndReturn(player1, new KayaGhostAssassin());
            kaya.setCounterCount(CounterType.LOYALTY, 3);
            kaya.setSummoningSick(false);
            harness.clearMessages();

            harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(kaya), 0, null,
                    angel.getId());
            harness.passBothPriorities();

            assertThat(harness.optionLabels(player1))
                    .containsExactly("Exile Kaya, Ghost Assassin", "Exile Exalted Angel");
            assertThat(harness.optionLabels(player2)).containsExactly("Exile Kaya, Ghost Assassin", "Exile " + MASKED);
            assertHiddenFrom(player2, angel.getCard(), survivalist.getCard());

            harness.handleListChoice(player1, "Exile Exalted Angel");

            assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(angel).contains(kaya);
            GameLogEntry line = gd.gameLog.stream()
                    .filter(entry -> entry.plainText().contains("chooses \"Exile")).findFirst().orElseThrow();
            assertThat(line.renderFor(player1.getId())).contains("chooses \"Exile Exalted Angel\" for ");
            assertThat(line.plainText()).contains("chooses \"Exile " + MASKED + "\" for ")
                    .doesNotContain("Exalted Angel");
        }
    }

    @Nested
    @DisplayName("A choice that names no object")
    class PlainText {

        @Test
        @DisplayName("A color choice is shown and answered by its plain text")
        void colorChoiceIsAnsweredByItsText() {
            addCreatureReady(player1, new BirdsOfParadise());

            harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).size() - 1, null, null);

            assertThat(harness.optionLabels(player1)).containsExactly("WHITE", "BLUE", "BLACK", "RED", "GREEN");
            harness.handleListChoice(player1, "GREEN");

            assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(1);
        }
    }

    /**
     * Asks {@code chooser} which "exile it with ..." replacement applies to {@code dying}, one option per source in
     * {@code sources}, each naming its source as the engine builds such an option.
     */
    private void askDeathReplacement(Player chooser, Permanent dying, Permanent... sources) {
        List<ChoiceContext.DeathExileReplacement> options = new ArrayList<>();
        for (Permanent source : sources) {
            options.add(new ChoiceContext.DeathExileReplacement(
                    GameText.builder().text("Exile it with ").ref(FaceDownVisibility.ref(gd, source)).build(),
                    ChoiceContext.DeathExileReplacement.Kind.TRACKED, null, source.getCard(), null, source.getId())
                    .withKey(String.valueOf(options.size())));
        }
        InteractionHandlerRegistry registry = GameTestEngineContext.get().getBean(InteractionHandlerRegistry.class);
        harness.inMutationScope(() -> registry.begin(gd, new PendingInteraction.ColorChoice(chooser.getId(),
                dying.getId(), null, new ChoiceContext.DeathExileReplacementChoice(dying.getId(), options, false),
                options.stream().map(ChoiceContext.DeathExileReplacement::option).toList(),
                GameText.builder().text("Choose which replacement effect applies to ")
                        .ref(FaceDownVisibility.ref(gd, dying)).text(" dying.").build())));
        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).playerId())
                .isEqualTo(chooser.getId());
    }

    private Permanent faceDown(Player player, Card card) {
        Permanent permanent = addCreatureReady(player, card);
        permanent.setFaceDown(2, 2, Set.of(CardType.CREATURE));
        return permanent;
    }

    private FakeConnection connectionOf(Player player) {
        return player == player1 ? harness.getConn1() : harness.getConn2();
    }

    /** Nothing {@code viewer} is sent, and nothing in the log, names any of {@code cards}. */
    private void assertHiddenFrom(Player viewer, Card... cards) {
        harness.publishState();
        List<String> log = gd.gameLog.stream().map(GameLogEntry::plainText).toList();
        for (Card card : cards) {
            assertThat(log).noneMatch(line -> line.contains(card.getName()));
            assertThat(connectionOf(viewer).getSentMessages()).isNotEmpty()
                    .noneMatch(message -> message.contains(card.getName()));
        }
    }
}
