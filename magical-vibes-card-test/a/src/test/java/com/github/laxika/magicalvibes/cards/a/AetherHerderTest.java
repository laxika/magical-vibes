package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.l.LeaveInTheDust;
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

@CardUsed({AetherHerder.class, LeaveInTheDust.class})
class AetherHerderTest extends BaseCardTest {

    @Test
    @DisplayName("Entering gives its controller two energy counters")
    void entersWithTwoEnergyCounters() {
        harness.setHand(player1, List.of(new AetherHerder()));
        harness.addMana(player1, ManaColor.GREEN, 4);

        harness.castCreature(player1, 0);
        resolveAllTriggers();

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(2);
    }

    @Test
    @DisplayName("Paying two energy as it attacks creates a 1/1 colorless Servo artifact creature token")
    void mayPayEnergyOnAttackToCreateServo() {
        addCreatureReady(player1, new AetherHerder());
        gd.playerEnergyCounters.put(player1.getId(), 2);

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isZero();
        Permanent servo = findPermanent(player1, "Servo");
        assertThat(countPermanents(player1, "Servo")).isEqualTo(1);
        assertThat(servo.getCard().isToken()).isTrue();
        assertThat(servo.getCard().getSubtypes()).contains(CardSubtype.SERVO);
        assertThat(servo.getCard().hasType(CardType.ARTIFACT)).isTrue();
        assertThat(servo.getCard().hasType(CardType.CREATURE)).isTrue();
        assertThat(servo.getCard().getColors()).isEmpty();
        assertThat(servo.isTapped()).isFalse();
        assertThat(servo.isAttacking()).isFalse();
        assertThat(gqs.getEffectivePower(gd, servo)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, servo)).isEqualTo(1);
    }

    @Test
    @DisplayName("Declining the payment keeps the energy and creates no Servo")
    void decliningEnergyPaymentCreatesNoServo() {
        addCreatureReady(player1, new AetherHerder());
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
    @DisplayName("Creates no Servo when its controller has no energy")
    void cannotPayEnergyWithoutTwoEnergyCounters() {
        addCreatureReady(player1, new AetherHerder());

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
        resolveAllTriggers();

        assertThat(gd.playerEnergyCounters.getOrDefault(player1.getId(), 0)).isZero();
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .noneMatch(permanent -> permanent.getCard().isToken());
    }

    @Test
    @DisplayName("One energy can't be paid as a partial payment, and an opponent's energy doesn't help")
    void oneEnergyCannotBePaidAsPartialPayment() {
        addCreatureReady(player1, new AetherHerder());
        gd.playerEnergyCounters.put(player1.getId(), 1);
        gd.playerEnergyCounters.put(player2.getId(), 4);

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
        resolveAllTriggers();

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(1);
        assertThat(gd.playerEnergyCounters.get(player2.getId())).isEqualTo(4);
        assertThat(countPermanents(player1, "Servo")).isZero();
        assertThat(countPermanents(player2, "Servo")).isZero();
    }

    @Test
    @DisplayName("Energy gained after the attack can pay, and only two is paid for a single Servo")
    void paymentUsesEnergyAvailableAtResolutionRatherThanAtAttack() {
        addCreatureReady(player1, new AetherHerder());

        declareAttackers(List.of(0));
        gd.playerEnergyCounters.put(player1.getId(), 5);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(3);
        assertThat(countPermanents(player1, "Servo")).isEqualTo(1);
        assertThat(countPermanents(player2, "Servo")).isZero();
    }

    @Test
    @DisplayName("Losing energy before the trigger resolves prevents the payment")
    void losingEnergyBeforeResolutionPreventsPayment() {
        addCreatureReady(player1, new AetherHerder());
        gd.playerEnergyCounters.put(player1.getId(), 2);

        declareAttackers(List.of(0));
        gd.playerEnergyCounters.put(player1.getId(), 1);
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
        resolveAllTriggers();

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(1);
        assertThat(countPermanents(player1, "Servo")).isZero();
    }

    @Test
    @DisplayName("Entering adds to its controller's existing energy and gives an opponent none")
    void enteringAddsEnergyOnlyToController() {
        gd.playerEnergyCounters.put(player1.getId(), 3);
        gd.playerEnergyCounters.put(player2.getId(), 1);
        harness.setHand(player1, List.of(new AetherHerder()));
        harness.addMana(player1, ManaColor.GREEN, 4);

        harness.castCreature(player1, 0);
        resolveAllTriggers();

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(5);
        assertThat(gd.playerEnergyCounters.get(player2.getId())).isEqualTo(1);
        assertThat(countPermanents(player1, "Servo")).isZero();
    }

    @Test
    @DisplayName("Two attacking Aether Herders can't both be paid for with the same two energy")
    void twoHerdersCannotSpendTheSameEnergy() {
        addCreatureReady(player1, new AetherHerder());
        addCreatureReady(player1, new AetherHerder());
        gd.playerEnergyCounters.put(player1.getId(), 2);

        declareAttackers(List.of(0, 1));
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();
        if (gd.interaction.isAwaitingInput()) {
            harness.handleMayAbilityChosen(player1, true);
            resolveAllTriggers();
        }

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isZero();
        assertThat(countPermanents(player1, "Servo")).isEqualTo(1);
    }

    @Test
    @DisplayName("The payment can still be made after Aether Herder leaves the battlefield")
    void attackTriggerResolvesAfterHerderLeaves() {
        Permanent herder = addCreatureReady(player1, new AetherHerder());
        gd.playerEnergyCounters.put(player1.getId(), 2);

        declareAttackers(List.of(0));
        harness.setHand(player1, List.of(new LeaveInTheDust()));
        harness.addMana(player1, ManaColor.BLUE, 4);
        harness.castAndResolveInstant(player1, 0, herder.getId());
        harness.assertNotOnBattlefield(player1, "Aether Herder");
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, true);
        resolveAllTriggers();

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isZero();
        assertThat(countPermanents(player1, "Servo")).isEqualTo(1);
    }

    @Test
    @DisplayName("The attacking controller pays their own energy and gets the Servo")
    void attackingControllerPaysAndGetsServo() {
        addCreatureReady(player2, new AetherHerder());
        gd.playerEnergyCounters.put(player1.getId(), 4);
        gd.playerEnergyCounters.put(player2.getId(), 3);

        declareAttackers(player2, List.of(0));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, true);
        resolveAllTriggers();

        assertThat(gd.playerEnergyCounters.get(player1.getId())).isEqualTo(4);
        assertThat(gd.playerEnergyCounters.get(player2.getId())).isEqualTo(1);
        assertThat(countPermanents(player1, "Servo")).isZero();
        assertThat(countPermanents(player2, "Servo")).isEqualTo(1);
    }
}
