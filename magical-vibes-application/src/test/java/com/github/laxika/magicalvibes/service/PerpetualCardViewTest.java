package com.github.laxika.magicalvibes.service;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardPowerToughnessModifier;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.effect.KickerEffect;
import com.github.laxika.magicalvibes.model.effect.RepeatableAdditionalManaCost;
import com.github.laxika.magicalvibes.networking.model.CardView;
import com.github.laxika.magicalvibes.networking.model.RepeatableCostOptionView;
import com.github.laxika.magicalvibes.networking.service.CardViewFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("The view of a card outside the battlefield shows its perpetual changes")
class PerpetualCardViewTest {

    private GameData gameData;
    private Card card;
    private CardView printed;

    @BeforeEach
    void setUp() {
        gameData = new GameData(UUID.randomUUID(), "perpetual-view", UUID.randomUUID(), "Owner");
        card = new Card();
        card.setName("Bear");
        card.setType(CardType.CREATURE);
        card.setPower(2);
        card.setToughness(2);
        card.setKeywords(Set.of(Keyword.TRAMPLE));
        printed = new CardViewFactory().create(card);
    }

    @Test
    @DisplayName("A card with no perpetual change keeps its printed view")
    void unchangedCardKeepsItsView() {
        assertThat(GameViewProjectionFactory.withPerpetualCharacteristics(gameData, card, printed)).isSameAs(printed);
    }

    @Test
    @DisplayName("A perpetual P/T modifier is added to the printed power and toughness")
    void showsPerpetualPowerToughnessModifier() {
        gameData.perpetualCardPowerToughnessModifiers.put(card.getId(), new CardPowerToughnessModifier(2, 1));

        CardView view = GameViewProjectionFactory.withPerpetualCharacteristics(gameData, card, printed);

        assertThat(view.power()).isEqualTo(4);
        assertThat(view.toughness()).isEqualTo(3);
    }

    @Test
    @DisplayName("A perpetual modifier is added to the base power and toughness the card perpetually has")
    void showsModifierOnPerpetualBasePowerToughness() {
        gameData.perpetualCardBasePowerToughness.put(card.getId(),
                new GameData.PerpetualBasePowerToughness(4, 4, gameData.nextTimestamp()));
        gameData.perpetualCardPowerToughnessModifiers.put(card.getId(), new CardPowerToughnessModifier(1, 0));

        CardView view = GameViewProjectionFactory.withPerpetualCharacteristics(gameData, card, printed);

        assertThat(view.power()).isEqualTo(5);
        assertThat(view.toughness()).isEqualTo(4);
    }

    @Test
    @DisplayName("Perpetually gained keywords are shown and perpetually lost ones are not")
    void showsPerpetualKeywords() {
        gameData.grantPerpetualKeywords(card.getId(), List.of(Keyword.HASTE, Keyword.VIGILANCE));
        gameData.perpetualCardRemovedKeywords.put(card.getId(), Set.of(Keyword.TRAMPLE, Keyword.VIGILANCE));

        CardView view = GameViewProjectionFactory.withPerpetualCharacteristics(gameData, card, printed);

        assertThat(view.keywords()).containsExactly(Keyword.HASTE);
        assertThat(view.power()).isEqualTo(2);
    }

    @Test
    @DisplayName("A further perpetually granted offspring is offered as a payment of a repeatable cost")
    void showsFurtherPerpetualOffspringAsRepeatableCost() {
        gameData.grantPerpetualAbility(card.getId(), StaticAbility.of(new KickerEffect("{1}", false)));
        gameData.grantPerpetualAbility(card.getId(),
                StaticAbility.of(RepeatableAdditionalManaCost.singlePayment(List.of("{1}"))));
        gameData.grantPerpetualAbility(card.getId(),
                StaticAbility.of(RepeatableAdditionalManaCost.singlePayment(List.of("{1}"))));

        CardView view = GameViewProjectionFactory.withPerpetualCharacteristics(gameData, card, printed);

        assertThat(printed.repeatableCostOptions()).isEmpty();
        assertThat(view.kickerCost()).isEqualTo("{1}");
        assertThat(view.repeatableCostOptions()).containsExactly(new RepeatableCostOptionView("{1}", 2, false));
    }

    @Test
    @DisplayName("A perpetually granted offspring is offered as the card's kicker, as a printed one is")
    void showsPerpetualOffspringAsKicker() {
        gameData.grantPerpetualAbility(card.getId(), StaticAbility.of(new KickerEffect("{1}", false)));

        CardView view = GameViewProjectionFactory.withPerpetualCharacteristics(gameData, card, printed);

        assertThat(printed.kickerCost()).isNull();
        assertThat(view.kickerCost()).isEqualTo("{1}");
    }
}
