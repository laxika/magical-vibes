package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.rules.DamageHistory;
import com.github.laxika.magicalvibes.model.rules.DamageRecord;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.SaturatingMath;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.condition.EventValueAtLeast;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DamageSource;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect.ExcessRead;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect.ExcessRedirect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect.ExileIfItWouldDie;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect.Recipient;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.ExileTopCardMayPlayThisTurnEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.LookAtTopCardsEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.effect.PerpetuallyBoostCardEffect;
import com.github.laxika.magicalvibes.model.effect.PlayerSubject;
import com.github.laxika.magicalvibes.model.effect.PreventTargetCreatureRegenerationThisTurnEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameOutcomeService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.ConditionContext;
import com.github.laxika.magicalvibes.service.effect.ConditionEvaluationService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Resolves {@link DealDamageEffect}. Every targeted recipient is dealt the damage through one permanent-damage path,
 * {@link DamageSupport#resolveAnyTargetDamage} (every prevention is an option of the recipient's damage pool, ordered
 * by its controller, CR 616.1), with one dealer, one unpreventable flag, one excess-damage tracker and the DEAL_DAMAGE
 * step begun for every kind (CR 608.2c).
 *
 * <ul>
 *   <li><b>Targets.</b> The any-target, player-or-planeswalker and permanent kinds deal to one target: the entry's
 *       target, or the first of target group {@code targetGroup}'s. The creature and creature-or-planeswalker kinds
 *       deal to each of the effect's targets ("each of up to two target creatures", Dual Shot) when it has several
 *       or none is the entry's own. The any-target kind can't take that loop: an unbound any-target part of a
 *       two-target spell (Magma Burst kicked) would be dealt to the other part's target too.</li>
 *   <li><b>Dealer.</b> The ability's source, or with {@link DamageSource#TRIGGERING_PERMANENT} the permanent the
 *       trigger event was about, as it is or most recently existed (CR 608.2h), through
 *       {@link DamageSupport#entryDealtByTriggeringPermanent}: its lifelink, deathtouch and infect apply. The amount
 *       is evaluated against the dealer.</li>
 *   <li><b>Excess</b> (CR 120.4a, 120.10): written to the entry's event value when a later step of the entry reads it
 *       and the amount doesn't itself read the event value: over lethal damage for a creature (1 with the dealer's
 *       deathtouch), over loyalty for a planeswalker (its toughness when that is its loyalty), over defense for a
 *       battle, the greatest for several types. With {@link ExcessRedirect} the excess, worked out before the damage,
 *       is dealt to the target creature's controller instead in the same damage event (CR 120.4a) and is the event
 *       value.</li>
 *   <li><b>The attacked player or planeswalker</b> ({@link Recipient#PLAYER_OR_PLANESWALKER_ATTACKED}): through the
 *       targets' path with {@link #attackedBy} as its one recipient, targeting nothing.</li>
 *   <li><b>Players</b> ({@link Recipient#PLAYERS}, {@link Recipient#PLAYER_OR_THEIR_PLANESWALKER}): see
 *       {@link #damagePlayers}.</li>
 *   <li><b>Non-target subjects</b> (creature kind): {@code source()} through the same path; {@code triggering()} and
 *       {@code thisWay(kind)} with the targeted-creature prevention check; the Aura subjects with the Aura, as it is
 *       or last existed, dealing the damage.</li>
 *   <li><b>Other dealers</b>: permanents that deal the damage themselves ({@link #damageByDealers}), or cards
 *       outside the battlefield ({@link #damageByCards}).</li>
 *   <li><b>A division as it resolves</b> among a set's permanents: see {@link #damageDivided}.</li>
 * </ul>
 */
@Component
@RequiredArgsConstructor
public class DealDamageEffectHandler implements NormalEffectHandlerBean {

    private final DamageSupport damageSupport;
    private final GameQueryService gameQueryService;
    private final GameOutcomeService gameOutcomeService;
    private final AmountEvaluationService amountEvaluationService;
    private final ConditionEvaluationService conditionEvaluationService;
    private final SubjectResolutionService subjectResolutionService;
    private final PlayerInputService playerInputService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return DealDamageEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        // The damage this step deals is added to its result as each damage event is dealt (DamageSupport).
        entry.recordStep(StepKind.DEAL_DAMAGE, StepOutcome.NONE);
        DealDamageEffect e = (DealDamageEffect) effect;
        if (e.divisionChooser() != null) {
            damageDivided(gameData, entry, e);
            return;
        }
        if (e.dealers() != null) {
            damageByDealers(gameData, entry, e);
            return;
        }
        if (e.dealerCards() != null) {
            damageByCards(gameData, entry, e);
            return;
        }
        if (e.recipient().namesPlayers()) {
            damagePlayers(gameData, entry, e);
            return;
        }
        if (e.recipient() == Recipient.EACH_PERMANENT) {
            damageEachPermanent(gameData, entry, e);
            return;
        }
        if (e.recipient() == Recipient.EACH_TARGET) {
            damageEachTarget(gameData, entry, e);
            return;
        }
        if (e.recipient() == Recipient.PLAYER_OR_PLANESWALKER_ATTACKED) {
            damageTargets(gameData, entry, e);
            return;
        }
        switch (e.subject()) {
            case PermanentSubject.Source ignored -> damageSource(gameData, entry, e);
            case PermanentSubject.Triggering ignored -> damageTriggeringPermanent(gameData, entry, e);
            case PermanentSubject.Attached ignored -> damageAuraHost(gameData, entry, e);
            case PermanentSubject.AttachedAtTrigger ignored -> damageAuraHost(gameData, entry, e);
            case PermanentSubject.ThisWay ignored -> damageNamedThisWay(gameData, entry, e);
            case PermanentSubject.AttachedTo ignored -> damageNamedThisWay(gameData, entry, e);
            default -> damageTargets(gameData, entry, e);
        }
    }

    private void damageTargets(GameData gameData, StackEntry entry, DealDamageEffect e) {
        if (e.recordDamageDealt()) {
            entry.setEventValue(0);
        }

        StackEntry dealing = entry;
        Permanent dealer;
        if (e.damageSource() == DamageSource.TRIGGERING_PERMANENT) {
            dealing = damageSupport.entryDealtByTriggeringPermanent(gameData, entry);
            if (dealing == null) {
                return;
            }
            dealing.setTriggeringPermanentId(entry.getTriggeringPermanentId());
            dealer = gameQueryService.findPermanentById(gameData, dealing.getSourcePermanentId());
            if (dealer == null) {
                dealer = dealing.getSourcePermanentSnapshot();
            }
        } else {
            dealer = entry.getSourcePermanentId() != null
                    ? gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId())
                    : null;
            if (dealer == null) {
                dealer = entry.getSourcePermanentSnapshot();
            }
        }
        int damage = amountEvaluationService.evaluate(gameData, e.damage(), AmountContext.forStackEntry(entry, dealer));

        List<UUID> targets = targetsOf(gameData, entry, e);
        if (targets.isEmpty()) {
            return;
        }
        boolean single = targets.size() == 1;

        if (e.preventRegenerationWithoutDamage() || e.exile() == ExileIfItWouldDie.TARGET) {
            for (UUID targetId : targets) {
                Permanent target = gameQueryService.findPermanentById(gameData, targetId);
                if (target == null) continue;
                boolean anyTargetCreature = gameQueryService.isCreature(gameData, target);
                if (e.preventRegenerationWithoutDamage() && anyTargetCreature) {
                    gameData.addEffectOnPermanent(entry, new PreventTargetCreatureRegenerationThisTurnEffect(),
                            target.getId(), Duration.UNTIL_END_OF_TURN);
                }
                // "If that creature would die this turn": marked whether or not it is dealt damage.
                if (e.exile() == ExileIfItWouldDie.TARGET
                        && (e.recipient() != Recipient.ANY_TARGET || anyTargetCreature)) {
                    gameData.exileInsteadOfDying(entry, target.getId());
                }
            }
        }

        boolean redirectsExcess = e.excessRedirect() != ExcessRedirect.NONE;
        boolean readsCreaturesExcess = e.excessRead() == ExcessRead.CREATURES_DEALT_DAMAGE;
        ExcessBaseline excess = single && !redirectsExcess && !readsCreaturesExcess && tracksExcess(entry, e)
                ? excessBaseline(gameData, dealing, targets.getFirst())
                : null;
        Map<UUID, ExcessBaseline> creatureBaselines = single && readsCreaturesExcess && tracksExcess(entry, e)
                ? creatureBaselines(gameData, dealing) : null;
        int redirected = 0;
        int damageBefore = DamageHistory.mark(gameData.turnHistory());
        UUID damageSourceId = dealing.getSourcePermanentId() != null
                ? dealing.getSourcePermanentId() : dealing.getEffectiveDamageSourceCard().getId();

        // "The damage can't be prevented" (CR 615.12) holds for this one damage event: the flag is raised only around
        // dealing it and always dropped again.
        boolean unpreventable = e.alwaysUnpreventable() || e.unpreventableWhen() != null
                && conditionEvaluationService.isMet(gameData, e.unpreventableWhen(), ConditionContext.forStackEntry(entry));
        boolean cantRegenerate = e.cantRegenerate() && !e.preventRegenerationWithoutDamage();
        boolean cantBeRedirected = unpreventable && e.cantBeRedirectedWhenUnpreventable();
        boolean previousUnpreventable = gameData.unpreventableDamageInProgress;
        boolean previousExilesCreaturesDamaged = dealing.isExilesCreaturesDamaged();
        dealing.setExilesCreaturesDamaged(e.exile() == ExileIfItWouldDie.DAMAGED_CREATURE);
        gameData.unpreventableDamageInProgress = previousUnpreventable || unpreventable;
        int damageDealt = 0;
        try {
            for (UUID targetId : targets) {
                ExcessToController toController = excessToController(gameData, dealing, e, dealer, targetId, damage);
                damageDealt = damageSupport.resolveAnyTargetDamage(gameData, dealing, targetId,
                        damage - toController.excess(), cantRegenerate, cantBeRedirected);
                redirected = toController.deal(damageSupport, gameData, dealing);
            }
        } finally {
            gameData.unpreventableDamageInProgress = previousUnpreventable;
            dealing.setExilesCreaturesDamaged(previousExilesCreaturesDamaged);
        }
        if (dealing != entry) {
            entry.addToStep(StepKind.DEAL_DAMAGE, dealing.getResolutionResults().outcome(StepKind.DEAL_DAMAGE));
        }

        if (e.exile() == ExileIfItWouldDie.DAMAGED_PERMANENT) {
            markDamagedPermanentsForExile(gameData, entry, damageBefore);
        }
        if (e.recordDamageDealt()) {
            entry.setEventValue(DamageHistory.since(gameData.turnHistory(), damageBefore).stream()
                    .filter(DamageHistory.by(damageSourceId)).mapToInt(DamageRecord::amount).sum());
        }
        if (excess != null) {
            entry.setEventValue(excess.excessOf(damageSupport, damageDealt));
        }
        if (creatureBaselines != null) {
            entry.setEventValue(excessDealtToCreatures(gameData, creatureBaselines, damageBefore));
        }
        if (redirectsExcess && single && tracksExcess(entry, e)) {
            entry.setEventValue(redirected);
        }
        gameOutcomeService.checkWinCondition(gameData);
    }

    /**
     * The part of {@code damage} to target {@code targetId} dealt to its controller instead (CR 120.4a): worked out
     * before the damage from the amount itself, ignoring replacement and prevention, indestructible and damage
     * already lethal aside (the rulings of Flame Spill, Ram Through and Megatron), the greatest over the creature,
     * planeswalker and battle it is, with the dealer's deathtouch; none without the rider, or with
     * {@link ExcessRedirect#TO_CONTROLLER_IF_DEALER_HAS_TRAMPLE} when the dealer, as it is or last existed, lacks
     * trample (CR 608.2h). The creature's part and the controller's part are dealt in the effect's one damage event.
     */
    private ExcessToController excessToController(GameData gameData, StackEntry dealing, DealDamageEffect e,
                                                  Permanent dealer, UUID targetId, int damage) {
        if (e.excessRedirect() == ExcessRedirect.NONE || damage <= 0 || gameData.playerIds.contains(targetId)) {
            return ExcessToController.NONE;
        }
        if (e.excessRedirect() == ExcessRedirect.TO_CONTROLLER_IF_DEALER_HAS_TRAMPLE
                && !gameQueryService.sourceHasKeyword(gameData, dealing, dealer, Keyword.TRAMPLE)) {
            return ExcessToController.NONE;
        }
        UUID controllerId = gameQueryService.findPermanentController(gameData, targetId);
        if (controllerId == null) {
            return ExcessToController.NONE;
        }
        int excess = excessBaseline(gameData, dealing, targetId).excessOf(damageSupport, damage);
        return new ExcessToController(controllerId, Math.min(excess, damage));
    }

    /** The excess of one target creature's damage, dealt to its controller ({@code controllerId}) instead. */
    private record ExcessToController(UUID controllerId, int excess) {

        static final ExcessToController NONE = new ExcessToController(null, 0);

        /** Deals the excess to the controller through {@code dealing}; returns the excess. */
        int deal(DamageSupport damageSupport, GameData gameData, StackEntry dealing) {
            if (excess > 0) {
                damageSupport.dealDamageToPlayer(gameData, dealing, controllerId, excess);
            }
            return excess;
        }
    }

    /**
     * The recipients of a targeted damage effect: the any-target kind's one target (its group's when it names one);
     * the player-or-planeswalker and permanent kinds' entry target; the creature kinds' each target of the effect
     * when there are several or the entry has no single target, else its one target creature. A permanent that can't
     * be dealt damage (CR 120.1) and a player for a creature kind are left out.
     */
    private List<UUID> targetsOf(GameData gameData, StackEntry entry, DealDamageEffect e) {
        Integer group = e.recipient() != Recipient.ANY_TARGET && e.subject() instanceof PermanentSubject.Target target
                ? target.group() : null;
        List<UUID> candidates = group != null ? entry.targetsForGroup(group) : switch (e.recipient()) {
            case ANY_TARGET -> {
                UUID targetId = entry.isTargetIdOverriddenForEffectResolution() || e.targetGroup() < 0
                        ? entry.getTargetId()
                        : entry.targetsForGroup(e.targetGroup()).stream().findFirst().orElse(null);
                yield targetId == null ? List.of() : List.of(targetId);
            }
            case PLAYER_OR_PLANESWALKER, PERMANENT ->
                    entry.getTargetId() == null ? List.of() : List.of(entry.getTargetId());
            case PLAYER_OR_PLANESWALKER_ATTACKED -> attackedBy(gameData, entry, e);
            case CREATURE, CREATURE_OR_PLANESWALKER -> {
                List<UUID> effectTargets = entry.targetsForEffect(e);
                if (effectTargets != null && !effectTargets.isEmpty()
                        && (effectTargets.size() > 1 || entry.getTargetId() == null)) {
                    yield effectTargets;
                }
                yield entry.getTargetId() == null ? List.of() : List.of(entry.getTargetId());
            }
            case PLAYERS, PLAYER_OR_THEIR_PLANESWALKER, EACH_PERMANENT, EACH_TARGET ->
                    throw new IllegalStateException("Not one target's damage: " + e.recipient());
        };
        boolean playersAllowed = e.recipient() == Recipient.ANY_TARGET
                || e.recipient() == Recipient.PLAYER_OR_PLANESWALKER
                || e.recipient() == Recipient.PLAYER_OR_PLANESWALKER_ATTACKED;
        List<UUID> recipients = new ArrayList<>(candidates.size());
        for (UUID targetId : candidates) {
            if (gameData.playerIds.contains(targetId)) {
                if (playersAllowed) recipients.add(targetId);
                continue;
            }
            Permanent permanent = gameQueryService.findPermanentById(gameData, targetId);
            if (permanent != null && damageSupport.isAnyTargetDamageRecipient(gameData, permanent)) {
                recipients.add(targetId);
            }
        }
        return recipients;
    }

    /**
     * {@link Recipient#PLAYER_OR_PLANESWALKER_ATTACKED}: the player or planeswalker the attacking creature the subject
     * names is attacking, read from the creature as it is (none once it was removed from combat, CR 506.4), else, once
     * it left the battlefield, as it last existed (CR 608.2h): the one it was attacking as the ability triggered. A
     * battle, or a permanent that is no longer a planeswalker, is no recipient.
     */
    private List<UUID> attackedBy(GameData gameData, StackEntry entry, DealDamageEffect e) {
        Permanent attacker = subjectResolutionService.permanentIds(gameData, entry, e, e.subject()).stream()
                .map(id -> gameQueryService.findPermanentById(gameData, id))
                .filter(Objects::nonNull)
                .findFirst().orElse(null);
        UUID attacked = attacker != null ? attacker.getAttackTarget() : entry.getAttackedTargetId();
        if (attacked == null || gameData.playerIds.contains(attacked)) {
            return attacked == null ? List.of() : List.of(attacked);
        }
        Permanent planeswalker = gameQueryService.findPermanentById(gameData, attacked);
        return planeswalker != null && gameQueryService.isPlaneswalker(gameData, planeswalker)
                ? List.of(attacked) : List.of();
    }

    /**
     * Whether a later step of the entry reads this effect's excess damage from the event value: a condition on it,
     * or an amount of it ("that much", "the excess"). Not when the damage amount itself is the event value, nor when
     * the effect records the damage dealt instead.
     */
    private boolean tracksExcess(StackEntry entry, DealDamageEffect e) {
        return !e.recordDamageDealt()
                && !amountEvaluationService.referencesEventValue(e.damage())
                && entry.getEffectsToResolve().stream().anyMatch(this::readsExcessDamage);
    }

    private boolean readsExcessDamage(CardEffect effect) {
        if (effect instanceof ConditionalEffect conditional) {
            return conditional.condition() instanceof EventValueAtLeast
                    || readsExcessDamage(conditional.wrapped());
        }
        if (effect instanceof LookAtTopCardsEffect look) {
            return amountEvaluationService.referencesEventValue(look.lookCount());
        }
        if (effect instanceof ExileTopCardMayPlayThisTurnEffect exile) {
            return amountEvaluationService.referencesEventValue(exile.count());
        }
        if (effect instanceof BoostEffect boost && (boost.subject() instanceof PermanentSubject.TriggeringAttackers
                || boost.subject() instanceof PermanentSubject.ControlledBy set
                        && set.players() instanceof PlayerSubject.You)) {
            return amountEvaluationService.referencesEventValue(boost.powerBoost())
                    || amountEvaluationService.referencesEventValue(boost.toughnessBoost());
        }
        if (effect instanceof DealDamageEffect playerDamage && playerDamage.recipient() == Recipient.PLAYERS) {
            return Subjects.controllerOf(Subjects.target()).equals(playerDamage.players())
                    && amountEvaluationService.referencesEventValue(playerDamage.damage());
        }
        if (effect instanceof PerpetuallyBoostCardEffect boost) {
            return amountEvaluationService.referencesEventValue(boost.powerBoost())
                    || amountEvaluationService.referencesEventValue(boost.toughnessBoost());
        }
        if (effect instanceof GainLifeEffect gainLife) {
            return amountEvaluationService.referencesEventValue(gainLife.amount());
        }
        return effect instanceof CreateTokenEffect createToken
                && amountEvaluationService.referencesEventValue(createToken.amount());
    }

    /** What excess damage to a permanent is measured against, as it was before the damage (CR 120.10). */
    private record ExcessBaseline(boolean creature, int lethalDamageThreshold, int markedDamage, boolean deathtouch,
                                  boolean planeswalker, int loyalty, boolean battle, int defense) {

        int excessOf(DamageSupport damageSupport, int damageDealt) {
            return damageSupport.computeExcessDamageToAnyTarget(damageDealt, creature, lethalDamageThreshold,
                    markedDamage, deathtouch, planeswalker, loyalty, battle, defense);
        }
    }

    /**
     * The baselines of every creature on the battlefield, as they are before the damage (CR 120.10), for
     * {@link ExcessRead#CREATURES_DEALT_DAMAGE}: the damage may be redirected to any of them.
     */
    private Map<UUID, ExcessBaseline> creatureBaselines(GameData gameData, StackEntry dealing) {
        Map<UUID, ExcessBaseline> baselines = new HashMap<>();
        gameData.forEachPermanent((controllerId, permanent) -> {
            if (gameQueryService.isCreature(gameData, permanent)) {
                baselines.put(permanent.getId(), excessBaseline(gameData, dealing, permanent.getId()));
            }
        });
        return baselines;
    }

    /**
     * "Excess damage dealt to a creature this way": the excess of each creature dealt damage by this damage event,
     * measured against its baseline from before it (CR 120.4a, 120.10), summed.
     */
    private int excessDealtToCreatures(GameData gameData, Map<UUID, ExcessBaseline> baselines, int damageBefore) {
        List<DamageRecord> dealtThisWay = DamageHistory.since(gameData.turnHistory(), damageBefore);
        int total = 0;
        for (Map.Entry<UUID, ExcessBaseline> creature : baselines.entrySet()) {
            int dealt = dealtThisWay.stream().filter(DamageHistory.toPermanent(creature.getKey()))
                    .mapToInt(DamageRecord::amount).sum();
            if (dealt > 0) {
                total = SaturatingMath.add(total, creature.getValue().excessOf(damageSupport, dealt));
            }
        }
        return total;
    }

    /** The baseline of {@code targetId}; a player is dealt no excess damage (all zero). */
    private ExcessBaseline excessBaseline(GameData gameData, StackEntry dealing, UUID targetId) {
        Permanent target = gameData.playerIds.contains(targetId)
                ? null : gameQueryService.findPermanentById(gameData, targetId);
        if (target == null) {
            return new ExcessBaseline(false, 0, 0, false, false, 0, false, 0);
        }
        boolean creature = gameQueryService.isCreature(gameData, target);
        boolean planeswalker = target.getCard().hasType(CardType.PLANESWALKER)
                || gameQueryService.isPlaneswalker(gameData, target);
        int loyalty = planeswalker && gameQueryService.isToughnessAsLoyaltyPermanent(gameData, target)
                ? gameQueryService.getEffectiveToughness(gameData, target)
                : target.getCounterCount(CounterType.LOYALTY);
        return new ExcessBaseline(creature,
                creature ? gameQueryService.getLethalDamageThreshold(gameData, target) : 0,
                target.getMarkedDamage(),
                gameQueryService.sourceHasKeyword(gameData, dealing, null, Keyword.DEATHTOUCH),
                planeswalker, loyalty,
                target.getCard().hasType(CardType.BATTLE), target.getCounterCount(CounterType.DEFENSE));
    }

    /**
     * Marks each permanent this effect actually dealt damage to so it is exiled instead of dying this turn
     * ("a permanent dealt damage this way"); a target whose damage was prevented or was zero is not marked.
     */
    private void markDamagedPermanentsForExile(GameData gameData, StackEntry entry, int damageBefore) {
        Set<UUID> damaged = DamageHistory.permanentsDealtDamage(DamageHistory.since(gameData.turnHistory(), damageBefore));
        for (List<Permanent> battlefield : gameData.playerBattlefields.values()) {
            for (Permanent permanent : battlefield) {
                if (damaged.contains(permanent.getId())) {
                    gameData.exileInsteadOfDying(entry, permanent.getId());
                }
            }
        }
    }

    /**
     * "Deals N damage to each [permanent of a set] [and each player]": the set is found once through
     * {@link SubjectResolutionService} as the effect is applied (CR 608.2h) and the amount evaluated once, against the
     * dealer as it is or last existed and the resolving entry's values ("that much"), or with
     * {@code amountForEachRecipient} for each permanent with it as the amount's source, every amount fixed before any
     * damage; each of its creatures, planeswalkers and battles (CR 120.1), then each player {@code players} names, is
     * dealt the damage in the effect's one damage event, every prevention (protection included) an option of its
     * damage pool (CR 616.1). With {@link DamageSource#TRIGGERING_PERMANENT} the permanent the trigger event was about
     * deals it ("it deals 4 damage to each creature blocking it", Ib Halfheart; "it deals that much damage to each
     * other creature and each player", Arcbond): the set is then found with that permanent as the source, and its
     * damage is this step's. The riders: a creature (a permanent) dealt damage this way is exiled instead if it would
     * die this turn, and a creature dealt damage this way can't be regenerated this turn (CR 701.19c).
     */
    private void damageEachPermanent(GameData gameData, StackEntry entry, DealDamageEffect e) {
        StackEntry dealing = e.damageSource() == DamageSource.TRIGGERING_PERMANENT
                ? damageSupport.entryDealtByTriggeringPermanent(gameData, entry) : entry;
        if (dealing == null) {
            return;
        }
        if (e.subject() instanceof PermanentSubject.ControlledBy set
                && subjectResolutionService.players(gameData, dealing, e, set.players()).isEmpty()) {
            return;
        }
        Permanent dealer = dealerOf(gameData, dealing);
        int damage = amountEvaluationService.evaluate(gameData, e.damage(), AmountContext.forStackEntry(entry, dealer));
        // Only a creature, planeswalker or battle can be dealt damage (CR 120.1): a set whose filter admits a land
        // ("each creature without flying" written without the creature filter) deals it none.
        List<Permanent> recipients = subjectResolutionService.permanents(gameData, dealing, e, e.subject()).stream()
                .filter(permanent -> damageSupport.isAnyTargetDamageRecipient(gameData, permanent))
                .toList();
        Map<UUID, Integer> amounts = new HashMap<>();
        for (Permanent permanent : recipients) {
            amounts.put(permanent.getId(), e.amountForEachRecipient()
                    ? amountEvaluationService.evaluate(gameData, e.damage(), AmountContext.forStackEntry(entry, permanent))
                    : damage);
        }
        boolean exileCreatures = e.exile() == ExileIfItWouldDie.DAMAGED_CREATURE
                || e.exile() == ExileIfItWouldDie.DAMAGED_PERMANENT;
        int damageBefore = DamageHistory.mark(gameData.turnHistory());
        boolean previousExilesCreaturesDamaged = dealing.isExilesCreaturesDamaged();
        dealing.setExilesCreaturesDamaged(previousExilesCreaturesDamaged || exileCreatures);
        try {
            damageSupport.damageFilteredCreatures(gameData, dealing, permanent -> amounts.get(permanent.getId()),
                    recipients, permanent -> true, exileCreatures, e.cantRegenerate());
            if (e.players() != null) {
                for (UUID playerId : subjectResolutionService.players(gameData, dealing, e, e.players())) {
                    damageSupport.dealDamageToPlayer(gameData, dealing, playerId, damage);
                }
            }
        } finally {
            dealing.setExilesCreaturesDamaged(previousExilesCreaturesDamaged);
        }
        if (e.exile() == ExileIfItWouldDie.DAMAGED_PERMANENT) {
            markDamagedPermanentsForExile(gameData, dealing, damageBefore);
        }
        if (dealing != entry) {
            entry.addToStep(StepKind.DEAL_DAMAGE, dealing.getResolutionResults().outcome(StepKind.DEAL_DAMAGE));
        }
        gameOutcomeService.checkWinCondition(gameData);
    }

    /**
     * "[Dealer] deals [amount] damage divided as [chooser] chooses among any number of [the set]"
     * ({@link DealDamageEffect#dividedAsChosenBy}). The dealer is a target permanent as it is, nothing once it has left
     * (CR 608.2b) unless an earlier step of this resolution removed it, then as it last existed (CR 608.2h); else the
     * source or the triggering permanent, as it is or last existed. The amount is read against the dealer as this step
     * applies (0 deals nothing, CR 120.8). The candidates are the set's permanents that can be dealt damage (CR 120.1)
     * and can be chosen ({@link GameQueryService#cantBeChosen}). The chooser, read as it is or as it last was ("its
     * controller", CR 608.2h), divides the amount among any number of them as the effect resolves (CR 608.2d): asked
     * about each candidate in turn, 0 to what is left, the last candidate, or the only one, getting the rest unasked.
     * The answers are staged in {@code GameData.pendingETBDamageAssignments}, the step running again after each answer
     * before it changes anything. Then the dealer deals each its share in one damage event, through its own entry so
     * the damage has its characteristics (CR 120.3, {@link DamageSupport#entryDealtByPermanent}).
     */
    private void damageDivided(GameData gameData, StackEntry entry, DealDamageEffect e) {
        Map<UUID, Integer> divided = takeDivisionSoFar(gameData);
        Permanent dealer;
        StackEntry dealing;
        if (e.dealers() != null) {
            UUID dealerId = subjectResolutionService.permanentIds(gameData, entry, e, e.dealers()).stream()
                    .findFirst().orElse(null);
            dealer = dealerId == null ? null : leftThisResolution(entry, dealerId)
                    ? damageSupport.dealerAsItIsOrWas(gameData, entry, dealerId)
                    : gameQueryService.findPermanentById(gameData, dealerId);
            UUID controllerId = dealer == null ? null : damageSupport.dealerControllerId(gameData, entry, dealer);
            dealing = controllerId == null ? null
                    : damageSupport.entryDealtByPermanent(gameData, entry, dealer, controllerId);
        } else {
            dealing = e.damageSource() == DamageSource.TRIGGERING_PERMANENT
                    ? damageSupport.entryDealtByTriggeringPermanent(gameData, entry) : entry;
            dealer = dealing == null ? null : dealerOf(gameData, dealing);
        }
        if (dealing == null) {
            return;
        }
        int total = amountEvaluationService.evaluate(gameData, e.damage(), AmountContext.forStackEntry(entry, dealer));
        List<Permanent> recipients = subjectResolutionService.permanents(gameData, entry, e, e.subject()).stream()
                .filter(permanent -> damageSupport.isAnyTargetDamageRecipient(gameData, permanent))
                .filter(permanent -> !gameQueryService.cantBeChosen(gameData, permanent))
                .toList();
        UUID chooserId = subjectResolutionService.players(gameData, entry, e, e.divisionChooser()).stream()
                .findFirst().orElse(null);
        if (total <= 0 || recipients.isEmpty() || chooserId == null) {
            return;
        }
        Map<UUID, Integer> shares = new LinkedHashMap<>();
        int left = total;
        for (int i = 0; i < recipients.size(); i++) {
            UUID recipientId = recipients.get(i).getId();
            int share = i == recipients.size() - 1 || left == 0 ? left
                    : Math.min(left, divided.getOrDefault(recipientId, -1));
            if (share < 0) {
                gameData.pendingETBDamageAssignments = divided;
                gameData.pendingDividedDamageTargetId = recipientId;
                playerInputService.beginResolutionDivisionChoice(gameData, chooserId, recipientId, left,
                        divisionPrompt(gameData, entry, dealer, recipients.get(i), left),
                        GameText.of(FaceDownVisibility.ref(gameData, entry)));
                return;
            }
            shares.put(recipientId, share);
            left -= share;
        }
        boolean previousUnpreventable = gameData.unpreventableDamageInProgress;
        gameData.unpreventableDamageInProgress = previousUnpreventable
                || e.dealers() != null && gameQueryService.damageCantBePreventedFromSource(gameData, dealer);
        try {
            damageSupport.damageFilteredCreatures(gameData, dealing, permanent -> shares.get(permanent.getId()),
                    recipients, permanent -> shares.get(permanent.getId()) > 0, false, false);
        } finally {
            gameData.unpreventableDamageInProgress = previousUnpreventable;
        }
        if (dealing != entry) {
            entry.addToStep(StepKind.DEAL_DAMAGE, dealing.getResolutionResults().outcome(StepKind.DEAL_DAMAGE));
        }
        gameOutcomeService.checkWinCondition(gameData);
    }

    /**
     * The shares of a division answered so far, the answer just given included, cleared from {@code GameData}: a
     * division asked again stages them again.
     */
    private static Map<UUID, Integer> takeDivisionSoFar(GameData gameData) {
        Map<UUID, Integer> divided = new LinkedHashMap<>(gameData.pendingETBDamageAssignments);
        UUID answered = gameData.pendingDividedDamageTargetId;
        if (answered != null && gameData.chosenXValue != null) {
            divided.put(answered, gameData.chosenXValue);
        }
        gameData.chosenXValue = null;
        gameData.pendingDividedDamageTargetId = null;
        gameData.pendingETBDamageAssignments = Map.of();
        return divided;
    }

    /** "[Dealer] — Choose how much of the N damage left to divide [recipient] is dealt." */
    private static GameText divisionPrompt(GameData gameData, StackEntry entry, Permanent dealer, Permanent recipient,
                                           int left) {
        GameText.Builder prompt = GameText.builder();
        prompt = dealer != null ? prompt.ref(FaceDownVisibility.ref(gameData, dealer))
                : prompt.ref(FaceDownVisibility.ref(gameData, entry));
        return prompt.text(" — Choose how much of the " + left + " damage left to divide ")
                .ref(FaceDownVisibility.ref(gameData, recipient)).text(" is dealt.").build();
    }

    /**
     * "Deals N damage to each of [up to] N targets": the amount is evaluated once and each of the effect's targets
     * still on the battlefield or in the game is dealt the full amount (CR 115.4), a player through the player
     * damage pool, a permanent through its own; one damage event.
     */
    private void damageEachTarget(GameData gameData, StackEntry entry, DealDamageEffect e) {
        List<UUID> targets = entry.isTargetIdsFromAssignments()
                ? entry.getTargetIds()
                : entry.targetsForEffect(e);
        if (targets.isEmpty()) {
            if (entry.getTargetId() == null) {
                return;
            }
            targets = List.of(entry.getTargetId());
        }
        int damage = amountEvaluationService.evaluate(gameData, e.damage(),
                AmountContext.forStackEntry(entry, dealerOf(gameData, entry)));
        for (UUID targetId : targets) {
            if (gameData.playerIds.contains(targetId)) {
                damageSupport.dealDamageToPlayer(gameData, entry, targetId, damage);
                continue;
            }
            Permanent permanent = gameQueryService.findPermanentById(gameData, targetId);
            if (permanent != null) {
                damageSupport.dealCreatureDamage(gameData, entry, permanent, damage);
            }
        }
        gameOutcomeService.checkWinCondition(gameData);
    }

    /**
     * Damage each permanent {@code dealers} names deals itself (CR 120.1; CR 608.2h: the object as it exists, or as it
     * most recently existed, does it). The recipients are found once, before any damage (CR 608.2h): the effect's
     * targets (a target group's for the bite), the source ("to this creature"), the permanent the trigger event was
     * about ("to that creature"), each dealer itself ("deals damage to
     * itself", {@code eachToItself}; "to the creature it's attached to", {@code eachToAttachedCreature}), each
     * permanent of a set with the
     * players {@code players} names, or the players. Then each dealer in turn: a target dealer as it is, nothing once
     * it has left (CR 608.2b; a noncreature has no power, CR 208.3, so a power amount is 0), unless an earlier step of
     * this resolution removed it ({@link #leftThisResolution}); any other, and that one, as it is or last existed
     * ({@link DamageSupport#dealerAsItIsOrWas}); its amount evaluated with it as the amount's source (0 deals nothing,
     * CR 120.8); its damage dealt through {@link DamageSupport#entryDealtByPermanent}, so it is the source with its
     * own colours, lifelink, deathtouch, infect and wither, and every prevention and protection is an option of the
     * recipient's damage pool (CR 616.1); "damage this deals can't be prevented" is the dealer's (CR 615.12). "Its controller" / "its owner" of the dealers is each dealer's own. Each
     * dealer's damage is added to this step's DEAL_DAMAGE result; the excess over one target is tracked against the
     * dealer's deathtouch (CR 120.4a). Several dealers deal their damage at once ({@link DamageSupport#dealAtOnce}):
     * a recipient of them all is dealt it in one event.
     */
    private void damageByDealers(GameData gameData, StackEntry entry, DealDamageEffect e) {
        List<UUID> dealerIds = subjectResolutionService.permanentIds(gameData, entry, e, e.dealers());
        if (dealerIds.isEmpty()) {
            return;
        }
        boolean targetDealers = e.dealers().declaresTarget();
        boolean perDealerPlayers = e.players() instanceof PlayerSubject.ControllerOf
                || e.players() instanceof PlayerSubject.OwnerOf;
        DealersRecipients recipients = dealersRecipients(gameData, entry, e, perDealerPlayers);
        dealAsOneOrAtOnce(gameData, entry, e, dealerIds.size() > 1, recipients, dealt ->
                dealEachDealersDamage(gameData, entry, e, dealerIds, targetDealers, perDealerPlayers, recipients, dealt));
        gameOutcomeService.checkWinCondition(gameData);
    }

    /**
     * Damage each card {@code dealerCards} names deals itself ("that card deals damage equal to its power to this
     * creature", CR 120.1, 608.2h), found as it is now where the subject expects it (CR 400.7j). The recipients are
     * found once, as for {@link #damageByDealers}. Then each card in turn: its owner the damage's controller
     * (CR 108.4a), its amount evaluated with it as the amount's source card and its owner as the amount's controller
     * (0 deals nothing, CR 120.8), its damage dealt through {@link DamageSupport#entryDealtByCard}, so it is the source
     * with its own colours, lifelink, deathtouch, infect and wither. Each card's damage is added to this step's
     * DEAL_DAMAGE result; several cards deal their damage at once.
     */
    private void damageByCards(GameData gameData, StackEntry entry, DealDamageEffect e) {
        List<SubjectResolutionService.LocatedCard> dealers =
                subjectResolutionService.locatedCards(gameData, entry, e, e.dealerCards());
        if (dealers.isEmpty()) {
            return;
        }
        DealersRecipients recipients = dealersRecipients(gameData, entry, e, false);
        dealAsOneOrAtOnce(gameData, entry, e, dealers.size() > 1, recipients, dealt -> {
            for (SubjectResolutionService.LocatedCard dealer : dealers) {
                UUID ownerId = dealer.ownerId() != null ? dealer.ownerId() : gameData.ownerOf(dealer.card());
                if (ownerId == null) {
                    continue;
                }
                int damage = amountEvaluationService.evaluate(gameData, e.damage(),
                        AmountContext.forStackEntry(entry, null).withSourceCard(dealer.card())
                                .withControllerId(ownerId));
                if (damage <= 0) {
                    continue;
                }
                StackEntry dealing = damageSupport.entryDealtByCard(gameData, dealer.card(), ownerId);
                dealt.dealings().add(dealing);
                dealOneDealersDamage(gameData, entry, e, dealing, null, ownerId, damage, false, recipients,
                        recipients.targets(), dealt);
            }
        });
        gameOutcomeService.checkWinCondition(gameData);
    }

    /**
     * What dealers dealing their own damage leave to be read once all of it is dealt.
     *
     * @param dealings  the entry each dealer deals its damage through, whose DEAL_DAMAGE result is what it dealt
     * @param baselines the one target as it was before the damage, for each dealer whose damage's excess is tracked
     * @param atOnce    the dealers' damage is dealt at once, after every dealer's was named
     */
    private record DealersDamage(List<StackEntry> dealings, List<ExcessBaseline> baselines, boolean atOnce) {
    }

    /**
     * Has {@code deal} name each dealer's damage, that of several dealers dealt at once, and adds what they dealt to
     * this step's DEAL_DAMAGE result. The excess of damage dealt at once is that of all of it over the one target, for
     * which a deathtouch source's 1 damage is lethal (CR 120.4a, 120.10). Excess that is dealt to the target's
     * controller instead is found dealer by dealer, so that damage is dealt as it is named.
     */
    private void dealAsOneOrAtOnce(GameData gameData, StackEntry entry, DealDamageEffect e, boolean several,
                                   DealersRecipients recipients, Consumer<DealersDamage> deal) {
        boolean atOnce = several && e.excessRedirect() == ExcessRedirect.NONE;
        DealersDamage dealt = new DealersDamage(new ArrayList<>(), new ArrayList<>(), atOnce);
        if (atOnce) {
            Map<UUID, Integer> dealtToPermanents = damageSupport.dealAtOnce(gameData, () -> deal.accept(dealt));
            if (!dealt.baselines().isEmpty()) {
                ExcessBaseline baseline = dealt.baselines().stream().filter(ExcessBaseline::deathtouch).findFirst()
                        .orElse(dealt.baselines().getFirst());
                entry.setEventValue(baseline.excessOf(damageSupport,
                        dealtToPermanents.getOrDefault(recipients.targets().getFirst(), 0)));
            }
        } else {
            deal.accept(dealt);
        }
        for (StackEntry dealing : dealt.dealings()) {
            entry.addToStep(StepKind.DEAL_DAMAGE, dealing.getResolutionResults().outcome(StepKind.DEAL_DAMAGE));
        }
    }

    /**
     * The recipients of damage that dealers deal themselves, found once before any damage (CR 608.2h): the players, the
     * set's permanents (and its players), or the targets or named permanent; whether one target's excess is tracked.
     */
    private record DealersRecipients(List<UUID> targets, List<Permanent> set, List<UUID> players, boolean excess) {
    }

    /** Finds the recipients of {@link #damageByDealers} and {@link #damageByCards}. */
    private DealersRecipients dealersRecipients(GameData gameData, StackEntry entry, DealDamageEffect e,
                                                boolean perDealerPlayers) {
        List<UUID> targets = List.of();
        List<Permanent> set = List.of();
        List<UUID> players = List.of();
        if (e.recipient() == Recipient.PLAYERS) {
            players = perDealerPlayers ? List.of() : subjectResolutionService.players(gameData, entry, e, e.players());
        } else if (e.recipient() == Recipient.EACH_PERMANENT) {
            set = subjectResolutionService.permanents(gameData, entry, e, e.subject()).stream()
                    .filter(permanent -> damageSupport.isAnyTargetDamageRecipient(gameData, permanent))
                    .toList();
            if (e.players() != null) {
                players = subjectResolutionService.players(gameData, entry, e, e.players());
            }
        } else if (e.dealtToItself() || e.dealtToItsHost()) {
            // Each dealer's own recipient, itself or what it's attached to, is read with it.
            targets = List.of();
        } else if (e.subject() instanceof PermanentSubject.Source
                || e.subject() instanceof PermanentSubject.Triggering) {
            Permanent named = subjectResolutionService.permanent(gameData, entry, e, e.subject());
            targets = named != null && damageSupport.isAnyTargetDamageRecipient(gameData, named)
                    ? List.of(named.getId()) : List.of();
        } else if (e.recipient() == Recipient.ANY_TARGET && e.targetGroup() >= 0) {
            // The bite to any target reads its recipient group's target, whatever the entry's primary target is.
            targets = entry.targetsForGroup(e.targetGroup()).stream().limit(1).toList();
        } else {
            targets = targetsOf(gameData, entry, e);
        }
        boolean excess = targets.size() == 1 && tracksExcess(entry, e);
        if (excess) {
            entry.setEventValue(0);
        }
        return new DealersRecipients(targets, set, players, excess);
    }

    /** Each dealer in turn deals its damage (see {@link #damageByDealers}). */
    private void dealEachDealersDamage(GameData gameData, StackEntry entry, DealDamageEffect e, List<UUID> dealerIds,
                                       boolean targetDealers, boolean perDealerPlayers,
                                       DealersRecipients recipients, DealersDamage dealt) {
        for (UUID dealerId : dealerIds) {
            Permanent dealer = targetDealers && !leftThisResolution(entry, dealerId)
                    ? gameQueryService.findPermanentById(gameData, dealerId)
                    : damageSupport.dealerAsItIsOrWas(gameData, entry, dealerId);
            if (dealer == null) {
                continue;
            }
            UUID controllerId = damageSupport.dealerControllerId(gameData, entry, dealer);
            if (controllerId == null) {
                continue;
            }
            int damage = amountEvaluationService.evaluate(gameData, e.damage(), AmountContext.forStackEntry(entry, dealer));
            if (damage <= 0) {
                continue;
            }
            StackEntry dealing = damageSupport.entryDealtByPermanent(gameData, entry, dealer, controllerId);
            dealt.dealings().add(dealing);
            // "Damage this deals can't be prevented" is the dealer's (CR 615.12), for its damage only.
            boolean previousUnpreventable = gameData.unpreventableDamageInProgress;
            gameData.unpreventableDamageInProgress = previousUnpreventable
                    || gameQueryService.damageCantBePreventedFromSource(gameData, dealer);
            try {
                dealOneDealersDamage(gameData, entry, e, dealing, dealer, controllerId, damage, perDealerPlayers,
                        recipients, ownRecipient(gameData, entry, e, dealerId, recipients.targets()), dealt);
            } finally {
                gameData.unpreventableDamageInProgress = previousUnpreventable;
            }
        }
    }

    /**
     * One dealer's damage through {@code dealing} to the recipients found for every dealer, {@code targets} its own
     * targets. {@code dealer} is
     * {@code null} for a card dealer, which reads no per-dealer player and redirects no excess.
     */
    private void dealOneDealersDamage(GameData gameData, StackEntry entry, DealDamageEffect e, StackEntry dealing,
                                      Permanent dealer, UUID controllerId, int damage, boolean perDealerPlayers,
                                      DealersRecipients recipients, List<UUID> targets, DealersDamage damageDealt) {
        List<UUID> players = recipients.players();
        boolean excess = recipients.excess();
        switch (e.recipient()) {
            case PLAYERS -> {
                List<UUID> dealt = !perDealerPlayers ? players
                        : e.players() instanceof PlayerSubject.ControllerOf ? List.of(controllerId)
                        : dealerOwner(gameData, entry, e, dealer);
                for (UUID playerId : dealt) {
                    damageSupport.dealDamageToPlayer(gameData, dealing, playerId, damage);
                }
            }
            case EACH_PERMANENT -> {
                damageSupport.damageFilteredCreatures(gameData, dealing, permanent -> damage, recipients.set(),
                        permanent -> true, false, false);
                for (UUID playerId : players) {
                    damageSupport.dealDamageToPlayer(gameData, dealing, playerId, damage);
                }
            }
            default -> {
                for (UUID targetId : targets) {
                    boolean redirects = e.excessRedirect() != ExcessRedirect.NONE;
                    ExcessBaseline baseline = excess && !redirects ? excessBaseline(gameData, dealing, targetId) : null;
                    ExcessToController toController = excessToController(gameData, dealing, e, dealer, targetId,
                            damage);
                    int dealt = damageSupport.resolveAnyTargetDamage(gameData, dealing, targetId,
                            damage - toController.excess(), false);
                    int redirected = toController.deal(damageSupport, gameData, dealing);
                    if (baseline != null && damageDealt.atOnce()) {
                        damageDealt.baselines().add(baseline);
                    } else if (baseline != null) {
                        entry.setEventValue(baseline.excessOf(damageSupport, dealt));
                    } else if (excess) {
                        entry.setEventValue(redirected);
                    }
                }
            }
        }
    }

    /**
     * Whether an earlier step of this resolution removed {@code permanentId} from the battlefield ("destroy target
     * artifact. That artifact deals damage …"): a target still legal as the resolution began is then read as it last
     * existed (CR 608.2h), where a target that left before it is not read at all (CR 608.2b).
     */
    private static boolean leftThisResolution(StackEntry entry, UUID permanentId) {
        return entry.getResolutionResults().removedThisResolution(permanentId);
    }

    /**
     * The dealer's own recipient: itself ({@code eachToItself}), the creature it's attached to
     * ({@code eachToAttachedCreature}), else the recipients found for every dealer.
     */
    private List<UUID> ownRecipient(GameData gameData, StackEntry entry, DealDamageEffect e, UUID dealerId,
                                    List<UUID> targets) {
        if (e.dealtToItself()) {
            return itselfIfDamageable(gameData, dealerId);
        }
        if (e.dealtToItsHost()) {
            PermanentSubject.AttachedTo host = (PermanentSubject.AttachedTo) e.subject();
            return subjectResolutionService.permanents(gameData, entry, e,
                            Subjects.attachedTo(Subjects.named(dealerId), host.filter())).stream()
                    .filter(permanent -> damageSupport.isAnyTargetDamageRecipient(gameData, permanent))
                    .map(Permanent::getId)
                    .toList();
        }
        return targets;
    }

    /** "To itself": the dealer, if it is still on the battlefield as a creature, planeswalker or battle (CR 120.1). */
    private List<UUID> itselfIfDamageable(GameData gameData, UUID dealerId) {
        Permanent itself = gameQueryService.findPermanentById(gameData, dealerId);
        return itself != null && damageSupport.isAnyTargetDamageRecipient(gameData, itself)
                ? List.of(dealerId) : List.of();
    }

    /**
     * "Its owner": the owner of the dealer's card, as it is or as it last existed (a card's owner never changes,
     * CR 108.3).
     */
    private List<UUID> dealerOwner(GameData gameData, StackEntry entry, DealDamageEffect e, Permanent dealer) {
        Card card = dealer.getOriginalCard() != null ? dealer.getOriginalCard() : dealer.getCard();
        UUID owner = gameData.ownerOf(card);
        return owner != null ? List.of(owner) : subjectResolutionService.players(gameData, entry, e,
                Subjects.ownerOf(Subjects.named(dealer.getId())));
    }

    /** The entry's source permanent as it is, else as it last existed (an amount read from it, CR 608.2h). */
    private Permanent dealerOf(GameData gameData, StackEntry entry) {
        Permanent source = entry.getSourcePermanentId() == null
                ? null : gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId());
        return source == null ? entry.getSourcePermanentSnapshot() : source;
    }

    /** "And X damage to itself": the live source permanent, through the permanent-damage path. */
    private void damageSource(GameData gameData, StackEntry entry, DealDamageEffect e) {
        Permanent source = subjectResolutionService.permanent(gameData, entry, e, e.subject());
        if (source == null) return;

        int damage = amountEvaluationService.evaluate(gameData, e.damage(),
                AmountContext.forStackEntry(entry, source));
        damageSupport.resolveAnyTargetDamage(gameData, entry, source.getId(), damage, false);
    }

    /**
     * "Deals damage to it": the permanent the trigger event was about, as it is when the ability resolves, if it is
     * still a creature, planeswalker or battle (CR 120.1); protection from the source and "prevent all damage this
     * would deal" apply as to a targeted creature.
     */
    private void damageTriggeringPermanent(GameData gameData, StackEntry entry, DealDamageEffect e) {
        Permanent triggering = subjectResolutionService.permanent(gameData, entry, e, e.subject());
        if (triggering == null || !gameQueryService.isCreature(gameData, triggering)
                && !gameQueryService.isPlaneswalker(gameData, triggering)
                && !triggering.getCard().hasType(CardType.BATTLE)) {
            return;
        }

        Permanent source = entry.getSourcePermanentId() == null
                ? entry.getSourcePermanentSnapshot()
                : gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId());
        if (source == null) {
            source = entry.getSourcePermanentSnapshot();
        }
        int damage = amountEvaluationService.evaluate(gameData, e.damage(),
                AmountContext.forStackEntry(entry, source));
        damageSupport.dealCreatureDamage(gameData, entry, triggering, damage);
    }

    /**
     * "Deals 2 damage to [the creature chosen]", "deals 2 damage to the creature it was attached to": each permanent an
     * earlier step of this resolution named, or the host of the permanent an {@code attachedTo} subject names, as it is
     * now, if it is still a creature; protection from the source and "prevent all damage this would deal" apply as to a
     * targeted creature.
     */
    private void damageNamedThisWay(GameData gameData, StackEntry entry, DealDamageEffect e) {
        Permanent source = entry.getSourcePermanentId() == null
                ? null : gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId());
        int damage = amountEvaluationService.evaluate(gameData, e.damage(),
                AmountContext.forStackEntry(entry, source));
        for (Permanent creature : subjectResolutionService.permanents(gameData, entry, e, e.subject())) {
            if (!gameQueryService.isCreature(gameData, creature)) {
                continue;
            }
            damageSupport.dealCreatureDamage(gameData, entry, creature, damage);
        }
    }

    /**
     * An Aura's damage to its creature: the Aura, as it is or last existed (CR 608.2h), must be attached and deals the
     * damage to the creature the subject names.
     */
    private void damageAuraHost(GameData gameData, StackEntry entry, DealDamageEffect e) {
        Permanent aura = gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId());
        if (aura == null) {
            aura = entry.getSourcePermanentSnapshot();
        }
        if (aura == null || !aura.isAttached()) {
            return;
        }
        Permanent creature = subjectResolutionService.permanent(gameData, entry, e, e.subject());
        if (creature == null || !gameQueryService.isCreature(gameData, creature)) {
            return;
        }

        int damage = amountEvaluationService.evaluate(gameData, e.damage(),
                AmountContext.forStackEntry(entry, aura));
        damageSupport.dealCreatureDamage(gameData, entry, creature, damage, aura);
    }

    /**
     * Deals damage to the players the effect's {@link PlayerSubject} names, found through
     * {@link SubjectResolutionService} (several in APNAP order), one {@link DamageSupport#dealDamageToPlayer} call per
     * player, then checks the win condition once. The stack entry's controller id is never remapped, so
     * opponent-source damage-reduction shields keep applying (the source stays the caster). With
     * {@code DamageSource.EVENT_DAMAGE_SOURCE} the damage is dealt through
     * {@link DamageSupport#entryDealtByEventDamageSource}, whose source is the permanent that dealt the trigger event's
     * damage; with {@code DamageSource.TRIGGERING_PERMANENT} through {@link DamageSupport#entryDealtByTriggeringPermanent},
     * whose source is the permanent the trigger event was about; the players and the amount are still read from the
     * resolving entry.
     *
     * <p>The amount is evaluated for each player dealt damage, every player's before any damage is dealt (CR 608.2h):
     * with that player as the controller for {@code eachPlayer()} and with {@code amountForEachRecipient}, as the target
     * for {@code defendingPlayer()}, else in the resolving entry's own context. Every prevention is an option of each
     * player's damage pool, ordered by that player (CR 616.1).
     */
    private void damagePlayers(GameData gameData, StackEntry entry, DealDamageEffect e) {
        // The entry the damage is dealt through: the resolving one, or one whose source is the permanent that dealt
        // the trigger event's damage ("that Archer deals that much damage"); the players are always read from the
        // resolving entry.
        StackEntry dealing = switch (e.damageSource()) {
            case EVENT_DAMAGE_SOURCE -> damageSupport.entryDealtByEventDamageSource(gameData, entry);
            case TRIGGERING_PERMANENT -> damageSupport.entryDealtByTriggeringPermanent(gameData, entry);
            case ABILITY_SOURCE -> entry;
        };
        if (dealing == null) {
            return;
        }
        UUID damageSourceId = dealing.getSourcePermanentId() != null
                ? dealing.getSourcePermanentId() : dealing.getCard().getId();
        int damageBefore = DamageHistory.sum(gameData.turnHistory(), DamageHistory.by(damageSourceId));
        boolean previousUnpreventable = gameData.unpreventableDamageInProgress;
        gameData.unpreventableDamageInProgress = previousUnpreventable || e.alwaysUnpreventable();
        try {
            if (e.recipient() == Recipient.PLAYER_OR_THEIR_PLANESWALKER) {
                damagePlayerOrTheirPlaneswalker(gameData, entry, dealing, e);
            } else {
                damageEachPlayer(gameData, entry, dealing, e);
            }
            if (dealing != entry) {
                // Dealt through the permanent that deals it: the damage is this step's.
                entry.addToStep(StepKind.DEAL_DAMAGE, dealing.getResolutionResults().outcome(StepKind.DEAL_DAMAGE));
            }

            if (e.recordDamageDealt()) {
                entry.setEventValue(DamageHistory.sum(gameData.turnHistory(), DamageHistory.by(damageSourceId))
                        - damageBefore);
            }
            gameOutcomeService.checkWinCondition(gameData);
        } finally {
            gameData.unpreventableDamageInProgress = previousUnpreventable;
        }
    }

    private void damageEachPlayer(GameData gameData, StackEntry entry, StackEntry dealing, DealDamageEffect e) {
        List<UUID> players = subjectResolutionService.players(gameData, entry, e, e.players());
        if (players.isEmpty()) {
            return;
        }
        boolean spellController = readsTarget(e, PermanentSubject.TargetSpell.class);
        // Every amount is determined once, before any of the damage changes the game (CR 608.2h).
        Map<UUID, Integer> amounts = new LinkedHashMap<>();
        for (UUID playerId : players) {
            amounts.put(playerId, evaluatePlayerAmount(gameData, entry, e, playerId));
        }
        amounts.forEach((playerId, amount) -> {
            if (!(spellController && amount <= 0)) {
                damageSupport.dealDamageToPlayer(gameData, dealing, playerId, amount);
            }
        });
    }

    private static boolean readsTarget(DealDamageEffect e, Class<? extends PermanentSubject> kind) {
        return e.players() instanceof PlayerSubject.ControllerOf controllerOf
                && kind.isInstance(controllerOf.permanent());
    }

    /**
     * "That player or a planeswalker that player controls": the player is found once, then, if they control a
     * planeswalker, the controller chooses without targeting and the effect is resolved again with the answer; with
     * none, the damage goes to that player, whatever the entry's own target is (a spell-cast trigger's "that player").
     */
    private void damagePlayerOrTheirPlaneswalker(GameData gameData, StackEntry entry, StackEntry dealing,
                                                 DealDamageEffect effect) {
        UUID player = entry.getOpponentChosenTargetPlayerId();
        UUID recipient;
        if (player == null) {
            player = subjectResolutionService.player(gameData, entry, effect, effect.players());
            if (player == null || !gameData.playerIds.contains(player)) return;
            entry.setOpponentChosenTargetPlayerId(player);
            UUID thatPlayer = player;
            List<UUID> planeswalkers = gameData.playerBattlefields.getOrDefault(thatPlayer, List.of()).stream()
                    .filter(permanent -> gameQueryService.isPlaneswalker(gameData, permanent))
                    .filter(permanent -> !gameQueryService.cantBeChosen(gameData, permanent))
                    .map(Permanent::getId).toList();
            if (!planeswalkers.isEmpty()) {
                entry.setTargetId(null);
                gameData.rerunCurrentEffectAfterInteraction = true;
                gameData.interaction.setPermanentChoiceContext(
                        new PermanentChoiceContext.RandomOpponentDamageChoice(entry.getCard(), entry.getControllerId()));
                playerInputService.beginAnyTargetChoice(gameData, entry.getControllerId(), planeswalkers,
                        List.of(thatPlayer), GameText.builder().ref(FaceDownVisibility.ref(gameData, entry))
                                .text(" \u2014 Choose " + gameData.playerIdToName.get(thatPlayer)
                                        + " or a planeswalker they control.").build());
                return;
            }
            recipient = player;
        } else {
            recipient = entry.getTargetId() == null ? player : entry.getTargetId();
        }
        gameData.rerunCurrentEffectAfterInteraction = false;
        int amount = evaluatePlayerAmount(gameData, entry, effect, player);
        damageSupport.resolveAnyTargetDamage(gameData, dealing, recipient, amount, false);
    }

    private int evaluatePlayerAmount(GameData gameData, StackEntry entry, DealDamageEffect e, UUID playerId) {
        // Source-relative amounts use the live source permanent when it is still on the battlefield,
        // else the last-known snapshot (e.g. sacrificed as an activation cost).
        Permanent source = entry.getSourcePermanentId() != null
                ? gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId())
                : null;
        if (source == null) {
            source = entry.getSourcePermanentSnapshot();
        }
        AmountContext context = AmountContext.forStackEntry(entry, source);
        if (e.amountForEachRecipient()
                || e.players() instanceof PlayerSubject.Each each && each.relation() == PlayerSubject.Relation.ALL) {
            context = context.withControllerId(playerId);
        } else if (e.players() instanceof PlayerSubject.DefendingPlayer) {
            context = context.withTargetPermanentId(playerId);
        }
        return amountEvaluationService.evaluate(gameData, e.damage(), context);
    }
}
