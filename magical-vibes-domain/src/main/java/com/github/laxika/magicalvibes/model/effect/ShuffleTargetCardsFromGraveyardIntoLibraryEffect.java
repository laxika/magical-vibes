package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import java.util.List;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;

/**
 * Shuffle up to {@code maxTargets} target cards matching {@code filter} from one graveyard into its owner's library;
 * {@link #ANY_NUMBER} means "any number of target cards". The cards are targets, chosen as the spell is cast or the
 * ability is put on the stack; on resolution the ones that are no longer legal targets stay where they are, and the
 * library is shuffled even when no card was chosen or every chosen card became illegal.
 *
 * <p>{@code targetPlayer} names whose graveyard it is. Set, it is a target player's ("target player shuffles up to
 * three target cards from their graveyard into their library", Memory's Journey, Loaming Shaman): the player is
 * declared first, then the cards are chosen from that player's graveyard through {@link GraveyardCardChoosingEffect},
 * and the effect does nothing if that player became an illegal target. Clear, it is the controller's own ("shuffle up
 * to N target cards from your graveyard into your library", Ghostly Castigator, Perpetual Timepiece), chosen through
 * the {@link TargetedGraveyardCardsEffect} flows.
 *
 * <p>The controller's-graveyard form also covers: {@code shufflesWithoutTargets}, the library is shuffled when no card
 * was chosen; {@code optional}, the shuffle is a "you may" decided as the effect resolves, after the targets were
 * chosen, and accepting shuffles the library even with no targets (Cathartic Parting); and
 * {@code skipsWithoutTargets}, that choice is not offered when no target card was chosen (Put Away).
 */
public record ShuffleTargetCardsFromGraveyardIntoLibraryEffect(
        CardPredicate filter,
        int maxTargets,
        boolean targetPlayer,
        boolean optional,
        boolean shufflesWithoutTargets,
        boolean skipsWithoutTargets
) implements TargetedGraveyardCardsEffect, GraveyardCardChoosingEffect {

    /** Sentinel for "any number of target cards" (capped only by the graveyard contents). */
    public static final int ANY_NUMBER = 0;

    /** "Target player shuffles up to {@code maxTargets} target cards from their graveyard into their library." */
    public static ShuffleTargetCardsFromGraveyardIntoLibraryEffect fromTargetPlayersGraveyard(
            CardPredicate filter, int maxTargets) {
        return new ShuffleTargetCardsFromGraveyardIntoLibraryEffect(filter, maxTargets, true, false, false, false);
    }

    /** "Shuffle up to {@code maxTargets} target cards from your graveyard into your library." */
    public static ShuffleTargetCardsFromGraveyardIntoLibraryEffect fromYourGraveyard(
            CardPredicate filter, int maxTargets) {
        return new ShuffleTargetCardsFromGraveyardIntoLibraryEffect(filter, maxTargets, false, false, false, false);
    }

    /**
     * Like {@link #fromYourGraveyard}, but the library is shuffled even when no card was chosen ("shuffle any number
     * of target creature cards from your graveyard into your library", Piper's Melody).
     */
    public static ShuffleTargetCardsFromGraveyardIntoLibraryEffect fromYourGraveyardAlwaysShuffling(
            CardPredicate filter, int maxTargets) {
        return new ShuffleTargetCardsFromGraveyardIntoLibraryEffect(filter, maxTargets, false, false, true, false);
    }

    /** "You may shuffle up to {@code maxTargets} target cards from your graveyard into your library." */
    public static ShuffleTargetCardsFromGraveyardIntoLibraryEffect optional(CardPredicate filter, int maxTargets) {
        return new ShuffleTargetCardsFromGraveyardIntoLibraryEffect(filter, maxTargets, false, true, false, false);
    }

    /**
     * Like {@link #optional}, but the "you may" is not offered when no target card was chosen
     * (Put Away: there is nothing to shuffle).
     */
    public static ShuffleTargetCardsFromGraveyardIntoLibraryEffect optionalWhenTargeted(
            CardPredicate filter, int maxTargets) {
        return new ShuffleTargetCardsFromGraveyardIntoLibraryEffect(filter, maxTargets, false, true, false, true);
    }

    @Override
    public List<CardSubject.TargetGraveyardCards> graveyardTargets() {
        DynamicAmount most = maxTargets == ANY_NUMBER
                ? CardSubject.TargetGraveyardCards.ANY_NUMBER : new Fixed(maxTargets);
        return List.of(targetPlayer ? CardSubject.TargetGraveyardCards.upToOfTargetPlayer(filter, most)
                : CardSubject.TargetGraveyardCards.upTo(filter, GraveyardSearchScope.CONTROLLERS_GRAVEYARD, most));
    }

    @Override
    public TargetSpec targetSpec() {
        return targetPlayer ? TargetSpec.benign(TargetPredicates.player()) : TargetSpec.NONE;
    }

    /** Only the target player's form picks its cards through the graveyard-choice flow. */
    @Override
    public boolean choosesGraveyardCards() {
        return targetPlayer;
    }

    @Override
    public int graveyardChoiceMaxTargets() {
        return maxTargets == ANY_NUMBER ? Integer.MAX_VALUE : maxTargets;
    }

    @Override
    public CardPredicate graveyardChoiceFilter() {
        return filter;
    }
}
