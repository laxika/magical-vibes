package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.v.VivienOnTheHunt;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({BreakUnderPressure.class, GrizzlyBears.class, HillGiant.class, Forest.class,
        VivienOnTheHunt.class})
class BreakUnderPressureTest extends BaseCardTest {

    @Test
    @DisplayName("Opponent sacrifices their greatest mana value creature and you gain 2 life")
    void sacrificesGreatestAndGainsLife() {
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.addToBattlefield(player2, new HillGiant());
        int life = gd.playerLifeTotals.get(player1.getId());

        cast(player2.getId());

        harness.assertOnBattlefield(player2, "Grizzly Bears");
        harness.assertInGraveyard(player2, "Hill Giant");
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(life + 2);
    }

    @Test
    @DisplayName("A planeswalker with the greatest mana value is sacrificed over a creature")
    void sacrificesPlaneswalker() {
        harness.addToBattlefield(player2, new HillGiant());
        harness.enterBattlefieldAndReturn(player2, new VivienOnTheHunt());

        cast(player2.getId());

        harness.assertOnBattlefield(player2, "Hill Giant");
        harness.assertInGraveyard(player2, "Vivien on the Hunt");
    }

    @Test
    @DisplayName("Opponent chooses among creatures tied for greatest mana value")
    void opponentChoosesAmongTied() {
        harness.addToBattlefield(player2, new GrizzlyBears());
        var first = harness.addToBattlefieldAndReturn(player2, new HillGiant());
        var second = harness.addToBattlefieldAndReturn(player2, new HillGiant());

        cast(player2.getId());
        harness.handleMultiplePermanentsChosen(player2, List.of(second.getId()));

        assertThat(gd.playerBattlefields.get(player2.getId())).contains(first).doesNotContain(second);
        harness.assertOnBattlefield(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("You still gain 2 life when the opponent has no creature or planeswalker")
    void gainsLifeWithoutSacrifice() {
        harness.addToBattlefield(player2, new Forest());
        int life = gd.playerLifeTotals.get(player1.getId());

        cast(player2.getId());

        harness.assertOnBattlefield(player2, "Forest");
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(life + 2);
    }

    @Test
    @DisplayName("Cannot target yourself")
    void cannotTargetSelf() {
        harness.setHand(player1, List.of(new BreakUnderPressure()));
        addMana();

        assertThatThrownBy(() -> harness.castInstant(player1, 0, player1.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    private void cast(UUID targetId) {
        harness.setHand(player1, List.of(new BreakUnderPressure()));
        addMana();
        harness.castInstant(player1, 0, targetId);
        harness.passBothPriorities();
    }

    private void addMana() {
        harness.addMana(player1, ManaColor.BLACK, 3);
    }
}
