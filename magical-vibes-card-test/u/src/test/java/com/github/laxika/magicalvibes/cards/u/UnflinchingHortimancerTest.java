package com.github.laxika.magicalvibes.cards.u;

import com.github.laxika.magicalvibes.cards.a.AngelOfMercy;
import com.github.laxika.magicalvibes.cards.t.ThunderSalvo;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({UnflinchingHortimancer.class, AngelOfMercy.class, ThunderSalvo.class})
class UnflinchingHortimancerTest extends BaseCardTest {

    @Test
    @DisplayName("Gets a +1/+1 counter when its controller gains life")
    void getsCounterOnLifeGain() {
        Permanent hortimancer = harness.addToBattlefieldAndReturn(player1, new UnflinchingHortimancer());
        harness.setHand(player1, List.of(new AngelOfMercy()));
        harness.addMana(player1, ManaColor.WHITE, 5);

        harness.castCreature(player1, 0);
        resolveAllTriggers();

        assertThat(hortimancer.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gqs.getEffectivePower(gd, hortimancer)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, hortimancer)).isEqualTo(2);
    }

    @Test
    @DisplayName("Does not get a counter when an opponent gains life")
    void noCounterWhenOpponentGainsLife() {
        Permanent hortimancer = harness.addToBattlefieldAndReturn(player1, new UnflinchingHortimancer());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new AngelOfMercy()));
        harness.addMana(player2, ManaColor.WHITE, 5);

        harness.castCreature(player2, 0);
        resolveAllTriggers();

        assertThat(hortimancer.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Ward counters an opponent's spell when its controller can't pay {1}")
    void wardCountersUnpaidSpell() {
        Permanent hortimancer = addCreatureReady(player1, new UnflinchingHortimancer());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new ThunderSalvo()));
        harness.addMana(player2, ManaColor.RED, 2);

        harness.castInstant(player2, 0, hortimancer.getId());
        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "Unflinching Hortimancer");
        assertThat(hortimancer.getMarkedDamage()).isZero();
        harness.assertInGraveyard(player2, "Thunder Salvo");
    }

    @Test
    @DisplayName("Ward lets an opponent's spell resolve when its controller pays {1}")
    void payingWardLetsSpellResolve() {
        Permanent hortimancer = addCreatureReady(player1, new UnflinchingHortimancer());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new ThunderSalvo()));
        harness.addMana(player2, ManaColor.RED, 3);

        harness.castInstant(player2, 0, hortimancer.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, true);
        resolveAllTriggers();

        harness.assertNotOnBattlefield(player1, "Unflinching Hortimancer");
    }
}
