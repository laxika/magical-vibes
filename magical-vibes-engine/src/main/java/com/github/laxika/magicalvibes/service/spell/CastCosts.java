package com.github.laxika.magicalvibes.service.spell;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardBeingCast;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.CastSource;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CostAction;
import com.github.laxika.magicalvibes.model.CostKey;
import com.github.laxika.magicalvibes.model.CostPayment;
import com.github.laxika.magicalvibes.model.FlashbackCast;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GraveyardCast;
import com.github.laxika.magicalvibes.model.GraveyardCastPermission;
import com.github.laxika.magicalvibes.model.HandAlternativeCost;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.PaidWith;
import com.github.laxika.magicalvibes.model.Takes;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.BuybackEffect;
import com.github.laxika.magicalvibes.model.effect.AnyOfCost;
import com.github.laxika.magicalvibes.model.effect.BeholdCost;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.effect.CasualtyCost;
import com.github.laxika.magicalvibes.model.effect.ChooseCreatureOrWarpedCardCost;
import com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost;
import com.github.laxika.magicalvibes.model.effect.ExileCardsFromGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.RemoveCountersForCostReductionEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeCreaturesForCostReductionEffect;
import com.github.laxika.magicalvibes.model.effect.SpliceEffect;
import com.github.laxika.magicalvibes.model.effect.WaterbendCost;
import com.github.laxika.magicalvibes.model.effect.CastSpellsFromGraveyardPermission;
import com.github.laxika.magicalvibes.model.effect.CollectEvidenceCost;
import com.github.laxika.magicalvibes.model.effect.KickerEffect;
import com.github.laxika.magicalvibes.model.effect.PutOpponentOwnedExiledCardIntoGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.RemoveCounterFromControlledPermanentCost;
import com.github.laxika.magicalvibes.model.effect.RepeatableAdditionalManaCost;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.service.cast.CastingCostService;
import com.github.laxika.magicalvibes.service.cast.CastingPermissionService;
import com.github.laxika.magicalvibes.service.cost.ChosenCost;
import com.github.laxika.magicalvibes.service.cost.CostObjects;
import com.github.laxika.magicalvibes.service.effect.cost.AdditionalCosts;
import com.github.laxika.magicalvibes.service.effect.cost.AdditionalSpellCostService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.IntFunction;
import java.util.function.Predicate;
import java.util.stream.Stream;

/**
 * The one list of the costs a cast may name objects for, each under the {@link CostKey} a {@link CostPayment} names it
 * by: the cast path validates the payments of a cast against it before anything is paid, and the cast session asks its
 * caster for the objects of each.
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
     * is cast from with the permission it uses ({@code source}),
     * whether it announces its kicker and its buyback, the payments of its repeatable costs it announces, one entry
     * per payment ({@code repeatedPayments}), and the hand cards it reveals to splice onto it, by their index in hand
     * ({@code splicedHandCards}).
     */
    public record CastChoices(HandAlternativeCost alternativeCost, CastSource source, boolean kicked, boolean buyback,
                              List<String> repeatedPayments, List<Integer> splicedHandCards) {

        public CastChoices {
            Objects.requireNonNull(source, "source");
            repeatedPayments = List.copyOf(repeatedPayments);
            splicedHandCards = List.copyOf(splicedHandCards);
        }

        /** The choices of a cast announcing no repeatable cost's payment and splicing no card. */
        public CastChoices(HandAlternativeCost alternativeCost, CastSource source, boolean kicked,
                           boolean buyback) {
            this(alternativeCost, source, kicked, buyback, List.of(), List.of());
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
        costs.addAll(imposedAndKeywordCosts(gameData, playerId, face, choices.source().zone(),
                choices.splicedHandCards()));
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
        return additionalCostParts(additionalSpellCostService.costsOf(gameData, playerId, face), face);
    }

    /**
     * The {@link CostKey.Group#ADDITIONAL} parts of a spell whose own additional costs are {@code costs}, in the
     * spell's order with those granted to it after its own ({@link AdditionalSpellCostService#costsOf}), for the cast
     * of {@code face}: each cost that takes objects under the key of its position among {@code costs}, the sides of an
     * "[A] or [B]" cost that take objects under its position with the side's {@code alternative}, and then the
     * creatures {@code face} may sacrifice, or the permanents it may remove counters from, to reduce its cost, and last
     * the costs inside the modes of a modal spell whose caster chooses its modes, mode by mode, whichever modes a cast
     * chooses (a cast of other modes doesn't pay them). A side of an "[A] or [B]" cost that takes no object, its life
     * or its mana ({@link CostAction#PAY_LIFE}, {@link CostAction#PAY_MANA}), is listed too, taking nothing, so a
     * payment keyed to it announces it (CR 601.2b): a life-or-mana cost's two sides among them, the spell's own and
     * those a permanent adds. Any other mana, life, choices and costs that take every object of a kind take no objects
     * a payment names and have no part; their positions still count.
     *
     * <p>Each part takes the kind of objects, and how many of each, its cost says ({@link CostEffect#paidWith}).
     */
    public static List<PayableCost> additionalCostParts(List<CostEffect> costs, Card face) {
        List<PayableCost> parts = new ArrayList<>();
        for (int position = 0; position < costs.size(); position++) {
            CostEffect cost = costs.get(position);
            if (cost instanceof AnyOfCost anyOf) {
                for (int side = 0; side < anyOf.alternatives().size(); side++) {
                    PayableCost part = part(CostKey.alternative(CostKey.Group.ADDITIONAL, position, side),
                            anyOf.alternatives().get(side), AdditionalSpellCostService.alternativeLabel(
                                    anyOf.alternatives().get(side)));
                    if (part != null) {
                        parts.add(part);
                    }
                }
                continue;
            }
            PayableCost part = part(CostKey.additional(position), cost, null);
            if (part != null) {
                parts.add(part);
            }
        }
        int position = costs.size();
        for (CardEffect effect : costReductions(face)) {
            parts.add(effect instanceof SacrificeCreaturesForCostReductionEffect
                    ? permanentsPart(CostKey.additional(position++), "Sacrifice creatures to reduce the cost", effect,
                    CostAction.SACRIFICE, 0, Takes.ANY)
                    : permanentsPart(CostKey.additional(position++), "Remove counters to reduce the cost", effect,
                    CostAction.REMOVE_COUNTERS, 0, Takes.ANY));
        }
        for (CostEffect cost : modeCosts(face)) {
            PayableCost part = part(CostKey.additional(position++), cost, null);
            if (part != null) {
                parts.add(part);
            }
        }
        return List.copyOf(parts);
    }

    /** The abilities of {@code face} that let its caster sacrifice creatures or remove counters to reduce its cost. */
    private static List<CardEffect> costReductions(Card face) {
        return face == null ? List.of() : face.getStaticEffects().stream()
                .filter(effect -> effect instanceof SacrificeCreaturesForCostReductionEffect
                        || effect instanceof RemoveCountersForCostReductionEffect).toList();
    }

    /** The costs inside the modes of {@code face} when its caster chooses them, mode by mode. */
    private static List<CostEffect> modeCosts(Card face) {
        return face == null ? List.of() : face.getSpellEffects().stream()
                .filter(effect -> effect instanceof ChooseOneEffect modal && modal.chosenByCaster())
                .flatMap(effect -> ((ChooseOneEffect) effect).options().stream())
                .flatMap(mode -> mode.effectsForSelection().stream())
                .filter(CostEffect.class::isInstance).map(CostEffect.class::cast).toList();
    }

    /**
     * The position each of {@code costs}, the additional costs a cast of {@code face} pays, has among the
     * {@link CostKey.Group#ADDITIONAL} parts of the face ({@link #additionalCostParts}), in the order of {@code costs}:
     * its own costs and those of the modes the cast chose, then the {@code granted} last ones, which others give it.
     */
    private static List<Integer> positions(Card face, List<CostEffect> costs, int granted) {
        List<CostEffect> listed = new ArrayList<>();
        face.getCastingCostsAndSpellEffects().stream().filter(CostEffect.class::isInstance)
                .map(CostEffect.class::cast).forEach(listed::add);
        int own = listed.size();
        listed.addAll(modeCosts(face));
        int modesFirst = own + granted + costReductions(face).size();
        List<Integer> positions = new ArrayList<>();
        for (int i = 0; i < costs.size() - granted; i++) {
            int at = indexOf(listed, costs.get(i));
            if (at < 0) {
                throw new IllegalStateException(face.getName() + " doesn't list its cost " + costs.get(i));
            }
            positions.add(at < own ? at : modesFirst + at - own);
        }
        for (int i = 0; i < granted; i++) {
            positions.add(own + i);
        }
        return positions;
    }

    /** Where {@code cost} itself is in {@code costs}, as an equal one elsewhere is another cost; else an equal one. */
    private static int indexOf(List<CostEffect> costs, CostEffect cost) {
        for (int i = 0; i < costs.size(); i++) {
            if (costs.get(i) == cost) {
                return i;
            }
        }
        return costs.indexOf(cost);
    }

    /**
     * {@code costs}, the additional costs a cast of {@code face} pays, the last {@code granted} of them given to it by
     * others, as {@code request} announces them: each with the objects the payment keyed to it names, and the side of
     * an "[A] or [B]" cost paid. A card is kept as the card its index names in {@code hand} or {@code graveyard}, the
     * caster's as the payments count them; {@code chosenObject} is what the cast chooses for a cost that has it choose
     * a creature, a warped card or an exiled one, which no payment names.
     *
     * @throws IllegalStateException when a payment names a card that isn't there, or two sides of one cost
     */
    static AdditionalCosts announcedCosts(Card face, List<CostEffect> costs, int granted, CastRequest request,
                                          CostObjects chosenObject, List<Card> hand, List<Card> graveyard) {
        List<Integer> positions = positions(face, costs, granted);
        List<AdditionalCosts.Part> parts = new ArrayList<>();
        for (int i = 0; i < costs.size(); i++) {
            CostEffect cost = costs.get(i);
            CostKey key = CostKey.additional(positions.get(i));
            AnyOfCost either = cost instanceof AnyOfCost anyOf ? anyOf : null;
            if (either != null) {
                Integer side = announcedSides(request.costPayments()).get(positions.get(i));
                cost = AdditionalSpellCostService.chosenAlternative(either, side, face);
                key = side == null ? key : CostKey.alternative(CostKey.Group.ADDITIONAL, positions.get(i), side);
            }
            if (cost instanceof BeholdCost behold && behold.chosenCreatureType()
                    && request.beholdChosenSubtype() != null) {
                cost = behold.ofType(request.beholdChosenSubtype());
            }
            boolean choosesObject = cost instanceof ChooseCreatureOrWarpedCardCost
                    || cost instanceof PutOpponentOwnedExiledCardIntoGraveyardCost;
            parts.add(new AdditionalCosts.Part(cost, either, choosesObject ? chosenObject
                    : objects(CostPayment.findOrEmpty(request.costPayments(), key), hand, graveyard)));
        }
        return new AdditionalCosts(parts);
    }

    private static CostObjects objects(CostPayment payment, List<Card> hand, List<Card> graveyard) {
        return new CostObjects(payment.permanentIds(), cardsAt(hand, payment.handCardIndices(), "hand"),
                cardsAt(graveyard, payment.graveyardCardIndices(), "graveyard"));
    }

    /**
     * The part {@code cost} pays under {@code key}, or {@code null} when a payment names nothing for it: a side of an
     * "[A] or [B]" cost paid with life or mana has one too, as its payment announces it.
     */
    private static PayableCost part(CostKey key, CostEffect cost, String sideLabel) {
        PaidWith paidWith = cost.paidWith();
        if (paidWith == PaidWith.NOT_FOR_SPELLS) {
            throw new IllegalStateException("No spell can be cast for " + cost);
        }
        if (!paidWith.takesObjects() && (paidWith.action() == null || !key.choosesAlternative())) {
            return null;
        }
        return new PayableCost(key, sideLabel != null ? sideLabel : paidWith.label(), cost, paidWith.action(),
                paidWith.count(), paidWith.permanents(), paidWith.handCards(), paidWith.graveyardCards());
    }

    private static PayableCost permanentsPart(CostKey key, String label, Object cost, CostAction action, int count,
                                              Takes permanents) {
        return new PayableCost(key, label, cost, action, count, permanents, Takes.NONE, Takes.NONE);
    }

    /**
     * The sides {@code payments} announce of a spell's "[A] or [B]" additional costs (CR 601.2b), by each cost's
     * position among the spell's additional costs; a cost they announce no side of is left out. A payment keyed to a
     * side announces it whether or not it names objects, so one naming nothing announces a side that takes none (life,
     * mana).
     *
     * @throws IllegalStateException when they announce two sides of one cost
     */
    static Map<Integer, Integer> announcedSides(List<CostPayment> payments) {
        Map<Integer, Integer> sides = new LinkedHashMap<>();
        for (CostPayment payment : payments) {
            CostKey key = payment.key();
            if (key.group() != CostKey.Group.ADDITIONAL || !key.choosesAlternative()) {
                continue;
            }
            Integer announced = sides.putIfAbsent(key.part(), key.alternative());
            if (announced != null && announced != key.alternative()) {
                throw new IllegalStateException("Choose only one additional cost payment");
            }
        }
        return sides;
    }

    /** The permanents {@code payments} name to sacrifice or take counters from to reduce the cost of the spell. */
    static List<UUID> costReductionPermanents(List<PayableCost> parts, List<CostPayment> payments) {
        return parts.stream().filter(part -> part.cost() instanceof SacrificeCreaturesForCostReductionEffect
                        || part.cost() instanceof RemoveCountersForCostReductionEffect)
                .flatMap(part -> CostPayment.findOrEmpty(payments, part.key()).permanentIds().stream()).toList();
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
     *       at the option's position among them, for an option whose payments take hand
     *       or graveyard cards and that {@code repeatedPayments} pays, its count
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
            costs.addAll(numberedParts(CastPayability.nonManaKickerCosts(kicker), CostKey::kicker));
        }
        BuybackEffect buybackEffect = buyback ? buybackOf(face) : null;
        if (buybackEffect != null) {
            costs.addAll(numberedParts(CastPayability.nonManaBuybackCosts(buybackEffect), CostKey::buyback));
        }
        costs.addAll(repeatedCosts(gameData, face, repeatedPayments));
        return List.copyOf(costs);
    }

    /**
     * The parts {@code costs} pay, those that take objects, in order: each under the key {@code key} gives its position
     * among them.
     */
    private static List<PayableCost> numberedParts(List<? extends CostEffect> costs, IntFunction<CostKey> key) {
        List<PayableCost> parts = new ArrayList<>();
        for (CostEffect cost : costs) {
            PayableCost part = part(key.apply(parts.size()), cost, null);
            if (part != null) {
                parts.add(part);
            }
        }
        return List.copyOf(parts);
    }

    /**
     * The {@link CostKey.Group#REPEATED} parts of {@code face}'s repeatable costs, its printed ones then those
     * perpetually granted to it, their payment options merged: one option per mana cost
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
                merged.merge(List.of(option.manaCost(), option.graveyardCards(), option.handCards()),
                        new RepeatedOption(option.manaCost(), option.maxPayments(), option.graveyardCards(),
                                option.handCards()),
                        (first, added) -> new RepeatedOption(first.manaCost(),
                                (int) Math.min(Integer.MAX_VALUE, (long) first.maxPayments() + added.maxPayments()),
                                first.graveyardCardsPerPayment(), first.handCardsPerPayment()));
            }
        }
        List<RepeatedOption> options = List.copyOf(merged.values());
        int[] payments = new int[options.size()];
        for (String payment : repeatedPayments) {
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
            if (payments[i] == 0
                    || option.graveyardCardsPerPayment() == 0 && option.handCardsPerPayment() == 0) {
                continue;
            }
            CostEffect cost = option.graveyardCardsPerPayment() > 0
                    ? new ExileCardsFromGraveyardCost(option.graveyardCardsPerPayment() * payments[i], null)
                    : new DiscardCardTypeCost(null, null, option.handCardsPerPayment() * payments[i]);
            parts.add(part(CostKey.repeated(i), cost, null));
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
    public static BuybackEffect buybackOf(Card face) {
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
     *       onto it ({@link #SPLICE_REVEAL}), each of which the cast checks can be spliced onto it, then the splice
     *       costs of {@code splicedHandCards}, the hand cards it reveals ({@link #spliceParts}, CR 702.47a).</li>
     * </ul>
     */
    List<PayableCost> imposedAndKeywordCosts(GameData gameData, UUID playerId, Card face, Zone zone,
                                             List<Integer> splicedHandCards) {
        if (face == null) {
            return List.of();
        }
        List<PayableCost> costs = new ArrayList<>();
        imposedSacrifice(gameData, face).ifPresent(costs::add);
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
                zone).size();
        for (int i = 0; i < conspires; i++) {
            costs.add(permanents(CostKey.of(CostKey.Group.CONSPIRE, i),
                    "Conspire: tap two untapped creatures you control that share a color with it", new ConspireTap(),
                    CostAction.TAP, 2));
        }
        costs.addAll(spliceCosts(gameData, playerId, face, splicedHandCards));
        return List.copyOf(costs);
    }

    /** The sacrifices the permanents on the battlefield impose on the cast of {@code face} (Drought), as one part. */
    Optional<PayableCost> imposedSacrifice(GameData gameData, Card face) {
        return castingCostService.imposedSacrificeForSpell(gameData, face)
                .map(imposed -> part(IMPOSED_SACRIFICE, imposed, null));
    }

    private static List<PayableCost> spliceCosts(GameData gameData, UUID playerId, Card face,
                                                 List<Integer> splicedHandCards) {
        if (!face.hasType(CardType.INSTANT) && !face.hasType(CardType.SORCERY)) {
            return List.of();
        }
        List<PayableCost> parts = new ArrayList<>();
        parts.add(new PayableCost(SPLICE_REVEAL, "Reveal cards to splice onto it", new SpliceReveal(),
                CostAction.REVEAL, 0, Takes.NONE, Takes.ANY, Takes.NONE));
        parts.addAll(spliceParts(splicedAbilities(gameData, playerId, face, splicedHandCards)));
        return parts;
    }

    /**
     * The splice abilities with which the cards at {@code handCardIndices} of {@code playerId}'s hand can be spliced
     * onto {@code host}, in the order they are revealed; a card without one is left out, for the cast to refuse.
     */
    static List<SpliceEffect> splicedAbilities(GameData gameData, UUID playerId, Card host,
                                               List<Integer> handCardIndices) {
        List<Card> hand = gameData.playerHands.getOrDefault(playerId, List.of());
        return handCardIndices.stream().filter(index -> index >= 0 && index < hand.size())
                .map(index -> spliceAbility(hand.get(index), host)).filter(Objects::nonNull).toList();
    }

    /** The splice ability with which {@code card} can be spliced onto {@code host}, or {@code null}. */
    static SpliceEffect spliceAbility(Card card, Card host) {
        return card.getStaticEffects().stream().filter(SpliceEffect.class::isInstance).map(SpliceEffect.class::cast)
                .filter(splice -> splice.appliesTo(host)).findFirst().orElse(null);
    }

    /**
     * The costs of {@code spliced}, the splice abilities of the cards revealed for a cast in the order they are
     * revealed, that take objects: each under the {@link CostKey.Group#SPLICE} key of its position among them, after
     * the reveal's.
     */
    public static List<PayableCost> spliceParts(List<SpliceEffect> spliced) {
        return numberedParts(spliced.stream().flatMap(splice -> splice.costs().stream()).toList(),
                position -> CostKey.of(CostKey.Group.SPLICE, position + 1));
    }

    /**
     * The payments of {@code permanents}, named for the splice costs {@code spliced} that take permanents in the order
     * those costs take them: each of those {@link #spliceParts} gets as many as it takes, and the last one those beyond
     * that too, for the cast to refuse.
     */
    public static List<CostPayment> splicePayments(List<SpliceEffect> spliced, List<UUID> permanents) {
        List<PayableCost> parts = spliceParts(spliced).stream()
                .filter(part -> part.permanents() != Takes.NONE).toList();
        List<CostPayment> payments = new ArrayList<>();
        int next = 0;
        for (int i = 0; i < parts.size() && next < permanents.size(); i++) {
            int end = i == parts.size() - 1 ? permanents.size()
                    : Math.min(permanents.size(), next + parts.get(i).count());
            payments.add(CostPayment.permanents(parts.get(i).key(), permanents.subList(next, end)));
            next = end;
        }
        return payments;
    }

    /**
     * Each of {@code costs} with the objects {@code payments} name for it: {@code parts} lists those of them that take
     * objects in the same order ({@link #alternativeCostParts}, {@link #permissionCosts}, {@link #spliceParts}). A card
     * is kept as the card its index names in {@code hand} or {@code graveyard}, the caster's as the payments count
     * them, as a cost paid before may move cards.
     *
     * @throws IllegalStateException when a payment names a card that isn't there
     */
    static List<ChosenCost> chosenCosts(List<CostEffect> costs, List<PayableCost> parts, List<CostPayment> payments,
                                        List<Card> hand, List<Card> graveyard) {
        List<ChosenCost> chosen = new ArrayList<>();
        int next = 0;
        for (CostEffect cost : costs) {
            CostObjects objects = CostObjects.NONE;
            if (next < parts.size() && parts.get(next).cost().equals(cost)) {
                objects = objects(CostPayment.findOrEmpty(payments, parts.get(next).key()), hand, graveyard);
                next++;
            }
            chosen.add(new ChosenCost(cost, objects));
        }
        return List.copyOf(chosen);
    }

    private static List<Card> cardsAt(List<Card> zone, List<Integer> indices, String zoneName) {
        return indices.stream().map(index -> {
            if (index == null || index < 0 || index >= zone.size()) {
                throw new IllegalStateException("There is no card " + index + " in your " + zoneName + " to pay with");
            }
            return zone.get(index);
        }).toList();
    }

    /**
     * The costs other than mana of a cast's kicker, its buyback and the payments of its repeatable costs, each with the
     * objects chosen for it.
     */
    public record OptionalCosts(List<ChosenCost> kicker, List<ChosenCost> buyback, List<ChosenCost> repeated) {

        /** All of them, in that order. */
        public List<ChosenCost> all() {
            return Stream.of(kicker, buyback, repeated).flatMap(List::stream).toList();
        }
    }

    /**
     * The costs of {@code face}'s kicker when {@code kicked}, its buyback when {@code buyback} and its
     * {@code repeatedPayments}, each with the objects {@code payments} name for its part ({@link #optionalCosts},
     * {@link #chosenCosts}).
     *
     * @throws IllegalStateException when a payment names a card that isn't there
     */
    OptionalCosts chosenOptionalCosts(GameData gameData, Card face, boolean kicked, boolean buyback,
                                      List<String> repeatedPayments, List<CostPayment> payments, List<Card> hand,
                                      List<Card> graveyard) {
        KickerEffect kicker = kicked ? gameData.kickerOf(face) : null;
        BuybackEffect buybackEffect = buyback ? buybackOf(face) : null;
        List<PayableCost> repeated = repeatedCosts(gameData, face, repeatedPayments);
        return new OptionalCosts(
                chosenCosts(kicker == null ? List.of() : CastPayability.nonManaKickerCosts(kicker),
                        CostKey::kicker, payments, hand, graveyard),
                chosenCosts(buybackEffect == null ? List.of() : CastPayability.nonManaBuybackCosts(buybackEffect),
                        CostKey::buyback, payments, hand, graveyard),
                chosenCosts(repeated.stream().map(part -> (CostEffect) part.cost()).toList(), repeated, payments, hand,
                        graveyard));
    }

    private static List<ChosenCost> chosenCosts(List<CostEffect> costs, IntFunction<CostKey> key,
                                                List<CostPayment> payments, List<Card> hand, List<Card> graveyard) {
        return chosenCosts(costs, numberedParts(costs, key), payments, hand, graveyard);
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
        List<CostEffect> costs = new ArrayList<>(alternative.cast().costs());
        if (alternative.nonManaCost() instanceof CollectEvidenceCost evidence) {
            costs.add(evidence);
        }
        if (alternative.source() == HandAlternativeCost.Source.EXILE_WATERBEND) {
            int mana = new ManaCost(alternative.cast().manaCostString()).getManaValue();
            if (mana > 0) {
                costs.add(new WaterbendCost(mana));
            }
        }
        return numberedParts(costs, CostKey::alternativeCost);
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
        if (source instanceof CastSource.Graveyard graveyard
                && (graveyard.permissionKind() == GraveyardCastPermission.Kind.HARMONIZE
                || graveyard.permissionKind() == GraveyardCastPermission.Kind.GRANTED_HARMONIZE)) {
            return List.of(new PayableCost(CostKey.permission(0), "Tap up to one untapped creature",
                    new HarmonizeTap(), CostAction.TAP, 0, Takes.ONE, Takes.NONE, Takes.NONE));
        }
        return parts(permissionCostRecords(gameData, playerId, face, source));
    }

    /**
     * Every cost a cast of {@code face} from {@code source} pays for its permission, in the order {@link
     * #permissionCosts} lists them, with those that take no object a payment names (life) too. The creature harmonize
     * may tap isn't one of them, as it is no cost a cast must pay (CR 702.180a).
     */
    public List<CostEffect> permissionCostRecords(GameData gameData, UUID playerId, Card face, CastSource source) {
        return switch (source) {
            case CastSource.Graveyard graveyard -> graveyardPermissionCosts(gameData, playerId, graveyard);
            case CastSource.LibraryTop top -> face == null ? List.of() : castingPermissionService
                    .findTopLibraryAdditionalCosts(gameData, playerId, face, top.permissionId());
            case CastSource.Exile exile -> {
                int counters = castingPermissionService.findAdditionalCounterCostFromSource(gameData, playerId,
                        exile.cardId(), face).orElse(0);
                yield counters > 0 ? List.of(RemoveCounterFromControlledPermanentCost.fromAmongCreatures(counters))
                        : List.of();
            }
            default -> List.of();
        };
    }

    /**
     * Refuses the cast unless each of {@code payments} pays one of the costs {@link #payableCosts} lists for it and
     * names only the objects that cost takes, before anything is paid (CR 601.2h), and unless each object an
     * alternative cost's, a kicker's, a buyback's or a repeated payment's names pays no other cost: an object
     * sacrificed, returned, discarded or exiled for one cost has left for another, and one tapped for one cost can't be
     * tapped for another, so such a cast couldn't pay its total cost (CR 601.2h). No two costs of any group may move one
     * card out of the hand or the graveyard ({@link #requireEachCardMovedOnce}). A behold only looks at its object,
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
        requireEachCardMovedOnce(payments, payable);
        announcedSides(payments);
    }

    /**
     * Refuses a card two payments would move out of the hand or the graveyard: every cost that names a graveyard card
     * exiles it, and a hand card is moved by a discard or an exile, while one only revealed may still pay another cost.
     */
    private static void requireEachCardMovedOnce(List<CostPayment> payments, List<PayableCost> payable) {
        Map<Integer, CostKey> handCards = new HashMap<>();
        Map<Integer, CostKey> graveyardCards = new HashMap<>();
        for (CostPayment payment : payments) {
            CostAction action = actionOf(payment.key(), payable);
            for (Integer index : action == CostAction.DISCARD || action == CostAction.EXILE_FROM_HAND
                    ? payment.handCardIndices() : List.<Integer>of()) {
                requireUnnamed(handCards.putIfAbsent(index, payment.key()), payment.key());
            }
            for (Integer index : payment.graveyardCardIndices()) {
                requireUnnamed(graveyardCards.putIfAbsent(index, payment.key()), payment.key());
            }
        }
    }

    private static void requireUnnamed(CostKey other, CostKey key) {
        if (other != null && !other.equals(key)) {
            throw new IllegalArgumentException("The costs " + other + " and " + key
                    + " can't both be paid with one object");
        }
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

    /** The two creatures a conspire instance taps (CR 702.78a). */
    public record ConspireTap() {
    }

    /** The cards revealed from hand to splice onto a spell (CR 702.47a). */
    public record SpliceReveal() {
    }

    /** The creature harmonize taps, up to one (CR 702.180a). */
    public record HarmonizeTap() {
    }

    private List<CostEffect> graveyardPermissionCosts(GameData gameData, UUID playerId, CastSource.Graveyard source) {
        GraveyardCastPermission.Kind kind = source.permissionKind();
        Card card = graveyardCard(gameData, source);
        if (kind == null || card == null) {
            return List.of();
        }
        return switch (kind) {
            case FLASHBACK -> card.effectiveFlashbackCast().map(FlashbackCast::costs).orElse(List.of());
            case JUMP_START -> List.of(new DiscardCardTypeCost(null, null));
            case RETRACE -> List.of(new DiscardCardTypeCost(new CardTypePredicate(CardType.LAND), "land"));
            case GRAVEYARD_CAST -> card.getCastingOption(GraveyardCast.class)
                    .or(() -> castingPermissionService.findMayhemCastOption(gameData, playerId, card))
                    .map(GraveyardCast::costs).orElse(List.of());
            case CARD_PERMISSION -> source.grant() instanceof GameData.GraveyardCardCastPermission grant
                    && grant.additionalGraveyardExileCount() > 0
                    ? List.of(new ExileCardsFromGraveyardCost(grant.additionalGraveyardExileCount(), null)) : List.of();
            case PLAY_PERMISSION -> source.grant() instanceof GameData.GraveyardCastFilterPermission grant
                    && grant.additionalCost() != null ? List.of(grant.additionalCost()) : List.of();
            case FILTERED_PERMISSION -> {
                if (!(source.grant() instanceof CastSpellsFromGraveyardPermission filtered)) {
                    yield List.of();
                }
                List<CostEffect> costs = new ArrayList<>(filtered.additionalCosts());
                if (filtered.additionalGraveyardExileCount() > 0) {
                    costs.add(new ExileCardsFromGraveyardCost(filtered.additionalGraveyardExileCount(), null));
                }
                yield costs;
            }
            default -> List.of();
        };
    }

    /**
     * The card {@code source} casts: the one that has left its graveyard for the cast in progress, else the one still
     * in its owner's graveyard, or {@code null} when it is in neither.
     */
    private static Card graveyardCard(GameData gameData, CastSource.Graveyard source) {
        CardBeingCast leaving = gameData.cardBeingCast;
        if (leaving != null && leaving.is(Zone.GRAVEYARD, source.cardId())) {
            return leaving.card();
        }
        return gameData.playerGraveyards.getOrDefault(source.ownerId(), List.of()).stream()
                .filter(card -> card.getId().equals(source.cardId())).findFirst().orElse(null);
    }

    /**
     * The parts of a permission whose costs are {@code costs}: each cost that takes objects, in order, under the
     * {@link CostKey.Group#PERMISSION} key of its position among them; mana and life take none and have no part.
     */
    static List<PayableCost> parts(List<CostEffect> costs) {
        return numberedParts(costs, CostKey::permission);
    }

    private static PayableCost permanents(CostKey key, String label, Object cost, CostAction action, int count) {
        return new PayableCost(key, label, cost, action, count, count == 1 ? Takes.ONE : Takes.ANY, Takes.NONE,
                Takes.NONE);
    }

    /**
     * Whether {@code request} pays its spell's optional waterbend cost, the spell's own additional costs being {@code
     * parts}: as its {@code waterbendPaid} says, or, when it says nothing, when it names permanents to tap for it.
     */
    static boolean paysWaterbend(CastRequest request, List<PayableCost> parts) {
        return request.waterbendPaid() != null ? request.waterbendPaid() : parts.stream()
                .anyMatch(part -> part.cost() instanceof WaterbendCost && !request.payment(part.key()).isEmpty());
    }

    /** {@link #paysWaterbend(CastRequest, List)} for a cast of {@code face}. */
    boolean paysWaterbend(GameData gameData, UUID playerId, Card face, CastRequest request) {
        return paysWaterbend(request, additionalCosts(gameData, playerId, face));
    }
}
