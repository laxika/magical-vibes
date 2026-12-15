package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.model.CostKey;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.CostPayment;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({Flameshot.class, GrizzlyBears.class, LlanowarElves.class, Mountain.class})
class FlameshotTest extends BaseCardTest {

    @Test
    @DisplayName("Deals 3 damage divided among one, two, or three target creatures")
    void dividesDamageAmongThreeCreatures() {
        Permanent first = harness.addToBattlefieldAndReturn(player2, new LlanowarElves());
        Permanent second = harness.addToBattlefieldAndReturn(player2, new LlanowarElves());
        Permanent third = harness.addToBattlefieldAndReturn(player2, new LlanowarElves());
        harness.setHand(player1, List.of(new Flameshot()));
        addManaForManaCost();

        harness.castSorcery(player1, 0, Map.of(
                first.getId(), 1,
                second.getId(), 1,
                third.getId(), 1
        ));
        harness.passBothPriorities();

        assertThat(harness.getGameData().playerBattlefields.get(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("Cannot choose more than three target creatures")
    void cannotChooseMoreThanThreeTargetCreatures() {
        Permanent first = harness.addToBattlefieldAndReturn(player2, new LlanowarElves());
        Permanent second = harness.addToBattlefieldAndReturn(player2, new LlanowarElves());
        Permanent third = harness.addToBattlefieldAndReturn(player2, new LlanowarElves());
        Permanent fourth = harness.addToBattlefieldAndReturn(player2, new LlanowarElves());
        harness.setHand(player1, List.of(new Flameshot()));
        addManaForManaCost();

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, Map.of(
                first.getId(), 1,
                second.getId(), 1,
                third.getId(), 1,
                fourth.getId(), 0
        ))).isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Can divide damage unevenly among two target creatures")
    void dividesDamageUnevenlyAmongTwoCreatures() {
        Permanent receivesTwo = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent receivesOne = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new Flameshot()));
        addManaForManaCost();

        harness.castSorcery(player1, 0, Map.of(
                receivesTwo.getId(), 2,
                receivesOne.getId(), 1
        ));
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId()))
                .contains(receivesOne)
                .doesNotContain(receivesTwo);
        assertThat(receivesOne.getMarkedDamage()).isEqualTo(1);
    }

    @Test
    @DisplayName("Can be cast by discarding a Mountain")
    void canBeCastByDiscardingMountain() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new Flameshot(), new Mountain()));

        castWithDiscard(Map.of(target.getId(), 3), 1);
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Flameshot");
        harness.assertInGraveyard(player1, "Mountain");
        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("Alternate cost requires discarding a Mountain")
    void alternateCostRequiresMountain() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new Flameshot(), new LlanowarElves()));

        assertThatThrownBy(() -> castWithDiscard(Map.of(target.getId(), 3), 1))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void cannotTargetPlayer() {
        harness.setHand(player1, List.of(new Flameshot()));
        addManaForManaCost();

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, Map.of(player2.getId(), 3)))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void damageAssignmentsMustSumToThree() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new Flameshot()));
        addManaForManaCost();

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, Map.of(target.getId(), 2)))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void cannotAssignZeroDamageToATarget() {
        Permanent first = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent second = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new Flameshot()));
        addManaForManaCost();

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, Map.of(
                first.getId(), 3, second.getId(), 0)))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void cannotCastWithoutTargets() {
        harness.setHand(player1, List.of(new Flameshot()));
        addManaForManaCost();

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, Map.<UUID, Integer>of()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void cannotTargetANoncreaturePermanent() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new Mountain());
        harness.setHand(player1, List.of(new Flameshot()));
        addManaForManaCost();

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, Map.of(target.getId(), 3)))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void doesNotRedistributeDamageWhenOneTargetLeaves() {
        Permanent removed = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent remaining = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new Flameshot()));
        addManaForManaCost();

        harness.castSorcery(player1, 0, Map.of(removed.getId(), 2, remaining.getId(), 1));
        gd.playerBattlefields.get(player2.getId()).remove(removed);
        gd.playerGraveyards.get(player2.getId()).add(removed.getCard());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId())).containsExactly(remaining);
        assertThat(remaining.getMarkedDamage()).isEqualTo(1);
        harness.assertInGraveyard(player1, "Flameshot");
    }

    @Test
    void canTargetItsControllersCreature() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new Flameshot()));
        addManaForManaCost();

        harness.castSorcery(player1, 0, Map.of(target.getId(), 3));
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        harness.assertInGraveyard(player1, "Grizzly Bears");
    }
    private void addManaForManaCost() {
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
    }

    private void castWithDiscard(Map<UUID, Integer> damageAssignments, int discardHandCardIndex) {
        gs.playCard(gd, player1, CastRequest.forCard(0).damageAssignments(damageAssignments)
                .forceAlternateCost(true)
                .pay(CostPayment.handCard(CostKey.alternativeCost(0), discardHandCardIndex)).build());
    }
}
