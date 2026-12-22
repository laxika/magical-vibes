package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.d.Diminish;
import com.github.laxika.magicalvibes.cards.f.FountainOfYouth;
import com.github.laxika.magicalvibes.cards.s.SerraAngel;
import com.github.laxika.magicalvibes.cards.w.WrathOfGod;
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

@CardUsed({AboutFace.class, AlmostPerfect.class, Diminish.class, FountainOfYouth.class, SerraAngel.class,
        WrathOfGod.class})
class AlmostPerfectTest extends BaseCardTest {

    @Test
    @DisplayName("Almost Perfect sets the enchanted creature's base power and toughness to 9/10 and grants indestructible")
    void setsBasePowerToughnessAndGrantsIndestructible() {
        Permanent angel = harness.addToBattlefieldAndReturn(player2, new SerraAngel());

        castAndResolve(angel);

        assertThat(gqs.getEffectivePower(gd, angel)).isEqualTo(9);
        assertThat(gqs.getEffectiveToughness(gd, angel)).isEqualTo(10);
        assertThat(gqs.hasKeyword(gd, angel, Keyword.INDESTRUCTIBLE)).isTrue();
    }

    @Test
    @DisplayName("Removing Almost Perfect restores the creature's original characteristics")
    void removingAuraRestoresCreature() {
        Permanent angel = harness.addToBattlefieldAndReturn(player2, new SerraAngel());

        castAndResolve(angel);

        Permanent aura = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard() instanceof AlmostPerfect)
                .findFirst()
                .orElseThrow();
        gd.playerBattlefields.get(player1.getId()).remove(aura);

        assertThat(gqs.getEffectivePower(gd, angel)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, angel)).isEqualTo(4);
        assertThat(gqs.hasKeyword(gd, angel, Keyword.INDESTRUCTIBLE)).isFalse();
    }

    @Test
    @DisplayName("Almost Perfect can target only a creature")
    void cannotTargetNoncreaturePermanent() {
        Permanent fountain = harness.addToBattlefieldAndReturn(player2, new FountainOfYouth());
        harness.setHand(player1, List.of(new AlmostPerfect()));
        addManaForAlmostPerfect();

        assertThatThrownBy(() -> harness.castEnchantment(player1, 0, fountain.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Target must be a creature");
    }

    @Test
    @DisplayName("Almost Perfect overwrites an earlier effect that set the creature's base power and toughness")
    void overwritesEarlierBasePowerAndToughness() {
        Permanent angel = harness.addToBattlefieldAndReturn(player1, new SerraAngel());
        castDiminish(angel);
        assertThat(gqs.getEffectivePower(gd, angel)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, angel)).isEqualTo(1);

        castAndResolve(angel);

        assertThat(gqs.getEffectivePower(gd, angel)).isEqualTo(9);
        assertThat(gqs.getEffectiveToughness(gd, angel)).isEqualTo(10);
    }

    @Test
    @DisplayName("A later effect that sets base power and toughness overwrites Almost Perfect but leaves indestructible")
    void laterBasePowerAndToughnessOverwritesAura() {
        Permanent angel = harness.addToBattlefieldAndReturn(player1, new SerraAngel());
        castAndResolve(angel);

        castDiminish(angel);

        assertThat(gqs.getEffectivePower(gd, angel)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, angel)).isEqualTo(1);
        assertThat(gqs.hasKeyword(gd, angel, Keyword.INDESTRUCTIBLE)).isTrue();
    }

    @Test
    @DisplayName("An earlier power and toughness switch still applies to the base values set by Almost Perfect")
    void earlierSwitchAppliesToNewBasePowerAndToughness() {
        Permanent angel = harness.addToBattlefieldAndReturn(player1, new SerraAngel());
        harness.setHand(player1, List.of(new AboutFace()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castAndResolveInstant(player1, 0, angel.getId());

        castAndResolve(angel);

        assertThat(gqs.getEffectivePower(gd, angel)).isEqualTo(10);
        assertThat(gqs.getEffectiveToughness(gd, angel)).isEqualTo(9);
    }

    @Test
    @DisplayName("Counters apply on top of the 9/10 base and the creature keeps its own abilities")
    void countersApplyOnTopOfTheNewBasePowerAndToughness() {
        Permanent angel = harness.addToBattlefieldAndReturn(player1, new SerraAngel());
        angel.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);

        castAndResolve(angel);

        assertThat(gqs.getEffectivePower(gd, angel)).isEqualTo(11);
        assertThat(gqs.getEffectiveToughness(gd, angel)).isEqualTo(12);
        assertThat(gqs.hasKeyword(gd, angel, Keyword.FLYING)).isTrue();
        assertThat(gqs.hasKeyword(gd, angel, Keyword.VIGILANCE)).isTrue();
    }

    @Test
    @DisplayName("Only the enchanted creature is indestructible and survives a destroy-all-creatures effect")
    void onlyTheEnchantedCreatureSurvivesDestroyAllCreatures() {
        Permanent enchanted = harness.addToBattlefieldAndReturn(player1, new SerraAngel());
        Permanent other = harness.addToBattlefieldAndReturn(player2, new SerraAngel());
        castAndResolve(enchanted);

        assertThat(gqs.getEffectivePower(gd, other)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, other)).isEqualTo(4);
        assertThat(gqs.hasKeyword(gd, other, Keyword.INDESTRUCTIBLE)).isFalse();

        harness.setHand(player1, List.of(new WrathOfGod()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castAndResolveSorcery(player1, 0, 0);

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(enchanted);
        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(other);
        harness.assertInGraveyard(player2, "Serra Angel");
        harness.assertOnBattlefield(player1, "Almost Perfect");
    }

    private void castAndResolve(Permanent target) {
        harness.setHand(player1, List.of(new AlmostPerfect()));
        addManaForAlmostPerfect();
        harness.castEnchantment(player1, 0, target.getId());
        harness.passBothPriorities();
    }

    private void castDiminish(Permanent target) {
        harness.setHand(player1, List.of(new Diminish()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castAndResolveInstant(player1, 0, target.getId());
    }

    private void addManaForAlmostPerfect() {
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 4);
    }
}
