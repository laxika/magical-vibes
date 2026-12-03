package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.AbilityZones;

import java.util.Objects;

/**
 * Static, on a spell: "this spell costs {N} less / more to cast if it targets [X]" — the one target-dependent cost
 * modifier a spell carries for itself. It changes the total cost as it is determined, after targets are chosen
 * (CR 601.2f), and applies once when any of the spell's chosen targets matches {@code targets}, judged with the spell
 * as the source and its caster as the source's controller (so {@code PermanentControlledBySourceControllerPredicate}
 * is "you control"). The {@link ModifyCostForTargetingEffect} modifiers permanents give other spells are separate.
 *
 * <ul>
 *   <li>{@code amount}: the signed generic change: negative is cheaper, positive costs more.</li>
 *   <li>{@code targets}: which targets count, over any target kind (a permanent, a player, a graveyard card, a
 *       spell).</li>
 *   <li>{@code coloredReduction}: colored mana also taken off ("costs {1}{U} less", Brush Off), {@code null} for
 *       none.</li>
 * </ul>
 *
 * <p>Ajani's Response: {@code lessIfTargeting(permanents(tapped creature), 3)}; Vanish into Eternity:
 * {@code moreIfTargeting(permanents(creature), 3)}; No One Left Behind:
 * {@code lessIfTargeting(graveyardCards(creature with mana value 3 or less, ALL_GRAVEYARDS), 3)}; Brush Off:
 * {@code lessIfTargeting(spells(instant or sorcery), 1).alsoLessColored("{U}")}.</p>
 */
public record ModifyOwnCastCostForTargetingEffect(int amount, TargetPredicate targets, String coloredReduction)
        implements CardEffect {

    public ModifyOwnCastCostForTargetingEffect {
        Objects.requireNonNull(targets, "targets");
        if (amount == 0 && coloredReduction == null) {
            throw new IllegalArgumentException("A targeting cost modifier changes the cost");
        }
        if (amount > 0 && coloredReduction != null) {
            throw new IllegalArgumentException("A colored reduction belongs to a reduction");
        }
    }

    /** "This spell costs {n} less to cast if it targets [targets]". */
    public static ModifyOwnCastCostForTargetingEffect lessIfTargeting(TargetPredicate targets, int n) {
        return new ModifyOwnCastCostForTargetingEffect(-n, targets, null);
    }

    /** "This spell costs {n} more to cast if it targets [targets]". */
    public static ModifyOwnCastCostForTargetingEffect moreIfTargeting(TargetPredicate targets, int n) {
        return new ModifyOwnCastCostForTargetingEffect(n, targets, null);
    }

    /** The reduction also takes {@code colored} off the cost's colored mana. */
    public ModifyOwnCastCostForTargetingEffect alsoLessColored(String colored) {
        return new ModifyOwnCastCostForTargetingEffect(amount, targets, colored);
    }

    /** An ability that modifies what its own object costs to cast functions on the stack (CR 113.6d). */
    @Override
    public AbilityZones staticAbilityZones() {
        return AbilityZones.STACK;
    }
}
