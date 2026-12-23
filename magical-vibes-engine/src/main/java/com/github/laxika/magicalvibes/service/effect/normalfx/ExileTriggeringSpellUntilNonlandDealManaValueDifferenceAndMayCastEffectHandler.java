package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.amount.TargetSpellManaValue;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTriggeringSpellUntilNonlandDealManaValueDifferenceAndMayCastEffect;
import com.github.laxika.magicalvibes.model.effect.MayPlayExiledCardWithoutPayingManaCostEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.GameOutcomeService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.exile.ExileService;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/** Resolves Lady Loki's spell-exile, chaos-dig, damage, and free-cast trigger. */
@Slf4j
@Component
@RequiredArgsConstructor
public class ExileTriggeringSpellUntilNonlandDealManaValueDifferenceAndMayCastEffectHandler
        implements NormalEffectHandlerBean {

    private final AmountEvaluationService amountEvaluationService;
    private final ExileService exileService;
    private final DamageSupport damageSupport;
    private final GameLogService gameLogService;
    private final GameOutcomeService gameOutcomeService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ExileTriggeringSpellUntilNonlandDealManaValueDifferenceAndMayCastEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        UUID triggeringCardId = entry.getTriggeringCardId();
        if (triggeringCardId == null) {
            return;
        }

        StackEntry triggeringSpell = gameData.stack.stream()
                .filter(candidate -> candidate != entry)
                .filter(candidate -> candidate.isIdentifiedBy(triggeringCardId))
                .findFirst()
                .orElse(null);
        // A countered spell can't be exiled, but the rest of the ability still happens: it uses the
        // spell's last known mana value, which the trigger recorded as its event value.
        UUID castingPlayerId = entry.getControllerId();
        if (triggeringSpell != null) {
            Card spellCard = triggeringSpell.getPhysicalCard();
            UUID spellOwnerId = triggeringSpell.getOwnerId();
            castingPlayerId = triggeringSpell.getControllerId();
            gameData.stack.remove(triggeringSpell);
            if (triggeringSpell.isCopy()) {
                gameLogService.append(gameData, GameLog.cardThen(spellCard, " (a copy) ceases to exist."));
            } else if (!SpellDeparture.replaceExile(gameData, gameLogService, triggeringSpell)) {
                exileService.exileCard(gameData, spellOwnerId, spellCard);
                gameLogService.append(gameData,
                        GameLog.cardThen(spellCard, " is exiled by " + entry.getCard().getName() + "."));
            }
        }

        List<Card> deck = gameData.playerDecks.get(castingPlayerId);
        if (deck == null || deck.isEmpty()) {
            return;
        }

        Card hit = null;
        while (!deck.isEmpty()) {
            Card topCard = deck.removeFirst();
            UUID exilingPlayerId = castingPlayerId;
            gameData.rulesEvents.separately(() -> exileService.exileCard(gameData, exilingPlayerId, topCard));
            if (!topCard.hasType(CardType.LAND)) {
                hit = topCard;
                break;
            }
        }

        if (hit == null) {
            return;
        }

        // The exiled spell's mana value as it last existed on the stack (CR 608.2h).
        int spellManaValue = amountEvaluationService.evaluate(gameData, new TargetSpellManaValue(),
                AmountContext.forStackEntry(entry, null));
        int damageAmount = Math.abs(spellManaValue - gameData.manaValueOf(hit));
        if (damageAmount > 0) {
            int damage = damageAmount;
            for (UUID playerId : gameData.orderedPlayerIds) {
                if (!playerId.equals(entry.getControllerId())) {
                    damageSupport.dealDamageToPlayer(gameData, entry, playerId, damage);
                }
            }
            gameOutcomeService.checkWinCondition(gameData);
        }

        gameData.pendingMayAbilities.addFirst(new PendingMayAbility(
                entry.getCard(),
                entry.getControllerId(),
                List.of(new MayPlayExiledCardWithoutPayingManaCostEffect()),
                GameText.builder()
                        .text("Cast ")
                        .ref(FaceDownVisibility.ref(gameData, hit))
                        .text(" without paying its mana cost?")
                        .build(),
                hit.getId()
        ));
        log.info("Game {} - {} may cast {} without paying its mana cost",
                gameData.id, gameData.playerIdToName.get(entry.getControllerId()), hit.getName());
    }
}
