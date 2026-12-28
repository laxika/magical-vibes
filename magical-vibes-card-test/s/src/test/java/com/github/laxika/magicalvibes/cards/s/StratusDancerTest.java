package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LavaAxe;
import com.github.laxika.magicalvibes.cards.v.VolcanicRush;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({StratusDancer.class, LavaAxe.class, GrizzlyBears.class, VolcanicRush.class})
class StratusDancerTest extends BaseCardTest {

    @Test
    void turningFaceUpCountersTargetInstantOrSorcerySpell() {
        Permanent dancer = castFaceDown();
        LavaAxe lavaAxe = new LavaAxe();
        castLavaAxe(lavaAxe);

        turnFaceUp(dancer);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds())
                .containsExactly(lavaAxe.getId());
        harness.handlePermanentChosen(player1, lavaAxe.getId());
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Lava Axe");
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(20);
    }

    @Test
    void turningFaceUpCannotTargetCreatureSpell() {
        Permanent dancer = castFaceDown();
        GrizzlyBears bears = new GrizzlyBears();
        castGrizzlyBears(bears);

        turnFaceUp(dancer);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).hasSize(1);
        assertThat(dancer.isFaceDown()).isFalse();

        harness.passBothPriorities();
        harness.assertOnBattlefield(player2, "Grizzly Bears");
    }

    @Test
    void payingMegamorphCostAddsCounterEvenWithNoSpellToTarget() {
        Permanent dancer = castFaceDown();
        assertThat(dancer.isFaceDown()).isTrue();
        assertThat(dancer.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();

        turnFaceUp(dancer);

        assertThat(dancer.isFaceDown()).isFalse();
        assertThat(dancer.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    void turningFaceUpCountersInstantSpell() {
        Permanent dancer = castFaceDown();
        VolcanicRush rush = new VolcanicRush();
        preparePlayerTwoMainPhase();
        harness.setHand(player2, List.of(rush));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 4);
        harness.castInstant(player2, 0);
        harness.passPriority(player2);

        turnFaceUp(dancer);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds())
                .containsExactly(rush.getId());
        harness.handlePermanentChosen(player1, rush.getId());
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Volcanic Rush");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    void castingFaceUpDoesNotAddMegamorphCounterOrTriggerCounterspell() {
        harness.setHand(player1, List.of(new StratusDancer()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        Permanent dancer = findPermanent(player1, "Stratus Dancer");
        assertThat(dancer.isFaceDown()).isFalse();
        assertThat(dancer.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).isEmpty();
    }

    private Permanent castFaceDown() {
        harness.setHand(player1, List.of(new StratusDancer()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castCreatureWithMorph(player1, 0);
        harness.passBothPriorities();
        harness.clearPriorityPassed();
        harness.passBothPriorities();
        return findPermanent(player1, "Stratus Dancer");
    }

    private void castLavaAxe(LavaAxe lavaAxe) {
        preparePlayerTwoMainPhase();
        harness.setHand(player2, List.of(lavaAxe));
        harness.addMana(player2, ManaColor.RED, 5);
        harness.castSorcery(player2, 0, player1.getId());
        harness.passPriority(player2);
    }

    private void castGrizzlyBears(GrizzlyBears bears) {
        preparePlayerTwoMainPhase();
        harness.setHand(player2, List.of(bears));
        harness.addMana(player2, ManaColor.GREEN, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 1);
        harness.castCreature(player2, 0);
        harness.passPriority(player2);
    }

    private void preparePlayerTwoMainPhase() {
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
    }

    private void turnFaceUp(Permanent dancer) {
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.turnFaceUp(player1, gd.playerBattlefields.get(player1.getId()).indexOf(dancer));
    }
}
