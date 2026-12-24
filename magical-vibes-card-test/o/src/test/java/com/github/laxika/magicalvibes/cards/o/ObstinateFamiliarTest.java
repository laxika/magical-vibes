package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.cards.p.PossessedPortal;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.h.Humility;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.s.SharedFate;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameStatus;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({ObstinateFamiliar.class, Mountain.class, Forest.class, Humility.class, SharedFate.class, PossessedPortal.class})
class ObstinateFamiliarTest extends BaseCardTest {

    private void resolveDraw() {
        harness.inMutationScope(() -> {
            harness.getDrawService().resolveDrawCard(gd, player1.getId());
            harness.getPlayerInputService().processNextMayAbility(gd);
        });
    }

    private void resolveTwoDraws() {
        harness.inMutationScope(() -> {
            harness.getDrawService().resolveDrawCards(gd, player1.getId(), 2);
            harness.getPlayerInputService().processNextMayAbility(gd);
        });
    }

    @Test
    @DisplayName("Skipping a draw leaves the top card on the library")
    void skippingDrawLeavesLibraryUnchanged() {
        harness.addToBattlefield(player1, new ObstinateFamiliar());
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new Mountain(), new Forest()));

        resolveDraw();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).extracting(Card::getName)
                .containsExactly("Mountain", "Forest");
    }

    @Test
    @DisplayName("Declining the replacement draws normally")
    void decliningDrawsNormally() {
        harness.addToBattlefield(player1, new ObstinateFamiliar());
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new Mountain(), new Forest()));

        resolveDraw();
        harness.handleMayAbilityChosen(player1, false);

        harness.assertInHand(player1, "Mountain");
        assertThat(gd.playerDecks.get(player1.getId())).extracting(Card::getName)
                .containsExactly("Forest");
    }

    @Test
    @DisplayName("Each card in a multiple-card draw gets its own choice")
    void eachDrawIsOfferedSeparately() {
        harness.addToBattlefield(player1, new ObstinateFamiliar());
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new Mountain(), new Forest()));

        resolveTwoDraws();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleMayAbilityChosen(player1, false);

        harness.assertInHand(player1, "Mountain");
        assertThat(gd.playerDecks.get(player1.getId())).extracting(Card::getName)
                .containsExactly("Forest");
    }

    @Test
    @DisplayName("The replacement does not affect an opponent's draw")
    void opponentDrawsNormally() {
        harness.addToBattlefield(player1, new ObstinateFamiliar());
        harness.setLibrary(player2, List.of(new Mountain(), new Forest()));

        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCard(gd, player2.getId()));

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        harness.assertInHand(player2, "Mountain");
    }

    @Test
    @DisplayName("Accepting the replacement prevents loss when the library is empty")
    void acceptingReplacementPreventsEmptyLibraryLoss() {
        harness.addToBattlefield(player1, new ObstinateFamiliar());
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of());

        resolveDraw();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.status).isEqualTo(GameStatus.RUNNING);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Declining one Familiar offers another replacement")
    void decliningOneFamiliarOffersAnotherReplacement() {
        harness.addToBattlefield(player1, new ObstinateFamiliar());
        harness.addToBattlefield(player1, new ObstinateFamiliar());
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new Mountain(), new Forest()));

        resolveDraw();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).extracting(Card::getName)
                .containsExactly("Mountain", "Forest");
    }

    @Test
    @DisplayName("A Familiar with no abilities cannot replace a draw")
    void humilityRemovesDrawReplacement() {
        harness.addToBattlefield(player1, new ObstinateFamiliar());
        harness.addToBattlefield(player2, new Humility());
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new Mountain(), new Forest()));

        resolveDraw();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        harness.assertInHand(player1, "Mountain");
        assertThat(gd.playerDecks.get(player1.getId())).extracting(Card::getName)
                .containsExactly("Forest");
    }

    @Test
    @DisplayName("Familiar can skip a draw instead of applying Shared Fate")
    void canSkipDrawBeforeSharedFateApplies() {
        harness.addToBattlefield(player1, new ObstinateFamiliar());
        harness.addToBattlefield(player2, new SharedFate());
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new Mountain()));
        harness.setLibrary(player2, List.of(new Forest()));

        resolveDraw();

        assertThat(gd.playerDecks.get(player2.getId())).extracting(Card::getName)
                .containsExactly("Forest");
        PendingInteraction.ColorChoice replacementOrder =
                gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(replacementOrder).isNotNull();
        assertThat(replacementOrder.options()).containsExactlyInAnyOrder("Shared Fate", "Obstinate Familiar");
        harness.handleListChoice(player1, "Obstinate Familiar");
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).extracting(Card::getName)
                .containsExactly("Mountain");
        assertThat(gd.playerDecks.get(player2.getId())).extracting(Card::getName)
                .containsExactly("Forest");
    }

    @Test
    @DisplayName("Declining the replacement does not prevent skipping the next draw")
    void decliningFirstDrawStillAllowsSkippingSecond() {
        harness.addToBattlefield(player1, new ObstinateFamiliar());
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new Mountain(), new Forest()));

        resolveTwoDraws();
        harness.handleMayAbilityChosen(player1, false);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerHands.get(player1.getId())).extracting(Card::getName)
                .containsExactly("Mountain");
        assertThat(gd.playerDecks.get(player1.getId())).extracting(Card::getName)
                .containsExactly("Forest");
    }

    @Test
    @DisplayName("With a mandatory skip, choosing the Familiar and declining it leaves the mandatory skip to apply")
    void decliningBesideAMandatorySkipStillSkips() {
        harness.addToBattlefield(player1, new ObstinateFamiliar());
        harness.addToBattlefield(player2, new PossessedPortal());
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new Mountain(), new Forest()));

        resolveDraw();
        harness.handleListChoice(player1, "Obstinate Familiar");
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(2);
    }

    @Test
    @DisplayName("With a mandatory skip, choosing that skip makes no offer")
    void choosingAMandatorySkipMakesNoOffer() {
        harness.addToBattlefield(player1, new ObstinateFamiliar());
        harness.addToBattlefield(player2, new PossessedPortal());
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new Mountain(), new Forest()));

        resolveDraw();
        harness.handleListChoice(player1, "Possessed Portal");

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(2);
    }
}
