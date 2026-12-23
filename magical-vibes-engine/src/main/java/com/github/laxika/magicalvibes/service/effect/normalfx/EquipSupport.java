package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.effect.ControlEnchantedCreatureEffect;
import com.github.laxika.magicalvibes.model.rules.AttachmentEvent;
import com.github.laxika.magicalvibes.service.aura.AuraAttachmentService;
import com.github.laxika.magicalvibes.service.battlefield.CreatureControlService;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.service.duration.DurationClock;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.trigger.pipeline.AttachmentTriggers;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Shared equip and attach helpers. {@link #canAttach} and {@link #attach} are the attach verb's legality and move for
 * any Aura, Equipment or Fortification (CR 701.3), {@link #attachTogether} the move of all that one instruction
 * attaches; the {@code canAttachEquipment} forms are the Equipment part.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class EquipSupport {

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final PermanentRemovalService permanentRemovalService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final UnattachTriggerSupport unattachTriggerSupport;
    private final AttachmentTriggers attachmentTriggers;
    private final DurationClock durationClock;
    private final AuraAttachmentService auraAttachmentService;
    private final CreatureControlService creatureControlService;

    public void notifyEquipmentAttached(GameData gameData, Permanent equipment, UUID oldAttachedTo) {
        attachmentTriggers.equipmentBecameAttached(gameData, equipment, oldAttachedTo);
    }

    public Permanent findEquipmentByCardId(GameData gameData, UUID cardId) {
        for (UUID playerId : gameData.orderedPlayerIds) {
            List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
            if (battlefield == null) continue;
            for (Permanent p : battlefield) {
                if (p.getCard().getId().equals(cardId)) {
                    return p;
                }
            }
        }
        return null;
    }

    public boolean canAttachEquipment(GameData gameData, Permanent equipment, Permanent host) {
        return canAttachEquipment(gameData, equipment, host, false);
    }

    public boolean canAttachEquipment(GameData gameData, Permanent equipment, Permanent host,
                                      boolean permitsNonCreatureTarget) {
        return canAttachEquipment(gameData, equipment, host, permitsNonCreatureTarget, false);
    }

    public boolean canAttachEquipment(GameData gameData, Permanent equipment, Permanent host,
                                      boolean permitsNonCreatureTarget,
                                      boolean permitsCreatureEquipment) {
        if (equipment.getId().equals(host.getId())
                || !gameQueryService.hasEffectiveSubtype(gameData, equipment, CardSubtype.EQUIPMENT)
                || (!permitsCreatureEquipment && gameQueryService.isCreature(gameData, equipment)
                && !gameQueryService.hasReconfigure(gameData, equipment))
                || (!permitsNonCreatureTarget && !gameQueryService.isCreature(gameData, host))
                || gameQueryService.cantBeEquipped(gameData, host)
                || gameQueryService.hasProtectionFromSource(gameData, host, equipment)) {
            return false;
        }

        var attachRestriction = equipment.getCard().getAttachRestriction();
        return attachRestriction == null
                || predicateEvaluationService.matchesPermanentPredicate(gameData, host, attachRestriction);
    }

    public boolean attachEquipment(GameData gameData, Permanent equipment, Permanent host) {
        if (!canAttachEquipment(gameData, equipment, host)) {
            return false;
        }

        UUID oldAttachedTo = equipment.getAttachedTo();
        if (host.getId().equals(oldAttachedTo)) {
            return true;
        }
        durationClock.sourceUnattached(gameData, equipment.getId());
        equipment.setAttachedTo(host.getId());
        equipment.setTimestamp(gameData.nextTimestamp());
        applySacrificeOnUnattachIfNeeded(gameData, equipment, oldAttachedTo, host.getId());
        notifyEquipmentAttached(gameData, equipment, oldAttachedTo);
        return true;
    }

    /**
     * Enqueues the unattach triggers (destroy-on-unattach and sacrifice-on-unattach) when equipment
     * moves off {@code oldAttachedTo}. The previously-attached permanent is only affected when those
     * triggers resolve.
     */
    public void applySacrificeOnUnattachIfNeeded(GameData gameData, Permanent equipment,
                                                UUID oldAttachedTo, UUID newAttachedTo) {
        if (oldAttachedTo != null && !oldAttachedTo.equals(newAttachedTo)) {
            unattachTriggerSupport.triggerDestroyOnUnattachIfNeeded(gameData, equipment, oldAttachedTo);
        }
    }

    /**
     * Whether {@code attachment} could be attached to {@code host} (CR 701.3a): an Aura to a permanent it could enchant
     * (its enchant ability, protection, "can't be enchanted"; not itself, not while it is a creature, CR 303.4d), an
     * Equipment to a creature it could equip ({@link #canAttachEquipment}, CR 301.5c), a Fortification to a land it
     * could fortify (not itself, not while it is a creature that isn't a land, protection; CR 301.6, 702.16d). Any other
     * permanent can't be attached (CR 701.3b).
     */
    public boolean canAttach(GameData gameData, Permanent attachment, Permanent host) {
        if (attachment.getId().equals(host.getId())) {
            return false;
        }
        if (gameQueryService.hasEffectiveSubtype(gameData, attachment, CardSubtype.AURA)) {
            UUID controllerId = gameData.findControllerOf(attachment);
            return controllerId != null
                    && !gameQueryService.isCreature(gameData, attachment)
                    && auraAttachmentService.canEnchant(gameData, attachment.getCard(), controllerId, host);
        }
        if (gameQueryService.hasEffectiveSubtype(gameData, attachment, CardSubtype.EQUIPMENT)) {
            return canAttachEquipment(gameData, attachment, host);
        }
        if (gameQueryService.hasEffectiveSubtype(gameData, attachment, CardSubtype.FORTIFICATION)) {
            return gameQueryService.isLand(gameData, host)
                    && (!gameQueryService.isCreature(gameData, attachment) || gameQueryService.isLand(gameData, attachment))
                    && !gameQueryService.hasProtectionFromSource(gameData, host, attachment);
        }
        return false;
    }

    /**
     * Whether {@code attachment} could be attached to {@code card}, a card in a graveyard: an Aura that isn't a creature
     * (CR 303.4d) whose enchant ability enchants a card in a graveyard that {@code card} is ("enchant instant card in a
     * graveyard"; its spell's graveyard-card target restriction).
     */
    public boolean canAttachToGraveyardCard(GameData gameData, Permanent attachment, Card card) {
        if (gameQueryService.findCardInGraveyardById(gameData, card.getId()) == null
                || !gameQueryService.hasEffectiveSubtype(gameData, attachment, CardSubtype.AURA)
                || gameQueryService.isCreature(gameData, attachment)) {
            return false;
        }
        UUID ownerId = gameQueryService.findGraveyardOwnerById(gameData, card.getId());
        return attachment.getCard().getCastingCostsAndSpellEffects().stream()
                .flatMap(effect -> effect.targetSpec().graveyardCardPredicate().stream())
                .anyMatch(predicate -> predicateEvaluationService.matchesCardPredicate(
                        card, predicate, attachment.getCard().getId(), gameData, ownerId));
    }

    /** Whether {@code attachment} could be attached to the player {@code playerId}: an Aura that could enchant them. */
    public boolean canAttachToPlayer(GameData gameData, Permanent attachment, UUID playerId) {
        if (!gameData.playerIds.contains(playerId)
                || !gameQueryService.hasEffectiveSubtype(gameData, attachment, CardSubtype.AURA)
                || gameQueryService.isCreature(gameData, attachment)) {
            return false;
        }
        UUID controllerId = gameData.findControllerOf(attachment);
        return controllerId != null
                && auraAttachmentService.canEnchantPlayer(gameData, attachment.getCard(), controllerId, playerId);
    }

    /** An Aura, Equipment or Fortification and the object or player it is attached to. */
    public record Attachment(Permanent attachment, UUID hostId) {
    }

    /** {@link #attachTogether} for one attachment; returns whether it moved. */
    public boolean attach(GameData gameData, Permanent attachment, UUID hostId) {
        return !attachTogether(gameData, List.of(new Attachment(attachment, hostId))).isEmpty();
    }

    /**
     * Attaches everything one instruction attaches at the same time (CR 608.2f). The caller has judged every pair with
     * {@link #canAttach} or {@link #canAttachToPlayer} before calling, so what one of them grants the host doesn't stop
     * another; one that is illegal afterwards is left to the state-based actions (CR 704.5m, 704.5n). One already
     * attached to its host doesn't move (CR 701.3b). For the others the effects that last while they stay attached end
     * and they get new timestamps (CR 613.7e), in APNAP order of their controllers and in the given order within one
     * player's (CR 613.7m). Once all have moved, their unattach and "becomes attached" events occur, and control is
     * recomputed when one carries a control effect. Returns those that moved.
     */
    public List<Attachment> attachTogether(GameData gameData, List<Attachment> attachments) {
        record Move(Attachment attachment, UUID oldAttachedTo) {
        }
        List<Attachment> ordered = new ArrayList<>(attachments);
        if (ordered.size() > 1) {
            List<UUID> apnap = SubjectResolutionService.apnapOrder(gameData);
            ordered.sort(Comparator.comparingInt(pair -> apnap.indexOf(gameData.findControllerOf(pair.attachment()))));
        }
        List<Move> moves = new ArrayList<>();
        boolean controlAffected = false;
        for (Attachment pair : ordered) {
            Permanent attachment = pair.attachment();
            UUID oldAttachedTo = attachment.getAttachedTo();
            if (pair.hostId().equals(oldAttachedTo)) {
                continue;
            }
            controlAffected |= durationClock.sourceUnattached(gameData, attachment.getId()).stream()
                    .anyMatch(FloatingContinuousEffect::isControlEffect)
                    || attachment.getCard().getStaticEffects().stream()
                    .anyMatch(ControlEnchantedCreatureEffect.class::isInstance);
            attachment.setAttachedTo(pair.hostId());
            attachment.setTimestamp(gameData.nextTimestamp());
            moves.add(new Move(pair, oldAttachedTo));
        }
        for (Move move : moves) {
            Permanent attachment = move.attachment().attachment();
            UUID hostId = move.attachment().hostId();
            if (gameQueryService.hasEffectiveSubtype(gameData, attachment, CardSubtype.EQUIPMENT)) {
                applySacrificeOnUnattachIfNeeded(gameData, attachment, move.oldAttachedTo(), hostId);
                notifyEquipmentAttached(gameData, attachment, move.oldAttachedTo());
            } else if (gameQueryService.hasEffectiveSubtype(gameData, attachment, CardSubtype.AURA)) {
                gameData.rulesEvents.occur(new AttachmentEvent.AuraAttached(attachment, hostId));
            }
        }
        if (controlAffected) {
            creatureControlService.reconcileControl(gameData);
        }
        return moves.stream().map(Move::attachment).toList();
    }
}
