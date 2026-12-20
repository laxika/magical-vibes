package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.s.SyndicateTrafficker;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({GalliaTragicHost.class, SyndicateTrafficker.class})
class GalliaTragicHostTest extends BaseCardTest {

    @Test
    @DisplayName("The graveyard ability returns Gallia tapped with a +1/+1 counter, exiling another creature card")
    void graveyardAbilityReturnsSelfTappedWithCounter() {
        GalliaTragicHost gallia = new GalliaTragicHost();
        SyndicateTrafficker payment = new SyndicateTrafficker();
        harness.setGraveyard(player1, List.of(payment, gallia));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.activateGraveyardAbility(player1, 1);
        harness.handleGraveyardCardChosen(player1, 0);
        harness.passBothPriorities();

        Permanent returned = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> p.getCard() == gallia).findFirst().orElseThrow();
        assertThat(returned.isTapped()).isTrue();
        assertThat(returned.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(payment);
    }

    @Test
    @DisplayName("The graveyard ability requires another creature card to exile")
    void requiresAnotherCreatureCard() {
        harness.setGraveyard(player1, List.of(new GalliaTragicHost()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        assertThatThrownBy(() -> harness.activateGraveyardAbility(player1, 0))
                .isInstanceOf(IllegalStateException.class);

        harness.assertInGraveyard(player1, "Gallia, Tragic Host");
        assertThat(gd.stack).isEmpty();
    }
}
