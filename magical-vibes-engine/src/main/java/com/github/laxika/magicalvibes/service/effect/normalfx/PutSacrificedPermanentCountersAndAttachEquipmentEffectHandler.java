package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.AfterCountersPutEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.PutSacrificedPermanentCountersAndAttachEquipmentEffect;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.duration.DurationClock;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class PutSacrificedPermanentCountersAndAttachEquipmentEffectHandler
        implements NormalEffectHandlerBean, GoesOnAfterCounters {

    private final GameQueryService gameQueryService;
    private final DurationClock durationClock;
    private final SimultaneousCounterSupport simultaneousCounterSupport;
    private final EquipSupport equipSupport;
    private final PlayerInputService playerInputService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return PutSacrificedPermanentCountersAndAttachEquipmentEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        Permanent target = gameQueryService.findPermanentById(gameData, entry.getTargetId());
        if (target == null) {
            return;
        }

        Permanent sacrificed = entry.getSacrificedPermanentSnapshot();
        List<ChoiceContext.PlannedCounters> placements = new ArrayList<>();
        if (sacrificed != null) {
            for (CounterType counterType : CounterType.values()) {
                if (counterType == CounterType.ANY || counterType == CounterType.SILVER) {
                    continue;
                }
                int count = sacrificed.getCounterCount(counterType);
                if (count > 0) {
                    placements.add(new ChoiceContext.PlannedCounters(target.getId(), counterType, count,
                            entry.getControllerId()));
                }
            }
        }
        simultaneousCounterSupport.putThenGoOn(gameData, entry, placements, effect);
    }

    /** Attaches one of the sacrificed creature's Equipment to the target, once the counters are on. */
    @Override
    public void goOnAfterCounters(GameData gameData, StackEntry entry, AfterCountersPutEffect step) {
        Permanent target = gameQueryService.findPermanentById(gameData, entry.getTargetId());
        if (target == null) {
            return;
        }

        List<UUID> legalEquipmentIds = legalEquipmentIds(gameData, entry, target);
        if (legalEquipmentIds.size() == 1) {
            attach(gameData, legalEquipmentIds.getFirst(), target);
        } else if (legalEquipmentIds.size() > 1) {
            gameData.interaction.setPermanentChoiceContext(
                    new PermanentChoiceContext.AttachSacrificedEquipmentToTarget(
                            target.getId(), legalEquipmentIds));
            playerInputService.beginPermanentChoice(
                    gameData,
                    entry.getControllerId(),
                    legalEquipmentIds,
                    entry.getCard().getName() + " — Choose an Equipment to attach.");
        }
    }

    public void attachChosenEquipment(GameData gameData, UUID equipmentId,
                                      PermanentChoiceContext.AttachSacrificedEquipmentToTarget context) {
        Permanent target = gameQueryService.findPermanentById(gameData, context.targetCreatureId());
        Permanent equipment = gameQueryService.findPermanentById(gameData, equipmentId);
        if (target != null && equipment != null
                && context.equipmentPermanentIds().contains(equipmentId)
                && equipSupport.canAttachEquipment(gameData, equipment, target)) {
            attach(gameData, equipmentId, target);
        }
    }

    private List<UUID> legalEquipmentIds(GameData gameData, StackEntry entry, Permanent target) {
        List<UUID> legalIds = new ArrayList<>();
        for (UUID equipmentId : entry.getSacrificedAttachedEquipmentIds()) {
            Permanent equipment = gameQueryService.findPermanentById(gameData, equipmentId);
            if (equipment != null
                    && equipSupport.canAttachEquipment(gameData, equipment, target)
                    && !gameQueryService.cantBeChosen(gameData, equipment)) {
                legalIds.add(equipmentId);
            }
        }
        return legalIds;
    }

    private void attach(GameData gameData, UUID equipmentId, Permanent target) {
        Permanent equipment = gameQueryService.findPermanentById(gameData, equipmentId);
        if (equipment == null || !equipSupport.canAttachEquipment(gameData, equipment, target)) {
            return;
        }

        UUID oldAttachedTo = equipment.getAttachedTo();
        durationClock.sourceUnattached(gameData, equipment.getId());
        equipment.setAttachedTo(target.getId());
        equipment.setTimestamp(gameData.nextTimestamp());
        equipSupport.applySacrificeOnUnattachIfNeeded(gameData, equipment, oldAttachedTo, target.getId());
        equipSupport.notifyEquipmentAttached(gameData, equipment, oldAttachedTo);
    }
}
