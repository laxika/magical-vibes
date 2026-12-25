package com.github.laxika.magicalvibes.service.effect.replacement.draw;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.replacement.DrawEvent;
import com.github.laxika.magicalvibes.model.replacement.ReplacementOption;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService.ActiveStaticEffect;
import com.github.laxika.magicalvibes.service.replacement.ReplacementCandidateSource;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * A family of effects that replace the draw of one card. Applying one does what happens instead of the draw, so none can
 * be previewed and the drawing player is asked whenever two apply. Of effects that would do the same only one is
 * offered.
 */
public abstract class DrawCandidateSource implements ReplacementCandidateSource<DrawEvent> {

    /**
     * One applicable effect.
     *
     * @param key     identifies the effect instance (CR 614.5)
     * @param offered whether applying it only asks the player ("you may"), the draw waiting for the answer
     * @param instead does what happens instead of the draw, or asks
     */
    protected record DrawReplacement(String key, GameText label, boolean offered, Consumer<DrawEvent> instead) {

        DrawReplacement(String key, GameText label, Consumer<DrawEvent> instead) {
            this(key, label, false, instead);
        }
    }

    /** Adds the effects of this family that apply to {@code draw} to {@code into}. Changes nothing. */
    protected abstract void collect(GameData gameData, DrawEvent draw, List<DrawReplacement> into);

    @Override
    public final Class<DrawEvent> eventType() {
        return DrawEvent.class;
    }

    @Override
    public final List<ReplacementOption> applicable(GameData gameData, DrawEvent draw) {
        return replacements(gameData, draw).stream()
                .map(replacement -> new ReplacementOption(replacement.key(), replacement.label(),
                        ReplacementOption.Kind.REPLACEMENT, false))
                .toList();
    }

    @Override
    public final DrawEvent transform(GameData gameData, DrawEvent draw, ReplacementOption option) {
        throw new UnsupportedOperationException("A draw replacement does something else instead: " + option.key());
    }

    @Override
    public final ApplyResult<DrawEvent> apply(GameData gameData, DrawEvent draw, ReplacementOption option) {
        DrawReplacement chosen = replacements(gameData, draw.withoutApplied(option.key())).stream()
                .filter(replacement -> replacement.key().equals(option.key()))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Draw replacement no longer applies: " + option.key()));
        chosen.instead().accept(draw);
        return chosen.offered() ? new ApplyResult.Suspended<>(draw) : new ApplyResult.Applied<>(draw.asReplaced());
    }

    /**
     * Adds the first of {@code sources} that hasn't had its opportunity to replace {@code draw}, keyed by {@code family}
     * and the permanent: the others would do the same.
     */
    static <T extends CardEffect> void addFirst(GameData gameData, DrawEvent draw, String family,
                                                List<ActiveStaticEffect<T>> sources, List<DrawReplacement> into,
                                                BiConsumer<ActiveStaticEffect<T>, DrawEvent> instead) {
        for (ActiveStaticEffect<T> source : sources) {
            String key = family + ":" + source.source().getId();
            if (!draw.spent(key)) {
                into.add(new DrawReplacement(key, label(gameData, source.source()),
                        replaced -> instead.accept(source, replaced)));
                return;
            }
        }
    }

    static GameText label(GameData gameData, Permanent source) {
        return GameText.of(FaceDownVisibility.ref(gameData, source));
    }

    /** Whether the next card {@code playerId} draws is the first one they draw in their draw step this turn. */
    public static boolean isFirstOfDrawStep(GameData gameData, UUID playerId) {
        return playerId.equals(gameData.activePlayerId) && gameData.currentStep == TurnStep.DRAW
                && !gameData.turnRecords.drawStepFirstDrawTaken.contains(playerId);
    }

    private List<DrawReplacement> replacements(GameData gameData, DrawEvent draw) {
        if (draw.replaced()) {
            return List.of();
        }
        List<DrawReplacement> replacements = new ArrayList<>();
        collect(gameData, draw, replacements);
        return replacements;
    }
}
