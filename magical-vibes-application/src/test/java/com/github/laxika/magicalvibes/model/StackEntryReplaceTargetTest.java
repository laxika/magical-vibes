package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Changing one of a stack entry's targets")
class StackEntryReplaceTargetTest {

    private final UUID a = UUID.randomUUID();
    private final UUID b = UUID.randomUUID();
    private final UUID c = UUID.randomUUID();

    private static Card card() {
        Card card = new Card();
        card.setName("Spell");
        card.setType(CardType.SORCERY);
        return card;
    }

    private StackEntry divided(int first, int second) {
        Map<UUID, Integer> division = new LinkedHashMap<>();
        division.put(a, first);
        division.put(b, second);
        return new StackEntry(StackEntryType.SORCERY_SPELL, card(), UUID.randomUUID(), "Spell", List.of(), 0,
                null, division);
    }

    private static void replace(StackEntry entry, int position, UUID target) {
        entry.replaceTargetAt(entry.targetSlots().get(position), target);
    }

    @Test
    @DisplayName("Swapping two targets of a division keeps each part with its position")
    void swapKeepsShares() {
        StackEntry entry = divided(2, 1);

        replace(entry, 0, b);
        assertThat(entry.getDamageAssignments()).isEqualTo(Map.of(b, 3));
        replace(entry, 1, a);

        assertThat(entry.getTargetIds()).containsExactly(b, a);
        assertThat(entry.getDamageAssignments()).isEqualTo(Map.of(b, 2, a, 1));
    }

    @Test
    @DisplayName("A simulation's copy made halfway through a swap keeps the division by position")
    void copyKeepsSharesHalfwayThroughASwap() {
        StackEntry entry = divided(2, 1);
        replace(entry, 0, b);
        StackEntry copy = new StackEntry(entry);

        replace(copy, 1, a);
        assertThat(copy.getDamageAssignments()).isEqualTo(Map.of(b, 2, a, 1));
        assertThat(entry.getDamageAssignments()).isEqualTo(Map.of(b, 3));

        replace(entry, 1, c);
        assertThat(entry.getDamageAssignments()).isEqualTo(Map.of(b, 2, c, 1));
    }

    @Test
    @DisplayName("A first target mirrored in the flat list has one slot and changes in both places")
    void mirroredPrimaryChangesInBothPlaces() {
        StackEntry entry = StackEntry.builder(StackEntryType.SORCERY_SPELL, card(), UUID.randomUUID(), "Spell",
                List.of())
                .targetId(a).targetIds(List.of(a, b)).build();
        entry.setPrimaryTargetStoredSeparately(false);

        assertThat(entry.targetSlots()).hasSize(2);
        replace(entry, 0, c);

        assertThat(entry.getTargetId()).isEqualTo(c);
        assertThat(entry.getTargetIds()).containsExactly(c, b);
    }

    @Test
    @DisplayName("Changing a graveyard card changes it in the effect's own part of the cards")
    void graveyardCardChangesInItsEffectsPart() {
        CardEffect first = new DrawCardEffect(1);
        CardEffect second = new GainLifeEffect(1);
        StackEntry entry = StackEntry.builder(StackEntryType.SORCERY_SPELL, card(), UUID.randomUUID(), "Spell",
                List.of(first, second))
                .targetCardIds(List.of(a, b)).build();
        Map<CardEffect, List<UUID>> byEffect = new IdentityHashMap<>();
        byEffect.put(first, List.of(a));
        byEffect.put(second, List.of(b));
        entry.setTargetCardIdsByEffect(byEffect);

        replace(entry, 1, c);

        assertThat(entry.getTargetCardIds()).containsExactly(a, c);
        assertThat(entry.getTargetCardIdsForEffect(first)).containsExactly(a);
        assertThat(entry.getTargetCardIdsForEffect(second)).containsExactly(c);
    }

    @Test
    @DisplayName("A graveyard card kept among the flat targets and the target cards changes in both")
    void graveyardCardAmongFlatTargetsChangesInBoth() {
        StackEntry entry = StackEntry.builder(StackEntryType.SORCERY_SPELL, card(), UUID.randomUUID(), "Spell",
                List.of())
                .targetZone(Zone.GRAVEYARD).targetCardIds(List.of(a, b)).targetIds(List.of(a, b)).build();

        assertThat(entry.targetSlots()).hasSize(2);
        replace(entry, 0, b);
        replace(entry, 1, a);

        assertThat(entry.getTargetIds()).containsExactly(b, a);
        assertThat(entry.getTargetCardIds()).containsExactly(b, a);
    }

    @Test
    @DisplayName("Targets chosen for each player are tied to their controllers, and a new target takes over the tie")
    void newTargetStaysTiedToThePlayer() {
        Card card = card();
        card.setMultiTargetConstraint(MultiTargetConstraint.AT_MOST_ONE_PER_CONTROLLER);
        UUID firstPlayer = UUID.randomUUID();
        UUID secondPlayer = UUID.randomUUID();
        StackEntry entry = new StackEntry(StackEntryType.SORCERY_SPELL, card, firstPlayer, "Spell", List.of(), 0,
                List.of(a, b));

        entry.tieTargetsToPlayers(id -> id.equals(a) ? firstPlayer : secondPlayer);
        replace(entry, 1, c);

        assertThat(entry.getTargetControllersAtCast()).isEqualTo(Map.of(a, firstPlayer, c, secondPlayer));
    }

    @Test
    @DisplayName("Targets controlled by different players aren't tied to those players")
    void differentControllersTieNothing() {
        Card card = card();
        card.setMultiTargetConstraint(MultiTargetConstraint.DIFFERENT_CONTROLLERS);
        StackEntry entry = new StackEntry(StackEntryType.SORCERY_SPELL, card, UUID.randomUUID(), "Spell", List.of(), 0,
                List.of(a, b));

        entry.tieTargetsToPlayers(id -> UUID.randomUUID());

        assertThat(entry.getTargetControllersAtCast()).isEmpty();
    }
}
