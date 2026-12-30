package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;

/**
 * Static replacement (CR 614.1a): if a matching card or permanent would be put into a graveyard, exile it instead.
 * One shape for every battlefield-wide "exile it instead" of the graveyard: Rest in Peace, Leyline of the Void,
 * Dauthi Voidwalker, Valgavoth, Dryad Militant, Forbidden Crypt, Abandoned Sarcophagus, Samurai of the Pale Curtain,
 * Void Maw, Sanctifier en-Vec, Anafenza, the Foremost. {@code GraveyardService} reads every applicable instance in one pass; when they would exile the card
 * differently (a rider), the affected card's controller, or its owner when it has none, chooses which
 * applies (CR 616.1). A card's replacement of its
 * own move to the graveyard is {@link ExileInsteadOfGraveyardReplacementEffect}, not this.
 *
 * @param graveyards              whose graveyard the move goes to, seen from the source's controller
 * @param permanentsOnly          when true only a permanent moving from the battlefield is replaced ("if a permanent
 *                                would be put into a graveyard", "if another creature would die"), tokens included,
 *                                and {@code permanentFilter} is read; when false a card from any zone is
 *                                ("from anywhere") and {@code cardFilter} is read
 * @param cardFilter              cards replaced when not {@code permanentsOnly}; {@code null} = every card. A card
 *                                leaving the battlefield is matched by {@code permanentFilter} instead when that is
 *                                set ("a permanent ... or card not on the battlefield")
 * @param permanentFilter         permanents replaced, matched as they last existed on the battlefield: read for
 *                                every move when {@code permanentsOnly}, and otherwise for a move from the
 *                                battlefield when not {@code null}; {@code null} = every permanent
 * @param includesTokens          whether a token is replaced when not {@code permanentsOnly} ("a card or token",
 *                                "a permanent, spell, or card")
 * @param excludesSource          whether the source permanent itself is left alone ("another creature")
 * @param exemptWhenCycled        whether a card put into the graveyard by being cycled is left alone ("and it wasn't
 *                                cycled")
 * @param onlyCardsYouDidntControl whether a card the source's controller controlled is left alone ("a card you
 *                                didn't control")
 * @param rider                   what happens to the exiled card besides being exiled
 */
public record GraveyardExileReplacementEffect(
        Graveyards graveyards,
        boolean permanentsOnly,
        CardPredicate cardFilter,
        PermanentPredicate permanentFilter,
        boolean includesTokens,
        boolean excludesSource,
        boolean exemptWhenCycled,
        boolean onlyCardsYouDidntControl,
        Rider rider
) implements PermanentMoveReplacementEffect {

    /** Whose graveyard a replaced move goes to, relative to the replacement's controller. */
    public enum Graveyards {
        /** "your graveyard" */
        YOURS,
        /** "an opponent's graveyard" */
        OPPONENTS,
        /** "a graveyard" */
        ANY
    }

    /** What happens to the exiled card besides being exiled. */
    public enum Rider {
        /** Nothing: every such replacement has the same outcome. */
        NONE,
        /** The card is exiled with the source permanent ("cards exiled with Void Maw"). */
        EXILED_WITH_SOURCE,
        /** The card is exiled with a void counter on it (Dauthi Voidwalker). */
        VOID_COUNTER
    }

    /** "If a card would be put into {@code graveyards} from anywhere, exile it instead." */
    public static GraveyardExileReplacementEffect cards(Graveyards graveyards) {
        return cards(graveyards, null);
    }

    /** "If a {@code filter} card would be put into {@code graveyards} from anywhere, exile it instead." */
    public static GraveyardExileReplacementEffect cards(Graveyards graveyards, CardPredicate filter) {
        return new GraveyardExileReplacementEffect(graveyards, false, filter, null, false, false, false, false,
                Rider.NONE);
    }

    /** "If a card or token would be put into {@code graveyards} from anywhere, exile it instead." */
    public static GraveyardExileReplacementEffect cardsAndTokens(Graveyards graveyards) {
        return new GraveyardExileReplacementEffect(graveyards, false, null, null, true, false, false, false,
                Rider.NONE);
    }

    /**
     * "If a {@code filter} permanent would be put into a graveyard (from the battlefield), exile it instead."
     * {@code null} = every permanent.
     */
    public static GraveyardExileReplacementEffect permanents(PermanentPredicate filter) {
        return new GraveyardExileReplacementEffect(Graveyards.ANY, true, null, filter, true, false, false, false,
                Rider.NONE);
    }

    /**
     * "If a {@code permanentFilter} permanent or a {@code cardFilter} card not on the battlefield would be put into
     * {@code graveyards}, exile it instead": a card leaving the battlefield is matched by {@code permanentFilter} as
     * the permanent last existed there, a card from any other zone by {@code cardFilter}. Tokens are left alone
     * ("a nontoken creature ... or a creature card"); {@link #includingTokens()} adds them.
     */
    public static GraveyardExileReplacementEffect permanentsAndCards(Graveyards graveyards,
                                                                     PermanentPredicate permanentFilter,
                                                                     CardPredicate cardFilter) {
        return new GraveyardExileReplacementEffect(graveyards, false, cardFilter, permanentFilter, false, false, false,
                false, Rider.NONE);
    }

    /** The same replacement, for tokens too ("a permanent, spell, or card"). */
    public GraveyardExileReplacementEffect includingTokens() {
        return new GraveyardExileReplacementEffect(graveyards, permanentsOnly, cardFilter, permanentFilter,
                true, excludesSource, exemptWhenCycled, onlyCardsYouDidntControl, rider);
    }

    /** The same replacement, leaving the source permanent itself alone ("another"). */
    public GraveyardExileReplacementEffect excludingSource() {
        return new GraveyardExileReplacementEffect(graveyards, permanentsOnly, cardFilter, permanentFilter,
                includesTokens, true, exemptWhenCycled, onlyCardsYouDidntControl, rider);
    }

    /** The same replacement, leaving a card alone that is being cycled ("and it wasn't cycled"). */
    public GraveyardExileReplacementEffect unlessCycled() {
        return new GraveyardExileReplacementEffect(graveyards, permanentsOnly, cardFilter, permanentFilter,
                includesTokens, excludesSource, true, onlyCardsYouDidntControl, rider);
    }

    /** The same replacement, only for cards the source's controller didn't control ("a card you didn't control"). */
    public GraveyardExileReplacementEffect forCardsYouDidntControl() {
        return new GraveyardExileReplacementEffect(graveyards, permanentsOnly, cardFilter, permanentFilter,
                includesTokens, excludesSource, exemptWhenCycled, true, rider);
    }

    /** The same replacement, exiling the card with {@code rider}. */
    public GraveyardExileReplacementEffect with(Rider rider) {
        return new GraveyardExileReplacementEffect(graveyards, permanentsOnly, cardFilter, permanentFilter,
                includesTokens, excludesSource, exemptWhenCycled, onlyCardsYouDidntControl, rider);
    }
}
