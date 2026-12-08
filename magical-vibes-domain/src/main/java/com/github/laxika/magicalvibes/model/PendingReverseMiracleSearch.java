package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.text.GameText;

/**
 * Search details held while the bottom-card reverse-miracle choice is answered. {@code messagePrompt} is the search's
 * prompt, rendered for the searcher when the search is offered.
 */
public record PendingReverseMiracleSearch(
        LibrarySearchParams params,
        GameText messagePrompt,
        boolean messageCanFailToFind
) {
}
