package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;

import com.github.laxika.magicalvibes.service.trigger.pipeline.TriggeredAbilityStackService;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.service.effect.ReflexiveAbilitySupport;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.ExplosionOfRichesEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;
import com.github.laxika.magicalvibes.service.GameLogService;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Resolves Explosion of Riches and queues one random-target damage trigger per card drawn. */
@Component
@RequiredArgsConstructor
public class ExplosionOfRichesEffectHandler implements NormalEffectHandlerBean {

    /** "Target opponent chosen at random from among your opponents". */
    private static final PlayerPredicateTargetFilter TARGET_OPPONENT = new PlayerPredicateTargetFilter(
            new PlayerRelationPredicate(PlayerRelation.OPPONENT), "Target must be an opponent");

    private final TriggeredAbilityStackService triggeredAbilityStackService;
    private final PlayerInteractionSupport playerInteractionSupport;
    private final GameLogService gameLogService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ExplosionOfRichesEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        ExplosionOfRichesEffect riches = (ExplosionOfRichesEffect) effect;
        UUID controllerId = riches.abilityControllerId() != null
                ? riches.abilityControllerId() : entry.getControllerId();
        int drawnCards = riches.drawnCards();

        if (riches.abilityControllerId() == null) {
            drawnCards += drawAndCount(gameData, controllerId);
        }

        List<UUID> opponents = riches.remainingOpponentIds() == null
                ? SubjectResolutionService.apnapOpponents(gameData, controllerId)
                : new ArrayList<>(riches.remainingOpponentIds());
        opponents.removeIf(id -> !gameData.playerIds.contains(id));
        if (opponents.isEmpty()) {
            queueDamageTriggers(gameData, entry.getCard(), controllerId, drawnCards);
            return;
        }

        promptNext(gameData, entry.getCard(), new ExplosionOfRichesEffect(
                opponents, controllerId, drawnCards, List.of()));
    }

    public void promptNext(GameData gameData, Card sourceCard, ExplosionOfRichesEffect effect) {
        UUID opponentId = effect.remainingOpponentIds().getFirst();
        gameData.pendingMayAbilities.addFirst(new PendingMayAbility(
                sourceCard,
                opponentId,
                List.of(effect),
                GameText.builder()
                        .text("Draw a card? If you do, ")
                        .ref(FaceDownVisibility.ref(gameData, sourceCard))
                        .text(" deals 5 damage to a random opponent.")
                        .build()));
    }

    public void completeChoice(GameData gameData, PendingMayAbility ability,
                               ExplosionOfRichesEffect effect, boolean accepted) {
        List<UUID> remaining = new ArrayList<>(effect.remainingOpponentIds());
        remaining.remove(ability.controllerId());
        remaining.removeIf(id -> !gameData.playerIds.contains(id));
        List<UUID> acceptedOpponents = new ArrayList<>(effect.acceptedOpponentIds());
        if (accepted) {
            acceptedOpponents.add(ability.controllerId());
        }
        if (!remaining.isEmpty()) {
            promptNext(gameData, ability.sourceCard(), new ExplosionOfRichesEffect(
                    remaining, effect.abilityControllerId(), effect.drawnCards(), acceptedOpponents));
            return;
        }

        int drawnCards = effect.drawnCards();
        for (UUID opponentId : acceptedOpponents) {
            drawnCards += drawAndCount(gameData, opponentId);
        }
        queueDamageTriggers(gameData, ability.sourceCard(), effect.abilityControllerId(), drawnCards);
    }

    private int drawAndCount(GameData gameData, UUID playerId) {
        int before = gameData.cardsDrawnThisTurn.getOrDefault(playerId, 0);
        playerInteractionSupport.applyDrawCards(gameData, playerId, 1);
        return gameData.cardsDrawnThisTurn.getOrDefault(playerId, 0) - before;
    }

    /**
     * "Whenever a card is drawn this way": one reflexive ability for each card drawn (CR 603.12), each put on the stack
     * by the door, which picks its "target opponent chosen at random" as it goes there (CR 603.3d).
     */
    private void queueDamageTriggers(GameData gameData, Card sourceCard, UUID controllerId, int count) {
        if (SubjectResolutionService.apnapOpponents(gameData, controllerId).isEmpty()) {
            return;
        }
        StackEntry resolving = ReflexiveAbilitySupport.resolvingEntryOf(gameData, sourceCard, null);
        for (int i = 0; i < count; i++) {
            gameLogService.append(gameData, GameLog.abilityTriggers(sourceCard));
            StackEntry damage = ReflexiveAbilitySupport.recordFor(gameData, resolving, sourceCard, controllerId,
                    List.of(DealDamageEffect.to(Subjects.targetPlayerChosenAtRandom(), 5)),
                    sourceCard.getName() + "'s reflexive ability", null);
            damage.setTargetFilter(TARGET_OPPONENT);
            triggeredAbilityStackService.putMade(gameData, damage);
        }
    }

}
