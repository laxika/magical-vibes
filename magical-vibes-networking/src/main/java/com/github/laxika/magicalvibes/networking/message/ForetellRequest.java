package com.github.laxika.magicalvibes.networking.message;

/** Foretells the card at {@code cardIndex} of the acting player's hand, a special action (CR 116.2h, 702.143a). */
public record ForetellRequest(int cardIndex) {
}
