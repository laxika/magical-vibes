package com.github.laxika.magicalvibes.service.spell;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CastSource;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CastingCost;
import com.github.laxika.magicalvibes.model.CostAction;
import com.github.laxika.magicalvibes.model.CostKey;
import com.github.laxika.magicalvibes.model.CostPayment;
import com.github.laxika.magicalvibes.model.DiscardCardCastingCost;
import com.github.laxika.magicalvibes.model.DiscardXCardsCastingCost;
import com.github.laxika.magicalvibes.model.ExileCardFromGraveyardCastingCost;
import com.github.laxika.magicalvibes.model.ExileCardsFromHandCastingCost;
import com.github.laxika.magicalvibes.model.ExileNCardsFromGraveyardCastingCost;
import com.github.laxika.magicalvibes.model.ExilePermanentCastingCost;
import com.github.laxika.magicalvibes.model.ExileXCardsFromGraveyardCastingCost;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GraveyardCast;
import com.github.laxika.magicalvibes.model.GraveyardCastPermission;
import com.github.laxika.magicalvibes.model.HandAlternativeCost;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.RemoveCountersFromControlledCreaturesCastingCost;
import com.github.laxika.magicalvibes.model.RemoveXCountersFromControlledPermanentsCastingCost;
import com.github.laxika.magicalvibes.model.ReturnPermanentsCost;
import com.github.laxika.magicalvibes.model.RevealCardsFromHandCastingCost;
import com.github.laxika.magicalvibes.model.SacrificePermanentsCost;
import com.github.laxika.magicalvibes.model.SacrificeXPermanentsCastingCost;
import com.github.laxika.magicalvibes.model.Takes;
import com.github.laxika.magicalvibes.model.TapUntappedPermanentsCost;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.BuybackEffect;
import com.github.laxika.magicalvibes.model.effect.AnyOfCost;
import com.github.laxika.magicalvibes.model.effect.BeholdAndExileCost;
import com.github.laxika.magicalvibes.model.effect.BeholdCost;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.effect.CasualtyCost;
import com.github.laxika.magicalvibes.model.effect.ChooseCreatureOrRevealCreatureCardCost;
import com.github.laxika.magicalvibes.model.effect.DelveCost;
import com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost;
import com.github.laxika.magicalvibes.model.effect.DiscardXCardsCost;
import com.github.laxika.magicalvibes.model.effect.EscalateCost;
import com.github.laxika.magicalvibes.model.effect.ExileCardFromHandCost;
import com.github.laxika.magicalvibes.model.effect.ExileCardsFromGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.ExilePermanentCost;
import com.github.laxika.magicalvibes.model.effect.ForageCost;
import com.github.laxika.magicalvibes.model.effect.PutCounterOnControlledCreatureCost;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.IncreaseOwnCastCostUnlessRevealSubtypeEffect;
import com.github.laxika.magicalvibes.model.effect.RemoveCountersForCostReductionEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnPermanentToHandCost;
import com.github.laxika.magicalvibes.model.effect.RevealCardFromHandCost;
import com.github.laxika.magicalvibes.model.effect.SacrificeCreaturesForCostReductionEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.effect.SpliceEffect;
import com.github.laxika.magicalvibes.model.effect.TapAnyNumberOfPermanentsCost;
import com.github.laxika.magicalvibes.model.effect.TapCreaturesForManaCost;
import com.github.laxika.magicalvibes.model.effect.TapMultiplePermanentsCost;
import com.github.laxika.magicalvibes.model.effect.TeamworkCost;
import com.github.laxika.magicalvibes.model.effect.WaterbendCost;
import com.github.laxika.magicalvibes.model.effect.CastSpellsFromGraveyardPermission;
import com.github.laxika.magicalvibes.model.effect.CollectEvidenceCost;
import com.github.laxika.magicalvibes.model.effect.KickerEffect;
import com.github.laxika.magicalvibes.model.effect.PayLifeCost;
import com.github.laxika.magicalvibes.model.effect.PayManaCost;
import com.github.laxika.magicalvibes.model.effect.RepeatableAdditionalManaCost;
import com.github.laxika.magicalvibes.service.cast.CastingCostService;
import com.github.laxika.magicalvibes.service.cast.CastingPermissionService;
import com.github.laxika.magicalvibes.service.effect.cost.AdditionalSpellCostService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * The one list of the costs a cast may name objects for, each under the {@link CostKey} a {@link CostPayment} names it
 * by: the cast path validates the payments of a cast against it before anything is paid, and the card view publishes
 * it for the client to echo the keys back.
 *
 * <p>Listed: the {@link CostKey.Group#ADDITIONAL} costs of the spell's own additional costs
 * ({@link #additionalCosts}), the {@link CostKey.Group#KICKER}, {@link CostKey.Group#BUYBACK} and
 * {@link CostKey.Group#REPEATED} costs of the spell's optional costs ({@link #optionalCosts}), the
 * {@link CostKey.Group#ALTERNATIVE} costs of the alternative cost the cast pays ({@link #alternativeCostParts}), the
 * {@link CostKey.Group#PERMISSION} costs of the permission a spell is cast through from a graveyard, from exile or
 * from the top of a library ({@link #permissionCosts}), and the {@link CostKey.Group#IMPOSED},
 * {@link CostKey.Group#CASUALTY}, {@link CostKey.Group#CONSPIRE} and {@link CostKey.Group#SPLICE} costs a permanent
 * imposes on the spell or a keyword ability of it or granted to it adds ({@link #imposedAndKeywordCosts}).
 */
@Service
@RequiredArgsConstructor
public class CastCosts {

    /** What a cost does that moves its objects, so a permanent tapped for an earlier cost may still pay it. */
    private static final Set<CostAction> MOVES = EnumSet.of(CostAction.SACRIFICE, CostAction.EXILE_PERMANENT,
            CostAction.RETURN_TO_HAND, CostAction.DISCARD, CostAction.EXILE_FROM_GRAVEYARD, CostAction.FORAGE);

    /** The groups whose objects no other payment of the cast may name. */
    private static final Set<CostKey.Group> EXCLUSIVE_GROUPS = EnumSet.of(CostKey.Group.KICKER,
            CostKey.Group.BUYBACK, CostKey.Group.REPEATED, CostKey.Group.ALTERNATIVE);

    /** The key of the sacrifice tax a permanent imposes on the spell (Drought), its one {@code IMPOSED} part. */
    public static final CostKey IMPOSED_SACRIFICE = CostKey.of(CostKey.Group.IMPOSED, 0);

    /** The key of the cards revealed from hand to splice onto the spell, its first {@code SPLICE} part (CR 702.47a). */
    public static final CostKey SPLICE_REVEAL = CostKey.of(CostKey.Group.SPLICE, 0);

    /** What a splice cost may do with permanents, in the order their {@code SPLICE} parts are listed. */
    private static final List<CostAction> SPLICE_PERMANENT_ACTIONS = List.of(CostAction.SACRIFICE, CostAction.TAP,
            CostAction.RETURN_TO_HAND);

    private final CastingPermissionService castingPermissionService;
    private final AdditionalSpellCostService additionalSpellCostService;
    private final CastingCostService castingCostService;

    /**
     * One cost a cast may name objects for.
     *
     * @param key            the key a payment names it by
     * @param label          what the cost asks for, as a player reads it
     * @param cost           the card's cost record the payment pays: a spell's cost effect, a cost of an alternative
     *                       cost or a cast permission, a kicker or a buyback
     * @param action         what the cost does with the objects its payment names
     * @param count          how many objects the cost asks for, or 0 when the player picks how many (an X, counters
     *                       to remove, "up to", "any number", or a choice between kinds)
     * @param permanents     how many permanents its payment may name
     * @param handCards      how many hand cards its payment may name
     * @param graveyardCards how many graveyard cards its payment may name
     */
    public record PayableCost(CostKey key, String label, Object cost, CostAction action, int count,
                              Takes permanents, Takes handCards, Takes graveyardCards) {

        public PayableCost {
            Objects.requireNonNull(key, "key");
            Objects.requireNonNull(action, "action");
            Objects.requireNonNull(permanents, "permanents");
            Objects.requireNonNull(handCards, "handCards");
            Objects.requireNonNull(graveyardCards, "graveyardCards");
        }
    }

    /**
     * The choices of a cast that decide which costs it has (CR 601.2b): the alternative cost it pays
     * ({@code alternativeCost}: the one it names, or the only one a forced cast pays; {@code null} when none), where it
     * is cast from with the permission it uses ({@code source}: {@code null} for a cast from hand or the command zone),
     * whether it announces its kicker and its buyback, and the payments of its repeatable costs it announces, one entry
     * per payment ({@code repeatedPayments}: {@code null} offers every payment option, as a view does).
     */
    public record CastChoices(HandAlternativeCost alternativeCost, CastSource source, boolean kicked, boolean buyback,
                              List<String> repeatedPayments) {

        public CastChoices {
            repeatedPayments = repeatedPayments == null ? null : List.copyOf(repeatedPayments);
        }

        /** The choices of a cast announcing no repeatable cost's payment. */
        public CastChoices(HandAlternativeCost alternativeCost, CastSource source, boolean kicked,
                           boolean buyback) {
            this(alternativeCost, source, kicked, buyback, List.of());
        }

        /**
         * The choices of a cast that might be made: the alternative cost or the source named, every optional cost
         * announced and every repeatable payment option offered, as a view offers each cost a cast could name objects
         * for.
         */
        public static CastChoices offering(HandAlternativeCost alternativeCost, CastSource source) {
            return new CastChoices(alternativeCost, source, true, true, null);
        }
    }

    /**
     * The costs {@code playerId}'s cast of {@code face}, the face or Adventure being cast, may name objects for, with
     * {@code choices}: those of the spell's own additional costs ({@link #additionalCosts}), of its kicker and buyback
     * when announced and of its repeatable costs' payments ({@link #optionalCosts}), those a permanent imposes on it
     * and those of its casualty, conspire and splice ({@link #imposedAndKeywordCosts}), of the alternative cost it pays
     * ({@link #alternativeCostParts}) and of the permission it uses.
     */
    public List<PayableCost> payableCosts(GameData gameData, UUID playerId, Card face, CastChoices choices) {
        List<PayableCost> costs = new ArrayList<>(additionalCosts(gameData, playerId, face));
        costs.addAll(optionalCosts(gameData, face, choices.kicked(), choices.buyback(),
                choices.repeatedPayments()));
        costs.addAll(imposedAndKeywordCosts(gameData, playerId, face, choices.source() != null
                ? choices.source().zone() : gameData.castingSourceZone(playerId)));
        if (choices.alternativeCost() != null) {
            costs.addAll(alternativeCostParts(choices.alternativeCost()));
        }
        if (choices.source() != null) {
            costs.addAll(permissionCosts(gameData, playerId, face, choices.source()));
        }
        return List.copyOf(costs);
    }

    /**
     * The costs of {@code face}'s own additional costs a cast names objects for, as {@code playerId} would cast it
     * ({@link #additionalCostParts}): those of its card and those granted to it (a granted delve), read as the cast
     * reads them.
     */
    public List<PayableCost> additionalCosts(GameData gameData, UUID playerId, Card face) {
        if (face == null) {
            return List.of();
        }
        return additionalCostParts(additionalSpellCostService.peek(gameData, playerId, face).extractedCosts(), face);
    }

    /**
     * The {@link CostKey.Group#ADDITIONAL} parts of a spell whose own additional costs are {@code costs}, in the
     * spell's order with those granted to it after its own (as {@link AdditionalSpellCostService.ExtractedCosts}
     * lists them), for the cast of {@code face}: each cost that takes objects under the key of its position among
     * {@code costs}, the sides of an "[A] or [B]" cost that take objects under its position with the side's
     * {@code alternative}, and then the creatures {@code face} may sacrifice, or the permanents it may remove counters
     * from, to reduce its cost, and the object it may behold instead of paying more mana, and last the costs inside the modes of a modal spell whose caster chooses its modes,
     * mode by mode, whichever modes a cast chooses (a cast of other modes doesn't pay them). A side of an "[A] or [B]"
     * cost that takes no object, its life or its mana ({@link CostAction#PAY_LIFE}, {@link CostAction#PAY_MANA}), is
     * listed too, taking nothing, so a payment keyed to it announces it (CR 601.2b): a life-or-mana cost's two sides
     * among them, the spell's own and those a permanent adds. Any other mana, life, choices and costs that take every
     * object of a kind take no objects a payment names and have no part; their positions still count.
     *
     * <p>Each part takes the kind of objects, and how many of each, the cost's validator and payer read
     * ({@link AdditionalSlot}).
     */
    public static List<PayableCost> additionalCostParts(List<CardEffect> costs, Card face) {
        List<PayableCost> parts = new ArrayList<>();
        for (int position = 0; position < costs.size(); position++) {
            CardEffect cost = costs.get(position);
            if (cost instanceof AnyOfCost anyOf) {
                for (int side = 0; side < anyOf.alternatives().size(); side++) {
                    PayableCost part = additionalPart(CostKey.alternative(CostKey.Group.ADDITIONAL, position, side),
                            anyOf.alternatives().get(side), AdditionalSpellCostService.alternativeLabel(
                                    anyOf.alternatives().get(side)));
                    if (part != null) {
                        parts.add(part);
                    }
                }
                continue;
            }
            PayableCost part = additionalPart(CostKey.additional(position), cost, null);
            if (part != null) {
                parts.add(part);
            }
        }
        int position = costs.size();
        for (CardEffect effect : face == null ? List.<CardEffect>of() : face.getStaticEffects()) {
            if (effect instanceof SacrificeCreaturesForCostReductionEffect) {
                parts.add(permanentsPart(CostKey.additional(position++), "Sacrifice creatures to reduce the cost",
                        effect, CostAction.SACRIFICE, 0, Takes.ANY));
            } else if (effect instanceof RemoveCountersForCostReductionEffect) {
                parts.add(permanentsPart(CostKey.additional(position++), "Remove counters to reduce the cost", effect,
                        CostAction.REMOVE_COUNTERS, 0, Takes.ANY));
            } else if (beholdInsteadOfMana(effect) instanceof IncreaseOwnCastCostUnlessRevealSubtypeEffect behold) {
                parts.add(new PayableCost(CostKey.additional(position++),
                        "Behold a " + behold.subtype().name().toLowerCase(java.util.Locale.ROOT), effect,
                        CostAction.BEHOLD, 1, Takes.ONE, Takes.ONE, Takes.NONE));
            }
        }
        for (CardEffect effect : face == null ? List.<CardEffect>of() : face.getSpellEffects()) {
            if (!(effect instanceof ChooseOneEffect modal) || !modal.chosenByCaster()) {
                continue;
            }
            for (ChooseOneEffect.ChooseOneOption mode : modal.options()) {
                for (CardEffect modeEffect : mode.effectsForSelection()) {
                    if (modeEffect instanceof CostEffect) {
                        PayableCost part = additionalPart(CostKey.additional(position++), modeEffect, null);
                        if (part != null) {
                            parts.add(part);
                        }
                    }
                }
            }
        }
        return List.copyOf(parts);
    }

    /**
     * {@code effect}, unwrapped from a condition, when it is a "behold a [subtype] or pay {N}" cost whose caster names
     * the object beheld ({@link IncreaseOwnCastCostUnlessRevealSubtypeEffect#explicitSelection}); else {@code null}.
     */
    private static IncreaseOwnCastCostUnlessRevealSubtypeEffect beholdInsteadOfMana(CardEffect effect) {
        CardEffect unwrapped = effect instanceof ConditionalEffect conditional ? conditional.wrapped() : effect;
        return unwrapped instanceof IncreaseOwnCastCostUnlessRevealSubtypeEffect behold && behold.explicitSelection()
                ? behold : null;
    }

    private static PayableCost additionalPart(CostKey key, CardEffect cost, String sideLabel) {
        return switch (cost) {
            case SacrificePermanentCost sacrifice when sacrifice.allForm() -> null;
            case SacrificePermanentCost sacrifice when !sacrifice.multiple() -> permanentsPart(key,
                    label(sideLabel, "Sacrifice " + sacrifice.description()), cost, CostAction.SACRIFICE, 1,
                    Takes.ONE);
            case SacrificePermanentCost sacrifice -> permanentsPart(key,
                    label(sideLabel, "Sacrifice " + sacrifice.description()), cost, CostAction.SACRIFICE,
                    sacrifice.exactCount() ? sacrifice.count() : 0, Takes.ANY);
            case CasualtyCost ignored -> permanentsPart(key, "Sacrifice a creature for casualty", cost,
                    CostAction.SACRIFICE, 1, Takes.ONE);
            case ExilePermanentCost exile -> permanentsPart(key, "Exile " + exile.description(), cost,
                    CostAction.EXILE_PERMANENT, 1, Takes.ONE);
            case ReturnPermanentToHandCost returned -> permanentsPart(key, "Return " + returned.description(), cost,
                    CostAction.RETURN_TO_HAND, returned.anyNumber() ? 0 : 1,
                    returned.anyNumber() ? Takes.ANY : Takes.ONE);
            case PutCounterOnControlledCreatureCost ignored -> permanentsPart(key,
                    label(sideLabel, "Put counters on a creature you control"), cost, CostAction.PUT_COUNTERS, 1,
                    Takes.ONE);
            case EscalateCost escalate when escalate.sacrifices() -> permanentsPart(key,
                    "Sacrifice for each mode beyond the first", cost, CostAction.SACRIFICE, 0, Takes.ANY);
            case EscalateCost escalate when escalate.taps() -> permanentsPart(key,
                    "Tap for each mode beyond the first", cost, CostAction.TAP, 0, Takes.ANY);
            case EscalateCost escalate when escalate.discards() -> new PayableCost(key,
                    "Discard for each mode beyond the first", cost, CostAction.DISCARD, 0, Takes.NONE, Takes.ANY,
                    Takes.NONE);
            case TapMultiplePermanentsCost ignored -> permanentsPart(key, label(sideLabel, "Tap untapped permanents"),
                    cost, CostAction.TAP, 0, Takes.ANY);
            case TapAnyNumberOfPermanentsCost ignored -> permanentsPart(key, "Tap any number of untapped permanents",
                    cost, CostAction.TAP, 0, Takes.ANY);
            case TapCreaturesForManaCost ignored -> permanentsPart(key, "Tap untapped creatures", cost,
                    CostAction.TAP, 0, Takes.ANY);
            case TeamworkCost ignored -> permanentsPart(key, "Tap untapped creatures for teamwork", cost,
                    CostAction.TAP, 0, Takes.ANY);
            case WaterbendCost ignored -> permanentsPart(key, "Tap artifacts and creatures to waterbend", cost,
                    CostAction.TAP, 0, Takes.ANY);
            case ExileCardFromHandCost exile when exile.anyNumberForm() -> new PayableCost(key,
                    "Exile cards from your hand", cost, CostAction.EXILE_FROM_HAND, 0, Takes.NONE, Takes.ANY,
                    Takes.NONE);
            case ExileCardsFromGraveyardCost exile -> graveyardCards(key,
                    label(sideLabel, "Exile cards from your graveyard"), cost,
                    exile.exactFromYourGraveyard() ? exile.count() : 0);
            case CollectEvidenceCost evidence -> graveyardCards(key,
                    "Collect evidence " + evidence.minimumManaValue(), cost, 0);
            case DelveCost ignored -> graveyardCards(key, "Exile cards from your graveyard for delve", cost, 0);
            case DiscardCardTypeCost discard -> new PayableCost(key, label(sideLabel,
                    discard.count() == 1 ? "Discard a card" : "Discard " + discard.count() + " cards"), cost,
                    CostAction.DISCARD, discard.count(), Takes.NONE, discard.count() == 1 ? Takes.ONE : Takes.ANY,
                    Takes.NONE);
            case DiscardXCardsCost ignored -> new PayableCost(key, "Discard X cards", cost, CostAction.DISCARD, 0,
                    Takes.NONE, Takes.ANY, Takes.NONE);
            case RevealCardFromHandCost ignored -> new PayableCost(key, "Reveal a card from your hand", cost,
                    CostAction.REVEAL, 1, Takes.NONE, Takes.ONE, Takes.NONE);
            case BeholdAndExileCost behold -> new PayableCost(key,
                    "Behold a " + behold.subtype().name().toLowerCase(java.util.Locale.ROOT), cost,
                    CostAction.BEHOLD, 1, Takes.ONE, Takes.ONE, Takes.NONE);
            case ChooseCreatureOrRevealCreatureCardCost ignored -> new PayableCost(key,
                    "Choose a creature you control or reveal a creature card", cost, CostAction.BEHOLD, 1, Takes.ONE,
                    Takes.ONE, Takes.NONE);
            case BeholdCost ignored -> new PayableCost(key, "Behold", cost, CostAction.BEHOLD, 0, Takes.ANY, Takes.ANY,
                    Takes.NONE);
            case ForageCost ignored -> new PayableCost(key, label(sideLabel, "Forage"), cost, CostAction.FORAGE, 0,
                    Takes.ONE, Takes.NONE, Takes.ANY);
            case PayLifeCost ignored when key.choosesAlternative() -> new PayableCost(key, sideLabel, cost,
                    CostAction.PAY_LIFE, 0, Takes.NONE, Takes.NONE, Takes.NONE);
            case PayManaCost ignored when key.choosesAlternative() -> new PayableCost(key, sideLabel, cost,
                    CostAction.PAY_MANA, 0, Takes.NONE, Takes.NONE, Takes.NONE);
            default -> null;
        };
    }

    private static String label(String sideLabel, String label) {
        return sideLabel != null ? sideLabel : label;
    }

    private static PayableCost permanentsPart(CostKey key, String label, Object cost, CostAction action, int count,
                                              Takes permanents) {
        return new PayableCost(key, label, cost, action, count, permanents, Takes.NONE, Takes.NONE);
    }

    /**
     * Where the objects an {@link CostKey.Group#ADDITIONAL} part's payment names go in the cost selection the spell's
     * own additional costs' validators and payers read
     * ({@link AdditionalSpellCostService.CostSelection}): the one permanent of a single-permanent cost (a sacrifice,
     * exile, return, blight, casualty or a forage's Food), the permanents of a cost that takes several (several
     * sacrifices, taps or returns, escalate's, a cost reduction's), the one hand card of a single discard or reveal,
     * the hand cards of a cost that takes several, the graveyard cards, and a behold's one object or several.
     */
    public enum AdditionalSlot {
        PERMANENT, PERMANENTS, HAND_CARD, HAND_CARDS, GRAVEYARD_CARDS, BEHOLD, BEHOLD_SELECTION
    }

    /**
     * The objects payments name for a spell's own additional costs, joined per {@link AdditionalSlot} across the
     * parts that read each, and the sides of the spell's "[A] or [B]" additional costs they announce ({@code sides}:
     * each such cost's position among the spell's additional costs to the side announced, a cost no payment announces
     * a side of left out). A list no named part fills is empty, save {@code graveyardCards}, which is {@code null}
     * when no part taking graveyard cards is named.
     */
    public record AdditionalCostObjects(UUID permanent, List<UUID> permanents, Integer handCard,
                                        List<Integer> handCards, List<Integer> graveyardCards,
                                        UUID beholdPermanent, Integer beholdHandCard, List<UUID> beholdPermanents,
                                        List<Integer> beholdHandCards, Map<Integer, Integer> sides) {

        /** No objects named and no side announced. */
        public static final AdditionalCostObjects NONE = new AdditionalCostObjects(null, List.of(), null, List.of(),
                null, null, null, List.of(), List.of(), Map.of());

        public AdditionalCostObjects {
            sides = Map.copyOf(sides);
        }
    }

    /** The slot the objects of {@code part}'s payment of the kind {@code takes} describes go to. */
    private static AdditionalSlot slotOf(PayableCost part, Takes takes, AdditionalSlot one, AdditionalSlot several) {
        if (part.action() == CostAction.BEHOLD) {
            return takes == Takes.ONE ? AdditionalSlot.BEHOLD : AdditionalSlot.BEHOLD_SELECTION;
        }
        return takes == Takes.ONE ? one : several;
    }

    /** Whether {@code part} reads objects into {@code slot}. */
    public static boolean fills(PayableCost part, AdditionalSlot slot) {
        return part.permanents() != Takes.NONE
                && slotOf(part, part.permanents(), AdditionalSlot.PERMANENT, AdditionalSlot.PERMANENTS) == slot
                || part.handCards() != Takes.NONE
                && slotOf(part, part.handCards(), AdditionalSlot.HAND_CARD, AdditionalSlot.HAND_CARDS) == slot
                || part.graveyardCards() != Takes.NONE && slot == AdditionalSlot.GRAVEYARD_CARDS;
    }

    /**
     * The objects {@code payments} name for the {@link CostKey.Group#ADDITIONAL} parts among {@code parts}, joined
     * per slot, and the "[A] or [B]" sides they announce (CR 601.2b): a payment keyed to a side announces it whether
     * or not it names objects, so the side that takes none (life, mana) is announced by a payment naming nothing. A
     * payment naming nothing for any other part names no object of that part, as no payment does.
     *
     * @throws IllegalStateException when they announce two sides of one "[A] or [B]" cost, or name objects for two
     *                               parts that each take the one object of the same slot
     */
    public static AdditionalCostObjects additionalObjects(List<PayableCost> parts, List<CostPayment> payments) {
        UUID permanent = null;
        Integer handCard = null;
        UUID beholdPermanent = null;
        Integer beholdHandCard = null;
        List<UUID> permanents = new ArrayList<>();
        List<Integer> handCards = new ArrayList<>();
        List<Integer> graveyardCards = null;
        List<UUID> beholdPermanents = new ArrayList<>();
        List<Integer> beholdHandCards = new ArrayList<>();
        Map<Integer, Integer> sides = new LinkedHashMap<>();
        Set<CostKey> read = new java.util.HashSet<>();
        for (PayableCost part : parts) {
            CostPayment payment = part.key().group() == CostKey.Group.ADDITIONAL && read.add(part.key())
                    ? CostPayment.find(payments, part.key()) : null;
            if (payment == null) {
                continue;
            }
            if (part.key().choosesAlternative()) {
                Integer announced = sides.putIfAbsent(part.key().part(), part.key().alternative());
                if (announced != null && announced != part.key().alternative()) {
                    throw new IllegalStateException("Choose only one additional cost payment");
                }
            }
            for (UUID id : payment.permanentIds()) {
                switch (slotOf(part, part.permanents(), AdditionalSlot.PERMANENT, AdditionalSlot.PERMANENTS)) {
                    case PERMANENT -> permanent = single(permanent, id);
                    case BEHOLD -> beholdPermanent = single(beholdPermanent, id);
                    case BEHOLD_SELECTION -> beholdPermanents.add(id);
                    default -> permanents.add(id);
                }
            }
            for (Integer index : payment.handCardIndices()) {
                switch (slotOf(part, part.handCards(), AdditionalSlot.HAND_CARD, AdditionalSlot.HAND_CARDS)) {
                    case HAND_CARD -> handCard = single(handCard, index);
                    case BEHOLD -> beholdHandCard = single(beholdHandCard, index);
                    case BEHOLD_SELECTION -> beholdHandCards.add(index);
                    default -> handCards.add(index);
                }
            }
            if (!payment.graveyardCardIndices().isEmpty()) {
                if (graveyardCards == null) {
                    graveyardCards = new ArrayList<>();
                }
                graveyardCards.addAll(payment.graveyardCardIndices());
            }
        }
        return new AdditionalCostObjects(permanent, List.copyOf(permanents), handCard, List.copyOf(handCards),
                graveyardCards == null ? null : List.copyOf(graveyardCards), beholdPermanent, beholdHandCard,
                List.copyOf(beholdPermanents), List.copyOf(beholdHandCards), sides);
    }

    /**
     * The key of the part among {@code parts} whose cost is {@code cost} itself, such as one side of an "[A] or [B]"
     * cost of the card, or {@code null} when none is: how a caller holding a cost of the card names the part that
     * pays it, a cost a permanent adds to the spell being another object.
     */
    public static CostKey keyOf(List<PayableCost> parts, Object cost) {
        return parts.stream().filter(part -> part.cost() == cost).map(PayableCost::key).findFirst().orElse(null);
    }

    private static <T> T single(T named, T added) {
        if (named != null) {
            throw new IllegalStateException("The spell's additional costs take only one such object");
        }
        return added;
    }

    /**
     * The key of the first {@link CostKey.Group#ADDITIONAL} part among {@code parts} that reads objects into
     * {@code slot}, or {@code null} when none does: how a caller holding a cost's objects by slot (the AI's cast
     * planning) names the part they pay.
     */
    public static CostKey additionalKey(List<PayableCost> parts, AdditionalSlot slot) {
        return parts.stream().filter(part -> part.key().group() == CostKey.Group.ADDITIONAL && fills(part, slot))
                .map(PayableCost::key).findFirst().orElse(null);
    }

    /**
     * The payment of {@code permanentIds}, {@code handCardIndices} and {@code graveyardCardIndices}, objects picked
     * for {@code slot} of a spell's own additional costs, keyed to the part {@link #additionalKey} finds;
     * {@code null} when it names nothing or no part reads the slot. A {@code null} list names nothing.
     */
    public static CostPayment additionalPayment(List<PayableCost> parts, AdditionalSlot slot,
                                                List<UUID> permanentIds, List<Integer> handCardIndices,
                                                List<Integer> graveyardCardIndices) {
        CostKey key = additionalKey(parts, slot);
        CostPayment payment = key == null ? null
                : CostPayment.of(key, permanentIds, handCardIndices, graveyardCardIndices);
        return payment == null || payment.isEmpty() ? null : payment;
    }

    /**
     * The costs of {@code face}'s optional costs a cast names objects for, each group's parts in order and counted
     * among the parts of their group that take objects:
     * <ul>
     *   <li>{@link CostKey.Group#KICKER}, when {@code kicked}: the kicker's sacrifice, tap, return, discard and forage
     *       (CR 702.33a, 701.61a), of its own kicker or a perpetually granted offspring's ({@link GameData#kickerOf});</li>
     *   <li>{@link CostKey.Group#BUYBACK}, when {@code buyback}: its sacrifice and its chosen discards (CR 702.27a);
     *       a random discard names none;</li>
     *   <li>{@link CostKey.Group#REPEATED}: one part per payment option of its repeatable costs (squad, CR 702.157a),
     *       at the option's position among them as the card view offers them, for an option whose payments take hand
     *       or graveyard cards and that {@code repeatedPayments} pays (every one when it is {@code null}), its count
     *       the cards a payment takes times the payments announced.</li>
     * </ul>
     */
    public List<PayableCost> optionalCosts(GameData gameData, Card face, boolean kicked, boolean buyback,
                                           List<String> repeatedPayments) {
        if (face == null) {
            return List.of();
        }
        List<PayableCost> costs = new ArrayList<>();
        KickerEffect kicker = kicked ? gameData.kickerOf(face) : null;
        if (kicker != null) {
            costs.addAll(kickerCosts(kicker));
        }
        BuybackEffect buybackEffect = buyback ? buybackOf(face) : null;
        if (buybackEffect != null) {
            costs.addAll(buybackCosts(buybackEffect));
        }
        costs.addAll(repeatedCosts(gameData, face, repeatedPayments));
        return List.copyOf(costs);
    }

    private static List<PayableCost> kickerCosts(KickerEffect kicker) {
        List<PayableCost> parts = new ArrayList<>();
        if (kicker.hasSacrificeCost()) {
            int count = Math.max(1, kicker.sacrificeCount());
            parts.add(permanents(CostKey.kicker(parts.size()), "Sacrifice " + kicker.sacrificeDescription(), kicker,
                    CostAction.SACRIFICE, count));
        }
        if (kicker.hasTapCost()) {
            parts.add(permanents(CostKey.kicker(parts.size()), "Tap " + kicker.tapDescription(), kicker,
                    CostAction.TAP, 1));
        }
        if (kicker.hasReturnCost()) {
            parts.add(permanents(CostKey.kicker(parts.size()), "Return " + kicker.returnDescription(), kicker,
                    CostAction.RETURN_TO_HAND, 1));
        }
        if (kicker.hasDiscardCost()) {
            parts.add(new PayableCost(CostKey.kicker(parts.size()), "Discard " + kicker.discardDescription(), kicker,
                    CostAction.DISCARD, 1, Takes.NONE, Takes.ONE, Takes.NONE));
        }
        if (kicker.hasForageCost()) {
            parts.add(new PayableCost(CostKey.kicker(parts.size()), "Forage", kicker, CostAction.FORAGE, 0,
                    Takes.ONE, Takes.NONE, Takes.ANY));
        }
        return parts;
    }

    private static List<PayableCost> buybackCosts(BuybackEffect buyback) {
        List<PayableCost> parts = new ArrayList<>();
        if (buyback.hasSacrificeCost()) {
            parts.add(permanents(CostKey.buyback(parts.size()), "Sacrifice " + buyback.sacrificeDescription(),
                    buyback, CostAction.SACRIFICE, buyback.sacrificeCount()));
        }
        if (buyback.hasDiscardCost() && !buyback.hasRandomDiscardCost()) {
            int count = buyback.discardCount();
            parts.add(new PayableCost(CostKey.buyback(parts.size()),
                    count == 1 ? "Discard a card" : "Discard " + count + " cards", buyback, CostAction.DISCARD, count,
                    Takes.NONE, count == 1 ? Takes.ONE : Takes.ANY, Takes.NONE));
        }
        return parts;
    }

    /**
     * The {@link CostKey.Group#REPEATED} parts of {@code face}'s repeatable costs, its printed ones then those
     * perpetually granted to it, their payment options merged as the card view offers them: one option per mana cost
     * and the cards each payment takes.
     */
    private static List<PayableCost> repeatedCosts(GameData gameData, Card face, List<String> repeatedPayments) {
        List<RepeatableAdditionalManaCost> costs = new ArrayList<>();
        face.getCastingCosts().stream().filter(RepeatableAdditionalManaCost.class::isInstance)
                .map(RepeatableAdditionalManaCost.class::cast).forEach(costs::add);
        for (CardEffect effect : gameData.perpetualStaticEffects(face.getId())) {
            if (effect instanceof RepeatableAdditionalManaCost repeatable) {
                costs.add(repeatable);
            }
        }
        if (costs.isEmpty()) {
            return List.of();
        }
        Map<List<Object>, RepeatedOption> merged = new LinkedHashMap<>();
        for (RepeatableAdditionalManaCost cost : costs) {
            for (RepeatableAdditionalManaCost.PaymentOption option : cost.paymentOptions()) {
                merged.merge(List.of(option.manaCost(), cost.repeatedGraveyardCardCount(),
                                cost.repeatedHandCardCount()),
                        new RepeatedOption(option.manaCost(), option.maxPayments(), cost.repeatedGraveyardCardCount(),
                                cost.repeatedHandCardCount()),
                        (first, added) -> new RepeatedOption(first.manaCost(),
                                (int) Math.min(Integer.MAX_VALUE, (long) first.maxPayments() + added.maxPayments()),
                                first.graveyardCardsPerPayment(), first.handCardsPerPayment()));
            }
        }
        List<RepeatedOption> options = List.copyOf(merged.values());
        int[] payments = new int[options.size()];
        for (String payment : repeatedPayments == null ? List.<String>of() : repeatedPayments) {
            for (int i = 0; i < options.size(); i++) {
                if (options.get(i).manaCost().equals(payment) && payments[i] < options.get(i).maxPayments()) {
                    payments[i]++;
                    break;
                }
            }
        }
        List<PayableCost> parts = new ArrayList<>();
        for (int i = 0; i < options.size(); i++) {
            RepeatedOption option = options.get(i);
            if (option.graveyardCardsPerPayment() == 0 && option.handCardsPerPayment() == 0
                    || repeatedPayments != null && payments[i] == 0) {
                continue;
            }
            CostKey key = CostKey.repeated(i);
            if (option.graveyardCardsPerPayment() > 0) {
                parts.add(new PayableCost(key, "Exile " + option.graveyardCardsPerPayment()
                        + " cards from your graveyard for each payment", option, CostAction.EXILE_FROM_GRAVEYARD,
                        option.graveyardCardsPerPayment() * payments[i], Takes.NONE,
                        option.handCardsPerPayment() > 0 ? Takes.ANY : Takes.NONE, Takes.ANY));
            } else {
                parts.add(new PayableCost(key, "Discard " + option.handCardsPerPayment()
                        + " card" + (option.handCardsPerPayment() == 1 ? "" : "s") + " for each payment", option,
                        CostAction.DISCARD, option.handCardsPerPayment() * payments[i], Takes.NONE, Takes.ANY,
                        Takes.NONE));
            }
        }
        return parts;
    }

    /**
     * One payment option of a card's repeatable costs: its mana cost, how many times it may be paid, and the
     * graveyard and hand cards each payment takes.
     */
    public record RepeatedOption(String manaCost, int maxPayments, int graveyardCardsPerPayment,
                                 int handCardsPerPayment) {
    }

    /** {@code face}'s buyback (CR 702.27a), {@code null} when it has none. */
    static BuybackEffect buybackOf(Card face) {
        for (CardEffect effect : face.getStaticEffects()) {
            if (effect instanceof BuybackEffect buyback) {
                return buyback;
            }
        }
        return null;
    }

    /**
     * The costs {@code playerId}'s cast of {@code face} from {@code zone} may pay that neither its card's own costs nor
     * the way it is cast list, each group's parts in order:
     * <ul>
     *   <li>{@link CostKey.Group#IMPOSED}: the sacrifice tax a permanent imposes on it, one sacrifice per mana symbol
     *       of a color (Drought), as one part asking for every sacrifice ({@link #IMPOSED_SACRIFICE});</li>
     *   <li>{@link CostKey.Group#CASUALTY}: one part per casualty instance a permanent or a perpetual effect grants
     *       it for a cast from {@code zone}, each sacrificing one creature of at least its power, paid separately
     *       (CR 702.153a, 702.153b); the card's own casualty is one of its own additional costs;</li>
     *   <li>{@link CostKey.Group#CONSPIRE}: one part per conspire instance, its own or one granted to it, each
     *       tapping two untapped creatures that share a color with it, paid separately (CR 702.78a, 702.78b);</li>
     *   <li>{@link CostKey.Group#SPLICE}, when it is an instant or sorcery: the cards revealed from hand to splice
     *       onto it ({@link #SPLICE_REVEAL}), each of which the cast checks can be spliced onto it, then one part per
     *       thing the splice costs of the other cards in its caster's hand that can be spliced onto it do with
     *       permanents (sacrifice, tap, return), each taking the permanents of every revealed card's cost that does
     *       it, in the order the cards are revealed (CR 702.47a).</li>
     * </ul>
     */
    public List<PayableCost> imposedAndKeywordCosts(GameData gameData, UUID playerId, Card face, Zone zone) {
        if (face == null) {
            return List.of();
        }
        List<PayableCost> costs = new ArrayList<>();
        CastingCostService.ImposedSacrificeRequirement imposed =
                castingCostService.getImposedSacrificeRequirementForSpell(gameData, face);
        if (imposed != null && !imposed.isEmpty()) {
            costs.add(permanents(IMPOSED_SACRIFICE, imposed.count() == 1 ? "Sacrifice " + imposed.description()
                            : "Sacrifice " + imposed.count() + " permanents, each " + imposed.description(),
                    imposed, CostAction.SACRIFICE, imposed.count()));
        }
        List<Integer> casualties = castingCostService.spellCastingAbilityGrantValues(gameData, playerId, face,
                Keyword.CASUALTY, zone);
        for (int i = 0; i < casualties.size(); i++) {
            int power = casualties.get(i);
            costs.add(permanents(CostKey.of(CostKey.Group.CASUALTY, i), "Casualty " + power
                    + ": sacrifice a creature with power " + power + " or greater", new CasualtyCost(power),
                    CostAction.SACRIFICE, 1));
        }
        int conspires = (face.getKeywords().contains(Keyword.CONSPIRE) ? 1 : 0)
                + castingCostService.spellCastingAbilityGrantValues(gameData, playerId, face, Keyword.CONSPIRE,
                Zone.HAND).size();
        for (int i = 0; i < conspires; i++) {
            costs.add(permanents(CostKey.of(CostKey.Group.CONSPIRE, i),
                    "Conspire: tap two untapped creatures you control that share a color with it", new ConspireTap(),
                    CostAction.TAP, 2));
        }
        costs.addAll(spliceCosts(gameData, playerId, face));
        return List.copyOf(costs);
    }

    private static List<PayableCost> spliceCosts(GameData gameData, UUID playerId, Card face) {
        if (!face.hasType(CardType.INSTANT) && !face.hasType(CardType.SORCERY)) {
            return List.of();
        }
        List<SpliceEffect> splices = new ArrayList<>();
        for (Card handCard : gameData.playerHands.getOrDefault(playerId, List.of())) {
            if (handCard.getId().equals(face.getId()) || handCard.getBackFaceCard() != null
                    && handCard.getBackFaceCard().getId().equals(face.getId())) {
                continue;
            }
            handCard.getStaticEffects().stream().filter(SpliceEffect.class::isInstance).map(SpliceEffect.class::cast)
                    .filter(splice -> splice.appliesTo(face)).findFirst().ifPresent(splices::add);
        }
        List<PayableCost> parts = new ArrayList<>();
        parts.add(new PayableCost(SPLICE_REVEAL, "Reveal cards to splice onto it", new SpliceReveal(),
                CostAction.REVEAL, 0, Takes.NONE, Takes.ANY, Takes.NONE));
        for (CostAction action : SPLICE_PERMANENT_ACTIONS) {
            if (splices.stream().flatMap(splice -> splice.costs().stream())
                    .anyMatch(cost -> splicePermanentAction(cost) == action)) {
                parts.add(permanents(CostKey.of(CostKey.Group.SPLICE, parts.size()), switch (action) {
                    case SACRIFICE -> "Sacrifice permanents for splice costs";
                    case TAP -> "Tap permanents for splice costs";
                    default -> "Return permanents for splice costs";
                }, new SpliceCostPermanents(action), action, 0));
            }
        }
        return parts;
    }

    /** What a splice cost component does with permanents, or {@code null} when it takes none. */
    private static CostAction splicePermanentAction(CastingCost cost) {
        return switch (cost) {
            case SacrificePermanentsCost ignored -> CostAction.SACRIFICE;
            case TapUntappedPermanentsCost ignored -> CostAction.TAP;
            case ReturnPermanentsCost ignored -> CostAction.RETURN_TO_HAND;
            default -> null;
        };
    }

    private static int splicePermanentCount(CastingCost cost) {
        return switch (cost) {
            case SacrificePermanentsCost sacrifice -> sacrifice.count();
            case TapUntappedPermanentsCost tap -> tap.count();
            case ReturnPermanentsCost returned -> returned.count();
            default -> 0;
        };
    }

    /**
     * The permanents {@code payments} name for the splice costs {@code spliced}, the costs of the revealed cards in the
     * order they are revealed, in the order those costs take them: each sacrifice, tap or return component takes its
     * count from the {@code SPLICE} part among {@code parts} that does what it does.
     *
     * @throws IllegalStateException when a part names more or fewer permanents than the components doing what it does
     *                               take, naming {@code hostName}
     */
    public static List<UUID> splicePermanents(List<PayableCost> parts, List<CostPayment> payments,
                                              List<SpliceEffect> spliced, String hostName) {
        Map<CostAction, List<UUID>> named = new LinkedHashMap<>();
        for (PayableCost part : parts) {
            if (part.key().group() == CostKey.Group.SPLICE && part.cost() instanceof SpliceCostPermanents) {
                named.put(part.action(), CostPayment.findOrEmpty(payments, part.key()).permanentIds());
            }
        }
        Map<CostAction, Integer> taken = new LinkedHashMap<>();
        List<UUID> ordered = new ArrayList<>();
        int required = 0;
        int requiredSacrifices = 0;
        for (SpliceEffect splice : spliced) {
            for (CastingCost cost : splice.costs()) {
                CostAction action = splicePermanentAction(cost);
                if (action == null) {
                    continue;
                }
                int count = splicePermanentCount(cost);
                required += count;
                requiredSacrifices += action == CostAction.SACRIFICE ? count : 0;
                List<UUID> ids = named.getOrDefault(action, List.of());
                int from = taken.getOrDefault(action, 0);
                ordered.addAll(ids.subList(Math.min(from, ids.size()), Math.min(from + count, ids.size())));
                taken.put(action, from + count);
            }
        }
        int namedCount = named.values().stream().mapToInt(List::size).sum();
        boolean fits = named.entrySet().stream()
                .allMatch(entry -> entry.getValue().size() == taken.getOrDefault(entry.getKey(), 0));
        if (namedCount != required || !fits) {
            throw new IllegalStateException(required > 0 && required == requiredSacrifices
                    ? "Must sacrifice " + required + " permanents for the splice cost of " + hostName
                    : "Must choose " + required + " permanents for the splice cost of " + hostName);
        }
        return List.copyOf(ordered);
    }

    /**
     * The payments of {@code permanents}, named for the splice costs {@code spliced} in the order those costs take
     * them, under the {@code SPLICE} parts among {@code parts} that do what each cost does: the payments
     * {@link #splicePermanents} reads back in that order. Permanents beyond what the costs take go to the last part
     * that takes any, or the first listed, for the cast to refuse.
     */
    public static List<CostPayment> splicePayments(List<PayableCost> parts, List<SpliceEffect> spliced,
                                                   List<UUID> permanents) {
        Map<CostAction, CostKey> keys = new LinkedHashMap<>();
        for (PayableCost part : parts) {
            if (part.key().group() == CostKey.Group.SPLICE && part.cost() instanceof SpliceCostPermanents) {
                keys.put(part.action(), part.key());
            }
        }
        if (permanents == null || permanents.isEmpty() || keys.isEmpty()) {
            return List.of();
        }
        Map<CostKey, List<UUID>> named = new LinkedHashMap<>();
        int next = 0;
        CostKey last = keys.values().iterator().next();
        for (SpliceEffect splice : spliced) {
            for (CastingCost cost : splice.costs()) {
                CostKey key = keys.get(splicePermanentAction(cost));
                if (key == null) {
                    continue;
                }
                for (int i = 0; i < splicePermanentCount(cost) && next < permanents.size(); i++) {
                    named.computeIfAbsent(key, ignored -> new ArrayList<>()).add(permanents.get(next++));
                }
                last = key;
            }
        }
        if (next < permanents.size()) {
            named.computeIfAbsent(last, ignored -> new ArrayList<>()).addAll(permanents.subList(next, permanents.size()));
        }
        return named.entrySet().stream().map(entry -> CostPayment.permanents(entry.getKey(), entry.getValue()))
                .toList();
    }

    /**
     * The objects the conspire instances {@code payments} pay name, one list per paid instance in the order of their
     * {@code CONSPIRE} parts (CR 702.78b).
     */
    public static List<List<UUID>> conspirePayments(List<CostPayment> payments) {
        return payments.stream().filter(payment -> payment.key().group() == CostKey.Group.CONSPIRE)
                .map(CostPayment::permanentIds).toList();
    }

    /**
     * The costs of {@code alternative}, an alternative cost a cast pays rather than the mana cost (CR 118.9a), that
     * take objects, in the order it lists them, each under the {@link CostKey.Group#ALTERNATIVE} key of its position
     * among them: its sacrifice (emerge's creature among them, CR 702.119a), tap and return of permanents, each
     * discard, the cards it exiles from hand (a pitch cost), a card it reveals from hand, a card it exiles from the
     * graveyard; then the graveyard cards collect evidence exiles when a permanent offers that rather than the mana
     * cost, and the artifacts and creatures a permission's waterbend {X} taps to cast an exiled card. Mana, life, the
     * whole hand revealed and the top cards of a graveyard take none and have no part.
     */
    public static List<PayableCost> alternativeCostParts(HandAlternativeCost alternative) {
        List<PayableCost> parts = new ArrayList<>();
        for (CastingCost cost : alternative.cast().costs()) {
            CostKey key = CostKey.alternativeCost(parts.size());
            PayableCost part = switch (cost) {
                case SacrificePermanentsCost sacrifice -> permanents(key, "Sacrifice " + count(sacrifice.count()),
                        cost, CostAction.SACRIFICE, sacrifice.count());
                case TapUntappedPermanentsCost tap -> permanents(key, "Tap " + count(tap.count()), cost,
                        CostAction.TAP, tap.count());
                case ReturnPermanentsCost returned -> permanents(key, "Return " + count(returned.count()), cost,
                        CostAction.RETURN_TO_HAND, returned.count());
                case DiscardCardCastingCost discard -> new PayableCost(key,
                        "Discard " + (discard.label() != null ? discard.label() : "a card"), cost,
                        CostAction.DISCARD, discard.count(), Takes.NONE, discard.count() == 1 ? Takes.ONE : Takes.ANY,
                        Takes.NONE);
                case ExileCardsFromHandCastingCost exile -> new PayableCost(key, "Exile " + exile.count() + " "
                        + (exile.label() != null ? exile.label() + " " : "") + (exile.count() == 1 ? "card" : "cards")
                        + " from your hand", cost, CostAction.EXILE_FROM_HAND, exile.count(), Takes.NONE,
                        exile.count() == 1 ? Takes.ONE : Takes.ANY, Takes.NONE);
                case RevealCardsFromHandCastingCost reveal when !reveal.revealEntireHand() -> new PayableCost(key,
                        "Reveal " + (reveal.label() != null ? reveal.label() + " card" : "a card"), cost,
                        CostAction.REVEAL, 1, Takes.NONE, Takes.ONE, Takes.NONE);
                case ExileCardFromGraveyardCastingCost exile -> new PayableCost(key,
                        "Exile " + (exile.label() != null ? exile.label() : "a card") + " from your graveyard", cost,
                        CostAction.EXILE_FROM_GRAVEYARD, 1, Takes.NONE, Takes.NONE, Takes.ONE);
                default -> null;
            };
            if (part != null) {
                parts.add(part);
            }
        }
        if (alternative.nonManaCost() instanceof CollectEvidenceCost evidence) {
            parts.add(graveyardCards(CostKey.alternativeCost(parts.size()), "Collect evidence " + evidence.minimumManaValue(),
                    evidence, 0));
        }
        if (alternative.source() == HandAlternativeCost.Source.EXILE_WATERBEND) {
            parts.add(new PayableCost(CostKey.alternativeCost(parts.size()), "Tap artifacts and creatures to waterbend",
                    alternative, CostAction.TAP, 0, Takes.ANY, Takes.NONE, Takes.NONE));
        }
        return List.copyOf(parts);
    }

    /**
     * The costs beyond its mana of the permission {@code playerId} casts {@code face} through from {@code source}, in
     * the order the permission lists them, each under the {@link CostKey.Group#PERMISSION} key of its position:
     * <ul>
     *   <li>from a graveyard, the permission {@code source} names: a flashback's sacrifices, taps, discards, graveyard
     *       exiles and counter removal (CR 702.34a); jump-start's or retrace's discard (CR 702.133a, 702.81a);
     *       harmonize's tapped creature (CR 702.180a); the card's own graveyard cast's sacrifices, exiled permanents,
     *       discards, graveyard exiles and counter removal; an effect's permission's escape exiles (CR 702.138a); the
     *       turn's play permission's forage, a Food or three graveyard cards (CR 701.61a); a filtered permission's
     *       additional costs and escape exiles;</li>
     *   <li>from the top of a library, the additional sacrifices of the permission that lets the card be cast there
     *       (Into the Pit) and its counter removal (Falco Spara);</li>
     *   <li>from exile, the counter removal of the permission the card was exiled with (Dawnhand Dissident).</li>
     * </ul>
     * A graveyard exile counts the caster's graveyard as it is once the card being cast has left it (CR 601.2a).
     */
    public List<PayableCost> permissionCosts(GameData gameData, UUID playerId, Card face, CastSource source) {
        return switch (source) {
            case CastSource.Graveyard graveyard -> graveyardPermissionCosts(gameData, playerId, graveyard);
            case CastSource.LibraryTop top -> libraryTopPermissionCosts(gameData, playerId, face, top.permissionId());
            case CastSource.Exile exile -> parts(castingPermissionService
                    .findAdditionalCounterCostFromSource(gameData, playerId, exile.cardId(), face).orElse(0) > 0
                    ? List.of(new CounterRemoval()) : List.of());
            default -> List.of();
        };
    }

    /**
     * Refuses the cast unless each of {@code payments} pays one of the costs {@link #payableCosts} lists for it and
     * names only the objects that cost takes, before anything is paid (CR 601.2h), and unless each object an
     * alternative cost's, a kicker's, a buyback's or a repeated payment's names pays no other cost: an object
     * sacrificed, returned, discarded or exiled for one cost has left for another, and one tapped for one cost can't be
     * tapped for another, so such a cast couldn't pay its total cost (CR 601.2h). A behold only looks at its object,
     * which may pay another cost too, and a permanent a kicker taps may be moved by a cost paid after it
     * ({@link #tapPaidBeforeMove}); a permanent an alternative cost taps pays no other cost, as no cost is known to be
     * paid after it that could still move it. An object named twice within one payment is refused by that cost's own
     * validator.
     *
     * @throws IllegalArgumentException naming the first payment that pays no listed cost, doesn't fit its cost or
     *                                  names an object another payment names
     */
    public void validate(GameData gameData, UUID playerId, Card face, CastChoices choices,
                         List<CostPayment> payments) {
        if (payments.isEmpty()) {
            return;
        }
        List<PayableCost> payable = face == null ? List.of() : payableCosts(gameData, playerId, face, choices);
        for (CostPayment payment : payments) {
            PayableCost cost = payable.stream().filter(listed -> listed.key().equals(payment.key()))
                    .findFirst()
                    .orElseThrow(() -> new IllegalArgumentException(
                            "The spell has no cost " + payment.key() + " to pay"));
            payment.requireFits(cost.permanents(), cost.handCards(), cost.graveyardCards());
        }
        for (CostPayment payment : payments) {
            if (EXCLUSIVE_GROUPS.contains(payment.key().group())) {
                requireNamedByNoOther(payment, payments, payable);
            }
        }
        additionalObjects(payable, payments);
    }

    private static void requireNamedByNoOther(CostPayment payment, List<CostPayment> payments,
                                              List<PayableCost> payable) {
        for (CostPayment other : payments) {
            if (other == payment || actionOf(other.key(), payable) == CostAction.BEHOLD
                    || tapPaidBeforeMove(payment, other, payable) || tapPaidBeforeMove(other, payment, payable)) {
                continue;
            }
            if (other.permanentIds().stream().anyMatch(payment.permanentIds()::contains)
                    || other.handCardIndices().stream().anyMatch(payment.handCardIndices()::contains)
                    || other.graveyardCardIndices().stream().anyMatch(payment.graveyardCardIndices()::contains)) {
                throw new IllegalArgumentException("The costs " + payment.key() + " and " + other.key()
                        + " can't both be paid with one object");
            }
        }
    }

    /**
     * Whether {@code tap} is a kicker's tap and {@code move} a cost that moves its objects and is paid after the
     * kicker, so one permanent can be tapped for the one and then sacrificed, exiled or returned for the other, the
     * costs being paid in that order (CR 601.2h): a buyback's or a repeated payment's, a permission's or the spell's
     * own additional cost's move, a casualty or an imposed sacrifice. An alternative cost is paid before the kicker,
     * and conspire and splice may tap, so a permanent the kicker taps can't pay them.
     */
    private static boolean tapPaidBeforeMove(CostPayment tap, CostPayment move, List<PayableCost> payable) {
        if (tap.key().group() != CostKey.Group.KICKER || actionOf(tap.key(), payable) != CostAction.TAP) {
            return false;
        }
        return switch (move.key().group()) {
            case BUYBACK, REPEATED, CASUALTY, IMPOSED -> true;
            case PERMISSION, ADDITIONAL -> MOVES.contains(actionOf(move.key(), payable));
            default -> false;
        };
    }

    private static CostAction actionOf(CostKey key, List<PayableCost> payable) {
        return payable.stream().filter(cost -> cost.key().equals(key)).map(PayableCost::action).findFirst()
                .orElse(null);
    }

    /**
     * The objects {@code payments} name for the costs among {@code parts} that are of one of {@code costTypes}, joined
     * in the order of the parts: the one flat list of each kind a permission's validator and payer read for those
     * costs, each cost's objects taken from its own part's payment.
     */
    public static PartObjects objectsFor(List<PayableCost> parts, List<CostPayment> payments,
                                         Class<?>... costTypes) {
        return objectsWhere(parts, payments, part -> {
            for (Class<?> type : costTypes) {
                if (type.isInstance(part.cost())) {
                    return true;
                }
            }
            return false;
        });
    }

    /**
     * The objects {@code payments} name for the parts of {@code group} among {@code parts} that do {@code action},
     * joined in the order of the parts, as {@link #objectsFor} joins them: those a kicker's, a buyback's or the
     * repeated payments' validator and payer read for one kind of cost.
     */
    public static PartObjects objectsFor(List<PayableCost> parts, List<CostPayment> payments, CostKey.Group group,
                                         CostAction action) {
        return objectsWhere(parts, payments, part -> part.key().group() == group && part.action() == action);
    }

    /** The objects {@code payments} name for the parts among {@code parts} that {@code matches} accepts, joined. */
    public static PartObjects objectsWhere(List<PayableCost> parts, List<CostPayment> payments,
                                            Predicate<PayableCost> matches) {
        List<UUID> permanents = new ArrayList<>();
        List<Integer> handCards = new ArrayList<>();
        List<Integer> graveyardCards = new ArrayList<>();
        for (PayableCost part : parts) {
            if (!matches.test(part)) {
                continue;
            }
            CostPayment payment = CostPayment.findOrEmpty(payments, part.key());
            permanents.addAll(payment.permanentIds());
            handCards.addAll(payment.handCardIndices());
            graveyardCards.addAll(payment.graveyardCardIndices());
        }
        return new PartObjects(List.copyOf(permanents), List.copyOf(handCards), List.copyOf(graveyardCards));
    }

    /** The objects payments name for some costs of a permission, joined per kind ({@link #objectsFor}). */
    public record PartObjects(List<UUID> permanents, List<Integer> handCards, List<Integer> graveyardCards) {
    }

    /** The discard of jump-start (any card) or retrace (a land card) (CR 702.133a, 702.81a). */
    public record PermissionDiscard(boolean landCard) {
    }

    /** The two creatures a conspire instance taps (CR 702.78a). */
    public record ConspireTap() {
    }

    /** The cards revealed from hand to splice onto a spell (CR 702.47a). */
    public record SpliceReveal() {
    }

    /** The permanents the splice costs of the revealed cards take that do {@code action} (CR 702.47a). */
    public record SpliceCostPermanents(CostAction action) {
    }

    /** The creature harmonize taps, up to one (CR 702.180a). */
    public record HarmonizeTap() {
    }

    /** The {@code count} other cards an escape a permission grants exiles from its caster's graveyard (CR 702.138a). */
    public record EscapeExile(int count) {
    }

    /** The forage a play permission adds: a Food sacrificed, or three graveyard cards exiled (CR 701.61a). */
    public record Forage() {
    }

    /**
     * The counters a permission's counter-removal cost removes from permanents its caster controls, when the
     * permission lists no cost record for it: an exile permission's, or a library-top permission's whose costs
     * can't all be paid.
     */
    public record CounterRemoval() {
    }

    private List<PayableCost> graveyardPermissionCosts(GameData gameData, UUID playerId,
                                                       CastSource.Graveyard source) {
        GraveyardCastPermission.Kind kind = source.permissionKind();
        Card card = graveyardCard(gameData, source);
        if (kind == null || card == null) {
            return List.of();
        }
        return switch (kind) {
            case FLASHBACK -> parts(card.effectiveFlashbackCast().map(flashback -> List.<Object>copyOf(
                    flashback.costs())).orElse(List.of()));
            case JUMP_START -> parts(List.of(new PermissionDiscard(false)));
            case RETRACE -> parts(List.of(new PermissionDiscard(true)));
            case HARMONIZE, GRANTED_HARMONIZE -> parts(List.of(new HarmonizeTap()));
            case GRAVEYARD_CAST -> parts(card.getCastingOption(GraveyardCast.class)
                    .or(() -> castingPermissionService.findMayhemCastOption(gameData, playerId, card))
                    .map(option -> List.<Object>copyOf(option.costs())).orElse(List.of()));
            case CARD_PERMISSION -> source.grant() instanceof GameData.GraveyardCardCastPermission grant
                    && grant.additionalGraveyardExileCount() > 0
                    ? parts(List.of(new EscapeExile(grant.additionalGraveyardExileCount()))) : List.of();
            case PLAY_PERMISSION -> source.grant() instanceof GameData.GraveyardCastFilterPermission grant
                    && grant.additionalCost() != null ? parts(List.of(new Forage())) : List.of();
            case FILTERED_PERMISSION -> {
                if (!(source.grant() instanceof CastSpellsFromGraveyardPermission filtered)) {
                    yield List.of();
                }
                List<Object> costs = new ArrayList<>(filtered.additionalCosts());
                if (filtered.additionalGraveyardExileCount() > 0) {
                    costs.add(new EscapeExile(filtered.additionalGraveyardExileCount()));
                }
                yield parts(costs);
            }
            default -> List.of();
        };
    }

    /**
     * The card {@code source} casts: the one that has left its graveyard for the cast in progress, else the one still
     * in its owner's graveyard, or {@code null} when it is in neither.
     */
    private static Card graveyardCard(GameData gameData, CastSource.Graveyard source) {
        Card leaving = gameData.castSourceGraveyardCard;
        if (leaving != null && leaving.getId().equals(source.cardId())) {
            return leaving;
        }
        return gameData.playerGraveyards.getOrDefault(source.ownerId(), List.of()).stream()
                .filter(card -> card.getId().equals(source.cardId())).findFirst().orElse(null);
    }

    private List<PayableCost> libraryTopPermissionCosts(GameData gameData, UUID playerId, Card face,
                                                        String permissionId) {
        if (face == null) {
            return List.of();
        }
        List<Object> costs = new ArrayList<>(castingPermissionService.findTopLibraryAdditionalCosts(
                gameData, playerId, face, permissionId));
        if (costs.stream().noneMatch(RemoveCountersFromControlledCreaturesCastingCost.class::isInstance)
                && castingPermissionService.findAdditionalCounterCostFromTopOfLibrary(gameData, playerId, face, permissionId)
                .orElse(0) > 0) {
            costs.add(new CounterRemoval());
        }
        return parts(costs);
    }

    /**
     * The parts of a permission whose costs are {@code costs}: each cost that takes objects, in order, under the
     * {@link CostKey.Group#PERMISSION} key of its position among them; mana and life take none and have no part.
     */
    static List<PayableCost> parts(List<?> costs) {
        List<PayableCost> parts = new ArrayList<>();
        for (Object cost : costs) {
            PayableCost part = part(CostKey.permission(parts.size()), cost);
            if (part != null) {
                parts.add(part);
            }
        }
        return List.copyOf(parts);
    }

    private static PayableCost part(CostKey key, Object cost) {
        return switch (cost) {
            case SacrificePermanentsCost sacrifice -> permanents(key, "Sacrifice " + count(sacrifice.count()), cost,
                    CostAction.SACRIFICE, sacrifice.count());
            case SacrificeXPermanentsCastingCost ignored ->
                    permanents(key, "Sacrifice X permanents", cost, CostAction.SACRIFICE, 0);
            case TapUntappedPermanentsCost tap -> permanents(key, "Tap " + count(tap.count()), cost, CostAction.TAP,
                    tap.count());
            case ReturnPermanentsCost returned -> permanents(key, "Return " + count(returned.count()), cost,
                    CostAction.RETURN_TO_HAND, returned.count());
            case ExilePermanentCastingCost exile -> permanents(key, "Exile " + exile.label(), cost,
                    CostAction.EXILE_PERMANENT, 1);
            case RemoveXCountersFromControlledPermanentsCastingCost ignored ->
                    permanents(key, "Remove counters", cost, CostAction.REMOVE_COUNTERS, 0);
            case RemoveCountersFromControlledCreaturesCastingCost ignored ->
                    permanents(key, "Remove counters", cost, CostAction.REMOVE_COUNTERS, 0);
            case CounterRemoval ignored -> permanents(key, "Remove counters", cost, CostAction.REMOVE_COUNTERS, 0);
            case HarmonizeTap ignored -> new PayableCost(key, "Tap up to one untapped creature", cost, CostAction.TAP,
                    0, Takes.ONE, Takes.NONE, Takes.NONE);
            case DiscardCardCastingCost discard -> new PayableCost(key,
                        "Discard " + (discard.label() != null ? discard.label() : "a card"), cost,
                    CostAction.DISCARD, discard.count(), Takes.NONE, discard.count() == 1 ? Takes.ONE : Takes.ANY,
                    Takes.NONE);
            case DiscardXCardsCastingCost discard -> new PayableCost(key, "Discard " + discard.label(), cost,
                    CostAction.DISCARD, 0, Takes.NONE, Takes.ANY, Takes.NONE);
            case PermissionDiscard discard -> new PayableCost(key, discard.landCard() ? "Discard a land card"
                    : "Discard a card", cost, CostAction.DISCARD, 1, Takes.NONE, Takes.ONE, Takes.NONE);
            case ExileXCardsFromGraveyardCastingCost exile -> graveyardCards(key, "Exile " + exile.label(), cost, 0);
            case ExileNCardsFromGraveyardCastingCost exile -> exile.anyNumber()
                    ? graveyardCards(key, "Exile any number of " + exile.label(), cost, 0)
                    : graveyardCards(key, "Exile " + exile.count() + " " + exile.label(), cost, exile.count());
            case EscapeExile escape -> graveyardCards(key, "Exile " + escape.count() + " other cards", cost,
                    escape.count());
            case Forage ignored -> new PayableCost(key, "Sacrifice a Food or exile three cards", cost,
                    CostAction.FORAGE, 0, Takes.ONE, Takes.NONE, Takes.ANY);
            case CastingCost ignored -> null;
            default -> null;
        };
    }

    private static PayableCost permanents(CostKey key, String label, Object cost, CostAction action, int count) {
        return new PayableCost(key, label, cost, action, count, count == 1 ? Takes.ONE : Takes.ANY, Takes.NONE,
                Takes.NONE);
    }

    private static PayableCost graveyardCards(CostKey key, String label, Object cost, int count) {
        return new PayableCost(key, label, cost, CostAction.EXILE_FROM_GRAVEYARD, count, Takes.NONE, Takes.NONE,
                Takes.ANY);
    }

    private static String count(int count) {
        return count == 1 ? "a permanent" : count + " permanents";
    }
}
