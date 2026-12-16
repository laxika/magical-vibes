package com.github.laxika.magicalvibes.model;

import java.util.Objects;

/**
 * Ways a payment may spend mana other than as its own color or type (CR 609.4b): they change only which symbols the mana
 * pays, never the cost or what mana was spent. The engine works them out for the payer and what is paid for, and hands
 * them to the payment in its {@link ManaSpendContext}.
 *
 * @param whiteAsRed                    white mana may pay red symbols (Sunglasses of Urza)
 * @param whiteAsAnyColorOtherColorless white mana pays any color and every other mana only as colorless (Celestial
 *                                      Dawn)
 * @param whiteAsAnyColor               white mana pays any color, other mana keeping its own (False Dawn)
 * @param anyMana                       every mana pays any color ({@link AnyManaSpending#AS_THOUGH_ANY_COLOR},
 *                                      Mycosynth Lattice) or every symbol, {C} included
 *                                      ({@link AnyManaSpending#ANY_TYPE}, CR 118.14)
 * @param snowAsAnyColor                snow mana pays any color
 * @param blueAsAnyColor                blue mana pays any color (Quicksilver Elemental's abilities)
 */
public record ManaSpendPermissions(boolean whiteAsRed, boolean whiteAsAnyColorOtherColorless,
                                   boolean whiteAsAnyColor, AnyManaSpending anyMana, boolean snowAsAnyColor,
                                   boolean blueAsAnyColor) {

    /** No permission: mana is spent as it is. */
    public static final ManaSpendPermissions NONE =
            new ManaSpendPermissions(false, false, false, AnyManaSpending.NONE, false, false);

    public ManaSpendPermissions {
        Objects.requireNonNull(anyMana, "anyMana");
    }

    /** Only {@code spending}'s permission for every mana. */
    public static ManaSpendPermissions of(AnyManaSpending spending) {
        return NONE.withAnyMana(spending);
    }

    /** Only the permission to spend snow mana as though it were mana of any color. */
    public static ManaSpendPermissions snowManaAsAnyColor() {
        return new ManaSpendPermissions(false, false, false, AnyManaSpending.NONE, true, false);
    }

    /** Only the permission to spend blue mana as though it were mana of any color. */
    public static ManaSpendPermissions blueManaAsAnyColor() {
        return new ManaSpendPermissions(false, false, false, AnyManaSpending.NONE, false, true);
    }

    /** These permissions with {@code spending} too, the wider of it and this one's for every mana. */
    public ManaSpendPermissions withAnyMana(AnyManaSpending spending) {
        AnyManaSpending wider = anyMana.or(spending);
        return wider == anyMana ? this : new ManaSpendPermissions(whiteAsRed, whiteAsAnyColorOtherColorless,
                whiteAsAnyColor, wider, snowAsAnyColor, blueAsAnyColor);
    }

    /** Every permission of this and of {@code other}: a player may use each one that applies. */
    public ManaSpendPermissions or(ManaSpendPermissions other) {
        if (other == null || other.equals(NONE) || other.equals(this)) {
            return this;
        }
        if (equals(NONE)) {
            return other;
        }
        return new ManaSpendPermissions(whiteAsRed || other.whiteAsRed,
                whiteAsAnyColorOtherColorless || other.whiteAsAnyColorOtherColorless,
                whiteAsAnyColor || other.whiteAsAnyColor, anyMana.or(other.anyMana),
                snowAsAnyColor || other.snowAsAnyColor, blueAsAnyColor || other.blueAsAnyColor);
    }

    /** Whether no permission is given. */
    public boolean isNone() {
        return equals(NONE);
    }

    /** Whether mana of {@code color} (snow when {@code snow}) may pay a {@code target} symbol. */
    boolean canPayAs(ManaColor color, boolean snow, ManaColor target) {
        if (anyMana == AnyManaSpending.ANY_TYPE) {
            return true;
        }
        if (anyMana == AnyManaSpending.AS_THOUGH_ANY_COLOR) {
            return target != ManaColor.COLORLESS || color == ManaColor.COLORLESS;
        }
        if (whiteAsAnyColorOtherColorless) {
            return color == ManaColor.WHITE ? target != ManaColor.COLORLESS : target == ManaColor.COLORLESS;
        }
        if (color == target) {
            return true;
        }
        if (target == ManaColor.COLORLESS) {
            return false;
        }
        return whiteAsAnyColor && color == ManaColor.WHITE
                || whiteAsRed && color == ManaColor.WHITE && target == ManaColor.RED
                || snowAsAnyColor && snow
                || blueAsAnyColor && color == ManaColor.BLUE;
    }

    /** Whether mana of {@code color} pays generic costs as colorless mana rather than as its color. */
    boolean paysGenericAsColorless(ManaColor color) {
        return color == ManaColor.COLORLESS || whiteAsAnyColorOtherColorless && color != ManaColor.WHITE;
    }
}
