package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.i.IvoryMask;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.p.Portent;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.Prevention;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({SoulBarrier.class, GrizzlyBears.class, IvoryMask.class, Island.class, Portent.class})
class SoulBarrierTest extends BaseCardTest {

    @Test
    @DisplayName("Triggers when opponent casts a creature spell")
    void triggersOnOpponentCreatureSpell() {
        harness.addToBattlefield(player1, new SoulBarrier());

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.castFromHand(player2, new GrizzlyBears(), "{1}{G}");

        assertThat(gd.stack).hasSize(2);
        assertThat(gd.stack.getLast().getEntryType()).isEqualTo(StackEntryType.TRIGGERED_ABILITY);
    }

    @Test
    @DisplayName("Each Soul Barrier triggers independently")
    void eachSoulBarrierTriggersIndependently() {
        harness.addToBattlefield(player1, new SoulBarrier());
        harness.addToBattlefield(player1, new SoulBarrier());

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        int lifeBefore = gd.playerLifeTotals.get(player2.getId());

        harness.castFromHand(player2, new GrizzlyBears(), "{1}{G}");

        assertThat(gd.stack).hasSize(3);
        resolveAllTriggers();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(lifeBefore - 4);
    }

    @Test
    @DisplayName("Does NOT trigger when opponent casts a non-creature spell")
    void doesNotTriggerOnOpponentNonCreatureSpell() {
        harness.addToBattlefield(player1, new SoulBarrier());

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.setHand(player2, List.of(new Portent()));
        harness.addMana(player2, ManaColor.BLUE, 1);

        harness.castSorcery(player2, 0, player1.getId());

        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("Does NOT trigger when controller casts a creature spell")
    void doesNotTriggerOnControllerCreatureSpell() {
        harness.addToBattlefield(player1, new SoulBarrier());
        harness.castFromHand(player1, new GrizzlyBears(), "{1}{G}");

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getEntryType()).isEqualTo(StackEntryType.CREATURE_SPELL);
    }

    @Test
    @DisplayName("Opponent with mana is prompted to pay or take damage")
    void opponentWithManaIsPrompted() {
        setupOpponentCastsCreatureWithMana();

        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class).playerId())
                .isEqualTo(player2.getId());
    }

    @Test
    @DisplayName("Opponent accepts pay — mana is spent, no damage")
    void opponentPaysManaNoDamage() {
        setupOpponentCastsCreatureWithMana();
        harness.passBothPriorities();

        int lifeBefore = gd.playerLifeTotals.get(player2.getId());

        harness.handleMayAbilityChosen(player2, true);

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(lifeBefore);
        assertThat(gd.playerManaPools.get(player2.getId()).get(ManaColor.COLORLESS)).isEqualTo(0);
    }

    @Test
    @DisplayName("Opponent declines to pay — takes 2 damage")
    void opponentDeclinesToPayTakesDamage() {
        setupOpponentCastsCreatureWithMana();
        harness.passBothPriorities();

        int lifeBefore = gd.playerLifeTotals.get(player2.getId());

        harness.handleMayAbilityChosen(player2, false);

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(lifeBefore - 2);
    }

    @Test
    @DisplayName("Auto-takes 2 damage when opponent has no mana to pay")
    void autoTakesDamageWithNoMana() {
        harness.addToBattlefield(player1, new SoulBarrier());

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        int lifeBefore = gd.playerLifeTotals.get(player2.getId());

        harness.castFromHand(player2, new GrizzlyBears(), "{1}{G}");
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(lifeBefore - 2);
    }

    @Test
    @DisplayName("Unpaid damage is prevented by a player's damage prevention shield")
    void unpaidDamageCanBePrevented() {
        harness.addToBattlefield(player1, new SoulBarrier());

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.castFromHand(player2, new GrizzlyBears(), "{1}{G}");
        Prevention.preventNext(gd, player2.getId(), 2);

        int lifeBefore = gd.playerLifeTotals.get(player2.getId());

        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(lifeBefore);
        assertThat(Prevention.nextToPlayers(gd).getOrDefault(player2.getId(), 0)).isZero();
    }

    @Test
    @DisplayName("The trigger still damages an opponent with shroud")
    void triggerDoesNotTargetCastingOpponent() {
        harness.addToBattlefield(player1, new SoulBarrier());
        harness.addToBattlefield(player2, new IvoryMask());

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        int lifeBefore = gd.playerLifeTotals.get(player2.getId());

        harness.castFromHand(player2, new GrizzlyBears(), "{1}{G}");
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(lifeBefore - 2);
    }

    @Test
    @DisplayName("Damage from not paying can reduce opponent to 0 or below")
    void damageCanKill() {
        harness.addToBattlefield(player1, new SoulBarrier());

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.setLife(player2, 1);
        harness.castFromHand(player2, new GrizzlyBears(), "{1}{G}");

        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(-1);
    }

    @Test
    @DisplayName("Opponent can produce mana when the resolving trigger asks for payment")
    void opponentCanPayUsingUntappedLandsDuringResolution() {
        harness.addToBattlefield(player1, new SoulBarrier());
        harness.addToBattlefield(player2, new Island());
        harness.addToBattlefield(player2, new Island());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.castFromHand(player2, new GrizzlyBears(), "{1}{G}");
        int lifeBefore = gd.playerLifeTotals.get(player2.getId());

        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(lifeBefore);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.tapPermanent(player2, 0);
        harness.tapPermanent(player2, 1);
        harness.handleMayAbilityChosen(player2, true);

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(lifeBefore);
        assertThat(gd.playerManaPools.get(player2.getId()).get(ManaColor.BLUE)).isZero();
    }

    @Test
    @DisplayName("Colored mana can pay the generic payment")
    void coloredManaCanPay() {
        harness.addToBattlefield(player1, new SoulBarrier());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player2, ManaColor.BLUE, 2);
        harness.castFromHand(player2, new GrizzlyBears(), "{1}{G}");
        int lifeBefore = gd.playerLifeTotals.get(player2.getId());

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, true);

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(lifeBefore);
        assertThat(gd.playerManaPools.get(player2.getId()).get(ManaColor.BLUE)).isZero();
    }

    @Test
    @DisplayName("Each copy requires its own payment")
    void payingOneTriggerDoesNotPayForAnother() {
        harness.addToBattlefield(player1, new SoulBarrier());
        harness.addToBattlefield(player1, new SoulBarrier());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.addMana(player2, ManaColor.COLORLESS, 2);
        harness.castFromHand(player2, new GrizzlyBears(), "{1}{G}");
        int lifeBefore = gd.playerLifeTotals.get(player2.getId());

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, true);
        resolveAllTriggers();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(lifeBefore - 2);
        harness.assertOnBattlefield(player2, "Grizzly Bears");
    }

    private void setupOpponentCastsCreatureWithMana() {
        harness.addToBattlefield(player1, new SoulBarrier());

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.addMana(player2, ManaColor.COLORLESS, 2);
        harness.castFromHand(player2, new GrizzlyBears(), "{1}{G}");

        assertThat(gd.stack).hasSize(2);
        assertThat(gd.stack.getLast().getEntryType()).isEqualTo(StackEntryType.TRIGGERED_ABILITY);
    }
}
