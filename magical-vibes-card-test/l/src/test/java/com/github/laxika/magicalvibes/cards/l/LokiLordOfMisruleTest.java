package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.t.ThrunTheLastTroll;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({LokiLordOfMisrule.class, GrizzlyBears.class, HillGiant.class, ThrunTheLastTroll.class})
class LokiLordOfMisruleTest extends BaseCardTest {

    @Test
    @DisplayName("Copies each other creature you control and removes legendary")
    void copiesOtherControlledCreaturesWithoutLegendary() {
        Permanent loki = addCreatureReady(player1, new LokiLordOfMisrule());
        Permanent target = addCreatureReady(player1, new ThrunTheLastTroll());
        Permanent other = addCreatureReady(player1, new GrizzlyBears());
        Permanent opponent = addCreatureReady(player2, new GrizzlyBears());

        activate(loki, target);

        assertThat(target.getCard().getName()).isEqualTo("Thrun, the Last Troll");
        assertThat(loki.getCard().getName()).isEqualTo("Thrun, the Last Troll");
        assertThat(other.getCard().getName()).isEqualTo("Thrun, the Last Troll");
        assertThat(loki.getCard().getSupertypes()).doesNotContain(CardSupertype.LEGENDARY);
        assertThat(other.getCard().getSupertypes()).doesNotContain(CardSupertype.LEGENDARY);
        assertThat(opponent.getCard().getName()).isEqualTo("Grizzly Bears");
    }

    @Test
    @DisplayName("Temporary copies revert at cleanup")
    void copiesRevertAtEndOfTurn() {
        Permanent loki = addCreatureReady(player1, new LokiLordOfMisrule());
        Permanent target = addCreatureReady(player1, new HillGiant());
        Permanent other = addCreatureReady(player1, new GrizzlyBears());

        activate(loki, target);
        assertThat(loki.getCard().getName()).isEqualTo("Hill Giant");
        assertThat(other.getCard().getName()).isEqualTo("Hill Giant");

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(loki.getCard().getName()).isEqualTo("Loki, Lord of Misrule");
        assertThat(other.getCard().getName()).isEqualTo("Grizzly Bears");
    }

    @Test
    void canChooseItselfAndOnlyOtherCreaturesLoseLegendary() {
        Permanent loki = addCreatureReady(player1, new LokiLordOfMisrule());
        Permanent other = addCreatureReady(player1, new GrizzlyBears());

        activate(loki, loki);

        assertThat(loki.isTapped()).isTrue();
        assertThat(loki.getCard().getSupertypes()).contains(CardSupertype.LEGENDARY);
        assertThat(other.getCard().getName()).isEqualTo("Loki, Lord of Misrule");
        assertThat(other.getCard().getSupertypes()).doesNotContain(CardSupertype.LEGENDARY);
        assertThat(other.isTapped()).isFalse();
    }

    @Test
    void missingTargetPreventsAllCopies() {
        Permanent loki = addCreatureReady(player1, new LokiLordOfMisrule());
        Permanent target = addCreatureReady(player1, new HillGiant());
        Permanent other = addCreatureReady(player1, new GrizzlyBears());
        prepareActivation();
        harness.activateAbility(player1, battlefieldIndex(player1, loki), null, target.getId());
        gd.playerBattlefields.get(player1.getId()).remove(target);
        gd.playerGraveyards.get(player1.getId()).add(target.getCard());

        harness.passBothPriorities();

        assertThat(loki.getCard().getName()).isEqualTo("Loki, Lord of Misrule");
        assertThat(other.getCard().getName()).isEqualTo("Grizzly Bears");
    }

    @Test
    void creaturesPresentAtResolutionAreCopiedButLaterCreaturesAreNot() {
        Permanent loki = addCreatureReady(player1, new LokiLordOfMisrule());
        Permanent target = addCreatureReady(player1, new HillGiant());
        prepareActivation();
        harness.activateAbility(player1, battlefieldIndex(player1, loki), null, target.getId());
        Permanent beforeResolution = addCreatureReady(player1, new GrizzlyBears());

        harness.passBothPriorities();
        Permanent afterResolution = addCreatureReady(player1, new GrizzlyBears());

        assertThat(beforeResolution.getCard().getName()).isEqualTo("Hill Giant");
        assertThat(afterResolution.getCard().getName()).isEqualTo("Grizzly Bears");
    }

    @Test
    void cannotActivateOutsideMainPhase() {
        Permanent loki = addCreatureReady(player1, new LokiLordOfMisrule());
        Permanent target = addCreatureReady(player1, new GrizzlyBears());
        prepareActivation();
        harness.forceStep(TurnStep.UPKEEP);

        assertThatThrownBy(() -> harness.activateAbility(
                player1, battlefieldIndex(player1, loki), null, target.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(loki.isTapped()).isFalse();
    }

    @Test
    void cannotChooseOpponentsCreature() {
        Permanent loki = addCreatureReady(player1, new LokiLordOfMisrule());
        Permanent target = addCreatureReady(player2, new GrizzlyBears());
        prepareActivation();

        assertThatThrownBy(() -> harness.activateAbility(
                player1, battlefieldIndex(player1, loki), null, target.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void summoningSicknessPreventsPayingTapCost() {
        Permanent loki = harness.addToBattlefieldAndReturn(player1, new LokiLordOfMisrule());
        Permanent target = addCreatureReady(player1, new GrizzlyBears());
        prepareActivation();

        assertThatThrownBy(() -> harness.activateAbility(
                player1, battlefieldIndex(player1, loki), null, target.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    private void prepareActivation() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.BLUE, 1);
    }

    private void activate(Permanent loki, Permanent target) {
        prepareActivation();
        harness.activateAbility(player1, battlefieldIndex(player1, loki), null, target.getId());
        harness.passBothPriorities();
    }
}
