package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.replacement.TokenCreationEvent;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Tokens one creation makes, ready to enter together once their controller has made each one's as-enters choices
 * (CR 614.12a), and the creation they go on with.
 *
 * @param event   the creation of a token blueprint, or {@code null} for token copies
 * @param copies  the token copies' creation, or {@code null} for a token blueprint
 * @param tokenIds every token's permanent id, in the creation's order
 * @param entries each token's entry; once the choices are made, without the tokens that don't enter
 */
public record PendingTokenEntry(TokenCreationEvent event,
                                PermanentChoiceContext.PreparedTokenCopyAttachments copies,
                                List<UUID> tokenIds,
                                List<BattlefieldEntryRequest> entries) {

    public PendingTokenEntry {
        if ((event == null) == (copies == null)) {
            throw new IllegalArgumentException("A token entry goes on with one creation");
        }
        tokenIds = List.copyOf(tokenIds);
        entries = List.copyOf(entries);
    }

    private PendingTokenEntry(TokenCreationEvent event, PermanentChoiceContext.PreparedTokenCopyAttachments copies,
                              List<BattlefieldEntryRequest> entries) {
        this(event, copies, entries.stream().map(entry -> entry.permanent().getId()).toList(), entries);
    }

    /** The tokens of a blueprint's creation {@code event}. */
    public static PendingTokenEntry of(TokenCreationEvent event, List<BattlefieldEntryRequest> entries) {
        return new PendingTokenEntry(event, null, entries);
    }

    /** The token copies {@code copies} creates. */
    public static PendingTokenEntry of(PermanentChoiceContext.PreparedTokenCopyAttachments copies,
                                       List<BattlefieldEntryRequest> entries) {
        return new PendingTokenEntry(null, copies, entries);
    }

    /** The same creation with its tokens' answered entries. */
    public PendingTokenEntry withEntries(List<BattlefieldEntryRequest> answered) {
        return new PendingTokenEntry(event, copies, tokenIds, answered);
    }

    /** The tokens' entries in the creation's order, {@code null} in the place of a token that doesn't enter. */
    public List<BattlefieldEntryRequest> entriesInOrder() {
        Map<UUID, BattlefieldEntryRequest> byToken = new HashMap<>();
        entries.forEach(entry -> byToken.put(entry.permanent().getId(), entry));
        return tokenIds.stream().map(byToken::get).collect(Collectors.toList());
    }

    public PendingTokenEntry deepCopy() {
        return new PendingTokenEntry(event, copies == null ? null : copies.deepCopy(), tokenIds,
                entries.stream().map(BattlefieldEntryRequest::deepCopy).toList());
    }
}
