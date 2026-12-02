package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({PyrewildShaman.class, GrizzlyBears.class})
class PyrewildShamanTest extends BaseCardTest {

    /**
     * Both players have a way to make mana, so every "you may pay" in this class is asked and the test answers it with
     * the mana it adds (or without it); a payer with no way at all to pay isn't asked (CR 118.3, 608.2d).
     */
    @BeforeEach
    void everyPayerHasAManaSource() {
        giveManaSource(player1);
        giveManaSource(player2);
    }

    private Card putShamanInGraveyard() {
        Card shaman = new PyrewildShaman();
        harness.setGraveyard(player1, List.of(shaman));
        return shaman;
    }

    private Permanent addReadyAttacker() {
        Permanent perm = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        perm.setSummoningSick(false);
        perm.setAttacking(true);
        return perm;
    }

    private void runCombatDamage() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        harness.clearPriorityPassed();
        harness.passBothPriorities(); // combat damage → graveyard trigger onto stack
        harness.passBothPriorities(); // resolve the trigger → may-pay prompt
    }

    @Test
    @DisplayName("Paying {3} returns the Shaman from the graveyard to hand")
    void payingReturnsShamanToHand() {
        Card shaman = putShamanInGraveyard();
        addReadyAttacker();
        harness.setLife(player2, 20);

        runCombatDamage();
        harness.addMana(player1, ManaColor.RED, 3);
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities(); // resolve the return-to-hand effect

        assertThat(gd.playerHands.get(player1.getId())).contains(shaman);
        assertThat(gd.playerGraveyards.get(player1.getId())).doesNotContain(shaman);
    }

    @Test
    @DisplayName("Declining to pay leaves the Shaman in the graveyard")
    void decliningLeavesShamanInGraveyard() {
        Card shaman = putShamanInGraveyard();
        addReadyAttacker();
        harness.setLife(player2, 20);

        runCombatDamage();
        harness.addMana(player1, ManaColor.RED, 3);
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.playerGraveyards.get(player1.getId())).contains(shaman);
        assertThat(gd.playerHands.get(player1.getId())).doesNotContain(shaman);
    }

    @Test
    @DisplayName("Two attackers connecting still trigger the Shaman only once")
    void oneOrMoreCreaturesTriggersOnlyOnce() {
        putShamanInGraveyard();
        addReadyAttacker();
        addReadyAttacker();
        harness.setLife(player2, 20);

        runCombatDamage();

        // Two dealers, one "one or more creatures" trigger — a single pay-{3} prompt. The only stack object is
        // that trigger, still resolving while the choice is asked (CR 608.2n); nothing is left once it is answered.
        assertThat(gd.pendingMayAbilities).hasSize(1);
        assertThat(gd.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getCard().getName()).isEqualTo("Pyrewild Shaman"));
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Bloodrush discards the Shaman and gives an attacking creature +3/+1")
    void bloodrushBoostsAttackingCreature() {
        Card shaman = new PyrewildShaman();
        harness.setHand(player1, List.of(shaman));
        Permanent attacker = addReadyAttacker();
        harness.addMana(player1, ManaColor.RED, 2);

        harness.activateHandAbility(player1, 0, attacker.getId());
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, attacker)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, attacker)).isEqualTo(3);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(shaman);
    }

    @Test
    @DisplayName("Bloodrush cannot target a creature that isn't attacking")
    void bloodrushRequiresAttackingCreature() {
        Card shaman = new PyrewildShaman();
        harness.setHand(player1, List.of(shaman));
        Permanent bystander = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        bystander.setSummoningSick(false);
        harness.addMana(player1, ManaColor.RED, 2);

        assertThatThrownBy(() -> harness.activateHandAbility(player1, 0, bystander.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Removing the Shaman before its trigger resolves prevents the payment choice")
    void shamanMustStillBeInGraveyardWhenTriggerResolves() {
        Card shaman = putShamanInGraveyard();
        addReadyAttacker();
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.COMBAT_DAMAGE);
        harness.resolveCombatDamage(); // graveyard trigger goes on the stack, unresolved
        assertThat(gd.stack).hasSize(1);

        harness.setGraveyard(player1, List.of());
        harness.setExile(player1, List.of(shaman));
        harness.addMana(player1, ManaColor.RED, 3);
        harness.passBothPriorities();

        assertThat(gd.pendingMayAbilities).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).doesNotContain(shaman);
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(shaman);
    }

    @Test
    @DisplayName("Bloodrush can target an opponent's attacking creature")
    void bloodrushCanBoostOpponentsAttacker() {
        Card shaman = new PyrewildShaman();
        harness.setHand(player1, List.of(shaman));
        Permanent attacker = harness.addToBattlefieldAndReturn(player2, new PyrewildShaman());
        attacker.setSummoningSick(false);
        attacker.setAttacking(true);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        harness.addMana(player1, ManaColor.RED, 2);

        harness.activateHandAbility(player1, 0, attacker.getId());
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, attacker)).isEqualTo(6);
        assertThat(gqs.getEffectiveToughness(gd, attacker)).isEqualTo(2);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(shaman);
    }

    @Test
    @DisplayName("Bloodrush has no effect if its target stops attacking before resolution")
    void bloodrushRechecksAttackingTarget() {
        Card shaman = new PyrewildShaman();
        harness.setHand(player1, List.of(shaman));
        Permanent attacker = addReadyAttacker();
        harness.addMana(player1, ManaColor.RED, 2);
        harness.activateHandAbility(player1, 0, attacker.getId());
        attacker.setAttacking(false);

        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, attacker)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, attacker)).isEqualTo(2);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(shaman);
    }

    @Test
    @DisplayName("Bloodrush can put the Shaman in the graveyard in time for the same combat's trigger")
    void bloodrushThenCombatDamageReturnsShaman() {
        Card shaman = new PyrewildShaman();
        harness.setHand(player1, List.of(shaman));
        Permanent attacker = addReadyAttacker();
        harness.addMana(player1, ManaColor.RED, 2);
        harness.activateHandAbility(player1, 0, attacker.getId());
        harness.passBothPriorities();

        runCombatDamage();
        harness.addMana(player1, ManaColor.RED, 3);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerHands.get(player1.getId())).contains(shaman);
        assertThat(gd.playerGraveyards.get(player1.getId())).doesNotContain(shaman);
    }

    @Test
    @DisplayName("Combat damage does not trigger a Shaman still in hand")
    void shamanInHandDoesNotTrigger() {
        Card shaman = new PyrewildShaman();
        harness.setHand(player1, List.of(shaman));
        addReadyAttacker();
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        harness.clearPriorityPassed();

        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.pendingMayAbilities).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).contains(shaman);
    }

    @Test
    @DisplayName("The Shaman cannot return when the player cannot pay all three mana")
    void insufficientManaLeavesShamanInGraveyard() {
        Card shaman = putShamanInGraveyard();
        addReadyAttacker();
        runCombatDamage();
        harness.addMana(player1, ManaColor.RED, 2);

        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerGraveyards.get(player1.getId())).contains(shaman);
        assertThat(gd.playerHands.get(player1.getId())).doesNotContain(shaman);
    }
}
