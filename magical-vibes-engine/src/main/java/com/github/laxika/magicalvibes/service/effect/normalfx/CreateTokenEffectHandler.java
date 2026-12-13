package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.TemporaryGlobalTriggeredAbility;
import com.github.laxika.magicalvibes.model.Ability;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.AbilityEffects;
import com.github.laxika.magicalvibes.model.PendingTokenCreationReplacement;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.SubstituteTokenInstructions;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.AttackTargetRestriction;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CardSubject;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfChosenCreatureEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.replacement.TokenCreationEvent;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.DelayedExiledCardReturns;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.trigger.pipeline.ActionEvents;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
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
    private final ChooseAttackTargetsForCreatedTokensEffectHandler attackTargetsHandler;
    private final SubjectResolutionService subjectResolutionService;

    public CreateTokenEffectHandler(PermanentControlSupport permanentControlSupport,
                                    GameQueryService gameQueryService,
                                    AmountEvaluationService amountEvaluationService,
                                    CreateTokenCopyOfTargetPermanentEffectHandler tokenCopyHandler,
                                    CreateTokenCopyOfChosenCreatureEffectHandler chosenCreatureTokenCopyHandler,
                                    EsixTokenReplacementSupport esixTokenReplacementSupport,
                                    ChooseAttackTargetsForCreatedTokensEffectHandler attackTargetsHandler,
                                    SubjectResolutionService subjectResolutionService) {
        this.permanentControlSupport = permanentControlSupport;
        this.gameQueryService = gameQueryService;
        this.amountEvaluationService = amountEvaluationService;
        this.tokenCopyHandler = tokenCopyHandler;
        this.chosenCreatureTokenCopyHandler = chosenCreatureTokenCopyHandler;
        this.esixTokenReplacementSupport = esixTokenReplacementSupport;
        this.attackTargetsHandler = attackTargetsHandler;
        this.subjectResolutionService = subjectResolutionService;
    }

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return CreateTokenEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var e = (CreateTokenEffect) effect;
        int createdBefore = entry.getCreatedPermanentIds().size();
        // "Its controller creates": the player the blueprint's token controller names, read again when a token-creation
        // replacement's answer resolves this effect once more.
        List<UUID> creators = subjectResolutionService.players(gameData, entry, e, e.controller());
        // Resolved again once an earlier player's replacement order is answered, going on with the next player.
        UUID waitingCreator = gameData.simultaneousTokenEntry != null
                ? gameData.simultaneousTokenEntry.takeWaitingCreator() : null;
        if (waitingCreator != null) {
            gameData.rerunCurrentEffectAfterInteraction = false;
        }
        // Resolved again once a replacement offer or order is answered: the step already recorded what it created
        // before (the earlier players' tokens), so this run adds to it.
        boolean resumed = gameData.pendingTokenCreationReplacement != null || waitingCreator != null;
        int first = 0;
        // With several creators ("each player who controls the most creatures investigates") the answer resumes at the
        // player the offer was made to, or the one after the player who ordered, so those before don't create again.
        if (creators.size() > 1 && waitingCreator != null) {
            first = Math.max(0, creators.indexOf(waitingCreator));
        } else if (creators.size() > 1 && gameData.pendingTokenCreationReplacement != null) {
            first = Math.max(0, creators.indexOf(gameQueryService.findPermanentController(
                    gameData, gameData.pendingTokenCreationReplacement.replacementPermanentId())));
        }
        // Every creator's tokens enter at the same time ("each player creates …", The Pit's ruling): one event, the
        // tokens of each creation hidden from the others' placement and their enters abilities checked once all are on
        // the battlefield (CR 614.12, 603.6a). Each creation starts with the event's earlier tokens kept off the
        // battlefield until the event ends. A creation that stops for a replacement choice keeps the event open, and the
        // creations after the answer join it.
        boolean together = creators.size() > 1;
        if (together) {
            gameData.beginSimultaneousTokenEntry();
        }
        try {
            for (int index = first; index < creators.size(); index++) {
                gameData.hideSimultaneousTokenEntryTokens();
                resolveForController(gameData, entry, e, creators.get(index));
                if (gameData.pendingTokenCreationReplacement != null) {
                    break;
                }
                // Players who must order their replacements do so one at a time, in APNAP order (CR 616.1, 101.4): the
                // next one waits for this one's answer, and this effect goes on with them once it is given.
                if (index + 1 < creators.size() && gameData.effectResolutionDepth > 0
                        && gameData.resolvingEntry == entry && awaitsTokenCreationOrder(gameData)) {
                    gameData.simultaneousTokenEntry.waitWithCreator(creators.get(index + 1));
                    gameData.rerunCurrentEffectAfterInteraction = true;
                    break;
                }
            }
        } finally {
            if (together) {
                gameData.endSimultaneousTokenEntry();
            }
        }
        recordCreated(gameData, entry, createdBefore, resumed);
    }

    /**
     * Whether a creation stopped for its player to order its replacements or make Jinnie Fay's choice, an answer that
     * finishes that creation by itself ({@code ChoiceHandlerService.finishReplacementEvent}).
     */
    private static boolean awaitsTokenCreationOrder(GameData gameData) {
        PendingInteraction.ColorChoice choice =
                gameData.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        return choice != null && (choice.context() instanceof ChoiceContext.JinnieFayTokenChoice
                || choice.context() instanceof ChoiceContext.ReplacementEffectOrder order
                && order.event() instanceof TokenCreationEvent);
    }

    /**
     * The step's result: the tokens it created (those {@code entry} recorded after the first {@code createdBefore}),
     * whoever made them, and their controllers. A creation that waits for a replacement choice records those created
     * before it and is resolved again once the choice is made, that run adding the rest ({@code resumed}).
     */
    private void recordCreated(GameData gameData, StackEntry entry, int createdBefore, boolean resumed) {
        List<UUID> created = List.copyOf(entry.getCreatedPermanentIds()
                .subList(Math.min(createdBefore, entry.getCreatedPermanentIds().size()),
                        entry.getCreatedPermanentIds().size()));
        List<UUID> controllers = new ArrayList<>();
        for (UUID tokenId : created) {
            UUID controllerId = gameQueryService.findPermanentController(gameData, tokenId);
            if (controllerId != null) {
                controllers.add(controllerId);
            }
        }
        StepOutcome outcome = StepOutcome.ofObjects(created, controllers);
        if (resumed) {
            entry.addToStep(StepKind.CREATE_TOKEN, outcome);
        } else {
            entry.recordStep(StepKind.CREATE_TOKEN, outcome);
        }
    }

    public void resolveForController(GameData gameData, StackEntry entry, CreateTokenEffect e,
                                     UUID controllerId) {
        // Source-relative amounts use the live source permanent when it is still on the
        // battlefield, else the last-known snapshot (e.g. sacrificed as an activation cost).
        Permanent source = entry.getSourcePermanentId() != null
                ? gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId())
                : null;
        if (source == null) {
            source = entry.getSourcePermanentSnapshot();
        }
        AmountContext context = AmountContext.forStackEntry(entry, source).withControllerId(controllerId);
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
        int power = amountEvaluationService.evaluate(gameData, e.power(), context);
        int toughness = amountEvaluationService.evaluate(gameData, e.toughness(), context);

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

        int createdFromIndex = entry.getCreatedPermanentIds().size();
        CardEffect deathReturn = deathReturn(e, entry);
        // That card as it is exiled now, with the ability that exiled it as a cost resolving (CR 400.7j, 603.7c).
        var deathReturnReferents = deathReturn == null ? null
                : DelayedExiledCardReturns.exiled(gameData, List.of(entry.getCard().getId()));
        List<UUID> createdIds = permanentControlSupport.applyCreateToken(gameData, controllerId,
                deathReturn == null ? e : withoutDeathReturn(e), amount, entry.getCard().getSetCode(), power,
                toughness);
        if (deathReturn != null) {
            // "Return [this] to the battlefield when that token dies" (Tatsumasa, the Dragon's Fang): a delayed triggered
            // ability about the token, with no stated duration, controlled by the resolving ability's controller
            // (CR 603.7a, 603.7b, 603.7e).
            for (UUID createdId : createdIds) {
                if (gameQueryService.findPermanentById(gameData, createdId) != null) {
                    gameData.temporaryGlobalTriggeredAbilities.add(TemporaryGlobalTriggeredAbility.about(
                            entry.getControllerId(), entry.getCard(),
                            new TriggeredAbility(Triggers.dies(ObjectRelation.THIS), deathReturn), createdId,
                            entry.getSourcePermanentId(), false).withReferents(deathReturnReferents));
                }
            }
        }
        // The tokens' controller may differ from the one that created them (Crafty Cutpurse); only the active
        // player's tokens attack, and their controller chooses what each one attacks once creation has finished (CR 508.4).
        UUID tokenController = createdIds.isEmpty()
                ? controllerId : gameQueryService.findPermanentController(gameData, createdIds.getFirst());
        if (e.tappedAndAttacking() && tokenController.equals(gameData.activePlayerId)
                && gameData.currentStep != null && gameData.currentStep.isCombatPhase()) {
            attackTargetsHandler.createdTokensAttack(gameData, entry, tokenController, createdFromIndex, false,
                    attackSide(gameData, entry, e));
        }
        entry.getCreatedPermanentIds().addAll(createdIds);
    }

    /**
     * What the blueprint's attacking tokens may attack: the player its stated attack target names ("that's attacking
     * that player"), worked out as the effect is applied, or {@code null} for their controller's choice (CR 508.4).
     */
    private AttackTargetRestriction.Side attackSide(GameData gameData, StackEntry entry, CreateTokenEffect e) {
        AttackTargetRestriction restriction = e.attackTarget();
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
        boolean attacks = e.tappedAndAttacking() && controllerId.equals(gameData.activePlayerId)
                && gameData.currentStep != null && gameData.currentStep.isCombatPhase();
        Map<CounterType, Integer> counters = e.initialPlusOnePlusOneCounters() > 0
                ? Map.of(CounterType.PLUS_ONE_PLUS_ONE, e.initialPlusOnePlusOneCounters()) : Map.of();
        CreateTokenCopyOfTargetPermanentEffect copyEffect = new CreateTokenCopyOfTargetPermanentEffect(
                List.of(), Set.of(), null, null, counters, false, e.exileAtEndStep(), false, attacks, false, false,
                null, Set.of(), false, List.of(), List.of(), e.tapped() || e.tappedAndAttacking(), false,
                new Fixed(1), e.exileAtEndOfCombat(), Set.of(), attacks);
        // "A token that's attacking that player": the substitutes attack that player too.
        AttackTargetRestriction.Side side = attacks ? attackSide(gameData, entry, e) : null;
        UUID attackTargetId = side == null ? null : side.playerId();
        Set<Keyword> grantedKeywords = e.grantedKeywordsUntilEndOfTurn();
        if (grantedKeywords == null || grantedKeywords.isEmpty()) {
            return new SubstituteTokenInstructions(copyEffect, attackTargetId, null);
        }
        return new SubstituteTokenInstructions(copyEffect, attackTargetId, (game, tokens) -> tokens.forEach(token ->
                game.addEffectOnPermanent(entry, new GrantKeywordEffect(Set.copyOf(grantedKeywords), Subjects.target()),
                        token.getId(), Duration.UNTIL_END_OF_TURN)));
    }

    /**
     * The delayed "return this card from exile when that token dies" trigger a blueprint authors as a death
     * ability over {@code cardsThisWay(EXILE)} (Tatsumasa, the Dragon's Fang, exiled to pay its own activation
     * cost), bound to the card that created the token, or {@code null} when it has none. It is a delayed trigger
     * (CR 603.7), not an ability of the token, so it still triggers while the token has lost its abilities.
     */
    private static CardEffect deathReturn(CreateTokenEffect token, StackEntry entry) {
        if (token.tokenEffects() == null || entry.getCard() == null) {
            return null;
        }
        return token.tokenEffects().stream()
                .filter(CreateTokenEffectHandler::isDeathReturnPlaceholder)
                .findFirst()
                .map(ability -> AbilityEffects.effectsOf(ability).getFirst())
                .orElse(null);
    }

    private static CreateTokenEffect withoutDeathReturn(CreateTokenEffect token) {
        return token.withTokenEffects(token.tokenEffects().stream()
                .filter(ability -> !isDeathReturnPlaceholder(ability))
                .toList());
    }

    private static boolean isDeathReturnPlaceholder(Ability ability) {
        return ability instanceof TriggeredAbility triggered && triggered.hasTrigger(Triggers.dies(ObjectRelation.THIS))
                && AbilityEffects.effectsOf(ability).getFirst()
                instanceof PutCardsOntoBattlefieldEffect put
                // A token's own dies ability has no earlier step to read: this names what the maker exiled.
                && put.cards() instanceof CardSubject.CardsThisWay thisWay && thisWay.kind() == StepKind.EXILE;
    }
}
