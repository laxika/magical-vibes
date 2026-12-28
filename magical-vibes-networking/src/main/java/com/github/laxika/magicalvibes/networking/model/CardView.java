package com.github.laxika.magicalvibes.networking.model;

import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import lombok.Builder;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Immutable card projection sent to the client.
 * <p>
 * Layered effects are applied by deriving one view from another (see {@code PermanentViewFactory}),
 * so every derivation MUST go through {@link #toBuilder()} rather than re-listing the components in
 * a {@code new CardView(...)} call. Hand-copied constructor calls silently drop any component added
 * later — the same drift hazard {@code agent-docs/ARCHITECTURE.md} calls out for cast dispatch.
 *
 * @param colorIdentity display-only, and unlike {@link #colors} never touched by a layered colour
 *                      effect. It exists so the client can tint a land's frame, since a land is
 *                      colourless under CR 202.2 and so ships an empty {@link #colors}.
 * @param prepareSpell the spell printed inset on a "prepare" layout card's front face (SOS
 *                     "Prepared"), projected from the card's back face; null for every other card.
 *                     Not a transform: the front face stays visible and this is shown alongside it.
 * @param castAsAdventure set on a playable library-top or exile entry that offers an adventurer card cast as
 *                        its Adventure; the view then carries the Adventure's characteristics (under the card's
 *                        id) and the client sends {@code adventure} with {@code fromLibraryTop} or
 *                        {@code fromExileCardId}.
 * @param libraryOwnerId set on a playable library-top entry to the player whose library the card is on top of;
 *                       the client sends it back with {@code fromLibraryTop} so a player who may play from the top
 *                       of more than one library (Windriddle Palaces) plays the card they picked.
 * @param alternativeCosts every alternative cost a card in its viewer's hand can be cast for (printed, perpetual,
 *                         granted by a permanent), each under the id the cast request names it by; empty on every
 *                         other view. {@code alternateCostManaCost} is the mana of one of them alone.
 * @param castPermissions the ways a card in its viewer's graveyard, or on top of a library, can be cast, each under the id the cast request
 *                        names it by, when there is more than one to choose among; empty on every other view
 * @param freeCastOffered set on a card its viewer may cast from their hand, the command zone, exile or the top of a
 *                        library without paying its mana cost (Omniscience, Rooftop Storm) and has a mana cost to pay
 *                        instead: the client asks which they pay, naming the mana cost by
 *                        {@code HandAlternativeCost.MANA_COST_ID} (CR 118.9, 601.2b); for a modal double-faced
 *                        card, set when its front face is offered one
 * @param freeCastOfferedFaces the faces such a free cast is offered for, 0 the front face and 1 a modal double-faced
 *                             card's back face, as the cast request names the face; empty when none is
 * @param freeCastSources the permanents that offer such a free cast once each turn, when there are several to choose
 *                        among (two As Foretolds): the cast names one by its id as its alternative cost, and names none
 *                        for the one with the lowest mana value limit; otherwise empty
 * @param adventure an adventurer card's Adventure in its viewer's hand, under the card's id, whose characteristics the
 *                  client reads for a cast of the card as its Adventure, sent with {@code adventure} (CR 716.3); null on
 *                  every other view
 * @param grantedAdventure the second Adventure a static effect grants an adventurer card in its viewer's hand that has
 *                         an Adventure of its own (Starting Town NPC), under the card's id, which the caster may cast
 *                         instead, sent with {@code adventure} and {@code grantedAdventure} (CR 716.3); null on every
 *                         other view
 * @param prototyped a card with prototype its viewer may cast, as it is cast prototyped, under the card's id, whose
 *                   characteristics and costs the client reads for that cast, sent with {@code prototyped} (CR 719.3);
 *                   null on every other view
 * @param backFaceUp set on a spell with its double-faced card's back face up, and on an ability whose source permanent
 *                   has its back face up, whose set code and collector number name the whole card's printing: the
 *                   client draws that printing's back face, as it does for a transformed permanent
 * @param plotFromLibraryTop set on a playable library-top entry that plots the card rather than casts it, listed apart
 *                           from the entry that casts it: the client sends {@code plot} with {@code fromLibraryTop}
 * @param landOnlyFaceDown set on a land card with morph or disguise its viewer can't play as a land now but may cast
 *                         face down: the client doesn't offer the land play. The view of one that can only be played
 *                         lists no alternative cost
 */
@Builder(toBuilder = true)
public record CardView(
        UUID id,
        String name,
        CardType type,
        Set<CardType> additionalTypes,
        Set<CardSupertype> supertypes,
        List<CardSubtype> subtypes,
        String cardText,
        String manaCost,
        Integer power,
        Integer toughness,
        Set<Keyword> keywords,
        String setCode,
        String collectorNumber,
        CardColor color,
        List<CardColor> colors,
        List<CardColor> colorIdentity,
        List<ActivatedAbilityView> activatedAbilities,
        Integer loyalty,
        boolean token,
        String watermark,
        boolean hasAlternateCastingCost,
        String alternateCostManaCost,
        List<ActivatedAbilityView> graveyardActivatedAbilities,
        List<ActivatedAbilityView> handActivatedAbilities,
        List<ActivatedAbilityView> exileActivatedAbilities,
        boolean hasFlashforward,
        CardView prepareSpell,
        boolean castAsAdventure,
        UUID libraryOwnerId,
        List<AlternativeCostView> alternativeCosts,
        List<CastPermissionView> castPermissions,
        boolean freeCastOffered,
        List<Integer> freeCastOfferedFaces,
        List<CastPermissionView> freeCastSources,
        CardView adventure,
        CardView grantedAdventure,
        CardView prototyped,
        boolean backFaceUp,
        boolean plotFromLibraryTop,
        boolean landOnlyFaceDown
) {

    public CardView {
        freeCastSources = freeCastSources == null ? List.of() : List.copyOf(freeCastSources);
    }
}
