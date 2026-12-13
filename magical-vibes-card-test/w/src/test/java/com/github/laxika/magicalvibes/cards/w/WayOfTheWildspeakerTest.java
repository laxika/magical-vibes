package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.l.LilianaVess;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({WayOfTheWildspeaker.class, LilianaVess.class})
class WayOfTheWildspeakerTest extends BaseCardTest {

    @Test
    @DisplayName("Entering empowers Jace 7, creating a Jace token with 7 loyalty")
    void entersEmpowersJaceSeven() {
        harness.setHand(player1, List.of(new WayOfTheWildspeaker()));
        harness.addMana(player1, ManaColor.GREEN, 5);

        harness.castEnchantment(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(p -> p.getCard().isToken() && "Jace".equals(p.getCard().getName()))
                .singleElement()
                .satisfies(j -> assertThat(j.getCounterCount(CounterType.LOYALTY)).isEqualTo(7));
    }

    @Test
    @DisplayName("Planeswalkers you control gain -4: create a 4/4 green Beast token with trample")
    void grantedMinusFourCreatesBeast() {
        harness.addToBattlefield(player1, new WayOfTheWildspeaker());
        harness.addToBattlefield(player1, new LilianaVess());
        liliana().setCounterCount(CounterType.LOYALTY, 5);

        harness.activateAbility(player1, 1, 3, null, null);
        harness.passBothPriorities();

        assertThat(liliana().getCounterCount(CounterType.LOYALTY)).isEqualTo(1);
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anySatisfy(p -> {
                    assertThat(p.getCard().isToken()).isTrue();
                    assertThat(p.getCard().getSubtypes()).contains(CardSubtype.BEAST);
                    assertThat(p.getEffectivePower()).isEqualTo(4);
                    assertThat(p.getEffectiveToughness()).isEqualTo(4);
                    assertThat(gqs.hasKeyword(gd, p, Keyword.TRAMPLE)).isTrue();
                });
    }

    @Test
    @DisplayName("The granted -4 can't be activated with fewer than 4 loyalty")
    void cannotActivateWithoutEnoughLoyalty() {
        harness.addToBattlefield(player1, new WayOfTheWildspeaker());
        harness.addToBattlefield(player1, new LilianaVess());
        liliana().setCounterCount(CounterType.LOYALTY, 3);

        assertThatThrownBy(() -> harness.activateAbility(player1, 1, 3, null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("An opponent's planeswalkers don't gain the -4")
    void opponentPlaneswalkersDoNotGainAbility() {
        harness.addToBattlefield(player1, new WayOfTheWildspeaker());
        harness.addToBattlefield(player2, new LilianaVess());
        harness.forceActivePlayer(player2);
        Permanent opposing = gd.playerBattlefields.get(player2.getId()).getFirst();
        opposing.setCounterCount(CounterType.LOYALTY, 5);

        assertThatThrownBy(() -> harness.activateAbility(player2, 0, 3, null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    private Permanent liliana() {
        return gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> "Liliana Vess".equals(p.getCard().getName()))
                .findFirst().orElseThrow();
    }
}
