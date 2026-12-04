package com.github.laxika.magicalvibes.model.effect;

import java.util.List;
import java.util.UUID;

/**
 * Resolution-time step a token-creating handler splices right after itself when its tokens are put onto the
 * battlefield attacking: once the creation has finished (after any pause for the replacement order prompt or
 * Jinnie Fay's choice, CR 616.1), every creature token the entry created from {@code createdFromIndex} of
 * {@code StackEntry.createdPermanentIds} on, added tokens such as Queen Allenal's Soldier included, is attacking,
 * and {@code controllerId} chooses which defending player, planeswalker or battle each one attacks (CR 508.4), among
 * only what {@code side} leaves when the creating effect specified it ("a tapped token that's attacking that player").
 * Tokens are only attacking while {@code controllerId} is the active player in a combat phase.
 *
 * @param controllerId       the player who created the tokens and chooses their attack targets
 * @param createdFromIndex   the size of the entry's created permanents before the creation
 * @param sacrificeAtEndStep whether every token of the creation is sacrificed at the beginning of the next end step
 * @param side               what the creating effect lets them attack, or {@code null} for any defending player,
 *                           planeswalker or battle
 * @param enteredAttackingIds the permanents an effect put onto the battlefield attacking while another prompt was
 *                            open (an exiled card returned attacking whose entry asked a copy choice): those of them
 *                            still attacking get their attack targets chosen instead of the created tokens, or
 *                            {@code null} for the created tokens
 */
public record ChooseAttackTargetsForCreatedTokensEffect(UUID controllerId, int createdFromIndex,
                                                        boolean sacrificeAtEndStep,
                                                        AttackTargetRestriction.Side side,
                                                        List<UUID> enteredAttackingIds)
        implements CardEffect {

    public ChooseAttackTargetsForCreatedTokensEffect(UUID controllerId, int createdFromIndex,
                                                     boolean sacrificeAtEndStep, AttackTargetRestriction.Side side) {
        this(controllerId, createdFromIndex, sacrificeAtEndStep, side, null);
    }

    public ChooseAttackTargetsForCreatedTokensEffect {
        enteredAttackingIds = enteredAttackingIds == null ? null : List.copyOf(enteredAttackingIds);
    }

    /**
     * The attack-target choice of {@code permanentIds}, put onto the battlefield attacking by an effect, among what
     * {@code side} leaves ({@code null} for anything).
     */
    public static ChooseAttackTargetsForCreatedTokensEffect forEnteredAttacking(UUID controllerId,
                                                                                List<UUID> permanentIds,
                                                                                AttackTargetRestriction.Side side) {
        return new ChooseAttackTargetsForCreatedTokensEffect(controllerId, 0, false, side, permanentIds);
    }
}
