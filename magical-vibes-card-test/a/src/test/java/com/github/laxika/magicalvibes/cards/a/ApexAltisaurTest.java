package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.u.Unsummon;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ApexAltisaur.class, GrizzlyBears.class, Shock.class, Unsummon.class})
class ApexAltisaurTest extends BaseCardTest {

    @Test
    @DisplayName("When it enters, it fights the chosen creature an opponent controls")
    void entersAndFightsUpToOneOpponentCreature() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.castFromHand(player1, new ApexAltisaur(), "{7}{G}{G}");
        harness.passBothPriorities();
        harness.handleMultiplePermanentsChosen(player1, List.of(bears.getId()));
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        Permanent apex = findPermanent(player1, "Apex Altisaur");
        assertThat(apex.getMarkedDamage()).isEqualTo(2);
    }

    @Test
    @DisplayName("When it is dealt damage, it fights the chosen creature an opponent controls")
    void enrageFightsAfterApexAltisaurIsDealtDamage() {
        Permanent apex = harness.addToBattlefieldAndReturn(player2, new ApexAltisaur());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveInstant(player1, 0, apex.getId());
        harness.handleMultiplePermanentsChosen(player2, List.of(bears.getId()));
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(apex);
        assertThat(apex.getMarkedDamage()).isEqualTo(4);
    }

    @Test
    @DisplayName("It enters without fighting when no opponent controls a creature")
    void doesNotFightWhenThereIsNoOpponentCreature() {
        harness.castFromHand(player1, new ApexAltisaur(), "{7}{G}{G}");
        while (!gd.stack.isEmpty()) {
            harness.passBothPriorities();
        }

        harness.assertOnBattlefield(player1, "Apex Altisaur");
    }

    @Test
    @DisplayName("Its enters ability may choose no target although an opponent controls a creature")
    void canChooseNoTargetForEntryEvenWithAnOpponentCreature() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.castFromHand(player1, new ApexAltisaur(), "{7}{G}{G}");
        harness.passBothPriorities();
        harness.handleMultiplePermanentsChosen(player1, List.of());
        harness.passBothPriorities();

        harness.assertOnBattlefield(player2, "Grizzly Bears");
        assertThat(bears.getMarkedDamage()).isZero();
        assertThat(findPermanent(player1, "Apex Altisaur").getMarkedDamage()).isZero();
    }

    @Test
    @DisplayName("Its enrage ability may choose no target although an opponent controls a creature")
    void canChooseNoTargetForEnrageEvenWithAnOpponentCreature() {
        Permanent apex = harness.addToBattlefieldAndReturn(player2, new ApexAltisaur());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveInstant(player1, 0, apex.getId());
        harness.handleMultiplePermanentsChosen(player2, List.of());
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Grizzly Bears");
        assertThat(bears.getMarkedDamage()).isZero();
        assertThat(apex.getMarkedDamage()).isEqualTo(2);
    }

    @Test
    @DisplayName("Damage dealt to it in the enters fight triggers enrage for another fight")
    void damageFromEntryFightTriggersAnotherFight() {
        Permanent first = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent second = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.castFromHand(player1, new ApexAltisaur(), "{7}{G}{G}");
        harness.passBothPriorities();
        harness.handleMultiplePermanentsChosen(player1, List.of(first.getId()));
        harness.passBothPriorities();
        harness.handleMultiplePermanentsChosen(player1, List.of(second.getId()));
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        assertThat(findPermanent(player1, "Apex Altisaur").getMarkedDamage()).isEqualTo(4);
    }

    @Test
    @DisplayName("Its enters ability can't target itself or another creature its controller controls")
    void entryCannotTargetOwnCreatures() {
        Permanent ownBears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent opposingBears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.castFromHand(player1, new ApexAltisaur(), "{7}{G}{G}");
        harness.passBothPriorities();

        Permanent apex = findPermanent(player1, "Apex Altisaur");
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class).validIds())
                .contains(opposingBears.getId())
                .doesNotContain(ownBears.getId(), apex.getId());
    }

    @Test
    @DisplayName("Its enrage ability can't target itself or another creature its controller controls")
    void enrageCannotTargetOwnCreatures() {
        Permanent apex = harness.addToBattlefieldAndReturn(player2, new ApexAltisaur());
        Permanent ownBears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent opposingBears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveInstant(player1, 0, apex.getId());

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class).validIds())
                .contains(opposingBears.getId())
                .doesNotContain(ownBears.getId(), apex.getId());
    }

    @Test
    @DisplayName("It is dealt no damage when the target leaves the battlefield before the fight")
    void noFightWhenTargetLeaves() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.castFromHand(player1, new ApexAltisaur(), "{7}{G}{G}");
        harness.passBothPriorities();
        harness.handleMultiplePermanentsChosen(player1, List.of(bears.getId()));

        harness.setHand(player2, List.of(new Unsummon()));
        harness.addMana(player2, ManaColor.BLUE, 1);
        harness.castAndResolveInstant(player2, 0, bears.getId());
        resolveAllTriggers();

        harness.assertInHand(player2, "Grizzly Bears");
        assertThat(findPermanent(player1, "Apex Altisaur").getMarkedDamage()).isZero();
    }

    @Test
    @DisplayName("The target is dealt no damage when Apex Altisaur leaves the battlefield before the fight")
    void noFightWhenApexAltisaurLeaves() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.castFromHand(player1, new ApexAltisaur(), "{7}{G}{G}");
        harness.passBothPriorities();
        harness.handleMultiplePermanentsChosen(player1, List.of(bears.getId()));

        harness.setHand(player2, List.of(new Unsummon()));
        harness.addMana(player2, ManaColor.BLUE, 1);
        harness.castAndResolveInstant(player2, 0, findPermanent(player1, "Apex Altisaur").getId());
        resolveAllTriggers();

        harness.assertInHand(player1, "Apex Altisaur");
        harness.assertOnBattlefield(player2, "Grizzly Bears");
        assertThat(bears.getMarkedDamage()).isZero();
    }

    @Test
    @DisplayName("Lethal damage triggers enrage, but the dead Apex Altisaur doesn't fight")
    void lethalDamageTriggersEnrageWithoutAFight() {
        Permanent apex = harness.addToBattlefieldAndReturn(player2, new ApexAltisaur());
        apex.setMarkedDamage(8);
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castAndResolveInstant(player1, 0, apex.getId());
        harness.assertInGraveyard(player2, "Apex Altisaur");
        harness.handleMultiplePermanentsChosen(player2, List.of(bears.getId()));
        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "Grizzly Bears");
        assertThat(bears.getMarkedDamage()).isZero();
    }

    @Test
    @DisplayName("Combat damage from two blockers at once triggers enrage only once")
    void simultaneousCombatDamageTriggersEnrageOnce() {
        Permanent apex = addCreatureReady(player1, new ApexAltisaur());
        Permanent firstBlocker = addCreatureReady(player2, new GrizzlyBears());
        Permanent secondBlocker = addCreatureReady(player2, new GrizzlyBears());
        Permanent bystander = addCreatureReady(player2, new GrizzlyBears());
        apex.setAttacking(true);
        firstBlocker.setBlocking(true);
        blockAttackerAt(firstBlocker, 0);
        secondBlocker.setBlocking(true);
        blockAttackerAt(secondBlocker, 0);

        resolveCombat();
        harness.handleCombatDamageAssigned(player1, 0,
                Map.of(firstBlocker.getId(), 5, secondBlocker.getId(), 5));

        assertThat(apex.getMarkedDamage()).isEqualTo(4);
        harness.handleMultiplePermanentsChosen(player1, List.of(bystander.getId()));
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        assertThat(apex.getMarkedDamage()).isEqualTo(6);
    }
}
