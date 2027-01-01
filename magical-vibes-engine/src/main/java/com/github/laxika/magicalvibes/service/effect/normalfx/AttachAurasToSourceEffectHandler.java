package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardChoiceContext;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.AttachAurasToSourceEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.aura.AuraAttachmentService;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryBatchSupport;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryService;
import com.github.laxika.magicalvibes.service.battlefield.CreatureControlService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import com.github.laxika.magicalvibes.service.input.choice.Epilogue;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Resolves {@link AttachAurasToSourceEffect}: the controller picks eligible attachments out of one
 * pool and each pick is attached to the source permanent.
 *
 * <p>Only Auras that could legally enchant the source are offered, so no pick can fail to move
 * (CR 701.3a). Auras already attached to the source aren't offered: attaching something to what
 * it's already attached to does nothing (CR 701.3b).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AttachAurasToSourceEffectHandler implements ChosenCardsEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final AuraAttachmentService auraAttachmentService;
    private final BattlefieldEntryService battlefieldEntryService;
    private final BattlefieldEntryBatchSupport battlefieldEntryBatchSupport;
    private final CreatureControlService creatureControlService;
    private final GraveyardService graveyardService;
    private final EquipSupport equipSupport;
    private final SubjectResolutionService subjectResolutionService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return AttachAurasToSourceEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        AttachAurasToSourceEffect auraEffect = (AttachAurasToSourceEffect) effect;
        UUID hostId;
        if (auraEffect.host() instanceof PermanentSubject.Source) {
            hostId = entry.getSourcePermanentId();
        } else {
            List<UUID> hostIds = subjectResolutionService.permanentIds(gameData, entry, effect, auraEffect.host());
            if (hostIds.size() > 1) {
                entry.insertEffectsToResolve(entry.getResolvingEffectIndex() + 1, hostIds.stream()
                        .<CardEffect>map(id -> attachingTo(auraEffect, id)).toList());
                return;
            }
            if (hostIds.isEmpty()) {
                return;
            }
            hostId = hostIds.getFirst();
        }
        Permanent host = gameQueryService.findPermanentById(gameData, hostId);
        if (host == null && !auraEffect.includeEquipment()) {
            return;
        }

        UUID controllerId = entry.getControllerId();
        List<Card> choosable = choosableAttachments(gameData, host, controllerId,
                auraEffect.includeBattlefield(), auraEffect.includeEquipment());
        if (choosable.isEmpty()) {
            gameLogService.append(gameData,
                    GameLog.cardThen(entry.getCard(), " has no "
                            + (auraEffect.includeEquipment() ? "Auras or Equipment" : "Auras")
                            + " it could gain."));
            return;
        }

        interactionHandlerRegistry.begin(gameData, PendingInteraction.CardPick.upTo(auraEffect.maxCount(), controllerId,
                choosable, prompt(gameData, entry, auraEffect, choosable.size()),
                new CardChoiceContext.ForEffect(attachingTo(auraEffect, hostId))));
    }

    /** {@code effect} for the one host {@code hostId}; {@code null} for a source permanent the entry doesn't have. */
    private static AttachAurasToSourceEffect attachingTo(AttachAurasToSourceEffect effect, UUID hostId) {
        return new AttachAurasToSourceEffect(effect.includeBattlefield(), effect.maxCount(), effect.includeEquipment(),
                hostId == null ? effect.host() : Subjects.named(hostId));
    }

    private static GameText prompt(GameData gameData, StackEntry entry, AttachAurasToSourceEffect effect, int offered) {
        String what = Math.min(effect.maxCount(), offered) == 1
                ? "Choose " + (effect.includeEquipment() ? "an Aura or Equipment" : "an Aura")
                : "Choose any number of " + (effect.includeEquipment() ? "Auras or Equipment" : "Auras");
        return GameText.builder().text(what + " to attach to ").ref(FaceDownVisibility.ref(gameData, entry))
                .text(".").build();
    }

    /**
     * Move every chosen attachment onto the host: battlefield attachments are reattached, while
     * graveyard and hand cards enter the battlefield already attached. All of them are attached by one
     * instruction (CR 608.2f), so each is judged before any moves: protection one of them grants the
     * host doesn't stop another.
     */
    @Override
    public Epilogue completeCards(GameData gameData, StackEntry entry, Player player, CardEffect effect,
                                  List<Card> cards) {
        AttachAurasToSourceEffect auraEffect = (AttachAurasToSourceEffect) effect;
        Permanent host = gameQueryService.findPermanentById(gameData,
                auraEffect.host() instanceof PermanentSubject.Named named ? named.permanentId() : null);
        if (host == null && !auraEffect.includeEquipment()) {
            return Epilogue.FINISH;
        }

        UUID controllerId = player.getId();
        List<EquipSupport.Attachment> reattached = new ArrayList<>();
        List<UUID> enteringIds = new ArrayList<>();
        for (Card card : cards) {
            UUID cardId = card.getId();
            Permanent attachment = findAttachmentPermanent(gameData, cardId);
            if (attachment == null) {
                if (canEnterAttached(gameData, host, controllerId, cardId)) {
                    enteringIds.add(cardId);
                }
            } else if (host != null && canAttach(gameData, attachment,
                    gameQueryService.findPermanentController(gameData, attachment.getId()), host)) {
                reattached.add(new EquipSupport.Attachment(attachment, host.getId()));
            }
        }
        for (EquipSupport.Attachment moved : equipSupport.attachTogether(gameData, reattached)) {
            gameLogService.append(gameData,
                    GameLog.cardTextCard(moved.attachment().getCard(), " is now attached to ", host.getCard(), "."));
            log.info("Game {} - {} reattached to {}", gameData.id, moved.attachment().getCard().getName(),
                    host.getCard().getName());
        }
        boolean movedAny = false;
        List<Permanent> entered = new ArrayList<>();
        graveyardService.beginGraveyardLeaveBatch(gameData);
        try {
            for (UUID cardId : enteringIds) {
                movedAny |= attachFromGraveyard(gameData, host, controllerId, cardId, entered)
                        || attachFromHand(gameData, host, controllerId, cardId, entered);
            }
        } finally {
            graveyardService.endGraveyardLeaveBatch(gameData);
        }

        if (movedAny && host != null) {
            // A control Aura (e.g. Control Magic) that entered grants control of the host to its controller.
            creatureControlService.recomputeControl(gameData, host);
        }
        battlefieldEntryBatchSupport.processEntries(gameData, entered);
        return Epilogue.FINISH;
    }

    /** The cards that could attach to the host, in battlefield, graveyard and hand order. */
    private List<Card> choosableAttachments(GameData gameData, Permanent host, UUID controllerId,
            boolean includeBattlefield, boolean includeEquipment) {
        List<Card> choosable = new ArrayList<>();
        if (includeBattlefield && host != null) {
            gameData.forEachPermanent((playerId, permanent) -> {
                if ((!permanent.getCard().isAura()
                        && !(includeEquipment && isEquipment(permanent.getCard())))
                        || host.getId().equals(permanent.getAttachedTo())) {
                    return;
                }
                UUID attachmentControllerId = gameQueryService.findPermanentController(gameData, permanent.getId());
                if (canAttach(gameData, permanent, attachmentControllerId, host)) {
                    choosable.add(permanent.getCard());
                }
            });
        }
        addEnchantableCards(gameData, host, controllerId,
                gameData.playerGraveyards.getOrDefault(controllerId, List.of()), Zone.GRAVEYARD, choosable,
                includeEquipment);
        addEnchantableCards(gameData, host, controllerId,
                gameData.playerHands.getOrDefault(controllerId, List.of()), Zone.HAND, choosable, includeEquipment);
        return choosable;
    }

    private void addEnchantableCards(GameData gameData, Permanent host, UUID controllerId,
            List<Card> cards, Zone origin, List<Card> choosable, boolean includeEquipment) {
        for (Card card : cards) {
            if (gameQueryService.isCardBlockedFromEnteringFromZone(gameData, card, origin)) {
                continue;
            }
            if ((host != null && card.isAura() && auraAttachmentService.canEnchant(gameData, card, controllerId, host))
                    || (includeEquipment && isEquipment(card)
                    && (host == null || equipSupport.canAttachEquipment(gameData, new Permanent(card), host)))) {
                choosable.add(card);
            }
        }
    }

    /** Whether the card is in the controller's graveyard or hand and could enter attached to the host. */
    private boolean canEnterAttached(GameData gameData, Permanent host, UUID controllerId, UUID cardId) {
        Card card = findCard(gameData.playerGraveyards.get(controllerId), cardId);
        if (card == null) {
            card = findCard(gameData.playerHands.get(controllerId), cardId);
        }
        return card != null && (host != null || isEquipment(card))
                && (!card.isAura() || auraAttachmentService.canEnchant(gameData, card, controllerId, host));
    }

    private boolean attachFromGraveyard(GameData gameData, Permanent host, UUID controllerId, UUID cardId,
                                        List<Permanent> entered) {
        List<Card> graveyard = gameData.playerGraveyards.get(controllerId);
        Card card = findCard(graveyard, cardId);
        if (card == null) {
            return false;
        }
        graveyardService.beginGraveyardLeaveBatch(gameData);
        try {
            graveyard.remove(card);
            graveyardService.notifyCardsLeftGraveyard(gameData, controllerId, card);
            putAttachmentOntoBattlefieldAttached(gameData, host, controllerId, card, "graveyard", Zone.GRAVEYARD, entered);
        } finally {
            graveyardService.endGraveyardLeaveBatch(gameData);
        }
        return true;
    }

    private boolean attachFromHand(GameData gameData, Permanent host, UUID controllerId, UUID cardId,
                                   List<Permanent> entered) {
        List<Card> hand = gameData.playerHands.get(controllerId);
        Card card = findCard(hand, cardId);
        if (card == null) {
            return false;
        }
        hand.remove(card);
        putAttachmentOntoBattlefieldAttached(gameData, host, controllerId, card, "hand", Zone.HAND, entered);
        return true;
    }

    private void putAttachmentOntoBattlefieldAttached(GameData gameData, Permanent host, UUID controllerId,
            Card card, String zoneName, Zone origin, List<Permanent> entered) {
        Permanent attachment = new Permanent(card, origin);
        attachment.setAttachedTo(host == null ? null : host.getId());
        if (origin == Zone.GRAVEYARD) {
            attachment.setEnteredFromGraveyardOwnerId(controllerId);
        }
        battlefieldEntryService.putPermanentOntoBattlefield(gameData, controllerId, attachment);
        entered.add(attachment);
        if (host != null && isEquipment(card) && gameQueryService.findPermanentById(gameData, attachment.getId()) != null) {
            equipSupport.notifyEquipmentAttached(gameData, attachment, null);
        }
        if (host == null) {
            gameLogService.append(gameData, GameLog.cardThen(card, " enters from " + zoneName + "."));
            return;
        }
        gameLogService.append(gameData, GameLog.builder()
                .card(card)
                .text(" enters from " + zoneName + " attached to ")
                .card(host.getCard())
                .text(".")
                .build());
        log.info("Game {} - {} enters from {} attached to {}", gameData.id, card.getName(), zoneName,
                host.getCard().getName());
    }

    private Permanent findAttachmentPermanent(GameData gameData, UUID cardId) {
        List<Permanent> found = new ArrayList<>();
        gameData.forEachPermanent((playerId, permanent) -> {
            if (permanent.getCard().getId().equals(cardId)) {
                found.add(permanent);
            }
        });
        return found.isEmpty() ? null : found.getFirst();
    }

    private boolean canAttach(GameData gameData, Permanent attachment, UUID attachmentControllerId,
            Permanent host) {
        if (attachment.getCard().isAura()) {
            return auraAttachmentService.canEnchant(gameData, attachment.getCard(), attachmentControllerId, host);
        }
        return isEquipment(attachment.getCard())
                && equipSupport.canAttachEquipment(gameData, attachment, host);
    }

    private boolean isEquipment(Card card) {
        return card.getSubtypes().contains(CardSubtype.EQUIPMENT);
    }

    private Card findCard(List<Card> cards, UUID cardId) {
        if (cards == null) {
            return null;
        }
        return cards.stream().filter(c -> c.getId().equals(cardId)).findFirst().orElse(null);
    }
}
