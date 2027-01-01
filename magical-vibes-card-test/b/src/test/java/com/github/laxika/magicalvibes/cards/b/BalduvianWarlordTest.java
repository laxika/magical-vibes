package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.a.AjaniGoldmane;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.i.InfiltrationLens;
import com.github.laxika.magicalvibes.cards.i.InvasionOfZendikar;
import com.github.laxika.magicalvibes.cards.k.KjeldoranOutrider;
import com.github.laxika.magicalvibes.cards.t.TauntingElf;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({BalduvianWarlord.class, BarrelingAttack.class, KjeldoranOutrider.class, TauntingElf.class,
        InfiltrationLens.class, GrizzlyBears.class, InvasionOfZendikar.class, AjaniGoldmane.class})
class BalduvianWarlordTest extends BaseCardTest {

    @Test
    @DisplayName("removes a blocker, unblocks its former attacker, and reassigns it")
    void removesAndReassignsBlocker() {
        Permanent warlord = addCreatureReady(player2, new BalduvianWarlord());
        Permanent formerAttacker = addCreatureReady(player1, new KjeldoranOutrider());
        Permanent chosenAttacker = addCreatureReady(player1, new KjeldoranOutrider());
        Permanent blocker = addCreatureReady(player2, new KjeldoranOutrider());

        setUpCombat(formerAttacker, chosenAttacker, blocker);

        harness.activateAbility(player2, battlefieldIndex(player2, warlord), null,
                blocker.getId());
        harness.passBothPriorities();

        assertThat(blocker.isBlocking()).isFalse();
        assertThat(formerAttacker.isBlockedWithoutBlockers()).isFalse();

        harness.handlePermanentChosen(player2, chosenAttacker.getId());

        assertThat(blocker.isBlocking()).isTrue();
        assertThat(blocker.getBlockingTargetIds()).containsExactly(chosenAttacker.getId());
        assertThat(formerAttacker.isBlockedWithoutBlockers()).isFalse();
        assertThat(warlord.isTapped()).isTrue();
    }

    @Test
    @DisplayName("keeps a former attacker blocked when another blocker blocked it")
    void keepsFormerAttackerBlockedWithAnotherBlocker() {
        Permanent warlord = addCreatureReady(player2, new BalduvianWarlord());
        Permanent formerAttacker = addCreatureReady(player1, new KjeldoranOutrider());
        Permanent chosenAttacker = addCreatureReady(player1, new KjeldoranOutrider());
        Permanent blocker = addCreatureReady(player2, new KjeldoranOutrider());
        Permanent otherBlocker = addCreatureReady(player2, new KjeldoranOutrider());

        setUpCombat(formerAttacker, chosenAttacker, List.of(blocker, otherBlocker));

        harness.activateAbility(player2, battlefieldIndex(player2, warlord), null,
                blocker.getId());
        harness.passBothPriorities();
        harness.handlePermanentChosen(player2, chosenAttacker.getId());

        assertThat(otherBlocker.getBlockingTargetIds()).containsExactly(formerAttacker.getId());
        assertThat(formerAttacker.isBlockedWithoutBlockers()).isFalse();
        assertThat(blocker.getBlockingTargetIds()).containsExactly(chosenAttacker.getId());
    }

    @Test
    @DisplayName("does not reassign the blocker when no legal attacker remains")
    void doesNotReassignWhenNoAttackerCanBeBlocked() {
        Permanent warlord = addCreatureReady(player2, new BalduvianWarlord());
        Permanent formerAttacker = addCreatureReady(player1, new KjeldoranOutrider());
        Permanent blocker = addCreatureReady(player2, new KjeldoranOutrider());

        setUpCombat(formerAttacker, blocker);
        PermanentGrants.keywordUntilEndOfTurn(gd, formerAttacker, Keyword.FLYING);

        harness.activateAbility(player2, battlefieldIndex(player2, warlord), null,
                blocker.getId());
        harness.passBothPriorities();

        assertThat(blocker.isBlocking()).isFalse();
        assertThat(formerAttacker.isBlockedWithoutBlockers()).isFalse();
    }

    @Test
    @DisplayName("keeps an attacker blocked after its other blocker left combat earlier")
    void keepsAttackerBlockedAfterOtherBlockerLeavesCombat() {
        Permanent firstWarlord = addCreatureReady(player2, new BalduvianWarlord());
        Permanent secondWarlord = addCreatureReady(player2, new BalduvianWarlord());
        Permanent attacker = addCreatureReady(player1, new KjeldoranOutrider());
        Permanent blocker = addCreatureReady(player2, new KjeldoranOutrider());
        Permanent otherBlocker = addCreatureReady(player2, new KjeldoranOutrider());

        setUpCombat(attacker, List.of(blocker, otherBlocker));
        PermanentGrants.keywordUntilEndOfTurn(gd, attacker, Keyword.FLYING);

        harness.activateAbility(player2, battlefieldIndex(player2, firstWarlord), null, otherBlocker.getId());
        harness.withAutoStop(TurnStep.DECLARE_BLOCKERS, harness::passBothPriorities);
        assertThat(otherBlocker.isBlocking()).isFalse();
        assertThat(attacker.isBlockedWithoutBlockers()).isFalse();

        harness.activateAbility(player2, battlefieldIndex(player2, secondWarlord), null, blocker.getId());
        harness.withAutoStop(TurnStep.DECLARE_BLOCKERS, harness::passBothPriorities);

        assertThat(blocker.isBlocking()).isFalse();
        assertThat(attacker.isBlockedWithoutBlockers()).isTrue();
    }

    @Test
    @DisplayName("can remove and reassign a blocker to the same attacker")
    void canReblockTheFormerAttacker() {
        Permanent warlord = addCreatureReady(player2, new BalduvianWarlord());
        Permanent attacker = addCreatureReady(player1, new KjeldoranOutrider());
        Permanent blocker = addCreatureReady(player2, new KjeldoranOutrider());

        setUpCombat(attacker, blocker);

        harness.activateAbility(player2, battlefieldIndex(player2, warlord), null, blocker.getId());
        harness.passBothPriorities();

        assertThat(blocker.isBlocking()).isTrue();
        assertThat(blocker.getBlockingTargetIds()).containsExactly(attacker.getId());
        assertThat(attacker.isBlockedWithoutBlockers()).isFalse();
    }

    @Test
    @DisplayName("must reassign a blocker to an attacker that requires it to block")
    void respectsMandatoryBlockingRequirement() {
        Permanent warlord = addCreatureReady(player1, new BalduvianWarlord());
        Permanent elf = addCreatureReady(player1, new TauntingElf());
        Permanent otherAttacker = addCreatureReady(player1, new KjeldoranOutrider());
        Permanent blocker = addCreatureReady(player2, new KjeldoranOutrider());

        setUpCombat(elf, otherAttacker, blocker);

        harness.activateAbility(player1, battlefieldIndex(player1, warlord), null, blocker.getId());
        harness.withAutoStop(TurnStep.DECLARE_BLOCKERS, harness::passBothPriorities);

        assertThat(blocker.isBlocking()).isTrue();
        assertThat(blocker.getBlockingTargetIds()).containsExactly(elf.getId());
        assertThat(elf.isBlockedWithoutBlockers()).isFalse();
    }

    @Test
    @DisplayName("rejects a target that is not a blocking creature")
    void rejectsNonblockingTarget() {
        Permanent warlord = addCreatureReady(player2, new BalduvianWarlord());
        Permanent attacker = addCreatureReady(player1, new KjeldoranOutrider());
        Permanent bystander = addCreatureReady(player2, new KjeldoranOutrider());

        declareAttackers(List.of(battlefieldIndex(player1, attacker)));
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        harness.clearPriorityPassed();
        assertThatThrownBy(() -> harness.activateAbility(
                player2, battlefieldIndex(player2, warlord), null, bystander.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("blocking creature");
    }

    @Test
    @DisplayName("can only be activated during the declare blockers step")
    void rejectsActivationOutsideDeclareBlockers() {
        Permanent warlord = addCreatureReady(player2, new BalduvianWarlord());
        Permanent attacker = addCreatureReady(player1, new KjeldoranOutrider());
        Permanent blocker = addCreatureReady(player2, new KjeldoranOutrider());

        setUpCombat(attacker, blocker);
        harness.forceStep(TurnStep.COMBAT_DAMAGE);

        assertThatThrownBy(() -> harness.activateAbility(
                player2, battlefieldIndex(player2, warlord), null, blocker.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("declare blockers step");
    }

    @Test
    @DisplayName("the attacker the reassigned blocker blocks gets its delayed becomes-blocked ability")
    void reassignedBlockerTriggersDelayedBecomesBlockedAbility() {
        Permanent warlord = addCreatureReady(player2, new BalduvianWarlord());
        Permanent formerAttacker = addCreatureReady(player1, new KjeldoranOutrider());
        Permanent chosenAttacker = addCreatureReady(player1, new KjeldoranOutrider());
        Permanent blocker = addCreatureReady(player2, new KjeldoranOutrider());
        harness.setHand(player1, List.of(new BarrelingAttack()));
        harness.addMana(player1, ManaColor.RED, 4);
        harness.forceActivePlayer(player1);
        harness.castInstant(player1, 0, chosenAttacker.getId());
        harness.passBothPriorities();

        setUpCombat(formerAttacker, chosenAttacker, blocker);
        assertThat(PermanentGrants.powerBoostOf(gd, chosenAttacker)).isZero();

        harness.activateAbility(player2, battlefieldIndex(player2, warlord), null, blocker.getId());
        harness.passBothPriorities();
        harness.handlePermanentChosen(player2, chosenAttacker.getId());

        // The attacker was unblocked, so becoming blocked by the reassigned creature triggers Barreling Attack's
        // "when that creature becomes blocked this turn" (CR 509.3c).
        assertThat(blocker.getBlockingTargetIds()).containsExactly(chosenAttacker.getId());
        harness.passBothPriorities();
        assertThat(PermanentGrants.powerBoostOf(gd, chosenAttacker)).isEqualTo(1);
        assertThat(PermanentGrants.toughnessBoostOf(gd, chosenAttacker)).isEqualTo(1);
    }

    @Test
    @DisplayName("Made to block an already blocked attacker, the blocker triggers its \"becomes blocked by a creature\"")
    void blockingAnAlreadyBlockedAttackerTriggersBecomesBlockedByACreature() {
        Permanent warlord = addCreatureReady(player2, new BalduvianWarlord());
        Permanent formerAttacker = addCreatureReady(player1, new KjeldoranOutrider());
        Permanent chosenAttacker = addCreatureReady(player1, new KjeldoranOutrider());
        harness.addToBattlefieldAndReturn(player1, new InfiltrationLens()).setAttachedTo(chosenAttacker.getId());
        Permanent blocker = addCreatureReady(player2, new KjeldoranOutrider());
        Permanent otherBlocker = addCreatureReady(player2, new GrizzlyBears());
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears()));

        declareAttackersAndPrepareBlockers(List.of(battlefieldIndex(player1, formerAttacker), battlefieldIndex(player1, chosenAttacker)));
        gs.declareBlockers(gd, player2, List.of(
                new BlockerAssignment(battlefieldIndex(player2, blocker), battlefieldIndex(player1, formerAttacker)),
                new BlockerAssignment(battlefieldIndex(player2, otherBlocker), battlefieldIndex(player1, chosenAttacker))));
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);
        harness.clearPriorityPassed();

        harness.activateAbility(player2, battlefieldIndex(player2, warlord), null, blocker.getId());
        harness.passBothPriorities();
        harness.handlePermanentChosen(player2, chosenAttacker.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(blocker.getBlockingTargetIds()).containsExactly(chosenAttacker.getId());
        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
    }

    @Test
    @CardUsed(InvasionOfZendikar.class)
    @DisplayName("The removed creature can block a creature attacking a battle its controller protects")
    void canBlockCreatureAttackingProtectedBattle() {
        Permanent warlord = addCreatureReady(player2, new BalduvianWarlord());
        Permanent attacker = addCreatureReady(player1, new KjeldoranOutrider());
        Permanent blocker = addCreatureReady(player2, new KjeldoranOutrider());
        Permanent battle = harness.addToBattlefieldAndReturn(player1, new InvasionOfZendikar());
        battle.setProtectorPlayerId(player2.getId());
        battle.setCounterCount(CounterType.DEFENSE, 3);
        attackPermanentAndBlock(attacker, battle, blocker);

        harness.activateAbility(player2, battlefieldIndex(player2, warlord), null, blocker.getId());
        harness.withAutoStop(TurnStep.DECLARE_BLOCKERS, harness::passBothPriorities);

        assertThat(blocker.isBlocking()).isTrue();
        assertThat(blocker.getBlockingTargetIds()).containsExactly(attacker.getId());
    }

    @Test
    @CardUsed(AjaniGoldmane.class)
    @DisplayName("The removed creature can block an attacker whose attacked planeswalker has left the battlefield")
    void canBlockAttackerWhosePlaneswalkerLeft() {
        Permanent warlord = addCreatureReady(player2, new BalduvianWarlord());
        Permanent attacker = addCreatureReady(player1, new KjeldoranOutrider());
        Permanent blocker = addCreatureReady(player2, new KjeldoranOutrider());
        Permanent planeswalker = harness.addToBattlefieldAndReturn(player2, new AjaniGoldmane());
        planeswalker.setCounterCount(CounterType.LOYALTY, 4);
        attackPermanentAndBlock(attacker, planeswalker, blocker);
        harness.inMutationScope(() -> harness.departures().toGraveyard(gd, planeswalker));

        harness.activateAbility(player2, battlefieldIndex(player2, warlord), null, blocker.getId());
        harness.withAutoStop(TurnStep.DECLARE_BLOCKERS, harness::passBothPriorities);

        assertThat(blocker.isBlocking()).isTrue();
        assertThat(blocker.getBlockingTargetIds()).containsExactly(attacker.getId());
    }

    private void attackPermanentAndBlock(Permanent attacker, Permanent attacked, Permanent blocker) {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.beginAttackerDeclarationInput();
        int attackerIndex = battlefieldIndex(player1, attacker);
        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> gs.declareAttackers(gd, player1,
                List.of(attackerIndex), Map.of(attackerIndex, attacked.getId())));
        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(battlefieldIndex(player2, blocker), attackerIndex)));
        harness.clearPriorityPassed();
        assertThat(blocker.getBlockingTargetIds()).containsExactly(attacker.getId());
    }

    private void setUpCombat(Permanent formerAttacker, Permanent chosenAttacker, Permanent blocker) {
        setUpCombat(formerAttacker, chosenAttacker, List.of(blocker));
    }

    private void setUpCombat(Permanent formerAttacker, Permanent chosenAttacker, List<Permanent> blockers) {
        declareAttackersAndPrepareBlockers(List.of(
                battlefieldIndex(player1, formerAttacker),
                battlefieldIndex(player1, chosenAttacker)));
        gs.declareBlockers(gd, player2, blockers.stream()
                .map(blocker -> new BlockerAssignment(battlefieldIndex(player2, blocker), battlefieldIndex(player1, formerAttacker)))
                .toList());
        harness.clearPriorityPassed();
    }

    private void setUpCombat(Permanent formerAttacker, List<Permanent> blockers) {
        declareAttackersAndPrepareBlockers(List.of(battlefieldIndex(player1, formerAttacker)));
        gs.declareBlockers(gd, player2, blockers.stream()
                .map(blocker -> new BlockerAssignment(battlefieldIndex(player2, blocker), battlefieldIndex(player1, formerAttacker)))
                .toList());
        harness.clearPriorityPassed();
    }

    private void setUpCombat(Permanent formerAttacker, Permanent blocker) {
        setUpCombat(formerAttacker, List.of(blocker));
    }
}
