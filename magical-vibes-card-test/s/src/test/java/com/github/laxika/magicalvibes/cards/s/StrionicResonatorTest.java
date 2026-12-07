package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.a.ArmoredArmadillo;
import com.github.laxika.magicalvibes.cards.b.BogardanHellkite;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HangarbackWalker;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.cards.t.TrialOfZeal;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({StrionicResonator.class, TrialOfZeal.class, LlanowarElves.class, GrizzlyBears.class,
        Shock.class, BogardanHellkite.class, StaffOfTheFlameMagus.class, HangarbackWalker.class,
        ArmoredArmadillo.class})
class StrionicResonatorTest extends BaseCardTest {

    private Permanent addReadyResonator() {
        Permanent perm = harness.addToBattlefieldAndReturn(player1, new StrionicResonator());
        perm.setSummoningSick(false);
        return perm;
    }

    private int findBattlefieldIndex(Player player, String name) {
        List<Permanent> bf = harness.getGameData().playerBattlefields.get(player.getId());
        for (int i = 0; i < bf.size(); i++) {
            if (name.equals(bf.get(i).getCard().getName())) {
                return i;
            }
        }
        throw new AssertionError("Permanent not found: " + name);
    }

    @Test
    @DisplayName("A copied death trigger counts the counters the creature died with")
    void copiedDeathTriggerReadsTheCreatureThatDied() {
        addReadyResonator();
        Permanent walker = addCreatureReady(player1, new HangarbackWalker());
        walker.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        walker.setMarkedDamage(2);
        harness.runStateBasedActions();
        assertThat(gd.stack).hasSize(1);
        harness.activateAbility(player1, findBattlefieldIndex(player1, "Strionic Resonator"), null,
                gd.stack.getFirst().getTargetableId());
        harness.passBothPriorities();
        harness.passBothPriorities();
        assertThat(findPermanents(player1, "Thopter")).hasSize(2);
        harness.passBothPriorities();

        assertThat(findPermanents(player1, "Thopter")).hasSize(4);
        assertThat(gd.stack).isEmpty();
    }

    private UUID triggeredAbilityCardIdOnStack() {
        return harness.getGameData().stack.stream()
                .filter(e -> e.getEntryType() == StackEntryType.TRIGGERED_ABILITY)
                .findFirst()
                .orElseThrow()
                .getCard()
                .getId();
    }

    @Test
    @DisplayName("Copies a triggered ability — target takes damage twice")
    void copiesTriggeredAbility() {
        harness.setLife(player2, 20);
        addReadyResonator();
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player1, List.of(new TrialOfZeal()));
        harness.addMana(player1, ManaColor.RED, 3);
        harness.castEnchantment(player1, 0, player2.getId());
        harness.passBothPriorities();

        UUID triggerCardId = triggeredAbilityCardIdOnStack();
        harness.activateAbility(player1, findBattlefieldIndex(player1, "Strionic Resonator"), null, triggerCardId);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        harness.passBothPriorities();
        harness.passBothPriorities();

        GameData gd = harness.getGameData();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(14);
    }

    @Test
    @DisplayName("Copy may be given a new target")
    void copyMayChooseNewTarget() {
        harness.setLife(player2, 20);
        addReadyResonator();
        harness.addToBattlefield(player2, new LlanowarElves());
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player1, List.of(new TrialOfZeal()));
        harness.addMana(player1, ManaColor.RED, 3);
        harness.castEnchantment(player1, 0, player2.getId());
        harness.passBothPriorities();

        UUID triggerCardId = triggeredAbilityCardIdOnStack();
        UUID elvesId = harness.getPermanentId(player2, "Llanowar Elves");

        harness.activateAbility(player1, findBattlefieldIndex(player1, "Strionic Resonator"), null, triggerCardId);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, elvesId);

        harness.passBothPriorities();
        harness.passBothPriorities();

        GameData gd = harness.getGameData();
        assertThat(gd.stack).isEmpty();
        harness.assertInGraveyard(player2, "Llanowar Elves");
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(17);
    }

    @Test
    @DisplayName("The copy goes onto the stack only once its controller has decided its target")
    void copyEntersTheStackOnlyOnceItsTargetIsDecided() {
        addReadyResonator();
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player1, List.of(new TrialOfZeal()));
        harness.addMana(player1, ManaColor.RED, 3);
        harness.castEnchantment(player1, 0, player2.getId());
        harness.passBothPriorities();

        UUID triggerId = gd.stack.getLast().getTargetableId();
        harness.activateAbility(player1, findBattlefieldIndex(player1, "Strionic Resonator"), null, triggerId);
        harness.passBothPriorities();

        // CR 707.10c: the copy is put onto the stack once its targets are decided.
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        assertThat(gd.stack).noneMatch(StackEntry::isCopy);
        assertThat(gd.stagedCopies).hasSize(1);

        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.stagedCopies).isEmpty();
        StackEntry copy = gd.stack.getLast();
        assertThat(copy.isCopy()).isTrue();
        assertThat(copy.getTargetId()).isEqualTo(player2.getId());
    }

    @Test
    @DisplayName("Ward of the original target does not trigger for a copy retargeted away from it")
    void wardDoesNotTriggerForTheCopysAbandonedTarget() {
        addReadyResonator();
        Permanent armadillo = harness.addToBattlefieldAndReturn(player2, new ArmoredArmadillo());
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player1, List.of(new TrialOfZeal()));
        harness.addMana(player1, ManaColor.RED, 3);
        harness.castEnchantment(player1, 0, armadillo.getId());
        harness.passBothPriorities();
        assertThat(wardTriggersOf(armadillo)).isEqualTo(1);

        UUID triggerId = gd.stack.stream()
                .filter(entry -> entry.getCard().getName().equals("Trial of Zeal"))
                .findFirst().orElseThrow().getTargetableId();
        harness.activateAbility(player1, findBattlefieldIndex(player1, "Strionic Resonator"), null, triggerId);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, bears.getId());

        // The copy never targets the ward creature (CR 707.10c), so only the original's ward trigger exists.
        assertThat(wardTriggersOf(armadillo)).isEqualTo(1);
        StackEntry copy = gd.stack.getLast();
        assertThat(copy.isCopy()).isTrue();
        assertThat(copy.getTargetId()).isEqualTo(bears.getId());
    }

    @Test
    @DisplayName("Ward of the original target triggers again for a copy that keeps targeting it")
    void wardTriggersForTheCopyThatKeepsItsTarget() {
        addReadyResonator();
        Permanent armadillo = harness.addToBattlefieldAndReturn(player2, new ArmoredArmadillo());
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player1, List.of(new TrialOfZeal()));
        harness.addMana(player1, ManaColor.RED, 3);
        harness.castEnchantment(player1, 0, armadillo.getId());
        harness.passBothPriorities();

        UUID triggerId = gd.stack.stream()
                .filter(entry -> entry.getCard().getName().equals("Trial of Zeal"))
                .findFirst().orElseThrow().getTargetableId();
        harness.activateAbility(player1, findBattlefieldIndex(player1, "Strionic Resonator"), null, triggerId);
        harness.passBothPriorities();
        assertThat(wardTriggersOf(armadillo)).isEqualTo(1);

        harness.handleMayAbilityChosen(player1, false);

        // The copy enters the stack targeting the ward creature, which becomes its target (CR 702.21a).
        assertThat(wardTriggersOf(armadillo)).isEqualTo(2);
        assertThat(gd.stack.get(gd.stack.size() - 2).isCopy()).isTrue();
    }

    private long wardTriggersOf(Permanent permanent) {
        return gd.stack.stream()
                .filter(entry -> entry.getEntryType() == StackEntryType.TRIGGERED_ABILITY)
                .filter(entry -> entry.getCard().getId().equals(permanent.getCard().getId()))
                .count();
    }

    @Test
    @DisplayName("Cannot target an opponent's triggered ability")
    void cannotTargetOpponentTrigger() {
        addReadyResonator();
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player2, List.of(new TrialOfZeal()));
        harness.addMana(player2, ManaColor.RED, 3);
        harness.castEnchantment(player2, 0, player1.getId());
        harness.passBothPriorities();

        UUID opponentTriggerCardId = triggeredAbilityCardIdOnStack();
        int resonatorIndex = findBattlefieldIndex(player1, "Strionic Resonator");
        assertThatThrownBy(() -> harness.activateAbility(player1, resonatorIndex, null, opponentTriggerCardId))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Cannot target a spell on the stack")
    void cannotTargetSpell() {
        addReadyResonator();
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addToBattlefield(player2, new GrizzlyBears());

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        UUID bearsId = harness.getPermanentId(player2, "Grizzly Bears");
        harness.castInstant(player1, 0, bearsId);

        UUID spellCardId = harness.getGameData().stack.getLast().getCard().getId();
        int resonatorIndex = findBattlefieldIndex(player1, "Strionic Resonator");
        assertThatThrownBy(() -> harness.activateAbility(player1, resonatorIndex, null, spellCardId))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Offers each target of a copied divided-damage trigger to change, with the copy off the stack meanwhile")
    void offersNewTargetsForCopiedDividedDamageTrigger() {
        addReadyResonator();
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player1, List.of(new BogardanHellkite()));
        harness.addMana(player1, ManaColor.RED, 8);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.declareDivision(Map.of(player1.getId(), 2, player2.getId(), 3));
        harness.castCreature(player1, 0, List.of(player1.getId(), player2.getId()));
        harness.passBothPriorities();

        UUID triggerId = gd.stack.getLast().getTargetableId();
        harness.activateAbility(player1, 0, null, triggerId);
        harness.passBothPriorities();

        assertThat(gd.interaction.isAwaitingInput()).isTrue();
        assertThat(gd.stack).noneMatch(StackEntry::isCopy);
        harness.handleMayAbilityChosen(player1, true);
        assertThat(gd.interaction.isAwaitingInput()).isTrue();
        // CR 707.10c: the copy is still off the stack while its new targets are chosen one at a time.
        assertThat(gd.stack).noneMatch(StackEntry::isCopy);
        assertThat(gd.stagedCopies).hasSize(1);
        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("Copies an untargeted trigger without asking for new targets")
    void copiesUntargetedTriggerWithoutRequestingNewTargets() {
        Permanent resonator = addReadyResonator();
        harness.addToBattlefield(player1, new StaffOfTheFlameMagus());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castInstant(player1, 0, player2.getId());

        UUID triggerId = gd.stack.getLast().getTargetableId();
        harness.activateAbility(player1, 0, null, triggerId);
        harness.passBothPriorities();

        assertThat(resonator.isTapped()).isTrue();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.assertLife(player1, 22);
        harness.assertLife(player2, 18);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Can't be activated without {2}")
    void cannotActivateWithoutTwoMana() {
        Permanent resonator = addReadyResonator();
        harness.addToBattlefield(player1, new StaffOfTheFlameMagus());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castInstant(player1, 0, player2.getId());
        UUID triggerId = gd.stack.getLast().getTargetableId();

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, triggerId))
                .isInstanceOf(IllegalStateException.class);
        assertThat(resonator.isTapped()).isFalse();
        assertThat(gd.stack).hasSize(2);
    }
}
