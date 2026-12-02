package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.EffectResolution;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CastCardEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.input.InputCompletionService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.spell.SpellCastingService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * The answer to a {@link CastCardEffect#ifNotCast} offer: "you may cast [the exiled card]. If you don't, X". An
 * accepted offer casts the card from exile for its mana cost during the resolution (CR 608.2g), its targets chosen
 * first, then its costs paid (CR 601.2h); a declined one, or a cast that can't be finished (the card left exile, can't
 * be cast now, has no legal target or a cost that can't be paid), puts X next in the paused resolution. The resolution
 * then goes on.
 */
@Slf4j
@Component
public class ExileResolutionCastSupport {

    private final ExileCastTargetSupport exileCastTargetSupport;
    private final GameLogService gameLogService;
    private final PlayerInputService playerInputService;
    private final InputCompletionService inputCompletionService;
    private final SpellCastingService spellCastingService;
    private final ExileFreeCastQueueSupport exileFreeCastQueueSupport;

    public ExileResolutionCastSupport(ExileCastTargetSupport exileCastTargetSupport,
                                      GameLogService gameLogService,
                                      @Lazy PlayerInputService playerInputService,
                                      @Lazy InputCompletionService inputCompletionService,
                                      @Lazy SpellCastingService spellCastingService,
                                      @Lazy ExileFreeCastQueueSupport exileFreeCastQueueSupport) {
        this.exileCastTargetSupport = exileCastTargetSupport;
        this.gameLogService = gameLogService;
        this.playerInputService = playerInputService;
        this.inputCompletionService = inputCompletionService;
        this.spellCastingService = spellCastingService;
        this.exileFreeCastQueueSupport = exileFreeCastQueueSupport;
    }

    /** Answers the offer of {@code ability} (its {@code targetCardId} the exiled card). */
    public void handle(GameData gameData, Player player, boolean accepted, PendingMayAbility ability,
                       CastCardEffect castEffect) {
        CardEffect ifNotCast = castEffect.ifNotCastEffect();
        if (!accepted) {
            gameLogService.append(gameData, GameLog.textCardText(
                    player.getUsername() + " declines to cast ", ability.sourceCard(), "."));
            notCast(gameData, ifNotCast);
            return;
        }
        ExiledCardEntry exiledEntry = gameData.findExiledCard(ability.targetCardId());
        if (exiledEntry == null || exiledEntry.card().hasType(CardType.LAND)) {
            notCast(gameData, ifNotCast);
            return;
        }

        Card card = exiledEntry.card();
        if (!exileFreeCastQueueSupport.castableFromExile(gameData, player.getId(), card)) {
            gameLogService.append(gameData, GameLog.cardThen(card, " cannot be cast right now."));
            notCast(gameData, ifNotCast);
            return;
        }
        if (EffectResolution.needsTarget(card)) {
            List<UUID> firstCandidates = exileCastTargetSupport.firstSlotCandidates(gameData, card, player.getId());
            boolean hasLegalTargets = card.getMaxTargets() > 1
                    ? exileCastTargetSupport.hasLegalTargetSet(gameData, card, player.getId())
                    : !firstCandidates.isEmpty();
            if (!hasLegalTargets) {
                notCast(gameData, ifNotCast);
                return;
            }

            gameData.interaction.setPermanentChoiceContext(new PermanentChoiceContext.PaidExileCastSpellTarget(
                    card, player.getId(), ifNotCast, List.of()));
            playerInputService.beginPermanentChoice(gameData, player.getId(), firstCandidates,
                    "Choose a target for " + card.getName() + ".");
            return;
        }

        try {
            spellCastingService.playCardFromExileAsResolutionCast(gameData, player, card.getId(), 0,
                    (UUID) null);
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
        } catch (IllegalStateException ex) {
            log.info("Game {} - {} could not cast {} from exile during a resolution",
                    gameData.id, player.getUsername(), card.getName());
            notCast(gameData, ifNotCast);
        }
    }

    /** Takes the next target of the spell being cast and, once every target is chosen, casts it. */
    public void completeTarget(GameData gameData, UUID targetId,
                               PermanentChoiceContext.PaidExileCastSpellTarget context) {
        Card card = context.cardToCast();
        Player player = new Player(context.controllerId(), gameData.playerIdToName.get(context.controllerId()));
        if (card.getMaxTargets() > 1) {
            List<UUID> chosen = new ArrayList<>(context.chosenTargets());
            chosen.add(targetId);
            if (chosen.size() < card.getMaxTargets()) {
                List<UUID> nextCandidates = exileCastTargetSupport.nextSlotCandidates(
                        gameData, card, context.controllerId(), chosen);
                if (nextCandidates.isEmpty()) {
                    notCast(gameData, context.ifNotCastEffect());
                    return;
                }
                gameData.interaction.setPermanentChoiceContext(new PermanentChoiceContext.PaidExileCastSpellTarget(
                        card, context.controllerId(), context.ifNotCastEffect(), chosen));
                playerInputService.beginPermanentChoice(gameData, context.controllerId(), nextCandidates,
                        "Choose a target for " + card.getName() + ".");
                return;
            }

            try {
                spellCastingService.playCardFromExileAsResolutionCast(gameData, player, card.getId(), 0, chosen);
                inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            } catch (IllegalStateException ex) {
                notCast(gameData, context.ifNotCastEffect());
            }
            return;
        }

        try {
            spellCastingService.playCardFromExileAsResolutionCast(gameData, player, card.getId(), 0, targetId);
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
        } catch (IllegalStateException ex) {
            notCast(gameData, context.ifNotCastEffect());
        }
    }

    /** "If you don't": the effect put next in the paused resolution, which then goes on. */
    private void notCast(GameData gameData, CardEffect ifNotCast) {
        StackEntry pendingEntry = gameData.pendingEffectResolutionEntry;
        if (pendingEntry != null) {
            pendingEntry.insertEffectsToResolve(gameData.pendingEffectResolutionIndex, List.of(ifNotCast));
        }
        inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
    }
}
