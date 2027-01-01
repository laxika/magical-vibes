package com.github.laxika.magicalvibes.testutil;

import com.github.laxika.magicalvibes.model.DeckFormat;
import com.github.laxika.magicalvibes.model.DepartureBatch;
import com.github.laxika.magicalvibes.model.ManaProvenance;
import com.github.laxika.magicalvibes.model.ManaSourceTrait;

import com.github.laxika.magicalvibes.cards.CardCatalog;
import com.github.laxika.magicalvibes.cards.RandomDeckGenerator;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.DevourEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.CostAction;
import com.github.laxika.magicalvibes.model.ActivationRequest;
import com.github.laxika.magicalvibes.model.ActivationSource;
import com.github.laxika.magicalvibes.model.CostKey;
import com.github.laxika.magicalvibes.model.CostPayment;
import com.github.laxika.magicalvibes.model.CastSource;
import com.github.laxika.magicalvibes.model.GraveyardCastPermission;
import com.github.laxika.magicalvibes.model.Takes;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.PlaysAdditionalLandEachTurnEffect;
import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.service.GameOutcomeService;
import com.github.laxika.magicalvibes.service.battlefield.DepartureService;
import com.github.laxika.magicalvibes.service.cast.CastStart;
import com.github.laxika.magicalvibes.service.effect.normalfx.DamageSupport;
import com.github.laxika.magicalvibes.service.effect.replacement.damage.DamageMatcher;
import com.github.laxika.magicalvibes.service.effect.replacement.damage.DamageModifications;
import com.github.laxika.magicalvibes.service.spell.CastCosts;
import com.github.laxika.magicalvibes.service.spell.GraveyardCastRules;
import com.github.laxika.magicalvibes.service.spell.CostCandidates;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameRandom;
import com.github.laxika.magicalvibes.model.HandAlternativeCost;
import com.github.laxika.magicalvibes.model.GameStatus;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.ManaPaymentIntent;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.planar.PlanarDieResult;
import com.github.laxika.magicalvibes.service.planar.PlanarDieRoller;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.event.GameEventAudience;
import com.github.laxika.magicalvibes.model.event.GameEventFact;
import com.github.laxika.magicalvibes.model.text.ChoiceOption;
import com.github.laxika.magicalvibes.networking.message.InteractionPromptMessage;
import com.github.laxika.magicalvibes.service.ActingSeat;
import com.github.laxika.magicalvibes.service.DrawService;
import com.github.laxika.magicalvibes.service.GameActionAvailabilityService;
import com.github.laxika.magicalvibes.service.GameRegistry;
import com.github.laxika.magicalvibes.service.GameService;
import com.github.laxika.magicalvibes.service.TriggeredAbilityQueueService;
import com.github.laxika.magicalvibes.service.event.InteractionPromptProjectionRegistry;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.service.GameSetupService;
import com.github.laxika.magicalvibes.service.StackResolutionService;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryService;
import com.github.laxika.magicalvibes.service.battlefield.SagaChapterService;
import com.github.laxika.magicalvibes.service.combat.attack.AttackLegalityService;
import com.github.laxika.magicalvibes.service.combat.block.BlockLegalityService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.LegendRuleService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.combat.attack.CombatAttackService;
import com.github.laxika.magicalvibes.service.combat.CombatService;
import com.github.laxika.magicalvibes.service.effect.TargetValidationService;
import com.github.laxika.magicalvibes.service.effect.normalfx.LifeSupport;
import com.github.laxika.magicalvibes.service.event.GameMutationCoordinator;
import com.github.laxika.magicalvibes.service.event.GameEventSubscriber;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.spell.SpellCastingService;
import com.github.laxika.magicalvibes.service.state.StateBasedActionService;
import com.github.laxika.magicalvibes.service.target.TargetLegalityService;
import com.github.laxika.magicalvibes.service.target.TargetabilityService;
import com.github.laxika.magicalvibes.service.target.ValidTargetService;
import com.github.laxika.magicalvibes.service.turn.UntapStepService;
import com.github.laxika.magicalvibes.service.trigger.TriggerBatchService;
import com.github.laxika.magicalvibes.service.trigger.pipeline.RulesEventPipeline;
import com.github.laxika.magicalvibes.websocket.WebSocketSessionManager;
import org.springframework.context.ApplicationContext;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

public class GameTestHarness {

    private static final int PASS_UNTIL_PRIORITY_ROUND_LIMIT = 200;

    // ---- Static service graph: built once per JVM fork ----

    private static TestGameRegistry staticGameRegistry;
    private static TestWebSocketSessionManager staticSessionManager;
    private static GameService staticGameService;
    private static GameQueryService staticGameQueryService;
    private static DamageModifications staticDamageModifications;
    private static InteractionPromptProjectionRegistry staticPromptProjection;
    private static AttackLegalityService staticAttackLegalityService;
    private static BlockLegalityService staticBlockLegalityService;
    private static TargetValidationService staticTargetValidationService;
    private static TargetLegalityService staticTargetLegalityService;
    private static TargetabilityService staticTargetabilityService;
    private static ValidTargetService staticValidTargetService;
    private static GameSetupService staticGameSetupService;
    private static LegendRuleService staticLegendRuleService;
    private static PermanentRemovalService staticPermanentRemovalService;
    private static DepartureService staticDepartureService;
    private static RulesEventPipeline staticRulesEventPipeline;
    private static StackResolutionService staticStackResolutionService;
    private static DrawService staticDrawService;
    private static PlayerInputService staticPlayerInputService;
    private static GameActionAvailabilityService staticGameActionAvailabilityService;
    private static GameMutationCoordinator staticMutationCoordinator;
    private static TestGameEventSubscriber staticTestGameEventSubscriber;
    private static com.github.laxika.magicalvibes.service.cast.CastingCostService staticCastingCostService;
    private static com.github.laxika.magicalvibes.service.cast.CastingPermissionService staticCastingPermissionService;
    private static CastCosts staticCastCosts;
    private static GraveyardCastRules staticGraveyardCastRules;
    private static BattlefieldEntryService staticBattlefieldEntryService;
    private static SagaChapterService staticSagaChapterService;
    private static TriggeredAbilityQueueService staticTriggeredAbilityQueueService;
    private static com.github.laxika.magicalvibes.service.trigger.pipeline.DamageTriggers staticDamageTriggers;
    private static SpellCastingService staticSpellCastingService;
    private static CombatAttackService staticCombatAttackService;
    private static CombatService staticCombatService;
    private static com.github.laxika.magicalvibes.service.combat.block.CombatBlockService staticCombatBlockService;
    private static StateBasedActionService staticStateBasedActionService;
    private static LifeSupport staticLifeSupport;
    private static UntapStepService staticUntapStepService;
    private static CardCatalog staticCardCatalog;
    private static RandomDeckGenerator staticRandomDeckGenerator;

    private static synchronized void initServices() {
        if (staticGameRegistry != null) {
            return;
        }

        ApplicationContext context = GameTestEngineContext.get();
        staticGameRegistry = context.getBean(TestGameRegistry.class);
        staticSessionManager = context.getBean(TestWebSocketSessionManager.class);
        staticGameService = context.getBean(GameService.class);
        staticGameQueryService = context.getBean(GameQueryService.class);
        staticDamageModifications = context.getBean(DamageModifications.class);
        staticPromptProjection = context.getBean(InteractionPromptProjectionRegistry.class);
        staticAttackLegalityService = context.getBean(AttackLegalityService.class);
        staticBlockLegalityService = context.getBean(BlockLegalityService.class);
        staticTargetValidationService = context.getBean(TargetValidationService.class);
        staticTargetLegalityService = context.getBean(TargetLegalityService.class);
        staticTargetabilityService = context.getBean(TargetabilityService.class);
        staticValidTargetService = context.getBean(ValidTargetService.class);
        staticGameSetupService = context.getBean(GameSetupService.class);
        staticLegendRuleService = context.getBean(LegendRuleService.class);
        staticPermanentRemovalService = context.getBean(PermanentRemovalService.class);
        staticDepartureService = context.getBean(DepartureService.class);
        staticRulesEventPipeline = context.getBean(RulesEventPipeline.class);
        staticStackResolutionService = context.getBean(StackResolutionService.class);
        staticDrawService = context.getBean(DrawService.class);
        staticPlayerInputService = context.getBean(PlayerInputService.class);
        staticGameActionAvailabilityService = context.getBean(GameActionAvailabilityService.class);
        staticMutationCoordinator = context.getBean(GameMutationCoordinator.class);
        staticTestGameEventSubscriber = context.getBean(TestGameEventSubscriber.class);
        staticCastingCostService = context.getBean(com.github.laxika.magicalvibes.service.cast.CastingCostService.class);
        staticCastingPermissionService = context.getBean(com.github.laxika.magicalvibes.service.cast.CastingPermissionService.class);
        staticCastCosts = context.getBean(CastCosts.class);
        staticGraveyardCastRules = context.getBean(GraveyardCastRules.class);
        staticBattlefieldEntryService = context.getBean(BattlefieldEntryService.class);
        staticSagaChapterService = context.getBean(SagaChapterService.class);
        staticTriggeredAbilityQueueService = context.getBean(TriggeredAbilityQueueService.class);
        staticDamageTriggers = context.getBean(
                com.github.laxika.magicalvibes.service.trigger.pipeline.DamageTriggers.class);
        staticSpellCastingService = context.getBean(SpellCastingService.class);
        staticCombatAttackService = context.getBean(CombatAttackService.class);
        staticCombatService = context.getBean(CombatService.class);
        staticCombatBlockService = context.getBean(com.github.laxika.magicalvibes.service.combat.block.CombatBlockService.class);
        staticStateBasedActionService = context.getBean(StateBasedActionService.class);
        staticLifeSupport = context.getBean(LifeSupport.class);
        staticUntapStepService = context.getBean(UntapStepService.class);
        staticCardCatalog = context.getBean(CardCatalog.class);
        staticRandomDeckGenerator = context.getBean(RandomDeckGenerator.class);
    }

    /**
     * The catalog of implemented printings, loaded once for the shared test context. Tests that
     * build their own card pools go through this rather than reaching for static state on
     * {@code CardSet}, which no longer holds any.
     */
    public static CardCatalog cardCatalog() {
        initServices();
        return staticCardCatalog;
    }

    public static RandomDeckGenerator randomDeckGenerator() {
        initServices();
        return staticRandomDeckGenerator;
    }

    // ---- Per-test instance state ----

    private final GameRegistry gameRegistry;
    private final WebSocketSessionManager sessionManager;
    private final GameService gameService;
    private final GameQueryService gameQueryService;
    private final InteractionPromptProjectionRegistry promptProjection;
    private final AttackLegalityService attackLegalityService;
    private final BlockLegalityService blockLegalityService;
    private final TargetValidationService targetValidationService;
    private final TargetLegalityService targetLegalityService;
    private final ValidTargetService validTargetService;
    private final GameSetupService gameSetupService;
    private final GameData gameData;
    private final BoardSetup board;
    private final Player player1;
    private final Player player2;
    private final FakeConnection conn1;
    private final FakeConnection conn2;
    private final LegendRuleService legendRuleService;
    private final PermanentRemovalService permanentRemovalService;
    private final DepartureService departureService;
    private final StackResolutionService stackResolutionService;
    private final DrawService drawService;
    private final PlayerInputService playerInputService;
    private final GameActionAvailabilityService actionAvailabilityService;
    private final GameMutationCoordinator mutationCoordinator;
    private final com.github.laxika.magicalvibes.service.cast.CastingCostService castingCostService;
    private final com.github.laxika.magicalvibes.service.cast.CastingPermissionService castingPermissionService;
    private final CastCosts castCosts;
    private final GraveyardCastRules graveyardCastRules;
    private final BattlefieldEntryService battlefieldEntryService;
    private final SagaChapterService sagaChapterService;
    private final TriggeredAbilityQueueService triggeredAbilityQueueService;
    private final SpellCastingService spellCastingService;
    private final CombatAttackService combatAttackService;
    private final CombatService combatService;
    private final com.github.laxika.magicalvibes.service.combat.block.CombatBlockService combatBlockService;
    private final StateBasedActionService stateBasedActionService;
    private final LifeSupport lifeSupport;
    private final UntapStepService untapStepService;
    private final DeclaredEtbTargets declaredEtbTargets;
    private final DeclaredDivisions declaredDivisions;
    private final DeclaredFreeCasts declaredFreeCasts;
    private final RulesEventRecorder rulesEventRecorder;
    private final TestCasts casts;

    /** The random sources this harness put into its games. */
    private final List<ScriptedGameRandom> scriptedRandoms = new ArrayList<>();

    public GameTestHarness() {
        this(GameRandom.unpredictable().seed());
    }

    /** A game in which everything random, from the shuffle before the opening hands on, follows from {@code seed}. */
    public GameTestHarness(long seed) {
        this(seed, false);
    }

    /**
     * A game that leaves alone the others being played in this JVM, as the server's games do each other. Every other
     * constructor drops them from the shared services. End it with {@link #removeGame()}.
     */
    public static GameTestHarness alongsideOtherGames() {
        return new GameTestHarness(GameRandom.unpredictable().seed(), true);
    }

    private GameTestHarness(long seed, boolean alongsideOtherGames) {
        initServices();

        if (!alongsideOtherGames) {
            // Reset shared mutable state
            staticGameRegistry.reset();
            staticSessionManager.reset();
            staticTestGameEventSubscriber.reset();
        }

        // Alias static services to instance fields (preserves existing API)
        gameRegistry = staticGameRegistry;
        sessionManager = staticSessionManager;
        gameService = staticGameService;
        gameQueryService = staticGameQueryService;
        promptProjection = staticPromptProjection;
        attackLegalityService = staticAttackLegalityService;
        blockLegalityService = staticBlockLegalityService;
        targetValidationService = staticTargetValidationService;
        targetLegalityService = staticTargetLegalityService;
        validTargetService = staticValidTargetService;
        gameSetupService = staticGameSetupService;
        legendRuleService = staticLegendRuleService;
        permanentRemovalService = staticPermanentRemovalService;
        departureService = staticDepartureService;
        stackResolutionService = staticStackResolutionService;
        drawService = staticDrawService;
        playerInputService = staticPlayerInputService;
        actionAvailabilityService = staticGameActionAvailabilityService;
        mutationCoordinator = staticMutationCoordinator;
        castingCostService = staticCastingCostService;
        castingPermissionService = staticCastingPermissionService;
        castCosts = staticCastCosts;
        graveyardCastRules = staticGraveyardCastRules;
        battlefieldEntryService = staticBattlefieldEntryService;
        sagaChapterService = staticSagaChapterService;
        triggeredAbilityQueueService = staticTriggeredAbilityQueueService;
        spellCastingService = staticSpellCastingService;
        combatAttackService = staticCombatAttackService;
        combatService = staticCombatService;
        combatBlockService = staticCombatBlockService;
        stateBasedActionService = staticStateBasedActionService;
        lifeSupport = staticLifeSupport;
        untapStepService = staticUntapStepService;

        // Create per-test state
        player1 = new Player(UUID.randomUUID(), "Alice");
        player2 = new Player(UUID.randomUUID(), "Bob");
        String connectionSuffix = alongsideOtherGames ? "-" + UUID.randomUUID() : "";
        conn1 = new FakeConnection("conn-1" + connectionSuffix);
        conn2 = new FakeConnection("conn-2" + connectionSuffix);

        sessionManager.registerPlayer(conn1, player1.getId(), player1.getUsername());
        sessionManager.registerPlayer(conn2, player2.getId(), player2.getUsername());

        gameSetupService.createGame("Test Game", player1, "10e-white-theme-deck", false, null, false, DeckFormat.CASUAL);
        GameData gd = gameRegistry.getGameForPlayer(player1.getId());
        gd.random = script(seed);
        gameSetupService.joinGame(gd, player2, "10e-white-theme-deck");

        this.gameData = gameRegistry.getGameForPlayer(player1.getId());
        this.board = new BoardSetup(gameData);

        for (Player player : List.of(player1, player2)) {
            keepInstantsOutOfReach(player);
        }

        // Force player1 as starting player for deterministic tests
        this.gameData.startingPlayerId = player1.getId();
        // Tests that don't care about trigger order keep the collection order without a prompt.
        this.gameData.playersAutoOrderingTriggers.add(player1.getId());
        this.gameData.playersAutoOrderingTriggers.add(player2.getId());
        this.declaredEtbTargets = new DeclaredEtbTargets(gameData, gameService, targetLegalityService,
                staticTargetabilityService,
                List.of(player1, player2));
        this.declaredDivisions = new DeclaredDivisions(gameData, gameService, List.of(player1, player2));
        this.declaredFreeCasts = new DeclaredFreeCasts(gameData, gameService);
        this.rulesEventRecorder = RulesEventRecorder.attach(gameData);
        this.casts = new TestCasts(gameService, spellCastingService, gameData);
    }

    /** Takes this game and its players' connections out of the shared services. */
    public void removeGame() {
        sessionManager.unregisterSession(conn1.getId());
        sessionManager.unregisterSession(conn2.getId());
        gameRegistry.remove(gameData.id);
    }

    private ScriptedGameRandom script(long seed) {
        ScriptedGameRandom random = new ScriptedGameRandom(seed);
        scriptedRandoms.add(random);
        return random;
    }

    /** The random source of the game being played, which is a subgame's while one goes on. */
    private ScriptedGameRandom random() {
        GameData active = gameData.session.active();
        if (!(active.random instanceof ScriptedGameRandom)) {
            active.random = script(active.random.nextSeed());
        }
        return (ScriptedGameRandom) active.random;
    }

    /** From now on everything random in the game being played follows from {@code seed}. Results forced before are kept no longer. */
    public void seed(long seed) {
        GameData active = gameData.session.active();
        scriptedRandoms.removeIf(random -> random == active.random);
        active.random = script(seed);
    }

    /**
     * Decides the next coin flips, one for each coin: {@code true} is heads. A player who flips two coins and ignores one
     * (Krark's Thumb) flips two.
     */
    public void forceCoinFlips(boolean... heads) {
        for (boolean flip : heads) {
            random().addFlip(flip);
        }
    }

    /**
     * Decides the next die rolls, one for each die, whatever its number of sides: a roll with advantage takes two. For the
     * planar die see {@link #forcePlanarDie}.
     */
    public void forceDieRolls(int... results) {
        for (int result : results) {
            random().addRoll(result);
        }
    }

    /** The number of sides of each die rolled in the game being played so far, ignored dice included. */
    public List<Integer> diceRolled() {
        return random().diceRolled();
    }

    /** Decides the next rolls of the planar die, in order with those of {@link #forceDieRolls}. */
    public void forcePlanarDie(PlanarDieResult... results) {
        for (PlanarDieResult result : results) {
            random().addRoll(PlanarDieRoller.sideShowing(result));
        }
    }

    /**
     * Decides the next picks at random, in the order they are made. A card, permanent or player may be given for its id
     * and the other way round. A pick that isn't among the candidates fails the test.
     */
    public void forcePicks(Object... picked) {
        for (Object pick : picked) {
            random().addPick(pick);
        }
    }

    /** Fails if a result was forced that the game never asked for: what the test meant to decide was random. */
    public void assertForcedResultsUsed() {
        for (ScriptedGameRandom random : scriptedRandoms) {
            if (!random.unused().isEmpty()) {
                throw new AssertionError("Forced random results were never used:" + random.unused());
            }
        }
    }

    /**
     * Puts the instants of {@code player}'s shuffled deck on the bottom of the library, those in the opening hand traded
     * for the top cards. A game stops wherever a player could cast an instant, so a test that leaves its hands to the
     * shuffle would otherwise stop somewhere else once in a few runs.
     */
    private void keepInstantsOutOfReach(Player player) {
        List<Card> hand = gameData.playerHands.get(player.getId());
        List<Card> library = gameData.playerDecks.get(player.getId());
        int handSize = hand.size();
        List<Card> instants = new ArrayList<>();
        for (List<Card> cards : List.of(hand, library)) {
            cards.stream().filter(card -> card.hasType(CardType.INSTANT)).forEach(instants::add);
            cards.removeIf(card -> card.hasType(CardType.INSTANT));
        }
        while (hand.size() < handSize) {
            hand.add(library.removeFirst());
        }
        library.addAll(instants);
    }

    /** The recorder watching this game: the rules events it emits, and the triggered abilities it hands the ledger. */
    public RulesEventRecorder getRulesEventRecorder() {
        return rulesEventRecorder;
    }

    /**
     * Chooses whether {@code player} is asked to order their simultaneous triggered abilities
     * (CR 603.3b). The harness orders them automatically by default; turn this off to test the prompt.
     */
    public void setAutoOrderTriggers(Player player, boolean autoOrder) {
        if (autoOrder) {
            gameData.playersAutoOrderingTriggers.add(player.getId());
        } else {
            gameData.playersAutoOrderingTriggers.remove(player.getId());
        }
    }

    public void skipMulligan() {
        gameService.keepHand(gameData, player1);
        gameService.keepHand(gameData, player2);
    }

    public void setHand(Player player, List<Card> cards) {
        board.setHand(player, cards);
    }

    public void setLibrary(Player player, List<? extends Card> cards) {
        board.setLibrary(player, cards);
    }

    /** Makes {@code cards}, the top one first, the whole library of {@code player}. */
    public void setLibrary(Player player, Card... cards) {
        setLibrary(player, List.of(cards));
    }

    public void addMana(Player player, ManaColor color, int amount) {
        ManaPool pool = gameData.playerManaPools.get(player.getId());
        for (int i = 0; i < amount; i++) {
            pool.add(color);
        }
    }

    /**
     * Replaces {@code player}'s hand with {@code card}, adds the specified mana, and casts it through
     * the ordinary no-choice hand-cast path. The spell is left on the stack for the test to resolve.
     *
     * <p>Use this concise setup helper only for fixed, non-hybrid, non-Phyrexian costs and spells
     * that need no targets, modes, X value, alternate cost, or additional-cost choices. Specialized
     * cast helpers keep those choices explicit.</p>
     */
    public void castFromHand(Player player, Card card, String manaCost) {
        if (player == null || !gameData.playerIds.contains(player.getId())) {
            throw new IllegalArgumentException("Player must be part of this game");
        }
        if (card == null) {
            throw new IllegalArgumentException("Card must not be null");
        }
        if (manaCost == null || !manaCost.matches("(\\{[^{}]+})*")) {
            throw new IllegalArgumentException("Mana cost must use braced symbols such as {2}{R}");
        }

        ManaCost parsedCost;
        try {
            parsedCost = new ManaCost(manaCost);
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("Unsupported mana cost for castFromHand: " + manaCost, e);
        }
        if (parsedCost.hasX() || manaCost.contains("/")) {
            throw new IllegalArgumentException(
                    "castFromHand supports only fixed, non-hybrid, non-Phyrexian mana costs");
        }

        setHand(player, List.of(card));
        parsedCost.getColoredCosts().forEach((color, amount) -> addMana(player, color, amount));
        addMana(player, ManaColor.COLORLESS, parsedCost.getGenericCost());
        ensurePriority(player);
        gameService.playCard(gameData, player, CastRequest.forCard(0).xValue(0).build());
    }

    public void addCreatureMana(Player player, ManaColor color, int amount) {
        gameData.playerManaPools.get(player.getId()).add(color, amount, ManaProvenance.of(ManaSourceTrait.CREATURE));
    }

    public void addToBattlefield(Player player, Card card) {
        board.addToBattlefield(player, card);
    }

    public Permanent addToBattlefieldAndReturn(Player player, Card card) {
        return board.addToBattlefield(player, card);
    }

    public Permanent enterBattlefieldAndReturn(Player player, Card card) {
        Permanent permanent = new Permanent(card);
        inMutationScope(() -> {
            battlefieldEntryService.putPermanentOntoBattlefield(gameData, player.getId(), permanent);
            if (permanent.getCard().isSaga()) {
                sagaChapterService.initializeSaga(gameData, permanent, permanent.getCard(), player.getId());
            }
            // Devour is an as-enters replacement (CR 702.82a): its sacrifice choice precedes the entry triggers.
            boolean asEntersDevour = permanent.getCard().getStaticEffects().stream()
                    .anyMatch(effect -> effect instanceof DevourEffect);
            if (asEntersDevour) {
                battlefieldEntryService.handleCreatureEnteredBattlefield(
                        gameData, player.getId(), permanent.getCard(), null, false);
            } else {
                battlefieldEntryService.processCreatureETBEffects(
                        gameData, player.getId(), permanent.getCard(), null, false);
            }
            putWaitingTriggers();
        });
        answerDeclaredPrompts();
        return permanent;
    }

    /** Puts a land onto the battlefield without playing it, firing its land-enters triggers. */
    public Permanent enterLandBattlefieldAndReturn(Player player, Card card) {
        Permanent permanent = new Permanent(card);
        inMutationScope(() -> {
            battlefieldEntryService.putPermanentOntoBattlefield(gameData, player.getId(), permanent);
            battlefieldEntryService.processLandETBEffects(gameData, player.getId(), permanent.getCard());
            putWaitingTriggers();
        });
        return permanent;
    }

    /**
     * Runs a state-based check the way the engine does — inside a mutation scope.
     *
     * <p>Production always reaches {@code performStateBasedActions} from within an outer action,
     * so any state-based action that appends a game log (a player losing, a state trigger going on
     * the stack) requires the scope. Calling the service bare made every such test throw
     * "Game logs may only be appended inside their game's mutation scope".
     */
    public void runStateBasedActions() {
        mutationCoordinator.mutate(gameData, () -> stateBasedActionService.performStateBasedActions(gameData));
    }

    /**
     * Removes {@code amount} counters of {@code counterType} from {@code permanent} as an effect does, in one removal
     * the counter-removal abilities see as it happens (setting the count directly is no removal they see).
     */
    public void removeCounters(Permanent permanent, CounterType counterType, int amount) {
        mutationCoordinator.mutate(gameData, () -> {
            permanent.setCounterCount(counterType, permanent.getCounterCount(counterType) - amount);
            gameData.reportCountersRemoved(permanent);
        });
    }

    /** Deals the current combat's damage without advancing priority or resolving resulting triggers. */
    public void resolveCombatDamage() {
        mutationCoordinator.mutate(gameData, () -> combatService.resolveCombatDamage(gameData));
    }

    /**
     * Runs a bare engine service call the way the engine does — inside a mutation scope.
     *
     * <p>Production only ever enters services such as {@code DrawService}, {@code LifeSupport} or
     * {@code PermanentRemovalService} from within an outer action, so any branch of theirs that
     * appends a game log, emits a domain event or opens an interaction requires the scope. A test
     * that pokes such a service directly must wrap the call, or it throws "... may only be ...
     * inside their game's mutation scope".
     */
    public void inMutationScope(Runnable serviceCall) {
        mutationCoordinator.mutate(gameData, serviceCall);
    }

    /** Performs {@code batch} at once, as a resolving effect does: everything it moves leaves in one event. */
    public void depart(DepartureBatch batch) {
        inMutationScope(() -> departureService.departNow(gameData, batch, DepartureService.Hooks.NONE));
    }

    /**
     * Makes {@code permanent} exactly the given colors (none for colorless) as a floating layer-5 setter that lasts
     * until end of turn (CR 613.1e, CR 611.2a). Returns the stamped effect so a test can end it with
     * {@link GameData#endFloatingEffect}.
     */
    public com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect setColors(
            Permanent permanent, com.github.laxika.magicalvibes.model.CardColor... colors) {
        java.util.UUID controllerId = gameData.findControllerOf(permanent);
        return gameData.addFloatingEffect(
                com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect.onPermanent(
                        "Test", null, controllerId,
                        new com.github.laxika.magicalvibes.model.effect.BecomeColorsEffect(
                                colors.length == 0 ? java.util.Set.of() : java.util.EnumSet.copyOf(java.util.List.of(colors))),
                        permanent.getId(), com.github.laxika.magicalvibes.model.effect.Duration.UNTIL_END_OF_TURN));
    }

    /**
     * Begins the queued choices of the triggered abilities a test put toward the stack by calling a service directly
     * (a planar ability's chaos, outside the die roll that would begin them), as the game does before a player gets
     * priority.
     */
    public void beginTriggerChoices() {
        inMutationScope(() -> {
            putWaitingTriggers();
        });
    }

    /**
     * Reports {@code permanent}, already on {@code controllerId}'s battlefield, as having just entered it: emits the
     * entry event the engine emits as a permanent is put onto the battlefield, and has the trigger pipeline trigger
     * the "whenever [an object] enters" abilities that see it (CR 603.6a), as the engine does once the permanent's
     * own enters abilities are processed. For a test that set the permanent up with {@link #addToBattlefieldAndReturn}
     * and then wants its entry to count. Call it inside a mutation scope.
     */
    public void announceEntry(UUID controllerId, Permanent permanent) {
        gameData.rulesEvents.entered(permanent, gameData.ownerOf(permanent.getOriginalCard()), controllerId, null);
        staticRulesEventPipeline.triggerEnteringObservers(gameData, permanent, controllerId);
    }

    /**
     * Its controller sacrifices {@code permanent} (CR 701.21a), as a sacrifice cost or a "sacrifice this" effect
     * does, so "whenever you sacrifice …" abilities see it.
     */
    public void sacrifice(Permanent permanent) {
        inMutationScope(() -> departures().sacrifice(gameData, permanent));
    }

    /**
     * Has {@code source}, a card {@code controller} controls, deal the damage {@code amounts} says to each player and
     * permanent, as an ability of it would, without a card that can aim it there.
     */
    public void dealDamage(Card source, Player controller, Map<UUID, Integer> amounts) {
        ApplicationContext context = GameTestEngineContext.get();
        DamageSupport damageSupport = context.getBean(DamageSupport.class);
        UUID sourcePermanentId = gameData.playerBattlefields.get(controller.getId()).stream()
                .filter(permanent -> permanent.getCard() == source).map(Permanent::getId).findFirst().orElse(null);
        StackEntry ability = StackEntry.carrier(source, controller.getId(), source.getName() + "'s ability", List.of(),
                null, sourcePermanentId);
        inMutationScope(() -> {
            amounts.forEach((recipientId, amount) -> {
                if (gameData.playerIds.contains(recipientId)) {
                    damageSupport.dealDamageToPlayer(gameData, ability, recipientId, amount);
                } else {
                    damageSupport.dealCreatureDamage(gameData, ability,
                            gameQueryService.findPermanentById(gameData, recipientId), amount);
                }
            });
            context.getBean(GameOutcomeService.class).checkWinCondition(gameData);
        });
    }

    public void setGraveyard(Player player, List<Card> cards) {
        board.setGraveyard(player, cards);
    }

    public void setExile(Player player, List<Card> cards) {
        board.setExile(player, cards);
    }

    public void setLife(Player player, int life) {
        board.setLife(player, life);
    }

    /** Play a land from hand (a land play, not a cast — same entry point, no stack). */
    public void playLand(Player player, int cardIndex) {
        ensurePriority(player);
        gameService.playCard(gameData, player, CastRequest.forCard(cardIndex).xValue(0).build());
    }

    /**
     * Lets {@code player} play one more land this turn: a land played stays played for the rest of the turn, so a test
     * that plays a land again within one turn grants the extra land play instead of forgetting the first.
     */
    public void allowAnotherLandPlay(Player player) {
        gameData.addFloatingEffect(FloatingContinuousEffect.onPlayer("Another land play", null, player.getId(),
                new PlaysAdditionalLandEachTurnEffect(1), player.getId(), Duration.UNTIL_END_OF_TURN));
    }

    public void playLandFromGraveyard(Player player, int cardIndex) {
        playGraveyardLand(player, cardIndex);
    }

    public void castCreature(Player player, int cardIndex) {
        ensurePriority(player);
        gameService.playCard(gameData, player, CastRequest.forCard(cardIndex).xValue(0).build());
    }

    public void castCreature(Player player, int cardIndex, int mode) {
        ensurePriority(player);
        gameService.playCard(gameData, player, CastRequest.forCard(cardIndex).xValue(mode).build());
    }

    public void castCreature(Player player, int cardIndex, int mode, UUID targetId) {
        castPermanentFromHand(player, cardIndex, targetId, null, mode, false, (castTargetId, castTargetIds) ->
                gameService.playCard(gameData, player, CastRequest.forCard(cardIndex).xValue(mode).targetId(castTargetId).build()));
    }

    public void castCreature(Player player, int cardIndex, UUID targetId) {
        castCreature(player, cardIndex, 0, targetId);
    }

    public void castCreatureForX(Player player, int cardIndex, int xValue, List<UUID> targetIds) {
        castPermanentFromHand(player, cardIndex, null, targetIds, xValue, false, (castTargetId, castTargetIds) ->
                gameService.playCard(gameData, player, CastRequest.forCard(cardIndex).xValue(xValue)
                        .targetId(castTargetId).targetIds(castTargetIds).build()));
    }

    public void castCreature(Player player, int cardIndex, List<UUID> targetIds) {
        castPermanentFromHand(player, cardIndex, null, targetIds, 0, false, (castTargetId, castTargetIds) ->
                gameService.playCard(gameData, player, CastRequest.forCard(cardIndex).targetId(castTargetId)
                        .targetIds(castTargetIds).build()));
    }

    /**
     * Casts a hand card through {@code cast}, first moving any targets that belong only to the
     * card's ETB abilities into {@link DeclaredEtbTargets} so they answer the trigger's prompt.
     * {@code targetIds} is {@code null} when the helper takes no target list; an explicit empty list
     * declares that the ETB abilities choose no targets.
     */
    private void castHandCard(Player player, int cardIndex, UUID targetId, List<UUID> targetIds, int xValue,
                              boolean kicked, java.util.function.BiConsumer<UUID, List<UUID>> cast) {
        castWithDeclaredEtbTargets(player, handCard(player, cardIndex), false, targetId, targetIds, xValue, kicked,
                cast);
    }

    /**
     * Casts a hand card's permanent face through any {@link GameService} cast call, for casts no other
     * helper covers. When the card's only targets belong to its ETB abilities, {@code targetId} /
     * {@code targetIds} are checked now and answer the ETB target prompts later; {@code cast} receives
     * the targets the engine should get while the spell is cast.
     */
    public void castDeclaringEtbTargets(Player player, int cardIndex, UUID targetId, List<UUID> targetIds,
                                        java.util.function.BiConsumer<UUID, List<UUID>> cast) {
        castDeclaringEtbTargets(player, cardIndex, targetId, targetIds, false, cast);
    }

    /** Like {@link #castDeclaringEtbTargets(Player, int, UUID, List, java.util.function.BiConsumer)}, kicked. */
    public void castDeclaringEtbTargets(Player player, int cardIndex, UUID targetId, List<UUID> targetIds,
                                        boolean kicked, java.util.function.BiConsumer<UUID, List<UUID>> cast) {
        castPermanentFromHand(player, cardIndex, targetId, targetIds, 0, kicked, cast);
    }

    /** Like {@link #castHandCard}, for helpers that always cast the card's permanent face. */
    private void castPermanentFromHand(Player player, int cardIndex, UUID targetId, List<UUID> targetIds,
                                       int xValue, boolean kicked,
                                       java.util.function.BiConsumer<UUID, List<UUID>> cast) {
        castWithDeclaredEtbTargets(player, handCard(player, cardIndex), true, targetId, targetIds, xValue, kicked,
                cast);
    }

    private void castWithDeclaredEtbTargets(Player player, Card card, boolean permanentFace, UUID targetId,
                                            List<UUID> targetIds, int xValue, boolean kicked,
                                            java.util.function.BiConsumer<UUID, List<UUID>> cast) {
        ensurePriority(player);
        DeclaredEtbTargets.CastTargets targets = declaredEtbTargets.prepare(
                player, card, permanentFace, targetId, targetIds, xValue, kicked);
        cast.accept(targets.targetId(), targets.targetIds());
        declaredEtbTargets.declare(card, targets);
        answerDeclaredPrompts();
    }

    /**
     * Declares the targets and division of the next divided triggered ability, as a shorthand for answering its
     * prompts: the harness answers them with {@code division} once they open, as the ability is put on the stack
     * (CR 601.2d, 603.3d). Each declaration answers one ability's division, in declaration order; an empty map chooses
     * no target. An ability whose card declares target groups chooses its targets through the cast helper's target
     * list; its division is answered from here.
     */
    public void declareDivision(Map<UUID, Integer> division) {
        declaredDivisions.declare(division);
        answerDeclaredPrompts();
    }

    /**
     * Has {@code player} cast the spells {@code cardIds} name, in that order, from among the cards the resolving effect
     * lets them cast without paying their mana costs, then no other: each round that asks for the next spell to cast is
     * answered with the next of them, once whatever the cast before it asked is answered. A named card that a round
     * doesn't offer fails the test.
     */
    public void castInTurn(Player player, List<UUID> cardIds) {
        declaredFreeCasts.declare(player, cardIds);
        answerDeclaredPrompts();
    }

    /** Answers the open prompts of the declared ETB targets, divisions and free casts until none has one to answer. */
    private void answerDeclaredPrompts() {
        boolean answered = true;
        while (answered) {
            boolean answeredTargets = declaredEtbTargets.answerOpenPrompts();
            answered = declaredDivisions.answerOpenPrompts() || answeredTargets;
            answered = declaredFreeCasts.answerOpenPrompt() || answered;
        }
    }

    /**
     * Begins the cast {@code start} names, every choice it doesn't name left for the engine to ask {@code player} in
     * turn (CR 601.2b), as the client casts.
     */
    public void beginCast(Player player, CastStart start) {
        ensurePriority(player);
        gameService.beginCast(gameData, player, start);
    }

    /** What each cost of {@code player}'s cast of {@code card}, no optional cost announced, may take, as the cast asks it. */
    public List<CostCandidates> costCandidates(Player player, Card card) {
        return castingCostService.costCandidates(gameData, player.getId(), card.getId(),
                new CastCosts.CastChoices(null, CastSource.OWN_HAND, false, false), 0);
    }

    private Card handCard(Player player, int cardIndex) {
        List<Card> hand = gameData.castingSourceCards(player.getId());
        return hand != null && cardIndex >= 0 && cardIndex < hand.size() ? hand.get(cardIndex) : null;
    }

    /**
     * The costs of the kicker, the buyback and the repeatable payments {@code repeatedAdditionalCosts} of the card at
     * {@code cardIndex} of {@code player}'s hand a cast names objects for, each under its key ({@link CostKey#kicker},
     * {@link CostKey#buyback}, {@link CostKey#repeated}), as the cast finds them.
     */
    public List<CastCosts.PayableCost> optionalCostParts(Player player, int cardIndex,
                                                         List<String> repeatedAdditionalCosts) {
        Card card = handCard(player, cardIndex);
        return card == null ? List.of()
                : castCosts.optionalCosts(gameData, card, true, true, repeatedAdditionalCosts);
    }

    /**
     * The key of the kicker part of the hand card at {@code cardIndex} that takes permanents (a sacrifice, tap or
     * return), or, when its kicker takes none, of the part of its own additional costs that reads {@code otherwise}.
     */
    private CostKey kickerPermanentKey(Player player, int cardIndex, AdditionalSlot otherwise) {
        return optionalCostParts(player, cardIndex, List.of()).stream()
                .filter(part -> part.key().group() == CostKey.Group.KICKER && part.permanents() != Takes.NONE)
                .map(CastCosts.PayableCost::key).findFirst()
                .orElseGet(() -> ownCostKey(player, cardIndex, otherwise));
    }

    /**
     * The key of the buyback part of the hand card at {@code cardIndex} that does {@code action}, else of the part of
     * its own additional costs that reads {@code otherwise}.
     */
    private CostKey buybackKey(Player player, int cardIndex, CostAction action, AdditionalSlot otherwise) {
        return optionalCostParts(player, cardIndex, List.of()).stream()
                .filter(part -> part.key().group() == CostKey.Group.BUYBACK && part.action() == action)
                .map(CastCosts.PayableCost::key).findFirst()
                .orElseGet(() -> ownCostKey(player, cardIndex, otherwise));
    }

    /**
     * The key of the repeated part of the hand card at {@code cardIndex} that does {@code action} for the payments
     * {@code repeatedAdditionalCosts}, else of the part of its own additional costs that reads {@code otherwise}.
     */
    private CostKey repeatedKey(Player player, int cardIndex, List<String> repeatedAdditionalCosts, CostAction action,
                                AdditionalSlot otherwise) {
        return optionalCostParts(player, cardIndex, repeatedAdditionalCosts).stream()
                .filter(part -> part.key().group() == CostKey.Group.REPEATED && part.action() == action)
                .map(CastCosts.PayableCost::key).findFirst()
                .orElseGet(() -> ownCostKey(player, cardIndex, otherwise));
    }

    /**
     * The key of the part of the hand card at {@code cardIndex}'s own additional costs that reads {@code slot}
     * ({@link #ownCostKey(List, AdditionalSlot)}).
     */
    private CostKey ownCostKey(Player player, int cardIndex, AdditionalSlot slot) {
        return ownCostKey(additionalCostParts(player, handCard(player, cardIndex)), slot);
    }

    public void castCreatureWithRepeatedCosts(Player player, int cardIndex, UUID targetId,
                                               List<String> repeatedAdditionalCosts) {
        castPermanentFromHand(player, cardIndex, targetId, null, 0, false, (castTargetId, castTargetIds) ->
                gameService.playCard(gameData, player, CastRequest.forCard(cardIndex).targetId(castTargetId)
                        .targetIds(castTargetIds).repeatedAdditionalCosts(repeatedAdditionalCosts).build()));
    }

    public void castCreatureWithRepeatedCosts(Player player, int cardIndex,
                                               List<String> repeatedAdditionalCosts) {
        ensurePriority(player);
        gameService.playCard(gameData, player, CastRequest.forCard(cardIndex)
                .repeatedAdditionalCosts(repeatedAdditionalCosts).build());
    }

    public void castCreatureWithRepeatedCostsAndDiscards(Player player, int cardIndex,
                                                          List<String> repeatedAdditionalCosts,
                                                          List<Integer> discardHandCardIndices) {
        ensurePriority(player);
        gameService.playCard(gameData, player, CastRequest.forCard(cardIndex)
                .pay(CostPayment.handCards(repeatedKey(player, cardIndex, repeatedAdditionalCosts, CostAction.DISCARD,
                        AdditionalSlot.HAND_CARDS), discardHandCardIndices))
                .repeatedAdditionalCosts(repeatedAdditionalCosts)
                .build());
    }

    public void castCreatureWithRepeatedCostsAndGraveyardExile(
            Player player, int cardIndex, List<String> repeatedAdditionalCosts,
            List<Integer> exileGraveyardCardIndices) {
        ensurePriority(player);
        gameService.playCard(gameData, player, CastRequest.forCard(cardIndex)
                .pay(CostPayment.graveyardCards(repeatedKey(player, cardIndex, repeatedAdditionalCosts,
                        CostAction.EXILE_FROM_GRAVEYARD, AdditionalSlot.GRAVEYARD_CARDS),
                                exileGraveyardCardIndices))
                .repeatedAdditionalCosts(repeatedAdditionalCosts)
                .build());
    }

    public void castCreatureTappingPermanents(Player player, int cardIndex, List<UUID> tapPermanentIds) {
        ensurePriority(player);
        gameService.playCard(gameData, player, CastRequest.forCard(cardIndex)
                .pay(ownCost(player, cardIndex, AdditionalSlot.PERMANENTS,
                        tapPermanentIds, null, null)).waterbendPaid(false).build());
    }

    /** Casts a creature spell, tapping the given permanents for convoke or improvise. */
    public void castCreatureWithConvoke(Player player, int cardIndex, List<UUID> convokeIds) {
        ensurePriority(player);
        gameService.playCard(gameData, player, CastRequest.forCard(cardIndex).convokeCreatureIds(convokeIds)
                .build());
    }

    public void castKickedCreature(Player player, int cardIndex) {
        ensurePriority(player);
        gameService.playCard(gameData, player, CastRequest.forCard(cardIndex).kicked(true).build());
    }

    public void castKickedCreature(Player player, int cardIndex, UUID targetId) {
        castPermanentFromHand(player, cardIndex, targetId, null, 0, true, (castTargetId, castTargetIds) ->
                gameService.playCard(gameData, player, CastRequest.forCard(cardIndex).targetId(castTargetId)
                        .targetIds(castTargetIds).kicked(true).build()));
    }

    public void castKickedCreatureForX(Player player, int cardIndex, int xValue, UUID targetId) {
        castPermanentFromHand(player, cardIndex, targetId, null, xValue, true, (castTargetId, castTargetIds) ->
                gameService.playCard(gameData, player, CastRequest.forCard(cardIndex).xValue(xValue)
                        .targetId(castTargetId).targetIds(castTargetIds).kicked(true).build()));
    }

    public void castKickedCreatureWithRepeatedCosts(Player player, int cardIndex, UUID targetId,
                                                     List<String> repeatedAdditionalCosts) {
        castPermanentFromHand(player, cardIndex, targetId, null, 0, true, (castTargetId, castTargetIds) ->
                gameService.playCard(gameData, player, CastRequest.forCard(cardIndex).targetId(castTargetId)
                        .targetIds(castTargetIds).kicked(true).repeatedAdditionalCosts(repeatedAdditionalCosts)
                        .build()));
    }

    public void castKickedCreatureWithPermanent(Player player, int cardIndex, UUID permanentId) {
        ensurePriority(player);
        gameService.playCard(gameData, player, CastRequest.forCard(cardIndex)
                .pay(CostPayment.permanent(kickerPermanentKey(player, cardIndex, AdditionalSlot.PERMANENT),
                        permanentId))
                .kicked(true).build());
    }

    public void castKickedInstant(Player player, int cardIndex) {
        ensurePriority(player);
        gameService.playCard(gameData, player, CastRequest.forCard(cardIndex).kicked(true).build());
    }

    public void castKickedInstant(Player player, int cardIndex, UUID targetId) {
        ensurePriority(player);
        gameService.playCard(gameData, player, CastRequest.forCard(cardIndex).targetId(targetId).kicked(true)
                .build());
    }

    public void castKickedInstantWithSacrifice(Player player, int cardIndex, UUID targetId, UUID sacrificePermanentId) {
        ensurePriority(player);
        gameService.playCard(gameData, player, CastRequest.forCard(cardIndex).targetId(targetId)
                .pay(CostPayment.permanent(kickerPermanentKey(player, cardIndex, AdditionalSlot.PERMANENT),
                        sacrificePermanentId)).kicked(true).build());
    }

    public void castKickedInstantWithSacrifices(Player player, int cardIndex, UUID targetId,
                                                 List<UUID> additionalTargetIds,
                                                 List<UUID> sacrificePermanentIds) {
        ensurePriority(player);
        gameService.playCard(gameData, player, CastRequest.forCard(cardIndex).targetId(targetId)
                .targetIds(additionalTargetIds).kicked(true)
                .pay(CostPayment.permanents(kickerPermanentKey(player, cardIndex, AdditionalSlot.PERMANENTS),
                        sacrificePermanentIds))
                .waterbendPaid(false).build());
    }

    public void castKickedSorcery(Player player, int cardIndex) {
        ensurePriority(player);
        gameService.playCard(gameData, player, CastRequest.forCard(cardIndex).kicked(true).build());
    }

    public void castKickedSorcery(Player player, int cardIndex, Map<UUID, Integer> damageAssignments) {
        ensurePriority(player);
        gameService.playCard(gameData, player, CastRequest.forCard(cardIndex)
                .damageAssignments(damageAssignments).kicked(true).build());
    }

    public void castKickedSorceryWithSacrifice(Player player, int cardIndex, UUID targetId, UUID kickerTargetId, UUID sacrificePermanentId) {
        ensurePriority(player);
        gameService.playCard(gameData, player, CastRequest.forCard(cardIndex).targetId(targetId)
                .targetIds(List.of(kickerTargetId))
                .pay(CostPayment.permanent(kickerPermanentKey(player, cardIndex, AdditionalSlot.PERMANENT),
                        sacrificePermanentId)).kicked(true).build());
    }

    public void castKickedSorceryWithSacrificeNoKickerTarget(Player player, int cardIndex, UUID targetId, UUID sacrificePermanentId) {
        ensurePriority(player);
        gameService.playCard(gameData, player, CastRequest.forCard(cardIndex).targetId(targetId)
                .pay(CostPayment.permanent(kickerPermanentKey(player, cardIndex, AdditionalSlot.PERMANENT),
                        sacrificePermanentId)).kicked(true).build());
    }

    public void castKickedSorceryWithSacrifices(Player player, int cardIndex, UUID targetId,
                                                List<UUID> sacrificePermanentIds) {
        ensurePriority(player);
        gameService.playCard(gameData, player, CastRequest.forCard(cardIndex).targetId(targetId).kicked(true)
                .pay(CostPayment.permanents(kickerPermanentKey(player, cardIndex, AdditionalSlot.PERMANENTS),
                        sacrificePermanentIds)).waterbendPaid(false).build());
    }

    public void castKickedSorceryWithTap(Player player, int cardIndex, UUID targetId, UUID tappedPermanentId) {
        ensurePriority(player);
        gameService.playCard(gameData, player, CastRequest.forCard(cardIndex).targetId(targetId)
                .pay(CostPayment.permanent(kickerPermanentKey(player, cardIndex, AdditionalSlot.PERMANENT),
                        tappedPermanentId)).kicked(true).build());
    }

    public void castInstantWithBuyback(Player player, int cardIndex, UUID targetId) {
        ensurePriority(player);
        gameService.playCard(gameData, player, CastRequest.forCard(cardIndex).targetId(targetId).buyback(true)
                .build());
    }

    public void castInstantWithDiscardBuyback(Player player, int cardIndex, UUID targetId,
                                              List<Integer> discardHandCardIndices) {
        ensurePriority(player);
        gameService.playCard(gameData, player, CastRequest.forCard(cardIndex).targetId(targetId)
                .pay(CostPayment.handCards(buybackKey(player, cardIndex, CostAction.DISCARD,
                        AdditionalSlot.HAND_CARDS),
                        discardHandCardIndices)).buyback(true).build());
    }

    /**
     * Cast an instant paying buyback, naming {@code sacrificePermanentId} for buyback's sacrifice when it has one,
     * else for the spell's own sacrifice (Worthy Cause).
     */
    public void castInstantWithSacrificeAndBuyback(Player player, int cardIndex, UUID targetId, UUID sacrificePermanentId) {
        ensurePriority(player);
        gameService.playCard(gameData, player, CastRequest.forCard(cardIndex).targetId(targetId)
                .pay(CostPayment.permanent(buybackKey(player, cardIndex, CostAction.SACRIFICE,
                        AdditionalSlot.PERMANENT),
                        sacrificePermanentId)).buyback(true).build());
    }

    public void castSorceryWithBuyback(Player player, int cardIndex, UUID targetId) {
        ensurePriority(player);
        gameService.playCard(gameData, player, CastRequest.forCard(cardIndex).targetId(targetId).buyback(true)
                .build());
    }

    /**
     * Casts a sorcery paying buyback, naming {@code sacrificePermanentId} for buyback's sacrifice when it has one,
     * else for the spell's own sacrifice.
     */
    public void castSorceryWithSacrificeAndBuyback(Player player, int cardIndex, UUID sacrificePermanentId) {
        ensurePriority(player);
        gameService.playCard(gameData, player, CastRequest.forCard(cardIndex)
                .pay(CostPayment.permanent(buybackKey(player, cardIndex, CostAction.SACRIFICE,
                        AdditionalSlot.PERMANENT),
                        sacrificePermanentId)).buyback(true).build());
    }

    public void castSorceryWithSacrificesAndBuyback(Player player, int cardIndex, UUID targetId,
                                                     List<UUID> sacrificePermanentIds) {
        ensurePriority(player);
        gameService.playCard(gameData, player, CastRequest.forCard(cardIndex).targetId(targetId)
                .pay(CostPayment.permanents(buybackKey(player, cardIndex, CostAction.SACRIFICE,
                        AdditionalSlot.PERMANENTS), sacrificePermanentIds)).buyback(true).waterbendPaid(false)
                .build());
    }

    public void castCreatureWithGraveyardExile(Player player, int cardIndex, int exileGraveyardCardIndex) {
        castCreatureWithMultipleGraveyardExile(player, cardIndex, List.of(exileGraveyardCardIndex));
    }

    public void castCreatureWithMultipleGraveyardExile(Player player, int cardIndex, List<Integer> exileGraveyardCardIndices) {
        ensurePriority(player);
        gameService.playCard(gameData, player, CastRequest.forCard(cardIndex)
                .pay(ownCost(player, cardIndex, AdditionalSlot.GRAVEYARD_CARDS,
                        null, null, exileGraveyardCardIndices)).build());
    }

    /**
     * Casts the card at {@code cardIndex} of the player's hand for its alternative cost (the one the cast names,
     * {@link #castNaming}, else its only one), exiling the graveyard cards at {@code exileGraveyardCardIndices} for
     * the parts of that cost that exile graveyard cards (a graveyard exile, collected evidence), spread in order.
     */
    public void castWithAlternativeGraveyardExile(Player player, int cardIndex,
                                                  List<Integer> exileGraveyardCardIndices) {
        castWithAlternativeGraveyardExile(player, cardIndex, null, exileGraveyardCardIndices);
    }

    /** As {@link #castWithAlternativeGraveyardExile(Player, int, List)}, targeting {@code targetId}. */
    public void castWithAlternativeGraveyardExile(Player player, int cardIndex, UUID targetId,
                                                  List<Integer> exileGraveyardCardIndices) {
        ensurePriority(player);
        CastRequest.Builder cast = CastRequest.forCard(cardIndex).targetId(targetId).forceAlternateCost(true);
        java.util.function.Predicate<CastCosts.PayableCost> exiles = part -> part.graveyardCards() != Takes.NONE;
        List<CastCosts.PayableCost> parts = alternativeCostParts(player, cardIndex);
        if (parts.stream().noneMatch(exiles)) {
            cast.pay(CostPayment.graveyardCards(CostKey.alternativeCost(0), exileGraveyardCardIndices));
        } else {
            spread(parts, exiles, CastCosts.PayableCost::graveyardCards, exileGraveyardCardIndices)
                    .forEach((key, indices) -> cast.pay(CostPayment.graveyardCards(key, indices)));
        }
        gameService.playCard(gameData, player, cast.build());
    }

    public void castFromGraveyard(Player player, int graveyardCardIndex) {
        ensurePriority(player);
        gameService.playFlashbackSpell(gameData, player, CastRequest.forCard(graveyardCardIndex).build());
    }

    /**
     * Casts the graveyard card at {@code graveyardCardIndex} (flashback or a graveyard cast permission), announcing
     * whether it is {@code kicked} and the payments of its repeatable additional costs (CR 601.2b).
     */
    public void castFromGraveyardPaying(Player player, int graveyardCardIndex, UUID targetId,
                                        boolean kicked, List<String> repeatedAdditionalCosts) {
        ensurePriority(player);
        gameService.playFlashbackSpell(gameData, player, CastRequest.forCard(graveyardCardIndex).targetId(targetId)
                .kicked(kicked).repeatedAdditionalCosts(repeatedAdditionalCosts).build());
    }

    /**
     * Casts the graveyard card at {@code graveyardCardIndex} through the graveyard cast permission with the id
     * {@code castPermissionId} ({@code GraveyardCastPermission.id()}, CR 601.2b, 118.9a).
     */
    public void castFromGraveyardThrough(Player player, int graveyardCardIndex, String castPermissionId) {
        castFromGraveyardThrough(castPermissionId, () -> castFromGraveyard(player, graveyardCardIndex));
    }

    /** Runs {@code cast}, a library-top cast, announcing that it uses the permission with the id {@code permissionId}. */
    public void castThrough(String permissionId, Runnable cast) {
        gameService.castThroughPermission(gameData, permissionId, cast);
    }

    /** Runs {@code cast}, a graveyard cast, announcing that it uses the permission with the id {@code castPermissionId}. */
    public void castFromGraveyardThrough(String castPermissionId, Runnable cast) {
        gameService.castThroughPermission(gameData, castPermissionId, cast);
    }

    /**
     * Casts the graveyard card at {@code graveyardCardIndex}, discarding the hand cards {@code firstDiscardHandCardIndex}
     * and {@code additionalDiscardHandCardIndices} for its permission's discards ({@link #graveyardPermissionParts}),
     * or, when that permission discards nothing, for the spell's own discard costs.
     */
    public void castFromGraveyardWithDiscards(Player player, int graveyardCardIndex,
                                              int firstDiscardHandCardIndex,
                                              List<Integer> additionalDiscardHandCardIndices) {
        ensurePriority(player);
        List<Integer> discards = new ArrayList<>(List.of(firstDiscardHandCardIndex));
        discards.addAll(additionalDiscardHandCardIndices);
        CastRequest.Builder cast = CastRequest.forCard(graveyardCardIndex).damageAssignments(Map.of());
        if (!payPermissionHandCards(cast, graveyardPermissionParts(player, graveyardCardIndex), discards)) {
            Card face = graveyardCardAt(player, graveyardCardIndex);
            cast.pay(ownCost(player, face, AdditionalSlot.HAND_CARD, null,
                            List.of(firstDiscardHandCardIndex), null))
                    .pay(ownCost(player, face, AdditionalSlot.HAND_CARDS, null,
                            additionalDiscardHandCardIndices, null));
        }
        gameService.playFlashbackSpell(gameData, player, cast.build());
    }

    /**
     * Casts the graveyard card at {@code graveyardCardIndex}, removing counters from {@code counterCostPermanentIds}
     * for its permission's counter-removal cost, or, when it has none, naming them for the spell's own
     * multi-permanent cost.
     */
    public void castFromGraveyardWithCounterCost(Player player, int graveyardCardIndex,
                                                  List<UUID> counterCostPermanentIds) {
        ensurePriority(player);
        CastRequest.Builder cast = CastRequest.forCard(graveyardCardIndex).damageAssignments(Map.of());
        if (!payPermissionPermanents(cast, graveyardPermissionParts(player, graveyardCardIndex),
                GameTestHarness::removesCounters, counterCostPermanentIds)) {
            cast.pay(ownCost(player, graveyardCardAt(player, graveyardCardIndex), AdditionalSlot.PERMANENTS,
                    counterCostPermanentIds, null, null));
        }
        gameService.playFlashbackSpell(gameData, player, cast.build());
    }

    /**
     * Casts the graveyard card at {@code graveyardCardIndex}, naming {@code sacrificePermanentId} for its permission's
     * sacrifice (or permanent exile, or forage's Food), or, when it has none, for the spell's own single sacrifice.
     */
    public void castFromGraveyardWithSacrifice(Player player, int graveyardCardIndex, UUID sacrificePermanentId) {
        ensurePriority(player);
        CastRequest.Builder cast = CastRequest.forCard(graveyardCardIndex);
        if (!payPermissionPermanents(cast, graveyardPermissionParts(player, graveyardCardIndex),
                GameTestHarness::takesPermanentsAway, listOf(sacrificePermanentId))) {
            cast.pay(ownCost(player, graveyardCardAt(player, graveyardCardIndex), AdditionalSlot.PERMANENT,
                    listOf(sacrificePermanentId), null, null));
        }
        gameService.playFlashbackSpell(gameData, player, cast.build());
    }

    public void castFromGraveyardWithSacrifices(Player player, int graveyardCardIndex, UUID targetId,
                                                List<UUID> sacrificePermanentIds) {
        List<Card> graveyard = gameData.playerGraveyards.get(player.getId());
        Card graveyardCard = graveyard != null && graveyardCardIndex >= 0 && graveyardCardIndex < graveyard.size()
                ? graveyard.get(graveyardCardIndex) : null;
        List<CastCosts.PayableCost> parts = graveyardPermissionParts(player, graveyardCardIndex);
        castWithDeclaredEtbTargets(player, graveyardCard, true, targetId, null, 0, false,
                (castTargetId, castTargetIds) -> {
                    CastRequest.Builder cast = CastRequest.forCard(graveyardCardIndex).targetId(castTargetId)
                            .damageAssignments(Map.of());
                    if (!payPermissionPermanents(cast, parts, GameTestHarness::takesPermanentsAway,
                            sacrificePermanentIds)) {
                        cast.pay(ownCost(player, graveyardCard, AdditionalSlot.PERMANENTS,
                                sacrificePermanentIds, null, null));
                    }
                    gameService.playFlashbackSpell(gameData, player, cast.build());
                });
    }

    public void castFromGraveyard(Player player, int graveyardCardIndex, CardType chosenGraveyardType) {
        ensurePriority(player);
        gameService.playFlashbackSpell(gameData, player, CastRequest.forCard(graveyardCardIndex)
                .chosenGraveyardType(chosenGraveyardType).build());
    }

    /**
     * Casts the graveyard card at {@code graveyardCardIndex}, exiling the graveyard cards {@code exileGraveyardCardIndices}
     * for its permission's graveyard exiles, or, when it exiles none, for the spell's own costs. The indices of a
     * flashback's or the card's own graveyard cast's exiles count the graveyard with the card still in it, and are
     * passed on counted without it, as a cast names them (CR 601.2a); an escape a permission grants counts them
     * without it already.
     */
    public void castFromGraveyard(Player player, int graveyardCardIndex, List<Integer> exileGraveyardCardIndices) {
        ensurePriority(player);
        CastRequest.Builder cast = CastRequest.forCard(graveyardCardIndex);
        List<CastCosts.PayableCost> parts = graveyardPermissionParts(player, graveyardCardIndex);
        if (parts.stream().anyMatch(part -> part.graveyardCards() != Takes.NONE)) {
            List<Integer> named = countsWithCard(player, graveyardCardIndex)
                    ? withoutCastCard(graveyardCardIndex, exileGraveyardCardIndices) : exileGraveyardCardIndices;
            spread(parts, part -> part.graveyardCards() != Takes.NONE, CastCosts.PayableCost::graveyardCards, named)
                    .forEach((key, cards) -> cast.pay(CostPayment.graveyardCards(key, cards)));
        } else {
            cast.pay(ownCost(player, graveyardCardAt(player, graveyardCardIndex),
                    AdditionalSlot.GRAVEYARD_CARDS, null, null, exileGraveyardCardIndices));
        }
        gameService.playFlashbackSpell(gameData, player, cast.build());
    }

    /** Casts the graveyard card at {@code graveyardCardIndex} at a single target. */
    public void castFromGraveyardTargeting(Player player, int graveyardCardIndex, UUID targetId) {
        ensurePriority(player);
        gameService.playFlashbackSpell(gameData, player, CastRequest.forCard(graveyardCardIndex).targetId(targetId).build());
    }

    public void castFromGraveyard(Player player, UUID graveyardCardId) {
        ensurePriority(player);
        gameService.playFlashbackSpell(gameData, player, CastRequest.forCard(graveyardCardId).build());
    }

    /** Retrace a spell from the graveyard, discarding the hand card at {@code discardHandCardIndex}. */
    public void castRetrace(Player player, int graveyardCardIndex, int discardHandCardIndex) {
        castRetrace(player, graveyardCardIndex, discardHandCardIndex, null);
    }

    /** Retrace a targeted spell from the graveyard, discarding the hand card at {@code discardHandCardIndex}. */
    public void castRetrace(Player player, int graveyardCardIndex, int discardHandCardIndex, UUID targetId) {
        ensurePriority(player);
        gameService.playFlashbackSpell(gameData, player, CastRequest.forCard(graveyardCardIndex).targetId(targetId)
                .pay(CostPayment.handCard(permissionDiscardKey(player, graveyardCardIndex), discardHandCardIndex))
                .build());
    }

    /** Casts a jump-start spell from the graveyard, discarding the selected hand card. */
    public void castJumpStart(Player player, int graveyardCardIndex, int discardHandCardIndex) {
        castJumpStart(player, graveyardCardIndex, discardHandCardIndex, null);
    }

    /** Casts a targeted jump-start spell from the graveyard, discarding the selected hand card. */
    public void castJumpStart(Player player, int graveyardCardIndex, int discardHandCardIndex, UUID targetId) {
        ensurePriority(player);
        gameService.playFlashbackSpell(gameData, player, CastRequest.forCard(graveyardCardIndex).targetId(targetId)
                .pay(CostPayment.handCard(permissionDiscardKey(player, graveyardCardIndex), discardHandCardIndex))
                .build());
    }

    public void castFromExile(Player player, UUID exileCardId) {
        ensurePriority(player);
        gameService.playCardFromExile(gameData, player, CastRequest.forCard(exileCardId).build());
    }

    /**
     * Casts the exiled card {@code exileCardId}, announcing whether it is {@code kicked} and the payments of its
     * repeatable additional costs (CR 601.2b).
     */
    public void castFromExilePaying(Player player, UUID exileCardId, UUID targetId, boolean kicked,
                                    List<String> repeatedAdditionalCosts) {
        ensurePriority(player);
        gameService.playCardFromExile(gameData, player, CastRequest.forCard(exileCardId).targetId(targetId)
                .kicked(kicked).repeatedAdditionalCosts(repeatedAdditionalCosts).build());
    }

    /**
     * Casts the exiled modal card {@code exileCardId} with the mode selection {@code modeEncoding}, announcing
     * {@code modalXValue} as its X beside it (CR 601.2b), at {@code targetId} or the several {@code targetIds}.
     */
    public void castModalFromExileForX(Player player, UUID exileCardId, int modeEncoding, int modalXValue,
                                       UUID targetId, List<UUID> targetIds) {
        ensurePriority(player);
        gameService.playCardFromExile(gameData, player, CastRequest.forCard(exileCardId).xValue(modeEncoding)
                .targetId(targetId).targetIds(targetIds).modalXValue(modalXValue).build());
    }

    /**
     * Casts the modal graveyard card at {@code graveyardCardIndex} with the mode selection {@code modeEncoding},
     * announcing {@code modalXValue} as its X beside it (CR 601.2b), at {@code targetId} or the several
     * {@code targetIds}.
     */
    public void castModalFromGraveyardForX(Player player, int graveyardCardIndex, int modeEncoding, int modalXValue,
                                           UUID targetId, List<UUID> targetIds) {
        ensurePriority(player);
        gameService.playFlashbackSpell(gameData, player, CastRequest.forCard(graveyardCardIndex).xValue(modeEncoding)
                .targetId(targetId).targetIds(targetIds).modalXValue(modalXValue).build());
    }

    /**
     * Casts the modal card on top of the player's library with the mode selection {@code modeEncoding}, announcing
     * {@code modalXValue} as its X beside it (CR 601.2b), at {@code targetId}.
     */
    public void castModalFromLibraryTopForX(Player player, int modeEncoding, int modalXValue, UUID targetId) {
        ensurePriority(player);
        gameService.playCardFromLibraryTop(gameData, player, CastRequest.builder().xValue(modeEncoding)
                .targetId(targetId).modalXValue(modalXValue).build());
    }

    /**
     * Casts the exiled card {@code exileCardId}, removing counters from {@code counterCostPermanentIds} for the
     * counter-removal cost of the permission it is cast through; naming none when no permission has one.
     */
    public void castFromExile(Player player, UUID exileCardId, List<UUID> counterCostPermanentIds) {
        ensurePriority(player);
        Card card = gameData.findExiledCard(exileCardId) == null ? null : gameData.findExiledCard(exileCardId).card();
        CastRequest.Builder cast = CastRequest.forCard(exileCardId);
        payPermissionPermanents(cast, card == null ? List.of() : castCosts.permissionCosts(gameData, player.getId(),
                card, new CastSource.Exile(exileCardId, com.github.laxika.magicalvibes.model.Zone.EXILE)),
                GameTestHarness::removesCounters, counterCostPermanentIds);
        gameService.playCardFromExile(gameData, player, cast.build());
    }

    public void castFromExileWithConvoke(Player player, UUID exileCardId, List<UUID> convokeCreatureIds) {
        ensurePriority(player);
        gameService.playCardFromExile(gameData, player, CastRequest.forCard(exileCardId)
                .convokeCreatureIds(convokeCreatureIds).build());
    }

    /**
     * Casts the exiled card {@code exileCardId} for the waterbend {X} a permission offers, tapping
     * {@code waterbendPermanentIds} for it (that alternative cost's only part).
     */
    public void castFromExileWithWaterbend(Player player, UUID exileCardId, List<UUID> waterbendPermanentIds) {
        ensurePriority(player);
        gameService.playCardFromExile(gameData, player, CastRequest.forCard(exileCardId)
                .pay(CostPayment.permanents(CostKey.alternativeCost(0), waterbendPermanentIds))
                .waterbendPaid(true).build());
    }

    public void castFromExile(Player player, UUID exileCardId, UUID targetId) {
        castWithDeclaredEtbTargets(player, exiledCard(exileCardId), true, targetId, null, 0, false,
                (castTargetId, castTargetIds) ->
                        gameService.playCardFromExile(gameData, player, CastRequest.forCard(exileCardId).targetId(castTargetId).build()));
    }

    /** Casts the exiled adventurer card as its Adventure, targeting {@code targetId} when it has a target. */
    public void castAdventureFromExile(Player player, UUID exileCardId, UUID targetId) {
        ensurePriority(player);
        gameService.playCardFromExile(gameData, player, CastRequest.forCard(exileCardId).targetId(targetId)
                .adventure(true).build());
    }

    public void castAdventureFromExile(Player player, UUID exileCardId) {
        castAdventureFromExile(player, exileCardId, null);
    }

    private Card exiledCard(UUID exileCardId) {
        var exiled = gameData.findExiledCard(exileCardId);
        return exiled == null ? null : exiled.card();
    }

    public void castFromExileWithFlashforward(Player player, UUID exileCardId, UUID targetId) {
        castWithDeclaredEtbTargets(player, exiledCard(exileCardId), true, targetId, null, 0, false,
                (castTargetId, castTargetIds) ->
                        castNaming(HandAlternativeCost.Source.FLASHFORWARD.id(), () ->
                                gameService.playCardFromExile(gameData, player,
                                        CastRequest.forCard(exileCardId).targetId(castTargetId).build())));
    }

    public void castAdventure(Player player, int cardIndex, List<UUID> targetIds) {
        castAdventure(player, cardIndex, null, null, targetIds, null, null);
    }

    public void castAdventure(Player player, int cardIndex, int xValue,
                               Map<UUID, Integer> damageAssignments) {
        castAdventure(player, cardIndex, xValue, null, List.of(), damageAssignments, null);
    }

    public void castAdventure(Player player, int cardIndex, UUID targetId) {
        castAdventure(player, cardIndex, null, targetId, List.of(), null, null);
    }

    public void castAdventure(Player player, int cardIndex, UUID sacrificePermanentId,
                               List<UUID> targetIds) {
        castAdventure(player, cardIndex, null, null, targetIds, null, sacrificePermanentId);
    }

    /** Casts the hand card at {@code cardIndex} as the Adventure a static effect grants it (Starting Town NPC). */
    public void castGrantedAdventure(Player player, int cardIndex) {
        gameService.castAsGrantedAdventure(gameData, () -> castAdventure(player, cardIndex, List.of()));
    }

    /** Casts the hand card at {@code cardIndex} as its Adventure through the cast route a client's request takes. */
    private void castAdventure(Player player, int cardIndex, Integer xValue, UUID targetId, List<UUID> targetIds,
                               Map<UUID, Integer> damageAssignments, UUID sacrificePermanentId) {
        ensurePriority(player);
        Card card = handCard(player, cardIndex);
        CostPayment sacrifice = ownCost(player, card == null ? null : card.getBackFaceCard(),
                AdditionalSlot.PERMANENT, listOf(sacrificePermanentId), null, null);
        casts.playAdventureCard(player, cardIndex, xValue, targetId, targetIds, damageAssignments,
                sacrifice == null ? List.of() : List.of(sacrifice));
    }

    public void castAdventureFromGraveyard(Player player, int graveyardCardIndex) {
        ensurePriority(player);
        casts.playAdventureCardFromGraveyard(player, graveyardCardIndex, 0, null, List.of(), null);
    }

    /** Plots the card at {@code cardIndex} of the player's hand, a special action (CR 116.2k). */
    public void plot(Player player, int cardIndex) {
        ensurePriority(player);
        gameService.plotCard(gameData, player, cardIndex);
    }

    /** Foretells the card at {@code cardIndex} of the player's hand, a special action (CR 116.2h). */
    public void foretell(Player player, int cardIndex) {
        ensurePriority(player);
        gameService.foretellCard(gameData, player, cardIndex);
    }

    public void unlockRoomDoor(Player player, int permanentIndex, int doorIndex) {
        ensurePriority(player);
        gameService.unlockRoomDoor(gameData, player, permanentIndex, doorIndex);
    }

    public void castCreatureWithAlternateCost(Player player, int cardIndex, List<UUID> sacrificePermanentIds) {
        castWithAlternateCost(player, cardIndex, sacrificePermanentIds);
    }

    /** Casts the hand card at {@code cardIndex} prototyped (CR 719.3), for its prototype mana cost or a free cast. */
    public void castPrototyped(Player player, int cardIndex) {
        ensurePriority(player);
        gameService.playCard(gameData, player, CastRequest.forCard(cardIndex).prototyped(true).build());
    }

    /**
     * The id players target {@code card}'s spell on the stack by: an id of its own for a spell cast face down
     * (CR 708.5), else the card's id.
     */
    public UUID stackIdOf(Card card) {
        return gameData.stack.stream()
                .filter(entry -> entry.getCard() != null && entry.getCard().getId().equals(card.getId()))
                .map(StackEntry::getTargetableId)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(card.getName() + " is not on the stack"));
    }

    public void castCreatureWithMorph(Player player, int cardIndex) {
        ensurePriority(player);
        gameService.playCard(gameData, player, CastRequest.forCard(cardIndex).castFaceDown(true).build());
    }

    public void turnFaceUp(Player player, int permanentIndex) {
        ensurePriority(player);
        gameService.turnFaceUp(gameData, player, permanentIndex, null, List.of());
    }

    public void turnFaceUp(Player player, int permanentIndex, int revealedHandCardIndex) {
        ensurePriority(player);
        gameService.turnFaceUp(gameData, player, permanentIndex, revealedHandCardIndex, List.of());
    }

    public void turnFaceUp(Player player, int permanentIndex, List<UUID> morphAdditionalCostPermanentIds) {
        ensurePriority(player);
        gameService.turnFaceUp(gameData, player, permanentIndex, null, morphAdditionalCostPermanentIds);
    }

    /**
     * Cast any spell (creature, artifact, etc.) using its alternate hand cost, paying the given permanent IDs: each
     * keyed to the part of that cost that sacrifices, taps or returns it ({@link #payAlternativeCostPermanents}).
     */
    public void castWithAlternateCost(Player player, int cardIndex, List<UUID> alternateCostPermanentIds) {
        ensurePriority(player);
        if (alternateCostPermanentIds == null || alternateCostPermanentIds.isEmpty()) {
            casts.playCardWithAlternateCost(player, cardIndex, 0, null, null, List.of());
        } else {
            CastRequest.Builder cast = CastRequest.forCard(cardIndex).forceAlternateCost(true);
            payAlternativeCostPermanents(cast, player, cardIndex, alternateCostPermanentIds);
            gameService.playCard(gameData, player, cast.build());
        }
    }

    /**
     * The {@code ALTERNATIVE} parts of the alternative cost {@code player}'s forced cast of the card at
     * {@code cardIndex} pays: the one the cast names ({@link #castNaming}), else the card's only one; none when that
     * isn't decided.
     */
    public List<CastCosts.PayableCost> alternativeCostParts(Player player, int cardIndex) {
        List<Card> cards = gameData.castingSourceCards(player.getId());
        if (cards == null || cardIndex < 0 || cardIndex >= cards.size()) {
            return List.of();
        }
        List<HandAlternativeCost> costs = gameQueryService.castGrants().handAlternativeCosts(gameData, player.getId(),
                cards.get(cardIndex), null);
        String named = gameData.announcedAlternativeCostId;
        return costs.stream()
                .filter(cost -> named == null ? costs.size() == 1 : cost.id().equals(named))
                .findFirst()
                .map(CastCosts::alternativeCostParts)
                .orElse(List.of());
    }

    /**
     * Names {@code permanentIds} on {@code cast} for the parts of the alternative cost {@code player}'s forced cast of
     * the card at {@code cardIndex} pays that take permanents ({@link #alternativeCostParts}), spread in order over
     * them; under the first {@code ALTERNATIVE} part when no part takes any, which the cast refuses.
     */
    private void payAlternativeCostPermanents(CastRequest.Builder cast, Player player, int cardIndex,
                                              List<UUID> permanentIds) {
        if (!payPermissionPermanents(cast, alternativeCostParts(player, cardIndex),
                part -> part.permanents() != Takes.NONE, permanentIds)) {
            cast.pay(CostPayment.permanents(CostKey.alternativeCost(0), permanentIds));
        }
    }

    /**
     * Names {@code handCardIndices} on {@code cast} for the parts of the alternative cost {@code player}'s forced cast
     * of the card at {@code cardIndex} pays that take hand cards (its discards, the cards it exiles from hand), spread
     * in order over them; under the first {@code ALTERNATIVE} part when no part takes any, which the cast refuses.
     */
    private void payAlternativeCostHandCards(CastRequest.Builder cast, Player player, int cardIndex,
                                             List<Integer> handCardIndices) {
        if (!payPermissionHandCards(cast, alternativeCostParts(player, cardIndex), handCardIndices)) {
            cast.pay(CostPayment.handCards(CostKey.alternativeCost(0), handCardIndices));
        }
    }

    /**
     * Casts the card at {@code cardIndex} of the player's hand for the alternative cost the player names as
     * {@code alternativeCostId} ({@code CastGrants.handAlternativeCosts}), paying the given permanent IDs.
     */
    public void castForAlternativeCost(Player player, int cardIndex, String alternativeCostId,
                                       List<UUID> alternateCostPermanentIds) {
        ensurePriority(player);
        gameService.castForAlternativeCost(gameData, alternativeCostId,
                () -> castWithAlternateCost(player, cardIndex, alternateCostPermanentIds));
    }

    /**
     * Runs {@code cast}, a cast from hand made through any of this harness's cast methods, for the alternative cost
     * its caster names as {@code alternativeCostId} ({@code CastGrants.handAlternativeCosts}).
     */
    public void castNaming(String alternativeCostId, Runnable cast) {
        gameService.castForAlternativeCost(gameData, alternativeCostId, cast);
    }

    /** The id of the alternative cost {@code controller}'s permanent named {@code cardName} offers to spells. */
    public String permanentAlternativeCostId(Player controller, String cardName) {
        return HandAlternativeCost.permanentCostId(getPermanentId(controller, cardName));
    }

    public void castCreatureWithBeholdPermanent(Player player, int cardIndex, UUID permanentId) {
        ensurePriority(player);
        gameService.playCard(gameData, player, CastRequest.forCard(cardIndex)
                .pay(ownCost(player, cardIndex, AdditionalSlot.BEHOLD, listOf(permanentId), null, null))
                .build());
    }

    public void castCreatureWithBeholdHandCard(Player player, int cardIndex, int beholdHandCardIndex) {
        ensurePriority(player);
        gameService.playCard(gameData, player, CastRequest.forCard(cardIndex)
                .pay(ownCost(player, cardIndex, AdditionalSlot.BEHOLD,
                        null, listOf(beholdHandCardIndex), null)).build());
    }

    /**
     * Casts an untargeted card from hand, revealing the hand card at {@code revealHandCardIndex} for its "reveal a card
     * from your hand" additional cost, rather than what the cost asks instead.
     */
    public void castWithReveal(Player player, int cardIndex, int revealHandCardIndex) {
        ensurePriority(player);
        gameService.playCard(gameData, player, CastRequest.forCard(cardIndex)
                .pay(ownCost(player, cardIndex, AdditionalSlot.HAND_CARD,
                        null, listOf(revealHandCardIndex), null)).build());
    }

    public void castCreatureWithChosenType(Player player, int cardIndex, CardSubtype chosenSubtype) {
        ensurePriority(player);
        gameService.playCard(gameData, player, CastRequest.forCard(cardIndex)
                .beholdChosenSubtype(chosenSubtype).build());
    }

    /** Cast a targeted instant using its alternate hand cost (e.g. Fireblast sacrificing two Mountains). */
    public void castInstantWithAlternateCost(Player player, int cardIndex, UUID targetId,
                                             List<UUID> alternateCostPermanentIds) {
        castHandCard(player, cardIndex, targetId, null, 0, false, (castTargetId, castTargetIds) -> {
            if (alternateCostPermanentIds == null || alternateCostPermanentIds.isEmpty()) {
                casts.playCardWithAlternateCost(player, cardIndex, 0, castTargetId, null, castTargetIds);
            } else {
                CastRequest.Builder cast = CastRequest.forCard(cardIndex).targetId(castTargetId)
                        .targetIds(castTargetIds).forceAlternateCost(true);
                payAlternativeCostPermanents(cast, player, cardIndex, alternateCostPermanentIds);
                gameService.playCard(gameData, player, cast.build());
            }
        });
    }

    public void castCreatureWithEvoke(Player player, int cardIndex, UUID targetId) {
        castPermanentFromHand(player, cardIndex, targetId, null, 0, false, (castTargetId, castTargetIds) ->
                casts.playCardWithEvoke(player, cardIndex, 0, castTargetId, null, castTargetIds));
    }

    public void castWithProwl(Player player, int cardIndex, UUID targetId) {
        castHandCard(player, cardIndex, targetId, null, 0, false, (castTargetId, castTargetIds) ->
                casts.playCardWithProwl(player, cardIndex, 0, castTargetId, null, castTargetIds));
    }

    /**
     * Casts a spell for a payload-free alternative cost (e.g. Spinning Darkness's "exile the top
     * three black cards of your graveyard rather than pay this spell's mana cost").
     */
    public void castWithAlternateCost(Player player, int cardIndex, UUID targetId) {
        castHandCard(player, cardIndex, targetId, null, 0, false, (castTargetId, castTargetIds) ->
                casts.playCardWithAlternateCost(player, cardIndex, 0, castTargetId, null, castTargetIds));
    }

    /** Casts a spell for its overload cost (CR 702.96a). Overloaded spells take no targets. */
    public void castWithOverload(Player player, int cardIndex) {
        castWithOverload(player, cardIndex, 0);
    }

    /** Overload cast of an {X} spell (e.g. Street Spasm's overload {X}{X}{R}{R}). */
    public void castWithOverload(Player player, int cardIndex, int xValue) {
        ensurePriority(player);
        casts.playCardWithOverload(player, cardIndex, xValue);
    }

    /**
     * Casts a creature that may sacrifice creatures as an additional cost to reduce its cost (Torgaar), sacrificing
     * {@code sacrificePermanentIds}.
     */
    public void castCreatureWithSacrificeForReduction(Player player, int cardIndex, UUID targetId, List<UUID> sacrificePermanentIds) {
        castPermanentFromHand(player, cardIndex, targetId, null, 0, false, (castTargetId, castTargetIds) ->
                gameService.playCard(gameData, player, CastRequest.forCard(cardIndex).targetId(castTargetId)
                        .targetIds(castTargetIds)
                        .pay(ownCost(player, cardIndex, AdditionalSlot.PERMANENTS,
                                sacrificePermanentIds, null, null))
                        .build()));
    }

    /**
     * Casts a spell that may remove counters from permanents as an additional cost to reduce its cost, removing them
     * from {@code permanentIds}.
     */
    public void castCreatureWithCounterCostReduction(Player player, int cardIndex,
                                                      List<UUID> permanentIds) {
        ensurePriority(player);
        gameService.playCard(gameData, player, CastRequest.forCard(cardIndex)
                .pay(ownCost(player, cardIndex, AdditionalSlot.PERMANENTS,
                        permanentIds, null, null)).build());
    }

    public void castEnchantment(Player player, int cardIndex) {
        ensurePriority(player);
        gameService.playCard(gameData, player, CastRequest.forCard(cardIndex).xValue(0).build());
    }

    public void castEnchantment(Player player, int cardIndex, UUID targetId) {
        castCreature(player, cardIndex, 0, targetId);
    }

    public void castEnchantment(Player player, int cardIndex, List<UUID> targetIds) {
        castPermanentFromHand(player, cardIndex, null, targetIds, 0, false, (castTargetId, castTargetIds) ->
                gameService.playCard(gameData, player, CastRequest.forCard(cardIndex).targetId(castTargetId)
                        .targetIds(castTargetIds).build()));
    }

    public void castEnchantmentWithRepeatedCosts(Player player, int cardIndex,
                                                   List<String> repeatedAdditionalCosts) {
        ensurePriority(player);
        gameService.playCard(gameData, player, CastRequest.forCard(cardIndex)
                .repeatedAdditionalCosts(repeatedAdditionalCosts).build());
    }

    public void castArtifact(Player player, int cardIndex) {
        ensurePriority(player);
        gameService.playCard(gameData, player, CastRequest.forCard(cardIndex).xValue(0).build());
    }

    public void castArtifact(Player player, int cardIndex, int xValue) {
        ensurePriority(player);
        gameService.playCard(gameData, player, CastRequest.forCard(cardIndex).xValue(xValue).build());
    }

    public void castArtifact(Player player, int cardIndex, UUID targetId) {
        castCreature(player, cardIndex, 0, targetId);
    }

    /** Plays the land at {@code cardIndex} of {@code player}'s graveyard, a special action of its own (CR 116.2a). */
    public void playGraveyardLand(Player player, int cardIndex) {
        ensurePriority(player);
        List<Card> graveyard = gameData.playerGraveyards.getOrDefault(player.getId(), List.of());
        if (cardIndex < 0 || cardIndex >= graveyard.size()) {
            throw new IllegalArgumentException("Invalid graveyard card index");
        }
        gameService.playGraveyardLand(gameData, player, graveyard.get(cardIndex).getId(), 0);
    }

    public void playGraveyardLand(Player player, UUID graveyardCardId) {
        ensurePriority(player);
        gameService.playGraveyardLand(gameData, player, graveyardCardId, 0);
    }

    public void castPlaneswalker(Player player, int cardIndex) {
        ensurePriority(player);
        gameService.playCard(gameData, player, CastRequest.forCard(cardIndex).xValue(0).build());
    }

    public void castPlaneswalker(Player player, int cardIndex, int xValue) {
        ensurePriority(player);
        gameService.playCard(gameData, player, CastRequest.forCard(cardIndex).xValue(xValue).build());
    }

    public void castSorcery(Player player, int cardIndex, int xValue) {
        ensurePriority(player);
        gameService.playCard(gameData, player, CastRequest.forCard(cardIndex).xValue(xValue).build());
    }

    public void castSorcery(Player player, int cardIndex) {
        castSorcery(player, cardIndex, 0);
    }

    public void castSorceryWithBehold(Player player, int cardIndex, int xValue, CardSubtype chosenType,
                                      List<UUID> beholdPermanentIds, List<Integer> beholdHandCardIndices) {
        ensurePriority(player);
        gameService.playCard(gameData, player, CastRequest.forCard(cardIndex).xValue(xValue)
                .pay(ownCost(player, cardIndex, AdditionalSlot.BEHOLD_SELECTION,
                        beholdPermanentIds, beholdHandCardIndices, null))
                .beholdChosenSubtype(chosenType).build());
    }

    public void castSorcery(Player player, int cardIndex, UUID targetPlayerId) {
        castHandCard(player, cardIndex, targetPlayerId, null, 0, false, (castTargetId, castTargetIds) ->
                gameService.playCard(gameData, player, CastRequest.forCard(cardIndex).xValue(0).targetId(castTargetId).build()));
    }

    public void castSorcery(Player player, int cardIndex, int xValue, UUID targetId) {
        castHandCard(player, cardIndex, targetId, null, xValue, false,
                (castTargetId, castTargetIds) ->
                        gameService.playCard(gameData, player, CastRequest.forCard(cardIndex).xValue(xValue).targetId(castTargetId).build()));
    }

    public void castSorcery(Player player, int cardIndex, List<UUID> targetIds) {
        castHandCard(player, cardIndex, null, targetIds, 0, false,
                (castTargetId, castTargetIds) ->
                        gameService.playCard(gameData, player, CastRequest.forCard(cardIndex)
                                .targetIds(castTargetIds).build()));
    }

    public void castSorcery(Player player, int cardIndex, UUID targetId, List<UUID> targetIds) {
        castHandCard(player, cardIndex, targetId, targetIds, 0, false,
                (castTargetId, castTargetIds) ->
                        gameService.playCard(gameData, player, CastRequest.forCard(cardIndex)
                                .targetId(castTargetId).targetIds(castTargetIds).build()));
    }

    public void castSorcery(Player player, int cardIndex, int xValue, List<UUID> targetIds) {
        castHandCard(player, cardIndex, null, targetIds, xValue, false,
                (castTargetId, castTargetIds) ->
                        gameService.playCard(gameData, player, CastRequest.forCard(cardIndex).xValue(xValue)
                                .targetIds(castTargetIds).build()));
    }

    public void castSorceryWithChosenCreatureType(Player player, int cardIndex, int xValue,
                                                   CardSubtype chosenType, List<UUID> targetIds) {
        ensurePriority(player);
        gameService.playCard(gameData, player, CastRequest.forCard(cardIndex).xValue(xValue).targetIds(targetIds)
                .chosenCreatureType(chosenType).build());
    }

    /**
     * Casts a sorcery that pays a repeatable additional mana cost ("you may pay {1}{R} and/or
     * {1}{G} any number of times" — Primitive Justice). {@code repeatedAdditionalCosts} lists one
     * chosen payment per repetition; X is the resulting number of targets ({@code 1 + repetitions}).
     */
    public void castSorceryWithRepeatedCosts(Player player, int cardIndex, List<String> repeatedAdditionalCosts,
                                             List<UUID> targetIds) {
        ensurePriority(player);
        gameService.playCard(gameData, player, CastRequest.forCard(cardIndex).xValue(1 + repeatedAdditionalCosts.size())
                .targetIds(targetIds).repeatedAdditionalCosts(repeatedAdditionalCosts).build());
    }

    public void castSorceryWithSacrifice(Player player, int cardIndex, UUID sacrificePermanentId) {
        ensurePriority(player);
        gameService.playCard(gameData, player, CastRequest.forCard(cardIndex)
                .pay(ownCost(player, cardIndex, AdditionalSlot.PERMANENT,
                        listOf(sacrificePermanentId), null, null)).build());
    }

    /** Cast paying a battlefield-imposed sacrifice tax (e.g. Drought). */
    public void castCreatureWithImposedSacrifice(Player player, int cardIndex, List<UUID> imposedSacrificePermanentIds) {
        ensurePriority(player);
        gameService.playCard(gameData, player, CastRequest.forCard(cardIndex)
                .pay(CostPayment.permanents(CastCosts.IMPOSED_SACRIFICE, imposedSacrificePermanentIds)).build());
    }

    /**
     * Cast a targeted sorcery paying a multi-permanent additional cast cost (Phyrexian Tribute's
     * "sacrifice two creatures").
     */
    public void castSorceryWithSacrifices(Player player, int cardIndex, UUID targetId,
                                          List<UUID> sacrificePermanentIds) {
        ensurePriority(player);
        gameService.playCard(gameData, player, CastRequest.forCard(cardIndex).targetId(targetId)
                .pay(ownCost(player, cardIndex, AdditionalSlot.PERMANENTS,
                        sacrificePermanentIds, null, null)).waterbendPaid(false).build());
    }

    public void castInstantWithSacrifices(Player player, int cardIndex, UUID targetId,
                                          List<UUID> sacrificePermanentIds) {
        castSorceryWithSacrifices(player, cardIndex, targetId, sacrificePermanentIds);
    }

    /**
     * Cast a targeted sorcery paying a "tap any number of permanents you control" additional cast
     * cost (Burn at the Stake). The tapped ids ride on the same wire field as a multi-permanent
     * sacrifice cost.
     */
    public void castSorceryTappingPermanents(Player player, int cardIndex, UUID targetId,
                                             List<UUID> tapPermanentIds) {
        castSorceryWithSacrifices(player, cardIndex, targetId, tapPermanentIds);
    }

    /**
     * Cast a divided-damage sorcery paying a "return any number of permanents you control to hand"
     * additional cast cost (Infernal Harvest). Returned ids ride on
     * {@code additionalCostSacrificePermanentIds}; the count becomes X and must match the damage
     * assignment total.
     */
    public void castSorceryReturningPermanents(Player player, int cardIndex,
                                               Map<UUID, Integer> damageAssignments,
                                               List<UUID> returnPermanentIds) {
        ensurePriority(player);
        gameService.playCard(gameData, player, CastRequest.forCard(cardIndex)
                .damageAssignments(damageAssignments)
                .pay(ownCost(player, cardIndex, AdditionalSlot.PERMANENTS, returnPermanentIds, null, null))
                .waterbendPaid(false).build());
    }

    /**
     * Casts an X sorcery that pays a "discard X cards" additional cost (Abandon Hope).
     * {@code discardHandCardIndices} are pre-removal hand indices (the spell still in hand).
     */
    public void castSorceryWithDiscards(Player player, int cardIndex, int xValue, UUID targetId,
                                        List<Integer> discardHandCardIndices) {
        ensurePriority(player);
        gameService.playCard(gameData, player, CastRequest.forCard(cardIndex).xValue(xValue).targetId(targetId)
                .pay(ownCost(player, cardIndex, AdditionalSlot.HAND_CARDS,
                        null, discardHandCardIndices, null)).build());
    }

    /**
     * Casts an X sorcery that pays a "discard X cards" additional cost and targets an X-scaled
     * target group (Scorched Earth). {@code discardHandCardIndices} are pre-removal hand indices.
     */
    public void castSorceryWithDiscards(Player player, int cardIndex, int xValue, List<UUID> targetIds,
                                        List<Integer> discardHandCardIndices) {
        ensurePriority(player);
        gameService.playCard(gameData, player, CastRequest.forCard(cardIndex).xValue(xValue).targetIds(targetIds)
                .pay(ownCost(player, cardIndex, AdditionalSlot.HAND_CARDS,
                        null, discardHandCardIndices, null)).build());
    }

    /**
     * Casts an X instant with an X-scaled multi-target group that pays a "discard X cards"
     * additional cost (Firestorm). {@code discardHandCardIndices} are pre-removal hand indices.
     */
    public void castInstantForXWithDiscards(Player player, int cardIndex, int xValue, List<UUID> targetIds,
                                            List<Integer> discardHandCardIndices) {
        ensurePriority(player);
        gameService.playCard(gameData, player, CastRequest.forCard(cardIndex).xValue(xValue).targetIds(targetIds)
                .pay(ownCost(player, cardIndex, AdditionalSlot.HAND_CARDS,
                        null, discardHandCardIndices, null)).build());
    }

    public void castSorceryWithDiscard(Player player, int cardIndex, int discardHandCardIndex) {
        ensurePriority(player);
        gameService.playCard(gameData, player, CastRequest.forCard(cardIndex)
                .pay(ownCost(player, cardIndex, AdditionalSlot.HAND_CARD,
                        null, listOf(discardHandCardIndex), null)).build());
    }

    public void castSorceryWithSharedColorDiscard(Player player, int cardIndex, int discardHandCardIndex) {
        ensurePriority(player);
        playCardWithAlternativeCostDiscard(player, cardIndex, 0, null, false, null, null, discardHandCardIndex);
    }

    public void castSorceryWithSharedColorDiscardAndDiscard(Player player, int cardIndex,
                                                            int alternativeCostDiscardHandCardIndex,
                                                            int additionalDiscardHandCardIndex) {
        ensurePriority(player);
        playCardWithAlternativeCostDiscard(player, cardIndex, 0, null, false, additionalDiscardHandCardIndex, null,
                alternativeCostDiscardHandCardIndex);
    }

    /**
     * Casts the card at {@code cardIndex} (from the graveyard when {@code fromGraveyard}) for a discard alternative
     * cost, discarding the hand card at {@code alternativeCostDiscardHandCardIndex} for that cost's first part, and the
     * hand cards at {@code discardHandCardIndex} or {@code discardHandCardIndices} for its own costs. A cast from the
     * hand pays the alternative cost it names ({@link #castNaming}), else its only one; a cast from the graveyard
     * names a permanent's discard (Dream Halls) unless it names another. Doesn't give the player priority first.
     */
    public void playCardWithAlternativeCostDiscard(Player player, int cardIndex, Integer xValue, UUID targetId,
                                                   boolean fromGraveyard, Integer discardHandCardIndex,
                                                   List<Integer> discardHandCardIndices,
                                                   int alternativeCostDiscardHandCardIndex) {
        Card face = fromGraveyard ? graveyardCardAt(player, cardIndex) : handCard(player, cardIndex);
        CastRequest request = CastRequest.forCard(cardIndex).xValue(xValue).targetId(targetId)
                .forceAlternateCost(!fromGraveyard)
                .pay(ownCost(player, face, AdditionalSlot.HAND_CARD, null, listOf(discardHandCardIndex),
                        null))
                .pay(ownCost(player, face, AdditionalSlot.HAND_CARDS, null, discardHandCardIndices, null))
                .pay(CostPayment.handCard(CostKey.alternativeCost(0), alternativeCostDiscardHandCardIndex)).build();
        if (!fromGraveyard) {
            gameService.playCard(gameData, player, request);
        } else if (gameData.announcedAlternativeCostId == null) {
            castNaming(HandAlternativeCost.Source.GRANTED_DISCARD.id(),
                    () -> gameService.playFlashbackSpell(gameData, player, request));
        } else {
            gameService.playFlashbackSpell(gameData, player, request);
        }
    }

    /** Cast a targeted instant, discarding the hand card at {@code discardHandCardIndex} as an additional cost. */
    public void castInstantWithDiscard(Player player, int cardIndex, UUID targetId, Integer discardHandCardIndex) {
        castHandCard(player, cardIndex, targetId, null, 0, false, (castTargetId, castTargetIds) ->
                gameService.playCard(gameData, player, CastRequest.forCard(cardIndex).targetId(castTargetId)
                        .targetIds(castTargetIds)
                        .pay(ownCost(player, cardIndex, AdditionalSlot.HAND_CARD,
                                null, listOf(discardHandCardIndex), null)).build()));
    }

    /**
     * Casts a targeted instant with multiple hand cards paying its alternate discard cost, one per discard of that
     * cost in order.
     */
    public void castInstantWithAlternateDiscards(Player player, int cardIndex, UUID targetId,
                                                  int firstDiscardHandCardIndex,
                                                  List<Integer> additionalDiscardHandCardIndices) {
        List<Integer> discarded = new ArrayList<>(List.of(firstDiscardHandCardIndex));
        discarded.addAll(additionalDiscardHandCardIndices);
        castInstantPayingAlternativeHandCards(player, cardIndex, 0, targetId, null, discarded);
    }

    /**
     * Cast a targeted instant using an exile-from-hand alternate casting cost
     * ({@code exileHandCardIndex} is the pre-removal hand index of the card to exile).
     */
    public void castInstantWithAlternateExileFromHand(Player player, int cardIndex, UUID targetId,
                                                      int exileHandCardIndex) {
        castInstantPayingAlternativeHandCards(player, cardIndex, 0, targetId, null, List.of(exileHandCardIndex));
    }

    /** Cast a targeted instant using an exile-from-hand alternate cost with multiple cards. */
    public void castInstantWithAlternateExileFromHand(Player player, int cardIndex, UUID targetId,
                                                      List<Integer> exileHandCardIndices) {
        castInstantPayingAlternativeHandCards(player, cardIndex, 0, targetId, null, exileHandCardIndices);
    }

    /** Cast a multi-target instant using an exile-from-hand alternate casting cost. */
    public void castInstantWithAlternateExileFromHand(Player player, int cardIndex, List<UUID> targetIds,
                                                      int exileHandCardIndex) {
        castInstantPayingAlternativeHandCards(player, cardIndex, 0, null, targetIds, List.of(exileHandCardIndex));
    }

    /**
     * Cast a targeted {X} instant using an exile-from-hand alternate casting cost (Shining Shoal —
     * the exiled card's mana value must equal {@code xValue}).
     */
    public void castInstantWithAlternateExileFromHand(Player player, int cardIndex, int xValue, UUID targetId,
                                                      int exileHandCardIndex) {
        castInstantPayingAlternativeHandCards(player, cardIndex, xValue, targetId, null,
                List.of(exileHandCardIndex));
    }

    /**
     * Cast a divided-damage instant using an exile-from-hand alternate casting cost (Pyrokinesis).
     * {@code exileHandCardIndex} is the pre-removal hand index of the card to exile.
     */
    public void castInstantWithAlternateExileFromHand(Player player, int cardIndex,
                                                      Map<UUID, Integer> damageAssignments,
                                                      int exileHandCardIndex) {
        ensurePriority(player);
        CastRequest.Builder cast = CastRequest.forCard(cardIndex).damageAssignments(damageAssignments)
                .forceAlternateCost(true);
        payAlternativeCostHandCards(cast, player, cardIndex, List.of(exileHandCardIndex));
        gameService.playCard(gameData, player, cast.build());
    }

    /**
     * Casts the instant at {@code cardIndex} for its alternative cost with X {@code xValue}, at {@code targetId} or
     * {@code targetIds}, naming {@code handCardIndices} (pre-removal hand indices) for the parts of that cost that
     * discard or exile hand cards, in order.
     */
    private void castInstantPayingAlternativeHandCards(Player player, int cardIndex, int xValue, UUID targetId,
                                                       List<UUID> targetIds, List<Integer> handCardIndices) {
        castHandCard(player, cardIndex, targetId, targetIds, xValue, false, (castTargetId, castTargetIds) -> {
            CastRequest.Builder cast = CastRequest.forCard(cardIndex).xValue(xValue).targetId(castTargetId)
                    .targetIds(castTargetIds).forceAlternateCost(true);
            payAlternativeCostHandCards(cast, player, cardIndex, handCardIndices);
            gameService.playCard(gameData, player, cast.build());
        });
    }

    public void castSorceryWithSacrifice(Player player, int cardIndex, UUID targetId, UUID sacrificePermanentId) {
        ensurePriority(player);
        gameService.playCard(gameData, player, CastRequest.forCard(cardIndex).targetId(targetId)
                .pay(ownCost(player, cardIndex, AdditionalSlot.PERMANENT,
                        listOf(sacrificePermanentId), null, null)).build());
    }

    public void castInstant(Player player, int cardIndex) {
        ensurePriority(player);
        gameService.playCard(gameData, player, CastRequest.forCard(cardIndex).xValue(0).build());
    }

    public void castInstant(Player player, int cardIndex, UUID targetId) {
        castCreature(player, cardIndex, 0, targetId);
    }

    public void castCreatureWithGift(Player player, int cardIndex, UUID targetId, boolean giftPromised) {
        castPermanentFromHand(player, cardIndex, targetId, null, 0, false, (castTargetId, castTargetIds) ->
                castWithGift(player, cardIndex, castTargetId, castTargetIds, null, giftPromised));
    }

    public void castArtifactWithGift(Player player, int cardIndex, UUID targetId, boolean giftPromised) {
        castCreatureWithGift(player, cardIndex, targetId, giftPromised);
    }

    public void castInstantWithGift(Player player, int cardIndex, UUID targetId, boolean giftPromised) {
        ensurePriority(player);
        castWithGift(player, cardIndex, targetId, List.of(), null, giftPromised);
    }

    public void castInstantWithGift(Player player, int cardIndex, UUID targetId, List<UUID> targetIds,
                                    boolean giftPromised) {
        ensurePriority(player);
        castWithGift(player, cardIndex, targetId, targetIds, null, giftPromised);
    }

    public void castSorceryWithGift(Player player, int cardIndex, List<UUID> targetIds,
                                    boolean giftPromised) {
        ensurePriority(player);
        castWithGift(player, cardIndex, null, targetIds, null, giftPromised);
    }

    public void castSorceryWithGift(Player player, int cardIndex, UUID targetId, boolean giftPromised) {
        ensurePriority(player);
        castWithGift(player, cardIndex, targetId, List.of(), null, giftPromised);
    }

    /**
     * Casts the card at {@code cardIndex} from hand, promising its gift when {@code giftPromised} and discarding the
     * hand card at {@code discardHandCardIndex} for its additional cost ({@code null} discards none). Doesn't give the
     * player priority first.
     */
    public void castWithGift(Player player, int cardIndex, UUID targetId, List<UUID> targetIds,
                             Integer discardHandCardIndex, boolean giftPromised) {
        gameService.playCard(gameData, player, CastRequest.forCard(cardIndex).targetId(targetId)
                .targetIds(targetIds != null ? targetIds : List.of())
                .pay(ownCost(player, cardIndex, AdditionalSlot.HAND_CARD,
                        null, listOf(discardHandCardIndex), null))
                .giftPromised(giftPromised).build());
    }

    /**
     * Casts the card at {@code cardIndex} from hand announcing, for each of its life-or-mana costs (its own
     * "pay N life or pay {M}" and those a permanent adds, such as a Defiler's), its life side when
     * {@code announceLife} and its mana side otherwise (CR 601.2b).
     */
    public void castInstantWithLifeOrManaAdditionalCost(Player player, int cardIndex, UUID targetId,
                                                        boolean announceLife) {
        castAnnouncingLifeOrManaSides(player, cardIndex, targetId, announceLife ? Integer.MAX_VALUE : 0);
    }

    /**
     * Casts the card at {@code cardIndex} from hand announcing the life side of the first {@code lifeSides} of its
     * life-or-mana costs, in the order of their keys, and the mana side of the others (CR 601.2b).
     */
    public void castAnnouncingLifeOrManaSides(Player player, int cardIndex, UUID targetId, int lifeSides) {
        ensurePriority(player);
        CastRequest.Builder cast = CastRequest.forCard(cardIndex).targetId(targetId);
        Map<Integer, List<CastCosts.PayableCost>> sides = new java.util.TreeMap<>();
        additionalCostParts(player, handCard(player, cardIndex)).stream()
                .filter(part -> part.key().choosesAlternative())
                .forEach(part -> sides.computeIfAbsent(part.key().part(), position -> new ArrayList<>()).add(part));
        int announced = 0;
        for (List<CastCosts.PayableCost> cost : sides.values()) {
            if (cost.size() != 2 || cost.stream().noneMatch(part -> part.action() == CostAction.PAY_LIFE)
                    || cost.stream().noneMatch(part -> part.action() == CostAction.PAY_MANA)) {
                continue;
            }
            CostAction side = announced++ < lifeSides ? CostAction.PAY_LIFE : CostAction.PAY_MANA;
            cost.stream().filter(part -> part.action() == side).forEach(part -> cast.announce(part.key()));
        }
        gameService.playCard(gameData, player, cast.build());
    }

    public void castInstantWithBehold(Player player, int cardIndex, UUID targetId,
                                      List<UUID> beholdPermanentIds, List<Integer> beholdHandCardIndices) {
        ensurePriority(player);
        gameService.playCard(gameData, player, CastRequest.forCard(cardIndex).targetId(targetId)
                .pay(ownCost(player, cardIndex, AdditionalSlot.BEHOLD_SELECTION,
                        beholdPermanentIds, beholdHandCardIndices, null)).build());
    }

    public void castSorceryWithBehold(Player player, int cardIndex, UUID targetId, List<UUID> targetIds,
                                      List<UUID> beholdPermanentIds, List<Integer> beholdHandCardIndices) {
        ensurePriority(player);
        gameService.playCard(gameData, player, CastRequest.forCard(cardIndex).targetId(targetId)
                .targetIds(targetIds).pay(ownCost(player, cardIndex, AdditionalSlot.BEHOLD_SELECTION,
                        beholdPermanentIds, beholdHandCardIndices, null)).build());
    }

    public void castInstantWithChosenAdditionalCostObject(Player player, int cardIndex, UUID targetId,
                                                          UUID chosenObjectId) {
        ensurePriority(player);
        gameService.playCard(gameData, player, CastRequest.forCard(cardIndex).targetId(targetId)
                .chosenAdditionalCostObjectId(chosenObjectId).build());
    }

    public void castSorceryWithChosenAdditionalCostObject(Player player, int cardIndex, UUID targetId,
                                                          UUID chosenObjectId) {
        ensurePriority(player);
        gameService.playCard(gameData, player, CastRequest.forCard(cardIndex).targetId(targetId)
                .chosenAdditionalCostObjectId(chosenObjectId).build());
    }

    public void castInstantWithRepeatedCosts(Player player, int cardIndex, UUID targetId,
                                              List<String> repeatedAdditionalCosts) {
        ensurePriority(player);
        gameService.playCard(gameData, player, CastRequest.forCard(cardIndex).targetId(targetId)
                .repeatedAdditionalCosts(repeatedAdditionalCosts).build());
    }

    public void castInstant(Player player, int cardIndex, int xValue, UUID targetId) {
        castCreature(player, cardIndex, xValue, targetId);
    }

    public void castInstant(Player player, int cardIndex, List<UUID> targetIds) {
        castCreature(player, cardIndex, targetIds);
    }

    /** Cast an {@code {X}} instant with multiple permanent targets (e.g. Winter's Chill). */
    public void castInstantForX(Player player, int cardIndex, int xValue, List<UUID> targetIds) {
        castHandCard(player, cardIndex, null, targetIds, xValue, false,
                (castTargetId, castTargetIds) ->
                        gameService.playCard(gameData, player, CastRequest.forCard(cardIndex).xValue(xValue)
                                .targetIds(castTargetIds).build()));
    }

    /**
     * Cast a modal instant that also has an {@code {X}} cost: choose {@code modeIndex} and pay
     * {@code xValue} for X (e.g. Alabaster Potion).
     */
    public void castModalInstantForX(Player player, int cardIndex, int modeIndex, int xValue, UUID targetId) {
        ensurePriority(player);
        casts.playModalXCard(player, cardIndex, modeIndex, xValue, targetId);
    }

    /**
     * Cast a choose-two (or choose-N) modal sorcery that also has an {@code {X}} cost
     * (e.g. Profane Command). Modes are encoded as a bitmask; {@code xValue} is the paid X.
     */
    public void castModalSorceryWithModesForX(Player player, int cardIndex, int choicesRequired,
                                              int[] modeIndices, int xValue, List<UUID> targetIds) {
        castModalSorceryWithModesForX(player, cardIndex, choicesRequired, modeIndices, xValue, null, targetIds);
    }

    /**
     * Cast a choose-two modal {@code {X}} sorcery with an optional graveyard/spell {@code targetId}
     * and permanent/player {@code targetIds} (Profane Command reanimate + another mode).
     */
    public void castModalSorceryWithModesForX(Player player, int cardIndex, int choicesRequired,
                                              int[] modeIndices, int xValue, UUID targetId,
                                              List<UUID> targetIds) {
        ensurePriority(player);
        casts.playModalXCard(player, cardIndex,
                ChooseOneEffect.encodeModeSelection(choicesRequired, choicesRequired, modeIndices),
                xValue, targetId, targetIds);
    }

    public void castModalSorceryWithModesForXAndDamageAssignments(Player player, int cardIndex,
                                                                  int choicesRequired,
                                                                  int[] modeIndices, int xValue,
                                                                  Map<UUID, Integer> damageAssignments) {
        ensurePriority(player);
        casts.playModalXCard(player, cardIndex,
                ChooseOneEffect.encodeModeSelection(choicesRequired, choicesRequired, modeIndices),
                xValue, null, List.of(), damageAssignments);
    }

    /**
     * Cast a variable-count modal {@code {X}} sorcery ("choose one or more", e.g. Clan Defiance)
     * with per-mode targets in chosen-mode order.
     */
    public void castModalSorceryWithModesForX(Player player, int cardIndex, int choicesMin, int choicesMax,
                                              int[] modeIndices, int xValue, List<UUID> targetIds) {
        ensurePriority(player);
        casts.playModalXCard(player, cardIndex,
                ChooseOneEffect.encodeModeSelection(choicesMin, choicesMax, modeIndices),
                xValue, null, targetIds);
    }

    /** Cast a modal instant, choosing the mode at {@code modeIndex} and passing multiple targets. */
    public void castModalInstant(Player player, int cardIndex, int modeIndex, List<UUID> targetIds) {
        ensurePriority(player);
        gameService.playCard(gameData, player, CastRequest.forCard(cardIndex).xValue(modeIndex).targetIds(targetIds)
                .build());
    }

    /** Cast a modal sorcery, choosing the mode at {@code modeIndex} and passing multiple targets. */
    public void castModalSorcery(Player player, int cardIndex, int modeIndex, List<UUID> targetIds) {
        ensurePriority(player);
        gameService.playCard(gameData, player, CastRequest.forCard(cardIndex).xValue(modeIndex).targetIds(targetIds)
                .build());
    }

    /** Cast a modal sorcery that chooses multiple modes (e.g. Austere Command). */
    public void castSorceryWithModes(Player player, int cardIndex, int choicesRequired, int... modeIndices) {
        ensurePriority(player);
        gameService.playCard(gameData, player, CastRequest.forCard(cardIndex)
                .xValue(ChooseOneEffect.encodeModeSelection(choicesRequired, choicesRequired, modeIndices)).build());
    }

    /**
     * Cast a variable-count modal instant (e.g. "choose one or both" / escalate) with per-mode
     * permanent targets. {@code choicesRequired}..{@code choicesMax} bound how many modes may be picked.
     */
    public void castModalInstantWithModes(Player player, int cardIndex, int choicesRequired, int choicesMax,
                                          int[] modeIndices, List<UUID> targetIds) {
        ensurePriority(player);
        gameService.playCard(gameData, player, CastRequest.forCard(cardIndex)
                .xValue(ChooseOneEffect.encodeModeSelection(choicesRequired, choicesMax, modeIndices))
                .targetIds(targetIds).build());
    }

    public void castModalInstantWithModes(Player player, int cardIndex, int choicesRequired, int choicesMax,
                                          int[] modeIndices, UUID targetId, List<UUID> targetIds) {
        ensurePriority(player);
        gameService.playCard(gameData, player, CastRequest.forCard(cardIndex)
                .xValue(ChooseOneEffect.encodeModeSelection(choicesRequired, choicesMax, modeIndices))
                .targetId(targetId).targetIds(targetIds).build());
    }

    /**
     * Cast a modal instant that chooses multiple modes, supplying an optional spell target
     * ({@code targetId}) and/or permanent targets ({@code targetIds}) (e.g. Cryptic Command).
     */
    public void castModalInstantWithModes(Player player, int cardIndex, int choicesRequired,
                                          int[] modeIndices, UUID targetId, List<UUID> targetIds) {
        ensurePriority(player);
        gameService.playCard(gameData, player, CastRequest.forCard(cardIndex)
                .xValue(ChooseOneEffect.encodeModeSelection(choicesRequired, choicesRequired, modeIndices)).targetId(targetId)
                .targetIds(targetIds).build());
    }

    /**
     * Cast a modal sorcery that chooses multiple modes, supplying per-mode permanent/player
     * targets ({@code targetIds}, in chosen-mode order) (e.g. Incendiary Command).
     */
    public void castModalSorceryWithModes(Player player, int cardIndex, int choicesRequired,
                                          int[] modeIndices, List<UUID> targetIds) {
        castModalSorceryWithModes(player, cardIndex, choicesRequired, choicesRequired, modeIndices, targetIds, null);
    }

    /** Casts a modal sorcery while paying a conditional multi-permanent sacrifice cost. */
    public void castModalSorceryWithModesAndSacrifices(Player player, int cardIndex,
                                                       int choicesRequired, int choicesMax,
                                                       int[] modeIndices, List<UUID> sacrificePermanentIds) {
        ensurePriority(player);
        gameService.playCard(gameData, player, CastRequest.forCard(cardIndex)
                .xValue(ChooseOneEffect.encodeModeSelection(choicesRequired, choicesMax, modeIndices))
                .pay(ownCost(player, cardIndex, AdditionalSlot.PERMANENTS,
                        sacrificePermanentIds, null, null)).waterbendPaid(false).build());
    }

    /** Casts a modal sorcery while paying a single creature sacrifice cost and supplying targets. */
    public void castModalSorceryWithModesAndSacrifice(Player player, int cardIndex,
                                                      int choicesRequired, int choicesMax,
                                                      int[] modeIndices, List<UUID> targetIds,
                                                      UUID sacrificePermanentId) {
        ensurePriority(player);
        gameService.playCard(gameData, player, CastRequest.forCard(cardIndex)
                .xValue(ChooseOneEffect.encodeModeSelection(choicesRequired, choicesMax, modeIndices))
                .targetIds(targetIds).pay(ownCost(player, cardIndex, AdditionalSlot.PERMANENT,
                        listOf(sacrificePermanentId), null, null)).build());
    }

    /** Casts a modal sorcery while paying a conditional multi-permanent tap cost. */
    public void castModalSorceryWithModesAndTaps(Player player, int cardIndex,
                                                 int choicesRequired, int choicesMax,
                                                 int[] modeIndices, List<UUID> targetIds,
                                                 List<UUID> tapPermanentIds) {
        ensurePriority(player);
        gameService.playCard(gameData, player, CastRequest.forCard(cardIndex)
                .xValue(ChooseOneEffect.encodeModeSelection(choicesRequired, choicesMax, modeIndices))
                .targetIds(targetIds)
                .pay(ownCost(player, cardIndex, AdditionalSlot.PERMANENTS,
                        tapPermanentIds, null, null)).waterbendPaid(false)
                .build());
    }

    /**
     * Cast a variable-count modal sorcery (e.g. "choose one or more") with optional escalate
     * discard indices (pre-removal hand indices of cards to discard).
     */
    public void castModalSorceryWithModes(Player player, int cardIndex, int choicesRequired, int choicesMax,
                                          int[] modeIndices, List<UUID> targetIds,
                                          List<Integer> discardHandCardIndices) {
        ensurePriority(player);
        gameService.playCard(gameData, player, CastRequest.forCard(cardIndex)
                .xValue(ChooseOneEffect.encodeModeSelection(choicesRequired, choicesMax, modeIndices))
                .targetIds(targetIds).pay(ownCost(player, cardIndex, AdditionalSlot.HAND_CARDS,
                        null, discardHandCardIndices, null)).build());
    }

    public void castInstant(Player player, int cardIndex, UUID spellTargetId, UUID permanentTargetId) {
        ensurePriority(player);
        gameService.playCard(gameData, player, CastRequest.forCard(cardIndex).targetId(spellTargetId)
                .targetIds(List.of(permanentTargetId)).build());
    }

    public void castInstant(Player player, int cardIndex, Map<UUID, Integer> damageAssignments) {
        ensurePriority(player);
        gameService.playCard(gameData, player, CastRequest.forCard(cardIndex).xValue(0).damageAssignments(damageAssignments).build());
    }

    public void castSorcery(Player player, int cardIndex, Map<UUID, Integer> damageAssignments) {
        ensurePriority(player);
        gameService.playCard(gameData, player, CastRequest.forCard(cardIndex).xValue(0).damageAssignments(damageAssignments).build());
    }

    /**
     * Cast a divided-damage sorcery that also has a separate single target (Fiery Justice's
     * "Target opponent gains 5 life" alongside its 5 divided damage).
     */
    public void castSorcery(Player player, int cardIndex, UUID targetId, Map<UUID, Integer> damageAssignments) {
        castHandCard(player, cardIndex, targetId, null, 0, false,
                (castTargetId, castTargetIds) ->
                        gameService.playCard(gameData, player, CastRequest.forCard(cardIndex).xValue(0)
                                .targetId(castTargetId).damageAssignments(damageAssignments).build()));
    }

    public void castSorcery(Player player, int cardIndex, UUID targetId, List<UUID> targetIds,
                             Map<UUID, Integer> damageAssignments) {
        castHandCard(player, cardIndex, targetId, targetIds, 0, false,
                (castTargetId, castTargetIds) ->
                        gameService.playCard(gameData, player, CastRequest.forCard(cardIndex)
                                .targetId(castTargetId).targetIds(castTargetIds).damageAssignments(damageAssignments)
                                .build()));
    }

    /** Cast an X instant whose damage is divided as you choose (Fire Covenant). */
    public void castInstantForX(Player player, int cardIndex, int xValue, Map<UUID, Integer> damageAssignments) {
        ensurePriority(player);
        gameService.playCard(gameData, player, CastRequest.forCard(cardIndex).xValue(xValue).damageAssignments(damageAssignments).build());
    }

    /** Cast an X sorcery whose damage is divided as you choose (Meteor Shower). */
    public void castSorceryForX(Player player, int cardIndex, int xValue, Map<UUID, Integer> damageAssignments) {
        ensurePriority(player);
        gameService.playCard(gameData, player, CastRequest.forCard(cardIndex).xValue(xValue).damageAssignments(damageAssignments).build());
    }

    public void castInstantWithSacrifice(Player player, int cardIndex, UUID targetId, UUID sacrificePermanentId) {
        ensurePriority(player);
        gameService.playCard(gameData, player, CastRequest.forCard(cardIndex).targetId(targetId)
                .pay(ownCost(player, cardIndex, AdditionalSlot.PERMANENT,
                        listOf(sacrificePermanentId), null, null)).build());
    }

    public void castInstantWithGraveyardExile(Player player, int cardIndex, UUID targetId, int exileGraveyardCardIndex) {
        castInstantWithMultipleGraveyardExile(player, cardIndex, targetId, List.of(exileGraveyardCardIndex));
    }

    public void castInstantWithMultipleGraveyardExile(Player player, int cardIndex, UUID targetId, List<Integer> exileGraveyardCardIndices) {
        ensurePriority(player);
        gameService.playCard(gameData, player, CastRequest.forCard(cardIndex).targetId(targetId)
                .pay(ownCost(player, cardIndex, AdditionalSlot.GRAVEYARD_CARDS,
                        null, null, exileGraveyardCardIndices)).build());
    }

    public void castInstantWithConvoke(Player player, int cardIndex, List<UUID> targetIds, List<UUID> convokeCreatureIds) {
        Card card = handCard(player, cardIndex);
        // A client sends the one target of a single-target instant or sorcery as targetId, not in targetIds.
        boolean singleSpellTarget = card != null && targetIds != null && targetIds.size() == 1
                && card.getMaxTargets() <= 1
                && (card.getType() == CardType.INSTANT || card.getType() == CardType.SORCERY);
        UUID singleTargetId = singleSpellTarget ? targetIds.getFirst() : null;
        castHandCard(player, cardIndex, singleTargetId, singleSpellTarget ? List.of() : targetIds, 0, false,
                (castTargetId, castTargetIds) ->
                        gameService.playCard(gameData, player, CastRequest.forCard(cardIndex)
                                .targetId(castTargetId).targetIds(castTargetIds).convokeCreatureIds(convokeCreatureIds)
                                .build()));
    }

    public void castWithConspire(Player player, int cardIndex, UUID targetId, List<UUID> conspireCreatureIds) {
        ensurePriority(player);
        casts.playCardWithConspire(player, cardIndex, 0, targetId, null, List.of(), conspireCreatureIds);
    }

    public void castWithCasualty(Player player, int cardIndex, UUID targetId, List<UUID> casualtyCreatureIds) {
        castWithCasualty(player, cardIndex, targetId, List.of(), casualtyCreatureIds);
    }

    /**
     * Casts with casualty a spell choosing {@code targetIds} as its several targets, sacrificing the creature at each
     * position of {@code casualtyCreatureIds} for the casualty instance granted to it at that position (its
     * {@code CASUALTY} part).
     */
    public void castWithCasualty(Player player, int cardIndex, UUID targetId, List<UUID> targetIds,
                                 List<UUID> casualtyCreatureIds) {
        ensurePriority(player);
        CastRequest.Builder request = CastRequest.forCard(cardIndex).targetId(targetId).targetIds(targetIds);
        for (int i = 0; i < casualtyCreatureIds.size(); i++) {
            request.pay(CostPayment.permanent(CostKey.of(CostKey.Group.CASUALTY, i), casualtyCreatureIds.get(i)));
        }
        gameService.playCard(gameData, player, request.build());
    }

    public void castWithSplice(Player player, int cardIndex, UUID targetId, List<Integer> spliceHandCardIndices) {
        castWithSplice(player, cardIndex, targetId, spliceHandCardIndices, List.of());
    }

    /**
     * Casts with splice where selected spliced cards have non-mana costs. The permanent ids are
     * consumed in the order required by those costs.
     */
    public void castWithSplice(Player player, int cardIndex, UUID targetId, List<Integer> spliceHandCardIndices,
                               List<UUID> spliceCostPermanentIds) {
        ensurePriority(player);
        casts.playCardWithSplice(player, cardIndex, 0, targetId, null, List.of(), spliceHandCardIndices,
                spliceCostPermanentIds);
    }

    /**
     * Casts with splice where the spliced card's cost exiles the cards at {@code graveyardCardIndices} from the
     * caster's graveyard.
     */
    public void castWithSpliceExiling(Player player, int cardIndex, UUID targetId, int spliceHandCardIndex,
                                      List<Integer> graveyardCardIndices) {
        ensurePriority(player);
        casts.playCardWithSpliceExiling(player, cardIndex, targetId, spliceHandCardIndex, graveyardCardIndices);
    }

    /**
     * Casts with splice when the host spell and the spliced cards each have targets of their own;
     * {@code targetIds} lists the host's targets first, then each spliced card's, in splice order.
     */
    public void castWithSpliceTargets(Player player, int cardIndex, List<UUID> targetIds,
                                      List<Integer> spliceHandCardIndices) {
        ensurePriority(player);
        casts.playCardWithSplice(player, cardIndex, 0, null, null, targetIds, spliceHandCardIndices, List.of());
    }

    public void castFromLibraryTop(Player player) {
        ensurePriority(player);
        gameService.playCardFromLibraryTop(gameData, player, CastRequest.builder().build());
    }

    /** Plots the top card of the player's library, a special action (CR 116.2k). */
    public void plotFromLibraryTop(Player player) {
        ensurePriority(player);
        gameService.plotFromLibraryTop(gameData, player);
    }

    /** Plays the top card of {@code libraryOwner}'s library, as a client naming that library does. */
    public void castFromLibraryTopOf(Player player, Player libraryOwner) {
        ensurePriority(player);
        gameService.playCardFromLibraryTop(gameData, player, CastRequest.builder().libraryOwnerId(libraryOwner.getId())
                .build());
    }

    public void castFromLibraryTop(Player player, UUID targetId) {
        List<Card> library = gameData.playerDecks.get(player.getId());
        Card top = library == null || library.isEmpty() ? null : library.getFirst();
        castWithDeclaredEtbTargets(player, top, false, targetId, null, 0, false, (castTargetId, castTargetIds) ->
                gameService.playCardFromLibraryTop(gameData, player, CastRequest.builder().targetId(castTargetId).build()));
    }

    /**
     * Casts the top card of the player's library, removing counters from {@code counterCostPermanentIds} for the
     * counter-removal cost of the permission it is cast through; naming none when no permission has one.
     */
    public void castFromLibraryTop(Player player, List<UUID> counterCostPermanentIds) {
        ensurePriority(player);
        CastRequest.Builder cast = CastRequest.builder();
        payPermissionPermanents(cast, libraryTopPermissionParts(player), GameTestHarness::removesCounters,
                counterCostPermanentIds);
        gameService.playCardFromLibraryTop(gameData, player, cast.build());
    }

    /** Casts the adventurer card on top of the player's library as its Adventure. */
    public void castAdventureFromLibraryTop(Player player, UUID targetId) {
        ensurePriority(player);
        gameService.playCardFromLibraryTop(gameData, player, CastRequest.builder().targetId(targetId).adventure(true)
                .build());
    }

    public void castAdventureFromLibraryTop(Player player) {
        castAdventureFromLibraryTop(player, null);
    }

    public void castAndResolveAdventureFromLibraryTop(Player player, UUID targetId) {
        castAdventureFromLibraryTop(player, targetId);
        passBothPriorities();
    }

    public void castAndResolveAdventureFromLibraryTop(Player player) {
        castAndResolveAdventureFromLibraryTop(player, null);
    }

    /**
     * Casts the top card of the player's library, sacrificing {@code sacrificePermanentId} for the additional cost of
     * the permission that lets it be cast (Into the Pit), or, when it has none, for the spell's own sacrifice.
     */
    public void castFromLibraryTopWithAdditionalCost(Player player, UUID sacrificePermanentId) {
        ensurePriority(player);
        CastRequest.Builder cast = CastRequest.builder();
        if (!payPermissionPermanents(cast, libraryTopPermissionParts(player), GameTestHarness::takesPermanentsAway,
                listOf(sacrificePermanentId))) {
            List<Card> library = gameData.playerDecks.getOrDefault(player.getId(), List.of());
            Card top = library.isEmpty() ? null : library.getFirst();
            boolean single = additionalKey(additionalCostParts(player, top),
                    AdditionalSlot.PERMANENT) != null;
            cast.pay(ownCost(player, top, single ? AdditionalSlot.PERMANENT
                    : AdditionalSlot.PERMANENTS, List.of(sacrificePermanentId), null, null));
        }
        gameService.playCardFromLibraryTop(gameData, player, cast.build());
    }

    public void castAndResolveFromLibraryTop(Player player) {
        castFromLibraryTop(player);
        passBothPriorities();
    }

    public void castAndResolveFromLibraryTop(Player player, UUID targetId) {
        castFromLibraryTop(player, targetId);
        passBothPriorities();
    }

    public void castAndResolveFromLibraryTop(Player player, List<UUID> counterCostPermanentIds) {
        castFromLibraryTop(player, counterCostPermanentIds);
        passBothPriorities();
    }

    public void castAndResolveFromLibraryTopWithAdditionalCost(Player player, UUID sacrificePermanentId) {
        castFromLibraryTopWithAdditionalCost(player, sacrificePermanentId);
        passBothPriorities();
    }

    public void castFlashback(Player player, int graveyardCardIndex, UUID targetId) {
        ensurePriority(player);
        gameService.playFlashbackSpell(gameData, player, CastRequest.forCard(graveyardCardIndex).targetId(targetId).build());
    }

    public void castFlashback(Player player, int graveyardCardIndex, UUID targetId, List<UUID> targetIds) {
        ensurePriority(player);
        gameService.playFlashbackSpell(gameData, player, CastRequest.forCard(graveyardCardIndex).targetId(targetId)
                .targetIds(targetIds).build());
    }

    public void castFlashback(Player player, int graveyardCardIndex) {
        ensurePriority(player);
        gameService.playFlashbackSpell(gameData, player, CastRequest.forCard(graveyardCardIndex).targetId((UUID) null).build());
    }

    public void castFlashback(Player player, int graveyardCardIndex, int xValue, UUID targetId) {
        ensurePriority(player);
        gameService.playFlashbackSpell(gameData, player, CastRequest.forCard(graveyardCardIndex).xValue(xValue).targetId(targetId).build());
    }

    /**
     * Casts the graveyard card at {@code graveyardCardIndex} with flashback for X {@code xValue}, removing counters
     * from {@code counterCostPermanentIds} for its counter-removal cost.
     */
    public void castFlashbackWithCounterCost(Player player, int graveyardCardIndex, int xValue,
                                             UUID targetId, List<UUID> counterCostPermanentIds) {
        ensurePriority(player);
        CastRequest.Builder cast = CastRequest.forCard(graveyardCardIndex).xValue(xValue).targetId(targetId)
                .damageAssignments(Map.of());
        if (!payPermissionPermanents(cast, graveyardPermissionParts(player, graveyardCardIndex),
                GameTestHarness::removesCounters, counterCostPermanentIds)) {
            cast.pay(ownCost(player, graveyardCardAt(player, graveyardCardIndex), AdditionalSlot.PERMANENTS,
                    counterCostPermanentIds, null, null));
        }
        gameService.playFlashbackSpell(gameData, player, cast.build());
    }

    public void castFlashback(Player player, int graveyardCardIndex, Map<UUID, Integer> damageAssignments) {
        ensurePriority(player);
        gameService.playFlashbackSpell(gameData, player, CastRequest.forCard(graveyardCardIndex)
                .damageAssignments(damageAssignments).build());
    }

    /**
     * Casts the graveyard card at {@code graveyardCardIndex} with flashback for X {@code xValue}, discarding
     * {@code discardHandCardIndices} for its flashback cost's discards, or, when it discards nothing, for the spell's
     * own costs.
     */
    public void castFlashbackForXWithDiscards(Player player, int graveyardCardIndex, int xValue,
                                               Map<UUID, Integer> damageAssignments,
                                               List<Integer> discardHandCardIndices) {
        ensurePriority(player);
        CastRequest.Builder cast = CastRequest.forCard(graveyardCardIndex).xValue(xValue)
                .damageAssignments(damageAssignments);
        if (!payPermissionHandCards(cast, graveyardPermissionParts(player, graveyardCardIndex),
                discardHandCardIndices)) {
            cast.pay(ownCost(player, graveyardCardAt(player, graveyardCardIndex), AdditionalSlot.HAND_CARDS,
                    null, discardHandCardIndices, null));
        }
        gameService.playFlashbackSpell(gameData, player, cast.build());
    }

    /**
     * Casts the graveyard card at {@code graveyardCardIndex} with flashback, discarding {@code discardHandCardIndex}
     * for its flashback cost's discard, or, when it discards nothing, for the spell's own costs.
     */
    public void castFlashbackWithDiscard(Player player, int graveyardCardIndex, int discardHandCardIndex) {
        castFlashbackForXWithDiscards(player, graveyardCardIndex, 0, Map.of(), List.of(discardHandCardIndex));
    }

    public void castFlashback(Player player, int graveyardCardIndex, List<UUID> targetIds) {
        ensurePriority(player);
        gameService.playFlashbackSpell(gameData, player, CastRequest.forCard(graveyardCardIndex).targetIds(targetIds)
                .build());
    }

    /**
     * Casts the graveyard card at {@code graveyardCardIndex} at {@code targetIds}, tapping {@code tapPermanentIds} for
     * its permission's tap cost (a flashback's, harmonize's creature).
     */
    public void castFlashback(Player player, int graveyardCardIndex, List<UUID> targetIds, List<UUID> tapPermanentIds) {
        ensurePriority(player);
        gameService.playFlashbackSpell(gameData, player, CastRequest.forCard(graveyardCardIndex).targetIds(targetIds)
                .pay(CostPayment.permanents(permissionTapKey(player, graveyardCardIndex), tapPermanentIds)).build());
    }

    /** Casts the graveyard card at {@code graveyardCardIndex}, tapping {@code tapPermanentIds} for its permission. */
    public void castFlashbackWithTapCost(Player player, int graveyardCardIndex, List<UUID> tapPermanentIds) {
        castFlashbackWithTapCost(player, graveyardCardIndex, null, tapPermanentIds);
    }

    /**
     * Casts the graveyard card at {@code graveyardCardIndex} at {@code targetId}, tapping {@code tapPermanentIds} for
     * its permission's tap cost (a flashback's, harmonize's creature).
     */
    public void castFlashbackWithTapCost(Player player, int graveyardCardIndex, UUID targetId,
                                         List<UUID> tapPermanentIds) {
        ensurePriority(player);
        gameService.playFlashbackSpell(gameData, player, CastRequest.forCard(graveyardCardIndex).targetId(targetId)
                .pay(CostPayment.permanents(permissionTapKey(player, graveyardCardIndex), tapPermanentIds)).build());
    }

    public void castFlashbackWithAdditionalCostTappingPermanents(Player player, int graveyardCardIndex,
                                                                  UUID targetId, List<UUID> tapPermanentIds) {
        ensurePriority(player);
        gameService.playFlashbackSpell(gameData, player, CastRequest.forCard(graveyardCardIndex).targetId(targetId)
                .damageAssignments((Map<UUID, Integer>) null)
                .pay(ownCost(player, graveyardCardAt(player, graveyardCardIndex), AdditionalSlot.PERMANENTS,
                        tapPermanentIds, null, null))
                .build());
    }

    /**
     * Casts the graveyard card at {@code graveyardCardIndex} at {@code targetId}, sacrificing
     * {@code sacrificePermanentId} for its flashback cost's sacrifice, or, when it sacrifices nothing, for the spell's
     * own single sacrifice.
     */
    public void castFlashbackWithSacrifice(Player player, int graveyardCardIndex, UUID targetId,
                                           UUID sacrificePermanentId) {
        ensurePriority(player);
        CastRequest.Builder cast = CastRequest.forCard(graveyardCardIndex).targetId(targetId);
        if (!payPermissionPermanents(cast, graveyardPermissionParts(player, graveyardCardIndex),
                GameTestHarness::takesPermanentsAway, listOf(sacrificePermanentId))) {
            cast.pay(ownCost(player, graveyardCardAt(player, graveyardCardIndex), AdditionalSlot.PERMANENT,
                    listOf(sacrificePermanentId), null, null));
        }
        gameService.playFlashbackSpell(gameData, player, cast.build());
    }

    /**
     * Casts the graveyard card at {@code graveyardCardIndex} at {@code targetId}, sacrificing
     * {@code sacrificePermanentIds} for its flashback cost's sacrifices, or, when it sacrifices nothing, for the
     * spell's own costs.
     */
    public void castFlashbackWithSacrifices(Player player, int graveyardCardIndex, UUID targetId,
                                            List<UUID> sacrificePermanentIds) {
        ensurePriority(player);
        CastRequest.Builder cast = CastRequest.forCard(graveyardCardIndex).targetId(targetId)
                .damageAssignments(Map.of());
        if (!payPermissionPermanents(cast, graveyardPermissionParts(player, graveyardCardIndex),
                GameTestHarness::takesPermanentsAway, sacrificePermanentIds)) {
            cast.pay(ownCost(player, graveyardCardAt(player, graveyardCardIndex), AdditionalSlot.PERMANENTS,
                    sacrificePermanentIds, null, null));
        }
        gameService.playFlashbackSpell(gameData, player, cast.build());
    }

    /**
     * The costs of the permission {@code player}'s cast of the card at {@code graveyardCardIndex} of their graveyard
     * uses, each under its {@code PERMISSION} key, as the cast finds them: the permission the cast announces
     * ({@link #castFromGraveyardThrough}), else the only one that applies; none when several apply or none does.
     */
    public List<CastCosts.PayableCost> graveyardPermissionParts(Player player, int graveyardCardIndex) {
        CastSource.Graveyard source = graveyardCastSource(player, graveyardCardIndex);
        return source == null ? List.of() : castCosts.permissionCosts(gameData, player.getId(),
                gameData.playerGraveyards.get(player.getId()).get(graveyardCardIndex), source);
    }

    /** The costs of the permission that lets {@code player} cast the top card of their library, under their keys. */
    public List<CastCosts.PayableCost> libraryTopPermissionParts(Player player) {
        List<Card> library = gameData.playerDecks.getOrDefault(player.getId(), List.of());
        return library.isEmpty() ? List.of() : castCosts.permissionCosts(gameData, player.getId(),
                library.getFirst(), new CastSource.LibraryTop(player.getId()));
    }

    private CastSource.Graveyard graveyardCastSource(Player player, int graveyardCardIndex) {
        return graveyardCastRules.graveyardCastSource(gameData, player.getId(), graveyardCardIndex,
                CastRequest.forCard(graveyardCardIndex).build());
    }

    /**
     * Whether the graveyard exiles of {@code player}'s cast of the card at {@code graveyardCardIndex} are a
     * flashback's or the card's own graveyard cast's, which this harness's callers count with the card still in the
     * graveyard.
     */
    private boolean countsWithCard(Player player, int graveyardCardIndex) {
        CastSource.Graveyard source = graveyardCastSource(player, graveyardCardIndex);
        return source != null && (GraveyardCastPermission.Kind.FLASHBACK.id().equals(source.permissionId())
                || GraveyardCastPermission.Kind.GRAVEYARD_CAST.id().equals(source.permissionId()));
    }

    /**
     * {@code indices}, counting a graveyard with the card at {@code castCardIndex} in it, counted without it, as a
     * cast from that graveyard names them (CR 601.2a); naming the card itself is refused.
     */
    private static List<Integer> withoutCastCard(int castCardIndex, List<Integer> indices) {
        if (indices.contains(castCardIndex)) {
            throw new IllegalStateException("A spell cannot exile itself to pay its own cost");
        }
        return indices.stream().map(index -> index > castCardIndex ? index - 1 : index).toList();
    }

    /**
     * {@code objects} spread in order over the parts among {@code parts} that {@code matches} accepts: one to each
     * part whose {@code slot} takes one, the rest to a part that takes any number (leaving one for each later part).
     * Objects no part takes go to the last part, whose cost then refuses them.
     */
    private static <T> Map<CostKey, List<T>> spread(List<CastCosts.PayableCost> parts,
                                                    java.util.function.Predicate<CastCosts.PayableCost> matches,
                                                    java.util.function.Function<CastCosts.PayableCost, Takes> slot,
                                                    List<T> objects) {
        List<CastCosts.PayableCost> matching = parts.stream().filter(matches).toList();
        Map<CostKey, List<T>> spread = new java.util.LinkedHashMap<>();
        int next = 0;
        for (int i = 0; i < matching.size() && next < objects.size(); i++) {
            int left = objects.size() - next;
            int take = slot.apply(matching.get(i)) == Takes.ONE ? 1 : Math.max(1, left - (matching.size() - i - 1));
            spread.put(matching.get(i).key(), List.copyOf(objects.subList(next, next + Math.min(take, left))));
            next += Math.min(take, left);
        }
        if (next < objects.size() && !matching.isEmpty()) {
            List<T> last = new ArrayList<>(spread.getOrDefault(matching.getLast().key(), List.of()));
            last.addAll(objects.subList(next, objects.size()));
            spread.put(matching.getLast().key(), List.copyOf(last));
        }
        return spread;
    }

    /**
     * Names {@code permanentIds} on {@code cast} for the parts among {@code parts} that {@code matches} accepts;
     * {@code false}, naming nothing, when none does.
     */
    private static boolean payPermissionPermanents(CastRequest.Builder cast, List<CastCosts.PayableCost> parts,
                                                   java.util.function.Predicate<CastCosts.PayableCost> matches,
                                                   List<UUID> permanentIds) {
        if (parts.stream().noneMatch(matches)) {
            return false;
        }
        spread(parts, matches, CastCosts.PayableCost::permanents, permanentIds)
                .forEach((key, ids) -> cast.pay(CostPayment.permanents(key, ids)));
        return true;
    }

    /**
     * Names {@code handCardIndices} on {@code cast} for the parts among {@code parts} that take hand cards;
     * {@code false}, naming nothing, when none does.
     */
    private static boolean payPermissionHandCards(CastRequest.Builder cast, List<CastCosts.PayableCost> parts,
                                                  List<Integer> handCardIndices) {
        java.util.function.Predicate<CastCosts.PayableCost> discards = part -> part.handCards() != Takes.NONE;
        if (parts.stream().noneMatch(discards)) {
            return false;
        }
        spread(parts, discards, CastCosts.PayableCost::handCards, handCardIndices)
                .forEach((key, indices) -> cast.pay(CostPayment.handCards(key, indices)));
        return true;
    }

    /**
     * The key of the jump-start or retrace discard, or the flashback discard, of {@code player}'s cast of the card at
     * {@code graveyardCardIndex}; the first permission part when it has none, which the cast refuses.
     */
    private CostKey permissionDiscardKey(Player player, int graveyardCardIndex) {
        return graveyardPermissionParts(player, graveyardCardIndex).stream()
                .filter(part -> part.handCards() != Takes.NONE).map(CastCosts.PayableCost::key).findFirst()
                .orElse(CostKey.permission(0));
    }

    /**
     * The key of the tap cost (a flashback's tap, harmonize's creature) of {@code player}'s cast of the card at
     * {@code graveyardCardIndex}; the first permission part when it has none, which the cast refuses.
     */
    private CostKey permissionTapKey(Player player, int graveyardCardIndex) {
        return graveyardPermissionParts(player, graveyardCardIndex).stream()
                .filter(part -> part.action() == CostAction.TAP)
                .map(CastCosts.PayableCost::key).findFirst().orElse(CostKey.permission(0));
    }

    private static <T> List<T> listOf(T object) {
        return object == null ? List.of() : List.of(object);
    }

    /**
     * The costs of {@code face}'s own additional costs a cast by {@code player} names objects for, each under its
     * {@link CostKey.Group#ADDITIONAL} key, as the cast finds them.
     */
    public List<CastCosts.PayableCost> additionalCostParts(Player player, Card face) {
        return face == null ? List.of() : castCosts.additionalCosts(gameData, player.getId(), face);
    }

    /**
     * The payment naming {@code permanentIds}, {@code handCardIndices} and {@code graveyardCardIndices} for the part
     * of {@code face}'s own additional costs that reads {@code slot}, or else the slot of the same kind of object
     * taking the other number of them ({@link #ownCostKey(List, AdditionalSlot)}); {@code null} when it
     * names nothing. A {@code null} list names nothing. With no such part the objects are named under
     * {@code ADDITIONAL 0}, as a request naming a cost the spell may not have, for the cast to refuse.
     */
    private CostPayment ownCost(Player player, Card face, AdditionalSlot slot, List<UUID> permanentIds,
                                List<Integer> handCardIndices, List<Integer> graveyardCardIndices) {
        CostPayment payment = CostPayment.of(ownCostKey(additionalCostParts(player, face), slot), permanentIds,
                handCardIndices, graveyardCardIndices);
        return payment.isEmpty() ? null : payment;
    }

    /** What a test means by an object it names for a spell's own additional costs, which one part of them takes. */
    private enum AdditionalSlot {
        PERMANENT, PERMANENTS, HAND_CARD, HAND_CARDS, GRAVEYARD_CARDS, BEHOLD, BEHOLD_SELECTION;

        /** Whether {@code part} takes such an object. */
        boolean takenBy(CastCosts.PayableCost part) {
            boolean behold = part.action() == CostAction.BEHOLD;
            Takes beheld = part.permanents() != Takes.NONE ? part.permanents() : part.handCards();
            return switch (this) {
                case PERMANENT -> !behold && part.permanents() == Takes.ONE;
                case PERMANENTS -> !behold && part.permanents() == Takes.ANY;
                case HAND_CARD -> !behold && part.handCards() == Takes.ONE;
                case HAND_CARDS -> !behold && part.handCards() == Takes.ANY;
                case GRAVEYARD_CARDS -> part.graveyardCards() != Takes.NONE;
                case BEHOLD -> behold && beheld == Takes.ONE;
                case BEHOLD_SELECTION -> behold && beheld == Takes.ANY;
            };
        }
    }

    /** The key of the first part among {@code parts} that takes what {@code slot} says; {@code null} when none does. */
    private static CostKey additionalKey(List<CastCosts.PayableCost> parts, AdditionalSlot slot) {
        return parts.stream().filter(part -> part.key().group() == CostKey.Group.ADDITIONAL && slot.takenBy(part))
                .map(CastCosts.PayableCost::key).findFirst().orElse(null);
    }

    /**
     * The key of the part of {@code parts} that reads {@code slot} ({@link #additionalKey}), else of the one
     * that reads the slot of the same kind of object taking the other number of them (one permanent or several, one
     * hand card or several, one beheld object or several), else {@code ADDITIONAL 0}.
     */
    private static CostKey ownCostKey(List<CastCosts.PayableCost> parts, AdditionalSlot slot) {
        CostKey key = additionalKey(parts, slot);
        if (key == null) {
            key = additionalKey(parts, switch (slot) {
                case PERMANENT -> AdditionalSlot.PERMANENTS;
                case PERMANENTS -> AdditionalSlot.PERMANENT;
                case HAND_CARD -> AdditionalSlot.HAND_CARDS;
                case HAND_CARDS -> AdditionalSlot.HAND_CARD;
                case BEHOLD -> AdditionalSlot.BEHOLD_SELECTION;
                case BEHOLD_SELECTION -> AdditionalSlot.BEHOLD;
                case GRAVEYARD_CARDS -> AdditionalSlot.GRAVEYARD_CARDS;
            });
        }
        return key != null ? key : CostKey.additional(0);
    }

    /** {@link #ownCost} for the card at {@code cardIndex} of the cards {@code player} casts from (the hand). */
    private CostPayment ownCost(Player player, int cardIndex, AdditionalSlot slot, List<UUID> permanentIds,
                                List<Integer> handCardIndices, List<Integer> graveyardCardIndices) {
        return ownCost(player, handCard(player, cardIndex), slot, permanentIds, handCardIndices,
                graveyardCardIndices);
    }

    /**
     * The face of the card at {@code graveyardCardIndex} of {@code player}'s graveyard a cast from there casts (an
     * aftermath card's aftermath half, CR 702.127a), or {@code null} when there is none.
     */
    private Card graveyardCardAt(Player player, int graveyardCardIndex) {
        List<Card> graveyard = gameData.playerGraveyards.getOrDefault(player.getId(), List.of());
        return graveyardCardIndex >= 0 && graveyardCardIndex < graveyard.size()
                ? graveyard.get(graveyardCardIndex).graveyardCastHalf() : null;
    }

    /** Whether {@code part} removes counters from permanents. */
    private static boolean removesCounters(CastCosts.PayableCost part) {
        return part.action() == CostAction.REMOVE_COUNTERS;
    }

    /** Whether {@code part} sacrifices, exiles or returns permanents, or sacrifices a forage's Food. */
    private static boolean takesPermanentsAway(CastCosts.PayableCost part) {
        return part.action() == CostAction.SACRIFICE || part.action() == CostAction.EXILE_PERMANENT
                || part.action() == CostAction.RETURN_TO_HAND || part.action() == CostAction.FORAGE;
    }

    public void castFlashbackWithBehold(Player player, int graveyardCardIndex, UUID targetId,
                                        List<UUID> beholdPermanentIds, List<Integer> beholdHandCardIndices) {
        ensurePriority(player);
        gameService.playFlashbackSpell(gameData, player, CastRequest.forCard(graveyardCardIndex).targetId(targetId)
                .pay(ownCost(player, graveyardCardAt(player, graveyardCardIndex),
                        AdditionalSlot.BEHOLD_SELECTION, beholdPermanentIds, beholdHandCardIndices, null))
                .build());
    }

    public void castAndResolveFlashback(Player player, int graveyardCardIndex, UUID targetId) {
        castFlashback(player, graveyardCardIndex, targetId);
        passBothPriorities();
    }

    public void castAndResolveInstant(Player player, int cardIndex) {
        castInstant(player, cardIndex);
        passBothPriorities();
    }

    public void castAndResolveInstant(Player player, int cardIndex, UUID targetId) {
        castInstant(player, cardIndex, targetId);
        passBothPriorities();
    }

    public void castAndResolveInstant(Player player, int cardIndex, List<UUID> targetIds) {
        castInstant(player, cardIndex, targetIds);
        passBothPriorities();
    }

    public void castAndResolveSorcery(Player player, int cardIndex, int xValue) {
        castSorcery(player, cardIndex, xValue);
        passBothPriorities();
    }

    public void castAndResolveSorcery(Player player, int cardIndex, UUID targetPlayerId) {
        castSorcery(player, cardIndex, targetPlayerId);
        passBothPriorities();
    }

    public void castAndResolveSorcery(Player player, int cardIndex, int xValue, UUID targetId) {
        castSorcery(player, cardIndex, xValue, targetId);
        passBothPriorities();
    }

    public void castAndResolveSorcery(Player player, int cardIndex, List<UUID> targetIds) {
        castSorcery(player, cardIndex, targetIds);
        passBothPriorities();
    }

    public void tapPermanent(Player player, int permanentIndex) {
        if (!isPayingMayCost(player)) {
            ensurePriority(player);
        }
        gameService.tapPermanent(gameData, player, permanentIndex, null);
    }

    public void tapForeignLandForMana(Player player, UUID permanentId) {
        ensurePriority(player);
        gameService.tapForeignLandForMana(gameData, player, permanentId);
    }

    public void payLifeForColorlessMana(Player player) {
        if (!isPayingMayCost(player)) {
            ensurePriority(player);
        }
        gameService.payLifeForColorlessMana(gameData, player);
    }

    public void payGuardianAngel(Player player, UUID targetId) {
        ensurePriority(player);
        gameService.payGuardianAngel(gameData, player, targetId);
    }

    public void activateAbility(Player player, int permanentIndex, Integer xValue, UUID targetId) {
        ensurePriorityUnlessPayingForACast(player);
        gameService.activateAbility(gameData, player, permanentIndex, null, 0, xValue, targetId, null, null, null, null);
    }

    public void activateAbility(Player player, int permanentIndex, Integer xValue, UUID targetId, Zone Zone) {
        ensurePriorityUnlessPayingForACast(player);
        gameService.activateAbility(gameData, player, permanentIndex, null, 0, xValue, targetId, Zone, null, null, null);
    }

    public void activateAbility(Player player, int permanentIndex, int abilityIndex, Integer xValue, UUID targetId) {
        ensurePriorityUnlessPayingForACast(player);
        gameService.activateAbility(gameData, player, permanentIndex, null, abilityIndex, xValue, targetId, null, null, null, null);
    }

    public void activateAbility(Player player, int permanentIndex, int abilityIndex, Integer xValue, UUID targetId, Zone targetZone) {
        ensurePriorityUnlessPayingForACast(player);
        gameService.activateAbility(gameData, player, permanentIndex, null, abilityIndex, xValue, targetId, targetZone, null, null, null);
    }

    public void activateAbilityOfPermanent(Player player, Permanent source, int abilityIndex, Integer xValue, UUID targetId) {
        ensurePriority(player);
        gameService.activateAbility(gameData, player, -1, source.getId(), abilityIndex, xValue, targetId, null, null, null, null);
    }

    public void activateEmblemAbility(Player player, int emblemIndex, int abilityIndex, Integer xValue, UUID targetId) {
        ensurePriority(player);
        gameService.activate(gameData, player, ActivationRequest.from(new ActivationSource.OfEmblem(player.getId(), emblemIndex))
                .abilityIndex(abilityIndex).xValue(xValue).targetId(targetId).build());
    }

    /** Activates the ability at {@code abilityIndex} of the card {@code cardId} in the player's command zone. */
    public void activateCommandZoneAbility(Player player, UUID cardId, int abilityIndex) {
        ensurePriority(player);
        gameService.activate(gameData, player, ActivationRequest.from(
                new ActivationSource.InCommandZone(player.getId(), cardId)).abilityIndex(abilityIndex).build());
    }

    public void activateStackAbility(Player player, UUID stackCardId, int abilityIndex, int discardHandCardIndex) {
        ensurePriority(player);
        gameService.activate(gameData, player, ActivationRequest.from(new ActivationSource.OnStack(stackCardId))
                .abilityIndex(abilityIndex)
                .pay(CostPayment.handCard(CostKey.ability(0), discardHandCardIndex))
                .build());
    }

    /** Activates a mana ability the way the client does while paying for something. */
    public void activateAbilityToPayFor(Player player, int permanentIndex, ManaPaymentIntent paymentIntent) {
        ensurePriority(player);
        gameService.activateAbility(gameData, player, permanentIndex, 0, null, null, null, null, null, paymentIntent);
    }

    /** Taps a source for mana the way the client does while paying for something. */
    public void tapPermanentToPayFor(Player player, int permanentIndex, ManaPaymentIntent paymentIntent) {
        ensurePriority(player);
        gameService.tapPermanent(gameData, player, permanentIndex, paymentIntent);
    }

    public void activateAbilityWithDamageAssignments(Player player, int permanentIndex, int abilityIndex, Integer xValue, Map<UUID, Integer> damageAssignments) {
        ensurePriority(player);
        gameService.activateAbility(gameData, player, permanentIndex, abilityIndex, xValue, null, null, null, damageAssignments, null);
    }

    public void activateAbilityWithMultiTargets(Player player, int permanentIndex, int abilityIndex, List<UUID> targetIds) {
        ensurePriority(player);
        gameService.activateAbility(gameData, player, permanentIndex, abilityIndex, null, null, null, targetIds, null, null);
    }

    /** Activates a multi-target ability paying {@code xValue} for its {X} cost (Runed Arch). */
    public void activateAbilityWithMultiTargets(Player player, int permanentIndex, int abilityIndex, Integer xValue, List<UUID> targetIds) {
        ensurePriority(player);
        gameService.activateAbility(gameData, player, permanentIndex, abilityIndex, xValue, null, null, targetIds, null, null);
    }

    public void activateAbilityWithGraveyardTargets(Player player, int permanentIndex, int abilityIndex, List<UUID> graveyardCardIds) {
        ensurePriority(player);
        gameService.activateAbility(gameData, player, permanentIndex, abilityIndex, null, null, Zone.GRAVEYARD, graveyardCardIds,
                null, null);
    }

    /** Activates a graveyard ability whose targets are cards in the player's graveyard (Soul of Innistrad). */
    public void activateGraveyardAbilityWithGraveyardTargets(Player player, int graveyardCardIndex, int abilityIndex,
                                                             List<UUID> graveyardCardIds) {
        ensurePriority(player);
        gameService.activateGraveyardAbility(gameData, player, graveyardCardIndex, abilityIndex, null, null,
                graveyardCardIds);
    }

    /**
     * Activates a multi-target graveyard ability whose target group is on the battlefield or is a
     * player (Soul of Shandalar). The ids are the announced targets in group order.
     */
    public void activateGraveyardAbilityWithTargets(Player player, int graveyardCardIndex, int abilityIndex,
                                                    List<UUID> targetIds) {
        ensurePriority(player);
        gameService.activateGraveyardAbility(gameData, player, graveyardCardIndex, abilityIndex, null, null, targetIds);
    }

    public void activateGraveyardAbility(Player player, int graveyardCardIndex) {
        ensurePriority(player);
        gameService.activateGraveyardAbility(gameData, player, graveyardCardIndex, 0, null, null, null);
    }

    public void activateGraveyardAbility(Player player, int graveyardCardIndex, int abilityIndex) {
        ensurePriority(player);
        gameService.activateGraveyardAbility(gameData, player, graveyardCardIndex, abilityIndex, null, null, null);
    }

    public void activateGraveyardAbility(Player player, int graveyardCardIndex, int abilityIndex, int xValue) {
        ensurePriority(player);
        gameService.activateGraveyardAbility(gameData, player, graveyardCardIndex, abilityIndex, xValue, null, null);
    }

    public void activateGraveyardAbility(Player player, int graveyardCardIndex, UUID targetId) {
        ensurePriority(player);
        gameService.activateGraveyardAbility(gameData, player, graveyardCardIndex, 0, null, targetId, null);
    }

    public void activateGraveyardAbility(Player player, int graveyardCardIndex, int abilityIndex, UUID targetId) {
        ensurePriority(player);
        gameService.activateGraveyardAbility(gameData, player, graveyardCardIndex, abilityIndex, null, targetId, null);
    }

    public void activateExileAbility(Player player, UUID cardId) {
        ensurePriority(player);
        gameService.activateExiledAbility(gameData, player, cardId, 0, null, null);
    }

    public void activateHandAbility(Player player, int handCardIndex, UUID targetId) {
        if (!isPayingMayCost(player)) {
            ensurePriority(player);
        }
        gameService.activateHandAbility(gameData, player, handCardIndex, 0, targetId, null);
    }

    public void activateHandAbility(Player player, int handCardIndex, UUID targetId, int xValue) {
        ensurePriority(player);
        gameService.activateHandAbility(gameData, player, handCardIndex, 0, targetId, xValue);
    }

    public void activateHandAbilityWithMultiTargets(Player player, int handCardIndex, List<UUID> targetIds) {
        ensurePriority(player);
        gameService.activateHandAbility(gameData, player, handCardIndex, 0, null, null, targetIds);
    }

    public void activateExiledAbility(Player player, UUID exiledCardId) {
        ensurePriority(player);
        gameService.activateExiledAbility(gameData, player, exiledCardId, 0, null, null);
    }

    public void activateHandAbilityWithGraveyardTargets(Player player, int handCardIndex, List<UUID> graveyardCardIds) {
        ensurePriority(player);
        gameService.activateHandAbilityWithGraveyardTargets(gameData, player, handCardIndex, 0, null, graveyardCardIds);
    }

    public void activateHandAbilityWithGraveyardTargets(Player player, int handCardIndex, int xValue,
                                                        List<UUID> graveyardCardIds) {
        ensurePriority(player);
        gameService.activateHandAbilityWithGraveyardTargets(gameData, player, handCardIndex, 0, xValue,
                graveyardCardIds);
    }

    public void handlePermanentChosen(Player player, UUID permanentId) {
        gameService.handleInteractionAnswer(gameData, player, new InteractionAnswer.PermanentChosen(permanentId));
        answerDeclaredPrompts();
    }

    public void handleMultiplePermanentsChosen(Player player, List<UUID> permanentIds) {
        gameService.handleInteractionAnswer(gameData, player, new InteractionAnswer.PermanentsChosen(permanentIds));
        answerDeclaredPrompts();
    }

    public void handleMultipleCardsChosen(Player player, List<UUID> cardIds) {
        gameService.handleInteractionAnswer(gameData, player, new InteractionAnswer.CardsChosen(cardIds));
        answerDeclaredPrompts();
    }

    /** Answers the choice among cards that is open with the cards at these positions of those it offers. */
    public void handleOfferedCardsChosen(Player player, int... positions) {
        List<Card> offered = gameData.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class).cards();
        handleMultipleCardsChosen(player, Arrays.stream(positions).mapToObj(offered::get).map(Card::getId).toList());
    }

    /** Has the active spellbook draft offer {@code cards} in place of the ones it picked at random. */
    public void offerFromSpellbook(Card... cards) {
        PendingInteraction.CardPick offered =
                gameData.interaction.activeInteraction(PendingInteraction.CardPick.class);
        for (Card card : cards) {
            card.setOwnerId(offered.playerId());
        }
        gameData.interaction.replaceActiveInteraction(new PendingInteraction.CardPick(offered.playerId(),
                List.of(cards), offered.count(), offered.prompt(), offered.context()));
    }

    public UUID getPermanentId(Player player, String cardName) {
        List<Permanent> battlefield = gameData.playerBattlefields.get(player.getId());
        for (Permanent p : battlefield) {
            if (p.getCard().getName().equals(cardName)) {
                return p.getId();
            }
        }
        throw new IllegalStateException("Permanent not found: " + cardName);
    }

    public void passPriority(Player player) {
        answerDeclaredDivisionsBeforePassing();
        gameService.passPriority(gameData, player);
        answerDeclaredPrompts();
    }

    /**
     * Passes one complete priority round, resolving the top stack entry or advancing the turn when
     * both players pass.
     *
     * <p>When a test's intent is to advance through multiple priority rounds to a known turn step,
     * prefer {@link #passUntil(TurnStep)}. Repeating this method makes the destination implicit and
     * couples the test to incidental auto-pass behavior.</p>
     */
    public void passBothPriorities() {
        answerDeclaredDivisionsBeforePassing();
        passBothPrioritiesOnce();
        answerDeclaredPrompts();
    }

    /**
     * Answers a declared division whose prompt opened since the last harness answer (an attack or a spell cast
     * through a helper that answers nothing), so the pass that follows passes priority.
     */
    private void answerDeclaredDivisionsBeforePassing() {
        if (declaredDivisions.answerOpenPrompts()) {
            answerDeclaredPrompts();
        }
    }

    private void passBothPrioritiesOnce() {
        // CR 603.5: If already awaiting input (e.g. may ability prompt), return immediately.
        if (gameData.status != GameStatus.RUNNING || gameData.interaction.isAwaitingInput()) {
            return;
        }

        // Reset priority so active player gets first chance
        gameData.resetPriorityToActivePlayer();

        // Determine priority order based on active player
        Player first, second;
        if (gameData.activePlayerId != null && gameData.activePlayerId.equals(player2.getId())) {
            first = player2;
            second = player1;
        } else {
            first = player1;
            second = player2;
        }

        TurnStep stepBefore = gameData.currentStep;
        int stackSizeBefore = gameData.stack.size();
        List<StackEntry> stackBefore = List.copyOf(gameData.stack);

        if (gameData.orderedPlayerIds.size() > 2) {
            passEveryPlayerOnce(stepBefore, stackSizeBefore, stackBefore);
            return;
        }

        gameService.passPriority(gameData, senderFor(first));

        // After auto-pass rework, the first pass may trigger an auto-pass cascade
        // that handles the second player too (advancing the step or resolving the stack).
        // Also stop if the game entered an awaiting-input state (e.g. may ability prompt).
        // The combat damage step has a round before and one after the damage, so a cascade that ends the first may
        // leave the same step with priority back at the first player.
        if (priorityRoundEnded(stepBefore, stackSizeBefore, stackBefore)
                || !second.getId().equals(gameData.currentPriorityPlayerId())) {
            return;
        }

        gameService.passPriority(gameData, senderFor(second));
    }

    /**
     * Passes priority for each player of a game with more than two players, in turn order starting
     * with the player holding priority (CR 117.3d), until the round ends.
     */
    private void passEveryPlayerOnce(TurnStep stepBefore, int stackSizeBefore, List<StackEntry> stackBefore) {
        for (int passes = 0; passes < gameData.orderedPlayerIds.size(); passes++) {
            UUID holderId = gameData.currentPriorityPlayerId();
            if (holderId == null) {
                return;
            }
            gameService.passPriority(gameData, senderFor(playerById(holderId)));
            if (priorityRoundEnded(stepBefore, stackSizeBefore, stackBefore)) {
                return;
            }
        }
    }

    private boolean priorityRoundEnded(TurnStep stepBefore, int stackSizeBefore, List<StackEntry> stackBefore) {
        return gameData.status != GameStatus.RUNNING
                || gameData.currentStep != stepBefore || gameData.stack.size() != stackSizeBefore
                || gameData.stack.stream().anyMatch(entry -> stackBefore.stream().noneMatch(before -> before == entry))
                || gameData.interaction.isAwaitingInput();
    }

    /**
     * Who sends a decision {@code seat} is to make: {@link ActingSeat#senderFor} — the player controlling {@code seat}
     * when the controller's message would now decide for {@code seat} (CR 724.5; the engine refuses the controlled
     * player's own decisions), otherwise {@code seat} themselves — as this harness's own player object.
     */
    public Player senderFor(Player seat) {
        UUID senderId = ActingSeat.senderFor(gameData, seat).getId();
        return senderId.equals(seat.getId()) ? seat : playerById(senderId);
    }

    private Player playerById(UUID playerId) {
        if (player1.getId().equals(playerId)) {
            return player1;
        }
        if (player2.getId().equals(playerId)) {
            return player2;
        }
        return new Player(playerId, gameData.playerIdToName.get(playerId));
    }

    /**
     * Passes priority until the next occurrence of {@code targetStep}.
     *
     * <p>This is the preferred way for tests to advance through multiple priority rounds to a known
     * step. The helper temporarily configures the target as an auto-stop for every player so an
     * auto-pass cascade cannot overshoot it. Existing auto-stop configuration is restored before
     * returning.</p>
     *
     * <p>The helper resolves intervening stack entries, but it never answers player decisions. It
     * fails with a descriptive exception if an interaction is required before the requested step,
     * the game ends, or the destination is not reached within a bounded number of priority rounds.
     * If entering the requested step itself opens an interaction, the step has been reached and the
     * helper returns with that interaction pending.</p>
     */
    public void passUntil(TurnStep targetStep) {
        passUntil(null, targetStep);
    }

    /** Advances to a step while explicitly declining to attack in intervening combats. */
    public void passUntilWithNoAttackers(Player activePlayer, TurnStep targetStep) {
        for (int attempts = 0; attempts < PASS_UNTIL_PRIORITY_ROUND_LIMIT; attempts++) {
            try {
                passUntil(activePlayer, targetStep);
                return;
            } catch (IllegalStateException failure) {
                PendingInteraction.AttackerDeclaration declaration = gameData.interaction
                        .activeInteraction(PendingInteraction.AttackerDeclaration.class);
                if (declaration == null) throw failure;
                Player attacker = declaration.activePlayerId().equals(player1.getId()) ? player1 : player2;
                gameService.declareAttackers(gameData, senderFor(attacker), List.of(), null, null);
            }
        }
        throw new IllegalStateException("Could not reach the requested step without attacking");
    }

    /** Runs an action with a temporary priority stop, preserving each player's configured stops. */
    public void withAutoStop(TurnStep step, Runnable action) {
        Map<UUID, Set<TurnStep>> originalStops = new HashMap<>(gameData.playerAutoStopSteps);
        for (UUID playerId : gameData.orderedPlayerIds) {
            Set<TurnStep> stops = new HashSet<>(originalStops.getOrDefault(playerId, Set.of()));
            stops.add(step);
            gameData.playerAutoStopSteps.put(playerId, stops);
        }
        try {
            action.run();
        } finally {
            gameData.playerAutoStopSteps.clear();
            gameData.playerAutoStopSteps.putAll(originalStops);
        }
    }

    /**
     * Passes priority until {@code targetStep} occurs during {@code activePlayer}'s turn.
     *
     * <p>Prefer this overload when a test crosses a turn boundary or exercises extra turns, because
     * it prevents the test from stopping at the requested step during the wrong player's turn.</p>
     */
    public void passUntil(Player activePlayer, TurnStep targetStep) {
        if (targetStep == null) {
            throw new IllegalArgumentException("Target step must not be null");
        }
        UUID targetActivePlayerId = activePlayer == null ? null : activePlayer.getId();
        if (targetActivePlayerId != null && !gameData.playerIds.contains(targetActivePlayerId)) {
            throw new IllegalArgumentException("Active player is not part of this game: " + activePlayer.getUsername());
        }

        Map<UUID, Set<TurnStep>> originalAutoStops = new HashMap<>();
        Set<UUID> playersWithoutAutoStops = new HashSet<>();
        for (UUID playerId : gameData.orderedPlayerIds) {
            Set<TurnStep> existing = gameData.playerAutoStopSteps.get(playerId);
            if (existing == null) {
                playersWithoutAutoStops.add(playerId);
            } else {
                originalAutoStops.put(playerId, existing);
            }
            Set<TurnStep> stopsWithTarget = existing == null ? new HashSet<>() : new HashSet<>(existing);
            stopsWithTarget.add(targetStep);
            if (targetStep == TurnStep.CLEANUP) {
                stopsWithTarget.add(TurnStep.END_STEP);
            }
            gameData.playerAutoStopSteps.put(playerId, stopsWithTarget);
        }

        try {
            for (int priorityRounds = 0;
                    priorityRounds < PASS_UNTIL_PRIORITY_ROUND_LIMIT;
                    priorityRounds++) {
                if (gameData.currentStep == targetStep
                        && (targetActivePlayerId == null || targetActivePlayerId.equals(gameData.activePlayerId))) {
                    return;
                }
                if (gameData.status != GameStatus.RUNNING) {
                    throw new IllegalStateException(passUntilFailureMessage(
                            activePlayer, targetStep, "the game is no longer running"));
                }
                if (gameData.interaction.isAwaitingInput()) {
                    PendingInteraction interaction = gameData.interaction.activeInteraction();
                    String interactionName = interaction == null
                            ? "unknown interaction"
                            : interaction.getClass().getSimpleName();
                    throw new IllegalStateException(passUntilFailureMessage(
                            activePlayer, targetStep, "input is required for " + interactionName));
                }
                if (targetStep == TurnStep.CLEANUP && gameData.currentStep == TurnStep.END_STEP
                        && gameData.stack.isEmpty()
                        && (targetActivePlayerId == null || targetActivePlayerId.equals(gameData.activePlayerId))) {
                    // No player receives priority in an ordinary cleanup step (CR 514.3), so the game doesn't stop
                    // there by itself.
                    gameService.advanceStep(gameData);
                    runStateBasedActions();
                    continue;
                }
                passBothPriorities();
            }
            throw new IllegalStateException(passUntilFailureMessage(
                    activePlayer,
                    targetStep,
                    "the " + PASS_UNTIL_PRIORITY_ROUND_LIMIT + "-priority-round safety limit was reached"));
        } finally {
            for (UUID playerId : gameData.orderedPlayerIds) {
                if (playersWithoutAutoStops.contains(playerId)) {
                    gameData.playerAutoStopSteps.remove(playerId);
                } else {
                    gameData.playerAutoStopSteps.put(playerId, originalAutoStops.get(playerId));
                }
            }
        }
    }

    private String passUntilFailureMessage(Player activePlayer, TurnStep targetStep, String reason) {
        String destination = activePlayer == null
                ? targetStep.name()
                : activePlayer.getUsername() + "'s " + targetStep.name();
        return "Could not pass until " + destination + " because " + reason
                + " (currently " + gameData.currentStep + " on turn " + gameData.turnNumber + ")";
    }

    public void handleCardChosen(Player player, int cardIndex) {
        InteractionAnswer answer = gameData.interaction.activeInteraction() instanceof PendingInteraction.LibrarySearch
                ? new InteractionAnswer.LibraryCardChosen(cardIndex)
                : new InteractionAnswer.CardIndexChosen(cardIndex);
        gameService.handleInteractionAnswer(gameData, player, answer);
        answerDeclaredPrompts();
    }

    /** Has {@code player} find {@code card}, one of the cards the open search offers. */
    public void handleCardFound(Player player, Card card) {
        List<UUID> offered = gameData.interaction.activeInteraction(PendingInteraction.LibrarySearch.class)
                .params().cards().stream().map(Card::getId).toList();
        if (!offered.contains(card.getId())) {
            throw new IllegalArgumentException("The search doesn't offer " + card.getName());
        }
        handleCardChosen(player, offered.indexOf(card.getId()));
    }

    /** Answers {@code player}'s open pick in their own hand with {@code card}. */
    public void handleHandCardChosen(Player player, Card card) {
        handleCardChosen(player, gameData.playerHands.get(player.getId()).indexOf(card));
    }

    /**
     * Picks {@code cards} one after another in {@code player}'s own hand, then stops picking where more may be picked;
     * with no card, picks none.
     */
    public void handleHandCardsChosen(Player player, Card... cards) {
        for (Card card : cards) {
            handleHandCardChosen(player, card);
        }
        if (gameData.interaction.activeInteraction() instanceof PendingInteraction.HandCardPick pick
                && player.getId().equals(pick.playerId())) {
            handleCardChosen(player, -1);
        }
    }

    /** The ids of the cards the open pick in a player's own hand offers. */
    public List<UUID> offeredHandCardIds() {
        PendingInteraction.HandCardPick pick =
                gameData.interaction.activeInteraction(PendingInteraction.HandCardPick.class);
        List<Card> hand = gameData.playerHands.get(pick.handOwnerId());
        return pick.validIndices().stream().map(index -> hand.get(index).getId()).toList();
    }

    public void handleGraveyardCardChosen(Player player, int cardIndex) {
        gameService.handleInteractionAnswer(gameData, player, new InteractionAnswer.GraveyardCardChosen(cardIndex));
        answerDeclaredPrompts();
    }

    /**
     * Answers the open trigger-order prompt by putting the first trigger whose label contains
     * {@code labelFragment} on the stack next (so it resolves after the triggers still to be placed).
     */
    public void chooseTriggerToStackNext(Player player, String labelFragment) {
        PendingInteraction.ColorChoice order = gameData.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        if (order == null || !(order.context() instanceof ChoiceContext.TriggerOrder)) {
            throw new IllegalStateException("No trigger order prompt is open");
        }
        handleListChoiceContaining(player, labelFragment);
    }

    /** Answers the open {@link PendingInteraction.ColorChoice} with its first option whose label contains {@code labelFragment}. */
    public void handleListChoiceContaining(Player player, String labelFragment) {
        List<String> labels = ChoiceOption.labelsFor(gameData.interaction
                .activeInteraction(PendingInteraction.ColorChoice.class).choices(), player.getId());
        handleListChoice(player, labels.stream()
                .filter(option -> option.contains(labelFragment)).findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "No option matching \"" + labelFragment + "\" in " + labels)));
    }

    /**
     * Answers the active list choice as {@code player}'s client does: with an option label as rendered for that player
     * ({@link #optionLabels}), which the engine maps back to the option's key. For a
     * {@link PendingInteraction.ColorChoice}, a {@code choiceName} that is no label that player reads but is an option
     * key (as a test reading {@code options()} passes) answers that option by key.
     */
    public void handleListChoice(Player player, String choiceName) {
        InteractionAnswer answer = new InteractionAnswer.ListChoiceMade(choiceName);
        if (gameData.interaction.activeInteraction() instanceof PendingInteraction.ColorChoice choice
                && !ChoiceOption.labelsFor(choice.choices(), player.getId()).contains(choiceName)
                && choice.keys().contains(choiceName)) {
            answer = new InteractionAnswer.ListOptionChosen(choiceName);
        }
        gameService.handleInteractionAnswer(gameData, player, answer);
        answerDeclaredPrompts();
    }

    public void handleMayAbilityChosen(Player player, boolean accepted) {
        gameService.handleInteractionAnswer(gameData, player, new InteractionAnswer.MayAbilityChosen(accepted));
        answerDeclaredPrompts();
    }

    public void handleXValueChosen(Player player, int chosenValue) {
        gameService.handleInteractionAnswer(gameData, player, new InteractionAnswer.NumberChosen(chosenValue));
        answerDeclaredPrompts();
    }

    public void paySearchTax(Player player) {
        gameService.paySearchTax(gameData, player);
    }

    public void handleCombatDamageAssigned(Player player, int attackerIndex, Map<UUID, Integer> assignments) {
        gameService.handleCombatDamageAssigned(gameData, player, attackerIndex, assignments);
    }

    /**
     * Ensures the given player has priority without changing whose turn it is.
     * Makes the player the priority holder and clears their pass; if they are not the
     * active player, also marks the active player as having passed.
     * Called automatically by harness action methods (cast, activate, tap) so
     * tests don't need to manually set up priority state.
     */
    /** True while {@code player} is answering a "may pay" prompt, where mana abilities are activated mid-prompt. */
    /**
     * {@link #ensurePriority}, unless {@code player} is answering a cast's payment step, while which they activate mana
     * abilities without priority (CR 601.2g, 605.3a): the step stays asked.
     */
    private void ensurePriorityUnlessPayingForACast(Player player) {
        if (!(gameData.interaction.activeInteraction() instanceof PendingInteraction.ColorChoice cc
                && cc.playerId().equals(player.getId())
                && cc.context() instanceof com.github.laxika.magicalvibes.model.ChoiceContext.CastStepChoice step
                && step.step() == com.github.laxika.magicalvibes.model.CastStep.PAYMENT)) {
            ensurePriority(player);
        }
    }

    private boolean isPayingMayCost(Player player) {
        return gameData.interaction.activeInteraction() instanceof PendingInteraction.MayAbilityChoice mc
                && mc.playerId().equals(player.getId()) && mc.manaCost() != null
                || gameData.interaction.activeInteraction() instanceof PendingInteraction.ColorChoice cc
                && cc.playerId().equals(player.getId())
                && (cc.context() instanceof com.github.laxika.magicalvibes.model.ChoiceContext.RansomChoice ransom
                && ransom.asksForMana()
                || cc.context() instanceof com.github.laxika.magicalvibes.model.ChoiceContext.CastStepChoice step
                && (step.step() == com.github.laxika.magicalvibes.model.CastStep.PAYMENT
                || step.asksAssistingPlayer()));
    }

    public void ensurePriority(Player player) {
        if (gameData.activePlayerId == null) {
            gameData.activePlayerId = player.getId();
        }
        gameData.priorityHolderId = player.getId();
        if (player.getId().equals(gameData.activePlayerId)) {
            gameData.priorityPassedBy.remove(player.getId());
        } else {
            gameData.priorityPassedBy.add(gameData.activePlayerId);
            gameData.priorityPassedBy.remove(player.getId());
        }
        gameData.interaction.clearAwaitingInput();
    }

    /** Marks the attacker-declaration interaction active for the current active player (test-state shortcut). */
    public void beginAttackerDeclarationInput() {
        gameData.interaction.beginInteraction(new PendingInteraction.AttackerDeclaration(gameData.activePlayerId));
    }

    /** Marks the blocker-declaration interaction active for the defending (non-active) player (test-state shortcut). */
    public void beginBlockerDeclarationInput() {
        java.util.UUID defenderId = gameData.orderedPlayerIds.stream()
                .filter(id -> !id.equals(gameData.activePlayerId))
                .findFirst()
                .orElse(null);
        gameData.interaction.beginInteraction(new PendingInteraction.BlockerDeclaration(defenderId));
    }

    public void forceActivePlayer(Player player) {
        board.forceActivePlayer(player);
    }

    /**
     * Lets "the next turn's upkeep" abilities made so far wait no longer: another player's turn begins. The turn number
     * stays as it is, so the first turn's skipped draw step and the other turn-number rules of a test are untouched.
     */
    public void beginLaterTurn() {
        gameData.temporaryGlobalTriggeredAbilities.replaceAll(delayed ->
                delayed.referents().afterTurn() >= gameData.turnNumber
                        ? delayed.withReferents(delayed.referents().afterTurn(gameData.turnNumber - 1)) : delayed);
    }

    /**
     * Begins {@code player}'s turn the way the engine changes turns: the player before them in turn order is the active
     * player at their cleanup step, and the step advances, which ends that turn (its "last turn" records kept) and
     * begins {@code player}'s with new "this turn" records. The new turn stops where the engine first waits.
     */
    public void beginTurnOf(Player player) {
        List<UUID> order = gameData.orderedPlayerIds;
        int index = order.indexOf(player.getId());
        gameData.activePlayerId = order.get((index + order.size() - 1) % order.size());
        gameData.currentStep = TurnStep.CLEANUP;
        gameData.interaction.clearAwaitingInput();
        gameService.advanceStep(gameData);
    }

    public void forceStep(TurnStep step) {
        board.forceStep(step);
    }

    public void performUntapStep(Player activePlayer) {
        forceActivePlayer(activePlayer);
        inMutationScope(() -> {
            untapStepService.untapPermanents(gameData, activePlayer.getId());
            untapStepService.expireControllerStepUntapRestrictions(gameData, activePlayer.getId());
        });
    }

    public void clearPriorityPassed() {
        board.clearPriorityPassed();
    }

    public void assertLife(Player player, int expectedLife) {
        assertThat(gameData.playerLifeTotals.get(player.getId())).isEqualTo(expectedLife);
    }

    public void assertOnBattlefield(Player player, String cardName) {
        assertThat(gameData.playerBattlefields.get(player.getId()))
                .anyMatch(p -> p.getCard().getName().equals(cardName));
    }

    public void assertNotOnBattlefield(Player player, String cardName) {
        assertThat(gameData.playerBattlefields.get(player.getId()))
                .noneMatch(p -> p.getCard().getName().equals(cardName));
    }

    public void assertInGraveyard(Player player, String cardName) {
        assertThat(gameData.playerGraveyards.get(player.getId()))
                .anyMatch(c -> c.getName().equals(cardName));
    }

    public void assertNotInGraveyard(Player player, String cardName) {
        assertThat(gameData.playerGraveyards.get(player.getId()))
                .noneMatch(c -> c.getName().equals(cardName));
    }

    public void assertInHand(Player player, String cardName) {
        assertThat(gameData.playerHands.get(player.getId()))
                .anyMatch(c -> c.getName().equals(cardName));
    }

    public void assertNotInHand(Player player, String cardName) {
        assertThat(gameData.playerHands.get(player.getId()))
                .noneMatch(c -> c.getName().equals(cardName));
    }

    public GameData getGameData() {
        return gameData;
    }

    public Player getPlayer1() {
        return player1;
    }

    public Player getPlayer2() {
        return player2;
    }

    /**
     * Seats one more player, named {@code name}, after the other seats in turn order: an opponent of every player,
     * with empty zones and the game's starting life (a three-player game for "an opponent" choices). The seat is set
     * up the way {@code GameSetupService} sets up a player — a timestamping battlefield list and an empty commander
     * list — and registered with the session manager under its own connection, so the harness's game sees no
     * difference between it and the first two seats beyond its empty library and hand. Unlike those two it has no
     * auto-stop steps and is asked to order its own simultaneous triggers.
     */
    public Player addOpponent(String name) {
        UUID playerId = UUID.randomUUID();
        Player opponent = new Player(playerId, name);
        gameData.playerIds.add(playerId);
        gameData.orderedPlayerIds.add(playerId);
        gameData.playerNames.add(name);
        gameData.playerIdToName.put(playerId, name);
        gameData.playerDecks.put(playerId, new ArrayList<>());
        gameData.playerHands.put(playerId, new ArrayList<>());
        gameData.playerBattlefields.put(playerId, gameData.newBattlefieldList());
        gameData.playerGraveyards.put(playerId, new ArrayList<>());
        gameData.playerCommandZones.put(playerId, new ArrayList<>());
        gameData.playerCommanders.put(playerId, new ArrayList<>());
        gameData.playerManaPools.put(playerId, new ManaPool());
        gameData.playerLifeTotals.put(playerId, gameData.startingLife());
        sessionManager.registerPlayer(new FakeConnection("conn-" + gameData.orderedPlayerIds.size()), playerId, name);
        return opponent;
    }

    public FakeConnection getConn1() {
        return conn1;
    }

    public FakeConnection getConn2() {
        return conn2;
    }

    public GameService getGameService() {
        return gameService;
    }

    public GameRegistry getGameRegistry() {
        return gameRegistry;
    }

    public GameSetupService getGameSetupService() {
        return gameSetupService;
    }

    /**
     * Whether the preventions in force would prevent all the damage {@code source}, a permanent, would deal to its
     * controller's opponent: combat damage or noncombat damage.
     */
    public boolean isDamagePreventedFrom(Permanent source, boolean combat) {
        UUID controllerId = gameQueryService.findPermanentController(gameData, source.getId());
        UUID opponentId = player1.getId().equals(controllerId) ? player2.getId() : player1.getId();
        DamageMatcher.Damage damage = new DamageMatcher.Damage(opponentId, null, null, null, source.getCard(), source,
                controllerId, combat, false, gameQueryService.getEffectiveColors(gameData, source));
        return combat && gameData.assignsNoCombatDamage(source.getId())
                || gameQueryService.isDamagePreventable(gameData, combat)
                && staticDamageModifications.applicable(gameData, PreventDamageEffect.class, damage, 1).stream()
                .anyMatch(prevention -> prevention.amount() == 1);
    }

    public GameQueryService getGameQueryService() {
        return gameQueryService;
    }

    public AttackLegalityService getAttackLegalityService() {
        return attackLegalityService;
    }

    public BlockLegalityService getBlockLegalityService() {
        return blockLegalityService;
    }

    public TargetValidationService getTargetValidationService() {
        return targetValidationService;
    }

    /** Whether an instant of {@code colors} an opponent of the permanent's controller casts could target it. */
    public boolean opponentsInstantCanTarget(Permanent target, CardColor... colors) {
        return opponentsSpellCanTarget(target, CardType.INSTANT, colors);
    }

    /** As {@link #opponentsInstantCanTarget}, for a spell of card type {@code type}. */
    public boolean opponentsSpellCanTarget(Permanent target, CardType type, CardColor... colors) {
        Card spell = new Card();
        spell.setName("Test Spell");
        spell.setType(type);
        spell.setColors(List.of(colors));
        UUID controllerId = gameQueryService.findPermanentController(gameData, target.getId());
        UUID opponentId = controllerId.equals(player1.getId()) ? player2.getId() : player1.getId();
        return staticTargetabilityService.reason(gameData, target,
                staticTargetabilityService.spell(gameData, spell, opponentId)).isEmpty();
    }

    public TargetLegalityService getTargetLegalityService() {
        return targetLegalityService;
    }

    public ValidTargetService getValidTargetService() {
        return validTargetService;
    }

    public LegendRuleService getLegendRuleService() {
        return legendRuleService;
    }


    public WebSocketSessionManager getSessionManager() {
        return sessionManager;
    }

    /** Moves single permanents to a graveyard directly; call it inside a mutation scope. */
    public SingleDepartures departures() {
        return new SingleDepartures(departureService, gameQueryService, permanentRemovalService);
    }

    public PermanentRemovalService getPermanentRemovalService() {
        return permanentRemovalService;
    }

    public StackResolutionService getStackResolutionService() {
        return stackResolutionService;
    }

    public DrawService getDrawService() {
        return drawService;
    }

    public LifeSupport getLifeSupport() {
        return lifeSupport;
    }

    public PlayerInputService getPlayerInputService() {
        return playerInputService;
    }

    public GameActionAvailabilityService getGameActionAvailabilityService() {
        return actionAvailabilityService;
    }

    /**
     * The prompt text of the active interaction as {@code player}'s client reads it: rendered for that player, so it
     * names a face-down object only if they may look at it (CR 708.5).
     */
    public String promptText(Player player) {
        PendingInteraction active = gameData.interaction.activeInteraction();
        assertThat(active).as("an active interaction").isNotNull();
        Object projected = promptProjection.project(gameData, active, player.getId()).orElseThrow();
        assertThat(projected).isInstanceOf(InteractionPromptMessage.class);
        return ((InteractionPromptMessage) projected).prompt();
    }

    /**
     * The ids of the cards the active interaction's prompt shows {@code player}'s client: projected for that player, so
     * it shows another player's hand to no one but them (CR 402.3).
     */
    public List<UUID> promptCardIds(Player player) {
        PendingInteraction active = gameData.interaction.activeInteraction();
        assertThat(active).as("an active interaction").isNotNull();
        Object projected = promptProjection.project(gameData, active, player.getId()).orElseThrow();
        assertThat(projected).isInstanceOf(InteractionPromptMessage.class);
        List<com.github.laxika.magicalvibes.networking.model.CardView> cards =
                ((InteractionPromptMessage) projected).cards();
        return cards == null ? List.of() : cards.stream().map(com.github.laxika.magicalvibes.networking.model.CardView::id)
                .toList();
    }

    /**
     * The option labels of the active list choice as {@code player}'s client reads them: projected for that player, so
     * an option names a face-down object only if they may look at it (CR 708.5) and options that read the same are
     * numbered apart.
     */
    public List<String> optionLabels(Player player) {
        PendingInteraction active = gameData.interaction.activeInteraction();
        assertThat(active).as("an active interaction").isNotNull();
        Object projected = promptProjection.project(gameData, active, player.getId()).orElseThrow();
        assertThat(projected).isInstanceOf(InteractionPromptMessage.class);
        return ((InteractionPromptMessage) projected).options();
    }

    /** Publishes the current authoritative state through the canonical event projector. */
    public void publishState() {
        mutationCoordinator.mutate(gameData, () ->
                mutationCoordinator.invalidateAllPlayerViews(gameData));
    }

    /** Publishes the game state and returns {@code player}'s hand as the game state they were sent shows it. */
    public List<com.github.laxika.magicalvibes.networking.model.CardView> publishedHand(Player player) {
        return publishedGameState(player).hand();
    }

    /** Publishes the game state and returns it as {@code player} was sent it. */
    public com.github.laxika.magicalvibes.networking.message.GameStateMessage publishedGameState(Player player) {
        FakeConnection connection = player.getId().equals(player1.getId()) ? conn1 : conn2;
        connection.clearMessages();
        publishState();
        String message = connection.getMessagesContaining("\"type\":\"GAME_STATE\"").getLast();
        return new com.github.laxika.magicalvibes.service.JacksonConfig().objectMapper()
                .readValue(message, com.github.laxika.magicalvibes.networking.message.GameStateMessage.class);
    }

    /**
     * Attaches a downstream module's real event subscriber to this harness's canonical batches.
     */
    public AutoCloseable subscribeToGameEvents(GameEventSubscriber subscriber) {
        return staticTestGameEventSubscriber.subscribe(subscriber);
    }

    /**
     * Replays the authoritative pending mulligan decisions after a module-specific subscriber
     * has attached to the already-created harness game.
     */
    public void replayPendingMulliganDecisions() {
        mutationCoordinator.mutate(gameData, () -> {
            for (UUID playerId : gameData.orderedPlayerIds) {
                UUID decisionId = gameData.playerMulliganDecisionIds.get(playerId);
                if (decisionId != null && !gameData.playerKeptHand.contains(playerId)) {
                    mutationCoordinator.emit(
                            gameData,
                            new GameEventFact.DecisionRequested(
                                    decisionId,
                                    playerId,
                                    GameEventFact.DecisionKind.MULLIGAN,
                                    GameEventFact.DecisionDelivery.REPLAY_REQUESTED),
                            GameEventAudience.player(playerId));
                }
            }
        });
    }

    public com.github.laxika.magicalvibes.service.cast.CastingCostService getCastingCostService() {
        return castingCostService;
    }

    public com.github.laxika.magicalvibes.service.cast.CastingPermissionService getCastingPermissionService() {
        return castingPermissionService;
    }

    public BattlefieldEntryService getBattlefieldEntryService() {
        return battlefieldEntryService;
    }

    /** The trigger pipeline's damage collectors. */
    public com.github.laxika.magicalvibes.service.trigger.pipeline.DamageTriggers getDamageTriggers() {
        return staticDamageTriggers;
    }

    /** Puts what triggered on the stack with its choices, as the game does before a player receives priority. */
    private void putWaitingTriggers() {
        GameTestEngineContext.get().getBean(TriggerBatchService.class).putWaitingTriggers(gameData);
    }

    public TriggeredAbilityQueueService getTriggeredAbilityQueueService() {
        return triggeredAbilityQueueService;
    }

    public com.github.laxika.magicalvibes.service.effect.normalfx.ClashSupport getClashSupport() {
        return GameTestEngineContext.get().getBean(com.github.laxika.magicalvibes.service.effect.normalfx.ClashSupport.class);
    }

    public SpellCastingService getSpellCastingService() {
        return spellCastingService;
    }

    /** This game's named-way casts, each built as one cast request ({@link TestCasts}). */
    public TestCasts casts() {
        return casts;
    }

    public CombatAttackService getCombatAttackService() {
        return combatAttackService;
    }

    public com.github.laxika.magicalvibes.service.combat.block.CombatBlockService getCombatBlockService() {
        return combatBlockService;
    }

    public void clearMessages() {
        conn1.clearMessages();
        conn2.clearMessages();
    }
}
