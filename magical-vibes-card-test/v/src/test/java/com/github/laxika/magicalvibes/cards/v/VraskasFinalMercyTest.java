package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LilianaDreadhordeGeneral;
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

@CardUsed({VraskasFinalMercy.class, GrizzlyBears.class, LilianaDreadhordeGeneral.class, Forest.class})
class VraskasFinalMercyTest extends BaseCardTest {

    @Test
    @DisplayName("The destroy mode destroys a target creature and you lose 2 life")
    void destroysCreature() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        prepare();

        harness.castModalSorcery(player1, 0, 0, List.of(bears.getId()));
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Grizzly Bears");
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(18);
        assertThat(jaceTokens()).isEmpty();
    }

    @Test
    @DisplayName("The destroy mode destroys a target planeswalker")
    void destroysPlaneswalker() {
        Permanent liliana = harness.enterBattlefieldAndReturn(player2, new LilianaDreadhordeGeneral());
        prepare();

        harness.castModalSorcery(player1, 0, 0, List.of(liliana.getId()));
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Liliana, Dreadhorde General");
    }

    @Test
    @DisplayName("The destroy mode can't target a land")
    void rejectsLand() {
        Permanent land = harness.addToBattlefieldAndReturn(player2, new Forest());
        prepare();

        assertThatThrownBy(() -> harness.castModalSorcery(player1, 0, 0, List.of(land.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("The destroy mode doesn't make you lose life if its target is gone")
    void fizzlesWithoutLifeLoss() {
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        prepare();

        harness.castModalSorcery(player1, 0, 0, List.of(bears.getId()));
        gd.playerBattlefields.get(player2.getId()).remove(bears);
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(20);
    }

    @Test
    @DisplayName("The empower mode creates a Jace token with 6 loyalty and you lose 2 life")
    void empowersJace() {
        prepare();

        harness.castModalSorcery(player1, 0, 1, List.of());
        harness.passBothPriorities();

        assertThat(jaceTokens()).hasSize(1);
        assertThat(jaceTokens().getFirst().getCounterCount(CounterType.LOYALTY)).isEqualTo(6);
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(18);
    }

    private void prepare() {
        harness.setHand(player1, List.of(new VraskasFinalMercy()));
        harness.addMana(player1, ManaColor.BLACK, 2);
    }

    private List<Permanent> jaceTokens() {
        return gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> p.getCard().isToken() && "Jace".equals(p.getCard().getName()))
                .toList();
    }
}
