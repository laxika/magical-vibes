package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AetherPoisoner.class, Shock.class})
class AetherPoisonerTest extends BaseCardTest {

    @Test
    @DisplayName("Entering gives its controller two energy counters")
    void entersWithTwoEnergyCounters() {
        harness.setHand(player1, List.of(new AetherPoisoner()));
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.castCreature(player1, 0);
        resolveAllTriggers();

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(2);
    }

    @Test
    @DisplayName("Entering adds to its controller's energy and leaves the opponent's energy alone")
    void enteringAddsEnergyOnlyToItsController() {
        gd.playerEnergyCounters.put(player1.getId(), 3);
        gd.playerEnergyCounters.put(player2.getId(), 4);
        harness.setHand(player1, List.of(new AetherPoisoner()));
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.castCreature(player1, 0);
        resolveAllTriggers();

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(5);
        assertThat(gd.playerEnergyCounters.get(player2.getId())).isEqualTo(4);
    }

    @Test
    @DisplayName("Paying two energy as it attacks creates a 1/1 Servo artifact token")
    void mayPayEnergyOnAttackToCreateServo() {
        addCreatureReady(player1, new AetherPoisoner());
        gd.playerEnergyCounters.put(player1.getId(), 2);

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isZero();
        Permanent servo = findPermanent(player1, "Servo");
        assertThat(servo.getCard().isToken()).isTrue();
        assertThat(servo.getCard().getSubtypes()).contains(CardSubtype.SERVO);
        assertThat(servo.getCard().hasType(CardType.ARTIFACT)).isTrue();
        assertThat(gqs.getEffectivePower(gd, servo)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, servo)).isEqualTo(1);
    }

    @Test
    @DisplayName("Declining to pay keeps the energy and creates no Servo")
    void decliningEnergyPaymentCreatesNoServo() {
        addCreatureReady(player1, new AetherPoisoner());
        gd.playerEnergyCounters.put(player1.getId(), 2);

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);
        resolveAllTriggers();

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(2);
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .noneMatch(permanent -> permanent.getCard().isToken());
    }

    @Test
    @DisplayName("A player without energy isn't offered the payment and gets no Servo")
    void cannotPayEnergyWithoutTwoEnergyCounters() {
        addCreatureReady(player1, new AetherPoisoner());

        declareAttackers(List.of(0));
        resolveAllTriggers();

        assertThat(gd.interaction.activeInteraction()).isNotInstanceOf(PendingInteraction.MayAbilityChoice.class);
        assertThat(gd.playerEnergyCounters.getOrDefault(player1.getId(), 0)).isZero();
        assertThat(countPermanents(player1, "Servo")).isZero();
    }

    @Test
    @DisplayName("A player with a single energy counter isn't offered the payment and keeps the counter")
    void cannotMakePartialEnergyPayment() {
        addCreatureReady(player1, new AetherPoisoner());
        gd.playerEnergyCounters.put(player1.getId(), 1);

        declareAttackers(List.of(0));
        resolveAllTriggers();

        assertThat(gd.interaction.activeInteraction()).isNotInstanceOf(PendingInteraction.MayAbilityChoice.class);
        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(1);
        assertThat(countPermanents(player1, "Servo")).isZero();
    }

    @Test
    @DisplayName("With extra energy only two are paid, for one colorless Servo that is untapped and not attacking")
    void paysExactlyTwoEnergyAndCreatesOnlyOneServo() {
        addCreatureReady(player1, new AetherPoisoner());
        gd.playerEnergyCounters.put(player1.getId(), 6);

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(4);
        assertThat(countPermanents(player1, "Servo")).isEqualTo(1);
        Permanent servo = findPermanent(player1, "Servo");
        assertThat(servo.getCard().hasType(CardType.CREATURE)).isTrue();
        assertThat(servo.getCard().getColors()).isEmpty();
        assertThat(servo.isTapped()).isFalse();
        assertThat(servo.isAttacking()).isFalse();
    }

    @Test
    @DisplayName("The attacking creature's controller pays the energy and gets the Servo")
    void opponentControlledPoisonerUsesOpponentsEnergyAndCreatesTheirServo() {
        addCreatureReady(player2, new AetherPoisoner());
        gd.playerEnergyCounters.put(player1.getId(), 5);
        gd.playerEnergyCounters.put(player2.getId(), 2);

        declareAttackers(player2, List.of(0));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, true);
        resolveAllTriggers();

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(5);
        assertThat(gd.playerEnergyCounters.get(player2.getId())).isZero();
        assertThat(countPermanents(player1, "Servo")).isZero();
        assertThat(countPermanents(player2, "Servo")).isEqualTo(1);
    }

    @Test
    @DisplayName("The attack trigger can still be paid for after Aether Poisoner dies in response")
    void attackTriggerResolvesAfterSourceDies() {
        Permanent poisoner = addCreatureReady(player1, new AetherPoisoner());
        gd.playerEnergyCounters.put(player1.getId(), 2);
        harness.setHand(player1, List.of(new Shock()));

        declareAttackers(List.of(0));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castAndResolveInstant(player1, 0, poisoner.getId());
        harness.assertInGraveyard(player1, "Aether Poisoner");
        assertThat(countPermanents(player1, "Servo")).isZero();

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isZero();
        assertThat(countPermanents(player1, "Servo")).isEqualTo(1);
    }
}
