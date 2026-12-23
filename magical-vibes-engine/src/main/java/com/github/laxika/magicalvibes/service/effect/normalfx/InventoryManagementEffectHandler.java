package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.InventoryManagementEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.aura.AuraAttachmentService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.input.InputCompletionService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Resolves Inventory Management's per-attachment choices. */
@Slf4j
@Component
@RequiredArgsConstructor
public class InventoryManagementEffectHandler implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final PlayerInputService playerInputService;
    private final AuraAttachmentService auraAttachmentService;
    private final EquipSupport equipSupport;
    private final GameLogService gameLogService;
    private final InputCompletionService inputCompletionService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return InventoryManagementEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        UUID controllerId = entry.getControllerId();
        List<UUID> attachmentIds = controlledAttachmentIds(gameData, controllerId);
        if (attachmentIds.isEmpty()) {
            return;
        }

        playerInputService.beginMultiPermanentChoice(
                gameData,
                controllerId,
                attachmentIds,
                attachmentIds.size(),
                new MultiPermanentChoiceContext.InventoryManagementAttachmentSelection(controllerId),
                entry.getCard().getName() + " — Choose Auras and Equipment to attach.");
    }

    /**
     * Takes the Auras and Equipment chosen to reattach and asks for the creature the first of them that can still be
     * attached goes on. Ends nothing: the caller ends the answer, whether a creature choice was asked or none was left
     * to ask.
     */
    public void completeAttachmentSelection(GameData gameData, UUID controllerId,
                                             List<UUID> attachmentIds) {
        askCreatureForNextAttachment(gameData, controllerId, attachmentIds, List.of(), List.of());
    }

    /**
     * Notes the creature chosen for the attachment, then asks about the next attachment. Once none is left, attaches
     * them all at the same time (CR 608.2f) and ends the answer.
     */
    public void completeCreatureChoice(GameData gameData, UUID creatureId,
                                       PermanentChoiceContext.InventoryManagementAttachment context) {
        List<UUID> placedAttachments = new ArrayList<>(context.placedAttachmentIds());
        List<UUID> placedCreatures = new ArrayList<>(context.placedCreatureIds());
        placedAttachments.add(context.attachmentId());
        placedCreatures.add(creatureId);

        if (!askCreatureForNextAttachment(gameData, context.controllerId(), context.remainingAttachmentIds(),
                placedAttachments, placedCreatures)) {
            attachPlaced(gameData, context.controllerId(), placedAttachments, placedCreatures);
            inputCompletionService.sbaProcessMayAbilitiesThenAutoPass(gameData);
        }
    }

    /**
     * Asks for the creature the first of {@code attachmentIds} that is still on the battlefield and can go on a
     * creature the controller controls is attached to, skipping the others; returns whether it asked. The placed pairs
     * are the earlier answers, carried on to the last.
     */
    private boolean askCreatureForNextAttachment(GameData gameData, UUID controllerId, List<UUID> attachmentIds,
                                                 List<UUID> placedAttachmentIds, List<UUID> placedCreatureIds) {
        for (int i = 0; i < attachmentIds.size(); i++) {
            Permanent attachment = gameQueryService.findPermanentById(gameData, attachmentIds.get(i));
            if (attachment == null) {
                continue;
            }
            List<UUID> creatureIds = controlledCreatureIdsForAttachment(gameData, controllerId, attachment);
            if (creatureIds.isEmpty()) {
                continue;
            }
            gameData.interaction.setPermanentChoiceContext(
                    new PermanentChoiceContext.InventoryManagementAttachment(
                            controllerId, attachment.getId(),
                            attachmentIds.subList(i + 1, attachmentIds.size()),
                            placedAttachmentIds, placedCreatureIds));
            playerInputService.beginPermanentChoice(
                    gameData,
                    controllerId,
                    creatureIds,
                    GameText.builder().ref(FaceDownVisibility.ref(gameData, attachment))
                            .text(" — Choose a creature you control to attach it to.").build());
            return true;
        }
        return false;
    }

    /**
     * Attaches the chosen pairs that are both still the controller's and legal, every pair judged before any moves:
     * protection one attachment grants a creature doesn't stop another.
     */
    private void attachPlaced(GameData gameData, UUID controllerId, List<UUID> attachmentIds,
                              List<UUID> creatureIds) {
        List<EquipSupport.Attachment> legal = new ArrayList<>();
        for (int i = 0; i < attachmentIds.size(); i++) {
            Permanent attachment = gameQueryService.findPermanentById(gameData, attachmentIds.get(i));
            Permanent creature = gameQueryService.findPermanentById(gameData, creatureIds.get(i));
            if (attachment != null && creature != null
                    && controllerId.equals(gameQueryService.findPermanentController(gameData, attachment.getId()))
                    && controllerId.equals(gameQueryService.findPermanentController(gameData, creature.getId()))
                    && gameQueryService.isCreature(gameData, creature)
                    && canAttach(gameData, attachment, creature, controllerId)) {
                legal.add(new EquipSupport.Attachment(attachment, creature.getId()));
            }
        }
        for (EquipSupport.Attachment moved : equipSupport.attachTogether(gameData, legal)) {
            logAttachment(gameData, moved.attachment(),
                    gameQueryService.findPermanentById(gameData, moved.hostId()));
        }
    }

    private List<UUID> controlledAttachmentIds(GameData gameData, UUID controllerId) {
        List<UUID> ids = new ArrayList<>();
        for (Permanent attachment : gameData.playerBattlefields.getOrDefault(controllerId, List.of())) {
            if ((attachment.getCard().isAura()
                    || gameQueryService.hasEffectiveSubtype(gameData, attachment, CardSubtype.EQUIPMENT))
                    && !controlledCreatureIdsForAttachment(gameData, controllerId, attachment).isEmpty()) {
                ids.add(attachment.getId());
            }
        }
        return ids;
    }

    private List<UUID> controlledCreatureIdsForAttachment(GameData gameData, UUID controllerId,
                                                           Permanent attachment) {
        List<UUID> ids = new ArrayList<>();
        for (Permanent creature : gameData.playerBattlefields.getOrDefault(controllerId, List.of())) {
            if (!gameQueryService.isCreature(gameData, creature)
                    || gameQueryService.cantBeChosen(gameData, creature)
                    || !canAttach(gameData, attachment, creature, controllerId)) {
                continue;
            }
            ids.add(creature.getId());
        }
        return ids;
    }

    private boolean canAttach(GameData gameData, Permanent attachment, Permanent creature,
                              UUID controllerId) {
        if (attachment.getCard().isAura()) {
            return auraAttachmentService.canEnchant(gameData, attachment.getCard(), controllerId, creature);
        }
        return equipSupport.canAttachEquipment(gameData, attachment, creature);
    }

    private void logAttachment(GameData gameData, Permanent attachment, Permanent creature) {
        gameLogService.append(gameData,
                GameLog.cardTextCard(attachment.getCard(), " is now attached to ", creature.getCard(), "."));
        log.info("Game {} - {} attached to {}", gameData.id,
                attachment.getCard().getName(), creature.getCard().getName());
    }
}
