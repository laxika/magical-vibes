package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.u.Unsummon;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({RavenousTyrannosaurus.class, GrizzlyBears.class, Unsummon.class})
class RavenousTyrannosaurusTest extends BaseCardTest {

    @Test
    @DisplayName("Devour 3 puts three +1/+1 counters on it per sacrificed creature")
    void devourPutsCountersOnEntry() {
        Permanent fodderA = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent fodderB = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.castFromHand(player1, new RavenousTyrannosaurus(), "{4}{R}{G}");
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MultiPermanentChoice.class);
        harness.handleMultiplePermanentsChosen(player1, List.of(fodderA.getId(), fodderB.getId()));

        Permanent tyrannosaurus = findPermanent(player1, "Ravenous Tyrannosaurus");
        assertThat(tyrannosaurus.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(6);
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .noneMatch(permanent -> permanent.getId().equals(fodderA.getId())
                        || permanent.getId().equals(fodderB.getId()));
    }

    @Test
    @DisplayName("Attacking deals its power to another creature and excess to that creature's controller")
    void attackDealsExcessDamageToController() {
        addCreatureReady(player1, new RavenousTyrannosaurus());
        Permanent target = addCreatureReady(player2, new GrizzlyBears());
        harness.setLife(player2, 20);

        declareAttackers(List.of(0));
        harness.handleMultiplePermanentsChosen(player1, List.of(target.getId()));
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId()))
                .noneMatch(permanent -> permanent.getId().equals(target.getId()));
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(10);
    }

    @Test
    @DisplayName("The attack target is optional")
    void attackCanDeclineTarget() {
        addCreatureReady(player1, new RavenousTyrannosaurus());
        Permanent target = addCreatureReady(player2, new GrizzlyBears());

        declareAttackers(List.of(0));
        harness.handleMultiplePermanentsChosen(player1, List.of());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId())).contains(target);
        assertThat(target.getMarkedDamage()).isZero();
    }

    @Test
    @DisplayName("The attack trigger cannot target Ravenous Tyrannosaurus itself")
    void attackCannotTargetItself() {
        Permanent tyrannosaurus = addCreatureReady(player1, new RavenousTyrannosaurus());
        addCreatureReady(player2, new GrizzlyBears());

        declareAttackers(List.of(0));

        assertThatThrownBy(() -> harness.handleMultiplePermanentsChosen(player1, List.of(tyrannosaurus.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Returned to hand before its attack trigger resolves, it still deals damage equal to its last-known power")
    void leavingBeforeTheTriggerResolvesDealsItsLastKnownPower() {
        Permanent tyrannosaurus = addCreatureReady(player1, new RavenousTyrannosaurus());
        Permanent target = addCreatureReady(player2, new GrizzlyBears());
        harness.setLife(player2, 20);

        declareAttackers(List.of(0));
        harness.handleMultiplePermanentsChosen(player1, List.of(target.getId()));
        harness.setHand(player1, List.of(new Unsummon()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castAndResolveInstant(player1, 0, tyrannosaurus.getId());
        harness.assertInHand(player1, "Ravenous Tyrannosaurus");
        harness.passBothPriorities();

        // It deals 6 as it last existed (CR 608.2h): 2 lethal to the 2/2, the 4 excess to its controller.
        assertThat(gd.playerBattlefields.get(player2.getId()))
                .noneMatch(permanent -> permanent.getId().equals(target.getId()));
        harness.assertLife(player2, 16);
    }

}
