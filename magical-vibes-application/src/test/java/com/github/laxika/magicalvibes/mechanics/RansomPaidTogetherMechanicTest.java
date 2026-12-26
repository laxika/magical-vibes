package com.github.laxika.magicalvibes.mechanics;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LibraryOfLeng;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost;
import com.github.laxika.magicalvibes.model.effect.LoseLifeEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * An "unless" payment that every player chooses first and that is made after the last answer (CR 101.4), for a payment
 * no printed card asks for that way.
 */
class RansomPaidTogetherMechanicTest extends BaseCardTest {

    @Test
    @DisplayName("Two cards to discard are named one after the other, stay in hand meanwhile, and are discarded as a cost")
    void twoCardsAreNamedAndThenDiscarded() {
        Card kept = new GrizzlyBears();
        Card first = new Shock();
        Card second = new Mountain();
        harness.setHand(player2, List.of(first, kept, second));
        harness.addToBattlefield(player2, new LibraryOfLeng());
        harness.setHand(player1, List.of(loseThreeUnlessTwoAreDiscarded()));

        harness.castSorcery(player1, 0);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, true);
        harness.handleCardChosen(player2, 0);

        PendingInteraction.DiscardChoice next = gd.interaction.activeInteraction(PendingInteraction.DiscardChoice.class);
        assertThat(next.validIndices()).containsExactly(1, 2);
        assertThat(gd.playerHands.get(player2.getId())).containsExactly(first, kept, second);

        harness.handleCardChosen(player2, 2);

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.playerHands.get(player2.getId())).containsExactly(kept);
        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactlyInAnyOrder(first, second);
        harness.assertLife(player2, 20);
    }

    private static Card loseThreeUnlessTwoAreDiscarded() {
        Card spell = new Card();
        spell.setName("Test Penalty");
        spell.setType(CardType.SORCERY);
        spell.setManaCost("{0}");
        spell.addSpellEffect(UnlessPaysEffect.eachUnless(Subjects.eachOpponent(),
                new DiscardCardTypeCost(null, null, 2), players -> new LoseLifeEffect(3, players)).payingTogether());
        return spell;
    }
}
