package com.github.laxika.magicalvibes.networking.message;

import com.github.laxika.magicalvibes.networking.model.MessageType;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public record ValidTargetsResponse(
        MessageType type,
        List<UUID> validPermanentIds,
        List<UUID> validPlayerIds,
        List<UUID> validGraveyardCardIds,
        List<UUID> validExiledCardIds,
        List<UUID> validHandCardIds,
        int minTargets,
        int maxTargets,
        String prompt
) {
    public ValidTargetsResponse(List<UUID> validPermanentIds, List<UUID> validPlayerIds, int minTargets, int maxTargets, String prompt) {
        this(MessageType.VALID_TARGETS_RESPONSE, validPermanentIds, validPlayerIds,
                List.of(), List.of(), List.of(), minTargets, maxTargets, prompt);
    }

    public ValidTargetsResponse(List<UUID> validPermanentIds, List<UUID> validPlayerIds, List<UUID> validGraveyardCardIds, int minTargets, int maxTargets, String prompt) {
        this(MessageType.VALID_TARGETS_RESPONSE, validPermanentIds, validPlayerIds,
                validGraveyardCardIds, List.of(), List.of(), minTargets, maxTargets, prompt);
    }

    public ValidTargetsResponse(List<UUID> validPermanentIds, List<UUID> validPlayerIds,
                                List<UUID> validGraveyardCardIds, List<UUID> validExiledCardIds,
                                int minTargets, int maxTargets, String prompt) {
        this(MessageType.VALID_TARGETS_RESPONSE, validPermanentIds, validPlayerIds,
                validGraveyardCardIds, validExiledCardIds, List.of(), minTargets, maxTargets, prompt);
    }

    public ValidTargetsResponse(List<UUID> validPermanentIds, List<UUID> validPlayerIds,
                                List<UUID> validGraveyardCardIds, List<UUID> validExiledCardIds,
                                List<UUID> validHandCardIds, int minTargets, int maxTargets, String prompt) {
        this(MessageType.VALID_TARGETS_RESPONSE, validPermanentIds, validPlayerIds,
                validGraveyardCardIds, validExiledCardIds, validHandCardIds,
                minTargets, maxTargets, prompt);
    }

    /** Every legal target, whatever kind of object it is. */
    public List<UUID> allTargetIds() {
        return Stream.of(validPermanentIds, validPlayerIds, validGraveyardCardIds, validExiledCardIds, validHandCardIds)
                .flatMap(List::stream).collect(Collectors.toCollection(ArrayList::new));
    }
}
