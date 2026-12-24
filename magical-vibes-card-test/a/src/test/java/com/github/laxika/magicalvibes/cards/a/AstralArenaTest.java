package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.b.BerserkersOfBloodRidge;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HeroOfBladehold;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.r.RelentlessAssault;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.planar.PlanarObject;
import com.github.laxika.magicalvibes.model.planar.PlanechaseState;
import com.github.laxika.magicalvibes.model.rules.AttackHistory;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.service.planar.PlanechaseService;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AstralArena.class, GrizzlyBears.class, HillGiant.class, HeroOfBladehold.class, RelentlessAssault.class,
        BerserkersOfBloodRidge.class})
class AstralArenaTest extends BaseCardTest {

    private PlanechaseService planar;

    @BeforeEach
    void preparePlane() {
        planar = GameTestEngineContext.get().getBean(PlanechaseService.class);
        gd.planechase = new PlanechaseState();
        gd.planechase.controllerId = player1.getId();
        gd.planechase.faceUp.add(new PlanarObject(new AstralArena(), gd.nextTimestamp()));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
    }

    @Test
    @DisplayName("Two creatures can't be declared as attackers in the same combat")
    void allowsNoMoreThanOneAttacker() {
        addCreatureReady(player1, new GrizzlyBears());
        addCreatureReady(player1, new GrizzlyBears());

        assertThatThrownBy(() -> declareAttackers(player1, List.of(0, 1)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("No more than 1 creature can attack");
    }

    @Test
    @DisplayName("Two creatures can't be declared as blockers in the same combat")
    void allowsNoMoreThanOneBlocker() {
        addCreatureReady(player1, new GrizzlyBears());
        addCreatureReady(player2, new GrizzlyBears());
        addCreatureReady(player2, new GrizzlyBears());
        declareAttackersAndPrepareBlockers(List.of(0));

        assertThatThrownBy(() -> gs.declareBlockers(gd, player2, List.of(
                new BlockerAssignment(0, 0),
                new BlockerAssignment(1, 0))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("No more than 1 distinct creature can block each combat");
    }

    @Test
    @DisplayName("Chaos kills each player's creatures with toughness 2")
    void chaosDealsTwoDamageToEachCreature() {
        Permanent ownCreature = addCreatureReady(player1, new GrizzlyBears());
        Permanent opposingCreature = addCreatureReady(player2, new GrizzlyBears());

        harness.inMutationScope(() -> planar.chaos(gd));
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(ownCreature);
        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(opposingCreature);
        harness.assertInGraveyard(player1, "Grizzly Bears");
        harness.assertInGraveyard(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("One attacker and one blocker are legal when each player has several creatures")
    void allowsOneAttackerAndOneBlocker() {
        addCreatureReady(player1, new GrizzlyBears());
        addCreatureReady(player1, new GrizzlyBears());
        addCreatureReady(player2, new GrizzlyBears());
        addCreatureReady(player2, new GrizzlyBears());

        assertThatCode(() -> declareAttackersAndPrepareBlockers(List.of(0)))
                .doesNotThrowAnyException();
        assertThatCode(() -> gs.declareBlockers(gd, player2,
                List.of(new BlockerAssignment(0, 0))))
                .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("The attacker limit also applies to the player who isn't the planar controller")
    void limitsAttackersForTheOtherPlayer() {
        addCreatureReady(player2, new GrizzlyBears());
        addCreatureReady(player2, new GrizzlyBears());

        assertThatThrownBy(() -> declareAttackers(player2, List.of(0, 1)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("No more than 1 creature can attack");
    }

    @Test
    @DisplayName("Chaos marks exactly 2 damage on each creature and deals none to players")
    void chaosMarksExactlyTwoDamageWithoutDamagingPlayers() {
        Permanent ownCreature = addCreatureReady(player1, new HillGiant());
        Permanent opposingCreature = addCreatureReady(player2, new HillGiant());
        harness.setLife(player1, 17);
        harness.setLife(player2, 13);

        harness.inMutationScope(() -> planar.chaos(gd));
        harness.withAutoStop(TurnStep.PRECOMBAT_MAIN, this::resolveAllTriggers);

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(ownCreature);
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(opposingCreature);
        assertThat(ownCreature.getMarkedDamage()).isEqualTo(2);
        assertThat(opposingCreature.getMarkedDamage()).isEqualTo(2);
        harness.assertLife(player1, 17);
        harness.assertLife(player2, 13);
    }

    @Test
    @DisplayName("The chaos ability still deals its damage after the plane leaves")
    void chaosStillResolvesAfterThePlaneLeaves() {
        Permanent creature = addCreatureReady(player2, new GrizzlyBears());

        harness.inMutationScope(() -> planar.chaos(gd));
        gd.planechase.faceUp.clear();
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(creature);
        harness.assertInGraveyard(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("Creatures put onto the battlefield attacking aren't stopped by the attacker limit")
    void doesNotAffectCreaturesEnteringAttacking() {
        Permanent hero = addCreatureReady(player1, new HeroOfBladehold());

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            declareAttackers(List.of(0));
            resolveAllTriggers();
        });

        assertThat(hero.isAttacking()).isTrue();
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(permanent -> permanent.getCard().isToken())
                .hasSize(2)
                .allMatch(Permanent::isAttacking);
    }

    @Test
    @DisplayName("A different creature can attack in an additional combat, but still only one")
    void limitIsCountedForEachCombatSeparately() {
        addCreatureReady(player1, new GrizzlyBears());
        Permanent secondAttacker = addCreatureReady(player1, new GrizzlyBears());
        declareAttackers(List.of(0));
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.castFromHand(player1, new RelentlessAssault(), "{2}{R}{R}");
        harness.passBothPriorities();
        gs.advanceStep(gd);
        assertThat(gd.currentStep).isEqualTo(TurnStep.BEGINNING_OF_COMBAT);

        assertThatThrownBy(() -> declareAttackers(List.of(0, 1)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("No more than 1 creature can attack");
        assertThatCode(() -> declareAttackers(List.of(1))).doesNotThrowAnyException();
        assertThat(AttackHistory.creatureAttacked(gd.turnHistory(), secondAttacker.getId())).isTrue();
    }

    @Test
    @DisplayName("Of two creatures that attack each combat if able, exactly one must attack and either may")
    void onlyOneForcedAttackerAttacks() {
        addCreatureReady(player1, new BerserkersOfBloodRidge());
        addCreatureReady(player1, new BerserkersOfBloodRidge());

        assertThatThrownBy(() -> declareAttackers(List.of()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("must attack");
        assertThatThrownBy(() -> declareAttackers(List.of(0, 1)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("No more than 1 creature can attack");
        assertThatCode(() -> declareAttackers(List.of(1))).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("Once the plane is no longer face up, several creatures can attack and block")
    void limitsEndWhenThePlaneLeaves() {
        addCreatureReady(player1, new GrizzlyBears());
        addCreatureReady(player1, new GrizzlyBears());
        addCreatureReady(player2, new GrizzlyBears());
        addCreatureReady(player2, new GrizzlyBears());
        gd.planechase.faceUp.clear();

        assertThatCode(() -> declareAttackersAndPrepareBlockers(List.of(0, 1))).doesNotThrowAnyException();
        assertThatCode(() -> gs.declareBlockers(gd, player2, List.of(
                new BlockerAssignment(0, 0),
                new BlockerAssignment(1, 1)))).doesNotThrowAnyException();
    }
}
