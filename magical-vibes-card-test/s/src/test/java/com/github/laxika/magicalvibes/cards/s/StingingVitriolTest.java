package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.e.EnhancedAwareness;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.f.FrontierMastodon;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({StingingVitriol.class, EnhancedAwareness.class, Forest.class, FrontierMastodon.class})
class StingingVitriolTest extends BaseCardTest {

    @Test
    @DisplayName("Deals 2 damage to the opponent and discards the nonland card the caster chooses")
    void dealsDamageAndDiscardsChosenNonlandCard() {
        harness.setHand(player2, List.of(new EnhancedAwareness(), new Forest(), new FrontierMastodon()));
        castVitriol();

        harness.assertLife(player2, 18);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.RevealedHandChoice.class).validIndices())
                .containsExactly(0, 2);
        harness.handleCardChosen(player1, 2);

        harness.assertInGraveyard(player2, "Frontier Mastodon");
        harness.assertInHand(player2, "Enhanced Awareness");
        harness.assertInHand(player2, "Forest");
        harness.assertLife(player1, 20);
    }

    @Test
    @DisplayName("Cannot choose a land card from the revealed hand")
    void cannotChooseLand() {
        harness.setHand(player2, List.of(new Forest(), new FrontierMastodon()));
        castVitriol();

        assertThatThrownBy(() -> harness.handleCardChosen(player1, 0))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Still deals damage when the opponent's hand holds only lands")
    void landOnlyHandStillTakesDamage() {
        harness.setHand(player2, List.of(new Forest()));
        castVitriol();

        harness.assertLife(player2, 18);
        harness.assertInHand(player2, "Forest");
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        harness.assertInGraveyard(player1, "Stinging Vitriol");
    }

    @Test
    @DisplayName("Can't target yourself")
    void targetsOnlyOpponents() {
        harness.setHand(player1, List.of(new StingingVitriol()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.RED, 1);

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, player1.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    private void castVitriol() {
        harness.setHand(player1, List.of(new StingingVitriol()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castAndResolveSorcery(player1, 0, player2.getId());
    }
}
