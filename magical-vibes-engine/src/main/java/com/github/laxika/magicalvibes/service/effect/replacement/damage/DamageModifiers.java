package com.github.laxika.magicalvibes.service.effect.replacement.damage;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.DamageBonusGrant;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.effect.AdditionalControllerDamageEffect;
import com.github.laxika.magicalvibes.model.effect.AdditionalControllerDamageToOpponentsAndTheirPermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.ChosenPlayersDamageMultiplyingEffect;
import com.github.laxika.magicalvibes.model.effect.ControllerDamageMultiplyingEffect;
import com.github.laxika.magicalvibes.model.effect.ControllerRecipientDamageMultiplyingEffect;
import com.github.laxika.magicalvibes.model.effect.DoubleControllerDamageEffect;
import com.github.laxika.magicalvibes.model.effect.DoubleControllerDamageToOpponentsAndTheirPermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.DoubleDamageToOpponentsAndTheirPermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.DoubleEquippedCreatureCombatDamageEffect;
import com.github.laxika.magicalvibes.model.effect.GlobalDamageReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.HalveAllDamageEffect;
import com.github.laxika.magicalvibes.model.effect.MultiplyDamageFromSourcesEffect;
import com.github.laxika.magicalvibes.model.effect.OjerAxonilDamageReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.OpponentRecipientDamageMultiplyingEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.effect.PlayerDamageReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.PlayerSubject;
import com.github.laxika.magicalvibes.model.effect.ReduceSpellDamageEffect;
import com.github.laxika.magicalvibes.model.effect.ReplaceDamageAboveThresholdEffect;
import com.github.laxika.magicalvibes.model.effect.SourceDamageMultiplyingEffect;
import com.github.laxika.magicalvibes.model.effect.StaticDamageMultiplierEffect;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.StaticAbilitiesInForce;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.LoyaltyDamageReplacementHandlerRegistry;
import com.github.laxika.magicalvibes.service.effect.MaroGoneNutsSupport;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * What changes how much damage is dealt (CR 614.1a): the effects that multiply it, add to it, reduce it, halve it or cap
 * it, each a replacement effect of its own that the affected player orders (CR 616.1). {@link PermanentDamageModifiers}
 * and {@link PlayerDamageModifiers} offer that player what this finds. Prevention isn't among them.
 */
@Component
@RequiredArgsConstructor
public class DamageModifiers {

    private final GameQueryService gameQueryService;
    private final LoyaltyDamageReplacementHandlerRegistry loyaltyDamageReplacementHandlerRegistry;
    private final AmountEvaluationService amountEvaluationService;
    private final PredicateEvaluationService predicateEvaluationService;

    private StaticAbilitiesInForce staticAbilities() {
        return gameQueryService.staticAbilitiesInForce();
    }

    /**
     * Benevolent Unicorn: total amount by which damage dealt by {@code entry} — a spell dealing
     * damage as itself — is reduced by {@link ReduceSpellDamageEffect} permanents on any
     * battlefield. Returns 0 for abilities and for combat damage. This is a replacement effect,
     * so it is not gated on {@link GameQueryService#isDamagePreventable}.
     */
    public int getSpellDamageReduction(GameData gameData, StackEntry entry) {
        if (entry == null) {
            return 0;
        }
        StackEntryType type = entry.getEntryType();
        if (type == StackEntryType.TRIGGERED_ABILITY || type == StackEntryType.ACTIVATED_ABILITY) {
            return 0;
        }
        return staticAbilities().all(gameData, ReduceSpellDamageEffect.class).stream()
                .mapToInt(active -> active.effect().amount())
                .sum();
    }

    /**
     * Applies global damage replacement effects to one damage event. The amount is passed through
     * each matching effect once, so a replacement can make the event too small for a later copy to
     * apply.
     */
    public int applyDamageReplacementEffects(GameData gameData, int damage) {
        return applyDamageReplacementEffects(gameData, null, null, damage);
    }

    /** Applies global damage replacements, including replacements restricted to a player recipient. */
    public int applyDamageReplacementEffects(GameData gameData, StackEntry entry,
                                             UUID recipientPlayerId, int damage) {
        if (damage <= 0) {
            return damage;
        }
        int result = damage;
        for (var active : staticAbilities().all(gameData, GlobalDamageReplacementEffect.class)) {
            result = switch (active.effect()) {
                case HalveAllDamageEffect ignored -> result / 2;
                case PlayerDamageReplacementEffect replacement when recipientPlayerId != null
                        && recipientPlayerId.equals(active.controllerId()) -> replacement.replaceDamage(entry, result);
                case ReplaceDamageAboveThresholdEffect replacement ->
                        result >= replacement.threshold() ? replacement.replacementDamage() : result;
                default -> result;
            };
        }
        for (FloatingContinuousEffect floatingReplacement
                : gameData.floatingEffectsOfTypes(ReplaceDamageAboveThresholdEffect.class)) {
            var replacement = (ReplaceDamageAboveThresholdEffect) floatingReplacement.effect();
            if (result >= replacement.threshold()) {
                result = replacement.replacementDamage();
            }
        }
        return result;
    }

    public int applyPlaneswalkerLoyaltyDamageReplacement(GameData gameData, Permanent target, int damage) {
        return loyaltyDamageReplacementHandlerRegistry.apply(gameData, target, damage);
    }

    /** Applies Ojer Axonil's replacement to qualifying damage dealt to an opponent. */
    public int applyOjerAxonilDamageReplacement(GameData gameData, int damage,
                                                Set<CardColor> sourceColors,
                                                UUID sourceControllerId, UUID recipientPlayerId) {
        if (damage <= 0 || sourceControllerId == null || recipientPlayerId == null
                || recipientPlayerId.equals(sourceControllerId)
                || sourceColors == null || !sourceColors.contains(CardColor.RED)) {
            return damage;
        }
        int result = damage;
        for (var active : staticAbilities().controlledBy(gameData, sourceControllerId,
                OjerAxonilDamageReplacementEffect.class)) {
            if (active.permanent() != null) {
                result = Math.max(result, gameQueryService.getEffectivePower(gameData, active.permanent()));
            }
        }
        return result;
    }

    /** The multipliers of damage dealt to {@code playerId} by the Curses attached to them, one entry per Curse. */
    public List<DamageMultiplier> getEnchantedPlayerDamageMultipliers(GameData gameData, UUID playerId) {
        List<DamageMultiplier> multipliers = new ArrayList<>();
        for (var active : staticAbilities().all(gameData, StaticDamageMultiplierEffect.class)) {
            Permanent curse = active.permanent();
            if (curse != null && curse.isAttached() && playerId.equals(curse.getAttachedTo())
                    && active.effect() instanceof OpponentRecipientDamageMultiplyingEffect multiplyingEffect
                    && multiplyingEffect.players() instanceof PlayerSubject.EnchantedPlayer
                    && multipliesDamageTo(curse, active.controllerId(), playerId, null, multiplyingEffect)) {
                multipliers.add(staticMultiplier(gameData, active, multiplyingEffect.damageMultiplier()));
            }
        }
        return multipliers;
    }

    /**
     * Whether {@code effect} of {@code source}, controlled by {@code controllerId}, multiplies damage dealt to the
     * player {@code recipientPlayerId} or, when {@code recipientPermanentId} is given, to that permanent, which
     * {@code recipientPlayerId} controls.
     */
    private static boolean multipliesDamageTo(Permanent source, UUID controllerId, UUID recipientPlayerId,
                                              UUID recipientPermanentId, OpponentRecipientDamageMultiplyingEffect effect) {
        if (recipientPermanentId == null) {
            return SubjectResolutionService.namesPlayer(source, controllerId, recipientPlayerId, effect.players());
        }
        return switch (effect.permanents()) {
            case null -> false;
            case PermanentSubject.Source ignored -> source.getId().equals(recipientPermanentId);
            case PermanentSubject.ControlledBy their ->
                    SubjectResolutionService.namesPlayer(source, controllerId, recipientPlayerId, their.players());
            default -> throw new IllegalStateException("Unsupported damaged permanents: " + effect.permanents());
        };
    }

    /**
     * The multipliers of the effects that name who is dealt the damage, one entry per effect, so the damaged player or the damaged permanent's
     * controller can order each against the other replacement effects (CR 616.1).
     */
    public List<DamageMultiplier> getDamageToRecipientMultipliers(GameData gameData, UUID recipientPlayerId,
                                                                  UUID sourceControllerId, UUID recipientPermanentId,
                                                                  boolean combatDamage) {
        if (recipientPlayerId == null) return List.of();

        List<DamageMultiplier> multipliers = new ArrayList<>();
        for (FloatingContinuousEffect floating : gameData.floatingEffectsOnPlayer(recipientPlayerId,
                DoubleDamageToOpponentsAndTheirPermanentsEffect.class)) {
            // Floated on the player it names ("you"): damage to that player, or to a permanent they control.
            OpponentRecipientDamageMultiplyingEffect multiplyingEffect =
                    (OpponentRecipientDamageMultiplyingEffect) floating.effect();
            if (recipientPermanentId == null || multiplyingEffect.permanents() instanceof PermanentSubject.ControlledBy) {
                multipliers.add(floatingMultiplier(gameData, floating,
                        MaroGoneNutsSupport.apply(gameQueryService, gameData, floating.effect(), multiplyingEffect.damageMultiplier())));
            }
        }
        if (sourceControllerId != null && !recipientPlayerId.equals(sourceControllerId)) {
            for (FloatingContinuousEffect floating : gameData.floatingEffectsOnPlayer(sourceControllerId,
                    DoubleControllerDamageToOpponentsAndTheirPermanentsEffect.class)) {
                ControllerRecipientDamageMultiplyingEffect multiplyingEffect =
                        (ControllerRecipientDamageMultiplyingEffect) floating.effect();
                if ((recipientPermanentId == null || multiplyingEffect.appliesToOpponentPermanents())
                        && (!combatDamage || !multiplyingEffect.noncombatOnly())) {
                    multipliers.add(floatingMultiplier(gameData, floating, MaroGoneNutsSupport.apply(
                            gameQueryService, gameData, floating.effect(), multiplyingEffect.damageMultiplier())));
                }
            }
        }
        for (var active : staticAbilities().all(gameData, StaticDamageMultiplierEffect.class)) {
            Permanent p = active.permanent();
            UUID controllerId = active.controllerId();
            boolean applies = p != null && switch (active.effect()) {
                case OpponentRecipientDamageMultiplyingEffect multiplying ->
                        !(multiplying.players() instanceof PlayerSubject.EnchantedPlayer)
                                && multipliesDamageTo(p, controllerId, recipientPlayerId, recipientPermanentId, multiplying);
                case ControllerRecipientDamageMultiplyingEffect multiplying -> !recipientPlayerId.equals(controllerId)
                        && controllerId.equals(sourceControllerId)
                        && (recipientPermanentId == null || multiplying.appliesToOpponentPermanents())
                        && (!combatDamage || !multiplying.noncombatOnly());
                case ChosenPlayersDamageMultiplyingEffect multiplying -> sourceControllerId != null
                        && multiplying.appliesTo(sourceControllerId, recipientPlayerId, p);
                default -> false;
            };
            if (applies) {
                multipliers.add(staticMultiplier(gameData, active, active.effect().damageMultiplier()));
            }
        }
        return multipliers;
    }

    /**
     * One damage event as the "deals that much damage plus N" bonuses
     * ({@link AdditionalControllerDamageToOpponentsAndTheirPermanentsEffect}) see it.
     *
     * @param sourceControllerId the damage source's controller
     * @param sourcePermanent    the permanent dealing the damage, on the battlefield or as it last existed (CR 113.7a),
     *                           or {@code null} when a card is the source (a spell)
     * @param sourceCard         the source's card, judged when no permanent is the source
     * @param sourcePermanentId  the dealing permanent's id, for "another source"
     * @param spell              the damage is dealt by a spell on the stack itself, not by an object it has deal damage
     * @param combat             combat damage
     * @param recipientPlayerId  the damaged player, or the damaged permanent's controller
     * @param recipientPermanent the damaged permanent, or {@code null} when a player is dealt the damage
     */
    public record AdditionalDamageEvent(UUID sourceControllerId, Permanent sourcePermanent, Card sourceCard,
                                        UUID sourcePermanentId, boolean spell, boolean combat,
                                        UUID recipientPlayerId, Permanent recipientPermanent) {
    }

    /**
     * The {@link AdditionalDamageEvent} of damage caused by {@code entry}: {@code dealingPermanent} deals it (null:
     * the entry's source permanent as it last existed, if it left the battlefield and still deals the damage, else
     * {@code sourceCard}); {@code dealtByEntry} when the spell or ability itself deals it rather than a fighting or
     * biting permanent.
     */
    public AdditionalDamageEvent additionalDamageEvent(StackEntry entry, Permanent dealingPermanent, Card sourceCard,
                                                       UUID sourceControllerId, boolean dealtByEntry, boolean combat,
                                                       UUID recipientPlayerId, Permanent recipientPermanent) {
        Permanent source = dealingPermanent;
        if (source == null && dealtByEntry && entry != null && entry.getDamageSourceCard() == null
                && entry.getSourcePermanentSnapshot() != null && entry.getSourcePermanentId() != null
                && entry.getSourcePermanentId().equals(entry.getSourcePermanentSnapshot().getId())) {
            source = entry.getSourcePermanentSnapshot();
        }
        UUID sourcePermanentId = source != null ? source.getId() : entry != null ? entry.getSourcePermanentId() : null;
        boolean spell = dealtByEntry && !combat && entry != null && gameQueryService.isSpellStackEntry(entry.getEntryType());
        return new AdditionalDamageEvent(sourceControllerId, source, sourceCard, sourcePermanentId, spell, combat,
                recipientPlayerId, recipientPermanent);
    }

    /**
     * The "deals that much damage plus N" bonuses ({@link AdditionalControllerDamageToOpponentsAndTheirPermanentsEffect})
     * that apply to {@code event}, one per effect: the static abilities of permanents (none of a permanent that lost
     * its abilities or is face down, CR 613.1f, 708.2a; a conditional one while its condition holds) and the copies
     * floated on a player, whose "you" is that player. Each is its own replacement effect, which the damaged player
     * or the damaged permanent's controller orders (CR 616.1).
     */
    public List<DamageBonus> getAdditionalDamageBonuses(GameData gameData, AdditionalDamageEvent event) {
        if (event == null || event.recipientPlayerId() == null) {
            return List.of();
        }
        List<Set<CardColor>> damageColors = new ArrayList<>(1);
        List<DamageBonus> bonuses = new ArrayList<>();
        for (var active : staticAbilities().all(gameData,
                AdditionalControllerDamageToOpponentsAndTheirPermanentsEffect.class)) {
            Permanent permanent = active.permanent();
            if (addsDamage(gameData, active.effect(), permanent, active.controllerId(), event, damageColors)) {
                int amount = amountEvaluationService.evaluate(gameData, active.effect().amount(),
                        AmountContext.forStaticEffect(permanent, active.controllerId()));
                if (amount != 0) {
                    bonuses.add(new DamageBonus(active.key(), active.source(), amount));
                }
            }
        }
        List<FloatingContinuousEffect> floated;
        synchronized (gameData.floatingEffects) {
            floated = gameData.floatingEffects.stream()
                    .filter(floating -> floating.effect()
                            instanceof AdditionalControllerDamageToOpponentsAndTheirPermanentsEffect)
                    .toList();
        }
        for (FloatingContinuousEffect floating : floated) {
            var bonus = (AdditionalControllerDamageToOpponentsAndTheirPermanentsEffect) floating.effect();
            UUID you = floating.you();
            if (addsDamage(gameData, bonus, null, you, event, damageColors)) {
                int amount = amountEvaluationService.evaluate(gameData, bonus.amount(),
                        AmountContext.forStaticEffect(null, you));
                if (amount != 0) {
                    bonuses.add(new DamageBonus(String.valueOf(floating.id()),
                            FaceDownVisibility.effectSource(gameData, floating), amount));
                }
            }
        }
        return bonuses;
    }

    /**
     * Whether {@code bonus}, of {@code carrier} (null for a floated copy) with {@code you} its controller, applies to
     * {@code event}. {@code damageColors} memoizes the source's colours for damage.
     */
    private boolean addsDamage(GameData gameData, AdditionalControllerDamageToOpponentsAndTheirPermanentsEffect bonus,
                               Permanent carrier, UUID you, AdditionalDamageEvent event,
                               List<Set<CardColor>> damageColors) {
        if (bonus.noncombatOnly() && event.combat()
                || bonus.spellsOnly() && !event.spell()
                || bonus.excludesSource() && carrier != null && carrier.getId().equals(event.sourcePermanentId())
                || !SubjectResolutionService.namesPlayer(carrier, you, event.sourceControllerId(),
                bonus.sourceControllers())) {
            return false;
        }
        if (event.recipientPermanent() == null) {
            if (bonus.players() == null
                    || !SubjectResolutionService.namesPlayer(carrier, you, event.recipientPlayerId(), bonus.players())) {
                return false;
            }
        } else if (!(bonus.permanents() instanceof PermanentSubject.ControlledBy their)
                || !SubjectResolutionService.namesPlayer(carrier, you, event.recipientPlayerId(), their.players())
                || !predicateEvaluationService.matchesPermanentPredicate(event.recipientPermanent(), their.filter(),
                FilterContext.of(gameData).withSourceControllerId(you))) {
            return false;
        }
        if (bonus.sourceFilter() == null) {
            return true;
        }
        if (damageColors.isEmpty()) {
            damageColors.add(gameQueryService.getDamageSourceColors(gameData, event.sourcePermanent() != null
                    ? gameQueryService.getEffectiveColors(gameData, event.sourcePermanent())
                    : gameQueryService.getEffectiveCardColors(gameData, event.sourceCard())));
        }
        PermanentPredicate filter = GameQueryService.withDamageColors(bonus.sourceFilter(), damageColors.getFirst());
        if (event.sourcePermanent() != null) {
            return predicateEvaluationService.matchesPermanentPredicate(event.sourcePermanent(), filter,
                    FilterContext.of(gameData));
        }
        return event.sourceCard() != null
                && predicateEvaluationService.matchesPermanentPredicate(new Permanent(event.sourceCard()), filter, null);
    }

    /** The source permanent of {@code entry} on the battlefield, or its last known information. */
    private Permanent dealingSourcePermanent(GameData gameData, StackEntry entry) {
        Permanent source = entry != null && entry.getSourcePermanentId() != null
                ? gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId())
                : null;
        if (source == null && entry != null) {
            source = entry.getSourcePermanentSnapshot();
        }
        return source;
    }

    private UUID dealingSourceController(GameData gameData, StackEntry entry, Permanent source) {
        UUID controllerId = entry != null ? entry.getControllerId() : null;
        if (source != null) {
            UUID sourceControllerId = gameQueryService.findPermanentController(gameData, source.getId());
            if (sourceControllerId != null) controllerId = sourceControllerId;
        }
        return controllerId;
    }

    /**
     * The "deals that much damage plus N" bonuses for noncombat damage {@code entry} deals, whoever is dealt it, one
     * per effect: the controller's Pyromancer's Gauntlet-style bonuses. The other "plus N" effects are
     * {@link #getAdditionalDamageBonuses}, judged with the recipient.
     */
    public List<DamageBonus> getDealingSourceDamageBonuses(GameData gameData, StackEntry entry) {
        return getDealingSourceDamageBonuses(gameData, entry, null);
    }

    /**
     * {@link #getDealingSourceDamageBonuses}, for damage dealt by {@code damageSource} when it is
     * not the entry's own source (e.g. the creature a fight's return damage comes from). A null
     * {@code damageSource} falls back to the entry's source.
     */
    public List<DamageBonus> getDealingSourceDamageBonuses(GameData gameData, StackEntry entry,
                                                           Permanent damageSource) {
        Permanent source = damageSource != null ? damageSource : dealingSourcePermanent(gameData, entry);
        UUID controllerId = dealingSourceController(gameData, entry, source);
        boolean dealtByEntry = damageSource == null
                || entry.getSourcePermanentId() != null && damageSource.getId().equals(entry.getSourcePermanentId());
        if (dealtByEntry) {
            return getControllerDamageBonuses(gameData, entry, controllerId,
                    source != null ? source.getId() : entry.getSourcePermanentId(), false);
        }
        return getControllerDamageBonuses(gameData, entry, controllerId,
                source != null ? source.getId() : null, true);
    }

    /**
     * The multipliers for noncombat damage that {@code explicitSource} deals while {@code entry} is the stack entry
     * causing it (a fight, where the other creature deals the damage back), one per effect: the explicit source's
     * controller's doublings and its own. The entry's source does not deal this damage, so its doublings are not
     * applied. The damage is dealt to {@code recipientPermanent}, or to the player {@code recipientPlayerId} when that
     * is null.
     */
    public List<DamageMultiplier> getExplicitSourceDamageMultipliers(GameData gameData, StackEntry entry,
                                                                     Permanent explicitSource,
                                                                     Permanent recipientPermanent,
                                                                     UUID recipientPlayerId) {
        UUID controllerId = gameQueryService.findDamageSourceController(gameData, entry, explicitSource);
        List<DamageMultiplier> multipliers = new ArrayList<>(
                controllerDamageMultipliers(gameData, controllerId, entry, false, explicitSource));
        multipliers.addAll(floatingSourceDamageMultipliers(gameData, explicitSource.getId(), explicitSource,
                controllerId, false, recipientPermanent, recipientPlayerId));
        return multipliers;
    }

    /**
     * The multipliers for noncombat damage {@code entry} deals to {@code recipientPermanent}, or to the player
     * {@code recipientPlayerId} when that is null, apart from the global ones: the
     * controller's and the source's doublings, each a replacement effect of its own (CR 616.1).
     */
    public List<DamageMultiplier> getDealingSourceDamageMultipliers(GameData gameData, StackEntry entry,
                                                                    Permanent recipientPermanent,
                                                                    UUID recipientPlayerId) {
        Permanent source = dealingSourcePermanent(gameData, entry);
        UUID controllerId = dealingSourceController(gameData, entry, source);
        List<DamageMultiplier> multipliers = new ArrayList<>(
                controllerDamageMultipliers(gameData, controllerId, entry, false, source));
        multipliers.addAll(floatingSourceDamageMultipliers(gameData,
                entry != null ? entry.getSourcePermanentId() : null, source, controllerId, false,
                recipientPermanent, recipientPlayerId));
        return multipliers;
    }

    private static boolean isSpellEntry(StackEntryType entryType) {
        return switch (entryType) {
            case CREATURE_SPELL, ENCHANTMENT_SPELL, SORCERY_SPELL, INSTANT_SPELL,
                    ARTIFACT_SPELL, PLANESWALKER_SPELL, BATTLE_SPELL -> true;
            case TRIGGERED_ABILITY, ACTIVATED_ABILITY -> false;
        };
    }

    /**
     * @param unfilteredOnly when true, only effects with no stack-entry filter apply; used when the
     *                       damage source is a permanent other than the stack entry's own source, so the
     *                       entry's spell or ability characteristics don't describe that source
     */
    private List<DamageBonus> getControllerDamageBonuses(GameData gameData, StackEntry entry,
                                                         UUID controllerId, UUID sourcePermanentId,
                                                         boolean unfilteredOnly) {
        if (entry == null || controllerId == null) return List.of();

        List<DamageBonus> bonuses = new ArrayList<>();
        for (var active : staticAbilities().controlledBy(gameData, controllerId, AdditionalControllerDamageEffect.class)) {
            AdditionalControllerDamageEffect bonus = active.effect();
            Permanent p = active.permanent();
            if (p != null && !(bonus.anotherSourceOnly() && p.getId().equals(sourcePermanentId))
                    && (bonus.stackFilter() == null || !unfilteredOnly
                    && predicateEvaluationService.matchesStackEntryPredicate(
                    gameData, entry, bonus.stackFilter(), controllerId, p))) {
                bonuses.add(new DamageBonus(active.key(), active.source(), bonus.amount()));
            }
        }
        return bonuses;
    }

    private List<DamageMultiplier> controllerDamageMultipliers(GameData gameData, UUID controllerId,
                                                               StackEntry entry, boolean isCombat,
                                                               Permanent damageSource) {
        if (controllerId == null) return List.of();

        List<DamageMultiplier> multipliers = new ArrayList<>();
        for (var active : staticAbilities().controlledBy(gameData, controllerId, StaticDamageMultiplierEffect.class)) {
            Permanent p = active.permanent();
            boolean applies = p != null && switch (active.effect()) {
                case ControllerDamageMultiplyingEffect multiplying -> isCombat ? multiplying.appliesToCombatDamage()
                        : entry != null && (multiplying.stackFilter() == null
                        || predicateEvaluationService.matchesStackEntryPredicate(
                        gameData, entry, multiplying.stackFilter(), controllerId, p));
                case SourceDamageMultiplyingEffect multiplying -> !isCombat && entry != null && damageSource == null
                        && multiplying.appliesToNonCombatDamage()
                        && matchesSpellDamageSource(gameData, entry, multiplying.spellSourceFilter(), p);
                default -> false;
            };
            if (applies) {
                multipliers.add(staticMultiplier(gameData, active, active.effect().damageMultiplier()));
            }
        }
        if (damageSource != null && (gameQueryService.findPermanentController(gameData, damageSource.getId()) == null
                || controllerId.equals(gameQueryService.findPermanentController(gameData, damageSource.getId())))) {
            multipliers.addAll(sourceDamageMultipliers(gameData, controllerId, damageSource, false, null, null));
        }
        for (FloatingContinuousEffect floating : gameData.floatingEffectsOnPlayer(controllerId,
                DoubleControllerDamageEffect.class)) {
            ControllerDamageMultiplyingEffect multiplyingEffect = (ControllerDamageMultiplyingEffect) floating.effect();
            if (isCombat ? multiplyingEffect.appliesToCombatDamage()
                    : entry != null && (multiplyingEffect.stackFilter() == null
                    || predicateEvaluationService.matchesStackEntryPredicate(
                    gameData, entry, multiplyingEffect.stackFilter(), controllerId))) {
                multipliers.add(floatingMultiplier(gameData, floating,
                        MaroGoneNutsSupport.apply(gameQueryService, gameData, floating.effect(), multiplyingEffect.damageMultiplier())));
            }
        }
        return multipliers;
    }

    /**
     * Whether the spell {@code entry} deals damage as a source matching {@code spellFilter}, judged on its card as effects
     * see it, with its X counted in its mana value while it is a spell (CR 202.3e); the chosen type of
     * {@code effectSource} answers "the chosen type".
     */
    private boolean matchesSpellDamageSource(GameData gameData, StackEntry entry, CardPredicate spellFilter,
                                             Permanent effectSource) {
        Card sourceCard = entry.getEffectiveDamageSourceCard();
        if (spellFilter == null || sourceCard == null) {
            return false;
        }
        int xValue = isSpellEntry(entry.getEntryType()) ? entry.getXValue() : 0;
        return predicateEvaluationService.matchesCardPredicate(sourceCard, spellFilter, effectSource.getCard().getId(),
                gameData, sourceCard.getOwnerId(), effectSource.getId(), null, xValue, effectSource);
    }

    private List<DamageMultiplier> sourceDamageMultipliers(GameData gameData, UUID controllerId,
                                                           Permanent damageSource, boolean combatDamage,
                                                           Permanent combatDamageTarget,
                                                           UUID combatDamageRecipientPlayerId) {
        if (controllerId == null || damageSource == null
                || (gameQueryService.findPermanentController(gameData, damageSource.getId()) != null
                && !controllerId.equals(gameQueryService.findPermanentController(gameData, damageSource.getId())))) {
            return List.of();
        }

        List<DamageMultiplier> multipliers = new ArrayList<>();
        for (var active : staticAbilities().all(gameData, SourceDamageMultiplyingEffect.class)) {
            SourceDamageMultiplyingEffect multiplying = active.effect();
            Permanent effectSource = active.permanent();
            if (effectSource == null
                    || multiplying.requiresSourceControllerMatch() && !controllerId.equals(active.controllerId())) {
                continue;
            }
            FilterContext context = FilterContext.of(gameData)
                    .withSourceCardId(effectSource.getCard().getId())
                    .withSourceControllerId(active.controllerId())
                    .withSourcePermanentSnapshot(effectSource)
                    .withSourcePermanentId(effectSource.getId());
            if (predicateEvaluationService.matchesPermanentPredicate(damageSource, multiplying.sourceFilter(), context)
                    && (combatDamage ? multiplying.appliesToCombatDamageTarget(combatDamageTarget)
                    : multiplying.appliesToNonCombatDamage())) {
                multipliers.add(staticMultiplier(gameData, active, multiplying.damageMultiplier()));
            }
        }
        return multipliers;
    }

    /**
     * The floating {@link MultiplyDamageFromSourcesEffect}s that multiply the damage a source deals, one per effect:
     * those fixed on the permanent {@code sourcePermanentId} (on it as it last existed once it has left), and those on
     * every player whose sources include {@code source} as the damage is dealt (CR 611.2c), judged with
     * {@code sourceControllerId} its controller. "You" in an effect is the controller of the spell or ability that
     * made it. The damage is dealt to {@code recipientPermanent}, else to the player {@code recipientPlayerId}; with
     * neither, the recipient is unknown (a prediction) and every recipient scope counts.
     */
    private List<DamageMultiplier> floatingSourceDamageMultipliers(GameData gameData, UUID sourcePermanentId,
                                                                   Permanent source, UUID sourceControllerId,
                                                                   boolean combat, Permanent recipientPermanent,
                                                                   UUID recipientPlayerId) {
        List<FloatingContinuousEffect> floated = GameQueryService.concat(
                sourcePermanentId == null ? List.of()
                        : gameData.floatingEffectsOnPermanent(sourcePermanentId, MultiplyDamageFromSourcesEffect.class),
                source == null ? List.of()
                        : gameData.floatingEffectsOnPlayer(null, MultiplyDamageFromSourcesEffect.class));
        if (floated.isEmpty()) {
            return List.of();
        }
        UUID recipientControllerId = recipientPermanent == null ? recipientPlayerId
                : Objects.requireNonNullElse(gameQueryService.findPermanentController(gameData, recipientPermanent.getId()),
                recipientPlayerId);
        List<DamageMultiplier> multipliers = new ArrayList<>();
        for (FloatingContinuousEffect floating : floated) {
            var multiplying = (MultiplyDamageFromSourcesEffect) floating.effect();
            UUID you = floating.controllerId();
            if (multiplying.combatOnly() && !combat
                    || floating.affectedPermanentId() == null
                    && !(multiplying.sources() instanceof PermanentSubject.ControlledBy sources
                    && namesDamagePermanent(gameData, you, source, sourceControllerId, sources))
                    || !multipliesDamageTo(gameData, you, multiplying, recipientPermanent, recipientControllerId)) {
                continue;
            }
            multipliers.add(floatingMultiplier(gameData, floating,
                    MaroGoneNutsSupport.apply(gameQueryService, gameData, multiplying, multiplying.multiplier())));
        }
        return multipliers;
    }

    /** Whether {@code permanents}, with {@code you} its "you", names {@code permanent}, which {@code controllerId} controls. */
    private boolean namesDamagePermanent(GameData gameData, UUID you, Permanent permanent, UUID controllerId,
                                         PermanentSubject.ControlledBy permanents) {
        return SubjectResolutionService.namesPlayer(gameData, null, you, controllerId, permanents.players())
                && predicateEvaluationService.matchesPermanentPredicate(permanent, permanents.filter(),
                FilterContext.of(gameData).withSourceControllerId(you));
    }

    /**
     * Whether {@code multiplying}, with {@code you} its "you", multiplies damage dealt to {@code recipientPermanent},
     * which {@code recipientPlayerId} controls, or to the player {@code recipientPlayerId} when no permanent is dealt it;
     * with neither known, it may.
     */
    private boolean multipliesDamageTo(GameData gameData, UUID you, MultiplyDamageFromSourcesEffect multiplying,
                                       Permanent recipientPermanent, UUID recipientPlayerId) {
        if (recipientPermanent != null) {
            return multiplying.toPermanents() instanceof PermanentSubject.ControlledBy permanents
                    && namesDamagePermanent(gameData, you, recipientPermanent, recipientPlayerId, permanents);
        }
        if (recipientPlayerId != null) {
            return multiplying.toPlayers() != null
                    && SubjectResolutionService.namesPlayer(gameData, null, you, recipientPlayerId,
                    multiplying.toPlayers());
        }
        return true;
    }

    /**
     * Returns the combat damage multiplier for a creature based on
     * {@link DoubleEquippedCreatureCombatDamageEffect} on attached equipment.
     * Each such equipment doubles the multiplier.
     */
    private List<DamageMultiplier> equippedCreatureCombatDamageMultipliers(GameData gameData, Permanent creature) {
        return staticAbilities().attachedTo(gameData, creature, DoubleEquippedCreatureCombatDamageEffect.class)
                .stream()
                .map(active -> staticMultiplier(gameData, active, 2))
                .toList();
    }

    /** The multipliers for combat damage {@code source} deals because of its controller or itself, one entry per effect. */
    public List<DamageMultiplier> getCombatSourceDamageMultipliers(GameData gameData, Permanent source,
                                                                   Permanent recipientPermanent,
                                                                   UUID recipientPlayerId) {
        UUID controllerId = gameQueryService.findPermanentController(gameData, source.getId());
        List<DamageMultiplier> multipliers = new ArrayList<>(
                controllerDamageMultipliers(gameData, controllerId, null, true, null));
        multipliers.addAll(sourceDamageMultipliers(gameData, controllerId, source, true, recipientPermanent,
                recipientPlayerId));
        multipliers.addAll(floatingSourceDamageMultipliers(gameData, source.getId(), source, controllerId, true,
                recipientPermanent, recipientPlayerId));
        multipliers.addAll(equippedCreatureCombatDamageMultipliers(gameData, source));
        return multipliers;
    }

    /** The multipliers for combat damage dealt to the creature {@code target} itself, its Equipment's, one per effect. */
    public List<DamageMultiplier> getCombatDamageToCreatureMultipliers(GameData gameData, Permanent target) {
        return equippedCreatureCombatDamageMultipliers(gameData, target);
    }

    /** The perpetual noncombat damage bonuses granted to the resolving spell card, one per grant. */
    public List<DamageBonus> getPerpetualNoncombatDamageBonuses(GameData gameData, StackEntry entry) {
        if (entry == null || entry.getEffectiveDamageSourceCard() == null) {
            return List.of();
        }
        return grantBonuses("perpetual", gameData.perpetualNoncombatDamageBonuses.get(
                entry.getEffectiveDamageSourceCard().getId()), null);
    }

    /**
     * One "deals that much damage plus N" effect: {@code instance} identifies the effect (a static
     * ability of a permanent, a floating effect, or one grant of a turn-scoped or perpetual bonus),
     * {@code sourceName} names where it comes from in the prompt that orders it, a face-down permanent only to the
     * players who may look at it (CR 708.5), or is {@code null}, and {@code amount} is N.
     */
    public record DamageBonus(String instance, GameText sourceName, int amount) {}

    /**
     * One damage-multiplying effect: {@code instance} identifies it (a static ability of a permanent or a floating
     * effect), {@code sourceName} names where it comes from in the prompt that orders it, a face-down permanent only
     * to the players who may look at it (CR 708.5), or is {@code null}, and {@code factor} is what it multiplies the
     * damage by. Each is a replacement effect of its own, ordered by the affected player (CR 616.1).
     */
    public record DamageMultiplier(String instance, GameText sourceName, int factor) {}

    private DamageMultiplier staticMultiplier(GameData gameData, StaticAbilitiesInForce.InForce<?> active,
                                                     int multiplier) {
        return new DamageMultiplier(active.key(), active.source(),
                MaroGoneNutsSupport.apply(gameQueryService, gameData, active.effect(), multiplier));
    }

    private static DamageMultiplier floatingMultiplier(GameData gameData, FloatingContinuousEffect floating,
                                                       int factor) {
        return new DamageMultiplier(String.valueOf(floating.id()), FaceDownVisibility.effectSource(gameData, floating),
                factor);
    }

    /**
     * A source name every player reads, such as a damage bonus grant's source card's, as text; {@code null} for none.
     */
    private static GameText namedOrNull(String sourceName) {
        return sourceName == null ? null : GameText.plain(sourceName);
    }

    /**
     * One bonus per grant in {@code grants}, keyed by its place in the list; with {@code sourceColors}
     * only the grants of one of those colors count.
     */
    private static List<DamageBonus> grantBonuses(String family, List<DamageBonusGrant> grants,
                                                  List<CardColor> sourceColors) {
        if (grants == null || grants.isEmpty()) {
            return List.of();
        }
        List<DamageBonus> bonuses = new ArrayList<>();
        for (int i = 0; i < grants.size(); i++) {
            DamageBonusGrant grant = grants.get(i);
            if (grant.amount() != 0 && (sourceColors == null || sourceColors.contains(grant.color()))) {
                bonuses.add(new DamageBonus(family + "/" + i, namedOrNull(grant.sourceName()), grant.amount()));
            }
        }
        return bonuses;
    }
}
