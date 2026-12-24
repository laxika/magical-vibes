package com.github.laxika.magicalvibes.model.replacement;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Destination;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.Zone;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * A card or permanent about to change zones while replacement effects such as "exile it instead" change where it goes
 * (CR 614.6). A replacement only rewrites the event, so every one is pure; what becomes of the move is a
 * {@link MoveOutcome}. It lives only while its outcomes are worked out, never in the game.
 *
 * @param card         the card, or the permanent's card as it is on the battlefield
 * @param permanent    the permanent leaving the battlefield, or {@code null} for a card from another zone
 * @param spell        the spell whose card leaves the stack, or {@code null} for any other move
 * @param resolving    whether the spell leaves as the last step of its resolution, not countered or fizzled
 * @param from         the zone it leaves, or {@code null} when that isn't known or it is a new card
 * @param ownerId      whose graveyard, hand or library it goes to
 * @param controllerId its controller, or {@code null} for a card nobody controls
 * @param destination  where it goes as the event currently stands
 * @param riders       what the replacements applied so far add
 */
public record ZoneMoveEvent(Card card, Permanent permanent, StackEntry spell, boolean resolving, Zone from,
                            UUID ownerId, UUID controllerId, Destination destination, List<MoveRider> riders, Set<String> appliedKeys)
        implements ReplacementEvent {

    public ZoneMoveEvent {
        Objects.requireNonNull(card, "card");
        Objects.requireNonNull(destination, "destination");
        riders = List.copyOf(riders);
        appliedKeys = Set.copyOf(appliedKeys);
    }

    public static ZoneMoveEvent ofPermanent(Permanent permanent, UUID ownerId, UUID controllerId,
                                            Destination destination) {
        return new ZoneMoveEvent(permanent.getCard(), permanent, null, false, Zone.BATTLEFIELD, ownerId, controllerId, destination,
                List.of(), Set.of());
    }

    public static ZoneMoveEvent ofCard(Card card, Zone from, UUID ownerId, UUID controllerId, Destination destination) {
        return new ZoneMoveEvent(card, null, null, false, from, ownerId, controllerId, destination, List.of(), Set.of());
    }

    /** {@code spell}'s card leaving the stack for {@code destination}. */
    public static ZoneMoveEvent ofSpell(StackEntry spell, boolean resolving, Destination destination) {
        return new ZoneMoveEvent(spell.getPhysicalCard(), null, spell, resolving, Zone.STACK, spell.getOwnerId(),
                spell.getControllerId(), destination, List.of(), Set.of());
    }

    /** The controller of the affected object, or its owner when it has none (CR 616.1). */
    @Override
    public UUID chooserId() {
        return controllerId != null ? controllerId : ownerId;
    }

    @Override
    public int amount() {
        return 1;
    }

    /** This event sent to {@code newDestination} instead, {@code added} happening too. */
    public ZoneMoveEvent to(Destination newDestination, List<MoveRider> added) {
        List<MoveRider> kept = new ArrayList<>(riders);
        if (!newDestination.equals(destination)) {
            kept.removeIf(MoveRider::aboutTheCard);
        }
        kept.addAll(added);
        return new ZoneMoveEvent(card, permanent, spell, resolving, from, ownerId, controllerId, newDestination, kept, appliedKeys);
    }

    @Override
    public ZoneMoveEvent withApplied(String key) {
        Set<String> keys = new HashSet<>(appliedKeys);
        keys.add(key);
        return new ZoneMoveEvent(card, permanent, spell, resolving, from, ownerId, controllerId, destination, riders, keys);
    }

    @Override
    public ZoneMoveEvent withoutAppliedKeys() {
        return new ZoneMoveEvent(card, permanent, spell, resolving, from, ownerId, controllerId, destination, riders, Set.of());
    }
}
