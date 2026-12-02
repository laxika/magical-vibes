package com.github.laxika.magicalvibes.model.effect;

/**
 * "Planeswalk" (CR 701.31b): the planar controller puts each face-up planar card on the bottom of the planar deck and
 * turns the top card face up. {@link #to(CardSubject)} planeswalks to the planar cards a step named instead of the top
 * card ("simultaneously planeswalk to both of them", Spatial Merging), and {@link #toWithoutDeparting(CardSubject)}
 * also keeps the face-up cards ("planeswalk to it, except don't planeswalk away from any plane", Norn's Seedcore).
 *
 * @param to        the planar deck's cards planeswalked to; {@code null} for the top card of the planar deck
 * @param departing whether the face-up planar cards are planeswalked away from
 */
public record PlaneswalkEffect(CardSubject to, boolean departing) implements CardEffect {

    public PlaneswalkEffect {
        if (to == null && !departing) {
            throw new IllegalArgumentException("A planeswalk to the top card departs from the face-up cards");
        }
    }

    /** "Planeswalk": to the top card of the planar deck. */
    public PlaneswalkEffect() {
        this(null, true);
    }

    /** "Planeswalk to [them]": to the cards {@code cards} names in the planar deck, all at once. */
    public static PlaneswalkEffect to(CardSubject cards) {
        return new PlaneswalkEffect(java.util.Objects.requireNonNull(cards, "cards"), true);
    }

    /** "Planeswalk to it, except don't planeswalk away from any plane." */
    public static PlaneswalkEffect toWithoutDeparting(CardSubject cards) {
        return new PlaneswalkEffect(java.util.Objects.requireNonNull(cards, "cards"), false);
    }
}
