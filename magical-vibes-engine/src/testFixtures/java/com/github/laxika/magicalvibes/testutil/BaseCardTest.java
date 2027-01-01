package com.github.laxika.magicalvibes.testutil;

import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.model.GameStatus;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.PlayerRestriction;
import com.github.laxika.magicalvibes.model.effect.SenTripletsUpkeepEffect;
import com.github.laxika.magicalvibes.model.effect.SetBasePowerToughnessEffect;
import com.github.laxika.magicalvibes.model.effect.CopyTriggeringSpellEffect;
import com.github.laxika.magicalvibes.model.effect.CopySpellOrAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.MayPayLifeForColorlessManaEffect;
import com.github.laxika.magicalvibes.model.effect.GainControlOfTargetEffect;
import com.github.laxika.magicalvibes.model.effect.GrantCardTypeEffect;
import com.github.laxika.magicalvibes.model.effect.GrantSubtypeEffect;
import com.github.laxika.magicalvibes.model.effect.LoseAllCreatureTypesEffect;
import com.github.laxika.magicalvibes.model.effect.GrantedCardAbilityEffect;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.model.replacement.ReplacementOption;
import com.github.laxika.magicalvibes.service.combat.attack.AttackLegalityService;
import com.github.laxika.magicalvibes.service.combat.block.BlockLegalityService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.service.GameService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.TestInfo;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("scryfall")
@ExtendWith(CardUsedExtension.class)
public abstract class BaseCardTest {

    protected GameTestHarness harness;
    protected Player player1;
    protected Player player2;
    protected GameService gs;
    protected GameQueryService gqs;
    protected AttackLegalityService als;
    protected BlockLegalityService bls;
    protected GameData gd;
    /** Casts made in one of the named ways, each built as one cast request ({@link TestCasts}). */
    protected TestCasts casts;

    @BeforeEach
    void setUp(TestInfo testInfo) {
        if (TriggerLedger.enabled()) {
            String testClass = testInfo.getTestClass().map(Class::getName)
                    .map(name -> name.substring(name.lastIndexOf('.') + 1)).orElse("?");
            String testMethod = testInfo.getTestMethod().map(java.lang.reflect.Method::getName).orElse("?");
            TriggerLedger.beginTest(testClass + "#" + testMethod
                    + (testInfo.getDisplayName().equals(testMethod + "()") ? "" : "[" + testInfo.getDisplayName() + "]"));
        }
        harness = new GameTestHarness();
        player1 = harness.getPlayer1();
        player2 = harness.getPlayer2();
        gs = harness.getGameService();
        gqs = harness.getGameQueryService();
        als = harness.getAttackLegalityService();
        bls = harness.getBlockLegalityService();
        gd = harness.getGameData();
        casts = harness.casts();
        harness.skipMulligan();
        harness.clearMessages();

        // Auto-pass halts for a merely-playable card only when the priority holder's priority is
        // policy-driven or the game is a headless simulation; a human otherwise stops solely at
        // configured auto-stop steps (see AutoPassService#shouldStopForPlayableCards). Card tests
        // drive priority deterministically and rely on the "stop whenever you can act" behavior:
        // passPriority(activePlayer) must leave the opponent holding priority so they can respond
        // at instant speed (combat tricks, counterspells), while combat with no available response
        // must still cascade to the damage step.
        //
        // This must NOT be done by adding both seats to aiPlayerIds: an AI seat is by definition
        // not a transport consumer, so GameEventProjectionSubscriber drops every message addressed
        // to one. Marking both players AI silently left conn1/conn2 empty, breaking every test that
        // asserts on sent messages. alwaysOfferPriorityWindows buys the priority behavior alone.
        gd.alwaysOfferPriorityWindows = true;
    }

    /** A forced coin flip, die roll or pick nothing asked for means the test decided something else than it meant to. */
    @AfterEach
    void assertForcedResultsUsed() {
        if (harness == null) return;
        harness.assertForcedResultsUsed();
    }

    /**
     * No test may end with a stack entry parked in {@code GameData.pendingEffectResolutionEntry}
     * while nothing is left to resume it. Effect resolution parks the entry when a handler begins
     * an interaction mid-resolution; the completing handler must resume it via
     * {@code InputCompletionService}. A dangling park silently drops the spell's remaining effects
     * and — because {@code deferPlayerLossCheck} only clears when a resolution unwinds unparked —
     * permanently suppresses the 0-life state-based action, so no player can ever lose again.
     *
     * <p>Only the AI fuzzer caught this class of bug before, and only by chance: it took a game
     * where every spell cast from Improvisation Capstone happened to need no target choice. This
     * runs the same invariant deterministically on every card test. A test that legitimately ends
     * at a prompt is skipped — the parked entry is exactly what answering it will resume.
     * Suspended subgame parents are also resumable; the invariant still checks the active frame.
     */
    @AfterEach
    void assertNoDanglingEffectResolutionPark() {
        if (gd == null) return;
        for (GameData frame : gd.session.frames()) {
            if (frame.waitingForSubgame && gd.session.active() != frame) continue;
            assertNoDanglingEffectResolutionPark(frame);
        }
    }

    private void assertNoDanglingEffectResolutionPark(GameData frame) {
        if (frame.status == GameStatus.FINISHED) {
            return;
        }
        if (frame.interaction.isAwaitingInput() || !frame.pendingInteractions.isEmpty()) {
            return;
        }
        StackEntry parked = frame.pendingEffectResolutionEntry;
        if (parked != null) {
            Card card = parked.getCard();
            throw new AssertionError("Test ended with '" + (card != null ? card.getName() : "<no card>")
                    + "' parked mid-resolution but no interaction is active or queued to resume it."
                    + " End the completing handler through InputCompletionService"
                    + " (finish).");
        }
    }

    /**
     * Gives {@code player} a way to make mana for the rest of the game that touches no zone or index a test reads (the
     * life-for-{C} permission Channel grants). A "you may pay" is asked only of a player who could possibly pay
     * ({@code ResolutionCostPaymentService.couldPossiblyPay}), so a test that adds the payment's mana while the question is
     * open, or answers it without the mana, gives the payer this first.
     */
    protected void giveManaSource(Player player) {
        gd.addFloatingEffect(FloatingContinuousEffect.onPlayer("Test mana source", null, player.getId(),
                new MayPayLifeForColorlessManaEffect(), player.getId(), Duration.PERMANENT));
    }

    /**
     * Answers an "unless" whose ransom is asked one alternative at a time, in Oracle order ("Sacrifice a nonland
     * permanent?", then "Discard a card?"): {@code payer} declines each question until the one starting with
     * {@code action}, which they accept; with {@code action} {@code null} they decline every one (not paying).
     */
    /**
     * Answers the pick of a ransom {@code payer} accepted to pay when the permanents it takes are all the candidates (one
     * creature for "put a -1/-1 counter on a creature", exactly two Swamps for "sacrifice two Swamps"): the shared prompt
     * still asks it. The one permanent a sacrifice could take is taken unasked (CR 608.2d), so with no such pick open
     * nothing is answered.
     */
    protected void answerForcedPick(Player payer) {
        PendingInteraction.PermanentChoice single = gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        if (single != null && payer.getId().equals(single.playerId()) && single.validPermanentIds().size() == 1) {
            harness.handlePermanentChosen(payer, single.validPermanentIds().getFirst());
            return;
        }
        PendingInteraction.MultiPermanentChoice multi =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        if (multi != null && payer.getId().equals(multi.playerId()) && multi.validIds().size() == multi.maxCount()) {
            harness.handleMultiplePermanentsChosen(payer, multi.validIds());
            return;
        }
        if (single != null && payer.getId().equals(single.playerId())
                || multi != null && payer.getId().equals(multi.playerId())) {
            throw new IllegalStateException(payer.getUsername() + " is asked a pick with more than one possible answer");
        }
    }

    protected void payUnlessAlternative(Player payer, String action) {
        PendingInteraction.ColorChoice list = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        if (list != null && payer.getId().equals(list.playerId())
                && list.context() instanceof ChoiceContext.RansomChoice) {
            List<String> labels = harness.optionLabels(payer);
            harness.handleListChoice(payer, action == null ? labels.getLast() : labels.stream()
                    .filter(label -> label.startsWith(action)).findFirst()
                    .orElseThrow(() -> new IllegalStateException(payer.getUsername() + " wasn't asked to " + action)));
            return;
        }
        PendingInteraction.MayAbilityChoice asked;
        while ((asked = gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)) != null
                && payer.getId().equals(asked.playerId())) {
            boolean accept = action != null && harness.promptText(payer).startsWith(action);
            harness.handleMayAbilityChosen(payer, accept);
            if (accept) {
                return;
            }
        }
        if (action != null) {
            throw new IllegalStateException(payer.getUsername() + " wasn't asked to " + action);
        }
    }

    /** See {@link BlockFixtures#blockAttackerAt}. */
    protected void blockAttackerAt(Permanent blocker, int attackerIndex) {
        BlockFixtures.blockAttackerAt(gd, blocker, attackerIndex);
    }

    /** See {@link BlockFixtures#blockedPositions}. */
    protected List<Integer> blockedPositions(Permanent blocker) {
        return BlockFixtures.blockedPositions(gd, blocker);
    }

    /** {@code card} on {@code player}'s battlefield, controlled since before this turn: it may attack and use {T} abilities. */
    protected Permanent addCreatureReady(Player player, Card card) {
        Permanent perm = harness.addToBattlefieldAndReturn(player, card);
        perm.setSummoningSick(false);
        return perm;
    }

    /** Where {@code permanent} is on {@link #player1}'s battlefield, as the activation and attack messages name it. */
    protected int battlefieldIndex(Permanent permanent) {
        return battlefieldIndex(player1, permanent);
    }

    /** Where {@code permanent} is on {@code player}'s battlefield; -1 if that player doesn't control it. */
    protected int battlefieldIndex(Player player, Permanent permanent) {
        return gd.playerBattlefields.get(player.getId()).indexOf(permanent);
    }

    /** The power and toughness {@code permanent} has now, with everything that applies to it. */
    protected void assertPowerToughness(Permanent permanent, int power, int toughness) {
        assertThat(gqs.getEffectivePower(gd, permanent)).isEqualTo(power);
        assertThat(gqs.getEffectiveToughness(gd, permanent)).isEqualTo(toughness);
    }

    /** {@code player} draws a card as an effect has them draw; what that triggers waits for the next priority pass. */
    protected void drawCard(Player player) {
        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCard(gd, player.getId()));
    }

    /** {@code card} on {@code player}'s battlefield, ready, face down as a 2/2 creature with no name (CR 708.2). */
    protected Permanent faceDown(Player player, Card card) {
        Permanent permanent = addCreatureReady(player, card);
        permanent.setFaceDown(2, 2, Set.of(CardType.CREATURE));
        return permanent;
    }

    /** The connection of {@code player}, which records every message that player is sent. */
    protected FakeConnection connectionOf(Player player) {
        return player == player1 ? harness.getConn1() : harness.getConn2();
    }

    /**
     * Has {@code searcher} find the first card their library search offers, and nothing more where they may stop, and
     * returns it. The search is over then, and the card is where the effect puts it.
     */
    protected Card takeFirstOffered(Player searcher) {
        Card found = librarySearch().params().cards().getFirst();
        harness.handleCardChosen(searcher, 0);
        while (librarySearch() != null) {
            harness.handleCardChosen(searcher, librarySearch().params().canFailToFind() ? -1 : 0);
        }
        return found;
    }

    private PendingInteraction.LibrarySearch librarySearch() {
        return gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
    }

    /**
     * Nothing {@code viewer} is sent, including the game state and log view a fresh publish sends them, and no log line
     * as every player may read it, names any of {@code cards}: a face-down object's identity never reaches a player
     * who may not look at it (CR 708.5).
     */
    protected void assertHiddenFrom(Player viewer, Card... cards) {
        harness.publishState();
        List<String> log = gd.gameLog.stream().map(GameLogEntry::plainText).toList();
        for (Card card : cards) {
            assertThat(log).noneMatch(line -> line.contains(card.getName()));
            assertThat(connectionOf(viewer).getSentMessages()).isNotEmpty()
                    .noneMatch(message -> message.contains(card.getName()));
        }
    }

    /**
     * Makes {@code permanent} a creature until end of turn, keeping its printed power and toughness, as a resolved
     * animation would (crew): a floating effect that adds the creature type.
     */
    protected void animateUntilEndOfTurn(Permanent permanent) {
        gd.addFloatingEffect(FloatingContinuousEffect.onPermanent("test", null, null,
                new GrantCardTypeEffect(CardType.CREATURE, Subjects.target()), permanent.getId(),
                Duration.UNTIL_END_OF_TURN));
    }

    /**
     * Makes {@code permanent} a {@code power}/{@code toughness} creature until end of turn, as a resolved animation
     * would: floating effects that add the creature type and set its base power and toughness.
     */
    protected void animateUntilEndOfTurn(Permanent permanent, int power, int toughness) {
        animateUntilEndOfTurn(permanent);
        gd.addFloatingEffect(FloatingContinuousEffect.onPermanent("test", null, null,
                new SetBasePowerToughnessEffect(power, toughness), permanent.getId(), Duration.UNTIL_END_OF_TURN));
    }

    /**
     * Gives {@code permanent} {@code subtype} until end of turn as a resolved effect would: a floating layer-4
     * effect. An {@code overriding} grant is "becomes a [type]" (it replaces the permanent's other types of that
     * kind), otherwise the subtype is added in addition to its other types.
     */
    protected void grantSubtypeUntilEndOfTurn(Permanent permanent, CardSubtype subtype, boolean overriding) {
        gd.addFloatingEffect(FloatingContinuousEffect.onPermanent("test", null, null,
                new GrantSubtypeEffect(subtype, Subjects.target(), overriding), permanent.getId(),
                Duration.UNTIL_END_OF_TURN));
    }

    /** Makes {@code permanent} also {@code type} until end of turn, as a resolved effect would. */
    protected void grantCardTypeUntilEndOfTurn(Permanent permanent, CardType type) {
        gd.addFloatingEffect(FloatingContinuousEffect.onPermanent("test", null, null,
                new GrantCardTypeEffect(type, Subjects.target()), permanent.getId(), Duration.UNTIL_END_OF_TURN));
    }

    /** Makes {@code permanent} lose all creature types until end of turn, as a resolved effect would. */
    protected void loseAllCreatureTypesUntilEndOfTurn(Permanent permanent) {
        gd.addFloatingEffect(FloatingContinuousEffect.onPermanent("test", null, null,
                new LoseAllCreatureTypesEffect(Subjects.target()), permanent.getId(), Duration.UNTIL_END_OF_TURN));
    }

    /**
     * The first permanent {@code player} controls with this name.
     *
     * @throws java.util.NoSuchElementException if they control no such permanent
     */
    protected Permanent findPermanent(Player player, String name) {
        return gd.playerBattlefields.get(player.getId()).stream()
                .filter(p -> p.getCard().getName().equals(name))
                .findFirst().orElseThrow();
    }

    /** Every permanent {@code player} controls with this name, in battlefield order. */
    protected List<Permanent> findPermanents(Player player, String name) {
        return gd.playerBattlefields.get(player.getId()).stream()
                .filter(p -> p.getCard().getName().equals(name))
                .toList();
    }

    /** How many permanents named {@code name} {@code player} controls. */
    protected long countPermanents(Player player, String name) {
        return findPermanents(player, name).size();
    }

    /** The cards that were granted {@code ability} for a while and still have it. */
    protected Set<UUID> grantedCards(GrantedCardAbilityEffect.Ability ability) {
        Set<UUID> cards = new LinkedHashSet<>();
        for (FloatingContinuousEffect fe : gd.floatingEffectsOfTypes(GrantedCardAbilityEffect.class)) {
            if (((GrantedCardAbilityEffect) fe.effect()).ability() == ability && fe.affectedCardId() != null) {
                cards.add(fe.affectedCardId());
            }
        }
        return cards;
    }

    /** The player each card in a graveyard may be played by, from the "play this card" grants on the cards. */
    protected java.util.Map<UUID, UUID> graveyardPlayPermissionsByCard() {
        java.util.Map<UUID, UUID> permissions = new java.util.LinkedHashMap<>();
        for (FloatingContinuousEffect fe : gd.floatingEffectsOfTypes(GameData.GraveyardCardPlayGrant.class)) {
            permissions.put(fe.affectedCardId(), ((GameData.GraveyardCardPlayGrant) fe.effect()).playerId());
        }
        return permissions;
    }

    /** The newest permission to cast each card from a graveyard, from the permission effects on the cards. */
    protected java.util.Map<UUID, GameData.GraveyardCardCastPermission> graveyardCastPermissionsByCard() {
        java.util.Map<UUID, GameData.GraveyardCardCastPermission> permissions = new java.util.LinkedHashMap<>();
        for (FloatingContinuousEffect fe : gd.floatingEffectsOfTypes(GameData.GraveyardCardCastPermission.class)) {
            permissions.put(fe.affectedCardId(), (GameData.GraveyardCardCastPermission) fe.effect());
        }
        return permissions;
    }

    /** Lets {@code playerId} play the card {@code cardId} from the graveyard until end of turn. */
    protected void grantGraveyardPlay(UUID cardId, UUID playerId) {
        gd.addFloatingEffect(FloatingContinuousEffect.onCard("Test", null, playerId,
                new GameData.GraveyardCardPlayGrant(playerId, false), cardId, Zone.GRAVEYARD, Duration.UNTIL_END_OF_TURN));
    }

    /**
     * Exiles {@code card}, owned by {@code player}, and lets that player play it from exile for the rest of the game,
     * as "you may play that card" does; returns the card.
     */
    protected <C extends Card> C exileWithPlayPermission(Player player, C card) {
        gd.addToExile(player.getId(), card);
        gd.grantExilePlayPermission(card.getId(), player.getId(), Duration.PERMANENT);
        return card;
    }

    /**
     * How many "when you next cast or activate ... this turn" delayed triggered abilities {@code player} controls that
     * haven't triggered yet.
     */
    protected long pendingNextAbilityCount(Player player) {
        return harness.getGameData().temporaryGlobalTriggeredAbilities.stream()
                .filter(delayed -> delayed.next() && delayed.controllerId().equals(player.getId()))
                .count();
    }

    /**
     * Whether {@code entry} is a triggered ability that copies the spell it triggered on ("copy that spell"), that
     * spell named {@code spellName} ({@code null} for any spell).
     */
    protected boolean copiesSpell(StackEntry entry, String spellName) {
        return entry.getEntryType() == StackEntryType.TRIGGERED_ABILITY
                && entry.getEffectsToResolve().stream().anyMatch(effect -> effect instanceof CopyTriggeringSpellEffect
                || effect instanceof CopySpellOrAbilityEffect)
                && entry.getTriggeringCardSnapshot() != null
                && (spellName == null || entry.getTriggeringCardSnapshot().getName().equals(spellName));
    }

    /** Makes it {@link #player1}'s precombat main phase; see {@link #prepareMainPhase(Player)}. */
    protected void prepareMainPhase() {
        prepareMainPhase(player1);
    }

    /**
     * Makes it {@code activePlayer}'s precombat main phase and gives them priority, without playing the steps before it:
     * nothing untaps, triggers or is drawn.
     */
    protected void prepareMainPhase(Player activePlayer) {
        harness.forceActivePlayer(activePlayer);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
    }

    /**
     * Begins a turn of {@code activePlayer} at their untap step, in which their permanents untap, and goes on to their
     * upkeep: what triggers there is on the stack or asks its question, and nothing of it has resolved. The turn before
     * is not ended: "until end of turn" effects, damage, the turn number and the "this turn" records stay. For a turn
     * that really is the next one use {@link #advanceToNextTurnUpkeep()}.
     */
    protected void advanceToUpkeep(Player activePlayer) {
        if (!activePlayer.getId().equals(gd.activePlayerId)) {
            harness.beginLaterTurn();
        }
        harness.performUntapStep(activePlayer);
        harness.forceStep(TurnStep.UNTAP);
        harness.clearPriorityPassed();
        harness.passUntilWithNoAttackers(activePlayer, TurnStep.UPKEEP);
    }

    /** As {@link #advanceToUpkeepAndResolve(Player)}, for {@link #player1}. */
    protected void advanceToUpkeepAndResolve() {
        advanceToUpkeepAndResolve(player1);
    }

    /** As {@link #advanceToUpkeep(Player)}, and resolves what triggered. The game is still in the upkeep then. */
    protected void advanceToUpkeepAndResolve(Player activePlayer) {
        advanceToUpkeep(activePlayer);
        resolveAllTriggersInStep();
    }

    /**
     * Ends the turn and goes on to the upkeep of the next one, which is played for real: the end step with its triggers
     * resolved (from the postcombat main phase if the game is not in the end step yet, the steps before are skipped),
     * the cleanup step, in which damage wears off and "until end of turn" effects end, and the untap step of the player
     * whose turn begins, an extra turn or else the next player's. Their creatures are no longer summoning sick, and
     * the turn number and the "this turn" records are new. What triggers in the upkeep is on the stack, and nothing of
     * it has resolved. Fails when a player is asked something on the way, such as to discard down to their hand size:
     * {@link #emptyBothHands()} first.
     */
    protected void advanceToNextTurnUpkeep() {
        leaveTurn();
        harness.passUntil(TurnStep.UPKEEP);
    }

    /** As {@link #advanceToNextTurnUpkeep()}, where {@code activePlayer}'s turn is the one that ends. */
    protected void advanceToNextTurnUpkeep(Player activePlayer) {
        advanceToNextTurn(activePlayer, TurnStep.UPKEEP);
    }

    /**
     * As {@link #advanceToNextTurnUpkeep(Player)}, up to {@code step} of the next turn. The game stops in the
     * {@link TurnStep#UNTAP} step only while it asks that player what to untap; otherwise it would go on past it, and
     * {@link #advanceToNextTurnUpkeep(Player)} is the way to look at what has untapped.
     */
    protected void advanceToNextTurn(Player activePlayer, TurnStep step) {
        makeTurnOf(activePlayer);
        leaveTurn();
        harness.passUntil(step);
    }

    /**
     * As {@link #advanceToNextTurnUpkeep()}, and goes on to the precombat main phase of the turn: what triggered in the
     * upkeep and the draw step has resolved, and the player has drawn.
     */
    protected void advanceToNextTurnMain() {
        leaveTurn();
        harness.passUntil(TurnStep.PRECOMBAT_MAIN);
    }

    /** As {@link #advanceToNextTurnMain()}, where {@code activePlayer}'s turn is the one that ends. */
    protected void advanceToNextTurnMain(Player activePlayer) {
        advanceToNextTurn(activePlayer, TurnStep.PRECOMBAT_MAIN);
    }

    /**
     * As {@link #advanceToNextTurnUpkeep(Player)}, for a permanent of the next player that they may choose not to untap:
     * {@code untap} is their answer. Stops at the next question, or else in the upkeep.
     */
    protected void advanceToNextTurnAnsweringUntap(Player activePlayer, boolean untap) {
        makeTurnOf(activePlayer);
        leaveTurn();
        harness.withAutoStop(TurnStep.UPKEEP, () -> {
            harness.passUntil(TurnStep.UNTAP);
            harness.handleMayAbilityChosen(player1.getId().equals(gd.activePlayerId) ? player1 : player2, untap);
        });
    }

    /** Takes every card out of both hands, so that no one has to discard in the cleanup step of a turn that ends. */
    protected void emptyBothHands() {
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
    }

    private void makeTurnOf(Player activePlayer) {
        if (!activePlayer.getId().equals(gd.activePlayerId)) {
            harness.beginLaterTurn();
            harness.forceActivePlayer(activePlayer);
            harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        }
    }

    /** Takes the game to the end of the turn, where passing on ends it. */
    private void leaveTurn() {
        leaveCombatDeclaration();
        if (gd.currentStep != TurnStep.END_STEP && gd.currentStep != TurnStep.CLEANUP) {
            harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        }
        harness.clearPriorityPassed();
    }

    /** Advances to {@link #player1}'s draw step; see {@link #advanceToDrawStep(Player)}. */
    protected void advanceToDrawStep() {
        advanceToDrawStep(player1);
    }

    /**
     * Goes from {@code activePlayer}'s upkeep, forced without an untap step, to their draw step: the card for the turn
     * is drawn. It is never the game's first turn, in which the starting player draws nothing. What triggers there is
     * on the stack, and nothing of it has resolved.
     */
    protected void advanceToDrawStep(Player activePlayer) {
        gd.turnNumber = Math.max(gd.turnNumber, 2);
        advanceFrom(TurnStep.UPKEEP, activePlayer, TurnStep.DRAW);
    }

    /** Advances to {@link #player1}'s precombat main phase; see {@link #advanceToPrecombatMain(Player)}. */
    protected void advanceToPrecombatMain() {
        advanceToPrecombatMain(player1);
    }

    /**
     * Goes from {@code activePlayer}'s draw step, forced without a draw, to their precombat main phase: their Sagas get
     * a lore counter. The chapter ability, and whatever else triggers there, is on the stack or asks its question, and
     * nothing of it has resolved. To only put the game in a main phase, use {@link #prepareMainPhase(Player)}.
     */
    protected void advanceToPrecombatMain(Player activePlayer) {
        advanceFrom(TurnStep.DRAW, activePlayer, TurnStep.PRECOMBAT_MAIN);
    }

    /** As {@link #advanceToPrecombatMainAndResolve(Player)}, for {@link #player1}. */
    protected void advanceToPrecombatMainAndResolve() {
        advanceToPrecombatMainAndResolve(player1);
    }

    /** As {@link #advanceToPrecombatMain(Player)}, and resolves what triggered. The game is still in that phase then. */
    protected void advanceToPrecombatMainAndResolve(Player activePlayer) {
        advanceToPrecombatMain(activePlayer);
        resolveAllTriggersInStep();
    }

    /** Advances to {@link #player1}'s beginning of combat; see {@link #advanceToBeginningOfCombat(Player)}. */
    protected void advanceToBeginningOfCombat() {
        advanceToBeginningOfCombat(player1);
    }

    /**
     * Goes from {@code activePlayer}'s precombat main phase, forced without the steps before it, to their beginning of
     * combat step. What triggers there is on the stack or asks its question, and nothing of it has resolved.
     */
    protected void advanceToBeginningOfCombat(Player activePlayer) {
        advanceFrom(TurnStep.PRECOMBAT_MAIN, activePlayer, TurnStep.BEGINNING_OF_COMBAT);
    }

    /** As {@link #advanceToBeginningOfCombatAndResolve(Player)}, for {@link #player1}. */
    protected void advanceToBeginningOfCombatAndResolve() {
        advanceToBeginningOfCombatAndResolve(player1);
    }

    /** As {@link #advanceToBeginningOfCombat(Player)}, and resolves what triggered. The game is still in that step then. */
    protected void advanceToBeginningOfCombatAndResolve(Player activePlayer) {
        advanceToBeginningOfCombat(activePlayer);
        resolveAllTriggersInStep();
    }

    /** Advances to {@link #player1}'s postcombat main phase; see {@link #advanceToPostcombatMain(Player)}. */
    protected void advanceToPostcombatMain() {
        advanceToPostcombatMain(player1);
    }

    /**
     * Goes from {@code activePlayer}'s end of combat step, forced without the combat before it, to their postcombat main
     * phase. What triggers there is on the stack or asks its question, and nothing of it has resolved.
     */
    protected void advanceToPostcombatMain(Player activePlayer) {
        advanceFrom(TurnStep.END_OF_COMBAT, activePlayer, TurnStep.POSTCOMBAT_MAIN);
    }

    /** Advances to {@link #player1}'s end step; see {@link #advanceToEndStep(Player)}. */
    protected void advanceToEndStep() {
        advanceToEndStep(player1);
    }

    /**
     * Goes from {@code activePlayer}'s postcombat main phase, forced without the steps before it, to their end step.
     * What triggers there is on the stack or asks its question, and nothing of it has resolved.
     */
    protected void advanceToEndStep(Player activePlayer) {
        advanceFrom(TurnStep.POSTCOMBAT_MAIN, activePlayer, TurnStep.END_STEP);
    }

    /** Forces {@code from} and passes on to {@code to}. An attack declaration that is still open is left with its step. */
    private void advanceFrom(TurnStep from, Player activePlayer, TurnStep to) {
        leaveCombatDeclaration();
        harness.forceActivePlayer(activePlayer);
        harness.forceStep(from);
        harness.clearPriorityPassed();
        harness.passUntil(activePlayer, to);
    }

    private void leaveCombatDeclaration() {
        if (gd.interaction.activeInteraction() instanceof PendingInteraction.AttackerDeclaration
                || gd.interaction.activeInteraction() instanceof PendingInteraction.BlockerDeclaration) {
            gd.interaction.clearAwaitingInput();
        }
    }

    /** Advances to {@link #player1}'s end step and stays there; see {@link #advanceToEndStepAndResolve(Player)}. */
    protected void advanceToEndStepAndResolve() {
        advanceToEndStepAndResolve(player1);
    }

    /**
     * As {@link #advanceToEndStep(Player)}, and resolves what triggered. The game is still in the end step then: "until
     * end of turn" has not ended, and nobody has discarded to their hand size.
     */
    protected void advanceToEndStepAndResolve(Player activePlayer) {
        advanceToEndStep(activePlayer);
        resolveAllTriggersInStep();
    }

    /**
     * Declares the battlefield permanents at {@code attackerIndices} as attackers for {@code player},
     * forcing the active player and combat step first so the declaration is legal. The player controlling
     * {@code player} sends it when another player does ({@link GameTestHarness#senderFor}).
     */
    protected void declareAttackers(Player player, List<Integer> attackerIndices) {
        declareAttackers(player, attackerIndices, null);
    }

    /**
     * As {@link #declareAttackers(Player, List)}, with what each attacker attacks: {@code attackTargets} gives the id of
     * a player or permanent by the attacker's index, and may be {@code null}.
     */
    protected void declareAttackers(Player player, List<Integer> attackerIndices, Map<Integer, UUID> attackTargets) {
        prepareDeclareAttackers(player);
        gs.declareAttackers(gd, harness.senderFor(player), attackerIndices, attackTargets, null);
    }

    /**
     * Puts the game in {@link #player1}'s declare-attackers step with attacker input open, so a test can call
     * {@code gs.declareAttackers(...)} directly.
     */
    protected void prepareDeclareAttackers() {
        prepareDeclareAttackers(player1);
    }

    /** As {@link #prepareDeclareAttackers()}, for a combat where {@code activePlayer} attacks. */
    protected void prepareDeclareAttackers(Player activePlayer) {
        harness.forceActivePlayer(activePlayer);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.beginAttackerDeclarationInput();
    }

    /** Declares attackers for {@link #player1}, the usual attacker in card tests. */
    protected void declareAttackers(List<Integer> attackerIndices) {
        declareAttackers(player1, attackerIndices);
    }

    /** Declares attackers without letting auto-pass finish combat before block validation. */
    protected void declareAttackersAndPrepareBlockers(Player activePlayer, List<Integer> attackerIndices) {
        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS,
                () -> declareAttackers(activePlayer, attackerIndices));
        prepareDeclareBlockers(activePlayer);
    }

    protected void declareAttackersAndPrepareBlockers(List<Integer> attackerIndices) {
        declareAttackersAndPrepareBlockers(player1, attackerIndices);
    }

    /**
     * Advances from declare-blockers through combat damage with neither player responding. Note that
     * this resolves the damage itself but not any ability it triggers — pass priority again for that.
     *
     * <p>Does nothing while a player is being asked something. Declaring attackers auto-passes
     * through the damage step when the defender has no possible blocker, and it stops mid-step if a
     * combat-damage trigger prompts its controller; rewinding to declare blockers there would deal
     * combat damage a second time once the prompt is answered.</p>
     */
    protected void resolveCombat(Player activePlayer) {
        if (gd.interaction.isAwaitingInput()) {
            return;
        }
        if (gd.currentStep.ordinal() > TurnStep.DECLARE_BLOCKERS.ordinal()) {
            return;
        }
        harness.forceActivePlayer(activePlayer);
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        harness.clearPriorityPassed();
        harness.passBothPriorities();
    }

    /**
     * {@code chooser} is asked whose damage a prevention shield prevents, because several sources would deal more than
     * it can prevent at the same time (CR 615.7), and has as much of the first sources' damage prevented as possible.
     */
    protected void preventFirstSourcesDamage(Player chooser) {
        PendingInteraction.ColorChoice choice = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(choice).as("a choice of whose damage is prevented").isNotNull();
        while (choice != null) {
            assertThat(choice.playerId()).isEqualTo(chooser.getId());
            assertThat(choice.context()).isInstanceOfSatisfying(ChoiceContext.ReplacementEffectOrder.class,
                    order -> assertThat(order.options()).allMatch(
                            option -> option.kind() == ReplacementOption.Kind.DIVISION));
            harness.handleListChoice(chooser, choice.keys().getFirst());
            choice = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        }
    }

    /** Resolves combat with {@link #player1} attacking. */
    protected void resolveCombat() {
        resolveCombat(player1);
    }

    /**
     * Puts the game in the declare-blockers step with blocker input open, so a test can call
     * {@code gs.declareBlockers(...)} directly.
     */
    protected void prepareDeclareBlockers() {
        prepareDeclareBlockers(player1);
    }

    /**
     * {@link #player2} blocks {@link #player1}'s {@code attacker} with {@code blocker}. Blocker input must be open
     * ({@link #prepareDeclareBlockers()}); combat then goes on through the damage unless something stops it.
     */
    protected void declareBlock(Permanent blocker, Permanent attacker) {
        gs.declareBlockers(gd, player2, List.of(
                new BlockerAssignment(battlefieldIndex(player2, blocker), battlefieldIndex(player1, attacker))));
    }

    /** As {@link #prepareDeclareBlockers()}, for combats where {@code activePlayer} is the attacker. */
    protected void prepareDeclareBlockers(Player activePlayer) {
        harness.forceActivePlayer(activePlayer);
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        harness.clearPriorityPassed();
        harness.beginBlockerDeclarationInput();
    }

    /**
     * Makes {@code controller} control {@code permanent} while {@code owner} owns it, backed by a
     * permanent control effect so the engine's control recomputation keeps it there. Only
     * recording the owner in {@link GameData#stolenCreatures} would let the next recomputation
     * hand the permanent back to its owner. A permanent {@code controller} has already keeps its place.
     */
    protected void setOwnerAndController(Permanent permanent, Player owner, Player controller) {
        if (!gd.playerBattlefields.get(controller.getId()).contains(permanent)) {
            gd.playerBattlefields.values().forEach(battlefield -> battlefield.remove(permanent));
            gd.playerBattlefields.get(controller.getId()).add(permanent);
        }
        gd.stolenCreatures.put(permanent.getId(), owner.getId());
        gd.addFloatingEffect(new FloatingContinuousEffect(
                UUID.randomUUID(), "Control setup", null, controller.getId(),
                new GainControlOfTargetEffect(Duration.PERMANENT),
                permanent.getId(), null, null, Duration.PERMANENT, 0));
    }

    /** Passes priority until the stack is empty, a trigger asks for player input, or the game ends. */
    protected void resolveAllTriggers() {
        while (gd.status != GameStatus.FINISHED
                && !gd.interaction.isAwaitingInput()
                && (!gd.stack.isEmpty() || !gd.pendingManaAbilityTriggers.isEmpty())) {
            harness.passBothPriorities();
        }
    }

    /**
     * As {@link #resolveAllTriggers()}, and stays in the current step. Without this the game passes on by itself once the
     * stack is empty and nobody can act, into the next turn if need be.
     */
    protected void resolveAllTriggersInStep() {
        harness.withAutoStop(gd.currentStep, this::resolveAllTriggers);
    }

    /**
     * Answers a "choose up to" card prompt of {@code player} with the offered cards at {@code positions} in the order
     * offered; with no position, with none of them.
     */
    protected void chooseOfferedCards(Player player, int... positions) {
        var choice = gd.interaction.activeInteraction(com.github.laxika.magicalvibes.model.PendingInteraction.MultiGraveyardChoice.class);
        if (choice == null) {
            throw new IllegalStateException("No card choice is offered");
        }
        harness.handleMultipleCardsChosen(player,
                java.util.Arrays.stream(positions).mapToObj(position -> choice.cards().get(position).getId()).toList());
    }

    protected boolean gameLogContains(String substring) {
        return gd.gameLog.stream().anyMatch(entry -> entry.plainText().contains(substring));
    }

    protected boolean gameLogContains(GameData data, String substring) {
        return data.gameLog.stream().anyMatch(entry -> entry.plainText().contains(substring));
    }

    /** The players a floating effect of any of {@code types} applies to right now. */
    @SafeVarargs
    protected final Set<UUID> playersAffectedBy(Class<? extends CardEffect>... types) {
        Set<UUID> affected = new LinkedHashSet<>();
        for (UUID playerId : gd.orderedPlayerIds) {
            if (gd.hasFloatingEffectOnPlayer(playerId, types)) {
                affected.add(playerId);
            }
        }
        return affected;
    }

    /** The players a resolved "can't cast spells" effect (any duration, or Sen Triplets') stops casting every spell. */
    protected Set<UUID> silencedPlayers() {
        Set<UUID> silenced = new LinkedHashSet<>(playersAffectedBy(SenTripletsUpkeepEffect.class));
        for (UUID playerId : gd.orderedPlayerIds) {
            if (gd.restrictionsOnPlayer(playerId).stream().anyMatch(PlayerRestriction::stopsEverySpell)) {
                silenced.add(playerId);
            }
        }
        return silenced;
    }

    /** The players a resolved {@code PlayerRestrictionEffect} of {@code kind} applies to right now. */
    protected Set<UUID> playersRestrictedFrom(PlayerRestriction.Kind kind) {
        Set<UUID> restricted = new LinkedHashSet<>();
        for (UUID playerId : gd.orderedPlayerIds) {
            if (gd.isRestricted(playerId, kind)) {
                restricted.add(playerId);
            }
        }
        return restricted;
    }
}
