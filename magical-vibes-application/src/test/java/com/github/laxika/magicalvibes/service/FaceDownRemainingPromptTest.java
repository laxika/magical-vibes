package com.github.laxika.magicalvibes.service;

import com.github.laxika.magicalvibes.cards.a.AinokSurvivalist;
import com.github.laxika.magicalvibes.cards.e.ExaltedAngel;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.p.Pacifism;
import com.github.laxika.magicalvibes.cards.q.QuenchableFire;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TemporaryGlobalTriggeredAbility;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOptionEffect;
import com.github.laxika.magicalvibes.model.effect.ControlPlayerEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.DistributeCountersAmongControlledCreaturesEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantActivatedAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.PutAuraFromHandOntoSelfEffect;
import com.github.laxika.magicalvibes.model.effect.RevealTwoCardsSharingColorCost;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.networking.message.GameStateMessage;
import com.github.laxika.magicalvibes.networking.model.DelayedTriggerPaymentView;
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
 * Number picks, hand reveals, Aura placements and the per-viewer delayed-trigger payments that name a face-down
 * permanent: each names it only to a player who may look at it (CR 708.5), so that player can tell their face-down
 * permanents apart (CR 708.6), and gives everyone else its public label. A player who controls the deciding player is
 * sent what that player may see (CR 724.4). Player 1 controls two face-down permanents of different cards throughout;
 * the abilities that make the prompts are granted to the face-down Exalted Angel, which has none of its own.
 */
@CardUsed({AinokSurvivalist.class, ExaltedAngel.class, GrizzlyBears.class, Pacifism.class, QuenchableFire.class})
@DisplayName("Face-down permanents in the remaining prompts and per-viewer state")
class FaceDownRemainingPromptTest extends BaseCardTest {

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
    @DisplayName("A number pick")
    class NumberPick {

        @Test
        @DisplayName("Names the face-down source and creature to their controller and masks both for the opponent")
        void namesTheFaceDownObjectsToTheirController() {
            activateGranted(new DistributeCountersAmongControlledCreaturesEffect(CounterType.PLUS_ONE_PLUS_ONE, 2));

            PendingInteraction.XValueChoice choice =
                    gd.interaction.activeInteraction(PendingInteraction.XValueChoice.class);
            assertThat(choice.playerId()).isEqualTo(player1.getId());
            assertThat(harness.promptText(player1))
                    .isEqualTo("Exalted Angel — Choose how many counters to put on Exalted Angel.");
            assertThat(harness.promptText(player2))
                    .isEqualTo(MASKED_SOURCE + " — Choose how many counters to put on " + MASKED_PERMANENT + ".");
            assertThat(choice.cardName().renderFor(player1.getId())).isEqualTo("Exalted Angel");
            assertThat(choice.cardName().renderFor(player2.getId())).isEqualTo(MASKED_SOURCE);
            assertThat(harness.getConn1().getMessagesContaining(
                    "Exalted Angel — Choose how many counters to put on Exalted Angel.")).isNotEmpty();
            assertHiddenFrom(player2, angel.getCard(), survivalist.getCard());
        }

        @Test
        @DisplayName("The next pick names the other face-down creature to its controller")
        void nextPickNamesTheOtherCreature() {
            activateGranted(new DistributeCountersAmongControlledCreaturesEffect(CounterType.PLUS_ONE_PLUS_ONE, 2));
            harness.handleXValueChosen(player1, 1);

            assertThat(harness.promptText(player1))
                    .isEqualTo("Exalted Angel — Choose how many counters to put on Ainok Survivalist.");
            assertThat(harness.promptText(player2))
                    .isEqualTo(MASKED_SOURCE + " — Choose how many counters to put on " + MASKED_PERMANENT + ".");
            assertHiddenFrom(player2, angel.getCard(), survivalist.getCard());
        }

        @Test
        @DisplayName("A player who controls the deciding player is sent the face-down objects' names")
        void mindControllerOfTheChooserIsSentTheNames() {
            controlPlayer(player2, player1);

            activateGranted(new DistributeCountersAmongControlledCreaturesEffect(CounterType.PLUS_ONE_PLUS_ONE, 2));

            assertThat(gd.interaction.activeInteraction(PendingInteraction.XValueChoice.class).playerId())
                    .isEqualTo(player1.getId());
            assertThat(harness.getConn2().getMessagesContaining(
                    "Exalted Angel — Choose how many counters to put on Exalted Angel.")).isNotEmpty();
        }
    }

    @Nested
    @DisplayName("A choice between options each player makes")
    class OptionChoice {

        @Test
        @DisplayName("Names the face-down source to its controller and masks it in the opponent's own prompt")
        void namesTheSourceToItsControllerOnly() {
            activateGranted(ChooseOptionEffect.each(Subjects.eachPlayer(), "Fame", "Fortune"));

            assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).playerId())
                    .isEqualTo(player1.getId());
            assertThat(harness.promptText(player1)).isEqualTo("Exalted Angel — choose fame or fortune.");
            assertThat(harness.promptText(player2)).isEqualTo(MASKED_SOURCE + " — choose fame or fortune.");

            harness.handleListChoice(player1, "Fame");

            assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).playerId())
                    .isEqualTo(player2.getId());
            assertThat(harness.promptText(player2)).isEqualTo(MASKED_SOURCE + " — choose fame or fortune.");
            assertHiddenFrom(player2, angel.getCard(), survivalist.getCard());
        }
    }

    @Nested
    @DisplayName("A reveal from hand for an activation cost")
    class HandReveal {

        @Test
        @DisplayName("Names the face-down permanent the reveal is for to its controller only")
        void namesThePermanentToItsController() {
            harness.setHand(player1, List.of(new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears()));

            grant(new ActivatedAbility(true, null, List.of(new RevealTwoCardsSharingColorCost(), new DrawCardEffect()),
                    "{T}, Reveal two cards from your hand that share a color: Draw a card."));
            harness.activateAbilityOfPermanent(player1, angel, 0, null, null);

            assertThat(gd.interaction.activeInteraction(PendingInteraction.RevealAnyNumberOfCardsFromHandChoice.class)
                    .playerId()).isEqualTo(player1.getId());
            assertThat(harness.promptText(player1))
                    .isEqualTo("Choose 2 cards to reveal from your hand for Exalted Angel.");
            assertThat(harness.promptText(player2))
                    .isEqualTo("Choose 2 cards to reveal from your hand for " + MASKED_PERMANENT + ".");
            assertThat(harness.getConn1().getMessagesContaining(
                    "Choose 2 cards to reveal from your hand for Exalted Angel.")).isNotEmpty();
            assertHiddenFrom(player2, angel.getCard(), survivalist.getCard());
        }
    }

    @Nested
    @DisplayName("An Aura put from hand onto the face-down permanent")
    class AuraFromHand {

        @Test
        @DisplayName("Names the face-down permanent the Aura goes onto to its controller only")
        void namesThePermanentToItsController() {
            harness.setHand(player1, List.of(new Pacifism()));

            activateGranted(new PutAuraFromHandOntoSelfEffect());

            assertThat(gd.interaction.activeInteraction(PendingInteraction.TargetedHandCardChoice.class).playerId())
                    .isEqualTo(player1.getId());
            assertThat(harness.promptText(player1)).isEqualTo(
                    "Choose an Aura card from your hand to put onto the battlefield attached to Exalted Angel.");
            assertThat(harness.promptText(player2)).isEqualTo(
                    "Choose an Aura card from your hand to put onto the battlefield attached to "
                            + MASKED_PERMANENT + ".");
            assertHiddenFrom(player2, angel.getCard(), survivalist.getCard());
        }
    }

    @Nested
    @DisplayName("A delayed-trigger payment about a face-down permanent")
    class DelayedTriggerPayment {

        @Test
        @DisplayName("Its controller's game state names the face-down permanent; nothing the opponent is sent does")
        void controllersStateNamesThePermanent() {
            owePaymentAbout(survivalist);

            assertThat(offeredPayments(harness.getConn1())).singleElement().satisfies(payment -> {
                assertThat(payment.affectedId()).isEqualTo(survivalist.getId());
                assertThat(payment.affectedName()).isEqualTo("Ainok Survivalist");
            });
            assertThat(offeredPayments(harness.getConn2())).isEmpty();
            assertHiddenFrom(player2, angel.getCard(), survivalist.getCard());
        }

        @Test
        @DisplayName("A player who controls the permanent's controller is shown its name")
        void mindControllerIsShownTheName() {
            controlPlayer(player2, player1);
            owePaymentAbout(survivalist);

            assertThat(offeredPayments(harness.getConn2())).singleElement()
                    .satisfies(payment -> assertThat(payment.affectedName()).isEqualTo("Ainok Survivalist"));
            assertThat(offeredPayments(harness.getConn1())).isEmpty();
        }

        /** Player 1 owes "{1} before your next upkeep" about {@code permanent}, holds priority and can pay. */
        private void owePaymentAbout(Permanent permanent) {
            CardEffect damage = DealDamageEffect.to(Subjects.triggering(), 3);
            harness.inMutationScope(() -> gd.temporaryGlobalTriggeredAbilities.add(
                    TemporaryGlobalTriggeredAbility.atNextStepUnlessPaid(player2.getId(), new QuenchableFire(),
                            new TriggeredAbility(Triggers.upkeep(ActivePlayer.YOU), damage), null,
                            permanent.getId(), null, "{1}")));
            harness.addMana(player1, ManaColor.COLORLESS, 1);
            harness.clearMessages();
        }

        private List<DelayedTriggerPaymentView> offeredPayments(FakeConnection connection) {
            harness.publishState();
            String message = connection.getMessagesContaining("\"type\":\"GAME_STATE\"").getLast();
            return new JacksonConfig().objectMapper().readValue(message, GameStateMessage.class)
                    .delayedTriggerPayments();
        }
    }

    private void activateGranted(CardEffect effect) {
        grant(new ActivatedAbility(true, null, List.of(effect), "{T}: Do it."));
        harness.activateAbilityOfPermanent(player1, angel, 0, null, null);
        harness.passBothPriorities();
    }

    /** Grants {@code ability} to the face-down Exalted Angel. */
    private void grant(ActivatedAbility ability) {
        harness.inMutationScope(() -> gd.addFloatingEffect(FloatingContinuousEffect.onPermanent("Test grant", null,
                player1.getId(), new GrantActivatedAbilityEffect(ability, Subjects.target()), angel.getId(),
                Duration.UNTIL_END_OF_TURN)));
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
