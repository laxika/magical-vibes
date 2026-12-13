package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.g.GrumgullyTheGenerous;
import com.github.laxika.magicalvibes.cards.h.HardenedScales;
import com.github.laxika.magicalvibes.cards.v.VorinclexMonstrousRaider;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({FanaticOfXenagos.class, GrumgullyTheGenerous.class, HardenedScales.class, VorinclexMonstrousRaider.class})
class FanaticOfXenagosTest extends BaseCardTest {

    @Test
    @DisplayName("Paying tribute puts a +1/+1 counter on Fanatic of Xenagos")
    void tributePaid() {
        Permanent fanatic = castFanatic(true);

        assertThat(fanatic.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gqs.getEffectivePower(gd, fanatic)).isEqualTo(4);
        assertThat(gqs.hasKeyword(gd, fanatic, Keyword.HASTE)).isFalse();
    }

    @Test
    @DisplayName("Declining tribute gives Fanatic of Xenagos +1/+1 and haste until end of turn")
    void tributeNotPaidBoostsAndGivesHaste() {
        Permanent fanatic = castFanatic(false);
        harness.passBothPriorities();

        assertThat(fanatic.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gqs.getEffectivePower(gd, fanatic)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, fanatic)).isEqualTo(4);
        assertThat(gqs.hasKeyword(gd, fanatic, Keyword.HASTE)).isTrue();
    }

    @Test
    @DisplayName("The unpaid tribute bonus expires at end of turn")
    void tributeNotPaidBonusExpires() {
        Permanent fanatic = castFanatic(false);
        harness.passBothPriorities();

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, fanatic)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, fanatic)).isEqualTo(3);
        assertThat(gqs.hasKeyword(gd, fanatic, Keyword.HASTE)).isFalse();
    }

    @Test
    @DisplayName("Paid tribute counters persist after the turn ends")
    void paidTributeCounterPersists() {
        Permanent fanatic = castFanatic(true);

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(fanatic.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gqs.getEffectivePower(gd, fanatic)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, fanatic)).isEqualTo(4);
        assertThat(gqs.hasKeyword(gd, fanatic, Keyword.HASTE)).isFalse();
    }

    @Test
    @DisplayName("The other player chooses tribute when player two controls Fanatic")
    void tributeChoiceUsesOpposingPlayer() {
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.castFromHand(player2, new FanaticOfXenagos(), "{1}{R}{G}");
        harness.passBothPriorities();

        harness.handleMayAbilityChosen(player1, false);
        Permanent fanatic = findPermanent(player2, "Fanatic of Xenagos");
        harness.passBothPriorities();

        assertThat(fanatic.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gqs.getEffectivePower(gd, fanatic)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, fanatic)).isEqualTo(4);
        assertThat(gqs.hasKeyword(gd, fanatic, Keyword.HASTE)).isTrue();
    }

    @Test
    @DisplayName("The opponent chooses whether to pay tribute before Fanatic of Xenagos is on the battlefield")
    void tributeIsChosenBeforeTheCreatureEnters() {
        castFanaticWithoutFindingIt();

        assertThat(gd.pendingMayAbilities).isNotEmpty();
        assertThat(findPermanents(player1, "Fanatic of Xenagos")).isEmpty();

        harness.handleMayAbilityChosen(player2, true);

        assertThat(findPermanent(player1, "Fanatic of Xenagos")
                .getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Tribute counters are the opponent's own placement: Hardened Scales adds to them and to Grumgully's")
    void tributeCountersArePutByTheOpponentAsTheirOwnPlacement() {
        harness.addToBattlefield(player1, new GrumgullyTheGenerous());
        harness.addToBattlefield(player1, new HardenedScales());
        castFanaticWithoutFindingIt();

        harness.handleMayAbilityChosen(player2, true);

        assertThat(findPermanent(player1, "Fanatic of Xenagos")
                .getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(4);
    }

    @Test
    @DisplayName("The opponent who pays tribute puts the counters, so their Vorinclex doubles them")
    void payingOpponentPutsTheTributeCounters() {
        harness.addToBattlefield(player2, new VorinclexMonstrousRaider());
        castFanaticWithoutFindingIt();

        harness.handleMayAbilityChosen(player2, true);

        Permanent fanatic = findPermanent(player1, "Fanatic of Xenagos");
        assertThat(fanatic.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, fanatic, Keyword.HASTE)).isFalse();
    }

    private void castFanaticWithoutFindingIt() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.castFromHand(player1, new FanaticOfXenagos(), "{1}{R}{G}");
        harness.passBothPriorities();
    }

    private Permanent castFanatic(boolean payTribute) {
        castFanaticWithoutFindingIt();
        harness.handleMayAbilityChosen(player2, payTribute);
        return findPermanent(player1, "Fanatic of Xenagos");
    }
}
