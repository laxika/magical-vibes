package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileGraveyardCardWithConditionalBonusEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.PlayersLoseLifeEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.exile.ExileService;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import lombok.extern.slf4j.Slf4j;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class ExileGraveyardCardWithConditionalBonusEffectHandler implements NormalEffectHandlerBean {

    private final PermanentRemovalService permanentRemovalService;
    private final GameQueryService gameQueryService;
    private final SimultaneousCounterSupport simultaneousCounterSupport;
    private final GameLogService gameLogService;
    private final ExileService exileService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ExileGraveyardCardWithConditionalBonusEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var e = (ExileGraveyardCardWithConditionalBonusEffect) effect;

        UUID targetCardId = entry.getTargetId();
        if (targetCardId == null && entry.getTargetCardIds() != null && !entry.getTargetCardIds().isEmpty()) {
            targetCardId = entry.getTargetCardIds().getFirst();
        }
        Card targetCard = gameQueryService.findCardInGraveyardById(gameData, targetCardId);
        if (targetCard == null) {
            gameLogService.append(gameData, GameLog.text(entry.getDescription() + " fizzles (target no longer in a graveyard)."));
            return;
        }

        UUID graveyardOwnerId = gameQueryService.findGraveyardOwnerById(gameData, targetCard.getId());
        permanentRemovalService.removeCardFromGraveyardByIdForExile(gameData, targetCard.getId());

        if (graveyardOwnerId != null) {
            UUID sourcePermanentId = e.trackWithSource() ? entry.getSourcePermanentId() : null;
            if (sourcePermanentId == null) {
                exileService.exileCard(gameData, graveyardOwnerId, targetCard);
            } else {
                exileService.exileCard(gameData, graveyardOwnerId, targetCard, sourcePermanentId);
            }
        }

        UUID controllerId = entry.getControllerId();
        String playerName = gameData.playerIdToName.get(controllerId);
        gameLogService.append(gameData, GameLog.textCardText(playerName + " exiles ", targetCard, " from a graveyard."));

        boolean isCreatureCard = gameQueryService.cardHasType(targetCard, CardType.CREATURE, gameData);
        if (isCreatureCard) {
            // Creature card exiled: put +1/+1 counters on the source, then gain life
            UUID sourcePermanentId = entry.getSourcePermanentId();
            if (e.creatureCountersOnSource() > 0 && sourcePermanentId != null) {
                Permanent source = gameQueryService.findPermanentById(gameData, sourcePermanentId);
                if (source != null) {
                    simultaneousCounterSupport.putOn(gameData, entry, source,
                            CounterType.PLUS_ONE_PLUS_ONE, e.creatureCountersOnSource());
                }
            }
        } else if (e.noncreaturePowerBoost() != 0 || e.noncreatureToughnessBoost() != 0) {
            // Noncreature card exiled: boost source permanent
            UUID sourcePermanentId = entry.getSourcePermanentId();
            if (sourcePermanentId != null) {
                Permanent source = gameQueryService.findPermanentById(gameData, sourcePermanentId);
                if (source != null) {
                    gameData.addPowerToughnessBoost(entry, source.getId(), e.noncreaturePowerBoost(), e.noncreatureToughnessBoost());

                    
                    gameLogService.append(gameData, GameLog.builder().card(source.getCard()).text(" gets +" + e.noncreaturePowerBoost() + "/+" + e.noncreatureToughnessBoost() + " until end of turn.").build());
                    log.info("Game {} - {} gets +{}/+{}", gameData.id, source.getCard().getName(),
                            e.noncreaturePowerBoost(), e.noncreatureToughnessBoost());
                }
            }
        }

        if (isCreatureCard && e.creatureCardsToDraw() > 0) {
            insertDrawEffect(entry, effect, e.creatureCardsToDraw());
        } else if (!isCreatureCard && e.noncreatureCardsToDraw() > 0) {
            insertDrawEffect(entry, effect, e.noncreatureCardsToDraw());
        }
        // CR 608.2c: the graveyard owner's loss follows the exile, the counters and the gain. As a step of its own
        // (before the draw), a Lich's Duel Mastery sacrifice replacing it asks its CR 616.1 questions without
        // exiling again.
        if (isCreatureCard && e.creatureLifeLossToGraveyardOwner() > 0 && graveyardOwnerId != null) {
            entry.insertEffectsToResolve(entry.getResolvingEffectIndex() + 1, List.of(
                    new PlayersLoseLifeEffect(Map.of(graveyardOwnerId, e.creatureLifeLossToGraveyardOwner()))));
        }
        // The gain follows the counters, whose replacements the source's controller may order first (CR 616.1).
        if (isCreatureCard && e.creatureLifeGain() > 0) {
            entry.insertEffectsToResolve(entry.getResolvingEffectIndex() + 1,
                    List.of(new GainLifeEffect(e.creatureLifeGain())));
        }
    }

    private void insertDrawEffect(StackEntry entry, CardEffect currentEffect, int amount) {
        List<CardEffect> effects = entry.getEffectsToResolve();
        for (int i = 0; i < effects.size(); i++) {
            if (effects.get(i) == currentEffect) {
                entry.insertEffectsToResolve(i + 1, List.of(new DrawCardEffect(amount)));
                return;
            }
        }
        throw new IllegalStateException("Could not locate graveyard conditional bonus effect on stack entry");
    }
}
