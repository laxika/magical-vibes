package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.d.DawnhartDisciple;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.h.HerosDownfall;
import com.github.laxika.magicalvibes.cards.h.HollowhengeHuntmaster;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.DayNight;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.LastTurnFixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AvabruckCaretaker.class, HollowhengeHuntmaster.class, DawnhartDisciple.class, Forest.class,
        HerosDownfall.class})
class AvabruckCaretakerTest extends BaseCardTest {

    @Test
    @DisplayName("Caretaker puts two +1/+1 counters on another target creature you control at the beginning of combat")
    void caretakerPutsTwoCountersOnAnotherCreatureYouControlAtCombat() {
        gd.dayNight = DayNight.DAY;
        Permanent caretaker = harness.enterBattlefieldAndReturn(player1, new AvabruckCaretaker());
        Permanent target = harness.addToBattlefieldAndReturn(player1, new DawnhartDisciple());

        advanceToCombat(player1);
        harness.handlePermanentChosen(player1, target.getId());
        harness.passBothPriorities();

        assertThat(caretaker.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(target.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    @Test
    @DisplayName("Caretaker's ability can't target Caretaker itself or an opponent's creature")
    void caretakerCannotTargetItselfOrAnOpponentsCreature() {
        gd.dayNight = DayNight.DAY;
        Permanent caretaker = harness.enterBattlefieldAndReturn(player1, new AvabruckCaretaker());
        Permanent opponentCreature = harness.addToBattlefieldAndReturn(player2, new DawnhartDisciple());
        Permanent ownCreature = harness.addToBattlefieldAndReturn(player1, new DawnhartDisciple());

        advanceToCombat(player1);

        assertThatThrownBy(() -> harness.handlePermanentChosen(player1, caretaker.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> harness.handlePermanentChosen(player1, opponentCreature.getId()))
                .isInstanceOf(IllegalStateException.class);

        harness.handlePermanentChosen(player1, ownCreature.getId());
        harness.passBothPriorities();
        assertThat(ownCreature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    @Test
    @DisplayName("Huntmaster gives your other permanents hexproof and puts two +1/+1 counters on each creature you control")
    void huntmasterGivesOtherPermanentsHexproofAndCountersEachCreature() {
        gd.dayNight = DayNight.NIGHT;
        Permanent huntmaster = harness.enterBattlefieldAndReturn(player1, new AvabruckCaretaker());
        Permanent otherCreature = harness.addToBattlefieldAndReturn(player1, new DawnhartDisciple());
        Permanent opponentCreature = harness.addToBattlefieldAndReturn(player2, new DawnhartDisciple());
        Permanent land = harness.addToBattlefieldAndReturn(player1, new Forest());

        assertThat(huntmaster.getCard()).isInstanceOf(HollowhengeHuntmaster.class);
        assertThat(gqs.hasKeyword(gd, otherCreature, Keyword.HEXPROOF)).isTrue();
        assertThat(gqs.hasKeyword(gd, land, Keyword.HEXPROOF)).isTrue();
        assertThat(gqs.hasKeyword(gd, opponentCreature, Keyword.HEXPROOF)).isFalse();

        advanceToCombat(player1);
        harness.passBothPriorities();

        assertThat(huntmaster.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(otherCreature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(opponentCreature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(land.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Transforms to Huntmaster as it becomes night and back to Caretaker as it becomes day")
    void dayNightTransformsBothFaces() {
        gd.dayNight = DayNight.DAY;
        Permanent caretaker = harness.enterBattlefieldAndReturn(player1, new AvabruckCaretaker());

        LastTurnFixtures.noSpellsCast(gd);
        gd.previousTurnActivePlayerId = player1.getId();
        harness.performUntapStep(player2);

        assertThat(gd.dayNight).isEqualTo(DayNight.NIGHT);
        assertThat(caretaker.getCard()).isInstanceOf(HollowhengeHuntmaster.class);

        LastTurnFixtures.spellsCast(gd, player2.getId(), 2);
        gd.previousTurnActivePlayerId = player2.getId();
        harness.performUntapStep(player1);

        assertThat(gd.dayNight).isEqualTo(DayNight.DAY);
        assertThat(caretaker.getCard()).isInstanceOf(AvabruckCaretaker.class);
    }

    @Test
    @DisplayName("It stays day when the previous active player cast one spell")
    void dayStaysDayWhenPreviousActivePlayerCastOneSpell() {
        gd.dayNight = DayNight.DAY;
        Permanent caretaker = harness.enterBattlefieldAndReturn(player1, new AvabruckCaretaker());
        LastTurnFixtures.spellsCast(gd, player1.getId(), 1);

        gd.previousTurnActivePlayerId = player1.getId();
        harness.performUntapStep(player2);

        assertThat(gd.dayNight).isEqualTo(DayNight.DAY);
        assertThat(caretaker.getCard()).isInstanceOf(AvabruckCaretaker.class);
    }

    @Test
    @DisplayName("It becomes day after the previous active player cast two spells, and the granted hexproof ends")
    void nightBecomesDayWhenPreviousActivePlayerCastTwoSpells() {
        gd.dayNight = DayNight.NIGHT;
        Permanent huntmaster = harness.enterBattlefieldAndReturn(player1, new AvabruckCaretaker());
        Permanent land = harness.addToBattlefieldAndReturn(player1, new Forest());
        LastTurnFixtures.spellsCast(gd, player1.getId(), 2);

        gd.previousTurnActivePlayerId = player1.getId();
        harness.performUntapStep(player2);

        assertThat(gd.dayNight).isEqualTo(DayNight.DAY);
        assertThat(huntmaster.getCard()).isInstanceOf(AvabruckCaretaker.class);
        assertThat(gqs.hasKeyword(gd, land, Keyword.HEXPROOF)).isFalse();
    }

    @Test
    @DisplayName("Spells cast by the nonactive player don't make it day")
    void spellsCastByNonactivePlayerDoNotMakeItDay() {
        gd.dayNight = DayNight.NIGHT;
        Permanent huntmaster = harness.enterBattlefieldAndReturn(player1, new AvabruckCaretaker());
        LastTurnFixtures.spellsCast(gd, player2.getId(), 2);

        gd.previousTurnActivePlayerId = player1.getId();
        harness.performUntapStep(player2);

        assertThat(gd.dayNight).isEqualTo(DayNight.NIGHT);
        assertThat(huntmaster.getCard()).isInstanceOf(HollowhengeHuntmaster.class);
    }

    @Test
    @DisplayName("It becomes day when Caretaker enters while it is neither day nor night")
    void enteringWhenNeitherDayNorNightMakesItDay() {
        gd.dayNight = DayNight.NEITHER;

        Permanent caretaker = harness.enterBattlefieldAndReturn(player1, new AvabruckCaretaker());

        assertThat(gd.dayNight).isEqualTo(DayNight.DAY);
        assertThat(caretaker.getCard()).isInstanceOf(AvabruckCaretaker.class);
    }

    @Test
    @DisplayName("Caretaker's ability does nothing without another creature you control")
    void caretakerWithNoOtherCreatureDoesNotPutCountersOnItself() {
        gd.dayNight = DayNight.DAY;
        Permanent caretaker = harness.enterBattlefieldAndReturn(player1, new AvabruckCaretaker());

        advanceToCombat(player1);

        assertThat(gd.stack).isEmpty();
        assertThat(caretaker.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Caretaker's ability doesn't trigger at the beginning of combat on an opponent's turn")
    void caretakerDoesNotTriggerDuringOpponentsCombat() {
        gd.dayNight = DayNight.DAY;
        Permanent caretaker = harness.enterBattlefieldAndReturn(player1, new AvabruckCaretaker());
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new DawnhartDisciple());

        advanceToCombat(player2);

        assertThat(gd.stack).isEmpty();
        assertThat(caretaker.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(creature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Huntmaster's ability doesn't trigger at the beginning of combat on an opponent's turn")
    void huntmasterDoesNotTriggerDuringOpponentsCombat() {
        gd.dayNight = DayNight.NIGHT;
        Permanent huntmaster = harness.enterBattlefieldAndReturn(player1, new AvabruckCaretaker());
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new DawnhartDisciple());

        advanceToCombat(player2);

        assertThat(gd.stack).isEmpty();
        assertThat(huntmaster.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(creature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Huntmaster's ability includes creatures that enter before it resolves")
    void huntmasterIncludesCreaturesThatEnterBeforeItsTriggerResolves() {
        gd.dayNight = DayNight.NIGHT;
        Permanent huntmaster = harness.enterBattlefieldAndReturn(player1, new AvabruckCaretaker());
        advanceToCombat(player1);
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new DawnhartDisciple());

        harness.passBothPriorities();

        assertThat(huntmaster.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(creature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    @Test
    @DisplayName("During the day an opponent can't target Caretaker but can target your other creatures")
    void caretakerHexproofProtectsOnlyItself() {
        gd.dayNight = DayNight.DAY;
        Permanent caretaker = harness.enterBattlefieldAndReturn(player1, new AvabruckCaretaker());
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new DawnhartDisciple());
        giveDownfall(player2);
        harness.passPriority(player1);

        assertThatThrownBy(() -> harness.castInstant(player2, 0, caretaker.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("hexproof");

        harness.castAndResolveInstant(player2, 0, creature.getId());
        harness.assertInGraveyard(player1, "Dawnhart Disciple");
    }

    @Test
    @DisplayName("During the night an opponent can't target Huntmaster or your other creatures")
    void huntmasterHexproofStopsOpponentsSpells() {
        gd.dayNight = DayNight.NIGHT;
        Permanent huntmaster = harness.enterBattlefieldAndReturn(player1, new AvabruckCaretaker());
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new DawnhartDisciple());
        giveDownfall(player2);
        harness.passPriority(player1);

        assertThatThrownBy(() -> harness.castInstant(player2, 0, huntmaster.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("hexproof");
        assertThatThrownBy(() -> harness.castInstant(player2, 0, creature.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("hexproof");
    }

    @Test
    @DisplayName("Caretaker's ability puts no counters anywhere when its target is destroyed in response")
    void caretakerTargetDestroyedInResponse() {
        gd.dayNight = DayNight.DAY;
        Permanent caretaker = harness.enterBattlefieldAndReturn(player1, new AvabruckCaretaker());
        Permanent target = harness.addToBattlefieldAndReturn(player1, new DawnhartDisciple());
        Permanent bystander = harness.addToBattlefieldAndReturn(player1, new DawnhartDisciple());
        advanceToCombat(player1);
        harness.handlePermanentChosen(player1, target.getId());

        giveDownfall(player2);
        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0, target.getId());
        harness.assertInGraveyard(player1, "Dawnhart Disciple");
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(caretaker.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(bystander.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Caretaker's ability still puts the counters after Caretaker is destroyed in response")
    void caretakerAbilityResolvesWithoutItsSource() {
        gd.dayNight = DayNight.DAY;
        Permanent caretaker = harness.enterBattlefieldAndReturn(player1, new AvabruckCaretaker());
        Permanent target = harness.addToBattlefieldAndReturn(player1, new DawnhartDisciple());
        advanceToCombat(player1);
        harness.handlePermanentChosen(player1, target.getId());

        giveDownfall(player1);
        harness.castAndResolveInstant(player1, 0, caretaker.getId());
        harness.assertInGraveyard(player1, "Avabruck Caretaker");
        harness.passBothPriorities();

        assertThat(target.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    @Test
    @DisplayName("When Huntmaster is destroyed in response, its ability still puts counters but the granted hexproof ends")
    void huntmasterAbilityResolvesWithoutItsSource() {
        gd.dayNight = DayNight.NIGHT;
        Permanent huntmaster = harness.enterBattlefieldAndReturn(player1, new AvabruckCaretaker());
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new DawnhartDisciple());
        advanceToCombat(player1);

        giveDownfall(player1);
        harness.castAndResolveInstant(player1, 0, huntmaster.getId());
        harness.assertInGraveyard(player1, "Avabruck Caretaker");
        assertThat(gqs.hasKeyword(gd, creature, Keyword.HEXPROOF)).isFalse();
        harness.passBothPriorities();

        assertThat(creature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    private void giveDownfall(Player player) {
        harness.setHand(player, List.of(new HerosDownfall()));
        harness.addMana(player, ManaColor.COLORLESS, 1);
        harness.addMana(player, ManaColor.BLACK, 2);
    }

    private void advanceToCombat(Player activePlayer) {
        harness.forceActivePlayer(activePlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passUntil(TurnStep.BEGINNING_OF_COMBAT);
    }
}
