package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Ability;
import com.github.laxika.magicalvibes.model.AbilityEffects;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.TemporaryGlobalTriggeredAbility;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantEffectToTargetEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.GrantTriggeredAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.RampageEffect;
import com.github.laxika.magicalvibes.model.trigger.Trigger;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.GainableAbilities;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class GrantEffectToTargetEffectHandler implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final SubjectResolutionService subjectResolutionService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return GrantEffectToTargetEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var e = (GrantEffectToTargetEffect) effect;

        if (e.subject() instanceof PermanentSubject.Attached) {
            Permanent enchanted = subjectResolutionService.permanent(gameData, entry, effect, e.subject());
            if (enchanted != null) {
                grantTo(gameData, entry, e, enchanted);
            }
            return;
        }

        if (!(e.subject() instanceof PermanentSubject.Target)) {
            // Found once, as the effect resolves (CR 611.2c).
            for (Permanent permanent : subjectResolutionService.permanents(gameData, entry, effect, e.subject())) {
                grantTo(gameData, entry, e, permanent);
            }
            return;
        }

        for (Permanent target : subjectResolutionService.permanents(gameData, entry, effect,
                Subjects.target())) {
            grantTo(gameData, entry, e, target);
        }
    }

    private void grantTo(GameData gameData, StackEntry entry, GrantEffectToTargetEffect e, Permanent target) {
        // "If it doesn't have [ability], it gains that ability" — grant at most once (Musician).
        // Some abilities intentionally add another instance each time they resolve (Bushido).
        if (e.skipIfAlreadyPresent()
                && (alreadyHasGrantedEffect(gameData, target, e.grantedAbility(), e.grantedEffect())
                || alreadyHasRampage(gameData, target, e.grantedAbility(), e.grantedEffect()))) {
            return;
        }

        if (e.delayedTrigger()) {
            // "When it dies under your control this turn": a delayed triggered ability about the target, controlled by
            // the effect's controller, not an ability the permanent gains (CR 603.7c).
            gameData.temporaryGlobalTriggeredAbilities.add(new TemporaryGlobalTriggeredAbility(
                    entry.getControllerId(), entry.getCard(), (TriggeredAbility) e.grantedAbility(),
                    null, false, false, gameData.turnNumber, null, target.getId()));
            return;
        }

        if (e.grantedAbility() instanceof StaticAbility ability && ability.effects().stream()
                .anyMatch(granted -> !GainableAbilities.canGain(gameQueryService, gameData, target, granted))) {
            return;
        }

        // "Until your next upkeep" ends at the upkeep of the effect's controller; with no stated duration the
        // grant lasts until the permanent leaves (CR 611.2a).
        gameData.grantAbilityToPermanent(entry, grantedBySource(entry, e.grantedAbility()), target.getId(),
                e.duration());

        String durationText = Duration.UNTIL_END_OF_TURN.equals(e.duration()) ? " until end of turn"
                : Duration.UNTIL_END_OF_COMBAT.equals(e.duration()) ? " until end of combat"
                : Duration.UNTIL_CONTROLLERS_NEXT_UPKEEP.equals(e.duration()) ? " until your next upkeep"
                : Duration.UNTIL_YOUR_NEXT_TURN.equals(e.duration()) ? " until your next turn"
                : Duration.UNTIL_END_OF_YOUR_NEXT_TURN.equals(e.duration()) ? " until the end of your next turn" : "";
        gameLogService.append(gameData, GameLog.builder()
                .card(entry.getCard())
                .text(" grants a " + AbilityEffects.label(e.grantedAbility()) + " ability to ")
                .card(target.getCard())
                .text(durationText + ".")
                .build());
        log.info("Game {} - {} grants {} effect to {}{}",
                gameData.id, entry.getCard().getName(), AbilityEffects.label(e.grantedAbility()),
                target.getCard().getName(), durationText);
    }

    /**
     * Names the source of the resolving ability as the granted triggered ability's granting permanent
     * ({@link TriggeredAbility#grantingPermanentId()}): "transform Optimus Prime" in the ability Optimus Prime gives the
     * chosen creature.
     */
    private static Ability grantedBySource(StackEntry entry, Ability granted) {
        return granted instanceof TriggeredAbility triggered && entry.getSourcePermanentId() != null
                ? triggered.withGrantingPermanentId(entry.getSourcePermanentId())
                : granted;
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
