package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.g.GloriousAnthem;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.j.JalumTome;
import com.github.laxika.magicalvibes.cards.o.OathOfNissa;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({BuddingInsurgent.class, OathOfNissa.class, GloriousAnthem.class, JalumTome.class, GrizzlyBears.class})
class BuddingInsurgentTest extends BaseCardTest {

    @Test
    @DisplayName("Destroying a legendary enchantment draws a card")
    void legendaryEnchantmentDrawsCard() {
        addCreatureReady(player1, new BuddingInsurgent());
        harness.addToBattlefield(player2, new OathOfNissa());
        int handBefore = gd.playerHands.get(player1.getId()).size();

        harness.activateAbility(player1, 0, null, harness.getPermanentId(player2, "Oath of Nissa"));
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Budding Insurgent");
        harness.assertInGraveyard(player2, "Oath of Nissa");
        assertThat(gd.playerHands.get(player1.getId())).hasSize(handBefore + 1);
    }

    @Test
    @DisplayName("Destroying a nonlegendary enchantment draws no card")
    void nonlegendaryEnchantmentDrawsNothing() {
        addCreatureReady(player1, new BuddingInsurgent());
        harness.addToBattlefield(player2, new GloriousAnthem());
        int handBefore = gd.playerHands.get(player1.getId()).size();

        harness.activateAbility(player1, 0, null, harness.getPermanentId(player2, "Glorious Anthem"));
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Glorious Anthem");
        assertThat(gd.playerHands.get(player1.getId())).hasSize(handBefore);
    }

    @Test
    @DisplayName("Destroying an artifact draws no card")
    void artifactDrawsNothing() {
        addCreatureReady(player1, new BuddingInsurgent());
        harness.addToBattlefield(player2, new JalumTome());
        int handBefore = gd.playerHands.get(player1.getId()).size();

        harness.activateAbility(player1, 0, null, harness.getPermanentId(player2, "Jalum Tome"));
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Jalum Tome");
        assertThat(gd.playerHands.get(player1.getId())).hasSize(handBefore);
    }

    @Test
    @DisplayName("Cannot target a creature")
    void cannotTargetCreature() {
        addCreatureReady(player1, new BuddingInsurgent());
        harness.addToBattlefield(player2, new GrizzlyBears());

        assertThatThrownBy(() -> harness.activateAbility(
                player1, 0, null, harness.getPermanentId(player2, "Grizzly Bears")))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Can activate only as a sorcery")
    void canActivateOnlyAsSorcery() {
        addCreatureReady(player1, new BuddingInsurgent());
        harness.addToBattlefield(player2, new JalumTome());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        assertThatThrownBy(() -> harness.activateAbility(
                player1, 0, null, harness.getPermanentId(player2, "Jalum Tome")))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("sorcery speed");
    }
}
