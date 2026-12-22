package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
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

@CardUsed({ArtifistAcumen.class, GrizzlyBears.class})
class ArtifistAcumenTest extends BaseCardTest {

    private void cast() {
        harness.setHand(player1, List.of(new ArtifistAcumen()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castAndResolveSorcery(player1, 0, 0);
    }

    @Test
    @DisplayName("Creatures you control gain first strike, opponents' creatures don't")
    void grantsFirstStrikeToOwnCreaturesOnly() {
        Permanent mine = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent theirs = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        cast();

        assertThat(gqs.hasKeyword(gd, mine, Keyword.FIRST_STRIKE)).isTrue();
        assertThat(gqs.hasKeyword(gd, theirs, Keyword.FIRST_STRIKE)).isFalse();
    }

    @Test
    @DisplayName("Draws a card")
    void drawsACard() {
        cast();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Only the caster draws, and draws the top card of their own library with no creatures in play")
    void onlyCasterDrawsFromOwnLibrary() {
        GrizzlyBears top = new GrizzlyBears();
        harness.setLibrary(player1, List.of(top));
        harness.setHand(player2, List.of());

        cast();

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(top);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("Every creature you control gains first strike, but one that enters later doesn't")
    void creatureEnteringLaterDoesNotGainFirstStrike() {
        Permanent first = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent second = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        cast();
        Permanent late = harness.enterBattlefieldAndReturn(player1, new GrizzlyBears());

        assertThat(gqs.hasKeyword(gd, first, Keyword.FIRST_STRIKE)).isTrue();
        assertThat(gqs.hasKeyword(gd, second, Keyword.FIRST_STRIKE)).isTrue();
        assertThat(gqs.hasKeyword(gd, late, Keyword.FIRST_STRIKE)).isFalse();
    }

    @Test
    @DisplayName("First strike wears off at end of turn")
    void firstStrikeWearsOff() {
        Permanent mine = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        cast();

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, mine, Keyword.FIRST_STRIKE)).isFalse();
    }
}
