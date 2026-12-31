package com.github.laxika.magicalvibes.ai.interaction;

import com.github.laxika.magicalvibes.model.CardNames;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.ai.GrantSubjectShapes;
import com.github.laxika.magicalvibes.ai.SpellEvaluator;
import com.github.laxika.magicalvibes.model.effect.ApplyRuleToPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.AttachCreatedTokensToHostsEffect;
import com.github.laxika.magicalvibes.model.effect.AttachSourceEquipmentToTargetCreatureEffect;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.ExileAllPermanentsUntilSourceLeavesEffect;
import com.github.laxika.magicalvibes.model.effect.ExileFaceDownPileEffect;
import com.github.laxika.magicalvibes.model.effect.FlickerEffect;
import com.github.laxika.magicalvibes.model.effect.GainControlOfTargetEffect;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPlayerEffect;
import com.github.laxika.magicalvibes.model.effect.PayManaCost;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.KeywordGrantingEffect;
import com.github.laxika.magicalvibes.model.effect.PhaseOutEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.effect.StaticCreatureBoostEffect;
import com.github.laxika.magicalvibes.model.effect.RemoveCountersEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TapPermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.TurnSourceFaceUpEffect;
import com.github.laxika.magicalvibes.model.effect.UntapPermanentsEffect;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * The AI's answer to a {@link ChoosePermanentsEffect}: its own strongest where the steps after the choice keep or
 * improve what is chosen (spare it from a wipe or a can't-block rule, tap it for a reward, untap it, ...)
 * or it pays mana for each, as many as its floating mana pays for,
 * the opponents' strongest otherwise, its own weakest when it must choose among its own (an edict it is the target
 * of), as many as must be chosen, no two sharing a quality that must differ. Of a choice that takes in its hand
 * ({@link ChoosePermanentsEffect#handToo}) it gives up its cheapest hand cards before its weakest permanents.
 */
final class ChosenPermanentsAiChoice {

    /**
     * The counters a permanent is worse with, by their own rules or because the card that puts them destroys what has
     * them (aim, doom). Every other kind is helpful or does nothing: a rope or a vow counter spares its creature.
     */
    private static final Set<CounterType> HARMFUL_COUNTERS = EnumSet.of(CounterType.MINUS_ONE_MINUS_ONE,
            CounterType.MINUS_ONE_MINUS_ZERO, CounterType.MINUS_TWO_MINUS_ONE, CounterType.MINUS_TWO_MINUS_TWO,
            CounterType.MINUS_ZERO_MINUS_ONE, CounterType.MINUS_ZERO_MINUS_TWO, CounterType.STUN, CounterType.DECAYED,
            CounterType.FINALITY, CounterType.AIM, CounterType.DOOM);

    private ChosenPermanentsAiChoice() {
    }

    static List<UUID> choose(AiInteractionContext ctx, ChoosePermanentsEffect choice, List<UUID> validIds,
                             int minimum, int maximum) {
        return choose(ctx, choice, validIds, List.of(), minimum, maximum);
    }

    /** {@link #choose(AiInteractionContext, ChoosePermanentsEffect, List, int, int)}, also offered its hand's cards. */
    static List<UUID> choose(AiInteractionContext ctx, ChoosePermanentsEffect choice, List<UUID> validIds,
                             List<UUID> validHandCardIds, int minimum, int maximum) {
        GameData gameData = ctx.gameData();
        boolean paysForChosen = choice.paidFor() != null && choice.paidFor().mana();
        if (paysForChosen) {
            // The answer must be one its mana pool pays now: no more than the floating mana pays for.
            maximum = Math.min(maximum, timesPoolPays(gameData.playerManaPools.get(ctx.aiPlayerId()),
                    ((PayManaCost) choice.paidFor().ransom()).manaCost(), maximum));
        }
        List<Permanent> own = new ArrayList<>();
        List<Permanent> others = new ArrayList<>();
        gameData.forEachBattlefield((playerId, battlefield) -> {
            List<Permanent> side = playerId.equals(ctx.aiPlayerId()) ? own : others;
            battlefield.stream().filter(permanent -> validIds.contains(permanent.getId())).forEach(side::add);
        });
        boolean favorsChosen = paysForChosen || !choice.sacrificing()
                && favorsChosen(gameData, ctx.gameQueryService(), gameData.pendingEffectResolutionEntry,
                        ctx.aiPlayerId(), others.isEmpty());
        // By power, then by mana value among those without any (an artifact, a land); a face-down one's is 0.
        Comparator<Permanent> byStrength = Comparator
                .<Permanent>comparingInt(permanent -> ctx.gameQueryService().getEffectivePower(gameData, permanent))
                .thenComparingInt(permanent -> ctx.gameQueryService().getPermanentManaValue(gameData, permanent));
        List<Permanent> preferred = favorsChosen ? own : others;
        List<Permanent> rest = favorsChosen ? others : own;
        preferred.sort(byStrength.reversed());
        if (untapsChosen(gameData.pendingEffectResolutionEntry)) {
            preferred.sort(Comparator.comparing(Permanent::isTapped).reversed());
        }
        rest.sort(byStrength);
        Integer powerLimit = choice.totalPowerAtMost();
        if (powerLimit != null) {
            // What adds no power first (it makes room for more), then the strongest that still fit.
            preferred.sort(Comparator.comparing((Permanent permanent) ->
                    ctx.gameQueryService().getEffectivePower(gameData, permanent) > 0));
        }

        List<UUID> chosen = new ArrayList<>();
        Set<Integer> values = new HashSet<>();
        List<List<String>> names = new ArrayList<>();
        int totalPower = 0;
        for (Permanent permanent : preferred) {
            int power = ctx.gameQueryService().getEffectivePower(gameData, permanent);
            if (chosen.size() < maximum && (powerLimit == null || totalPower + power <= powerLimit)
                    && (choice.different() == null || switch (choice.different()) {
                case POWER -> values.add(power);
                case MANA_VALUE -> values.add(ctx.gameQueryService().getPermanentManaValue(gameData, permanent));
                case NAME -> {
                    names.add(ctx.gameQueryService().namesOf(gameData, permanent));
                    boolean different = names.size() == 1 || CardNames.allDifferent(names);
                    if (!different) {
                        names.removeLast();
                    }
                    yield different;
                }
            })) {
                chosen.add(permanent.getId());
                totalPower += power;
            }
        }
        gameData.playerHands.getOrDefault(ctx.aiPlayerId(), List.of()).stream()
                .filter(card -> validHandCardIds.contains(card.getId()))
                .sorted(Comparator.comparingInt(gameData::manaValueOf))
                .forEach(card -> {
                    if (chosen.size() < minimum) {
                        chosen.add(card.getId());
                    }
                });
        for (Permanent permanent : rest) {
            if (chosen.size() < minimum) {
                chosen.add(permanent.getId());
            }
        }
        return chosen;
    }

    /**
     * Whether the Aura tokens the resolution created from {@code createdFrom} on give the creature they enchant a P/T
     * boost or a keyword (a Wicked Role's +1/+1), not a drawback (a Cursed Role's base 1/1).
     */
    private static boolean createdAurasBoostTheirHost(GameData gameData, GameQueryService gameQueryService,
                                                      StackEntry resolving, int createdFrom) {
        List<UUID> created = resolving.getCreatedPermanentIds();
        Set<UUID> tokenIds = new HashSet<>(created.subList(Math.min(createdFrom, created.size()), created.size()));
        List<Permanent> auras = new ArrayList<>();
        gameData.forEachBattlefield((playerId, battlefield) -> battlefield.stream()
                .filter(permanent -> tokenIds.contains(permanent.getId()) && permanent.getCard().isAura())
                .forEach(auras::add));
        return !auras.isEmpty() && auras.stream().allMatch(aura -> gameQueryService.staticAbilitiesInForce()
                .of(gameData, aura, CardEffect.class).stream()
                .anyMatch(ChosenPermanentsAiChoice::boostsAttachedCreature));
    }

    private static boolean boostsAttachedCreature(CardEffect effect) {
        return effect instanceof StaticCreatureBoostEffect boost
                ? GrantSubjectShapes.namesAttachedCreature(boost.subject())
                        && boost.powerBoost() >= 0 && boost.toughnessBoost() >= 0
                        && boost.powerBoost() + boost.toughnessBoost() + boost.grantedKeywords().size() > 0
                : effect instanceof KeywordGrantingEffect grant
                        && GrantSubjectShapes.namesAttachedCreature(grant.subject());
    }

    /** How many times, up to {@code most}, {@code pool} pays {@code manaCost}. */
    static int timesPoolPays(ManaPool pool, String manaCost, int most) {
        if (pool == null) {
            return 0;
        }
        ManaPool left = pool.copy();
        ManaCost each = new ManaCost(manaCost);
        int times = 0;
        while (times < most && each.canPayResolutionCost(left)) {
            each.payResolutionCost(left);
            times++;
        }
        return times;
    }

    private static boolean spares(PermanentSubject subject, PermanentSubject chosen) {
        return subject instanceof PermanentSubject.Except except && chosen.equals(except.excluded());
    }

    /** Whether what is chosen is then untapped: an untapped permanent of its own gains nothing from it. */
    private static boolean untapsChosen(StackEntry resolving) {
        return resolving != null && resolving.getEffectsToResolve().stream().anyMatch(effect ->
                effect instanceof UntapPermanentsEffect untap
                        && Subjects.thisWay(StepKind.CHOOSE).equals(untap.subject()));
    }

    private static boolean favorsChosen(GameData gameData, GameQueryService gameQueryService, StackEntry resolving,
                                        UUID aiPlayerId, boolean onlyOwnOffered) {
        if (resolving == null) {
            return false;
        }
        PermanentSubject chosen = Subjects.thisWay(StepKind.CHOOSE);
        for (CardEffect effect : resolving.getEffectsToResolve()) {
            boolean favors = switch (effect) {
                // "Destroy / sacrifice / return / phase out all the others": the chosen are spared.
                case DestroyTargetPermanentEffect wipe -> spares(wipe.subject(), chosen);
                case SacrificeSelfEffect sacrifice -> spares(sacrifice.subject(), chosen);
                case ReturnToHandEffect bounce -> spares(bounce.subject(), chosen);
                case PhaseOutEffect phaseOut -> spares(phaseOut.subject(), chosen)
                        || onlyOwnOffered && chosen.equals(phaseOut.subject());
                // "Exile any number of permanents you control", which come back.
                case FlickerEffect flicker -> onlyOwnOffered && chosen.equals(flicker.subject());
                case ExileAllPermanentsUntilSourceLeavesEffect exile -> onlyOwnOffered && chosen.equals(exile.subject());
                case ExileFaceDownPileEffect cloaked -> onlyOwnOffered
                        && cloaked.pile() instanceof ExileFaceDownPileEffect.PermanentsAndTopCards pile
                        && chosen.equals(pile.permanents());
                case ApplyRuleToPermanentEffect ignored -> spares(SpellEvaluator.keptFromBlocking(effect), chosen);
                case GrantStaticEffectToPlayerEffect ignored -> spares(SpellEvaluator.keptFromBlocking(effect), chosen);
                // "An opponent chooses one of them. You gain control of the rest": that opponent keeps their best.
                case GainControlOfTargetEffect rest -> spares(rest.subject(), chosen)
                        && !aiPlayerId.equals(resolving.getControllerId());
                case GrantKeywordEffect grant -> chosen.equals(grant.subject());
                case CreateTokenCopyOfTargetPermanentEffect copy -> chosen.equals(copy.subject());
                case PutCountersEffect counters -> chosen.equals(counters.subject())
                        && !HARMFUL_COUNTERS.contains(counters.counterType());
                // What it attaches to its own ("attach any number of Equipment you control to it", each chosen for a
                // token), and which of its own creatures gets the attachment.
                case AttachSourceEquipmentToTargetCreatureEffect attach -> aiPlayerId.equals(resolving.getControllerId())
                        && (attach.eachToItsHost() || chosen.equals(attach.equipment())
                        || onlyOwnOffered && chosen.equals(attach.host()));
                case TurnSourceFaceUpEffect faceUp -> chosen.equals(faceUp.subject());
                case BoostEffect boost -> chosen.equals(boost.subject())
                        && !(boost.powerBoost() instanceof Fixed fixed && fixed.value() < 0);
                // "Tap any number of untapped creatures you control. [Something] for each creature tapped this way."
                // Tapping what an opponent's spell had you choose ("tap and goad the chosen creatures") is no reward.
                // Nor is what the text tells "that player" to tap (Tangle Wire).
                case TapPermanentsEffect tap -> chosen.equals(tap.subject()) && tap.tappedBy() == null
                        && aiPlayerId.equals(resolving.getControllerId());
                case UntapPermanentsEffect untap -> chosen.equals(untap.subject());
                // "Create a Role attached to each": fewer Roles than hosts go on the chosen, a boon on its own.
                case AttachCreatedTokensToHostsEffect attach -> attach.hostsChosen()
                        && createdAurasBoostTheirHost(gameData, gameQueryService, resolving, attach.createdFrom());
                // "Remove a lore counter from each of any number of Sagas you control": the chapters come again.
                case RemoveCountersEffect remove -> chosen.equals(remove.subject())
                        && remove.counterType() == CounterType.LORE;
                default -> false;
            };
            if (favors) {
                return true;
            }
        }
        return false;
    }
}
