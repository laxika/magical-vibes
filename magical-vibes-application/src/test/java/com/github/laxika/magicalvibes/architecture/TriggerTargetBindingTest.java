package com.github.laxika.magicalvibes.architecture;

import com.github.laxika.magicalvibes.cards.CardPrinting;
import com.github.laxika.magicalvibes.cards.CardScanner;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.EffectRegistration;
import com.github.laxika.magicalvibes.model.TargetGroup;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.testutil.GameTestHarness;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * A triggered ability's targets are those of the target groups its own effects are bound to
 * ({@code target(filter).addTrigger(...)}). With none bound they are what its effects say, whatever the card declares
 * beside them, so a target declared but not bound would leave the ability with more targets than its text allows.
 */
class TriggerTargetBindingTest {

    /**
     * The cards with an ability bound to no target group whose effect is of the same kind as one that is bound to one,
     * and why it isn't bound.
     */
    private static final Map<String, String> OWN_TARGET = Map.of(
            "ArcboundFiend", "modular's effect says \"target artifact creature\"",
            "BrightPalmSoulAwakener", "the attack ability's effect says \"target creature\"; backup's group is backup's",
            "OathOfKaya", "\"that player\", the attacking one, is no target",
            "ResoundingSilence", "its targets are announced with the cycling ability");

    private static final Set<Card> CARDS = new HashSet<>();

    @BeforeAll
    static void constructEveryCard() {
        // Loads the cards' types: which of them are Auras.
        new GameTestHarness();
        Set<Class<?>> seen = new HashSet<>();
        CardScanner.scan().values().stream().flatMap(Collection::stream)
                .filter(printing -> seen.add(printing.factory().get().getClass()))
                .map(CardPrinting::factory).forEach(factory -> addFaces(factory.get()));
    }

    private static void addFaces(Card card) {
        CARDS.add(card);
        if (card.getBackFaceCard() != null) {
            addFaces(card.getBackFaceCard());
        }
    }

    @Test
    @DisplayName("A card whose triggered ability chooses a target binds the targets it declares to an effect")
    void declaredTargetsAreBound() {
        Set<String> unbound = new TreeSet<>();
        eachUnboundTargetingTrigger((card, effects) -> {
            if (declaredGroups(card).stream().noneMatch(group -> card.bindsEffectToTargetGroup(group.getIndex()))) {
                unbound.add(card.getClass().getSimpleName());
            }
        });
        assertThat(unbound).as("write target(...).addTrigger(...), or bindEffect(...) for one of several effects")
                .isEmpty();
    }

    @Test
    @DisplayName("Only a card that declares a cast-time target restricts it further")
    void castTimeFilterNarrowsADeclaredTarget() {
        assertThat(CARDS).filteredOn(card -> card.getTargetGroups().isEmpty() && card.getTargetFilter() != null)
                .extracting(card -> card.getClass().getSimpleName())
                .as("setCastTimeTargetFilter says nothing about a triggered ability's target: use target(...)").isEmpty();
    }

    @Test
    @DisplayName("An ability that does what a bound ability of its card does is bound too, or says its own target")
    void abilitiesWithTheSameEffectAreBoundAlike() {
        Set<String> unbound = new TreeSet<>();
        eachUnboundTargetingTrigger((card, effects) -> {
            if (declaredGroups(card).stream().flatMap(group -> card.getEffectsBoundToTargetGroup(group.getIndex()).stream())
                    .anyMatch(bound -> effects.stream().anyMatch(effect -> effect.getClass() == bound.getClass()))) {
                unbound.add(card.getClass().getSimpleName());
            }
        });
        assertThat(unbound).as("bind the ability with target(...), or list why it has another target")
                .isEqualTo(new TreeMap<>(OWN_TARGET).keySet());
    }

    private interface TriggerVisitor {
        void visit(Card card, List<CardEffect> effects);
    }

    /** Every triggered ability with an effect that has a target, bound to none of the targets its card declares. */
    private static void eachUnboundTargetingTrigger(TriggerVisitor visitor) {
        for (Card card : CARDS) {
            if (declaredGroups(card).isEmpty()) {
                continue;
            }
            for (TriggeredAbility ability : card.getTriggeredAbilities()) {
                List<CardEffect> effects = ability.effects().stream().map(EffectRegistration::effect).toList();
                if (ability.targetFilter() == null
                        && effects.stream().anyMatch(TriggerTargetBindingTest::choosesTarget)
                        && effects.stream().noneMatch(card::hasEffectTargetIndex)) {
                    visitor.visit(card, effects);
                }
            }
        }
    }

    private static boolean choosesTarget(CardEffect effect) {
        return effect.targetSpec().declaredTarget() != null && !effect.targetSpec().selfTargeting()
                && !effect.targetsChosenByReflexiveAbility();
    }

    /** The targets {@code card} declares, beside what an Aura enchants. */
    private static List<TargetGroup> declaredGroups(Card card) {
        return card.getTargetGroups().stream().filter(group -> !(card.isAura() && group.getIndex() == 0)).toList();
    }
}
