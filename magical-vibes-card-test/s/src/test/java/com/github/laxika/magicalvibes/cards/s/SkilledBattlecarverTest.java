package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({SkilledBattlecarver.class})
class SkilledBattlecarverTest extends BaseCardTest {

    @Test
    @DisplayName("Has first strike only during its controller's turn")
    void firstStrikeOnlyDuringYourTurn() {
        Permanent carver = harness.addToBattlefieldAndReturn(player1, new SkilledBattlecarver());

        harness.forceActivePlayer(player1);
        assertThat(gqs.hasKeyword(gd, carver, Keyword.FIRST_STRIKE)).isTrue();

        harness.forceActivePlayer(player2);
        assertThat(gqs.hasKeyword(gd, carver, Keyword.FIRST_STRIKE)).isFalse();
    }

    @Test
    @DisplayName("Activated ability gives +1/+0 until end of turn")
    void pumpUntilEndOfTurn() {
        Permanent carver = harness.addToBattlefieldAndReturn(player1, new SkilledBattlecarver());
        harness.forceActivePlayer(player1);
        harness.addMana(player1, ManaColor.RED, 2);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, carver)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, carver)).isEqualTo(1);

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, carver)).isEqualTo(2);
    }
}
