package com.github.laxika.magicalvibes.service.effect.replacement.damage;

import com.github.laxika.magicalvibes.model.replacement.DamageEvent;

import java.util.Set;

/**
 * Which damage effects already applied to an event stay spent once part of its damage is
 * redirected to another player or permanent (CR 614.5). An effect of the damage's source or of the
 * whole game (Furnace of Rath, a source's "deals that much damage plus 1") is the same effect
 * whoever is dealt the damage, so it can't apply again. An effect of the original recipient (its
 * prevention shields, "damage dealt to this creature is doubled") is not an effect of the new
 * recipient, so the new recipient's own effects of that family still apply. A redirection is one effect too, whoever's
 * it is, so two permanents that each take the other's damage pass it on once each.
 */
public final class RedirectedDamageRules {

    /** "Dealt to this creature instead": one ability of the absorbing permanent, whoever would be dealt the damage. */
    static final String PERMANENT_ABSORBS_DAMAGE = "PermanentAbsorbsDamage";

    /** The redirections of all the damage a recipient is dealt at once, each option named by its effect. */
    static final String REDIRECTION = "Redirect";

    /** The redirections of one source's damage, each option named by its effect. */
    static final String SOURCE_REDIRECTION = "SourceRedirect";

    /** "Prevent N of that damage", "prevent all but 1 of it": each option named by the object with the effect. */
    static final String PARTIAL_PREVENTION = "PartialPrevention";

    /** "The next time this source would deal damage, it deals double that damage", each option named by its effect. */
    static final String NEXT_DAMAGE_DOUBLED = "NextDamageDoubled";

    private static final Set<String> SOURCE_SIDE_FAMILIES = Set.of(
            "GlobalDamageMultiplier", "SourceMultiplier", "SourceBonus", "AdditionalDamageBonus",
            "ControllerNoncombatBonus", "PerpetualNoncombatBonus", "SpellDamageReduction", "OjerAxonil",
            NEXT_DAMAGE_DOUBLED);

    /**
     * Redirections whose option key names the one effect it is (the absorbing permanent, the enchanted creature, the
     * resolved effect), so one that already moved this damage can't move it again wherever it goes next (CR 614.5),
     * while another effect of the family still can.
     */
    private static final Set<String> REDIRECTION_FAMILIES = Set.of(PERMANENT_ABSORBS_DAMAGE, REDIRECTION,
            SOURCE_REDIRECTION, "EnchantedCreatureRedirectToController");

    /**
     * Preventions whose option key names the one effect it is and that protect a player and their permanents alike, so
     * damage redirected between those is still damage the effect already affected.
     */
    private static final Set<String> SHARED_PREVENTION_FAMILIES = Set.of(PARTIAL_PREVENTION, "UsedUpPrevention",
            "SourceUsedUpPrevention", "ChosenSourceUsedUpPrevention", "PreventionWithRider", "SourcePreventionWithRider",
            "PreventionAndMore", "SourcePreventionAndMore");

    private RedirectedDamageRules() {
    }

    /** Whether the applied effect with option key {@code key} stays spent for the redirected damage. */
    public static boolean staysSpent(String key) {
        int end = key.length();
        for (char separator : new char[] {':', '@'}) {
            int index = key.indexOf(separator);
            if (index >= 0 && index < end) {
                end = index;
            }
        }
        String family = key.substring(0, end);
        return SOURCE_SIDE_FAMILIES.contains(family) || REDIRECTION_FAMILIES.contains(family)
                || SHARED_PREVENTION_FAMILIES.contains(family);
    }

    /** Whether the effect {@code instance} of {@code family} already applied to {@code event}, or to a part of it. */
    static boolean isApplied(DamageEvent event, String family, String instance) {
        String key = family + ":" + instance;
        return event.appliedKeys().stream().anyMatch(applied -> applied.equals(key) || applied.startsWith(key + "@"));
    }

    /** Whether the effect {@code instance} of {@code family} already applied to the damage {@code event}'s source deals. */
    static boolean isAppliedHere(DamageEvent event, String family, String instance) {
        String key = family + ":" + instance;
        return event.appliedKeys().contains(key) || event.appliedKeys().contains(key + "@" + event.sourceId());
    }
}
