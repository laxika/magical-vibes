package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.service.trigger.pipeline.TargetTriggers;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChangeTargetOfTargetSpellToSourceEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Resolves {@link ChangeTargetOfTargetSpellToSourceEffect}: one target of the spell (the target spell, or the spell
 * the trigger was about while it is on the stack) becomes the new-target permanent (CR 115.7b). Only a target whose own
 * instance of the word "target" allows that permanent, beside the other targets, can be changed; with several of those
 * the controller chooses which.
 */
@Component
@RequiredArgsConstructor
public class ChangeTargetOfTargetSpellToSourceEffectHandler implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final PsychicBattleSupport psychicBattleSupport;
    private final PlayerInputService playerInputService;
    private final SubjectResolutionService subjectResolutionService;
    private final TargetTriggers targetTriggers;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ChangeTargetOfTargetSpellToSourceEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        ChangeTargetOfTargetSpellToSourceEffect change = (ChangeTargetOfTargetSpellToSourceEffect) effect;
        UUID spellId = change.spell() instanceof PermanentSubject.TriggeringSpell
                ? entry.getTriggeringCardId() : entry.getTargetId();
        StackEntry targetSpell = spellId == null ? null : gameQueryService.findStackEntryByCardId(gameData, spellId);
        if (targetSpell == null) {
            return;
        }

        if (!targetSpell.hasAnyTarget()) {
            gameLogService.append(gameData, GameLog.cardTextCard(entry.getCard(), " has no effect (", targetSpell.getCard(), " has no targets)."));
            return;
        }

        Permanent newTarget = subjectResolutionService.permanent(gameData, entry, effect, change.newTarget());
        if (newTarget == null) {
            gameLogService.append(gameData, GameLog.cardThen(entry.getCard(),
                    change.newTarget() instanceof PermanentSubject.Source
                            ? " has no effect (source permanent no longer on the battlefield)."
                            : " has no effect (the new target is no longer on the battlefield)."));
            return;
        }
        UUID sourcePermanentId = newTarget.getId();

        List<UUID> targets = psychicBattleSupport.targetIds(targetSpell);
        if (targets.stream().allMatch(sourcePermanentId::equals)) {
            gameLogService.append(gameData,
                    GameLog.cardTextCard(targetSpell.getCard(), " already targets ", newTarget.getCard(), "."));
            return;
        }
        List<UUID> changeable = changeablePositions(gameData, targetSpell, sourcePermanentId).stream()
                .map(targets::get).distinct().toList();
        if (changeable.isEmpty()) {
            gameLogService.append(gameData, GameLog.cardTextCard(newTarget.getCard(), " is not a legal target for ", targetSpell.getCard(), ". Target not changed."));
            return;
        }
        if (changeable.size() == 1) {
            changeTarget(gameData, targetSpell, changeable.getFirst(), newTarget);
            return;
        }
        gameData.interaction.setPermanentChoiceContext(new PermanentChoiceContext.ChangeSpellTargetToSource(
                targetSpell.getTargetableId(), sourcePermanentId));
        playerInputService.beginAnyTargetChoice(gameData, entry.getControllerId(),
                changeable.stream().filter(id -> !gameData.playerIds.contains(id)).toList(),
                changeable.stream().filter(gameData.playerIds::contains).toList(),
                "Choose the target of " + targetSpell.getCard().getName() + " to change to "
                        + newTarget.getCard().getName() + ".");
    }

    /** Applies the target chosen to be changed by a multi-target spell or ability. */
    public void completeChoice(GameData gameData, UUID chosenTargetId,
                               PermanentChoiceContext.ChangeSpellTargetToSource context) {
        StackEntry targetSpell = gameQueryService.findStackEntryByCardId(gameData, context.spellTargetableId());
        Permanent sourcePermanent = gameQueryService.findPermanentById(gameData, context.sourcePermanentId());
        if (targetSpell != null && sourcePermanent != null) {
            changeTarget(gameData, targetSpell, chosenTargetId, sourcePermanent);
        }
    }

    /** The positions of the targets that can be changed to {@code newTargetId}, each as the only change. */
    private List<Integer> changeablePositions(GameData gameData, StackEntry targetSpell, UUID newTargetId) {
        List<UUID> targets = psychicBattleSupport.targetIds(targetSpell);
        return IntStream.range(0, targets.size()).boxed()
                .filter(position -> !newTargetId.equals(targets.get(position)))
                .filter(position -> psychicBattleSupport.canChangeTargetsTo(
                        gameData, targetSpell, Set.of(position), newTargetId))
                .toList();
    }

    /** Changes the first changeable target that is {@code oldTargetId}. */
    private void changeTarget(GameData gameData, StackEntry targetSpell, UUID oldTargetId, Permanent newTarget) {
        List<UUID> targets = psychicBattleSupport.targetIds(targetSpell);
        changeablePositions(gameData, targetSpell, newTarget.getId()).stream()
                .filter(position -> oldTargetId.equals(targets.get(position)))
                .findFirst()
                .ifPresent(position -> {
                    psychicBattleSupport.replaceTarget(gameData, targetSpell, position, newTarget.getId());
                    gameLogService.append(gameData, GameLog.cardTextCard(targetSpell.getCard(),
                            "'s target is changed to ", newTarget.getCard(), "."));
                    targetTriggers.checkChangedTargetTriggers(gameData, targetSpell, targets);
                });
    }
}
