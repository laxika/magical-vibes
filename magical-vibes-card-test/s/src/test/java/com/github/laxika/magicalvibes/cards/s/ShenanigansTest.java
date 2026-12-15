package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LotusPetal;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.rules.LibraryHistory;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({Shenanigans.class, Forest.class, GrizzlyBears.class, LotusPetal.class})
class ShenanigansTest extends BaseCardTest {

    @Test
    @DisplayName("Destroys target artifact")
    void destroysTargetArtifact() {
        harness.addToBattlefield(player2, new LotusPetal());
        harness.setHand(player1, List.of(new Shenanigans()));
        harness.addMana(player1, ManaColor.RED, 2);

        harness.castSorcery(player1, 0, harness.getPermanentId(player2, "Lotus Petal"));
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Lotus Petal");
        harness.assertInGraveyard(player2, "Lotus Petal");
    }

    @Test
    @DisplayName("Cannot target a creature")
    void cannotTargetCreature() {
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new Shenanigans()));
        harness.addMana(player1, ManaColor.RED, 2);

        assertThatThrownBy(() -> harness.castSorcery(
                player1, 0, harness.getPermanentId(player2, "Grizzly Bears")))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("May dredge Shenanigans instead of drawing")
    void dredgesInsteadOfDrawing() {
        Shenanigans shenanigans = new Shenanigans();
        Card milled = new Forest();
        harness.setGraveyard(player1, List.of(shenanigans));
        harness.setLibrary(player1, List.of(milled));
        harness.setHand(player1, List.of());

        resolveDraw();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.GraveyardChoice.class);
        harness.handleGraveyardCardChosen(player1, 0);

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(shenanigans);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(milled);
        assertThat(LibraryHistory.cardsDrawn(gd.turnHistory(), player1.getId())).isZero();
    }

    @Test
    @DisplayName("Can decline dredge and draw normally")
    void declinesDredge() {
        Shenanigans shenanigans = new Shenanigans();
        Card topCard = new Forest();
        harness.setGraveyard(player1, List.of(shenanigans));
        harness.setLibrary(player1, List.of(topCard));
        harness.setHand(player1, List.of());

        resolveDraw();
        harness.handleGraveyardCardChosen(player1, -1);

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(topCard);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(shenanigans);
        assertThat(LibraryHistory.cardsDrawn(gd.turnHistory(), player1.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("Can destroy an artifact controlled by the caster")
    void destroysOwnArtifact() {
        harness.addToBattlefield(player1, new LotusPetal());
        harness.setHand(player1, List.of(new Shenanigans()));
        harness.addMana(player1, ManaColor.RED, 2);

        harness.castSorcery(player1, 0, harness.getPermanentId(player1, "Lotus Petal"));
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Lotus Petal");
        harness.assertInGraveyard(player1, "Lotus Petal");
    }

    @Test
    @DisplayName("Dredge mills only the top card and leaves the remaining library intact")
    void dredgeMillsExactlyOneCard() {
        Shenanigans shenanigans = new Shenanigans();
        Card topCard = new Forest();
        Card remainingCard = new Forest();
        harness.setGraveyard(player1, List.of(shenanigans));
        harness.setLibrary(player1, List.of(topCard, remainingCard));
        harness.setHand(player1, List.of());

        resolveDraw();
        harness.handleGraveyardCardChosen(player1, 0);

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(shenanigans);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(topCard);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(remainingCard);
        assertThat(LibraryHistory.cardsDrawn(gd.turnHistory(), player1.getId())).isZero();
    }

    private void resolveDraw() {
        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCard(gd, player1.getId()));
    }
}
