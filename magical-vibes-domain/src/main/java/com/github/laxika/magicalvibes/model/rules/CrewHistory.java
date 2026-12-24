package com.github.laxika.magicalvibes.model.rules;

import com.github.laxika.magicalvibes.model.CardSubtype;

import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * The creatures a {@link TurnHistory} records being tapped to crew a Vehicle (CR 702.122a) or saddle a Mount
 * (CR 702.171a), by the permanent they crewed or saddled. A creature's creature types are the ones it had as it was
 * tapped.
 */
public final class CrewHistory {

    /** The permanents that are saddled: they became saddled, and no cleanup step ended it since. */
    private static final TurnHistory.Fold<Set<UUID>> SADDLED = new TurnHistory.Fold<>() {
        @Override
        public Set<UUID> empty() {
            return new HashSet<>();
        }

        @Override
        public Set<UUID> copy(Set<UUID> answer) {
            return new HashSet<>(answer);
        }

        @Override
        public void add(Set<UUID> answer, TurnHistory.Entry entry) {
            if (entry.event() instanceof CrewEvent.BecameSaddled saddled) {
                answer.add(saddled.mount().getId());
            } else if (entry.event() instanceof TurnEvent.Cleanup) {
                answer.clear();
            }
        }
    };

    private CrewHistory() {
    }

    /**
     * Whether the permanent {@code permanentId} is saddled: it became saddled this turn, which lasts until the cleanup
     * step ends the "until end of turn" effects or it leaves the battlefield (CR 702.171b, 514.2).
     */
    public static boolean isSaddled(TurnHistory history, UUID permanentId) {
        return permanentId != null && history.fold(SADDLED).contains(permanentId);
    }

    /** The creatures tapped to crew {@code vehicleId}, oldest first. */
    public static Stream<CrewEvent.CreatureTappedToCrewOrSaddle> crewsOf(TurnHistory history, UUID vehicleId) {
        return tapsFor(history, vehicleId).filter(CrewEvent.CreatureTappedToCrewOrSaddle::crewsVehicle);
    }

    /** The creatures tapped to saddle {@code mountId}, oldest first. */
    public static Stream<CrewEvent.CreatureTappedToCrewOrSaddle> saddlesOf(TurnHistory history, UUID mountId) {
        return tapsFor(history, mountId).filter(CrewEvent.CreatureTappedToCrewOrSaddle::saddles);
    }

    /** The ids of the creatures that crewed {@code vehicleId}. */
    public static Set<UUID> creaturesThatCrewed(TurnHistory history, UUID vehicleId) {
        return crewsOf(history, vehicleId).map(tap -> tap.creature().getId())
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    /** The ids of the creatures that saddled {@code mountId}. */
    public static Set<UUID> creaturesThatSaddled(TurnHistory history, UUID mountId) {
        return saddlesOf(history, mountId).map(tap -> tap.creature().getId())
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    /** Whether a creature of type {@code subtype} crewed {@code vehicleId}. */
    public static boolean crewedBySubtype(TurnHistory history, UUID vehicleId, CardSubtype subtype) {
        return subtype != null && crewsOf(history, vehicleId).anyMatch(tap -> tap.creatureSubtypes().contains(subtype));
    }

    private static Stream<CrewEvent.CreatureTappedToCrewOrSaddle> tapsFor(TurnHistory history, UUID permanentId) {
        if (permanentId == null) {
            return Stream.empty();
        }
        return history.events(CrewEvent.CreatureTappedToCrewOrSaddle.class)
                .filter(tap -> tap.permanent() != null && permanentId.equals(tap.permanent().getId()));
    }
}
