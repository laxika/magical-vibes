package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.Zone;

import java.util.List;
import java.util.Set;

/**
 * "Search your graveyard and/or library for a card named ... and put it onto the battlefield. If you search your library
 * this way, shuffle": the controller chooses which zones are searched as the effect is applied.
 *
 * <p>{@link #attachedToTarget}: the one card found enters attached to target creature (Arachnus Spinner). The player
 * chooses graveyard, library or both, kept in {@code selectedZones}, and then a match of those zones; when the target is
 * no longer a legal creature nothing is searched.
 *
 * <p>{@link #oneOfEach}: "your graveyard, hand, and/or library for a card named X and/or a card named Y" (Agency
 * Outfitter): the player chooses whether the library is searched too, then picks up to one card of each name from the
 * zones searched, any of them left unfound.
 *
 * <p>"Your graveyard, hand, and library" always searches all of them:
 * {@link SearchLibraryEffect#inGraveyardHandAndLibrary}.
 */
public record SearchZonesForCardNamedToBattlefieldEffect(List<String> cardNames, boolean attachToTarget,
                                                         Set<Zone> selectedZones) implements CardEffect {

    public SearchZonesForCardNamedToBattlefieldEffect {
        cardNames = List.copyOf(cardNames);
        selectedZones = Set.copyOf(selectedZones);
        if (attachToTarget ? cardNames.size() != 1 : cardNames.size() < 2) {
            throw new IllegalArgumentException("One card is attached to the target, or one of each name is found: " + cardNames);
        }
    }

    public static SearchZonesForCardNamedToBattlefieldEffect attachedToTarget(String cardName) {
        return new SearchZonesForCardNamedToBattlefieldEffect(List.of(cardName), true, Set.of());
    }

    public static SearchZonesForCardNamedToBattlefieldEffect oneOfEach(String... cardNames) {
        return new SearchZonesForCardNamedToBattlefieldEffect(List.of(cardNames), false, Set.of());
    }

    /** The same search of the zones the player chose. */
    public SearchZonesForCardNamedToBattlefieldEffect in(Zone... zones) {
        return new SearchZonesForCardNamedToBattlefieldEffect(cardNames, attachToTarget, Set.of(zones));
    }

    @Override
    public TargetSpec targetSpec() {
        return attachToTarget ? TargetSpec.harmful(TargetPredicates.creature()) : TargetSpec.NONE;
    }
}
