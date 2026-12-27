package com.github.laxika.magicalvibes.model.replacement;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class DamageEventTest {

    private final UUID playerId = UUID.randomUUID();
    private final UUID destinationId = UUID.randomUUID();

    @Test
    @DisplayName("Redirected damage that is divided over several sources is taken off each and gathered by source")
    void redirectionIsDividedBySource() {
        DamageEvent event = combat(portion(2, false), portion(3, false));

        DamageEvent dividing = event.withRedirectionToDivide(3, destinationId);
        assertThat(dividing.undivided().isRedirected()).isTrue();
        DamageEvent second = dividing.withTakenFromNext(1);
        assertThat(second.undivided().amount()).isEqualTo(2);
        DamageEvent taken = second.takenDamage(2);
        DamageEvent left = second.withTakenFromNext(2);

        assertThat(left.undivided()).isNull();
        assertThat(left.portions()).extracting(DamagePortion::amount).containsExactly(1, 1);
        assertThat(taken.undivided()).isNull();
        assertThat(taken.portions()).extracting(DamagePortion::amount).containsExactly(1, 2);
        assertThat(taken.portions()).extracting(DamagePortion::sourceId)
                .containsExactlyElementsOf(event.portions().stream().map(DamagePortion::sourceId).toList());
    }

    @Test
    @DisplayName("Damage that can't be prevented is divided by a redirection, not by a prevention")
    void unpreventableDamageIsDividedOnlyByARedirection() {
        DamageEvent event = combat(portion(2, true), portion(3, false), portion(1, false));

        assertThat(event.withRedirectionToDivide(2, destinationId).undivided().nextPortion()).isZero();
        assertThat(event.withPrevented(2).undivided().nextPortion()).isEqualTo(1);
        assertThat(event.withPrevented(2).undivided().isRedirected()).isFalse();
    }

    @Test
    @DisplayName("A source whose damage is all gone doesn't count as one of several")
    void sourcesWithoutDamageDontCount() {
        assertThat(combat(portion(2, false), portion(0, false)).hasSeveralSources(true)).isFalse();
        assertThat(combat(portion(2, false), portion(1, true)).hasSeveralSources(false)).isFalse();
        assertThat(combat(portion(2, false), portion(1, true)).hasSeveralSources(true)).isTrue();
    }

    private DamageEvent combat(DamagePortion... portions) {
        return DamageEvent.combat(playerId, null, false, false, List.of(portions));
    }

    private static DamagePortion portion(int amount, boolean unpreventable) {
        StackEntry entry = StackEntry.carrier(StackEntryType.TRIGGERED_ABILITY, new Card(), UUID.randomUUID(), "Combat",
                List.of(), null, UUID.randomUUID());
        return DamagePortion.combat(entry, amount, true, unpreventable);
    }
}
