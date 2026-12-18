package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.FreeCastKickerOffer;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.text.GameText;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * The offers and paused casts of a resolution cast "by paying {N} rather than paying its mana cost" carry that {N}
 * through their other options, and the payment question reads it from the paused cast.
 */
class GenericBaseCostOfferTest {

    @Test
    @DisplayName("A hand offer keeps its {N} through its other options")
    void handOfferKeepsItsBase() {
        MayCastFromHandWithoutPayingManaCostEffect offer = new MayCastFromHandWithoutPayingManaCostEffect()
                .payingRatherThanManaCost(2)
                .withCastableSplitModes(List.of(1))
                .asAdventure()
                .thenOffering(null);

        assertThat(offer.baseGenericCost()).isEqualTo(2);
        assertThat(new MayCastFromHandWithoutPayingManaCostEffect().baseGenericCost()).isZero();
        assertThatThrownBy(() -> new MayCastFromHandWithoutPayingManaCostEffect().payingRatherThanManaCost(-1))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("An exile offer keeps its {N} and its choice group")
    void exileOfferKeepsItsBase() {
        UUID group = UUID.randomUUID();
        MayPlayExiledCardWithoutPayingManaCostEffect offer = MayPlayExiledCardWithoutPayingManaCostEffect
                .inChoiceGroup(group, null, null)
                .payingRatherThanManaCost(3);

        assertThat(offer.baseGenericCost()).isEqualTo(3);
        assertThat(offer.choiceGroupId()).isEqualTo(group);
        assertThat(new MayPlayExiledCardWithoutPayingManaCostEffect().baseGenericCost()).isZero();
    }

    @Test
    @DisplayName("The paused exile, graveyard and hand offer casts ask for the {N} they were cast for")
    void pausedCastsReadTheirBase() {
        CastCardEffect graveyardCast = CastCardEffect.of(Subjects.cardsInYourGraveyard(null))
                .byPayingRatherThanManaCost(4);
        PendingMayAbility ability =
                new PendingMayAbility(new Card(), UUID.randomUUID(),
                        List.of(graveyardCast), GameText.plain("Cast it?"));

        assertThat(new PayFreeCastCostIncreaseEffect.ExileCast(new FreeCastKickerOffer(false, false, false, true, 0, 3))
                .baseGenericCost()).isEqualTo(3);
        assertThat(new PayFreeCastCostIncreaseEffect.GraveyardCardCast(ability, graveyardCast, null, null)
                .baseGenericCost()).isEqualTo(4);
        assertThat(new PayFreeCastCostIncreaseEffect.HandOfferCast(ability, 1).baseGenericCost()).isEqualTo(1);
        assertThat(new PayFreeCastCostIncreaseEffect.ExileCast(new FreeCastKickerOffer(false, false, false, true, 0))
                .baseGenericCost()).isZero();
    }
}
