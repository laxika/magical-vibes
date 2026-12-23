package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.cards.f.FirdochCore;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class TovolarTheMidnightScourgeTest extends BaseCardTest {

    @Test
    @CardUsed({TovolarTheMidnightScourge.class, FirdochCore.class})
    @DisplayName("Can target a noncreature Wolf, which keeps the bonus as it becomes a creature")
    void boostsNoncreatureWolf() {
        addCreatureReady(player1, new TovolarTheMidnightScourge());
        Permanent core = harness.addToBattlefieldAndReturn(player1, new FirdochCore());
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 6);
        harness.activateAbility(player1, 0, 0, 2, core.getId());
        harness.passBothPriorities();
        harness.activateAbility(player1, 1, 1, null, null);
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, core)).isEqualTo(6);
    }
}
