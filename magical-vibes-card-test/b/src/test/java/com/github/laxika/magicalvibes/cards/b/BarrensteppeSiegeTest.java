package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.testutil.TurnHistoryFixtures;
import com.github.laxika.magicalvibes.cards.m.Mirrorform;
import com.github.laxika.magicalvibes.cards.s.SaltRoadPackbeast;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({BarrensteppeSiege.class, Mirrorform.class, SaltRoadPackbeast.class})
class BarrensteppeSiegeTest extends BaseCardTest {

    @Test
    @DisplayName("Abzan puts a +1/+1 counter on each creature you control at end step")
    void abzanModePutsCountersOnOwnCreatures() {
        Permanent ownCreature = harness.addToBattlefieldAndReturn(player1, new SaltRoadPackbeast());
        Permanent ownOtherCreature = harness.addToBattlefieldAndReturn(player1, new SaltRoadPackbeast());
        Permanent opponentCreature = harness.addToBattlefieldAndReturn(player2, new SaltRoadPackbeast());
        Permanent siege = castAndChoose("Abzan");

        advanceToEndStep(player1);
        harness.passBothPriorities();

        assertThat(siege.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(ownCreature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(ownOtherCreature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(opponentCreature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Mardu makes each opponent sacrifice a creature after your creature dies")
    void marduModeMakesOpponentSacrifice() {
        Permanent opponentCreature = harness.addToBattlefieldAndReturn(player2, new SaltRoadPackbeast());
        castAndChoose("Mardu");
        TurnHistoryFixtures.creaturesDied(gd, player1.getId(), 1);

        advanceToEndStep(player1);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(opponentCreature);
        assertThat(gd.playerGraveyards.get(player2.getId())).contains(opponentCreature.getCard());
    }

    @Test
    @DisplayName("Mardu does nothing when no creature died under your control")
    void marduModeDoesNothingWithoutOwnCreatureDeath() {
        Permanent opponentCreature = harness.addToBattlefieldAndReturn(player2, new SaltRoadPackbeast());
        castAndChoose("Mardu");

        advanceToEndStep(player1);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(opponentCreature);
    }

    @Test
    @DisplayName("Abzan does not trigger at an opponent's end step")
    void abzanDoesNotTriggerOnOpponentsEndStep() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new SaltRoadPackbeast());
        castAndChoose("Abzan");

        advanceToEndStep(player2);

        assertThat(gd.stack).isEmpty();
        assertThat(creature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Abzan trigger still resolves after the Siege leaves the battlefield")
    void abzanTriggerResolvesAfterSiegeLeaves() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new SaltRoadPackbeast());
        Permanent siege = castAndChoose("Abzan");
        advanceToEndStep(player1);

        harness.getPermanentRemovalService().removePermanentToGraveyard(gd, siege);
        harness.passBothPriorities();

        assertThat(creature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Abzan includes a creature that arrived after the ability triggered")
    void abzanIncludesCreaturesAddedBeforeResolution() {
        castAndChoose("Abzan");
        advanceToEndStep(player1);
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new SaltRoadPackbeast());

        harness.passBothPriorities();

        assertThat(creature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Mardu ignores creatures that died under an opponent's control")
    void marduIgnoresDeathsUnderOpponentsControl() {
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new SaltRoadPackbeast());
        castAndChoose("Mardu");
        TurnHistoryFixtures.creaturesDied(gd, player2.getId(), 1);

        advanceToEndStep(player1);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(creature);
    }

    @Test
    @DisplayName("Mardu has the opponent choose just one creature even after several deaths")
    void marduOpponentChoosesOneCreatureEvenAfterMultipleDeaths() {
        Permanent chosen = harness.addToBattlefieldAndReturn(player2, new SaltRoadPackbeast());
        Permanent kept = harness.addToBattlefieldAndReturn(player2, new SaltRoadPackbeast());
        Permanent own = harness.addToBattlefieldAndReturn(player1, new SaltRoadPackbeast());
        castAndChoose("Mardu");
        TurnHistoryFixtures.creaturesDied(gd, player1.getId(), 2);
        advanceToEndStep(player1);

        harness.passBothPriorities();
        harness.handlePermanentChosen(player2, chosen.getId());

        assertThat(gd.playerGraveyards.get(player2.getId())).contains(chosen.getCard());
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(kept).doesNotContain(chosen);
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(own);
        assertThat(own.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("Mardu trigger still resolves after the Siege leaves the battlefield")
    void marduTriggerResolvesAfterSiegeLeaves() {
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new SaltRoadPackbeast());
        Permanent siege = castAndChoose("Mardu");
        TurnHistoryFixtures.creaturesDied(gd, player1.getId(), 1);
        advanceToEndStep(player1);

        harness.getPermanentRemovalService().removePermanentToGraveyard(gd, siege);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(creature);
        assertThat(gd.playerGraveyards.get(player2.getId())).contains(creature.getCard());
    }

    @Test
    @DisplayName("Mardu trigger still resolves if the Siege became a copy of another permanent after it triggered")
    void marduTriggerResolvesAfterSiegeBecomesCopy() {
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new SaltRoadPackbeast());
        Permanent siege = castAndChoose("Mardu");
        TurnHistoryFixtures.creaturesDied(gd, player1.getId(), 1);
        advanceToEndStep(player1);
        assertThat(gd.stack).hasSize(1);

        castMirrorform(creature);
        assertThat(siege.getCard().getName()).isEqualTo("Salt Road Packbeast");
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(creature);
        assertThat(gd.playerGraveyards.get(player2.getId())).contains(creature.getCard());
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(siege);
    }

    @Test
    @DisplayName("Abzan trigger still resolves if the Siege became a copy of a creature, which gets a counter too")
    void abzanTriggerResolvesAfterSiegeBecomesCopy() {
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new SaltRoadPackbeast());
        Permanent siege = castAndChoose("Abzan");
        advanceToEndStep(player1);

        castMirrorform(creature);
        harness.passBothPriorities();

        assertThat(siege.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(creature.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    @Test
    @DisplayName("A permanent that became a copy of the Siege without a choice has neither ability")
    void copyWithoutChoiceHasNeitherAbility() {
        Permanent opposingSiege = harness.addToBattlefieldAndReturn(player2, new BarrensteppeSiege());
        Permanent opposingCreature = harness.addToBattlefieldAndReturn(player2, new SaltRoadPackbeast());
        Permanent copy = harness.addToBattlefieldAndReturn(player1, new SaltRoadPackbeast());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        castMirrorform(opposingSiege);
        assertThat(copy.getCard().getName()).isEqualTo("Barrensteppe Siege");
        TurnHistoryFixtures.creaturesDied(gd, player1.getId(), 1);

        advanceToEndStep(player1);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(opposingCreature);
    }

    @Test
    @DisplayName("Mardu does not trigger for a creature that dies after the end step began")
    void marduDoesNotTriggerForDeathDuringEndStep() {
        Permanent opponentCreature = harness.addToBattlefieldAndReturn(player2, new SaltRoadPackbeast());
        Permanent ownCreature = harness.addToBattlefieldAndReturn(player1, new SaltRoadPackbeast());
        castAndChoose("Mardu");
        advanceToEndStep(player1);

        harness.getPermanentRemovalService().removePermanentToGraveyard(gd, ownCreature);

        assertThat(gd.playerGraveyards.get(player1.getId())).contains(ownCreature.getCard());
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(opponentCreature);
    }

    @Test
    @DisplayName("Mardu triggers after a creature you control is actually put into the graveyard this turn")
    void marduCountsRealDeath() {
        Permanent opponentCreature = harness.addToBattlefieldAndReturn(player2, new SaltRoadPackbeast());
        Permanent ownCreature = harness.addToBattlefieldAndReturn(player1, new SaltRoadPackbeast());
        castAndChoose("Mardu");
        harness.getPermanentRemovalService().removePermanentToGraveyard(gd, ownCreature);

        advanceToEndStep(player1);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(opponentCreature);
    }

    @Test
    @DisplayName("Mardu does not trigger at an opponent's end step")
    void marduDoesNotTriggerOnOpponentsEndStep() {
        Permanent opponentCreature = harness.addToBattlefieldAndReturn(player2, new SaltRoadPackbeast());
        castAndChoose("Mardu");
        TurnHistoryFixtures.creaturesDied(gd, player1.getId(), 1);

        advanceToEndStep(player2);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(opponentCreature);
    }

    private void castMirrorform(Permanent target) {
        harness.setHand(player1, List.of(new Mirrorform()));
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.castAndResolveInstant(player1, 0, target.getId());
    }

    private Permanent castAndChoose(String mode) {
        harness.setHand(player1, List.of(new BarrensteppeSiege()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.castEnchantment(player1, 0);
        harness.passBothPriorities();

        PendingInteraction.ColorChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.options()).containsExactly("Abzan", "Mardu");
        harness.handleListChoice(player1, mode);

        return gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard() instanceof BarrensteppeSiege)
                .findFirst()
                .orElseThrow();
    }

    private void advanceToEndStep(Player player) {
        harness.forceActivePlayer(player);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.passUntil(player, TurnStep.END_STEP);
    }
}
