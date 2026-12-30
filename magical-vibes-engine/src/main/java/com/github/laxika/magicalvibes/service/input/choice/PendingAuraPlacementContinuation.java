package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.BattlefieldEntryRequest;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.effect.ControlEnchantedCreatureEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.ReturnCardFromGraveyardEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.aura.AuraAttachmentService;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryService;
import com.github.laxika.magicalvibes.service.battlefield.CreatureControlService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.normalfx.EquipSupport;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.UUID;

/**
 * What an Aura (or Equipment) an effect puts onto the battlefield enchants or is attached to, chosen as it enters
 * (CR 303.4f): a permanent, or a player for an Aura that can enchant one. The Aura, and how it enters (under whose
 * control, with which counters), are the interaction state's pending Aura fields; the
 * answer is checked against them before they are taken, so a choice the Aura can no longer enchant is refused, the
 * prompt stays and the fields with it. The Aura enters attached to the choice (a control Aura takes control of the
 * creature) and the answer ends with {@link Epilogue#FINISH}, which resumes the resolution that put it
 * onto the battlefield.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PendingAuraPlacementContinuation
        implements PermanentChoiceContinuation<PermanentChoiceContext.PendingAuraPlacement> {

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final AuraAttachmentService auraAttachmentService;
    private final EquipSupport equipSupport;
    private final BattlefieldEntryService battlefieldEntryService;
    private final CreatureControlService creatureControlService;

    @Override
    public Set<Class<? extends PermanentChoiceContext.PendingAuraPlacement>> contextTypes() {
        return Set.of(PermanentChoiceContext.PendingAuraPlacement.class);
    }

    /**
     * Refuses a choice the pending Aura can't be put onto the battlefield attached to, changing nothing: no Aura is
     * pending, the chosen permanent is gone, or the Aura can't enchant (the Equipment can't be attached to) it.
     */
    @Override
    public void validate(GameData gameData, Player player, PermanentChoiceContext.PendingAuraPlacement context,
                         UUID permanentId) {
        Card auraCard = gameData.interaction.pendingAuraCard();
        if (auraCard == null) {
            throw new IllegalStateException("No Aura is waiting to be put onto the battlefield");
        }
        UUID auraOwnerId = gameData.interaction.pendingAuraOwnerId();
        UUID auraControllerId = auraOwnerId != null ? auraOwnerId : player.getId();
        if (auraAttachmentService.enchantsGraveyardCard(auraCard)) {
            if (auraAttachmentService.enchantableObjects(gameData, auraCard, auraControllerId).graveyardCards().stream()
                    .noneMatch(card -> card.getId().equals(permanentId))) {
                throw new IllegalStateException("Aura cannot enchant that card");
            }
            return;
        }
        Permanent enchantTarget = gameQueryService.findPermanentById(gameData, permanentId);
        boolean playerTarget = gameData.playerIds.contains(permanentId);
        if (enchantTarget == null && !playerTarget) {
            throw new IllegalStateException("Target permanent no longer exists");
        }
        if (playerTarget) {
            if (!auraAttachmentService.canEnchantPlayer(gameData, auraCard, auraControllerId, permanentId)) {
                throw new IllegalStateException("Aura cannot enchant that player");
            }
        } else if (auraCard.isAura()
                && !auraAttachmentService.canEnchant(gameData, auraCard, auraControllerId, enchantTarget)) {
            throw new IllegalStateException("Aura cannot enchant that permanent");
        } else if (auraCard.getSubtypes().contains(CardSubtype.EQUIPMENT)
                && !equipSupport.canAttachEquipment(gameData, new Permanent(auraCard), enchantTarget)) {
            throw new IllegalStateException("Equipment cannot attach to that permanent");
        }
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, PermanentChoiceContext.PendingAuraPlacement context,
                          UUID permanentId) {
        Card auraCard = gameData.interaction.consumePendingAuraCard();
        Card auraOriginalCard = gameData.interaction.consumePendingAuraOriginalCard();
        BattlefieldEntryRequest pausedEntry = gameData.interaction.consumePendingAuraEntryRequest();
        UUID auraOwnerId = gameData.interaction.consumePendingAuraOwnerId();
        // If an explicit aura owner was set (e.g. Necrotic Plague), use it instead of the chooser
        UUID auraControllerId = auraOwnerId != null ? auraOwnerId : player.getId();
        ReturnCardFromGraveyardEffect auraGraveyardReturn = gameData.interaction.consumePendingAuraGraveyardReturn();
        Permanent enchantTarget = gameQueryService.findPermanentById(gameData, permanentId);

        Permanent auraPerm = pausedEntry != null ? pausedEntry.permanent()
                : new Permanent(auraOriginalCard != null ? auraOriginalCard : auraCard);
        auraPerm.setCard(auraCard);
        auraPerm.setAttachedTo(permanentId);
        if (auraGraveyardReturn != null && auraGraveyardReturn.enterTapped()) {
            auraPerm.tap();
        }
        if (auraGraveyardReturn != null) {
            // The return's counters are put on it as it enters, with its other entry counters (CR 122.6).
            if (auraGraveyardReturn.enterWithCounter() != null && auraGraveyardReturn.enterWithCounterCount() > 0) {
                auraPerm.enterWithCounters(auraGraveyardReturn.enterWithCounter(),
                        auraGraveyardReturn.enterWithCounterCount());
            }
        }
        if (pausedEntry != null) {
            battlefieldEntryService.resumeEntry(gameData, pausedEntry);
        } else {
            battlefieldEntryService.putPermanentOntoBattlefield(gameData, auraControllerId, auraPerm);
        }
        battlefieldEntryService.handleCreatureEnteredBattlefield(gameData, auraControllerId, auraCard, null, false);
        equipSupport.notifyEquipmentAttached(gameData, auraPerm, null);
        boolean hasControlEffect = enchantTarget != null && auraCard.getStaticEffects().stream()
                .anyMatch(e -> e instanceof ControlEnchantedCreatureEffect);
        if (hasControlEffect) {
            boolean monarchBound = auraCard.getStaticEffects().stream()
                    .anyMatch(e -> e instanceof ControlEnchantedCreatureEffect control
                            && control.controlledByMonarch());
            if (!monarchBound) {
                creatureControlService.applyControlEffect(gameData, auraControllerId, enchantTarget,
                        new ControlEnchantedCreatureEffect(), Duration.WHILE_ATTACHED,
                        auraPerm.getId(), auraCard.getName());
            } else if (gameData.monarchPlayerId != null) {
                creatureControlService.applyControlEffect(gameData, gameData.monarchPlayerId, enchantTarget,
                        new ControlEnchantedCreatureEffect(true), Duration.WHILE_ATTACHED,
                        auraPerm.getId(), auraCard.getName());
            }
        }

        String playerName = gameData.playerIdToName.get(auraControllerId);
        
        GameLog.Builder logBuilder = GameLog.builder().card(auraCard)
                .text(" enters the battlefield attached to ");
        if (enchantTarget != null) {
            logBuilder.card(enchantTarget.getCard());
        } else {
            logBuilder.text(gameData.playerIdToName.get(permanentId));
        }
        gameLogService.append(gameData, logBuilder.text(" under " + playerName + "'s control.").build());
        log.info("Game {} - {} puts {} onto battlefield attached to {}",
                gameData.id, playerName, auraCard.getName(),
                enchantTarget != null ? enchantTarget.getCard().getName() : gameData.playerIdToName.get(permanentId));

        // Aura placements are begun by normalfx handlers mid-resolution — the epilogue resumes the
        // parked entry.
        return Epilogue.FINISH;
    }
}
