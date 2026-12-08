package com.github.laxika.magicalvibes.service;

import com.github.laxika.magicalvibes.cards.a.AinokSurvivalist;
import com.github.laxika.magicalvibes.cards.b.BottomlessVault;
import com.github.laxika.magicalvibes.cards.d.DecoyGambit;
import com.github.laxika.magicalvibes.cards.e.EtherWell;
import com.github.laxika.magicalvibes.cards.e.ExaltedAngel;
import com.github.laxika.magicalvibes.cards.m.MakeAnExample;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.ControlPlayerEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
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
 * What a may-question says about face-down permanents: it names one only to a player who may look at it (CR 708.5),
 * so that player can tell their face-down permanents apart (CR 708.6), and gives everyone else its public label.
 * Player 1 controls two face-down permanents of different cards throughout.
 */
@CardUsed({AinokSurvivalist.class, BottomlessVault.class, DecoyGambit.class, EtherWell.class, ExaltedAngel.class,
        MakeAnExample.class})
@DisplayName("Face-down permanents in may-questions")
class FaceDownMayQuestionTest extends BaseCardTest {

    private static final String MASKED = "a face-down permanent";

    private Permanent angel;
    private Permanent survivalist;

    @BeforeEach
    void twoFaceDownPermanents() {
        angel = faceDown(player1, new ExaltedAngel());
        survivalist = faceDown(player1, new AinokSurvivalist());
        harness.clearMessages();
    }

    @Nested
    @DisplayName("A question asked of the player who controls the face-down permanent")
    class AskedOfItsController {

        @Test
        @DisplayName("Decoy Gambit names the targeted face-down creature to its controller")
        void decoyGambitNamesTheTargetToItsController() {
            harness.setHand(player2, List.of(new DecoyGambit()));
            harness.addMana(player2, ManaColor.BLUE, 3);

            harness.castAndResolveInstant(player2, 0, List.of(angel.getId()));

            assertThat(mayChoice().playerId()).isEqualTo(player1.getId());
            assertThat(harness.getConn1().getMessagesContaining(
                    "instead of returning Exalted Angel to its owner's hand")).isNotEmpty();
            assertThat(mayChoice().description().renderPublic()).contains("instead of returning " + MASKED);
            assertHiddenFrom(player2, angel.getCard(), survivalist.getCard());
        }

        @Test
        @DisplayName("Ether Well names its caster's own red face-down creature")
        void etherWellNamesTheCastersOwnTarget() {
            harness.setColors(angel, CardColor.RED);
            harness.setHand(player1, List.of(new EtherWell()));
            harness.addMana(player1, ManaColor.BLUE, 4);

            harness.castAndResolveInstant(player1, 0, angel.getId());

            assertThat(mayChoice().playerId()).isEqualTo(player1.getId());
            assertThat(harness.getConn1().getMessagesContaining("Put Exalted Angel on the bottom")).isNotEmpty();
            assertHiddenFrom(player2, angel.getCard(), survivalist.getCard());
        }

        @Test
        @DisplayName("The source named before a granted question is named to the player it asks")
        void queuedQuestionNamesItsFaceDownSourceToTheChooser() {
            askAbout(angel, player1);

            assertThat(harness.getConn1().getMessagesContaining("Exalted Angel - Draw a card?")).isNotEmpty();
            assertHiddenFrom(player2, angel.getCard(), survivalist.getCard());
        }

        @Test
        @DisplayName("The player controlling the asked player reads the name too")
        void mindControllerReadsTheName() {
            harness.inMutationScope(() -> gd.putFloatingEffect(FloatingContinuousEffect.onPlayer("Mindslaver", null,
                    player2.getId(), new ControlPlayerEffect(player2.getId(), false), player1.getId(),
                    Duration.THROUGH_AFFECTED_PLAYERS_NEXT_TURN)));
            harness.clearMessages();

            askAbout(angel, player1);

            assertThat(harness.getConn2().getMessagesContaining("Exalted Angel - Draw a card?")).isNotEmpty();
        }

        @Test
        @DisplayName("Untap step: the question names a face-up permanent")
        void untapQuestionNamesAFaceUpPermanent() {
            Permanent vault = harness.addToBattlefieldAndReturn(player1, new BottomlessVault());
            vault.tap();
            harness.clearMessages();

            harness.performUntapStep(player1);
            harness.inMutationScope(() -> harness.getPlayerInputService().processNextMayAbility(gd));

            assertThat(mayChoice().description().renderPublic()).isEqualTo("Untap Bottomless Vault?");
            assertThat(harness.getConn1().getMessagesContaining("Untap Bottomless Vault?")).isNotEmpty();
            assertHiddenFrom(player2, angel.getCard(), survivalist.getCard());
        }
    }

    @Nested
    @DisplayName("A question asked of another player")
    class AskedOfAnotherPlayer {

        @Test
        @DisplayName("Ether Well masks an opponent's red face-down creature to its caster")
        void etherWellMasksTheOpponentsTarget() {
            harness.setColors(angel, CardColor.RED);
            harness.setHand(player2, List.of(new EtherWell()));
            harness.addMana(player2, ManaColor.BLUE, 4);

            harness.castAndResolveInstant(player2, 0, angel.getId());

            assertThat(mayChoice().playerId()).isEqualTo(player2.getId());
            assertThat(harness.getConn2().getMessagesContaining("Put " + MASKED + " on the bottom")).isNotEmpty();
            assertHiddenFrom(player2, angel.getCard(), survivalist.getCard());
        }

        @Test
        @DisplayName("Make an Example's pile question masks the opponent's face-down creatures, and the log stays public")
        void makeAnExamplePilesMaskTheOpponentsCreatures() {
            harness.forceActivePlayer(player2);
            harness.forceStep(TurnStep.PRECOMBAT_MAIN);
            harness.clearPriorityPassed();
            harness.setHand(player2, List.of(new MakeAnExample()));
            harness.addMana(player2, ManaColor.BLACK, 4);
            harness.castAndResolveSorcery(player2, 0, 0);

            harness.handleMultiplePermanentsChosen(player1, List.of(angel.getId()));

            PendingInteraction.MayAbilityChoice choice = mayChoice();
            assertThat(choice.playerId()).isEqualTo(player2.getId());
            assertThat(harness.getConn2().getMessagesContaining(
                    "Yes = Pile 1 (" + MASKED + "), No = Pile 2 (" + MASKED + ")")).isNotEmpty();
            assertThat(choice.description().renderFor(player1.getId()))
                    .contains("Pile 1 (Exalted Angel)", "Pile 2 (Ainok Survivalist)");
            assertThat(gd.gameLog.stream().map(GameLogEntry::plainText))
                    .anyMatch(line -> line.contains("Pile 1: " + MASKED + ". Pile 2: " + MASKED + "."));
            assertHiddenFrom(player2, angel.getCard(), survivalist.getCard());
        }

        @Test
        @DisplayName("The source named before a granted question is masked to another player it asks")
        void queuedQuestionMasksItsFaceDownSourceToAnotherChooser() {
            askAbout(angel, player2);

            assertThat(harness.getConn2().getMessagesContaining(MASKED + " - Draw a card?")).isNotEmpty();
            assertHiddenFrom(player2, angel.getCard(), survivalist.getCard());
        }
    }

    /** Queues and asks a "you may draw a card" question whose source is {@code source}, of {@code chooser}. */
    private void askAbout(Permanent source, Player chooser) {
        harness.inMutationScope(() -> {
            gd.queueMayAbilityForPlayer(FaceDownVisibility.ref(gd, source), player1.getId(),
                    new MayEffect(new DrawCardEffect(), "Draw a card?"), null, source.getId(), chooser.getId(), null);
            harness.getPlayerInputService().processNextMayAbility(gd);
        });
        assertThat(mayChoice().playerId()).isEqualTo(chooser.getId());
    }

    private PendingInteraction.MayAbilityChoice mayChoice() {
        PendingInteraction.MayAbilityChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class);
        assertThat(choice).isNotNull();
        return choice;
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
