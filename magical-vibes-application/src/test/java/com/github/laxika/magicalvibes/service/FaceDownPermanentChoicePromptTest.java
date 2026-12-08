package com.github.laxika.magicalvibes.service;

import com.github.laxika.magicalvibes.cards.a.AinokSurvivalist;
import com.github.laxika.magicalvibes.cards.c.CuombajjWitches;
import com.github.laxika.magicalvibes.cards.e.ExaltedAngel;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.ControlPlayerEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantActivatedAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.FakeConnection;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Permanent, any-target and multi-permanent choice prompts that name a face-down permanent: each names it only to a
 * player who may look at it (CR 708.5), so that player can tell their face-down permanents apart (CR 708.6), and gives
 * everyone else its public label. A player who controls the deciding player is sent what that player may see
 * (CR 724.4). Player 1 controls two face-down permanents of different cards throughout; the abilities that make the
 * prompts are granted to the face-down Exalted Angel, which has none of its own.
 */
@CardUsed({AinokSurvivalist.class, CuombajjWitches.class, ExaltedAngel.class, GrizzlyBears.class})
@DisplayName("Face-down permanents in permanent choice prompts")
class FaceDownPermanentChoicePromptTest extends BaseCardTest {

    private static final String MASKED_PERMANENT = "a face-down permanent";
    private static final String MASKED_SOURCE = "a face-down card";

    private Permanent angel;
    private Permanent survivalist;

    @BeforeEach
    void twoFaceDownPermanents() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        angel = faceDown(player1, new ExaltedAngel());
        survivalist = faceDown(player1, new AinokSurvivalist());
        addCreatureReady(player2, new GrizzlyBears());
        harness.clearMessages();
    }

    @Nested
    @DisplayName("A choice its controller makes for an ability of the face-down permanent")
    class ChosenByItsController {

        @Test
        @DisplayName("A single permanent choice names the face-down source to its controller only")
        void singlePermanentChoiceNamesTheSourceToItsController() {
            activateGranted(ChoosePermanentsEffect.exactly(1, Subjects.allCreatures(), "a creature"));

            assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).playerId())
                    .isEqualTo(player1.getId());
            assertThat(harness.promptText(player1)).isEqualTo("Exalted Angel — choose a creature.");
            assertThat(harness.promptText(player2)).isEqualTo(MASKED_SOURCE + " — choose a creature.");
            assertThat(harness.getConn1().getMessagesContaining("Exalted Angel — choose a creature.")).isNotEmpty();
            assertHiddenFrom(player2, angel.getCard(), survivalist.getCard());
        }

        @Test
        @DisplayName("A multi-permanent choice names the face-down source to its controller only")
        void multiPermanentChoiceNamesTheSourceToItsController() {
            activateGranted(ChoosePermanentsEffect.upTo(2, Subjects.allCreatures(), "up to two creatures"));

            assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class).playerId())
                    .isEqualTo(player1.getId());
            assertThat(harness.promptText(player1)).isEqualTo("Exalted Angel — choose up to two creatures.");
            assertThat(harness.promptText(player2)).isEqualTo(MASKED_SOURCE + " — choose up to two creatures.");
            assertThat(harness.getConn1().getMessagesContaining("Exalted Angel — choose up to two creatures."))
                    .isNotEmpty();
            assertHiddenFrom(player2, angel.getCard(), survivalist.getCard());
        }

        @Test
        @DisplayName("A player who controls the deciding player is sent the face-down source's name")
        void mindControllerOfTheChooserIsSentTheName() {
            controlPlayer(player2, player1);

            activateGranted(ChoosePermanentsEffect.exactly(1, Subjects.allCreatures(), "a creature"));

            assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).playerId())
                    .isEqualTo(player1.getId());
            assertThat(harness.getConn2().getMessagesContaining("Exalted Angel — choose a creature.")).isNotEmpty();
        }
    }

    @Nested
    @DisplayName("A target an opponent chooses for an ability of the face-down permanent")
    class ChosenByAnOpponent {

        @Test
        @DisplayName("The opponent's any-target prompt masks the face-down source, which stays named to its controller")
        void opponentsPromptMasksTheSource() {
            activateGranted(new CuombajjWitches().getActivatedAbilities().getFirst(), player1);

            PendingInteraction.PermanentChoice choice =
                    gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
            assertThat(choice.playerId()).isEqualTo(player2.getId());
            assertThat(choice.validPlayerIds()).isNotEmpty();
            assertThat(harness.promptText(player2)).isEqualTo(MASKED_PERMANENT + " — choose the second target.");
            assertThat(harness.promptText(player1)).isEqualTo("Exalted Angel — choose the second target.");
            assertThat(harness.getConn2().getMessagesContaining(MASKED_PERMANENT + " — choose the second target."))
                    .isNotEmpty();
            assertHiddenFrom(player2, angel.getCard(), survivalist.getCard());
        }

        @Test
        @DisplayName("When the source's controller controls the opponent, the opponent's prompt is sent to them named")
        void controllerWhoControlsTheChoosingOpponentIsSentTheName() {
            controlPlayer(player1, player2);

            activateGranted(new CuombajjWitches().getActivatedAbilities().getFirst(), player1);

            assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).playerId())
                    .isEqualTo(player2.getId());
            assertThat(harness.getConn1().getMessagesContaining("Exalted Angel — choose the second target."))
                    .isNotEmpty();
        }
    }

    private void activateGranted(ChoosePermanentsEffect choose) {
        activateGranted(new ActivatedAbility(true, null, List.of(choose), "{T}: Choose."), null);
        harness.passBothPriorities();
    }

    /** Grants {@code ability} to the face-down Exalted Angel and activates it as player 1. */
    private void activateGranted(ActivatedAbility ability, Player target) {
        harness.inMutationScope(() -> gd.addFloatingEffect(FloatingContinuousEffect.onPermanent("Test grant", null,
                player1.getId(), new GrantActivatedAbilityEffect(ability, Subjects.target()), angel.getId(),
                Duration.UNTIL_END_OF_TURN)));
        harness.activateAbilityOfPermanent(player1, angel, 0, null, target == null ? null : target.getId());
    }

    /** Has {@code controller} control {@code controlled} as Mindslaver does (CR 724.4). */
    private void controlPlayer(Player controller, Player controlled) {
        harness.inMutationScope(() -> gd.putFloatingEffect(FloatingContinuousEffect.onPlayer("Mindslaver", null,
                controller.getId(), new ControlPlayerEffect(controller.getId(), false), controlled.getId(),
                Duration.THROUGH_AFFECTED_PLAYERS_NEXT_TURN)));
        harness.clearMessages();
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
