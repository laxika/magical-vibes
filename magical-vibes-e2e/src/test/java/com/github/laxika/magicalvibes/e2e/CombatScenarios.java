package com.github.laxika.magicalvibes.e2e;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.model.TurnStep;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Attacking and blocking")
class CombatScenarios extends E2eTest {

    /** The board waits for them, so one class has to show that the players' next actions do too. */
    @Override
    boolean playsEffects() {
        return true;
    }

    @Test
    @DisplayName("Of two attackers one is blocked and kills its blocker, the other one damages the player")
    void attackAndBlock() {
        scenario.battlefield(alice, new HillGiant(), new GrizzlyBears());
        scenario.battlefield(bob, new GrizzlyBears());
        scenario.start(alice, TurnStep.PRECOMBAT_MAIN);

        alicePage.pass();
        bobPage.pass();
        alicePage.attackWith("Hill Giant");
        alicePage.attackWith("Grizzly Bears");
        alicePage.confirmAttackers();
        bobPage.block("Hill Giant", "Grizzly Bears");
        bobPage.confirmBlockers();
        alicePage.pass();

        alicePage.expectLife(bob, 18);
        alicePage.expectNotOnBattlefield(bob, "Grizzly Bears");
        alicePage.expectOnBattlefield(alice, "Hill Giant");
        alicePage.expectOnBattlefield(alice, "Grizzly Bears");
        bobPage.expectLife(bob, 18);
        bobPage.expectInGraveyard(bob, "Grizzly Bears");
    }
}
