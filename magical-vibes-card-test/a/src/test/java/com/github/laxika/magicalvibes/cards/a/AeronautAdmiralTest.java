package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.ConsulateDreadnought;
import com.github.laxika.magicalvibes.cards.d.DuskLegionDreadnought;
import com.github.laxika.magicalvibes.cards.g.GravitySphere;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.SwiftReconfiguration;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AeronautAdmiral.class, DuskLegionDreadnought.class, GrizzlyBears.class,
        ConsulateDreadnought.class, AethergeodeMiner.class, GravitySphere.class, SwiftReconfiguration.class})
class AeronautAdmiralTest extends BaseCardTest {

    @Test
    @DisplayName("Vehicles you control have flying")
    void vehiclesYouControlHaveFlying() {
        Permanent vehicle = harness.addToBattlefieldAndReturn(player1, new DuskLegionDreadnought());
        harness.addToBattlefield(player1, new AeronautAdmiral());

        assertThat(gqs.hasKeyword(gd, vehicle, Keyword.FLYING)).isTrue();
    }

    @Test
    @DisplayName("Aeronaut Admiral does not grant flying to non-Vehicles")
    void doesNotGrantFlyingToNonVehicles() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.addToBattlefield(player1, new AeronautAdmiral());

        assertThat(gqs.hasKeyword(gd, creature, Keyword.FLYING)).isFalse();
    }

    @Test
    @DisplayName("Aeronaut Admiral does not grant flying to an opponent's Vehicle")
    void doesNotGrantFlyingToOpponentsVehicle() {
        Permanent vehicle = harness.addToBattlefieldAndReturn(player2, new DuskLegionDreadnought());
        harness.addToBattlefield(player1, new AeronautAdmiral());

        assertThat(gqs.hasKeyword(gd, vehicle, Keyword.FLYING)).isFalse();
    }

    @Test
    @DisplayName("Vehicles that enter later also have flying")
    void vehiclesEnteringLaterHaveFlying() {
        harness.addToBattlefield(player1, new AeronautAdmiral());
        Permanent vehicle = harness.addToBattlefieldAndReturn(player1, new DuskLegionDreadnought());

        assertThat(gqs.hasKeyword(gd, vehicle, Keyword.FLYING)).isTrue();
    }

    @Test
    @DisplayName("Vehicles lose granted flying when the Admiral dies")
    void vehiclesLoseFlyingWhenAdmiralDies() {
        Permanent vehicle = harness.addToBattlefieldAndReturn(player1, new ConsulateDreadnought());
        Permanent admiral = harness.addToBattlefieldAndReturn(player1, new AeronautAdmiral());
        assertThat(gqs.hasKeyword(gd, vehicle, Keyword.FLYING)).isTrue();

        admiral.setMarkedDamage(1);
        harness.runStateBasedActions();

        harness.assertInGraveyard(player1, "Aeronaut Admiral");
        assertThat(gqs.hasKeyword(gd, vehicle, Keyword.FLYING)).isFalse();
    }

    @Test
    @DisplayName("One remaining Admiral keeps granting flying")
    void remainingAdmiralKeepsGrantingFlying() {
        Permanent vehicle = harness.addToBattlefieldAndReturn(player1, new ConsulateDreadnought());
        Permanent firstAdmiral = harness.addToBattlefieldAndReturn(player1, new AeronautAdmiral());
        harness.addToBattlefield(player1, new AeronautAdmiral());

        firstAdmiral.setMarkedDamage(1);
        harness.runStateBasedActions();

        harness.assertInGraveyard(player1, "Aeronaut Admiral");
        assertThat(countPermanents(player1, "Aeronaut Admiral")).isEqualTo(1);
        assertThat(gqs.hasKeyword(gd, vehicle, Keyword.FLYING)).isTrue();
    }

    @Test
    @DisplayName("A Vehicle retains granted flying when crewed")
    void crewedVehicleHasFlying() {
        Permanent vehicle = harness.addToBattlefieldAndReturn(player1, new ConsulateDreadnought());
        harness.addToBattlefield(player1, new AeronautAdmiral());
        harness.addToBattlefield(player1, new AethergeodeMiner());

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gqs.isCreature(gd, vehicle)).isTrue();
        assertThat(gqs.hasKeyword(gd, vehicle, Keyword.FLYING)).isTrue();
    }

    @Test
    @DisplayName("Aeronaut Admiral grants flying to itself while it is a Vehicle, after an older effect removed flying")
    void grantsFlyingToItselfWhileItIsAVehicle() {
        harness.enterBattlefieldAndReturn(player1, new GravitySphere());
        Permanent admiral = harness.enterBattlefieldAndReturn(player1, new AeronautAdmiral());
        assertThat(gqs.hasKeyword(gd, admiral, Keyword.FLYING)).isFalse();

        harness.setHand(player1, List.of(new SwiftReconfiguration()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.castEnchantment(player1, 0, admiral.getId());
        harness.passBothPriorities();
        for (int i = 0; i < 3; i++) {
            addCreatureReady(player1, new GrizzlyBears());
        }
        harness.activateAbility(player1, 1, null, null);
        harness.passBothPriorities();

        assertThat(gqs.isCreature(gd, admiral)).isTrue();
        assertThat(gqs.hasEffectiveSubtype(gd, admiral, CardSubtype.VEHICLE)).isTrue();
        // The Admiral's grant is newer than Gravity Sphere's removal, so it applies last (CR 613.7).
        assertThat(gqs.hasKeyword(gd, admiral, Keyword.FLYING)).isTrue();
    }
}
