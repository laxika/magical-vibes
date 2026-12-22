package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.p.PersistentSpecimen;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AngelicQuartermaster.class, PersistentSpecimen.class, Plains.class})
class AngelicQuartermasterTest extends BaseCardTest {

    @Test
    @DisplayName("Puts a +1/+1 counter on each of two other target creatures")
    void putsCounterOnEachOfTwoOtherTargetCreatures() {
        Permanent first = harness.addToBattlefieldAndReturn(player1, new PersistentSpecimen());
        Permanent second = harness.addToBattlefieldAndReturn(player1, new PersistentSpecimen());

        castWithTargets(List.of(first.getId(), second.getId()));
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(first.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(second.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Can enter when there is no other creature to target")
    void canEnterWithoutTargets() {
        castWithTargets(List.of());
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Angelic Quartermaster");
        harness.passBothPriorities();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Cannot target a noncreature permanent")
    void cannotTargetNonCreaturePermanent() {
        Permanent plains = harness.addToBattlefieldAndReturn(player2, new Plains());

        assertThatThrownBy(() -> castWithTargets(List.of(plains.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Cannot target itself")
    void cannotTargetItself() {
        Permanent otherCreature = harness.addToBattlefieldAndReturn(player1, new PersistentSpecimen());
        castWithoutDeclaringTargets();
        harness.passBothPriorities();

        UUID quartermasterId = harness.getPermanentId(player1, "Angelic Quartermaster");
        PendingInteraction.MultiPermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);

        assertThat(choice.validIds()).contains(otherCreature.getId()).doesNotContain(quartermasterId);
    }

    @Test
    @DisplayName("Can target only an opponent's creature and leave another creature without a counter")
    void canChooseOneOpponentsCreatureWhileLeavingAnotherUntargeted() {
        Permanent chosen = harness.addToBattlefieldAndReturn(player2, new PersistentSpecimen());
        Permanent unchosen = harness.addToBattlefieldAndReturn(player1, new PersistentSpecimen());

        castWithTargets(List.of(chosen.getId()));
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(chosen.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(unchosen.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Can choose no targets even when other creatures are available")
    void canDeclineTargetsEvenWhenOtherCreaturesAreAvailable() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new PersistentSpecimen());

        castWithoutDeclaringTargets();
        harness.passBothPriorities();
        harness.handleMultiplePermanentsChosen(player1, List.of());
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Angelic Quartermaster");
        assertThat(creature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Still puts a counter on the remaining target when the other target leaves the battlefield")
    void stillPutsCounterOnRemainingTargetWhenOneTargetLeaves() {
        Permanent removed = harness.addToBattlefieldAndReturn(player1, new PersistentSpecimen());
        Permanent remaining = harness.addToBattlefieldAndReturn(player2, new PersistentSpecimen());

        castWithTargets(List.of(removed.getId(), remaining.getId()));
        harness.passBothPriorities();
        harness.getPermanentRemovalService().removePermanentToGraveyard(gd, removed);
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Persistent Specimen");
        assertThat(remaining.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("The enters ability still resolves after Angelic Quartermaster leaves the battlefield")
    void triggerResolvesAfterQuartermasterLeavesTheBattlefield() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new PersistentSpecimen());

        castWithTargets(List.of(creature.getId()));
        harness.passBothPriorities();
        Permanent quartermaster = findPermanent(player1, "Angelic Quartermaster");
        harness.getPermanentRemovalService().removePermanentToGraveyard(gd, quartermaster);
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Angelic Quartermaster");
        assertThat(creature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Triggers when it enters without being cast and cannot target the same creature twice")
    void triggersWhenEnteringWithoutBeingCastAndCannotChooseSameCreatureTwice() {
        Permanent first = harness.addToBattlefieldAndReturn(player1, new PersistentSpecimen());
        Permanent second = harness.addToBattlefieldAndReturn(player2, new PersistentSpecimen());

        Permanent quartermaster = harness.enterBattlefieldAndReturn(player1, new AngelicQuartermaster());
        PendingInteraction.MultiPermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(choice.validIds()).containsExactlyInAnyOrder(first.getId(), second.getId());
        assertThatThrownBy(() -> harness.handleMultiplePermanentsChosen(player1,
                List.of(first.getId(), first.getId())))
                .isInstanceOf(IllegalStateException.class);

        harness.handleMultiplePermanentsChosen(player1, List.of(first.getId(), second.getId()));
        harness.passBothPriorities();

        assertThat(first.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(second.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(quartermaster.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Can target another Angelic Quartermaster, whose own enters ability doesn't trigger")
    void canTargetAnotherQuartermaster() {
        Permanent other = harness.addToBattlefieldAndReturn(player1, new AngelicQuartermaster());

        Permanent entering = harness.enterBattlefieldAndReturn(player1, new AngelicQuartermaster());
        PendingInteraction.MultiPermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(choice.validIds()).containsExactly(other.getId());

        harness.handleMultiplePermanentsChosen(player1, List.of(other.getId()));
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();

        assertThat(other.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(entering.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gd.stack).isEmpty();
    }

    private void castWithTargets(List<UUID> targetIds) {
        harness.setHand(player1, List.of(new AngelicQuartermaster()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castCreature(player1, 0, targetIds);
    }

    private void castWithoutDeclaringTargets() {
        harness.setHand(player1, List.of(new AngelicQuartermaster()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castCreature(player1, 0);
    }
}
