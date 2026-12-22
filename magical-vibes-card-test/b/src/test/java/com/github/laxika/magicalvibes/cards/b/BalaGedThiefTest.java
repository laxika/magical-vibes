package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.f.FirdochCore;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.SeaGateLoremaster;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({BalaGedThief.class, FirdochCore.class, GrizzlyBears.class, SeaGateLoremaster.class})
class BalaGedThiefTest extends BaseCardTest {

    @Test
    @DisplayName("The Thief's own entry makes the target reveal one card and discard it")
    void ownEntryTriggersForOneAlly() {
        harness.setHand(player2, new ArrayList<>(List.of(new GrizzlyBears(), new GrizzlyBears())));
        harness.castFromHand(player1, new BalaGedThief(), "{3}{B}");
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();

        PendingInteraction.MultiGraveyardChoice reveal = activeChoice();
        assertThat(reveal).isNotNull();
        assertThat(reveal.playerId()).isEqualTo(player2.getId());
        assertThat(reveal.maxCount()).isEqualTo(1);

        chooseFromHand(player2, 1);

        harness.assertInGraveyard(player2, "Grizzly Bears");
        assertThat(gd.playerHands.get(player2.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Another Ally triggers the ability and increases the reveal count")
    void anotherAllyTriggersAndIncreasesCount() {
        harness.addToBattlefield(player1, new BalaGedThief());
        harness.setHand(player2, new ArrayList<>(List.of(new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears())));
        harness.castFromHand(player1, new SeaGateLoremaster(), "{4}{U}");
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();

        PendingInteraction.MultiGraveyardChoice reveal = activeChoice();
        assertThat(reveal).isNotNull();
        assertThat(reveal.maxCount()).isEqualTo(2);

        chooseFromHand(player2, 0, 1);
        assertThat(activeChoice().cards()).hasSize(2);

        chooseRevealed(player1, 1);

        harness.assertInGraveyard(player2, "Grizzly Bears");
        assertThat(gd.playerHands.get(player2.getId())).hasSize(2);
    }

    @Test
    @DisplayName("A non-Ally creature does not trigger the ability")
    void nonAllyDoesNotTrigger() {
        harness.addToBattlefield(player1, new BalaGedThief());
        harness.castFromHand(player1, new GrizzlyBears(), "{1}{G}");
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.gameLog.stream().map(GameLogEntry::plainText))
                .noneMatch(log -> log.contains("reveal"));
    }

    @Test
    @DisplayName("An empty target hand needs no choice")
    void emptyHandRequiresNoChoice() {
        harness.setHand(player2, List.of());
        harness.castFromHand(player1, new BalaGedThief(), "{3}{B}");
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();

        assertThat(activeChoice()).isNull();
        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("The ability can target its controller, who discards from their own hand")
    void canTargetControllerAndDiscardFromOwnHand() {
        harness.castFromHand(player1, new BalaGedThief(), "{3}{B}");
        harness.passBothPriorities();
        harness.setHand(player1, List.of(new SeaGateLoremaster()));
        harness.handlePermanentChosen(player1, player1.getId());
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Sea Gate Loremaster");
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("A hand no larger than the Ally count is revealed in full and only the chosen card is discarded")
    void revealsWholeSmallerHandAndDiscardsOnlyChosenCard() {
        harness.addToBattlefield(player1, new SeaGateLoremaster());
        harness.addToBattlefield(player1, new SeaGateLoremaster());
        var chosen = new SeaGateLoremaster();
        var kept = new BalaGedThief();
        harness.setHand(player2, List.of(kept, chosen));
        harness.castFromHand(player1, new BalaGedThief(), "{3}{B}");
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();

        assertThat(activeChoice().playerId()).isEqualTo(player1.getId());
        assertThat(activeChoice().cards()).extracting(Card::getId).containsExactly(kept.getId(), chosen.getId());
        chooseRevealed(player1, 1);

        assertThat(gd.playerHands.get(player2.getId())).containsExactly(kept);
        assertThat(gd.playerGraveyards.get(player2.getId())).contains(chosen);
    }

    @Test
    @DisplayName("An opponent's Ally does not trigger the ability")
    void opposingAllyDoesNotTrigger() {
        harness.addToBattlefield(player1, new BalaGedThief());
        harness.forceActivePlayer(player2);
        harness.castFromHand(player2, new SeaGateLoremaster(), "{4}{U}");
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertOnBattlefield(player2, "Sea Gate Loremaster");
    }

    @Test
    @DisplayName("No card is revealed when no Ally remains as the ability resolves")
    void noCardsAreRevealedWhenNoAlliesRemainAtResolution() {
        var kept = new SeaGateLoremaster();
        harness.setHand(player2, List.of(kept));
        harness.castFromHand(player1, new BalaGedThief(), "{3}{B}");
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, player2.getId());
        gd.playerBattlefields.get(player1.getId()).clear();
        harness.passBothPriorities();

        assertThat(activeChoice()).isNull();
        assertThat(gd.playerHands.get(player2.getId())).containsExactly(kept);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Allies are counted as the ability resolves, an opponent's not")
    void countsAlliesAtResolutionAndIgnoresOpposingAllies() {
        harness.addToBattlefield(player2, new SeaGateLoremaster());
        harness.setHand(player2, List.of(new SeaGateLoremaster(), new SeaGateLoremaster(), new BalaGedThief()));
        harness.castFromHand(player1, new BalaGedThief(), "{3}{B}");
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, player2.getId());
        harness.addToBattlefield(player1, new SeaGateLoremaster());
        harness.passBothPriorities();

        assertThat(activeChoice().playerId()).isEqualTo(player2.getId());
        assertThat(activeChoice().maxCount()).isEqualTo(2);
        chooseFromHand(player2, 0, 2);
        chooseRevealed(player1, 1);

        harness.assertInGraveyard(player2, "Bala Ged Thief");
        assertThat(gd.playerHands.get(player2.getId())).hasSize(2);
    }

    @Test
    @DisplayName("A noncreature Ally entering under your control triggers the ability")
    void noncreatureAllyTriggers() {
        harness.addToBattlefield(player1, new BalaGedThief());
        harness.setHand(player2, List.of(new SeaGateLoremaster(), new SeaGateLoremaster(), new BalaGedThief()));
        harness.castFromHand(player1, new FirdochCore(), "{3}");
        harness.passBothPriorities();

        assertThat(gqs.isCreature(gd, findPermanent(player1, "Firdoch Core"))).isFalse();
        assertThat(gd.interaction.activeInteraction()).isNotNull();
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();

        assertThat(activeChoice().playerId()).isEqualTo(player2.getId());
        assertThat(activeChoice().maxCount()).isEqualTo(2);
        chooseFromHand(player2, 0, 2);
        chooseRevealed(player1, 1);

        harness.assertInGraveyard(player2, "Bala Ged Thief");
        assertThat(gd.playerHands.get(player2.getId())).hasSize(2);
    }

    @Test
    @DisplayName("A noncreature Ally you control counts toward the number of cards revealed")
    void noncreatureAllyIsCounted() {
        harness.addToBattlefield(player1, new FirdochCore());
        harness.setHand(player2, List.of(new SeaGateLoremaster(), new SeaGateLoremaster(), new BalaGedThief()));
        harness.castFromHand(player1, new BalaGedThief(), "{3}{B}");
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();

        assertThat(activeChoice().playerId()).isEqualTo(player2.getId());
        assertThat(activeChoice().maxCount()).isEqualTo(2);
    }

    private PendingInteraction.MultiGraveyardChoice activeChoice() {
        return gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
    }

    private void chooseFromHand(Player chooser, int... handIndices) {
        List<Card> hand = gd.playerHands.get(chooser.getId());
        harness.handleMultipleCardsChosen(chooser,
                Arrays.stream(handIndices).mapToObj(index -> hand.get(index).getId()).toList());
    }

    private void chooseRevealed(Player chooser, int index) {
        harness.handleMultipleCardsChosen(chooser, List.of(activeChoice().cards().get(index).getId()));
    }
}
