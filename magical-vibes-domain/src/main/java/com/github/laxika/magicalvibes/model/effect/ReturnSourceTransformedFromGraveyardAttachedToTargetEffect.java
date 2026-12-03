package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.filter.PermanentControlledBySourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;

/**
 * Returns the source card from its graveyard to the battlefield transformed under its controller's control, attached
 * to the target {@code host}: a player ("attached to target opponent", Accursed Witch, Radiant Grace) or a permanent
 * ("attached to target creature or planeswalker an opponent controls", Vengeful Strangler). If the host is an illegal
 * target as the ability resolves, the card stays in its graveyard.
 *
 * @param host what the returned Aura is attached to
 */
public record ReturnSourceTransformedFromGraveyardAttachedToTargetEffect(Host host) implements CardEffect {

    /** The kind of target the returned Aura is attached to. */
    public enum Host {
        /** Target opponent. */
        OPPONENT,
        /** Target creature or planeswalker an opponent controls. */
        CREATURE_OR_PLANESWALKER_AN_OPPONENT_CONTROLS
    }

    public ReturnSourceTransformedFromGraveyardAttachedToTargetEffect {
        if (host == null) {
            throw new IllegalArgumentException("A transformed return names its host");
        }
    }

    /** "Return it to the battlefield transformed under your control attached to target opponent." */
    public static ReturnSourceTransformedFromGraveyardAttachedToTargetEffect toTargetOpponent() {
        return new ReturnSourceTransformedFromGraveyardAttachedToTargetEffect(Host.OPPONENT);
    }

    /**
     * "Return it to the battlefield transformed under your control attached to target creature or planeswalker an
     * opponent controls."
     */
    public static ReturnSourceTransformedFromGraveyardAttachedToTargetEffect toTargetCreatureOrPlaneswalkerAnOpponentControls() {
        return new ReturnSourceTransformedFromGraveyardAttachedToTargetEffect(
                Host.CREATURE_OR_PLANESWALKER_AN_OPPONENT_CONTROLS);
    }

    @Override
    public TargetSpec targetSpec() {
        return switch (host) {
            case OPPONENT -> TargetSpec.benign(TargetPredicates.player());
            case CREATURE_OR_PLANESWALKER_AN_OPPONENT_CONTROLS -> TargetSpec.benign(
                    TargetPredicates.creatureOrPlaneswalker(),
                    new PermanentNotPredicate(new PermanentControlledBySourceControllerPredicate()));
        };
    }

    @Override
    public PlayerRelation targetPlayerRelation() {
        return host == Host.OPPONENT ? PlayerRelation.OPPONENT : PlayerRelation.ANY;
    }
}
