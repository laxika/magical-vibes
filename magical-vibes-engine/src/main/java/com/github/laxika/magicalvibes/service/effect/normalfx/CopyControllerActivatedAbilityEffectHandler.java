package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CopyAbilityRetargetEffect;
import com.github.laxika.magicalvibes.model.effect.CopyControllerActivatedAbilityEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.trigger.pipeline.TargetTriggers;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Resolves {@link CopyControllerActivatedAbilityEffect}: a copy of the snapshotted activated or triggered ability on
 * the stack (CR 707.10) for its controller. {@link #copy} is the one way an ability is copied, for the card-made copies
 * ({@code CopyTargetActivatedOrTriggeredAbilityEffectHandler}) and a card's "copy that spell or ability"
 * ({@link com.github.laxika.magicalvibes.model.effect.CopySpellOrAbilityEffect}, through
 * {@link CopySpellOrAbilityEffectHandler#copy}) too.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CopyControllerActivatedAbilityEffectHandler implements NormalEffectHandlerBean {

    private final GameLogService gameLogService;
    private final CopySupport copySupport;
    private final PsychicBattleSupport psychicBattleSupport;
    private final TargetTriggers targetTriggers;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return CopyControllerActivatedAbilityEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var e = (CopyControllerActivatedAbilityEffect) effect;
        copy(gameData, entry, e.abilitySnapshot(), e.activatingPlayerId(), e.ability());
    }

    /**
     * Puts a copy of {@code original} on the stack under {@code copyControllerId}'s control with every decision made
     * for the original: its targets and their groups, X, the objects used to pay its costs (the convoking creatures,
     * the permanent tapped or chosen for it), its source as it last existed (CR 707.10). Its controller may first
     * choose new targets for it (CR 707.10c): one prompt for a single target, else each target in turn. A copy with
     * such a prompt waits off the stack until its targets are decided ({@link CopySupport#addCopyToStack}); one put on
     * the stack at once makes its targets the targets of an ability its controller controls. Nothing is copied when
     * {@code original} is missing or can't be copied.
     *
     * @param entry   the resolving spell or ability that copies; its card is the source of the retarget prompt
     * @param ability the activated ability {@code original} was activated from, when known, for the retarget prompt's
     *                targets; else they are recomputed from the copy's own effects and target filter
     */
    public void copy(GameData gameData, StackEntry entry, StackEntry original, UUID copyControllerId,
                     ActivatedAbility ability) {
        if (original == null || original.getCard() != null && original.getCard().isCantBeCopied()
                || CopySupport.isAbilityThatCantBeCopied(original)) {
            log.info("Game {} - The ability can't be copied", gameData.id);
            return;
        }

        Card copyCard = original.getCard() == null ? null : copySupport.createCopyCard(original.getCard());
        StackEntry copyEntry = copySupport.createCopyStackEntry(original, copyCard, copyControllerId,
                original.getTargetId());

        PendingMayAbility retargetPrompt = retargetPrompt(gameData, entry, original, copyEntry, copyControllerId,
                ability);
        copySupport.addCopyToStack(gameData, copyEntry, retargetPrompt);

        gameLogService.append(gameData, GameLog.builder().text("A copy of ")
                .ref(FaceDownVisibility.descriptionRef(gameData, original)).text(" is created.").build());
        log.info("Game {} - copy of {} created", gameData.id, original.getDescription());

        if (retargetPrompt == null && !copyEntry.isNonTargeting()
                && (copyEntry.getTargetId() != null || !copyEntry.getTargetIds().isEmpty())) {
            targetTriggers.checkBecomesTargetOfAbilityTriggers(gameData, copyEntry);
        }
    }

    /**
     * The "choose new targets" prompt for {@code copyEntry}: the first per-target prompt of a copy with several targets
     * (or declared target groups), else the single-target prompt; {@code null} for a copy without targets or whose
     * targets can't change.
     */
    private PendingMayAbility retargetPrompt(GameData gameData, StackEntry entry, StackEntry original,
                                             StackEntry copyEntry, UUID copyControllerId, ActivatedAbility ability) {
        if (original.isNonTargeting()) {
            return null;
        }
        boolean singleTarget = original.getTargetId() != null
                && (original.getTargetIds() == null || original.getTargetIds().size() <= 1)
                && (ability == null || !ability.isMultiTarget());
        if (psychicBattleSupport.targetIds(copyEntry).size() > 1
                || !singleTarget && !copyEntry.getDeclaredTargetIds().isEmpty()) {
            return psychicBattleSupport.nextChoicePrompt(gameData, entry.getCard(), copyControllerId, copyEntry);
        }
        if (!singleTarget) {
            return null;
        }
        return new PendingMayAbility(
                entry.getCard(),
                copyControllerId,
                List.of(new CopyAbilityRetargetEffect(ability)),
                GameText.builder()
                        .text("Choose a new target for the copy of ")
                        .ref(FaceDownVisibility.descriptionRef(gameData, original))
                        .text("'s ability?")
                        .build(),
                copyEntry.getTargetableId());
    }
}
