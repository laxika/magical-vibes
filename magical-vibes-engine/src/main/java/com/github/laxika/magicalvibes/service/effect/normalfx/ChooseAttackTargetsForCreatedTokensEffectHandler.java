package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.service.combat.attack.EnteringAttackTargets;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.action.DelayedPermanentAction;
import com.github.laxika.magicalvibes.model.action.DelayedPermanentActionKind;
import com.github.laxika.magicalvibes.model.effect.AttackTargetRestriction;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseAttackTargetsForCreatedTokensEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.battlefield.DelayedPermanentActions;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Makes the creature tokens a creation put onto the battlefield attacking and lets their controller choose what
 * each one attacks (CR 508.4), after the creation's replacement effects were ordered (CR 616.1). Token-creating
 * handlers call {@link #createdTokensAttack} right after the creation, so the step waits for a paused creation.
 */
@Component
@RequiredArgsConstructor
public class ChooseAttackTargetsForCreatedTokensEffectHandler implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final PlayerInputService playerInputService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ChooseAttackTargetsForCreatedTokensEffect.class;
    }

    /**
     * Splices the attack step after the effect {@code entry} is resolving, so it runs once the creation that
     * began with {@code createdFromIndex} created permanents has finished, or runs it now when the entry isn't
     * resolving its effect list.
     */
    public void createdTokensAttack(GameData gameData, StackEntry entry, UUID controllerId, int createdFromIndex,
                                    boolean sacrificeAtEndStep) {
        createdTokensAttack(gameData, entry, controllerId, createdFromIndex, sacrificeAtEndStep,
                (AttackTargetRestriction.Side) null);
    }

    /**
     * As {@link #createdTokensAttack(GameData, StackEntry, UUID, int, boolean)}, each created token attacking only what
     * {@code side} leaves ("a tapped token that's attacking that player"), or anything when it is {@code null}.
     */
    public void createdTokensAttack(GameData gameData, StackEntry entry, UUID controllerId, int createdFromIndex,
                                    boolean sacrificeAtEndStep, AttackTargetRestriction.Side side) {
        var step = new ChooseAttackTargetsForCreatedTokensEffect(controllerId, createdFromIndex, sacrificeAtEndStep,
                side);
        if (entry.getResolvingEffectIndex() >= 0) {
            entry.insertEffectsToResolve(entry.getResolvingEffectIndex() + 1, List.of(step));
        } else {
            resolve(gameData, entry, step);
        }
    }

    /**
     * Chooses the attack targets of {@code permanentIds}, put onto the battlefield attacking by an effect (CR 508.4): now,
     * or, while another prompt of the resolution is open (the entering card's copy choice), in a step spliced after the
     * effect resolving now, so the choice isn't skipped; among only what {@code side} leaves when the effect specified
     * it. Returns whether a prompt is pending.
     */
    public boolean enteredAttacking(GameData gameData, UUID controllerId, List<UUID> permanentIds,
                                    AttackTargetRestriction.Side side) {
        if (!gameData.interaction.isAwaitingInput()) {
            return chooseAttackTargets(gameData, controllerId, permanentIds, side);
        }
        StackEntry entry = gameData.resolvingEntry != null ? gameData.resolvingEntry
                : gameData.pendingEffectResolutionEntry;
        if (entry != null && entry.getResolvingEffectIndex() >= 0) {
            entry.insertEffectsToResolve(entry.getResolvingEffectIndex() + 1, List.of(
                    ChooseAttackTargetsForCreatedTokensEffect.forEnteredAttacking(controllerId, permanentIds, side)));
        }
        return false;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var step = (ChooseAttackTargetsForCreatedTokensEffect) effect;
        UUID controllerId = step.controllerId();
        if (step.enteredAttackingIds() != null) {
            chooseAttackTargets(gameData, controllerId, step.enteredAttackingIds().stream()
                    .filter(id -> {
                        Permanent permanent = gameQueryService.findPermanentById(gameData, id);
                        return permanent != null && permanent.isAttacking() && permanent.getAttackTarget() == null;
                    })
                    .toList(), step.side());
            return;
        }
        List<UUID> createdIds = entry.getCreatedPermanentIds();
        boolean inCombat = controllerId.equals(gameData.activePlayerId)
                && gameData.currentStep != null && gameData.currentStep.isCombatPhase();
        List<UUID> attackingTokenIds = new ArrayList<>();
        for (int i = Math.min(step.createdFromIndex(), createdIds.size()); i < createdIds.size(); i++) {
            Permanent token = gameQueryService.findPermanentById(gameData, createdIds.get(i));
            if (token == null) {
                continue;
            }
            if (step.sacrificeAtEndStep()) {
                DelayedPermanentActions.schedule(gameData, controllerId, entry.getCard(), entry.getSourcePermanentId(),
                        new DelayedPermanentAction(token.getId(), DelayedPermanentActionKind.SACRIFICE_AT_END_STEP),
                        ActivePlayer.ANY);
            }
            if (inCombat && gameQueryService.isCreature(gameData, token)) {
                token.enterAttacking(true);
                attackingTokenIds.add(token.getId());
            }
        }
        chooseAttackTargets(gameData, controllerId, attackingTokenIds, step.side());
    }

    /**
     * Assigns each creature in {@code tokenIds} put onto the battlefield attacking (a token, or a card an effect returns
     * attacking) its attack target in turn (CR 508.4): one with a single defending player, planeswalker or battle to
     * attack attacks it, one with none isn't attacking (CR 508.4a), and the first one with a choice prompts
     * {@code controllerId} through {@link PermanentChoiceContext.TokenAttackTargetChoice}. With a {@code side} the
     * effect specified, only that player, if they are an opponent, and, when it says so, the planeswalkers they control
     * may be attacked. Returns whether a prompt is pending.
     */
    public boolean chooseAttackTargets(GameData gameData, UUID controllerId, List<UUID> tokenIds,
                                       AttackTargetRestriction.Side side) {
        EnteringAttackTargets targets = EnteringAttackTargets.of(gameData, gameQueryService, controllerId, side);
        for (int i = 0; i < tokenIds.size(); i++) {
            Permanent token = gameQueryService.findPermanentById(gameData, tokenIds.get(i));
            if (token == null) {
                continue;
            }
            if (targets.size() == 0) {
                token.enterAttacking(false);
                continue;
            }
            if (targets.size() == 1) {
                token.setAttackTarget(targets.only());
                continue;
            }
            gameData.interaction.setPermanentChoiceContext(new PermanentChoiceContext.TokenAttackTargetChoice(
                    controllerId, tokenIds.subList(i, tokenIds.size()), side));
            playerInputService.beginRuleAnyTargetChoice(gameData, controllerId, targets.permanentIds(), targets.playerIds(),
                    gameData.interaction.permanentChoiceContext(),
                    GameText.builder().text("Choose the player, planeswalker, or battle for ")
                            .ref(FaceDownVisibility.ref(gameData, token)).text(" to attack.").build());
            return true;
        }
        return false;
    }
}
