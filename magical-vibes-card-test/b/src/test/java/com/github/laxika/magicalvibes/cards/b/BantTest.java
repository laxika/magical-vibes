package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.a.AkrasanSquire;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.planar.PlanarObject;
import com.github.laxika.magicalvibes.model.planar.PlanechaseState;
import com.github.laxika.magicalvibes.service.planar.PlanechaseService;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({Bant.class, AkrasanSquire.class, GrizzlyBears.class, HillGiant.class})
class BantTest extends BaseCardTest {

    private PlanechaseService planar;

    @BeforeEach
    void preparePlane() {
        planar = GameTestEngineContext.get().getBean(PlanechaseService.class);
        gd.planechase = new PlanechaseState();
        gd.planechase.controllerId = player1.getId();
        gd.planechase.faceUp.add(new PlanarObject(new Bant(), gd.nextTimestamp()));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
    }

    @Test
    @DisplayName("A creature attacking alone gets +1/+1 from its own granted exalted")
    void creaturesAttackingAloneGetPlusOnePlusOne() {
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());

        declareAttackers(player1, List.of(0));
        resolveAllTriggers();

        assertThat(gqs.getEffectivePower(gd, attacker)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, attacker)).isEqualTo(3);
    }

    @Test
    @DisplayName("Two creatures attacking together get no exalted bonus")
    void creaturesAttackingTogetherDoNotGetExaltedBoost() {
        Permanent first = addCreatureReady(player1, new GrizzlyBears());
        Permanent second = addCreatureReady(player1, new GrizzlyBears());

        declareAttackers(player1, List.of(0, 1));
        resolveAllTriggers();

        assertThat(gqs.getEffectivePower(gd, first)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, first)).isEqualTo(2);
        assertThat(gqs.getEffectivePower(gd, second)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, second)).isEqualTo(2);
    }

    @Test
    @DisplayName("A lone attacker gets +1/+1 for each creature its controller controls, not for an opponent's")
    void loneAttackerGetsExaltedFromEachCreatureItsControllerControls() {
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());
        Permanent supporter = addCreatureReady(player1, new HillGiant());
        addCreatureReady(player2, new GrizzlyBears());

        declareAttackers(player1, List.of(0));
        resolveAllTriggers();

        assertThat(gqs.getEffectivePower(gd, attacker)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, attacker)).isEqualTo(4);
        assertThat(gqs.getEffectivePower(gd, supporter)).isEqualTo(3);
    }

    @Test
    @DisplayName("Creatures of a player who isn't the planar controller have exalted too")
    void opposingPlayerAlsoGetsExaltedFromEachOfTheirCreatures() {
        addCreatureReady(player1, new GrizzlyBears());
        Permanent attacker = addCreatureReady(player2, new GrizzlyBears());
        addCreatureReady(player2, new HillGiant());

        declareAttackers(player2, List.of(0));
        resolveAllTriggers();

        assertThat(gqs.getEffectivePower(gd, attacker)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, attacker)).isEqualTo(4);
    }

    @Test
    @DisplayName("A creature with printed exalted triggers once for it and once for the exalted Bant grants")
    void printedAndGrantedExaltedBothTrigger() {
        Permanent squire = addCreatureReady(player1, new AkrasanSquire());

        declareAttackers(player1, List.of(0));
        resolveAllTriggers();

        assertThat(gqs.getEffectivePower(gd, squire)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, squire)).isEqualTo(3);
    }

    @Test
    @DisplayName("A face-down creature whose hidden card has exalted still has the exalted Bant grants")
    void faceDownCreatureWithHiddenExaltedUsesGrantedExalted() {
        Permanent hiddenSquire = faceDown(player1, new AkrasanSquire());
        assertThat(gqs.hasKeyword(gd, hiddenSquire, Keyword.EXALTED)).isTrue();

        declareAttackers(player1, List.of(0));
        resolveAllTriggers();

        assertThat(gqs.getEffectivePower(gd, hiddenSquire)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, hiddenSquire)).isEqualTo(3);
    }

    @Test
    @DisplayName("Creatures don't have exalted once Bant is no longer face up")
    void creaturesDoNotGetExaltedAfterBantStopsBeingFaceUp() {
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());
        gd.planechase.faceUp.clear();

        declareAttackers(player1, List.of(0));
        resolveAllTriggers();

        assertThat(gqs.getEffectivePower(gd, attacker)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, attacker)).isEqualTo(2);
    }

    @Test
    @DisplayName("The chaos ability can target an opponent's creature")
    void chaosCanProtectAnOpponentsCreature() {
        Permanent target = addCreatureReady(player2, new GrizzlyBears());

        resolveChaosOn(target);

        assertThat(target.getCounterCount(CounterType.DIVINITY)).isOne();
        assertThat(gqs.hasKeyword(gd, target, Keyword.INDESTRUCTIBLE)).isTrue();
    }

    @Test
    @DisplayName("Indestructible ends with the last divinity counter and doesn't return with a new one")
    void chaosProtectionDoesNotRestartWhenANewDivinityCounterIsAdded() {
        Permanent target = addCreatureReady(player1, new GrizzlyBears());

        resolveChaosOn(target);

        target.setCounterCount(CounterType.DIVINITY, 2);
        assertThat(gqs.hasKeyword(gd, target, Keyword.INDESTRUCTIBLE)).isTrue();
        target.setCounterCount(CounterType.DIVINITY, 1);
        assertThat(gqs.hasKeyword(gd, target, Keyword.INDESTRUCTIBLE)).isTrue();
        target.setCounterCount(CounterType.DIVINITY, 0);
        assertThat(gqs.hasKeyword(gd, target, Keyword.INDESTRUCTIBLE)).isFalse();

        target.setCounterCount(CounterType.DIVINITY, 1);
        assertThat(gqs.hasKeyword(gd, target, Keyword.INDESTRUCTIBLE)).isFalse();
    }

    @Test
    @DisplayName("A divinity counter moved to another creature doesn't take indestructible with it")
    void movedDivinityCounterDoesNotGrantIndestructible() {
        Permanent target = addCreatureReady(player1, new GrizzlyBears());
        Permanent other = addCreatureReady(player1, new GrizzlyBears());

        resolveChaosOn(target);
        target.setCounterCount(CounterType.DIVINITY, 0);
        other.setCounterCount(CounterType.DIVINITY, 1);

        assertThat(gqs.hasKeyword(gd, target, Keyword.INDESTRUCTIBLE)).isFalse();
        assertThat(gqs.hasKeyword(gd, other, Keyword.INDESTRUCTIBLE)).isFalse();
    }

    @Test
    @DisplayName("A second chaos ability makes a creature that lost its divinity counter indestructible again")
    void secondChaosProtectsTheCreatureAgain() {
        Permanent target = addCreatureReady(player1, new GrizzlyBears());

        resolveChaosOn(target);
        target.setCounterCount(CounterType.DIVINITY, 0);
        assertThat(gqs.hasKeyword(gd, target, Keyword.INDESTRUCTIBLE)).isFalse();

        resolveChaosOn(target);

        assertThat(target.getCounterCount(CounterType.DIVINITY)).isOne();
        assertThat(gqs.hasKeyword(gd, target, Keyword.INDESTRUCTIBLE)).isTrue();
    }

    @Test
    @DisplayName("Chaos targets a green or white but not a red creature, and indestructible outlasts Bant being face up")
    void chaosPutsDivinityCounterOnEligibleCreatureAndGrantsCounterBoundIndestructible() {
        Permanent target = addCreatureReady(player1, new GrizzlyBears());
        Permanent white = addCreatureReady(player1, new AkrasanSquire());
        Permanent ineligible = addCreatureReady(player2, new HillGiant());

        harness.inMutationScope(() -> planar.chaos(gd));
        harness.beginTriggerChoices();

        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice.validIds()).contains(target.getId(), white.getId()).doesNotContain(ineligible.getId());

        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();

        assertThat(target.getCounterCount(CounterType.DIVINITY)).isOne();
        assertThat(gqs.hasKeyword(gd, target, Keyword.INDESTRUCTIBLE)).isTrue();
        assertThat(gqs.hasKeyword(gd, ineligible, Keyword.INDESTRUCTIBLE)).isFalse();

        gd.planechase.faceUp.clear();
        assertThat(gqs.hasKeyword(gd, target, Keyword.INDESTRUCTIBLE)).isTrue();

        target.setCounterCount(CounterType.DIVINITY, 0);
        assertThat(gqs.hasKeyword(gd, target, Keyword.INDESTRUCTIBLE)).isFalse();
    }

    private void resolveChaosOn(Permanent target) {
        harness.inMutationScope(() -> planar.chaos(gd));
        harness.beginTriggerChoices();
        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();
    }
}
