package com.github.laxika.magicalvibes.cards.j;

import com.github.laxika.magicalvibes.cards.d.DeathcurseOgre;
import com.github.laxika.magicalvibes.cards.h.HumbleBudoka;
import com.github.laxika.magicalvibes.cards.r.RendSpirit;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({JuganTheRisingStar.class, RendSpirit.class, DeathcurseOgre.class, HumbleBudoka.class})
class JuganTheRisingStarTest extends BaseCardTest {

    @Test
    @DisplayName("On death, distributes five +1/+1 counters among the chosen creatures")
    void deathDistributesFiveCounters() {
        Permanent jugan = addCreatureReady(player1, new JuganTheRisingStar());
        jugan.tap();
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new DeathcurseOgre());
        Permanent giant = harness.addToBattlefieldAndReturn(player1, new DeathcurseOgre());

        harness.declareDivision(Map.of(bears.getId(), 3, giant.getId(), 2));

        killJugan(jugan);

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
        assertThat(giant.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    @Test
    @DisplayName("Counters may go on creatures an opponent controls")
    void deathDistributesToOpponentCreatures() {
        Permanent jugan = addCreatureReady(player1, new JuganTheRisingStar());
        jugan.tap();
        Permanent ownBears = harness.addToBattlefieldAndReturn(player1, new DeathcurseOgre());
        Permanent oppGiant = harness.addToBattlefieldAndReturn(player2, new DeathcurseOgre());

        harness.declareDivision(Map.of(ownBears.getId(), 1, oppGiant.getId(), 4));

        killJugan(jugan);

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(ownBears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(oppGiant.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(4);
        assertThat(gqs.getEffectivePower(gd, oppGiant)).isEqualTo(7);
    }

    @Test
    @DisplayName("The distribution is optional — declining places no counters")
    void deathDistributeCanBeDeclined() {
        Permanent jugan = addCreatureReady(player1, new JuganTheRisingStar());
        jugan.tap();
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new DeathcurseOgre());

        harness.declareDivision(Map.of(bears.getId(), 5));

        killJugan(jugan);

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("The controller chooses the targets and the division as the ability goes on the stack")
    void controllerChoosesTargetsAndDivisionAsTheAbilityGoesOnTheStack() {
        Permanent jugan = addCreatureReady(player1, new JuganTheRisingStar());
        jugan.tap();
        Permanent ownOgre = harness.addToBattlefieldAndReturn(player1, new DeathcurseOgre());
        Permanent oppOgre = harness.addToBattlefieldAndReturn(player2, new DeathcurseOgre());

        killJugan(jugan);

        PendingInteraction.MultiPermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(choice.playerId()).isEqualTo(player1.getId());
        assertThat(choice.validIds()).contains(ownOgre.getId(), oppOgre.getId());
        harness.handleMultiplePermanentsChosen(player1, List.of(ownOgre.getId(), oppOgre.getId()));
        harness.handleListChoice(player1, "3");
        harness.handleListChoice(player1, "2");
        assertThat(gd.stack.getFirst().getDamageAssignments())
                .containsEntry(ownOgre.getId(), 3).containsEntry(oppOgre.getId(), 2);

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(ownOgre.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
        assertThat(oppOgre.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    @Test
    @DisplayName("Shrouded creatures are not legal targets")
    void deathDistributeDoesNotAffectShroudedCreature() {
        Permanent jugan = addCreatureReady(player1, new JuganTheRisingStar());
        jugan.tap();
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new DeathcurseOgre());
        Permanent shroudedBudoka = harness.addToBattlefieldAndReturn(player1, new HumbleBudoka());

        harness.declareDivision(Map.of(bears.getId(), 3, shroudedBudoka.getId(), 2));

        assertThatThrownBy(() -> {
            killJugan(jugan);
            harness.passBothPriorities();
            harness.handleMayAbilityChosen(player1, true);
        }).isInstanceOf(RuntimeException.class);

        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(shroudedBudoka.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("A distribution announced at death cannot be redirected during resolution")
    void deathDistributionIsLockedBeforeResolution() {
        Permanent jugan = addCreatureReady(player1, new JuganTheRisingStar());
        Permanent originalRecipient = harness.addToBattlefieldAndReturn(player1, new DeathcurseOgre());
        Permanent otherRecipient = harness.addToBattlefieldAndReturn(player1, new DeathcurseOgre());
        harness.declareDivision(Map.of(originalRecipient.getId(), 5));

        killJugan(jugan);

        harness.declareDivision(Map.of(otherRecipient.getId(), 5));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(originalRecipient.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(5);
        assertThat(otherRecipient.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("A distribution totaling more than five counters is rejected")
    void deathDistributionRejectsTooManyCounters() {
        Permanent jugan = addCreatureReady(player1, new JuganTheRisingStar());
        Permanent recipient = harness.addToBattlefieldAndReturn(player1, new DeathcurseOgre());
        Permanent other = harness.addToBattlefieldAndReturn(player1, new DeathcurseOgre());
        harness.declareDivision(Map.of(recipient.getId(), 6, other.getId(), 1));

        assertThatThrownBy(() -> {
            killJugan(jugan);
            harness.passBothPriorities();
            harness.handleMayAbilityChosen(player1, true);
        }).isInstanceOf(RuntimeException.class);
        assertThat(recipient.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("A nonempty distribution totaling fewer than five counters is rejected")
    void deathDistributionRejectsTooFewCounters() {
        Permanent jugan = addCreatureReady(player1, new JuganTheRisingStar());
        Permanent recipient = harness.addToBattlefieldAndReturn(player1, new DeathcurseOgre());
        Permanent other = harness.addToBattlefieldAndReturn(player1, new DeathcurseOgre());
        harness.declareDivision(Map.of(recipient.getId(), 1, other.getId(), 3));

        assertThatThrownBy(() -> {
            killJugan(jugan);
            harness.passBothPriorities();
            harness.handleMayAbilityChosen(player1, true);
        }).isInstanceOf(RuntimeException.class);
        assertThat(recipient.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Its controller may choose no targets, and no counters are put")
    void deathMayChooseZeroTargets() {
        Permanent jugan = addCreatureReady(player1, new JuganTheRisingStar());
        jugan.tap();
        Permanent ogre = harness.addToBattlefieldAndReturn(player1, new DeathcurseOgre());

        killJugan(jugan);
        harness.handleMultiplePermanentsChosen(player1, List.of());
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.stack).isEmpty();
        assertThat(ogre.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    private void killJugan(Permanent jugan) {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player1, List.of(new RendSpirit()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castAndResolveInstant(player1, 0, jugan.getId());
    }
}
