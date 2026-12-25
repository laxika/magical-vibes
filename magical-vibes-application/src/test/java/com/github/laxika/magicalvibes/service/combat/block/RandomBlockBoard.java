package com.github.laxika.magicalvibes.service.combat.block;

import com.github.laxika.magicalvibes.cards.b.BoggartBrute;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.o.OrcishConscripts;
import com.github.laxika.magicalvibes.cards.p.PalaceGuard;
import com.github.laxika.magicalvibes.cards.s.SilentArbiter;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.MustBeBlockedByAllCreaturesEffect;
import com.github.laxika.magicalvibes.model.effect.MustBeBlockedIfAbleEffect;
import com.github.laxika.magicalvibes.model.effect.MustBlockEachCombatEffect;
import com.github.laxika.magicalvibes.model.effect.MustBlockSourceEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentColorInPredicate;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.GameTestHarness;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.function.Predicate;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Small random combats whose legal declarations are found by trying every one and counting the requirements it obeys
 * (CR 509.1b, 509.1c), independently of the engine, to compare {@link CombatBlockService}'s verdicts with.
 */
final class RandomBlockBoard {

    private final Random random;
    private final GameTestHarness harness;
    private final GameData gd;
    private final Player attackingPlayer;
    private final Player defendingPlayer;
    private final List<Permanent> attackers = new ArrayList<>();
    private final List<Permanent> blockers = new ArrayList<>();
    private final List<Predicate<List<Block>>> requirements = new ArrayList<>();
    private final StringBuilder description = new StringBuilder();
    private boolean oneBlocker;

    private record Block(Permanent blocker, Permanent attacker) {
    }

    private RandomBlockBoard(long seed, GameTestHarness harness, GameData gd, Player attackingPlayer,
                             Player defendingPlayer) {
        this.random = new Random(seed);
        this.harness = harness;
        this.gd = gd;
        this.attackingPlayer = attackingPlayer;
        this.defendingPlayer = defendingPlayer;
    }

    /** Checks the service's verdict on every declaration of {@code boards} boards, the same ones every run. */
    static void assertJudgedAsCounted(CombatBlockService service, GameTestHarness harness, GameData gd,
                                      Player attackingPlayer, Player defendingPlayer, int boards) {
        for (int seed = 0; seed < boards; seed++) {
            RandomBlockBoard board = new RandomBlockBoard(seed, harness, gd, attackingPlayer, defendingPlayer);
            board.setUp();
            board.judge(service, seed);
        }
    }

    private void setUp() {
        gd.playerBattlefields.get(attackingPlayer.getId()).clear();
        gd.playerBattlefields.get(defendingPlayer.getId()).clear();
        gd.floatingEffects.clear();
        oneBlocker = random.nextInt(5) == 0;
        if (oneBlocker) {
            harness.addToBattlefield(attackingPlayer, new SilentArbiter());
        }
        int blockerCount = 1 + random.nextInt(4);
        int attackerCount = 1 + random.nextInt(blockerCount == 4 ? 2 : 3);
        for (int i = 0; i < attackerCount; i++) {
            Permanent attacker = put(attackingPlayer, random.nextInt(3) == 0 ? new BoggartBrute() : new GrizzlyBears());
            attacker.setAttacking(true);
            attackers.add(attacker);
        }
        for (int i = 0; i < blockerCount; i++) {
            blockers.add(put(defendingPlayer, switch (random.nextInt(5)) {
                case 0 -> new PalaceGuard();
                case 1 -> new OrcishConscripts();
                default -> new GrizzlyBears();
            }));
        }
        for (int i = 1 + random.nextInt(5); i > 0; i--) {
            addRequirement();
        }
    }

    private Permanent put(Player player, Card card) {
        Permanent creature = harness.addToBattlefieldAndReturn(player, card);
        creature.setSummoningSick(false);
        description.append(card.getClass().getSimpleName()).append(' ');
        return creature;
    }

    private void addRequirement() {
        Permanent attacker = attackers.get(random.nextInt(attackers.size()));
        Permanent blocker = blockers.get(random.nextInt(blockers.size()));
        switch (random.nextInt(5)) {
            case 0 -> {
                give(attacker, new MustBeBlockedIfAbleEffect());
                requirements.add(blocks -> blocks.stream().anyMatch(block -> block.attacker() == attacker));
            }
            case 1 -> {
                CardColor color = random.nextBoolean() ? CardColor.GREEN : CardColor.WHITE;
                give(attacker, new MustBeBlockedIfAbleEffect(new PermanentColorInPredicate(Set.of(color))));
                requirements.add(blocks -> blocks.stream().anyMatch(block -> block.attacker() == attacker
                        && block.blocker().getCard().getColor() == color));
            }
            case 2 -> {
                give(attacker, new MustBeBlockedByAllCreaturesEffect());
                blockers.forEach(able -> requirements.add(blocks -> blocks.contains(new Block(able, attacker))));
            }
            case 3 -> {
                give(blocker, new MustBlockSourceEffect(attacker.getId()));
                requirements.add(blocks -> blocks.contains(new Block(blocker, attacker)));
            }
            default -> {
                give(blocker, new MustBlockEachCombatEffect());
                requirements.add(blocks -> blocks.stream().anyMatch(block -> block.blocker() == blocker));
            }
        }
    }

    private void give(Permanent creature, CardEffect requirement) {
        gd.addFloatingEffect(FloatingContinuousEffect.onPermanent("test", null, null, requirement, creature.getId(),
                Duration.UNTIL_END_OF_TURN));
        description.append(requirement.getClass().getSimpleName()).append(" on ")
                .append(attackers.contains(creature) ? "attacker " + attackers.indexOf(creature)
                        : "blocker " + blockers.indexOf(creature)).append("; ");
    }

    private void judge(CombatBlockService service, int seed) {
        List<List<Block>> allowed = new ArrayList<>();
        int pairs = blockers.size() * attackers.size();
        for (int declaration = 0; declaration < 1 << pairs; declaration++) {
            List<Block> blocks = new ArrayList<>();
            for (int pair = 0; pair < pairs; pair++) {
                if ((declaration >> pair & 1) != 0) {
                    blocks.add(new Block(blockers.get(pair / attackers.size()), attackers.get(pair % attackers.size())));
                }
            }
            if (disobeysNoRestriction(blocks)) {
                allowed.add(blocks);
            } else {
                assertThat(service.obeysRestrictionsAndRequirements(gd, assignments(blocks))).isFalse();
            }
        }
        long most = allowed.stream().mapToLong(this::obeyed).max().orElseThrow();
        for (List<Block> blocks : allowed) {
            assertThat(service.obeysRestrictionsAndRequirements(gd, assignments(blocks)))
                    .as("board %d (%s), %s obeying %d of at most %d", seed, description, assignments(blocks),
                            obeyed(blocks), most)
                    .isEqualTo(obeyed(blocks) == most);
        }
    }

    private long obeyed(List<Block> blocks) {
        return requirements.stream().filter(requirement -> requirement.test(blocks)).count();
    }

    private boolean disobeysNoRestriction(List<Block> blocks) {
        long blocking = blocks.stream().map(Block::blocker).distinct().count();
        return (!oneBlocker || blocking <= 1)
                && attackers.stream().filter(attacker -> attacker.getCard() instanceof BoggartBrute).allMatch(brute ->
                        blocks.stream().filter(block -> block.attacker() == brute).count() != 1)
                && blockers.stream().allMatch(blocker -> {
                    long blocked = blocks.stream().filter(block -> block.blocker() == blocker).count();
                    return blocked == 0 || (blocked == 1 || blocker.getCard() instanceof PalaceGuard)
                            && (blocking >= 3 || !(blocker.getCard() instanceof OrcishConscripts));
                });
    }

    private List<BlockerAssignment> assignments(List<Block> blocks) {
        return blocks.stream().map(block -> new BlockerAssignment(
                gd.playerBattlefields.get(defendingPlayer.getId()).indexOf(block.blocker()),
                gd.playerBattlefields.get(attackingPlayer.getId()).indexOf(block.attacker()))).toList();
    }
}
