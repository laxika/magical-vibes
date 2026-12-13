package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({TamsResistance.class, GrizzlyBears.class})
class TamsResistanceTest extends BaseCardTest {

    @Test
    @DisplayName("Puts a +1/+1 counter on the target, grants it vigilance and creates a Jace token with 4 loyalty")
    void countersVigilanceAndEmpower() {
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        castResistance(List.of(bears.getId()));

        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gqs.hasKeyword(gd, bears, Keyword.VIGILANCE)).isTrue();
        assertThat(jaceTokens()).hasSize(1);
        assertThat(jaceTokens().getFirst().getCounterCount(CounterType.LOYALTY)).isEqualTo(4);
    }

    @Test
    @DisplayName("Can target a creature an opponent controls")
    void targetsOpponentCreature() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        castResistance(List.of(bears.getId()));

        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gqs.hasKeyword(gd, bears, Keyword.VIGILANCE)).isTrue();
    }

    @Test
    @DisplayName("Vigilance wears off at end of turn but the counter stays")
    void vigilanceWearsOff() {
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        castResistance(List.of(bears.getId()));

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, bears, Keyword.VIGILANCE)).isFalse();
        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("With no target chosen it still empowers Jace")
    void noTargetStillEmpowers() {
        castResistance(List.of());

        assertThat(jaceTokens()).hasSize(1);
        assertThat(jaceTokens().getFirst().getCounterCount(CounterType.LOYALTY)).isEqualTo(4);
    }

    @Test
    @DisplayName("Empowers an existing Jace token instead of creating another")
    void empowersExistingJace() {
        castResistance(List.of());
        harness.setHand(player1, List.of(new TamsResistance()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.castSorcery(player1, 0, List.of());
        harness.passBothPriorities();

        assertThat(jaceTokens()).hasSize(1);
        assertThat(jaceTokens().getFirst().getCounterCount(CounterType.LOYALTY)).isEqualTo(8);
    }

    private void castResistance(List<UUID> targets) {
        harness.setHand(player1, List.of(new TamsResistance()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.castSorcery(player1, 0, targets);
        harness.passBothPriorities();
    }

    private List<Permanent> jaceTokens() {
        return gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> p.getCard().isToken() && "Jace".equals(p.getCard().getName()))
                .toList();
    }
}
