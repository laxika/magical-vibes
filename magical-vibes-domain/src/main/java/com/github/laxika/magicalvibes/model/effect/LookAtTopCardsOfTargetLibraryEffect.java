package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.Fixed;

import java.util.Objects;

/**
 * "Look at the top N cards of target player's library", "of your library", "of each player's library": the cards stay
 * where they are, in their order (CR 701.20e), and the step records {@code StepKind.LOOK}, so what is done with them is
 * the next steps: {@code ChooseCardEffect} among {@code Subjects.cardsThisWay(LOOK)}, the chosen ones moved, and
 * {@code Subjects.theRest(LOOK)} put where the text says (Gonti, Lord of Luxury; Cruel Fate). "You may put that card on
 * the bottom of that player's library" is {@code ConditionalEffect(new HappenedThisWay(LOOK), new
 * MayEffect(PutCardsIntoLibraryEffect.onBottom(Subjects.cardsThisWay(LOOK)), ...))} (Jace, the Mind Sculptor).
 *
 * <p>{@link #lookingAt} names the libraries, looked at in APNAP order. Only the player who looks is shown the cards; to
 * everyone else a hidden card stays "a card". Nothing pops up when the next step has them choose in the search window,
 * which shows the cards itself.
 *
 * <p>Without named libraries the look is at the library of the entry's target, else the controller's: the pure peek
 * (Dewdrop Spy, Orcish Spy), where a single card is shown in a window its player closes, and Visions, the one with a
 * {@link TargetLibraryAction} of its own. Eye Spy / Wand of Denial's "look at top card, may put it into the graveyard
 * with a cost" is {@link LookAtTargetPlayerTopCardMayGraveyardEffect}.
 *
 * @param count     how many cards to look at; any {@link DynamicAmount}: {@link Fixed} for a printed number,
 *                  {@code XValue} for an {@code {X}} spell (Sealed Fate)
 * @param action    whether the controller may also have the player shuffle
 * @param libraries whose libraries the look is at, or {@code null} for the entry's target (else its controller)
 * @param looker    who looks, {@code null} for the controller ({@link #by})
 */
public record LookAtTopCardsOfTargetLibraryEffect(DynamicAmount count, TargetLibraryAction action,
                                                  PlayerSubject libraries, PlayerSubject looker)
        implements CardEffect {

    public LookAtTopCardsOfTargetLibraryEffect {
        if (libraries != null && action != TargetLibraryAction.LOOK_ONLY) {
            throw new IllegalArgumentException("Only a LOOK_ONLY look names its libraries: " + action);
        }
        if (looker != null && (libraries == null || looker.declaresTarget())) {
            throw new IllegalArgumentException("Another player looks only at named libraries, and is no target of "
                    + "this step: " + looker);
        }
    }

    public LookAtTopCardsOfTargetLibraryEffect(DynamicAmount count, TargetLibraryAction action) {
        this(count, action, null, null);
    }

    public LookAtTopCardsOfTargetLibraryEffect(int count, TargetLibraryAction action) {
        this(new Fixed(count), action);
    }

    /**
     * "Look at the top [count] card(s) of [libraries]": {@code you()} (Delver of Secrets), {@code eachPlayer()} (Case the
     * Joint), {@code targetPlayerDeclaredElsewhere()} (Spy Network); only {@code targetPlayer()} declares a target.
     */
    public static LookAtTopCardsOfTargetLibraryEffect lookingAt(int count, PlayerSubject libraries) {
        return lookingAt(new Fixed(count), libraries);
    }

    /**
     * "Look at the top X cards of your library, where X is your life total" (Ajani, Outland Chaperone): the count read
     * as the look resolves.
     */
    public static LookAtTopCardsOfTargetLibraryEffect lookingAt(DynamicAmount count, PlayerSubject libraries) {
        return new LookAtTopCardsOfTargetLibraryEffect(count, TargetLibraryAction.LOOK_ONLY,
                Objects.requireNonNull(libraries, "libraries"), null);
    }

    /** "Target player looks at the top three cards of their library" (Ashnod's Cylix): {@code player} looks. */
    public LookAtTopCardsOfTargetLibraryEffect by(PlayerSubject player) {
        return new LookAtTopCardsOfTargetLibraryEffect(count, action, libraries,
                Objects.requireNonNull(player, "player"));
    }

    @Override
    public TargetSpec targetSpec() {
        if (libraries != null) {
            return libraries.declaresTarget() ? TargetSpec.benign(TargetPredicates.player()) : TargetSpec.NONE;
        }
        return action == TargetLibraryAction.MAY_SHUFFLE ? TargetSpec.benign(TargetPredicates.player())
                : CardEffect.super.targetSpec();
    }
}
