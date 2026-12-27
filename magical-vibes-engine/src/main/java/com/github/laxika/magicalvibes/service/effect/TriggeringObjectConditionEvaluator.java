package com.github.laxika.magicalvibes.service.effect;

import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.condition.BlockPairLesserPower;
import com.github.laxika.magicalvibes.model.condition.SpellCreatureManaSpentAtLeast;
import com.github.laxika.magicalvibes.model.condition.SpellManaSpentGreaterThanSourcePower;
import com.github.laxika.magicalvibes.model.condition.SpellManaSpentGreaterThanSourceToughness;
import com.github.laxika.magicalvibes.model.condition.SpellManaValueEqualsSourceCounters;
import com.github.laxika.magicalvibes.model.condition.TriggeringCardManaValueIsUncrossedChosenDigit;
import com.github.laxika.magicalvibes.model.condition.TriggeringCardMatches;
import com.github.laxika.magicalvibes.model.condition.TriggeringObjectCondition;
import com.github.laxika.magicalvibes.model.condition.TriggeringPermanentHasGreaterPowerOrToughnessThanSource;
import com.github.laxika.magicalvibes.model.condition.TriggeringPermanentHasKeyword;
import com.github.laxika.magicalvibes.model.condition.TriggeringPermanentHasSubtype;
import com.github.laxika.magicalvibes.model.condition.TriggeringPermanentHasUniqueGreatestPowerAmongAllCreatures;
import com.github.laxika.magicalvibes.model.condition.TriggeringPermanentMatches;
import com.github.laxika.magicalvibes.model.condition.TriggeringPermanentPowerGreaterThanSourcePower;
import com.github.laxika.magicalvibes.model.condition.TriggeringPermanentSharesCreatureTypeWithSource;
import com.github.laxika.magicalvibes.model.condition.TriggeringPermanentToughnessEqualsEventValue;
import com.github.laxika.magicalvibes.model.condition.TriggeringSpellMatches;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.target.TargetLegalityService;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

/** Judges each {@link TriggeringObjectCondition}, a condition about what the trigger event names. */
@RequiredArgsConstructor
final class TriggeringObjectConditionEvaluator {

    private final ConditionEvaluationService conditions;
    private final GameQueryService gameQueryService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final TargetLegalityService targetLegalityService;

    boolean isMet(GameData gameData, TriggeringObjectCondition condition, ConditionContext ctx, Integer eventValue) {
        return switch (condition) {
            // The context carries no triggering spell: EffectResolutionService judges it against the resolving entry's.
            // "If it has a single target": the spell or ability the event was about, as the ability triggers (CR 603.4),
            // judged from the ability's controller and source.
            case TriggeringSpellMatches matches -> ctx.triggeringSpell() != null
                    && targetLegalityService.matchesStackEntryPredicate(gameData, ctx.triggeringSpell(),
                    matches.filter(), ctx.controllerId(), ctx.sourcePermanent(), null, null, ctx.gainLink());
            // "If at least N mana (from creatures) was spent to cast it": what the triggering spell recorded as it became
            // cast, the same as the ability triggers and as it resolves, once the spell has left the stack too.
            case SpellCreatureManaSpentAtLeast c ->
                    ctx.triggeringSpell() != null
                            && ctx.triggeringSpell().creatureManaSpentToCastThisSpell() >= c.minMana();
            case SpellManaValueEqualsSourceCounters c -> {
                Permanent source = conditions.sourcePermanent(gameData, ctx);
                int counterCount = source == null
                        ? -1
                        : c.counterType() == CounterType.ANY
                                ? source.getCounters().values().stream().mapToInt(Integer::intValue).sum()
                                : source.getCounterCount(c.counterType());
                int spellManaValue = eventValue != null ? eventValue : ctx.eventValue();
                yield source != null && spellManaValue == counterCount + c.offset();
            }
            case SpellManaSpentGreaterThanSourcePower ignored -> {
                Permanent source = conditions.sourcePermanent(gameData, ctx);
                yield source != null && ctx.triggeringSpell() != null
                        && ctx.triggeringSpell().manaSpentToCastThisSpell()
                        > gameQueryService.getEffectivePower(gameData, source);
            }
            case SpellManaSpentGreaterThanSourceToughness ignored -> {
                Permanent source = conditions.sourcePermanent(gameData, ctx);
                yield source != null && ctx.triggeringSpell() != null
                        && ctx.triggeringSpell().manaSpentToCastThisSpell()
                        > gameQueryService.getEffectiveToughness(gameData, source);
            }
            case TriggeringPermanentPowerGreaterThanSourcePower ignored -> {
                Permanent source = conditions.sourcePermanent(gameData, ctx);
                if (source == null || ctx.triggeringPermanentPowerAtTrigger() == null) {
                    yield false;
                }
                Permanent triggeringPermanent = ctx.triggeringPermanentId() == null
                        ? null : gameQueryService.findPermanentById(gameData, ctx.triggeringPermanentId());
                int triggeringPower = triggeringPermanent == null
                        ? ctx.triggeringPermanentPowerAtTrigger()
                        : gameQueryService.getEffectivePower(gameData, triggeringPermanent);
                yield triggeringPower > gameQueryService.getEffectivePower(gameData, source);
            }
            case TriggeringPermanentHasGreaterPowerOrToughnessThanSource ignored ->
                    triggeringPermanentHasGreaterPowerOrToughnessThanSource(gameData, ctx);
            case TriggeringPermanentHasUniqueGreatestPowerAmongAllCreatures ignored -> {
                Permanent triggeringPermanent = ctx.triggeringPermanentId() == null
                        ? null : gameQueryService.findPermanentById(gameData, ctx.triggeringPermanentId());
                if (triggeringPermanent == null && ctx.triggeringPermanentId() != null
                        && ctx.sourcePermanent() != null
                        && ctx.triggeringPermanentId().equals(ctx.sourcePermanentId())) {
                    triggeringPermanent = ctx.sourcePermanent();
                }
                if (triggeringPermanent == null) {
                    if (ctx.triggeringPermanentId() == null || ctx.triggeringPermanentPowerAtTrigger() == null) {
                        yield false;
                    }
                    // The creature already left the battlefield: its last known power is compared with
                    // every creature that remains (CR 608.2h).
                    final int lastKnownPower = ctx.triggeringPermanentPowerAtTrigger();
                    yield gameData.playerBattlefields.values().stream()
                            .flatMap(List::stream)
                            .filter(permanent -> gameQueryService.isCreature(gameData, permanent))
                            .allMatch(permanent -> lastKnownPower > gameQueryService.getEffectivePower(gameData, permanent));
                }
                int triggeringPower = gameQueryService.findPermanentById(gameData, triggeringPermanent.getId()) != null
                        ? gameQueryService.getEffectivePower(gameData, triggeringPermanent)
                        : ctx.triggeringPermanentPowerAtTrigger() != null
                        ? ctx.triggeringPermanentPowerAtTrigger()
                        : gameQueryService.ownPower(gameData, triggeringPermanent);
                yield gameQueryService.hasUniqueGreatestPowerAmongAllCreatures(
                        gameData, triggeringPermanent, triggeringPower);
            }
            case TriggeringPermanentMatches c -> {
                Permanent triggeringPermanent = ctx.triggeringPermanentId() == null
                        ? null : gameQueryService.findPermanentById(gameData, ctx.triggeringPermanentId());
                if (triggeringPermanent == null && ctx.triggeringPermanentId() != null) {
                    // The permanent left the battlefield: use its last known information (CR 608.2h).
                    triggeringPermanent = gameData.turnRecords.departedPermanentSnapshots.values().stream()
                            .filter(snapshot -> snapshot.getId().equals(ctx.triggeringPermanentId()))
                            .findFirst().orElse(null);
                }
                if (triggeringPermanent == null && ctx.triggeringPermanentId() == null
                        && ctx.resolvingEntry() != null) {
                    // A delayed ability about a permanent that left ("when that creature dies, if it has an egg counter
                    // on it") records that permanent only as it last existed on the battlefield (CR 603.4, 603.10a).
                    triggeringPermanent = ctx.resolvingEntry().getTriggeringPermanentSnapshot();
                }
                yield triggeringPermanent != null
                        && conditions.matchesPermanent(gameData, triggeringPermanent, c.filter(), ctx);
            }
            case TriggeringPermanentHasKeyword c -> {
                Permanent triggeringPermanent = ctx.triggeringPermanentId() == null
                        ? null : gameQueryService.findPermanentById(gameData, ctx.triggeringPermanentId());
                if (triggeringPermanent == null && ctx.triggeringPermanentId() != null) {
                    // The permanent left the battlefield: use its last known information (CR 608.2h).
                    Permanent lastKnown = gameData.turnRecords.departedPermanentSnapshots.values().stream()
                            .filter(snapshot -> snapshot.getId().equals(ctx.triggeringPermanentId()))
                            .findFirst().orElse(null);
                    if (lastKnown != null) {
                        // Its keywords as it last existed: the floating grants still on its id as well as its own
                        // printed and counter keywords, unless an effect had removed them.
                        yield gameQueryService.hasKeyword(gameData, lastKnown, c.keyword())
                                || (lastKnown.hasKeyword(c.keyword()) && !gameQueryService
                                        .computeStaticBonus(gameData, lastKnown).removedKeywords().contains(c.keyword()));
                    }
                }
                yield triggeringPermanent != null
                        ? gameQueryService.hasKeyword(gameData, triggeringPermanent, c.keyword())
                        : ctx.triggeringCard() != null && ctx.triggeringCard().hasKeyword(c.keyword());
            }
            case TriggeringPermanentToughnessEqualsEventValue ignored -> {
                Permanent triggeringPermanent = ctx.triggeringPermanentId() == null
                        ? null : gameQueryService.findPermanentById(gameData, ctx.triggeringPermanentId());
                yield triggeringPermanent != null
                        && gameQueryService.getEffectiveToughness(gameData, triggeringPermanent)
                        == (eventValue != null ? eventValue : ctx.eventValue());
            }
            case TriggeringPermanentSharesCreatureTypeWithSource ignored -> {
                Permanent source = conditions.sourcePermanent(gameData, ctx);
                Permanent triggeringPermanent = ctx.triggeringPermanentId() == null
                        ? null : gameQueryService.findPermanentById(gameData, ctx.triggeringPermanentId());
                yield source != null && triggeringPermanent != null
                        && gameQueryService.shareCreatureType(gameData, triggeringPermanent, source);
            }
            // "If it shares a mana value with one or more uncrossed digits": the triggering spell as it is on the stack
            // (X the number chosen for it, CR 202.3e; 0 cast face down), else the triggering card (the land played).
            case TriggeringCardManaValueIsUncrossedChosenDigit ignored -> {
                Permanent source = conditions.sourcePermanent(gameData, ctx);
                Integer manaValue = ctx.triggeringSpell() != null
                        ? (ctx.triggeringSpell().isCastFaceDown() ? 0 : gameData.spellManaValueOf(ctx.triggeringSpell()))
                        : ctx.triggeringCard() != null ? gameData.manaValueOf(ctx.triggeringCard()) : null;
                yield source != null && manaValue != null
                        && ConditionEvaluationService.sourceChoices(source, ctx).uncrossedDigitPosition(manaValue) >= 0;
            }
            case TriggeringCardMatches c -> ctx.triggeringCard() != null
                    && predicateEvaluationService.matchesCardPredicate(ctx.triggeringCard(), c.predicate(),
                    ctx.sourceCard() == null ? null : ctx.sourceCard().getId(), gameData, ctx.controllerId(),
                    ctx.sourcePermanentId(), null, ctx.xValue(), ctx.sourcePermanent());
            case TriggeringPermanentHasSubtype c -> {
                Permanent triggeringPermanent = ctx.triggeringPermanentId() == null
                        ? null : gameQueryService.findPermanentById(gameData, ctx.triggeringPermanentId());
                yield triggeringPermanent != null
                        ? gameQueryService.hasEffectiveSubtype(gameData, triggeringPermanent, c.subtype())
                        : ctx.triggeringCard() != null
                        && ctx.triggeringCard().getSubtypes().contains(c.subtype());
            }
            case BlockPairLesserPower c -> {
                Permanent attacker = ctx.triggeringPermanentId() == null
                        ? null : gameQueryService.findPermanentById(gameData, ctx.triggeringPermanentId());
                Permanent blocker = ctx.targetId() == null
                        ? null : gameQueryService.findPermanentById(gameData, ctx.targetId());
                if (attacker == null || blocker == null) {
                    yield false;
                }
                int attackerPower = gameQueryService.getEffectivePower(gameData, attacker);
                int blockerPower = gameQueryService.getEffectivePower(gameData, blocker);
                yield c.lesser() == com.github.laxika.magicalvibes.model.effect.BlockParticipant.BLOCKER
                        ? blockerPower < attackerPower : attackerPower < blockerPower;
            }
        };
    }

    /**
     * Evolve's comparison (CR 702.100a): the triggering permanent and the source, each as it is on the battlefield or
     * as it last existed there (CR 608.2h); a permanent on the battlefield that isn't a creature never compares
     * (CR 702.100c).
     */
    private boolean triggeringPermanentHasGreaterPowerOrToughnessThanSource(GameData gameData, ConditionContext ctx) {
        int[] triggering = creatureStats(gameData, ctx.triggeringPermanentId(), null);
        int[] source = creatureStats(gameData, ctx.sourcePermanentId(), ctx.sourcePermanent());
        return triggering != null && source != null
                && (triggering[0] > source[0] || triggering[1] > source[1]);
    }

    /**
     * The power and toughness of the permanent {@code permanentId}: its current ones while it is on the battlefield
     * ({@code null} if it isn't a creature), else its last-known ones, from its departure snapshot or else
     * {@code fallback}; {@code null} when nothing is known.
     */
    private int[] creatureStats(GameData gameData, UUID permanentId, Permanent fallback) {
        Permanent live = permanentId == null ? null : gameQueryService.findPermanentById(gameData, permanentId);
        if (live != null) {
            return gameQueryService.isCreature(gameData, live)
                    ? new int[]{gameQueryService.getEffectivePower(gameData, live),
                    gameQueryService.getEffectiveToughness(gameData, live)}
                    : null;
        }
        Permanent lastKnown = permanentId == null ? null : gameData.turnRecords.departedPermanentSnapshots.values().stream()
                .filter(snapshot -> snapshot.getId().equals(permanentId))
                .findFirst().orElse(fallback);
        if (lastKnown == null) {
            return null;
        }
        return new int[]{
                lastKnown.getLastKnownPower() != null ? lastKnown.getLastKnownPower()
                        : gameQueryService.getEffectivePower(gameData, lastKnown),
                lastKnown.getLastKnownToughness() != null ? lastKnown.getLastKnownToughness()
                        : gameQueryService.getEffectiveToughness(gameData, lastKnown)};
    }
}
