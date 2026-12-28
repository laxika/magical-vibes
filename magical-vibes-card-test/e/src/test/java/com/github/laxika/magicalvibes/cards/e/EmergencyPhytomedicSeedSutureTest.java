package com.github.laxika.magicalvibes.cards.e;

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

@CardUsed({EmergencyPhytomedicSeedSuture.class, GrizzlyBears.class})
class EmergencyPhytomedicSeedSutureTest extends BaseCardTest {

    @Test
    @DisplayName("Phytomedic enters prepared without a trigger on the stack")
    void entersPrepared() {
        Permanent medic = castMedic();

        assertThat(medic.isPrepared()).isTrue();
        assertThat(medic.getPreparedSpellCardId()).isNotNull();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Seed Suture puts a +1/+1 counter on target creature, gains 1 life and unprepares the Phytomedic")
    void seedSutureCountersAndLife() {
        Permanent medic = castMedic();
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        int life = gd.playerLifeTotals.get(player1.getId());

        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.castFromExile(player1, medic.getPreparedSpellCardId(), bears.getId());
        assertThat(medic.isPrepared()).isFalse();
        harness.passBothPriorities();

        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(life + 1);
    }

    private Permanent castMedic() {
        harness.setHand(player1, List.of(new EmergencyPhytomedicSeedSuture()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        return findPermanent(player1, "Emergency Phytomedic");
    }
}
