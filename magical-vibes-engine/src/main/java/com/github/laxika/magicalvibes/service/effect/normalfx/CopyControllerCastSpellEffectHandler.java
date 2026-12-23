package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CopyControllerCastSpellEffect;
import com.github.laxika.magicalvibes.model.effect.CopySpellRetargetEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.trigger.pipeline.TargetTriggers;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class CopyControllerCastSpellEffectHandler implements NormalEffectHandlerBean {

    private final GameLogService gameLogService;
    private final CopySupport copySupport;
    private final PsychicBattleSupport psychicBattleSupport;
    private final AmountEvaluationService amountEvaluationService;
    private final TargetTriggers targetTriggers;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return CopyControllerCastSpellEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var e = (CopyControllerCastSpellEffect) effect;
        if (e.spellSnapshot() == null) return;

        StackEntry spellSnapshot = gameData.stack.stream()
                .filter(candidate -> candidate != entry)
                .filter(candidate -> e.spellSnapshot().isIdentifiedBy(candidate.getTargetableId()))
                .findFirst().orElse(e.spellSnapshot());
        UUID castingPlayerId = e.castingPlayerId();
        Card spellCard = spellSnapshot.getCard();

        // CR 707.10 — a spell that "can't be copied" is not copied.
        if (spellCard.isCantBeCopied()) {
            log.info("Game {} - {} can't be copied", gameData.id, spellCard.getName());
            return;
        }

        if (!e.grantedKeywords().isEmpty()) {
            spellSnapshot.getGrantedKeywordsOnEntry().addAll(e.grantedKeywords());
            for (StackEntry stackEntry : gameData.stack) {
                if (stackEntry.isIdentifiedBy(spellCard.getId())) {
                    stackEntry.getGrantedKeywordsOnEntry().addAll(e.grantedKeywords());
                    break;
                }
            }
        }

        int requestedCopies = e.copies();
        if (e.dynamicCopies() != null) {
            // Counted as the ability resolves, from its stack entry (the triggering spell it keeps, CR 608.2h).
            requestedCopies = amountEvaluationService.evaluate(
                    gameData, e.dynamicCopies(), AmountContext.forStackEntry(entry, null));
            if (requestedCopies <= 0) return;
        }
        boolean singleCopy = requestedCopies <= 1;
        int copyCount = singleCopy ? 1 : copySupport.adjustedSpellCopyCount(gameData, castingPlayerId, requestedCopies);
        gameData.inCopyBatch(() -> {
            for (int copyIndex = 0; copyIndex < copyCount; copyIndex++) {
                createCopy(gameData, entry, e, spellSnapshot, castingPlayerId, spellCard, singleCopy);
            }
        });
    }

    /**
     * Puts one copy on the stack. {@code singleCopy} says whether the copy event makes one copy, whose replacements
     * ("copy it that many times plus one") {@code CopySupport.addCopyToStack} applies; a count of several already
     * includes them.
     */
    private void createCopy(GameData gameData, StackEntry entry, CopyControllerCastSpellEffect e,
                            StackEntry spellSnapshot, UUID castingPlayerId, Card spellCard, boolean singleCopy) {
        Card copyCard = copySupport.createCopyCard(spellSnapshot);
        boolean permanentSpell = isPermanentSpell(spellSnapshot.getEntryType());
        applyCopyExceptions(e, spellSnapshot, copyCard, permanentSpell);
        if (copyCard.hasOtherCardFace()) {
            // Each face of a double-faced spell's copy has the copy effect's exceptions (CR 707.10g).
            applyCopyExceptions(e, spellSnapshot, copyCard.getBackFaceCard(), permanentSpell);
        }
        StackEntry copyEntry = copySupport.createCopyStackEntry(spellSnapshot, copyCard, castingPlayerId, spellSnapshot.getTargetId());
        if (e.startingLoyaltyFromX()) {
            copyEntry.setStartingLoyalty(copyEntry.getXValue());
        }
        if (e.grantHasteToPermanentSpell() && permanentSpell) {
            copyEntry.getGrantedKeywordsOnEntry().add(Keyword.HASTE);
        }

        PendingMayAbility retargetAbility = null;
        if (e.mayChooseNewTargets() && psychicBattleSupport.targetIds(copyEntry).size() > 1) {
            retargetAbility = psychicBattleSupport.nextChoicePrompt(gameData, entry.getCard(), castingPlayerId,
                    copyEntry);
        } else if (e.mayChooseNewTargets()
                && (copyEntry.getTargetId() != null || copyEntry.getTargetIds().size() == 1
                || (copyEntry.getTargetCardIds() != null && copyEntry.getTargetCardIds().size() == 1))) {
            retargetAbility = new PendingMayAbility(
                    entry.getCard(),
                    castingPlayerId,
                    List.of(new CopySpellRetargetEffect()),
                    GameText.builder()
                            .text("Choose new targets for the copy of ")
                            .ref(FaceDownVisibility.ref(gameData, spellCard))
                            .text("?")
                            .build(),
                    copyCard.getId()
            );
        }
        copySupport.addCopyToStack(gameData, copyEntry, singleCopy, retargetAbility);

        gameLogService.append(gameData, GameLog.textCardText("A copy of ", spellCard, " is created."));
        log.info("Game {} - copy of {} created for controller", gameData.id, spellCard.getName());

        // A copy put on the stack at once with the original's targets makes each of them the target of a spell its
        // controller controls; a staged copy does so when it is committed with its final targets.
        if (retargetAbility == null && (copyEntry.getTargetId() != null || !copyEntry.getTargetIds().isEmpty())) {
            targetTriggers.checkBecomesTargetOfSpellTriggers(gameData, copyEntry);
        }
    }

    /** Gives {@code copyCard}, a face of the copy, the copy effect's exceptions to its copiable values. */
    private static void applyCopyExceptions(CopyControllerCastSpellEffect e, StackEntry spellSnapshot, Card copyCard,
                                            boolean permanentSpell) {
        if (e.tokenCopy() || (e.permanentSpellToken() && permanentSpell)) {
            copyCard.setToken(true);
        }
        if (e.sacrificeAtEndStep() && (e.tokenCopy() || (e.permanentSpellToken() && permanentSpell))) {
            // "At the beginning of the end step, sacrifice this permanent" is a gained triggered ability,
            // so it triggers at every end step until the token is gone (a countered trigger fires again).
            copyCard.addTrigger(Triggers.endStep(ActivePlayer.ANY),
                    new com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect());
        }
        if (!e.additionalTypes().isEmpty()) {
            EnumSet<CardType> additionalTypes = EnumSet.noneOf(CardType.class);
            additionalTypes.addAll(copyCard.getAdditionalTypes());
            additionalTypes.addAll(e.additionalTypes());
            copyCard.setAdditionalTypes(Set.copyOf(additionalTypes));
        }
        if (!e.removedSupertypes().isEmpty()) {
            EnumSet<CardSupertype> supertypes = EnumSet.noneOf(CardSupertype.class);
            supertypes.addAll(copyCard.getSupertypes());
            supertypes.removeAll(e.removedSupertypes());
            copyCard.setSupertypes(Set.copyOf(supertypes));
        }
        if (!e.additionalSubtypes().isEmpty()) {
            ArrayList<CardSubtype> subtypes = new ArrayList<>(copyCard.getSubtypes());
            for (var subtype : e.additionalSubtypes()) {
                if (!subtypes.contains(subtype)) {
                    subtypes.add(subtype);
                }
            }
            copyCard.setSubtypes(List.copyOf(subtypes));
        }
        if (e.powerOverride() != null) {
            copyCard.setPower(e.powerOverride());
        }
        if (e.toughnessOverride() != null) {
            copyCard.setToughness(e.toughnessOverride());
        }
        if (e.color() != null) {
            copyCard.setColor(e.color());
            copyCard.setColors(List.of(e.color()));
        }
        if (e.startingLoyaltyFromX()) {
            // The copy's starting loyalty is part of its copiable values; set it before the stack entry freezes the card.
            copyCard.setLoyalty(spellSnapshot.isXValueSetByCastTrigger() ? 0 : spellSnapshot.getXValue());
        }
    }

    private boolean isPermanentSpell(StackEntryType entryType) {
        return switch (entryType) {
            case CREATURE_SPELL, ENCHANTMENT_SPELL, ARTIFACT_SPELL, PLANESWALKER_SPELL, BATTLE_SPELL -> true;
            case TRIGGERED_ABILITY, ACTIVATED_ABILITY, INSTANT_SPELL, SORCERY_SPELL -> false;
        };
    }
}
