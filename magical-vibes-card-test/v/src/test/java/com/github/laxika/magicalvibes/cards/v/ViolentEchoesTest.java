package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.c.ColossalDreadmaw;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.j.JaceBeleren;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ViolentEchoes.class, GrizzlyBears.class, ColossalDreadmaw.class, JaceBeleren.class})
class ViolentEchoesTest extends BaseCardTest {

    @Test
    @DisplayName("Excess damage to a creature empowers Jace by that excess")
    void excessDamageToCreatureEmpowersJace() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        castEchoes(bears);

        harness.assertInGraveyard(player2, "Grizzly Bears");
        assertThat(jaceTokens()).hasSize(1);
        assertThat(jaceTokens().getFirst().getCounterCount(CounterType.LOYALTY)).isEqualTo(4);
    }

    @Test
    @DisplayName("No excess damage creates no Jace token")
    void noExcessNoEmpower() {
        Permanent dreadmaw = harness.addToBattlefieldAndReturn(player2, new ColossalDreadmaw());

        castEchoes(dreadmaw);

        harness.assertInGraveyard(player2, "Colossal Dreadmaw");
        assertThat(jaceTokens()).isEmpty();
    }

    @Test
    @DisplayName("Excess damage to a planeswalker beyond its loyalty empowers Jace")
    void excessDamageToPlaneswalkerEmpowersJace() {
        Permanent beleren = harness.addToBattlefieldAndReturn(player2, new JaceBeleren());
        beleren.setCounterCount(CounterType.LOYALTY, 3);

        castEchoes(beleren);

        harness.assertInGraveyard(player2, "Jace Beleren");
        assertThat(jaceTokens()).hasSize(1);
        assertThat(jaceTokens().getFirst().getCounterCount(CounterType.LOYALTY)).isEqualTo(3);
    }

    @Test
    @DisplayName("Doesn't empower Jace if the target is gone")
    void fizzlesWithoutEmpowering() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new ViolentEchoes()));
        harness.addMana(player1, ManaColor.RED, 4);

        harness.castInstant(player1, 0, bears.getId());
        gd.playerBattlefields.get(player2.getId()).remove(bears);
        harness.passBothPriorities();

        assertThat(jaceTokens()).isEmpty();
    }

    private void castEchoes(Permanent target) {
        harness.setHand(player1, List.of(new ViolentEchoes()));
        harness.addMana(player1, ManaColor.RED, 4);
        harness.castInstant(player1, 0, target.getId());
        harness.passBothPriorities();
    }

    private List<Permanent> jaceTokens() {
        return gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> p.getCard().isToken() && "Jace".equals(p.getCard().getName()))
                .toList();
    }
}
