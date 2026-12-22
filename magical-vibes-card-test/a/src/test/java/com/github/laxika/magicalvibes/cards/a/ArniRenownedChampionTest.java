package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LastGasp;
import com.github.laxika.magicalvibes.cards.u.Unsummon;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ArniRenownedChampion.class, AirElemental.class, GrizzlyBears.class, LastGasp.class, Unsummon.class})
class ArniRenownedChampionTest extends BaseCardTest {

    @Test
    @DisplayName("Another creature you control entering gives Arni +X/+0, X that creature's power")
    void boostsByEnteringCreaturesPower() {
        Permanent arni = harness.addToBattlefieldAndReturn(player1, new ArniRenownedChampion());
        harness.setHand(player1, List.of(new AirElemental()));
        harness.addMana(player1, ManaColor.BLUE, 5);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, arni)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, arni)).isEqualTo(5);
    }

    @Test
    @DisplayName("The boost wears off at end of turn")
    void boostWearsOff() {
        Permanent arni = harness.addToBattlefieldAndReturn(player1, new ArniRenownedChampion());
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();
        assertThat(gqs.getEffectivePower(gd, arni)).isEqualTo(3);

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, arni)).isEqualTo(1);
    }

    @Test
    @DisplayName("A creature an opponent controls entering does not trigger")
    void opponentsCreatureDoesNotTrigger() {
        Permanent arni = harness.addToBattlefieldAndReturn(player1, new ArniRenownedChampion());
        harness.forceActivePlayer(player2);
        harness.setHand(player2, List.of(new GrizzlyBears()));
        harness.addMana(player2, ManaColor.GREEN, 2);

        harness.castCreature(player2, 0);
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gqs.getEffectivePower(gd, arni)).isEqualTo(1);
    }

    @Test
    @DisplayName("Arni entering does not trigger its own ability")
    void doesNotTriggerForItself() {
        harness.castFromHand(player1, new ArniRenownedChampion(), "{3}{R}");
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gqs.getEffectivePower(gd, findPermanent(player1, "Arni, Renowned Champion"))).isEqualTo(1);
    }

    @Test
    @CardUsed({ArniRenownedChampion.class, AirElemental.class, LastGasp.class})
    @DisplayName("X is the entering creature's power as the ability resolves")
    void usesPowerOnResolution() {
        Permanent arni = harness.addToBattlefieldAndReturn(player1, new ArniRenownedChampion());
        harness.castFromHand(player1, new AirElemental(), "{3}{U}{U}");
        harness.passBothPriorities();

        castLastGaspOn("Air Elemental");
        assertThat(gqs.getEffectivePower(gd, arni)).isEqualTo(1);
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, arni)).isEqualTo(2);
    }

    @Test
    @CardUsed({ArniRenownedChampion.class, AirElemental.class, LastGasp.class})
    @DisplayName("The boost does not change when the creature's power changes after the ability resolved")
    void boostIsLockedInOnResolution() {
        Permanent arni = harness.addToBattlefieldAndReturn(player1, new ArniRenownedChampion());
        harness.castFromHand(player1, new AirElemental(), "{3}{U}{U}");
        harness.passBothPriorities();
        harness.passBothPriorities();

        castLastGaspOn("Air Elemental");

        assertThat(gqs.getEffectivePower(gd, findPermanent(player1, "Air Elemental"))).isEqualTo(1);
        assertThat(gqs.getEffectivePower(gd, arni)).isEqualTo(5);
    }

    @Test
    @CardUsed({ArniRenownedChampion.class, AirElemental.class, LastGasp.class, Unsummon.class})
    @DisplayName("A creature that left before the ability resolves counts its power as it last existed")
    void departedCreatureUsesLastKnownPower() {
        Permanent arni = harness.addToBattlefieldAndReturn(player1, new ArniRenownedChampion());
        harness.castFromHand(player1, new AirElemental(), "{3}{U}{U}");
        harness.passBothPriorities();

        castLastGaspOn("Air Elemental");
        harness.setHand(player1, List.of(new Unsummon()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castAndResolveInstant(player1, 0, findPermanent(player1, "Air Elemental").getId());
        harness.assertNotOnBattlefield(player1, "Air Elemental");
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, arni)).isEqualTo(2);
    }

    @Test
    @CardUsed({ArniRenownedChampion.class, GrizzlyBears.class, LastGasp.class})
    @DisplayName("A creature whose last known power was negative does not reduce Arni's power")
    void negativePowerCountsAsZero() {
        Permanent arni = harness.addToBattlefieldAndReturn(player1, new ArniRenownedChampion());
        harness.castFromHand(player1, new GrizzlyBears(), "{1}{G}");
        harness.passBothPriorities();

        castLastGaspOn("Grizzly Bears");
        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gqs.getEffectivePower(gd, arni)).isEqualTo(1);
    }

    private void castLastGaspOn(String creatureName) {
        harness.setHand(player1, List.of(new LastGasp()));
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.castAndResolveInstant(player1, 0, findPermanent(player1, creatureName).getId());
    }
}
