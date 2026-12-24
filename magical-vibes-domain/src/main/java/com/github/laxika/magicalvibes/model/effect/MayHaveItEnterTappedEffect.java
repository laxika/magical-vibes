package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.BattlefieldEntryRequest;
import com.github.laxika.magicalvibes.model.InCopies;

import java.util.Objects;

/**
 * "You may have this permanent enter tapped. If you do, [effect]." (CR 614.1d): its controller chooses before the
 * permanent enters (CR 614.12a), so a permanent they have enter tapped is tapped as it enters, and {@code ifYouDo}
 * happens as part of that entry, before the permanent is on the battlefield. {@code ifYouDo} resolves for the
 * entering permanent's controller without the stack and must not stop for an answer.
 *
 * <p>A card has the static form ({@link #ifYouDo}); the question it asks carries the paused entry
 * ({@link #forEntry}).
 *
 * @param ifYouDo      what happens when the permanent is had enter tapped
 * @param entryRequest the paused entry the question answers, {@code null} on the card
 */
@InCopies(InCopies.Treatment.COPIED)
public record MayHaveItEnterTappedEffect(CardEffect ifYouDo, BattlefieldEntryRequest entryRequest)
        implements ReplacementEffect {

    public MayHaveItEnterTappedEffect {
        Objects.requireNonNull(ifYouDo, "ifYouDo");
    }

    /** "You may have this permanent enter tapped. If you do, {@code effect}." */
    public static MayHaveItEnterTappedEffect ifYouDo(CardEffect effect) {
        return new MayHaveItEnterTappedEffect(effect, null);
    }

    /** The question for {@code request}'s entry, paused until it is answered. */
    public MayHaveItEnterTappedEffect forEntry(BattlefieldEntryRequest request) {
        return new MayHaveItEnterTappedEffect(ifYouDo, request);
    }
}
