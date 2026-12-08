package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.VirtualManaPool;
import com.github.laxika.magicalvibes.model.WintersChillState;
import com.github.laxika.magicalvibes.model.action.DelayedPermanentAction;
import com.github.laxika.magicalvibes.model.action.DelayedPermanentActionKind;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.WintersChillEffect;
import com.github.laxika.magicalvibes.model.text.ChoiceOption;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.DelayedPermanentActions;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.cast.PotentialManaService;
import com.github.laxika.magicalvibes.service.effect.cost.ResolutionCostPaymentService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Resolves {@link WintersChillEffect}: for each targeted attacking creature, its controller may
 * pay {1} or {2}. Pay nothing → schedule end-of-combat destruction. Pay only {1} → prevent all
 * combat damage to and by that creature. Pay {2} → no further effect.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class WintersChillEffectHandler implements NormalEffectHandlerBean {

    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final PotentialManaService potentialManaService;
    private final ResolutionCostPaymentService costPayment;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return WintersChillEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        WintersChillState state = gameData.wintersChill;
        String sourceName = entry.getCard().getName();

        if (!state.active) {
            state.reset();
            state.active = true;
            List<UUID> targets = entry.getTargetIds();
            if (targets != null) {
                state.remainingTargetIds.addAll(targets);
            } else if (entry.getTargetId() != null) {
                state.remainingTargetIds.add(entry.getTargetId());
            }
            advance(gameData, entry, sourceName);
            return;
        }

        if (state.chosenMode != null) {
            String mode = state.chosenMode;
            state.chosenMode = null;
            applyMode(gameData, entry, sourceName, state.currentTargetId, mode);
            advance(gameData, entry, sourceName);
            return;
        }

        advance(gameData, entry, sourceName);
    }

    private void advance(GameData gameData, StackEntry entry, String sourceName) {
        WintersChillState state = gameData.wintersChill;
        while (true) {
            if (state.remainingTargetIds.isEmpty()) {
                gameData.rerunCurrentEffectAfterInteraction = false;
                state.reset();
                return;
            }

            UUID targetId = state.remainingTargetIds.pollFirst();
            Permanent target = gameQueryService.findPermanentById(gameData, targetId);
            if (target == null || !gameQueryService.isCreature(gameData, target)) {
                continue;
            }

            UUID controllerId = gameData.findControllerOf(target);
            state.currentTargetId = targetId;

            List<String> options = availableOptions(gameData, controllerId);
            if (options.size() == 1) {
                // Only "Pay nothing" — auto-apply destroy-at-end-of-combat.
                applyMode(gameData, entry, sourceName, targetId,
                        ChoiceContext.WintersChillPaymentChoice.PAY_NOTHING);
                continue;
            }

            gameData.rerunCurrentEffectAfterInteraction = true;
            GameText prompt = GameText.builder().text(sourceName + " — for ")
                    .ref(FaceDownVisibility.ref(gameData, target)).text(", may pay {1} or {2}.").build();
            interactionHandlerRegistry.begin(gameData, new PendingInteraction.ColorChoice(
                    controllerId, null, null,
                    new ChoiceContext.WintersChillPaymentChoice(controllerId, targetId, sourceName),
                    ChoiceOption.plain(options), prompt));
            return;
        }
    }

    private void applyMode(GameData gameData, StackEntry entry, String sourceName, UUID targetId, String mode) {
        Permanent target = gameQueryService.findPermanentById(gameData, targetId);
        if (target == null) {
            return;
        }
        UUID controllerId = gameData.findControllerOf(target);

        if (ChoiceContext.WintersChillPaymentChoice.PAY_TWO.equals(mode)) {
            if (!pay(gameData, entry, controllerId, "{2}")) {
                // Can't pay — treat as pay nothing.
                scheduleDestroy(gameData, entry, target);
                return;
            }
            gameLogService.append(gameData, GameLog.textCardText(
                    "Pays {2} for ", target.getCard(), " (" + sourceName + ")."));
            return;
        }

        if (ChoiceContext.WintersChillPaymentChoice.PAY_ONE.equals(mode)) {
            if (!pay(gameData, entry, controllerId, "{1}")) {
                scheduleDestroy(gameData, entry, target);
                return;
            }
            PreventionSupport.preventCombatDamageDealtTo(gameData, entry.getCard().getName(),
                    entry.getSourcePermanentId(), entry.getControllerId(), targetId, Duration.UNTIL_END_OF_COMBAT);
            PreventionSupport.preventCombatDamageDealtBy(gameData, entry.getCard().getName(),
                    entry.getSourcePermanentId(), entry.getControllerId(), targetId, Duration.UNTIL_END_OF_COMBAT);
            gameLogService.append(gameData, GameLog.textCardText(
                    "Pays {1} for ", target.getCard(),
                    " — all combat damage to and by it this combat is prevented (" + sourceName + ")."));
            return;
        }

        // Pay nothing
        scheduleDestroy(gameData, entry, target);
    }

    private void scheduleDestroy(GameData gameData, StackEntry entry, Permanent target) {
        DelayedPermanentActions.schedule(gameData, entry,
                new DelayedPermanentAction(target.getId(), DelayedPermanentActionKind.DESTROY_AT_END_OF_COMBAT),
                ActivePlayer.ANY);
        gameLogService.append(gameData,
                GameLog.cardThen(target.getCard(), " will be destroyed at end of combat."));
    }

    private List<String> availableOptions(GameData gameData, UUID playerId) {
        List<String> options = new ArrayList<>();
        ManaPool pool = gameData.playerManaPools.get(playerId);
        // Mana abilities may be activated while the choice is open, so untapped mana sources count.
        VirtualManaPool virtualPool = potentialManaService.buildVirtualManaPool(gameData, playerId);
        if (new ManaCost("{2}").canPay(virtualPool) || (pool != null && new ManaCost("{2}").canPayResolutionCost(pool))) {
            options.add(ChoiceContext.WintersChillPaymentChoice.PAY_TWO);
        }
        if (new ManaCost("{1}").canPay(virtualPool) || (pool != null && new ManaCost("{1}").canPayResolutionCost(pool))) {
            options.add(ChoiceContext.WintersChillPaymentChoice.PAY_ONE);
        }
        options.add(ChoiceContext.WintersChillPaymentChoice.PAY_NOTHING);
        return options;
    }

    /** Pays from the creature's controller's pool, a tax paid to the spell's controller (Tax Taker). */
    private boolean pay(GameData gameData, StackEntry entry, UUID playerId, String costString) {
        return costPayment.payManaFromPool(gameData, playerId, new ManaCost(costString), entry.getControllerId());
    }
}
