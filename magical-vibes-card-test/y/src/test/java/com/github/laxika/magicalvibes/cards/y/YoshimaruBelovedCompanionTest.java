package com.github.laxika.magicalvibes.cards.y;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.i.IsamaruHoundOfKonda;
import com.github.laxika.magicalvibes.cards.t.TimberlandGuide;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({YoshimaruBelovedCompanion.class, GrizzlyBears.class, IsamaruHoundOfKonda.class, TimberlandGuide.class})
class YoshimaruBelovedCompanionTest extends BaseCardTest {

    @Test
    @DisplayName("Counters put on a creature you control get one extra +1/+1 counter")
    void addsOneExtraCounterOnControlledCreature() {
        harness.addToBattlefield(player1, new YoshimaruBelovedCompanion());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        harness.setHand(player1, List.of(new TimberlandGuide()));
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.castCreature(player1, 0, bears.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    @Test
    @DisplayName("Counters put on an opponent's creature are not increased")
    void doesNotAffectOpponentCreature() {
        harness.addToBattlefield(player1, new YoshimaruBelovedCompanion());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        harness.setHand(player1, List.of(new TimberlandGuide()));
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.castCreature(player1, 0, bears.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Activated ability on itself puts two +1/+1 counters thanks to its replacement")
    void activatedAbilityOnItself() {
        Permanent yoshimaru = harness.addToBattlefieldAndReturn(player1, new YoshimaruBelovedCompanion());
        harness.addMana(player1, ManaColor.COLORLESS, 6);

        harness.activateAbility(player1, 0, null, yoshimaru.getId());
        harness.passBothPriorities();

        assertThat(yoshimaru.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    @Test
    @DisplayName("Activated ability on an opponent's legendary creature puts one +1/+1 counter")
    void activatedAbilityOnOpponentLegendary() {
        harness.addToBattlefield(player1, new YoshimaruBelovedCompanion());
        Permanent isamaru = harness.addToBattlefieldAndReturn(player2, new IsamaruHoundOfKonda());
        harness.addMana(player1, ManaColor.COLORLESS, 6);

        harness.activateAbility(player1, 0, null, isamaru.getId());
        harness.passBothPriorities();

        assertThat(isamaru.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Activated ability cannot target a nonlegendary creature")
    void cannotTargetNonlegendary() {
        harness.addToBattlefield(player1, new YoshimaruBelovedCompanion());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.addMana(player1, ManaColor.COLORLESS, 6);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, bears.getId()))
                .isInstanceOf(IllegalStateException.class);
    }
}
