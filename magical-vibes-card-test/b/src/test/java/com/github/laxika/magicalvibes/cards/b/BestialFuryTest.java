package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.model.trigger.StepTrigger;
import com.github.laxika.magicalvibes.model.TemporaryGlobalTriggeredAbility;
import com.github.laxika.magicalvibes.cards.g.GargantuanGorilla;
import com.github.laxika.magicalvibes.cards.s.StormCrow;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.WaitingEffects;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({BestialFury.class, GargantuanGorilla.class, StormCrow.class})
class BestialFuryTest extends BaseCardTest {

    @Test
    @DisplayName("Entering the battlefield schedules a draw at the beginning of the next turn's upkeep")
    void entering_schedulesDrawAtNextUpkeep() {
        Permanent creature = addCreatureReady(player1, new GargantuanGorilla());
        castBestialFury(player1, creature);

        List<TemporaryGlobalTriggeredAbility> scheduled = WaitingEffects.stepAbilities(gd, StepTrigger.Moment.UPKEEP);
        assertThat(scheduled).hasSize(1);
        assertThat(scheduled.getFirst().controllerId()).isEqualTo(player1.getId());
    }

    @Test
    @DisplayName("The scheduled draw resolves at the beginning of the next turn's upkeep")
    void drawResolvesAtNextUpkeep() {
        Permanent creature = addCreatureReady(player1, new GargantuanGorilla());
        castBestialFury(player1, creature);

        int handBefore = gd.playerHands.get(player1.getId()).size();
        int deckBefore = gd.playerDecks.get(player1.getId()).size();

        advanceToUpkeep(player2);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(handBefore + 1);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(deckBefore - 1);
        assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.UPKEEP)).isEmpty();
    }

    @Test
    @DisplayName("The Aura's controller draws when it enchants an opponent's creature")
    void enteringOnOpponentCreature_schedulesDrawForAuraController() {
        Permanent creature = addCreatureReady(player2, new GargantuanGorilla());
        castBestialFury(player1, creature);

        List<TemporaryGlobalTriggeredAbility> scheduled = WaitingEffects.stepAbilities(gd, StepTrigger.Moment.UPKEEP);
        assertThat(scheduled).hasSize(1);
        assertThat(scheduled.getFirst().controllerId()).isEqualTo(player1.getId());
    }

    @Test
    @DisplayName("When enchanted creature becomes blocked, it gets +4/+0 and gains trample")
    void becomesBlocked_boostsAndGrantsTrample() {
        Permanent attacker = addCreatureReady(player1, new GargantuanGorilla());
        addBestialFuryAttachedTo(player1, attacker);
        attacker.setAttacking(true);

        addReadyStormCrow(player2);

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, attacker)).isEqualTo(4);
        assertThat(PermanentGrants.toughnessBoostOf(gd, attacker)).isZero();
        assertThat(PermanentGrants.keywordsOf(gd, attacker)).contains(Keyword.TRAMPLE);
    }

    @Test
    @DisplayName("The boost and trample wear off at end of turn")
    void boostWearsOffAtEndOfTurn() {
        Permanent attacker = addCreatureReady(player1, new GargantuanGorilla());
        addBestialFuryAttachedTo(player1, attacker);
        attacker.setAttacking(true);

        addReadyStormCrow(player2);

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        harness.passBothPriorities();

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, attacker)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, attacker)).isZero();
        assertThat(PermanentGrants.keywordsOf(gd, attacker)).doesNotContain(Keyword.TRAMPLE);
    }

    @Test
    @DisplayName("A creature blocked by multiple blockers gets only one boost")
    void becomesBlockedByMultipleBlockers_triggersOnce() {
        Permanent attacker = addCreatureReady(player1, new GargantuanGorilla());
        addBestialFuryAttachedTo(player1, attacker);
        attacker.setAttacking(true);

        addReadyStormCrow(player2);
        addReadyStormCrow(player2);

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(
                new BlockerAssignment(0, 0),
                new BlockerAssignment(1, 0)));
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, attacker)).isEqualTo(4);
        assertThat(PermanentGrants.keywordsOf(gd, attacker)).contains(Keyword.TRAMPLE);
    }

    @Test
    @DisplayName("The blocked trigger still uses the creature the Aura last enchanted if the Aura leaves")
    void becomesBlockedTrigger_resolvesAfterAuraLeaves() {
        Permanent attacker = addCreatureReady(player1, new GargantuanGorilla());
        Permanent aura = addBestialFuryAttachedTo(player1, attacker);
        attacker.setAttacking(true);

        addReadyStormCrow(player2);

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToGraveyard(gd, aura));
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, attacker)).isEqualTo(4);
        assertThat(PermanentGrants.keywordsOf(gd, attacker)).contains(Keyword.TRAMPLE);
    }

    @Test
    @DisplayName("No trigger when the Aura is on the battlefield but not attached")
    void notAttached_noTrigger() {
        Permanent attacker = addCreatureReady(player1, new GargantuanGorilla());
        addBestialFury(player1);
        attacker.setAttacking(true);

        addReadyStormCrow(player2);

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));

        assertThat(gd.stack).noneMatch(se -> se.getCard().getName().equals("Bestial Fury"));
    }

    @Test
    @DisplayName("The delayed draw survives the Aura leaving the battlefield and happens only once")
    void delayedDrawSurvivesAuraRemovalAndDoesNotRepeat() {
        Permanent creature = addCreatureReady(player1, new StormCrow());
        castBestialFury(player1, creature);
        Permanent aura = findPermanent(player1, "Bestial Fury");
        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToGraveyard(gd, aura));
        int handBefore = gd.playerHands.get(player1.getId()).size();

        advanceToUpkeep(player2);
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(handBefore + 1);
        assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.UPKEEP)).isEmpty();

        advanceToUpkeep(player1);
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(handBefore + 1);
    }

    @Test
    @DisplayName("An Aura controlled by the defender still boosts the opponent's enchanted attacker")
    void opponentControlledAuraBoostsEnchantedAttacker() {
        Permanent attacker = addCreatureReady(player1, new GargantuanGorilla());
        addBestialFuryAttachedTo(player2, attacker);
        attacker.setAttacking(true);
        addReadyStormCrow(player2);

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(1, 0)));
        resolveAllTriggers();

        assertThat(PermanentGrants.powerBoostOf(gd, attacker)).isEqualTo(4);
        assertThat(PermanentGrants.keywordsOf(gd, attacker)).contains(Keyword.TRAMPLE);
    }

    @Test
    @DisplayName("An unblocked enchanted attacker gets no boost or trample")
    void unblockedAttackerDoesNotTrigger() {
        Permanent attacker = addCreatureReady(player1, new GargantuanGorilla());
        addBestialFuryAttachedTo(player1, attacker);
        attacker.setAttacking(true);
        addReadyStormCrow(player2);

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of());
        resolveAllTriggers();

        assertThat(PermanentGrants.powerBoostOf(gd, attacker)).isZero();
        assertThat(PermanentGrants.keywordsOf(gd, attacker)).doesNotContain(Keyword.TRAMPLE);
    }

    private Permanent addBestialFury(Player player) {
        return addCreatureReady(player, new BestialFury());
    }

    private Permanent addBestialFuryAttachedTo(Player player, Permanent creature) {
        Permanent perm = addBestialFury(player);
        perm.setAttachedTo(creature.getId());
        return perm;
    }

    private Permanent addReadyStormCrow(Player player) {
        return addCreatureReady(player, new StormCrow());
    }

    private void castBestialFury(Player caster, Permanent creature) {
        harness.setHand(caster, List.of(new BestialFury()));
        harness.addMana(caster, ManaColor.RED, 3);
        harness.castEnchantment(caster, 0, creature.getId());
        resolveAllTriggers();
    }
}
