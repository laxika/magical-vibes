package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.AttachSourceEquipmentToTargetCreatureEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.effect.QueueReflexiveAbilityEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * The attach verb: attaches the effect's Auras, Equipment and Fortifications to its host permanent or player, all named
 * by {@link SubjectResolutionService}. One that can't be attached to the host stays where it is, and one already
 * attached to it doesn't move but still counts as attached for the reflexive continuation (CR 701.3b); the legality
 * and the move are {@link EquipSupport#canAttach} and {@link EquipSupport#attachTogether}: every attachment is judged
 * before any moves, so they are attached at the same time (CR 608.2f). Records {@link StepKind#ATTACH}: the attachments
 * that moved and their controllers. Each chosen to its own host ({@link AttachSourceEquipmentToTargetCreatureEffect#eachToItsHost()})
 * reads the hosts from the CHOOSE step's choices ({@link StepOutcome.Choice#forId()}). A card host ({@link AttachSourceEquipmentToTargetCreatureEffect#cardHost()})
 * is the first card its subject names in a graveyard, each Aura attached only if it could enchant that card
 * ({@link EquipSupport#canAttachToGraveyardCard}).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AttachSourceEquipmentToTargetCreatureEffectHandler implements NormalEffectHandlerBean {

    private final SubjectResolutionService subjectResolutionService;
    private final GameLogService gameLogService;
    private final EquipSupport equipSupport;
    private final GameQueryService gameQueryService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return AttachSourceEquipmentToTargetCreatureEffect.class;
    }

    /**
     * Whether {@code attach} names the permanents to attach and the permanent they would be attached to, none of them a
     * target, and none of them could be attached to it, so that a player can't choose to do it (CR 608.2d).
     */
    boolean cannotAttachAny(GameData gameData, StackEntry entry, AttachSourceEquipmentToTargetCreatureEffect attach) {
        if (attach.eachToItsHost() || attach.cardHost() != null || attach.playerHost() != null
                || attach.host().declaresTarget() || attach.equipment().declaresTarget()) {
            return false;
        }
        Permanent host = subjectResolutionService.permanent(gameData, entry, attach, attach.host());
        return host == null || subjectResolutionService.permanents(gameData, entry, attach, attach.equipment()).stream()
                .noneMatch(attachment -> equipSupport.canAttach(gameData, attachment, host));
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var attachEffect = (AttachSourceEquipmentToTargetCreatureEffect) effect;
        entry.recordStep(StepKind.ATTACH, StepOutcome.NONE);
        if (attachEffect.eachToItsHost()) {
            attachEachToItsHost(gameData, entry);
            return;
        }
        List<Permanent> attachments = subjectResolutionService.permanents(gameData, entry, effect,
                attachEffect.equipment());
        if (attachments.isEmpty()) {
            if (attachEffect.equipment() instanceof PermanentSubject.Source) {
                gameLogService.append(gameData, GameLog.cardThen(entry.getCard(),
                        "'s attach ability fizzles (the attachment is no longer on the battlefield)."));
                log.info("Game {} - Attach fizzles, attachment left battlefield", gameData.id);
            }
            return;
        }
        if (attachEffect.cardHost() != null) {
            attachToCard(gameData, entry, attachEffect, attachments);
            return;
        }
        Permanent host = null;
        UUID playerHostId = null;
        if (attachEffect.playerHost() != null) {
            playerHostId = subjectResolutionService.player(gameData, entry, effect, attachEffect.playerHost());
            if (playerHostId == null) {
                return;
            }
        } else {
            host = subjectResolutionService.permanent(gameData, entry, effect, attachEffect.host());
            if (host == null) {
                if (!(attachEffect.host() instanceof PermanentSubject.ThisWay)
                        && !(attachEffect.host() instanceof PermanentSubject.ReturnedThisResolution)) {
                    gameLogService.append(gameData, GameLog.cardThen(entry.getCard(),
                            "'s attach ability fizzles (the creature is no longer on the battlefield)."));
                    log.info("Game {} - Attach fizzles, host left battlefield", gameData.id);
                }
                return;
            }
        }

        // Every one is judged before any moves, so protection one of them grants doesn't stop another (CR 608.2f).
        UUID hostId = host != null ? host.getId() : playerHostId;
        List<EquipSupport.Attachment> legal = new ArrayList<>();
        for (Permanent attachment : attachments) {
            if (host != null ? equipSupport.canAttach(gameData, attachment, host)
                    : equipSupport.canAttachToPlayer(gameData, attachment, playerHostId)) {
                legal.add(new EquipSupport.Attachment(attachment, hostId));
            }
        }
        boolean attached = !legal.isEmpty();
        for (EquipSupport.Attachment pair : attachAndRecord(gameData, entry, legal)) {
            Permanent attachment = pair.attachment();
            if (host != null) {
                gameLogService.append(gameData,
                        GameLog.cardTextCard(attachment.getCard(), " is now attached to ", host.getCard(), "."));
            } else {
                gameLogService.append(gameData, GameLog.builder().ref(FaceDownVisibility.ref(gameData, attachment))
                        .text(" is now attached to " + gameData.playerIdToName.get(playerHostId) + ".").build());
            }
            log.info("Game {} - {} attached to {} via {}", gameData.id, attachment.getCard().getName(), hostId,
                    entry.getCard().getName());
        }

        if (attached && attachEffect.thenEffect() != null) {
            int effectIndex = findEffectIndex(entry, effect);
            if (effectIndex < 0) {
                throw new IllegalStateException(
                        "AttachSourceEquipmentToTargetCreatureEffect is not part of the resolving entry");
            }
            entry.insertEffectsToResolve(effectIndex + 1, List.of(
                    QueueReflexiveAbilityEffect.of(attachEffect.thenEffect(), attachEffect.thenEffectOptionalTarget())));
        }
    }

    /**
     * Attaches each attachment that could enchant it to the first card the card host names in a graveyard, recording
     * those that moved as the ATTACH step; with no such card nothing moves.
     */
    private void attachToCard(GameData gameData, StackEntry entry, AttachSourceEquipmentToTargetCreatureEffect effect,
                              List<Permanent> attachments) {
        Card card = subjectResolutionService.locatedCards(gameData, entry, effect, effect.cardHost()).stream()
                .filter(located -> located.zone() == Zone.GRAVEYARD)
                .map(SubjectResolutionService.LocatedCard::card)
                .findFirst().orElse(null);
        if (card == null) {
            return;
        }
        List<EquipSupport.Attachment> legal = attachments.stream()
                .filter(attachment -> equipSupport.canAttachToGraveyardCard(gameData, attachment, card))
                .map(attachment -> new EquipSupport.Attachment(attachment, card.getId()))
                .toList();
        for (EquipSupport.Attachment pair : attachAndRecord(gameData, entry, legal)) {
            Permanent attachment = pair.attachment();
            gameLogService.append(gameData, GameLog.builder().ref(FaceDownVisibility.ref(gameData, attachment))
                    .text(" is now attached to ").card(card).text(" in a graveyard.").build());
        }
    }

    /**
     * Attaches each permanent the CHOOSE step chose for a host to that host: every pair still on the battlefield and
     * legal (CR 701.3a) is found first, then all of them are attached.
     */
    private void attachEachToItsHost(GameData gameData, StackEntry entry) {
        List<EquipSupport.Attachment> legal = new ArrayList<>();
        for (StepOutcome.Choice choice : entry.getResolutionResults().outcome(StepKind.CHOOSE).choices()) {
            if (choice.forId() == null) {
                continue;
            }
            Permanent attachment = gameQueryService.findPermanentById(gameData, choice.objectId());
            Permanent host = gameQueryService.findPermanentById(gameData, choice.forId());
            if (attachment != null && host != null && equipSupport.canAttach(gameData, attachment, host)) {
                legal.add(new EquipSupport.Attachment(attachment, host.getId()));
            }
        }
        for (EquipSupport.Attachment pair : attachAndRecord(gameData, entry, legal)) {
            Permanent attachment = pair.attachment();
            Permanent host = gameQueryService.findPermanentById(gameData, pair.hostId());
            gameLogService.append(gameData,
                    GameLog.cardTextCard(attachment.getCard(), " is now attached to ", host.getCard(), "."));
            log.info("Game {} - {} attached to {} via {}", gameData.id, attachment.getCard().getName(),
                    host.getId(), entry.getCard().getName());
        }
    }

    /**
     * Attaches the pairs, each already judged legal, as one event ({@link EquipSupport#attachTogether}) and records the
     * attachments that moved and their controllers as the ATTACH step; returns those that moved.
     */
    private List<EquipSupport.Attachment> attachAndRecord(GameData gameData, StackEntry entry,
                                                          List<EquipSupport.Attachment> legal) {
        List<EquipSupport.Attachment> attached = equipSupport.attachTogether(gameData, legal);
        List<Permanent> moved = attached.stream().map(EquipSupport.Attachment::attachment).toList();
        List<UUID> controllers = moved.stream().map(gameData::findControllerOf).filter(Objects::nonNull).toList();
        entry.recordStep(StepKind.ATTACH, moved.isEmpty() ? StepOutcome.NONE
                : StepOutcome.ofObjects(moved.stream().map(Permanent::getId).toList(), controllers));
        return attached;
    }

    private int findEffectIndex(StackEntry entry, CardEffect effect) {
        int directIndex = entry.getEffectsToResolve().indexOf(effect);
        if (directIndex >= 0) {
            return directIndex;
        }
        for (int i = 0; i < entry.getEffectsToResolve().size(); i++) {
            CardEffect parent = entry.getEffectsToResolve().get(i);
            if (parent instanceof ConditionalEffect conditional && conditional.wrapped() == effect) {
                return i;
            }
            if (parent instanceof MayEffect may
                    && (may.wrapped() == effect || may.elseEffect() == effect)) {
                return i;
            }
        }
        return -1;
    }
}
