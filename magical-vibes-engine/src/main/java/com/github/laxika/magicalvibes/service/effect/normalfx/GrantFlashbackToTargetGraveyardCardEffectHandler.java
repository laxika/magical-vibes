package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.GrantFlashbackToTargetGraveyardCardEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.UUID;
import com.github.laxika.magicalvibes.model.effect.GrantedCardAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;

@Slf4j
@Component
@RequiredArgsConstructor
public class GrantFlashbackToTargetGraveyardCardEffectHandler implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return GrantFlashbackToTargetGraveyardCardEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var e = (GrantFlashbackToTargetGraveyardCardEffect) effect;
        UUID targetCardId;
        if (entry.getTargetCardIds().isEmpty()) {
            if (entry.getTargetZone() == Zone.GRAVEYARD && entry.getTargetId() != null) {
                targetCardId = entry.getTargetId();
            } else {
                gameLogService.append(gameData, GameLog.text(entry.getDescription() + " — no target selected."));
                return;
            }
        } else {
            targetCardId = entry.getTargetCardIds().getFirst();
        }

        Card targetCard = gameQueryService.findCardInGraveyardById(gameData, targetCardId);
        if (targetCard == null
                || !entry.getControllerId().equals(gameQueryService.findGraveyardOwnerById(gameData, targetCardId))) {
            gameLogService.append(gameData, GameLog.text(entry.getDescription() + " fizzles (target no longer in graveyard)."));
            return;
        }

        // Verify target still matches the required card types
        boolean matchesType = false;
        for (CardType type : e.cardTypes()) {
            if (targetCard.hasType(type)) {
                matchesType = true;
                break;
            }
        }
        if (!matchesType) {
            gameLogService.append(gameData, GameLog.text(entry.getDescription() + " fizzles (target is not a valid card type)."));
            return;
        }

        GrantedCardAbilityEffect.Ability ability = e.ability();
        if (ability == GrantedCardAbilityEffect.Ability.EMBALM
                && (gameData.baseManaCostOf(targetCard) == null || gameData.baseManaCostOf(targetCard).isBlank())) {
            gameLogService.append(gameData, GameLog.text(entry.getDescription() + " fizzles (target has no mana cost)."));
            return;
        }
        boolean flashback = ability == GrantedCardAbilityEffect.Ability.FLASHBACK;
        gameData.addCardEffect(entry, new GrantedCardAbilityEffect(ability,
                e.flashbackCost(), e.withoutPayingManaCost(),
                flashback && gameQueryService.graveyardCardsHaveLostAllAbilities(gameData)),
                targetCard.getId(), Zone.GRAVEYARD, Duration.UNTIL_END_OF_TURN);

        
        gameLogService.append(gameData, GameLog.cardTextCard(entry.getCard(), " grants " + e.abilityName() + " to ", targetCard, " until end of turn."));
        log.info("Game {} - {} grants flashback to {} until end of turn", gameData.id, entry.getCard().getName(), targetCard.getName());
    }
}
