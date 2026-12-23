package com.github.laxika.magicalvibes.service.effect.turnup;

import com.github.laxika.magicalvibes.model.rules.AttachmentEvent;
import com.github.laxika.magicalvibes.model.Ability;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.effect.PowerToughnessFormChoiceEffect;
import com.github.laxika.magicalvibes.model.effect.TurnFaceUpCopyEffect;
import com.github.laxika.magicalvibes.model.effect.TurnFaceUpAttachAuraEffect;
import com.github.laxika.magicalvibes.model.effect.TurnFaceUpReplacementEffect;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.aura.AuraAttachmentService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentCopierService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.ConditionEvaluationService;
import com.github.laxika.magicalvibes.service.effect.normalfx.PermanentCounterSupport;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.rules.PermanentChange;
import com.github.laxika.magicalvibes.model.rules.PermanentChangeEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TurnFaceUpCopyService {

    private final GameQueryService gameQueryService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final PlayerInputService playerInputService;
    private final PermanentCopierService permanentCopierService;
    private final GameLogService gameLogService;
    private final ConditionEvaluationService conditionEvaluationService;
    private final PermanentCounterSupport permanentCounterSupport;
    private final AmountEvaluationService amountEvaluationService;
    private final AuraAttachmentService auraAttachmentService;

    public void turnFaceUpWithoutCost(GameData gameData, Permanent permanent) {
        UUID controllerId = gameQueryService.findPermanentController(gameData, permanent.getId());
        if (controllerId == null) {
            return;
        }

        Card physicalCard = permanent.getOriginalCard();
        if (physicalCard.hasType(CardType.INSTANT) || physicalCard.hasType(CardType.SORCERY)) {
            gameLogService.appendRevealing(gameData, GameLog.textCardText(
                    gameData.playerIdToName.get(controllerId) + " reveals ", physicalCard,
                    " and leaves it face down."));
            return;
        }
        permanent.turnFaceUp();
        // An effect that turns up a creature that "has not been turned face up" is over for it (Illusionary Mask).
        permanent.setTurnsFaceUpOnDamageOrTap(false);
        applyTurnFaceUpReplacements(gameData, controllerId, permanent, false, 0);
        if (prepareChoice(gameData, permanent, controllerId, false)) {
            return;
        }
        finishTurnFaceUp(gameData, controllerId, permanent.getId());
    }

    /**
     * Begins the choice of what {@code source}, being turned face up, copies or enchants, if it has one;
     * {@code paidTurnFaceUpCost} says whether its turn-face-up cost was paid. It has none when it has no abilities once
     * it is face up (Humility): an "as this is turned face up" ability applies only if the permanent would have it then
     * (CR 708.11).
     *
     * @return whether a choice began
     */
    public boolean prepareChoice(GameData gameData, Permanent source, UUID controllerId,
                                 boolean paidTurnFaceUpCost) {
        if (gameQueryService.hasLostPrintedAbilities(gameData, source)) {
            return false;
        }
        if (source.getCard().getStaticEffects().stream()
                .anyMatch(TurnFaceUpAttachAuraEffect.class::isInstance)) {
            List<UUID> hosts = new ArrayList<>();
            gameData.forEachPermanent((ignored, permanent) -> {
                if (!permanent.getId().equals(source.getId())
                        && !gameQueryService.cantBeChosen(gameData, permanent)
                        && auraAttachmentService.canEnchant(gameData, source.getCard(), controllerId, permanent)) {
                    hosts.add(permanent.getId());
                }
            });
            if (hosts.isEmpty()) {
                return false;
            }
            gameData.interaction.setPermanentChoiceContext(
                    new PermanentChoiceContext.TurnFaceUpCopy(source.getId(), controllerId, paidTurnFaceUpCost));
            playerInputService.beginAnyTargetChoice(gameData, controllerId, hosts, List.of(controllerId),
                    "Choose a creature to enchant, or choose yourself not to attach this Aura.");
            return true;
        }
        TurnFaceUpCopyEffect effect = findCopyEffect(source.getCard());
        if (effect == null) {
            return preparePowerToughnessChoice(gameData, source, controllerId);
        }

        FilterContext filterContext = FilterContext.of(gameData).withSourceControllerId(controllerId);
        List<UUID> validTargets = new ArrayList<>();
        gameData.forEachPermanent((ignored, permanent) -> {
            if (!permanent.getId().equals(source.getId())
                    && !gameQueryService.cantBeChosen(gameData, permanent)
                    && predicateEvaluationService.matchesPermanentPredicate(
                    permanent, effect.filter(), filterContext)) {
                validTargets.add(permanent.getId());
            }
        });
        if (validTargets.isEmpty()) {
            return preparePowerToughnessChoice(gameData, source, controllerId);
        }

        gameData.interaction.setPermanentChoiceContext(
                new PermanentChoiceContext.TurnFaceUpCopy(source.getId(), controllerId, paidTurnFaceUpCost));
        playerInputService.beginAnyTargetChoice(gameData, controllerId, validTargets, List.of(controllerId),
                "Choose another creature to copy, or choose yourself not to copy.");
        return true;
    }

    /**
     * Completes the choice {@link #prepareChoice} began with {@code chosenId}; {@code paidTurnFaceUpCost} says whether
     * the turn-face-up cost was paid. Nothing happens when the permanent is gone. The caller ends the answer.
     */
    public void completeChoice(GameData gameData, UUID sourcePermanentId, UUID controllerId, UUID chosenId,
                               boolean paidTurnFaceUpCost) {
        Permanent source = gameQueryService.findPermanentById(gameData, sourcePermanentId);
        if (source == null) {
            return;
        }

        if (controllerId != null && !controllerId.equals(chosenId)) {
            Permanent target = gameQueryService.findPermanentById(gameData, chosenId);
            if (target != null && source.getCard().getStaticEffects().stream()
                    .anyMatch(TurnFaceUpAttachAuraEffect.class::isInstance)
                    && auraAttachmentService.canEnchant(gameData, source.getCard(), controllerId, target)) {
                source.setAttachedTo(target.getId());
                source.setTimestamp(gameData.nextTimestamp());
                gameData.rulesEvents.occur(new AttachmentEvent.AuraAttached(source, target.getId()));
            }
            TurnFaceUpCopyEffect effect = findCopyEffect(source.getCard());
            if (target != null && effect != null && gameQueryService.isCreature(gameData, target)) {
                permanentCopierService.applyCloneCopy(source, target, null, null);
                addSourceCopyException(source, effect);
                // The copied creature's "as this is turned face up" replacement applies to the
                // permanent still being turned face up (Hooded Hydra copied by Vesuvan Shapeshifter).
                applyTurnFaceUpReplacements(gameData, controllerId, source, paidTurnFaceUpCost, 0);
                gameLogService.append(gameData,
                        GameLog.builder().ref(FaceDownVisibility.ref(gameData, source)).text(" becomes a copy of ")
                        .card(target.getCard()).text(".").build());
            }
        }

        if (preparePowerToughnessChoice(gameData, source, controllerId)) {
            return;
        }
        finishTurnFaceUp(gameData, controllerId, sourcePermanentId);
    }

    /**
     * Logs that the permanent {@code sourcePermanentId} is turned face up and fires that event, once its copy or form
     * choice is made; nothing happens when it is gone. The caller ends the answer.
     */
    public void finishTurnFaceUp(GameData gameData, UUID controllerId, UUID sourcePermanentId) {
        Permanent source = gameQueryService.findPermanentById(gameData, sourcePermanentId);
        if (source == null) {
            return;
        }

        gameLogService.append(gameData, GameLog.cardThen(source.getCard(), " is turned face up."));
        turnedFaceUp(gameData, source, controllerId, 0);
    }

    /**
     * {@code permanent} was turned face up, its "as this is turned face up" replacements applied (CR 614.1e): a rules
     * event, which the trigger pipeline matches to "when this is turned face up" and "whenever a permanent you control
     * is turned face up" abilities.
     *
     * @param xValue the X paid to turn it face up, or 0
     */
    public void turnedFaceUp(GameData gameData, Permanent permanent, UUID controllerId, int xValue) {
        gameData.rulesEvents.emit(new PermanentChangeEvent(PermanentChange.TURNED_FACE_UP, new Permanent(permanent),
                controllerId, xValue));
    }

    /**
     * Puts the counters {@code permanent}'s "as this is turned face up" abilities give it as it is being turned face up
     * (CR 614.1e), none when it has no abilities once it is face up (CR 708.11).
     *
     * @param paidTurnFaceUpCost whether its turn-face-up cost was paid
     * @param xValue             the X paid to turn it face up, or 0
     */
    public void applyTurnFaceUpReplacements(GameData gameData, UUID controllerId, Permanent permanent,
                                            boolean paidTurnFaceUpCost, int xValue) {
        List<TurnFaceUpReplacementEffect> replacements = permanent.getCard()
                .getStaticEffects().stream()
                .filter(TurnFaceUpReplacementEffect.class::isInstance)
                .map(TurnFaceUpReplacementEffect.class::cast)
                .toList();
        if (replacements.isEmpty() || gameQueryService.hasLostPrintedAbilities(gameData, permanent)) {
            return;
        }
        for (TurnFaceUpReplacementEffect replacement : replacements) {
            if (!paidTurnFaceUpCost && !replacement.appliesWithoutPayingCost()) {
                continue;
            }
            int counterCount = amountEvaluationService.evaluate(gameData, replacement.counterAmount(),
                    AmountContext.forEnteringPermanent(controllerId, permanent, xValue));
            permanentCounterSupport.placeCounterOnPermanent(
                    gameData, null, permanent, replacement.counterType(), counterCount);
        }
    }

    private void addSourceCopyException(Permanent source, TurnFaceUpCopyEffect effect) {
        Card copiedCard = source.getCard();
        if (!copiedCard.getStaticEffects().contains(effect)) {
            copiedCard.addStaticEffect(effect);
        }
        for (Ability ability : effect.additionalAbilities()) {
            if (ability instanceof StaticAbility statik) {
                statik.effects().stream()
                        .filter(additional -> !copiedCard.getStaticEffects().contains(additional))
                        .forEach(additional -> copiedCard.addStaticEffect(statik.zones(), additional));
                continue;
            }
            if (ability instanceof TriggeredAbility triggered
                    && !copiedCard.getTriggeredAbilities().contains(triggered)) {
                copiedCard.addTriggeredAbility(triggered);
            }
        }
    }

    private TurnFaceUpCopyEffect findCopyEffect(Card card) {
        return card.getStaticEffects().stream()
                .filter(TurnFaceUpCopyEffect.class::isInstance)
                .map(TurnFaceUpCopyEffect.class::cast)
                .findFirst()
                .orElse(null);
    }

    private boolean preparePowerToughnessChoice(GameData gameData, Permanent source, UUID controllerId) {
        PowerToughnessFormChoiceEffect effect = source.getCard().getStaticEffects().stream()
                .filter(PowerToughnessFormChoiceEffect.class::isInstance)
                .map(PowerToughnessFormChoiceEffect.class::cast)
                .findFirst().orElse(null);
        if (effect == null || gameQueryService.hasLostPrintedAbilities(gameData, source)) {
            return false;
        }
        playerInputService.beginPowerToughnessFormChoice(gameData, controllerId, source.getId(),
                effect.forms(), true);
        return true;
    }
}
