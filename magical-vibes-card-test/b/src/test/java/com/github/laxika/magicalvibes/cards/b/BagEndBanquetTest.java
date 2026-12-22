package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.g.Gingerbrute;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({BagEndBanquet.class, Gingerbrute.class})
class BagEndBanquetTest extends BaseCardTest {

    @Test
    @DisplayName("Enters with three Food tokens")
    void entersWithThreeFoodTokens() {
        castBanquet();

        assertThat(countPermanents(player1, "Food")).isEqualTo(3);
    }

    @Test
    @DisplayName("Adds one colorless mana for each Food controlled")
    void addsManaForEachFoodControlled() {
        castBanquet();
        Permanent banquet = findPermanent(player1, "Bag End Banquet");
        int banquetIndex = gd.playerBattlefields.get(player1.getId()).indexOf(banquet);

        harness.activateAbility(player1, banquetIndex, null, null);

        assertThat(banquet.isTapped()).isTrue();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isEqualTo(3);
    }

    private void castBanquet() {
        harness.setHand(player1, List.of(new BagEndBanquet()));
        harness.addMana(player1, ManaColor.COLORLESS, 6);
        harness.castArtifact(player1, 0);
        resolveAllTriggers();
    }

    @Test
    @DisplayName("The Food tokens come from a triggered ability, and the mana ability used in response counts none of them")
    void manaAbilityInResponseToEntersTriggerCountsNoFood() {
        harness.setHand(player1, List.of(new BagEndBanquet()));
        harness.addMana(player1, ManaColor.COLORLESS, 6);
        harness.castArtifact(player1, 0);
        harness.passBothPriorities();
        Permanent banquet = findPermanent(player1, "Bag End Banquet");
        assertThat(gd.stack).hasSize(1);
        assertThat(countPermanents(player1, "Food")).isZero();

        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(banquet), null, null);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isZero();
        resolveAllTriggers();
        assertThat(countPermanents(player1, "Food")).isEqualTo(3);
        assertThat(banquet.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Counts a nontoken Food along with the Food tokens")
    void countsNontokenFood() {
        castBanquet();
        harness.addToBattlefield(player1, new Gingerbrute());
        Permanent banquet = findPermanent(player1, "Bag End Banquet");

        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(banquet), null, null);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isEqualTo(4);
    }

    @Test
    @DisplayName("A Food token can be sacrificed for 3 life and then no longer counts for mana")
    void foodCanBeSacrificedForLifeAndNoLongerCountsForMana() {
        castBanquet();
        Permanent food = findPermanent(player1, "Food");
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(food), null, null);

        assertThat(countPermanents(player1, "Food")).isEqualTo(2);
        assertThat(gd.getLife(player1.getId())).isEqualTo(20);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isZero();
        assertThat(gd.stack).hasSize(1);
        resolveAllTriggers();
        assertThat(gd.getLife(player1.getId())).isEqualTo(23);

        Permanent banquet = findPermanent(player1, "Bag End Banquet");
        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(banquet), null, null);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isEqualTo(2);
    }

    @Test
    @DisplayName("Tapped Foods still count for mana")
    void tappedFoodStillCountsForMana() {
        castBanquet();
        findPermanents(player1, "Food").forEach(food -> food.tap());
        Permanent banquet = findPermanent(player1, "Bag End Banquet");

        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(banquet), null, null);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isEqualTo(3);
    }

    @Test
    @DisplayName("Can be tapped for no mana while you control no Food")
    void producesNoManaWithoutFood() {
        Permanent banquet = harness.addToBattlefieldAndReturn(player1, new BagEndBanquet());

        harness.activateAbility(player1, gd.playerBattlefields.get(player1.getId()).indexOf(banquet), null, null);

        assertThat(banquet.isTapped()).isTrue();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isZero();
    }

    @Test
    @DisplayName("Does not count Foods an opponent controls")
    void doesNotCountOpponentsFood() {
        castBanquet();
        Permanent opposingBanquet = harness.addToBattlefieldAndReturn(player2, new BagEndBanquet());

        harness.activateAbility(player2, gd.playerBattlefields.get(player2.getId()).indexOf(opposingBanquet), null, null);

        assertThat(countPermanents(player1, "Food")).isEqualTo(3);
        assertThat(opposingBanquet.isTapped()).isTrue();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerManaPools.get(player2.getId()).get(ManaColor.COLORLESS)).isZero();
    }
}
