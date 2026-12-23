package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.g.GatherSpecimens;
import com.github.laxika.magicalvibes.cards.d.DreadReturn;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({CoalStoker.class, DreadReturn.class, GatherSpecimens.class})
class CoalStokerTest extends BaseCardTest {

    @Test
    @DisplayName("When Coal Stoker is cast from hand, its controller gets three red mana")
    void castFromHandAddsThreeRedMana() {
        harness.castFromHand(player1, new CoalStoker(), "{3}{R}");
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isEqualTo(3);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(3);
        harness.assertOnBattlefield(player1, "Coal Stoker");
    }

    @Test
    @DisplayName("Coal Stoker's mana trigger uses the stack and only awards its controller")
    void manaIsAddedOnlyWhenTheEnterTriggerResolves() {
        harness.castFromHand(player1, new CoalStoker(), "{3}{R}");
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Coal Stoker");
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();

        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isEqualTo(3);
        assertThat(gd.playerManaPools.get(player2.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("Coal Stoker entering without being cast creates no mana trigger")
    void enteringWithoutCastingDoesNotTrigger() {
        harness.enterBattlefieldAndReturn(player1, new CoalStoker());

        harness.assertOnBattlefield(player1, "Coal Stoker");
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("Returning Coal Stoker from a graveyard does not add mana")
    void returningFromGraveyardDoesNotAddMana() {
        CoalStoker stoker = new CoalStoker();
        harness.setGraveyard(player1, List.of(stoker));
        harness.setHand(player1, List.of(new DreadReturn()));
        harness.addMana(player1, ManaColor.BLACK, 4);

        harness.castAndResolveSorcery(player1, 0, stoker.getId());

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isZero();
        harness.assertOnBattlefield(player1, "Coal Stoker");
    }

    @Test
    @DisplayName("Coal Stoker cast by an opponent adds no mana when it enters under your control")
    void castByAnOpponentButEnteringUnderYourControlAddsNoMana() {
        harness.forceActivePlayer(player2);
        harness.castFromHand(player2, new CoalStoker(), "{3}{R}");
        harness.setHand(player1, List.of(new GatherSpecimens()));
        harness.addMana(player1, ManaColor.BLUE, 6);
        harness.passPriority(player2);
        harness.castInstant(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Coal Stoker");
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isZero();
    }
}
