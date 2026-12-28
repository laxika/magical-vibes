package com.github.laxika.magicalvibes.e2e;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.TurnStep;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Casting spells and playing lands")
class CastingScenarios extends E2eTest {

    @Test
    @DisplayName("A land clicked in hand is played, and both players see it")
    void landFromHand() {
        scenario.hand(alice, new Forest());
        scenario.start(alice, TurnStep.PRECOMBAT_MAIN);

        alicePage.playLand("Forest");

        alicePage.expectOnBattlefield(alice, "Forest");
        alicePage.expectNotInHand("Forest");
        bobPage.expectOnBattlefield(alice, "Forest");
    }

    @Test
    @DisplayName("A targeted burn spell cast from hand kills the creature clicked")
    void targetedSpell() {
        scenario.hand(alice, new Shock());
        scenario.battlefield(alice, new Mountain());
        scenario.battlefield(bob, new GrizzlyBears());
        scenario.start(alice, TurnStep.PRECOMBAT_MAIN);

        alicePage.cast("Shock");
        alicePage.choosePermanent(bob, "Grizzly Bears");
        alicePage.tapForMana("Mountain", 1);
        alicePage.pay();
        alicePage.pass();
        bobPage.pass();

        alicePage.expectInGraveyard(bob, "Grizzly Bears");
        bobPage.expectInGraveyard(bob, "Grizzly Bears");
    }
}
