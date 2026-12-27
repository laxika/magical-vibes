package com.github.laxika.magicalvibes.ai;

import com.github.laxika.magicalvibes.cards.CardCatalog;
import com.github.laxika.magicalvibes.cards.CardPrinting;
import com.github.laxika.magicalvibes.cards.CardSet;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.EffectResolution;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameStatus;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsFromGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.service.GameActionException;
import com.github.laxika.magicalvibes.service.target.TargetLegalityService;
import com.github.laxika.magicalvibes.testutil.GameTestHarness;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.UUID;

import static org.assertj.core.api.Assertions.fail;

/**
 * Per-card scenario fuzz: given a target card, set up a randomized board state,
 * put the card in hand, pick a random legal target, cast it, and let it resolve.
 * Assertion is "no exception thrown + simple invariants hold".
 *
 * <p>Unlike {@link RandomAiFuzzTest} this skips turn progression entirely — each
 * iteration is a single cast + resolve, the players' {@link RandomAiDecisionEngine}s answering
 * whatever is asked meanwhile. Each side of the battlefield is stuffed
 * with 30–50 random permanents plus up to {@value #AURA_MAX_PER_SIDE} auras
 * attached to same-side permanents, and graveyards are seeded with up to
 * {@value #GRAVEYARD_MAX_PER_SIDE} random instants/sorceries so graveyard
 * interactions have material. Cards with features this fuzzer doesn't model yet
 * (X costs, modal spells, multi-target, damage distribution, sacrifice costs,
 * graveyard-exile costs, spell targets) are skipped. How each iteration ended is counted by
 * {@link Outcome}, and a card no iteration tested is named with the reason.</p>
 *
 * <p>System properties:
 * <ul>
 *   <li>{@code -DrunScenarioFuzz=true} — required to enable the test</li>
 *   <li>{@code -DscenarioCard=Name} — restrict to matching card name or class, several separated by ";"
 *       (optional; default: all)</li>
 *   <li>{@code -DscenarioIterations=N} — iterations per printing (default: 100)</li>
 *   <li>{@code -DscenarioSeed=X} — fixed seed across all iterations, for reproducing failures</li>
 * </ul>
 *
 * <p>If none of {@code scenarioCard}, {@code scenarioIterations}, or {@code scenarioSeed}
 * is set, the test loops forever (until a failure or external interrupt). Setting any of
 * them runs exactly one pass as configured.</p>
 */
@Tag("scryfall")
@EnabledIfSystemProperty(named = "runScenarioFuzz", matches = "true")
class SingleCardScenarioFuzzTest {

    private static final int DEFAULT_ITERATIONS = 100;
    private static final int JUNK_MIN_PER_SIDE = 30;
    private static final int JUNK_MAX_PER_SIDE = 50;
    private static final int AURA_MAX_PER_SIDE = 6;
    private static final int GRAVEYARD_MAX_PER_SIDE = 10;
    private static final int MANA_PER_COLOR = 30;
    private static final int STACK_RESOLVE_STEPS = 500;
    private static final int STACK_INVARIANT_CAP = 200;
    private static final int MAX_QUESTIONS = 200;

    /** How one iteration ended. */
    private enum Outcome {
        /** The spell was cast and everything it put on the stack resolved. */
        EXECUTED,
        /** The card needs something this fuzzer doesn't model. */
        UNSUPPORTED,
        /** Nothing on the board was a legal target. */
        NO_TARGET,
        /** The engine refused the cast. */
        REFUSED,
        /** More than {@link #MAX_QUESTIONS} questions were asked. */
        TOO_MANY_QUESTIONS
    }

    /** An iteration's outcome, with what the engine said to a cast it refused. */
    private record Result(Outcome outcome, String reason) {
        private static Result of(Outcome outcome) {
            return new Result(outcome, null);
        }
    }

    /** What became of one card's iterations. */
    private static final class Tally {
        private final Map<Outcome, Integer> outcomes = new EnumMap<>(Outcome.class);
        private String lastRefusal;

        private void add(Result result) {
            outcomes.merge(result.outcome(), 1, Integer::sum);
            if (result.reason() != null) {
                lastRefusal = result.reason();
            }
        }

        private boolean tested() {
            return outcomes.containsKey(Outcome.EXECUTED);
        }

        @Override
        public String toString() {
            return outcomes + (tested() || lastRefusal == null ? "" : " last refusal: " + lastRefusal);
        }
    }

    private static List<CardPrinting> permanentPool;
    private static List<CardPrinting> auraPool;
    private static List<CardPrinting> spellPool;

    @Test
    @DisplayName("Casting and resolving a card on random boards throws nothing and keeps the board consistent")
    void scenarioFuzz() {
        String cardFilter = System.getProperty("scenarioCard");
        Integer iterationsOverride = Integer.getInteger("scenarioIterations");
        Long fixedSeed = Long.getLong("scenarioSeed");
        boolean loopForever = cardFilter == null && iterationsOverride == null && fixedSeed == null;
        int iterations = iterationsOverride != null ? iterationsOverride : DEFAULT_ITERATIONS;

        // Constructing a harness boots Spring + loads Scryfall oracle data into the
        // registry. Without this warm-up, Card.getName()/hasType() return nulls.
        new GameTestHarness();
        initializePools();

        List<CardPrinting> targets = resolveTargetPrintings(cardFilter);
        if (targets.isEmpty()) {
            fail("No card printings matched filter: " + cardFilter);
        }
        System.out.printf("Scenario fuzz: %d printing(s), %d iterations each%s%n",
                targets.size(), iterations, loopForever ? " (looping until failure)" : "");

        Map<String, Tally> tallies = new TreeMap<>();
        int pass = 0;
        do {
            pass++;
            if (loopForever) {
                System.out.printf("Scenario fuzz: starting pass #%d%n", pass);
            }
            for (CardPrinting printing : targets) {
                String label = describe(printing);
                Tally tally = tallies.computeIfAbsent(label, ignored -> new Tally());
                for (int i = 1; i <= iterations; i++) {
                    long seed = fixedSeed != null ? fixedSeed : System.nanoTime();
                    try {
                        tally.add(runScenario(printing, new Random(seed)));
                    } catch (Throwable t) {
                        fail(String.format("Scenario failed: card=%s pass=%d iter=%d seed=%d cause=%s",
                                label, pass, i, seed, t), t);
                    }
                }
            }
            printReport(pass, tallies, cardFilter != null);
        } while (loopForever);
    }

    /** Prints the outcomes of all iterations so far, and those of each card that none of them tested, or of every card. */
    private void printReport(int pass, Map<String, Tally> tallies, boolean everyCard) {
        Map<Outcome, Integer> total = new EnumMap<>(Outcome.class);
        tallies.values().forEach(tally -> tally.outcomes.forEach((outcome, count) ->
                total.merge(outcome, count, Integer::sum)));
        long untested = tallies.values().stream().filter(tally -> !tally.tested()).count();
        System.out.printf("Scenario fuzz: pass #%d complete, %s, %d of %d cards never tested%n",
                pass, total, untested, tallies.size());
        tallies.forEach((label, tally) -> {
            if (everyCard || !tally.tested()) {
                System.out.printf("Scenario fuzz:   %s %s%n", label, tally);
            }
        });
    }

    // ------------------------------------------------------------------
    // One scenario
    // ------------------------------------------------------------------

    private Result runScenario(CardPrinting printing, Random rng) {
        Card card = printing.createCard();
        if (card.hasType(CardType.LAND) || card.getManaCost() == null || hasUnsupportedComplexity(card)) {
            return Result.of(Outcome.UNSUPPORTED);
        }

        GameTestHarness harness = new GameTestHarness();
        harness.skipMulligan();
        harness.clearMessages();

        Player p1 = harness.getPlayer1();
        Player p2 = harness.getPlayer2();
        GameData gd = harness.getGameData();

        populateRandomBattlefield(harness, p1, rng);
        populateRandomBattlefield(harness, p2, rng);
        populateRandomGraveyard(harness, p1, rng);
        populateRandomGraveyard(harness, p2, rng);
        harness.setLife(p1, 1 + rng.nextInt(40));
        harness.setLife(p2, 1 + rng.nextInt(40));
        giveAllMana(harness, p1);

        harness.setHand(p1, List.of(card));

        UUID targetId = null;
        if (EffectResolution.needsTarget(card) || card.isAura()) {
            targetId = pickRandomLegalTarget(harness.getTargetLegalityService(), gd, card, p1.getId(), rng);
            if (targetId == null) {
                return Result.of(Outcome.NO_TARGET);
            }
        }

        FuzzLogWatcher watcher = FuzzLogWatcher.install();
        try {
            try {
                castByType(harness, p1, card, targetId);
            } catch (GameActionException cantCast) {
                return new Result(Outcome.REFUSED, cantCast.getMessage());
            }
            boolean resolved = resolveStack(harness, List.of(randomAi(harness, p1, rng), randomAi(harness, p2, rng)));
            // What an AI's answer throws is only logged.
            List<String> failures = watcher.drainFailures();
            if (!failures.isEmpty()) {
                throw new AssertionError(String.join("\n", failures));
            }
            assertInvariants(gd);
            return Result.of(resolved ? Outcome.EXECUTED : Outcome.TOO_MANY_QUESTIONS);
        } finally {
            watcher.uninstall();
        }
    }

    private RandomAiDecisionEngine randomAi(GameTestHarness harness, Player player, Random rng) {
        harness.getGameData().aiPlayerIds.add(player.getId());
        return new RandomAiDecisionEngine(harness.getGameData().id, player, harness.getGameRegistry(),
                harness.getGameService(), harness.getGameQueryService(), harness.getBlockLegalityService(),
                harness.getCombatAttackService(), harness.getGameActionAvailabilityService(),
                harness.getCastingCostService(), harness.getCastingPermissionService(),
                harness.getTargetValidationService(), harness.getTargetLegalityService(),
                new Random(rng.nextLong()), new FuzzTelemetry());
    }

    // ------------------------------------------------------------------
    // Complexity gate
    // ------------------------------------------------------------------

    private boolean hasUnsupportedComplexity(Card card) {
        ManaCost cost = new ManaCost(card.getManaCost());
        if (cost.hasX()) {
            return true;
        }
        if (card.getTargetGroups().size() > 1) {
            return true;
        }
        if (EffectResolution.needsDamageDistribution(card)) {
            return true;
        }
        if (EffectResolution.needsSpellTarget(card)) {
            return true;
        }
        for (CardEffect e : card.getCastingCostsAndSpellEffects()) {
            if (e instanceof ChooseOneEffect
                    || e instanceof SacrificePermanentCost
                    || e instanceof ExileCardsFromGraveyardCost exile && exile.oneFromYourGraveyard()) {
                return true;
            }
        }
        return false;
    }

    // ------------------------------------------------------------------
    // Target picking
    // ------------------------------------------------------------------

    private UUID pickRandomLegalTarget(TargetLegalityService legality, GameData gd, Card card,
                                       UUID controllerId, Random rng) {
        List<UUID> legal = new ArrayList<>();
        for (UUID pid : gd.orderedPlayerIds) {
            if (legality.checkSpellTargeting(gd, card, pid, null, controllerId).isEmpty()) {
                legal.add(pid);
            }
        }
        for (UUID pid : gd.orderedPlayerIds) {
            for (Permanent perm : gd.playerBattlefields.getOrDefault(pid, List.of())) {
                if (legality.checkSpellTargeting(gd, card, perm.getId(), Zone.BATTLEFIELD, controllerId).isEmpty()) {
                    legal.add(perm.getId());
                }
            }
        }
        if (legal.isEmpty()) {
            return null;
        }
        return legal.get(rng.nextInt(legal.size()));
    }

    // ------------------------------------------------------------------
    // Cast dispatch
    // ------------------------------------------------------------------

    private void castByType(GameTestHarness harness, Player player, Card card, UUID targetId) {
        if (card.hasType(CardType.INSTANT)) {
            if (targetId != null) {
                harness.castInstant(player, 0, targetId);
            } else {
                harness.castInstant(player, 0);
            }
        } else if (card.hasType(CardType.SORCERY)) {
            if (targetId != null) {
                harness.castSorcery(player, 0, 0, targetId);
            } else {
                harness.castSorcery(player, 0, 0);
            }
        } else if (card.hasType(CardType.CREATURE)) {
            if (targetId != null) {
                harness.castCreature(player, 0, 0, targetId);
            } else {
                harness.castCreature(player, 0);
            }
        } else if (card.hasType(CardType.ENCHANTMENT)) {
            if (targetId != null) {
                harness.castEnchantment(player, 0, targetId);
            } else {
                harness.castEnchantment(player, 0);
            }
        } else if (card.hasType(CardType.ARTIFACT)) {
            if (targetId != null) {
                harness.castArtifact(player, 0, targetId);
            } else {
                harness.castArtifact(player, 0);
            }
        } else if (card.hasType(CardType.PLANESWALKER)) {
            harness.castPlaneswalker(player, 0);
        }
    }

    // ------------------------------------------------------------------
    // Setup helpers
    // ------------------------------------------------------------------

    private void giveAllMana(GameTestHarness harness, Player p) {
        for (ManaColor c : ManaColor.values()) {
            harness.addMana(p, c, MANA_PER_COLOR);
        }
    }

    private void populateRandomBattlefield(GameTestHarness harness, Player p, Random rng) {
        int count = JUNK_MIN_PER_SIDE + rng.nextInt(JUNK_MAX_PER_SIDE - JUNK_MIN_PER_SIDE + 1);
        List<Permanent> field = harness.getGameData().playerBattlefields.get(p.getId());
        for (int i = 0; i < count; i++) {
            CardPrinting printing = permanentPool.get(rng.nextInt(permanentPool.size()));
            Permanent perm = harness.addToBattlefieldAndReturn(p, printing.createCard());
            perm.setSummoningSick(false);
        }

        // Attach some auras to random same-side permanents. Pick attach targets from
        // the pre-aura snapshot so auras can't end up enchanting other auras.
        if (!auraPool.isEmpty()) {
            List<Permanent> attachTargets = new ArrayList<>(field);
            int auraCount = rng.nextInt(AURA_MAX_PER_SIDE + 1);
            for (int i = 0; i < auraCount && !attachTargets.isEmpty(); i++) {
                CardPrinting printing = auraPool.get(rng.nextInt(auraPool.size()));
                Permanent auraPerm = harness.addToBattlefieldAndReturn(p, printing.createCard());
                Permanent target = attachTargets.get(rng.nextInt(attachTargets.size()));
                auraPerm.setAttachedTo(target.getId());
            }
        }
    }

    private void populateRandomGraveyard(GameTestHarness harness, Player p, Random rng) {
        if (spellPool.isEmpty()) {
            return;
        }
        int count = rng.nextInt(GRAVEYARD_MAX_PER_SIDE + 1);
        List<Card> graveyard = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            CardPrinting printing = spellPool.get(rng.nextInt(spellPool.size()));
            graveyard.add(printing.createCard());
        }
        // Set as a whole: cards that were always there trigger nothing.
        harness.setGraveyard(p, graveyard);
    }

    /**
     * Splits every registered printing into three buckets:
     * <ul>
     *   <li>{@code permanentPool} — non-aura permanents (creatures, artifacts, enchantments, planeswalkers).
     *       Used as battlefield junk.</li>
     *   <li>{@code auraPool} — auras. Attached to a random same-side permanent when seeded onto a battlefield.
     *       If an aura's attachment is illegal, state-based actions will put it into the graveyard — that's
     *       accurate rules behaviour and part of the chaos.</li>
     *   <li>{@code spellPool} — instants and sorceries. Seeded into graveyards so graveyard-interaction
     *       effects (flashback, scavenge, delve, etc.) have something to chew on.</li>
     * </ul>
     * Lands are excluded from every pool.
     */
    private static synchronized void initializePools() {
        if (permanentPool != null) {
            return;
        }
        List<CardPrinting> permanents = new ArrayList<>();
        List<CardPrinting> auras = new ArrayList<>();
        List<CardPrinting> spells = new ArrayList<>();
        CardCatalog catalog = GameTestHarness.cardCatalog();
        for (CardSet set : CardSet.values()) {
            for (CardPrinting printing : catalog.getPrintings(set)) {
                Card sample = printing.createCard();
                if (sample.hasType(CardType.LAND)) {
                    continue;
                }
                if (sample.isAura()) {
                    auras.add(printing);
                } else if (sample.hasType(CardType.INSTANT) || sample.hasType(CardType.SORCERY)) {
                    spells.add(printing);
                } else {
                    permanents.add(printing);
                }
            }
        }
        permanentPool = permanents;
        auraPool = auras;
        spellPool = spells;
        System.out.printf("Scenario fuzz: pool sizes — permanents=%d auras=%d spells=%d%n",
                permanents.size(), auras.size(), spells.size());
    }

    /**
     * Drains the stack by passing both players' priority until it empties, {@code ais}, one for each player,
     * answering every question asked on the way. Returns whether it emptied (or the game ended) before more than
     * {@link #MAX_QUESTIONS} questions were asked. Throws when a question stays unanswered, which would hang a game,
     * and when the safety cap is exceeded, since that signals an infinite-loop bug in the engine.
     */
    private boolean resolveStack(GameTestHarness harness, List<RandomAiDecisionEngine> ais) {
        GameData gd = harness.getGameData();
        int steps = 0;
        int questions = 0;
        while (gd.status == GameStatus.RUNNING && (!gd.stack.isEmpty() || asksDuringResolution(gd))) {
            if (gd.interaction.isAwaitingInput()) {
                if (++questions > MAX_QUESTIONS) {
                    return false;
                }
                answer(gd, ais);
                continue;
            }
            if (++steps > STACK_RESOLVE_STEPS) {
                throw new AssertionError("Stack did not drain within " + STACK_RESOLVE_STEPS
                        + " pass-priority rounds (size=" + gd.stack.size() + ")");
            }
            harness.passBothPriorities();
        }
        return true;
    }

    /** Whether something is asked that belongs to the spell: a declaration opens a later step, once the stack is empty. */
    private static boolean asksDuringResolution(GameData gd) {
        return gd.interaction.isAwaitingInput()
                && !(gd.interaction.activeInteraction() instanceof PendingInteraction.AttackerDeclaration)
                && !(gd.interaction.activeInteraction() instanceof PendingInteraction.BlockerDeclaration);
    }

    private static void answer(GameData gd, List<RandomAiDecisionEngine> ais) {
        PendingInteraction asked = gd.interaction.activeInteraction();
        for (RandomAiDecisionEngine ai : ais) {
            ai.handleEvent(AiDecisionKind.INTERACTION);
            if (gd.interaction.activeInteraction() != asked) {
                return;
            }
        }
        throw new AssertionError("No AI answered " + asked);
    }

    // ------------------------------------------------------------------
    // Invariants
    // ------------------------------------------------------------------

    private void assertInvariants(GameData gd) {
        if (gd.stack.size() > STACK_INVARIANT_CAP) {
            throw new AssertionError("Stack grew to " + gd.stack.size());
        }
        Set<UUID> seen = new HashSet<>();
        for (UUID pid : gd.orderedPlayerIds) {
            for (Permanent p : gd.playerBattlefields.getOrDefault(pid, List.of())) {
                if (!seen.add(p.getId())) {
                    throw new AssertionError("Permanent " + p.getId() + " appears in multiple battlefields");
                }
            }
        }
    }

    // ------------------------------------------------------------------
    // Printing enumeration
    // ------------------------------------------------------------------

    private List<CardPrinting> resolveTargetPrintings(String filter) {
        CardCatalog catalog = GameTestHarness.cardCatalog();
        List<CardPrinting> all = new ArrayList<>();
        for (CardSet set : CardSet.values()) {
            all.addAll(catalog.getPrintings(set));
        }
        if (filter == null || filter.isBlank()) {
            return all;
        }
        Set<String> wanted = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for (String name : filter.split(";")) {
            wanted.add(name.strip());
        }
        List<CardPrinting> matches = new ArrayList<>();
        for (CardPrinting p : all) {
            Card sample = p.createCard();
            if (wanted.contains(sample.getName()) || wanted.contains(sample.getClass().getSimpleName())) {
                matches.add(p);
            }
        }
        return matches;
    }

    private String describe(CardPrinting printing) {
        Card sample = printing.createCard();
        return sample.getName() + " [" + sample.getClass().getSimpleName() + "]";
    }
}
