package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.g.GarrukWildspeaker;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.w.WildGrowth;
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

@CardUsed({ExtendedAbsence.class, GarrukWildspeaker.class, GrizzlyBears.class, WildGrowth.class})
class ExtendedAbsenceTest extends BaseCardTest {

    @Test
    @DisplayName("Exiles target creature, deals 1 damage to each opponent and gains 1 life")
    void exilesCreatureDrainsOne() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        int p1Life = gd.getLife(player1.getId());
        int p2Life = gd.getLife(player2.getId());

        prepareSpell();
        harness.castAndResolveInstant(player1, 0, target.getId());

        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(target);
        assertThat(gd.getPlayerExiledCards(player2.getId())).contains(target.getCard());
        assertThat(gd.getLife(player2.getId())).isEqualTo(p2Life - 1);
        assertThat(gd.getLife(player1.getId())).isEqualTo(p1Life + 1);
    }

    @Test
    @DisplayName("Can exile a planeswalker")
    void exilesPlaneswalker() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GarrukWildspeaker());
        target.setCounterCount(CounterType.LOYALTY, 3);

        prepareSpell();
        harness.castAndResolveInstant(player1, 0, target.getId());

        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(target);
        assertThat(gd.getPlayerExiledCards(player2.getId())).contains(target.getCard());
    }

    @Test
    @DisplayName("Cannot target a noncreature nonplaneswalker permanent")
    void cannotTargetEnchantment() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new WildGrowth());
        UUID id = target.getId();

        prepareSpell();
        assertThatThrownBy(() -> harness.castInstant(player1, 0, id))
                .isInstanceOf(IllegalStateException.class);
    }

    private void prepareSpell() {
        harness.setHand(player1, List.of(new ExtendedAbsence()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
    }
}
