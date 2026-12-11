package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.FreeCastKickerOffer;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.SplitCardCast;
import com.github.laxika.magicalvibes.model.Zone;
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
    @DisplayName("A split cast for {N} doesn't pay the half's mana cost and keeps {N} through its other options")
    void splitCastKeepsItsBase() {
        SplitCardCast cast = new SplitCardCast(UUID.randomUUID(), new Card(), Zone.GRAVEYARD, 0, UUID.randomUUID(),
                false, Integer.MAX_VALUE, null, null)
                .payingRatherThanManaCost(2)
                .withCopies(1)
                .limitedToModes(List.of(0));

        assertThat(cast.baseGenericCost()).isEqualTo(2);
        assertThat(cast.payManaCost()).isFalse();
        assertThatThrownBy(() -> cast.payingRatherThanManaCost(-1)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("The paused exile, split and graveyard casts ask for the {N} they were cast for")
    void pausedCastsReadTheirBase() {
        SplitCardCast split = new SplitCardCast(UUID.randomUUID(), new Card(), Zone.HAND, 0, UUID.randomUUID(),
                false, Integer.MAX_VALUE, null, null).payingRatherThanManaCost(2);
        CastCardEffect graveyardCast = CastCardEffect.of(Subjects.cardsInYourGraveyard(null))
                .byPayingRatherThanManaCost(4);
        PendingMayAbility ability =
                new PendingMayAbility(new Card(), UUID.randomUUID(),
                        List.of(graveyardCast), GameText.plain("Cast it?"));

        assertThat(new PayFreeCastCostIncreaseEffect.ExileCast(new FreeCastKickerOffer(false, false, false, true, 0, 3))
                .baseGenericCost()).isEqualTo(3);
        assertThat(new PayFreeCastCostIncreaseEffect.SplitCast(new SplitCardCast.Targeting(split, new Card(),
                null, List.of(), 0, 0, List.of())).baseGenericCost()).isEqualTo(2);
        assertThat(new PayFreeCastCostIncreaseEffect.GraveyardCardCast(ability, graveyardCast, null, null)
                .baseGenericCost()).isEqualTo(4);
        assertThat(new PayFreeCastCostIncreaseEffect.HandOfferCast(ability, 1).baseGenericCost()).isEqualTo(1);
        assertThat(new PayFreeCastCostIncreaseEffect.ExileCast(new FreeCastKickerOffer(false, false, false, true, 0))
                .baseGenericCost()).isZero();
    }
}
