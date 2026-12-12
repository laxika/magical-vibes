package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.b.BlackKnight;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.SavannahLions;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({PreciseRedaction.class, SavannahLions.class, BlackKnight.class, GrizzlyBears.class})
class PreciseRedactionTest extends BaseCardTest {

    private void opponentCasts(Card creature, ManaColor color, int amount) {
        harness.setHand(player2, List.of(creature));
        harness.addMana(player2, color, amount);
        harness.setHand(player1, List.of(new PreciseRedaction()));
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.forceActivePlayer(player2);
        harness.castCreature(player2, 0);
        harness.passPriority(player2);
    }

    @Test
    @DisplayName("Counters a white spell")
    void countersWhiteSpell() {
        SavannahLions lions = new SavannahLions();
        opponentCasts(lions, ManaColor.WHITE, 1);

        harness.castAndResolveInstant(player1, 0, lions.getId());

        assertThat(gd.stack).isEmpty();
        harness.assertInGraveyard(player2, "Savannah Lions");
        harness.assertNotOnBattlefield(player2, "Savannah Lions");
    }

    @Test
    @DisplayName("Counters a black spell")
    void countersBlackSpell() {
        BlackKnight knight = new BlackKnight();
        opponentCasts(knight, ManaColor.BLACK, 2);

        harness.castAndResolveInstant(player1, 0, knight.getId());

        assertThat(gd.stack).isEmpty();
        harness.assertInGraveyard(player2, "Black Knight");
        harness.assertNotOnBattlefield(player2, "Black Knight");
    }

    @Test
    @DisplayName("Cannot target a spell that is neither white nor black")
    void cannotTargetGreenSpell() {
        GrizzlyBears bears = new GrizzlyBears();
        opponentCasts(bears, ManaColor.GREEN, 2);

        assertThatThrownBy(() -> harness.castInstant(player1, 0, bears.getId()))
                .isInstanceOf(IllegalStateException.class);
    }
}
