package com.github.laxika.magicalvibes.networking.model;

import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CostKey;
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
 * @param modalChoicesEqualX set on a "choose X" modal (Doomsday Confluence), whose number of chosen modes is its X
 *                           (CR 601.2b): the client sends that count as the request's {@code modalXValue}.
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
 *                         other view. The {@code alternateCost*} components describe one of them alone.
 * @param additionalCostLifeKey the key of the life side of the card's own life-or-mana additional cost
 *                              ({@code additionalCostLifePayment} life or {@code additionalCostManaCost}), which the
 *                              cast request announces with a payment keyed to it naming nothing when the player pays
 *                              the life (CR 601.2b); set on a card in its viewer's hand, the top of a library or exile
 *                              that has one, {@code null} on every other view
 * @param additionalCostAlternatives the ways to pay a card's "[A] or [B]" additional cast cost that isn't a
 *                                   life-or-mana one, in Oracle order, with what pays each now; set on a card in its
 *                                   viewer's hand only, empty on every other view
 * @param castPermissions the ways a card in its viewer's graveyard, or on top of a library, can be cast, each under the id the cast request
 *                        names it by, when there is more than one to choose among; empty on every other view
 * @param repeatableCostOptions the mana payments of a cost the card may pay any number of times (multikicker,
 *                              offspring, squad) that the client offers as the card is cast, merged by mana cost; empty
 *                              for a card with none, or whose payments are bought by its targets
 * @param kickerObjects what the card's kicker names besides its mana, which the client asks for on a kicked cast from
 *                      a graveyard, from exile or from the top of a library; null when its kicker names nothing
 * @param freeCastOffered set on a card its viewer may cast from their hand, the command zone, exile or the top of a
 *                        library without paying its mana cost (Omniscience, Rooftop Storm) and has a mana cost to pay
 *                        instead: the client asks which they pay, naming the mana cost by
 *                        {@code HandAlternativeCost.MANA_COST_ID} (CR 118.9, 601.2b); for a modal double-faced
 *                        card, set when its front face is offered one
 * @param modalDoubleFaced set on a modal double-faced card, whose face the client asks for before the costs that face
 *                         alone is judged by (CR 712.8c)
 * @param freeCastOfferedFaces the faces such a free cast is offered for, 0 the front face and 1 a modal double-faced
 *                             card's back face, as the cast request names the face; empty when none is
 * @param freeCastSources the permanents that offer such a free cast once each turn, when there are several to choose
 *                        among (two As Foretolds): the cast names one by its id as its alternative cost, and names none
 *                        for the one with the lowest mana value limit; otherwise empty
 * @param backFace a modal double-faced card's back face, whose own mana cost, Phyrexian mana, kicker and buyback the
 *                 client reads for a cast of that face, each face judged alone (CR 712.8c); null for every other card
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
 * @param costParts the costs a cast of a card in its viewer's hand names objects for besides its alternative costs'
 *                  ({@link AlternativeCostView#parts}): its own additional costs, its kicker's and buyback's, and those
 *                  imposed on it, each under the key the cast request's payment names it by; empty on every other view
 * @param backFaceUp set on a spell with its double-faced card's back face up, and on an ability whose source permanent
 *                   has its back face up, whose set code and collector number name the whole card's printing: the
 *                   client draws that printing's back face, as it does for a transformed permanent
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
        boolean needsTarget,
        boolean needsSpellTarget,
        boolean requiresXValue,
        int xValueMin,
        int xValueMax,
        List<ActivatedAbilityView> activatedAbilities,
        Integer loyalty,
        boolean hasConvoke,
        boolean hasHarmonize,
        boolean hasPhyrexianMana,
        int phyrexianManaCount,
        boolean token,
        String watermark,
        boolean hasAlternateCastingCost,
        boolean alternateCostRequiresTarget,
        int alternateCostLifePayment,
        int alternateCostSacrificeCount,
        int alternateCostTapCount,
        int alternateCostReturnCount,
        String alternateCostManaCost,
        int alternateCostExileHandCount,
        String alternateCostExileHandLabel,
        boolean alternateCostDiscardsHandCard,
        boolean alternateCostRevealsHandCard,
        boolean graveyardCastRequiresDiscard,
        int graveyardCastDiscardCount,
        int graveyardCastExileCount,
        String graveyardCastExileLabel,
        boolean graveyardCastRequiresPermanentExile,
        String graveyardCastExilePermanentLabel,
        List<ActivatedAbilityView> graveyardActivatedAbilities,
        List<ActivatedAbilityView> handActivatedAbilities,
        List<ActivatedAbilityView> exileActivatedAbilities,
        boolean transformable,
        String kickerCost,
        boolean kickerRequiresTap,
        boolean kickerRequiresReturn,
        String buybackCost,
        boolean buybackRequiresSacrifice,
        int buybackSacrificeCount,
        int buybackDiscardCount,
        int modalChoicesRequired,
        int modalChoicesMax,
        boolean modalOptional,
        boolean modalModesMayRepeat,
        boolean modalChoicesEqualX,
        List<ModalOptionView> modalOptions,
        int exileCastCounterCost,
        boolean hasFlashforward,
        String flashforwardCost,
        boolean additionalChooseCreatureType,
        List<String> additionalCreatureTypeChoices,
        int additionalCostLifePayment,
        String additionalCostManaCost,
        CostKey additionalCostLifeKey,
        boolean additionalSacrificeCreature,
        CardView prepareSpell,
        boolean castAsAdventure,
        UUID libraryOwnerId,
        List<AlternativeCostView> alternativeCosts,
        List<AdditionalCostAlternativeView> additionalCostAlternatives,
        List<CastPermissionView> castPermissions,
        List<RepeatableCostOptionView> repeatableCostOptions,
        KickerObjectsView kickerObjects,
        boolean freeCastOffered,
        boolean modalDoubleFaced,
        List<Integer> freeCastOfferedFaces,
        List<CastPermissionView> freeCastSources,
        CardView backFace,
        CardView adventure,
        CardView grantedAdventure,
        CardView prototyped,
        boolean backFaceUp,
        List<CostPartView> costParts
) {

    public CardView {
        freeCastSources = freeCastSources == null ? List.of() : List.copyOf(freeCastSources);
        costParts = costParts == null ? List.of() : List.copyOf(costParts);
    }
}
