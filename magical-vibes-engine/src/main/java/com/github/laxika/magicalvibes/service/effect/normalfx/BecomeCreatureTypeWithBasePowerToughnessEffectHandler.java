package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.effect.GrantEffectEffect;
import com.github.laxika.magicalvibes.model.effect.GrantSubtypeEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.ProtectionFromPlayersEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import java.util.UUID;
import java.util.stream.Collectors;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.BecomeCreatureTypeWithBasePowerToughnessEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import com.github.laxika.magicalvibes.model.effect.SetBasePowerToughnessEffect;

@Component
@RequiredArgsConstructor
public class BecomeCreatureTypeWithBasePowerToughnessEffectHandler implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return BecomeCreatureTypeWithBasePowerToughnessEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var e = (BecomeCreatureTypeWithBasePowerToughnessEffect) effect;

        Permanent source = gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId());
        if (source == null) {
            return;
        }

        // Intervening "if": e.g. "If this creature is a Spirit, ...". Granted subtypes count.
        if (e.requiredSubtype() != null
                && !gameQueryService.hasEffectiveSubtype(gameData, source, e.requiredSubtype())) {
            return;
        }

        if (e.power() != null || e.toughness() != null) {
            gameData.addEffectOnPermanent(entry, new SetBasePowerToughnessEffect(
                    e.power(), e.toughness(), Subjects.target(), Duration.PERMANENT), source.getId(), Duration.PERMANENT);
        }

        // The first type replaces every creature type the source had (CR 205.1a), the rest are added to it.
        boolean overriding = true;
        for (CardSubtype subtype : e.creatureTypes()) {
            gameData.addEffectOnPermanent(entry, new GrantSubtypeEffect(subtype, Subjects.target(), overriding),
                    source.getId(), Duration.PERMANENT);
            overriding = false;
        }

        if (e.grantsProtectionFromOpponents()) {
            java.util.Set<UUID> opponentIds = new java.util.HashSet<>();
            for (var playerId : gameData.playerIds) {
                if (!playerId.equals(entry.getControllerId())) {
                    opponentIds.add(playerId);
                }
            }
            gameData.addEffectOnPermanent(entry, new GrantEffectEffect(new ProtectionFromPlayersEffect(opponentIds, true), Subjects.target()),
                    source.getId(), Duration.PERMANENT);
        }

        String stats = e.power() != null && e.toughness() != null
                ? " with base power and toughness " + e.power() + "/" + e.toughness()
                : "";
        gameLogService.append(gameData, GameLog.builder().card(source.getCard())
                .text(" becomes a " + e.creatureTypes().stream().map(CardSubtype::getDisplayName)
                        .collect(Collectors.joining(" ")) + stats + ".").build());
    }
}
