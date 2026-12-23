# Oracle data and the card modules

How card metadata is loaded, and the layout of the card and card-data modules.

## For card authors and build fixes

- A card class goes in `magical-vibes-card/{letter}`; one constructed by a card of another letter (back face, meld partner, conjure target) goes in `shared`; infrastructure in `core`. Letter modules cannot depend on each other, so a card in the wrong module fails compilation. No card module may depend on Spring.
- Card constructors hold only engine logic; `Card()` fills all metadata from the registered oracle data.
- The oracle name at a `@CardRegistration` collector number must read as the class name (`CardRegistry.verifyOracleNameMatchesClass`), or the set fails to load.
- Tests run `ON_DEMAND` (`OracleLoadMode`): `@CardUsed` preloads sets. Gradle tests prefer MTGJSON and share the repository-root `card-data-cache`.

## Loading

### A stored set is refreshed only by a version bump
A set's two files pin its data, legality included; only a new `StoredSet.CONVERSION_VERSION`, or deleting them, re-downloads it.
Owner: `SetDataStore`.
Why: oracle text must not differ between runs or providers.

### A set is stored already mapped
Faces are mapped once, at conversion, and stored as `OracleData`; loading maps nothing. Any change to what conversion writes, a new `Keyword` or `CardSubtype` constant included, bumps `StoredSet.CONVERSION_VERSION`.
Owner: `StoredSetConverter`, `StoredSet.CONVERSION_VERSION`.
Why: mapping every face on every start was paid by each test JVM and server start; a file without the bump keeps the old mapping.

### A set load reads only what it loads
`set-{code}.cbor` (`StoredSet`) holds what loading a set reads; legalities and what only the card browser shows are in `set-{code}.details.cbor` (`StoredSetDetails`), read on demand. Both come from one download.
Owner: `SetDataStore`, `ConvertedSet`.
Why: legalities and display data were a large part of every set parse and no load used them.

### A loader reads; the registry registers
`OracleLoader.loadSet` returns data and writes nothing; every registration happens in `CardRegistry.register`.
Owner: `CardRegistry`.
Why: per-provider registration loops drift apart.

### Rules decisions about a face live in one mapper
A `SetSource` handles provider quirks and builds uninterpreted `RawFace`s; every rules decision is made in `FaceOracleMapper`, which both sources reach through `StoredSetConverter`.
Owner: `FaceOracleMapper`.
Why: a rule written per provider diverges (a back face inheriting Defender could not attack).

### Catalog-wide searches read oracle data, not built cards
A random card from the whole catalog, or the card names a prompt offers, comes from `CardCatalog.getEntries()` or `findPrintings(Predicate<OracleData>)`; only a chosen printing is built. Characteristic rules shared with `Card` (`manaValue`, `hasType`, `names`) live on `OracleData`.
Owner: `CardRegistry.getEntries`.
Why: building all ~32k card classes to read two fields cost a test JVM about 20 seconds.

### A class registered at a token's number is a token, not a card (CR 108.2b)
A class whose collector number only the set's token list has gets the token's oracle data and is recorded as a token class, which `DeckValidationService` rejects in every format.
Owner: `StoredSetOracleLoader.mergeImplementedTokenPrintings`, `CardPrintingRegistry.isTokenClass`.
Why: the token printings of `SLD` are registered classes that otherwise look like cards.

### Card data is wired by the outer context
`GameEngineConfig` does not import `CardDataConfiguration`; the application and test contexts do, and the headless simulation context reuses the application's beans.
Owner: `HeadlessSimulationContext`.
Why: every set would otherwise be loaded twice.

## Split cards

### Off the stack a split card is both halves (CR 709.4)
The whole card has both names, the combined mana value and both halves' types and colours, under the `split` and `aftermath` layouts; whatever leaves the stack is the whole card.
Owner: `FaceOracleMapper.toSplitCardOracleData`; `StackEntry.getPhysicalCard`.
Why: Commit // Memory has mana value 10 everywhere but the stack.

### On the stack only the cast half exists (CR 709.3b)
Halves are the modes of one `ChooseOneEffect` in printed order; choosing mode *i* gives the spell half *i*'s characteristics, and an aftermath spell is its cast half.
Owner: `SpellCastingService.applyModeManaCost`; `StackEntry.getCard`.
Why: timing, cost and colour come from the half alone.

### Only a castable half is offered (CR 709.3a)
A cast during resolution or by permission goes through the cast session: the half is a mode of its spell, asked with the modes, then kicker, X, targets and payment; a cast that fails leaves the card in its zone. "Cast a spell with" limits test the half; "cast a card with" tests the whole card.
Owner: `CastAnnouncer` (`splitHalfMayBeCast`), `SplitCards`.
Why: the limit applies to what is actually cast.

### Fuse only from the owner's hand (CR 702.102a)
The fused mode needs `FUSE` and a cast from the owner's hand; it and any `handOnly` mode are refused elsewhere, and exile or library casts never offer it.
Owner: `SpellCastingService.validateModeCastZone`.
Why: cascade must not cast both halves.

### Either half's name matches (CR 709.4a)
Use `Card.hasName`, `CardNames` for two cards, or `GameQueryService.permanentHasName` on the battlefield (face-down: no name; Room: unlocked doors only); name prompts offer `Card.getNames()`, never "A // B".
A mana cost is read the same way: `GameData.combinedManaCostOf(card)` for a card off the stack, both halves of a split card (CR 709.4b), and `GameData.manaCostOf(permanent)` for a permanent, a Room's unlocked doors only (CR 709.5); `Card.getManaCost()` holds only the first half's.
Owner: `Card.hasName`.
Why: a named-card effect must find a split card by one half.

### A copy stays a split card (CR 707.2)
A copy keeps the halves and the combined mana value.
Owner: `CopySupport.createCopyCard`.
Why: its halves are copiable values.

### A copy of a card to be cast keeps its other spell (CR 712.8b, 716.2b, 721.2b)
A copy of a card that an effect casts (Shiko, Paragon of the Way; Baron Helmut Zemo) is made with `CopySupport.createCardCopyToCast`, which keeps a modal double-faced card's back face, an Adventure and an Omen; the free-cast queue then offers each of them.
Owner: `CopySupport.createCardCopyToCast`, `ExileFreeCastQueueSupport`.
Why: the player casting the copy chooses which spell it is cast as.

### A copy of a double-faced spell or of an inset frame keeps both (CR 707.10g, 716.2b, 721.2b, 723.2b)
A copied double-faced permanent spell has both faces and the original's face up, and its token too. A permanent or token that copies an adventurer, Omen or preparation card copies that spell (`Card.copyInsetFrameFrom`), so it can become prepared.
Owner: `CopySupport`, `PermanentCopierService`, `TokenCopySupport`.
Why: an inset frame and the faces are copiable values.

### Flipped is a status, not another card (CR 110.5c, 707.3, 710.1b)
A flip card declares its half with `Card.setFlippedHalf`; `Permanent.getCard` shows that half while `flipped`, `getUnflippedCard` is what a copy copies. A copy of a flip card has both halves, so a change to a new copy goes to every one of `PermanentCopierService.halves`.
Owner: `Permanent`, `PermanentCopierService`, `AnimationSupport.flip`.
Why: a copy enters unflipped and can flip, and a flipped permanent stays flipped whatever it becomes a copy of.
