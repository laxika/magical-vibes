package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({TibaltCosmicImpostor.class, GrizzlyBears.class})
class TibaltCosmicImpostorTest extends BaseCardTest {

    @Nested
    @DisplayName("−3: Exile target artifact or creature")
    @CardUsed({TibaltCosmicImpostor.class, GrizzlyBears.class})
    class MinusThree {

        @Test
        @DisplayName("Exiles the target creature with Tibalt")
        void exilesTargetWithTibalt() {
            Permanent tibalt = addReadyTibalt();
            Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

            harness.activateAbility(player1, 0, 1, null, bears.getId());
            harness.passBothPriorities();

            harness.assertNotOnBattlefield(player2, "Grizzly Bears");
            assertThat(gd.getCardsExiledByPermanent(tibalt.getId()))
                    .extracting(Card::getName).containsExactly("Grizzly Bears");
        }

        @Test
        @DisplayName("The exiled card can still be cast after Tibalt leaves the battlefield")
        void exiledCardCastableAfterTibaltLeaves() {
            Permanent tibalt = addReadyTibalt();
            Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
            harness.activateAbility(player1, 0, 1, null, bears.getId());
            harness.passBothPriorities();
            Card exiledBears = gd.getCardsExiledByPermanent(tibalt.getId()).getFirst();

            harness.sacrifice(tibalt);
            harness.setHand(player1, List.of());
            harness.addMana(player1, ManaColor.RED, 2);
            harness.castFromExile(player1, exiledBears.getId());
            harness.passBothPriorities();

            harness.assertOnBattlefield(player1, "Grizzly Bears");
        }
    }

    private Permanent addReadyTibalt() {
        Permanent tibalt = harness.addToBattlefieldAndReturn(player1, new TibaltCosmicImpostor());
        tibalt.setCounterCount(CounterType.LOYALTY, 5);
        tibalt.setSummoningSick(false);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        return tibalt;
    }
}
