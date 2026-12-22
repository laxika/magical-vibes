package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.ColossalDreadmaw;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.cards.v.ValleyFlamecaller;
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

@CardUsed({AlliesAtLast.class, AvatarEnthusiasts.class, ColossalDreadmaw.class, GrizzlyBears.class,
        LlanowarElves.class, ValleyFlamecaller.class})
class AlliesAtLastTest extends BaseCardTest {

    @Test
    @DisplayName("Up to two target creatures each deal their power to an opponent creature")
    void twoTargetCreaturesDealTheirPower() {
        Permanent bear = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent elf = harness.addToBattlefieldAndReturn(player1, new LlanowarElves());
        Permanent victim = harness.addToBattlefieldAndReturn(player2, new ColossalDreadmaw());
        castAndResolve(List.of(victim.getId(), bear.getId(), elf.getId()), 3);

        assertThat(victim.getMarkedDamage()).isEqualTo(3);
    }

    @Test
    @DisplayName("The source creature group is optional")
    void allowsOneSource() {
        Permanent bear = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent victim = harness.addToBattlefieldAndReturn(player2, new ColossalDreadmaw());
        castAndResolve(List.of(victim.getId(), bear.getId()), 3);

        assertThat(victim.getMarkedDamage()).isEqualTo(2);
    }

    @Test
    @DisplayName("Affinity for Allies reduces the generic cost")
    void affinityForAlliesReducesGenericCost() {
        harness.addToBattlefield(player1, new AvatarEnthusiasts());
        harness.addToBattlefield(player1, new AvatarEnthusiasts());
        Permanent bear = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent victim = harness.addToBattlefieldAndReturn(player2, new ColossalDreadmaw());
        castAndResolve(List.of(victim.getId(), bear.getId()), 1);

        assertThat(victim.getMarkedDamage()).isEqualTo(2);
    }

    @Test
    @DisplayName("Affinity counts only Allies controlled by the spell's controller")
    void affinityCountsOnlyControlledAllies() {
        harness.addToBattlefield(player1, new AvatarEnthusiasts());
        harness.addToBattlefield(player2, new AvatarEnthusiasts());
        Permanent bear = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent victim = harness.addToBattlefieldAndReturn(player2, new ColossalDreadmaw());
        harness.setHand(player1, List.of(new AlliesAtLast()));
        harness.addMana(player1, ManaColor.GREEN, 1);

        assertThatThrownBy(() -> harness.castInstant(player1, 0,
                List.of(victim.getId(), bear.getId())))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
    }

    @Test
    @DisplayName("Only creatures you control can be chosen as sources")
    void sourcesMustBeControlled() {
        Permanent source = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent victim = harness.addToBattlefieldAndReturn(player2, new ColossalDreadmaw());
        harness.setHand(player1, List.of(new AlliesAtLast()));
        harness.addMana(player1, ManaColor.GREEN, 3);

        assertThatThrownBy(() -> harness.castInstant(player1, 0,
                List.of(victim.getId(), source.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("The damage target must be a creature an opponent controls")
    void victimMustBeOpponentCreature() {
        Permanent source = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent ownCreature = harness.addToBattlefieldAndReturn(player1, new ColossalDreadmaw());
        harness.setHand(player1, List.of(new AlliesAtLast()));
        harness.addMana(player1, ManaColor.GREEN, 3);

        assertThatThrownBy(() -> harness.castInstant(player1, 0,
                List.of(ownCreature.getId(), source.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("With no source creature chosen the spell resolves and deals no damage")
    void allowsZeroSourceCreatures() {
        Permanent victim = harness.addToBattlefieldAndReturn(player2, new ColossalDreadmaw());

        castAndResolve(List.of(victim.getId()), 3);

        assertThat(victim.getMarkedDamage()).isZero();
        harness.assertInGraveyard(player1, "Allies at Last");
    }

    @Test
    @DisplayName("The creature is the source of the damage, so its damage bonus applies")
    void appliesDamageBonusForTheCreatureDealingDamage() {
        Permanent source = harness.addToBattlefieldAndReturn(player1, new ValleyFlamecaller());
        Permanent victim = harness.addToBattlefieldAndReturn(player2, new ColossalDreadmaw());

        castAndResolve(List.of(victim.getId(), source.getId()), 3);

        assertThat(victim.getMarkedDamage()).isEqualTo(4);
    }

    @Test
    @DisplayName("A source that left deals nothing and the other still deals its damage")
    void remainingSourceDealsDamageWhenOtherSourceLeaves() {
        Permanent bear = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent elf = harness.addToBattlefieldAndReturn(player1, new LlanowarElves());
        Permanent victim = harness.addToBattlefieldAndReturn(player2, new ColossalDreadmaw());
        harness.setHand(player1, List.of(new AlliesAtLast()));
        harness.addMana(player1, ManaColor.GREEN, 3);
        harness.castInstant(player1, 0, List.of(victim.getId(), bear.getId(), elf.getId()));
        gd.playerBattlefields.get(player1.getId()).remove(bear);

        harness.passBothPriorities();

        assertThat(victim.getMarkedDamage()).isEqualTo(1);
    }

    @Test
    @DisplayName("Affinity does not reduce the green mana requirement")
    void affinityDoesNotReduceTheGreenManaRequirement() {
        harness.addToBattlefield(player1, new AvatarEnthusiasts());
        harness.addToBattlefield(player1, new AvatarEnthusiasts());
        harness.addToBattlefield(player1, new AvatarEnthusiasts());
        Permanent victim = harness.addToBattlefieldAndReturn(player2, new ColossalDreadmaw());
        harness.setHand(player1, List.of(new AlliesAtLast()));
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.castInstant(player1, 0, List.of(victim.getId())))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
    }

    @Test
    @DisplayName("A source that changed controller deals nothing and the other still deals its damage")
    void sourceThatChangesControllerDealsNoDamage() {
        Permanent bear = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent elf = harness.addToBattlefieldAndReturn(player1, new LlanowarElves());
        Permanent victim = harness.addToBattlefieldAndReturn(player2, new ColossalDreadmaw());
        harness.setHand(player1, List.of(new AlliesAtLast()));
        harness.addMana(player1, ManaColor.GREEN, 3);
        harness.castInstant(player1, 0, List.of(victim.getId(), bear.getId(), elf.getId()));
        gd.playerBattlefields.get(player1.getId()).remove(bear);
        gd.playerBattlefields.get(player2.getId()).add(bear);

        harness.passBothPriorities();

        assertThat(victim.getMarkedDamage()).isEqualTo(1);
    }

    @Test
    @DisplayName("With the damage target gone the sources deal no damage to each other")
    void missingVictimMeansNoDamage() {
        Permanent bear = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent dreadmaw = harness.addToBattlefieldAndReturn(player1, new ColossalDreadmaw());
        Permanent victim = harness.addToBattlefieldAndReturn(player2, new ColossalDreadmaw());
        harness.setHand(player1, List.of(new AlliesAtLast()));
        harness.addMana(player1, ManaColor.GREEN, 3);
        harness.castInstant(player1, 0, List.of(victim.getId(), bear.getId(), dreadmaw.getId()));
        gd.playerBattlefields.get(player2.getId()).remove(victim);

        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).containsExactly(bear, dreadmaw);
        assertThat(bear.getMarkedDamage()).isZero();
        assertThat(dreadmaw.getMarkedDamage()).isZero();
        harness.assertInGraveyard(player1, "Allies at Last");
    }

    @Test
    @DisplayName("The damage uses each source's power as the spell resolves")
    void usesPowerOnResolution() {
        Permanent bear = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent victim = harness.addToBattlefieldAndReturn(player2, new ColossalDreadmaw());
        harness.setHand(player1, List.of(new AlliesAtLast()));
        harness.addMana(player1, ManaColor.GREEN, 3);
        harness.castInstant(player1, 0, List.of(victim.getId(), bear.getId()));
        bear.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);

        harness.passBothPriorities();

        assertThat(victim.getMarkedDamage()).isEqualTo(4);
    }

    @Test
    @DisplayName("With more Allies than generic mana in the cost the spell costs one green, and Allies can be sources")
    void extraAlliesStillLeaveGreenCost() {
        Permanent first = harness.addToBattlefieldAndReturn(player1, new AvatarEnthusiasts());
        Permanent second = harness.addToBattlefieldAndReturn(player1, new AvatarEnthusiasts());
        harness.addToBattlefield(player1, new AvatarEnthusiasts());
        Permanent victim = harness.addToBattlefieldAndReturn(player2, new ColossalDreadmaw());

        castAndResolve(List.of(victim.getId(), first.getId(), second.getId()), 1);

        assertThat(victim.getMarkedDamage()).isEqualTo(4);
    }

    @Test
    @DisplayName("At most two source creatures can be chosen")
    void rejectsThreeSourceCreatures() {
        Permanent first = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent second = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent third = harness.addToBattlefieldAndReturn(player1, new LlanowarElves());
        Permanent victim = harness.addToBattlefieldAndReturn(player2, new ColossalDreadmaw());
        harness.setHand(player1, List.of(new AlliesAtLast()));
        harness.addMana(player1, ManaColor.GREEN, 3);

        assertThatThrownBy(() -> harness.castInstant(player1, 0,
                List.of(victim.getId(), first.getId(), second.getId(), third.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    private void castAndResolve(List<java.util.UUID> targetIds, int greenMana) {
        harness.setHand(player1, List.of(new AlliesAtLast()));
        harness.addMana(player1, ManaColor.GREEN, greenMana);
        harness.castAndResolveInstant(player1, 0, targetIds);
    }
}
