package com.github.laxika.magicalvibes.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Unit tests for {@link StackEntry#copyForNewStackObject}, against a plain copy of the same object. */
class StackEntryCopyForNewStackObjectTest {

    private final StackEntry ability = new StackEntry(StackEntryType.ACTIVATED_ABILITY, new Card(), UUID.randomUUID(),
            "ability", List.of());

    @Test
    @DisplayName("Another stack object has an identity of its own, a plain copy keeps the original's")
    void newObjectHasItsOwnIdentity() {
        assertThat(ability.copyForNewStackObject().getTargetableId()).isNotEqualTo(ability.getTargetableId());
        assertThat(new StackEntry(ability).getTargetableId()).isEqualTo(ability.getTargetableId());
    }

    @Test
    @DisplayName("Another stack object reads the tokens a delayed ability was made about, as the original does")
    void newObjectKeepsWhatTheAbilityIsAbout() {
        UUID token = UUID.randomUUID();
        ability.getCreatedPermanentIds().add(token);

        assertThat(ability.copyForNewStackObject().getCreatedPermanentIds()).containsExactly(token);
    }

    @Test
    @DisplayName("An ability that has begun to resolve can't be made into another stack object")
    void resolvingAbilityIsNoTemplate() {
        ability.setResolvingEffectIndex(0);

        assertThatThrownBy(ability::copyForNewStackObject).isInstanceOf(IllegalStateException.class);
    }
}
