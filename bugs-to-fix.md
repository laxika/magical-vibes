# Bugs to fix

Confirmed rules defects in the engine that are waiting for a fix. Multiplayer-only defects go in
`required-by-multiplayer.md` instead.

To add an entry, give it the next number and append it at the bottom. Remove an entry once it is fixed and tested.

---

## 675. Tokens whose creating effect names no name are named by their bare subtype on most cards

**Found:** 2026-12-23, while fixing entry 88 (Advent of the Wurm), which was fixed only for that card.

CR 111.4 says that when the spell or ability creating a token doesn't specify its name, the name is the token's subtypes
plus the word "Token". Most card classes pass the bare subtype to CreateTokenEffect ("Zombie", "Treasure"), and
TokenCardFactory.create copies it unchanged. So a token of Advent of the Wurm (Wurm Token) and one of another card (Wurm)
don't have the same name, and an object with every card name shares a name with a token named Zombie, which it shouldn't
(CardNames.isCardName tells tokens apart by the suffix).

The likely fix is for TokenCardFactory to add " Token" when the given name consists only of the token's subtypes and isn't
a name the Oracle text gives. It needs the harness lookups (findPermanent, countPermanents, assertOnBattlefield and the
like) to accept the bare name for a token, about 2000 assertions in the card tests that read the name directly to be
changed, the `"Incubator".equals(tokenName)` check, CreateTokenThenEffectHandler, TokenCreationEvent's order and the log
texts that append "token" to be checked, and a run of the whole card test suite.

---

## 676. A token copy of a permanent with its back face up may have the wrong mana value

**Found:** 2026-12-24, while fixing KindlyAncestorTest (a copy of a disturb spell). Found by reading the code;
there is no test yet.

"If a permanent or spell is a copy of the back face of a nonmodal double-faced object (even if the card representing that
copy is itself a double-faced card), the mana value of the copy is 0" (CR 202.3b, 712.6d). A token made as a copy of a
permanent whose back face is up is a double-faced token with that face up (CR 707.8a), and so is the token a copy of a
spell cast transformed becomes (CR 707.10g). `GameQueryService.getPermanentManaValue` gives both the mana value of the
front face, since `showsOwnNonmodalBackFace` doesn't ask whether the permanent is a copy. The copy on the stack is right:
its mana value is 0.

Not settled: a token that entered with its front face up and transformed later could be read either way ("the back face of a
nonmodal double-faced permanent" or "a copy of the back face"), and no ruling was found. The same question decides whether
the token a spell copy becomes counts, as it "is no longer a copy of a spell" (CR 608.3f).

Likely fix: once that is settled, let `showsOwnNonmodalBackFace` say no for a token made as a copy with its back face up,
which needs the permanent to remember that.

---
