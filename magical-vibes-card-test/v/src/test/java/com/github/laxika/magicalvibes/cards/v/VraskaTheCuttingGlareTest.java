package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({VraskaTheCuttingGlare.class, Forest.class, GrizzlyBears.class})
class VraskaTheCuttingGlareTest extends BaseCardTest {

    @Test
    @DisplayName("With six lands, destroys target opponent's permanent and its controller creates a Treasure")
    void destroysAndOpponentGetsTreasure() {
        addLands(6);
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        cast();
        harness.castCreature(player1, 0, target.getId());
        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "Vraska, the Cutting Glare");
        harness.assertInGraveyard(player2, "Grizzly Bears");
        assertThat(findPermanents(player2, "Treasure")).hasSize(1);
        assertThat(findPermanents(player1, "Treasure")).isEmpty();
    }

    @Test
    @DisplayName("Destroys an opponent's land too")
    void destroysLand() {
        addLands(6);
        Permanent target = harness.addToBattlefieldAndReturn(player2, new Forest());

        cast();
        harness.castCreature(player1, 0, target.getId());
        resolveAllTriggers();

        harness.assertInGraveyard(player2, "Forest");
        assertThat(findPermanents(player2, "Treasure")).hasSize(1);
    }

    @Test
    @DisplayName("Does not trigger with fewer than six lands")
    void noTriggerWithFiveLands() {
        addLands(5);
        harness.addToBattlefield(player2, new GrizzlyBears());

        cast();
        harness.castCreature(player1, 0);
        resolveAllTriggers();

        assertThat(gd.stack).isEmpty();
        harness.assertOnBattlefield(player2, "Grizzly Bears");
        assertThat(findPermanents(player2, "Treasure")).isEmpty();
    }

    @Test
    @DisplayName("Cannot target a permanent you control")
    void cannotTargetOwnPermanent() {
        addLands(6);
        Permanent own = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        cast();

        assertThatThrownBy(() -> harness.castCreature(player1, 0, own.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Does nothing if you no longer control six lands as the ability resolves")
    void rechecksConditionOnResolution() {
        addLands(6);
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        cast();
        harness.castCreature(player1, 0, target.getId());
        harness.passBothPriorities();
        gd.playerBattlefields.get(player1.getId()).removeIf(p -> p.getCard().getName().equals("Forest"));
        harness.passBothPriorities();

        harness.assertOnBattlefield(player2, "Grizzly Bears");
        assertThat(findPermanents(player2, "Treasure")).isEmpty();
    }

    private void addLands(int count) {
        for (int i = 0; i < count; i++) {
            harness.addToBattlefield(player1, new Forest());
        }
    }

    private void cast() {
        harness.setHand(player1, List.of(new VraskaTheCuttingGlare()));
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.addMana(player1, ManaColor.GREEN, 1);
    }
}
