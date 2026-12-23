package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.e.EvolvingWilds;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.s.SpreadingSeas;
import com.github.laxika.magicalvibes.cards.t.TribalFlames;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({BarrysLand.class, BloodMoon.class, EvolvingWilds.class, Forest.class, SpreadingSeas.class,
        TribalFlames.class})
class BarrysLandTest extends BaseCardTest {

    @Test
    @DisplayName("Taps for one colorless mana without using the stack, and only once")
    void tapsForColorless() {
        Permanent land = harness.addToBattlefieldAndReturn(player1, new BarrysLand());

        harness.activateAbility(player1, 0, null, null);

        assertThat(land.isTapped()).isTrue();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isEqualTo(1);
        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isEqualTo(1);
    }

    @Test
    @DisplayName("Cloud isn't a basic land type, so it doesn't count for domain")
    void doesNotCountForDomain() {
        harness.addToBattlefield(player1, new BarrysLand());
        harness.addToBattlefield(player1, new Forest());
        harness.setLife(player2, 20);
        harness.setHand(player1, List.of(new TribalFlames()));
        harness.addMana(player1, ManaColor.RED, 2);

        harness.castAndResolveSorcery(player1, 0, player2.getId());

        harness.assertLife(player2, 19);
    }

    @Test
    @DisplayName("Can be found by a search for a basic land card")
    void foundByBasicLandSearch() {
        harness.setLibrary(player1, List.of(new BarrysLand()));
        harness.addToBattlefield(player1, new EvolvingWilds());

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);

        assertThat(findPermanent(player1, "Barry's Land").isTapped()).isTrue();
    }

    @Test
    @DisplayName("Blood Moon doesn't affect it because it is a basic land")
    void unaffectedByBloodMoon() {
        Permanent land = harness.addToBattlefieldAndReturn(player1, new BarrysLand());
        harness.addToBattlefield(player2, new BloodMoon());

        assertThat(gqs.effectiveLandTypes(gd, land)).containsExactly(CardSubtype.CLOUD);
        harness.tapPermanent(player1, 0);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isZero();
    }

    @Test
    @DisplayName("Becoming an Island replaces the Cloud type and the colorless mana ability")
    void becomingIslandReplacesTypeAndAbility() {
        Permanent land = harness.addToBattlefieldAndReturn(player1, new BarrysLand());
        harness.setLibrary(player1, List.of(new Forest()));
        harness.setHand(player1, List.of(new SpreadingSeas()));
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.castEnchantment(player1, 0, land.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gqs.effectiveLandTypes(gd, land)).containsExactly(CardSubtype.ISLAND);
        harness.activateAbility(player1, 0, null, null);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLUE)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isZero();
    }
}
