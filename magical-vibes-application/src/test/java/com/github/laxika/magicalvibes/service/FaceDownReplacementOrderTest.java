package com.github.laxika.magicalvibes.service;

import com.github.laxika.magicalvibes.cards.a.AinokSurvivalist;
import com.github.laxika.magicalvibes.cards.a.AngelOfVitality;
import com.github.laxika.magicalvibes.cards.b.BoonReflection;
import com.github.laxika.magicalvibes.cards.d.DampingSphere;
import com.github.laxika.magicalvibes.cards.e.ExaltedAngel;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.k.KjeldoranRoyalGuard;
import com.github.laxika.magicalvibes.cards.m.ManaReflection;
import com.github.laxika.magicalvibes.cards.p.ProdigalPyromancer;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnDamageRedirectToCreatureShield;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.ControlPlayerEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.RedirectPlayerDamageToSelfEffect;
import com.github.laxika.magicalvibes.model.effect.RedirectYourDamageToTargetCreatureThisTurnEffect.RedirectedDamage;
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
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Replacement-order prompts (CR 616.1) whose options name face-down permanents: each option names one only to a player
 * who may look at it (CR 708.5), so that player can tell their face-down permanents apart (CR 708.6), and is masked
 * and numbered apart for everyone else. An answer is the label its sender was shown and picks the option by its key.
 */
@CardUsed({AinokSurvivalist.class, AngelOfVitality.class, BoonReflection.class, DampingSphere.class,
        ExaltedAngel.class, Forest.class, KjeldoranRoyalGuard.class, ManaReflection.class, ProdigalPyromancer.class})
@DisplayName("Face-down permanents in replacement-order prompts")
class FaceDownReplacementOrderTest extends BaseCardTest {

    private static final String MASKED = "a face-down permanent";
    private static final String TO_ANGEL = "Redirect the damage to Exalted Angel";
    private static final String TO_SURVIVALIST = "Redirect the damage to Ainok Survivalist";
    private static final String TO_MASKED = "Redirect the damage to " + MASKED;

    @BeforeEach
    void mainPhase() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
    }

    @Nested
    @DisplayName("Damage redirections to face-down creatures")
    class DamageRedirects {

        private Permanent angel;
        private Permanent survivalist;
        private Permanent pyromancer;

        @BeforeEach
        void twoFaceDownCreaturesAndAPinger() {
            angel = faceDown(player1, new ExaltedAngel());
            survivalist = faceDown(player1, new AinokSurvivalist());
            pyromancer = addCreatureReady(player1, new ProdigalPyromancer());
            harness.clearMessages();
        }

        @Test
        @DisplayName("Names each destination to its controller, and masks and numbers them for the other player")
        void namesDestinationsToTheControllerAndMasksThemForOthers() {
            redirectDamageOf(player1, angel, survivalist);
            pingPlayer(player1);

            PendingInteraction.ColorChoice choice = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
            assertThat(choice.context()).isInstanceOf(ChoiceContext.ReplacementEffectOrder.class);
            assertThat(choice.playerId()).isEqualTo(player1.getId());
            assertThat(harness.optionLabels(player1)).containsExactly(TO_ANGEL, TO_SURVIVALIST);
            assertThat(harness.optionLabels(player2)).containsExactly(TO_MASKED + " (1)", TO_MASKED + " (2)");
            assertThat(harness.getConn1().getMessagesContaining(TO_SURVIVALIST)).isNotEmpty();
            assertHiddenFrom(player2, angel.getCard(), survivalist.getCard());
        }

        @Test
        @DisplayName("The controller's answer by name redirects the damage to the creature it names")
        void controllersAnswerByNamePicksThatCreature() {
            redirectDamageOf(player1, angel, survivalist);
            pingPlayer(player1);

            harness.handleListChoice(player1, TO_SURVIVALIST);

            harness.assertLife(player1, 20);
            assertThat(angel.getMarkedDamage()).isZero();
            assertThat(survivalist.getMarkedDamage()).isEqualTo(1);
        }

        @Test
        @DisplayName("A chooser who may not look answers by the numbered label they were shown")
        void otherPlayersNumberedAnswerPicksThatCreature() {
            redirectDamageOf(player2, angel, survivalist);
            pingPlayer(player2);

            assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).playerId())
                    .isEqualTo(player2.getId());
            assertThat(harness.getConn2().getMessagesContaining(TO_MASKED + " (2)")).isNotEmpty();
            harness.handleListChoice(player2, TO_MASKED + " (2)");

            harness.assertLife(player2, 20);
            assertThat(angel.getMarkedDamage()).isZero();
            assertThat(survivalist.getMarkedDamage()).isEqualTo(1);
            assertHiddenFrom(player2, angel.getCard(), survivalist.getCard());
        }

        @Test
        @DisplayName("A name the answering player wasn't shown is rejected")
        void otherPlayerCannotAnswerByAHiddenName() {
            redirectDamageOf(player2, angel, survivalist);
            pingPlayer(player2);

            assertThatThrownBy(() -> harness.handleListChoice(player2, TO_SURVIVALIST))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class)).isNotNull();
            assertThat(survivalist.getMarkedDamage()).isZero();
        }

        @Test
        @DisplayName("The damage's log line names the destination only to its controller")
        void logLineNamesTheDestinationOnlyToItsController() {
            redirectDamageOf(player1, angel, survivalist);
            pingPlayer(player1);
            int before = gd.gameLog.size();

            harness.handleListChoice(player1, TO_SURVIVALIST);

            List<GameLogEntry> lines = gd.gameLog.subList(before, gd.gameLog.size());
            assertThat(lines).anyMatch(line -> line.renderFor(player1.getId()).contains("Ainok Survivalist"));
            assertThat(lines).noneMatch(line -> line.renderFor(player2.getId()).contains("Ainok Survivalist"));
            assertHiddenFrom(player2, angel.getCard(), survivalist.getCard());
        }

        @Test
        @DisplayName("A mind controller is sent the names they may look at and answers by them")
        void mindControllerAnswersByTheNamesTheyWereShown() {
            redirectDamageOf(player1, angel, survivalist);
            harness.inMutationScope(() -> gd.putFloatingEffect(FloatingContinuousEffect.onPlayer("Mindslaver", null,
                    player2.getId(), new ControlPlayerEffect(player2.getId(), false), player1.getId(),
                    Duration.THROUGH_AFFECTED_PLAYERS_NEXT_TURN)));
            harness.clearMessages();
            pingPlayer(player1);

            assertThat(harness.getConn2().getMessagesContaining(TO_SURVIVALIST)).isNotEmpty();
            assertThat(harness.optionLabels(player2)).containsExactly(TO_ANGEL, TO_SURVIVALIST);

            harness.handleListChoice(player2, TO_SURVIVALIST);

            assertThat(angel.getMarkedDamage()).isZero();
            assertThat(survivalist.getMarkedDamage()).isEqualTo(1);
        }

        /** Damage that would be dealt to {@code protectedPlayer} this turn is dealt to each of {@code destinations}. */
        private void redirectDamageOf(Player protectedPlayer, Permanent... destinations) {
            harness.inMutationScope(() -> {
                for (Permanent destination : destinations) {
                    gd.addShield("", null, protectedPlayer.getId(), null,
                            new TurnDamageRedirectToCreatureShield(protectedPlayer.getId(), destination.getId(), false,
                                    RedirectedDamage.YOU, null, false),
                            Duration.UNTIL_END_OF_TURN);
                }
            });
        }

        private void pingPlayer(Player target) {
            harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(pyromancer), null,
                    target.getId());
            harness.passBothPriorities();
        }
    }

    @Nested
    @DisplayName("Combat damage from a face-down attacker")
    class CombatDamageSource {

        @Test
        @DisplayName("Each option names the face-down attacker to its controller and masks it for the chooser")
        void namesTheAttackerToItsControllerAndMasksItForTheChooser() {
            Permanent attacker = faceDown(player1, new ExaltedAngel());
            attacker.setAttacking(true);
            Permanent firstGuard = addCreatureReady(player2, new KjeldoranRoyalGuard());
            Permanent secondGuard = addCreatureReady(player2, new KjeldoranRoyalGuard());
            prepareDeclareBlockers(player1);
            harness.withAutoStop(TurnStep.DECLARE_BLOCKERS, () -> {
                harness.activateAbility(player2, 0, null, null);
                harness.passBothPriorities();
                harness.activateAbility(player2, 1, null, null);
                harness.passBothPriorities();
            });
            assertThat(gd.floatingEffectsOnPlayer(player2.getId(), RedirectPlayerDamageToSelfEffect.class)).hasSize(2);
            harness.clearMessages();

            resolveCombat();

            String guard = "Kjeldoran Royal Guard: deal the damage to it instead";
            assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).playerId())
                    .isEqualTo(player2.getId());
            assertThat(harness.optionLabels(player2))
                    .containsExactly(guard + " (" + MASKED + ") (1)", guard + " (" + MASKED + ") (2)");
            assertThat(harness.optionLabels(player1))
                    .containsExactly(guard + " (Exalted Angel) (1)", guard + " (Exalted Angel) (2)");

            harness.handleListChoice(player2, guard + " (" + MASKED + ") (2)");

            harness.assertLife(player2, 20);
            assertThat(firstGuard.getMarkedDamage()).isZero();
            assertThat(secondGuard.getMarkedDamage()).isEqualTo(2);
            assertHiddenFrom(player2, attacker.getCard());
        }
    }

    @Nested
    @DisplayName("Replacements whose labels read the same")
    class IdenticalLabels {

        @Test
        @DisplayName("Two Mana Reflections are numbered apart, and each answer applies the one it picks")
        void manaReflectionsAreNumberedAndAnsweredByLabel() {
            harness.addToBattlefield(player1, new Forest());
            harness.addToBattlefield(player1, new ManaReflection());
            harness.addToBattlefield(player1, new ManaReflection());
            harness.addToBattlefield(player2, new DampingSphere());
            String reflection = "Mana Reflection: produces 2 times as much";
            String damping = "Damping Sphere: produces {C} instead";

            harness.tapPermanent(player1, 0);

            assertThat(harness.optionLabels(player1)).containsExactly(reflection + " (1)", reflection + " (2)");
            assertThat(harness.optionLabels(player2)).containsExactly(reflection + " (1)", reflection + " (2)");
            harness.handleListChoice(player1, reflection + " (2)");

            // Two green from the first doubling; the remaining Reflection is offered by itself, unnumbered.
            assertThat(harness.optionLabels(player1)).containsExactlyInAnyOrder(reflection, damping);
            harness.handleListChoice(player1, damping);

            // Damping Sphere turns the two green into one colorless, which the other Reflection doubles.
            assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isZero();
            assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isEqualTo(2);
        }

        @Test
        @DisplayName("Two Angels of Vitality are numbered apart in a life-gain order")
        void angelsOfVitalityAreNumberedAndAnsweredByLabel() {
            harness.addToBattlefield(player1, new AngelOfVitality());
            harness.addToBattlefield(player1, new AngelOfVitality());
            harness.addToBattlefield(player1, new BoonReflection());
            harness.setLife(player1, 20);
            String angel = "Angel of Vitality: gain 1 additional life";
            String boon = "Boon Reflection: multiply the life gained by 2";

            harness.inMutationScope(() -> harness.getLifeSupport().applyGainLife(gd, player1.getId(), 3));

            assertThat(harness.optionLabels(player1)).containsExactly(angel + " (1)", angel + " (2)", boon);
            harness.handleListChoice(player1, angel + " (2)");
            assertThat(harness.optionLabels(player1)).containsExactly(angel, boon);
            harness.handleListChoice(player1, boon);

            // (3 + 1) * 2 + 1 = 9.
            harness.assertLife(player1, 29);
        }
    }

    private Permanent faceDown(Player player, Card card) {
        Permanent permanent = addCreatureReady(player, card);
        permanent.setFaceDown(2, 2, Set.of(CardType.CREATURE));
        return permanent;
    }

    private FakeConnection connectionOf(Player player) {
        return player == player1 ? harness.getConn1() : harness.getConn2();
    }

    /** Nothing {@code viewer} is sent, and nothing in the public log, names any of {@code cards}. */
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
