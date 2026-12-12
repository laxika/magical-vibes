package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.filter.CardPredicate;

import java.util.Objects;
import java.util.function.UnaryOperator;

/**
 * Static marker effect: "You may play lands from the top of your library."
 * The permission applies to the source permanent's controller and uses the normal land-play
 * timing and per-turn land-play allowance. When {@code filter} is non-null, only matching lands
 * may be played.
 *
 * <p>{@code libraryOwners} names whose libraries it opens, judged for the permission's holder as it is checked: your
 * own by default, {@code eachPlayer()} for "you may play lands from the top of any player's library" (Windriddle
 * Palaces, read from a face-up plane as its planar controller's), a target player fixed as a resolution floats it
 * ({@link PlayersFixedWhenFloatedEffect}; Xanathar, Guild Kingpin).
 */
public record PlayLandsFromTopOfLibraryEffect(CardPredicate filter, PlayerSubject libraryOwners)
        implements PlayersFixedWhenFloatedEffect {

    public PlayLandsFromTopOfLibraryEffect {
        Objects.requireNonNull(libraryOwners, "libraryOwners");
        if (libraryOwners.declaresTarget()) {
            throw new IllegalArgumentException("A library-top permission declares no target: " + libraryOwners);
        }
    }

    public PlayLandsFromTopOfLibraryEffect(CardPredicate filter) {
        this(filter, Subjects.you());
    }

    public PlayLandsFromTopOfLibraryEffect() {
        this(null);
    }

    /** This permission over the top of the libraries {@code owners} names rather than your own. */
    public PlayLandsFromTopOfLibraryEffect fromLibrariesOf(PlayerSubject owners) {
        return new PlayLandsFromTopOfLibraryEffect(filter, owners);
    }

    @Override
    public CardEffect withPlayersFixed(UnaryOperator<PlayerSubject> fix) {
        return new PlayLandsFromTopOfLibraryEffect(filter, fix.apply(libraryOwners));
    }
}
