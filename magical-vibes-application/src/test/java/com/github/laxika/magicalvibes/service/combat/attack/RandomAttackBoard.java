package com.github.laxika.magicalvibes.service.combat.attack;

import com.github.laxika.magicalvibes.cards.b.Brainwash;
import com.github.laxika.magicalvibes.cards.c.CavernsOfDespair;
import com.github.laxika.magicalvibes.cards.c.Crawlspace;
import com.github.laxika.magicalvibes.cards.e.EkunduCyclops;
import com.github.laxika.magicalvibes.cards.e.Errantry;
import com.github.laxika.magicalvibes.cards.g.GhostlyPrison;
import com.github.laxika.magicalvibes.cards.g.GideonJura;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HollowWarrior;
import com.github.laxika.magicalvibes.cards.j.JaceBeleren;
import com.github.laxika.magicalvibes.cards.j.JackalFamiliar;
import com.github.laxika.magicalvibes.cards.m.MagneticWeb;
import com.github.laxika.magicalvibes.cards.o.OrcishConscripts;
import com.github.laxika.magicalvibes.cards.r.RuleWithAnEvenHand;
import com.github.laxika.magicalvibes.cards.s.ScarredPuma;
import com.github.laxika.magicalvibes.cards.s.SeekerOfSlaanesh;
import com.github.laxika.magicalvibes.cards.s.SilentArbiter;
import com.github.laxika.magicalvibes.cards.t.TroveOfTemptation;
import com.github.laxika.magicalvibes.cards.v.ViashinoBey;
import com.github.laxika.magicalvibes.cards.w.WarsToll;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.effect.CombatCreatureLimitEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.MustAttackEffect;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.testutil.GameTestHarness;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.function.Predicate;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Small random boards whose legal declarations of attackers are found by trying every one and counting the requirements
 * it obeys (CR 508.1c, 508.1d), independently of the engine, to compare {@link CombatAttackService}'s verdicts with.
 */
final class RandomAttackBoard {

    private final Random random;
    private final GameTestHarness harness;
    private final GameData gd;
    private final Player attackingPlayer;
    private final Player defendingPlayer;
    private final List<Permanent> creatures = new ArrayList<>();
    private final List<UUID> targets = new ArrayList<>();
    private final Set<Permanent> onlyAlone = new HashSet<>();
    private final Set<Permanent> taxed = new HashSet<>();
    private final List<Predicate<Map<Integer, UUID>>> requirements = new ArrayList<>();
    private final List<Together> conditional = new ArrayList<>();
    private final StringBuilder description = new StringBuilder();
    private int attackerLimit = Integer.MAX_VALUE;
    private int playerAttackerLimit = Integer.MAX_VALUE;
    private int planeswalkerAttackerLimit = Integer.MAX_VALUE;
    private boolean evenCount;
    private boolean playerTaxed;

    /** "No more than one creature can attack {@code counted}", a limit counting some but not all attack targets. */
    record OneAttackerOn(Set<UUID> counted) implements CombatCreatureLimitEffect {

        @Override
        public int maxAttackers() {
            return 1;
        }

        @Override
        public int maxBlockers() {
            return Integer.MAX_VALUE;
        }

        @Override
        public boolean appliesToAttackTarget(UUID sourceControllerId, UUID attackTargetId) {
            return counted.contains(attackTargetId);
        }
    }

    /** If one of {@code triggers} attacks, {@code required} attacks if able. */
    private record Together(Set<Integer> triggers, int required) {

        boolean appliesTo(Map<Integer, UUID> attackers) {
            return attackers.keySet().stream().anyMatch(triggers::contains);
        }

        boolean obeyedBy(Map<Integer, UUID> attackers) {
            return appliesTo(attackers) && attackers.containsKey(required);
        }
    }

    private RandomAttackBoard(long seed, GameTestHarness harness, GameData gd, Player attackingPlayer,
                              Player defendingPlayer) {
        this.random = new Random(seed);
        this.harness = harness;
        this.gd = gd;
        this.attackingPlayer = attackingPlayer;
        this.defendingPlayer = defendingPlayer;
    }

    /** Checks the service on every declaration of {@code boards} boards, those of the seeds from {@code firstSeed}. */
    static void assertJudgedAsCounted(CombatAttackService service, GameTestHarness harness, GameData gd,
                                      Player attackingPlayer, Player defendingPlayer, int firstSeed, int boards) {
        for (int seed = firstSeed; seed < firstSeed + boards; seed++) {
            RandomAttackBoard board = new RandomAttackBoard(seed, harness, gd, attackingPlayer, defendingPlayer);
            board.setUp();
            board.judge(service, seed);
        }
    }

    private void setUp() {
        gd.playerBattlefields.get(attackingPlayer.getId()).clear();
        gd.playerBattlefields.get(defendingPlayer.getId()).clear();
        gd.floatingEffects.clear();
        gd.playerCommandZones.get(attackingPlayer.getId()).clear();
        targets.add(defendingPlayer.getId());
        for (int planeswalkers = Math.max(0, random.nextInt(6) - 3); planeswalkers > 0; planeswalkers--) {
            Permanent planeswalker = put(defendingPlayer, planeswalkers == 1 ? new GideonJura() : new JaceBeleren());
            planeswalker.setCounterCount(CounterType.LOYALTY, 6);
            targets.add(planeswalker.getId());
        }
        int count = 2 + random.nextInt(5 - targets.size());
        for (int i = 0; i < count; i++) {
            creatures.add(put(attackingPlayer, switch (random.nextInt(10)) {
                case 0 -> new JackalFamiliar();
                case 1, 2 -> new OrcishConscripts();
                case 3, 4 -> new EkunduCyclops();
                case 5 -> new ViashinoBey();
                case 6 -> new HollowWarrior();
                case 7 -> new ScarredPuma();
                default -> new GrizzlyBears();
            }));
        }
        for (int i = random.nextInt(3); i > 0; i--) {
            addRestrictionOrCost();
        }
        for (int i = random.nextInt(4); i > 0; i--) {
            addRequirement();
        }
        Set<Integer> all = new HashSet<>();
        for (int i = 0; i < creatures.size(); i++) {
            all.add(i);
        }
        for (int i : all) {
            if (creatures.get(i).getCard() instanceof EkunduCyclops) {
                Set<Integer> others = new HashSet<>(all);
                others.remove(i);
                conditional.add(new Together(others, i));
            } else if (creatures.get(i).getCard() instanceof ViashinoBey) {
                all.forEach(required -> conditional.add(new Together(Set.of(i), required)));
            }
        }
        if (random.nextInt(5) == 0) {
            put(defendingPlayer, new WarsToll());
            all.forEach(required -> conditional.add(new Together(all, required)));
        }
        if (random.nextInt(5) == 0) {
            put(defendingPlayer, new MagneticWeb());
            Set<Integer> magnetic = new HashSet<>();
            for (int i : all) {
                if (random.nextBoolean()) {
                    creatures.get(i).setCounterCount(CounterType.MAGNET, 1);
                    description.append("magnet on ").append(i).append(' ');
                    magnetic.add(i);
                }
            }
            magnetic.forEach(required -> conditional.add(new Together(magnetic, required)));
        }
    }

    private Permanent put(Player player, Card card) {
        Permanent permanent = harness.addToBattlefieldAndReturn(player, card);
        permanent.setSummoningSick(false);
        description.append(card.getClass().getSimpleName()).append(' ');
        return permanent;
    }

    /** The first creature more often than another, so that several restrictions and requirements meet on it. */
    private int randomCreature() {
        return random.nextBoolean() ? 0 : random.nextInt(creatures.size());
    }

    private void addRestrictionOrCost() {
        int index = randomCreature();
        Permanent creature = creatures.get(index);
        switch (random.nextInt(8)) {
            case 0 -> {
                put(defendingPlayer, new SilentArbiter());
                attackerLimit = 1;
            }
            case 1 -> {
                put(defendingPlayer, new CavernsOfDespair());
                attackerLimit = Math.min(attackerLimit, 2);
            }
            case 2 -> {
                put(defendingPlayer, new Crawlspace());
                playerAttackerLimit = 2;
            }
            case 3 -> {
                put(attackingPlayer, new Errantry()).setAttachedTo(creature.getId());
                description.append("on ").append(index).append(' ');
                onlyAlone.add(creature);
            }
            case 4 -> {
                put(defendingPlayer, new Brainwash()).setAttachedTo(creature.getId());
                description.append("on ").append(index).append(' ');
                taxed.add(creature);
            }
            case 5 -> {
                gd.playerCommandZones.get(attackingPlayer.getId()).add(new RuleWithAnEvenHand());
                description.append("RuleWithAnEvenHand ");
                evenCount = true;
            }
            case 6 -> {
                Card oneAttackerOnPlaneswalkers = new Card();
                oneAttackerOnPlaneswalkers.addStaticEffect(new OneAttackerOn(Set.copyOf(
                        targets.subList(1, targets.size()))));
                put(defendingPlayer, oneAttackerOnPlaneswalkers);
                planeswalkerAttackerLimit = 1;
            }
            default -> {
                put(defendingPlayer, new GhostlyPrison());
                playerTaxed = true;
            }
        }
    }

    private void addRequirement() {
        int index = randomCreature();
        switch (random.nextInt(4)) {
            case 0 -> {
                put(defendingPlayer, new TroveOfTemptation());
                requirements.add(attackers -> !attackers.isEmpty());
            }
            case 1 -> {
                put(defendingPlayer, new SeekerOfSlaanesh());
                requirements.add(attackers -> !attackers.isEmpty());
            }
            case 2 -> {
                give(index, new MustAttackEffect());
                requirements.add(attackers -> attackers.containsKey(index));
            }
            default -> {
                UUID target = targets.get(random.nextInt(targets.size()));
                give(index, MustAttackEffect.target(target));
                requirements.add(attackers -> target.equals(attackers.get(index)));
            }
        }
    }

    private void give(int index, MustAttackEffect requirement) {
        gd.addFloatingEffect(FloatingContinuousEffect.onPermanent("test", null, null, requirement,
                creatures.get(index).getId(), Duration.UNTIL_END_OF_TURN));
        description.append(index).append(" must attack ")
                .append(requirement.requiredAttackTargetId() == null ? "" : targets.indexOf(
                        requirement.requiredAttackTargetId())).append("; ");
    }

    private void judge(CombatAttackService service, int seed) {
        List<Map<Integer, UUID>> allowed = new ArrayList<>();
        List<Map<Integer, UUID>> refused = new ArrayList<>();
        declarations(0, new TreeMap<>()).forEach(attackers ->
                (disobeysNoRestriction(attackers) ? allowed : refused).add(attackers));
        Set<Map<Integer, UUID>> accepted = new HashSet<>();
        for (Map<Integer, UUID> attackers : allowed) {
            if (obeysAsManyAsAny(attackers, allowed)) {
                accepted.add(attackers);
            }
        }
        assertThat(accepted).as("board %d (%s)", seed, description).isNotEmpty();
        refused.addAll(allowed);
        for (Map<Integer, UUID> attackers : refused) {
            assertThat(service.obeysRestrictionsAndRequirements(gd, onBattlefield(attackers)))
                    .as("board %d (%s), attacking with %s", seed, description, attackers)
                    .isEqualTo(accepted.contains(attackers));
            Map<Integer, UUID> repaired = byPosition(
                    service.requirementObeyingDeclaration(gd, onBattlefield(attackers)));
            assertThat(accepted).as("board %d (%s), repaired %s", seed, description, attackers).contains(repaired);
            if (accepted.contains(attackers)) {
                assertThat(repaired).isEqualTo(attackers);
            }
        }
        List<Integer> attackable = service.getAttackableCreatureIndices(gd, attackingPlayer.getId());
        Map<Integer, UUID> told = byPosition(service.getRequiredAttackTargets(gd, attackingPlayer.getId(), attackable));
        assertThat(accepted).as("board %d (%s), told %s", seed, description, told)
                .anyMatch(attackers -> attackers.entrySet().containsAll(told.entrySet()));
        assertThat(!told.isEmpty() || service.isOpponentForcedToAttack(gd, attackingPlayer.getId()))
                .as("board %d (%s), told to attack", seed, description).isNotEqualTo(accepted.contains(Map.of()));
    }

    private List<Map<Integer, UUID>> declarations(int from, Map<Integer, UUID> attackers) {
        if (from == creatures.size()) {
            return List.of(new TreeMap<>(attackers));
        }
        List<Map<Integer, UUID>> found = new ArrayList<>(declarations(from + 1, attackers));
        for (UUID target : targets) {
            attackers.put(from, target);
            found.addAll(declarations(from + 1, attackers));
            attackers.remove(from);
        }
        return found;
    }

    /**
     * Whether no declaration of {@code allowed} that pays nothing {@code attackers} don't obeys more of the requirements
     * in force for {@code attackers}: the unconditional ones and those whose condition they meet.
     */
    private boolean obeysAsManyAsAny(Map<Integer, UUID> attackers, List<Map<Integer, UUID>> allowed) {
        List<Together> inForce = conditional.stream().filter(requirement -> requirement.appliesTo(attackers)).toList();
        long obeyed = obeyed(attackers, inForce);
        return allowed.stream().filter(other -> other.entrySet().stream().allMatch(attacker ->
                        !costs(attacker.getKey(), attacker.getValue()) || attackers.entrySet().contains(attacker)))
                .noneMatch(other -> obeyed(other, inForce) > obeyed);
    }

    private long obeyed(Map<Integer, UUID> attackers, List<Together> inForce) {
        return requirements.stream().filter(requirement -> requirement.test(attackers)).count()
                + inForce.stream().filter(requirement -> requirement.obeyedBy(attackers)).count();
    }

    private boolean costs(int index, UUID target) {
        Permanent creature = creatures.get(index);
        return creature.getCard() instanceof HollowWarrior || taxed.contains(creature)
                || playerTaxed && target.equals(defendingPlayer.getId());
    }

    private boolean disobeysNoRestriction(Map<Integer, UUID> attackers) {
        int count = attackers.size();
        List<Permanent> attacking = attackers.keySet().stream().map(creatures::get).toList();
        long atPlayer = attackers.values().stream().filter(defendingPlayer.getId()::equals).count();
        long toTap = attacking.stream().filter(creature -> creature.getCard() instanceof HollowWarrior).count();
        return count <= attackerLimit
                && atPlayer <= playerAttackerLimit
                && count - atPlayer <= planeswalkerAttackerLimit
                && (!evenCount || count % 2 == 0)
                && (count <= 1 || attacking.stream().noneMatch(onlyAlone::contains))
                && (count != 1 || attacking.stream().noneMatch(creature -> creature.getCard() instanceof JackalFamiliar))
                && (count >= 3 || attacking.stream().noneMatch(
                creature -> creature.getCard() instanceof OrcishConscripts))
                && (attacking.stream().noneMatch(creature -> creature.getCard() instanceof ScarredPuma)
                || attacking.stream().anyMatch(creature -> creature.getCard() instanceof GrizzlyBears))
                && toTap <= creatures.size() - count;
    }

    private Map<Integer, UUID> onBattlefield(Map<Integer, UUID> attackers) {
        Map<Integer, UUID> byIndex = new TreeMap<>();
        attackers.forEach((position, target) -> byIndex.put(
                gd.playerBattlefields.get(attackingPlayer.getId()).indexOf(creatures.get(position)), target));
        return byIndex;
    }

    private Map<Integer, UUID> byPosition(Map<Integer, UUID> attackers) {
        Map<Integer, UUID> positions = new TreeMap<>();
        attackers.forEach((index, target) -> positions.put(
                creatures.indexOf(gd.playerBattlefields.get(attackingPlayer.getId()).get(index)), target));
        return positions;
    }
}
