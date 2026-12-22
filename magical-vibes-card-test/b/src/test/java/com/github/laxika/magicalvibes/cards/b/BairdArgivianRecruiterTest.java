package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.f.Frogify;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.q.QueenAllenalOfRuadach;
import com.github.laxika.magicalvibes.cards.v.ValiantVeteran;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({BairdArgivianRecruiter.class, BeltOfGiantStrength.class, Frogify.class, GrizzlyBears.class,
        QueenAllenalOfRuadach.class, ValiantVeteran.class})
class BairdArgivianRecruiterTest extends BaseCardTest {

    @Test
    @DisplayName("Creates a Soldier token when you control a creature with greater power than base")
    void createsSoldierWhenYouControlModifiedCreature() {
        addBaird();
        Permanent bear = addCreatureReady(player1, new GrizzlyBears());
        PermanentGrants.setPowerBoost(gd, bear, 1);

        resolveEndStep();

        Permanent token = findToken();
        assertThat(token.getCard().getPower()).isEqualTo(1);
        assertThat(token.getCard().getToughness()).isEqualTo(1);
        assertThat(token.getCard().getColor()).isEqualTo(CardColor.WHITE);
        assertThat(token.getCard().getSubtypes()).containsExactly(CardSubtype.SOLDIER);
    }

    @Test
    @DisplayName("Does not create a token when your creatures have only base power")
    void doesNotCreateSoldierWhenNoModifiedCreature() {
        addBaird();
        addCreatureReady(player1, new GrizzlyBears());

        resolveEndStep();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .noneMatch(permanent -> permanent.getCard().isToken());
    }

    @Test
    @DisplayName("An opponent's modified creature does not satisfy the condition")
    void opponentModifiedCreatureDoesNotSatisfyCondition() {
        addBaird();
        Permanent opponentBear = addCreatureReady(player2, new GrizzlyBears());
        PermanentGrants.setPowerBoost(gd, opponentBear, 1);

        resolveEndStep();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .noneMatch(permanent -> permanent.getCard().isToken());
    }

    @Test
    @DisplayName("Baird's own boosted power satisfies the condition")
    void bairdCanSatisfyHisOwnCondition() {
        Permanent baird = harness.addToBattlefieldAndReturn(player1, new BairdArgivianRecruiter());
        PermanentGrants.setPowerBoost(gd, baird, 1);

        resolveEndStep();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(permanent -> permanent.getCard().isToken()).hasSize(1);
    }

    @Test
    @DisplayName("Creates no token if the condition is no longer true as the ability resolves")
    void conditionMustStillBeTrueWhenAbilityResolves() {
        Permanent baird = harness.addToBattlefieldAndReturn(player1, new BairdArgivianRecruiter());
        PermanentGrants.setPowerBoost(gd, baird, 1);
        beginEndStep();
        assertThat(gd.stack).hasSize(1);

        PermanentGrants.setPowerBoost(gd, baird, 0);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .noneMatch(permanent -> permanent.getCard().isToken());
    }

    @Test
    @DisplayName("Does not trigger when the condition is false as the end step begins")
    void doesNotTriggerWhenConditionIsFalseAtBeginningOfEndStep() {
        addBaird();

        beginEndStep();

        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Does not trigger during an opponent's end step")
    void doesNotTriggerDuringOpponentsEndStep() {
        Permanent baird = harness.addToBattlefieldAndReturn(player1, new BairdArgivianRecruiter());
        PermanentGrants.setPowerBoost(gd, baird, 1);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.passUntil(TurnStep.END_STEP);

        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Power set by a characteristic-defining ability is base power")
    void characteristicDefiningPowerIsBasePower() {
        addBaird();
        harness.addToBattlefield(player1, new QueenAllenalOfRuadach());

        beginEndStep();

        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Several creatures with boosted power still create only one token")
    void multipleQualifyingCreaturesStillCreateOnlyOneToken() {
        Permanent baird = harness.addToBattlefieldAndReturn(player1, new BairdArgivianRecruiter());
        PermanentGrants.setPowerBoost(gd, baird, 1);
        Permanent bear = addCreatureReady(player1, new GrizzlyBears());
        PermanentGrants.setPowerBoost(gd, bear, 1);

        resolveEndStep();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(permanent -> permanent.getCard().isToken()).hasSize(1);
    }

    @Test
    @DisplayName("A static power bonus from another permanent satisfies the condition")
    void staticBoostSatisfiesCondition() {
        addBaird();
        harness.addToBattlefield(player1, new ValiantVeteran());

        resolveEndStep();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(permanent -> permanent.getCard().isToken()).hasSize(1);
    }

    @Test
    @DisplayName("An effect that sets a higher base power does not satisfy the condition")
    void raisedBasePowerDoesNotSatisfyCondition() {
        addBaird();
        Permanent bear = addCreatureReady(player1, new GrizzlyBears());
        Permanent belt = harness.addToBattlefieldAndReturn(player1, new BeltOfGiantStrength());
        belt.setAttachedTo(bear.getId());

        beginEndStep();

        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Power is compared with the base power an effect set, not with the printed power")
    void counterOnCreatureWithLoweredBasePowerSatisfiesCondition() {
        addBaird();
        Permanent bear = addCreatureReady(player1, new GrizzlyBears());
        Permanent frogify = harness.addToBattlefieldAndReturn(player2, new Frogify());
        frogify.setAttachedTo(bear.getId());
        bear.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);

        resolveEndStep();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(permanent -> permanent.getCard().isToken()).hasSize(1);
    }

    private void addBaird() {
        harness.addToBattlefield(player1, new BairdArgivianRecruiter());
    }

    private Permanent findToken() {
        return gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().isToken())
                .findFirst()
                .orElseThrow();
    }

    private void resolveEndStep() {
        beginEndStep();
        if (!gd.stack.isEmpty()) {
            harness.passBothPriorities();
        }
    }

    private void beginEndStep() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passUntil(TurnStep.END_STEP);
    }
}
