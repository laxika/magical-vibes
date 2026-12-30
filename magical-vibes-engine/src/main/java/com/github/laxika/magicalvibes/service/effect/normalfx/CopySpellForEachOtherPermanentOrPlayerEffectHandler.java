package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CopySpellForEachOtherPermanentOrPlayerEffect;
import com.github.laxika.magicalvibes.networking.message.ValidTargetsResponse;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.target.ValidTargetService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Component
@RequiredArgsConstructor
public class CopySpellForEachOtherPermanentOrPlayerEffectHandler implements NormalEffectHandlerBean {

    private final GameLogService gameLogService;
    private final ValidTargetService validTargetService;
    private final CopySupport copySupport;
    private final PsychicBattleSupport psychicBattleSupport;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return CopySpellForEachOtherPermanentOrPlayerEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var copyEffect = (CopySpellForEachOtherPermanentOrPlayerEffect) effect;
        UUID targetCardId = entry.getTargetId();
        if (targetCardId == null) return;

        // A cast trigger's entry is aimed at its triggering spell without targeting it: the spell while it is still
        // on the stack, else as it last existed there (CR 608.2h), and its controller controls the copies.
        boolean triggeringSpellCopy = entry.getTriggeringSpellSnapshot() != null
                && entry.getTriggeringSpellSnapshot().isIdentifiedBy(targetCardId);
        StackEntry targetEntry = triggeringSpellCopy
                ? CopySupport.triggeringSpell(gameData, entry)
                : gameData.stack.stream()
                        .filter(stackEntry -> stackEntry.isIdentifiedBy(targetCardId))
                        .findFirst()
                        .orElse(null);
        if (targetEntry == null) return;

        UUID originalTargetId = targetEntry.getTargetId() != null
                ? targetEntry.getTargetId()
                : !targetEntry.getTargetIds().isEmpty()
                ? targetEntry.getTargetIds().get(0)
                : triggeringSpellCopy && targetEntry.getTargetCardIds().size() == 1
                ? targetEntry.getTargetCardIds().getFirst()
                : targetEntry.getDamageAssignments().keySet().stream().findFirst().orElse(null);
        if (originalTargetId == null || !isSingleTarget(targetEntry)) return;

        Card spellCard = targetEntry.getCard();
        if (spellCard.isCantBeCopied()) {
            log.info("Game {} - {} can't be copied", gameData.id, spellCard.getName());
            return;
        }

        List<TargetCopy> targets = legalTargets(gameData, targetEntry, copyEffect.permanentOrPlayerOnly());
        targets.removeIf(target -> originalTargetId.equals(target.id()));

        UUID copyControllerId = triggeringSpellCopy ? targetEntry.getControllerId() : entry.getControllerId();

        gameData.inCopyBatch(() -> {
            for (TargetCopy target : targets) {
                Card copyCard = spellCard == null ? null : copySupport.createCopyCard(spellCard);
                StackEntry copyEntry;
                if (targetsOneChosenCard(targetEntry)) {
                    copyEntry = copySupport.createCopyStackEntry(targetEntry, copyCard, copyControllerId, null);
                    psychicBattleSupport.replaceTarget(gameData, copyEntry, 0, target.id());
                } else if (!targetEntry.getDamageAssignments().isEmpty()) {
                    copyEntry = copySupport.createCopyStackEntry(targetEntry, copyCard, copyControllerId, target.id(),
                            Map.of(target.id(), totalDamage(targetEntry)), List.of(target.id()));
                } else if (targetEntry.getTargetIds().size() > 1) {
                    copyEntry = copySupport.createCopyStackEntry(targetEntry, copyCard, copyControllerId, target.id(),
                            Map.of(), new ArrayList<>(Collections.nCopies(targetEntry.getTargetIds().size(), target.id())));
                } else {
                    copyEntry = copySupport.createCopyStackEntry(
                            targetEntry, copyCard, copyControllerId, target.id(), target.zone());
                }
                if (isAbility(targetEntry)) {
                    copyEntry.setTargetFilter(targetEntry.getTargetFilter());
                    copyEntry.setTargetFilters(targetEntry.getTargetFilters());
                    copyEntry.setMultiTargetConstraint(targetEntry.getMultiTargetConstraint());
                }
                copySupport.addCopyToStack(gameData, copyEntry);

                if (spellCard != null) {
                    gameLogService.append(gameData, GameLog.textCardText("A copy of ", spellCard, " is created."));
                } else {
                    gameLogService.append(gameData, GameLog.builder().text("A copy of ")
                            .ref(FaceDownVisibility.descriptionRef(gameData, targetEntry)).text(" is created.")
                            .build());
                }
            }
        });
    }

    private List<TargetCopy> legalTargets(GameData gameData, StackEntry targetEntry,
                                          boolean permanentOrPlayerOnly) {
        if (targetsOneChosenCard(targetEntry)) {
            return permanentOrPlayerOnly ? new ArrayList<>()
                    : psychicBattleSupport.collectLegalAlternatives(gameData, targetEntry, 0).stream()
                    .map(cardId -> new TargetCopy(cardId, Zone.GRAVEYARD)).collect(Collectors.toCollection(ArrayList::new));
        }
        ValidTargetsResponse validTargets;
        if (isAbility(targetEntry)) {
            Card sourceCard = targetEntry.getCard();
            if (sourceCard == null) {
                return new ArrayList<>();
            }
            ActivatedAbility ability = new ActivatedAbility(
                    false, null, targetEntry.getEffectsToResolve(), targetEntry.getDescription(),
                    targetEntry.getTargetFilter());
            validTargets = validTargetService.computeValidTargetsForAbility(
                    gameData, sourceCard, ability, targetEntry.getControllerId(), -1,
                    List.of(), targetEntry.getXValue());
        } else {
            validTargets = validTargetService.computeValidTargetsForSpell(
                    gameData, targetEntry.getCard(), targetEntry.getControllerId(), List.of(),
                    targetEntry.getXValue(), targetEntry.isKicked());
        }

        List<TargetCopy> targets = new ArrayList<>();
        Zone permanentTargetZone = targetEntry.getTargetZone() == Zone.STACK ? Zone.STACK : null;
        validTargets.validPermanentIds().forEach(id -> targets.add(new TargetCopy(id, permanentTargetZone)));
        validTargets.validPlayerIds().forEach(id -> targets.add(new TargetCopy(id, null)));
        if (!permanentOrPlayerOnly) {
            validTargets.validGraveyardCardIds().forEach(id -> targets.add(new TargetCopy(id, Zone.GRAVEYARD)));
            validTargets.validExiledCardIds().forEach(id -> targets.add(new TargetCopy(id, Zone.EXILE)));
        }
        return targets;
    }

    /** Whether {@code entry}'s one target is a card in a graveyard chosen for one of its target groups. */
    private static boolean targetsOneChosenCard(StackEntry entry) {
        return entry.getTargetId() == null && entry.getTargetIds().isEmpty() && entry.getTargetCardIds().size() == 1;
    }

    private boolean isAbility(StackEntry entry) {
        return entry.getEntryType() == StackEntryType.ACTIVATED_ABILITY
                || entry.getEntryType() == StackEntryType.TRIGGERED_ABILITY;
    }

    private boolean isSingleTarget(StackEntry stackEntry) {
        if (stackEntry.getDamageAssignments().isEmpty() && stackEntry.getTargetIds().size() > 1) {
            return stackEntry.isSingleTarget();
        }
        if (!stackEntry.getDamageAssignments().isEmpty()) {
            return stackEntry.getTargetId() == null && stackEntry.getDamageAssignments().size() == 1;
        }
        if (stackEntry.getTargetId() != null && stackEntry.getTargetIds().isEmpty()) {
            return stackEntry.getTargetCardIds().isEmpty()
                    || stackEntry.getTargetCardIds().size() == 1;
        }
        return stackEntry.getTargetId() == null
                && stackEntry.getTargetIds().isEmpty()
                && stackEntry.getTargetCardIds().size() == 1;
    }

    private static int totalDamage(StackEntry stackEntry) {
        return stackEntry.getDamageAssignments().values().stream().mapToInt(Integer::intValue).sum();
    }

    private record TargetCopy(UUID id, Zone zone) {
    }
}
