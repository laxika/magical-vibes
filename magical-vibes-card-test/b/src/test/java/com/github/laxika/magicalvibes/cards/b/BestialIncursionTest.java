package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed(BestialIncursion.class)
class BestialIncursionTest extends BaseCardTest {

    @Test
    @DisplayName("Casting from hand creates a 4/4 Beast token with trample")
    void createsTramplingBeast() {
        harness.castFromHand(player1, new BestialIncursion(), "{3}{G}");
        harness.passBothPriorities();

        List<Permanent> beasts = beastTokens();
        assertThat(beasts).hasSize(1);
        assertThat(beasts.getFirst().getCard().getPower()).isEqualTo(4);
        assertThat(beasts.getFirst().getCard().getToughness()).isEqualTo(4);
        assertThat(beasts.getFirst().getCard().getKeywords()).contains(Keyword.TRAMPLE);
        harness.assertInGraveyard(player1, "Bestial Incursion");
    }

    @Test
    @DisplayName("Flashback creates a Beast token and exiles the card")
    void flashbackCreatesBeastAndExiles() {
        harness.setGraveyard(player1, List.of(new BestialIncursion()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 5);

        harness.castFlashback(player1, 0);
        harness.passBothPriorities();

        assertThat(beastTokens()).hasSize(1);
        harness.assertNotInGraveyard(player1, "Bestial Incursion");
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(card -> card.getName().equals("Bestial Incursion"));
    }

    @Test
    @DisplayName("Flashback can't be cast without enough mana")
    void flashbackRejectsInsufficientMana() {
        harness.setGraveyard(player1, List.of(new BestialIncursion()));
        harness.addMana(player1, ManaColor.GREEN, 4);

        assertThatThrownBy(() -> harness.castFlashback(player1, 0))
                .isInstanceOf(IllegalStateException.class);

        harness.assertInGraveyard(player1, "Bestial Incursion");
        assertThat(beastTokens()).isEmpty();
    }

    private List<Permanent> beastTokens() {
        return gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> p.getCard().isToken())
                .filter(p -> p.getCard().getName().equals("Beast"))
                .toList();
    }
}
