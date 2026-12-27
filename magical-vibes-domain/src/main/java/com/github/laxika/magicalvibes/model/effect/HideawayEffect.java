package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.StepKind;

import java.util.List;

/**
 * Hideaway N (CR 702.75a), what its enters trigger does: "look at the top N cards of your library, exile one of them face
 * down and put the rest on the bottom of your library in a random order". It resolves as its {@link #steps()}.
 *
 * <p>The player who looked may go on looking at the exiled card (CR 406.3), and so may whoever controls the permanent
 * later ({@code CreatureControlService} reads this effect for that).
 *
 * @param count    how many cards are looked at
 * @param imprints whether the source's other ability reads the exiled card as its imprinted card ("you may play the
 *                 exiled card": Windbrisk Heights), rather than as the cards exiled with the source (Watcher for
 *                 Tomorrow)
 */
public record HideawayEffect(int count, boolean imprints) implements CardEffect {

    /** Hideaway on a permanent whose other ability plays "the exiled card". */
    public HideawayEffect(int count) {
        this(count, true);
    }

    /** Hideaway on a permanent whose other ability is about the cards exiled with it. */
    public static HideawayEffect exilingWithSource(int count) {
        return new HideawayEffect(count, false);
    }

    /** The look, the choice, the exile and the rest. */
    public List<CardEffect> steps() {
        ExileCardsEffect exile = ExileCardsEffect.cardsWithSource(Subjects.cardsThisWay(StepKind.CHOOSE))
                .exiledFaceDown(ExileCardsEffect.FaceDown.YOU_MAY_LOOK);
        return List.of(
                LookAtTopCardsOfTargetLibraryEffect.lookingAt(count, Subjects.you()),
                ChooseCardEffect.oneOf(Subjects.cardsThisWay(StepKind.LOOK), "one of those cards")
                        .pickingInSearchWindow(imprints
                                ? "Exile one card face down (imprint). The rest go to the bottom of your library in a "
                                + "random order."
                                : "Exile one card face down. Put the rest on the bottom of your library in a random "
                                + "order."),
                imprints ? exile.imprintingOnSource() : exile,
                PutCardsIntoLibraryEffect.onBottomInRandomOrder(Subjects.theRest(StepKind.LOOK)));
    }
}
