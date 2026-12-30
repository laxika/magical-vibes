package com.github.laxika.magicalvibes.ai;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.ManaPaidFor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.CantAttackOrBlockUnlessPaysEffect;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.cast.CastingCostService;
import com.github.laxika.magicalvibes.service.combat.attack.CombatAttackService;
import com.github.laxika.magicalvibes.service.combat.block.BlockLegalityContext;
import com.github.laxika.magicalvibes.service.combat.block.BlockLegalityService;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * What an AI pays for its creatures to attack or block (CR 508.1h-508.1j, 509.1d-509.1f). The engine refuses a whole
 * declaration whose cost isn't paid, so an AI declares only what it has a plan to pay for, none of it with the mana of a
 * creature it declares. The live AI and the MCTS simulator share it and differ only in how a mana source is tapped.
 */
public final class AiCombatTax {

    private final AiManaManager manaManager;
    private final GameQueryService gameQueryService;
    private final CastingCostService castingCostService;
    private final CombatAttackService combatAttackService;
    private final BlockLegalityService blockLegalityService;

    public AiCombatTax(AiManaManager manaManager, GameQueryService gameQueryService,
                       CastingCostService castingCostService, CombatAttackService combatAttackService,
                       BlockLegalityService blockLegalityService) {
        this.manaManager = manaManager;
        this.gameQueryService = gameQueryService;
        this.castingCostService = castingCostService;
        this.combatAttackService = combatAttackService;
        this.blockLegalityService = blockLegalityService;
    }

    /**
     * The mana and life one declaration costs {@code payer}.
     *
     * @param creatures the declared creatures
     * @param mayTap    whether the AI may activate {@code payer}'s mana abilities; without that only their pool pays
     */
    private record Tax(UUID payer, boolean mayTap, List<Permanent> creatures, int generic, List<ManaColor> phyrexian,
                       int life) {

        private boolean isFree() {
            return generic == 0 && phyrexian.isEmpty() && life == 0;
        }
    }

    /**
     * What each creature attacks when those at {@code attackerIndices} attack the defending player, or in the closest
     * declaration to that which the engine's attack restrictions and requirements accept.
     */
    public Map<Integer, UUID> legalAttackers(GameData gameData, Collection<Integer> attackerIndices) {
        UUID defenderId = AiUtils.getOpponentId(gameData, gameData.activePlayerId);
        Map<Integer, UUID> attackers = new LinkedHashMap<>();
        attackerIndices.forEach(index -> attackers.put(index, defenderId));
        return combatAttackService.requirementObeyingDeclaration(gameData, attackers);
    }

    /**
     * The attack closest to that with the creatures at {@code attackerIndices} which is legal and paid for, as many of
     * them as there is mana and life for in the order given; without any of them when the life isn't worth it.
     */
    public Map<Integer, UUID> affordableAttackers(GameData gameData, Collection<Integer> attackerIndices,
                                                  boolean mayTap) {
        Map<Integer, UUID> legal = legalAttackers(gameData, attackerIndices);
        if (attackTax(gameData, legal, mayTap).isFree()) {
            return legal;
        }
        Map<Integer, UUID> affordable = new LinkedHashMap<>();
        legal.forEach((index, targetId) -> {
            affordable.put(index, targetId);
            if (billOf(gameData, attackTax(gameData, affordable, mayTap)) == null) {
                affordable.remove(index);
            }
        });
        Map<Integer, UUID> declared = legalAttackers(gameData, affordable.keySet());
        return isWorthPaying(gameData, attackTax(gameData, declared, mayTap)) ? declared
                : legalAttackers(gameData, List.of());
    }

    /**
     * An attack after the payment for it was tried.
     *
     * @param attackers what each creature attacks, by the battlefield index it has now
     */
    public record AttackPayment(PaymentResult result, Map<Integer, UUID> attackers) {
    }

    /**
     * Blocks after the payment for them was tried.
     *
     * @param assignments the blocks, by the battlefield indices their creatures have now
     */
    public record BlockPayment(PaymentResult result, List<BlockerAssignment> assignments) {
    }

    /**
     * Pays for {@code attackers} to attack. A mana source that is sacrificed for it (a Treasure) moves the permanents
     * after it, so the attack to declare is the one returned.
     */
    public AttackPayment payForAttack(GameData gameData, Map<Integer, UUID> attackers, boolean mayTap,
                                      AiManaManager.ManaTapAction tap) {
        List<Permanent> before = battlefieldOf(gameData, gameData.activePlayerId);
        PaymentResult result = pay(gameData, attackTax(gameData, attackers, mayTap), tap);
        List<Permanent> after = battlefieldOf(gameData, gameData.activePlayerId);
        Map<Integer, UUID> moved = new LinkedHashMap<>();
        attackers.forEach((index, targetId) -> {
            int current = after.indexOf(before.get(index));
            if (current >= 0) {
                moved.put(current, targetId);
            }
        });
        return new AttackPayment(result, moved);
    }

    /**
     * The blocks among {@code assignments} the defending player can pay for (paying is never required, CR 509.1c),
     * decided one attacker at a time so that none is left blocked by fewer creatures than it may be: free blocks first,
     * then those that prevent the most damage for their mana.
     */
    public List<BlockerAssignment> affordableBlocks(GameData gameData, UUID defenderId,
                                                    List<BlockerAssignment> assignments, boolean mayTap) {
        if (blockTax(gameData, defenderId, assignments, mayTap).isFree()) {
            return assignments;
        }
        Predicate<List<BlockerAssignment>> affordable =
                blocks -> billOf(gameData, blockTax(gameData, defenderId, blocks, mayTap)) != null;
        List<List<BlockerAssignment>> byAttacker = new ArrayList<>(assignments.stream()
                .collect(Collectors.groupingBy(BlockerAssignment::attackerIndex, LinkedHashMap::new,
                        Collectors.toList())).values());
        byAttacker.sort(Comparator.comparingDouble(blocks -> -damagePreventedPerMana(gameData, defenderId, blocks)));
        List<BlockerAssignment> kept = new ArrayList<>();
        for (List<BlockerAssignment> blocks : byAttacker) {
            List<BlockerAssignment> withBlocks = new ArrayList<>(kept);
            Permanent attacker = attackerOf(gameData, blocks.getFirst());
            if (requiresAllDefendingCreatures(gameData, defenderId, attacker)) {
                withBlocks.addAll(blocks);
                if (affordable.test(withBlocks)) {
                    kept = withBlocks;
                }
                continue;
            }
            blocks.stream().sorted(Comparator.comparingInt(block -> pairMana(gameData, defenderId, block)))
                    .forEach(block -> {
                        withBlocks.add(block);
                        if (!affordable.test(withBlocks)) {
                            withBlocks.removeLast();
                        }
                    });
            if (withBlocks.size() - kept.size()
                    >= AiUtils.minimumBlockersRequiredToBlock(gameData, gameQueryService, attacker)) {
                kept = withBlocks;
            }
        }
        return assignments.stream().filter(kept::contains).toList();
    }

    /**
     * Pays for {@code assignments} to block. The blocks to declare are those returned, as for
     * {@link #payForAttack}.
     */
    public BlockPayment payForBlocks(GameData gameData, UUID defenderId, List<BlockerAssignment> assignments,
                                     boolean mayTap, AiManaManager.ManaTapAction tap) {
        List<Permanent> blockersBefore = battlefieldOf(gameData, defenderId);
        List<Permanent> attackersBefore = battlefieldOf(gameData, gameData.activePlayerId);
        PaymentResult result = pay(gameData, blockTax(gameData, defenderId, assignments, mayTap), tap);
        List<Permanent> blockersAfter = battlefieldOf(gameData, defenderId);
        List<Permanent> attackersAfter = battlefieldOf(gameData, gameData.activePlayerId);
        List<BlockerAssignment> moved = assignments.stream()
                .map(block -> new BlockerAssignment(
                        blockersAfter.indexOf(blockersBefore.get(block.blockerIndex())),
                        attackersAfter.indexOf(attackersBefore.get(block.attackerIndex()))))
                .filter(block -> block.blockerIndex() >= 0 && block.attackerIndex() >= 0)
                .toList();
        return new BlockPayment(result, moved);
    }

    private static List<Permanent> battlefieldOf(GameData gameData, UUID playerId) {
        return List.copyOf(gameData.playerBattlefields.getOrDefault(playerId, List.of()));
    }

    private PaymentResult pay(GameData gameData, Tax tax, AiManaManager.ManaTapAction tap) {
        if (tax.isFree()) {
            return PaymentResult.PAID;
        }
        ManaBill bill = billOf(gameData, tax);
        return bill == null ? PaymentResult.UNPAID : manaManager.pay(gameData, tax.payer(), bill, tap);
    }

    /**
     * The bill {@code tax} is paid by, with life for as few of its Phyrexian mana symbols as there is no mana for and
     * never the last; {@code null} when it can't be paid.
     */
    private ManaBill billOf(GameData gameData, Tax tax) {
        int spareLife = gameQueryService.canPlayerLoseLife(gameData, tax.payer())
                ? gameData.getLife(tax.payer()) - 1 : 0;
        ManaCost cost = new ManaCost("{" + tax.generic() + "}" + tax.phyrexian().stream()
                .map(color -> "{" + color.getCode() + "/P}").collect(Collectors.joining()));
        Set<UUID> declared = sparedIds(gameData, tax);
        for (int symbols = 0; symbols <= tax.phyrexian().size(); symbols++) {
            int life = tax.life() + 2 * symbols;
            if (life > 0 && life > spareLife) {
                return null;
            }
            for (ManaCost settled : cost.withPhyrexianSymbolsSettled(symbols)) {
                ManaBill bill = new ManaBill(settled, new ManaPaidFor.CombatCost(), PaymentWorth.ABILITY)
                        .excluding(declared).besidesLife(life);
                if (manaManager.canPay(gameData, tax.payer(), bill)) {
                    return bill;
                }
            }
        }
        return null;
    }

    /**
     * The permanents that give no mana for {@code tax}: the declared creatures, which have to be untapped, and every
     * creature when one of the declared ones also takes tapping others.
     */
    private Set<UUID> sparedIds(GameData gameData, Tax tax) {
        List<Permanent> battlefield = gameData.playerBattlefields.getOrDefault(tax.payer(), List.of());
        if (!tax.mayTap()) {
            return battlefield.stream().map(Permanent::getId).collect(Collectors.toSet());
        }
        Set<UUID> spared = new HashSet<>(tax.creatures().stream().map(Permanent::getId).toList());
        if (tax.creatures().stream()
                .flatMap(creature -> gameQueryService.combatTaxes().combatCostEffects(gameData, creature).stream())
                .anyMatch(effect -> effect instanceof CantAttackOrBlockUnlessPaysEffect unless
                        && unless.cost() != null && unless.cost().tappedPermanentCount() != null)) {
            battlefield.stream().filter(permanent -> gameQueryService.isCreature(gameData, permanent))
                    .map(Permanent::getId).forEach(spared::add);
        }
        return spared;
    }

    /** Whether an attack that takes life for Phyrexian mana deals as much damage as that, or may win the game. */
    private boolean isWorthPaying(GameData gameData, Tax tax) {
        if (tax.phyrexian().isEmpty()) {
            return true;
        }
        ManaBill bill = billOf(gameData, tax);
        int lifeForMana = bill == null ? 0 : bill.life() - tax.life();
        if (lifeForMana == 0) {
            return true;
        }
        long power = tax.creatures().stream()
                .mapToLong(attacker -> Math.max(0, gameQueryService.getEffectivePower(gameData, attacker))).sum();
        return power >= lifeForMana
                || power >= gameData.getLife(gameQueryService.getOpponentId(gameData, tax.payer()));
    }

    private Tax attackTax(GameData gameData, Map<Integer, UUID> attackers, boolean mayTap) {
        UUID payer = gameData.activePlayerId;
        List<Permanent> battlefield = gameData.playerBattlefields.getOrDefault(payer, List.of());
        List<Permanent> creatures = new ArrayList<>();
        List<ManaColor> phyrexian = new ArrayList<>();
        int generic = 0;
        int life = 0;
        for (Map.Entry<Integer, UUID> attack : attackers.entrySet()) {
            Permanent attacker = battlefield.get(attack.getKey());
            creatures.add(attacker);
            generic += castingCostService.getAttackPaymentPerCreature(gameData, payer, attack.getValue(), attacker)
                    + gameQueryService.combatTaxes().getCreatureAttackTax(gameData, attacker);
            phyrexian.addAll(castingCostService.getPhyrexianAttackPaymentsPerCreature(gameData, payer,
                    attack.getValue()));
            life += castingCostService.getAttackLifePaymentPerCreature(gameData, payer, attack.getValue(), attacker);
        }
        return new Tax(payer, mayTap, creatures, generic, phyrexian, life);
    }

    /**
     * What {@code assignments} cost, as the engine adds it up: mana for each pair of blocker and attacker, and the
     * mana and life a blocker owes whatever it blocks once for each blocker, the most of any of its blocks.
     */
    private Tax blockTax(GameData gameData, UUID defenderId, List<BlockerAssignment> assignments, boolean mayTap) {
        Map<UUID, Permanent> blockers = new LinkedHashMap<>();
        Map<UUID, Integer> life = new HashMap<>();
        int mana = 0;
        for (BlockerAssignment assignment : assignments) {
            Permanent blocker = blockerOf(gameData, defenderId, assignment);
            if (blockers.put(blocker.getId(), blocker) == null) {
                mana += gameQueryService.combatTaxes().getGlobalBlockManaTax(gameData, blocker);
            }
            mana += pairMana(gameData, defenderId, assignment);
            life.merge(blocker.getId(), gameQueryService.combatTaxes().getGlobalBlockLifeTax(gameData, blocker,
                    attackerOf(gameData, assignment)), Math::max);
        }
        return new Tax(defenderId, mayTap, List.copyOf(blockers.values()), mana, List.of(),
                life.values().stream().mapToInt(Integer::intValue).sum());
    }

    private int pairMana(GameData gameData, UUID defenderId, BlockerAssignment assignment) {
        return gameQueryService.combatTaxes().getBlockManaTax(gameData, blockerOf(gameData, defenderId, assignment),
                attackerOf(gameData, assignment));
    }

    private double damagePreventedPerMana(GameData gameData, UUID defenderId, List<BlockerAssignment> blocks) {
        int mana = blockTax(gameData, defenderId, blocks, true).generic();
        return mana == 0 ? Double.MAX_VALUE
                : (double) gameQueryService.getEffectivePower(gameData, attackerOf(gameData, blocks.getFirst())) / mana;
    }

    private boolean requiresAllDefendingCreatures(GameData gameData, UUID defenderId, Permanent attacker) {
        BlockLegalityContext context = blockLegalityService.createBlockLegalityContext(gameData,
                gameData.playerBattlefields.get(defenderId));
        return blockLegalityService.requiresAllDefendingCreaturesToBlock(context, attacker);
    }

    private static Permanent blockerOf(GameData gameData, UUID defenderId, BlockerAssignment assignment) {
        return gameData.playerBattlefields.get(defenderId).get(assignment.blockerIndex());
    }

    private static Permanent attackerOf(GameData gameData, BlockerAssignment assignment) {
        return gameData.playerBattlefields.get(gameData.activePlayerId).get(assignment.attackerIndex());
    }
}
