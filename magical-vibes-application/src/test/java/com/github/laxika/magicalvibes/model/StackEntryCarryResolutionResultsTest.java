package com.github.laxika.magicalvibes.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Unit tests for {@link StackEntry#carryResolutionResultsFrom}. */
class StackEntryCarryResolutionResultsTest {

    private static final UUID CONTROLLER = UUID.randomUUID();

    private final StackEntry resolving = new StackEntry(StackEntryType.SORCERY_SPELL, new Card(), CONTROLLER, "spell",
            List.of());
    /** The entry the results are carried to (its type doesn't matter to the carry). */
    private final StackEntry reflexive = new StackEntry(StackEntryType.INSTANT_SPELL, new Card(), CONTROLLER,
            "reflexive", List.of());

    @Test
    @DisplayName("A reflexive ability reads the permanents its maker's resolution returned to the battlefield")
    void carriesReturnedPermanents() {
        UUID returned = UUID.randomUUID();
        resolving.rememberReturnedPermanent(returned);

        reflexive.carryResolutionResultsFrom(resolving);

        assertThat(reflexive.getReturnedPermanentIds()).containsExactly(returned);
    }

    @Test
    @DisplayName("A permanent returned after the reflexive ability was made is not added to it")
    void laterReturnStaysOnTheMaker() {
        reflexive.carryResolutionResultsFrom(resolving);
        resolving.rememberReturnedPermanent(UUID.randomUUID());

        assertThat(reflexive.getReturnedPermanentIds()).isEmpty();
    }

    @Test
    @DisplayName("A card waiting for a choice about its entry joins the return step once, as it enters, copies included")
    void awaitedReturnJoinsTheStepAsItEnters() {
        UUID cardId = UUID.randomUUID();
        UUID permanentId = UUID.randomUUID();
        resolving.awaitReturnedEntry(cardId, CONTROLLER);
        StackEntry copy = new StackEntry(resolving);

        resolving.completeAwaitedReturn(UUID.randomUUID(), UUID.randomUUID());
        assertThat(resolving.getReturnedPermanentIds()).isEmpty();
        resolving.completeAwaitedReturn(cardId, permanentId);
        resolving.completeAwaitedReturn(cardId, UUID.randomUUID());

        assertThat(resolving.getReturnedPermanentIds()).containsExactly(permanentId);
        assertThat(copy.getReturnedPermanentIds()).isEmpty();
        copy.completeAwaitedReturn(cardId, permanentId);
        assertThat(copy.getReturnedPermanentIds()).containsExactly(permanentId);
    }
}
