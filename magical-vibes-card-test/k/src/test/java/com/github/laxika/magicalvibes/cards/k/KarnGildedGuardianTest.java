package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.o.Ornithopter;
import com.github.laxika.magicalvibes.cards.s.SharuumTheHegemon;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({KarnGildedGuardian.class, SharuumTheHegemon.class, Ornithopter.class, GrizzlyBears.class})
class KarnGildedGuardianTest extends BaseCardTest {

    @Test
    @DisplayName("Draws one card per color among other artifacts, ignoring Karn and nonartifacts")
    void drawsForColorsAmongOtherArtifacts() {
        harness.addToBattlefield(player1, new SharuumTheHegemon());
        harness.addToBattlefield(player1, new Ornithopter());
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.addToBattlefield(player2, new SharuumTheHegemon());

        castKarnAndResolve();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(3);
    }

    @Test
    @DisplayName("Draws nothing when the other artifacts are colorless")
    void drawsNothingWithOnlyColorlessArtifacts() {
        harness.addToBattlefield(player1, new Ornithopter());

        castKarnAndResolve();

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
    }

    private void castKarnAndResolve() {
        harness.setHand(player1, List.of(new KarnGildedGuardian()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();
    }
}
