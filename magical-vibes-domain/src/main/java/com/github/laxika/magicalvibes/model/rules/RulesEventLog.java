package com.github.laxika.magicalvibes.model.rules;

import com.github.laxika.magicalvibes.model.Ability;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.InCopies;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Zone;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * A game's rules events that the trigger pipeline hasn't taken yet, grouped into batches, plus what the
 * log needs to know to describe zone changes. Held by {@code GameData} and copied with it for simulations
 * ({@code StateCopier}); accessed under the game's monitor like the rest of {@code GameData}.
 *
 * <h2>Batches</h2>
 * Between {@link #beginBatch} and the matching {@link #endBatch} every event joins one batch, the events of
 * one occurrence (CR 603.2c). Scopes nest; only the outermost closes the batch. An event emitted outside a
 * scope is a batch of its own. A batch goes to the listener the log was made with as it closes, which is where
 * the engine's trigger pipeline matches it; it stays readable ({@link #pending}) until {@link #drain} releases
 * it before a player receives priority. A batch is stamped as it closes with the turn it belongs to
 * ({@link TurnStamp}), which {@code GameData}'s turn history reads when the batch is drained.
 *
 * <h2>Zone changes</h2>
 * The log remembers the zone of every card it has seen arrive somewhere ({@link #arrived}, {@link #entered},
 * {@link #track}), and whose zone it was, so an arrival names the zone the card came from even when the card was
 * taken out of that zone first. A move inside one zone (a library reordered, a card put back on top) is no zone
 * change and emits nothing.
 *
 * <p>A permanent leaving the battlefield is emitted as it leaves ({@link #departed}), with its last-known
 * snapshot and the zone it is meant to go to. If its card then arrives in another zone, because a replacement
 * effect sent it there (CR 614.6), the departure event is rewritten to name that zone instead, so one
 * departure is always one event. A token that ceases to exist keeps the zone it was put in (CR 111.7).
 *
 * <h2>Causes</h2>
 * The engine names why a particular object is moving ({@link #setCause}) around the call that moves it, so
 * that a sacrifice the engine redirects into exile is still a sacrifice. The cause applies only to that
 * object's own move. A card whose destination a player chooses only after that call has returned keeps the
 * cause it left with until it arrives ({@link #awaitArrival}).
 *
 * <h2>Suppression</h2>
 * Copying or restoring a game re-adds every card to its zone list. Those adds are not zone changes, so the
 * copy runs between {@link #suppress} and {@link #resume}, which emits and tracks nothing.
 */
@InCopies(InCopies.Treatment.COPIED)
public final class RulesEventLog {

    /** How a card whose destination waits for a player's choice moves: its cause and the cause's controller. */
    private record AwaitedArrival(ZoneChangeCause cause, UUID causeControllerId) {
    }

    @InCopies(InCopies.Treatment.COPIED)
    private static final class Batch {
        private final long id;
        private final List<RulesEvent> events = new ArrayList<>();
        /** Opened by {@link #beginJoinableBatch}: a permanent-leave batch inside it joins it. */
        private boolean joinable;
        /** The turn it closed in; {@code null} while it is open. */
        private TurnStamp stamp;

        private Batch(long id) {
            this.id = id;
        }

        private boolean isNone() {
            return id == NO_BATCH.id;
        }

        /** This batch as a record; an open one is stamped with {@code openStamp}, the turn it is read in. */
        private RulesEventBatch freeze(TurnStamp openStamp) {
            return new RulesEventBatch(id, events, stamp != null ? stamp : openStamp);
        }
    }

    /** Stands in a deque, which takes no {@code null}, for "no scope was open". */
    private static final Batch NO_BATCH = new Batch(0);

    private final List<Batch> closed = new ArrayList<>();
    private Batch open;
    private int openDepth;
    /** The scopes an isolated batch set aside, innermost last, each with its depth. */
    private final Deque<Batch> suspended = new ArrayDeque<>();
    private final Deque<Integer> suspendedDepths = new ArrayDeque<>();
    private long nextBatchId = 1;
    @InCopies(value = InCopies.Treatment.LEFT_OUT, why = "The copy is made while its own log is suppressed.")
    private int suppressDepth;
    private final Map<UUID, Zone> cardZones = new HashMap<>();
    /** The player whose zone each card was last seen in: its owner (CR 400.3), for events that don't name one. */
    private final Map<UUID, UUID> cardOwners = new HashMap<>();
    /** Departure events not yet drained, keyed by each physical card that left with the permanent. */
    private final Map<UUID, ZoneChangeEvent> departures = new HashMap<>();
    private final Map<UUID, ZoneChangeCause> causes = new HashMap<>();
    /** The cards whose destination waits for a player's choice, with how each moves ({@link #awaitArrival}). */
    private final Map<UUID, AwaitedArrival> awaitedArrivals = new HashMap<>();
    private Card castingSpell;
    /** Whether token entries are held back ({@link #holdTokenEntries}). */
    private boolean holdingTokenEntries;
    /** The token entries held back since {@link #holdTokenEntries}, in order. */
    private final List<RulesEvent> heldTokenEntries = new ArrayList<>();
    @InCopies(value = InCopies.Treatment.LEFT_OUT, why = "A callback into the game the log belongs to.")
    private final Consumer<RulesEventBatch> onClose;
    @InCopies(value = InCopies.Treatment.LEFT_OUT, why = "A callback into the game the log belongs to.")
    private final Supplier<UUID> resolvingController;
    @InCopies(value = InCopies.Treatment.LEFT_OUT, why = "A callback into the game the log belongs to.")
    private final Supplier<TurnStamp> turnStamp;

    /** A log that tells nobody when a batch closes. */
    public RulesEventLog() {
        this(batch -> { });
    }

    /**
     * A log that hands every batch to {@code onClose} as it closes, which is when the trigger pipeline matches
     * it: an occurrence is complete once its outermost scope ends (or at once, for an event outside a scope).
     */
    public RulesEventLog(Consumer<RulesEventBatch> onClose) {
        this(onClose, () -> null);
    }

    /**
     * As {@link #RulesEventLog(Consumer)}; every zone change also records {@code resolvingController}'s answer: the
     * controller of the spell or ability resolving as it happens, or {@code null}.
     */
    public RulesEventLog(Consumer<RulesEventBatch> onClose, Supplier<UUID> resolvingController) {
        this(onClose, resolvingController, () -> TurnStamp.NONE);
    }

    /**
     * As {@link #RulesEventLog(Consumer, Supplier)}; every batch is also stamped, as it closes, with
     * {@code turnStamp}'s answer: the turn it belongs to and the active player then.
     */
    public RulesEventLog(Consumer<RulesEventBatch> onClose, Supplier<UUID> resolvingController,
                         Supplier<TurnStamp> turnStamp) {
        this.onClose = Objects.requireNonNull(onClose, "onClose");
        this.resolvingController = Objects.requireNonNull(resolvingController, "resolvingController");
        this.turnStamp = Objects.requireNonNull(turnStamp, "turnStamp");
    }

    /** Opens a batch scope: until the matching {@link #endBatch}, every event joins one batch. */
    public void beginBatch() {
        if (openDepth++ == 0) {
            open = new Batch(nextBatchId++);
        }
    }

    /** Closes a batch scope; the outermost one closes the batch, which is dropped if it stayed empty. */
    public void endBatch() {
        if (openDepth == 0) {
            return;
        }
        if (--openDepth == 0) {
            Batch closing = open;
            open = null;
            if (!closing.events.isEmpty()) {
                closing.stamp = turnStamp.get();
                closed.add(closing);
                onClose.accept(closing.freeze(closing.stamp));
            }
        }
    }

    /**
     * Opens a batch scope as {@link #beginBatch} does, for one simultaneous event made of several steps. If it opens
     * a new batch, that batch is joinable ({@link #isJoinableBatchOpen}): the permanents a step removes together join
     * it instead of being matched as an isolated batch of their own, since they leave in the same event as the rest.
     */
    public void beginJoinableBatch() {
        boolean opensBatch = openDepth == 0;
        beginBatch();
        if (opensBatch) {
            open.joinable = true;
        }
    }

    /**
     * Whether the open batch is one {@link #beginJoinableBatch} opened; an isolated batch opened inside it sets it
     * aside, so this is {@code false} there.
     */
    public boolean isJoinableBatchOpen() {
        return open != null && open.joinable;
    }

    /**
     * Opens a batch of its own even inside an open scope, which it sets aside until {@link #endIsolatedBatch}: an
     * occurrence an effect performs among its other moves (a destroy-all), matched as it ends while the state the
     * game looks back to (CR 603.10a) is still at hand.
     */
    public void beginIsolatedBatch() {
        suspended.addLast(open == null ? NO_BATCH : open);
        suspendedDepths.addLast(openDepth);
        open = null;
        openDepth = 0;
        beginBatch();
    }

    /** Closes the isolated batch {@link #beginIsolatedBatch} opened and reopens the scope it set aside. */
    public void endIsolatedBatch() {
        if (suspended.isEmpty()) {
            endBatch();
            return;
        }
        while (openDepth > 0) {
            endBatch();
        }
        Batch outer = suspended.removeLast();
        open = outer.isNone() ? null : outer;
        openDepth = suspendedDepths.removeLast();
    }

    /**
     * Runs {@code move} as an occurrence of its own, even inside an open scope. Cards an effect exiles "until" it
     * exiles a certain card (cascade, discover, "exile cards from the top of your library until …") are exiled one at
     * a time, so a "whenever one or more cards are put into exile" ability triggers for each of them.
     */
    public void separately(Runnable move) {
        beginIsolatedBatch();
        try {
            move.run();
        } finally {
            endIsolatedBatch();
        }
    }

    /**
     * Runs {@code moves} as one batch, joining the open scope if there is one: the cards one instruction moves leave or
     * arrive in one event, so a "one or more cards" ability triggers once for all of them (CR 603.2c). For a move of
     * several cards made outside an effect's own resolution step, such as in answer to a choice or as a cost.
     */
    public void together(Runnable moves) {
        beginBatch();
        try {
            moves.run();
        } finally {
            endBatch();
        }
    }

    /** Emits {@code event} as an occurrence of its own ({@link #separately}), even inside an open scope. */
    public void occur(RulesEvent event) {
        separately(() -> emit(event));
    }

    /**
     * Holds back the entry event of every token that enters from now on until {@link #releaseTokenEntries}: the tokens
     * of one simultaneous token entry enter in one event (CR 603.6a, 603.2c), so they are matched as one batch as the
     * event ends, even when a creation of it waits for an answer and the batch it began in closes meanwhile.
     */
    public void holdTokenEntries() {
        holdingTokenEntries = true;
    }

    /**
     * Ends {@link #holdTokenEntries}: the held entries are emitted, in order, into the open batch, or as one batch of
     * their own when none is open.
     */
    public void releaseTokenEntries() {
        holdingTokenEntries = false;
        if (heldTokenEntries.isEmpty()) {
            return;
        }
        List<RulesEvent> released = List.copyOf(heldTokenEntries);
        heldTokenEntries.clear();
        beginBatch();
        try {
            released.forEach(this::emit);
        } finally {
            endBatch();
        }
    }

    /**
     * The token entries held back since {@link #holdTokenEntries} and not released yet, in order: tokens already on
     * the battlefield whose simultaneous entry is still being made.
     */
    public List<RulesEvent> heldTokenEntries() {
        return List.copyOf(heldTokenEntries);
    }

    /** Whether a batch scope is open. */
    public boolean isBatchOpen() {
        return openDepth > 0;
    }

    /** Adds {@code event} to the open batch, or as a batch of its own when none is open. */
    public void emit(RulesEvent event) {
        if (suppressDepth > 0) {
            return;
        }
        if (open != null) {
            open.events.add(event);
            return;
        }
        Batch single = new Batch(nextBatchId++);
        single.events.add(event);
        single.stamp = turnStamp.get();
        closed.add(single);
        onClose.accept(single.freeze(single.stamp));
    }

    /** Stops emitting and tracking until the matching {@link #resume}. */
    public void suppress() {
        suppressDepth++;
    }

    public void resume() {
        if (suppressDepth > 0) {
            suppressDepth--;
        }
    }

    public boolean isSuppressed() {
        return suppressDepth > 0;
    }

    /** Records that {@code card} is in {@code zone} without emitting anything, for cards a game starts with. */
    public void track(Card card, UUID ownerId, Zone zone) {
        if (suppressDepth == 0 && card != null) {
            cardZones.put(card.getId(), zone);
            if (ownerId != null) {
                cardOwners.put(card.getId(), ownerId);
            }
        }
    }

    /** {@code ownerId}, or the player whose zone the card was last seen in when it is {@code null}. */
    private UUID ownerOr(UUID ownerId, Card card) {
        return ownerId != null ? ownerId : cardOwners.get(card.getId());
    }

    /** The zone the log last saw the card arrive in, or {@code null}. */
    public Zone zoneOf(UUID cardId) {
        return cardZones.get(cardId);
    }

    /**
     * Names why object {@code objectId} (a permanent or a card) is about to move, until
     * {@link #restoreCause} puts {@code previous}, the value this returns, back.
     */
    public ZoneChangeCause setCause(UUID objectId, ZoneChangeCause cause) {
        return causes.put(objectId, cause);
    }

    /**
     * Names {@code spell} as the spell its controller is casting while the permanents leaving from now on leave
     * (CR 601.2): sacrificed to pay its costs, or to pay the cost of a mana ability activated to pay for it
     * (CR 601.2g, CR 605.3a). {@link #restoreCastingSpell} puts {@code previous}, the value this returns, back.
     */
    public Card setCastingSpell(Card spell) {
        Card previous = castingSpell;
        castingSpell = spell;
        return previous;
    }

    public void restoreCastingSpell(Card previous) {
        castingSpell = previous;
    }


    public void restoreCause(UUID objectId, ZoneChangeCause previous) {
        if (previous == null) {
            causes.remove(objectId);
        } else {
            causes.put(objectId, previous);
        }
    }

    /**
     * Card {@code cardId} has left its zone and a player chooses where it goes, which replacement applies
     * (CR 616.1), after the call moving it has returned and restored its cause. Its arrival keeps the cause it has
     * now and the controller of the spell or ability resolving now, so a discarded card its owner then exiles was
     * still discarded.
     */
    public void awaitArrival(UUID cardId) {
        if (suppressDepth > 0) {
            return;
        }
        awaitedArrivals.put(cardId, new AwaitedArrival(causes.getOrDefault(cardId, ZoneChangeCause.OTHER),
                resolvingController.get()));
    }

    /**
     * The permanent that card {@code cardId} left the battlefield as has gone to {@code to}, chosen after it left
     * ({@link #awaitArrival}). Its departure names that zone even when no card was added there, as for a
     * token bound for a library, which is on its way out of existence (CR 111.7).
     */
    public void departureSettled(UUID cardId, Zone to) {
        if (suppressDepth > 0) {
            return;
        }
        awaitedArrivals.remove(cardId);
        consumeDeparture(cardId, to, null);
    }

    /**
     * {@code card} was added to {@code to}, the zone list of {@code ownerId}. Emits the zone change from the
     * zone the card was last seen in, or rewrites the departure of the permanent it just left the battlefield
     * as. A card put into another player's zone of the zone kind it left (a graveyard to a graveyard) changes zones,
     * as each player's is a zone of its own (CR 400.1), and names the player whose zone it left
     * ({@link ZoneChangeEvent#fromHolderId}).
     */
    public void arrived(Card card, UUID ownerId, Zone to) {
        if (suppressDepth > 0 || card == null) {
            return;
        }
        UUID cardId = card.getId();
        AwaitedArrival awaited = awaitedArrivals.remove(cardId);
        UUID fromHolderId = cardOwners.get(cardId);
        if (ownerId != null) {
            cardOwners.put(cardId, ownerId);
        }
        if (consumeDeparture(cardId, to, ownerId)) {
            cardZones.put(cardId, to);
            return;
        }
        Zone from = cardZones.put(cardId, to);
        UUID toHolderId = ownerOr(ownerId, card);
        if (from == to && !(to.isEachPlayers() && fromHolderId != null && toHolderId != null
                && !fromHolderId.equals(toHolderId))) {
            return;
        }
        emit(new ZoneChangeEvent(card, toHolderId, from, to,
                awaited != null ? awaited.cause() : causes.getOrDefault(cardId, ZoneChangeCause.OTHER), null, null)
                .withCauseController(awaited != null ? awaited.causeControllerId() : resolvingController.get())
                .withFromHolder(fromHolderId));
    }

    /**
     * {@code permanent} entered the battlefield under {@code controllerId}'s control. Emits the zone change
     * from the zone its card was last seen in, with a snapshot of the permanent as it entered.
     */
    public void entered(Permanent permanent, UUID ownerId, UUID controllerId) {
        entered(permanent, ownerId, controllerId, null);
    }

    /**
     * As {@link #entered(Permanent, UUID, UUID)}, recording {@code enteredAs}, the permanent's characteristics as it
     * entered ({@link ZoneChangeEvent#enteredAs}).
     */
    public void entered(Permanent permanent, UUID ownerId, UUID controllerId, Card enteredAs) {
        if (suppressDepth > 0) {
            return;
        }
        Card card = permanent.getOriginalCard();
        Zone from = cardZones.get(card.getId());
        if (from == null) {
            from = permanent.getEnteredFromZone();
        }
        for (UUID cardId : List.of(card.getId(), permanent.getCard().getId())) {
            consumeDeparture(cardId, null, null);
            cardZones.put(cardId, Zone.BATTLEFIELD);
        }
        // A token enters the battlefield only by being created (CR 701.7a).
        ZoneChangeCause defaultCause = permanent.getCard().isToken() ? ZoneChangeCause.CREATE : ZoneChangeCause.OTHER;
        ZoneChangeEvent entry = new ZoneChangeEvent(card, ownerOr(ownerId, card), from, Zone.BATTLEFIELD,
                causes.getOrDefault(permanent.getId(), defaultCause),
                new Permanent(permanent), controllerId).withCauseController(resolvingController.get())
                .withEnteredAs(enteredAs);
        if (holdingTokenEntries && permanent.getCard().isToken()) {
            heldTokenEntries.add(entry);
        } else {
            emit(entry);
        }
    }

    /**
     * Withdraws the entry event of permanent {@code permanentId}, whose entry a replacement turned into something
     * else after it was placed (an Upgrade permanent exiled instead, or merged into the artifact it covers). Its
     * card is back in the zone it came from, so its next arrival names that zone.
     */
    public void retractEntry(UUID permanentId) {
        if (suppressDepth > 0) {
            return;
        }
        for (int i = heldTokenEntries.size() - 1; i >= 0; i--) {
            if (heldTokenEntries.get(i) instanceof ZoneChangeEvent entry
                    && entry.permanent().getId().equals(permanentId)) {
                heldTokenEntries.remove(i);
                restoreZoneBefore(entry);
                return;
            }
        }
        List<Batch> batches = new ArrayList<>(closed);
        if (open != null) {
            batches.add(open);
        }
        for (Batch batch : batches) {
            for (int i = batch.events.size() - 1; i >= 0; i--) {
                if (batch.events.get(i) instanceof ZoneChangeEvent entry && entry.enteredBattlefield()
                        && entry.permanent().getId().equals(permanentId)) {
                    batch.events.remove(i);
                    if (batch.events.isEmpty() && batch != open) {
                        closed.remove(batch);
                    }
                    restoreZoneBefore(entry);
                    return;
                }
            }
        }
    }

    /** Puts the card of a withdrawn entry back, for the log, in the zone it came from. */
    private void restoreZoneBefore(ZoneChangeEvent entry) {
        if (entry.from() == null) {
            cardZones.remove(entry.card().getId());
        } else {
            cardZones.put(entry.card().getId(), entry.from());
        }
    }

    /**
     * A permanent left the battlefield, meant for {@code intendedTo}.
     *
     * @param lastKnown    its last-known snapshot; the log keeps it, so pass a copy
     * @param card         its physical card (the original card of a merged or melded permanent)
     * @param cardIds      every card that leaves with it, whose arrival elsewhere rewrites the destination
     * @param ownerId      the card's owner
     * @param controllerId its controller as it left
     */
    public void departed(Permanent lastKnown, Card card, Collection<UUID> cardIds, UUID ownerId,
                         UUID controllerId, Zone intendedTo) {
        departed(lastKnown, card, cardIds, ownerId, controllerId, intendedTo, List.of(), false,
                DepartedAttachments.NONE, List.of());
    }

    /**
     * As {@link #departed(Permanent, Card, Collection, UUID, UUID, Zone)}, with the abilities granted to it as it
     * left, whether its death would have caused no triggers, what was attached to it and which cards haunted it
     * (see {@link ZoneChangeEvent}).
     */
    public void departed(Permanent lastKnown, Card card, Collection<UUID> cardIds, UUID ownerId,
                         UUID controllerId, Zone intendedTo, List<Ability> grantedAbilities,
                         boolean deathTriggersSuppressed, DepartedAttachments attachments, List<UUID> hauntedBy) {
        if (suppressDepth > 0) {
            return;
        }
        ZoneChangeEvent event = new ZoneChangeEvent(card, ownerOr(ownerId, card), Zone.BATTLEFIELD, intendedTo,
                causes.getOrDefault(lastKnown.getId(), ZoneChangeCause.OTHER), lastKnown, controllerId,
                grantedAbilities, deathTriggersSuppressed, castingSpell, attachments, hauntedBy, resolvingController.get());
        for (UUID cardId : cardIds) {
            departures.put(cardId, event);
            cardZones.put(cardId, intendedTo);
        }
        emit(event);
    }

    /**
     * If {@code cardId} left the battlefield and hasn't arrived anywhere yet, ends that departure's wait:
     * with a non-null {@code to} that differs from its destination, the departure event is rewritten to it, and a
     * card put into another player's graveyard, hand or library than its owner's as it left (an ante exchange of
     * ownership, Timmerian Fiends) is rewritten to be owned by {@code holderId}, whose zone it went to.
     */
    private boolean consumeDeparture(UUID cardId, Zone to, UUID holderId) {
        ZoneChangeEvent departure = departures.get(cardId);
        if (departure == null) {
            return false;
        }
        departures.values().removeIf(waiting -> waiting == departure);
        ZoneChangeEvent arrived = departure;
        if (to != null && to != departure.to()) {
            arrived = arrived.withTo(to);
        }
        if (to != null && to.isEachPlayers() && holderId != null && !holderId.equals(departure.ownerId())) {
            arrived = arrived.withOwner(holderId);
        }
        if (arrived != departure) {
            replace(departure, arrived);
        }
        return true;
    }

    private void replace(RulesEvent previous, RulesEvent replacement) {
        List<Batch> batches = new ArrayList<>(closed);
        if (open != null) {
            batches.add(open);
        }
        for (Batch batch : batches) {
            for (int i = 0; i < batch.events.size(); i++) {
                if (batch.events.get(i) == previous) {
                    batch.events.set(i, replacement);
                    return;
                }
            }
        }
    }

    /**
     * Every batch not yet drained, the open one included, without taking them. The open batch is stamped with the
     * turn it is read in.
     */
    public List<RulesEventBatch> pending() {
        List<RulesEventBatch> pending = new ArrayList<>(closed.size() + 1);
        closed.forEach(batch -> pending.add(batch.freeze(TurnStamp.NONE)));
        if (open != null && !open.events.isEmpty()) {
            pending.add(open.freeze(turnStamp.get()));
        }
        return pending;
    }

    /**
     * The scopes an isolated batch set aside ({@link #beginIsolatedBatch}), outermost first, stamped with the turn they
     * are read in: an occurrence still under way whose events have happened, though its batch is matched only once the
     * isolated one has ended.
     */
    public List<RulesEventBatch> suspendedBatches() {
        List<RulesEventBatch> batches = new ArrayList<>(suspended.size());
        for (Batch batch : suspended) {
            if (!batch.isNone() && !batch.events.isEmpty()) {
                batches.add(batch.freeze(turnStamp.get()));
            }
        }
        return batches;
    }

    /**
     * Takes every closed batch, in order, but for one a permanent left in that waits for a player to choose where it
     * goes. An open batch stays open, and any other departure that hasn't arrived anywhere by now keeps the destination
     * it was emitted with.
     */
    public List<RulesEventBatch> drain() {
        List<RulesEventBatch> drained = new ArrayList<>(closed.size());
        List<Batch> kept = new ArrayList<>();
        for (Batch batch : closed) {
            if (awaitsDeparture(batch.events)) {
                kept.add(batch);
            } else {
                drained.add(batch.freeze(TurnStamp.NONE));
            }
        }
        closed.clear();
        closed.addAll(kept);
        departures.values().removeIf(waiting -> (open == null || !open.events.contains(waiting))
                && kept.stream().noneMatch(batch -> batch.events.contains(waiting)));
        return drained;
    }

    /** Whether a permanent that left in {@code batch} waits for a player to choose where it goes ({@link #awaitArrival}). */
    public boolean awaitsDeparture(RulesEventBatch batch) {
        return awaitsDeparture(batch.events());
    }

    private boolean awaitsDeparture(List<RulesEvent> events) {
        return !awaitedArrivals.isEmpty() && departures.entrySet().stream().anyMatch(departure ->
                awaitedArrivals.containsKey(departure.getKey()) && events.contains(departure.getValue()));
    }

    /** The closed batch {@code id} not yet drained, as its events read now. */
    public RulesEventBatch closedBatch(long id) {
        return closed.stream().filter(batch -> batch.id == id).findFirst()
                .orElseThrow(() -> new IllegalStateException("No closed batch " + id))
                .freeze(TurnStamp.NONE);
    }
}
