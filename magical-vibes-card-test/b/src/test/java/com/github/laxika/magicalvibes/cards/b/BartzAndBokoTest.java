package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.a.AirElemental;
import com.github.laxika.magicalvibes.cards.a.AvenInitiate;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.n.NerivHeartOfTheStorm;
import com.github.laxika.magicalvibes.cards.u.Unsummon;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({BartzAndBoko.class, AvenInitiate.class, AirElemental.class, GrizzlyBears.class,
        NerivHeartOfTheStorm.class, Unsummon.class})
class BartzAndBokoTest extends BaseCardTest {

    @Test
    @DisplayName("Affinity for Birds reduces Bartz and Boko's generic mana cost")
    void affinityForBirdsReducesGenericCost() {
        harness.addToBattlefield(player1, new AvenInitiate());
        harness.setHand(player1, List.of(new BartzAndBoko()));
        harness.addMana(player1, ManaColor.GREEN, 4);

        harness.castCreature(player1, 0);

        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("Other Birds deal their power as damage to the targeted opposing creature")
    void otherBirdsDealPowerDamageToTargetCreature() {
        Permanent bird = harness.addToBattlefieldAndReturn(player1, new AvenInitiate());
        harness.addToBattlefield(player1, new GrizzlyBears());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new AirElemental());
        harness.setHand(player1, List.of(new BartzAndBoko()));
        harness.addMana(player1, ManaColor.GREEN, 4);

        harness.castCreature(player1, 0, target.getId());

        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(target.getMarkedDamage()).isEqualTo(gqs.getEffectivePower(gd, bird));
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(target);
    }

    @Test
    @DisplayName("The ETB cannot target a creature controlled by Bartz and Boko's controller")
    void etbCannotTargetOwnCreature() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new AirElemental());
        harness.setHand(player1, List.of(new BartzAndBoko()));
        harness.addMana(player1, ManaColor.GREEN, 5);

        assertThatThrownBy(() -> harness.castCreature(player1, 0, target.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("creature an opponent controls");
    }

    @Test
    @DisplayName("The other Birds still deal damage after Bartz and Boko leaves the battlefield")
    void birdsDealDamageAfterSourceLeaves() {
        harness.addToBattlefield(player1, new AvenInitiate());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new AirElemental());
        harness.setHand(player1, List.of(new BartzAndBoko()));
        harness.addMana(player1, ManaColor.GREEN, 4);

        harness.castCreature(player1, 0, target.getId());
        harness.passBothPriorities();
        harness.setHand(player1, List.of(new Unsummon()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castAndResolveInstant(player1, 0, harness.getPermanentId(player1, "Bartz and Boko"));
        harness.assertNotOnBattlefield(player1, "Bartz and Boko");
        assertThat(target.getMarkedDamage()).isZero();
        harness.passBothPriorities();

        assertThat(target.getMarkedDamage()).isEqualTo(3);
    }

    @Test
    @DisplayName("A Bird that left the battlefield before the trigger resolves deals no damage")
    void birdThatLeftDealsNoDamage() {
        Permanent bird = harness.addToBattlefieldAndReturn(player1, new AvenInitiate());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new AirElemental());
        harness.setHand(player1, List.of(new BartzAndBoko()));
        harness.addMana(player1, ManaColor.GREEN, 4);

        harness.castCreature(player1, 0, target.getId());
        harness.passBothPriorities();
        harness.setHand(player1, List.of(new Unsummon()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castAndResolveInstant(player1, 0, bird.getId());
        harness.assertNotOnBattlefield(player1, "Aven Initiate");
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(target.getMarkedDamage()).isZero();
    }

    @Test
    @DisplayName("Affinity doesn't count an opponent's Birds or your non-Bird creatures")
    void affinityDoesNotCountOpposingBirdsOrOwnNonBirds() {
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.addToBattlefield(player2, new AvenInitiate());
        harness.setHand(player1, List.of(new BartzAndBoko()));
        harness.addMana(player1, ManaColor.GREEN, 4);

        assertThatThrownBy(() -> harness.castCreature(player1, 0))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Affinity can reduce the whole generic cost, leaving only the green mana")
    void affinityCanRemoveAllGenericMana() {
        for (int i = 0; i < 4; i++) {
            harness.addToBattlefield(player1, new AvenInitiate());
        }
        harness.setHand(player1, List.of(new BartzAndBoko()));
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.castCreature(player1, 0);

        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("Affinity can't reduce the green mana in the cost")
    void affinityCannotRemoveColoredMana() {
        for (int i = 0; i < 4; i++) {
            harness.addToBattlefield(player1, new AvenInitiate());
        }
        harness.setHand(player1, List.of(new BartzAndBoko()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.castCreature(player1, 0))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Bartz and Boko deals no damage itself when you control no other Bird")
    void noOtherBirdsMeansNoDamage() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new AirElemental());
        harness.setHand(player1, List.of(new BartzAndBoko()));
        harness.addMana(player1, ManaColor.GREEN, 5);

        harness.castCreature(player1, 0, target.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(target.getMarkedDamage()).isZero();
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(target);
    }

    @Test
    @DisplayName("A Bird that enters while the trigger is on the stack deals damage too")
    void birdsAreDeterminedWhenTheTriggerResolves() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new AirElemental());
        harness.setHand(player1, List.of(new BartzAndBoko()));
        harness.addMana(player1, ManaColor.GREEN, 5);

        harness.castCreature(player1, 0, target.getId());
        harness.passBothPriorities();
        harness.enterBattlefieldAndReturn(player1, new AvenInitiate());
        harness.passBothPriorities();

        assertThat(target.getMarkedDamage()).isEqualTo(3);
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(target);
    }

    @Test
    @DisplayName("Each Bird deals damage equal to its power as the trigger resolves")
    void birdPowerIsDeterminedWhenTheTriggerResolves() {
        Permanent bird = harness.addToBattlefieldAndReturn(player1, new AvenInitiate());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new NerivHeartOfTheStorm());
        harness.setHand(player1, List.of(new BartzAndBoko()));
        harness.addMana(player1, ManaColor.GREEN, 4);

        harness.castCreature(player1, 0, target.getId());
        harness.passBothPriorities();
        bird.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        harness.passBothPriorities();

        assertThat(target.getMarkedDamage()).isEqualTo(4);
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(target);
    }

    @Test
    @DisplayName("Several Birds each deal their damage to the same target")
    void multipleBirdsEachDealDamageToTheSameTarget() {
        harness.addToBattlefield(player1, new AvenInitiate());
        harness.addToBattlefield(player1, new AvenInitiate());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new NerivHeartOfTheStorm());
        harness.setHand(player1, List.of(new BartzAndBoko()));
        harness.addMana(player1, ManaColor.GREEN, 3);

        harness.castCreature(player1, 0, target.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(target.getMarkedDamage()).isEqualTo(6);
        harness.assertInGraveyard(player2, "Neriv, Heart of the Storm");
        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(target);
    }

    @Test
    @CardUsed({BartzAndBoko.class, AvenInitiate.class, AirElemental.class, NerivHeartOfTheStorm.class})
    @DisplayName("The Birds, not Bartz and Boko, are the sources of the damage for damage doubling")
    void damageMultipliersUseEachBirdRatherThanBartzAndBokoAsTheSource() {
        harness.addToBattlefield(player1, new NerivHeartOfTheStorm());
        harness.addToBattlefield(player1, new AvenInitiate());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new AirElemental());
        harness.setHand(player1, List.of(new BartzAndBoko()));
        harness.addMana(player1, ManaColor.GREEN, 4);

        harness.castCreature(player1, 0, target.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(target.getMarkedDamage()).isEqualTo(3);
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(target);
    }
}
