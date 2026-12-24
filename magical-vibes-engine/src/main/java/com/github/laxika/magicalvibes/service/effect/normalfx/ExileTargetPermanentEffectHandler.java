package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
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
        List<UUID> exiled = new java.util.ArrayList<>();
        List<UUID> exiledControllers = new java.util.ArrayList<>();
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
        UUID linkedSourceId = exile.sourceLink() == null ? null : sourcePermanentId(gameData, entry);
        List<UUID> tokenControllers = new java.util.ArrayList<>();
        List<MovedCard> moved = new java.util.ArrayList<>();
        List<LastKnownCardStats> known = new java.util.ArrayList<>();
        // Every target as it was before any of them left (CR 608.2h), for later steps of the same resolution.
        java.util.Map<UUID, LastKnownCardStats> lastKnown = new java.util.HashMap<>();
        for (Permanent target : targets) {
            UUID targetId = target.getId();
            UUID controllerId = gameQueryService.findPermanentController(gameData, targetId);
            if (controllerId != null) {
                entry.getRemovedPermanentControllers().put(targetId, controllerId);
            }
            entry.rememberLastKnownPermanentCard(targetId, target.getCard());
            entry.getLastKnownPermanentPowers().put(targetId, gameQueryService.getEffectivePower(gameData, target));
            entry.getLastKnownPermanentToughnesses().put(targetId,
                    gameQueryService.getEffectiveToughness(gameData, target));
            lastKnown.put(targetId, asLastKnown(gameData, target));
        }
        exileTogether(gameData, targets, false, () -> {
            for (Permanent target : targets) {
                UUID targetId = target.getId();
                UUID controllerId = entry.getRemovedPermanentControllers().get(targetId);
                List<Card> cards = leavingCards(target);
                boolean removed = linkedSourceId == null
                        ? remove(gameData, exile, target)
                        : permanentRemovalService.removePermanentTo(gameData, target, Destination.exiledWith(linkedSourceId));
                if (removed) {
                    if (linkedSourceId != null) {
                        linkToSource(gameData, entry, exile.sourceLink(), linkedSourceId, target, cards);
                    }
                    exiled.add(targetId);
                    known.add(lastKnown.get(targetId));
                    if (controllerId != null) {
                        exiledControllers.add(controllerId);
                    }
                    addMovedCards(gameData, targetId, cards, moved);
                }
                gameLogService.append(gameData, GameLog.cardThen(target.getCard(), exiledText(exile)));
                log.info("Game {} - {} is exiled by {}",
                        gameData.id, target.getCard().getName(), entry.getCard().getName());

                // Create a token for the exiled permanent's controller if specified
                if (exile.tokenForController() != null && controllerId != null) {
                    tokenControllers.add(controllerId);
                }
            }
        });

        entry.recordStep(StepKind.EXILE,
                StepOutcome.ofObjects(exiled, exiledControllers, moved).withLastKnownPermanents(known));
        permanentRemovalService.removeOrphanedAuras(gameData);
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
        List<UUID> exiled = new java.util.ArrayList<>();
        List<UUID> exiledControllers = new java.util.ArrayList<>();
        List<MovedCard> moved = new java.util.ArrayList<>();
        List<LastKnownCardStats> known = new java.util.ArrayList<>();
        List<Permanent> named = subjectResolutionService.permanents(gameData, entry, exile, exile.subject());
        java.util.Set<UUID> targeted = new java.util.HashSet<>();
        if (exile.subject() instanceof PermanentSubject.AllOf allOf) {
            for (PermanentSubject part : allOf.subjects()) {
                if (part.declaresTarget()) {
                    targeted.addAll(subjectResolutionService.permanentIds(gameData, entry, exile, part));
                }
            }
        }
        // Each as it was before any of them left (CR 608.2h).
        named.forEach(permanent -> known.add(asLastKnown(gameData, permanent)));
        exileTogether(gameData, named, exile.subject().isSet(),
                () -> exileNamed(gameData, entry, exile, named, targeted, exiled, exiledControllers, moved));
        known.removeIf(lastKnown -> !exiled.contains(lastKnown.cardId()));
        entry.recordStep(StepKind.EXILE,
                StepOutcome.ofObjects(exiled, exiledControllers, moved).withLastKnownPermanents(known));
        permanentRemovalService.removeOrphanedAuras(gameData);
    }

    /**
     * Runs {@code removal}, which moves {@code permanents}: two or more, or a set ("exile all creatures"), leave as
     * one event ({@link PermanentRemovalService#removeTogether}).
     */
    private void exileTogether(GameData gameData, List<Permanent> permanents, boolean set, Runnable removal) {
        if (permanents.size() > 1 || set) {
            permanentRemovalService.removeTogether(gameData, permanents, removal);
        } else {
            removal.run();
        }
    }

    private LastKnownCardStats asLastKnown(GameData gameData, Permanent permanent) {
        return new LastKnownCardStats(permanent.getId(), gameQueryService.getEffectivePower(gameData, permanent),
                gameQueryService.getEffectiveToughness(gameData, permanent),
                gameQueryService.getPermanentManaValue(gameData, permanent),
                gameQueryService.namesOf(gameData, permanent),
                gameQueryService.findPermanentController(gameData, permanent.getId()));
    }

    private void exileNamed(GameData gameData, StackEntry entry, ExileTargetPermanentEffect exile,
                            List<Permanent> named, java.util.Set<UUID> targeted, List<UUID> exiled,
                            List<UUID> exiledControllers, List<MovedCard> moved) {
        UUID linkedSourceId = exile.sourceLink() == null ? null : sourcePermanentId(gameData, entry);
        for (Permanent permanent : named) {
            UUID controllerId = gameQueryService.findPermanentController(gameData, permanent.getId());
            if (targeted.contains(permanent.getId())) {
                if (controllerId != null) {
                    entry.getRemovedPermanentControllers().put(permanent.getId(), controllerId);
                }
                entry.rememberLastKnownPermanentCard(permanent.getId(), permanent.getCard());
                entry.getLastKnownPermanentPowers().put(permanent.getId(),
                        gameQueryService.getEffectivePower(gameData, permanent));
                entry.getLastKnownPermanentToughnesses().put(permanent.getId(),
                        gameQueryService.getEffectiveToughness(gameData, permanent));
            }
            if (exile.outsideGame()) {
                if (!permanentRemovalService.removePermanentTo(gameData, permanent, Destination.outsideGame())) {
                    continue;
                }
                gameLogService.append(gameData, GameLog.cardThen(permanent.getCard(), " is removed from the game."));
            } else {
                List<Card> cards = leavingCards(permanent);
                if (linkedSourceId == null
                        ? !remove(gameData, exile, permanent)
                        : !permanentRemovalService.removePermanentTo(gameData, permanent, Destination.exiledWith(linkedSourceId))) {
                    continue;
                }
                if (linkedSourceId != null) {
                    linkToSource(gameData, entry, exile.sourceLink(), linkedSourceId, permanent, cards);
                }
                gameLogService.append(gameData, GameLog.cardThen(permanent.getCard(), exiledText(exile)));
                exiled.add(permanent.getId());
                addMovedCards(gameData, permanent.getId(), cards, moved);
                if (controllerId != null) {
                    exiledControllers.add(controllerId);
                }
            }
            log.info("Game {} - {} is exiled by {}",
                    gameData.id, permanent.getCard().getName(), entry.getCard().getName());
        }
    }

    /** Exiles {@code permanent} unlinked to the source, face down for "exile it face down" (CR 406.3). */
    private boolean remove(GameData gameData, ExileTargetPermanentEffect exile, Permanent permanent) {
        return exile.exiledFaceDown()
                ? permanentRemovalService.removePermanentTo(gameData, permanent, Destination.exileFaceDown())
                : permanentRemovalService.removePermanentToExile(gameData, permanent);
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
