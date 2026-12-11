package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CastCardEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.MayCastFromHandWithoutPayingManaCostEffect;
import com.github.laxika.magicalvibes.model.effect.MayPlayExiledCardWithoutPayingManaCostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.text.GameText;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class PendingMayAbilityChoiceGroupTest {

    private final UUID group = UUID.randomUUID();

    @Test
    @DisplayName("A graveyard, exiled or hand card's offer in the group is one of the group's")
    void offersOfEachZoneAreInTheGroup() {
        assertThat(ask(CastCardEffect.of(Subjects.sourceCard()).inChoiceGroup(group))
                .offersCastInChoiceGroup(group)).isTrue();
        assertThat(ask(MayPlayExiledCardWithoutPayingManaCostEffect.inChoiceGroup(group, null, null))
                .offersCastInChoiceGroup(group)).isTrue();
        assertThat(ask(new MayCastFromHandWithoutPayingManaCostEffect(false, group, null, false, null))
                .offersCastInChoiceGroup(group)).isTrue();
    }

    @Test
    @DisplayName("An offer of another group, an offer made alone and any other question are not")
    void otherQuestionsAreNotInTheGroup() {
        assertThat(ask(CastCardEffect.of(Subjects.sourceCard()).inChoiceGroup(UUID.randomUUID()))
                .offersCastInChoiceGroup(group)).isFalse();
        assertThat(ask(new MayCastFromHandWithoutPayingManaCostEffect()).offersCastInChoiceGroup(group)).isFalse();
        assertThat(ask(new DrawCardEffect(1)).offersCastInChoiceGroup(group)).isFalse();
        assertThat(ask(new MayCastFromHandWithoutPayingManaCostEffect()).offersCastInChoiceGroup(null)).isFalse();
    }

    private static PendingMayAbility ask(CardEffect effect) {
        return new PendingMayAbility(new Card(), UUID.randomUUID(), List.of(effect), GameText.plain("Cast it?"));
    }
}
