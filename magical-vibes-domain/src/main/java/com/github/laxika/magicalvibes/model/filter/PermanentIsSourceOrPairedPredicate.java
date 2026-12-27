package com.github.laxika.magicalvibes.model.filter;

/** Matches the source permanent itself or the creature it is soulbond-paired with. */
public record PermanentIsSourceOrPairedPredicate() implements PermanentRelationPredicate {
}
