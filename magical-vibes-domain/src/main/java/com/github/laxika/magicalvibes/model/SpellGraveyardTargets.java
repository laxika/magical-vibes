package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.filter.GraveyardCardPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CardSubject;

import java.util.List;
import java.util.UUID;

/**
 * What is known of a spell as the cards it targets in graveyards are looked for (CR 601.2c): enough to say which cards
 * each of its target groups may take and how many.
 *
 * @param card           the spell, as the face and with the modes it is cast
 * @param controllerId   its caster
 * @param groups         its target groups of cards in graveyards ({@link EffectResolution#graveyardTargets}), read from
 *                       its effects as they are resolved so far
 * @param xValue         the X announced, 0 before one is
 * @param targetPlayerId the player it targets, whose graveyard a group may name; {@code null} while none is chosen
 * @param kicked         whether it is kicked
 * @param giftPromised   whether its gift was promised
 * @param creatureType   the creature type its caster chose for the cards ("of the creature type of your choice"), or
 *                       {@code null}
 */
public record SpellGraveyardTargets(Card card, UUID controllerId, List<CardSubject.TargetGraveyardCards> groups,
                                    int xValue, UUID targetPlayerId, boolean kicked, boolean giftPromised,
                                    CardSubtype creatureType) {

    /** Those of any spell without such target groups, as most are: none of them needs a description of its own. */
    private static final SpellGraveyardTargets NONE =
            new SpellGraveyardTargets(null, null, List.of(), 0, null, false, false, null);

    /** The targets of {@code card} with {@code effects}, before anything but X and its target player is announced. */
    public static SpellGraveyardTargets of(Card card, UUID controllerId, List<CardEffect> effects, int xValue,
                                           UUID targetPlayerId) {
        return of(card, controllerId, effects, xValue, targetPlayerId, false, false, null);
    }

    /** The targets of {@code card} with {@code effects}, as it is cast with all of that announced. */
    public static SpellGraveyardTargets of(Card card, UUID controllerId, List<CardEffect> effects, int xValue,
                                           UUID targetPlayerId, boolean kicked, boolean giftPromised,
                                           CardSubtype creatureType) {
        List<CardSubject.TargetGraveyardCards> groups = EffectResolution.graveyardTargets(effects, giftPromised);
        return groups.isEmpty() ? NONE : new SpellGraveyardTargets(card, controllerId, groups, xValue, targetPlayerId,
                kicked, giftPromised, creatureType);
    }

    /** Whether one of the groups takes cards from the graveyard of the player the spell targets. */
    public boolean ofTargetPlayer() {
        return groups.stream().anyMatch(CardSubject.TargetGraveyardCards::ofTargetPlayer);
    }

    /**
     * The target group of cards in graveyards its card binds, which counts its targets by its kicker or gift and whose
     * targets a cast may name with its others; {@code null} when it binds none or has several groups to tell apart.
     */
    public TargetGroup boundGroup() {
        if (groups.size() != 1) {
            return null;
        }
        for (TargetGroup group : card.getTargetGroups()) {
            if (group.getFilter() instanceof GraveyardCardPredicateTargetFilter) {
                return group;
            }
        }
        return null;
    }
}
