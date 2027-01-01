package com.github.laxika.magicalvibes.service.effect.normalfx;

import java.util.function.ToIntFunction;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.RepeatEffect;
import com.github.laxika.magicalvibes.model.effect.AfterTokensCreatedEffect;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.TokenInstructions;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingTokenCreationReplacement;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.SubstituteTokenInstructions;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.effect.AttackTargetRestriction;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfChosenCreatureEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.trigger.pipeline.ActionEvents;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class CreateTokenEffectHandler implements NormalEffectHandlerBean {

    private final PermanentControlSupport permanentControlSupport;
    private final GameQueryService gameQueryService;
    private final AmountEvaluationService amountEvaluationService;
    private final CreateTokenCopyOfTargetPermanentEffectHandler tokenCopyHandler;
    private final CreateTokenCopyOfChosenCreatureEffectHandler chosenCreatureTokenCopyHandler;
    private final EsixTokenReplacementSupport esixTokenReplacementSupport;
    private final SubjectResolutionService subjectResolutionService;

    public CreateTokenEffectHandler(PermanentControlSupport permanentControlSupport,
                                    GameQueryService gameQueryService,
                                    AmountEvaluationService amountEvaluationService,
                                    CreateTokenCopyOfTargetPermanentEffectHandler tokenCopyHandler,
                                    CreateTokenCopyOfChosenCreatureEffectHandler chosenCreatureTokenCopyHandler,
                                    EsixTokenReplacementSupport esixTokenReplacementSupport,
                                    SubjectResolutionService subjectResolutionService) {
        this.permanentControlSupport = permanentControlSupport;
        this.gameQueryService = gameQueryService;
        this.amountEvaluationService = amountEvaluationService;
        this.tokenCopyHandler = tokenCopyHandler;
        this.chosenCreatureTokenCopyHandler = chosenCreatureTokenCopyHandler;
        this.esixTokenReplacementSupport = esixTokenReplacementSupport;
        this.subjectResolutionService = subjectResolutionService;
    }

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return CreateTokenEffect.class;
    }

    /**
     * Creates the tokens of the player the effect names. Several ("each player creates") each create theirs in a step
     * of their own of one simultaneous event, every number read before the first token is made (CR 608.2h), so each
     * can order their own replacements in turn order (CR 616.1, 101.4) while nobody's tokens are on the battlefield
     * before everybody's are.
     */
    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var e = (CreateTokenEffect) effect;
        List<UUID> creators = subjectResolutionService.players(gameData, entry, e, e.controller());
        if (creators.size() > 1) {
            List<CardEffect> creations = new ArrayList<>();
            List<CardEffect> furtherInvestigations = new ArrayList<>();
            for (UUID creatorId : creators) {
                CreateTokenEffect creation = measured(gameData, entry, e, creatorId);
                int amount = ((Fixed) creation.amount()).value();
                if (e.investigate() && amount > 1) {
                    furtherInvestigations.add(creation.withAmount(amount - 1));
                    creation = creation.withAmount(1);
                }
                creations.add(creation);
            }
            entry.insertEffectsToResolve(entry.getResolvingEffectIndex() + 1, furtherInvestigations);
            spliceTogether(entry, creations);
            return;
        }
        entry.recordStep(StepKind.CREATE_TOKEN, StepOutcome.NONE);
        if (!creators.isEmpty()) {
            resolveForController(gameData, entry, e, creators.getFirst());
        }
    }

    /**
     * Puts {@code creations} next in {@code entry}'s resolution as one event, whose tokens enter together and are what
     * one creation step made.
     */
    static void spliceTogether(StackEntry entry, List<CardEffect> creations) {
        if (creations.size() > 1) {
            entry.beginAddingUp(StepKind.CREATE_TOKEN);
            entry.insertEffectsToResolve(entry.getResolvingEffectIndex() + 1,
                    List.of(new RepeatEffect(new RepeatEffect.AddingUpEnds(StepKind.CREATE_TOKEN), null)));
        }
        entry.spliceSequenceSteps(entry.getResolvingEffectIndex(), creations, creations.size() > 1);
    }

    /**
     * Creates {@code token}'s tokens as the next step of {@code entry}'s resolution, and does the rest of {@code effect}
     * in the step after it ({@link GoesOnAfterCreation}).
     */
    static void createThenGoOn(StackEntry entry, CreateTokenEffect token, CardEffect effect) {
        entry.spliceSequenceSteps(entry.getResolvingEffectIndex(),
                List.of(token, new AfterTokensCreatedEffect(effect)), false);
    }

    /** {@code effect} for {@code creatorId} alone, everything it counts read now from that player's point of view. */
    private CreateTokenEffect measured(GameData gameData, StackEntry entry, CreateTokenEffect effect,
                                       UUID creatorId) {
        AmountContext context = AmountContext.forStackEntry(entry, source(gameData, entry)).withControllerId(creatorId);
        ToIntFunction<DynamicAmount> evaluation = count -> amountEvaluationService.evaluate(gameData, count, context);
        return measured(effect, evaluation).forController(Subjects.player(creatorId))
                .withSimultaneousTokens(effect.simultaneousTokens().stream()
                        .map(other -> measured(other, evaluation)).toList());
    }

    private static CreateTokenEffect measured(CreateTokenEffect effect, ToIntFunction<DynamicAmount> evaluation) {
        return effect.withAmount(evaluation.applyAsInt(effect.amount()))
                .withPowerToughness(evaluation.applyAsInt(effect.profile().power()),
                        evaluation.applyAsInt(effect.profile().toughness()))
                .withInstructions(effect.instructions().measured(evaluation));
    }

    /**
     * The live source permanent when it is still on the battlefield, else its last-known snapshot (e.g. sacrificed as
     * an activation cost).
     */
    private Permanent source(GameData gameData, StackEntry entry) {
        Permanent source = entry.getSourcePermanentId() != null
                ? gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId())
                : null;
        return source != null ? source : entry.getSourcePermanentSnapshot();
    }

    public void resolveForController(GameData gameData, StackEntry entry, CreateTokenEffect effect,
                                     UUID controllerId) {
        AmountContext context = AmountContext.forStackEntry(entry, source(gameData, entry)).withControllerId(controllerId);
        CreateTokenEffect e = effect.withInstructions(effect.instructions().measured(
                count -> amountEvaluationService.evaluate(gameData, count, context)));
        int amount = amountEvaluationService.evaluate(gameData, e.amount(), context);
        int primaryAmount = amount;
        for (CreateTokenEffect simultaneousToken : e.simultaneousTokens()) {
            amount += amountEvaluationService.evaluate(gameData, simultaneousToken.amount(), context);
        }
        if (amount <= 0) {
            return;
        }
        // "Investigate N times" is N separate creation events (CR 701.16a: each investigation creates a Clue), so a
        // "first time you would create tokens" replacement (Esix, Mirrormind Crown, Moonlit Meditation) applies to the
        // first investigation only and a token-addition replacement (Case of the Pilfered Proof) to each one; the
        // rest resolve as their own effect afterwards.
        if (e.investigate() && amount > 1 && e.simultaneousTokens().isEmpty()
                && gameData.pendingTokenCreationReplacement == null
                && entry.getResolvingEffectIndex() >= 0) {
            entry.insertEffectsToResolve(entry.getResolvingEffectIndex() + 1,
                    List.of(e.withAmount(amount - 1)));
            amount = 1;
            primaryAmount = 1;
        }
        if (e.investigate() && gameData.pendingTokenCreationReplacement == null) {
            for (int action = 0; action < amount; action++) {
                ActionEvents.investigated(gameData, controllerId);
            }
        }
        int power = amountEvaluationService.evaluate(gameData, e.profile().power(), context);
        int toughness = amountEvaluationService.evaluate(gameData, e.profile().toughness(), context);

        PendingTokenCreationReplacement pending = gameData.pendingTokenCreationReplacement;
        if (pending != null) {
            gameData.pendingTokenCreationReplacement = null;
            Boolean accepted = gameData.resolvedMayAccepted;
            gameData.resolvedMayAccepted = null;
            if (Boolean.TRUE.equals(accepted)) {
                // The player who would have created the tokens creates the copies instead, with the creating
                // effect's instructions: the replacement changes what is created, not how the tokens enter or what
                // then happens to them.
                SubstituteTokenInstructions instructions = substituteInstructions(gameData, entry, e, controllerId);
                if (pending.copyChosenCreature()) {
                    chosenCreatureTokenCopyHandler.resolveFor(gameData, entry,
                            new CreateTokenCopyOfChosenCreatureEffect(
                                    pending.amount(), pending.replacementPermanentId()), controllerId, instructions);
                } else {
                    tokenCopyHandler.createCopiesOfHost(gameData, entry, pending.replacementPermanentId(),
                            pending.amount(), controllerId, instructions);
                }
                return;
            }
            if (Boolean.FALSE.equals(accepted)) {
                amount = pending.amount();
                power = pending.power();
                toughness = pending.toughness();
            }
        } else {
            if (esixTokenReplacementSupport.offerAttachedCopy(gameData, controllerId, amount, power, toughness)) {
                return;
            }
            if (esixTokenReplacementSupport.offer(gameData, controllerId, amount, power, toughness)) {
                return;
            }
        }

        if (!e.simultaneousTokens().isEmpty()) amount = primaryAmount;

        permanentControlSupport.createByStep(gameData, entry, controllerId, e, amount, power, toughness,
                attackSide(gameData, entry, e));
    }

    /**
     * What the blueprint's attacking tokens may attack: the player its stated attack target names ("that's attacking
     * that player"), worked out as the effect is applied, or {@code null} for their controller's choice (CR 508.4).
     */
    private AttackTargetRestriction.Side attackSide(GameData gameData, StackEntry entry, CreateTokenEffect e) {
        AttackTargetRestriction restriction = e.instructions().attackTarget();
        return restriction == null ? null : new AttackTargetRestriction.Side(
                subjectResolutionService.player(gameData, entry, e, restriction.player()),
                restriction.planeswalkersTheyControl());
    }

    /**
     * The instructions of {@code e} the substitutes of a "create ... instead" replacement keep: they enter tapped, or
     * tapped and attacking (what each attacks chosen by their controller, CR 508.4, and only on that player's turn
     * during combat, as the replaced tokens would), with the +1/+1 counters the tokens would have entered with, are
     * exiled at end of combat or at the next end step, and gain the keywords the tokens would have gained until end of
     * turn.
     */
    private SubstituteTokenInstructions substituteInstructions(GameData gameData, StackEntry entry, CreateTokenEffect e,
                                                               UUID controllerId) {
        boolean attacks = e.instructions().attacking() && controllerId.equals(gameData.activePlayerId)
                && gameData.currentStep != null && gameData.currentStep.isCombatPhase();
        TokenInstructions instructions = attacks ? e.instructions() : e.instructions().withAttacking(false);
        // "A token that's attacking that player": the substitutes attack that player too.
        AttackTargetRestriction.Side side = attacks ? attackSide(gameData, entry, e) : null;
        return new SubstituteTokenInstructions(
                CreateTokenCopyOfTargetPermanentEffect.ofTarget().withInstructions(instructions),
                side == null ? null : side.playerId(), null);
    }
}
