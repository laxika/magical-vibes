package com.github.laxika.magicalvibes.service.paradigm;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.EffectResolution;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.PayFreeCastCostIncreaseEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.cast.CastingPermissionService;
import com.github.laxika.magicalvibes.service.effect.normalfx.ExileCastTargetSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.ExileFreeCastQueueSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.FreeCastCostAnnouncementSupport;
import com.github.laxika.magicalvibes.service.input.InputCompletionService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.trigger.pipeline.SpellEvents;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

/**
 * Casts an exiled Paradigm copy without paying its mana cost (timing restrictions ignored per
 * paradigm reminder text for copies cast at the beginning of the first main phase).
 */
@Slf4j
@Component
public class ParadigmCastSupport {

    @org.springframework.beans.factory.annotation.Autowired
    @org.springframework.context.annotation.Lazy
    private com.github.laxika.magicalvibes.service.effect.normalfx.FreeCastTargetSupport freeCastTargetSupport;

    private final GameLogService gameLogService;
    private final PlayerInputService playerInputService;
    private final SpellEvents spellEvents;
    private final InputCompletionService inputCompletionService;
    private final ExileCastTargetSupport exileCastTargetSupport;
    private final CastingPermissionService castingPermissionService;
    private final GameQueryService gameQueryService;
    @org.springframework.beans.factory.annotation.Autowired
    @Lazy
    private FreeCastCostAnnouncementSupport freeCastCostAnnouncementSupport;
    @org.springframework.beans.factory.annotation.Autowired
    @Lazy
    private ExileFreeCastQueueSupport exileFreeCastQueueSupport;

    // @Lazy breaks cycle: ParadigmCastSupport → InputCompletionService → TurnProgressionService →
    // StepTriggerService → ParadigmService → ParadigmCastSupport.
    public ParadigmCastSupport(GameLogService gameLogService,
                               PlayerInputService playerInputService,
                               @Lazy SpellEvents spellEvents,
                               @Lazy InputCompletionService inputCompletionService,
                               ExileCastTargetSupport exileCastTargetSupport,
                               @Lazy CastingPermissionService castingPermissionService,
                               GameQueryService gameQueryService) {
        this.gameLogService = gameLogService;
        this.playerInputService = playerInputService;
        this.spellEvents = spellEvents;
        this.inputCompletionService = inputCompletionService;
        this.exileCastTargetSupport = exileCastTargetSupport;
        this.castingPermissionService = castingPermissionService;
        this.gameQueryService = gameQueryService;
    }

    public void castFromExileWithoutPaying(GameData gameData, Player player, UUID exileCardId) {
        UUID playerId = player.getId();
        ExiledCardEntry exiledEntry = gameData.findExiledCard(exileCardId);
        if (exiledEntry == null) {
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        Card card = exiledEntry.card();
        if (card.isCastOnlyFromGraveyard()) {
            gameLogService.append(gameData, GameLog.cardThen(card, " cannot be cast from exile."));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }
        // CR 608.2g, CR 601.3: casting the copy is casting a spell, which any "can't cast" that applies stops.
        if (!castingPermissionService.canCastDuringResolution(gameData, playerId, card)) {
            gameLogService.append(gameData, GameLog.cardThen(card, " can't be cast right now."));
            log.info("Game {} - paradigm copy of {} is prohibited", gameData.id, card.getName());
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }
        boolean targeted = EffectResolution.needsTarget(card);
        List<UUID> firstCandidates = targeted ? gameQueryService.choosablePermanentIds(gameData,
                exileCastTargetSupport.firstSlotCandidates(gameData, card, playerId)) : List.of();
        // Multi-target: require a full legal set of targets (CR 601.2c) before prompting.
        boolean hasLegalTargets = !targeted || (card.getMaxTargets() > 1
                ? exileCastTargetSupport.hasLegalTargetSet(gameData, card, playerId)
                : !firstCandidates.isEmpty());
        // Its kicker and the way it pays an "[A] or [B]" additional cost are announced before its targets
        // (CR 601.2b), while it stays in exile; each answer casts it again.
        if (hasLegalTargets && freeCastCostAnnouncementSupport.asksBeforeTargets(gameData, playerId, card,
                exileCardId, Zone.EXILE, new PayFreeCastCostIncreaseEffect.ParadigmCast(exileCardId))) {
            return;
        }
        gameData.removeFromExile(exileCardId);

        StackEntryType spellType = exileCastTargetSupport.mapCardTypeToSpellType(card);
        List<CardEffect> spellEffects = new ArrayList<>(freeCastCostAnnouncementSupport.announcedEffects(gameData,
                playerId, card, exileCardId, card.getCastingCostsAndSpellEffects()));
        String playerName = player.getUsername();

        if (targeted) {
            if (!hasLegalTargets) {
                // The copy never was a card in a graveyard, so without a legal target it simply
                // ceases to exist (CR 707.10a) rather than being put into a graveyard.
                gameLogService.append(gameData, GameLog.cardThen(card, " has no valid targets."));
                log.info("Game {} - {} paradigm copy has no valid targets", gameData.id, card.getName());
                inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
                return;
            }

            freeCastTargetSupport.begin(gameData, playerId, new PermanentChoiceContext.ExileCastSpellTarget(card, playerId, spellEffects, spellType, true),
                    card, spellEffects, 0, gameData.freeCastKickedIds.contains(card.getId()) || gameData.freeCastKickedIds.contains(exileCardId), firstCandidates,
                    "Choose a target for " + card.getName() + ".");
            gameLogService.append(gameData, GameLog.textCardText(playerName + " casts ", card,
                    " without paying its mana cost — choosing target."));
            return;
        }

        // The Paradigm copy must cease to exist on resolution (CR 707.10a), not go to a zone.
        StackEntry copyEntry = new StackEntry(
                spellType, card, playerId, card.getName(),
                spellEffects, 0, (UUID) null, null
        );
        copyEntry.setCopy(true);
        // Its additional costs are paid now (CR 601.2h), one after another.
        if (exileFreeCastQueueSupport.beginSacrificeCostIfNeeded(gameData, copyEntry)) {
            return;
        }
        gameData.stack.add(copyEntry);

        gameData.recordSpellCast(playerId, card);
        gameData.priorityPassedBy.clear();

        gameLogService.append(gameData, GameLog.textCardText(playerName + " casts " , card, " without paying its mana cost."));
        log.info("Game {} - {} casts {} paradigm copy without paying mana", gameData.id, playerName, card.getName());

        spellEvents.cast(gameData, card, playerId, false);
        inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
    }
}
