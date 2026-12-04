package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({OrderOfSuccession.class, GrizzlyBears.class})
class OrderOfSuccessionTest extends BaseCardTest {

    @Test
    @DisplayName("Starting with you, each player chooses a creature the other player controls")
    void eachPlayerChoosesAmongTheOtherPlayersCreatures() {
        Permanent yourFirst = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent yourSecond = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent theirFirst = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent theirSecond = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        castOrderOfSuccession();

        PendingInteraction.PermanentChoice first =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(first.playerId()).isEqualTo(player1.getId());
        assertThat(first.validIds()).containsExactlyInAnyOrder(theirFirst.getId(), theirSecond.getId());
        harness.handlePermanentChosen(player1, theirFirst.getId());

        PendingInteraction.PermanentChoice second =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(second.playerId()).isEqualTo(player2.getId());
        assertThat(second.validIds()).containsExactlyInAnyOrder(yourFirst.getId(), yourSecond.getId());
    }

    @Test
    @DisplayName("Each player gains control of the creature they chose once every player has chosen")
    void eachPlayerGainsControlOfTheCreatureTheyChose() {
        Permanent yours = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent yourOther = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent theirs = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent theirOther = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        castOrderOfSuccession();

        harness.handlePermanentChosen(player1, theirs.getId());
        assertThat(controls(player2, theirs)).isTrue();
        harness.handlePermanentChosen(player2, yours.getId());

        assertThat(controls(player1, theirs)).isTrue();
        assertThat(controls(player2, yours)).isTrue();
        assertThat(controls(player1, yourOther)).isTrue();
        assertThat(controls(player2, theirOther)).isTrue();
    }

    @Test
    @DisplayName("A player whose opponent controls no creature gains control of nothing")
    void playerWithNothingToChooseGainsNothing() {
        Permanent yours = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        castOrderOfSuccession();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(controls(player2, yours)).isTrue();
        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Nothing happens when no player controls a creature")
    void noCreaturesNoChoice() {
        castOrderOfSuccession();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
    }

    private void castOrderOfSuccession() {
        harness.setHand(player1, List.of(new OrderOfSuccession()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castAndResolveSorcery(player1, 0, 0);
    }

    private boolean controls(Player player, Permanent permanent) {
        return gd.playerBattlefields.get(player.getId()).contains(permanent);
    }
}
