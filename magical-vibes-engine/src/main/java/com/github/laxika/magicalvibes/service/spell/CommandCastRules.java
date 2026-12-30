package com.github.laxika.magicalvibes.service.spell;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CastSource;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.HandAlternativeCost;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/**
 * A cast of a commander from the command zone: its owner's own (CR 903.8), or one an effect lets them make while it
 * resolves, which {@link ResolutionCastRules} judges as such a cast from any zone. The card stays in the command zone
 * until the cast is complete.
 */
@Component
@RequiredArgsConstructor
class CommandCastRules implements CastSourceRules<CastSource.Command, SourceCastUse> {

    private final GameQueryService gameQueryService;
    private final ResolutionCastRules resolutionCastRules;

    @Override
    public boolean needsPermission(CastSource.Command source) {
        return source.resolution() != null;
    }

    @Override
    public Card card(GameData gameData, UUID casterId, CastSource.Command source) {
        return ResolutionCastRules.cardIn(gameData.playerCommandZones, casterId, source.cardId());
    }

    @Override
    public List<Card> takeOut(GameData gameData, UUID casterId, CastSource.Command source) {
        return null;
    }

    @Override
    public SourceCastUse check(SourceCastCheck cast, CastSource.Command source) {
        if (source.resolution() != null) {
            return resolutionCastRules.check(cast, source, card(cast.gameData(), cast.playerId(), source),
                    cast.playerId());
        }
        cast.castLegality().run();
        if (cast.face().hasType(CardType.LAND) || !gameQueryService.canCastSpellFromZone(cast.gameData(), cast.face(),
                Zone.COMMAND, cast.playerId())) {
            throw new IllegalStateException("Commander cannot be cast now");
        }
        return SourceCastUse.NO_PERMISSION;
    }

    @Override
    public List<HandAlternativeCost> alternativeCosts(GameData gameData, UUID casterId, CastSource.Command source,
                                                      Card card, int xValue) {
        return source.resolution() != null
                ? resolutionCastRules.alternativeCosts(gameData, casterId, source, card, xValue)
                : gameQueryService.castGrants().handAlternativeCosts(gameData, casterId, card, xValue, Zone.COMMAND);
    }

    @Override
    public void stamp(GameData gameData, UUID casterId, StackEntry spell, Card card, CastSource.Command source,
                      SourceCastUse use) {
        if (source.resolution() != null) {
            resolutionCastRules.stamp(gameData, casterId, spell, card, source, use);
        }
    }
}
