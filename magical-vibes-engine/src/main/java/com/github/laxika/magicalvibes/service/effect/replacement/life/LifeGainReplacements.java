package com.github.laxika.magicalvibes.service.effect.replacement.life;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.effect.LifeGainReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.NefariousLichLifeGainReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.OpponentLifeGainBecomesLifeLossEffect;
import com.github.laxika.magicalvibes.model.replacement.LifeGainEvent;
import com.github.laxika.magicalvibes.model.replacement.ReplacementOption;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.StaticAbilitiesInForce.InForce;
import com.github.laxika.magicalvibes.service.battlefield.StaticAbilitiesInForce;
import com.github.laxika.magicalvibes.service.effect.MaroGoneNutsSupport;
import com.github.laxika.magicalvibes.service.replacement.ReplacementCandidateSource;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Life-gain replacements on permanents the gaining player controls, one option per effect
 * instance: {@code additional life} (Heron of Hope) and {@code multiplies the life gained} (Boon
 * Reflection). Both only rewrite the amount, so they are pure; the gaining player is prompted only
 * when the order in which they apply changes the amount gained (CR 616.1). Nefarious Lich's
 * {@code draw that many cards instead} is also an option; once chosen no life is gained, so no
 * other life-gain replacement applies to the event. Plague Drone's and Tainted Remedy's {@code lose that
 * much life instead} is likewise an option that ends the gain, and so is Rain of Gore's, which applies to
 * a gain caused by a spell or ability its gaining player controls.
 */
@Component
public class LifeGainReplacements implements ReplacementCandidateSource<LifeGainEvent> {

    private static final String KEY = "LifeGain:";
    private static final String LICH_KEY = "LifeGainDraw:";
    private static final String LOSS_KEY = "LifeGainLoss:";
    private static final String RAIN_KEY = "LifeGainRain";

    private final GameQueryService gameQueryService;

    public LifeGainReplacements(GameQueryService gameQueryService) {
        this.gameQueryService = gameQueryService;
    }

    @Override
    public Class<LifeGainEvent> eventType() {
        return LifeGainEvent.class;
    }

    @Override
    public List<ReplacementOption> applicable(GameData gameData, LifeGainEvent event) {
        if (event.amount() <= 0 || event.drawInstead() || event.loseInstead()) {
            return List.of();
        }
        List<ReplacementOption> options = new ArrayList<>();
        StaticAbilitiesInForce inForce = gameQueryService.staticAbilitiesInForce();
        for (var active : inForce.controlledBy(gameData, event.playerId(), NefariousLichLifeGainReplacementEffect.class)) {
            options.add(new ReplacementOption(LICH_KEY + active.key(),
                    sourced(active, ": draw that many cards instead"), ReplacementOption.Kind.REPLACEMENT, true));
        }
        for (var active : inForce.all(gameData, OpponentLifeGainBecomesLifeLossEffect.class)) {
            if (!event.playerId().equals(active.controllerId())) {
                options.add(new ReplacementOption(LOSS_KEY + active.key(),
                        sourced(active, ": lose that much life instead"), ReplacementOption.Kind.REPLACEMENT, true));
            }
        }
        if (gameQueryService.lifeGainFromSpellOrAbilityBecomesLifeLoss(
                gameData, event.playerId(), event.sourceControllerId())) {
            options.add(new ReplacementOption(RAIN_KEY, "Rain of Gore: lose that much life instead",
                    ReplacementOption.Kind.REPLACEMENT, true));
        }
        for (InForce<LifeGainReplacementEffect> sourced : activeEffects(gameData, event)) {
            String text = sourced.effect().additionalLifeGain() != 0
                    ? "gain " + sourced.effect().additionalLifeGain() + " additional life"
                    : "multiply the life gained by "
                    + MaroGoneNutsSupport.apply(gameQueryService, gameData, sourced.effect(),
                    sourced.effect().lifeGainMultiplier());
            options.add(new ReplacementOption(KEY + sourced.key(),
                    sourced(sourced, ": " + text),
                    ReplacementOption.Kind.REPLACEMENT, true));
        }
        return options;
    }

    /** "Source{@code text}". */
    private static GameText sourced(InForce<?> active, String text) {
        return GameText.builder().append(active.source()).text(text).build();
    }

    @Override
    public LifeGainEvent transform(GameData gameData, LifeGainEvent event, ReplacementOption option) {
        if (option.key().startsWith(LICH_KEY)) {
            return event.withDrawInstead();
        }
        if (option.key().startsWith(LOSS_KEY) || option.key().equals(RAIN_KEY)) {
            return event.withLoseInstead();
        }
        InForce<LifeGainReplacementEffect> sourced = activeEffects(gameData, event).stream()
                .filter(candidate -> option.key().equals(KEY + candidate.key()))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Life gain replacement source left: " + option.key()));
        int amount = event.amount() + sourced.effect().additionalLifeGain();
        amount *= MaroGoneNutsSupport.apply(gameQueryService, gameData, sourced.effect(),
                    sourced.effect().lifeGainMultiplier());
        return event.withAmount(amount);
    }

    private List<InForce<LifeGainReplacementEffect>> activeEffects(GameData gameData, LifeGainEvent event) {
        return gameQueryService.staticAbilitiesInForce()
                .controlledBy(gameData, event.playerId(), LifeGainReplacementEffect.class);
    }
}
