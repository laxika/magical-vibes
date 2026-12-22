package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.j.JaceReawakened;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AbradedBluffs.class, JaceReawakened.class})
class AbradedBluffsTest extends BaseCardTest {

    @Test
    @DisplayName("Only the opponent is a legal target, not a planeswalker they control")
    void cannotTargetOpponentsPlaneswalker() {
        harness.setLife(player2, 20);
        Permanent jace = harness.addToBattlefieldAndReturn(player2, new JaceReawakened());
        jace.setCounterCount(CounterType.LOYALTY, 3);
        harness.setHand(player1, List.of(new AbradedBluffs()));

        harness.playLand(player1, 0);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds())
                .containsExactly(player2.getId());
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();

        harness.assertLife(player2, 19);
        assertThat(jace.getCounterCount(CounterType.LOYALTY)).isEqualTo(3);
    }

    @Test
    @DisplayName("Enters tapped and deals 1 damage to target opponent")
    void entersTappedAndDealsDamageToTargetOpponent() {
        harness.setLife(player2, 20);
        harness.setHand(player1, List.of(new AbradedBluffs()));

        harness.playLand(player1, 0);

        Permanent bluffs = gd.playerBattlefields.get(player1.getId()).getFirst();
        assertThat(bluffs.isTapped()).isTrue();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds())
                .containsExactly(player2.getId());

        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.getLife(player2.getId())).isEqualTo(19);
    }

    @Test
    @DisplayName("Tapping produces red mana")
    void tappingProducesRedMana() {
        Permanent bluffs = addReadyBluffs();

        harness.activateAbility(player1, 0, 0, null, null);

        assertThat(bluffs.isTapped()).isTrue();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isEqualTo(1);
    }

    @Test
    @DisplayName("Tapping produces white mana")
    void tappingProducesWhiteMana() {
        Permanent bluffs = addReadyBluffs();

        harness.activateAbility(player1, 0, 1, null, null);

        assertThat(bluffs.isTapped()).isTrue();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.WHITE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Entering under the other player's control targets that player's opponent")
    void enteringUnderOtherPlayersControlTargetsTheirOpponent() {
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);

        Permanent bluffs = harness.enterBattlefieldAndReturn(player2, new AbradedBluffs());

        assertThat(bluffs.isTapped()).isTrue();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds())
                .containsExactly(player1.getId());
        harness.handlePermanentChosen(player2, player1.getId());
        harness.passBothPriorities();

        assertThat(gd.getLife(player1.getId())).isEqualTo(19);
        assertThat(gd.getLife(player2.getId())).isEqualTo(20);
    }

    @Test
    @DisplayName("The damage trigger resolves even after the land leaves the battlefield")
    void damageTriggerResolvesAfterLandLeavesBattlefield() {
        harness.setLife(player2, 20);
        harness.setHand(player1, List.of(new AbradedBluffs()));
        harness.playLand(player1, 0);
        harness.handlePermanentChosen(player1, player2.getId());

        Permanent bluffs = gd.playerBattlefields.get(player1.getId()).removeFirst();
        gd.playerGraveyards.get(player1.getId()).add(bluffs.getCard());
        harness.passBothPriorities();

        assertThat(gd.getLife(player2.getId())).isEqualTo(19);
    }

    @Test
    @DisplayName("Cannot be tapped for mana after entering tapped")
    void cannotProduceManaWhileTappedAfterEntering() {
        harness.setHand(player1, List.of(new AbradedBluffs()));
        harness.playLand(player1, 0);
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, null))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("tapped");
        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 1, null, null))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("tapped");
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isZero();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.WHITE)).isZero();
    }

    private Permanent addReadyBluffs() {
        Permanent bluffs = harness.addToBattlefieldAndReturn(player1, new AbradedBluffs());
        bluffs.setSummoningSick(false);
        return bluffs;
    }
}
