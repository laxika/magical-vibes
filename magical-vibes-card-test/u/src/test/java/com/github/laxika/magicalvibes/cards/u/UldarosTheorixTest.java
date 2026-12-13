package com.github.laxika.magicalvibes.cards.u;

import com.github.laxika.magicalvibes.cards.d.Divination;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.o.Ornithopter;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({UldarosTheorix.class, Divination.class, Forest.class, GrizzlyBears.class, HillGiant.class,
        Ornithopter.class})
class UldarosTheorixTest extends BaseCardTest {

    private void castUldaros() {
        harness.setHand(player1, List.of(new UldarosTheorix()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
    }

    private PendingInteraction.MultiPermanentChoice targetPrompt() {
        return gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
    }

    private void chooseTarget(UUID cardId) {
        harness.handleMultiplePermanentsChosen(player1, List.of(cardId));
    }

    @Test
    @DisplayName("Exiles one targeted card of each type and casts chosen copies for free, permanents as tokens")
    void exilesTargetsAndCastsChosenCopies() {
        GrizzlyBears bears = new GrizzlyBears();
        Divination divination = new Divination();
        harness.setGraveyard(player1, List.of(bears, divination));
        harness.setLibrary(player1, List.of(new Forest(), new Forest(), new Forest()));

        castUldaros();
        chooseTarget(bears.getId());
        chooseTarget(divination.getId());
        harness.passBothPriorities();

        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(bears, divination);
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();

        PendingInteraction.ImprovisationCapstoneCastChoice copies =
                gd.interaction.activeInteraction(PendingInteraction.ImprovisationCapstoneCastChoice.class);
        assertThat(copies.validCardIds()).hasSize(2);
        int handBefore = gd.playerHands.get(player1.getId()).size();
        harness.handleMultipleCardsChosen(player1, copies.validCardIds());
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(handBefore + 2);
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(p -> p.getCard().getName().equals("Grizzly Bears") && p.getCard().isToken());
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(bears, divination);
    }

    @Test
    @DisplayName("The copies cast must have total mana value 6 or less")
    void rejectsCopiesOverTotalManaValueSix() {
        HillGiant giant = new HillGiant();
        Divination divination = new Divination();
        harness.setGraveyard(player1, List.of(giant, divination));

        castUldaros();
        chooseTarget(giant.getId());
        chooseTarget(divination.getId());
        harness.passBothPriorities();

        PendingInteraction.ImprovisationCapstoneCastChoice copies =
                gd.interaction.activeInteraction(PendingInteraction.ImprovisationCapstoneCastChoice.class);
        assertThatThrownBy(() -> harness.handleMultipleCardsChosen(player1, copies.validCardIds()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("A card chosen for one of its types can't be chosen again for another")
    void multiTypedCardFillsOnlyOneSlot() {
        Ornithopter ornithopter = new Ornithopter();
        GrizzlyBears bears = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(ornithopter, bears));

        castUldaros();
        assertThat(targetPrompt().validCardIds()).containsExactly(ornithopter.getId());
        chooseTarget(ornithopter.getId());

        assertThat(targetPrompt().validCardIds()).containsExactly(bears.getId());
    }

    @Test
    @DisplayName("Land cards can't be targeted")
    void landCardsAreNotTargets() {
        Forest forest = new Forest();
        Card bears = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(forest, bears));

        castUldaros();

        assertThat(targetPrompt().validCardIds()).containsExactly(bears.getId());
    }
}
