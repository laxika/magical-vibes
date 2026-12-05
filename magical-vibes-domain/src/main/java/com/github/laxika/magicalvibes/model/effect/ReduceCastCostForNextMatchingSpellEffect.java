package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;

import java.util.Objects;

/**
 * Creates a generic cost reduction for the next matching spell a player casts.
 *
 * <p>{@code expiresAtCleanup} selects the duration: {@code true} makes the reduction wear off at the
 * cleanup step if no matching spell was cast this turn ("the next ... spell you cast this turn",
 * Invasion of the Giants); {@code false} keeps it until the next matching spell is cast, across
 * turns ("the next ... spell you cast", Draconic Debut).</p>
 *
 * <p>An {@code XValue}, {@code EventValue} or {@code DeterminedOnce} amount is fixed as the effect resolves
 * ("where X is the number of Wizards you control as this ability resolves", Kaza, Roil Chaser); any other
 * amount is counted when the next spell's cost is determined ("has affinity for artifacts", Saheeli, the
 * Gifted).</p>
 *
 * <p>{@code player} names whose next matching spell it is, found as the effect resolves: the controller's by default,
 * "the next noncreature spell target opponent casts" with {@link Subjects#targetPlayer()} ({@link #castBy}). The
 * effect's duration is then measured from that player, so their matching cast uses it up. With {@code costsMore} the
 * spell costs that much more instead of less ({@link #costingMore()}): a cost increase, added to the total cost apart
 * from the reductions (CR 601.2f).</p>
 */
public record ReduceCastCostForNextMatchingSpellEffect(CardPredicate predicate, DynamicAmount amount,
                                                       boolean faceDownOnly, boolean expiresAtCleanup,
                                                       PlayerSubject player, boolean costsMore)
        implements NextMatchingSpellCostEffect {

    public ReduceCastCostForNextMatchingSpellEffect {
        Objects.requireNonNull(player, "player");
    }

    public ReduceCastCostForNextMatchingSpellEffect(CardPredicate predicate, DynamicAmount amount,
                                                    boolean faceDownOnly, boolean expiresAtCleanup) {
        this(predicate, amount, faceDownOnly, expiresAtCleanup, Subjects.you(), false);
    }

    public ReduceCastCostForNextMatchingSpellEffect(CardPredicate predicate, DynamicAmount amount) {
        this(predicate, amount, false, true);
    }

    public ReduceCastCostForNextMatchingSpellEffect(CardPredicate predicate, int amount) {
        this(predicate, new Fixed(amount), false, true);
    }

    public ReduceCastCostForNextMatchingSpellEffect(CardPredicate predicate, int amount,
                                                    boolean faceDownOnly) {
        this(predicate, new Fixed(amount), faceDownOnly, true);
    }

    public ReduceCastCostForNextMatchingSpellEffect(CardPredicate predicate, DynamicAmount amount,
                                                    boolean faceDownOnly) {
        this(predicate, amount, faceDownOnly, true);
    }

    /** This change for the next matching spell the player {@code player} names casts, found as it resolves. */
    public ReduceCastCostForNextMatchingSpellEffect castBy(PlayerSubject player) {
        return new ReduceCastCostForNextMatchingSpellEffect(predicate, amount, faceDownOnly, expiresAtCleanup,
                player, costsMore);
    }

    /** This change as a cost increase: "costs {N} more to cast" (CR 601.2f). */
    public ReduceCastCostForNextMatchingSpellEffect costingMore() {
        return new ReduceCastCostForNextMatchingSpellEffect(predicate, amount, faceDownOnly, expiresAtCleanup,
                player, true);
    }

    /** This change with {@code amount} in place of its amount (an amount fixed as the effect resolves). */
    public ReduceCastCostForNextMatchingSpellEffect withAmount(DynamicAmount amount) {
        return new ReduceCastCostForNextMatchingSpellEffect(predicate, amount, faceDownOnly, expiresAtCleanup,
                player, costsMore);
    }

    @Override
    public boolean appliesToFaceDownCast(boolean castFaceDown) {
        return !faceDownOnly || castFaceDown;
    }

    /** A target player ("target opponent's next spell"): harmful for an increase. */
    @Override
    public TargetSpec targetSpec() {
        if (!player.declaresTarget()) {
            return TargetSpec.NONE;
        }
        return costsMore ? TargetSpec.harmful(TargetPredicates.player()) : TargetSpec.benign(TargetPredicates.player());
    }
}
