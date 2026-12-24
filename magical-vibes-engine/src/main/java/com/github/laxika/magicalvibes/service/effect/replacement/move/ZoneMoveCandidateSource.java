package com.github.laxika.magicalvibes.service.effect.replacement.move;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.DepartureSnapshot;
import com.github.laxika.magicalvibes.model.Destination;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.replacement.MoveRider;
import com.github.laxika.magicalvibes.model.replacement.ReplacementOption;
import com.github.laxika.magicalvibes.model.replacement.ZoneMoveEvent;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.replacement.ReplacementCandidateSource;

import java.util.ArrayList;
import java.util.List;

/**
 * A family of replacement effects that change where a card or permanent goes. Each only names the new destination and
 * its riders: the move is made once, after all of them have applied.
 */
abstract class ZoneMoveCandidateSource implements ReplacementCandidateSource<ZoneMoveEvent> {

    static final GameText EXILE_IT = GameText.plain("Exile it");

    /**
     * One applicable effect.
     *
     * @param key    identifies the effect instance (CR 614.5)
     * @param label  what the chooser reads when it is the effect that decides the outcome
     * @param to     where the object goes instead
     * @param riders what else happens
     */
    protected record MoveReplacement(String key, GameText label, Destination to, List<MoveRider> riders) {

        MoveReplacement(String key, String label, Destination to, MoveRider... riders) {
            this(key, GameText.plain(label), to, List.of(riders));
        }

        /** "Exile it instead", with nothing else: every such effect has the same outcome. */
        static MoveReplacement exile(String key) {
            return new MoveReplacement(key, EXILE_IT, Destination.exile(), List.of());
        }
    }

    /** Adds the effects of this family that apply to {@code event} as it stands to {@code into}. Changes nothing. */
    protected abstract void collect(GameData gameData, ZoneMoveEvent event, List<MoveReplacement> into);

    @Override
    public final Class<ZoneMoveEvent> eventType() {
        return ZoneMoveEvent.class;
    }

    @Override
    public final List<ReplacementOption> applicable(GameData gameData, ZoneMoveEvent event) {
        List<MoveReplacement> replacements = replacements(gameData, event);
        if (replacements.isEmpty()) {
            return List.of();
        }
        return replacements.stream()
                .map(replacement -> new ReplacementOption(replacement.key(), replacement.label(),
                        ReplacementOption.Kind.REPLACEMENT, true))
                .toList();
    }

    @Override
    public final ZoneMoveEvent transform(GameData gameData, ZoneMoveEvent event, ReplacementOption option) {
        MoveReplacement chosen = replacements(gameData, event).stream()
                .filter(replacement -> replacement.key().equals(option.key()))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Move replacement no longer applies: " + option.key()));
        return event.to(chosen.to(), chosen.riders());
    }

    private List<MoveReplacement> replacements(GameData gameData, ZoneMoveEvent event) {
        List<MoveReplacement> replacements = new ArrayList<>();
        collect(gameData, event, replacements);
        return replacements;
    }

    /** Whether the moving object is a token, one a continuous effect made included (CR 111.7). */
    static boolean isToken(GameQueryService gameQueryService, GameData gameData, ZoneMoveEvent event) {
        Card card = event.card();
        if (card.isToken() || gameData.dynamicTokenCardIds.contains(card.getId())) {
            return !card.isTokenCard();
        }
        if (event.permanent() == null) {
            return false;
        }
        DepartureSnapshot leaving = gameData.leavingTogether.get(event.permanent().getId());
        return leaving != null ? leaving.permanent().isLastKnownToken()
                : gameQueryService.isToken(gameData, event.permanent());
    }

    static boolean toGraveyard(ZoneMoveEvent event) {
        return event.destination() instanceof Destination.Graveyard;
    }
}
