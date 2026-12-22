package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.f.Fog;
import com.github.laxika.magicalvibes.cards.g.GuardianLions;
import com.github.laxika.magicalvibes.cards.m.MarkOfTheVampire;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

@CardUsed({AjanisSunstriker.class, GuardianLions.class, Fog.class, MarkOfTheVampire.class})
class AjanisSunstrikerTest extends BaseCardTest {

    @Test
    @DisplayName("Unblocked combat damage gains its controller that much life")
    void unblockedDamageGainsLifeForAttackingController() {
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        addCreatureReady(player1, new AjanisSunstriker());

        declareAttackers(List.of(0));
        resolveCombat();

        harness.assertLife(player1, 22);
        harness.assertLife(player2, 18);
    }

    @Test
    @DisplayName("Combat damage dealt to a blocking creature gains its controller life")
    void damageToCreatureGainsLifeWithoutDamagingDefendingPlayer() {
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        addCreatureReady(player1, new AjanisSunstriker());
        addCreatureReady(player2, new GuardianLions());

        declareAttackersAndPrepareBlockers(List.of(0));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        resolveCombat();

        harness.assertLife(player1, 22);
        harness.assertLife(player2, 20);
        harness.assertOnBattlefield(player1, "Ajani's Sunstriker");
        harness.assertOnBattlefield(player2, "Guardian Lions");
    }

    @Test
    @DisplayName("Both controllers gain life when two Sunstrikers kill each other in combat")
    void bothControllersGainLifeEvenWhenBothSunstrikersDie() {
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        addCreatureReady(player1, new AjanisSunstriker());
        addCreatureReady(player2, new AjanisSunstriker());

        declareAttackersAndPrepareBlockers(List.of(0));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        resolveCombat();

        harness.assertLife(player1, 22);
        harness.assertLife(player2, 22);
        harness.assertInGraveyard(player1, "Ajani's Sunstriker");
        harness.assertInGraveyard(player2, "Ajani's Sunstriker");
    }

    @Test
    @DisplayName("Gains no life when its combat damage is prevented")
    void preventedDamageGainsNoLife() {
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        addCreatureReady(player1, new AjanisSunstriker());
        harness.setHand(player1, List.of(new Fog()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.castAndResolveInstant(player1, 0);

        declareAttackers(List.of(0));
        resolveCombat();

        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("A second instance of lifelink does not gain additional life")
    void multipleInstancesOfLifelinkAreRedundant() {
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        Permanent sunstriker = addCreatureReady(player1, new AjanisSunstriker());
        harness.setHand(player1, List.of(new MarkOfTheVampire()));
        harness.addMana(player1, ManaColor.BLACK, 4);
        harness.castEnchantment(player1, 0, sunstriker.getId());
        harness.passBothPriorities();

        declareAttackers(List.of(0));
        resolveCombat();

        harness.assertLife(player1, 24);
        harness.assertLife(player2, 16);
    }
}
