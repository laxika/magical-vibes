package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.b.BlindingMage;
import com.github.laxika.magicalvibes.cards.b.BlossomingDefense;
import com.github.laxika.magicalvibes.cards.f.FountainOfYouth;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.i.ImpoliteEntrance;
import com.github.laxika.magicalvibes.cards.s.Sear;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AbigaleEloquentFirstYear.class, BlindingMage.class, GrizzlyBears.class, FountainOfYouth.class,
        BlossomingDefense.class, ImpoliteEntrance.class, Sear.class})
class AbigaleEloquentFirstYearTest extends BaseCardTest {

    @Test
    @DisplayName("ETB removes abilities and puts flying, first strike, and lifelink counters on another creature")
    void etbRemovesAbilitiesAndPutsKeywordCounters() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new BlindingMage());
        target.setSummoningSick(false);
        harness.setHand(player1, List.of(new AbigaleEloquentFirstYear()));
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.castCreature(player1, 0, List.of(target.getId()));
        resolveAllTriggers();

        assertThat(target.getCounterCount(CounterType.FLYING)).isEqualTo(1);
        assertThat(target.getCounterCount(CounterType.FIRST_STRIKE)).isEqualTo(1);
        assertThat(target.getCounterCount(CounterType.LIFELINK)).isEqualTo(1);
        assertThat(gqs.hasKeyword(gd, target, Keyword.FLYING)).isTrue();
        assertThat(gqs.hasKeyword(gd, target, Keyword.FIRST_STRIKE)).isTrue();
        assertThat(gqs.hasKeyword(gd, target, Keyword.LIFELINK)).isTrue();

        harness.addMana(player1, ManaColor.WHITE, 1);
        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, target.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Permanent has no activated ability");
    }

    @Test
    @DisplayName("Keyword counters remain after the turn ends")
    void keywordCountersRemainAfterEndOfTurn() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new AbigaleEloquentFirstYear()));
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.castCreature(player1, 0, List.of(target.getId()));
        resolveAllTriggers();

        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        gd.interaction.clearAwaitingInput();
        harness.passUntil(player2, TurnStep.UPKEEP);

        assertThat(target.getCounterCount(CounterType.FLYING)).isEqualTo(1);
        assertThat(target.getCounterCount(CounterType.FIRST_STRIKE)).isEqualTo(1);
        assertThat(target.getCounterCount(CounterType.LIFELINK)).isEqualTo(1);
        assertThat(gqs.hasKeyword(gd, target, Keyword.FLYING)).isTrue();
        assertThat(gqs.hasKeyword(gd, target, Keyword.FIRST_STRIKE)).isTrue();
        assertThat(gqs.hasKeyword(gd, target, Keyword.LIFELINK)).isTrue();
    }

    @Test
    @DisplayName("ETB can resolve without choosing a target")
    void etbCanResolveWithoutTarget() {
        harness.setHand(player1, List.of(new AbigaleEloquentFirstYear()));
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.castCreature(player1, 0);
        resolveAllTriggers();

        assertThat(gd.stack).isEmpty();
        harness.assertOnBattlefield(player1, "Abigale, Eloquent First-Year");
    }

    @Test
    @DisplayName("ETB cannot target a noncreature permanent")
    void cannotTargetNoncreaturePermanent() {
        harness.addToBattlefield(player1, new FountainOfYouth());
        harness.setHand(player1, List.of(new AbigaleEloquentFirstYear()));
        harness.addMana(player1, ManaColor.WHITE, 2);

        assertThatThrownBy(() -> harness.castCreature(player1, 0,
                List.of(harness.getPermanentId(player1, "Fountain of Youth"))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Target must be another creature");
    }

    @Test
    @DisplayName("The target's original abilities remain lost on subsequent turns")
    void abilityLossDoesNotExpireAtEndOfTurn() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new BlindingMage());
        target.setSummoningSick(false);
        harness.setHand(player1, List.of(new AbigaleEloquentFirstYear()));
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.castCreature(player1, 0, List.of(target.getId()));
        resolveAllTriggers();
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        gd.interaction.clearAwaitingInput();
        harness.passUntil(player2, TurnStep.UPKEEP);

        harness.addMana(player1, ManaColor.WHITE, 1);
        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, target.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Permanent has no activated ability");
    }

    @Test
    @DisplayName("Choosing no target leaves another creature unchanged")
    void decliningTargetLeavesOtherCreatureUnchanged() {
        Permanent other = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new AbigaleEloquentFirstYear()));
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.castCreature(player1, 0, List.of());
        resolveAllTriggers();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertNoKeywordCounters(other);
    }

    @Test
    @DisplayName("Abigale is not offered as a target of her own ability")
    void cannotTargetHerself() {
        Permanent other = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new AbigaleEloquentFirstYear()));
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class).validIds())
                .contains(other.getId())
                .doesNotContain(harness.getPermanentId(player1, "Abigale, Eloquent First-Year"));
    }

    @Test
    @DisplayName("Abilities gained before the ETB resolves are lost")
    void removesAbilitiesGainedEarlier() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        castImpoliteEntrance(target);
        assertThat(gqs.hasKeyword(gd, target, Keyword.TRAMPLE)).isTrue();

        harness.setHand(player1, List.of(new AbigaleEloquentFirstYear()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.castCreature(player1, 0, List.of(target.getId()));
        resolveAllTriggers();

        assertThat(gqs.hasKeyword(gd, target, Keyword.TRAMPLE)).isFalse();
        assertThat(gqs.hasKeyword(gd, target, Keyword.HASTE)).isFalse();
        assertThat(gqs.hasKeyword(gd, target, Keyword.FLYING)).isTrue();
    }

    @Test
    @DisplayName("Abilities gained after the ETB resolves are kept")
    void keepsAbilitiesGainedLater() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new AbigaleEloquentFirstYear()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.castCreature(player1, 0, List.of(target.getId()));
        resolveAllTriggers();

        castImpoliteEntrance(target);

        assertThat(gqs.hasKeyword(gd, target, Keyword.TRAMPLE)).isTrue();
        assertThat(gqs.hasKeyword(gd, target, Keyword.HASTE)).isTrue();
        assertThat(gqs.hasKeyword(gd, target, Keyword.FLYING)).isTrue();
    }

    @Test
    @DisplayName("The ETB still resolves, and its ability loss lasts, when Abigale dies in response")
    void resolvesAfterAbigaleLeaves() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new BlindingMage());
        target.setSummoningSick(false);
        harness.setHand(player1, List.of(new AbigaleEloquentFirstYear()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.castCreature(player1, 0, List.of(target.getId()));
        harness.passBothPriorities();
        assertThat(gd.stack).hasSize(1);

        harness.setHand(player2, List.of(new Sear()));
        harness.addMana(player2, ManaColor.RED, 2);
        harness.castInstant(player2, 0, harness.getPermanentId(player1, "Abigale, Eloquent First-Year"));
        harness.passBothPriorities();
        harness.assertInGraveyard(player1, "Abigale, Eloquent First-Year");
        assertThat(gd.stack).hasSize(1);
        assertNoKeywordCounters(target);
        resolveAllTriggers();

        assertThat(gqs.hasKeyword(gd, target, Keyword.FLYING)).isTrue();
        assertThat(gqs.hasKeyword(gd, target, Keyword.FIRST_STRIKE)).isTrue();
        assertThat(gqs.hasKeyword(gd, target, Keyword.LIFELINK)).isTrue();
        harness.addMana(player1, ManaColor.WHITE, 1);
        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, target.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Permanent has no activated ability");
    }

    @Test
    @DisplayName("The ETB does nothing when its target gains hexproof in response")
    void doesNothingWhenTargetBecomesIllegal() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new AbigaleEloquentFirstYear()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.castCreature(player1, 0, List.of(target.getId()));
        harness.passBothPriorities();
        assertThat(gd.stack).hasSize(1);

        harness.setHand(player2, List.of(new BlossomingDefense()));
        harness.addMana(player2, ManaColor.GREEN, 1);
        harness.castInstant(player2, 0, target.getId());
        resolveAllTriggers();

        assertThat(gqs.hasKeyword(gd, target, Keyword.HEXPROOF)).isTrue();
        assertNoKeywordCounters(target);
    }

    private void castImpoliteEntrance(Permanent target) {
        harness.setHand(player1, List.of(new ImpoliteEntrance()));
        harness.setLibrary(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castAndResolveSorcery(player1, 0, 0, target.getId());
    }

    private void assertNoKeywordCounters(Permanent permanent) {
        assertThat(permanent.getCounterCount(CounterType.FLYING)).isZero();
        assertThat(permanent.getCounterCount(CounterType.FIRST_STRIKE)).isZero();
        assertThat(permanent.getCounterCount(CounterType.LIFELINK)).isZero();
    }

    @Test
    @DisplayName("ETB can target an opponent's creature")
    void canTargetOpponentsCreature() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new AbigaleEloquentFirstYear()));
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.castCreature(player1, 0, List.of(target.getId()));
        resolveAllTriggers();

        assertThat(target.getCounterCount(CounterType.FLYING)).isEqualTo(1);
        assertThat(target.getCounterCount(CounterType.FIRST_STRIKE)).isEqualTo(1);
        assertThat(target.getCounterCount(CounterType.LIFELINK)).isEqualTo(1);
        assertThat(gqs.hasKeyword(gd, target, Keyword.FLYING)).isTrue();
        assertThat(gqs.hasKeyword(gd, target, Keyword.FIRST_STRIKE)).isTrue();
        assertThat(gqs.hasKeyword(gd, target, Keyword.LIFELINK)).isTrue();
    }
}
