package com.github.laxika.magicalvibes.networking.service;

import com.github.laxika.magicalvibes.networking.model.CardView;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.model.GameLogSegment;
import com.github.laxika.magicalvibes.networking.model.GameLogEntryView;
import com.github.laxika.magicalvibes.networking.model.GameLogSegmentView;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.function.BiFunction;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Renders the game log for one player. A card segment is sent as the card itself only to a player who could look at
 * it when the line was written ({@link GameLogSegment.CardSegment#showsCardTo}); everybody else is sent its public
 * label as text, so no player gets the card, its name or its id while it is hidden from them (CR 708.5, 406.3).
 */
@Component
@RequiredArgsConstructor
public class GameLogViewFactory {

    private final CardViewFactory cardViewFactory;

    /** {@code entry} as {@code viewerId} reads it; a null viewer, such as a spectator, reads the public form. */
    public GameLogEntryView create(GameLogEntry entry, UUID viewerId) {
        return create(entry, viewerId, (card, view) -> view);
    }

    /** {@link #create(GameLogEntry, UUID)} with {@code characteristics} adding what is public of each card in the game. */
    private GameLogEntryView create(GameLogEntry entry, UUID viewerId, BiFunction<Card, CardView, CardView> characteristics) {
        List<GameLogSegmentView> segments = new ArrayList<>(entry.segments().size());
        for (int i = 0; i < entry.segments().size(); i++) {
            segments.add(switch (entry.segments().get(i)) {
                case GameLogSegment.Text text -> GameLogSegmentView.text(text.value());
                case GameLogSegment.CardSegment card -> card.showsCardTo(viewerId)
                        ? GameLogSegmentView.card(
                                characteristics.apply(card.card(), cardViewFactory.create(card.card())))
                        : GameLogSegmentView.text(entry.cardTextFor(i, viewerId));
            });
        }
        return new GameLogEntryView(List.copyOf(segments));
    }

    /**
     * Each of {@code entries} as {@code viewerId} reads it, see {@link #create}; {@code characteristics} adds to a card's
     * printed view what is public of it in the game, such as its perpetual changes.
     */
    public List<GameLogEntryView> createAll(List<GameLogEntry> entries, UUID viewerId,
                                            BiFunction<Card, CardView, CardView> characteristics) {
        return entries.stream().map(entry -> create(entry, viewerId, characteristics)).toList();
    }
}
