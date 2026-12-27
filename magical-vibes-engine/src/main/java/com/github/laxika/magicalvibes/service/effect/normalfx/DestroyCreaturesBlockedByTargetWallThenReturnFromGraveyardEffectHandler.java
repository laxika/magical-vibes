package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.rules.BlockHistory;
import com.github.laxika.magicalvibes.service.effect.AsksDeathReplacementsFirst;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyCreaturesBlockedByTargetWallThenReturnFromGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.RepeatEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class DestroyCreaturesBlockedByTargetWallThenReturnFromGraveyardEffectHandler
        implements NormalEffectHandlerBean, AsksDeathReplacementsFirst {

    private final DestructionSupport destructionSupport;
    private final GameQueryService gameQueryService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return DestroyCreaturesBlockedByTargetWallThenReturnFromGraveyardEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        Permanent targetWall = gameQueryService.findPermanentById(gameData, entry.getTargetId());
        if (targetWall == null) {
            return;
        }

        Map<UUID, UUID> historicalControllerByCreatureId = new HashMap<>();
        List<Permanent> toDestroy = new ArrayList<>();
        for (UUID creatureId : BlockHistory.attackersBlockedBy(gameData.turnHistory(), targetWall.getId())) {
            Permanent creature = gameQueryService.findPermanentById(gameData, creatureId);
            if (creature == null || !gameQueryService.isCreature(gameData, creature)) {
                continue;
            }

            UUID historicalControllerId = BlockHistory.combatOpponentController(
                    gameData.turnHistory(), targetWall.getId(), creatureId);
            if (historicalControllerId == null) {
                historicalControllerId = gameQueryService.findPermanentController(gameData, creatureId);
            }
            if (historicalControllerId == null) {
                continue;
            }
            toDestroy.add(creature);
            historicalControllerByCreatureId.put(creatureId, historicalControllerId);
        }

        // A creature whose death was replaced by exile (e.g. Leyline of the Void) did not die, so it
        // does not count for the return. Tokens never reach exile and still count.
        List<Permanent> destroyed = destructionSupport.destroyBatchCollecting(
                gameData, toDestroy, entry.getCard().getName(), true).stream()
                .filter(creature -> creature.getCard().isToken()
                        || gameData.findExiledCard(creature.getCard().getId()) == null)
                .toList();
        if (destroyed.isEmpty()) {
            return;
        }

        returnOneForEach(gameData, entry, destroyed.stream()
                .map(deadCreature -> historicalControllerByCreatureId.get(deadCreature.getId()))
                .filter(Objects::nonNull).toList());
    }

    /**
     * "For each creature that died this way, put a creature card from the graveyard of the player who controlled that
     * creature ... onto the battlefield under its owner's control": this controller chooses as many creature cards in
     * each of those players' graveyards as creatures died of theirs, then all of them enter together.
     */
    private static void returnOneForEach(GameData gameData, StackEntry entry, List<UUID> controllersOfTheDead) {
        List<CardEffect> steps = new ArrayList<>();
        for (UUID playerId : gameData.orderedPlayerIds) {
            int died = Collections.frequency(controllersOfTheDead, playerId);
            if (died > 0) {
                steps.add(ChooseCardEffect.exactly(Subjects.cardsInGraveyards(Subjects.player(playerId),
                                new CardTypePredicate(CardType.CREATURE)), died,
                        (died == 1 ? "a creature card" : died + " creature cards") + " in "
                                + gameData.playerIdToName.get(playerId) + "'s graveyard"));
            }
        }
        if (steps.isEmpty()) {
            return;
        }
        steps.add(new RepeatEffect(new RepeatEffect.AddingUpEnds(StepKind.CHOOSE), null));
        steps.add(new PutCardsOntoBattlefieldEffect(Subjects.cardsThisWay(StepKind.CHOOSE)));
        entry.beginAddingUp(StepKind.CHOOSE);
        entry.insertEffectsToResolve(entry.getResolvingEffectIndex() + 1, steps);
    }
}
