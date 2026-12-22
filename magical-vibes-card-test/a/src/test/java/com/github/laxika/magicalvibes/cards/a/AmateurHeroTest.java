package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.l.LightningBolt;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

@CardUsed({AmateurHero.class, LightningBolt.class})
class AmateurHeroTest extends BaseCardTest {

    @Test
    @DisplayName("When it enters, its controller gains 2 life")
    void enteringGivesItsControllerTwoLife() {
        harness.setLife(player1, 8);
        harness.setLife(player2, 17);

        harness.enterBattlefieldAndReturn(player1, new AmateurHero());
        resolveAllTriggers();

        harness.assertLife(player1, 10);
        harness.assertLife(player2, 17);
    }

    @Test
    @DisplayName("Its enter-the-battlefield ability gives life to the permanent's controller")
    void enteringUnderPlayerTwoGivesPlayerTwoLife() {
        harness.setLife(player1, 17);
        harness.setLife(player2, 8);

        harness.enterBattlefieldAndReturn(player2, new AmateurHero());
        resolveAllTriggers();

        harness.assertLife(player1, 17);
        harness.assertLife(player2, 10);
    }

    @Test
    @DisplayName("Casting it gains life only after its enter trigger resolves")
    void castingGainsLifeOnlyWhenEnterTriggerResolves() {
        harness.setLife(player1, 8);
        harness.setLife(player2, 17);

        harness.castFromHand(player1, new AmateurHero(), "{2}{W}");
        harness.assertLife(player1, 8);

        harness.passBothPriorities();
        harness.assertOnBattlefield(player1, "Amateur Hero");
        harness.assertLife(player1, 8);

        resolveAllTriggers();

        harness.assertLife(player1, 10);
        harness.assertLife(player2, 17);
    }

    @Test
    @DisplayName("Another creature entering does not trigger an Amateur Hero already on the battlefield")
    void anotherCreatureEnteringDoesNotTriggerIt() {
        harness.setLife(player1, 8);
        harness.addToBattlefield(player1, new AmateurHero());

        harness.enterBattlefieldAndReturn(player1, new AmateurHero());
        resolveAllTriggers();

        harness.assertLife(player1, 10);
    }

    @Test
    @CardUsed({AmateurHero.class, LightningBolt.class})
    @DisplayName("Its controller still gains 2 life when it dies before its enter trigger resolves")
    void gainsLifeEvenIfItDiesInResponse() {
        harness.setLife(player1, 8);
        harness.setLife(player2, 17);
        Permanent hero = harness.enterBattlefieldAndReturn(player1, new AmateurHero());

        harness.setHand(player1, List.of(new LightningBolt()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castAndResolveInstant(player1, 0, hero.getId());

        harness.assertInGraveyard(player1, "Amateur Hero");
        harness.assertLife(player1, 8);

        resolveAllTriggers();

        harness.assertLife(player1, 10);
        harness.assertLife(player2, 17);
    }
}
