package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.f.FaithlessLooting;
import com.github.laxika.magicalvibes.cards.f.FalkenrathGorger;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AnjeFalkenrath.class, AsylumVisitor.class, FalkenrathGorger.class, GrizzlyBears.class,
        FaithlessLooting.class})
class AnjeFalkenrathTest extends BaseCardTest {

    @Test
    @DisplayName("Tapping and discarding draws a card")
    void tapsDiscardsAndDraws() {
        Permanent anje = addReadyAnje();
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.setLibrary(player1, List.of(new AsylumVisitor()));

        harness.activateAbility(player1, 0, null, null);
        harness.handleCardChosen(player1, 0);
        resolveStack();

        assertThat(anje.isTapped()).isTrue();
        harness.assertInGraveyard(player1, "Grizzly Bears");
        harness.assertInHand(player1, "Asylum Visitor");
    }

    @Test
    @DisplayName("Discarding a card with madness untaps Anje Falkenrath")
    void discardingMadnessUntapsAnje() {
        Permanent anje = addReadyAnje();
        harness.setHand(player1, List.of(new AsylumVisitor()));
        harness.setLibrary(player1, List.of(new GrizzlyBears()));

        harness.activateAbility(player1, 0, null, null);
        harness.handleCardChosen(player1, 0);
        declineMadnessIfOffered();
        resolveStack();

        assertThat(anje.isTapped()).isFalse();
        harness.assertInGraveyard(player1, "Asylum Visitor");
        harness.assertInHand(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("Discarding a madness card as the cost untaps Anje before the ability draws a card")
    void untapsBeforeDrawing() {
        Permanent anje = addReadyAnje();
        harness.setHand(player1, List.of(new AsylumVisitor()));
        harness.setLibrary(player1, List.of(new GrizzlyBears()));

        harness.activateAbility(player1, 0, null, null);
        harness.handleCardChosen(player1, 0);
        // The untap and madness triggers are both above the draw ability.
        harness.passBothPriorities();
        declineMadnessIfOffered();
        harness.passBothPriorities();
        declineMadnessIfOffered();

        assertThat(anje.isTapped()).isFalse();
        harness.assertInGraveyard(player1, "Asylum Visitor");
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.stack).hasSize(1);

        resolveStack();

        harness.assertInHand(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("Discarding a Vampire card given madness by Falkenrath Gorger untaps Anje Falkenrath")
    void discardingCardWithGrantedMadnessUntapsAnje() {
        Permanent anje = addReadyAnje();
        harness.addToBattlefield(player1, new FalkenrathGorger());
        harness.setHand(player1, List.of(new FalkenrathGorger()));
        harness.setLibrary(player1, List.of(new GrizzlyBears()));

        harness.activateAbility(player1, 0, null, null);
        harness.handleCardChosen(player1, 0);
        declineMadnessIfOffered();
        resolveStack();

        harness.assertInGraveyard(player1, "Falkenrath Gorger");
        assertThat(anje.isTapped()).isFalse();
    }

    private Permanent addReadyAnje() {
        return addCreatureReady(player1, new AnjeFalkenrath());
    }

    @Test
    @DisplayName("Haste lets Anje's tap ability be activated the turn it enters")
    void hasteAllowsActivationWhileSummoningSick() {
        Permanent anje = harness.addToBattlefieldAndReturn(player1, new AnjeFalkenrath());
        anje.setSummoningSick(true);
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.setLibrary(player1, List.of(new AsylumVisitor()));

        harness.activateAbility(player1, 0, null, null);
        harness.handleCardChosen(player1, 0);
        resolveStack();

        assertThat(anje.isTapped()).isTrue();
        harness.assertInHand(player1, "Asylum Visitor");
        harness.assertInGraveyard(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("The ability can't be activated with no card to discard")
    void cannotActivateWithoutCardToDiscard() {
        Permanent anje = addReadyAnje();
        harness.setHand(player1, List.of());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);

        assertThat(anje.isTapped()).isFalse();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("The ability can't be activated while Anje is tapped")
    void cannotActivateWhileTapped() {
        Permanent anje = addReadyAnje();
        anje.tap();
        harness.setHand(player1, List.of(new GrizzlyBears()));

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);

        harness.assertInHand(player1, "Grizzly Bears");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("A madness card discarded to another source untaps only the discarding player's Anje")
    void madnessDiscardFromAnotherSourceUntapsOnlyControllersAnje() {
        Permanent anje = addReadyAnje();
        Permanent opposingAnje = harness.addToBattlefieldAndReturn(player2, new AnjeFalkenrath());
        anje.tap();
        opposingAnje.tap();
        harness.setHand(player1, List.of(new FaithlessLooting(), new AsylumVisitor(), new GrizzlyBears()));
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new GrizzlyBears()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castSorcery(player1, 0, 0);
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 1);
        harness.handleCardChosen(player1, 0);
        declineMadnessIfOffered();
        resolveStack();

        assertThat(anje.isTapped()).isFalse();
        assertThat(opposingAnje.isTapped()).isTrue();
        harness.assertInGraveyard(player1, "Asylum Visitor");
    }

    private void declineMadnessIfOffered() {
        if (gd.interaction.activeInteraction() instanceof PendingInteraction.MayAbilityChoice) {
            harness.handleMayAbilityChosen(player1, false);
        }
    }

    private void resolveStack() {
        while (!gd.stack.isEmpty()) {
            resolveAllTriggers();
            declineMadnessIfOffered();
        }
    }

    @Test
    @DisplayName("Anje stays tapped when the discarded card no longer has madness as the ability resolves")
    void discardedCardLosesGrantedMadnessBeforeResolution() {
        Permanent anje = addReadyAnje();
        Permanent gorger = harness.addToBattlefieldAndReturn(player1, new FalkenrathGorger());
        harness.setHand(player1, List.of(new FalkenrathGorger()));
        harness.setLibrary(player1, List.of(new GrizzlyBears()));

        harness.activateAbility(player1, 0, null, null);
        harness.handleCardChosen(player1, 0);
        gd.playerBattlefields.get(player1.getId()).remove(gorger);
        declineMadnessIfOffered();
        resolveStack();

        assertThat(anje.isTapped()).isTrue();
    }
}
