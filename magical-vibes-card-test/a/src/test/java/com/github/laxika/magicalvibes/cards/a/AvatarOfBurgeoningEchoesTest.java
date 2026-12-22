package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.j.JaceRealitySculptor;
import com.github.laxika.magicalvibes.cards.l.LilianaVess;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AvatarOfBurgeoningEchoes.class, JaceRealitySculptor.class, LilianaVess.class, Forest.class,
        GrizzlyBears.class})
class AvatarOfBurgeoningEchoesTest extends BaseCardTest {

    @Test
    @DisplayName("Landfall empowers Jace 2, creating a Jace token with 2 loyalty")
    void landfallEmpowersJace() {
        harness.addToBattlefield(player1, new AvatarOfBurgeoningEchoes());
        harness.setHand(player1, List.of(new Forest()));

        harness.playLand(player1, 0);
        harness.passBothPriorities();

        assertThat(jaces()).singleElement()
                .satisfies(j -> assertThat(j.getCounterCount(CounterType.LOYALTY)).isEqualTo(2));
    }

    @Test
    @DisplayName("An opponent's land entering does not empower Jace")
    void opponentLandDoesNotTrigger() {
        harness.addToBattlefield(player1, new AvatarOfBurgeoningEchoes());
        harness.setHand(player2, List.of(new Forest()));
        harness.forceActivePlayer(player2);

        harness.playLand(player2, 0);

        assertThat(gd.stack).isEmpty();
        assertThat(jaces()).isEmpty();
    }

    @Test
    @DisplayName("Planeswalkers you control gain -10: put a +1/+1 counter on target creature for each land you control")
    void grantedMinusTen() {
        harness.addToBattlefield(player1, new AvatarOfBurgeoningEchoes());
        harness.addToBattlefield(player1, new LilianaVess());
        harness.addToBattlefield(player1, new Forest());
        harness.addToBattlefield(player1, new Forest());
        harness.addToBattlefield(player1, new Forest());
        harness.addToBattlefield(player2, new GrizzlyBears());
        liliana().setCounterCount(CounterType.LOYALTY, 12);
        Permanent bears = gd.playerBattlefields.get(player2.getId()).getFirst();

        harness.activateAbility(player1, 1, 3, null, bears.getId());
        harness.passBothPriorities();

        assertThat(liliana().getCounterCount(CounterType.LOYALTY)).isEqualTo(2);
        assertThat(bears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
    }

    @Test
    @DisplayName("The granted -10 can't be activated with fewer than 10 loyalty")
    void cannotActivateWithoutEnoughLoyalty() {
        harness.addToBattlefield(player1, new AvatarOfBurgeoningEchoes());
        harness.addToBattlefield(player1, new LilianaVess());
        harness.addToBattlefield(player1, new GrizzlyBears());
        liliana().setCounterCount(CounterType.LOYALTY, 9);
        Permanent bears = gd.playerBattlefields.get(player1.getId()).get(2);

        assertThatThrownBy(() -> harness.activateAbility(player1, 1, 3, null, bears.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("The granted -10 can only target a creature")
    void cannotTargetNonCreature() {
        harness.addToBattlefield(player1, new AvatarOfBurgeoningEchoes());
        harness.addToBattlefield(player1, new LilianaVess());
        harness.addToBattlefield(player1, new Forest());
        liliana().setCounterCount(CounterType.LOYALTY, 10);
        Permanent forest = gd.playerBattlefields.get(player1.getId()).get(2);

        assertThatThrownBy(() -> harness.activateAbility(player1, 1, 3, null, forest.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("A second landfall puts two more loyalty counters on the existing Jace token")
    void secondLandfallUsesExistingJaceToken() {
        harness.addToBattlefield(player1, new AvatarOfBurgeoningEchoes());
        harness.setHand(player1, List.of(new Forest(), new Forest()));
        harness.allowAnotherLandPlay(player1);

        harness.playLand(player1, 0);
        harness.passBothPriorities();
        harness.playLand(player1, 0);
        harness.passBothPriorities();

        assertThat(jaces()).singleElement()
                .satisfies(j -> assertThat(j.getCounterCount(CounterType.LOYALTY)).isEqualTo(4));
    }

    @Test
    @DisplayName("Landfall creates a Jace token instead of putting counters on a nontoken Jace")
    void landfallIgnoresNontokenJace() {
        harness.addToBattlefield(player1, new AvatarOfBurgeoningEchoes());
        Permanent nontokenJace = harness.addToBattlefieldAndReturn(player1, new JaceRealitySculptor());
        nontokenJace.setCounterCount(CounterType.LOYALTY, 5);
        harness.setHand(player1, List.of(new Forest()));

        harness.playLand(player1, 0);
        harness.passBothPriorities();

        assertThat(nontokenJace.getCounterCount(CounterType.LOYALTY)).isEqualTo(5);
        assertThat(jaces()).singleElement()
                .satisfies(j -> assertThat(j.getCounterCount(CounterType.LOYALTY)).isEqualTo(2));
    }

    @Test
    @DisplayName("A Jace token can spend its last ten loyalty on the granted ability, which still resolves and counts only your lands")
    void jaceTokenSpendsAllLoyaltyOnGrantedAbility() {
        Permanent avatar = harness.addToBattlefieldAndReturn(player1, new AvatarOfBurgeoningEchoes());
        harness.addToBattlefield(player1, new Forest());
        harness.addToBattlefield(player2, new Forest());
        harness.setHand(player1, List.of(new Forest()));
        harness.playLand(player1, 0);
        harness.passBothPriorities();
        Permanent jace = jaces().getFirst();
        jace.setCounterCount(CounterType.LOYALTY, 10);

        harness.activateAbilityOfPermanent(player1, jace, 2, null, avatar.getId());
        assertThat(jaces()).isEmpty();
        harness.passBothPriorities();

        assertThat(avatar.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    @Test
    @DisplayName("The lands you control are counted as the granted ability resolves")
    void countsLandsOnResolution() {
        Permanent avatar = harness.addToBattlefieldAndReturn(player1, new AvatarOfBurgeoningEchoes());
        harness.addToBattlefield(player1, new LilianaVess());
        harness.addToBattlefield(player1, new Forest());
        liliana().setCounterCount(CounterType.LOYALTY, 12);

        harness.activateAbilityOfPermanent(player1, liliana(), 3, null, avatar.getId());
        harness.addToBattlefield(player1, new Forest());
        harness.passBothPriorities();

        assertThat(avatar.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    @Test
    @DisplayName("The granted ability shares the planeswalker's one loyalty activation each turn")
    void grantedAbilitySharesLoyaltyActivationLimit() {
        Permanent avatar = harness.addToBattlefieldAndReturn(player1, new AvatarOfBurgeoningEchoes());
        harness.addToBattlefield(player1, new LilianaVess());
        harness.addToBattlefield(player1, new Forest());
        liliana().setCounterCount(CounterType.LOYALTY, 20);
        harness.activateAbilityOfPermanent(player1, liliana(), 3, null, avatar.getId());
        harness.passBothPriorities();

        assertThatThrownBy(() -> harness.activateAbilityOfPermanent(player1, liliana(), 3, null, avatar.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Only one loyalty ability per planeswalker per turn");
        assertThat(liliana().getCounterCount(CounterType.LOYALTY)).isEqualTo(10);
    }

    @Test
    @DisplayName("Only planeswalkers you control have the granted ability")
    void opponentsPlaneswalkerDoesNotGainAbility() {
        harness.addToBattlefield(player1, new AvatarOfBurgeoningEchoes());
        Permanent own = harness.addToBattlefieldAndReturn(player1, new LilianaVess());
        Permanent opposing = harness.addToBattlefieldAndReturn(player2, new LilianaVess());

        assertThat(gqs.computeStaticBonus(gd, own).grantedActivatedAbilities()).hasSize(1);
        assertThat(gqs.computeStaticBonus(gd, opposing).grantedActivatedAbilities()).isEmpty();
    }

    private List<Permanent> jaces() {
        return gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> p.getCard().isToken() && "Jace".equals(p.getCard().getName()))
                .toList();
    }

    private Permanent liliana() {
        return gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> "Liliana Vess".equals(p.getCard().getName()))
                .findFirst().orElseThrow();
    }
}
