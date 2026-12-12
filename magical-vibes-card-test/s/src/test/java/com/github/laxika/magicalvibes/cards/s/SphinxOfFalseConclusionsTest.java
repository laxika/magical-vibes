package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({SphinxOfFalseConclusions.class, Forest.class, GrizzlyBears.class})
class SphinxOfFalseConclusionsTest extends BaseCardTest {

    @Test
    @DisplayName("Attacking draws a card, then discards a card")
    void attackingLoots() {
        addCreatureReady(player1, new SphinxOfFalseConclusions());
        Card cardToDiscard = new GrizzlyBears();
        Card cardToDraw = new Forest();
        harness.setHand(player1, List.of(cardToDiscard));
        harness.setLibrary(player1, List.of(cardToDraw));

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
        harness.handleCardChosen(player1, 0);

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(cardToDraw);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(cardToDiscard);
    }

    @Test
    @DisplayName("Dying as a nontoken creature creates a token copy of it")
    void diesCreatesTokenCopy() {
        Permanent sphinx = addCreatureReady(player1, new SphinxOfFalseConclusions());

        killSphinx(sphinx);

        List<Permanent> copies = findPermanents(player1, "Sphinx of False Conclusions");
        assertThat(copies).hasSize(1).doesNotContain(sphinx);
        assertThat(copies.getFirst().getCard().isToken()).isTrue();
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(sphinx.getCard());
    }

    @Test
    @DisplayName("The token copy dying does not create another copy")
    void tokenCopyDyingCreatesNothing() {
        Permanent sphinx = addCreatureReady(player1, new SphinxOfFalseConclusions());
        killSphinx(sphinx);
        Permanent token = findPermanent(player1, "Sphinx of False Conclusions");

        killSphinx(token);

        assertThat(findPermanents(player1, "Sphinx of False Conclusions")).isEmpty();
        assertThat(gd.stack).isEmpty();
    }

    private void killSphinx(Permanent sphinx) {
        harness.inMutationScope(() -> harness.getPermanentRemovalService()
                .removePermanentToGraveyard(gd, sphinx));
        harness.passBothPriorities();
    }
}
