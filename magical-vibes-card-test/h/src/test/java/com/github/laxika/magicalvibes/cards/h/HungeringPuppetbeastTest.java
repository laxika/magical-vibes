package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.p.PropheticPrism;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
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

@CardUsed({HungeringPuppetbeast.class, PropheticPrism.class})
class HungeringPuppetbeastTest extends BaseCardTest {

    @Test
    @DisplayName("Entering creates a red and green Heartwood token that taps for R or G")
    void entersCreatesHeartwood() {
        harness.setHand(player1, List.of(new HungeringPuppetbeast()));
        harness.addMana(player1, ManaColor.GREEN, 5);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        Permanent heartwood = findPermanent(player1, "Heartwood");
        assertThat(heartwood.getCard().hasType(CardType.ARTIFACT)).isTrue();
        assertThat(heartwood.getCard().getColors()).containsExactlyInAnyOrder(CardColor.RED, CardColor.GREEN);
        assertThat(gqs.hasEffectiveSubtype(gd, heartwood, CardSubtype.HEARTWOOD)).isTrue();

        int index = gd.playerBattlefields.get(player1.getId()).indexOf(heartwood);
        harness.activateAbility(player1, index, 0, null, null);
        harness.handleListChoice(player1, "RED");
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isEqualTo(1);
    }

    @Test
    @DisplayName("Sacrificing another artifact puts a +1/+1 counter on it and grants the chosen keyword until end of turn")
    void sacrificeGrowsAndGrantsChosenKeyword() {
        Permanent beast = addCreatureReady(player1, new HungeringPuppetbeast());
        harness.addToBattlefield(player1, new PropheticPrism());
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 0, 0, null, null);
        harness.assertInGraveyard(player1, "Prophetic Prism");
        harness.passBothPriorities();
        harness.handleListChoice(player1, "HEXPROOF");

        assertThat(beast.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gqs.hasKeyword(gd, beast, Keyword.HEXPROOF)).isTrue();
        assertThat(gqs.hasKeyword(gd, beast, Keyword.TRAMPLE)).isFalse();

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, beast, Keyword.HEXPROOF)).isFalse();
        assertThat(beast.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Can choose haste")
    void canChooseHaste() {
        Permanent beast = addCreatureReady(player1, new HungeringPuppetbeast());
        harness.addToBattlefield(player1, new PropheticPrism());
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();
        harness.handleListChoice(player1, "HASTE");

        assertThat(gqs.hasKeyword(gd, beast, Keyword.HASTE)).isTrue();
    }

    @Test
    @DisplayName("Cannot sacrifice itself to pay the cost")
    void cannotSacrificeItself() {
        Permanent beast = addCreatureReady(player1, new HungeringPuppetbeast());
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(beast);
    }
}
