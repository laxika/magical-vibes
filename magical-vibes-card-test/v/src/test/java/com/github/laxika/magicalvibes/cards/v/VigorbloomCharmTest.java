package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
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
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({VigorbloomCharm.class, GrizzlyBears.class, HillGiant.class})
class VigorbloomCharmTest extends BaseCardTest {

    @Test
    @DisplayName("Mode 1 gives your permanent hexproof and indestructible until end of turn")
    void grantsHexproofAndIndestructible() {
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        castMode(0, List.of(bears.getId()));

        assertThat(gqs.hasKeyword(gd, bears, Keyword.HEXPROOF)).isTrue();
        assertThat(gqs.hasKeyword(gd, bears, Keyword.INDESTRUCTIBLE)).isTrue();

        harness.forceStep(TurnStep.END_STEP);
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, bears, Keyword.HEXPROOF)).isFalse();
        assertThat(gqs.hasKeyword(gd, bears, Keyword.INDESTRUCTIBLE)).isFalse();
    }

    @Test
    @DisplayName("Mode 1 cannot target a permanent an opponent controls")
    void protectionModeRejectsOpponentPermanent() {
        Permanent opposing = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        prepareCharm();

        assertThatThrownBy(() -> harness.castModalInstant(player1, 0, 0, List.of(opposing.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Mode 2 draws a card and gains 3 life")
    void drawsAndGainsLife() {
        int life = gd.playerLifeTotals.get(player1.getId());

        castMode(1, List.of());

        assertThat(gd.playerHands.get(player1.getId()).size()).isEqualTo(1);
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(life + 3);
    }

    @Test
    @DisplayName("Mode 3 puts a +1/+1 counter on your creature before it fights, so a 2/2 trades with a 3/3")
    void counterThenFight() {
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent giant = harness.addToBattlefieldAndReturn(player2, new HillGiant());

        castMode(2, List.of(bears.getId(), giant.getId()));

        harness.assertInGraveyard(player2, "Hill Giant");
        harness.assertInGraveyard(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("Mode 3 leaves the counter on your creature when it survives the fight")
    void counterStaysAfterFight() {
        Permanent giant = harness.addToBattlefieldAndReturn(player1, new HillGiant());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        castMode(2, List.of(giant.getId(), bears.getId()));

        harness.assertOnBattlefield(player1, "Hill Giant");
        harness.assertInGraveyard(player2, "Grizzly Bears");
        assertThat(giant.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(giant.getMarkedDamage()).isEqualTo(2);
    }

    @Test
    @DisplayName("Mode 3 rejects targets with reversed controllers")
    void fightModeRejectsReversedTargets() {
        Permanent own = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent opposing = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        prepareCharm();

        assertThatThrownBy(() -> harness.castModalInstant(player1, 0, 2,
                List.of(opposing.getId(), own.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    private void castMode(int modeIndex, List<UUID> targetIds) {
        prepareCharm();
        harness.castModalInstant(player1, 0, modeIndex, targetIds);
        harness.passBothPriorities();
    }

    private void prepareCharm() {
        harness.setHand(player1, List.of(new VigorbloomCharm()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.WHITE, 1);
    }
}
