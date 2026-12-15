package com.github.laxika.magicalvibes.model.amount;

/**
 * The number of cards put into the targeted player's graveyard from anywhere this turn, read from
 * the turn history ({@code ZoneMoveHistory}). Tokens are excluded (a token is not a card); each arrival
 * counts, a card put there twice counting twice (CR 400.7), and cards that later left it are still
 * counted. The target player's id comes from the stack entry's target channel.
 * Used by Fraying Sanity.
 */
public record CardsPutIntoGraveyardByTargetPlayerThisTurn() implements DynamicAmount {
}
