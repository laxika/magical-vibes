package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({VigorbloomVanguardSeedSuture.class, GrizzlyBears.class})
class VigorbloomVanguardSeedSutureTest extends BaseCardTest {

    @Test
    @DisplayName("Vanguard enters prepared without a trigger on the stack")
    void entersPrepared() {
        Permanent vanguard = castVanguard();

        assertThat(vanguard.isPrepared()).isTrue();
        assertThat(vanguard.getPreparedSpellCardId()).isNotNull();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Seed Suture counters a creature, gains 1 life, and that creature gains vigilance")
    void seedSutureGrantsVigilanceViaCounter() {
        Permanent vanguard = castVanguard();
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        int life = gd.playerLifeTotals.get(player1.getId());
        assertThat(gqs.hasKeyword(gd, bears, Keyword.VIGILANCE)).isFalse();

        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.castFromExile(player1, vanguard.getPreparedSpellCardId(), bears.getId());
        assertThat(vanguard.isPrepared()).isFalse();
        harness.passBothPriorities();

        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(life + 1);
        assertThat(gqs.hasKeyword(gd, bears, Keyword.VIGILANCE)).isTrue();
        assertThat(gqs.hasKeyword(gd, vanguard, Keyword.VIGILANCE)).isFalse();
    }

    @Test
    @DisplayName("Opponent's creature with a +1/+1 counter does not get vigilance")
    void opponentCreatureUnaffected() {
        castVanguard();
        Permanent theirs = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        theirs.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);

        assertThat(gqs.hasKeyword(gd, theirs, Keyword.VIGILANCE)).isFalse();
    }

    private Permanent castVanguard() {
        harness.setHand(player1, List.of(new VigorbloomVanguardSeedSuture()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        return findPermanent(player1, "Vigorbloom Vanguard");
    }
}
