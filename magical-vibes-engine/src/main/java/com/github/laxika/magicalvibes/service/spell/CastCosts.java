package com.github.laxika.magicalvibes.service.spell;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CastSource;
import com.github.laxika.magicalvibes.model.CastingCost;
import com.github.laxika.magicalvibes.model.CostAction;
import com.github.laxika.magicalvibes.model.CostId;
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
import com.github.laxika.magicalvibes.model.RemoveCountersFromControlledCreaturesCastingCost;
import com.github.laxika.magicalvibes.model.RemoveXCountersFromControlledPermanentsCastingCost;
import com.github.laxika.magicalvibes.model.ReturnPermanentsCost;
import com.github.laxika.magicalvibes.model.RevealCardsFromHandCastingCost;
import com.github.laxika.magicalvibes.model.SacrificePermanentsCost;
import com.github.laxika.magicalvibes.model.SacrificeXPermanentsCastingCost;
import com.github.laxika.magicalvibes.model.Takes;
import com.github.laxika.magicalvibes.model.TapUntappedPermanentsCost;
import com.github.laxika.magicalvibes.model.effect.BuybackEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CastSpellsFromGraveyardPermission;
import com.github.laxika.magicalvibes.model.effect.CollectEvidenceCost;
import com.github.laxika.magicalvibes.model.effect.KickerEffect;
import com.github.laxika.magicalvibes.model.effect.RepeatableAdditionalManaCost;
import com.github.laxika.magicalvibes.service.cast.CastingPermissionService;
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
 * it for the client to echo the keys back. A cost group lists its costs here once its payments are keyed; until then
 * its objects travel under a {@code CostId} and are not listed.
 *
 * <p>Listed so far: the {@link CostKey.Group#KICKER}, {@link CostKey.Group#BUYBACK} and
 * {@link CostKey.Group#REPEATED} costs of the spell's optional costs ({@link #optionalCosts}), the
 * {@link CostKey.Group#ALTERNATIVE} costs of the alternative cost the cast pays ({@link #alternativeCostParts}), and
 * the {@link CostKey.Group#PERMISSION} costs of the permission a spell is cast through from a graveyard, from exile or
 * from the top of a library ({@link #permissionCosts}).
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

    private final CastingPermissionService castingPermissionService;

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
     * {@code choices}: those of the spell's own additional costs, of its kicker and buyback when announced and of its
     * repeatable costs' payments ({@link #optionalCosts}), of the alternative cost it pays
     * ({@link #alternativeCostParts}) and of the permission it uses, and those imposed on it.
     */
    public List<PayableCost> payableCosts(GameData gameData, UUID playerId, Card face, CastChoices choices) {
        List<PayableCost> costs = new ArrayList<>(optionalCosts(gameData, face, choices.kicked(), choices.buyback(),
                choices.repeatedPayments()));
        if (choices.alternativeCost() != null) {
            costs.addAll(alternativeCostParts(choices.alternativeCost()));
        }
        if (choices.source() != null) {
            costs.addAll(permissionCosts(gameData, playerId, face, choices.source()));
        }
        return List.copyOf(costs);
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

    private static BuybackEffect buybackOf(Card face) {
        for (CardEffect effect : face.getStaticEffects()) {
            if (effect instanceof BuybackEffect buyback) {
                return buyback;
            }
        }
        return null;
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
            case CastSource.LibraryTop ignored -> libraryTopPermissionCosts(gameData, playerId, face);
            case CastSource.Exile exile -> parts(castingPermissionService
                    .findAdditionalCounterCostFromSource(gameData, playerId, exile.cardId()).orElse(0) > 0
                    ? List.of(new CounterRemoval()) : List.of());
            default -> List.of();
        };
    }

    /**
     * Refuses the cast unless each of {@code payments} keyed by a {@link CostKey} pays one of the costs
     * {@link #payableCosts} lists for it and names only the objects that cost takes, before anything is paid
     * (CR 601.2h), and unless each object an alternative cost's, a kicker's, a buyback's or a repeated payment's names
     * pays no other cost: an object sacrificed, returned, discarded or exiled for one cost has left for another, and one
     * tapped for one cost can't be tapped for another, so such a cast couldn't pay its total cost (CR 601.2h). A behold
     * only looks at its object, which may pay another cost too, and a permanent a kicker taps may be moved by a cost
     * paid after it ({@link #tapPaidBeforeMove}); a permanent an alternative cost taps pays no other cost, as no cost is
     * known to be paid after it that could still move it. An object named twice within one payment is refused by that
     * cost's own validator. Payments under a {@code CostId} are left to the routes that read them.
     *
     * @throws IllegalArgumentException naming the first payment that pays no listed cost, doesn't fit its cost or
     *                                  names an object another payment names
     */
    public void validate(GameData gameData, UUID playerId, Card face, CastChoices choices,
                         List<CostPayment> payments) {
        List<CostPayment> keyed = payments.stream().filter(payment -> payment.costId() instanceof CostKey).toList();
        if (keyed.isEmpty()) {
            return;
        }
        List<PayableCost> payable = face == null ? List.of() : payableCosts(gameData, playerId, face, choices);
        for (CostPayment payment : keyed) {
            PayableCost cost = payable.stream().filter(listed -> listed.key().equals(payment.costId()))
                    .findFirst()
                    .orElseThrow(() -> new IllegalArgumentException(
                            "The spell has no cost " + payment.costId() + " to pay"));
            payment.requireFits(cost.permanents(), cost.handCards(), cost.graveyardCards());
        }
        for (CostPayment payment : keyed) {
            if (EXCLUSIVE_GROUPS.contains(((CostKey) payment.costId()).group())) {
                requireNamedByNoOther(payment, payments, payable);
            }
        }
    }

    private static void requireNamedByNoOther(CostPayment payment, List<CostPayment> payments,
                                              List<PayableCost> payable) {
        for (CostPayment other : payments) {
            if (other == payment || other.costId() == CostId.BEHOLD
                    || other.costId() == CostId.BEHOLD_SELECTION
                    || tapPaidBeforeMove(payment, other, payable) || tapPaidBeforeMove(other, payment, payable)) {
                continue;
            }
            if (other.permanentIds().stream().anyMatch(payment.permanentIds()::contains)
                    || other.handCardIndices().stream().anyMatch(payment.handCardIndices()::contains)
                    || other.graveyardCardIndices().stream().anyMatch(payment.graveyardCardIndices()::contains)) {
                throw new IllegalArgumentException("The costs " + payment.costId() + " and " + other.costId()
                        + " can't both be paid with one object");
            }
        }
    }

    /**
     * Whether {@code tap} is a kicker's tap and {@code move} a cost that moves its objects and is paid after the
     * kicker, so one permanent can be tapped for the one and then sacrificed, exiled or returned for the other, the
     * costs being paid in that order (CR 601.2h): a buyback's or a repeated payment's, a permission's move, or the
     * spell's own sacrifice, discard, graveyard exile, casualty or imposed sacrifice. An alternative cost is paid
     * before the kicker, and {@link CostId#ADDITIONAL_COST_SACRIFICE}, {@link CostId#CONSPIRE} and
     * {@link CostId#SPLICE} may tap, so a permanent the kicker taps can't pay them.
     */
    private static boolean tapPaidBeforeMove(CostPayment tap, CostPayment move, List<PayableCost> payable) {
        if (!(tap.costId() instanceof CostKey tapKey) || tapKey.group() != CostKey.Group.KICKER
                || actionOf(tapKey, payable) != CostAction.TAP) {
            return false;
        }
        return switch (move.costId()) {
            case CostKey key -> switch (key.group()) {
                case BUYBACK, REPEATED -> true;
                case PERMISSION -> MOVES.contains(actionOf(key, payable));
                default -> false;
            };
            case CostId id -> id == CostId.SACRIFICE || id == CostId.DISCARD || id == CostId.DISCARDS
                    || id == CostId.GRAVEYARD_EXILE || id == CostId.CASUALTY || id == CostId.IMPOSED_SACRIFICE;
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
        GraveyardCastPermission.Kind kind = GraveyardCastPermission.Kind.fromId(source.permissionId()).orElse(null);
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

    private List<PayableCost> libraryTopPermissionCosts(GameData gameData, UUID playerId, Card face) {
        if (face == null) {
            return List.of();
        }
        List<Object> costs = new ArrayList<>(castingPermissionService.findTopLibraryAdditionalCosts(
                gameData, playerId, face));
        if (costs.stream().noneMatch(RemoveCountersFromControlledCreaturesCastingCost.class::isInstance)
                && castingPermissionService.findAdditionalCounterCostFromTopOfLibrary(gameData, playerId, face)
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
