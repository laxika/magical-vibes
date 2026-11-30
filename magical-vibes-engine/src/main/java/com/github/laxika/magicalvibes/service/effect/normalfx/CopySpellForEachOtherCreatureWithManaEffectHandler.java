package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.service.effect.cost.ResolutionCostPaymentService;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CopySpellForEachOtherCreatureWithManaEffect;
import com.github.laxika.magicalvibes.service.cast.PotentialManaService;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.target.ValidTargetService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Resolves a per-creature mana-paid spell-copy choice. */
@Slf4j
@Component
@RequiredArgsConstructor
public class CopySpellForEachOtherCreatureWithManaEffectHandler implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final ValidTargetService validTargetService;
    private final GameLogService gameLogService;
    private final CopySupport copySupport;
    private final PlayerInputService playerInputService;
    private final PotentialManaService potentialManaService;
    private final ResolutionCostPaymentService costPayment;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return CopySpellForEachOtherCreatureWithManaEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var copyEffect = (CopySpellForEachOtherCreatureWithManaEffect) effect;
        StackEntry spellSnapshot = CopySupport.triggeringSpell(gameData, entry);
        if (spellSnapshot == null || entry.getSourcePermanentId() == null) {
            return;
        }

        Card spellCard = spellSnapshot.getCard();
        if (spellCard.isCantBeCopied()) {
            return;
        }

        List<Permanent> eligibleTargets = eligibleTargets(gameData, spellSnapshot, entry.getSourcePermanentId());
        if (eligibleTargets.isEmpty()) {
            return;
        }

        // The cost is paid as the ability resolves, so its controller may activate mana abilities while asked
        // (CR 605.3a): the choice is bounded by the mana they could still make, and paid from their pool.
        int maxCount = Math.min(eligibleTargets.size(), affordableCount(
                potentialManaService.buildVirtualManaPool(gameData, entry.getControllerId()),
                new ManaCost(copyEffect.manaCost()), eligibleTargets.size()));
        if (maxCount == 0) {
            return;
        }

        playerInputService.beginMultiPermanentChoice(
                gameData,
                entry.getControllerId(),
                eligibleTargets.stream().map(Permanent::getId).toList(),
                maxCount,
                new MultiPermanentChoiceContext.CopySpellForEachOtherCreatureWithMana(copyEffect),
                "Choose any number of other creatures to copy the spell onto (pay "
                        + copyEffect.manaCost() + " for each).");
    }

    public void completeChoice(GameData gameData, List<UUID> selectedIds,
                               MultiPermanentChoiceContext.CopySpellForEachOtherCreatureWithMana context) {
        StackEntry triggerEntry = gameData.pendingEffectResolutionEntry;
        if (triggerEntry == null) {
            return;
        }

        CopySpellForEachOtherCreatureWithManaEffect copyEffect = context.effect();
        StackEntry spellSnapshot = CopySupport.triggeringSpell(gameData, triggerEntry);
        if (spellSnapshot == null || triggerEntry.getSourcePermanentId() == null
                || spellSnapshot.getCard().isCantBeCopied()) {
            return;
        }

        List<Permanent> eligibleTargets = eligibleTargets(gameData, spellSnapshot,
                triggerEntry.getSourcePermanentId());
        List<Permanent> chosenTargets = selectedIds.stream()
                .map(id -> eligibleTargets.stream()
                        .filter(permanent -> permanent.getId().equals(id))
                        .findFirst()
                        .orElse(null))
                .filter(permanent -> permanent != null)
                .toList();
        ManaCost cost = new ManaCost(copyEffect.manaCost());
        ManaPool pool = gameData.playerManaPools.get(triggerEntry.getControllerId());
        ManaPool remaining = pool == null ? null : new ManaPool(pool);
        if (remaining == null) {
            return;
        }
        for (int i = 0; i < chosenTargets.size(); i++) {
            if (!cost.canPayResolutionCost(remaining)) {
                return;
            }
            cost.payResolutionCost(remaining);
        }
        for (int i = 0; i < chosenTargets.size(); i++) {
            costPayment.payManaFromPool(gameData, triggerEntry.getControllerId(), cost, triggerEntry.getControllerId());
        }

        for (Permanent target : chosenTargets) {
            Card copyCard = isPermanentSpell(spellSnapshot.getEntryType())
                    ? copySupport.createTokenCopyCard(spellSnapshot.getCard())
                    : copySupport.createCopyCard(spellSnapshot.getCard());
            StackEntry copyEntry = copySupport.createCopyStackEntry(
                    spellSnapshot, copyCard, triggerEntry.getControllerId(), target.getId());
            for (int i = 0; i < copyEntry.getDeclaredTargetIds().size(); i++) {
                copyEntry.replaceTargetIdAt(i, target.getId());
            }
            copySupport.addCopyToStack(gameData, copyEntry);
            gameLogService.append(gameData, GameLog.builder()
                    .text("A copy of ").card(spellSnapshot.getCard())
                    .text(" is created targeting ").card(target.getCard()).text(".").build());
        }
    }

    /** The creatures other than {@code originalTargetId}, the ability's source, that the spell could target. */
    private List<Permanent> eligibleTargets(GameData gameData, StackEntry spellSnapshot, UUID originalTargetId) {
        Card spellCard = spellSnapshot.getCard();
        UUID castingPlayerId = spellSnapshot.getControllerId();
        int xValue = spellSnapshot.getXValue();
        List<Permanent> eligibleTargets = new ArrayList<>();
        gameData.forEachPermanent((controllerId, permanent) -> {
            if (permanent.getId().equals(originalTargetId)
                    || !gameQueryService.isCreature(gameData, permanent)
                    || !validTargetService.canPermanentBeTargetedBySpell(
                    gameData, permanent, spellCard, castingPlayerId, xValue)
                    || gameQueryService.cantBeChosen(gameData, permanent)) {
                return;
            }
            eligibleTargets.add(permanent);
        });
        return eligibleTargets;
    }

    private int affordableCount(ManaPool pool, ManaCost perCreatureCost, int candidateCount) {
        if (pool == null) {
            return 0;
        }
        ManaPool remaining = new ManaPool(pool);
        int affordable = 0;
        while (affordable < candidateCount && perCreatureCost.canPayResolutionCost(remaining)) {
            perCreatureCost.payResolutionCost(remaining);
            affordable++;
        }
        return affordable;
    }

    private boolean isPermanentSpell(StackEntryType entryType) {
        return switch (entryType) {
            case CREATURE_SPELL, ENCHANTMENT_SPELL, ARTIFACT_SPELL, PLANESWALKER_SPELL, BATTLE_SPELL -> true;
            case TRIGGERED_ABILITY, ACTIVATED_ABILITY, INSTANT_SPELL, SORCERY_SPELL -> false;
        };
    }
}
