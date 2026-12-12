package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.a.AjaniGoldmane;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({RewriteRegrets.class, GrizzlyBears.class, AjaniGoldmane.class, Plains.class})
class RewriteRegretsTest extends BaseCardTest {

    @Test
    @DisplayName("Returns a creature card and creates a Jace token with two loyalty")
    void returnsCreatureAndEmpowersJace() {
        Card creature = new GrizzlyBears();
        cast(creature);

        harness.assertOnBattlefield(player1, "Grizzly Bears");
        assertThat(gd.playerGraveyards.get(player1.getId())).doesNotContain(creature);
        List<Permanent> jaces = jaceTokens();
        assertThat(jaces).hasSize(1);
        assertThat(jaces.getFirst().getCounterCount(CounterType.LOYALTY)).isEqualTo(2);
    }

    @Test
    @DisplayName("Returns a planeswalker card")
    void returnsPlaneswalker() {
        cast(new AjaniGoldmane());

        harness.assertOnBattlefield(player1, "Ajani Goldmane");
    }

    @Test
    @DisplayName("Cannot target a noncreature, nonplaneswalker card")
    void cannotTargetLand() {
        Card land = new Plains();
        prepare(land);

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, land.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    private void cast(Card target) {
        prepare(target);
        harness.castSorcery(player1, 0, target.getId());
        harness.passBothPriorities();
    }

    private void prepare(Card target) {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setGraveyard(player1, List.of(target));
        harness.setHand(player1, List.of(new RewriteRegrets()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
    }

    private List<Permanent> jaceTokens() {
        return gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> p.getCard().isToken() && "Jace".equals(p.getCard().getName()))
                .toList();
    }
}
