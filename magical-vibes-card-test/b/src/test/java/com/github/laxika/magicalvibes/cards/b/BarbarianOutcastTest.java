package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.m.MagicalHack;
import com.github.laxika.magicalvibes.cards.p.Persuasion;
import com.github.laxika.magicalvibes.cards.r.RancidEarth;
import com.github.laxika.magicalvibes.cards.s.Swamp;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({BarbarianOutcast.class, MagicalHack.class, Persuasion.class, RancidEarth.class, Swamp.class})
class BarbarianOutcastTest extends BaseCardTest {

    @Test
    @DisplayName("Is sacrificed when its controller controls no Swamps")
    void sacrificedWhenControllerControlsNoSwamps() {
        harness.addToBattlefield(player1, new BarbarianOutcast());

        harness.passBothPriorities();
        resolveAllTriggers();

        harness.assertNotOnBattlefield(player1, "Barbarian Outcast");
        harness.assertInGraveyard(player1, "Barbarian Outcast");
    }

    @Test
    @DisplayName("Survives while its controller controls a Swamp")
    void survivesWithSwamp() {
        harness.addToBattlefield(player1, new Swamp());
        harness.addToBattlefield(player1, new BarbarianOutcast());

        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        harness.assertOnBattlefield(player1, "Barbarian Outcast");
    }

    @Test
    @DisplayName("Opponent's Swamp does not satisfy the condition")
    void opponentSwampDoesNotCount() {
        harness.addToBattlefield(player2, new Swamp());
        harness.addToBattlefield(player1, new BarbarianOutcast());

        harness.passBothPriorities();
        resolveAllTriggers();

        harness.assertNotOnBattlefield(player1, "Barbarian Outcast");
        harness.assertInGraveyard(player1, "Barbarian Outcast");
    }

    @Test
    @DisplayName("Triggers when its controller loses their last Swamp")
    void triggersWhenLastSwampLeaves() {
        var swamp = harness.addToBattlefieldAndReturn(player1, new Swamp());
        harness.addToBattlefield(player1, new BarbarianOutcast());

        harness.setHand(player1, List.of(new RancidEarth()));
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castSorcery(player1, 0, swamp.getId());
        harness.passBothPriorities();
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Swamp");
        harness.assertNotOnBattlefield(player1, "Barbarian Outcast");
        harness.assertInGraveyard(player1, "Barbarian Outcast");
    }

    @Test
    @DisplayName("Still sacrifices if a Swamp enters after the state trigger fires")
    void stillSacrificesAfterSwampEnters() {
        harness.addToBattlefield(player1, new BarbarianOutcast());

        harness.runStateBasedActions();
        harness.addToBattlefield(player1, new Swamp());
        resolveAllTriggers();

        harness.assertNotOnBattlefield(player1, "Barbarian Outcast");
        harness.assertInGraveyard(player1, "Barbarian Outcast");
    }

    @Test
    @DisplayName("Does not duplicate its state trigger while it is on the stack")
    void doesNotDuplicatePendingTrigger() {
        harness.addToBattlefield(player1, new BarbarianOutcast());

        harness.runStateBasedActions();
        assertThat(gd.stack).hasSize(1);
        harness.assertOnBattlefield(player1, "Barbarian Outcast");

        harness.runStateBasedActions();
        harness.runStateBasedActions();
        assertThat(gd.stack).hasSize(1);

        resolveAllTriggers();
        harness.assertInGraveyard(player1, "Barbarian Outcast");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Survives losing a Swamp when another Swamp remains")
    void survivesWhenAnotherSwampRemains() {
        var swamp = harness.addToBattlefieldAndReturn(player1, new Swamp());
        harness.addToBattlefield(player1, new Swamp());
        harness.addToBattlefield(player1, new BarbarianOutcast());
        harness.setHand(player1, List.of(new RancidEarth()));
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castSorcery(player1, 0, swamp.getId());
        harness.passBothPriorities();
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Swamp");
        harness.assertOnBattlefield(player1, "Swamp");
        harness.assertOnBattlefield(player1, "Barbarian Outcast");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Is sacrificed when its controller's only Swamp becomes a Plains")
    @CardUsed(MagicalHack.class)
    void sacrificedWhenOnlySwampChangesType() {
        var swamp = harness.addToBattlefieldAndReturn(player1, new Swamp());
        harness.addToBattlefield(player1, new BarbarianOutcast());
        harness.setHand(player1, List.of(new MagicalHack()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.castAndResolveInstant(player1, 0, swamp.getId());
        harness.handleListChoice(player1, "SWAMP");
        harness.handleListChoice(player1, "PLAINS");
        harness.runStateBasedActions();
        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "Swamp");
        harness.assertInGraveyard(player1, "Barbarian Outcast");
    }

    @Test
    @DisplayName("Changing Swamp to Island in its text makes it look for Islands instead of Swamps")
    @CardUsed(MagicalHack.class)
    void textChangeRewritesLandTypeInCondition() {
        harness.addToBattlefield(player1, new Swamp());
        var outcast = harness.addToBattlefieldAndReturn(player1, new BarbarianOutcast());
        harness.setHand(player1, List.of(new MagicalHack()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.castAndResolveInstant(player1, 0, outcast.getId());
        harness.handleListChoice(player1, "SWAMP");
        harness.handleListChoice(player1, "ISLAND");
        harness.runStateBasedActions();
        resolveAllTriggers();

        harness.assertNotOnBattlefield(player1, "Barbarian Outcast");
        harness.assertInGraveyard(player1, "Barbarian Outcast");
    }

    @Test
    @DisplayName("A player who gains control of it and controls no Swamps sacrifices it to its owner's graveyard")
    @CardUsed(Persuasion.class)
    void newControllerWithoutSwampSacrificesIt() {
        harness.addToBattlefield(player2, new Swamp());
        var outcast = harness.addToBattlefieldAndReturn(player2, new BarbarianOutcast());
        harness.setHand(player1, List.of(new Persuasion()));
        harness.addMana(player1, ManaColor.BLUE, 5);

        harness.castEnchantment(player1, 0, outcast.getId());
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Barbarian Outcast");
        resolveAllTriggers();

        harness.assertNotOnBattlefield(player1, "Barbarian Outcast");
        harness.assertInGraveyard(player2, "Barbarian Outcast");
        harness.assertInGraveyard(player1, "Persuasion");
    }

    @Test
    @DisplayName("Casting without a Swamp leaves a sacrifice trigger to resolve")
    void castingWithoutSwampTriggersSacrifice() {
        harness.setHand(player1, List.of(new BarbarianOutcast()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Barbarian Outcast");
        assertThat(gd.stack).hasSize(1);
        resolveAllTriggers();
        harness.assertNotOnBattlefield(player1, "Barbarian Outcast");
        harness.assertInGraveyard(player1, "Barbarian Outcast");
    }
}
