package com.github.laxika.magicalvibes.service.spell;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.CastSource;
import com.github.laxika.magicalvibes.model.CastStep;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.SpellFace;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.effect.normalfx.ExileCastTargetSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.LifeSupport;
import com.github.laxika.magicalvibes.service.input.InputCompletionService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * A cast an effect makes while it resolves (CR 608.2g), from its start to its end: it is made through the hand's cast
 * pipeline with every {@link CastStep} open, so the engine asks its caster each choice in turn ({@link CastAnnouncer});
 * each answer closes its step and the cast is made again with it. A cast that can't be made, or that its caster's
 * choices lead to a point it can't go past, is reversed (CR 734.1): nothing is paid and the card stays where it was,
 * and the effect's "if you don't" follows, or else a copy ceases to exist. A cast that is made is followed by the
 * effect's "if you do" riders (CR 608.2c). Either way the paused resolution then goes on, through the
 * {@link InputCompletionService} epilogue.
 */
@Slf4j
@Component
public class CastSessionService {

    @Autowired @Lazy private SpellCastingService spellCastingService;
    @Autowired @Lazy private CastAnnouncer castAnnouncer;
    @Autowired @Lazy private InputCompletionService inputCompletionService;
    @Autowired @Lazy private ExileCastTargetSupport exileCastTargetSupport;
    @Autowired @Lazy private LifeSupport lifeSupport;
    @Autowired @Lazy private GameLogService gameLogService;

    /**
     * Begins casting the exiled card, or card outside the game, {@code cardId} as {@code resolution} lets it be cast,
     * with every step for its caster to announce.
     */
    public void castDuringResolution(GameData gameData, Player player, UUID cardId,
                                     CastSource.ResolutionCast resolution) {
        CastSource source;
        try {
            source = spellCastingService.resolutionSource(gameData, player.getId(), cardId, resolution);
        } catch (IllegalStateException ex) {
            castFailed(gameData, player, cardId, resolution);
            return;
        }
        cast(gameData, player, openRequest(cardId), source);
    }

    /**
     * Begins casting the card {@code cardId} in {@code ownerId}'s library as {@code resolution} lets it be cast, with
     * every step for its caster to announce. The card stays in the library until the cast is made; one that isn't made
     * leaves it where it was, and the effect's "if you don't" follows.
     */
    public void castFromLibrary(GameData gameData, Player player, UUID ownerId, UUID cardId,
                                CastSource.ResolutionCast resolution) {
        cast(gameData, player, openRequest(cardId), new CastSource.Library(ownerId, cardId, resolution));
    }

    private static CastRequest openRequest(UUID cardId) {
        return CastRequest.forCard(cardId).openSteps(EnumSet.allOf(CastStep.class)).build();
    }

    private void cast(GameData gameData, Player player, CastRequest request, CastSource source) {
        UUID cardId = request.cardId();
        Card castCard = spellCastingService.resolutionCastCard(gameData, player.getId(), source);
        boolean cast;
        try {
            cast = spellCastingService.castDuringResolution(gameData, player, request, source);
        } catch (IllegalStateException ex) {
            castFailed(gameData, player, cardId, source.resolution());
            return;
        }
        if (cast) {
            castMade(gameData, player.getId(), castCard, source.resolution().followUp());
        }
    }

    /**
     * Makes again a cast made while something resolves that stopped before paying anything, to ask a step of its own
     * or another question (its graveyard targets, a death replacement, the kind of counter a cost removes), with the
     * answer {@code replay} now announces. A cast that stops again waits for the next answer.
     */
    public void completeResolutionCast(GameData gameData, GameData.SpellCastReplay replay) {
        CastSource.ResolutionCast resolution = replay.castSource().resolution();
        UUID playerId = replay.player().getId();
        Card castCard = spellCastingService.resolutionCastCard(gameData, playerId, replay.castSource());
        boolean cast;
        try {
            cast = spellCastingService.castResolutionReplay(gameData, replay);
        } catch (IllegalStateException ex) {
            castFailed(gameData, replay.player(), replay.castCardId(), resolution);
            return;
        }
        if (cast) {
            castMade(gameData, playerId, castCard, resolution.followUp());
        }
    }

    /** Takes the answer {@code key} to the step {@code context} asks: a face, a mode, or whether the kicker is paid. */
    public void answerChoice(GameData gameData, Player player, String key, ChoiceContext.CastStepChoice context) {
        GameData.SpellCastReplay cast = context.cast();
        if (!player.getId().equals(cast.player().getId())) {
            throw new IllegalStateException("Not your choice");
        }
        Integer answer = ChoiceContext.CastStepChoice.isHiddenKey(key) ? null : context.answers().get(key);
        if (answer == null) {
            throw new IllegalArgumentException("Invalid choice: " + key);
        }
        gameData.interaction.clearAwaitingInput();
        switch (context.step()) {
            case FACE -> cast(gameData, cast.player(), CastAnnouncer.withFace(cast.request(), SpellFace.values()[answer]),
                    cast.castSource());
            case MODES -> {
                boolean finished = answer == ChoiceContext.CastStepChoice.FINISH_MODES;
                List<Integer> chosen = new ArrayList<>(context.chosenModes());
                if (!finished) {
                    chosen.add(answer);
                }
                CastRequest request;
                try {
                    request = castAnnouncer.nextMode(gameData, cast, context.face(), chosen, finished);
                } catch (IllegalStateException ex) {
                    castFailed(gameData, cast.player(), cast.castCardId(), cast.castSource().resolution());
                    return;
                }
                if (request != null) {
                    castAgain(gameData, cast.withRequest(request));
                }
            }
            case COST_WAY -> castAgain(gameData, cast.withRequest(CastAnnouncer.withCostWay(cast.request(),
                    context.answers().get(ChoiceContext.CastStepChoice.COST_POSITION), answer)));
            case KICKER -> castAgain(gameData, cast.withRequest(cast.request().answering(CastStep.KICKER)
                    .toBuilder().kicked(answer == 1).build()));
            case PAYMENT -> {
                if (answer == 1) {
                    // Still short, it is asked again while mana abilities could add more mana.
                    castAgain(gameData, cast);
                } else {
                    castFailed(gameData, cast.player(), cast.castCardId(), cast.castSource().resolution());
                }
            }
            default -> throw new IllegalStateException("Not a step chosen from options: " + context.step());
        }
    }

    /** Takes the X announced for the cast {@code context} names. */
    public void answerX(GameData gameData, Player player, int x, ChoiceContext.CastStepChoice context) {
        GameData.SpellCastReplay cast = context.cast();
        if (!player.getId().equals(cast.player().getId())) {
            throw new IllegalStateException("Not your choice");
        }
        gameData.interaction.clearAwaitingInput();
        boolean modalX = context.answers().getOrDefault(ChoiceContext.CastStepChoice.MODAL_X, 0) == 1;
        castAgain(gameData, cast.withRequest(CastAnnouncer.withX(cast.request(), x, modalX)));
    }

    /**
     * Takes the targets chosen for the cast {@code context} names: {@code single} the one target of a spell that
     * takes one.
     */
    public void answerTargets(GameData gameData, List<UUID> targetIds, boolean single,
                              PermanentChoiceContext.CastStepTargets context) {
        GameData.SpellCastReplay cast = context.cast();
        CastRequest.Builder request = cast.request().answering(CastStep.TARGETS).toBuilder();
        if (single) {
            request.targetId(targetIds.getFirst()).targetIds(List.of());
        } else {
            request.targetId(null).targetIds(targetIds);
        }
        castAgain(gameData, cast.withRequest(request.build()));
    }

    private void castAgain(GameData gameData, GameData.SpellCastReplay replay) {
        spellCastingService.completeCastAfterCostSacrificeAnswers(gameData, replay);
    }

    /** "If you do": the effect's riders on a cast that was made, then the paused resolution goes on. */
    private void castMade(GameData gameData, UUID playerId, Card castCard, GameData.ResolutionCastFollowUp followUp) {
        if (castCard != null) {
            exileCastTargetSupport.resolveAfterSuccessfulCast(gameData, castCard, playerId,
                    followUp.sourcePermanentId(), followUp.afterSuccessfulCastEffect());
            lifeSupport.loseLifeAsStepOfParkedResolution(gameData, Map.of(playerId, followUp.lifeLossAfterCast()),
                    castCard.getName());
        }
        inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
    }

    /**
     * A cast that couldn't be made, reversed with nothing paid (CR 734.1): the effect's "if you don't" follows, or
     * else the card is put back as it was ({@link #undoUncastCard}).
     */
    private void castFailed(GameData gameData, Player player, UUID cardId, CastSource.ResolutionCast resolution) {
        log.info("Game {} - {} could not cast a card during a resolution", gameData.id, player.getUsername());
        CardEffect ifNotCast = resolution.followUp().ifNotCastEffect();
        if (ifNotCast != null) {
            notCast(gameData, ifNotCast);
            return;
        }
        undoUncastCard(gameData, cardId, resolution.copy());
        inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
    }

    /** "If you don't": {@code ifNotCast} is put next in the paused resolution, which then goes on. */
    public void notCast(GameData gameData, CardEffect ifNotCast) {
        StackEntry pendingEntry = gameData.pendingEffectResolutionEntry;
        if (pendingEntry != null && ifNotCast != null) {
            pendingEntry.insertEffectsToResolve(gameData.pendingEffectResolutionIndex, List.of(ifNotCast));
        }
        inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
    }

    /**
     * Puts back the card of a cast that couldn't be made: a card cast from outside the game stays there, its
     * permission spent; a copy ceases to exist (CR 707.10a); a card cast from exile stays exiled without the cost
     * change the offer gave it.
     */
    private void undoUncastCard(GameData gameData, UUID cardId, boolean copy) {
        if (gameData.mayPlayFromOutsideGame(cardId)) {
            gameData.spendPlayFromOutsideGame(cardId);
        } else if (copy) {
            ExiledCardEntry copyEntry = gameData.findExiledCard(cardId);
            gameData.removeFromExile(cardId);
            if (copyEntry != null) {
                gameLogService.append(gameData, GameLog.cardThen(copyEntry.card(),
                        " can't be cast and ceases to exist."));
            }
        } else {
            gameData.setExilePlayCostModifier(cardId, null);
        }
    }

}
