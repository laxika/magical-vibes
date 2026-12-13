package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.f.FountainOfYouth;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({StingerquillCharm.class, GrizzlyBears.class, FountainOfYouth.class})
class StingerquillCharmTest extends BaseCardTest {

    @BeforeEach
    void setUpCharm() {
        harness.setHand(player1, List.of(new StingerquillCharm()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.RED, 1);
    }

    @Test
    @DisplayName("Deals 3 damage to a target player")
    void damagesPlayer() {
        harness.castInstant(player1, 0, 0, player2.getId());
        harness.passBothPriorities();

        harness.assertLife(player2, 17);
    }

    @Test
    @DisplayName("Deals 3 damage to a target creature")
    void damagesCreature() {
        harness.addToBattlefield(player2, new GrizzlyBears());
        Permanent bears = findPermanents(player2, "Grizzly Bears").getFirst();

        harness.castInstant(player1, 0, 0, bears.getId());
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("Target creature gains first strike and deathtouch until end of turn")
    void grantsFirstStrikeAndDeathtouch() {
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        harness.castInstant(player1, 0, 1, bears.getId());
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, bears, Keyword.FIRST_STRIKE)).isTrue();
        assertThat(gqs.hasKeyword(gd, bears, Keyword.DEATHTOUCH)).isTrue();

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, bears, Keyword.FIRST_STRIKE)).isFalse();
        assertThat(gqs.hasKeyword(gd, bears, Keyword.DEATHTOUCH)).isFalse();
    }

    @Test
    @DisplayName("Keyword mode cannot target a noncreature permanent")
    void keywordModeRejectsNoncreature() {
        Permanent fountain = harness.addToBattlefieldAndReturn(player1, new FountainOfYouth());

        assertThatThrownBy(() -> harness.castInstant(player1, 0, 1, fountain.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Creates a 2/2 Cadet token with haste until end of turn")
    void createsHastyCadet() {
        harness.castInstant(player1, 0, 2, null);
        harness.passBothPriorities();

        List<Permanent> cadets = findPermanents(player1, "Cadet");
        assertThat(cadets).hasSize(1);
        Permanent cadet = cadets.getFirst();
        assertThat(gqs.getEffectivePower(gd, cadet)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, cadet)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, cadet, Keyword.HASTE)).isTrue();

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, cadet, Keyword.HASTE)).isFalse();
    }
}
