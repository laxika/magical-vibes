package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.DepartureBatch;
import com.github.laxika.magicalvibes.model.Destination;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.LastKnownCardStats;
import com.github.laxika.magicalvibes.model.MovedCard;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.DepartureService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Resolves {@link ExileTargetPermanentEffect}. A plain {@code target()} keeps the target path: every chosen target of
 * the effect's group, its controller and last-known card, power and toughness recorded for later steps, and the token for its
 * controller. "That creature" ({@code triggering()}) takes the same path, which also links the exiled cards to the
 * source permanent when the effect has a {@link ExileTargetPermanentEffect.SourceLink} (CR 607.2a). Every other subject ("this permanent",
 * "enchanted creature") is found by {@link SubjectResolutionService}; a permanent that already left is not exiled.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ExileTargetPermanentEffectHandler implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final PermanentRemovalService permanentRemovalService;
    private final DepartureService departureService;
    private final DestructionSupport destructionSupport;
    private final SubjectResolutionService subjectResolutionService;
    private final ExileSupport exileSupport;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ExileTargetPermanentEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var exile = (ExileTargetPermanentEffect) effect;
        PermanentSubject subject = exile.subject();
        if (!(subject instanceof PermanentSubject.Triggering)
                && !(subject instanceof PermanentSubject.Target target && target.group() == null)) {
            exileSubject(gameData, entry, exile);
            return;
        }
        // Multi-target / optional group: exile each chosen target for this effect's group
        // (targetsForEffect). An empty group ("any number" / "up to N" with none chosen) exiles
        // nothing — do not fall back to List.of(null) when targetId is unset.
        // "Exile that creature" (triggering()): the triggering permanent, if it is still on the battlefield.
        boolean triggering = subject instanceof PermanentSubject.Triggering;
        // "Target creature and target land" is one effect bound to both groups, whose targets leave together.
        List<UUID> boundTargets = triggering ? null : entry.targetsOfEveryBoundGroup(effect);
        List<UUID> targetIds = triggering
                ? java.util.Collections.singletonList(entry.getTriggeringPermanentId())
                : boundTargets != null ? boundTargets : entry.targetsForEffect(effect);
        if (triggering) {
            targetIds = targetIds.get(0) == null ? List.of() : targetIds;
        } else if (targetIds.isEmpty() && boundTargets == null && entry.getTargetId() != null) {
            targetIds = List.of(entry.getTargetId());
        } else if (targetIds.isEmpty() && entry.getCard().getTargetGroups().size() == 1) {
            targetIds = entry.getTargetIds();
        }

        List<Permanent> targets = new java.util.ArrayList<>();
        for (UUID targetId : targetIds) {
            Permanent target = targetId == null ? null : gameQueryService.findPermanentById(gameData, targetId);
            if (target != null && !targets.contains(target)) {
                targets.add(target);
            }
        }
        // Create a token for each exiled permanent's controller if specified
        List<UUID> tokenControllers = exile.tokenForController() == null ? List.of() : targets.stream()
                .map(target -> gameQueryService.findPermanentController(gameData, target.getId()))
                .filter(java.util.Objects::nonNull).toList();
        exileTogether(gameData, entry, exile, targets,
                targets.stream().map(Permanent::getId).collect(java.util.stream.Collectors.toSet()));
        for (UUID controllerId : tokenControllers) {
            destructionSupport.createTokenForPlayer(gameData, controllerId, exile.tokenForController(),
                    FaceDownVisibility.ref(gameData, entry).renderPublic(), entry.getCard().getSetCode());
        }
    }

    /**
     * The source permanent the exiled cards are linked to: the entry's source, else the permanent of the entry's card on
     * its controller's battlefield; {@code null} when there is none, and the cards are exiled unlinked.
     */
    private static UUID sourcePermanentId(GameData gameData, StackEntry entry) {
        if (entry.getSourcePermanentId() != null) {
            return entry.getSourcePermanentId();
        }
        List<Permanent> battlefield = gameData.playerBattlefields.get(entry.getControllerId());
        if (battlefield == null) {
            return null;
        }
        return battlefield.stream().filter(permanent -> permanent.getCard() == entry.getCard())
                .map(Permanent::getId).findFirst().orElse(null);
    }

    /**
     * Links the cards {@code target} became in exile to the source (CR 607.2a): each records {@code link}'s ability
     * link and gets the play permission of a source whose "you may play cards exiled with it" outlives it; with an
     * imprint, the permanent's card becomes the imprinted card of the source while the source is on the battlefield.
     */
    private void linkToSource(GameData gameData, StackEntry entry, ExileTargetPermanentEffect.SourceLink link,
                              UUID sourceId, Permanent target, List<Card> cards) {
        for (Card card : cards) {
            if (card.isToken() || gameData.findExiledCard(card.getId()) == null) {
                continue;
            }
            if (link.abilityLink() != null) {
                gameData.linkExiledCardToAbility(card.getId(), link.abilityLink());
            }
            exileSupport.grantPersistentCastPermission(gameData, card, entry.getCard(), sourceId);
        }
        Permanent source = gameQueryService.findPermanentById(gameData, sourceId);
        Card exiledCard = target.getOriginalCard();
        if (link.imprint() && source != null && exiledCard != null && !exiledCard.isToken()
                && gameData.findExiledCard(exiledCard.getId()) != null) {
            gameData.setImprintedCard(source.getCard(), exiledCard);
        }
    }

    /**
     * Exiles what a non-target subject names. Several permanents ("exile this creature and target creature") and a set
     * ("exile all creatures") leave as one event ({@link #exileTogether}); with a source link, each is exiled with the
     * source ("each opponent chooses a creature they control and exiles it", read later as "exiled with it"). The target part of such a subject keeps its
     * controller and last-known card and power for later steps, as the target path does.
     */
    private void exileSubject(GameData gameData, StackEntry entry, ExileTargetPermanentEffect exile) {
        List<Permanent> named = subjectResolutionService.permanents(gameData, entry, exile, exile.subject());
        java.util.Set<UUID> targeted = new java.util.HashSet<>();
        if (exile.subject() instanceof PermanentSubject.AllOf allOf) {
            for (PermanentSubject part : allOf.subjects()) {
                if (part.declaresTarget()) {
                    targeted.addAll(subjectResolutionService.permanentIds(gameData, entry, exile, part));
                }
            }
        }
        exileTogether(gameData, entry, exile, named, targeted);
    }

    /**
     * Exiles {@code permanents} as one event and records the step, with each as it was before any of them left
     * (CR 608.2h). Those in {@code targetedIds} also keep their controller and last-known card, power and toughness on
     * the entry for later steps.
     */
    private void exileTogether(GameData gameData, StackEntry entry, ExileTargetPermanentEffect exile,
                               List<Permanent> permanents, java.util.Set<UUID> targetedIds) {
        java.util.Map<UUID, LastKnownCardStats> lastKnown = new java.util.HashMap<>();
        for (Permanent permanent : permanents) {
            UUID permanentId = permanent.getId();
            LastKnownCardStats stats = asLastKnown(gameData, gameQueryService, permanent);
            lastKnown.put(permanentId, stats);
            if (targetedIds.contains(permanentId)) {
                if (stats.controllerId() != null) {
                    entry.getRemovedPermanentControllers().put(permanentId, stats.controllerId());
                }
                entry.rememberLastKnownPermanentCard(permanentId, permanent.getCard());
                entry.getLastKnownPermanentPowers().put(permanentId, stats.power());
                entry.getLastKnownPermanentToughnesses().put(permanentId, stats.toughness());
            }
        }
        UUID linkedSourceId = exile.sourceLink() == null ? null : sourcePermanentId(gameData, entry);
        List<UUID> exiled = new java.util.ArrayList<>();
        List<UUID> exiledControllers = new java.util.ArrayList<>();
        List<MovedCard> moved = new java.util.ArrayList<>();
        List<LastKnownCardStats> known = new java.util.ArrayList<>();
        departureService.departNow(gameData, DepartureBatch.moving(permanents, destination(exile, linkedSourceId)),
                DepartureService.Hooks.afterEach((intent, permanent, snapshot, leftFor) -> {
                    if (leftFor != intent.destination().zone()) {
                        return;
                    }
                    log.info("Game {} - {} is exiled by {}",
                            gameData.id, permanent.getCard().getName(), entry.getCard().getName());
                    if (exile.outsideGame()) {
                        gameLogService.append(gameData,
                                GameLog.cardThen(permanent.getCard(), " is removed from the game."));
                        return;
                    }
                    List<Card> cards = leavingCards(permanent);
                    if (linkedSourceId != null) {
                        linkToSource(gameData, entry, exile.sourceLink(), linkedSourceId, permanent, cards);
                    }
                    gameLogService.append(gameData, GameLog.cardThen(permanent.getCard(), exiledText(exile)));
                    exiled.add(permanent.getId());
                    exiledControllers.add(snapshot.controllerId());
                    known.add(lastKnown.get(permanent.getId()));
                    addMovedCards(gameData, permanent.getId(), cards, moved);
                }));
        entry.recordStep(StepKind.EXILE,
                StepOutcome.ofObjects(exiled, exiledControllers, moved).withLastKnownPermanents(known));
        permanentRemovalService.removeOrphanedAuras(gameData);
    }

    static LastKnownCardStats asLastKnown(GameData gameData, GameQueryService gameQueryService, Permanent permanent) {
        return new LastKnownCardStats(permanent.getId(), gameQueryService.getEffectivePower(gameData, permanent),
                gameQueryService.getEffectiveToughness(gameData, permanent),
                gameQueryService.getPermanentManaValue(gameData, permanent),
                gameQueryService.namesOf(gameData, permanent),
                gameQueryService.findPermanentController(gameData, permanent.getId()));
    }

    /** Where "exile", "exile it face down" (CR 406.3), "exile it with this" or "remove it from the game" sends it. */
    private static Destination destination(ExileTargetPermanentEffect exile, UUID linkedSourceId) {
        if (exile.outsideGame()) {
            return Destination.outsideGame();
        }
        if (linkedSourceId != null) {
            return Destination.exiledWith(linkedSourceId);
        }
        return exile.exiledFaceDown() ? Destination.exileFaceDown() : Destination.exile();
    }

    private static String exiledText(ExileTargetPermanentEffect exile) {
        return exile.exiledFaceDown() ? " is exiled face down." : " is exiled.";
    }

    /** The permanent's own card, then the other cards that leave the battlefield with it. */
    static List<Card> leavingCards(Permanent permanent) {
        List<Card> cards = new java.util.ArrayList<>();
        if (permanent.getOriginalCard() != null) {
            cards.add(permanent.getOriginalCard());
        }
        for (Card card : permanent.cardsLeavingBattlefield()) {
            if (cards.stream().noneMatch(listed -> listed.getId().equals(card.getId()))) {
                cards.add(card);
            }
        }
        return cards;
    }

    /**
     * The cards an exiled permanent became in exile, for "the exiled card" (CR 400.7j): each of a merged permanent's
     * (CR 731.3c); none for a token.
     */
    static void addMovedCards(GameData gameData, UUID permanentId, List<Card> cards, List<MovedCard> moved) {
        for (Card card : cards) {
            if (card.isToken()) {
                continue;
            }
            ExiledCardEntry exiled = gameData.findExiledCard(card.getId());
            if (exiled != null) {
                moved.add(new MovedCard(permanentId, card.getId(), Zone.EXILE, exiled.ownerId()));
            }
        }
    }
}
