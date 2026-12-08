package com.github.laxika.magicalvibes.service;

import com.github.laxika.magicalvibes.cards.a.AinokSurvivalist;
import com.github.laxika.magicalvibes.cards.e.Errantry;
import com.github.laxika.magicalvibes.cards.e.ExaltedAngel;
import com.github.laxika.magicalvibes.cards.f.FreejamRegent;
import com.github.laxika.magicalvibes.cards.g.GiantGrowth;
import com.github.laxika.magicalvibes.cards.p.ProdigalPyromancer;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.handler.GameMessageHandler;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.ControlPlayerEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantActivatedAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.LockTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.ProtectionFromColorsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TargetPredicates;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.networking.Connection;
import com.github.laxika.magicalvibes.networking.message.ActivateAbilityRequest;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.networking.message.ErrorMessage;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.websocket.WebSocketSessionManager;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Why a game action failed, when the reason names a face-down permanent: the error goes only to the player who sent
 * the action, so it names a face-down permanent that player may look at (CR 708.5), and they can tell their face-down
 * permanents apart (CR 708.6). A face-down permanent another player controls stays its public label, as it is in the
 * exception's own message. The controller of the acting player may look at what that player may (CR 724.4).
 */
@CardUsed({AinokSurvivalist.class, Errantry.class, ExaltedAngel.class, FreejamRegent.class, GiantGrowth.class,
        ProdigalPyromancer.class, Shock.class})
@DisplayName("Face-down permanents in error messages")
class FaceDownErrorMessageTest extends BaseCardTest {

    private static final String MASKED = "a face-down permanent";

    @BeforeEach
    void mainPhase() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
    }

    @Nested
    @DisplayName("An illegal target")
    class IllegalTarget {

        @Test
        @DisplayName("Names the sender's own face-down creature that can't be targeted, and masks it publicly")
        void namesTheSendersOwnFaceDownTarget() {
            Permanent angel = faceDown(player1, new ExaltedAngel());
            grant(angel, new GrantKeywordEffect(Keyword.SHROUD, Subjects.target()));
            harness.setHand(player1, List.of(new GiantGrowth()));
            harness.addMana(player1, ManaColor.GREEN, 1);

            GameActionException failure = failureOf(() -> harness.castInstant(player1, 0, angel.getId()));

            assertThat(failure.messageFor(player1.getId())).isEqualTo("Exalted Angel has shroud and can't be targeted");
            assertThat(failure.messageFor(player2.getId())).isEqualTo(MASKED + " has shroud and can't be targeted");
            assertThat(failure.getMessage()).isEqualTo(MASKED + " has shroud and can't be targeted");
        }

        @Test
        @DisplayName("Keeps an opponent's face-down creature masked from the sender")
        void masksTheOpponentsFaceDownTarget() {
            Permanent angel = faceDown(player2, new ExaltedAngel());
            grant(angel, new GrantKeywordEffect(Keyword.HEXPROOF, Subjects.target()));
            harness.setHand(player1, List.of(new Shock()));
            harness.addMana(player1, ManaColor.RED, 1);

            GameActionException failure = failureOf(() -> harness.castInstant(player1, 0, angel.getId()));

            assertThat(failure.messageFor(player1.getId())).isEqualTo(MASKED + " has hexproof and can't be targeted");
            assertThat(failure.messageFor(player2.getId()))
                    .isEqualTo("Exalted Angel has hexproof and can't be targeted");
        }
    }

    @Nested
    @DisplayName("A target with protection from an ability's source")
    class Protection {

        @Test
        @DisplayName("Names the sender's own face-down creature with protection from the source")
        void namesTheSendersOwnProtectedFaceDownCreature() {
            Permanent pyromancer = addCreatureReady(player1, new ProdigalPyromancer());
            Permanent angel = faceDown(player1, new ExaltedAngel());
            grant(angel, new ProtectionFromColorsEffect(Set.of(CardColor.RED), Subjects.target()));

            GameActionException failure = failureOf(() -> harness.activateAbilityOfPermanent(
                    player1, pyromancer, 0, null, angel.getId()));

            assertThat(failure.messageFor(player1.getId())).isEqualTo("Exalted Angel has protection from red");
            assertThat(failure.getMessage()).isEqualTo(MASKED + " has protection from red");
        }

        @Test
        @DisplayName("Keeps an opponent's protected face-down creature masked from the sender")
        void masksTheOpponentsProtectedFaceDownCreature() {
            Permanent pyromancer = addCreatureReady(player1, new ProdigalPyromancer());
            Permanent angel = faceDown(player2, new ExaltedAngel());
            grant(angel, new ProtectionFromColorsEffect(Set.of(CardColor.RED), Subjects.target()));

            GameActionException failure = failureOf(() -> harness.activateAbilityOfPermanent(
                    player1, pyromancer, 0, null, angel.getId()));

            assertThat(failure.messageFor(player1.getId())).isEqualTo(MASKED + " has protection from red");
        }
    }

    @Nested
    @DisplayName("An illegal attack or block")
    class Combat {

        @Test
        @DisplayName("Names the sender's own face-down attacker that can only attack alone")
        void namesTheSendersOwnFaceDownAttacker() {
            Permanent angel = faceDown(player1, new ExaltedAngel());
            Permanent survivalist = faceDown(player1, new AinokSurvivalist());
            harness.addToBattlefieldAndReturn(player1, new Errantry()).setAttachedTo(angel.getId());
            List<Permanent> battlefield = gd.playerBattlefields.get(player1.getId());

            GameActionException failure = failureOf(() -> declareAttackers(player1,
                    List.of(battlefield.indexOf(angel), battlefield.indexOf(survivalist))));

            assertThat(failure.messageFor(player1.getId())).isEqualTo("Exalted Angel can only attack alone");
            assertThat(failure.messageFor(player2.getId())).isEqualTo(MASKED + " can only attack alone");
        }

        @Test
        @DisplayName("Names the sender's own face-down blocker and masks the opponent's face-down attacker")
        void namesTheOwnBlockerAndMasksTheOpponentsAttacker() {
            Permanent angel = faceDown(player1, new ExaltedAngel());
            grant(angel, new GrantKeywordEffect(Keyword.FLYING, Subjects.target()));
            Permanent survivalist = faceDown(player2, new AinokSurvivalist());
            List<Permanent> attackers = gd.playerBattlefields.get(player1.getId());
            List<Permanent> blockers = gd.playerBattlefields.get(player2.getId());
            declareAttackersAndPrepareBlockers(List.of(attackers.indexOf(angel)));

            GameActionException failure = failureOf(() -> gs.declareBlockers(gd, player2, List.of(
                    new BlockerAssignment(blockers.indexOf(survivalist), attackers.indexOf(angel)))));

            assertThat(failure.messageFor(player2.getId()))
                    .isEqualTo("Ainok Survivalist cannot block " + MASKED + " (flying)");
            assertThat(failure.messageFor(player1.getId()))
                    .isEqualTo(MASKED + " cannot block Exalted Angel (flying)");
            assertThat(failure.getMessage()).isEqualTo(MASKED + " cannot block " + MASKED + " (flying)");
        }
    }

    @Nested
    @DisplayName("A spell's cost")
    class SpellCost {

        @Test
        @DisplayName("Names the sender's own face-down creature that can't pay the cost")
        void namesTheSendersOwnFaceDownCreature() {
            Permanent angel = faceDown(player1, new ExaltedAngel());
            harness.setHand(player1, List.of(new FreejamRegent()));
            harness.addMana(player1, ManaColor.RED, 6);

            GameActionException failure = failureOf(() -> harness.castCreatureWithConvoke(
                    player1, 0, List.of(angel.getId())));

            assertThat(failure.messageFor(player1.getId())).isEqualTo("Exalted Angel is not an artifact");
            assertThat(failure.getMessage()).isEqualTo(MASKED + " is not an artifact");
        }
    }

    @Nested
    @DisplayName("An ability that can't be activated, sent through the game message handler")
    class Activation {

        private final GameRegistry registry = mock(GameRegistry.class);
        private final WebSocketSessionManager sessions = mock(WebSocketSessionManager.class);
        private final Connection connection = mock(Connection.class);
        private GameMessageHandler handler;
        private Permanent angel;

        @BeforeEach
        void detainedFaceDownPermanentWithAnAbility() {
            handler = new GameMessageHandler(null, harness.getGameService(), null, null, null, registry, sessions,
                    null, null, null, null, null, null, null, null, null);
            when(registry.getGameForPlayer(player1.getId())).thenReturn(gd);
            when(registry.getGameForPlayer(player2.getId())).thenReturn(gd);
            when(connection.getId()).thenReturn("connection");
            when(connection.isOpen()).thenReturn(true);
            angel = faceDown(player1, new ExaltedAngel());
            grant(angel, new GrantActivatedAbilityEffect(new ActivatedAbility(true, null,
                    List.of(ChoosePermanentsEffect.exactly(1, Subjects.allCreatures(), "a creature")),
                    "{T}: Choose a creature."), Subjects.target()));
            grant(angel, new LockTargetPermanentEffect(false, false, true, Duration.UNTIL_YOUR_NEXT_TURN,
                    TargetPredicates.permanent()));
        }

        @Test
        @DisplayName("Names the sender's own face-down permanent")
        void namesTheSendersOwnFaceDownPermanent() throws Exception {
            when(sessions.getPlayer("connection")).thenReturn(player1);

            handler.handleActivateAbility(connection, activateAngel());

            verify(connection).sendMessage(
                    new ErrorMessage("Activated abilities of Exalted Angel can't be activated (detained)"));
        }

        @Test
        @DisplayName("Names the face-down permanent to the sender who controls its controller")
        void namesTheFaceDownPermanentToTheMindController() throws Exception {
            controlPlayer(player2, player1);
            when(sessions.getPlayer("connection")).thenReturn(player2);

            handler.handleActivateAbility(connection, activateAngel());

            verify(connection).sendMessage(
                    new ErrorMessage("Activated abilities of Exalted Angel can't be activated (detained)"));
        }

        private ActivateAbilityRequest activateAngel() {
            return new ActivateAbilityRequest(gd.playerBattlefields.get(player1.getId()).indexOf(angel), 0, null,
                    null, null, null, null);
        }
    }

    /** {@code action}'s failure, which must be a {@link GameActionException}. */
    private static GameActionException failureOf(ThrowingCallable action) {
        Throwable thrown = catchThrowable(action);
        assertThat(thrown).isInstanceOf(GameActionException.class);
        return (GameActionException) thrown;
    }

    /** Applies {@code effect} to {@code permanent} until end of turn, as a resolved spell would. */
    private void grant(Permanent permanent, CardEffect effect) {
        harness.inMutationScope(() -> gd.addFloatingEffect(FloatingContinuousEffect.onPermanent("Test grant", null,
                player1.getId(), effect, permanent.getId(), Duration.UNTIL_END_OF_TURN)));
    }

    /** Has {@code controller} control {@code controlled} as Mindslaver does (CR 724.4). */
    private void controlPlayer(Player controller, Player controlled) {
        harness.inMutationScope(() -> gd.putFloatingEffect(FloatingContinuousEffect.onPlayer("Mindslaver", null,
                controller.getId(), new ControlPlayerEffect(controller.getId(), false), controlled.getId(),
                Duration.THROUGH_AFFECTED_PLAYERS_NEXT_TURN)));
    }

    private Permanent faceDown(Player player, Card card) {
        Permanent permanent = addCreatureReady(player, card);
        permanent.setFaceDown(2, 2, Set.of(CardType.CREATURE));
        return permanent;
    }
}
