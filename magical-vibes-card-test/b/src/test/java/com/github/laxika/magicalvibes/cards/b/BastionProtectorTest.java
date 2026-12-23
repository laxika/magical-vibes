package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.c.Clone;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.SkySkiff;
import com.github.laxika.magicalvibes.cards.w.WrathOfGod;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({BastionProtector.class, Clone.class, GrizzlyBears.class, SkySkiff.class, WrathOfGod.class})
class BastionProtectorTest extends BaseCardTest {

    @Test
    @DisplayName("Bastion Protector boosts itself while it is a commander")
    void boostsItselfWhenItIsACommander() {
        Permanent bastion = harness.addToBattlefieldAndReturn(player1, new BastionProtector());
        gd.makeCommander(player1.getId(), bastion.getCard());

        assertThat(gqs.getEffectivePower(gd, bastion)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, bastion)).isEqualTo(5);
        assertThat(gqs.hasKeyword(gd, bastion, Keyword.INDESTRUCTIBLE)).isTrue();
    }

    @Test
    @DisplayName("Boosts your commander but not your other creatures or an opponent's commander")
    void boostsAndProtectsOwnCommanderCreaturesOnly() {
        Card ownCommander = new GrizzlyBears();
        gd.makeCommander(player1.getId(), ownCommander);
        Permanent commander = addCreatureReady(player1, ownCommander);
        Permanent ordinaryCreature = addCreatureReady(player1, new GrizzlyBears());
        Card opposingCommander = new GrizzlyBears();
        gd.makeCommander(player2.getId(), opposingCommander);
        Permanent opponentCommander = addCreatureReady(player2, opposingCommander);
        harness.addToBattlefield(player1, new BastionProtector());

        assertThat(gqs.getEffectivePower(gd, commander)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, commander)).isEqualTo(4);
        assertThat(gqs.hasKeyword(gd, commander, Keyword.INDESTRUCTIBLE)).isTrue();
        assertThat(gqs.getEffectivePower(gd, ordinaryCreature)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, ordinaryCreature, Keyword.INDESTRUCTIBLE)).isFalse();
        assertThat(gqs.getEffectivePower(gd, opponentCommander)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, opponentCommander, Keyword.INDESTRUCTIBLE)).isFalse();
    }

    @Test
    @DisplayName("Boosts a commander that enters after Bastion Protector")
    void boostsCommanderEnteringAfterProtector() {
        Card creature = new GrizzlyBears();
        gd.makeCommander(player1.getId(), creature);
        harness.addToBattlefield(player1, new BastionProtector());
        Permanent permanent = harness.enterBattlefieldAndReturn(player1, creature);

        assertThat(gqs.getEffectivePower(gd, permanent)).isEqualTo(4);
        assertThat(gqs.hasKeyword(gd, permanent, Keyword.INDESTRUCTIBLE)).isTrue();
    }

    @Test
    @DisplayName("Boosts an opponent's commander that you control")
    void boostsOpponentsCommanderWhenControlledByProtectorController() {
        Card creature = new GrizzlyBears();
        creature.setOwnerId(player2.getId());
        gd.makeCommander(player2.getId(), creature);
        Permanent commander = harness.addToBattlefieldAndReturn(player1, creature);
        harness.addToBattlefield(player1, new BastionProtector());

        assertThat(gqs.getEffectivePower(gd, commander)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, commander)).isEqualTo(4);
        assertThat(gqs.hasKeyword(gd, commander, Keyword.INDESTRUCTIBLE)).isTrue();
    }

    @Test
    @DisplayName("Two Bastion Protectors each give a commander +2/+2")
    void multipleProtectorsStackTheirBonuses() {
        Card creature = new GrizzlyBears();
        gd.makeCommander(player1.getId(), creature);
        Permanent commander = harness.addToBattlefieldAndReturn(player1, creature);
        harness.addToBattlefield(player1, new BastionProtector());
        harness.addToBattlefield(player1, new BastionProtector());

        assertThat(gqs.getEffectivePower(gd, commander)).isEqualTo(6);
        assertThat(gqs.getEffectiveToughness(gd, commander)).isEqualTo(6);
        assertThat(gqs.hasKeyword(gd, commander, Keyword.INDESTRUCTIBLE)).isTrue();
    }

    @Test
    @DisplayName("A commander survives Wrath of God and loses the bonus once Bastion Protector is destroyed")
    void indestructibleCommanderSurvivesWrathOfGod() {
        Card commander = new GrizzlyBears();
        gd.makeCommander(player1.getId(), commander);
        Permanent permanent = addCreatureReady(player1, commander);
        harness.addToBattlefield(player1, new BastionProtector());

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.castFromHand(player2, new WrathOfGod(), "{2}{W}{W}");
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Grizzly Bears");
        harness.assertNotOnBattlefield(player1, "Bastion Protector");
        assertThat(gqs.getEffectivePower(gd, permanent)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, permanent)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, permanent, Keyword.INDESTRUCTIBLE)).isFalse();
    }

    @Test
    @DisplayName("A commander Vehicle gets the bonus only once it is crewed")
    void boostsCommanderVehicleOnlyWhileItIsACreature() {
        Card vehicle = new SkySkiff();
        gd.makeCommander(player1.getId(), vehicle);
        Permanent skiff = harness.addToBattlefieldAndReturn(player1, vehicle);
        addCreatureReady(player1, new BastionProtector());

        assertThat(gqs.hasKeyword(gd, skiff, Keyword.INDESTRUCTIBLE)).isFalse();

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gqs.isCreature(gd, skiff)).isTrue();
        assertThat(gqs.getEffectivePower(gd, skiff)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, skiff)).isEqualTo(5);
        assertThat(gqs.hasKeyword(gd, skiff, Keyword.INDESTRUCTIBLE)).isTrue();
    }

    @Test
    @DisplayName("A Clone copying a commander is not a commander and gets no bonus")
    void doesNotBoostCopyOfCommander() {
        Card commander = new GrizzlyBears();
        gd.makeCommander(player2.getId(), commander);
        Permanent original = harness.addToBattlefieldAndReturn(player2, commander);
        harness.addToBattlefield(player1, new BastionProtector());

        harness.castFromHand(player1, new Clone(), "{3}{U}");
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, original.getId());

        Permanent copy = findPermanent(player1, "Grizzly Bears");
        assertThat(gqs.getEffectivePower(gd, copy)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, copy)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, copy, Keyword.INDESTRUCTIBLE)).isFalse();
    }
}
