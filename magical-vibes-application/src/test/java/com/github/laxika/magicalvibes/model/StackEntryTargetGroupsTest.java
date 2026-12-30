package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.condition.Kicked;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit tests for {@link StackEntry#targetsForGroup} and {@link StackEntry#targetsForEffect}:
 * slicing the flat target list by the card's {@code target(...)} declarations.
 */
class StackEntryTargetGroupsTest {

    private static final UUID CONTROLLER = UUID.randomUUID();

    private StackEntry spellEntry(Card card, List<UUID> targetIds) {
        return new StackEntry(StackEntryType.INSTANT_SPELL, card, CONTROLLER, "test", List.of(), 0, targetIds);
    }

    @Test
    @DisplayName("An effect bound to several groups names the legal targets of all of them, one bound to a single group none")
    void targetsOfEveryBoundGroup() {
        Card card = new Card();
        CardEffect both = BoostEffect.target(1, 1);
        CardEffect single = BoostEffect.target(-1, -1);
        card.target(1, 1).addSpellEffect(both);
        card.target(1, 1).bindEffect(both);
        card.target(1, 1).addSpellEffect(single);

        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        StackEntry entry = spellEntry(card, List.of(a, b, UUID.randomUUID()));

        assertThat(entry.targetsOfEveryBoundGroup(both)).containsExactly(a, b);
        assertThat(entry.targetsOfEveryBoundGroup(single)).isNull();

        entry.markTargetIllegal(0);
        entry.markTargetIllegal(1);
        assertThat(entry.targetsOfEveryBoundGroup(both)).isEmpty();
    }

    @Test
    @DisplayName("Two single-target groups slice into one target each")
    void twoSingleTargetGroups() {
        Card card = new Card();
        CardEffect first = BoostEffect.target(1, 1);
        CardEffect second = BoostEffect.target(-1, -1);
        card.target(1, 1).addSpellEffect(first);
        card.target(1, 1).addSpellEffect(second);

        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        StackEntry entry = spellEntry(card, List.of(a, b));

        assertThat(entry.targetsForGroup(0)).containsExactly(a);
        assertThat(entry.targetsForGroup(1)).containsExactly(b);
        assertThat(entry.targetsForEffect(first)).containsExactly(a);
        assertThat(entry.targetsForEffect(second)).containsExactly(b);
    }

    @Test
    @DisplayName("A group's declared targets keep one found illegal; its legal targets leave it out")
    void declaredTargetsKeepIllegalTarget() {
        Card card = new Card();
        card.target(1, 1).addSpellEffect(BoostEffect.target(1, 1));
        card.target(1, 1).addSpellEffect(BoostEffect.target(-1, -1));

        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        StackEntry entry = spellEntry(card, List.of(a, b));
        entry.markTargetIllegal(0);

        assertThat(entry.targetsForGroup(0)).isEmpty();
        assertThat(entry.declaredTargetsForGroup(0)).containsExactly(a);
        assertThat(entry.declaredTargetsForGroup(1)).containsExactly(b);
    }

    @Test
    @DisplayName("An activated ability's declared targets keep one found illegal at its position")
    void activatedAbilityDeclaredTargetsKeepIllegalTarget() {
        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        StackEntry entry = new StackEntry(StackEntryType.ACTIVATED_ABILITY, new Card(), CONTROLLER, "test",
                List.of(), 0, List.of(a, b));
        entry.markTargetIllegal(1);

        assertThat(entry.targetsForGroup(1)).isEmpty();
        assertThat(entry.declaredTargetsForGroup(1)).containsExactly(b);
    }

    @Test
    @DisplayName("An activated ability's targets are positional even when its card declares target groups")
    void activatedAbilityTargetsArePositional() {
        Card card = new Card();
        card.target(1, 1).addSpellEffect(BoostEffect.target(1, 1));

        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        StackEntry entry = new StackEntry(StackEntryType.ACTIVATED_ABILITY, card, CONTROLLER, "test", List.of(), 0,
                List.of(a, b));

        assertThat(entry.targetsForGroup(0)).containsExactly(a);
        assertThat(entry.targetsForGroup(1)).containsExactly(b);
    }

    @Test
    @DisplayName("Updating the current target during resolution does not shift flat target groups")
    void currentResolutionTargetDoesNotShiftFlatTargetGroups() {
        Card card = new Card();
        card.target(1, 1);
        card.target(1, 1);
        card.target(1, 1);

        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();
        UUID third = UUID.randomUUID();
        StackEntry entry = spellEntry(card, List.of(first, second, third));

        entry.setTargetId(first);

        assertThat(entry.targetsForGroup(0)).containsExactly(first);
        assertThat(entry.targetsForGroup(1)).containsExactly(second);
        assertThat(entry.targetsForGroup(2)).containsExactly(third);
    }

    @Test
    @DisplayName("A separately stored primary target keeps later flat target groups aligned")
    void separatelyStoredPrimaryTargetKeepsFlatTargetGroupsAligned() {
        Card card = new Card();
        card.target(1, 1);
        card.target(1, 1);
        card.target(1, 1);

        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();
        UUID third = UUID.randomUUID();
        StackEntry entry = StackEntry.builder(StackEntryType.INSTANT_SPELL, card, CONTROLLER, "test", List.of())
                .targetId(first).damageAssignments(java.util.Map.of()).targetIds(List.of(second, third)).build();

        assertThat(entry.targetsForGroup(0)).containsExactly(first);
        assertThat(entry.targetsForGroup(1)).containsExactly(second);
        assertThat(entry.targetsForGroup(2)).containsExactly(third);

        StackEntry copy = new StackEntry(entry);
        assertThat(copy.targetsForGroup(0)).containsExactly(first);
        assertThat(copy.targetsForGroup(1)).containsExactly(second);
        assertThat(copy.targetsForGroup(2)).containsExactly(third);

        entry.setTargetId(null);

        assertThat(entry.targetsForGroup(0)).isEmpty();
        assertThat(entry.targetsForGroup(1)).containsExactly(second);
        assertThat(entry.targetsForGroup(2)).containsExactly(third);
    }

    @Test
    void resolvingLaterGroupPreservesSeparatelyStoredPrimaryTarget() {
        Card card = new Card();
        card.target(1, 1);
        card.target(1, 1);
        UUID spell = UUID.randomUUID();
        UUID creature = UUID.randomUUID();
        StackEntry entry = StackEntry.builder(StackEntryType.INSTANT_SPELL, card, CONTROLLER, "test", List.of())
                .targetId(spell).damageAssignments(java.util.Map.of()).targetZone(Zone.STACK)
                .targetIds(List.of(creature)).build();

        entry.setTargetIdForEffectResolution(creature);

        assertThat(entry.targetsForGroup(0)).containsExactly(spell);
        assertThat(entry.targetsForGroup(1)).containsExactly(creature);
        assertThat(new StackEntry(entry).targetsForGroup(0)).containsExactly(spell);
        entry.restoreTargetIdAfterEffectResolution(spell);
        assertThat(entry.getTargetId()).isEqualTo(spell);
    }

    @Test
    @DisplayName("A separate graveyard target does not shift battlefield target groups")
    void separateGraveyardTargetDoesNotShiftFlatTargetGroups() {
        Card card = new Card();
        CardEffect effect = BoostEffect.target(1, 1);
        card.target(1, 1).addSpellEffect(effect);

        UUID graveyardTarget = UUID.randomUUID();
        UUID battlefieldTarget = UUID.randomUUID();
        StackEntry entry = StackEntry.builder(StackEntryType.SORCERY_SPELL, card, CONTROLLER, "test", List.of(effect))
                .targetId(graveyardTarget).damageAssignments(java.util.Map.of()).targetZone(Zone.GRAVEYARD)
                .targetIds(List.of(battlefieldTarget)).build();

        assertThat(entry.targetsForGroup(0)).containsExactly(battlefieldTarget);
        assertThat(entry.targetsForEffect(effect)).containsExactly(battlefieldTarget);

        entry.setTargetId(null);

        assertThat(entry.targetsForGroup(0)).containsExactly(battlefieldTarget);
        assertThat(entry.targetsForEffect(effect)).containsExactly(battlefieldTarget);
    }

    @Test
    @DisplayName("A single 'up to N' group receives every chosen target")
    void singleUpToNGroup() {
        Card card = new Card();
        CardEffect effect = BoostEffect.target(2, 2);
        card.target(1, 2).addSpellEffect(effect);

        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        StackEntry entry = spellEntry(card, List.of(a, b));

        assertThat(entry.targetsForEffect(effect)).containsExactly(a, b);
    }

    @Test
    @DisplayName("Trailing variable-count group takes the remaining targets; empty when omitted")
    void fixedGroupThenVariableGroup() {
        Card card = new Card();
        CardEffect first = BoostEffect.target(1, 1);
        CardEffect rest = BoostEffect.target(0, 0);
        card.target(1, 1).addSpellEffect(first);
        card.target(0, 2).addSpellEffect(rest);

        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        UUID c = UUID.randomUUID();

        StackEntry full = spellEntry(card, List.of(a, b, c));
        assertThat(full.targetsForEffect(first)).containsExactly(a);
        assertThat(full.targetsForEffect(rest)).containsExactly(b, c);

        StackEntry partial = spellEntry(card, List.of(a));
        assertThat(partial.targetsForEffect(first)).containsExactly(a);
        assertThat(partial.targetsForEffect(rest)).isEmpty();
    }

    @Test
    @DisplayName("An effect not bound to any group keeps the whole flat target list")
    void unboundEffectKeepsFlatList() {
        Card card = new Card();
        CardEffect unbound = BoostEffect.target(1, 1);
        card.addSpellEffect(unbound);

        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        StackEntry entry = spellEntry(card, List.of(a, b));

        assertThat(entry.targetsForEffect(unbound)).containsExactly(a, b);
    }

    @Test
    @DisplayName("Without target() declarations the flat list is positional by group (abilities)")
    void positionalFallbackWithoutDeclarations() {
        Card card = new Card();
        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        StackEntry entry = spellEntry(card, List.of(a, b));

        assertThat(entry.targetsForGroup(0)).containsExactly(a);
        assertThat(entry.targetsForGroup(1)).containsExactly(b);
        assertThat(entry.targetsForGroup(2)).isEmpty();
    }

    @Test
    @DisplayName("Bound effect on a single-target cast resolves against the lone targetId")
    void boundEffectFallsBackToSingleTargetId() {
        Card card = new Card();
        CardEffect effect = BoostEffect.target(1, 1);
        card.target(1, 1).addSpellEffect(effect);

        UUID a = UUID.randomUUID();
        StackEntry entry = new StackEntry(StackEntryType.INSTANT_SPELL, card, CONTROLLER, "test",
                List.of(), 0, a, null);

        assertThat(entry.targetsForEffect(effect)).containsExactly(a);
    }

    @Test
    @DisplayName("Aura entries keep the enchant target in targetId; the flat list starts at group 1")
    void auraEnchantTargetHeldSeparately() {
        Card card = new Card();
        card.setSubtypes(List.of(CardSubtype.AURA));
        CardEffect etbEffect = BoostEffect.target(1, 1);
        card.target(1, 1); // group 0: the enchant target
        card.target(1, 1).addTrigger(Triggers.enters(ObjectRelation.THIS), etbEffect);

        UUID enchanted = UUID.randomUUID();
        UUID etbTarget = UUID.randomUUID();
        StackEntry entry = StackEntry.builder(StackEntryType.ENCHANTMENT_SPELL, card, CONTROLLER, "test", List.of())
                .targetId(enchanted).damageAssignments(java.util.Map.of()).targetIds(List.of(etbTarget)).build();

        assertThat(entry.targetsForGroup(0)).containsExactly(enchanted);
        assertThat(entry.targetsForGroup(1)).containsExactly(etbTarget);
        assertThat(entry.targetsForEffect(etbEffect)).containsExactly(etbTarget);
    }

    @Test
    @DisplayName("Aura entry with no ETB targets: a later-group effect gets nothing, not the enchant target")
    void auraWithoutEtbTargets() {
        Card card = new Card();
        card.setSubtypes(List.of(CardSubtype.AURA));
        CardEffect etbEffect = BoostEffect.target(1, 1);
        card.target(1, 1); // group 0: the enchant target
        card.target(0, 1).addTrigger(Triggers.enters(ObjectRelation.THIS), etbEffect);

        UUID enchanted = UUID.randomUUID();
        StackEntry entry = StackEntry.builder(StackEntryType.ENCHANTMENT_SPELL, card, CONTROLLER, "test", List.of())
                .targetId(enchanted).damageAssignments(java.util.Map.of()).build();

        assertThat(entry.targetsForGroup(0)).containsExactly(enchanted);
        assertThat(entry.targetsForEffect(etbEffect)).isEmpty();
    }

    @Test
    @DisplayName("Wrapper effects register their inner effect under the same group")
    void wrapperInnerEffectSharesGroup() {
        Card card = new Card();
        CardEffect inner = BoostEffect.target(1, 0);
        CardEffect wrapper = new ConditionalEffect(new Kicked(), inner);
        card.target(1, 1);
        card.target(1, 1).addSpellEffect(wrapper);

        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        StackEntry entry = spellEntry(card, List.of(a, b));

        assertThat(entry.targetsForEffect(wrapper)).containsExactly(b);
        assertThat(entry.targetsForEffect(inner)).containsExactly(b);
    }

    @Test
    @DisplayName("Flashback aftermath slices against the back half's target groups")
    void flashbackAftermathUsesBackHalfTargetGroups() {
        Card back = new Card();
        CardEffect backEffect = BoostEffect.target(0, 0);
        back.target(1, 1);
        back.target(1, 1).addSpellEffect(backEffect);
        back.addCastingOption(new FlashbackCast("{1}"));

        Card front = new Card();
        front.target(1, 1).addSpellEffect(BoostEffect.target(2, 2));
        front.setBackFaceCard(back);

        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        StackEntry entry = new StackEntry(StackEntryType.SORCERY_SPELL, front, CONTROLLER, "back",
                List.of(backEffect), 0, List.of(a, b));
        entry.setCastWithFlashback(true);

        assertThat(entry.targetsForGroup(0)).containsExactly(a);
        assertThat(entry.targetsForGroup(1)).containsExactly(b);
        assertThat(entry.targetsForEffect(backEffect)).containsExactly(b);
    }
}
