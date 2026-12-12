package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.r.RuneclawBear;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({BlessedGhoul.class, RuneclawBear.class})
class BlessedGhoulTest extends BaseCardTest {

    @Test
    @DisplayName("Paying {2}{W} returns it from the graveyard to hand")
    void returnsToHandWithWhite() {
        BlessedGhoul ghoul = new BlessedGhoul();
        RuneclawBear bear = new RuneclawBear();
        harness.setHand(player1, List.of());
        harness.setGraveyard(player1, List.of(ghoul, bear));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateGraveyardAbility(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(ghoul);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(bear);
    }

    @Test
    @DisplayName("The hybrid cost can be paid with black mana")
    void returnsToHandWithBlack() {
        BlessedGhoul ghoul = new BlessedGhoul();
        harness.setHand(player1, List.of());
        harness.setGraveyard(player1, List.of(ghoul));
        harness.addMana(player1, ManaColor.BLACK, 3);

        harness.activateGraveyardAbility(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(ghoul);
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Cannot activate without white or black mana")
    void cannotActivateWithoutHybridColor() {
        harness.setGraveyard(player1, List.of(new BlessedGhoul()));
        harness.addMana(player1, ManaColor.RED, 3);

        assertThatThrownBy(() -> harness.activateGraveyardAbility(player1, 0))
                .isInstanceOf(IllegalStateException.class);
    }
}
