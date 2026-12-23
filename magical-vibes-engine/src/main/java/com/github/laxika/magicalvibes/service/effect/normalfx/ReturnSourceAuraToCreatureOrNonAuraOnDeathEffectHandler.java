package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.condition.TargetPlayerIs;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.effect.ReturnSourceAuraToCreatureOrNonAuraOnDeathEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.aura.AuraAttachmentService;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class ReturnSourceAuraToCreatureOrNonAuraOnDeathEffectHandler implements NormalEffectHandlerBean {

    private final AuraAttachmentService auraAttachmentService;
    private final BattlefieldEntryService battlefieldEntryService;
    private final PermanentRemovalService permanentRemovalService;
    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final PlayerInputService playerInputService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ReturnSourceAuraToCreatureOrNonAuraOnDeathEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        // "That creature's controller": the triggering permanent's, as it last existed on the battlefield.
        UUID enchantedCreatureControllerId = gameQueryService.findTriggeringPermanentController(gameData, entry);
        UUID auraCardId = entry.getSourceObjectCardId();
        UUID auraControllerId = entry.getControllerId();
        Card auraCard = gameQueryService.findCardInGraveyardById(gameData, auraCardId);
        // An Aura that left the graveyard and came back is a new object (CR 400.7).
        if (auraCard != null && entry.sourceCardGraveyardEntryVersion() >= 0
                && gameData.graveyardEntryVersion(auraCardId) != entry.sourceCardGraveyardEntryVersion()) {
            auraCard = null;
        }
        if (auraCard == null) {
            gameLogService.append(gameData, GameLog.cardThen(entry.getCard(), "'s ability fizzles (card not in graveyard)."));
            return;
        }

        if (gameQueryService.isCardBlockedFromEnteringFromZone(gameData, auraCard, Zone.GRAVEYARD)) {
            gameLogService.append(gameData, GameLog.cardThen(auraCard,
                    " can't enter the battlefield and stays in the graveyard."));
            return;
        }
        List<UUID> validTargetIds = findLegalCreatureIds(gameData, auraCard, auraControllerId);
        permanentRemovalService.removeCardFromGraveyardById(gameData, auraCardId);

        if (validTargetIds.isEmpty()) {
            returnAsNonAura(gameData, auraCard, auraControllerId, enchantedCreatureControllerId);
        } else if (validTargetIds.size() == 1) {
            attachAura(gameData, auraCard, auraControllerId, validTargetIds.getFirst());
        } else {
            gameData.interaction.setPendingAuraCard(auraCard);
            gameData.interaction.setPendingAuraOwnerId(auraControllerId);
            playerInputService.beginPermanentChoice(gameData,
                    enchantedCreatureControllerId, validTargetIds, new PermanentChoiceContext.PendingAuraPlacement(),
                    "Choose a creature to attach " + auraCard.getName() + " to.");
        }
    }

    private List<UUID> findLegalCreatureIds(GameData gameData, Card auraCard, UUID auraControllerId) {
        List<UUID> validTargetIds = new ArrayList<>();
        for (UUID playerId : gameData.orderedPlayerIds) {
            List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
            if (battlefield == null) {
                continue;
            }
            for (Permanent permanent : battlefield) {
                if (gameQueryService.isCreature(gameData, permanent)
                        && auraAttachmentService.canEnchant(gameData, auraCard, auraControllerId, permanent)
                        && !gameQueryService.cantBeChosen(gameData, permanent)) {
                    validTargetIds.add(permanent.getId());
                }
            }
        }
        return validTargetIds;
    }

    private void attachAura(GameData gameData, Card auraCard, UUID auraControllerId, UUID targetId) {
        Permanent target = gameQueryService.findPermanentById(gameData, targetId);
        if (target == null) {
            return;
        }

        Permanent auraPermanent = new Permanent(auraCard, Zone.GRAVEYARD);
        auraPermanent.setAttachedTo(targetId);
        battlefieldEntryService.enterBattlefield(gameData, auraControllerId, auraPermanent);
        gameLogService.append(gameData, GameLog.builder().card(auraCard)
                .text(" returns to the battlefield attached to ").card(target.getCard())
                .text(" under " + gameData.playerIdToName.get(auraControllerId) + "'s control.").build());
    }

    private void returnAsNonAura(GameData gameData, Card auraCard, UUID auraControllerId, UUID damagedPlayerId) {
        Card copy = auraCard.createRuntimeCopy();
        List<CardSubtype> subtypes = new ArrayList<>(copy.getSubtypes());
        subtypes.remove(CardSubtype.AURA);
        copy.setSubtypes(subtypes);
        copy.clearRuntimeSpellTargets();
        copy.setCardText("At the beginning of that player's upkeep, this enchantment deals 1 damage to that player.");
        copy.freeze();

        Permanent enchantment = new Permanent(auraCard, Zone.GRAVEYARD);
        enchantment.setCard(copy);
        // "At the beginning of that player's upkeep, this enchantment deals 1 damage to that player": the player is
        // part of the trigger condition, and the effect reads the player whose upkeep it is.
        gameData.grantAbilityToPermanent(auraCard.getName(), null, auraControllerId,
                new TriggeredAbility(Triggers.upkeep(ActivePlayer.ANY),
                TriggerOptions.DEFAULT.withEventCondition(new TargetPlayerIs(damagedPlayerId)),
                DealDamageEffect.to(Subjects.triggeringPlayer(), 1)), enchantment.getId(),
                Duration.PERMANENT);
        battlefieldEntryService.enterBattlefield(gameData, auraControllerId, enchantment);

        gameLogService.append(gameData, GameLog.cardThen(copy,
                " returns to the battlefield as a non-Aura enchantment under "
                        + gameData.playerIdToName.get(auraControllerId) + "'s control."));
        log.info("Game {} - {} returns as a non-Aura enchantment", gameData.id, auraCard.getName());
    }
}
