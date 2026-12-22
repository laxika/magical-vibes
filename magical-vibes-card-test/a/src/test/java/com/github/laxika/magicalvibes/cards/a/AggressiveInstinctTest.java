package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.r.RayOfCommand;
import com.github.laxika.magicalvibes.cards.t.TitanicGrowth;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AggressiveInstinct.class, GrizzlyBears.class, AirElemental.class})
class AggressiveInstinctTest extends BaseCardTest {

    @Test
    @DisplayName("The controlled creature deals damage equal to its power and is dealt none back")
    void dealsDamageEqualToControlledCreaturesPowerWithoutDealingDamageBack() {
        Permanent source = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new AirElemental());
        harness.setHand(player1, List.of(new AggressiveInstinct()));
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.castAndResolveSorcery(player1, 0, List.of(source.getId(), target.getId()));

        assertThat(target.getMarkedDamage()).isEqualTo(2);
        assertThat(source.getMarkedDamage()).isZero();
        harness.assertOnBattlefield(player1, "Grizzly Bears");
        harness.assertOnBattlefield(player2, "Air Elemental");
    }

    @Test
    @DisplayName("Targets must be a creature you control and a creature you don't control")
    void requiresControlledSourceAndOpponentTarget() {
        Permanent ownSource = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent ownTarget = harness.addToBattlefieldAndReturn(player1, new AirElemental());
        Permanent opposingSource = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent opposingTarget = harness.addToBattlefieldAndReturn(player2, new AirElemental());
        harness.setHand(player1, List.of(new AggressiveInstinct()));
        harness.addMana(player1, ManaColor.GREEN, 2);

        assertThatThrownBy(() -> harness.castSorcery(player1, 0,
                List.of(ownSource.getId(), ownTarget.getId())))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("opponent");

        harness.setHand(player1, List.of(new AggressiveInstinct()));
        assertThatThrownBy(() -> harness.castSorcery(player1, 0,
                List.of(opposingSource.getId(), opposingTarget.getId())))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("creature you control");
    }

    @Test
    @DisplayName("Cannot be cast without choosing the opposing creature")
    void cannotOmitTheOpposingCreatureTarget() {
        Permanent source = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.addToBattlefield(player2, new AirElemental());
        harness.setHand(player1, List.of(new AggressiveInstinct()));
        harness.addMana(player1, ManaColor.GREEN, 2);

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, List.of(source.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Cannot be cast when no opposing creature exists")
    void cannotCastWhenNoOpposingCreatureExists() {
        Permanent source = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new AggressiveInstinct()));
        harness.addMana(player1, ManaColor.GREEN, 2);

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, List.of(source.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Lethal damage puts only the opposing creature into the graveyard")
    void lethalDamagePutsOnlyTheVictimIntoTheGraveyard() {
        Permanent source = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new AggressiveInstinct()));
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.castAndResolveSorcery(player1, 0, List.of(source.getId(), target.getId()));

        harness.assertOnBattlefield(player1, "Grizzly Bears");
        assertThat(source.getMarkedDamage()).isZero();
        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        harness.assertInGraveyard(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("Deals no damage when the controlled creature leaves before resolution")
    void dealsNoDamageWhenTheSourceLeavesBeforeResolution() {
        Permanent source = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new AirElemental());
        harness.setHand(player1, List.of(new AggressiveInstinct()));
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.castSorcery(player1, 0, List.of(source.getId(), target.getId()));
        harness.inMutationScope(() -> harness.getPermanentRemovalService()
                .removePermanentToHand(gd, source));
        harness.passBothPriorities();

        assertThat(target.getMarkedDamage()).isZero();
        harness.assertOnBattlefield(player2, "Air Elemental");
        harness.assertInHand(player1, "Grizzly Bears");
    }

    @Test
    @CardUsed(TitanicGrowth.class)
    @DisplayName("Damage uses the controlled creature's power as the spell resolves")
    void usesPowerAtResolution() {
        Permanent source = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new AirElemental());
        harness.setHand(player1, List.of(new AggressiveInstinct(), new TitanicGrowth()));
        harness.addMana(player1, ManaColor.GREEN, 4);

        harness.castSorcery(player1, 0, List.of(source.getId(), target.getId()));
        harness.castAndResolveInstant(player1, 0, source.getId());
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Air Elemental");
        assertThat(source.getMarkedDamage()).isZero();
    }

    @Test
    @CardUsed(RayOfCommand.class)
    @DisplayName("Deals no damage when an opponent gains control of the damaging creature before resolution")
    void dealsNoDamageWhenTheSourceChangesController() {
        Permanent source = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new AirElemental());
        harness.setHand(player1, List.of(new AggressiveInstinct()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.setHand(player2, List.of(new RayOfCommand()));
        harness.addMana(player2, ManaColor.BLUE, 4);

        harness.castSorcery(player1, 0, List.of(source.getId(), target.getId()));
        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0, source.getId());
        harness.assertOnBattlefield(player2, "Grizzly Bears");
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(target.getMarkedDamage()).isZero();
        harness.assertInGraveyard(player1, "Aggressive Instinct");
    }

    @Test
    @CardUsed(RayOfCommand.class)
    @DisplayName("Deals no damage when the caster gains control of the opposing creature before resolution")
    void dealsNoDamageWhenTheVictimBecomesControlledByTheCaster() {
        Permanent source = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new AirElemental());
        harness.setHand(player1, List.of(new AggressiveInstinct(), new RayOfCommand()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.addMana(player1, ManaColor.BLUE, 4);

        harness.castSorcery(player1, 0, List.of(source.getId(), target.getId()));
        harness.castAndResolveInstant(player1, 0, target.getId());
        harness.assertOnBattlefield(player1, "Air Elemental");
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(target.getMarkedDamage()).isZero();
        assertThat(source.getMarkedDamage()).isZero();
        harness.assertInGraveyard(player1, "Aggressive Instinct");
    }
}
