package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.j.JaceBeleren;
import com.github.laxika.magicalvibes.cards.s.SerraAngel;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({FaceYourself.class, GrizzlyBears.class, SerraAngel.class, Forest.class, JaceBeleren.class})
class FaceYourselfTest extends BaseCardTest {

    @Test
    @DisplayName("Creates a hasty token copy of each creature the target player controls")
    void createsHastyCopyOfEachCreature() {
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.addToBattlefield(player2, new SerraAngel());
        harness.addToBattlefield(player2, new Forest());

        castFaceYourself(player2);

        List<Permanent> tokens = tokens(player1);
        assertThat(tokens).extracting(permanent -> permanent.getCard().getName())
                .containsExactlyInAnyOrder("Grizzly Bears", "Serra Angel");
        assertThat(tokens).allMatch(permanent -> permanent.getCard().getKeywords().contains(Keyword.HASTE));
        assertThat(gd.playerBattlefields.get(player2.getId())).hasSize(3);
    }

    @Test
    @DisplayName("The tokens are sacrificed at the beginning of the end step if you control no planeswalker")
    void sacrificesTokensWithoutPlaneswalker() {
        harness.addToBattlefield(player2, new GrizzlyBears());
        castFaceYourself(player2);
        assertThat(tokens(player1)).hasSize(1);

        harness.passUntilWithNoAttackers(player1, TurnStep.END_STEP);
        harness.passBothPriorities();

        assertThat(tokens(player1)).isEmpty();
    }

    @Test
    @DisplayName("The tokens stay at the end step while you control a planeswalker")
    void keepsTokensWithPlaneswalker() {
        harness.addToBattlefieldAndReturn(player1, new JaceBeleren()).setCounterCount(CounterType.LOYALTY, 3);
        harness.addToBattlefield(player2, new GrizzlyBears());
        castFaceYourself(player2);

        harness.passUntilWithNoAttackers(player1, TurnStep.END_STEP);
        assertThat(gd.stack).isEmpty();

        assertThat(tokens(player1)).hasSize(1);
    }

    @Test
    @DisplayName("The condition is checked again on resolution: gaining a planeswalker in response keeps the tokens")
    void interveningIfRecheckedOnResolution() {
        harness.addToBattlefield(player2, new GrizzlyBears());
        castFaceYourself(player2);

        harness.passUntilWithNoAttackers(player1, TurnStep.END_STEP);
        assertThat(gd.stack).hasSize(1);
        harness.addToBattlefieldAndReturn(player1, new JaceBeleren()).setCounterCount(CounterType.LOYALTY, 3);
        harness.passBothPriorities();

        assertThat(tokens(player1)).hasSize(1);
    }

    private void castFaceYourself(Player targetPlayer) {
        harness.setHand(player1, List.of(new FaceYourself()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 5);
        harness.castAndResolveSorcery(player1, 0, targetPlayer.getId());
    }

    private List<Permanent> tokens(Player player) {
        return gd.playerBattlefields.get(player.getId()).stream()
                .filter(permanent -> permanent.getCard().isToken())
                .toList();
    }
}
