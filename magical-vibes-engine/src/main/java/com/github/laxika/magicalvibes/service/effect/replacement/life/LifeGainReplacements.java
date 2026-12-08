package com.github.laxika.magicalvibes.service.effect.replacement.life;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.LifeGainReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.NefariousLichLifeGainReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.OpponentLifeGainBecomesLifeLossEffect;
import com.github.laxika.magicalvibes.model.replacement.LifeGainEvent;
import com.github.laxika.magicalvibes.model.replacement.ReplacementOption;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.MaroGoneNutsSupport;
import com.github.laxika.magicalvibes.service.replacement.ReplacementCandidateSource;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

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

    private record SourcedEffect(Permanent source, int index, LifeGainReplacementEffect effect) {

        String key() {
            return KEY + source.getId() + ":" + index;
        }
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
        for (Permanent source : gameData.playerBattlefields.getOrDefault(event.playerId(), List.of())) {
            List<CardEffect> statics = gameQueryService.getActiveStaticEffects(gameData, source, event.playerId());
            for (int i = 0; i < statics.size(); i++) {
                if (statics.get(i) instanceof NefariousLichLifeGainReplacementEffect) {
                    options.add(new ReplacementOption(LICH_KEY + source.getId() + ":" + i,
                            sourced(gameData, source, ": draw that many cards instead"),
                            ReplacementOption.Kind.REPLACEMENT, true));
                }
            }
        }
        for (UUID opponentId : gameData.playerBattlefields.keySet()) {
            if (opponentId.equals(event.playerId())) continue;
            for (Permanent source : gameData.playerBattlefields.getOrDefault(opponentId, List.of())) {
                List<CardEffect> statics = gameQueryService.getActiveStaticEffects(gameData, source, opponentId);
                for (int i = 0; i < statics.size(); i++) {
                    if (statics.get(i) instanceof OpponentLifeGainBecomesLifeLossEffect) {
                        options.add(new ReplacementOption(LOSS_KEY + source.getId() + ":" + i,
                                sourced(gameData, source, ": lose that much life instead"),
                                ReplacementOption.Kind.REPLACEMENT, true));
                    }
                }
            }
        }
        if (gameQueryService.lifeGainFromSpellOrAbilityBecomesLifeLoss(
                gameData, event.playerId(), event.sourceControllerId())) {
            options.add(new ReplacementOption(RAIN_KEY, "Rain of Gore: lose that much life instead",
                    ReplacementOption.Kind.REPLACEMENT, true));
        }
        for (SourcedEffect sourced : activeEffects(gameData, event)) {
            String text = sourced.effect().additionalLifeGain() != 0
                    ? "gain " + sourced.effect().additionalLifeGain() + " additional life"
                    : "multiply the life gained by "
                    + MaroGoneNutsSupport.apply(gameData, sourced.effect(), sourced.effect().lifeGainMultiplier());
            options.add(new ReplacementOption(sourced.key(),
                    sourced(gameData, sourced.source(), ": " + text),
                    ReplacementOption.Kind.REPLACEMENT, true));
        }
        return options;
    }

    /**
     * "Source{@code text}": a face-down source is named only to the players who may look at it (CR 708.5, 708.6).
     */
    private static GameText sourced(GameData gameData, Permanent source, String text) {
        return GameText.builder().ref(FaceDownVisibility.ref(gameData, source)).text(text).build();
    }

    @Override
    public LifeGainEvent transform(GameData gameData, LifeGainEvent event, ReplacementOption option) {
        if (option.key().startsWith(LICH_KEY)) {
            return event.withDrawInstead();
        }
        if (option.key().startsWith(LOSS_KEY) || option.key().equals(RAIN_KEY)) {
            return event.withLoseInstead();
        }
        SourcedEffect sourced = activeEffects(gameData, event).stream()
                .filter(candidate -> candidate.key().equals(option.key()))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Life gain replacement source left: " + option.key()));
        int amount = event.amount() + sourced.effect().additionalLifeGain();
        amount *= MaroGoneNutsSupport.apply(gameData, sourced.effect(), sourced.effect().lifeGainMultiplier());
        return event.withAmount(amount);
    }

    private List<SourcedEffect> activeEffects(GameData gameData, LifeGainEvent event) {
        List<SourcedEffect> effects = new ArrayList<>();
        for (Permanent source : gameData.playerBattlefields.getOrDefault(event.playerId(), List.of())) {
            List<CardEffect> statics = gameQueryService.getActiveStaticEffects(gameData, source, event.playerId());
            for (int i = 0; i < statics.size(); i++) {
                if (statics.get(i) instanceof LifeGainReplacementEffect replacement) {
                    effects.add(new SourcedEffect(source, i, replacement));
                }
            }
        }
        return effects;
    }
}
