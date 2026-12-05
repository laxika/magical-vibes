package com.github.laxika.magicalvibes.service;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.AnyOfCost;
import com.github.laxika.magicalvibes.model.effect.PayLifeCost;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.networking.model.CardView;
import com.github.laxika.magicalvibes.networking.service.CardViewFactory;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("The view of a card offers the client its life-or-mana additional cost")
class LifeOrManaCostCardViewTest {

    private static Card instant() {
        Card card = new Card();
        card.setName("Redirect");
        card.setType(CardType.INSTANT);
        return card;
    }

    @Test
    @DisplayName("A \"pay N life or pay {M}\" additional cost shows its life and its mana")
    void showsLifeOrManaCost() {
        Card card = instant();
        card.addCastingCost(AnyOfCost.lifeOrMana(5, "{2}"));

        CardView view = new CardViewFactory().create(card);

        assertThat(view.additionalCostLifePayment()).isEqualTo(5);
        assertThat(view.additionalCostManaCost()).isEqualTo("{2}");
    }

    @Test
    @DisplayName("An any-of cost of life or a sacrifice is not offered as a life-or-mana choice")
    void lifeOrSacrificeIsNotOffered() {
        Card card = instant();
        card.addCastingCost(AnyOfCost.of(new PayLifeCost(5), SacrificePermanentCost.creature()));

        CardView view = new CardViewFactory().create(card);

        assertThat(view.additionalCostLifePayment()).isZero();
        assertThat(view.additionalCostManaCost()).isNull();
    }
}
