package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.rules.AttachmentEvent;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.AttachCreatedTokensToHostsEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenAttachedToTargetEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.aura.AuraAttachmentService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.duration.DurationClock;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class CreateTokenAttachedToTargetEffectHandler implements NormalEffectHandlerBean {

    private final PermanentControlSupport permanentControlSupport;
    private final DurationClock durationClock;
    private final GameQueryService gameQueryService;
    private final AmountEvaluationService amountEvaluationService;
    private final AuraAttachmentService auraAttachmentService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final PlayerInputService playerInputService;
    private final SubjectResolutionService subjectResolutionService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return CreateTokenAttachedToTargetEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var e = (CreateTokenAttachedToTargetEffect) effect;
        int createdBefore = entry.getCreatedPermanentIds().size();
        if (e.playerHost() != null) {
            if (resolve(gameData, entry, e, subjectResolutionService.players(gameData, entry, e, e.playerHost()),
                    createdBefore)) {
                recordCreated(gameData, entry, createdBefore);
            }
            return;
        }
        if (e.subject() instanceof PermanentSubject.Triggering) {
            if (resolveOneOfTriggeringPermanents(gameData, entry, e)) {
                recordCreated(gameData, entry, createdBefore);
            }
            return;
        }
        if (!(e.subject() instanceof PermanentSubject.Target)) {
            if (resolve(gameData, entry, e, subjectResolutionService.permanents(gameData, entry, e, e.subject())
                    .stream().map(Permanent::getId).toList(), createdBefore)) {
                recordCreated(gameData, entry, createdBefore);
            }
            return;
        }
        List<UUID> targetIds = entry.targetsForEffect(e);
        // Unbound effects may store their single target separately from the flat target list.
        // An empty bound group must stay empty even if another group still has a target.
        if (targetIds.isEmpty() && entry.targetsForBoundEffectGroup(e) == null && entry.getTargetId() != null) {
            targetIds = List.of(entry.getTargetId());
        }
        if (resolve(gameData, entry, e, targetIds, createdBefore)) {
            recordCreated(gameData, entry, createdBefore);
        }
    }

    /**
     * Resolves {@code e} for {@code targetIds} as a step of its own and records it (an "up to one target" Role's
     * creation, {@code CreateTokenAttachedToUpToOneTargetEffectHandler}), or leaves the record to the attach step a
     * stopped creation inserts.
     */
    void resolveStep(GameData gameData, StackEntry entry, CreateTokenAttachedToTargetEffect e, List<UUID> targetIds) {
        int createdBefore = entry.getCreatedPermanentIds().size();
        if (resolve(gameData, entry, e, targetIds, createdBefore)) {
            recordCreated(gameData, entry, createdBefore);
        }
    }

    /** The step's result: the tokens it created and their controllers ("when you do", Curse of the Werefox). */
    private void recordCreated(GameData gameData, StackEntry entry, int createdBefore) {
        List<UUID> created = List.copyOf(entry.getCreatedPermanentIds()
                .subList(createdBefore, entry.getCreatedPermanentIds().size()));
        List<UUID> controllers = new ArrayList<>();
        for (UUID tokenId : created) {
            UUID controllerId = gameQueryService.findPermanentController(gameData, tokenId);
            if (controllerId != null) {
                controllers.add(controllerId);
            }
        }
        entry.recordStep(StepKind.CREATE_TOKEN, StepOutcome.ofObjects(created, controllers));
    }

    /**
     * "Attached to that creature" / "to one of them": the token is attached to the permanent whose event made the ability
     * trigger, or to one of them that still fits it, which its controller chooses as it resolves when there are several
     * (not a target).
     *
     * @return whether the step finished without asking
     */
    private boolean resolveOneOfTriggeringPermanents(GameData gameData, StackEntry entry,
                                                  CreateTokenAttachedToTargetEffect e) {
        List<UUID> candidates = triggeringCandidates(gameData, entry, e);
        if (candidates.size() > 1) {
            candidates = gameQueryService.choosablePermanentIds(gameData, candidates);
        }
        if (candidates.size() > 1) {
            gameData.interaction.setPermanentChoiceContext(
                    new PermanentChoiceContext.CreateTokenAttachedToOneOfTriggeringPermanents(e));
            playerInputService.beginPermanentChoice(gameData, entry.getControllerId(), candidates,
                    "Choose one of the creatures that entered to attach the token to.");
            return false;
        }
        return resolve(gameData, entry, e, candidates, entry.getCreatedPermanentIds().size());
    }

    /** Attaches the token of the effect waiting in {@code context} to the chosen {@code chosenPermanentId}. */
    public void completeTriggeringPermanentChoice(
            GameData gameData, UUID chosenPermanentId,
            PermanentChoiceContext.CreateTokenAttachedToOneOfTriggeringPermanents context) {
        StackEntry entry = gameData.pendingEffectResolutionEntry;
        if (entry == null) {
            throw new IllegalStateException("No effect is waiting for a creature choice");
        }
        if (!triggeringCandidates(gameData, entry, context.effect()).contains(chosenPermanentId)) {
            throw new IllegalStateException("Choose one of the creatures that entered");
        }
        int createdBefore = entry.getCreatedPermanentIds().size();
        if (resolve(gameData, entry, context.effect(), List.of(chosenPermanentId), createdBefore)) {
            recordCreated(gameData, entry, createdBefore);
        }
    }

    private List<UUID> triggeringCandidates(GameData gameData, StackEntry entry,
                                            CreateTokenAttachedToTargetEffect e) {
        List<UUID> triggeringIds = subjectResolutionService.permanentIds(gameData, entry, e, Subjects.triggeringAll());
        return triggeringIds.stream()
                .filter(id -> {
                    Permanent permanent = gameQueryService.findPermanentById(gameData, id);
                    return permanent != null && (e.targetFilter() == null
                            || predicateEvaluationService.matchesPermanentPredicate(gameData, permanent,
                            e.targetFilter()));
                })
                .toList();
    }

    /**
     * Creates the token attached to each host in turn, each host's creation its own event. One its creating player stops
     * to order its replacements (CR 616.1) finishes after the answer, so its tokens are attached by an inserted
     * {@link AttachCreatedTokensToHostsEffect} step once every token it made is known, and the hosts after it get their
     * tokens in steps of their own after that one. That attach step records this step's CREATE_TOKEN result, every token
     * made from {@code stepCreatedFrom} on, once they are all known ("when you do", Curse of the Werefox), so this step
     * records none as it stops.
     *
     * @return whether every creation finished without stopping
     */
    boolean resolve(GameData gameData, StackEntry entry, CreateTokenAttachedToTargetEffect e,
                    List<UUID> targetIds, int stepCreatedFrom) {
        for (int i = 0; i < targetIds.size(); i++) {
            if (!createAttachedToken(gameData, entry, e, targetIds.get(i))) {
                List<CardEffect> rest = new ArrayList<>();
                // From the step's first token: those of the hosts before this one are attached already.
                rest.add(new AttachCreatedTokensToHostsEffect(stepCreatedFrom, List.of(targetIds.get(i))));
                targetIds.subList(i + 1, targetIds.size()).forEach(hostId -> rest.add(e.playerHost() != null
                        ? CreateTokenAttachedToTargetEffect.attachedToPlayer(e.token(), Subjects.player(hostId))
                        : new CreateTokenAttachedToTargetEffect(e.token(), e.targetControllerRelation(),
                                e.targetFilter(), Subjects.named(hostId))));
                entry.insertEffectsToResolve(entry.getResolvingEffectIndex() + 1, rest);
                return false;
            }
        }
        return true;
    }

    /** @return false when the creation stopped for its replacements' order, so nothing was attached yet */
    private boolean createAttachedToken(GameData gameData, StackEntry entry,
                                        CreateTokenAttachedToTargetEffect e, UUID targetId) {
        if (e.playerHost() != null) {
            return createAttachedToPlayer(gameData, entry, e, targetId);
        }
        Permanent target = gameQueryService.findPermanentById(gameData, targetId);
        UUID targetControllerId = target == null
                ? null : gameQueryService.findPermanentController(gameData, target.getId());
        boolean targetControllerMatches = switch (e.targetControllerRelation()) {
            case SELF -> entry.getControllerId().equals(targetControllerId);
            case OPPONENT -> targetControllerId != null && !entry.getControllerId().equals(targetControllerId);
            case ANY -> true;
        };
        if (target == null || !targetControllerMatches
                || e.targetFilter() != null
                && !predicateEvaluationService.matchesPermanentPredicate(gameData, target, e.targetFilter())) {
            return true;
        }

        Permanent source = entry.getSourcePermanentId() == null
                ? entry.getSourcePermanentSnapshot()
                : gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId());
        AmountContext context = AmountContext.forStackEntry(entry, source);
        int amount = amountEvaluationService.evaluate(gameData, e.token().amount(), context);
        if (amount <= 0) {
            return true;
        }
        int power = amountEvaluationService.evaluate(gameData, e.token().power(), context);
        int toughness = amountEvaluationService.evaluate(gameData, e.token().toughness(), context);

        Card preview = TokenCardFactory.create(e.token(), power, toughness, entry.getCard().getSetCode());
        Permanent previewPermanent = new Permanent(preview);
        if (!auraAttachmentService.canEnchant(gameData, preview, entry.getControllerId(), target)
                || gameQueryService.hasProtectionFromSource(gameData, target, previewPermanent)) {
            return true;
        }

        List<UUID> createdIds = permanentControlSupport.applyCreateToken(
                gameData, entry.getControllerId(), e.token(), amount,
                entry.getCard().getSetCode(), power, toughness);
        entry.getCreatedPermanentIds().addAll(createdIds);
        if (createdIds.isEmpty() && gameData.interaction.isAwaitingInput()
                && gameData.pendingTokenCreationReplacement == null && entry.getResolvingEffectIndex() >= 0) {
            return false;
        }

        for (UUID createdId : createdIds) {
            Permanent role = gameQueryService.findPermanentById(gameData, createdId);
            if (role == null || !auraAttachmentService.canEnchant(
                    gameData, role.getCard(), entry.getControllerId(), target)) {
                continue;
            }
            durationClock.sourceUnattached(gameData, role.getId());
            role.setAttachedTo(target.getId());
            role.setTimestamp(gameData.nextTimestamp());
            gameData.rulesEvents.occur(new AttachmentEvent.AuraAttached(role, target.getId()));
        }
        return true;
    }

    /**
     * Creates the Aura token attached to the player {@code playerId}; none when the token couldn't enchant that player
     * (CR 303.4g).
     *
     * @return false when the creation stopped for its replacements' order, so nothing was attached yet
     */
    private boolean createAttachedToPlayer(GameData gameData, StackEntry entry, CreateTokenAttachedToTargetEffect e,
                                           UUID playerId) {
        if (playerId == null || !gameData.playerIds.contains(playerId)) {
            return true;
        }
        Permanent source = entry.getSourcePermanentId() == null
                ? entry.getSourcePermanentSnapshot()
                : gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId());
        if (source == null) {
            source = entry.getSourcePermanentSnapshot();
        }
        AmountContext context = AmountContext.forStackEntry(entry, source);
        int amount = amountEvaluationService.evaluate(gameData, e.token().amount(), context);
        if (amount <= 0) {
            return true;
        }
        int power = amountEvaluationService.evaluate(gameData, e.token().power(), context);
        int toughness = amountEvaluationService.evaluate(gameData, e.token().toughness(), context);
        Card preview = TokenCardFactory.create(e.token(), power, toughness, entry.getCard().getSetCode());
        if (!auraAttachmentService.canEnchantPlayer(gameData, preview, entry.getControllerId(), playerId)) {
            return true;
        }

        List<UUID> createdIds = permanentControlSupport.applyCreateToken(
                gameData, entry.getControllerId(), e.token(), amount,
                entry.getCard().getSetCode(), power, toughness);
        entry.getCreatedPermanentIds().addAll(createdIds);
        if (createdIds.isEmpty() && gameData.interaction.isAwaitingInput()
                && gameData.pendingTokenCreationReplacement == null && entry.getResolvingEffectIndex() >= 0) {
            return false;
        }
        for (UUID createdId : createdIds) {
            Permanent aura = gameQueryService.findPermanentById(gameData, createdId);
            if (aura == null || !auraAttachmentService.canEnchantPlayer(
                    gameData, aura.getCard(), entry.getControllerId(), playerId)) {
                continue;
            }
            durationClock.sourceUnattached(gameData, aura.getId());
            aura.setAttachedTo(playerId);
            aura.setTimestamp(gameData.nextTimestamp());
            gameData.rulesEvents.occur(new AttachmentEvent.AuraAttached(aura, playerId));
        }
        return true;
    }
}
