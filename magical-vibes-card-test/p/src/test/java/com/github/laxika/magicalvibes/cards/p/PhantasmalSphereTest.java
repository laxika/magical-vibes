package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed(PhantasmalSphere.class)
class PhantasmalSphereTest extends BaseCardTest {

    @Test
    @DisplayName("Upkeep adds a +1/+1 counter and the sphere survives when the upkeep cost is paid")
    void payingUpkeepKeepsSphere() {
        giveManaSource(player1);
        Permanent sphere = harness.addToBattlefieldAndReturn(player1, new PhantasmalSphere());

        advanceToUpkeep(player1);
        harness.passBothPriorities();

        assertThat(sphere.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);

        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(sphere);
    }

    @Test
    @DisplayName("Declining the upkeep cost sacrifices the sphere and gives an opponent an X/X flying Orb")
    void decliningUpkeepSacrificesAndGivesOrb() {
        giveManaSource(player1);
        Permanent sphere = harness.addToBattlefieldAndReturn(player1, new PhantasmalSphere());
        sphere.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);

        advanceToUpkeep(player1);
        harness.passBothPriorities();

        // Third counter goes on before the payment is sized, so the cost is {3}.
        assertThat(sphere.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);

        harness.handleMayAbilityChosen(player1, false);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds())
                .containsExactly(player2.getId());
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(sphere);

        Permanent orb = gd.playerBattlefields.get(player2.getId()).stream()
                .filter(p -> p.getCard().getName().equals("Orb"))
                .findFirst().orElseThrow();
        assertThat(orb.getCard().getColor()).isEqualTo(CardColor.BLUE);
        assertThat(orb.getCard().getSubtypes()).containsExactly(CardSubtype.ORB);
        assertThat(orb.getCard().getKeywords()).contains(Keyword.FLYING);
        assertThat(gqs.getEffectivePower(gd, orb)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, orb)).isEqualTo(3);
    }

    @Test
    void payingUpkeepScalesWithCounters() {
        giveManaSource(player1);
        Permanent sphere = harness.addToBattlefieldAndReturn(player1, new PhantasmalSphere());
        sphere.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        advanceToUpkeep(player1);
        harness.passBothPriorities();
        assertThat(sphere.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.handleMayAbilityChosen(player1, true);
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(sphere);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    void opponentsUpkeepDoesNotAddCounters() {
        Permanent sphere = harness.addToBattlefieldAndReturn(player1, new PhantasmalSphere());

        advanceToUpkeep(player2);

        assertThat(sphere.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(sphere);
    }

    @Test
    void returningToHandCreatesOrbUsingOnlyPlusOneCounters() {
        Permanent sphere = harness.addToBattlefieldAndReturn(player1, new PhantasmalSphere());
        sphere.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        sphere.setCounterCount(CounterType.AGE, 4);

        harness.inMutationScope(() ->
                harness.getPermanentRemovalService().removePermanentToHand(gd, sphere));
        queueLeaveTriggerTarget();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds())
                .containsExactly(player2.getId());
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();

        harness.assertInHand(player1, "Phantasmal Sphere");
        assertThat(gd.playerBattlefields.get(player2.getId())).singleElement().satisfies(orb -> {
            assertThat(orb.getCard().getName()).isEqualTo("Orb");
            assertThat(gqs.getEffectivePower(gd, orb)).isEqualTo(2);
            assertThat(gqs.getEffectiveToughness(gd, orb)).isEqualTo(2);
        });
    }

    @Test
    void exilingOpponentControlledSphereGivesOrbToItsOpponent() {
        Permanent sphere = harness.addToBattlefieldAndReturn(player2, new PhantasmalSphere());
        sphere.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 3);

        harness.inMutationScope(() ->
                harness.getPermanentRemovalService().removePermanentToExile(gd, sphere));
        queueLeaveTriggerTarget();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds())
                .containsExactly(player1.getId());
        harness.handlePermanentChosen(player2, player1.getId());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
        assertThat(gd.playerBattlefields.get(player1.getId())).singleElement().satisfies(orb -> {
            assertThat(orb.getCard().getName()).isEqualTo("Orb");
            assertThat(gqs.getEffectivePower(gd, orb)).isEqualTo(3);
            assertThat(gqs.getEffectiveToughness(gd, orb)).isEqualTo(3);
        });
    }

    @Test
    void leavingWithoutCountersCreatesOrbThatDiesImmediately() {
        Permanent sphere = harness.addToBattlefieldAndReturn(player1, new PhantasmalSphere());

        harness.inMutationScope(() ->
                harness.getPermanentRemovalService().removePermanentToHand(gd, sphere));
        queueLeaveTriggerTarget();
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();

        harness.assertInHand(player1, "Phantasmal Sphere");
        assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
        assertThat(gd.gameLog).anySatisfy(log ->
                assertThat(log.plainText()).contains("0/0 Blue Orb creature token enters the battlefield"));
    }

    private void queueLeaveTriggerTarget() {
        harness.inMutationScope(() ->
                harness.getTriggeredAbilityQueueService().beginStackDoorChoices(gd));
    }

    @Test
    @DisplayName("With the Sphere gone before its trigger resolves, the payment is still offered for its last counters (CR 608.2h)")
    void paymentIsOfferedAfterTheSphereLeaves() {
        Permanent sphere = harness.addToBattlefieldAndReturn(player1, new PhantasmalSphere());
        sphere.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);

        advanceToUpkeep(player1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToGraveyard(gd, sphere));
        resolveAllTriggers();

        for (int step = 0; step < 4 && gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class) == null;
                step++) {
            if (gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class) != null) {
                harness.handlePermanentChosen(player1, player2.getId());
            }
            harness.passBothPriorities();
        }
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).description().renderPublic())
                .isEqualTo("Pay {2}?");
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isZero();
    }
}
