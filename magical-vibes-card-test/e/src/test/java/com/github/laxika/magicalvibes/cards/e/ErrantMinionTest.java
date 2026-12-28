package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.model.effect.ManaRestriction;
import com.github.laxika.magicalvibes.cards.b.BalduvianBears;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.s.Skullcrack;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.Prevention;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import com.github.laxika.magicalvibes.cards.s.SelflessSquire;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ChoiceContext;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ErrantMinion.class, BalduvianBears.class, Island.class})
class ErrantMinionTest extends BaseCardTest {

    @Test
    @DisplayName("Enchanted creature's controller with no mana takes the full 2 damage")
    void noManaTakesFullDamage() {
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new BalduvianBears());
        attachErrantMinion(creature);

        int lifeBefore = gd.playerLifeTotals.get(player2.getId());

        advanceToUpkeep(player2);
        harness.passBothPriorities(); // resolve trigger

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(lifeBefore - 2);
    }

    @Test
    @DisplayName("Paying 1 mana prevents 1 damage, so the controller takes 1")
    void paysOneTakesOne() {
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new BalduvianBears());
        attachErrantMinion(creature);

        advanceToUpkeep(player2);
        harness.addMana(player2, ManaColor.BLUE, 5);
        int lifeBefore = gd.playerLifeTotals.get(player2.getId());

        harness.passBothPriorities(); // resolve trigger -> prompts for payment
        harness.handleXValueChosen(player2, 1);

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(lifeBefore - 1);
    }

    @Test
    @DisplayName("Mana that can't be spent to cast nonartifact spells pays it, as it is no spell")
    void powerstoneManaPays() {
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new BalduvianBears());
        attachErrantMinion(creature);

        advanceToUpkeep(player2);
        new ManaRestriction.Powerstone().applyTo(gd.playerManaPools.get(player2.getId()), ManaColor.COLORLESS, 2);
        int lifeBefore = gd.playerLifeTotals.get(player2.getId());

        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.XValueChoice.class)).isNotNull();
        harness.handleXValueChosen(player2, 2);

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(lifeBefore);
        assertThat(gd.playerManaPools.get(player2.getId()).getRestrictedMana(ManaRestriction.NonartifactSpellsProhibited.class::isInstance, ManaColor.COLORLESS)).isZero();
    }

    @Test
    @DisplayName("Paying 2 mana prevents all 2 damage")
    void paysTwoTakesNone() {
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new BalduvianBears());
        attachErrantMinion(creature);

        advanceToUpkeep(player2);
        harness.addMana(player2, ManaColor.BLUE, 5);
        int lifeBefore = gd.playerLifeTotals.get(player2.getId());

        harness.passBothPriorities();
        harness.handleXValueChosen(player2, 2);

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(lifeBefore);
    }

    @Test
    @DisplayName("Paying 0 mana takes the full 2 damage and spends nothing")
    void paysZeroTakesFull() {
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new BalduvianBears());
        attachErrantMinion(creature);

        advanceToUpkeep(player2);
        harness.addMana(player2, ManaColor.BLUE, 5);
        int lifeBefore = gd.playerLifeTotals.get(player2.getId());

        harness.passBothPriorities();
        harness.handleXValueChosen(player2, 0);

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(lifeBefore - 2);
    }

    @Test
    @DisplayName("The controller may pay more mana than the damage amount")
    void allowsPayingMoreThanDamage() {
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new BalduvianBears());
        attachErrantMinion(creature);

        advanceToUpkeep(player2);
        harness.addMana(player2, ManaColor.BLUE, 5);
        int lifeBefore = gd.playerLifeTotals.get(player2.getId());
        harness.passBothPriorities(); // resolve trigger -> prompt

        PendingInteraction.XValueChoice ctx =
                (PendingInteraction.XValueChoice) gd.interaction.activeInteraction();
        assertThat(ctx).isNotNull();
        assertThat(ctx.playerId()).isEqualTo(player2.getId());
        assertThat(ctx.maxValue()).isEqualTo(5);

        harness.handleXValueChosen(player2, 3);

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(lifeBefore);
        assertThat(gd.gameLog.stream().map(GameLogEntry::plainText))
                .anyMatch(entry -> entry.contains("pays {3} to prevent 3 damage from Errant Minion"));
    }

    @Test
    @DisplayName("Errant Minion does NOT trigger during the aura controller's own upkeep")
    void doesNotFireDuringAuraControllerUpkeep() {
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new BalduvianBears());
        attachErrantMinion(creature);

        int lifeBefore = gd.playerLifeTotals.get(player1.getId());

        advanceToUpkeep(player1);
        harness.passBothPriorities();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(lifeBefore);
    }

    @Test
    @DisplayName("Errant Minion cannot enchant a noncreature permanent")
    void cannotEnchantNonCreaturePermanent() {
        Permanent island = harness.addToBattlefieldAndReturn(player2, new Island());
        harness.setHand(player1, List.of(new ErrantMinion()));
        harness.addMana(player1, ManaColor.BLUE, 3);

        assertThatThrownBy(() -> harness.castEnchantment(player1, 0, island.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Target must be a creature");
    }

    @Test
    @CardUsed(Skullcrack.class)
    @DisplayName("Paying mana cannot prevent damage after Skullcrack resolves")
    void paymentDoesNotPreventUnpreventableDamage() {
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new BalduvianBears());
        attachErrantMinion(creature);
        advanceToUpkeep(player2);

        harness.setHand(player1, List.of(new Skullcrack()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.castAndResolveInstant(player1, 0, player1.getId());
        harness.addMana(player2, ManaColor.BLUE, 2);
        int lifeBefore = gd.playerLifeTotals.get(player2.getId());

        harness.passBothPriorities();
        harness.handleXValueChosen(player2, 2);

        assertThat(gd.playerManaPools.get(player2.getId()).getTotal()).isZero();
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(lifeBefore - 2);
    }

    @Test
    @DisplayName("The enchanted creature's controller can tap a land during payment")
    void canTapLandDuringPayment() {
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new BalduvianBears());
        attachErrantMinion(creature);
        Permanent island = harness.addToBattlefieldAndReturn(player2, new Island());
        int lifeBefore = gd.playerLifeTotals.get(player2.getId());

        advanceToUpkeep(player2);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.XValueChoice.class);
        gs.tapPermanent(gd, player2, gd.playerBattlefields.get(player2.getId()).indexOf(island), null);
        harness.handleXValueChosen(player2, 1);

        assertThat(island.isTapped()).isTrue();
        assertThat(gd.playerManaPools.get(player2.getId()).getTotal()).isZero();
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(lifeBefore - 1);
    }

    @Test
    @DisplayName("The triggered ability still deals damage after the Aura leaves the battlefield")
    void triggerSurvivesAuraLeavingBattlefield() {
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new BalduvianBears());
        attachErrantMinion(creature);
        advanceToUpkeep(player2);
        gd.playerBattlefields.get(player1.getId()).clear();
        int lifeBefore = gd.playerLifeTotals.get(player2.getId());

        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(lifeBefore - 2);
    }

    @Test
    @DisplayName("Enchanting your own creature damages you during your upkeep")
    void enchantingOwnCreatureDamagesAuraController() {
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new BalduvianBears());
        attachErrantMinion(creature);
        int lifeBefore = gd.playerLifeTotals.get(player1.getId());

        advanceToUpkeep(player1);
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(lifeBefore - 2);
    }

    private void attachErrantMinion(Permanent creature) {
        Permanent errantMinion = harness.addToBattlefieldAndReturn(player1, new ErrantMinion());
        errantMinion.setAttachedTo(creature.getId());
    }

    @Test
    @CardUsed(SelflessSquire.class)
    @DisplayName("The paid mana prevents that damage, so Selfless Squire sees it prevented")
    void paymentIsAPreventionSelflessSquireSees() {
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new BalduvianBears());
        Permanent squire = harness.addToBattlefieldAndReturn(player2, new SelflessSquire());
        attachErrantMinion(creature);

        advanceToUpkeep(player2);
        harness.addMana(player2, ManaColor.BLUE, 5);
        int lifeBefore = gd.playerLifeTotals.get(player2.getId());

        harness.passBothPriorities();
        harness.handleXValueChosen(player2, 1);
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(lifeBefore - 1);
        assertThat(squire.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("The paid prevention and a prevention shield: the damaged player orders them")
    void paymentPreventionIsOrderedWithAShield() {
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new BalduvianBears());
        attachErrantMinion(creature);
        Prevention.preventNext(gd, player2.getId(), 5);

        advanceToUpkeep(player2);
        harness.addMana(player2, ManaColor.BLUE, 5);
        int lifeBefore = gd.playerLifeTotals.get(player2.getId());

        harness.passBothPriorities();
        harness.handleXValueChosen(player2, 1);

        PendingInteraction.ColorChoice order = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(order).as("player 2 is asked to order the two preventions").isNotNull();
        assertThat(order.context()).isInstanceOf(ChoiceContext.ReplacementEffectOrder.class);
        harness.handleListChoice(player2, order.options().stream()
                .filter(option -> option.contains("Errant Minion"))
                .findFirst().orElseThrow());

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(lifeBefore);
        assertThat(Prevention.nextToPlayers(gd).get(player2.getId())).isEqualTo(4);
    }

    @Test
    @DisplayName("The order prompt names Errant Minion for its paid prevention, not another card")
    void orderPromptNamesErrantMinionForItsPrevention() {
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new BalduvianBears());
        attachErrantMinion(creature);
        Prevention.preventNext(gd, player2.getId(), 5);

        advanceToUpkeep(player2);
        harness.addMana(player2, ManaColor.BLUE, 5);

        harness.passBothPriorities();
        harness.handleXValueChosen(player2, 1);

        PendingInteraction.ColorChoice order = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(order.options()).anyMatch(option -> option.contains("Errant Minion"));
        assertThat(order.options()).noneMatch(option -> option.contains("Healing Grace"));
    }
}
