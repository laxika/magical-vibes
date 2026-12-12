package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({HallwayHeckler.class, GrizzlyBears.class, LlanowarElves.class})
class HallwayHecklerTest extends BaseCardTest {

    @Test
    @DisplayName("Heckler enters prepared without a trigger on the stack")
    void entersPrepared() {
        Permanent heckler = castHeckler();

        assertThat(heckler.isPrepared()).isTrue();
        assertThat(heckler.getPreparedSpellCardId()).isNotNull();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Vicious Verse deals 1 damage to target opponent and unprepares the Heckler")
    void viciousVerseDamagesOpponent() {
        Permanent heckler = castHeckler();
        int life = gd.playerLifeTotals.get(player2.getId());

        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.castFromExile(player1, heckler.getPreparedSpellCardId(), player2.getId());
        assertThat(heckler.isPrepared()).isFalse();
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(life - 1);
    }

    @Test
    @DisplayName("Vicious Verse can't target its controller")
    void viciousVerseCantTargetYou() {
        Permanent heckler = castHeckler();

        harness.addMana(player1, ManaColor.RED, 1);
        assertThatThrownBy(() -> harness.castFromExile(player1, heckler.getPreparedSpellCardId(), player1.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Tapping and discarding a card draws a card")
    void rummages() {
        Permanent heckler = addCreatureReady(player1, new HallwayHeckler());
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.setLibrary(player1, List.of(new LlanowarElves()));

        harness.activateAbility(player1, 0, null, null);
        harness.handleCardChosen(player1, 0);
        harness.passBothPriorities();

        assertThat(heckler.isTapped()).isTrue();
        harness.assertInGraveyard(player1, "Grizzly Bears");
        harness.assertInHand(player1, "Llanowar Elves");
    }

    private Permanent castHeckler() {
        harness.setHand(player1, List.of(new HallwayHeckler()));
        harness.addMana(player1, ManaColor.RED, 3);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        return findPermanent(player1, "Hallway Heckler");
    }
}
