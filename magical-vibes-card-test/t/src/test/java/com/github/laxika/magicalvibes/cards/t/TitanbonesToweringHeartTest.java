package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.a.AngelOfMercy;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.s.Sift;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({TitanbonesToweringHeart.class, AngelOfMercy.class, Forest.class, Sift.class})
class TitanbonesToweringHeartTest extends BaseCardTest {

    @Test
    @DisplayName("Gets two +1/+1 counters when its controller gains life")
    void getsTwoCountersOnLifeGain() {
        Permanent titanbones = harness.addToBattlefieldAndReturn(player1, new TitanbonesToweringHeart());
        harness.setHand(player1, List.of(new AngelOfMercy()));
        harness.addMana(player1, ManaColor.WHITE, 5);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();
        assertThat(titanbones.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        harness.passBothPriorities();

        assertThat(gd.getLife(player1.getId())).isEqualTo(23);
        assertThat(titanbones.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(gqs.getEffectivePower(gd, titanbones)).isEqualTo(6);
        assertThat(gqs.getEffectiveToughness(gd, titanbones)).isEqualTo(5);
    }

    @Test
    @DisplayName("Gets no counters when an opponent gains life")
    void noCountersWhenOpponentGainsLife() {
        Permanent titanbones = harness.addToBattlefieldAndReturn(player1, new TitanbonesToweringHeart());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new AngelOfMercy()));
        harness.addMana(player2, ManaColor.WHITE, 5);

        harness.castCreature(player2, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.getLife(player2.getId())).isEqualTo(23);
        assertThat(titanbones.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Discarding it gains 3 life, which grows a Titanbones on the battlefield")
    void discardGainsThreeLife() {
        Permanent titanbones = harness.addToBattlefieldAndReturn(player1, new TitanbonesToweringHeart());
        harness.setLibrary(player1, List.of(new Forest(), new Forest(), new Forest()));
        harness.setHand(player1, List.of(new Sift(), new TitanbonesToweringHeart()));
        harness.addMana(player1, ManaColor.BLUE, 4);

        harness.castSorcery(player1, 0, 0);
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);
        harness.assertInGraveyard(player1, "Titanbones, Towering Heart");
        assertThat(gd.getLife(player1.getId())).isEqualTo(20);
        harness.passBothPriorities();
        assertThat(gd.getLife(player1.getId())).isEqualTo(23);
        harness.passBothPriorities();

        assertThat(titanbones.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }
}
