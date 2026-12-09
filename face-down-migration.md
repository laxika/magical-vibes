# Face-down migration: text that is rendered per reader

How to rework the engine so that hidden card names are never baked into the text a player reads.
Replaces `missing-features-to-do.md` entry 81.

## The problem

CR 708.5: you may look at a face-down spell or permanent you control, and nobody may look at one another player
controls. CR 708.6: you must be able to tell your face-down spells and permanents apart at all times. CR 724.4: the
controller of a controlled player sees what that player sees. CR 406.3: a card exiled face down can be looked at
only by the players an instruction allows.

So the same sentence must read differently to different players: "Redirect the damage to Exalted Angel" to its
controller, "Redirect the damage to a face-down permanent" to everyone else.

Today the engine turns a name into a `String` as soon as it builds the text:

- **Prompts.** `PendingInteraction` records hold `String` prompts, descriptions and option labels. Handlers fill them
  with `FaceDownVisibility.publicName(...)`, so the controller also sees "a face-down permanent". About 110 call
  sites.
- **Errors.** `IllegalStateException` messages are built with `publicName` and sent by
  `GameMessageHandler.handleError` to the player whose action failed. About 75 call sites, most of them in
  `TargetLegalityService`, the combat validators and the cost validators.
- **The log.** `GameLogEntry` already keeps a card as a `GameLogSegment.CardSegment`, but
  `GameLogService.append` runs `FaceDownVisibility.redact`, which flattens every hidden card into public text
  before the line is stored. Every player gets the masked line, including the controller.
- **Labels with two jobs.** Some option labels are what the player sees and also the key the answer is matched by
  (`ColorChoice.options`, `ReplacementOrderService` labels, `DeathExileReplacement.label`, `ChooseOneOption`
  labels). A few of them are also written to the log. Such a label can't be named per player without breaking the
  answer match or leaking into the log.

`7f0153443c` and its follow-ups fixed a few prompts one at a time with `FaceDownVisibility.nameShownTo(...)`. That
approach does not last. Every new handler starts from `publicName`, there is nothing to catch a mistake, and
roughly 200 single-player sites remain.

## The target design

### 1. `GameText`: text that holds references, not names

Add an immutable `GameText` to `magical-vibes-domain` (`model/text/`): an ordered list of segments.

```java
public record GameText(List<Segment> segments) {
    public sealed interface Segment permits Plain, ObjectRef {}
    public record Plain(String value) implements Segment {}
    /** A card, spell or permanent: its real card, what everyone else is told, and who may look at it. */
    public record ObjectRef(Card card, String publicLabel, Set<UUID> mayLook) implements Segment {}

    public static GameText plain(String text) { ... }
    public static Builder builder() { ... }   // .text("Redirect the damage to ").ref(ref).text(".")
    public String renderFor(UUID viewerId) { ... }  // card name if viewerId ∈ mayLook, else publicLabel
    public String renderPublic() { ... }            // renderFor(null)
}
```

- `ObjectRef.mayLook` is decided **when the text is built**: at that moment the permanent is still on the
  battlefield, and when the text is read it may already have died, changed controller or turned face up. Rendering
  never looks at the game again, so a `GameText` can be rendered anywhere, including in the networking module,
  which has no `GameData`.
- A face-up object gets `mayLook = ALL` (a constant), and `renderFor` always gives its name.
- A face-down spell's or permanent's real name comes from `Permanent.displayName(card)` (a card with no name is
  described rather than named), the same as `nameShownTo` today.

### 2. Only `FaceDownVisibility` makes references

`FaceDownVisibility` is the one place that knows who may look, so it is the only factory for `ObjectRef`:

| Factory | Replaces | `mayLook` |
|---|---|---|
| `ref(gameData, Permanent)` | `publicName(gameData, permanent)`, `nameShownTo(gameData, permanent, viewer)` | each player for whom `maySee` holds (controller, and that player's mind controller) |
| `ref(gameData, StackEntry)` | `nameShownTo(gameData, entry, viewer)`, `sourceName` | each player for whom `maySeeOnStack` holds |
| `ref(gameData, Card)` | `publicName(gameData, card)` | found through the spell or permanent the card is, or `ALL` |
| `exiledRef(gameData, cardId)` | the name half of `exiledCardIdShownTo` | `exileViewers` (CR 406.3) |
| `descriptionRef(gameData, StackEntry)` | `descriptionShownTo` | as `ref(entry)`, with "an ability of a face-down card" as the public label |

Because the existing rule methods (`maySee`, `maySeeOnStack`, `exileViewers`) build the set, the rules stay in one
place. `mayLook` is worked out over `gameData.orderedPlayerIds`, which also covers a mind controller (CR 724.4).

### 3. Rendering happens only where text leaves the engine, for the player who reads it

| Edge | Owner | Rendered for |
|---|---|---|
| Interaction prompt | `InteractionPromptProjectionRegistry.project(gameData, interaction, recipientId)` | the recipient worked out by `GameEventProjectionSubscriber.decisionRecipients` (the deciding player, or their mind controller) |
| Reconnect prompt | `ReconnectionService` → same registry | the reconnecting player |
| Error | `GameMessageHandler.handleError` | the player whose connection sent the failed action |
| Log | `GameLogViewFactory.create(entry, viewerId)` | each player getting a game state or log update (`GameViewProjectionFactory`, `GameEventProjectionSubscriber`) |
| Per-viewer game-state text (`DelayedTriggerPaymentView.affectedName`, …) | `GameViewProjectionFactory` | the viewer of that projection |

What goes over the wire does not change: prompts are still `String`s and log views are still
`GameLogSegmentView`s. **The frontend does not change.**

### 4. Errors carry `GameText`

Add `GameActionException extends IllegalStateException` (engine, `service/`), holding a `GameText`.
`getMessage()` returns `renderPublic()`, so every existing `catch (IllegalStateException e)` (AI legality probes,
`PsychicBattleSupport`, tests using `isInstanceOf(IllegalStateException.class)`) works unchanged and never sees a
hidden name. `GameMessageHandler`'s catch blocks render a `GameActionException` for the sender, and send any other
exception as `getMessage()`.

This also removes the "who is the recipient?" problem in `TargetLegalityService`. The validators keep checking
legality against the source's controller, while the message is rendered for whoever sent the action, including
an opponent who picks the target for someone else's ability (`ActivatedAbilitySoleOpponentTarget`). No viewer
parameter has to be passed through any validator.

### 5. The log stores references and is rendered per viewer

- `GameLogSegment.CardSegment` gains `Set<UUID> mayLook`. `GameLog.textCardText(...)` and the other `GameLog`
  helpers take `gameData` and build segments with `FaceDownVisibility.ref(...)`, so `mayLook` is fixed when the line
  is written. `GameLogService.append` stops calling `redact`.
- `GameLogViewFactory.create(entry, viewerId)` gives a viewer in `mayLook` the card segment with its `CardView`,
  and everyone else the public label as text, capitalized at the start of a sentence (what `redact` does today).
- A line keeps the visibility it had when it was written. Once a face-down permanent leaves the battlefield and is
  revealed (CR 708.9), lines written earlier still don't name it to the other players. That is the safe default;
  showing it afterwards would be a separate, later decision.
- `GameLogEntry.plainText()` (tests, server logging) renders the public form.

### 6. An option's answer is separate from the text it shows

An option label that can name an object becomes:

```java
public record ChoiceOption(String key, GameText label) {}
```

- The answer is matched by `key`, which is stable and the same for everyone: a permanent id, an index or an enum
  name. It is never matched by the rendered label.
- When the log records the choice, it logs `label` (a `GameText`, so it is rendered per viewer again), or a public
  line of its own. It never logs the string the chooser saw.
- `ReplacementOrderService` keeps de-duplicating identical labels ("… (2)"), but on the public rendering, so two
  face-down permanents that look the same to an opponent stay apart for their controller by name and by number for
  everyone else.

This removes the problem with labels that have two jobs, which `DeathExileReplacement`, `FlickerEffectHandler`
modes, `MakeAnExampleEffectHandler` piles and the replacement-order labels have today.

### 7. Guardrails: arch tests that keep it fixed

Add to `magical-vibes-application/src/test/java/.../architecture/`:

- **`PlayerTextArchTest`**:
  - No `PendingInteraction` record component that carries display text (`prompt`, `description`, `cardName`,
    `options`, `label`, `attackerName`, …) has type `String` or `List<String>`. The test keeps an explicit list of
    allowed exceptions for text that can never name an object (for example a fixed "Choose a color.").
  - Nothing outside `FaceDownVisibility` and the renderers calls `Permanent.displayName`.
  - After stage 5, the `String`-returning `FaceDownVisibility.publicName` / `nameShownTo` /
    `descriptionShownTo` / `sourceName` overloads and `Permanent.getPublicName()` no longer exist, so there is
    nothing to call by mistake.
- **`FaceDownTextLeakTest`** (behavior): a fixture game with two face-down permanents of different cards owned by
  player 1. For each migrated prompt family it opens the prompt and asserts that player 1's rendered message names
  each card and player 2's sent messages and log views never do (the `assertHiddenFrom` helper of
  `FaceDownControllerPromptTest`, moved into the test fixtures).

## What stays public

Since stage 6 the board's effect sources are rendered per viewer: `PermanentView` modifier lines and granted
abilities, including those of a floating effect (by its source permanent, `FaceDownVisibility.effectSource`) and of an
emblem (`Emblem.source`). Text that every player reads and that is stored as a `String` keeps the public rendering
(`ref(...).renderPublic()`):

- stack entry descriptions (`StackEntry.description`) and the labels built from them, such as "X's triggered
  ability": the per-viewer stack view already shows a viewer who may look at the entry its card
  (`GameViewProjectionFactory.getStackViewsFor`), but the description itself names a face-down source publicly,
- a floating effect's label (`FloatingContinuousEffect.sourceCardName`), which rules code also compares; the board
  names its face-down source per viewer only while the effect records that source permanent (`sourcePermanentId`),
  so an effect that records none, or whose source has left the battlefield, reads as its label to everybody,
- an emblem's card name, the names of shields, untap restrictions and other effect records that store a `String`,
  chosen-name state and anything stored on the `Card` or the `Permanent`,
- `GraveyardChoice#prompt` where another player chooses, and the log lines of
  `EachPlayerMayPutCardFromHandChoice`, `PutCardFromHandOrGraveyardChoice` and
  `PutUpToCardsFromHandOntoBattlefieldChoice`: they name a resolving ability's source publicly, which hides it from
  its controller only in the rare case that source was turned face down after the ability was put on the stack.

## Migration stages

Each stage builds, passes its own tests and can be committed alone. The full suite is run by the owner, not by an
agent.

### Stage 1: `GameText`, references, rendering and errors
- Add `GameText`, the `FaceDownVisibility.ref(...)` factories and `GameActionException`.
- `GameMessageHandler` renders a `GameActionException` for the sender.
- `InteractionPromptProjectionRegistry.project` takes the recipient id. `GameEventProjectionSubscriber` and
  `ReconnectionService` pass it.
- Unit tests: `GameTextTest` (rendering for a player in `mayLook`, outside it, for `null`, and a face-up
  reference), `FaceDownVisibilityTest` for each factory (control change, phased out, mind control, exiled face
  down, a face-down spell), and a `GameMessageHandler` test that an error is rendered for its sender.
- Move the prompts `7f0153443c` already fixed (damage replacement order, combat damage assignment, Illicit Auction
  bid) onto `GameText` as the proof. `FaceDownControllerPromptTest` must stay green unchanged.

### Stage 2: the log
- Add `mayLook` to `CardSegment`, give `GameLog` helpers `gameData`, remove `redact`, and render per viewer in
  `GameLogViewFactory`.
- Copying for simulations: `GameLogEntry` is immutable and `Card` is frozen, so `GameData.simulationFrameCopy()`
  needs nothing new. Add a `GameDataDeepCopyTest` case to confirm it.
- Tests: the controller's log view names their face-down permanent and the opponent's view doesn't; a line written
  before a face-down permanent leaves keeps it hidden from the opponent afterwards.

### Stage 3: interaction prompts, family by family
Change one group of `PendingInteraction` records per step, with its builders and its projection:

1. may-questions (`PendingMayAbility.description` → `MayAbilityChoice`): about 35 sites in `DrawService`,
   `BattlefieldPlacementService`, `effect/normalfx`, `effect/entryfx`. Watch the handlers that copy the
   description into another prompt or a carrier entry: `RiotHandler`, `EachPlayerMayEffectHandler`,
   `ChannelHarmDamageChoiceHandler`, `CreateAttackingCopiesForOtherOpponentsHandler`,
   `ExchangeTextBoxesAsEntersHandler`.
2. `ColorChoice` prompts and options → `ChoiceOption` (counter kinds, tapped or untapped, entry order, counter
   replacement, death replacement, draw replacement, regeneration shields, room doors, creature position).
3. permanent / any-target / multi-permanent choice prompts (`beginPermanentChoice`, `beginAnyTargetChoice`,
   `beginMultiPermanentChoice` and their `Rule…` forms).
4. the replacement-order families (`effect/replacement/**`, the `GameQueryService` damage, mana and token
   replacement sources, `DamagePreventionService.StaticPrevention`). Their labels are built before the chooser is
   known, which no longer matters, because a `GameText` label is rendered later.
5. everything else that still has `String` text: `XValueChoice.cardName`,
   `RevealAnyNumberOfCardsFromHandChoice.cardName`, `CraftMaterialChoice`, the remaining `InteractionPromptMessage`
   builders.

Each step adds `FaceDownTextLeakTest` cases for the group it changes. Card tests that compare a prompt or an
option with a `String` read it through a harness helper (`harness.promptText(player)`,
`harness.optionLabels(player)`), which renders for that player.

### Stage 4: errors
Replace `new IllegalStateException(... publicName ...)` with `GameActionException` in `TargetLegalityService`,
`TargetValidationService.checkProtection`, `CombatAttackService`, `CombatBlockService`,
`BlockDenialMessageService`, `CombatDamageService`, `AbilityActivationService`, `SpellCastingService`,
`AdditionalSpellCostService` and the `ability/cost` handlers. No method gets a viewer parameter. The helpers that
build a message without `gameData` (`nonColorSourceRestrictionMessage`, `validateCanBecomeTapped`,
`BlockDenialMessageService.describe`) get `gameData` so they can make references.

### Stage 5: delete the `String` APIs and turn the guardrails on
**Done.** The `String` name APIs are deleted; `PlayerTextArchTest` and `FaceDownTextLeakTest` are on; entry 81 is
removed. The `PendingInteraction` text still kept as `String` is listed, with its reason, in `PlayerTextArchTest`.
- Delete the `String` overloads of `publicName`, `nameShownTo`, `descriptionShownTo`, `sourceName` and
  `Permanent.getPublicName()`. Everything that still called them (stack descriptions, floating-effect sources, view
  provenance) moves to `ref(...)` plus `renderPublic()`.
- Turn on `PlayerTextArchTest`.
- Update `agent-docs/architecture/casting-stack.md`: replace the entries "A face-down card's identity never leaves
  for other players" and "A player's prompt names the face-down objects that player may look at" with one short
  entry. Its rule: text is `GameText`, references come only from `FaceDownVisibility`, and rendering happens only at
  the edges. Its owners are `GameText` and `FaceDownVisibility`. Add the matching invariant to
  `agent-docs/ARCHITECTURE.md` and a line to `effect-building-blocks.md` ("name an object in text with
  `FaceDownVisibility.ref`").
- Remove entry 81 from `missing-features-to-do.md`.

### Stage 6: text everyone reads, rendered per viewer
**Done** for the board. `ModifierLine.source`, `GrantedEffectAttribution` and `Emblem.source` are `GameText`; the
layered board's provenance names a floating effect's source through `FaceDownVisibility.effectSource` and a static
source through `ref(permanent)`. `GameViewProjectionFactory` builds the board once for everybody and renders again,
for each viewer, the modifier lines (`ModifierLineView`) and granted abilities (`GrantedAbilityViewFactory.render`) of
a permanent whose text names a face-down source. Who controls a player is part of the layered board's fingerprint,
since the provenance names a face-down source to that player too (CR 724.4). The spellbook draft, spellbook card and
exile-permanents-or-hand-cards prompts name the resolving ability's source with a reference again. `PlayerTextArchTest`
also checks that only `FaceDownVisibility` constructs an `ObjectRef`. What still stays public is listed above.

## Decisions taken

- **`mayLook` is fixed when the text is built**, not looked up again when it is read. A prompt or log line says
  what was true when it was written. Rendering needs no `GameData`.
- **Nothing on the wire changes.** The server renders the text, so the client never receives a hidden name meant
  for someone else and the frontend needs no change.
- **An error is rendered for the player who sent the action**, not for whoever the engine thinks is acting. This
  also covers an opponent choosing a target for someone else.
- **Options are answered by key, never by label.**
- **A log line keeps the visibility it was written with**, even after the card is revealed (CR 708.9).

## Watch out for

- `PendingInteraction` and `GameText` must stay immutable. A `Card` inside a reference is frozen once it joins the
  game, so sharing it with simulation copies is safe.
- AI code reads prompts and labels too (`magical-vibes-ai`). It should match by option key, not by label text, and
  never render for a human player.
- Visibility can't be decided once a card has left the battlefield or stack and become a new object (CR 400.7). Make
  the reference while the object still exists, as text built in a resolution already does.
- Every reference made for a card exiled face down must use `exiledRef`, so the id rules of
  `exiledCardIdShownTo` and the name rules stay together.
