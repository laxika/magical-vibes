package com.github.laxika.magicalvibes.cards.y;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.i.IsamaruHoundOfKonda;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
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

@CardUsed({YoshimaruScrappyStray.class, GrizzlyBears.class, HillGiant.class, LlanowarElves.class,
        IsamaruHoundOfKonda.class})
class YoshimaruScrappyStrayTest extends BaseCardTest {

    @Test
    @DisplayName("Enter trigger makes another creature you control fight a creature an opponent controls")
    void enterTriggerFights() {
        Permanent giant = harness.addToBattlefieldAndReturn(player1, new HillGiant());
        Permanent elves = harness.addToBattlefieldAndReturn(player2, new LlanowarElves());
        castYoshimaru(List.of(giant.getId(), elves.getId()));

        harness.assertInGraveyard(player2, "Llanowar Elves");
        assertThat(giant.getMarkedDamage()).isEqualTo(1);
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(giant);
    }

    @Test
    @DisplayName("Enter trigger can choose no creature an opponent controls, and nothing fights")
    void enterTriggerWithoutOpponentTarget() {
        Permanent giant = harness.addToBattlefieldAndReturn(player1, new HillGiant());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        castYoshimaru(List.of(giant.getId()));

        assertThat(gd.playerBattlefields.get(player2.getId())).contains(bears);
        assertThat(bears.getMarkedDamage()).isZero();
        assertThat(giant.getMarkedDamage()).isZero();
    }

    @Test
    @DisplayName("Enter trigger cannot make Yoshimaru itself the fighter")
    void cannotTargetItself() {
        Permanent elves = harness.addToBattlefieldAndReturn(player2, new LlanowarElves());
        harness.setHand(player1, List.of(new YoshimaruScrappyStray()));
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player2.getId())).contains(elves);
        assertThat(elves.getMarkedDamage()).isZero();
        assertThat(findPermanent(player1, "Yoshimaru, Scrappy Stray").getMarkedDamage()).isZero();
    }

    @Test
    @DisplayName("{6}: puts a +1/+1 counter on target nonlegendary creature")
    void activatedAbilityAddsCounter() {
        harness.addToBattlefield(player1, new YoshimaruScrappyStray());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.addMana(player1, ManaColor.COLORLESS, 6);

        harness.activateAbility(player1, 0, null, bears.getId());
        harness.passBothPriorities();

        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("{6} ability cannot target a legendary creature")
    void activatedAbilityRejectsLegendary() {
        harness.addToBattlefield(player1, new YoshimaruScrappyStray());
        Permanent isamaru = harness.addToBattlefieldAndReturn(player1, new IsamaruHoundOfKonda());
        harness.addMana(player1, ManaColor.COLORLESS, 6);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, isamaru.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    private void castYoshimaru(List<UUID> targets) {
        harness.setHand(player1, List.of(new YoshimaruScrappyStray()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.castCreature(player1, 0, targets);
        harness.passBothPriorities();
        harness.passBothPriorities();
    }
}
