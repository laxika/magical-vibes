package com.github.laxika.magicalvibes.service.battlefield;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import com.github.laxika.magicalvibes.service.target.TargetLegalityService;
import com.github.laxika.magicalvibes.service.trigger.pipeline.ActionEvents;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Resolves targeted mutate casts while preserving the existing permanent and its physical cards.
 *
 * <p>A mutating creature spell whose target is illegal as it begins resolving resolves as an ordinary creature
 * spell (CR 702.140b). With a legal target its controller chooses top or bottom (CR 702.140c) through
 * {@link ChoiceContext.MutateOrderChoice}, and {@link #merge} keeps the existing {@link Permanent} object, with its
 * controller, counters, attachments and combat state: the merged permanent hasn't entered the battlefield
 * (CR 731.2b), so mutate triggers are collected and battlefield-entry triggers are not.
 *
 * <p>The merged, frozen {@code Permanent.card} carries the top component's copiable characteristics and the
 * abilities of every component; {@code Permanent.mutatedComponentCards} keeps the physical components, top first.
 * The top component decides whether the permanent is a token, and each token component stays marked as one.
 */
@Service
@RequiredArgsConstructor
public class MutationSupport {

    private final GameQueryService gameQueryService;
    private final TargetLegalityService targetLegalityService;
    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final GameLogService gameLogService;

    /** Why {@code spell} can't be cast mutating onto {@code targetId}; empty when it can. */
    public Optional<GameText> checkCastTarget(GameData gameData, Card spell, UUID controllerId, UUID targetId) {
        UUID ownerId = spell.getOwnerId() == null ? controllerId : spell.getOwnerId();
        Permanent target = gameQueryService.findPermanentById(gameData, targetId);
        if (!gameQueryService.isMutateTarget(gameData, target, ownerId)) {
            return Optional.of(GameText.plain("Mutate requires a non-Human creature with the spell's owner"));
        }
        return targetLegalityService.checkSpellTargeting(gameData, spell, targetId, null, controllerId, true, 0);
    }

    /** Returns false when the spell instead resolves as an ordinary creature spell. */
    public boolean beginResolvingMutation(GameData gameData, StackEntry entry) {
        Permanent target = gameQueryService.findPermanentById(gameData, entry.getTargetId());
        if (!gameQueryService.isMutateTarget(gameData, target, entry.getOwnerId())) {
            return false;
        }
        if (targetLegalityService.checkSpellTargeting(gameData, entry.getCard(), entry.getTargetId(),
                null, entry.getControllerId(), true, entry.getXValue()).isPresent()) {
            return false;
        }
        interactionHandlerRegistry.begin(gameData, new PendingInteraction.ColorChoice(
                entry.getControllerId(), target.getId(), null, new ChoiceContext.MutateOrderChoice(entry),
                List.of("TOP", "BOTTOM"), "Put the mutating creature on top or on bottom?"));
        return true;
    }

    /** Whether the creature {@code entry} mutates onto is still on the battlefield, so {@link #merge} can complete. */
    public boolean canMerge(GameData gameData, StackEntry entry) {
        return gameQueryService.findPermanentById(gameData, entry.getTargetId()) != null;
    }

    /** Completes the resolving spell's merge without a battlefield-entry event. */
    public void merge(GameData gameData, StackEntry entry, boolean onTop) {
        Permanent host = gameQueryService.findPermanentById(gameData, entry.getTargetId());
        if (host == null) {
            throw new IllegalStateException("The creature being mutated is no longer on the battlefield");
        }
        Card component = entry.getPhysicalCard();
        if (entry.isCopy()) {
            component = entry.getCard().createRuntimeCopy();
            component.setToken(true);
            component.freeze();
        }
        if (!host.isMergedByMutation()) {
            Card originalComponent = host.getOriginalCard();
            if (host.getCard().isToken() && !originalComponent.isToken()) {
                originalComponent = originalComponent.createRuntimeCopy();
                originalComponent.setToken(true);
                originalComponent.freeze();
            }
            host.getMutatedComponentCards().add(originalComponent);
        }
        if (onTop) {
            host.getMutatedComponentCards().addFirst(component);
        } else {
            host.getMutatedComponentCards().add(component);
        }

        Card merged = mergeCharacteristics(host.getUnflippedCard(), entry.getCard(), onTop);
        merged = withTokenStatus(merged, host.getMutatedComponentCards().getFirst().isToken());
        host.setCard(merged);
        PermanentCopierService.updateCopies(gameData, host, copied -> copied,
                preCopy -> withTokenStatus(mergeCharacteristics(preCopy, entry.getCard(), onTop),
                        host.getMutatedComponentCards().getFirst().isToken()));
        if (onTop && host.isFaceDown()) {
            host.turnFaceUp();
        }
        UUID hostControllerId = gameQueryService.findPermanentController(gameData, host.getId());
        if (!host.isFaceDown() && !gameQueryService.hasLostPrintedAbilities(gameData, host)) {
            ActionEvents.mutated(gameData, host, List.of(host.getCard()), hostControllerId);
        } else {
            host.recordMutation();
        }
        gameLogService.append(gameData, GameLog.cardThen(host.getCard(), " mutates."));
    }

    private Card mergeCharacteristics(Card existing, Card mutating, boolean onTop) {
        Card top = onTop ? mutating : existing;
        Card underlying = onTop ? existing : mutating;
        Card merged = top.createRuntimeCopy();
        // The merged permanent is the same object, so its abilities keep the choices they made (CR 731.2c).
        merged.setCopyScopeId(existing.getCopyScopeId());
        merged.setCastTimeTargetFilter(null);
        var keywords = new HashSet<Keyword>(top.getKeywords());
        keywords.addAll(underlying.getKeywords());
        merged.setKeywords(keywords);
        for (var ability : underlying.getActivatedAbilities(Zone.BATTLEFIELD)) {
            merged.addActivatedAbility(ability);
        }
        List<CardEffect> inheritedEffects = new ArrayList<>(underlying.getCastingCostsAndSpellEffects());
        merged.addCastingCostsAndSpellEffectsFrom(underlying, effect -> true);
        merged.addStaticAbilitiesFrom(underlying, effect -> true);
        inheritedEffects.addAll(underlying.getStaticEffects());
        merged.appendSpellTargetingForEffectsFrom(underlying, inheritedEffects);
        for (TriggeredAbility ability : underlying.getTriggeredAbilities()) {
            merged.addTriggeredAbilityWithTargetingFrom(underlying, ability);
        }
        String topText = top.getCardText() == null ? "" : top.getCardText();
        String underlyingText = underlying.getCardText() == null ? "" : underlying.getCardText();
        merged.setCardText(topText + (underlyingText.isBlank() ? "" : "\n" + underlyingText));
        if (existing.isFlipCard() || mutating.isFlipCard()) {
            // Flipped, a flip card in it has its alternative characteristics (CR 731.2h).
            merged.setFlippedHalf(mergeCharacteristics(existing.flipped(), mutating.flipped(), onTop));
        }
        merged.freeze();
        return merged;
    }

    private Card withTokenStatus(Card merged, boolean token) {
        if (merged.isToken() == token) {
            return merged;
        }
        Card result = merged.createRuntimeCopy();
        result.setToken(token);
        if (result.isFlipCard()) {
            result.setFlippedHalf(withTokenStatus(result.getBackFaceCard(), token));
        }
        result.freeze();
        return result;
    }
}
