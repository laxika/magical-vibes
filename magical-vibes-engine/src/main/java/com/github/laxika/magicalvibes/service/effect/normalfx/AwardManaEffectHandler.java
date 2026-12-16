package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.ManaProvenance;
import com.github.laxika.magicalvibes.model.ManaSourceTrait;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.AwardManaEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.ManaProductionSupport;
import com.github.laxika.magicalvibes.service.effect.manafx.ManaAbilityManaSupport;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Resolves {@link AwardManaEffect} on the stack (triggered/loyalty abilities that produce
 * mana, e.g. Koth of the Hammer's {@code -2} or Molten-Core Maestro's Opus trigger), mirroring
 * the mana-ability path in {@code ActivatedAbilityExecutionService}. The mana quantity is a
 * {@link com.github.laxika.magicalvibes.model.amount.DynamicAmount} evaluated against the source
 * permanent (per-permanent counts, charge counters, source power, …); creature-sourced mana is
 * tracked as creature mana. In a mana ability resolving through steps ({@link StackEntry#isManaAbility()}: "add {G}
 * for each card revealed this way") the mana is added as the mana ability's own ({@link ManaAbilityManaSupport}),
 * multiplied as tapping its source for mana makes it.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AwardManaEffectHandler implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final AmountEvaluationService amountEvaluationService;
    private final GameLogService gameLogService;
    private final ManaAbilityManaSupport manaAbilityManaSupport;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return AwardManaEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var e = (AwardManaEffect) effect;
        // Source-relative amounts use the live source permanent when it is still on the
        // battlefield, else the last-known snapshot (e.g. sacrificed as an activation cost).
        Permanent source = entry.getSourcePermanentId() != null
                ? gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId())
                : null;
        if (source == null) {
            source = entry.getSourcePermanentSnapshot();
        }

        int amount = amountEvaluationService.evaluate(gameData, e.amount(),
                AmountContext.forStackEntry(entry, source));
        if (entry.isManaAbility() && source != null) {
            addManaAbilityMana(gameData, entry, source, e, amount * entry.getManaMultiplier());
            return;
        }
        if (amount <= 0) {
            return;
        }

        UUID controllerId = entry.getControllerId();
        ManaPool pool = gameData.playerManaPools.get(controllerId);
        ManaColor effectiveColor = ManaProductionSupport.effectiveColor(gameData, controllerId, e.color());
        ManaProvenance provenance = ManaProvenance.NONE;
        if (source != null) {
            provenance = provenance
                    .withIf(gameQueryService.hasEffectiveSupertype(
                            gameData, source, com.github.laxika.magicalvibes.model.CardSupertype.LEGENDARY),
                            ManaSourceTrait.LEGENDARY)
                    .withIf(gameQueryService.isArtifact(gameData, source) && !GameQueryService.permanentHasSubtype(
                            source, com.github.laxika.magicalvibes.model.CardSubtype.TREASURE), ManaSourceTrait.ARTIFACT)
                    .withIf(gameQueryService.isCreature(gameData, source), ManaSourceTrait.CREATURE);
            if (e.tracksProducingSourceForSpellCastTriggers()) {
                provenance = provenance.withSpellCastTriggerSource(source.getId());
            }
        }
        pool.add(effectiveColor, amount, provenance);

        String playerName = gameData.playerIdToName.get(controllerId);
        String logEntry = playerName + " adds " + amount + " " + effectiveColor.getCode() + ".";
        gameLogService.append(gameData, GameLog.text(logEntry));
        log.info("Game {} - {} adds {} {}", gameData.id, playerName, amount, e.color());
    }

    /**
     * A mana ability resolving through steps adds its mana as the ability's own, as one resolving at once does; mana
     * a non-Treasure artifact makes is noted as an artifact's here, since the ability may have finished after a
     * question, past the point where its activation notes it.
     */
    private void addManaAbilityMana(GameData gameData, StackEntry entry, Permanent source, AwardManaEffect award,
                                    int amount) {
        UUID controllerId = entry.getControllerId();
        manaAbilityManaSupport.addAwardedMana(gameData, controllerId, source,
                manaAbilityManaSupport.sourceOf(gameData, source), award, amount);
        if (amount > 0 && gameQueryService.isArtifact(gameData, source)
                && !GameQueryService.permanentHasSubtype(source, com.github.laxika.magicalvibes.model.CardSubtype.TREASURE)) {
            gameData.playerManaPools.get(controllerId).recordSource(
                    ManaProductionSupport.effectiveColor(gameData, controllerId, source, award.color()), amount,
                    ManaSourceTrait.ARTIFACT);
        }
    }
}
