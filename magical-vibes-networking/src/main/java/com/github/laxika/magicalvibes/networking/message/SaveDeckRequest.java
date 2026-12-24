package com.github.laxika.magicalvibes.networking.message;
import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.DeckFormat;
import java.util.List;
/**
 * A deck as the client names it. {@code commanders} are the cards designated as its commander, at most two (CR 702.124a);
 * a request may still give a single one as an object, under this name or {@code commander}.
 */
public record SaveDeckRequest(String name, List<DeckEntryInfo> entries, String id, DeckFormat format,
                              List<DeckEntryInfo> sideboard,
                              @JsonAlias("commander")
                              @JsonFormat(with = JsonFormat.Feature.ACCEPT_SINGLE_VALUE_AS_ARRAY)
                              List<DeckEntryInfo> commanders) {
    public SaveDeckRequest(String name, List<DeckEntryInfo> entries) { this(name, entries, null, DeckFormat.CASUAL, List.of(), List.of()); }
    public SaveDeckRequest {
        format = format == null ? DeckFormat.CASUAL : format;
        entries = entries == null ? List.of() : List.copyOf(entries);
        sideboard = sideboard == null ? List.of() : List.copyOf(sideboard);
        commanders = commanders == null ? List.of() : List.copyOf(commanders);
    }
    /**
     * Copies of one printing.
     *
     * @param chosenColor the color chosen for a commander that asks for one before the game begins (CR 903.4b); null, and
     *                    left out when written, for every other entry and while none is chosen
     */
    public record DeckEntryInfo(String setCode, String collectorNumber, int count,
                                @JsonInclude(JsonInclude.Include.NON_NULL) CardColor chosenColor) {
        public DeckEntryInfo(String setCode, String collectorNumber, int count) { this(setCode, collectorNumber, count, null); }
    }
}
