package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.k.KorHaven;
import com.github.laxika.magicalvibes.cards.m.Mossdog;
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

@CardUsed({AnimateLand.class, KorHaven.class, Mossdog.class})
class AnimateLandTest extends BaseCardTest {

    @Test
    @DisplayName("Animates target land into a 3/3 creature that is still a land")
    void animatesTargetLand() {
        Permanent land = harness.addToBattlefieldAndReturn(player1, new KorHaven());
        castAnimateLand(land);

        assertThat(gqs.isCreature(gd, land)).isTrue();
        assertThat(gqs.getEffectivePower(gd, land)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, land)).isEqualTo(3);
        assertThat(gqs.isLand(gd, land)).isTrue();
    }

    @Test
    @DisplayName("Can animate a land an opponent controls")
    void animatesOpponentLand() {
        Permanent land = harness.addToBattlefieldAndReturn(player2, new KorHaven());
        castAnimateLand(land);

        assertThat(gqs.isCreature(gd, land)).isTrue();
    }

    @Test
    @DisplayName("Animation wears off at end of turn")
    void animationWearsOff() {
        Permanent land = harness.addToBattlefieldAndReturn(player1, new KorHaven());
        castAnimateLand(land);

        harness.passUntil(TurnStep.CLEANUP);

        assertThat(gqs.isCreature(gd, land)).isFalse();
        assertThat(gqs.isLand(gd, land)).isTrue();
    }

    @Test
    @DisplayName("Cannot target a nonland permanent")
    void cannotTargetNonLand() {
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new Mossdog());
        harness.setHand(player1, List.of(new AnimateLand()));
        harness.addMana(player1, ManaColor.GREEN, 1);

        assertThatThrownBy(() -> harness.castInstant(player1, 0, creature.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Animating a tapped land does not untap it")
    void tappedLandRemainsTapped() {
        Permanent land = harness.addToBattlefieldAndReturn(player1, new KorHaven());
        harness.activateAbility(player1, 0, 0, null, null);

        castAnimateLand(land);

        assertThat(gqs.isCreature(gd, land)).isTrue();
        assertThat(land.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Animated land retains its mana ability")
    void retainsManaAbility() {
        Permanent land = harness.addToBattlefieldAndReturn(player1, new KorHaven());
        land.setSummoningSick(false);
        castAnimateLand(land);

        harness.activateAbility(player1, 0, 0, null, null);

        assertThat(land.isTapped()).isTrue();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isEqualTo(1);
        assertThat(gqs.isCreature(gd, land)).isTrue();
    }

    @Test
    @DisplayName("Only the targeted land becomes a creature")
    void doesNotAnimateOtherLands() {
        Permanent land = harness.addToBattlefieldAndReturn(player1, new KorHaven());
        Permanent otherLand = harness.addToBattlefieldAndReturn(player2, new KorHaven());

        castAnimateLand(land);

        assertThat(gqs.isCreature(gd, land)).isTrue();
        assertThat(gqs.isCreature(gd, otherLand)).isFalse();
    }

    @Test
    @DisplayName("Animation sets base power and toughness before applying counters")
    void countersApplyOnTopOfAnimation() {
        Permanent land = harness.addToBattlefieldAndReturn(player1, new KorHaven());
        land.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);

        castAnimateLand(land);

        assertThat(gqs.getEffectivePower(gd, land)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, land)).isEqualTo(5);
    }

    @Test
    @DisplayName("A land that came under its controller's control this turn can't use its tap ability once animated")
    void newlyControlledLandCannotTapForManaOnceAnimated() {
        Permanent land = harness.addToBattlefieldAndReturn(player1, new KorHaven());
        land.setSummoningSick(true);
        castAnimateLand(land);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, null))
                .isInstanceOf(IllegalStateException.class);

        assertThat(land.isTapped()).isFalse();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isZero();
    }

    @Test
    @DisplayName("A land that came under its controller's control this turn can't attack once animated")
    void newlyControlledLandCannotAttack() {
        Permanent land = harness.addToBattlefieldAndReturn(player1, new KorHaven());
        land.setSummoningSick(true);
        castAnimateLand(land);

        assertThatThrownBy(() -> declareAttackers(List.of(0)))
                .isInstanceOf(IllegalStateException.class);

        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("A land controlled since the start of the turn can attack for 3 once animated")
    void animatedLandAttacksForThree() {
        Permanent land = harness.addToBattlefieldAndReturn(player1, new KorHaven());
        land.setSummoningSick(false);
        castAnimateLand(land);

        declareAttackers(List.of(0));
        resolveCombat();

        assertThat(land.isTapped()).isTrue();
        harness.assertLife(player2, 17);
    }

    @Test
    @DisplayName("Does nothing if the target land leaves the battlefield before resolution")
    void doesNothingIfTargetLeaves() {
        Permanent land = harness.addToBattlefieldAndReturn(player1, new KorHaven());
        Permanent otherLand = harness.addToBattlefieldAndReturn(player2, new KorHaven());
        harness.setHand(player1, List.of(new AnimateLand()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.castInstant(player1, 0, land.getId());
        gd.playerBattlefields.get(player1.getId()).remove(land);

        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gqs.isCreature(gd, otherLand)).isFalse();
        harness.assertInGraveyard(player1, "Animate Land");
    }

    private void castAnimateLand(Permanent target) {
        harness.setHand(player1, List.of(new AnimateLand()));
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.castAndResolveInstant(player1, 0, target.getId());
    }
}
