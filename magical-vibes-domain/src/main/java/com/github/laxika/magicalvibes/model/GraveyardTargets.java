package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.filter.GraveyardCardPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CardSubject;

import java.util.List;
import java.util.UUID;

/**
 * What is known of a spell or ability as the cards it targets in graveyards are looked for or judged (CR 601.2c,
 * 602.2b, 608.2b): enough to say which cards each of its target groups may take and how many.
 *
 * @param card           the spell, as the face and with the modes it is cast; {@code null} for an ability, whose source
 *                       says nothing about its targets
 * @param controllerId   its controller
 * @param groups         its target groups of cards in graveyards ({@link EffectResolution#graveyardTargets}), read from
 *                       its effects as they are resolved so far
 * @param xValue         the X announced, 0 for a spell without one; {@code null} for the X still to be announced or that a
 *                       cost not yet paid will set ({@link EffectResolution#costSetsX}), so that a card one X would allow
 *                       may be a target
 * @param targetPlayerId the player it targets, whose graveyard a group may name; {@code null} while none is chosen
 * @param kicked         whether it is kicked
 * @param giftPromised   whether its gift was promised
 * @param creatureType   the creature type its caster chose for the cards ("of the creature type of your choice"), or
 *                       {@code null}
 * @param source         what an ability, or a spell already on the stack, is judged by beside that; {@code null} for a
 *                       spell being cast
 */
public record GraveyardTargets(Card card, UUID controllerId, List<CardSubject.TargetGraveyardCards> groups,
                                    Integer xValue, UUID targetPlayerId, boolean kicked, boolean giftPromised,
                               CardSubtype creatureType, Source source) {

    /**
     * @param cardId   the card "this card" in a filter means
     * @param gainLink the link of a gained ability, through which "the chosen type" is that of its linked abilities
     *                 (CR 607.5a); {@code null} for one of the source's own
     * @param onStack  the spell or ability itself once it is on the stack; {@code null} while it is being activated
     */
    public record Source(UUID cardId, String gainLink, StackEntry onStack) {
    }

    /**
     * One target group of a spell as its caster chooses for it.
     *
     * @param group         the group
     * @param cards         the cards it may take
     * @param min           the fewest of them it takes
     * @param max           the most of them it may take, however many there are
     * @param mostManaValue the most their mana values may add up to, or {@code null} for no cap
     */
    public record TargetQuestion(CardSubject.TargetGraveyardCards group, List<Card> cards, int min, int max,
                                 Integer mostManaValue) {
        public TargetQuestion {
            cards = List.copyOf(cards);
        }
    }

    /** Those of any spell without such target groups, as most are: none of them needs a description of its own. */
    private static final GraveyardTargets NONE =
            new GraveyardTargets(null, null, List.of(), 0, null, false, false, null, null);

    /** The targets of {@code card} with {@code effects}, before anything of its cast is announced (CR 601.2b). */
    public static GraveyardTargets asCastBegins(GameData gameData, Card card, UUID controllerId,
                                                List<CardEffect> effects) {
        ManaCost cost = gameData.manaCostOf(card);
        return of(card, controllerId, effects, cost != null && cost.hasX() ? null : (Integer) 0, null);
    }

    /** The targets of {@code card} with {@code effects}, before anything but X and its target player is announced. */
    public static GraveyardTargets of(Card card, UUID controllerId, List<CardEffect> effects, Integer xValue,
                                           UUID targetPlayerId) {
        return of(card, controllerId, effects, xValue, targetPlayerId, false, false, null, null);
    }

    /**
     * The targets of {@code card} with {@code effects}, as it is cast with all of that announced, its teamwork paid or
     * not ({@code teamworkPaid}, {@code null} while that isn't known).
     */
    public static GraveyardTargets of(Card card, UUID controllerId, List<CardEffect> effects, Integer xValue,
                                           UUID targetPlayerId, boolean kicked, boolean giftPromised,
                                           Boolean teamworkPaid, CardSubtype creatureType) {
        List<CardSubject.TargetGraveyardCards> groups = EffectResolution.graveyardTargets(effects, kicked, giftPromised,
                teamworkPaid);
        return groups.isEmpty() ? NONE : new GraveyardTargets(card, controllerId, groups, xValue, targetPlayerId,
                kicked, giftPromised, creatureType, null);
    }

    /** The targets of an ability with {@code effects} of the card {@code sourceCardId}, as it is activated. */
    public static GraveyardTargets ofAbility(UUID sourceCardId, UUID controllerId, List<CardEffect> effects,
                                             Integer xValue, String gainLink) {
        List<CardSubject.TargetGraveyardCards> groups = EffectResolution.graveyardTargets(effects);
        return groups.isEmpty() ? NONE : new GraveyardTargets(null, controllerId, groups, xValue, null, false, false,
                null, new Source(sourceCardId, gainLink, null));
    }

    /**
     * The targets of {@code effects}, some or all of those of {@code entry}, a spell or ability on the stack, each judged
     * apart from the player it targets ({@link #ofPlayer}).
     */
    public static GraveyardTargets of(StackEntry entry, List<CardEffect> effects) {
        List<CardSubject.TargetGraveyardCards> groups =
                EffectResolution.graveyardTargets(effects, entry.isKicked(), null, entry.isTeamworkCostPaid());
        if (groups.isEmpty()) {
            return NONE;
        }
        boolean ability = entry.getEntryType() == StackEntryType.ACTIVATED_ABILITY
                || entry.getEntryType() == StackEntryType.TRIGGERED_ABILITY;
        return new GraveyardTargets(ability ? null : entry.getTargetingCard(), entry.getControllerId(), groups,
                entry.getXValue(), null, entry.isKicked(), entry.isGiftPromised(),
                effects.stream().anyMatch(CardEffect::choosesTargetsCreatureType)
                        ? entry.getChosenSubtype() : null,
                new Source(entry.getSourceObjectCardId(), entry.getGainLink(), entry));
    }

    /** These with {@code x} announced for X. */
    public GraveyardTargets withX(int x) {
        return new GraveyardTargets(card, controllerId, groups, x, targetPlayerId, kicked, giftPromised, creatureType,
                source);
    }

    /** These targets as they are with {@code playerId} as the player targeted. */
    public GraveyardTargets ofPlayer(UUID playerId) {
        return groups.isEmpty() ? this : new GraveyardTargets(card, controllerId, groups, xValue, playerId, kicked,
                giftPromised, creatureType, source);
    }

    /** The targets of {@code group} alone, one of these. */
    public GraveyardTargets of(CardSubject.TargetGraveyardCards group) {
        return groups.size() == 1 ? this : new GraveyardTargets(card, controllerId, List.of(group), xValue, targetPlayerId,
                kicked, giftPromised, creatureType, source);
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
        if (card == null || groups.size() != 1) {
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
