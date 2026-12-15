package com.github.laxika.magicalvibes.service.spell;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.t.ThinkTwice;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.CostKey;
import com.github.laxika.magicalvibes.model.CostPayment;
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

/**
 * A cast naming objects for a cost under a {@link CostKey} the cast doesn't list is refused before anything is paid
 * (CR 601.2h), whichever zone it is cast from.
 */
@CardUsed({GrizzlyBears.class, ThinkTwice.class})
@DisplayName("Casts naming a keyed cost payment")
class KeyedCostPaymentCastTest extends BaseCardTest {

    private Permanent creature;

    @BeforeEach
    void mainPhaseWithACreature() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        creature = addCreatureReady(player1, new GrizzlyBears());
    }

    @Test
    @DisplayName("A cast from hand paying a cost the spell doesn't have is refused and pays nothing")
    void handCastRefused() {
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        CastRequest request = CastRequest.forCard(0)
                .pay(CostPayment.permanent(CostKey.of(CostKey.Group.ADDITIONAL, 0), creature.getId())).build();

        assertThatThrownBy(() -> gs.playCard(gd, player1, request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("The spell has no cost ADDITIONAL 0 to pay");

        assertThat(gd.playerHands.get(player1.getId())).extracting(card -> card.getName())
                .containsExactly("Grizzly Bears");
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(2);
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(creature);
        assertThat(creature.isTapped()).isFalse();
    }

    @Test
    @DisplayName("A flashback cast paying a permission cost it doesn't have is refused and pays nothing")
    void graveyardCastRefused() {
        harness.setHand(player1, List.of());
        harness.setGraveyard(player1, List.of(new ThinkTwice()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        CastRequest request = CastRequest.forCard(0)
                .pay(CostPayment.permanent(CostKey.of(CostKey.Group.PERMISSION, 0), creature.getId())).build();

        assertThatThrownBy(() -> gs.playFlashbackSpell(gd, player1, request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("The spell has no cost PERMISSION 0 to pay");

        harness.assertInGraveyard(player1, "Think Twice");
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(3);
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(creature);
    }
}
