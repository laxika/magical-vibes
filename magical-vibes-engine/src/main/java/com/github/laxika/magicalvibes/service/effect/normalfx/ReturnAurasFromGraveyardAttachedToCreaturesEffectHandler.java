package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.CardChoiceContext;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.action.DelayedPermanentAction;
import com.github.laxika.magicalvibes.model.action.DelayedPermanentActionKind;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnAurasFromGraveyardAttachedToCreaturesEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.aura.AuraAttachmentService;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryBatchSupport;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryService;
import com.github.laxika.magicalvibes.service.battlefield.CreatureControlService;
import com.github.laxika.magicalvibes.service.battlefield.DelayedPermanentActions;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.input.choice.Epilogue;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class ReturnAurasFromGraveyardAttachedToCreaturesEffectHandler implements ChosenCardsEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final AuraAttachmentService auraAttachmentService;
    private final BattlefieldEntryService battlefieldEntryService;
    private final BattlefieldEntryBatchSupport battlefieldEntryBatchSupport;
    private final CreatureControlService creatureControlService;
    private final PermanentRemovalService permanentRemovalService;
    private final GameLogService gameLogService;
    private final PlayerInputService playerInputService;
    private final InteractionHandlerRegistry interactionHandlerRegistry;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ReturnAurasFromGraveyardAttachedToCreaturesEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        UUID controllerId = entry.getControllerId();
        List<Card> eligible = gameData.playerGraveyards.getOrDefault(controllerId, List.of()).stream()
                .filter(Card::isAura)
                .filter(card -> !gameQueryService.isCardBlockedFromEnteringFromZone(gameData, card, Zone.GRAVEYARD))
                .filter(card -> !legalCreatureIds(gameData, controllerId, card).isEmpty())
                .toList();
        if (eligible.isEmpty()) {
            return;
        }

        interactionHandlerRegistry.begin(gameData, PendingInteraction.CardPick.upTo(eligible.size(), controllerId,
                eligible, GameText.plain("Choose any number of Auras to return attached to creatures you control."),
                new CardChoiceContext.ForEffect(effect)));
    }

    @Override
    public Epilogue completeCards(GameData gameData, StackEntry entry, Player player, CardEffect effect,
                                  List<Card> cards) {
        continueWithNextAura(gameData, player.getId(), cards.stream().map(Card::getId).toList(), List.of(), List.of());
        return Epilogue.FINISH;
    }

    /**
     * The creature chosen for one returned Aura: noted when still legal, then the next Aura's creature is asked for,
     * or every noted Aura returns attached. The caller ends the answer.
     */
    public void completeCreatureChoice(GameData gameData, UUID targetId,
                                       PermanentChoiceContext.AttachReturnedAuraToCreature context) {
        Card auraCard = findGraveyardCard(gameData, context.controllerId(), context.auraCardId());
        Permanent target = gameQueryService.findPermanentById(gameData, targetId);
        List<UUID> placedAuras = new ArrayList<>(context.placedAuraCardIds());
        List<UUID> placedCreatures = new ArrayList<>(context.placedCreatureIds());
        if (auraCard != null && target != null
                && legalCreatureIds(gameData, context.controllerId(), auraCard).contains(targetId)) {
            placedAuras.add(auraCard.getId());
            placedCreatures.add(target.getId());
        }
        continueWithNextAura(gameData, context.controllerId(), context.remainingAuraCardIds(),
                placedAuras, placedCreatures);
    }

    /**
     * Chooses a creature for each selected Aura against the battlefield as it is now, then returns
     * them all at once: an Aura that gives protection must not stop a later one from being attached.
     */
    private void continueWithNextAura(GameData gameData, UUID controllerId, List<UUID> auraCardIds,
                                      List<UUID> placedAuraCardIds, List<UUID> placedCreatureIds) {
        List<UUID> placedAuras = new ArrayList<>(placedAuraCardIds);
        List<UUID> placedCreatures = new ArrayList<>(placedCreatureIds);
        for (int i = 0; i < auraCardIds.size(); i++) {
            UUID auraCardId = auraCardIds.get(i);
            Card auraCard = findGraveyardCard(gameData, controllerId, auraCardId);
            if (auraCard == null) {
                continue;
            }

            List<UUID> targetIds = legalCreatureIds(gameData, controllerId, auraCard);
            if (targetIds.isEmpty()) {
                continue;
            }

            List<UUID> remaining = new ArrayList<>(auraCardIds.subList(i + 1, auraCardIds.size()));
            if (targetIds.size() == 1) {
                placedAuras.add(auraCardId);
                placedCreatures.add(targetIds.getFirst());
                continue;
            }

            playerInputService.beginRulePermanentChoice(gameData, controllerId, targetIds,
                    new PermanentChoiceContext.AttachReturnedAuraToCreature(
                            controllerId, auraCardId, remaining, placedAuras, placedCreatures),
                    "Choose a creature you control to attach " + auraCard.getName() + " to.");
            return;
        }
        List<Permanent> entered = new ArrayList<>();
        for (int i = 0; i < placedAuras.size(); i++) {
            Card auraCard = findGraveyardCard(gameData, controllerId, placedAuras.get(i));
            Permanent target = gameQueryService.findPermanentById(gameData, placedCreatures.get(i));
            if (auraCard != null) {
                returnAuraAttachedTo(gameData, controllerId, auraCard, target, entered);
            }
        }
        battlefieldEntryBatchSupport.processEntries(gameData, entered);
    }

    private void returnAuraAttachedTo(GameData gameData, UUID controllerId, Card auraCard,
                                      Permanent target, List<Permanent> entered) {
        if (target == null || gameQueryService.isCardBlockedFromEnteringFromZone(gameData, auraCard, Zone.GRAVEYARD)) {
            return;
        }
        permanentRemovalService.removeCardFromGraveyardById(gameData, auraCard.getId());

        Permanent aura = new Permanent(auraCard, Zone.GRAVEYARD);
        aura.setAttachedTo(target.getId());
        aura.setExileIfLeavesBattlefield(true);
        battlefieldEntryService.putPermanentOntoBattlefield(gameData, controllerId, aura);

        if (gameQueryService.findPermanentById(gameData, aura.getId()) == null) {
            return;
        }
        entered.add(aura);
        // One delayed trigger of the returning ability exiles all of its Auras at its controller's next end step.
        StackEntry resolvingEntry = gameData.pendingEffectResolutionEntry;
        Card delayedTriggerSource = resolvingEntry != null && resolvingEntry.getCard() != null
                ? resolvingEntry.getCard() : auraCard;
        DelayedPermanentActions.schedule(gameData, controllerId, delayedTriggerSource, null,
                new DelayedPermanentAction(aura.getId(), DelayedPermanentActionKind.EXILE_AT_END_STEP),
                ActivePlayer.YOU);
        creatureControlService.reconcileControl(gameData);
        gameLogService.append(gameData, GameLog.builder()
                .card(auraCard)
                .text(" enters the battlefield attached to ")
                .card(target.getCard())
                .text(".")
                .build());
        log.info("Game {} - {} returns from graveyard attached to {}", gameData.id,
                auraCard.getName(), target.getCard().getName());
    }

    private List<UUID> legalCreatureIds(GameData gameData, UUID controllerId, Card auraCard) {
        List<UUID> ids = new ArrayList<>();
        for (Permanent permanent : gameData.playerBattlefields.getOrDefault(controllerId, List.of())) {
            if (gameQueryService.isCreature(gameData, permanent)
                    && auraAttachmentService.canEnchant(gameData, auraCard, controllerId, permanent)) {
                ids.add(permanent.getId());
            }
        }
        return ids;
    }

    private Card findGraveyardCard(GameData gameData, UUID controllerId, UUID cardId) {
        return gameData.playerGraveyards.getOrDefault(controllerId, List.of()).stream()
                .filter(card -> card.getId().equals(cardId))
                .findFirst()
                .orElse(null);
    }
}
