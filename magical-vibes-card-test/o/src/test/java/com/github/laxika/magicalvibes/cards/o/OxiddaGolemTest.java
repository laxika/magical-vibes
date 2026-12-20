package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({OxiddaGolem.class, Forest.class, Mountain.class})
class OxiddaGolemTest extends BaseCardTest {

    @Test
    @DisplayName("Affinity for Mountains reduces the casting cost by one per Mountain")
    void affinityForMountainsReducesCastingCost() {
        harness.addToBattlefield(player1, new Mountain());
        harness.setHand(player1, List.of(new OxiddaGolem()));
        harness.addMana(player1, ManaColor.COLORLESS, 5);

        harness.castCreature(player1, 0);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("Affinity counts every Mountain controlled by the spell's controller")
    void affinityCountsEachControlledMountain() {
        harness.addToBattlefieldAndReturn(player1, new Mountain()).tap();
        harness.addToBattlefieldAndReturn(player1, new Mountain()).tap();
        harness.setHand(player1, List.of(new OxiddaGolem()));
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.castCreature(player1, 0);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("Affinity counts only Mountains controlled by the spell's controller")
    void affinityDoesNotCountOtherLandsOrOpponentsMountains() {
        harness.addToBattlefield(player1, new Forest());
        harness.addToBattlefield(player2, new Mountain());
        harness.setHand(player1, List.of(new OxiddaGolem()));
        harness.addMana(player1, ManaColor.COLORLESS, 5);

        assertThatThrownBy(() -> harness.castCreature(player1, 0))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
    }

    @Test
    @DisplayName("Haste allows Oxidda Golem to attack the turn it enters")
    void hasteAllowsAttackingTheTurnItEnters() {
        harness.setHand(player1, List.of(new OxiddaGolem()));
        harness.addMana(player1, ManaColor.COLORLESS, 6);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        declareAttackers(List.of(0));

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(17);
    }

    @Test
    @DisplayName("Affinity can reduce the cost to zero even with more Mountains than the mana cost")
    void affinityAllowsCastingForFreeWithExcessMountains() {
        for (int i = 0; i < 7; i++) {
            harness.addToBattlefieldAndReturn(player1, new Mountain()).tap();
        }
        harness.setHand(player1, List.of(new OxiddaGolem()));

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThat(countPermanents(player1, "Oxidda Golem")).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }
}
