package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.LibrarySearchFollowUp;
import com.github.laxika.magicalvibes.model.PendingForcedSacrifice;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.NaturalBalanceEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Resolves {@link NaturalBalanceEffect}. Land counts are read once, up front, so the two halves are
 * over disjoint player sets: players with six or more lands sacrifice down to five (they choose
 * which of their lands to sacrifice; a land that can't be chosen can't be kept, so it is always
 * sacrificed), players with four or fewer may search for up to five minus their land count basic
 * land cards. Both halves are queued in APNAP order (CR 101.4) and run through
 * {@link BasicLandSearchQueueSupport}, searches first.
 */
@Component
@RequiredArgsConstructor
public class NaturalBalanceEffectHandler implements NormalEffectHandlerBean {

    private static final int TARGET_LANDS = 5;

    private final PredicateEvaluationService predicateEvaluationService;
    private final BasicLandSearchQueueSupport basicLandSearchQueueSupport;
    private final DestructionSupport destructionSupport;
    private final GameQueryService gameQueryService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return NaturalBalanceEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        List<LibrarySearchFollowUp.BasicLandsPick> searchers = new ArrayList<>();
        List<PendingForcedSacrifice> sacrificers = new ArrayList<>();
        List<UUID> unkeepableLandIds = new ArrayList<>();

        for (UUID playerId : basicLandSearchQueueSupport.apnapOrder(gameData)) {
            List<Permanent> lands = lands(gameData, playerId);
            if (lands.size() > TARGET_LANDS) {
                if (!gameQueryService.canEffectCauseSacrifice(
                        gameData, playerId, entry.getControllerId())) {
                    continue;
                }
                List<UUID> keepableIds = lands.stream()
                        .filter(land -> !gameQueryService.cantBeChosen(gameData, land))
                        .map(Permanent::getId)
                        .toList();
                lands.stream().map(Permanent::getId).filter(id -> !keepableIds.contains(id))
                        .forEach(unkeepableLandIds::add);
                if (keepableIds.size() > TARGET_LANDS) {
                    sacrificers.add(new PendingForcedSacrifice(
                            playerId, keepableIds.size() - TARGET_LANDS, keepableIds));
                }
            } else if (lands.size() < TARGET_LANDS) {
                searchers.add(new LibrarySearchFollowUp.BasicLandsPick(playerId, TARGET_LANDS - lands.size()));
            }
        }

        // "may search" and "each player who searched this way shuffles": an optional search whose
        // searchers shuffle after the queue, so a player with an empty library still gets the choice.
        LibrarySearchFollowUp searches = LibrarySearchFollowUp.basicLandSearches(searchers, List.of(), true);
        searches = searches.withBasicLandSearchQueue(
                searches.basicLandSearchQueue().withOptionalSearch(true));
        if (!sacrificers.isEmpty()) {
            destructionSupport.beginNextForcedSacrificeFromQueue(
                    gameData, sacrificers, unkeepableLandIds, true, searches);
        } else {
            if (!unkeepableLandIds.isEmpty()) {
                destructionSupport.performSimultaneousSacrifice(gameData, unkeepableLandIds);
            }
            basicLandSearchQueueSupport.advance(gameData, searches);
        }
    }

    private List<Permanent> lands(GameData gameData, UUID playerId) {
        List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
        if (battlefield == null || battlefield.isEmpty()) {
            return List.of();
        }
        PermanentIsLandPredicate isLand = new PermanentIsLandPredicate();
        return battlefield.stream()
                .filter(p -> predicateEvaluationService.matchesPermanentPredicate(gameData, p, isLand))
                .toList();
    }
}
