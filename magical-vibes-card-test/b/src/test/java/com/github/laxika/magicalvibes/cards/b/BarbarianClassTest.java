package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.c.ContactOtherPlane;
import com.github.laxika.magicalvibes.cards.c.ContentiousPlan;
import com.github.laxika.magicalvibes.cards.e.EbonyFly;
import com.github.laxika.magicalvibes.cards.h.HillGiantHerdgorger;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.service.effect.normalfx.D20RollService;
import com.github.laxika.magicalvibes.service.effect.normalfx.DiceRollService;
import com.github.laxika.magicalvibes.service.effect.normalfx.RollD20EffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.RollDiceEffectHandler;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({BarbarianClass.class, ContactOtherPlane.class, HillGiantHerdgorger.class, ContentiousPlan.class,
        EbonyFly.class})
class BarbarianClassTest extends BaseCardTest {

    private RollD20EffectHandler rollD20EffectHandler;
    private D20RollService originalD20RollService;
    private RollDiceEffectHandler rollDiceEffectHandler;
    private DiceRollService originalDiceRollService;

    @BeforeEach
    void captureRollServices() {
        rollD20EffectHandler = GameTestEngineContext.get().getBean(RollD20EffectHandler.class);
        originalD20RollService = (D20RollService) ReflectionTestUtils.getField(
                rollD20EffectHandler, "d20RollService");
        ReflectionTestUtils.setField(rollD20EffectHandler, "d20RollService", wired(new FixedD20RollService(9)));
        rollDiceEffectHandler = GameTestEngineContext.get().getBean(RollDiceEffectHandler.class);
        originalDiceRollService = (DiceRollService) ReflectionTestUtils.getField(
                rollDiceEffectHandler, "diceRollService");
    }

    @AfterEach
    void restoreRollServices() {
        ReflectionTestUtils.setField(rollD20EffectHandler, "d20RollService", originalD20RollService);
        ReflectionTestUtils.setField(rollDiceEffectHandler, "diceRollService", originalDiceRollService);
    }

    @Test
    @DisplayName("The level 2 ability doesn't trigger while the Class is level 1")
    void levelTwoAbilityDoesNotTriggerBeforeTheClassReachesLevelTwo() {
        harness.addToBattlefield(player1, new BarbarianClass());
        harness.addToBattlefield(player1, new HillGiantHerdgorger());
        prepareRoll(List.of(new HillGiantHerdgorger(), new HillGiantHerdgorger()));

        harness.castAndResolveInstant(player1, 0);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
    }

    @Test
    @DisplayName("At level 2, rolling a die gives target creature you control +2/+0 and menace")
    void levelTwoAbilityBoostsTargetCreatureAndGrantsMenaceUntilEndOfTurn() {
        Permanent barbarianClass = harness.addToBattlefieldAndReturn(player1, new BarbarianClass());
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new HillGiantHerdgorger());
        Permanent opponentCreature = harness.addToBattlefieldAndReturn(player2, new HillGiantHerdgorger());
        levelUpToTwo(barbarianClass);
        prepareRoll(List.of(new HillGiantHerdgorger(), new HillGiantHerdgorger()));

        harness.castAndResolveInstant(player1, 0);

        PendingInteraction.PermanentChoice choice = gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.validIds()).containsExactly(creature.getId());
        assertThat(choice.validIds()).doesNotContain(opponentCreature.getId());

        harness.handlePermanentChosen(player1, creature.getId());
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, creature)).isEqualTo(2);
        assertThat(PermanentGrants.toughnessBoostOf(gd, creature)).isZero();
        assertThat(gqs.hasKeyword(gd, creature, Keyword.MENACE)).isTrue();
    }

    @Test
    @DisplayName("At level 3, only creatures you control have haste")
    void levelThreeGivesHasteToCreaturesYouControl() {
        Permanent barbarianClass = harness.addToBattlefieldAndReturn(player1, new BarbarianClass());
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new HillGiantHerdgorger());
        Permanent opponentCreature = harness.addToBattlefieldAndReturn(player2, new HillGiantHerdgorger());
        levelUpToThree(barbarianClass);

        assertThat(gqs.hasKeyword(gd, creature, Keyword.HASTE)).isTrue();
        assertThat(gqs.hasKeyword(gd, opponentCreature, Keyword.HASTE)).isFalse();
    }

    @Test
    @CardUsed({BarbarianClass.class, ContentiousPlan.class, HillGiantHerdgorger.class})
    @DisplayName("A class level isn't a counter, so the Class can't be chosen for proliferate")
    void classLevelDoesNotMakeTheClassEligibleForProliferate() {
        Permanent barbarianClass = harness.addToBattlefieldAndReturn(player1, new BarbarianClass());
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new HillGiantHerdgorger());
        levelUpToTwo(barbarianClass);
        harness.setLibrary(player1, List.of(new HillGiantHerdgorger()));
        harness.setHand(player1, List.of(new ContentiousPlan()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castAndResolveSorcery(player1, 0, 0);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gqs.hasKeyword(gd, creature, Keyword.HASTE)).isFalse();
    }

    @Test
    @DisplayName("Two Classes add two dice to a d20 roll and the highest result is kept")
    void advantageKeepsTheHigherRollAndStacksAcrossClasses() {
        harness.addToBattlefield(player1, new BarbarianClass());
        harness.addToBattlefield(player1, new BarbarianClass());
        SequenceD20RollService rolls = new SequenceD20RollService(2, 9, 5);
        ReflectionTestUtils.setField(rollD20EffectHandler, "d20RollService", wired(rolls));
        prepareRoll(List.of(new HillGiantHerdgorger(), new HillGiantHerdgorger()));

        harness.castAndResolveInstant(player1, 0);

        assertThat(rolls.calls).isEqualTo(3);
        assertThat(gd.gameLog).anyMatch(log -> log.plainText().contains("Contact Other Plane: 9."));
        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
    }

    @Test
    @DisplayName("An opponent's Class doesn't add a die to your roll")
    void opponentsClassDoesNotAddDiceToYourRoll() {
        harness.addToBattlefield(player2, new BarbarianClass());
        SequenceD20RollService rolls = new SequenceD20RollService(2);
        ReflectionTestUtils.setField(rollD20EffectHandler, "d20RollService", wired(rolls));
        prepareRoll(List.of(new HillGiantHerdgorger(), new HillGiantHerdgorger()));

        harness.castAndResolveInstant(player1, 0);

        assertThat(rolls.calls).isEqualTo(1);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("A level 3 Class keeps its level 2 ability, which triggers once per roll despite the ignored die")
    void levelThreeRetainsTheLevelTwoTriggerAndIgnoredDiceDoNotCreateExtraTriggers() {
        Permanent barbarianClass = harness.addToBattlefieldAndReturn(player1, new BarbarianClass());
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new HillGiantHerdgorger());
        levelUpToThree(barbarianClass);
        prepareRoll(List.of(new HillGiantHerdgorger(), new HillGiantHerdgorger()));

        harness.castAndResolveInstant(player1, 0);
        harness.handlePermanentChosen(player1, creature.getId());
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, creature)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, creature, Keyword.MENACE)).isTrue();
        assertThat(gqs.hasKeyword(gd, creature, Keyword.HASTE)).isTrue();
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("A level can't be skipped or gained outside your main phase")
    void cannotSkipLevelTwoOrLevelUpOutsideYourMainPhase() {
        Permanent barbarianClass = harness.addToBattlefieldAndReturn(player1, new BarbarianClass());
        prepareForSorcery();
        harness.addMana(player1, ManaColor.RED, 5);

        assertThatThrownBy(() -> harness.activateAbility(player1, battlefieldIndex(barbarianClass), 1, null, null))
                .isInstanceOf(IllegalStateException.class);

        harness.forceStep(TurnStep.END_STEP);
        assertThatThrownBy(() -> harness.activateAbility(player1, battlefieldIndex(barbarianClass), 0, null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("The level 2 ability resolves after the Class leaves, and its boost ends at end of turn")
    void pendingLevelTwoTriggerSurvivesClassRemovalAndExpiresAtEndOfTurn() {
        Permanent barbarianClass = harness.addToBattlefieldAndReturn(player1, new BarbarianClass());
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new HillGiantHerdgorger());
        levelUpToTwo(barbarianClass);
        prepareRoll(List.of(new HillGiantHerdgorger(), new HillGiantHerdgorger()));
        harness.castAndResolveInstant(player1, 0);
        harness.handlePermanentChosen(player1, creature.getId());
        harness.inMutationScope(() -> harness.getPermanentRemovalService()
                .removePermanentToGraveyard(gd, barbarianClass));

        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, creature)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, creature, Keyword.MENACE)).isTrue();

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, creature)).isZero();
        assertThat(gqs.hasKeyword(gd, creature, Keyword.MENACE)).isFalse();
    }

    @Test
    @DisplayName("A d6 roll gets an extra die and ignores the lowest result")
    void advantageAppliesToD6Rolls() {
        harness.addToBattlefield(player1, new BarbarianClass());

        Permanent fly = animateEbonyFlyWithRolls(2, 5);

        assertThat(gqs.getEffectivePower(gd, fly)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, fly)).isEqualTo(5);
    }

    @Test
    @DisplayName("A face-down Barbarian Class has no abilities, so it adds no die to a d6 roll")
    void faceDownClassDoesNotAddADieToD6Rolls() {
        faceDown(player1, new BarbarianClass());

        Permanent fly = animateEbonyFlyWithRolls(2, 5);

        assertThat(gqs.getEffectivePower(gd, fly)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, fly)).isEqualTo(2);
    }

    @Test
    @DisplayName("The level 2 ability doesn't trigger when an opponent rolls a die")
    void levelTwoAbilityDoesNotTriggerForAnOpponentsRoll() {
        Permanent barbarianClass = harness.addToBattlefieldAndReturn(player2, new BarbarianClass());
        barbarianClass.setClassLevel(2);
        harness.addToBattlefield(player2, new HillGiantHerdgorger());
        prepareRoll(List.of(new HillGiantHerdgorger(), new HillGiantHerdgorger()));

        harness.castAndResolveInstant(player1, 0);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("The level 2 ability can't be activated again once the Class is level 2")
    void cannotRepeatLevelTwo() {
        Permanent barbarianClass = harness.addToBattlefieldAndReturn(player1, new BarbarianClass());
        levelUpToTwo(barbarianClass);
        prepareForSorcery();
        harness.addMana(player1, ManaColor.RED, 2);

        assertThatThrownBy(() -> harness.activateAbility(player1, battlefieldIndex(barbarianClass), 0, null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    private Permanent animateEbonyFlyWithRolls(int... results) {
        SequenceDiceRollService rolls = new SequenceDiceRollService(results);
        ReflectionTestUtils.setField(rolls, "gameQueryService",
                ReflectionTestUtils.getField(originalDiceRollService, "gameQueryService"));
        ReflectionTestUtils.setField(rollDiceEffectHandler, "diceRollService", rolls);
        Permanent fly = addCreatureReady(player1, new EbonyFly());
        prepareForSorcery();
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.activateAbility(player1, battlefieldIndex(fly), 1, null, null);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        return fly;
    }

    private void prepareRoll(List<Card> library) {
        harness.setLibrary(player1, library);
        harness.setHand(player1, List.of(new ContactOtherPlane()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
    }

    private void levelUpToTwo(Permanent barbarianClass) {
        prepareForSorcery();
        harness.addMana(player1, ManaColor.RED, 2);
        harness.activateAbility(player1, battlefieldIndex(barbarianClass), 0, null, null);
        harness.passBothPriorities();
    }

    private void levelUpToThree(Permanent barbarianClass) {
        levelUpToTwo(barbarianClass);
        prepareForSorcery();
        harness.addMana(player1, ManaColor.RED, 3);
        harness.activateAbility(player1, battlefieldIndex(barbarianClass), 1, null, null);
        harness.passBothPriorities();
    }

    private void prepareForSorcery() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
    }

    private int battlefieldIndex(Permanent permanent) {
        return gd.playerBattlefields.get(player1.getId()).indexOf(permanent);
    }

    /** Gives a stub roll service the engine's collaborators, which count the extra dice of each advantage effect. */
    private D20RollService wired(D20RollService stub) {
        ReflectionTestUtils.setField(stub, "gameQueryService",
                ReflectionTestUtils.getField(originalD20RollService, "gameQueryService"));
        ReflectionTestUtils.setField(stub, "coinFlipService",
                ReflectionTestUtils.getField(originalD20RollService, "coinFlipService"));
        return stub;
    }

    private static final class SequenceD20RollService extends D20RollService {
        private final int[] results;
        private int calls;

        private SequenceD20RollService(int... results) {
            this.results = results;
        }

        @Override
        public int roll(GameData gameData) {
            return results[calls++];
        }
    }

    private static final class SequenceDiceRollService extends DiceRollService {
        private final int[] results;
        private int calls;

        private SequenceDiceRollService(int... results) {
            this.results = results;
        }

        @Override
        public int roll(GameData gameData, int sides) {
            return results[calls++];
        }
    }

    private static final class FixedD20RollService extends D20RollService {

        private final int result;

        private FixedD20RollService(int result) {
            this.result = result;
        }

        @Override
        public int roll(GameData gameData) {
            return result;
        }
    }
}
