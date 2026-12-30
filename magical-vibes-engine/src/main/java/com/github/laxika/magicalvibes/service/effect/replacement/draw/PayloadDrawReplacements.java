package com.github.laxika.magicalvibes.service.effect.replacement.draw;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.DrawReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.OfferedDrawReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.PlayerSubject;
import com.github.laxika.magicalvibes.model.effect.RegisterNextDrawReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.model.replacement.DrawEvent;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.StaticAbilitiesInForce.InForce;
import com.github.laxika.magicalvibes.service.effect.EffectResolutionService;
import com.github.laxika.magicalvibes.service.effect.normalfx.LibrarySearchSupport;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Lazy;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Replacements written as effects that happen instead of the draw: "the next time you would draw a card this turn"
 * ({@link RegisterNextDrawReplacementEffect}) and "if [a player] would draw a card" ({@link DrawReplacementEffect}).
 */
@Slf4j
@Component
@Order(2)
public class PayloadDrawReplacements extends DrawCandidateSource {

    private final GameQueryService gameQueryService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final LibrarySearchSupport librarySearchSupport;
    private final EffectResolutionService effectResolutionService;
    private final GameLogService gameLogService;

    public PayloadDrawReplacements(GameQueryService gameQueryService,
                                   PredicateEvaluationService predicateEvaluationService,
                                   @Lazy LibrarySearchSupport librarySearchSupport,
                                   @Lazy EffectResolutionService effectResolutionService,
                                   GameLogService gameLogService) {
        this.gameQueryService = gameQueryService;
        this.predicateEvaluationService = predicateEvaluationService;
        this.librarySearchSupport = librarySearchSupport;
        this.effectResolutionService = effectResolutionService;
        this.gameLogService = gameLogService;
    }

    @Override
    protected void collect(GameData gameData, DrawEvent draw, List<DrawReplacement> into) {
        collectNextDraw(gameData, draw, into);
        collectStatic(gameData, draw, into);
    }

    /**
     * The pending "next time" replacements, oldest first: each ends as it applies. Those that would do the same (from
     * the same source permanent, with the same X and target) are one option, labelled with what tells it apart.
     */
    private void collectNextDraw(GameData gameData, DrawEvent draw, List<DrawReplacement> into) {
        Set<List<Object>> seen = new HashSet<>();
        for (FloatingContinuousEffect pending : gameData.floatingEffectsOnPlayer(draw.playerId(),
                RegisterNextDrawReplacementEffect.class)) {
            var replacement = (RegisterNextDrawReplacementEffect) pending.effect();
            if (!seen.add(Arrays.asList(pending.sourceCardName(), pending.controllerId(),
                    pending.sourcePermanentId(), replacement.effects(), replacement.targetId(), replacement.xValue()))) {
                continue;
            }
            into.add(new DrawReplacement("NextDraw:" + pending.id(), nextDrawLabel(gameData, pending, replacement),
                    replaced -> {
                        gameData.endFloatingEffect(pending);
                        resolveInstead(gameData, replaced, replacement.sourceCard(), pending.controllerId(),
                                pending.sourcePermanentId(), replacement.effects(), replacement.targetId(),
                                replacement.xValue());
                    }));
        }
    }

    private GameText nextDrawLabel(GameData gameData, FloatingContinuousEffect pending,
                                   RegisterNextDrawReplacementEffect replacement) {
        GameText.Builder label = GameText.builder().text(pending.sourceCardName());
        if (replacement.xValue() > 0) {
            label.text(" (X=" + replacement.xValue() + ")");
        }
        if (replacement.targetId() != null) {
            Permanent target = gameQueryService.findPermanentById(gameData, replacement.targetId());
            label.text(" \u2014 ");
            if (target != null) {
                label.ref(FaceDownVisibility.ref(gameData, target));
            } else {
                label.text(gameData.playerIdToName.getOrDefault(replacement.targetId(), "target"));
            }
        }
        return label.build();
    }

    /**
     * The static ones. Those of the same name, controller and effects are one option, unless their effects are tied to
     * their sources (each Shared Fate tracks the cards it exiled, CR 607.2b).
     */
    private void collectStatic(GameData gameData, DrawEvent draw, List<DrawReplacement> into) {
        Set<List<Object>> seen = new HashSet<>();
        for (InForce<DrawReplacementEffect> active
                : gameQueryService.staticAbilitiesInForce().all(gameData, DrawReplacementEffect.class)) {
            DrawReplacementEffect effect = active.effect();
            Permanent source = active.permanent();
            if (source == null) {
                continue;
            }
            String key = "Draw:" + source.getId();
            if (draw.spent(key) || !applies(gameData, draw.playerId(), active)
                    || !seen.add(List.of(FaceDownVisibility.ref(gameData, source).renderPublic(), active.controllerId(),
                            effect.tiedToItsSource() ? source.getId() : effect))) {
                continue;
            }
            into.add(new DrawReplacement(key, active.source(), effect.optional(), effect.optional()
                    ? replaced -> offer(gameData, replaced, key, active)
                    : replaced -> resolveInstead(gameData, replaced, source.getCard(), active.controllerId(),
                            source.getId(), effect.effects(), null, 0)));
        }
    }

    private boolean applies(GameData gameData, UUID drawerId, InForce<DrawReplacementEffect> active) {
        DrawReplacementEffect effect = active.effect();
        boolean drawerMatches = switch (effect.drawers()) {
            case SELF -> active.controllerId().equals(drawerId);
            case OPPONENT -> !active.controllerId().equals(drawerId);
            case ANY -> true;
        };
        return drawerMatches
                && !(effect.exceptFirstDrawStepDraw() && isFirstOfDrawStep(gameData, drawerId))
                && (effect.cycledCard() == null
                || causedByCyclingOf(gameData, drawerId, active.permanent(), effect.cycledCard()))
                && (!effect.optional() || searchesAllowed(gameData, active.controllerId(), effect));
    }

    /** Whether each library search among {@code replacement}'s effects is one its controller may make (CR 608.2d). */
    private boolean searchesAllowed(GameData gameData, UUID controllerId, DrawReplacementEffect replacement) {
        return replacement.effects().stream().noneMatch(effect -> effect instanceof SearchLibraryEffect search
                && search.searchPlayer() instanceof PlayerSubject.You
                && !librarySearchSupport.maySearch(gameData, controllerId, controllerId));
    }

    /**
     * Whether {@code drawerId}'s draw is one a cycling ability of a card matching {@code cycledCard} causes, judged with
     * {@code source}'s card as "this" ("another nonland card"): a condition on the draw's cause (CR 702.29a).
     */
    private boolean causedByCyclingOf(GameData gameData, UUID drawerId, Permanent source, CardPredicate cycledCard) {
        Card cycled = cycledCardCausingDraw(gameData, drawerId);
        return cycled != null && predicateEvaluationService.matchesCardPredicate(cycled, cycledCard,
                source.getCard().getId(), gameData, gameData.ownerOf(cycled));
    }

    /**
     * The card whose cycling ability's draw instruction {@code playerId}'s draw is part of ("if a cycling ability of
     * [a card] would cause you to draw a card"): the card of the resolving entry, or of the one waiting for an answer
     * mid-resolution, when that entry is a cycling ability {@code playerId} controls (CR 702.29a); else {@code null}.
     * A draw a replacement's payload makes is its own entry's, so no cycling ability's.
     */
    private static Card cycledCardCausingDraw(GameData gameData, UUID playerId) {
        StackEntry entry = gameData.resolvingEntry != null ? gameData.resolvingEntry
                : gameData.pendingEffectResolutionEntry;
        if (entry == null || !entry.isCyclingAbility() || !playerId.equals(entry.getControllerId())) {
            return null;
        }
        return entry.getCard();
    }

    private void offer(GameData gameData, DrawEvent draw, String key, InForce<DrawReplacementEffect> active) {
        gameData.pendingMayAbilities.addFirst(new PendingMayAbility(
                active.card(),
                draw.playerId(),
                List.of(new OfferedDrawReplacementEffect(active.effect(), draw, key)),
                GameText.builder()
                        .text(active.effect().effects().isEmpty() ? "Skip this draw with " : "Replace this draw with ")
                        .append(active.source())
                        .text("?")
                        .build(),
                null,
                null,
                active.sourceId()));
    }

    /** The drawing player accepted {@code offer}: its effects happen instead of the draw. */
    public void applyOffered(GameData gameData, PendingMayAbility offer, OfferedDrawReplacementEffect offered) {
        UUID controllerId = gameQueryService.findPermanentController(gameData, offer.sourcePermanentId());
        resolveInstead(gameData, offered.draw(), offer.sourceCard(),
                controllerId != null ? controllerId : offered.draw().playerId(), offer.sourcePermanentId(),
                offered.replacement().effects(), null, 0);
    }

    /**
     * Resolves {@code effects} in place of {@code draw} (CR 614.6): as an entry of their own that uses no stack, inside
     * whatever resolution is under way, the drawing player as its triggering player. No effects skip the draw. A draw
     * the effects make is a draw of the modified event: the entry carries the replacements that had their opportunity
     * (CR 614.5). A replaced draw a cycling ability causes has the cycled card as the entry's triggering card ("the
     * cycled card", {@code Subjects.triggeringCards()}).
     */
    private void resolveInstead(GameData gameData, DrawEvent draw, Card source, UUID controllerId,
                                UUID sourcePermanentId, List<CardEffect> effects, UUID targetId, int xValue) {
        String playerName = gameData.playerIdToName.get(draw.playerId());
        if (effects.isEmpty()) {
            gameLogService.append(gameData, GameLog.builder()
                    .text(playerName + " skips that draw with ").card(source).text(".")
                    .build());
            log.info("Game {} - {} skips a draw with {}", gameData.id, playerName, source.getName());
            return;
        }
        gameLogService.append(gameData, GameLog.builder()
                .text(playerName + "'s draw is replaced by ").card(source).text(".")
                .build());
        log.info("Game {} - {}'s draw is replaced by {}", gameData.id, playerName, source.getName());
        StackEntry entry = StackEntry.builder(StackEntryType.ACTIVATED_ABILITY, source, controllerId,
                source.getName() + "'s draw replacement", new ArrayList<>(effects))
                .targetId(targetId).sourcePermanentId(sourcePermanentId).build();
        entry.setTriggeringPlayerId(draw.playerId());
        Card cycled = cycledCardCausingDraw(gameData, draw.playerId());
        if (cycled != null) {
            entry.setTriggeringCards(List.of(cycled));
        }
        entry.setXValue(xValue);
        entry.setDrawReplacement(true);
        entry.setDrawReplacementsApplied(draw.spentKeys());
        effectResolutionService.resolveNestedInCurrentResolution(gameData, entry);
    }
}
