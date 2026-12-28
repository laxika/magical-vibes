package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.model.trigger.StepTrigger;
import com.github.laxika.magicalvibes.model.TemporaryGlobalTriggeredAbility;
import com.github.laxika.magicalvibes.cards.f.FemerefScouts;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.CombatHistoryFixtures;
import com.github.laxika.magicalvibes.testutil.WaitingEffects;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({DazzlingBeauty.class, DwarvenNomad.class, FemerefScouts.class})
class DazzlingBeautyTest extends BaseCardTest {

    private void giveSpell() {
        harness.setHand(player2, List.of(new DazzlingBeauty()));
        harness.addMana(player2, ManaColor.WHITE, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 2);
    }

    @Test
    @DisplayName("The targeted unblocked attacker becomes blocked and deals no combat damage")
    void unblockedAttackerBecomesBlockedAndDealsNoDamage() {
        Permanent attacker = addCreatureReady(player1, new FemerefScouts());
        addCreatureReady(player2, new FemerefScouts());
        declareAttackers(List.of(0));

        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        castDazzlingBeauty(attacker);

        assertThat(CombatHistoryFixtures.madeBlockedByAnEffect(gd, attacker)).isTrue();

        resolveCombat();

        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("Without the spell the same unblocked attacker deals its damage")
    void unblockedAttackerNormallyDealsDamage() {
        addCreatureReady(player1, new FemerefScouts());
        declareAttackers(List.of(0));

        resolveCombat();

        harness.assertLife(player2, 19);
    }

    @Test
    @DisplayName("A draw is scheduled for the caster at the beginning of the next turn's upkeep")
    void schedulesDrawForCaster() {
        Permanent attacker = addCreatureReady(player1, new FemerefScouts());
        addCreatureReady(player2, new FemerefScouts());
        declareAttackers(List.of(0));

        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        castDazzlingBeauty(attacker);

        List<TemporaryGlobalTriggeredAbility> scheduled = WaitingEffects.stepAbilities(gd, StepTrigger.Moment.UPKEEP);
        assertThat(scheduled).hasSize(1);
        assertThat(scheduled.getFirst().controllerId()).isEqualTo(player2.getId());
    }

    @Test
    @DisplayName("The scheduled draw is taken by the caster at the next turn's upkeep")
    void drawsForCasterAtNextTurnUpkeep() {
        Permanent attacker = addCreatureReady(player1, new FemerefScouts());
        addCreatureReady(player2, new FemerefScouts());
        harness.setLibrary(player2, List.of(new FemerefScouts(), new FemerefScouts()));
        declareAttackers(List.of(0));

        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        castDazzlingBeauty(attacker);

        assertThat(gd.playerHands.get(player2.getId())).isEmpty();

        advanceToUpkeep(player2);
        harness.passBothPriorities();

        harness.assertInHand(player2, "Femeref Scouts");
        assertThat(WaitingEffects.stepAbilities(gd, StepTrigger.Moment.UPKEEP)).isEmpty();
    }

    @Test
    @DisplayName("Can target an attacker that cannot be blocked")
    void worksOnCreatureThatCannotBeBlocked() {
        Permanent nomad = addCreatureReady(player1, new DwarvenNomad());
        Permanent attacker = addCreatureReady(player1, new FemerefScouts());
        addCreatureReady(player1, new FemerefScouts());
        addCreatureReady(player2, new FemerefScouts());

        harness.activateAbility(player1, 0, null, attacker.getId());
        harness.passBothPriorities();
        declareAttackers(List.of(1, 2));

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 2)));
        harness.clearPriorityPassed();
        assertThat(attacker.isAttacking()).isTrue();
        assertThat(attacker.isBlockedWithoutBlockers()).isFalse();
        castDazzlingBeauty(attacker);

        assertThat(nomad.isTapped()).isTrue();
        assertThat(gqs.hasCantBeBlocked(gd, attacker)).isTrue();
        assertThat(attacker.isBlockedWithoutBlockers()).isTrue();

        resolveCombat();

        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("Cannot be cast outside the declare blockers step")
    void cannotCastOutsideDeclareBlockers() {
        Permanent attacker = addCreatureReady(player1, new FemerefScouts());
        declareAttackers(List.of(0));

        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        giveSpell();

        assertThatThrownBy(() -> harness.castInstant(player2, 0, attacker.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("not playable");
    }

    @Test
    @DisplayName("Cannot target an already blocked attacking creature")
    void cannotTargetBlockedAttacker() {
        Permanent blockedAttacker = addCreatureReady(player1, new FemerefScouts());
        addCreatureReady(player1, new FemerefScouts());
        addCreatureReady(player2, new FemerefScouts());
        declareAttackersAndPrepareBlockers(List.of(0, 1));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        harness.clearPriorityPassed();
        giveSpell();

        assertThatThrownBy(() -> harness.castInstant(player2, 0, blockedAttacker.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Target must be an unblocked attacking creature");
    }

    @Test
    @DisplayName("Cannot target a creature that isn't attacking")
    void cannotTargetNonAttacker() {
        Permanent attacker = addCreatureReady(player1, new FemerefScouts());
        Permanent bystander = addCreatureReady(player2, new FemerefScouts());
        declareAttackers(List.of(0));
        assertThat(attacker.isAttacking()).isTrue();

        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        harness.clearPriorityPassed();
        giveSpell();

        assertThatThrownBy(() -> harness.castInstant(player2, 0, bystander.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Target must be an unblocked attacking creature");
    }

    @Test
    @DisplayName("A second copy with the same target does not schedule a draw after the first makes it blocked")
    void invalidatedTargetPreventsDelayedDraw() {
        Permanent attacker = addCreatureReady(player1, new FemerefScouts());
        addCreatureReady(player2, new FemerefScouts());
        declareAttackers(List.of(0));
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new DazzlingBeauty(), new DazzlingBeauty()));
        harness.addMana(player2, ManaColor.WHITE, 2);
        harness.addMana(player2, ManaColor.COLORLESS, 4);

        harness.castInstant(player2, 0, attacker.getId());
        harness.castInstant(player2, 0, attacker.getId());
        resolveAllTriggers();

        assertThat(CombatHistoryFixtures.madeBlockedByAnEffect(gd, attacker)).isTrue();
        harness.setLibrary(player2, List.of(new FemerefScouts(), new FemerefScouts()));
        advanceToUpkeep(player2);
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player2.getId())).hasSize(1);
        harness.assertInHand(player2, "Femeref Scouts");
    }

    @Test
    @DisplayName("The attacking player can target their own attacker and draws during the opponent's next upkeep")
    void casterDrawsDuringOpponentsUpkeep() {
        Permanent attacker = addCreatureReady(player1, new FemerefScouts());
        addCreatureReady(player2, new FemerefScouts());
        declareAttackers(List.of(0));
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        harness.clearPriorityPassed();
        harness.setHand(player1, List.of(new DazzlingBeauty()));
        harness.setLibrary(player1, List.of(new FemerefScouts(), new FemerefScouts()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castAndResolveInstant(player1, 0, attacker.getId());

        assertThat(CombatHistoryFixtures.madeBlockedByAnEffect(gd, attacker)).isTrue();
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        advanceToUpkeep(player2);
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        harness.assertInHand(player1, "Femeref Scouts");
    }
    private void castDazzlingBeauty(Permanent target) {
        harness.clearPriorityPassed();
        giveSpell();
        harness.castAndResolveInstant(player2, 0, target.getId());
    }
}
