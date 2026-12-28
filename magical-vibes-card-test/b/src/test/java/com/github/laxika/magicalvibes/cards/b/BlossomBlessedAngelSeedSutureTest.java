package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({BlossomBlessedAngelSeedSuture.class, GrizzlyBears.class})
class BlossomBlessedAngelSeedSutureTest extends BaseCardTest {

    @Test
    @DisplayName("Angel enters prepared without a trigger on the stack")
    void entersPrepared() {
        Permanent angel = castAngel();

        assertThat(angel.isPrepared()).isTrue();
        assertThat(angel.getPreparedSpellCardId()).isNotNull();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Seed Suture puts a +1/+1 counter on target creature, gains 1 life and unprepares the Angel")
    void seedSutureCountersAndLife() {
        Permanent angel = castAngel();
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        int life = gd.playerLifeTotals.get(player1.getId());

        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.castFromExile(player1, angel.getPreparedSpellCardId(), bears.getId());
        assertThat(angel.isPrepared()).isFalse();
        harness.passBothPriorities();

        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(life + 1);
    }

    @Test
    @DisplayName("Seed Suture can put the counter on the Angel itself")
    void seedSutureOnAngel() {
        Permanent angel = castAngel();

        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.castFromExile(player1, angel.getPreparedSpellCardId(), angel.getId());
        harness.passBothPriorities();

        assertThat(angel.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    private Permanent castAngel() {
        harness.setHand(player1, List.of(new BlossomBlessedAngelSeedSuture()));
        harness.addMana(player1, ManaColor.WHITE, 4);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        return findPermanent(player1, "Blossom-Blessed Angel");
    }
}
