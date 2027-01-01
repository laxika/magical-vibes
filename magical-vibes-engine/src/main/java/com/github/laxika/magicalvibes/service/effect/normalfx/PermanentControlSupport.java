package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.TokenInstructions;
import com.github.laxika.magicalvibes.model.TokenProfile;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.BattlefieldEntryRequest;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.PendingTokenEntry;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.SimultaneousTokenEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.action.DelayedPermanentAction;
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
                fixedStat(token.profile().power(), token), fixedStat(token.profile().toughness(), token));
    }

    private static int fixedStat(DynamicAmount stat, CreateTokenEffect token) {
        if (!(stat instanceof Fixed fixed)) {
            throw new IllegalStateException(
                    "Dynamic token power/toughness must be evaluated before applyCreateToken: " + token.profile().name());
        }
        return fixed.value();
    }

    /**
     * Creates {@code amount} tokens with the given already-evaluated power/toughness (dynamic-P/T
     * blueprints like Phyrexian Rebirth's X/X token are resolved by {@code CreateTokenEffectHandler}).
     */
    public List<UUID> applyCreateToken(GameData gameData, UUID controllerId, CreateTokenEffect token, int amount,
                                       String sourceSetCode, int power, int toughness) {
        return createOrdered(gameData, creation(controllerId, token, amount, sourceSetCode, power, toughness));
    }

    /**
     * Creates tokens as {@code entry}'s resolving step: they are what the step created ({@link StepKind#CREATE_TOKEN}),
     * which the next step reads, whether they enter now or once a player has ordered the creation's replacements or made
     * a choice for it. What an effect does with its tokens therefore belongs in the step after this one; only a caller
     * that can't be asked anything may use the returned ids.
     *
     * @param side                what the tokens that enter attacking may attack ("that's attacking that player"), or
     *                            {@code null} for their controller's choice
     */
    public List<UUID> createByStep(GameData gameData, StackEntry entry, UUID controllerId, CreateTokenEffect token,
                                   int amount, int power, int toughness, AttackTargetRestriction.Side side) {
        List<UUID> createdIds = createOrdered(gameData, creation(controllerId, token, amount,
                entry.getCard() == null ? null : entry.getCard().getSetCode(), power, toughness)
                .withAttackSide(side).asResultOfStep());
        recordCreated(gameData, entry, createdIds);
        return createdIds;
    }

    /** As above, attacking tokens attacking what their controller chooses. */
    public List<UUID> createByStep(GameData gameData, StackEntry entry, UUID controllerId, CreateTokenEffect token,
                                   int amount, int power, int toughness) {
        return createByStep(gameData, entry, controllerId, token, amount, power, toughness, null);
    }

    /**
     * Records {@code createdIds} as tokens {@code entry}'s creating step made, with their controllers. They add to what
     * the step made before: it waits for an answer between the creations of several players, or within one.
     */
    private void recordCreated(GameData gameData, StackEntry entry, List<UUID> createdIds) {
        createdIds.forEach(tokenId ->
                entry.addCreatedToken(tokenId, gameQueryService.findPermanentController(gameData, tokenId)));
    }

    private static TokenCreationEvent creation(UUID controllerId, CreateTokenEffect token, int amount,
                                               String sourceSetCode, int power, int toughness) {
        return new TokenCreationEvent(
                controllerId, Math.max(amount, 0), Set.of(), token, power, toughness, sourceSetCode,
                token.profile().type() == CardType.CREATURE, simultaneousTokenGroups(token));
    }

    /**
     * Creates the event's tokens after the player creating them has ordered the count replacements, additions and
     * Jinnie Fay's replacement (CR 616.1). The creation may stop for the order prompt, Jinnie Fay's choice or a token's
     * as-enters choice; the answer then creates the tokens ({@link #finishCreation}) and this returns none. An event
     * creating no token is no event: nothing replaces it.
     */
    private List<UUID> createOrdered(GameData gameData, TokenCreationEvent event) {
        if (event.amount() > 0 && replacementOrderService.run(gameData, event)
                instanceof ReplacementOrderService.Outcome.Completed<TokenCreationEvent> completed) {
            return createInOneEvent(gameData, completed.event(), null);
        }
        return List.of();
    }

    /**
     * Creates the tokens of an event that waited for an answer: its count replacements and additions have all been
     * applied in the order the creating player chose, so none of them applies again. {@code answered} is its tokens with
     * the as-enters choices made for them, or {@code null} when those are still to be asked. The tokens of a
     * resolution's step are what that step created, for the step the resolution goes on with.
     */
    public void finishCreation(GameData gameData, TokenCreationEvent event, PendingTokenEntry answered) {
        List<UUID> createdIds = createInOneEvent(gameData, event, answered);
        StackEntry creating = gameData.pendingEffectResolutionEntry != null
                ? gameData.pendingEffectResolutionEntry : gameData.resolvingEntry;
        if (event.resultOfStep() && creating != null) {
            recordCreated(gameData, creating, createdIds);
        }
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
    private List<UUID> createInOneEvent(GameData gameData, TokenCreationEvent event, PendingTokenEntry answered) {
        // The tokens one creation puts onto the battlefield enter in one event (CR 603.2c): a "one or more" ability
        // that sees them triggers once.
        boolean alreadyCollectingEntries = gameData.collectingSimultaneousCreatureEntryTriggers;
        gameData.collectingSimultaneousCreatureEntryTriggers = true;
        if (!alreadyCollectingEntries) {
            gameData.simultaneousCreatureEntryTriggers.clear();
        }
        gameData.rulesEvents.beginBatch();
        try {
            return createTokens(gameData, event, answered);
        } finally {
            gameData.rulesEvents.endBatch();
            gameData.collectingSimultaneousCreatureEntryTriggers = alreadyCollectingEntries;
            if (!alreadyCollectingEntries) {
                gameData.simultaneousCreatureEntryTriggers.clear();
            }
        }
    }

    private List<UUID> createTokens(GameData gameData, TokenCreationEvent event, PendingTokenEntry answered) {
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
        PendingTokenEntry tokenEntry = answered;
        if (tokenEntry == null) {
            Set<CardType> enterTappedTypes = enterTappedTypes(gameData);
            tokenEntry = battlefieldEntryBatchSupport.settleTokenEntry(gameData, PendingTokenEntry.of(event, tokenBlueprints.stream()
                    .map(blueprint -> new BattlefieldEntryRequest(controllerId,
                            prepareToken(event, blueprint), enterTappedTypes, List.of(), 0,
                            false, List.of()))
                    .toList()));
            if (tokenEntry == null) {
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
            boolean blueprintIsCreature = tokenBlueprint.profile().type() == CardType.CREATURE;
            int blueprintPower = fixedStat(tokenBlueprint.profile().power(), tokenBlueprint);
            int blueprintToughness = fixedStat(tokenBlueprint.profile().toughness(), tokenBlueprint);
            Permanent tokenPermanent = request.permanent();
            battlefieldEntryService.resumeEntry(gameData,
                    request.withBatchState(tokenPermanent, enterTappedTypesSnapshot, batch));
            batch.add(tokenPermanent);
            createdIds.add(tokenPermanent.getId());
            if (resolving != null && addedByReplacement.get(blueprintIndex)) {
                resolving.recordAddedByReplacement(tokenPermanent.getId());
            }
            UUID enteringControllerId = gameQueryService.findPermanentController(gameData, tokenPermanent.getId());

            TokenInstructions instructions = tokenBlueprint.instructions();
            Set<Keyword> gainedKeywords = instructions.gains().isEmpty() ? Set.of()
                    : GainableAbilities.keywords(gameQueryService, gameData, tokenPermanent, instructions.gains());
            if (!gainedKeywords.isEmpty()) {
                gameData.addEffectOnPermanent(FaceDownVisibility.ref(gameData, tokenPermanent).renderPublic(), null,
                        controllerId,
                        new GrantKeywordEffect(gainedKeywords, Subjects.target()),
                        tokenPermanent.getId(), instructions.gainsFor());
            }

            if (instructions.later() != null) {
                DelayedPermanentActions.scheduleForResolution(gameData, controllerId, tokenPermanent,
                        new DelayedPermanentAction(tokenPermanent.getId(), instructions.later()), ActivePlayer.ANY);
            }

            TokenProfile profile = tokenBlueprint.profile();
            String colorDesc;
            if (!profile.colors().isEmpty()) {
                colorDesc = profile.colors().stream()
                        .map(c -> c.name().charAt(0) + c.name().substring(1).toLowerCase())
                        .reduce((a, b) -> a + " and " + b).orElse("");
                colorDesc += " ";
            } else {
                colorDesc = "";
            }

            if (blueprintIsCreature) {
                String tappedAttackingDesc = (instructions.tapped() ? " tapped" : "")
                        + (instructions.tapped() && instructions.attacking() ? " and" : "")
                        + (instructions.attacking() ? " attacking" : "");
                String logEntry = "A " + blueprintPower + "/" + blueprintToughness + " " + colorDesc + profile.name() + " creature token enters the battlefield" + tappedAttackingDesc + ".";
                gameLogService.append(gameData, GameLog.text(logEntry));
            } else {
                String tokenTypeDesc = profile.type().name().charAt(0) + profile.type().name().substring(1).toLowerCase();
                String logEntry = "A " + colorDesc + profile.name() + " " + tokenTypeDesc.toLowerCase() + " token enters the battlefield.";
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
    private Permanent prepareToken(TokenCreationEvent event, CreateTokenEffect blueprint) {
        Card tokenCard = TokenCardFactory.create(blueprint.profile(), fixedStat(blueprint.profile().power(), blueprint),
                fixedStat(blueprint.profile().toughness(), blueprint), event.sourceSetCode());
        Permanent token = new Permanent(tokenCard);
        token.setTokenKindReplacementsApplied(true);
        blueprint.instructions().measuredCounters().forEach(token::enterWithCounters);
        if (blueprint.instructions().tapped()) {
            token.tap();
        }
        if (blueprint.instructions().attacking()) {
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
