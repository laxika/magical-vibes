package com.github.laxika.magicalvibes.model.filter;

/**
 * Matches a "prepared spell": a spell cast as a prepare spell from a prepared permanent's exiled copy, or a copy of
 * one (CR 723.3c, 723.3d). Codie, Ravenous Codex.
 */
public record StackEntryCastAsPrepareSpellPredicate() implements StackEntryPredicate {
}
