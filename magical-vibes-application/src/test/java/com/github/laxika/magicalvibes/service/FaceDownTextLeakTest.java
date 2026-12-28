package com.github.laxika.magicalvibes.service;

import com.github.laxika.magicalvibes.cards.a.AinokSurvivalist;
import com.github.laxika.magicalvibes.cards.e.ExaltedAngel;
import com.github.laxika.magicalvibes.cards.g.GiantGrowth;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.AdjustEachCounterKindOnTargetEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantActivatedAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

/**
 * Player 1 controls two face-down permanents of different cards, Exalted Angel and Ainok Survivalist. Whatever text
 * player 1 is shown names each of them, so they can tell them apart (CR 708.5, 708.6), while nothing player 2 is sent,
 * and no log line as every player reads it, names either.
 *
 * <p>Each prompt family is opened once per face-down permanent here where its own test names only one of them. The
 * replacement-order labels ({@code FaceDownControllerPromptTest}, {@code FaceDownReplacementOrderTest}), the list
 * options that name a face-down object ({@code FaceDownChoiceOptionTest}) and the remaining prompts
 * ({@code FaceDownRemainingPromptTest}) already name both permanents of this fixture in their own tests.
 */
@CardUsed({AinokSurvivalist.class, ExaltedAngel.class, GiantGrowth.class, GrizzlyBears.class})
@DisplayName("Text naming two face-down permanents of one player")
class FaceDownTextLeakTest extends BaseCardTest {

    private static final String ANGEL = "Exalted Angel";
    private static final String SURVIVALIST = "Ainok Survivalist";
    private static final String MASKED = "a face-down permanent";

    private Permanent angel;
    private Permanent survivalist;

    @BeforeEach
    void twoFaceDownPermanents() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        angel = faceDown(player1, new ExaltedAngel());
        survivalist = faceDown(player1, new AinokSurvivalist());
        addCreatureReady(player2, new GrizzlyBears());
        harness.clearMessages();
    }

    @Nested
    @DisplayName("May-questions")
    class MayQuestions {

        @Test
        @DisplayName("A question about each face-down source names it to its controller only")
        void eachQuestionNamesItsSourceToItsController() {
            harness.inMutationScope(() -> {
                for (Permanent source : List.of(angel, survivalist)) {
                    gd.queueMayAbilityForPlayer(FaceDownVisibility.ref(gd, source), player1.getId(),
                            new MayEffect(new DrawCardEffect(), "Draw a card?"), GameText.plain("Draw a card?"), null, source.getId(),
                            player1.getId(), null);
                }
                harness.getPlayerInputService().processNextMayAbility(gd);
            });

            assertThat(harness.promptText(player1)).isEqualTo(ANGEL + " - Draw a card?");
            assertThat(harness.promptText(player2)).isEqualTo(MASKED + " - Draw a card?");

            harness.handleMayAbilityChosen(player1, false);

            assertThat(harness.promptText(player1)).isEqualTo(SURVIVALIST + " - Draw a card?");
            assertThat(harness.getConn1().getMessagesContaining(ANGEL + " - Draw a card?")).isNotEmpty();
            assertThat(harness.getConn1().getMessagesContaining(SURVIVALIST + " - Draw a card?")).isNotEmpty();
            assertHiddenFrom(player2, angel.getCard(), survivalist.getCard());
        }
    }

    @Nested
    @DisplayName("List choices and the log line of the answer")
    class ListChoices {

        @Test
        @DisplayName("A counter choice names its face-down source, and its log line both permanents, to their controller only")
        void counterChoiceAndLogNameBothToTheirController() {
            survivalist.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
            grantActivated(angel, new AdjustEachCounterKindOnTargetEffect());
            harness.activateAbilityOfPermanent(player1, angel, 0, null, survivalist.getId());
            harness.passBothPriorities();

            assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).playerId())
                    .isEqualTo(player1.getId());
            assertThat(harness.promptText(player1)).startsWith(ANGEL + " — Add or remove a ");
            assertThat(harness.promptText(player2)).startsWith("a face-down card — Add or remove a ");

            harness.handleListChoice(player1, "REMOVE");

            GameLogEntry line = gd.gameLog.stream().filter(entry -> entry.plainText().contains(" counter from "))
                    .reduce((first, second) -> second).orElseThrow();
            assertThat(line.renderFor(player1.getId())).startsWith(ANGEL + " removes a ").endsWith(SURVIVALIST + ".");
            assertThat(line.renderFor(player2.getId())).doesNotContain(ANGEL, SURVIVALIST);
            assertThat(survivalist.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
            assertHiddenFrom(player2, angel.getCard(), survivalist.getCard());
        }
    }

    @Nested
    @DisplayName("Permanent choices")
    class PermanentChoices {

        @Test
        @DisplayName("A choice for an ability of each face-down permanent names it to its controller only")
        void eachChoiceNamesItsSourceToItsController() {
            for (Permanent source : List.of(angel, survivalist)) {
                String name = source == angel ? ANGEL : SURVIVALIST;
                grantActivated(source, ChoosePermanentsEffect.exactly(1, Subjects.allCreatures(), "a creature"));
                harness.activateAbilityOfPermanent(player1, source, 0, null, null);
                harness.passBothPriorities();

                assertThat(harness.promptText(player1)).isEqualTo(name + " — choose a creature.");
                assertThat(harness.promptText(player2)).isEqualTo("a face-down card — choose a creature.");
                harness.handlePermanentChosen(player1, source.getId());
            }

            assertThat(harness.getConn1().getMessagesContaining(ANGEL + " — choose a creature.")).isNotEmpty();
            assertThat(harness.getConn1().getMessagesContaining(SURVIVALIST + " — choose a creature.")).isNotEmpty();
            assertHiddenFrom(player2, angel.getCard(), survivalist.getCard());
        }
    }

    @Nested
    @DisplayName("Errors")
    class Errors {

        @Test
        @DisplayName("An illegal target names each face-down permanent to its controller only")
        void illegalTargetNamesEachToItsController() {
            for (Permanent target : List.of(angel, survivalist)) {
                String name = target == angel ? ANGEL : SURVIVALIST;
                grant(target, new GrantKeywordEffect(Keyword.SHROUD, Subjects.target()));
                harness.setHand(player1, List.of(new GiantGrowth()));
                harness.addMana(player1, ManaColor.GREEN, 1);

                Throwable failure = catchThrowable(() -> harness.castInstant(player1, 0, target.getId()));

                assertThat(failure).isInstanceOf(GameActionException.class);
                GameActionException error = (GameActionException) failure;
                assertThat(error.messageFor(player1.getId())).isEqualTo(name + " has shroud and can't be targeted");
                assertThat(error.messageFor(player2.getId())).isEqualTo(MASKED + " has shroud and can't be targeted");
                assertThat(error.getMessage()).isEqualTo(MASKED + " has shroud and can't be targeted");
            }
            assertHiddenFrom(player2, angel.getCard(), survivalist.getCard());
        }
    }

    /** Grants {@code permanent} "{T}: {@code effect}" until end of turn, as a resolved spell would. */
    private void grantActivated(Permanent permanent, CardEffect effect) {
        grant(permanent, new GrantActivatedAbilityEffect(
                new ActivatedAbility(true, null, List.of(effect), "{T}: Do it."), Subjects.target()));
    }

    /** Applies {@code effect} to {@code permanent} until end of turn, as a resolved spell would. */
    private void grant(Permanent permanent, CardEffect effect) {
        harness.inMutationScope(() -> gd.addFloatingEffect(FloatingContinuousEffect.onPermanent("Test grant", null,
                player1.getId(), effect, permanent.getId(), Duration.UNTIL_END_OF_TURN)));
    }
}
