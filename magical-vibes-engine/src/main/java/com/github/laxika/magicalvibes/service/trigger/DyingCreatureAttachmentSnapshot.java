package com.github.laxika.magicalvibes.service.trigger;

import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.rules.DepartedAttachments;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The Auras and Equipment attached to a permanent as it died, for death abilities that look back at them
 * (CR 603.10a), with the player who controlled each Aura then.
 */
public record DyingCreatureAttachmentSnapshot(List<UUID> auraCardIds, List<UUID> equipmentPermanentIds,
                                              Map<UUID, UUID> auraControllerIds) {

    public DyingCreatureAttachmentSnapshot {
        auraControllerIds = auraControllerIds == null ? Map.of() : Map.copyOf(auraControllerIds);
    }

    /** These attachments, for a departure event. */
    public DepartedAttachments toDepartedAttachments() {
        return new DepartedAttachments(auraCardIds, equipmentPermanentIds, auraControllerIds);
    }

    public static DyingCreatureAttachmentSnapshot capture(GameData gameData, GameQueryService gameQueryService,
                                                          UUID dyingPermanentId) {
        List<UUID> auraCardIds = new ArrayList<>();
        List<UUID> equipmentPermanentIds = new ArrayList<>();
        Map<UUID, UUID> auraControllerIds = new HashMap<>();

        gameData.forEachPermanent((playerId, permanent) -> addIfAttached(
                gameData, gameQueryService, permanent, playerId, dyingPermanentId, auraCardIds, equipmentPermanentIds, auraControllerIds));

        gameData.leavingTogether.values().forEach(leaving -> addIfAttached(
                gameData, gameQueryService, leaving.permanent(), leaving.controllerId(), dyingPermanentId, auraCardIds, equipmentPermanentIds, auraControllerIds));

        return new DyingCreatureAttachmentSnapshot(List.copyOf(auraCardIds),
                List.copyOf(equipmentPermanentIds), auraControllerIds);
    }

    private static void addIfAttached(GameData gameData, GameQueryService gameQueryService, Permanent permanent,
                                      UUID controllerId, UUID dyingPermanentId,
                                      List<UUID> auraCardIds, List<UUID> equipmentPermanentIds,
                                      Map<UUID, UUID> auraControllerIds) {
        if (!dyingPermanentId.equals(permanent.getAttachedTo())) {
            return;
        }
        if (permanent.getCard().isAura()) {
            if (auraCardIds.contains(permanent.getCard().getId())) {
                return;
            }
            auraCardIds.add(permanent.getCard().getId());
            if (controllerId != null) {
                auraControllerIds.put(permanent.getCard().getId(), controllerId);
            }
        } else if (gameQueryService.hasEffectiveSubtype(gameData, permanent, CardSubtype.EQUIPMENT)) {
            if (!equipmentPermanentIds.contains(permanent.getId())) {
                equipmentPermanentIds.add(permanent.getId());
            }
        }
    }
}
