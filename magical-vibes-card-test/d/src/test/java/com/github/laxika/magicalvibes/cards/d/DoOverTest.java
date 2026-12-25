package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.s.StaticOrb;
import java.util.UUID;
import com.github.laxika.magicalvibes.testutil.PhaseFixtures;
import com.github.laxika.magicalvibes.model.trigger.StepTrigger;
import com.github.laxika.magicalvibes.model.rules.AttackHistory;
import com.github.laxika.magicalvibes.model.rules.CombatHistory;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({DoOver.class, GrizzlyBears.class})
class DoOverTest extends BaseCardTest {

    @Test
    void restartsTheTurnAndExilesDoOver() {
        Permanent bear = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new DoOver()));

        gd.currentStep = TurnStep.UNTAP;
        gd.captureTurnStartSnapshot();

        gd.currentStep = TurnStep.PRECOMBAT_MAIN;
        gd.playerLifeTotals.put(player1.getId(), 10);
        bear.tap();
        DoOver doOver = (DoOver) gd.playerHands.get(player1.getId()).getFirst();
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castAndResolveInstant(player1, 0);

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(20);
        assertThat(gd.playerBattlefields.get(player1.getId())).singleElement()
                .extracting(Permanent::isTapped).isEqualTo(false);
        assertThat(gd.playerHands.get(player1.getId())).doesNotContain(doOver);
        assertThat(gd.playerGraveyards.get(player1.getId())).doesNotContain(doOver);
        assertThat(gd.exiledCards).anyMatch(entry -> entry.card() == doOver);
    }

    @Test
    void drawnDoOverIsRemovedFromItsTurnStartLibraryPosition() {
        DoOver doOver = new DoOver();
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(doOver));
        gd.currentStep = TurnStep.UNTAP;
        gd.captureTurnStartSnapshot();

        gd.playerDecks.get(player1.getId()).remove(doOver);
        harness.setHand(player1, List.of(doOver));
        gd.currentStep = TurnStep.PRECOMBAT_MAIN;
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castAndResolveInstant(player1, 0);

        assertThat(gd.playerDecks.get(player1.getId())).doesNotContain(doOver);
        assertThat(gd.playerHands.get(player1.getId())).doesNotContain(doOver);
        assertThat(gd.playerGraveyards.get(player1.getId())).doesNotContain(doOver);
        assertThat(gd.exiledCards).filteredOn(entry -> entry.card() == doOver).hasSize(1);
    }

    @Test
    void secondRestartKeepsTheFirstDoOverInExile() {
        DoOver first = new DoOver();
        DoOver second = new DoOver();
        harness.setHand(player1, List.of(first, second));
        gd.currentStep = TurnStep.UNTAP;
        gd.captureTurnStartSnapshot();

        gd.currentStep = TurnStep.PRECOMBAT_MAIN;
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castAndResolveInstant(player1, 0);

        gd.currentStep = TurnStep.PRECOMBAT_MAIN;
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castAndResolveInstant(player1, 0);

        assertThat(gd.playerHands.get(player1.getId())).doesNotContain(first, second);
        assertThat(gd.playerGraveyards.get(player1.getId())).doesNotContain(first, second);
        assertThat(gd.exiledCards).anyMatch(entry -> entry.card() == first);
        assertThat(gd.exiledCards).anyMatch(entry -> entry.card() == second);
    }

    @Test
    @DisplayName("A turn restarted during combat knows nothing of that combat")
    void restartingDuringCombatForgetsTheCombat() {
        Permanent bear = addCreatureReady(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new DoOver()));
        gd.currentStep = TurnStep.UNTAP;
        gd.captureTurnStartSnapshot();
        PhaseFixtures.begin(gd, StepTrigger.Moment.BEGINNING_OF_COMBAT);
        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> declareAttackers(List.of(0)));
        assertThat(CombatHistory.attacked(gd.turnHistory(), bear.getId())).isTrue();
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castAndResolveInstant(player1, 0);

        assertThat(CombatHistory.attacked(gd.turnHistory(), bear.getId())).isFalse();
        assertThat(AttackHistory.creatureAttacked(gd.turnHistory(), bear.getId())).isFalse();
    }

    @Test
    @CardUsed({StaticOrb.class})
    @DisplayName("The restarted turn's untap step asks what untaps under Static Orb")
    void restartedUntapStepAsksForStaticOrbsChoice() {
        harness.addToBattlefield(player1, new StaticOrb());
        List<UUID> bears = List.of(
                harness.addToBattlefieldAndReturn(player1, new GrizzlyBears()).getId(),
                harness.addToBattlefieldAndReturn(player1, new GrizzlyBears()).getId(),
                harness.addToBattlefieldAndReturn(player1, new GrizzlyBears()).getId());
        bears.forEach(id -> gqs.findPermanentById(gd, id).tap());
        harness.setHand(player1, List.of(new DoOver()));
        gd.currentStep = TurnStep.UNTAP;
        gd.captureTurnStartSnapshot();
        gd.currentStep = TurnStep.PRECOMBAT_MAIN;
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castAndResolveInstant(player1, 0);
        harness.handleMultiplePermanentsChosen(player1, bears.subList(0, 2));

        assertThat(bears).extracting(id -> gqs.findPermanentById(gd, id).isTapped())
                .containsExactly(false, false, true);
    }
}
