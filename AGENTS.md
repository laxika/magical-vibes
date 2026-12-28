- Do not start committing changes until I tell you to do so.
- In commit messages and descriptions, never write out full card set names — refer to a set only by its short set code (e.g. `INR`).
- You should always work on the main branch!
- Rules accuracy is the number one priority — never ship rules-incorrect engine behavior. If a card's behavior is at all ambiguous, check its official rulings with the Scryfall MCP `get_rulings` tool first, then search the web if they don't settle it.
- **Verifying Comprehensive Rules numbers is mandatory.** Before writing a CR number anywhere — code, comment, Javadoc, test name, commit message, agent-docs — confirm it with the `rules` MCP `get_rule` tool and check that the returned text actually says what you are claiming. Rule numbers drift between releases (rules get merged, split, and renumbered), so a number recalled from memory is often stale or now points at a different rule. If verification fails, find the current number with `search_rules`. Never cite an unverified number.
- Reuse over creation: build effects by combining existing ones (e.g. "2 damage to any target and 3 to you" = `DealDamageEffect.toAnyTarget(2)` + `DealDamageEffect.to(Subjects.you(), 3)`) and parameterize with predicates (`DestroyTargetPermanentEffect` + a `PermanentPredicate`, not `DestroyTargetArtifactEffect`) rather than adding new classes. When you do add a new effect/predicate, update the relevant `agent-docs/` files.
- If unit tests exist for a service you extend, add tests for the new behavior too.
- If you are working with a method that is not covered with unit tests then cover it (or at least your changes). We want to increase test coverage as well.
- **Card data is stored already mapped, so a mapping change needs a version bump.** Bump `StoredSet.CONVERSION_VERSION` whenever you change `FaceOracleMapper`, `TypeLineParser`, `OracleTextNormalizer`, the maps and parsers in `CardDataSupport`, `StoredSetConverter` or either `SetSource`, and whenever you add or rename a constant in `Keyword`, `CardSubtype`, `CardType` or `CardSupertype`. Without the bump every stored set in `card-data-cache` keeps the old mapping; with it the server downloads each set again on its next load.
- Never write banner/section comments — `// --- Aura & enchantment ---`, `// ===== Helpers =====`, `//////// Combat ////////` and any similar divider one-liner. They are not documentation. Javadoc on the type and its members is the only place to explain grouping.
- Do not ever run the full test suite! Ask me and I'll run it for you.
- Run test classes with `scripts/run-card-test.sh <TestClass>...` (`run-card-test.ps1` on Windows, one class at a time), a card test by its simple name and any other by its fully qualified name. Name every class you need in one call: they run in one build, in parallel. It prints only the results; raw Gradle output is noise.
- Keep search and diff output small. List the matching files first (`grep -rl`, `git show --stat`), then read only the relevant lines or the one file's diff. Cap any output whose size you don't know (`| head -40`, `| cut -c1-200`): some service classes have over 10,000 lines, and names like `ownerOf` or `getCard` match hundreds.
- Multiplayer-only bugs and missing features go in `required-by-multiplayer.md`, not `refactors-to-do.md` or `missing-features-to-do.md`. That covers anything that only shows with more than two players or with teams, or that needs the engine, the view or the client to model more than one opponent. Those entries wait until proper multiplayer is implemented; don't fix them before then.

## Implementing cards

Use the **`implement-card`** skill (`/implement-card <SET> <COLLECTOR_NUMBER>`). It owns the full workflow — reprint check, Scryfall lookup, mapping oracle text to effects via `agent-docs/` (grep, never read in full), writing the card class, and writing focused tests. Reprints just get a new `@CardRegistration` annotation and nothing else.

Trigger wordings and card-writing details go in `agent-docs/` (`TRIGGERS_REFERENCE.md` for triggers), not in the skill: all of the skill is loaded for every card.

Pick the verb, then the subject (`Subjects`); compose fused text from steps — see `agent-docs/architecture/effect-building-blocks.md`.

Use the configured Scryfall MCP `get_card` tool for any extra card lookup; never put raw Scryfall card JSON into model context. It caches the whole requested set and returns only implementation-relevant fields for the requested printing.

## Architecture

Gradle multi-module CCG (WebSocket real-time multiplayer, Angular frontend). What card work needs:

- Card classes are `Card` subclasses in the `magical-vibes-card/{letter}` submodule (`cards/{letter}/`; cards constructed by a card of another letter go in `magical-vibes-card/shared`), annotated `@CardRegistration(set, collectorNumber)`. Constructors contain **only engine logic** (effects, abilities, targeting) — all metadata (name, type, mana, color, P/T, subtypes, keywords, text) is auto-loaded from Scryfall; never set it.
- **Finding a card class:** search all of `magical-vibes-card/` by file name (`find magical-vibes-card -name 'CardName.java'`), never only the letter module — `shared` holds ~590 cards that keep their letter package and whose tests are in the letter test module. A card is missing only if that search finds nothing.
- Effects are records implementing `CardEffect` (`magical-vibes-domain`, `model/effect/`), resolved by `EffectResolutionService` (`magical-vibes-engine`), which looks up each effect's handler by its class in `EffectHandlerRegistry`.
- **Before changing anything beyond a card class + its test** (new effect/predicate, service change, static/continuous effect, new `Card` field, networking/frontend), read `agent-docs/ARCHITECTURE.md` — module map plus the invariants engine changes must respect (card freezing, CR 613 layer system, thread safety, Jackson 3 imports, view immutability) — and then only the topic file under `agent-docs/architecture/` that its table names for the area you are changing.

## Testing

Card tests live in the per-letter test module `magical-vibes-card-test/{letter}/src/test/java/.../cards/{letter}/CardNameTest.java` and extend `BaseCardTest` (JUnit 5 + AssertJ; harness in `magical-vibes-engine/src/testFixtures`). Never assert Scryfall-loaded metadata (name, type, mana, color, P/T, subtypes, keywords) — test only engine logic (effects, abilities, targeting, interactions). Do NOT write white-box "wiring" tests (commonly named `hasCorrectProperties`) that inspect a freshly-constructed card's `getSpellEffects()`, `getStaticEffects()`, `getTriggeredAbilities()`, `EffectResolution.needsTarget`, or effect field values by reflection — assert behavior by resolving the card through the engine (`harness`/`gs`/`gd`) instead.

Every unit test method must have a `@DisplayName` describing the behavior it verifies in plain language (e.g. `@DisplayName("Can target only a land you control")`), and every `@Nested` test class must have one too.
