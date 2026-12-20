package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({MarduOutrider.class, Forest.class})
class MarduOutriderTest extends BaseCardTest {

    @Test
    @DisplayName("Discards a card as an additional cost and enters the battlefield")
    void discardsCardAsAdditionalCost() {
        harness.setHand(player1, List.of(new MarduOutrider(), new Forest()));
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castSorceryWithDiscard(player1, 0, 1);
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Forest");
        harness.assertOnBattlefield(player1, "Mardu Outrider");
    }

    @Test
    @DisplayName("Can discard another creature card, paying the cost before resolution")
    void canDiscardAnotherCreatureBeforeResolution() {
        MarduOutrider discarded = new MarduOutrider();
        harness.setHand(player1, List.of(new MarduOutrider(), discarded));
        harness.addMana(player1, ManaColor.BLACK, 3);

        harness.castSorceryWithDiscard(player1, 0, 1);

        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(discarded);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        harness.assertNotOnBattlefield(player1, "Mardu Outrider");
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();

        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Mardu Outrider");
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(discarded);
    }

    @Test
    @DisplayName("Discards the selected card before the spell's hand index and preserves the other card")
    void discardsCardBeforeSpellInHand() {
        Forest discarded = new Forest();
        Forest retained = new Forest();
        harness.setHand(player1, List.of(discarded, new MarduOutrider(), retained));
        harness.addMana(player1, ManaColor.BLACK, 3);

        harness.castSorceryWithDiscard(player1, 1, 0);
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(discarded);
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(retained);
        harness.assertOnBattlefield(player1, "Mardu Outrider");
    }

    @Test
    @DisplayName("Cannot be cast without another card to discard")
    void cannotCastWithoutCardToDiscard() {
        harness.setHand(player1, List.of(new MarduOutrider()));
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.castSorceryWithDiscard(player1, 0, 0))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Must discard a card to cast Mardu Outrider");

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isEqualTo(3);
    }
}
