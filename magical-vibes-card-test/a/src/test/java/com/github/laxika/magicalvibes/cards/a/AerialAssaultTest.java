package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.b.BanisherPriest;
import com.github.laxika.magicalvibes.cards.d.DarksteelMyr;
import com.github.laxika.magicalvibes.cards.g.GreenwoodSentinel;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.s.SnappingDrake;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AerialAssault.class, BanisherPriest.class, DarksteelMyr.class, GreenwoodSentinel.class, Plains.class,
        SnappingDrake.class})
class AerialAssaultTest extends BaseCardTest {

    @Test
    @DisplayName("Destroys a tapped creature and gains life for each flying creature you control")
    void destroysTappedCreatureAndGainsLifeForControlledFliers() {
        harness.addToBattlefield(player1, new SnappingDrake());
        harness.addToBattlefield(player1, new SnappingDrake());
        harness.addToBattlefield(player2, new SnappingDrake());
        harness.addToBattlefield(player1, new GreenwoodSentinel());

        Permanent target = harness.addToBattlefieldAndReturn(player2, new GreenwoodSentinel());
        target.tap();

        harness.setLife(player1, 20);
        harness.setHand(player1, List.of(new AerialAssault()));
        harness.addMana(player1, ManaColor.WHITE, 3);

        harness.castAndResolveSorcery(player1, 0, target.getId());

        harness.assertNotOnBattlefield(player2, "Greenwood Sentinel");
        harness.assertInGraveyard(player2, "Greenwood Sentinel");
        harness.assertLife(player1, 22);
    }

    @Test
    @DisplayName("Cannot target an untapped creature")
    void cannotTargetUntappedCreature() {
        Permanent validTarget = harness.addToBattlefieldAndReturn(player1, new GreenwoodSentinel());
        validTarget.tap();
        Permanent untappedTarget = harness.addToBattlefieldAndReturn(player2, new GreenwoodSentinel());

        harness.setHand(player1, List.of(new AerialAssault()));
        harness.addMana(player1, ManaColor.WHITE, 3);

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, untappedTarget.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("tapped creature");
    }

    @Test
    @DisplayName("Counts flying creatures after destroying your own tapped flier")
    void excludesDestroyedControlledFlierFromLifeGain() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new SnappingDrake());
        target.tap();
        harness.addToBattlefield(player1, new SnappingDrake());
        harness.setLife(player1, 20);
        harness.setHand(player1, List.of(new AerialAssault()));
        harness.addMana(player1, ManaColor.WHITE, 3);

        harness.castAndResolveSorcery(player1, 0, target.getId());

        harness.assertInGraveyard(player1, "Snapping Drake");
        harness.assertLife(player1, 21);
    }

    @Test
    @DisplayName("Gains no life if the target becomes untapped before resolution")
    void illegalTargetPreventsLifeGain() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GreenwoodSentinel());
        target.tap();
        harness.addToBattlefield(player1, new SnappingDrake());
        harness.setLife(player1, 20);
        harness.setHand(player1, List.of(new AerialAssault()));
        harness.addMana(player1, ManaColor.WHITE, 3);

        harness.castSorcery(player1, 0, target.getId());
        target.untap();
        harness.passBothPriorities();

        harness.assertOnBattlefield(player2, "Greenwood Sentinel");
        harness.assertInGraveyard(player1, "Aerial Assault");
        harness.assertLife(player1, 20);
    }

    @Test
    @DisplayName("Cannot target a tapped noncreature permanent")
    @CardUsed({AerialAssault.class, GreenwoodSentinel.class, Plains.class})
    void cannotTargetTappedNoncreature() {
        harness.addToBattlefieldAndReturn(player2, new GreenwoodSentinel()).tap();
        Permanent land = harness.addToBattlefieldAndReturn(player2, new Plains());
        land.tap();
        harness.setHand(player1, List.of(new AerialAssault()));
        harness.addMana(player1, ManaColor.WHITE, 3);

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, land.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("tapped creature");
    }

    @Test
    @DisplayName("Gains life even when an indestructible target is not destroyed")
    @CardUsed({AerialAssault.class, DarksteelMyr.class, SnappingDrake.class})
    void gainsLifeWhenTargetIsIndestructible() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new DarksteelMyr());
        target.tap();
        harness.addToBattlefield(player1, new SnappingDrake());
        harness.setLife(player1, 20);
        harness.setHand(player1, List.of(new AerialAssault()));
        harness.addMana(player1, ManaColor.WHITE, 3);

        harness.castAndResolveSorcery(player1, 0, target.getId());

        harness.assertOnBattlefield(player2, "Darksteel Myr");
        harness.assertLife(player1, 21);
    }

    @Test
    @DisplayName("Counts a flying creature that returns because the target that exiled it was destroyed")
    @CardUsed({AerialAssault.class, BanisherPriest.class, SnappingDrake.class})
    void countsFlierReturnedFromExileByDestroyingTarget() {
        Permanent drake = harness.addToBattlefieldAndReturn(player1, new SnappingDrake());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new BanisherPriest()));
        harness.addMana(player2, ManaColor.WHITE, 3);
        harness.castCreature(player2, 0, 0, drake.getId());
        harness.passBothPriorities(); // creature spell
        harness.passBothPriorities(); // enters ability
        harness.assertNotOnBattlefield(player1, "Snapping Drake");

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        Permanent priest = gqs.findPermanentById(gd, harness.getPermanentId(player2, "Banisher Priest"));
        priest.tap();
        harness.setLife(player1, 20);
        harness.setHand(player1, List.of(new AerialAssault()));
        harness.addMana(player1, ManaColor.WHITE, 3);

        harness.castAndResolveSorcery(player1, 0, priest.getId());

        harness.assertInGraveyard(player2, "Banisher Priest");
        harness.assertOnBattlefield(player1, "Snapping Drake");
        harness.assertLife(player1, 21);
    }

    @Test
    @DisplayName("Destroys the target even when you control no flying creatures")
    void destroysTargetWithoutLifeGain() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GreenwoodSentinel());
        target.tap();
        harness.addToBattlefield(player2, new SnappingDrake());
        harness.addToBattlefield(player1, new GreenwoodSentinel());
        harness.setLife(player1, 20);
        harness.setHand(player1, List.of(new AerialAssault()));
        harness.addMana(player1, ManaColor.WHITE, 3);

        harness.castAndResolveSorcery(player1, 0, target.getId());

        harness.assertNotOnBattlefield(player2, "Greenwood Sentinel");
        harness.assertInGraveyard(player2, "Greenwood Sentinel");
        harness.assertLife(player1, 20);
    }
}
