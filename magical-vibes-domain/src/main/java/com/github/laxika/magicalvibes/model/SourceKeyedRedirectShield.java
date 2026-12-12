package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;

import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * A redirection of one source's damage (CR 614.9), as the floating effect that carries it holds it until end of turn
 * (or a static ability holds it, below):
 * "the next time [source] would deal [combat] damage [to you / to an opponent] this turn, it deals that damage to
 * [destination] instead", or "all [combat] damage [source] would deal [to you] this turn". The source is the object
 * chosen or named as the effect was created (CR 609.7a): a permanent, or a spell by its card's id, which also covers
 * the permanent that spell becomes. A shield keyed by a quality instead ({@code spellFilter}) names no object: it covers
 * any spell of that quality dealing damage as itself ("the next time an instant or sorcery spell would deal damage to
 * you this turn", Aegis of Honor).
 *
 * <p>A permanent's static ability can hold a shield keyed by a quality ({@link #ofSpellDamageToYou}): "if an instant or
 * sorcery spell of the chosen color would deal damage to you, it deals that damage to its controller instead" (Harsh
 * Judgment). It redirects every such damage for as long as the permanent is on the battlefield and has the ability
 * (CR 604.2), is never used up, and isn't locked in (CR 611.3a): "you" is the permanent's controller as the damage would
 * be dealt ({@link #forHolderControlledBy}), and its filter is judged with the permanent as its source. Read by
 * {@code DamagePreventionService.applicableSourceKeyedRedirects}.
 *
 * @param sourceId           the id the source goes by: a permanent's id, or a spell's card id; {@code null} with a
 *                           {@code spellFilter}
 * @param sourceStay         for a spell source, its card's graveyard-entry version as the shield was made, so a later
 *                           cast of that card is a new object the shield doesn't cover (CR 400.7); {@code -1} otherwise
 * @param protectedPlayerIds the only recipients whose damage is redirected, all of them players; {@code null} for
 *                           damage to any player or permanent (or to {@code protectedPermanentId})
 * @param protectedPermanentId the one permanent whose damage is redirected ("to target creature"), or {@code null}
 * @param destinationId      the player or permanent the damage is dealt to instead; {@code null} for the source's
 *                           controller as it deals the damage
 * @param allThisTurn        whether it redirects all such damage (this turn, for a floating shield) rather than the
 *                           next time only; always for a static ability's
 * @param combatOnly         whether it redirects combat damage only
 * @param spellFilter        the spells whose damage is redirected, judged as each deals it, in place of one source;
 *                           {@code null} for the one source {@code sourceId} names
 * @param protectsHolderController whether, as a static ability, it redirects only the damage dealt to the controller
 *                           of the permanent that has it ("to you"); {@code protectedPlayerIds} is then {@code null}
 */
public record SourceKeyedRedirectShield(
        UUID sourceId,
        long sourceStay,
        Set<UUID> protectedPlayerIds,
        UUID protectedPermanentId,
        UUID destinationId,
        boolean allThisTurn,
        boolean combatOnly,
        CardPredicate spellFilter,
        boolean protectsHolderController) implements CardEffect {

    public SourceKeyedRedirectShield {
        if ((sourceId == null) == (spellFilter == null)) {
            throw new IllegalArgumentException("A shield is keyed by one source or by a spell quality");
        }
        if (protectsHolderController && (protectedPlayerIds != null || protectedPermanentId != null)) {
            throw new IllegalArgumentException("A shield protects its holder's controller or the recipients it names");
        }
    }

    /** A shield keyed by the one source {@code sourceId} names. */
    public SourceKeyedRedirectShield(UUID sourceId, long sourceStay, Set<UUID> protectedPlayerIds,
                                     UUID protectedPermanentId, UUID destinationId, boolean allThisTurn,
                                     boolean combatOnly) {
        this(sourceId, sourceStay, protectedPlayerIds, protectedPermanentId, destinationId, allThisTurn, combatOnly,
                null, false);
    }

    /**
     * A static ability's "if [a spell matching {@code spellFilter}] would deal damage to you, it deals that damage to its
     * controller instead": all such damage, for as long as the permanent has the ability.
     */
    public static SourceKeyedRedirectShield ofSpellDamageToYou(CardPredicate spellFilter) {
        return new SourceKeyedRedirectShield(null, -1, null, null, null, true, false,
                Objects.requireNonNull(spellFilter, "spellFilter"), true);
    }

    /**
     * This shield as it applies now, a static ability of a permanent {@code controllerId} controls: "you" is that
     * player. A shield that names its own recipients is returned as it is.
     */
    public SourceKeyedRedirectShield forHolderControlledBy(UUID controllerId) {
        if (!protectsHolderController) {
            return this;
        }
        return new SourceKeyedRedirectShield(sourceId, sourceStay, Set.of(controllerId), null, destinationId,
                allThisTurn, combatOnly, spellFilter, false);
    }
}
