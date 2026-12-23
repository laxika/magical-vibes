package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.Ability;
import com.github.laxika.magicalvibes.model.BattlefieldEntryRequest;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.PendingTokenEntry;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.SimultaneousTokenEntry;
import com.github.laxika.magicalvibes.model.action.DelayedPermanentAction;
import com.github.laxika.magicalvibes.model.action.DelayedPermanentActionKind;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.AttackTargetRestriction;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.replacement.TokenCreationEvent;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.replacement.ReplacementOrderService;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryService;
import com.github.laxika.magicalvibes.service.battlefield.DelayedPermanentActions;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.GainableAbilities;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Shared permanent-control/token helpers used by every "normal" Permanent Control effect handler
 * and by other services (mill, counter, misc triggers).
 *
 * <p>Extracted verbatim from {@code PermanentControlResolutionService}; behavior is identical.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PermanentControlSupport {
    @org.springframework.beans.factory.annotation.Autowired
    @org.springframework.context.annotation.Lazy
    private com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryBatchSupport battlefieldEntryBatchSupport;

    private final BattlefieldEntryService battlefieldEntryService;
    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;

    @org.springframework.beans.factory.annotation.Autowired
    @org.springframework.context.annotation.Lazy
    private com.github.laxika.magicalvibes.service.replacement.ReplacementOrderService replacementOrderService;

    public List<UUID> applyCreateToken(GameData gameData, UUID controllerId, CreateTokenEffect token, String sourceSetCode) {
        if (!(token.amount() instanceof Fixed fixed)) {
            throw new IllegalStateException("Dynamic token counts must be evaluated before applyCreateToken: " + token.amount());
        }
        return applyCreateToken(gameData, controllerId, token, fixed.value(), sourceSetCode);
    }

    /**
     * Creates {@code amount} tokens from the blueprint; the count is already evaluated by the caller.
     * Returns the ids of the created token permanents (used by callers that must act on the new
     * tokens later in the same resolution, e.g. Gilt-Leaf Ambush's clash-win deathtouch grant).
     */
    public List<UUID> applyCreateToken(GameData gameData, UUID controllerId, CreateTokenEffect token, int amount, String sourceSetCode) {
        return applyCreateToken(gameData, controllerId, token, amount, sourceSetCode,
                fixedStat(token.power(), token), fixedStat(token.toughness(), token));
    }

    private static int fixedStat(DynamicAmount stat, CreateTokenEffect token) {
        if (!(stat instanceof Fixed fixed)) {
            throw new IllegalStateException(
                    "Dynamic token power/toughness must be evaluated before applyCreateToken: " + token.tokenName());
        }
        return fixed.value();
    }

    /**
     * Creates {@code amount} tokens with the given already-evaluated power/toughness (dynamic-P/T
     * blueprints like Phyrexian Rebirth's X/X token are resolved by {@code CreateTokenEffectHandler}).
     */
    public List<UUID> applyCreateToken(GameData gameData, UUID controllerId, CreateTokenEffect token, int amount,
                                       String sourceSetCode, int power, int toughness) {
        return applyCreateToken(gameData, controllerId, token, amount, sourceSetCode, power, toughness, List.of());
    }

    /** As above, with {@code additionalAbilities} on each token as well. */
    public List<UUID> applyCreateToken(GameData gameData, UUID controllerId, CreateTokenEffect token, int amount,
                                       String sourceSetCode, int power, int toughness,
                                       List<Ability> additionalAbilities) {
        return createOrdered(gameData, controllerId, token, amount, sourceSetCode, power, toughness,
                additionalAbilities, null);
    }

    /**
     * As {@link #applyCreateToken(GameData, UUID, CreateTokenEffect, int, String, int, int)}, each token that enters
     * attacking attacking only what {@code side} leaves ("a tapped token that's attacking that player").
     */
    public List<UUID> applyCreateTokenAttacking(GameData gameData, UUID controllerId, CreateTokenEffect token,
                                                int amount, String sourceSetCode, int power, int toughness,
                                                AttackTargetRestriction.Side side) {
        return createOrdered(gameData, controllerId, token, amount, sourceSetCode, power, toughness, List.of(), side);
    }

    /**
     * Creates the tokens after the player creating them has ordered the count replacements, additions and Jinnie
     * Fay's replacement (CR 616.1), so the creation may pause for the order prompt or Jinnie Fay's choice and then
     * continue through {@link #applyCreateTokenAfterReplacementOrder}. An event creating no token is no event: nothing
     * replaces it. The creating effect resolved again once {@code controllerId} has answered creates the event they
     * ordered ({@link GameData#orderedTokenCreation}).
     */
    private List<UUID> createOrdered(GameData gameData, UUID controllerId, CreateTokenEffect token, int amount,
                                     String sourceSetCode, int power, int toughness,
                                     List<Ability> additionalAbilities, AttackTargetRestriction.Side side) {
        TokenCreationEvent ordered = gameData.orderedTokenCreation;
        if (ordered != null && ordered.controllerId().equals(controllerId)) {
            gameData.orderedTokenCreation = null;
            return applyCreateTokenAfterReplacementOrder(gameData, ordered);
        }
        TokenCreationEvent event = new TokenCreationEvent(
                controllerId, Math.max(amount, 0), Set.of(), token, power, toughness, sourceSetCode,
                additionalAbilities, token.primaryType() == CardType.CREATURE, simultaneousTokenGroups(token))
                .withAttackSide(side);
        if (event.amount() <= 0) {
            return List.of();
        }
        var outcome = replacementOrderService.run(gameData, event);
        if (outcome instanceof ReplacementOrderService.Outcome.Completed<TokenCreationEvent> completed) {
            return applyCreateTokenAfterReplacementOrder(gameData, completed.event());
        }
        return List.of();
    }

    /**
     * Begins a run of a creating effect: when it is resolved again because a creator has ordered their replacements
     * ({@link #waitForTokenCreationOrder}), the creator it goes on with, whose next creation creates the tokens they
     * ordered; otherwise {@code null}.
     */
    public static UUID resumedTokenCreator(GameData gameData) {
        TokenCreationEvent ordered = gameData.orderedTokenCreation;
        if (ordered == null) {
            return null;
        }
        gameData.rerunCurrentEffectAfterInteraction = false;
        return ordered.controllerId();
    }

    /**
     * Whether the creation {@code entry}'s resolving effect just attempted stopped for its creator to order the
     * replacements ({@link #awaitsTokenCreationOrder}). The effect then stops too, and is resolved again once the
     * creator answers, creating the ordered tokens and going on with what it does with them (CR 608.2c), and with the
     * next creator, so players order one at a time, in APNAP order (CR 616.1, 101.4).
     */
    public static boolean waitForTokenCreationOrder(GameData gameData, StackEntry entry) {
        if (gameData.effectResolutionDepth > 0 && gameData.resolvingEntry == entry && awaitsTokenCreationOrder(gameData)) {
            gameData.rerunCurrentEffectAfterInteraction = true;
            return true;
        }
        return false;
    }

    /**
     * Whether the token creation just attempted stopped for its creator to order its replacements or make Jinnie Fay's
     * choice, or for the tokens' controller to make an as-enters choice of theirs. A creating effect that sees this waits ({@link GameData#rerunCurrentEffectAfterInteraction}): it is
     * resolved again once the answer is given, then creates the ordered tokens and goes on with them.
     */
    public static boolean awaitsTokenCreationOrder(GameData gameData) {
        PendingInteraction.ColorChoice choice =
                gameData.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        TokenCreationEvent event = null;
        if (choice != null && choice.context() instanceof ChoiceContext.JinnieFayTokenChoice jinnieFay) {
            event = jinnieFay.event();
        } else if (choice != null && choice.context() instanceof ChoiceContext.ReplacementEffectOrder order
                && order.event() instanceof TokenCreationEvent tokens) {
            event = tokens;
        }
        // A token-copy creation is finished by the answer itself (TokenCopySupport).
        return event != null && event.copyBatch() == null || awaitsTokenEntryChoice(gameData);
    }

    /** Whether a blueprint's tokens wait for one of their as-enters choices before they enter. */
    private static boolean awaitsTokenEntryChoice(GameData gameData) {
        PermanentChoiceContext.AuraEntryBatchChoice batch = gameData.pendingBattlefieldEntryBatch;
        return gameData.interaction.isAwaitingInput() && batch != null && batch.tokenEntry() != null
                && batch.tokenEntry().event() != null;
    }

    /**
     * Creates the tokens of an event whose count replacements and additions have all been applied, in
     * the order the creating player chose. The event's counts are final, so those replacements are not
     * applied again; the event's added tokens (simultaneous tokens and every addition's tokens) are
     * created with the blueprint's tokens.
     */
    public List<UUID> applyCreateTokenAfterReplacementOrder(GameData gameData, TokenCreationEvent event) {
        return createInOneEvent(gameData, event);
    }

    private static List<TokenCreationEvent.TokenGroup> simultaneousTokenGroups(CreateTokenEffect token) {
        List<TokenCreationEvent.TokenGroup> groups = new ArrayList<>();
        for (CreateTokenEffect simultaneousToken : token.simultaneousTokens()) {
            if (!(simultaneousToken.amount() instanceof Fixed fixedAmount)) {
                throw new IllegalStateException("Simultaneous token counts must be evaluated");
            }
            groups.add(new TokenCreationEvent.TokenGroup(simultaneousToken, fixedAmount.value()));
        }
        return groups;
    }

    /**
     * Creates {@code event}'s tokens and every token added to it: the event's final tokens, after its replacements
     * were ordered and applied, so none of them applies again.
     */
    private List<UUID> createInOneEvent(GameData gameData, TokenCreationEvent event) {
        // The tokens one creation puts onto the battlefield enter in one event (CR 603.2c): a "one or more" ability
        // that sees them triggers once.
        boolean alreadyCollectingEntries = gameData.collectingSimultaneousCreatureEntryTriggers;
        gameData.collectingSimultaneousCreatureEntryTriggers = true;
        if (!alreadyCollectingEntries) {
            gameData.simultaneousCreatureEntryTriggers.clear();
        }
        gameData.rulesEvents.beginBatch();
        try {
            return createTokens(gameData, event);
        } finally {
            gameData.rulesEvents.endBatch();
            gameData.collectingSimultaneousCreatureEntryTriggers = alreadyCollectingEntries;
            if (!alreadyCollectingEntries) {
                gameData.simultaneousCreatureEntryTriggers.clear();
            }
        }
    }

    private List<UUID> createTokens(GameData gameData, TokenCreationEvent event) {
        UUID controllerId = event.controllerId();
        CreateTokenEffect evaluatedToken = event.token().withPowerToughness(event.power(), event.toughness());
        List<CreateTokenEffect> tokenBlueprints = new ArrayList<>();
        List<Boolean> addedByReplacement = new ArrayList<>();
        for (int i = 0; i < event.tokenCount(); i++) {
            tokenBlueprints.add(evaluatedToken);
            addedByReplacement.add(false);
        }
        for (TokenCreationEvent.TokenGroup group : event.addedTokens()) {
            for (int tokenIndex = 0; tokenIndex < group.count(); tokenIndex++) {
                tokenBlueprints.add(group.blueprint());
                addedByReplacement.add(group.added());
            }
        }
        PendingTokenEntry tokenEntry = gameData.answeredTokenEntry;
        gameData.answeredTokenEntry = null;
        boolean answered = tokenEntry != null;
        if (!answered) {
            Set<CardType> enterTappedTypes = enterTappedTypes(gameData);
            tokenEntry = PendingTokenEntry.of(event, tokenBlueprints.stream()
                    .map(blueprint -> new BattlefieldEntryRequest(controllerId,
                            prepareToken(event, blueprint, blueprint == evaluatedToken), enterTappedTypes, List.of(), 0,
                            false, List.of()))
                    .toList());
            if (battlefieldEntryBatchSupport.waitForTokenEntryChoices(gameData, tokenEntry)) {
                return List.of();
            }
        }
        List<BattlefieldEntryRequest> entries = tokenEntry.entriesInOrder();
        // CR 614.12: all tokens from one effect are created simultaneously, so none of them may
        // apply its own replacement/static abilities to the others as they enter. Inside a simultaneous token entry
        // that is every token of the event, whichever creation placed it.
        SimultaneousTokenEntry together = gameData.simultaneousTokenEntry;
        Set<CardType> enterTappedTypesSnapshot = enterTappedTypes(gameData);
        List<Permanent> batch = together != null ? together.entered() : new ArrayList<>();
        List<UUID> createdIds = new ArrayList<>();
        StackEntry resolving = gameData.resolvingEntry != null
                ? gameData.resolvingEntry : gameData.pendingEffectResolutionEntry;

        for (int blueprintIndex = 0; blueprintIndex < tokenBlueprints.size(); blueprintIndex++) {
            BattlefieldEntryRequest request = entries.get(blueprintIndex);
            if (request == null) {
                continue;
            }
            // The ordered event already applied Divine Visitation and Fisher's Talent in the creator's order (CR 616.1).
            CreateTokenEffect tokenBlueprint = tokenBlueprints.get(blueprintIndex);
            boolean blueprintIsCreature = tokenBlueprint.primaryType() == CardType.CREATURE;
            int blueprintPower = fixedStat(tokenBlueprint.power(), tokenBlueprint);
            int blueprintToughness = fixedStat(tokenBlueprint.toughness(), tokenBlueprint);
            Permanent tokenPermanent = request.permanent();
            if (answered) {
                battlefieldEntryService.resumeEntry(gameData,
                        request.withBatchState(tokenPermanent, enterTappedTypesSnapshot, batch));
            } else {
                battlefieldEntryService.putPermanentOntoBattlefield(
                        gameData, controllerId, tokenPermanent, enterTappedTypesSnapshot, batch);
            }
            batch.add(tokenPermanent);
            createdIds.add(tokenPermanent.getId());
            if (resolving != null && addedByReplacement.get(blueprintIndex)) {
                resolving.recordAddedByReplacement(tokenPermanent.getId());
            }
            UUID enteringControllerId = gameQueryService.findPermanentController(gameData, tokenPermanent.getId());

            Set<Keyword> blueprintGrantedKeywords = tokenBlueprint.grantedKeywordsUntilEndOfTurn();
            Set<Keyword> gainedKeywords = blueprintGrantedKeywords == null ? Set.of()
                    : GainableAbilities.keywords(gameQueryService, gameData, tokenPermanent, blueprintGrantedKeywords);
            if (!gainedKeywords.isEmpty()) {
                gameData.addEffectOnPermanent(FaceDownVisibility.ref(gameData, tokenPermanent).renderPublic(), null,
                        controllerId,
                        new GrantKeywordEffect(gainedKeywords, Subjects.target()),
                        tokenPermanent.getId(), Duration.UNTIL_END_OF_TURN);
            }

            if (tokenBlueprint.exileAtEndOfCombat()) {
                DelayedPermanentActions.scheduleForResolution(gameData, controllerId, tokenPermanent,
                        new DelayedPermanentAction(tokenPermanent.getId(),
                                DelayedPermanentActionKind.EXILE_AT_END_OF_COMBAT),
                        ActivePlayer.ANY);
            }
            if (tokenBlueprint.exileAtEndStep()) {
                DelayedPermanentActions.scheduleForResolution(gameData, controllerId, tokenPermanent,
                        new DelayedPermanentAction(tokenPermanent.getId(),
                                DelayedPermanentActionKind.EXILE_AT_END_STEP),
                        ActivePlayer.ANY);
            }

            String colorDesc;
            Set<CardColor> logColors = tokenBlueprint.colors() != null && !tokenBlueprint.colors().isEmpty()
                    ? tokenBlueprint.colors()
                    : tokenBlueprint.color() != null ? Set.of(tokenBlueprint.color()) : Set.of();
            if (!logColors.isEmpty()) {
                colorDesc = logColors.stream()
                        .map(c -> c.name().charAt(0) + c.name().substring(1).toLowerCase())
                        .reduce((a, b) -> a + " and " + b).orElse("");
                colorDesc += " ";
            } else {
                colorDesc = "";
            }

            if (blueprintIsCreature) {
                String tappedAttackingDesc = tokenBlueprint.tappedAndAttacking() ? " tapped and attacking" : (tokenBlueprint.tapped() ? " tapped" : "");
                String logEntry = "A " + blueprintPower + "/" + blueprintToughness + " " + colorDesc + tokenBlueprint.tokenName() + " creature token enters the battlefield" + tappedAttackingDesc + ".";
                gameLogService.append(gameData, GameLog.text(logEntry));
            } else {
                String tokenTypeDesc = tokenBlueprint.primaryType().name().charAt(0) + tokenBlueprint.primaryType().name().substring(1).toLowerCase();
                String logEntry = "A " + colorDesc + tokenBlueprint.tokenName() + " " + tokenTypeDesc.toLowerCase() + " token enters the battlefield.";
                gameLogService.append(gameData, GameLog.text(logEntry));
            }
            // A token whose placement stopped for another choice has its entry processed once that is answered.
            if (enteringControllerId != null) {
                notifyEntered(gameData, controllerId, tokenPermanent);
            }
        }

        log.info("Game {} - {} token(s) created for player {}", gameData.id, createdIds.size(), controllerId);
        return createdIds;
    }

    /**
     * A token of {@code event} made from {@code blueprint}, instructed to enter with its counters and, when it is
     * created tapped, tapped: an instruction, over which an "enters untapped" replacement applies (CR 614.1d). What one
     * created attacking attacks is settled with its other as-enters choices ({@code PreEntryChoiceSupport}, CR 508.4).
     */
    private Permanent prepareToken(TokenCreationEvent event, CreateTokenEffect blueprint, boolean originalBlueprint) {
        Card tokenCard = TokenCardFactory.create(blueprint, fixedStat(blueprint.power(), blueprint),
                fixedStat(blueprint.toughness(), blueprint), event.sourceSetCode());
        if (originalBlueprint) {
            event.additionalAbilities().forEach(tokenCard::addAbility);
        }
        Permanent token = new Permanent(tokenCard);
        token.setTokenKindReplacementsApplied(true);
        if (blueprint.initialPlusOnePlusOneCounters() > 0) {
            token.enterWithCounters(CounterType.PLUS_ONE_PLUS_ONE, blueprint.initialPlusOnePlusOneCounters());
        }
        if (blueprint.tappedAndAttacking() ? !blueprint.attackingUntapped() : blueprint.tapped()) {
            token.tap();
        }
        if (blueprint.tappedAndAttacking()) {
            token.enterAttacking(true);
            token.setEntryAttackSide(event.attackSide());
        }
        return token;
    }

    /** The types of permanents that enter tapped now, before any token of the event entered. */
    private Set<CardType> enterTappedTypes(GameData gameData) {
        SimultaneousTokenEntry together = gameData.simultaneousTokenEntry;
        Set<CardType> types = EnumSet.noneOf(CardType.class);
        types.addAll(together != null
                ? together.enterTappedTypes(() -> battlefieldEntryService.snapshotEnterTappedTypes(gameData))
                : battlefieldEntryService.snapshotEnterTappedTypes(gameData));
        return types;
    }

    /**
     * Processes the token's entry ({@code BattlefieldEntryService.handleCreatureEnteredBattlefield}) now, or once the
     * open simultaneous token entry has put all of its tokens onto the battlefield (CR 603.6a).
     */
    private void notifyEntered(GameData gameData, UUID controllerId, Permanent tokenPermanent) {
        UUID tokenId = tokenPermanent.getId();
        gameData.notifyTokensEntered(game -> battlefieldEntryService.handleCreatureEnteredBattlefield(
                game, controllerId, inGame(game, tokenId, tokenPermanent).getCard(), null, false));
    }

    /**
     * The token {@code tokenId} as {@code game} has it, or {@code entered}, the token as it entered, once it has left
     * the battlefield. A simultaneous token entry runs its notifications in the game it ends in, which may be a
     * simulated copy of the one the token entered.
     */
    private Permanent inGame(GameData game, UUID tokenId, Permanent entered) {
        Permanent current = gameQueryService.findPermanentById(game, tokenId);
        return current != null ? current : entered;
    }
}
