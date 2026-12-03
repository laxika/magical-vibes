package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTruePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;

import java.util.Objects;

/**
 * Static, on a battlefield permanent: "[whose] spells [and abilities] that target [X] cost {N} less / more" — the one
 * target-dependent cost modifier a permanent gives other spells and activated abilities. It changes the total cost as
 * it is determined, after targets are chosen (CR 601.2f; CR 602.2b for abilities), and one reader in
 * {@code CastingCostService} judges it for casting, activation and the playability preview.
 *
 * <ul>
 *   <li>{@code amount}: the signed generic change: negative is cheaper, positive costs more.</li>
 *   <li>{@code scope}: whose spells and abilities change, judged against this permanent's controller.</li>
 *   <li>{@code targetFilter}: which targets count, judged with this permanent as the source (so
 *       {@code PermanentIsSourcePermanentPredicate} is "this creature", {@code PermanentIsHostOfSourceAuraPredicate}
 *       "enchanted creature", {@code PlayerEnchantedBySourcePredicate} "enchanted player"); {@code null} counts every
 *       target.</li>
 *   <li>{@code eachTarget}: {@code amount} for each distinct counted target (Hinata, Dawn-Crowned's ruling: each
 *       object or player counts once however often it is targeted), else once when any target counts.</li>
 *   <li>{@code spellFilter}: which spells change ({@code CardTruePredicate}: every spell); {@code null}: no spell.</li>
 *   <li>{@code abilityKind}: which activated abilities change; {@code null}: no ability. Abilities are read for
 *       reductions only, so an ability modifier must have a negative amount.</li>
 *   <li>{@code abilitySourceFilter}: the permanents whose abilities change ("of Equipment you control");
 *       {@code null}: any.</li>
 * </ul>
 *
 * <p>Hinata: {@code spellsTargeting(null, -1, SELF).forEachTarget()} and {@code (null, 1, OPPONENT)}; Spellwild Ouphe:
 * {@code spellsTargeting(permanents(isSource), -2, ALL)}; Strong Back: {@code abilitiesTargeting(permanents(hostOfSourceAura),
 * EQUIP, -3, SELF)} and {@code spellsTargeting(..., -3, SELF).ofSpells(aura)}; High Troller:
 * {@code spellsTargeting(null, -2, ALL).andAbilities(ANY)}.</p>
 */
public record ModifyCostForTargetingEffect(int amount, CostModificationScope scope, TargetPredicate targetFilter,
                                           boolean eachTarget, CardPredicate spellFilter,
                                           ActivatedAbilityKind abilityKind, PermanentPredicate abilitySourceFilter)
        implements CardEffect {

    public ModifyCostForTargetingEffect {
        Objects.requireNonNull(scope, "scope");
        if (spellFilter == null && abilityKind == null) {
            throw new IllegalArgumentException("A targeting cost modifier changes spells, abilities or both");
        }
        if (abilityKind != null && amount >= 0) {
            throw new IllegalArgumentException("Activated abilities are read for targeting cost reductions only");
        }
    }

    /** "Spells [scope] cast that target [targets] cost {|amount|} less / more", once per spell. */
    public static ModifyCostForTargetingEffect spellsTargeting(TargetPredicate targets, int amount,
                                                               CostModificationScope scope) {
        return new ModifyCostForTargetingEffect(amount, scope, targets, false, new CardTruePredicate(), null, null);
    }

    /** "[Kind] abilities [scope] activate that target [targets] cost {|amount|} less", once per ability. */
    public static ModifyCostForTargetingEffect abilitiesTargeting(TargetPredicate targets, ActivatedAbilityKind kind,
                                                                  int amount, CostModificationScope scope) {
        return new ModifyCostForTargetingEffect(amount, scope, targets, false, null, kind, null);
    }

    /** The amount applies for each distinct counted target instead of once. */
    public ModifyCostForTargetingEffect forEachTarget() {
        return new ModifyCostForTargetingEffect(amount, scope, targetFilter, true, spellFilter, abilityKind,
                abilitySourceFilter);
    }

    /** Only spells matching {@code spells} change. */
    public ModifyCostForTargetingEffect ofSpells(CardPredicate spells) {
        return new ModifyCostForTargetingEffect(amount, scope, targetFilter, eachTarget, spells, abilityKind,
                abilitySourceFilter);
    }

    /** Activated abilities of {@code kind} change too ("targeted spells and abilities"). */
    public ModifyCostForTargetingEffect andAbilities(ActivatedAbilityKind kind) {
        return new ModifyCostForTargetingEffect(amount, scope, targetFilter, eachTarget, spellFilter, kind,
                abilitySourceFilter);
    }

    /** Only abilities of permanents matching {@code sources} change ("activated abilities of Equipment"). */
    public ModifyCostForTargetingEffect ofAbilitySources(PermanentPredicate sources) {
        return new ModifyCostForTargetingEffect(amount, scope, targetFilter, eachTarget, spellFilter, abilityKind,
                sources);
    }
}
