package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.t.Threaten;
import com.github.laxika.magicalvibes.cards.u.Unhinge;
import com.github.laxika.magicalvibes.cards.w.WildMongrel;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({BaskingRootwalla.class, Unhinge.class, Threaten.class, WildMongrel.class})
class BaskingRootwallaTest extends BaseCardTest {

    @Test
    @DisplayName("Resolving the ability gives Basking Rootwalla +2/+2 until end of turn")
    void resolvingAbilityBoostsSelf() {
        Permanent rootwalla = addCreatureReady(player1, new BaskingRootwalla());
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, rootwalla)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, rootwalla)).isEqualTo(3);
    }

    @Test
    @DisplayName("The pump ability can be activated only once each turn")
    void pumpAbilityOnlyOncePerTurn() {
        addCreatureReady(player1, new BaskingRootwalla());
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("only once each turn");
    }

    @Test
    @DisplayName("The pump ability can be activated again on a new turn")
    void pumpAbilityResetsEachTurn() {
        Permanent rootwalla = addCreatureReady(player1, new BaskingRootwalla());
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.passUntilWithNoAttackers(player2, TurnStep.PRECOMBAT_MAIN);

        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, rootwalla)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, rootwalla)).isEqualTo(3);
    }

    @Test
    @DisplayName("The pump wears off at end of turn cleanup")
    void pumpWearsOffAtEndOfTurn() {
        Permanent rootwalla = addCreatureReady(player1, new BaskingRootwalla());
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        assertThat(gqs.getEffectivePower(gd, rootwalla)).isEqualTo(3);

        harness.passUntilWithNoAttackers(player2, TurnStep.PRECOMBAT_MAIN);

        assertThat(gqs.getEffectivePower(gd, rootwalla)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, rootwalla)).isEqualTo(1);
    }

    @Test
    @DisplayName("Discarding Basking Rootwalla offers its zero-cost madness cast")
    void discardTriggersMadness() {
        BaskingRootwalla rootwalla = discardViaUnhinge();

        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(card -> card.getId().equals(rootwalla.getId()));
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
    }

    @Test
    @DisplayName("Declining madness puts Basking Rootwalla into the graveyard")
    void decliningMadnessGoesToGraveyard() {
        BaskingRootwalla rootwalla = discardViaUnhinge();

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .noneMatch(card -> card.getId().equals(rootwalla.getId()));
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .anyMatch(card -> card.getId().equals(rootwalla.getId()));
    }

    @Test
    @DisplayName("Accepting zero-cost madness puts Basking Rootwalla onto the battlefield")
    void acceptingMadnessCastsForNoMana() {
        BaskingRootwalla rootwalla = discardViaUnhinge();

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard().getId().equals(rootwalla.getId()));
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("The pump can be activated while tapped and summoning sick")
    void pumpDoesNotRequireTappingOrHaste() {
        Permanent rootwalla = harness.addToBattlefieldAndReturn(player1, new BaskingRootwalla());
        rootwalla.tap();
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, rootwalla)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, rootwalla)).isEqualTo(3);
        assertThat(rootwalla.isTapped()).isTrue();
    }

    @Test
    @DisplayName("The activation limit applies before the first pump resolves")
    void cannotActivateAgainInResponseToOwnPump() {
        Permanent rootwalla = addCreatureReady(player1, new BaskingRootwalla());
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 0, null, null);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("only once each turn");
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, rootwalla)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, rootwalla)).isEqualTo(3);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(2);
    }

    @Test
    @DisplayName("Each Basking Rootwalla has its own once-per-turn activation limit")
    void differentRootwallasCanEachPump() {
        Permanent first = addCreatureReady(player1, new BaskingRootwalla());
        Permanent second = addCreatureReady(player1, new BaskingRootwalla());
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        assertThat(gqs.getEffectivePower(gd, first)).isEqualTo(3);
        assertThat(gqs.getEffectivePower(gd, second)).isEqualTo(1);

        harness.activateAbility(player1, 1, null, null);
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, first)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, first)).isEqualTo(3);
        assertThat(gqs.getEffectivePower(gd, second)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, second)).isEqualTo(3);
    }

    @Test
    @DisplayName("Madness casts a creature spell on the opponent's turn before it enters")
    void madnessUsesStackOnOpponentsTurn() {
        BaskingRootwalla rootwalla = discardViaUnhinge();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.activePlayerId).isEqualTo(player2.getId());
        assertThat(gd.stack).anyMatch(entry -> entry.getCard().getId().equals(rootwalla.getId()));
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .noneMatch(permanent -> permanent.getCard().getId().equals(rootwalla.getId()));
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .noneMatch(card -> card.getId().equals(rootwalla.getId()));
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .noneMatch(card -> card.getId().equals(rootwalla.getId()));

        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard().getId().equals(rootwalla.getId()));
    }

    @Test
    @DisplayName("A new controller can't activate the pump again in the same turn")
    void activationLimitPersistsThroughControlChange() {
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        Permanent rootwalla = addCreatureReady(player1, new BaskingRootwalla());
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.ensurePriority(player1);
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        assertThat(gqs.getEffectivePower(gd, rootwalla)).isEqualTo(3);

        harness.setHand(player2, List.of(new Threaten()));
        harness.addMana(player2, ManaColor.RED, 3);
        harness.castAndResolveSorcery(player2, 0, rootwalla.getId());
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(rootwalla);
        harness.addMana(player2, ManaColor.GREEN, 2);

        assertThatThrownBy(() -> harness.activateAbility(player2, 0, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("only once each turn");
        assertThat(gqs.getEffectivePower(gd, rootwalla)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, rootwalla)).isEqualTo(3);
    }

    @Test
    @DisplayName("Discarded as a cost, Basking Rootwalla enters before the ability it paid for resolves")
    void madnessFromDiscardCostResolvesBeforeTheAbility() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        Permanent mongrel = addCreatureReady(player1, new WildMongrel());
        BaskingRootwalla rootwalla = new BaskingRootwalla();
        harness.setHand(player1, List.of(rootwalla));

        harness.activateAbility(player1, 0, null, null);
        harness.handleCardChosen(player1, 0);
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(card -> card.getId().equals(rootwalla.getId()));
        assertThat(gd.stack).hasSize(2);

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.getCard().getId().equals(rootwalla.getId()));
        assertThat(gd.stack).hasSize(1);
        assertThat(gqs.getEffectivePower(gd, mongrel)).isEqualTo(2);

        harness.passBothPriorities();
        harness.handleListChoice(player1, "RED");

        assertThat(gqs.getEffectivePower(gd, mongrel)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, mongrel)).isEqualTo(3);
    }

    private BaskingRootwalla discardViaUnhinge() {
        BaskingRootwalla rootwalla = new BaskingRootwalla();
        harness.setHand(player1, List.of(rootwalla));
        harness.setHand(player2, List.of(new Unhinge()));
        harness.addMana(player2, ManaColor.BLACK, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 2);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        harness.castAndResolveSorcery(player2, 0, player1.getId());
        harness.handleCardChosen(player1, 0);
        return rootwalla;
    }
}
