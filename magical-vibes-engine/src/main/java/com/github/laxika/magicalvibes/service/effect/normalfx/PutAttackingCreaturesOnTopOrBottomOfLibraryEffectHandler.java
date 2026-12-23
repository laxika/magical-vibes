package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.PutAttackingCreaturesOnTopOrBottomOfLibraryEffect;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import org.springframework.stereotype.Component;

/**
 * Starts the owner-by-owner top-or-bottom decisions for all attacking creatures present when the
 * spell resolves.
 */
@Component
@RequiredArgsConstructor
public class PutAttackingCreaturesOnTopOrBottomOfLibraryEffectHandler implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final PlayerInputService playerInputService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return PutAttackingCreaturesOnTopOrBottomOfLibraryEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        List<UUID> attackingCreatureIds = new ArrayList<>();
        gameData.forEachPermanent((playerId, permanent) -> {
            if (permanent.isAttacking() && gameQueryService.isCreature(gameData, permanent)) {
                attackingCreatureIds.add(permanent.getId());
            }
        });
        // Owners choose in APNAP order (CR 101.4).
        List<UUID> apnap = SubjectResolutionService.apnapOrder(gameData);
        attackingCreatureIds.sort(Comparator.comparingInt(creatureId ->
                apnap.indexOf(ownerId(gameData, gameQueryService.findPermanentById(gameData, creatureId)))));

        beginNextChoice(gameData, entry.getCard().getName(), attackingCreatureIds, List.of(), List.of());
    }

    /**
     * Asks the owner of the first of {@code pendingIds} still on the battlefield which of their attacking creatures go
     * on top of their library, the rest of theirs going on the bottom; {@code topIds} and {@code bottomIds} are the
     * earlier owners' answers, carried on to the last. Returns whether it asked: not once no pending creature is left.
     */
    public boolean beginNextChoice(GameData gameData, String sourceName, List<UUID> pendingIds,
                                   List<UUID> topIds, List<UUID> bottomIds) {
        List<UUID> remainingIds = new ArrayList<>();
        for (UUID creatureId : pendingIds) {
            if (gameQueryService.findPermanentById(gameData, creatureId) != null) {
                remainingIds.add(creatureId);
            }
        }
        if (remainingIds.isEmpty()) {
            return false;
        }

        Permanent first = gameQueryService.findPermanentById(gameData, remainingIds.getFirst());
        UUID ownerId = ownerId(gameData, first);
        List<UUID> ownerCreatureIds = new ArrayList<>();
        List<UUID> laterCreatureIds = new ArrayList<>();
        for (UUID creatureId : remainingIds) {
            Permanent creature = gameQueryService.findPermanentById(gameData, creatureId);
            if (ownerId.equals(ownerId(gameData, creature))) {
                ownerCreatureIds.add(creatureId);
            } else {
                laterCreatureIds.add(creatureId);
            }
        }

        MultiPermanentChoiceContext.PutAttackingCreaturesOnLibrary context =
                new MultiPermanentChoiceContext.PutAttackingCreaturesOnLibrary(ownerCreatureIds, laterCreatureIds,
                        topIds, bottomIds, sourceName);
        playerInputService.beginRuleMultiPermanentChoice(gameData, ownerId, ownerCreatureIds,
                ownerCreatureIds.size(), context,
                sourceName + " — Choose attacking creatures to put on top of their owners' libraries. "
                        + "The rest go on the bottom.");
        return true;
    }

    /** The owner of {@code permanent}: its card's owner, else its default controller, else the resolving controller. */
    public UUID ownerId(GameData gameData, Permanent permanent) {
        UUID ownerId = permanent.getCard().getOwnerId();
        if (ownerId == null) {
            ownerId = gameData.defaultControllerOf(permanent.getId());
        }
        if (ownerId == null) {
            ownerId = gameData.currentlyResolvingControllerId;
        }
        return ownerId;
    }
}
