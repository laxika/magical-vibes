package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GoliathBeetle;
import com.github.laxika.magicalvibes.cards.o.Opalescence;
import com.github.laxika.magicalvibes.cards.r.RavenousRats;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({Attrition.class, AphoticWisps.class, GoliathBeetle.class, Opalescence.class, RavenousRats.class})
class AttritionTest extends BaseCardTest {

    @Test
    @DisplayName("Sacrificing a creature destroys target nonblack creature")
    void sacrificesCreatureAndDestroysNonblackCreature() {
        harness.addToBattlefield(player1, new Attrition());
        harness.addToBattlefield(player1, new GoliathBeetle());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GoliathBeetle());
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.activateAbility(player1, 0, null, target.getId());

        harness.assertInGraveyard(player1, "Goliath Beetle");
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Goliath Beetle");
        harness.assertInGraveyard(player2, "Goliath Beetle");
    }

    @Test
    @DisplayName("Cannot target a black creature")
    void cannotTargetBlackCreature() {
        harness.addToBattlefield(player1, new Attrition());
        harness.addToBattlefield(player1, new GoliathBeetle());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new RavenousRats());
        harness.addMana(player1, ManaColor.BLACK, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, target.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Cannot target a noncreature permanent")
    void cannotTargetNoncreaturePermanent() {
        harness.addToBattlefield(player1, new Attrition());
        harness.addToBattlefield(player1, new GoliathBeetle());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new Attrition());
        harness.addMana(player1, ManaColor.BLACK, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, target.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Can target a nonblack creature controlled by its controller")
    void canTargetOwnNonblackCreature() {
        harness.addToBattlefield(player1, new Attrition());
        Permanent fodder = harness.addToBattlefieldAndReturn(player1, new GoliathBeetle());
        Permanent target = harness.addToBattlefieldAndReturn(player1, new GoliathBeetle());
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.activateAbility(player1, 0, null, target.getId());
        harness.handlePermanentChosen(player1, fodder.getId());
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Goliath Beetle");
        harness.assertNotOnBattlefield(player1, "Goliath Beetle");
    }

    @Test
    @DisplayName("Cannot activate without a creature to sacrifice")
    void cannotActivateWithoutCreatureToSacrifice() {
        harness.addToBattlefield(player1, new Attrition());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GoliathBeetle());
        harness.addMana(player1, ManaColor.BLACK, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, target.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("A black creature can be sacrificed to pay the activation cost")
    void canSacrificeBlackCreature() {
        harness.addToBattlefield(player1, new Attrition());
        harness.addToBattlefield(player1, new RavenousRats());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GoliathBeetle());
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.activateAbility(player1, 0, null, target.getId());

        harness.assertInGraveyard(player1, "Ravenous Rats");
        harness.assertOnBattlefield(player2, "Goliath Beetle");
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Goliath Beetle");
    }

    @Test
    @DisplayName("The target can itself be sacrificed as the cost")
    void canSacrificeTargetedCreature() {
        harness.addToBattlefield(player1, new Attrition());
        Permanent target = harness.addToBattlefieldAndReturn(player1, new GoliathBeetle());
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.activateAbility(player1, 0, null, target.getId());

        harness.assertInGraveyard(player1, "Goliath Beetle");
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .filteredOn(card -> card.getName().equals("Goliath Beetle"))
                .hasSize(1);
        harness.assertOnBattlefield(player1, "Attrition");
    }

    @Test
    @CardUsed(AphoticWisps.class)
    @DisplayName("A target that becomes black in response is not destroyed")
    void targetBecomingBlackIsNotDestroyed() {
        harness.addToBattlefield(player1, new Attrition());
        harness.addToBattlefield(player1, new RavenousRats());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GoliathBeetle());
        harness.setHand(player1, List.of(new AphoticWisps()));
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.activateAbility(player1, 0, null, target.getId());
        harness.castAndResolveInstant(player1, 0, target.getId());
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        harness.assertInGraveyard(player1, "Ravenous Rats");
        harness.assertOnBattlefield(player2, "Goliath Beetle");
        harness.assertNotInGraveyard(player2, "Goliath Beetle");
    }

    @Test
    @CardUsed(Opalescence.class)
    @DisplayName("Attrition can be sacrificed to its own ability while it is a creature and still destroys the target")
    void canSacrificeItselfWhileAnimated() {
        harness.addToBattlefield(player1, new Attrition());
        harness.addToBattlefield(player1, new Opalescence());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GoliathBeetle());
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.activateAbility(player1, 0, null, target.getId());

        harness.assertInGraveyard(player1, "Attrition");
        harness.assertOnBattlefield(player2, "Goliath Beetle");
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Goliath Beetle");
        harness.assertOnBattlefield(player1, "Opalescence");
    }

    @Test
    @DisplayName("Cannot activate without black mana and does not sacrifice a creature")
    void cannotActivateWithoutBlackMana() {
        harness.addToBattlefield(player1, new Attrition());
        harness.addToBattlefield(player1, new RavenousRats());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GoliathBeetle());
        harness.addMana(player1, ManaColor.GREEN, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, target.getId()))
                .isInstanceOf(IllegalStateException.class);

        harness.assertOnBattlefield(player1, "Ravenous Rats");
        harness.assertNotInGraveyard(player1, "Ravenous Rats");
        harness.assertOnBattlefield(player2, "Goliath Beetle");
        assertThat(gd.stack).isEmpty();
    }
}
