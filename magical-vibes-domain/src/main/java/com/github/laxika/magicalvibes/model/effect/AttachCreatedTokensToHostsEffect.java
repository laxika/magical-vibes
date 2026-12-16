package com.github.laxika.magicalvibes.model.effect;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Internal resolution step: attaches the Aura tokens the resolution created, from its {@code createdFrom}-th created
 * permanent on, to {@code hostIds}, split over them in order: one each when the creation made as many as there are
 * hosts, two each after a doubler (the Asinine Antics ruling: Roles Doubling Season doubles become attached to that
 * permanent at the same time). A handler whose token creation the creating player may stop to order its replacements
 * (CR 616.1) inserts it after itself, so the tokens are attached once the creation has finished and every token it
 * made, however the replacements changed the count, is known. Tokens of other kinds the creation made (a Squirrel
 * Chatterfang added, a Food Tippy-Toe added) are left alone. When a replacement made fewer tokens than there are hosts
 * (an opponent's Halving Season), the tokens' controller chooses which of the hosts get them, one each (CR 303.4d): the
 * step inserts that choice, a {@link ChoosePermanentsEffect} whose CHOOSE step replaces an earlier one of the
 * resolution, and a copy of itself that attaches the tokens to what was chosen ({@code hostsChosen}). It records the
 * creation's {@code CREATE_TOKEN} step, every token made from {@code createdFrom} on, so a later "when you do" reads it
 * (Curse of the Werefox). Never put on a card.
 *
 * @param createdFrom the index in the resolution's created permanents of the first token this creation made
 * @param hostIds     the permanents, or the players, the tokens are created attached to, one per token before
 *                    replacements
 * @param hostsChosen whether the tokens go to the permanents the CHOOSE step before this one chose among
 *                    {@code hostIds}, one each, rather than split over all of them
 */
public record AttachCreatedTokensToHostsEffect(int createdFrom, List<UUID> hostIds, boolean hostsChosen)
        implements CardEffect {

    public AttachCreatedTokensToHostsEffect {
        hostIds = List.copyOf(Objects.requireNonNull(hostIds, "hostIds"));
    }

    /** The tokens split over all of {@code hostIds}, nothing chosen yet. */
    public AttachCreatedTokensToHostsEffect(int createdFrom, List<UUID> hostIds) {
        this(createdFrom, hostIds, false);
    }
}
