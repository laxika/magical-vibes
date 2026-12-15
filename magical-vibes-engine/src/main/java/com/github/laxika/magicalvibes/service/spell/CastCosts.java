package com.github.laxika.magicalvibes.service.spell;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CastSource;
import com.github.laxika.magicalvibes.model.CastingCost;
import com.github.laxika.magicalvibes.model.CostAction;
import com.github.laxika.magicalvibes.model.CostKey;
import com.github.laxika.magicalvibes.model.CostPayment;
import com.github.laxika.magicalvibes.model.DiscardCardCastingCost;
import com.github.laxika.magicalvibes.model.DiscardXCardsCastingCost;
import com.github.laxika.magicalvibes.model.ExileNCardsFromGraveyardCastingCost;
import com.github.laxika.magicalvibes.model.ExilePermanentCastingCost;
import com.github.laxika.magicalvibes.model.ExileXCardsFromGraveyardCastingCost;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GraveyardCast;
import com.github.laxika.magicalvibes.model.GraveyardCastPermission;
import com.github.laxika.magicalvibes.model.RemoveCountersFromControlledCreaturesCastingCost;
import com.github.laxika.magicalvibes.model.RemoveXCountersFromControlledPermanentsCastingCost;
import com.github.laxika.magicalvibes.model.ReturnPermanentsCost;
import com.github.laxika.magicalvibes.model.SacrificePermanentsCost;
import com.github.laxika.magicalvibes.model.SacrificeXPermanentsCastingCost;
import com.github.laxika.magicalvibes.model.Takes;
import com.github.laxika.magicalvibes.model.TapUntappedPermanentsCost;
import com.github.laxika.magicalvibes.model.effect.CastSpellsFromGraveyardPermission;
import com.github.laxika.magicalvibes.service.cast.CastingPermissionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * The one list of the costs a cast may name objects for, each under the {@link CostKey} a {@link CostPayment} names it
 * by: the cast path validates the payments of a cast against it before anything is paid, and the card view publishes
 * it for the client to echo the keys back. A cost group lists its costs here once its payments are keyed; until then
 * its objects travel under a {@code CostId} and are not listed.
 *
 * <p>Listed so far: the {@link CostKey.Group#PERMISSION} costs of the permission a spell is cast through from a
 * graveyard, from exile or from the top of a library ({@link #permissionCosts}).
 */
@Service
@RequiredArgsConstructor
public class CastCosts {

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
     * The choices of a cast that decide which costs it has (CR 601.2b): the alternative cost it names ({@code null}
     * when none), where it is cast from with the permission it uses ({@code source}: {@code null} for a cast from hand
     * or the command zone), and whether it announces its kicker and its buyback.
     */
    public record CastChoices(String alternativeCostId, CastSource source, boolean kicked, boolean buyback) {

        /**
         * The choices of a cast that might be made: the alternative cost or the source named, every optional cost
         * announced, as a view offers each cost a cast could name objects for.
         */
        public static CastChoices offering(String alternativeCostId, CastSource source) {
            return new CastChoices(alternativeCostId, source, true, true);
        }
    }

    /**
     * The costs {@code playerId}'s cast of {@code face}, the face or Adventure being cast, may name objects for, with
     * {@code choices}: those of the spell's own additional costs, of its kicker and buyback when announced, of the
     * alternative cost or permission named, and those imposed on it.
     */
    public List<PayableCost> payableCosts(GameData gameData, UUID playerId, Card face, CastChoices choices) {
        return choices.source() == null ? List.of() : permissionCosts(gameData, playerId, face, choices.source());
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
     * (CR 601.2h). Payments under a {@code CostId} are left to the routes that read them.
     *
     * @throws IllegalArgumentException naming the first payment that pays no listed cost or doesn't fit its cost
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
    }

    /**
     * The objects {@code payments} name for the costs among {@code parts} that are of one of {@code costTypes}, joined
     * in the order of the parts: the one flat list of each kind a permission's validator and payer read for those
     * costs, each cost's objects taken from its own part's payment.
     */
    public static PartObjects objectsFor(List<PayableCost> parts, List<CostPayment> payments,
                                         Class<?>... costTypes) {
        List<UUID> permanents = new ArrayList<>();
        List<Integer> handCards = new ArrayList<>();
        List<Integer> graveyardCards = new ArrayList<>();
        for (PayableCost part : parts) {
            boolean matches = false;
            for (Class<?> type : costTypes) {
                matches |= type.isInstance(part.cost());
            }
            if (!matches) {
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
            case DiscardCardCastingCost discard -> new PayableCost(key, "Discard " + discard.label(), cost,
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
