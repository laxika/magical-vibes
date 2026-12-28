package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.b.BloodPet;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.testutil.Prevention;
import com.github.laxika.magicalvibes.cards.b.BalduvianBears;
import com.github.laxika.magicalvibes.cards.s.SnowCoveredIsland;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.action.DelayedPermanentActionKind;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;
import com.github.laxika.magicalvibes.testutil.DelayedPermanentMoves;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({WintersChill.class, BalduvianBears.class, SnowCoveredIsland.class, Forest.class, BloodPet.class})
class WintersChillTest extends BaseCardTest {

    @Test
    @DisplayName("Pay nothing schedules destroy at end of combat")
    void payNothingSchedulesDestroy() {
        Permanent attacker = addAttacker(player2);
        addSnowLand(player1);
        harness.addMana(player2, ManaColor.COLORLESS, 1);
        castAtDeclareAttackers(1, List.of(attacker.getId()));

        harness.passBothPriorities();
        assertThat(gd.interaction.isAwaitingInput()).isTrue();
        harness.handleMayAbilityChosen(player2, false);

        boolean stillScheduled = DelayedPermanentMoves.waiting(gd).stream()
                .anyMatch(a -> a.permanentId().equals(attacker.getId())
                        && a.kind() == DelayedPermanentActionKind.DESTROY_AT_END_OF_COMBAT);
        boolean delayedTriggerOnStack = gd.stack.stream()
                .anyMatch(entry -> attacker.getId().equals(entry.getTriggeringPermanentId())
                        && entry.getEffectsToResolve().stream()
                        .anyMatch(DestroyTargetPermanentEffect.class::isInstance));
        boolean alreadyDestroyed = gd.playerGraveyards.get(player2.getId()).stream()
                .anyMatch(c -> c.getId().equals(attacker.getCard().getId()));
        assertThat(stillScheduled || delayedTriggerOnStack || alreadyDestroyed).isTrue();
    }

    @Test
    @DisplayName("Pay {1} prevents combat damage to and by the creature")
    void payOnePreventsCombatDamage() {
        Permanent attacker = addAttacker(player2);
        addSnowLand(player1);
        harness.addMana(player2, ManaColor.COLORLESS, 1);
        castAtDeclareAttackers(1, List.of(attacker.getId()));

        harness.passBothPriorities();
        stopAtDeclareBlockers();
        harness.handleMayAbilityChosen(player2, true);

        assertThat(Prevention.combatDamagePrevented(gd)).contains(attacker.getId());
        assertThat(Prevention.preventedFromDealingCombat(gd)).contains(attacker.getId());
        assertThat(DelayedPermanentMoves.waiting(gd)).isEmpty();
        assertThat(gd.playerManaPools.get(player2.getId()).get(ManaColor.COLORLESS)).isZero();
    }

    @Test
    @DisplayName("Pay {1} prevents combat damage dealt to and by the creature")
    void payOnePreventsCombatDamageInCombat() {
        Permanent attacker = addAttacker(player2);
        Permanent blocker = addCreatureReady(player1, new BalduvianBears());
        addSnowLand(player1);
        harness.addMana(player2, ManaColor.COLORLESS, 1);
        castAtDeclareAttackers(1, List.of(attacker.getId()));

        harness.passBothPriorities();
        stopAtDeclareBlockers();
        harness.handleMayAbilityChosen(player2, true);

        prepareDeclareBlockers(player2);
        int blockerIndex = gd.playerBattlefields.get(player1.getId()).indexOf(blocker);
        int attackerIndex = gd.playerBattlefields.get(player2.getId()).indexOf(attacker);
        gs.declareBlockers(gd, player1, List.of(new BlockerAssignment(blockerIndex, attackerIndex)));
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId())).anyMatch(p -> p.getId().equals(attacker.getId()));
        assertThat(gd.playerBattlefields.get(player1.getId())).anyMatch(p -> p.getId().equals(blocker.getId()));
    }

    @Test
    @DisplayName("Pay {1} prevention ends when combat ends")
    void payOnePreventionEndsWithCombat() {
        Permanent attacker = addAttacker(player2);
        addSnowLand(player1);
        harness.addMana(player2, ManaColor.COLORLESS, 1);
        castAtDeclareAttackers(1, List.of(attacker.getId()));

        harness.passBothPriorities();
        stopAtDeclareBlockers();
        harness.handleMayAbilityChosen(player2, true);
        assertThat(Prevention.combatDamagePrevented(gd)).contains(attacker.getId());
        assertThat(Prevention.preventedFromDealingCombat(gd)).contains(attacker.getId());

        harness.forceStep(TurnStep.END_OF_COMBAT);
        gs.advanceStep(gd);

        assertThat(Prevention.combatDamagePrevented(gd)).doesNotContain(attacker.getId());
        assertThat(Prevention.preventedFromDealingCombat(gd)).doesNotContain(attacker.getId());
    }

    @Test
    @DisplayName("Pay {2} leaves the creature unaffected")
    void payTwoLeavesUnaffected() {
        Permanent attacker = addAttacker(player2);
        addSnowLand(player1);
        harness.addMana(player2, ManaColor.COLORLESS, 2);
        castAtDeclareAttackers(1, List.of(attacker.getId()));

        harness.passBothPriorities();
        harness.handleListChoice(player2, "Pay {2}");

        assertThat(Prevention.combatDamagePrevented(gd)).doesNotContain(attacker.getId());
        assertThat(Prevention.preventedFromDealingCombat(gd)).doesNotContain(attacker.getId());
        assertThat(DelayedPermanentMoves.waiting(gd)).isEmpty();
    }

    @Test
    @DisplayName("Each targeted creature gets its own payment choice")
    void resolvesEachTargetIndependently() {
        Permanent firstAttacker = addAttacker(player2);
        Permanent secondAttacker = addAttacker(player2);
        addSnowLand(player1);
        addSnowLand(player1);
        harness.addMana(player2, ManaColor.COLORLESS, 3);
        castAtDeclareAttackers(2, List.of(firstAttacker.getId(), secondAttacker.getId()));

        harness.passBothPriorities();
        stopAtDeclareBlockers();
        harness.handleListChoice(player2, "Pay {1}");
        assertThat(gd.interaction.isAwaitingInput()).isTrue();
        harness.handleListChoice(player2, "Pay {2}");

        assertThat(Prevention.combatDamagePrevented(gd)).contains(firstAttacker.getId())
                .doesNotContain(secondAttacker.getId());
        assertThat(Prevention.preventedFromDealingCombat(gd)).contains(firstAttacker.getId())
                .doesNotContain(secondAttacker.getId());
        assertThat(gd.playerManaPools.get(player2.getId()).get(ManaColor.COLORLESS)).isZero();
    }

    @Test
    @DisplayName("A controller who can pay either way is asked once, with a list that names the creature")
    void asksOnceWithBothPaymentsForTheCreature() {
        Permanent attacker = addAttacker(player2);
        addSnowLand(player1);
        harness.addMana(player2, ManaColor.COLORLESS, 2);
        castAtDeclareAttackers(1, List.of(attacker.getId()));

        harness.passBothPriorities();
        stopAtDeclareBlockers();

        assertThat(harness.optionLabels(player2)).containsExactly("Pay {2}", "Pay {1}", "Don't pay");
        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).prompt().renderFor(player2.getId()))
                .contains(attacker.getCard().getName());

        harness.handleListChoice(player2, "Don't pay");

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(DelayedPermanentMoves.waiting(gd)).hasSize(1);
    }

    @Test
    @DisplayName("X=0 resolves without snow lands or targets")
    void zeroXResolvesWithoutSnowLandsOrTargets() {
        castAtDeclareAttackers(0, List.of());

        harness.passBothPriorities();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Cannot announce X greater than snow lands controlled")
    void cannotExceedSnowLandCap() {
        Permanent attacker = addAttacker(player2);
        addSnowLand(player1);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.setHand(player1, List.of(new WintersChill()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        assertThatThrownBy(() -> harness.castInstantForX(player1, 0, 2, List.of(attacker.getId())))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("X can't be greater");
    }

    @Test
    @DisplayName("Cannot cast outside combat before blockers")
    void cannotCastOutsideTiming() {
        Permanent attacker = addAttacker(player2);
        addSnowLand(player1);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player1, List.of(new WintersChill()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.castInstantForX(player1, 0, 1, List.of(attacker.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Cannot target a non-attacking creature")
    void cannotTargetNonAttacker() {
        Permanent bystander = harness.addToBattlefieldAndReturn(player2, new BalduvianBears());
        addSnowLand(player1);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.setHand(player1, List.of(new WintersChill()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.castInstantForX(player1, 0, 1, List.of(bystander.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void mustChooseExactlyXTargets() {
        Permanent attacker = addAttacker(player2);
        addSnowLand(player1);
        addSnowLand(player1);

        assertThatThrownBy(() -> castAtDeclareAttackers(2, List.of(attacker.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void untappedManaSourceAllowsPaymentDuringResolution() {
        Permanent attacker = addAttacker(player2);
        addSnowLand(player1);
        addSnowLand(player2);
        castAtDeclareAttackers(1, List.of(attacker.getId()));

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, harness::passBothPriorities);

        assertThat(gd.interaction.isAwaitingInput()).isTrue();
    }

    @Test
    void destructionUsesDelayedTriggerAtEndOfCombat() {
        Permanent attacker = addAttacker(player2);
        addSnowLand(player1);
        castAtDeclareAttackers(1, List.of(attacker.getId()));
        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, harness::passBothPriorities);

        harness.forceStep(TurnStep.COMBAT_DAMAGE);
        harness.withAutoStop(TurnStep.END_OF_COMBAT, () -> gs.advanceStep(gd));

        assertThat(gd.currentStep).isEqualTo(TurnStep.END_OF_COMBAT);
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(attacker);
        assertThat(gd.stack).hasSize(1);

        harness.passBothPriorities();
        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(attacker);
        harness.assertInGraveyard(player2, "Balduvian Bears");
    }

    @Test
    void ignoresTargetThatStoppedAttackingBeforeResolution() {
        Permanent removedFromCombat = addAttacker(player2);
        Permanent legalAttacker = addAttacker(player2);
        addSnowLand(player1);
        addSnowLand(player1);
        castAtDeclareAttackers(2, List.of(removedFromCombat.getId(), legalAttacker.getId()));
        removedFromCombat.setAttacking(false);

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, harness::passBothPriorities);
        harness.passUntil(TurnStep.END_OF_COMBAT);
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player2.getId())).contains(removedFromCombat)
                .doesNotContain(legalAttacker);
    }

    @Test
    @DisplayName("No mana or mana sources auto-applies pay nothing and destroys at end of combat")
    void noManaAutoDestroys() {
        Permanent attacker = addAttacker(player2);
        addSnowLand(player1);
        castAtDeclareAttackers(1, List.of(attacker.getId()));

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, harness::passBothPriorities);

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        harness.passUntil(TurnStep.END_OF_COMBAT);
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player2.getId()))
                .noneMatch(p -> p.getId().equals(attacker.getId()));
        assertThat(gd.playerGraveyards.get(player2.getId()))
                .anyMatch(c -> c.getId().equals(attacker.getCard().getId()));
    }

    private void castAtDeclareAttackers(int x, List<UUID> targets) {
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.setHand(player1, List.of(new WintersChill()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        if (x > 0) {
            harness.addMana(player1, ManaColor.COLORLESS, x);
        }
        harness.castInstantForX(player1, 0, x, targets);
    }

    private Permanent addAttacker(Player owner) {
        Permanent attacker = addCreatureReady(owner, new BalduvianBears());
        attacker.setAttacking(true);
        attacker.setAttackTarget(player1.getId().equals(owner.getId()) ? player2.getId() : player1.getId());
        return attacker;
    }

    private void addSnowLand(Player owner) {
        harness.addToBattlefieldAndReturn(owner, new SnowCoveredIsland());
    }

    private void stopAtDeclareBlockers() {
        gd.playerAutoStopSteps.put(player1.getId(), java.util.Set.of(TurnStep.DECLARE_BLOCKERS));
        gd.playerAutoStopSteps.put(player2.getId(), java.util.Set.of(TurnStep.DECLARE_BLOCKERS));
    }

    @Test
    @DisplayName("The creature's controller may tap a land for mana while choosing, and pay {1} with it")
    void tapsALandWhileChoosing() {
        Permanent attacker = addAttacker(player2);
        Permanent forest = harness.addToBattlefieldAndReturn(player2, new Forest());
        addSnowLand(player1);
        castAtDeclareAttackers(1, List.of(attacker.getId()));

        harness.passBothPriorities();
        stopAtDeclareBlockers();
        gs.tapPermanent(gd, player2, gd.playerBattlefields.get(player2.getId()).indexOf(forest), null);
        harness.handleListChoice(player2, "Pay {1}");

        assertThat(forest.isTapped()).isTrue();
        assertThat(Prevention.combatDamagePrevented(gd)).contains(attacker.getId());
        assertThat(DelayedPermanentMoves.waiting(gd)).isEmpty();
        assertThat(gd.playerManaPools.get(player2.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("A controller whose only mana is sacrificing Blood Pet is offered to pay, and pays {1} that way")
    void paysWithBloodPet() {
        Permanent attacker = addAttacker(player2);
        Permanent bloodPet = harness.addToBattlefieldAndReturn(player2, new BloodPet());
        addSnowLand(player1);
        castAtDeclareAttackers(1, List.of(attacker.getId()));

        harness.passBothPriorities();
        stopAtDeclareBlockers();
        assertThat(gd.interaction.isAwaitingInput()).isTrue();
        gs.activateAbility(gd, player2, gd.playerBattlefields.get(player2.getId()).indexOf(bloodPet), null, null, null, null, null, null, null, null);
        harness.handleListChoice(player2, "Pay {1}");

        harness.assertInGraveyard(player2, "Blood Pet");
        assertThat(Prevention.combatDamagePrevented(gd)).contains(attacker.getId());
        assertThat(DelayedPermanentMoves.waiting(gd)).isEmpty();
        assertThat(gd.playerManaPools.get(player2.getId()).getTotal()).isZero();
    }
}
