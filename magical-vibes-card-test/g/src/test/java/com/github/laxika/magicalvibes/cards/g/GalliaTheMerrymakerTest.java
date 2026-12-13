package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({GalliaTheMerrymaker.class, GrizzlyBears.class})
class GalliaTheMerrymakerTest extends BaseCardTest {

    @Test
    @DisplayName("Other creatures you control with a +1/+1 counter have haste")
    void grantsHasteToCounteredCreatures() {
        addCreatureReady(player1, new GalliaTheMerrymaker());
        Permanent countered = addCreatureReady(player1, new GrizzlyBears());
        countered.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        Permanent plain = addCreatureReady(player1, new GrizzlyBears());
        Permanent opponents = addCreatureReady(player2, new GrizzlyBears());
        opponents.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);

        assertThat(gqs.hasKeyword(gd, countered, Keyword.HASTE)).isTrue();
        assertThat(gqs.hasKeyword(gd, plain, Keyword.HASTE)).isFalse();
        assertThat(gqs.hasKeyword(gd, opponents, Keyword.HASTE)).isFalse();
    }

    @Test
    @DisplayName("Puts a +1/+1 counter on a creature that entered this turn, which then has haste")
    void putsCounterOnCreatureEnteredThisTurn() {
        Permanent gallia = addCreatureReady(player1, new GalliaTheMerrymaker());
        harness.castFromHand(player1, new GrizzlyBears(), "{1}{G}");
        harness.passBothPriorities();
        Permanent bears = findPermanent(player1, "Grizzly Bears");
        harness.addMana(player1, ManaColor.RED, 2);

        harness.activateAbility(player1, 0, null, bears.getId());
        harness.passBothPriorities();

        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gallia.isTapped()).isTrue();
        assertThat(gqs.hasKeyword(gd, bears, Keyword.HASTE)).isTrue();
    }

    @Test
    @DisplayName("Cannot target a creature that entered before this turn")
    void cannotTargetCreatureFromEarlierTurn() {
        addCreatureReady(player1, new GalliaTheMerrymaker());
        Permanent target = addCreatureReady(player2, new GrizzlyBears());
        harness.addMana(player1, ManaColor.RED, 2);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, target.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("entered this turn");
    }
}
