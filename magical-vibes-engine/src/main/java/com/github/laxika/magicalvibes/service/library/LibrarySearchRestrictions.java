package com.github.laxika.magicalvibes.service.library;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.CantSearchLibrariesEffect;
import com.github.laxika.magicalvibes.model.effect.OpponentsCantSearchLibrariesEffect;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.StaticAbilitiesInForce;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import java.util.List;

import java.util.Set;
import java.util.UUID;

/**
 * The one rule for whether a player may search a library: read by the search paths (which log the prevention) and by
 * the choices that can't be made when searching is impossible (CR 608.2d).
 */
public final class LibrarySearchRestrictions {

    private LibrarySearchRestrictions() {}

    /** Why a library can't be searched: the restricting permanent, or {@code null} for a this-turn effect or a plane. */
    public record Restriction(Permanent source) {
    }

    /**
     * What stops {@code searcherId} from searching {@code libraryOwnerId}'s library when an effect controlled by
     * {@code causingControllerId} has them search it: {@code null} when nothing does. A permanent whose tax the searcher
     * paid this turn (Leonin Arbiter) stops nothing. Asking changes and logs nothing.
     */
    public static Restriction find(GameData gameData, GameQueryService gameQueryService, UUID searcherId,
                                   UUID libraryOwnerId, UUID causingControllerId) {
        // A floated copy (Shadow of Doubt) reads "you" as the player it is on.
        for (FloatingContinuousEffect floating
                : gameData.floatingEffectsOnPlayer(searcherId, CantSearchLibrariesEffect.class)) {
            UUID you = floating.affectedPlayerId() != null ? floating.affectedPlayerId() : floating.controllerId();
            if (SubjectResolutionService.namesPlayer(null, you, searcherId,
                    ((CantSearchLibrariesEffect) floating.effect()).players())) {
                return new Restriction(null);
            }
        }
        StaticAbilitiesInForce staticAbilities = gameQueryService.staticAbilitiesInForce();
        if (causingControllerId != null && libraryOwnerId.equals(causingControllerId)) {
            for (var active : staticAbilities.all(gameData, OpponentsCantSearchLibrariesEffect.class)) {
                if (!active.controllerId().equals(causingControllerId)) {
                    return new Restriction(active.permanent());
                }
            }
        }
        for (var active : staticAbilities.all(gameData, CantSearchLibrariesEffect.class)) {
            if (SubjectResolutionService.namesPlayer(active.permanent(), active.controllerId(), searcherId,
                    active.effect().players()) && !isPaid(gameData, searcherId, active)) {
                return new Restriction(active.permanent());
            }
        }
        return null;
    }

    /** The permanents with a restriction {@code playerId} may still pay {2} to ignore this turn (Leonin Arbiter). */
    public static List<UUID> unpaidTaxes(GameData gameData, GameQueryService gameQueryService, UUID playerId) {
        return gameQueryService.staticAbilitiesInForce().all(gameData, CantSearchLibrariesEffect.class).stream()
                .filter(active -> active.effect().payableToIgnore() && !isPaid(gameData, playerId, active))
                .map(StaticAbilitiesInForce.InForce::sourceId)
                .toList();
    }

    private static boolean isPaid(GameData gameData, UUID playerId,
                                  StaticAbilitiesInForce.InForce<CantSearchLibrariesEffect> active) {
        return active.effect().payableToIgnore() && gameData.turnRecords.paidSearchTaxPermanentIds
                .getOrDefault(playerId, Set.of()).contains(active.sourceId());
    }
}
