package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Ability;
import com.github.laxika.magicalvibes.model.AbilityEffects;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.TemporaryGlobalTriggeredAbility;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.condition.TargetPlayerIs;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantEffectToTargetEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.GrantTriggeredAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.ProtectionFromColorsEffect;
import com.github.laxika.magicalvibes.model.effect.ProtectionFromPlayersEffect;
import com.github.laxika.magicalvibes.model.effect.RampageEffect;
import com.github.laxika.magicalvibes.model.trigger.Trigger;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.GainableAbilities;
import com.github.laxika.magicalvibes.service.effect.GrantedAbilityViewFactory;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class GrantEffectToTargetEffectHandler implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final SubjectResolutionService subjectResolutionService;
    private final GrantedAbilityViewFactory grantedAbilityViewFactory;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return GrantEffectToTargetEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var e = (GrantEffectToTargetEffect) effect;
        Ability ability = asGranted(gameData, entry, effect, e.grantedAbility());
        if (ability == null) {
            return;
        }
        // Found once, as the effect resolves (CR 611.2c).
        for (Permanent permanent : subjectResolutionService.permanents(gameData, entry, effect, e.subject())) {
            grantTo(gameData, entry, e, ability, permanent);
        }
    }

    /**
     * {@code granted} with what the resolving spell or ability itself names in it fixed: its source as a triggered
     * ability's granting permanent ({@link TriggeredAbility#grantingPermanentId()}: "transform Optimus Prime" in the
     * ability Optimus Prime gives the chosen creature), "the player who cast [this spell]" ({@link TargetPlayerIs} with
     * no player; a copy, which nobody cast, names none, CR 707.10), "each of your opponents" and the colors of "the
     * chosen color" and of the target permanent (CR 608.2h). {@code null} when nothing is left to grant.
     */
    private Ability asGranted(GameData gameData, StackEntry entry, CardEffect effect, Ability granted) {
        if (granted instanceof StaticAbility statik) {
            List<CardEffect> effects = statik.effects().stream()
                    .map(part -> asGranted(gameData, entry, effect, part)).filter(Objects::nonNull).toList();
            return effects.equals(statik.effects()) ? statik : effects.isEmpty() ? null : new StaticAbility(effects);
        }
        if (!(granted instanceof TriggeredAbility triggered)) {
            return granted;
        }
        TriggeredAbility fixed = entry.getSourcePermanentId() == null ? triggered
                : triggered.withGrantingPermanentId(entry.getSourcePermanentId());
        return !entry.isCopy() && fixed.options().eventCondition() instanceof TargetPlayerIs player
                && player.playerId() == null
                ? fixed.withOptions(fixed.options().withEventCondition(player.withPlayer(entry.getCasterId()))) : fixed;
    }

    private CardEffect asGranted(GameData gameData, StackEntry entry, CardEffect effect, CardEffect granted) {
        if (granted instanceof ProtectionFromPlayersEffect players && players.eachOpponent()) {
            return new ProtectionFromPlayersEffect(gameData.playerIds.stream()
                    .filter(playerId -> !playerId.equals(entry.getControllerId())).collect(Collectors.toSet()), true);
        }
        if (!(granted instanceof ProtectionFromColorsEffect protection)) {
            return granted;
        }
        Set<CardColor> colors = switch (protection.colorSet()) {
            case CHOSEN -> {
                Permanent source = subjectResolutionService.sourceAsItIsOrLastWas(gameData, entry);
                CardColor chosen = source == null ? null : source.choicesFor(entry.getGainLink()).color();
                yield chosen == null ? Set.of() : Set.of(chosen);
            }
            case OF_TARGET -> {
                Permanent target = subjectResolutionService.permanent(gameData, entry, effect, Subjects.target());
                yield target == null ? Set.of() : gameQueryService.getEffectiveColors(gameData, target);
            }
            default -> null;
        };
        return colors == null ? protection
                : colors.isEmpty() ? null : new ProtectionFromColorsEffect(Set.copyOf(colors));
    }

    private void grantTo(GameData gameData, StackEntry entry, GrantEffectToTargetEffect e, Ability granted,
                         Permanent target) {
        // "If it doesn't have [ability], it gains that ability" — grant at most once (Musician).
        // Some abilities intentionally add another instance each time they resolve (Bushido).
        if (e.skipIfAlreadyPresent()
                && (alreadyHasGrantedEffect(gameData, target, granted, AbilityEffects.effectsOf(granted).getFirst())
                || alreadyHasRampage(gameData, target, granted, AbilityEffects.effectsOf(granted).getFirst()))) {
            return;
        }

        if (e.delayedTrigger()) {
            // "When it dies under your control this turn": a delayed triggered ability about the target, controlled by
            // the effect's controller, not an ability the permanent gains (CR 603.7c).
            gameData.addDelayedAbility(new TemporaryGlobalTriggeredAbility(
                    entry.getControllerId(), entry.getCard(), (TriggeredAbility) granted,
                    null, false, false, gameData.turnNumber, null, target.getId()));
            return;
        }

        if (granted instanceof StaticAbility ability && ability.effects().stream()
                .anyMatch(effect -> !GainableAbilities.canGain(gameQueryService, gameData, target, effect))) {
            return;
        }

        // "Until your next upkeep" ends at the upkeep of the effect's controller; with no stated duration the
        // grant lasts until the permanent leaves (CR 611.2a).
        gameData.grantAbilityToPermanent(entry, granted, target.getId(), e.duration());

        String durationText = Duration.UNTIL_END_OF_TURN.equals(e.duration()) ? " until end of turn"
                : Duration.UNTIL_END_OF_COMBAT.equals(e.duration()) ? " until end of combat"
                : Duration.UNTIL_CONTROLLERS_NEXT_UPKEEP.equals(e.duration()) ? " until your next upkeep"
                : Duration.UNTIL_YOUR_NEXT_TURN.equals(e.duration()) ? " until your next turn"
                : Duration.UNTIL_END_OF_YOUR_NEXT_TURN.equals(e.duration()) ? " until the end of your next turn" : "";
        String text = granted instanceof StaticAbility ability && ability.effects().size() == 1
                ? grantedAbilityViewFactory.format(ability.effects().getFirst()) : null;
        if (text != null) {
            gameLogService.append(gameData, GameLog.builder().ref(FaceDownVisibility.ref(gameData, target))
                    .text(" gains \"" + text + "\"" + durationText + ".").build());
            return;
        }
        gameLogService.append(gameData, GameLog.builder()
                .ref(FaceDownVisibility.ref(gameData, entry))
                .text(" grants a " + AbilityEffects.label(granted) + " ability to ")
                .ref(FaceDownVisibility.ref(gameData, target))
                .text(durationText + ".")
                .build());
    }

    private boolean alreadyHasGrantedEffect(GameData gameData, Permanent target, Ability ability,
                                            CardEffect granted) {
        List<CardEffect> grantedEffects = gameQueryService.computeStaticBonus(gameData, target).grantedEffects();
        boolean printed = hasItsPrintedAbilities(gameData, target);
        if (ability instanceof StaticAbility) {
            return printed && target.getCard().getStaticEffects().contains(granted) || grantedEffects.contains(granted);
        }
        if (ability instanceof TriggeredAbility triggered) {
            Trigger trigger = triggered.conditions().getFirst().trigger();
            return printed && target.getCard().getTriggerEffects(trigger).contains(granted)
                    || grantedTriggerEffects(grantedEffects, trigger).contains(granted);
        }
        return false;
    }

    /** Whether {@code target} has its card's abilities: it isn't face down and no effect made it lose them. */
    private boolean hasItsPrintedAbilities(GameData gameData, Permanent target) {
        return !target.isFaceDown() && !gameQueryService.hasLostPrintedAbilities(gameData, target);
    }

    private boolean alreadyHasRampage(GameData gameData, Permanent target, Ability ability,
                                      CardEffect granted) {
        Trigger becomesBlocked = Triggers.becomesBlocked();
        if (!(granted instanceof RampageEffect) || !(ability instanceof TriggeredAbility triggered)
                || !triggered.hasTrigger(becomesBlocked)) {
            return false;
        }
        return hasItsPrintedAbilities(gameData, target)
                && containsRampage(target.getCard().getTriggerEffects(becomesBlocked))
                || containsRampage(grantedTriggerEffects(
                gameQueryService.computeStaticBonus(gameData, target).grantedEffects(), becomesBlocked));
    }

    /** The effects of the granted triggered abilities among {@code grantedEffects} that have {@code trigger}. */
    private static List<CardEffect> grantedTriggerEffects(List<CardEffect> grantedEffects, Trigger trigger) {
        List<CardEffect> effects = new ArrayList<>();
        for (CardEffect effect : grantedEffects) {
            if (effect instanceof GrantTriggeredAbilityEffect grant
                    && grant.grantedAbility() instanceof TriggeredAbility grantedTriggered
                    && grantedTriggered.hasTrigger(trigger)) {
                effects.addAll(AbilityEffects.effectsOf(grantedTriggered));
            }
        }
        return effects;
    }

    private static boolean containsRampage(Iterable<CardEffect> effects) {
        for (CardEffect effect : effects) {
            if (effect instanceof RampageEffect) {
                return true;
            }
        }
        return false;
    }
}
