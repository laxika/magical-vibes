package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.d.Disenchant;
import com.github.laxika.magicalvibes.cards.d.DragonFodder;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.o.Opalescence;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AnthemOfChampions.class, GrizzlyBears.class})
class AnthemOfChampionsTest extends BaseCardTest {

    @Test
    @DisplayName("Gives itself +1/+1 while it is a creature")
    @CardUsed(Opalescence.class)
    void buffsItselfWhenItBecomesACreature() {
        Permanent anthem = harness.addToBattlefieldAndReturn(player1, new AnthemOfChampions());
        harness.addToBattlefield(player1, new Opalescence());

        assertThat(gqs.isCreature(gd, anthem)).isTrue();
        assertThat(gqs.getEffectivePower(gd, anthem)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, anthem)).isEqualTo(3);
    }

    @Test
    @DisplayName("Gives +1/+1 to its controller's creatures but not to an opponent's")
    void buffsCreaturesControllerControls() {
        harness.addToBattlefield(player1, new AnthemOfChampions());
        Permanent ownCreature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent opposingCreature = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        assertThat(gqs.getEffectivePower(gd, ownCreature)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, ownCreature)).isEqualTo(3);
        assertThat(gqs.getEffectivePower(gd, opposingCreature)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, opposingCreature)).isEqualTo(2);
    }

    @Test
    @DisplayName("Bonuses from two copies add up")
    void bonusesFromMultipleAnthemsStack() {
        harness.addToBattlefield(player1, new AnthemOfChampions());
        harness.addToBattlefield(player1, new AnthemOfChampions());
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, creature)).isEqualTo(4);
    }

    @Test
    @DisplayName("The bonus ends when it leaves the battlefield")
    void bonusIsRemovedWhenAnthemLeaves() {
        Permanent anthem = harness.addToBattlefieldAndReturn(player1, new AnthemOfChampions());
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, creature)).isEqualTo(3);

        gd.playerBattlefields.get(player1.getId()).remove(anthem);

        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, creature)).isEqualTo(2);
    }

    @Test
    @DisplayName("The bonus starts when the spell resolves")
    void bonusAppliesWhenAnthemResolves() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        harness.castFromHand(player1, new AnthemOfChampions(), "{G}{W}");

        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(2);

        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, creature)).isEqualTo(3);
    }

    @Test
    @DisplayName("Creature tokens created after it is on the battlefield get the bonus")
    @CardUsed(DragonFodder.class)
    void buffsTokensCreatedLater() {
        harness.addToBattlefield(player1, new AnthemOfChampions());

        harness.castFromHand(player1, new DragonFodder(), "{1}{R}");
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(permanent -> permanent.getCard().isToken())
                .hasSize(2)
                .allSatisfy(token -> {
                    assertThat(gqs.getEffectivePower(gd, token)).isEqualTo(2);
                    assertThat(gqs.getEffectiveToughness(gd, token)).isEqualTo(2);
                });
    }

    @Test
    @DisplayName("A creature that survived damage only through the bonus dies when the enchantment is destroyed")
    @CardUsed(Disenchant.class)
    void damagedCreatureDiesWhenAnthemIsDestroyed() {
        Permanent anthem = harness.addToBattlefieldAndReturn(player1, new AnthemOfChampions());
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        creature.setMarkedDamage(2);
        harness.runStateBasedActions();
        harness.assertOnBattlefield(player1, "Grizzly Bears");

        harness.setHand(player1, List.of(new Disenchant()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.castAndResolveInstant(player1, 0, anthem.getId());

        harness.assertInGraveyard(player1, "Anthem of Champions");
        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        harness.assertInGraveyard(player1, "Grizzly Bears");
    }
}
