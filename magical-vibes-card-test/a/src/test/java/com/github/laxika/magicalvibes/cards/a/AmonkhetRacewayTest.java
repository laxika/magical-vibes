package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.rules.AttackHistory;
import com.github.laxika.magicalvibes.service.effect.normalfx.LifeSupport;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GlintHornBuccaneer;
import com.github.laxika.magicalvibes.cards.k.KeenBuccaneer;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AmonkhetRaceway.class, Forest.class, GlintHornBuccaneer.class, KeenBuccaneer.class})
class AmonkhetRacewayTest extends BaseCardTest {

    @Test
    @DisplayName("Starts its controller's engines at speed 1 and speed increases only once in a turn")
    void startsEnginesAndIncreasesSpeedOnlyOncePerTurn() {
        addRaceway(player1);
        forceSorcerySpeed(player1);
        harness.runStateBasedActions();

        assertThat(gd.playerSpeeds.get(player1.getId())).isEqualTo(1);

        harness.inMutationScope(() -> {
            GameTestEngineContext.get().getBean(LifeSupport.class).lifeLost(gd, player2.getId(), 1);
            GameTestEngineContext.get().getBean(LifeSupport.class).lifeLost(gd, player2.getId(), 1);
        });

        assertThat(gd.playerSpeeds.get(player1.getId())).isEqualTo(1);
        harness.passBothPriorities();
        assertThat(gd.playerSpeeds.get(player1.getId())).isEqualTo(2);

        harness.inMutationScope(() ->
                GameTestEngineContext.get().getBean(LifeSupport.class).lifeLost(gd, player2.getId(), 1));
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerSpeeds.get(player1.getId())).isEqualTo(2);
    }

    @Test
    @DisplayName("Taps for one colorless mana without max speed")
    void tapsForColorlessMana() {
        addRaceway(player1);
        forceSorcerySpeed(player1);

        harness.activateAbility(player1, 0, 0, null, null);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.COLORLESS)).isEqualTo(1);
    }

    @Test
    @DisplayName("At max speed, grants haste that wears off at end of turn")
    void maxSpeedAbilityGrantsHasteUntilEndOfTurn() {
        addRaceway(player1);
        Permanent target = addCreatureReady(player1, new KeenBuccaneer());
        gd.playerSpeeds.put(player1.getId(), 4);
        forceSorcerySpeed(player1);

        harness.activateAbility(player1, 0, 1, null, target.getId());
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, target, Keyword.HASTE)).isTrue();

        harness.forceStep(TurnStep.END_STEP);
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, target, Keyword.HASTE)).isFalse();
    }

    @Test
    @DisplayName("The haste ability needs max speed and a creature target")
    void maxSpeedAbilityRequiresMaxSpeedAndCreatureTarget() {
        Permanent raceway = addRaceway(player1);
        Permanent land = harness.addToBattlefieldAndReturn(player1, new Forest());
        gd.playerSpeeds.put(player1.getId(), 3);
        forceSorcerySpeed(player1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 1, null, land.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("max speed");

        gd.playerSpeeds.put(player1.getId(), 4);
        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 1, null, land.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("creature");
        assertThat(raceway).isIn(gd.playerBattlefields.get(player1.getId()));
    }

    @Test
    @DisplayName("The haste ability is unavailable until the increase to speed 4 resolves")
    void cannotGrantHasteBeforeSpeedIncreaseResolves() {
        addRaceway(player1);
        Permanent target = addCreatureReady(player1, new KeenBuccaneer());
        gd.playerSpeeds.put(player1.getId(), 3);
        forceSorcerySpeed(player1);

        harness.inMutationScope(() ->
                GameTestEngineContext.get().getBean(LifeSupport.class).lifeLost(gd, player2.getId(), 1));

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 1, null, target.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("max speed");

        harness.passBothPriorities();
        assertThat(gd.playerSpeeds.get(player1.getId())).isEqualTo(4);
        harness.activateAbility(player1, 0, 1, null, target.getId());
        harness.passBothPriorities();
        assertThat(gqs.hasKeyword(gd, target, Keyword.HASTE)).isTrue();
    }

    @Test
    @DisplayName("Life loss on the opponent's turn does not increase speed")
    void lifeLossOnOpponentsTurnDoesNotIncreaseSpeed() {
        addRaceway(player1);
        harness.runStateBasedActions();
        forceSorcerySpeed(player2);

        harness.inMutationScope(() -> {
            GameTestEngineContext.get().getBean(LifeSupport.class).lifeLost(gd, player2.getId(), 1);
            GameTestEngineContext.get().getBean(LifeSupport.class).lifeLost(gd, player1.getId(), 1);
        });

        assertThat(gd.playerSpeeds.get(player1.getId())).isEqualTo(1);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Controlling more Raceways does not reset existing speed")
    void existingSpeedIsNotResetByAnotherRaceway() {
        gd.playerSpeeds.put(player1.getId(), 3);
        addRaceway(player1);
        addRaceway(player1);

        harness.runStateBasedActions();

        assertThat(gd.playerSpeeds.get(player1.getId())).isEqualTo(3);
    }

    @Test
    @DisplayName("Speed stays and can still increase after Raceway leaves the battlefield")
    void speedPersistsAfterRacewayLeavesBattlefield() {
        Permanent raceway = addRaceway(player1);
        forceSorcerySpeed(player1);
        harness.runStateBasedActions();
        gd.playerBattlefields.get(player1.getId()).remove(raceway);
        harness.runStateBasedActions();

        assertThat(gd.playerSpeeds.get(player1.getId())).isEqualTo(1);
        harness.inMutationScope(() ->
                GameTestEngineContext.get().getBean(LifeSupport.class).lifeLost(gd, player2.getId(), 1));
        harness.passBothPriorities();

        assertThat(gd.playerSpeeds.get(player1.getId())).isEqualTo(2);
    }

    @Test
    @DisplayName("Its controller's own life loss does not increase speed, and speed stops at 4")
    void ownLifeLossDoesNotIncreaseSpeedAndMaxSpeedCannotIncreaseFurther() {
        addRaceway(player1);
        forceSorcerySpeed(player1);
        harness.runStateBasedActions();

        harness.inMutationScope(() ->
                GameTestEngineContext.get().getBean(LifeSupport.class).lifeLost(gd, player1.getId(), 1));
        assertThat(gd.playerSpeeds.get(player1.getId())).isEqualTo(1);
        assertThat(gd.stack).isEmpty();

        gd.playerSpeeds.put(player1.getId(), 4);
        harness.inMutationScope(() ->
                GameTestEngineContext.get().getBean(LifeSupport.class).lifeLost(gd, player2.getId(), 1));
        assertThat(gd.playerSpeeds.get(player1.getId())).isEqualTo(4);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Can give an opponent's creature haste on their turn, even if max speed is lost before resolution")
    void canGrantHasteToOpponentsCreatureAtInstantSpeedAndAfterLosingMaxSpeed() {
        Permanent raceway = addRaceway(player1);
        Permanent target = addCreatureReady(player2, new KeenBuccaneer());
        gd.playerSpeeds.put(player1.getId(), 4);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.UPKEEP);

        harness.activateAbility(player1, 0, 1, null, target.getId());
        assertThat(raceway.isTapped()).isTrue();
        assertThat(gqs.hasKeyword(gd, target, Keyword.HASTE)).isFalse();
        gd.playerSpeeds.put(player1.getId(), 3);
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, target, Keyword.HASTE)).isTrue();
    }

    @Test
    @DisplayName("Playing Raceway starts only its controller's engines")
    void playingRacewayStartsOnlyItsControllersEngines() {
        harness.setHand(player1, List.of(new AmonkhetRaceway()));
        forceSorcerySpeed(player1);

        harness.playLand(player1, 0);

        assertThat(gd.playerSpeeds.get(player1.getId())).isEqualTo(1);
        assertThat(gd.playerSpeeds).doesNotContainKey(player2.getId());
    }

    @Test
    @DisplayName("A creature that came under its controller's control this turn can attack after gaining haste")
    void summoningSickCreatureCanAttackWithGrantedHaste() {
        addRaceway(player1);
        Permanent target = harness.addToBattlefieldAndReturn(player1, new KeenBuccaneer());
        target.setSummoningSick(true);
        gd.playerSpeeds.put(player1.getId(), 4);
        forceSorcerySpeed(player1);

        harness.activateAbility(player1, 0, 1, null, target.getId());
        harness.passBothPriorities();
        declareAttackers(List.of(1));

        assertThat(AttackHistory.creatureAttacked(gd.turnHistory(), target.getId())).isTrue();
    }

    @Test
    @DisplayName("The haste ability can't be activated after Raceway was tapped for mana")
    void cannotGrantHasteAfterTappingForMana() {
        addRaceway(player1);
        Permanent target = addCreatureReady(player1, new KeenBuccaneer());
        gd.playerSpeeds.put(player1.getId(), 4);
        forceSorcerySpeed(player1);

        harness.activateAbility(player1, 0, 0, null, null);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 1, null, target.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("tapped");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Speed can increase again on its controller's next turn")
    void speedIncreasesAgainOnNextTurn() {
        addRaceway(player1);
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
        harness.setLibrary(player2, List.of(new Forest(), new Forest()));
        forceSorcerySpeed(player1);
        harness.runStateBasedActions();
        harness.inMutationScope(() -> harness.getLifeSupport()
                .applyLifeLoss(gd, player2.getId(), 1, "Life loss"));
        harness.passBothPriorities();
        assertThat(gd.playerSpeeds.get(player1.getId())).isEqualTo(2);

        harness.passUntil(player1, TurnStep.UPKEEP);
        harness.inMutationScope(() -> harness.getLifeSupport()
                .applyLifeLoss(gd, player2.getId(), 1, "Life loss"));
        harness.passBothPriorities();

        assertThat(gd.playerSpeeds.get(player1.getId())).isEqualTo(3);
    }

    @Test
    @CardUsed({AmonkhetRaceway.class, Forest.class, GlintHornBuccaneer.class})
    @DisplayName("Speed that already increased this turn does not increase again when an opponent loses life in the cleanup step")
    void speedDoesNotIncreaseAgainDuringCleanupStep() {
        addRaceway(player1);
        addCreatureReady(player1, new GlintHornBuccaneer());
        harness.setHand(player1, List.of(new Forest(), new Forest(), new Forest(), new Forest(),
                new Forest(), new Forest(), new Forest(), new Forest()));
        harness.setLife(player2, 20);
        forceSorcerySpeed(player1);
        harness.runStateBasedActions();
        harness.inMutationScope(() -> harness.getLifeSupport()
                .applyLifeLoss(gd, player2.getId(), 1, "Life loss"));
        harness.passBothPriorities();
        assertThat(gd.playerSpeeds.get(player1.getId())).isEqualTo(2);

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        gs.advanceStep(gd);
        harness.handleCardChosen(player1, 0);
        harness.passUntil(player2, TurnStep.UPKEEP);

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(18);
        assertThat(gd.playerSpeeds.get(player1.getId())).isEqualTo(2);
    }

    private Permanent addRaceway(Player player) {
        return harness.addToBattlefieldAndReturn(player, new AmonkhetRaceway());
    }

    private void forceSorcerySpeed(Player player) {
        harness.forceActivePlayer(player);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
    }
}
