package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CopyControllerCastSpellEffect;
import com.github.laxika.magicalvibes.model.effect.CopySpellOrAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Resolves {@link CopySpellOrAbilityEffect}: finds the stack object its subject names (the triggering spell or ability,
 * or the target one), counts its copies as it resolves and finds who copies it, and copies it through {@link #copy},
 * the one path that copies a stack object of any kind.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CopySpellOrAbilityEffectHandler implements NormalEffectHandlerBean {

    private final GameLogService gameLogService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final CopyControllerCastSpellEffectHandler spellCopier;
    private final CopyControllerActivatedAbilityEffectHandler abilityCopier;
    private final AmountEvaluationService amountEvaluationService;
    private final SubjectResolutionService subjectResolutionService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return CopySpellOrAbilityEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var copy = (CopySpellOrAbilityEffect) effect;
        StackEntry original = copy.spellOrAbility() instanceof PermanentSubject.TargetSpell
                ? targetSpellOrAbility(gameData, entry, copy)
                : triggeringSpellOrAbility(gameData, entry);
        if (original == null) {
            log.info("Game {} - The spell or ability to copy is gone", gameData.id);
            return;
        }
        // Counted as the effect resolves, from its stack entry ("X times": the X paid for it).
        int copies = copy.copies() instanceof Fixed fixed ? fixed.value()
                : amountEvaluationService.evaluate(gameData, copy.copies(), AmountContext.forStackEntry(entry, null));
        if (copies <= 0) {
            return;
        }
        UUID copierId = copy.copier() == null ? entry.getControllerId()
                : subjectResolutionService.player(gameData, entry, effect, copy.copier());
        if (copierId == null) {
            return;
        }
        copy(gameData, entry, original, copierId, entry.getTriggeringActivatedAbility(), copies, copy);
    }

    /**
     * Puts {@code copies} copies of {@code original} on the stack for {@code copyControllerId}, each with every
     * decision made for the original (CR 707.10), offering the copy's controller new targets for it (CR 707.10c) unless
     * {@code copy} says otherwise. A spell is copied as one copy event, global "copy it one more time" replacements
     * applied to it once, with {@code copy}'s "except …" options, and records a {@link StepKind#COPY_SPELL} step; an
     * ability is copied once per copy. Nothing is copied when {@code original} can't be copied.
     *
     * @param entry   the resolving spell or ability that copies; its card is the source of the retarget prompt
     * @param ability the activated ability {@code original} was activated from, when known, for the retarget prompt's
     *                targets
     */
    public void copy(GameData gameData, StackEntry entry, StackEntry original, UUID copyControllerId,
                     ActivatedAbility ability, int copies, CopySpellOrAbilityEffect copy) {
        if (StackEntryType.ABILITIES.contains(original.getEntryType())) {
            for (int i = 0; i < copies; i++) {
                abilityCopier.copy(gameData, entry, original, copyControllerId, ability);
            }
            return;
        }
        if (original.getCard().isCantBeCopied()) {
            gameLogService.append(gameData, GameLog.cardThen(original.getCard(), " can't be copied."));
            return;
        }
        entry.recordStep(StepKind.COPY_SPELL, StepOutcome.ofObjects(List.of(original.getTargetableId()), List.of()));
        spellCopier.resolve(gameData, entry, new CopyControllerCastSpellEffect(original, copyControllerId, Set.of(),
                Set.of(), copy.removedSupertypes(), false, copy.mayChooseNewTargets(),
                copy.grantHasteToPermanentSpell(), false, copy.permanentSpellToken(), copy.sacrificeAtEndStep(),
                List.of(), null, null, copies, null, copy.color()));
    }

    /**
     * The spell or ability the trigger event was about: an activated or triggered ability as it was put on the stack
     * (copied even once it has left it), a spell as it is on the stack, else as it last existed there (CR 608.2h).
     */
    private static StackEntry triggeringSpellOrAbility(GameData gameData, StackEntry entry) {
        StackEntry snapshot = entry.getTriggeringSpellSnapshot();
        if (entry.getTriggeringActivatedAbility() != null
                || snapshot != null && StackEntryType.ABILITIES.contains(snapshot.getEntryType())) {
            if (!entry.isTriggeredByAbilityTriggering()) {
                return snapshot;
            }
            // Its modes, targets and division were chosen after it triggered; one removed for lack of a legal choice
            // (CR 603.3d) leaves nothing to copy.
            return gameData.stack.stream()
                    .filter(onStack -> onStack.getTargetableId().equals(snapshot.getTargetableId())).findFirst()
                    .orElse(snapshot.isParkedAtStackDoor() ? null : snapshot);
        }
        return CopySupport.triggeringSpell(gameData, entry);
    }

    /** The target spell or ability while it is on the stack and still matches the effect's filter (CR 608.2b). */
    private StackEntry targetSpellOrAbility(GameData gameData, StackEntry entry, CopySpellOrAbilityEffect copy) {
        UUID targetId = entry.getTargetId();
        if (targetId == null) {
            return null;
        }
        return gameData.stack.stream()
                .filter(onStack -> onStack != entry && onStack.isIdentifiedBy(targetId))
                .filter(onStack -> copy.targetFilter() == null
                        || predicateEvaluationService.matchesStackEntryPredicate(gameData, onStack,
                        copy.targetFilter(), entry.getControllerId()))
                .findFirst().orElse(null);
    }
}
