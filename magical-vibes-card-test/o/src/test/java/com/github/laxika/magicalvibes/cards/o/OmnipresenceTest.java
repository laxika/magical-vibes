package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({Omnipresence.class, GrizzlyBears.class, Shock.class})
class OmnipresenceTest extends BaseCardTest {

    @Test
    @DisplayName("Casts a spell from hand for free when its mana value is within the creature count")
    void castsFreeWithinCreatureCount() {
        harness.addToBattlefield(player1, new Omnipresence());
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new GrizzlyBears()));

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())
                .stream().filter(p -> p.getCard().getName().equals("Grizzly Bears"))).hasSize(3);
    }

    @Test
    @DisplayName("Can't cast a spell for free when its mana value exceeds the creature count")
    void cannotCastFreeAboveCreatureCount() {
        harness.addToBattlefield(player1, new Omnipresence());
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new GrizzlyBears()));

        assertThatThrownBy(() -> harness.castCreature(player1, 0))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("With no creatures, even a one-mana spell must be paid for")
    void noCreaturesNoFreeCast() {
        harness.addToBattlefield(player1, new Omnipresence());
        harness.setHand(player1, List.of(new Shock()));

        assertThatThrownBy(() -> harness.castInstant(player1, 0, player2.getId()))
                .isInstanceOf(IllegalStateException.class);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castAndResolveInstant(player1, 0, player2.getId());
        harness.assertLife(player2, 18);
    }

    @Test
    @DisplayName("Opponent gets no free cast from it")
    void opponentDoesNotBenefit() {
        harness.addToBattlefield(player1, new Omnipresence());
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.forceActivePlayer(player2);
        harness.setHand(player2, List.of(new Shock()));

        assertThatThrownBy(() -> harness.castInstant(player2, 0, player1.getId()))
                .isInstanceOf(IllegalStateException.class);
    }
}
