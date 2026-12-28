package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.ManaPaidFor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.VirtualManaPool;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.PayManaPerTappedCreatureToUntapEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.cast.ManaSpendRules;
import com.github.laxika.magicalvibes.service.cast.PotentialManaService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

/**
 * Resolves {@link PayManaPerTappedCreatureToUntapEffect} (Magnetic Mountain's each-upkeep trigger).
 * "That player" — the player whose upkeep it is — is the stack entry's target. Gathers that player's
 * tapped creatures matching the filter and, if they can afford at least one, prompts a multi-permanent
 * choice capped by how many they can pay for. Paying and untapping happen when the choice is answered
 * (see {@code TurnStepMultiChoiceContinuation}).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PayManaPerTappedCreatureToUntapEffectHandler implements NormalEffectHandlerBean {

    private final PredicateEvaluationService predicateEvaluationService;
    private final GameLogService gameLogService;
    private final PlayerInputService playerInputService;
    private final PotentialManaService potentialManaService;
    private final GameQueryService gameQueryService;
    @Autowired
    @Lazy
    private ManaSpendRules manaSpendRules;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return PayManaPerTappedCreatureToUntapEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var e = (PayManaPerTappedCreatureToUntapEffect) effect;
        UUID actingPlayerId = entry.getTargetId();
        if (actingPlayerId == null) {
            return;
        }

        List<Permanent> battlefield = gameData.playerBattlefields.get(actingPlayerId);
        List<UUID> tappedMatchingIds = new ArrayList<>();
        if (battlefield != null) {
            for (Permanent perm : battlefield) {
                if (perm.isTapped()
                        && predicateEvaluationService.matchesPermanentPredicate(gameData, perm, e.creatureFilter())
                        && !gameQueryService.cantBeChosen(gameData, perm)) {
                    tappedMatchingIds.add(perm.getId());
                }
            }
        }

        if (tappedMatchingIds.isEmpty()) {
            return;
        }

        ManaPool pool = potentialManaService.buildManaWindowPool(gameData, actingPlayerId);
        int affordable = affordableCount(gameData, actingPlayerId, pool, new ManaCost(e.manaCost()),
                tappedMatchingIds.size());
        int maxCount = Math.min(tappedMatchingIds.size(), affordable);

        if (maxCount <= 0) {
            gameLogService.append(gameData, GameLog.builder().card(entry.getCard()).text(" triggers, but " + gameData.playerIdToName.get(actingPlayerId) + " can't pay to untap any creatures.").build());
            return;
        }

        playerInputService.beginMultiPermanentChoice(gameData, actingPlayerId, tappedMatchingIds, maxCount,
                new MultiPermanentChoiceContext.PayManaPerCreatureUntap(actingPlayerId, e.manaCost(),
                        entry.getControllerId()),
                "Choose any number of tapped creatures to untap (pay " + e.manaCost() + " each).");
    }

    private int affordableCount(GameData gameData, UUID playerId, ManaPool pool, ManaCost perCreatureCost,
                                int candidateCount) {
        if (pool == null) {
            return 0;
        }

        ManaPool remaining = pool instanceof VirtualManaPool virtual ? new VirtualManaPool(virtual) : new ManaPool(pool);
        com.github.laxika.magicalvibes.model.ManaSpendContext context = ManaSpendRules.contextFor(manaSpendRules,
                gameData, playerId, pool, new ManaPaidFor.ResolutionCost());
        int affordable = 0;
        while (affordable < candidateCount && perCreatureCost.canPayResolutionCost(remaining, context)) {
            perCreatureCost.payResolutionCost(remaining, context, 0);
            affordable++;
        }
        return affordable;
    }
}
