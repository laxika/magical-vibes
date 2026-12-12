package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.l.LilianaOfTheVeil;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({CompelBrutality.class, GrizzlyBears.class, HillGiant.class, LilianaOfTheVeil.class})
class CompelBrutalityTest extends BaseCardTest {

    @Test
    @DisplayName("Creature mode: your creature deals damage equal to its power to an opponent's creature")
    void creatureModeDealsPowerDamage() {
        Permanent giant = addCreatureReady(player1, new HillGiant());
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());

        cast(0, List.of(giant.getId(), bears.getId()));

        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(bears);
        assertThat(giant.getMarkedDamage()).isZero();
    }

    @Test
    @DisplayName("Creature mode: can deal damage to an opponent's planeswalker")
    void creatureModeHitsPlaneswalker() {
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        Permanent liliana = addPlaneswalker(player2, 5);

        cast(0, List.of(bears.getId(), liliana.getId()));

        assertThat(liliana.getCounterCount(CounterType.LOYALTY)).isEqualTo(3);
    }

    @Test
    @DisplayName("Planeswalker mode: your planeswalker deals damage equal to its loyalty")
    void planeswalkerModeDealsLoyaltyDamage() {
        Permanent liliana = addPlaneswalker(player1, 2);
        Permanent giant = addCreatureReady(player2, new HillGiant());

        cast(1, List.of(liliana.getId(), giant.getId()));

        assertThat(giant.getMarkedDamage()).isEqualTo(2);
        assertThat(liliana.getCounterCount(CounterType.LOYALTY)).isEqualTo(2);
    }

    @Test
    @DisplayName("Creature mode cannot use an opponent's creature as the source")
    void creatureModeRejectsOpponentSource() {
        Permanent theirs = addCreatureReady(player2, new HillGiant());
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());

        assertThatThrownBy(() -> cast(0, List.of(theirs.getId(), bears.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Cannot target a creature you control as the recipient")
    void rejectsOwnRecipient() {
        Permanent giant = addCreatureReady(player1, new HillGiant());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());

        assertThatThrownBy(() -> cast(0, List.of(giant.getId(), bears.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Planeswalker mode requires a planeswalker you control as the source")
    void planeswalkerModeRejectsCreatureSource() {
        Permanent giant = addCreatureReady(player1, new HillGiant());
        Permanent bears = addCreatureReady(player2, new GrizzlyBears());

        assertThatThrownBy(() -> cast(1, List.of(giant.getId(), bears.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    private Permanent addPlaneswalker(com.github.laxika.magicalvibes.model.Player player, int loyalty) {
        Permanent pw = harness.addToBattlefieldAndReturn(player, new LilianaOfTheVeil());
        pw.setCounterCount(CounterType.LOYALTY, loyalty);
        return pw;
    }

    private void cast(int mode, List<UUID> targets) {
        harness.setHand(player1, List.of(new CompelBrutality()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.castModalInstant(player1, 0, mode, targets);
        harness.passBothPriorities();
    }
}
