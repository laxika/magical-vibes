package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LotusPetal;
import com.github.laxika.magicalvibes.cards.s.SoulWarden;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({Bloombrute.class, SoulWarden.class, GrizzlyBears.class, LotusPetal.class})
class BloombruteTest extends BaseCardTest {

    private void castBearsAndResolveAll() {
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.castCreature(player1, 0);
        while (!gd.stack.isEmpty()) {
            harness.passBothPriorities();
        }
    }

    @Test
    @DisplayName("Draws a card the first time you gain life each turn, but not the second time")
    void drawsOnlyOnceEachTurn() {
        harness.addToBattlefield(player1, new Bloombrute());
        harness.addToBattlefield(player1, new SoulWarden());

        castBearsAndResolveAll();
        harness.assertLife(player1, 21);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);

        castBearsAndResolveAll();
        harness.assertLife(player1, 22);
        // setHand replaced the earlier draw with the Bears just cast, so an empty hand means no second draw.
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Does not draw when an opponent gains life")
    void noDrawWhenOpponentGainsLife() {
        harness.addToBattlefield(player1, new Bloombrute());
        harness.addToBattlefield(player2, new SoulWarden());

        castBearsAndResolveAll();

        harness.assertLife(player2, 21);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Activated ability grants trample and lifelink to target creature until end of turn")
    void grantsTrampleAndLifelinkUntilEndOfTurn() {
        addCreatureReady(player1, new Bloombrute());
        Permanent target = addCreatureReady(player2, new GrizzlyBears());
        harness.addMana(player1, ManaColor.GREEN, 5);
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.activateAbility(player1, 0, null, target.getId());
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, target, Keyword.TRAMPLE)).isTrue();
        assertThat(gqs.hasKeyword(gd, target, Keyword.LIFELINK)).isTrue();

        harness.forceStep(TurnStep.END_STEP);
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, target, Keyword.TRAMPLE)).isFalse();
        assertThat(gqs.hasKeyword(gd, target, Keyword.LIFELINK)).isFalse();
    }

    @Test
    @DisplayName("Activated ability can target creatures only")
    void cannotTargetNonCreature() {
        addCreatureReady(player1, new Bloombrute());
        Permanent artifact = harness.addToBattlefieldAndReturn(player2, new LotusPetal());
        harness.addMana(player1, ManaColor.GREEN, 5);
        harness.addMana(player1, ManaColor.WHITE, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, artifact.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Target must be a creature");
    }
}
