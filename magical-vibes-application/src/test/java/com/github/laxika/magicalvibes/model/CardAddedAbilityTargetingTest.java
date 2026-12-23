package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.condition.Kicked;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Adding another card's triggered ability with its targets")
class CardAddedAbilityTargetingTest {

    private final CardEffect damage = new ConditionalEffect(new Kicked(), DealDamageEffect.toTargetCreature(1));

    private Card source() {
        Card source = new Card();
        source.target(TargetFilters.creatureAnOpponentControls(), 0, 1)
                .addTrigger(Triggers.enters(ObjectRelation.THIS), damage);
        return source;
    }

    @Test
    @DisplayName("The same ability added twice has one target group for each of the two, down to the wrapped effects")
    void sameAbilityTwiceHasItsOwnTargets() {
        Card source = source();
        TriggeredAbility ability = source.getTriggeredAbilities().getFirst();
        Card copy = new Card();

        copy.addTriggeredAbilityWithTargetingFrom(source, ability);
        copy.addTriggeredAbilityWithTargetingFrom(source, ability);

        assertThat(copy.getTargetGroups()).hasSize(2);
        List<CardEffect> effects = copy.getTriggeredAbilities().stream()
                .map(added -> added.effects().getFirst().effect()).toList();
        assertThat(effects).hasSize(2).allMatch(damage::equals);
        for (int i = 0; i < 2; i++) {
            CardEffect wrapped = ((ConditionalEffect) effects.get(i)).wrapped();
            assertThat(copy.isEffectBoundToTargetGroup(effects.get(i), i)).isTrue();
            assertThat(copy.isEffectBoundToTargetGroup(effects.get(i), 1 - i)).isFalse();
            assertThat(copy.isEffectBoundToTargetGroup(wrapped, i)).isTrue();
            assertThat(copy.isEffectBoundToTargetGroup(wrapped, 1 - i)).isFalse();
        }
    }
}
