import { Injectable, Signal, signal } from '@angular/core';
import {
  WebsocketService, Game, MessageType, DelayedTriggerPayment, Card, Permanent, StackEntry, ActivatedAbilityView,
  ValidTargetsResponse, ModalOptionView, AlternativeCostView, AdditionalCostAlternativeView, CastPermissionView,
  RepeatableCostOptionView, PlayCardMessage, CostPartView,
  AdditionalCostAlternativeKind
} from './websocket.service';
import { isPermanentArtifact, isPermanentCreature } from '../components/game/battlefield.utils';
import {
  addCostObjects, announceCost, CostAction, CostKey, CostRef, nameCostObjects, partFor, partsOf, paymentOf, permissionParts,
  spreadCostObjects
} from './cost-payments';

/** One graveyard-exile or discard prompt of a graveyard cast: the cost it collects for and how many objects. */
interface GraveyardCastStep {
  key: CostRef;
  count: number;
  prompt: string;
}

/** The alternative of an "[A] or [B]" additional cost a hand cast pays, and what was picked to pay it. */
/**
 * One step of naming what one part of a kicker or of the repeated payments of a repeatable cost pays with: the
 * permanents, hand cards and graveyard cards it takes, named under that part's {@code key}. A forage step takes one
 * Food or {@code graveyardCards} graveyard cards.
 */
export interface OptionalCostObjectsStep {
  prompt: string;
  key: CostKey;
  permanents: number;
  tapsPermanents: boolean;
  handCards: number;
  graveyardCards: number;
  forage: boolean;
}

/** The objects named for one part of a cast's kicker or repeated payments, under that part's key. */
interface NamedPartObjects {
  key: CostKey;
  permanentIds: string[];
  handCardIndices: number[];
  graveyardCardIndices: number[];
}

/** The objects named for a cast's kicker and repeated payments, part by part, in the indices the client shows. */
interface PendingOptionalCostObjects {
  parts: NamedPartObjects[];
  /** The graveyard slot of a card cast from its owner's graveyard, which shifts the graveyard indices sent. */
  castGraveyardIndex: number;
}

/** Permanents named for a kicker's or a buyback's part, under that part's key. */
interface PendingPartPermanents {
  key: CostKey;
  permanentIds: string[];
}

/** The alternativeCostId a cast names to pay its mana cost, declining a free cast (HandAlternativeCost.MANA_COST_ID). */
const MANA_COST_ALTERNATIVE_ID = 'mana-cost';

interface PendingCostAlternative {
  cardId: string | null;
  kind: AdditionalCostAlternativeKind;
  /** The key of the side of the cost the alternative is, which announces it: with its objects, or naming nothing for
   *  mana and life. */
  key: CostKey | null;
  manaCost: string | null;
  permanentIds: string[];
  handCardIndex: number | null;
  graveyardCardIndices: number[];
}

@Injectable({ providedIn: 'root' })
export class TargetingChoiceService {

  constructor(private websocketService: WebsocketService) {}

  private gameSignal!: Signal<Game | null>;
  private myBattlefieldFn!: () => Permanent[];
  private opponentBattlefieldFn!: () => Permanent[];
  private totalManaFn!: () => number;
  private isStrictlyPlayableFn: (index: number) => boolean = () => false;
  private potentialTotalManaFn: () => number = () => 0;
  private potentialPayableAbilityIndicesFn: () => Record<string, number[]> = () => ({});

  init(
    gameSignal: Signal<Game | null>,
    myBattlefieldFn: () => Permanent[],
    opponentBattlefieldFn: () => Permanent[],
    totalManaFn: () => number,
    isStrictlyPlayableFn: (index: number) => boolean = () => false,
    potentialTotalManaFn: () => number = () => 0,
    potentialPayableAbilityIndicesFn: () => Record<string, number[]> = () => ({})
  ): void {
    this.gameSignal = gameSignal;
    this.myBattlefieldFn = myBattlefieldFn;
    this.opponentBattlefieldFn = opponentBattlefieldFn;
    this.totalManaFn = totalManaFn;
    this.isStrictlyPlayableFn = isStrictlyPlayableFn;
    this.potentialTotalManaFn = potentialTotalManaFn;
    this.potentialPayableAbilityIndicesFn = potentialPayableAbilityIndicesFn;
  }

  reset(): void {
    this.pendingCommandCardId = null;
    this.pendingHandAdventure = false;
    this.pendingHandOwnerId = null;
    this.pendingAlternativeCostId = null;
    this.alternativeCostOptions = [];
    this.pendingCastFace = null;
    this.pendingCastPermissionId = null;
    this.cancelCastPermissionChoice();
    // Ability picker
    this.choosingAbility = false;
    this.abilityChoicePermanentIndex = -1;
    this.abilityChoiceSourceId = null;
    this.abilityChoices = [];
    this.abilitySourceId = null;
    // X cost
    this.choosingXValue = false;
    this.xValueCardIndex = -1;
    this.xValueCardName = '';
    this.xValueInput = 0;
    this.xValueMaximum = 0;
    this.graveyardXCardIndex = -1;
    // Targeting
    this.selectingTarget = false;
    this.targetingCardIndex = -1;
    this.targetingCardName = '';
    this.targetingForAbility = false;
    this.targetingAbilityIndex = -1;
    this.pendingAbilityXValue = null;
    this.validTargetIds.set(new Set());
    this.validTargetPlayerIds.set(new Set());
    this.targetingPrompt = '';
    this.pendingTargetRequest = false;
    // Spell targeting
    this.targetingSpell = false;
    this.targetingSpellCardIndex = -1;
    this.targetingSpellCardName = '';
    // Multi-target
    this.multiTargeting = false;
    this.multiTargetCardIndex = -1;
    this.multiTargetCardName = '';
    this.multiTargetMinCount = 0;
    this.multiTargetMaxCount = 0;
    this.multiTargetSelectedIds.set([]);
    // Phyrexian mana
    this.choosingPhyrexianPayment = false;
    this.phyrexianCardIndex = -1;
    this.phyrexianCardName = '';
    this.phyrexianSymbolCount = 0;
    this.phyrexianLifePayCount = 0;
    this.pendingPhyrexianLifeCount = null;
    // Convoke
    this.convoking = false;
    this.convokeCardIndex = -1;
    this.convokeCardName = '';
    this.convokeSelectedCreatureIds.set([]);
    this.pendingMultiTargetIds = [];
    this.pendingConvokeCard = null;
    this.harmonizing = false;
    this.harmonizeCardIndex = -1;
    this.harmonizeCardName = '';
    this.harmonizeSelectedPermanentId.set(null);
    this.pendingHarmonizeCard = null;
    this.pendingHarmonizePermanentId = null;
    // Kicker
    this.choosingKicker = false;
    this.kickerCardIndex = -1;
    this.kickerCardName = '';
    this.kickerCost = '';
    this.pendingKicked = false;
    this.choosingKickerPermanent = false;
    this.kickerPermanentCardIndex = -1;
    this.kickerPermanentDescription = '';
    this.kickerPermanentSelectedId.set(null);
    this.pendingKickerPermanent = null;
    this.kickerContinuation = null;
    this.resetFreeCastChoice();
    this.clearRepeatedCostPrompt();
    this.clearOptionalCostObjectsPrompt();
    this.pendingOptionalCostObjects = null;
    this.pendingRepeatedAdditionalCosts = [];
    this.repeatedCostsAnnouncedFor = null;
    this.optionalCostObjectsAskedFor = null;
    // Buyback
    this.choosingBuyback = false;
    this.buybackCardIndex = -1;
    this.buybackCardName = '';
    this.buybackCost = '';
    this.buybackRequiresSacrifice = false;
    this.buybackSacrificeCount = 0;
    this.buybackDiscardCount = 0;
    this.choosingBuybackSacrifice = false;
    this.buybackSacrificeCardIndex = -1;
    this.buybackSacrificeDescription = '';
    this.buybackSacrificeSelectedIds.set([]);
    this.pendingBuybackSacrifice = null;
    this.choosingBuybackDiscard = false;
    this.buybackDiscardCardIndex = -1;
    this.buybackDiscardSelectedIndices.set([]);
    this.pendingBuybackDiscard = null;
    this.pendingBuyback = false;
    // Modal mode picker
    this.pendingModalXValue = null;
    this.pendingModalCast = null;
    this.choosingMode = false;
    this.modeCardIndex = -1;
    this.modeCardName = '';
    this.modeOptions = [];
    this.modeChoicesRequired = 1;
    this.modeChoicesMax = 1;
    this.modeOptional = false;
    this.modeModesMayRepeat = false;
    this.modeChoicesEqualX = false;
    this.modeSelectedIndices = [];
    this.modeFromOwnHand = true;
    this.pendingModalTargeting = false;
    this.spellTargetCount = 1;
    this.spellTargetSelectedIds = [];
    // Flashback
    this.pendingFlashback = false;
    this.selectingGraveyardCastDiscard = false;
    this.graveyardCastDiscardCardIndex = -1;
    this.graveyardCastDiscardCardName = '';
    this.graveyardCastDiscardCount = 0;
    this.selectingGraveyardCastExile = false;
    this.graveyardCastExileCardIndex = -1;
    this.graveyardCastExileCardName = '';
    this.graveyardCastExileCount = 0;
    this.graveyardCastExileSelectedIndices.set([]);
    this.clearGraveyardCastSteps();
    // Exile / library-top casting
    this.pendingFromExileCardId = null;
    this.pendingFromExileFlashforward = false;
    this.pendingFromExileAdventure = false;
    this.pendingFromLibraryTop = false;
    this.pendingLibraryTopAdventure = false;
    this.pendingLibraryTopOwnerId = null;
    this.pendingZoneCastCardId = null;
    this.pendingZoneCard = null;
    this.pendingZonePermissionParts = [];
    this.pendingZoneOwnCostParts = [];
    this.pendingExileCounterCostPermanentIds = [];
    this.selectingExileCounterCost = false;
    this.exileCounterCostCardName = '';
    this.exileCounterCostRequired = 0;
    this.exileCounterCostSelectedIds.set([]);
    // Alternate casting cost
    this.choosingAlternateCost = false;
    this.selectingAlternateCostCreatures = false;
    this.selectingAlternateCostHandCard = false;
    this.alternateCostCardIndex = -1;
    this.alternateCostCardName = '';
    this.alternateCostSacrificeCount = 0;
    this.alternateCostLifePayment = 0;
    this.alternateCostTapCount = 0;
    this.alternateCostReturnCount = 0;
    this.alternateCostManaCost = '';
    this.alternateCostIsPlot = false;
    this.alternateCostExileHandCount = 0;
    this.alternateCostExileHandLabel = '';
    this.alternateCostRevealsHandCard = false;
    this.alternateCostDiscardsHandCard = false;
    this.alternateCostCollectEvidence = false;
    this.alternateCostCollectEvidenceAmount = 0;
    this.selectingAlternateCostGraveyardCards = false;
    this.alternateCostSelectedGraveyardIndices.set([]);
    this.pendingAlternateExileGraveyardIndices = [];
    this.alternateCostSelectedIds.set([]);
    this.choosingAdditionalCost = false;
    this.additionalCostCardIndex = -1;
    this.additionalCostCardName = '';
    this.additionalCostLifePayment = 0;
    this.additionalCostManaCost = '';
    this.additionalCostLifeKey = null;
    this.additionalCostPaysManaCost = true;
    this.choosingAdditionalSacrifice = false;
    this.additionalSacrificeCardIndex = -1;
    this.additionalSacrificeCardName = '';
    this.additionalSacrificeSelectedId.set(null);
    this.pendingLifeOrManaLifeKey = null;
    this.resetCostAlternativeChoice();
    this.pendingCostAlternative = null;
    this.choosingBehold = false;
    this.selectingBeholdPermanent = false;
    this.selectingBeholdHandCard = false;
    this.beholdCardIndex = -1;
    this.beholdCardName = '';
    this.beholdSubtype = '';
    this.beholdRequiredCount = 1;
    this.beholdSelectedCount = 0;
    this.beholdCardIsInGraveyard = false;
    this.pendingBeholdPermanentId = null;
    this.pendingBeholdHandCardIndex = null;
    this.pendingBeholdPermanentIds = [];
    this.pendingBeholdHandCardIndices = [];
    this.pendingBeholdChosenType = null;
    this.skipBeholdForCardIndex = null;
    this.beholdChosenCreatureType = false;
    this.beholdChosenType = '';
    this.pendingBeholdCard = null;
    this.pendingBeholdIsFlashback = false;
    this.choosingCreatureTypeOnly = false;
    // Graveyard targeting
    this.targetingGraveyard = false;
    this.graveyardTargetCards = [];
    this.graveyardTargetCardIds = [];
    this.graveyardTargetPrompt = '';
    // Exile targeting
    this.targetingExile = false;
    this.exileTargetCards = [];
    this.exileTargetCardIds = [];
    this.exileTargetPrompt = '';
    this.planarRollPending = false;
    // MTGO-style cast payment
    this.clearCastPayment();
    this.clearAbilityPayment();
  }

  private get hasPriority(): boolean {
    const g = this.gameSignal();
    return g !== null && g.priorityPlayerId === this.websocketService.currentUser?.userId;
  }

  /**
   * True when priority has genuinely moved to someone else, as opposed to nobody holding it.
   *
   * The server reports `priorityPlayerId: null` for the whole time any interaction is awaiting
   * input — including a prompt raised by the player's own payment, such as the colour choice from
   * "{T}: Add one mana of any colour". Treating that as lost priority discarded the held-back cast
   * the moment a Birds of Paradise was tapped to pay for it, stranding the mana in the pool. Only
   * an explicitly different priority holder means the game moved on under us; a null holder means
   * "wait", so payment mode survives it and the pump simply doesn't fire (the cast still needs
   * strict playability, which the server withholds while the player is not acting).
   */
  private get priorityMovedOn(): boolean {
    const g = this.gameSignal();
    return g !== null && g.priorityPlayerId != null && !this.hasPriority;
  }

  /**
   * True while the player is partway through picking the target(s) for a spell or
   * ability they've started casting/activating. In the MTGO-style flow the mana is
   * tapped only *after* the target is locked in (payingForCast), so during target
   * selection the actionable, highlighted elements are the valid targets — not the
   * player's lands. Tapping mana here would produce nothing usable for the pending
   * cast and just muddies the board, so land tapping is suppressed until a target
   * is chosen (e.g. Burning Fields shows no green lands until a target is picked).
   */
  get selectingCastTarget(): boolean {
    return this.selectingTarget || this.targetingSpell || this.multiTargeting
      || this.targetingGraveyard || this.targetingExile || this.harmonizing
      || this.selectingGraveyardCastExile;
  }

  // --- Ability picker state ---
  choosingAbility = false;
  abilityChoicePermanentIndex = -1;
  /** ID of the other player's permanent the picker is open on, or null when it is open on one of
      the player's own (then abilityChoicePermanentIndex indexes their battlefield). */
  abilityChoiceSourceId: string | null = null;
  abilityChoices: { ability: ActivatedAbilityView; index: number; usable: boolean }[] = [];

  /** ID of the other player's permanent whose "any player may activate" ability the activation in
      progress (mode, X, or target choice) belongs to, or null when its source is one of the player's
      own permanents. Set as such an activation starts; every message it sends names its source by
      this ID, since its permanentIndex indexes the opponent's battlefield, not the player's. */
  private abilitySourceId: string | null = null;

  // --- X cost prompt state ---
  choosingXValue = false;
  xValueCardIndex = -1;
  xValueCardName = '';
  xValueInput = 0;
  xValueMaximum = 0;
  // Graveyard activated ability with an X cost (e.g. Evershrike); -1 when the X prompt
  // is for a hand/battlefield source instead of a graveyard ability.
  graveyardXCardIndex = -1;

  // --- Modal mode picker state ---
  choosingMode = false;
  modeCardIndex = -1;
  modeCardName = '';
  modeOptions: ModalOptionView[] = [];
  modeChoicesRequired = 1;
  modeChoicesMax = 1;
  modeOptional = false;
  modeModesMayRepeat = false;
  /** "Choose X" modal: the number of modes selected is the X the cast announces (CR 601.2b). */
  modeChoicesEqualX = false;
  modeSelectedIndices: number[] = [];
  /** The X a modal spell's cast announces beside its mode selection, sent as `modalXValue`; null when it announces none. */
  private pendingModalXValue: number | null = null;
  /** A modal spell cast whose modes are chosen, held while its X is asked for; null when none is. */
  private pendingModalCast: PendingModalCast | null = null;
  /** Whether the card is cast from its owner's hand, the only place hand-only modes such as fuse are offered. */
  modeFromOwnHand = true;
  /** Whether the mode picker asks for the face of a modal double-faced card cast from a hand or the command zone,
      which comes before the costs that face alone is judged by (CR 712.8c). */
  private choosingCastFace = false;
  /** The face chosen for that cast, 0 its front face and 1 its back face, sent as the cast's xValue in place of a
      later mode choice; null when none is. */
  private pendingCastFace: number | null = null;
  modeForAbility = false;
  modeAbilityPermanentIndex = -1;
  modeAbilityIndex = -1;
  private pendingModalTargeting = false;
  // Multi-spell-target modal modes (e.g. "copy target instant and target creature spell")
  spellTargetCount = 1;
  spellTargetSelectedIds: string[] = [];

  // --- Targeting state (for instants and activated abilities) ---
  selectingTarget = false;
  targetingCardIndex = -1;
  targetingCardName = '';
  targetingForAbility = false;
  targetingForGraveyardAbility = false;
  targetingAbilityIndex = -1;
  pendingAbilityXValue: number | null = null;
  validTargetIds = signal(new Set<string>());
  validHandTargetIds = signal(new Set<string>());
  validTargetPlayerIds = signal(new Set<string>());
  targetingPrompt = '';
  pendingTargetRequest = false;

  // --- Spell targeting state (for counterspells) ---
  targetingSpell = false;
  targetingSpellCardIndex = -1;
  targetingSpellCardName = '';

  // --- Multi-target state (for spells like "one or two target creatures") ---
  multiTargeting = false;
  multiTargetCardIndex = -1;
  multiTargetCardName = '';
  multiTargetMinCount = 0;
  multiTargetMaxCount = 0;
  multiTargetSelectedIds = signal<string[]>([]);

  // --- Phyrexian mana payment state ---
  choosingPhyrexianPayment = false;
  phyrexianCardIndex = -1;
  phyrexianCardName = '';
  phyrexianSymbolCount = 0;
  phyrexianLifePayCount = 0;
  private pendingPhyrexianLifeCount: number | null = null;

  // --- Convoke state ---
  convoking = false;
  convokeCardIndex = -1;
  convokeCardName = '';
  convokeSelectedCreatureIds = signal<string[]>([]);
  private pendingMultiTargetIds: string[] = [];
  private pendingConvokeCard: Card | null = null;

  harmonizing = false;
  harmonizeCardIndex = -1;
  harmonizeCardName = '';
  harmonizeSelectedPermanentId = signal<string | null>(null);
  private pendingHarmonizeCard: Card | null = null;
  private pendingHarmonizePermanentId: string | null = null;

  // --- Kicker state ---
  choosingKicker = false;
  kickerCardIndex = -1;
  kickerCardName = '';
  kickerCost = '';
  private pendingKicked = false;
  choosingKickerPermanent = false;
  kickerPermanentCardIndex = -1;
  kickerPermanentDescription = '';
  kickerPermanentSelectedId = signal<string | null>(null);
  /** The permanent a hand cast's kicker taps or returns, under that kicker part's key. */
  private pendingKickerPermanent: PendingPartPermanents | null = null;
  /** Goes on with a cast from a graveyard, exile or a library top once its kicker is paid or declined. */
  private kickerContinuation: (() => void) | null = null;
  /** The step of naming what a kicker or repeated payments pay with, while one is asked. */
  pickingOptionalCostObjects: OptionalCostObjectsStep | null = null;
  optionalCostSelectedPermanentIds = signal<string[]>([]);
  optionalCostSelectedHandIndices = signal<number[]>([]);
  optionalCostSelectedGraveyardIndices = signal<number[]>([]);
  private optionalCostSteps: OptionalCostObjectsStep[] = [];
  private optionalCostContinuation: (() => void) | null = null;
  /** The hand slot of the card being cast from hand, which can't pay its own costs. */
  private optionalCostCastHandIndex = -1;
  private pendingOptionalCostObjects: PendingOptionalCostObjects | null = null;

  /** Repeatable additional costs (multikicker, offspring, squad): how many times each is paid. */
  choosingRepeatedCosts = false;
  repeatedCostCardName = '';
  repeatedCostOptions: RepeatableCostOptionView[] = [];
  repeatedCostCounts: number[] = [];
  private pendingRepeatedAdditionalCosts: string[] = [];
  private repeatedCostsAnnouncedFor: string | null = null;
  /** The card a cast from hand has asked its kicker's and repeated payments' objects for, once per cast. */
  private optionalCostObjectsAskedFor: string | null = null;
  private repeatedCostContinuation: (() => void) | null = null;

  choosingBuyback = false;
  buybackCardIndex = -1;
  buybackCardName = '';
  buybackCost = '';
  buybackRequiresSacrifice = false;
  buybackSacrificeCount = 0;
  buybackDiscardCount = 0;
  choosingBuybackSacrifice = false;
  buybackSacrificeCardIndex = -1;
  buybackSacrificeDescription = '';
  buybackSacrificeSelectedIds = signal<string[]>([]);
  /** The permanents a buyback sacrifices, under its BUYBACK part's key. */
  private pendingBuybackSacrifice: PendingPartPermanents | null = null;
  choosingBuybackDiscard = false;
  buybackDiscardCardIndex = -1;
  buybackDiscardSelectedIndices = signal<number[]>([]);
  /** The hand cards a buyback discards, under its BUYBACK part's key. */
  private pendingBuybackDiscard: { key: CostKey; handCardIndices: number[] } | null = null;
  private pendingBuyback = false;

  // --- Flashback state ---
  private pendingFlashback = false;
  selectingGraveyardCastDiscard = false;
  graveyardCastDiscardCardIndex = -1;
  graveyardCastDiscardCardName = '';
  graveyardCastDiscardCount = 0;
  /** What the open discard prompt asks for, as the player reads it. */
  graveyardCastDiscardPrompt = '';
  /** The hand cards picked so far in the open discard prompt. */
  private graveyardCastDiscardSelected: number[] = [];
  selectingGraveyardCastExile = false;
  graveyardCastExileCardIndex = -1;
  graveyardCastExileCardName = '';
  graveyardCastExileCount = 0;
  /** What the open graveyard-exile prompt asks for, as the player reads it. */
  graveyardCastExilePrompt = '';
  graveyardCastExileSelectedIndices = signal<number[]>([]);
  /** The graveyard-exile prompts of the graveyard cast still to open, one per cost; the open one is not in it. */
  private graveyardCastExileSteps: GraveyardCastStep[] = [];
  /** The discard prompts of the graveyard cast still to open, one per cost; the open one is not in it. */
  private graveyardCastDiscardSteps: GraveyardCastStep[] = [];
  /** The cost the open graveyard-exile prompt collects for. */
  private graveyardCastExileKey: CostRef | null = null;
  /** The cost the open discard prompt collects for; null while none is open. */
  private graveyardCastDiscardKey: CostRef | null = null;
  /** The graveyard cards earlier exile prompts of the cast took, as the graveyard shows them with the spell in it. */
  private graveyardCastExileTaken: number[] = [];
  /** The graveyard cards each finished exile prompt names for its cost, counted without the spell (CR 601.2a). */
  private pendingGraveyardCastExiles: { key: CostRef; indices: number[] }[] = [];
  /** The hand cards each finished discard prompt names for its cost. */
  private pendingGraveyardCastDiscards: { key: CostRef; indices: number[] }[] = [];
  selectingGraveyardCastExilePermanent = false;
  graveyardCastExilePermanentCardIndex = -1;
  graveyardCastExilePermanentCardName = '';
  private pendingGraveyardCastExilePermanentId: string | null = null;

  get graveyardCastExileChoices(): { card: Card; index: number }[] {
    const game = this.gameSignal?.();
    const playerIndex = game?.playerIds.indexOf(this.websocketService.currentUser?.userId ?? '') ?? -1;
    const graveyard = playerIndex >= 0 ? game?.graveyards[playerIndex] ?? [] : [];
    return graveyard
      .map((card, index) => ({ card, index }))
      .filter(entry => entry.index !== this.graveyardCastExileCardIndex
        && !this.graveyardCastExileTaken.includes(entry.index));
  }

  // --- Exile / library-top casting state ---
  private pendingFromExileCardId: string | null = null;
  private pendingFromExileFlashforward = false;
  /** The pending exile cast casts the card as its Adventure (a playable exile entry with castAsAdventure). */
  private pendingFromExileAdventure = false;
  /** The pending hand cast casts the adventurer card as its Adventure, whose view the card's `adventure` carries, or
      as the second Adventure a static effect grants it (`grantedAdventure`, Starting Town NPC): the rest of the cast
      reads that one, and its targets request and cast are sent with `adventure`, a granted one's cast with
      `grantedAdventure` too (CR 716.3). */
  private pendingHandAdventure: false | 'own' | 'granted' = false;
  private pendingFromLibraryTop = false;
  private pendingLibraryTopAdventure = false;
  private pendingLibraryTopOwnerId: string | null = null;
  private pendingZoneCard: Card | null = null;
  selectingExileCounterCost = false;
  exileCounterCostCardName = '';
  exileCounterCostRequired = 0;
  exileCounterCostSelectedIds = signal<string[]>([]);
  private pendingExileCounterCostPermanentIds: string[] = [];
  /** The PERMISSION parts the server lists for the permission the pending cast from exile or a library's top uses. */
  private pendingZonePermissionParts: CostPartView[] = [];
  /** The ADDITIONAL parts the server lists for the own additional costs of the card of that pending cast. */
  private pendingZoneOwnCostParts: CostPartView[] = [];

  // --- Alternate casting cost state ---
  choosingAlternateCost = false;
  /** The Adventure the card the alternative-cost prompt is for may be cast as instead, or null. */
  alternateCostAdventure: Card | null = null;
  /** The second Adventure a static effect grants that card (Starting Town NPC), which it may be cast as instead, or
      null. */
  alternateCostGrantedAdventure: Card | null = null;
  /** The card's alternative costs to choose among, when it has more than one. */
  alternativeCostOptions: AlternativeCostView[] = [];
  /** The ways the graveyard card being cast can be cast, offered for the player to name one. */
  castPermissionOptions: CastPermissionView[] = [];
  castPermissionCardName = '';
  /** Continues the graveyard cast once a permission is chosen among {@link castPermissionOptions}. */
  private castPermissionContinuation: (() => void) | null = null;
  /** The id of the graveyard cast permission chosen, sent with the graveyard cast. */
  private pendingCastPermissionId: string | null = null;
  /** The id of the alternative cost chosen among {@link alternativeCostOptions}, sent with the cast. */
  private pendingAlternativeCostId: string | null = null;
  selectingAlternateCostCreatures = false;
  alternateCostCardIndex = -1;
  alternateCostCardName = '';
  alternateCostSacrificeCount = 0;
  alternateCostLifePayment = 0;
  alternateCostTapCount = 0;
  alternateCostReturnCount = 0;
  alternateCostManaCost = '';
  alternateCostIsPlot = false;
  alternateCostExileHandCount = 0;
  alternateCostExileHandLabel = '';
  alternateCostRevealsHandCard = false;
  alternateCostDiscardsHandCard = false;
  alternateCostRequiresTarget = false;
  alternateCostCollectEvidence = false;
  alternateCostCollectEvidenceAmount = 0;
  selectingAlternateCostGraveyardCards = false;
  alternateCostSelectedGraveyardIndices = signal<number[]>([]);
  alternateCostSelectedIds = signal<string[]>([]);
  alternateCostSelectedHandIndices = signal<number[]>([]);
  selectingAlternateCostHandCard = false;
  /** Hand index to exile when confirming an exile-from-hand alternate cast (pre-removal index). */
  private pendingAlternateExileHandIndex: number | null = null;
  private pendingAlternateHandCardIndices: number[] = [];
  private pendingAlternateHandCardDiscards = false;
  private pendingAlternateExileHandIndices: number[] = [];
  private pendingAlternateExileGraveyardIndices: number[] = [];
  /** A hand or command-zone cast pays the alternative cost it was offered, which no other field of its request
      names: the request is sent with `alternateCost`. */
  private pendingAlternateCost = false;
  /** The permanents a hand or command-zone cast sacrifices, taps or returns for its alternative cost, sent under
      the ALTERNATIVE keys of the parts that take them. */
  private pendingAlternateCostPermanentIds: string[] = [];
  /** A hand or command-zone cast pays an alternative cost without {X}, so X can only be 0 and isn't asked
      (CR 107.3b). */
  private pendingAlternativeCostWithoutX = false;

  choosingAdditionalCost = false;
  additionalCostCardIndex = -1;
  additionalCostCardName = '';
  additionalCostLifePayment = 0;
  additionalCostManaCost = '';
  /** The cast waiting on its life-or-mana answer pays its mana cost, so its Phyrexian mana is asked next. */
  private additionalCostPaysManaCost = true;
  /** The key of the life side of the card's own life-or-mana cost, offered with the prompt. */
  private additionalCostLifeKey: CostKey | null = null;
  /** The life side the cast announces for its own life-or-mana cost, or null when it pays the mana. */
  private pendingLifeOrManaLifeKey: CostKey | null = null;

  choosingAdditionalSacrifice = false;
  additionalSacrificeCardIndex = -1;
  additionalSacrificeCardName = '';
  additionalSacrificeSelectedId = signal<string | null>(null);
  private pendingAdditionalSacrificePermanentId: string | null = null;

  /** Choosing which alternative of an "[A] or [B]" additional cost the cast pays (CR 601.2b). */
  choosingCostAlternative = false;
  costAlternativeCardIndex = -1;
  costAlternativeCardName = '';
  costAlternativeOptions: AdditionalCostAlternativeView[] = [];
  /** The chosen alternative whose permanents or cards are being picked; null when none is. */
  pickingCostAlternative: AdditionalCostAlternativeView | null = null;
  costAlternativeSelectedPermanentIds = signal<string[]>([]);
  costAlternativeSelectedGraveyardIndices = signal<number[]>([]);
  private pendingCostAlternative: PendingCostAlternative | null = null;
  /** The card whose "[A] or [B]" alternative is being chosen. */
  private costAlternativeCardId: string | null = null;
  /** What goes on with the cast once its "[A] or [B]" alternative is chosen; null goes on with continuePlayCard. */
  private costAlternativeContinuation: (() => void) | null = null;

  /** Asking whether the cast uses the free cast it is offered or pays its mana cost (CR 118.9, 601.2b). */
  choosingFreeCast = false;
  freeCastCardName = '';
  private freeCastCardId: string | null = null;
  private freeCastContinuation: (() => void) | null = null;
  /** The card whose free-cast question the cast being built has answered. */
  private freeCastAnsweredFor: string | null = null;
  /** Whether the cast being built uses its free cast, which announces no X (X is 0). */
  private pendingFreeCast = false;

  choosingBehold = false;
  selectingBeholdPermanent = false;
  selectingBeholdHandCard = false;
  beholdCardIndex = -1;
  beholdCardName = '';
  beholdSubtype = '';
  beholdChosenCreatureType = false;
  beholdChosenType = '';
  beholdRequiredCount = 1;
  beholdSelectedCount = 0;
  beholdCardIsInGraveyard = false;
  private pendingBeholdPermanentId: string | null = null;
  private pendingBeholdHandCardIndex: number | null = null;
  private pendingBeholdPermanentIds: string[] = [];
  private pendingBeholdHandCardIndices: number[] = [];
  private pendingBeholdChosenType: string | null = null;
  private skipBeholdForCardIndex: number | null = null;
  private pendingBeholdCard: Card | null = null;
  private pendingBeholdIsFlashback = false;
  choosingCreatureTypeOnly = false;

  // --- Graveyard targeting state ---
  targetingGraveyard = false;
  graveyardTargetCards: Card[] = [];
  graveyardTargetCardIds: string[] = [];
  graveyardTargetPrompt = '';

  // --- Exile targeting state ---
  targetingExile = false;
  exileTargetCards: Card[] = [];
  exileTargetCardIds: string[] = [];
  exileTargetPrompt = '';

  // --- MTGO-style cast payment state ---
  // A fully specified PLAY_CARD message waiting for the mana cost to be covered: the
  // player clicked a card only "potentially" playable (affordable if they tap their mana
  // sources), finished all pre-cast choices (modes/kicker/X/targets), and is now tapping
  // lands. The message is sent automatically once the pool covers the cost; the side
  // panel shows a Cancel button (instead of Pass Priority) that reverts the taps.
  payingForCast = false;
  pendingCastCardIndex = -1;
  pendingCastCardName = '';
  private pendingCastCardId: string | null = null;
  /** Cost to re-check client-side before firing (X/kicker portion); null = trust strict playability. */
  private pendingCastManaCost: string | null = null;
  private pendingCastXValue = 0;
  private pendingCastMessage: PlayCardMessage | null = null;
  /** The chosen mana alternative of an "[A] or [B]" additional cost the held-back cast also pays. */
  private pendingCastAdditionalManaCost: string | null = null;

  // --- MTGO-style ability activation payment state ---
  // The ACTIVATE_ABILITY counterpart of the cast payment above: the activation is fully
  // specified (X announced, targets locked in) but the mana cost isn't covered by the
  // pool yet, so the message is held back while the player taps mana sources. It fires
  // automatically once the pool covers the cost; Cancel reverts the taps.
  payingForAbility = false;
  planarRollPending = false;
  private pendingPlanarRollSequence = -1;
  private pendingPlanarTurn = -1;
  private planarActivation: { sourceId: string; abilityIndex: number; manaCost: string | null } | null = null;
  pendingActivationSourceName = '';
  pendingActivationPermanentId: string | null = null;
  private pendingActivationManaCost: string | null = null;
  private pendingActivationXValue = 0;
  private pendingActivationRequiresTap = false;
  private pendingActivationMessage: any = null;

  // ========== Message handlers ==========

  handleValidTargetsResponse(msg: ValidTargetsResponse): void {
    this.pendingTargetRequest = false;

    if (this.targetingSpell) {
      this.validTargetIds.set(new Set(msg.validPermanentIds));
      this.targetingPrompt = msg.prompt;
      if (msg.validPermanentIds.length === 0) this.cancelSpellTargeting();
      return;
    }

    const hasGraveyardTargets = msg.validGraveyardCardIds && msg.validGraveyardCardIds.length > 0;
    const hasExileTargets = msg.validExiledCardIds && msg.validExiledCardIds.length > 0;
    const hasHandTargets = msg.validHandCardIds && msg.validHandCardIds.length > 0;

    // No valid targets — auto-cancel to prevent stuck UI
    if (msg.validPermanentIds.length === 0 && msg.validPlayerIds.length === 0
        && !hasGraveyardTargets && !hasExileTargets && !hasHandTargets && msg.minTargets > 0) {
      this.resetTargetingState();
      this.cancelMultiTargeting();
      return;
    }

    this.validTargetIds.set(new Set(msg.validPermanentIds));
    this.validHandTargetIds.set(new Set(msg.validHandCardIds ?? []));
    this.validTargetPlayerIds.set(new Set(msg.validPlayerIds));
    this.targetingPrompt = msg.prompt;
    this.targetingGraveyard = false;
    this.graveyardTargetCards = [];
    this.graveyardTargetCardIds = [];
    this.graveyardTargetPrompt = '';

    if (msg.maxTargets > 1) {
      if (!this.multiTargeting) {
        this.multiTargeting = true;
        this.multiTargetCardIndex = this.targetingCardIndex;
        this.multiTargetCardName = this.targetingCardName;
        this.multiTargetSelectedIds.set([]);
      }
      this.multiTargetMinCount = msg.minTargets;
      this.multiTargetMaxCount = msg.maxTargets;
    }

    // Graveyard targeting: show graveyard cards as targets in an overlay. A multi-target response
    // may also contain permanent targets; the selected cards stay in the same ordered target list.
    // Exile targeting: source-tracked exiled cards are displayed under their permanent.
    if (hasExileTargets) {
      const g = this.gameSignal();
      if (g) {
        const validIds = new Set(msg.validExiledCardIds);
        const cards: Card[] = [];
        const cardIds: string[] = [];
        for (const battlefield of g.battlefields) {
          for (const permanent of battlefield) {
            for (const card of permanent.exiledWithCards ?? []) {
              if (card.id && validIds.has(card.id)) {
                cards.push(card);
                cardIds.push(card.id);
              }
            }
          }
        }
        this.targetingExile = true;
        this.exileTargetCards = cards;
        this.exileTargetCardIds = cardIds;
        this.exileTargetPrompt = msg.prompt;
      }
      return;
    }

    // Graveyard targeting: show graveyard cards as targets in an overlay
    if (hasGraveyardTargets) {
      this.selectingTarget = false;
      const g = this.gameSignal();
      if (g) {
        const validIds = new Set(msg.validGraveyardCardIds);
        const cards: Card[] = [];
        const cardIds: string[] = [];
        for (const graveyard of g.graveyards) {
          for (const card of graveyard) {
            if (card.id && validIds.has(card.id)) {
              cards.push(card);
              cardIds.push(card.id);
            }
          }
        }
        this.targetingGraveyard = true;
        this.graveyardTargetCards = cards;
        this.graveyardTargetCardIds = cardIds;
        this.graveyardTargetPrompt = msg.prompt;
      }
      return;
    }

    if (msg.maxTargets > 1) {
      // Multi-target mode. Responses also arrive as refreshes after each pick
      // (addMultiTarget/removeMultiTarget re-request valid targets) — only clear
      // the selection when first entering the mode, or Confirm becomes unreachable.
      if (!this.multiTargeting) {
        this.multiTargeting = true;
        this.multiTargetCardIndex = this.targetingCardIndex;
        this.multiTargetCardName = this.targetingCardName;
        this.multiTargetSelectedIds.set([]);
      }
      this.multiTargetMinCount = msg.minTargets;
      this.multiTargetMaxCount = msg.maxTargets;
    } else {
      // Single target mode
      this.selectingTarget = true;
    }
  }

  // ========== Play card / targeting / abilities ==========

  private sendValidTargetsRequest(cardIndex: number | null, permanentIndex: number | null, abilityIndex: number | null, alreadySelectedIds: string[] = [], xValue: number | null = null, graveyardCardIndex: number | null = null): void {
    this.pendingTargetRequest = true;
    const msg: any = {
      type: MessageType.VALID_TARGETS_REQUEST,
      commandCardId: this.pendingCommandCardId,
      handOwnerId: this.pendingHandOwnerId,
      cardIndex,
      permanentIndex,
      abilityIndex,
      alreadySelectedIds
    };
    if (graveyardCardIndex != null) {
      msg.graveyardCardIndex = graveyardCardIndex;
    }
    if (this.pendingZoneTargetCardId && permanentIndex == null && abilityIndex == null) {
      msg.zoneCardId = this.pendingZoneTargetCardId;
      if (this.pendingFromExileAdventure || this.pendingLibraryTopAdventure) {
        msg.adventure = true;
      }
    }
    if (permanentIndex != null && this.abilitySourceId) {
      msg.sourcePermanentId = this.abilitySourceId;
    }
    if (xValue != null) {
      msg.xValue = xValue;
    }
    // An "X target" mode of a modal spell takes as many targets as the X announced beside its modes.
    if (this.pendingModalXValue != null && permanentIndex == null && abilityIndex == null) {
      msg.modalXValue = this.pendingModalXValue;
    }
    if (this.pendingKicked) {
      msg.kicked = true;
    } else if (cardIndex != null && permanentIndex == null) {
      // Explicitly send kicked=false for spells from hand (not abilities)
      // so the backend can resolve KickerReplacementEffect to the base effect
      msg.kicked = false;
    }
    this.sendMessage(msg);
  }

  playCard(index: number, isCardPlayable: (i: number) => boolean): void {
    // While paying for a held-back cast/activation, hand clicks are ignored — cancel first.
    if (this.payingForCast || this.payingForAbility) return;
    const g = this.gameSignal();
    if (g && isCardPlayable(index)) {
      const card = this.castingCard(index);
      if (!card) return;
      this.pendingCostAlternative = null;
      this.pendingZoneCastCardId = null;
      this.freeCastAnsweredFor = null;
      this.pendingFreeCast = false;
      this.pendingRepeatedAdditionalCosts = [];
      this.repeatedCostsAnnouncedFor = null;
      this.optionalCostObjectsAskedFor = null;
      this.pendingCastFace = null;
      this.pendingHandAdventure = false;
      this.resetAlternateCostState();
      this.pendingAlternateExileGraveyardIndices = [];
      this.pendingAdditionalSacrificePermanentId = null;
      this.pendingKicked = false;
      this.pendingBuyback = false;
      this.pendingPhyrexianLifeCount = null;

      // A modal double-faced card's face comes first: its alternative costs are that face's (CR 712.8c)
      if (card.modalDoubleFaced && (card.modalOptions?.length ?? 0) > 0) {
        this.openModePicker(index, card);
        this.choosingCastFace = true;
        return;
      }
      this.beginAlternativeCostChoice(index);
    }
  }

  /** Goes on with a hand or command-zone cast once its face, if it has one to choose, is chosen: its alternative
      cost, else the free cast it is offered, then the rest of the cast. */
  private beginAlternativeCostChoice(index: number): void {
    const card = this.castingCard(index);
    if (!card) return;
    // Check for alternate casting cost — offer choice before anything else
    this.pendingAlternativeCostId = null;
    const faceCosts = this.castFaceAlternativeCosts(card);
    if (faceCosts ? faceCosts.length > 0 : card.hasAlternateCastingCost || card.adventure != null) {
      // Every alternative cost the card has is offered by name, as the cast pays only the one it names (CR 601.2b)
      const costs = faceCosts ?? card.alternativeCosts ?? [];
      this.choosingAlternateCost = true;
      this.alternateCostAdventure = card.adventure ?? null;
      this.alternateCostGrantedAdventure = card.grantedAdventure ?? null;
      this.alternativeCostOptions = costs;
      this.alternateCostCardIndex = index;
      this.alternateCostCardName = card.name;
      this.alternateCostSacrificeCount = card.alternateCostSacrificeCount;
      this.alternateCostLifePayment = card.alternateCostLifePayment;
      this.alternateCostTapCount = card.alternateCostTapCount;
      this.alternateCostReturnCount = card.alternateCostReturnCount;
      this.alternateCostManaCost = card.alternateCostManaCost ?? '';
      this.alternateCostIsPlot = card.keywords.includes('PLOT');
      this.alternateCostExileHandCount = card.alternateCostExileHandCount ?? 0;
      this.alternateCostExileHandLabel = card.alternateCostExileHandLabel ?? '';
      this.alternateCostRevealsHandCard = card.alternateCostRevealsHandCard ?? false;
      this.alternateCostDiscardsHandCard = card.alternateCostDiscardsHandCard ?? false;
      this.alternateCostRequiresTarget = card.alternateCostRequiresTarget ?? false;
      if (costs.length === 1) {
        this.applyAlternativeCost(costs[0]);
        this.pendingAlternativeCostId = costs[0].id;
      }
      return;
    }

    if (this.offerFreeCast(card, () => this.continueAfterAlternativeCost(index))) return;
    this.continueAfterAlternativeCost(index);
  }

  /**
   * The alternative costs of the face chosen for a modal double-faced card's cast, each face judged alone
   * (CR 712.8c); null for any other cast, and for a front face whose view lists no costs (a commander), which keeps
   * the card's own.
   */
  private castFaceAlternativeCosts(card: Card): AlternativeCostView[] | null {
    const face = this.pendingCastFace;
    if (face == null || !card.modalDoubleFaced) return null;
    const costs = card.alternativeCosts ?? [];
    if (costs.length === 0) return face === 0 ? null : [];
    return costs.filter(cost => cost.faces?.includes(face) ?? false);
  }

  /**
   * The view of the face a cast of {@code card} is of: a modal double-faced card's back face when {@code face} is 1,
   * whose own mana cost, Phyrexian mana, kicker and buyback are the ones evaluated (CR 712.8c); otherwise the card.
   */
  private castFaceView(card: Card, face: number | null = this.pendingCastFace): Card {
    return card.modalDoubleFaced && face === 1 && card.backFace ? card.backFace : card;
  }

  /** Goes on with a hand or command-zone cast once its alternative cost is settled: its life-or-mana additional
      cost, Phyrexian mana, kicker and buyback, then the rest of the cast (CR 601.2b). How the Phyrexian mana is paid
      is asked only when {@code paysManaCost}: a free cast or one for an alternative cost doesn't pay the mana cost
      it is part of (CR 118.9). */
  private continueAfterAlternativeCost(index: number, paysManaCost = !this.pendingFreeCast): void {
    const card = this.castingCard(index);
    if (!card) return;
    const face = this.castFaceView(card);
    if ((face.additionalCostLifePayment ?? 0) > 0 && face.additionalCostManaCost && face.additionalCostLifeKey) {
      this.choosingAdditionalCost = true;
      this.additionalCostCardIndex = index;
      this.additionalCostCardName = card.name;
      this.additionalCostLifePayment = face.additionalCostLifePayment ?? 0;
      this.additionalCostManaCost = face.additionalCostManaCost;
      this.additionalCostLifeKey = face.additionalCostLifeKey;
      this.additionalCostPaysManaCost = paysManaCost;
      return;
    }
    this.offerPhyrexianPayment(index, paysManaCost);
  }

  /** Asks how the Phyrexian mana of the hand or command-zone card at {@code index} is paid when the cast
      {@code paysManaCost}, then offers its kicker and buyback (CR 601.2b). */
  private offerPhyrexianPayment(index: number, paysManaCost: boolean): void {
    const card = this.castingCard(index);
    if (!card) return;
    const face = this.castFaceView(card);
    if (paysManaCost && face.hasPhyrexianMana && face.phyrexianManaCount > 0) {
      this.choosingPhyrexianPayment = true;
      this.phyrexianCardIndex = index;
      this.phyrexianCardName = card.name;
      this.phyrexianSymbolCount = face.phyrexianManaCount;
      this.phyrexianLifePayCount = 0;
      return;
    }

    this.offerKicker(index);
  }

  /** Offers the kicker of the hand or command-zone card at {@code index}, then its buyback (CR 601.2b). */
  private offerKicker(index: number): void {
    const card = this.castingCard(index);
    if (!card) return;
    const face = this.castFaceView(card);
    if (face.kickerCost) {
      this.choosingKicker = true;
      this.kickerCardIndex = index;
      this.kickerCardName = card.name;
      this.kickerCost = face.kickerCost;
      return;
    }
    this.offerBuyback(index);
  }

  /** Offers the buyback of the hand or command-zone card at {@code index}, then goes on with the rest of the cast
      (CR 601.2b). */
  private offerBuyback(index: number): void {
    const card = this.castingCard(index);
    if (!card) return;
    const face = this.castFaceView(card);
    if (face.buybackCost) {
      this.choosingBuyback = true;
      this.buybackCardIndex = index;
      this.buybackCardName = card.name;
      this.buybackCost = face.buybackCost;
      this.buybackRequiresSacrifice = face.buybackRequiresSacrifice ?? false;
      this.buybackSacrificeCount = face.buybackSacrificeCount ?? 1;
      this.buybackDiscardCount = face.buybackDiscardCount ?? 0;
      return;
    }

    this.continuePlayCard(index);
  }

  /** Opens the mode picker for the hand or command-zone card at {@code index}. */
  private openModePicker(index: number, card: Card): void {
    this.choosingMode = true;
    this.modeCardIndex = index;
    this.modeCardName = card.name;
    this.modeOptions = card.modalOptions ?? [];
    this.modeChoicesRequired = card.modalChoicesRequired;
    this.modeChoicesMax = card.modalChoicesMax > 0 ? card.modalChoicesMax : card.modalChoicesRequired;
    this.modeOptional = card.modalOptional;
    this.modeModesMayRepeat = card.modalModesMayRepeat === true;
    this.modeChoicesEqualX = card.modalChoicesEqualX === true;
    this.modeSelectedIndices = [];
    this.modeFromOwnHand = !this.pendingCommandCardId && !this.pendingHandOwnerId;
  }

  private continuePlayCard(index: number): void {
    const g = this.gameSignal();
    if (!g) return;
    const card = this.castingCard(index);
    if (!card) return;

    const askOptionalCostObjects = () => {
      this.optionalCostObjectsAskedFor = card.id ?? card.name;
      this.pickOptionalCostObjects(card, false, -1,
        this.pendingCommandCardId == null && this.pendingHandOwnerId == null ? index : -1,
        () => this.continuePlayCard(index));
    };
    if (this.offerRepeatedCosts(card, askOptionalCostObjects)) return;
    if (this.optionalCostObjectsAskedFor !== (card.id ?? card.name)) {
      askOptionalCostObjects();
      return;
    }

    // "[A] or [B]" additional cost — announce which alternative is paid, and pick what pays it
    if ((this.castFaceView(card).additionalCostAlternatives?.length ?? 0) > 0
        && this.pendingCostAlternative?.cardId !== (card.id ?? null)) {
      this.beginCostAlternativeChoice(card, index);
      return;
    }

    if ((card.additionalBeholdSubtype || card.additionalBeholdChosenCreatureType || card.additionalChooseCreatureType) && !card.additionalBeholdFlashbackOnly
        && this.skipBeholdForCardIndex !== index
        && this.pendingBeholdPermanentId == null && this.pendingBeholdHandCardIndex == null
        && this.pendingBeholdPermanentIds.length === 0 && this.pendingBeholdHandCardIndices.length === 0) {
      this.beginBeholdSelection(card, index, false);
      return;
    }
    if (this.skipBeholdForCardIndex === index) this.skipBeholdForCardIndex = null;

    // Modal ("choose one/two") spell or ETB — pick mode(s) before anything else; a modal double-faced card's face
    // was picked before its costs
    if (card.modalChoicesMax > 0 && card.modalOptions && card.modalOptions.length > 0) {
      const face = this.pendingCastFace;
      if (card.modalDoubleFaced && face != null) {
        this.pendingCastFace = null;
        this.pendingModalXValue = null;
        this.continueChosenModes({ cardIndex: index, cardName: card.name, card, zoneCard: this.pendingZoneCard,
          encoded: face, chosen: [card.modalOptions[face]] });
        return;
      }
      this.openModePicker(index, card);
      return;
    }

    if (card.requiresXValue === true) {
      this.choosingXValue = true;
      this.xValueCardIndex = index;
      this.xValueCardName = card.name;
      this.xValueInput = card.xValueMin ?? 0;
      this.xValueMaximum = card.xValueMax ?? 0;
      return;
    }

    // A free cast, or one for an alternative cost without {X}, announces no X: X is 0 (CR 107.3b).
    const hasXCost = (card.manaCost?.includes('{X}') ?? false) && !this.pendingFreeCast
      && !this.pendingAlternativeCostWithoutX;

    if (hasXCost) {
      const baseCost = (card.manaCost ?? '').replace('{X}', '');
      let base = 0;
      const matches = baseCost.match(/\{([^}]+)\}/g) || [];
      for (const m of matches) {
        const inner = m.slice(1, -1);
        const num = parseInt(inner);
        base += isNaN(num) ? 1 : num;
      }
      this.choosingXValue = true;
      this.xValueCardIndex = index;
      this.xValueCardName = card.name;
      this.xValueInput = 0;
      // X can be paid MTGO-style by tapping more lands after announcing, so the cap is
      // the potential mana (pool + untapped sources), not just what's floating now.
      this.xValueMaximum = Math.max(0, Math.max(this.totalManaFn(), this.potentialTotalManaFn()) - base
        - (this.pendingCommandCardId ? (this.gameSignal()?.commander?.tax[this.pendingCommandCardId] ?? 0) : 0));
      return;
    }
    if (card.needsSpellTarget) {
      this.targetingSpell = true;
      this.targetingSpellCardIndex = index;
      this.targetingSpellCardName = card.name;
      this.validTargetIds.set(new Set());
      this.sendValidTargetsRequest(index, null, null);
      return;
    }
    if (card.needsTarget) {
      // Ask backend for valid targets
      this.targetingCardIndex = index;
      this.targetingCardName = card.name;
      this.targetingForAbility = false;
      this.targetingAbilityIndex = -1;
      this.pendingAbilityXValue = null;
      this.pendingConvokeCard = card.hasConvoke ? card : null;
      this.sendValidTargetsRequest(index, null, null);
      return;
    }
    // No targets needed — check for convoke
    if (card.hasConvoke) {
      this.pendingConvokeCard = card;
      this.pendingMultiTargetIds = [];
      this.enterConvokeMode(index, card);
      return;
    }
    this.sendPlayCardMessage(index, null);
  }

  confirmPhyrexianPayment(): void {
    this.pendingPhyrexianLifeCount = this.phyrexianLifePayCount > 0 ? this.phyrexianLifePayCount : 0;
    const savedIndex = this.phyrexianCardIndex;
    this.choosingPhyrexianPayment = false;
    this.phyrexianCardIndex = -1;
    this.phyrexianCardName = '';
    this.phyrexianSymbolCount = 0;
    this.phyrexianLifePayCount = 0;
    this.offerKicker(savedIndex);
  }

  cancelPhyrexianPayment(): void {
    this.pendingCommandCardId = null;
    this.pendingHandAdventure = false;
    this.pendingHandOwnerId = null;
    this.choosingPhyrexianPayment = false;
    this.phyrexianCardIndex = -1;
    this.phyrexianCardName = '';
    this.phyrexianSymbolCount = 0;
    this.phyrexianLifePayCount = 0;
    this.pendingPhyrexianLifeCount = null;
  }

  confirmKicker(): void {
    if (this.kickerContinuation) {
      this.pendingKicked = true;
      this.continueAfterKicker();
      return;
    }
    this.pendingKicked = true;
    const savedIndex = this.kickerCardIndex;
    const castCard = this.castingCard(savedIndex);
    const card = castCard ? this.castFaceView(castCard) : undefined;
    this.choosingKicker = false;
    this.kickerCardIndex = -1;
    this.kickerCardName = '';
    this.kickerCost = '';
    if (card?.kickerRequiresTap || card?.kickerRequiresReturn) {
      this.choosingKickerPermanent = true;
      this.kickerPermanentCardIndex = savedIndex;
      this.kickerPermanentDescription = card.kickerCost ?? '';
      this.kickerPermanentSelectedId.set(null);
      return;
    }
    this.offerBuyback(savedIndex);
  }

  skipKicker(): void {
    if (this.kickerContinuation) {
      this.pendingKicked = false;
      this.continueAfterKicker();
      return;
    }
    this.pendingKicked = false;
    const savedIndex = this.kickerCardIndex;
    this.choosingKicker = false;
    this.kickerCardIndex = -1;
    this.kickerCardName = '';
    this.kickerCost = '';
    this.offerBuyback(savedIndex);
  }

  cancelKicker(): void {
    if (this.kickerContinuation) {
      this.kickerContinuation = null;
      this.clearZoneCastSource();
    }
    this.pendingCommandCardId = null;
    this.pendingHandAdventure = false;
    this.pendingHandOwnerId = null;
    this.choosingKicker = false;
    this.kickerCardIndex = -1;
    this.kickerCardName = '';
    this.kickerCost = '';
    this.pendingKicked = false;
    this.pendingKickerPermanent = null;
    this.pendingAlternativeCostId = null;
    this.resetAlternateCostState();
  }

  private continueAfterKicker(): void {
    const next = this.kickerContinuation;
    this.kickerContinuation = null;
    this.choosingKicker = false;
    this.kickerCardIndex = -1;
    this.kickerCardName = '';
    this.kickerCost = '';
    next?.();
  }

  /**
   * For a cast from a graveyard, exile or the top of a library: offers the card's kicker, then the payments of its
   * repeatable costs, then asks what the kicker and the payments name, then goes on with {@code continueCast}, the
   * cast then naming what was announced. {@code graveyardIndex} is the card's slot when it is cast from its
   * owner's graveyard, which it can't pay its own costs with. {@code castFace} is the face already chosen for a
   * modal double-faced card's cast, whose kicker is the one offered.
   */
  announceOptionalCosts(card: Card, continueCast: () => void, graveyardIndex = -1, castFace: number | null = null): void {
    this.pendingCastFace = castFace;
    this.pendingKicked = false;
    this.pendingAlternateCost = false;
    this.pendingCostAlternative = null;
    this.freeCastAnsweredFor = null;
    this.pendingFreeCast = false;
    this.pendingRepeatedAdditionalCosts = [];
    this.repeatedCostsAnnouncedFor = null;
    this.optionalCostObjectsAskedFor = null;
    this.pendingOptionalCostObjects = null;
    const afterRepeatedCosts = () => this.pickOptionalCostObjects(card, true, graveyardIndex, -1, continueCast);
    const afterKicker = () => {
      if (!this.offerRepeatedCosts(card, afterRepeatedCosts)) afterRepeatedCosts();
    };
    const face = this.castFaceView(card);
    const manaKicker = face.kickerCost?.startsWith('{') && !face.kickerRequiresTap && !face.kickerRequiresReturn;
    if (manaKicker || face.kickerObjects || partsOf(face.costParts, 'KICKER').length > 0) {
      this.choosingKicker = true;
      this.kickerCardIndex = -1;
      this.kickerCardName = card.name;
      this.kickerCost = face.kickerCost ?? face.kickerObjects?.label ?? '';
      this.kickerContinuation = afterKicker;
      return;
    }
    afterKicker();
  }

  /**
   * Asks, one step at a time, what each part of the kicker of a kicked cast and of the announced repeated payments
   * names, under the part's key the card view lists ({@code CardView.costParts}), then goes on with {@code continueCast}.
   * On a cast from hand ({@code zoneCast} false) a kicker's tap or return is asked on its own prompt instead. A
   * repeated part is the payment option of the same index in {@code repeatableCostOptions}; a part the view doesn't
   * list isn't asked. {@code castGraveyardIndex} and {@code castHandIndex} are the slots of the card being cast, which
   * can't pay for itself.
   */
  private pickOptionalCostObjects(card: Card, zoneCast: boolean, castGraveyardIndex: number, castHandIndex: number,
                                  continueCast: () => void): void {
    const steps: OptionalCostObjectsStep[] = [];
    const face = this.castFaceView(card);
    if (this.pendingKicked) {
      for (const part of partsOf(face.costParts, 'KICKER')) {
        if (!zoneCast && (part.action === 'TAP' || part.action === 'RETURN_TO_HAND')) continue;
        steps.push(this.kickerStep(part, face));
      }
    }
    const repeatedParts = partsOf(face.costParts, 'REPEATED');
    (face.repeatableCostOptions ?? []).forEach((option, index) => {
      const part = repeatedParts.find(repeated => repeated.key.part === index);
      if (!part) return;
      const payments = this.pendingRepeatedAdditionalCosts.filter(cost => cost === option.manaCost).length;
      const handCards = payments * (option.handCardsPerPayment ?? 0);
      const graveyardCards = payments * (option.graveyardCardsPerPayment ?? 0);
      if (graveyardCards > 0) {
        steps.push({
          prompt: `${card.name}: choose ${graveyardCards} card(s) to exile from your graveyard`, key: part.key,
          permanents: 0, tapsPermanents: false, handCards: 0, graveyardCards, forage: false
        });
      } else if (handCards > 0) {
        steps.push({
          prompt: `${card.name}: choose ${handCards} card(s) to discard`, key: part.key, permanents: 0,
          tapsPermanents: false, handCards, graveyardCards: 0, forage: false
        });
      }
    });
    if (steps.length === 0) {
      continueCast();
      return;
    }
    this.pendingOptionalCostObjects = { parts: [], castGraveyardIndex };
    this.optionalCostSteps = steps;
    this.optionalCostContinuation = continueCast;
    this.optionalCostCastHandIndex = castHandIndex;
    this.nextOptionalCostStep();
  }

  /** The step naming what the kicker part {@code part} of {@code face}'s kicker takes. */
  private kickerStep(part: CostPartView, face: Card): OptionalCostObjectsStep {
    const forage = part.action === 'FORAGE';
    const graveyardCards = forage ? (face.kickerObjects?.graveyardCardCount || 3) : 0;
    const count = Math.max(1, part.count);
    return {
      prompt: forage
        ? `Kicker: choose a Food to sacrifice or ${graveyardCards} cards to exile from your graveyard`
        : `Kicker: ${part.label}`,
      key: part.key,
      permanents: forage ? 1 : part.permanents === 'NONE' ? 0 : count,
      tapsPermanents: part.action === 'TAP',
      handCards: part.handCards === 'NONE' ? 0 : count,
      graveyardCards,
      forage
    };
  }

  private nextOptionalCostStep(): void {
    const step = this.optionalCostSteps.shift() ?? null;
    this.optionalCostSelectedPermanentIds.set([]);
    this.optionalCostSelectedHandIndices.set([]);
    this.optionalCostSelectedGraveyardIndices.set([]);
    this.pickingOptionalCostObjects = step;
    if (step) return;
    const next = this.optionalCostContinuation;
    this.optionalCostContinuation = null;
    this.optionalCostCastHandIndex = -1;
    next?.();
  }

  /** Graveyard and hand cards already named for another step of this cast, which can't pay twice. */
  private optionalCostNamedHandIndices(): number[] {
    return (this.pendingOptionalCostObjects?.parts ?? []).flatMap(part => part.handCardIndices);
  }

  private optionalCostNamedGraveyardIndices(): number[] {
    return (this.pendingOptionalCostObjects?.parts ?? []).flatMap(part => part.graveyardCardIndices);
  }

  isOptionalCostPermanentChoosable(permanent: Permanent): boolean {
    const step = this.pickingOptionalCostObjects;
    if (!step || step.permanents === 0) return false;
    return !step.tapsPermanents || !permanent.tapped;
  }

  isOptionalCostPermanentSelected(permanentId: string): boolean {
    return this.pickingOptionalCostObjects != null && this.optionalCostSelectedPermanentIds().includes(permanentId);
  }

  toggleOptionalCostPermanent(permanent: Permanent): void {
    const step = this.pickingOptionalCostObjects;
    if (!step || !this.isOptionalCostPermanentChoosable(permanent)) return;
    const selected = this.optionalCostSelectedPermanentIds();
    if (selected.includes(permanent.id)) {
      this.optionalCostSelectedPermanentIds.set(selected.filter(id => id !== permanent.id));
    } else if (selected.length < step.permanents) {
      this.optionalCostSelectedPermanentIds.set([...selected, permanent.id]);
    } else if (step.permanents === 1) {
      this.optionalCostSelectedPermanentIds.set([permanent.id]);
    }
    if (step.forage) this.optionalCostSelectedGraveyardIndices.set([]);
  }

  isOptionalCostHandCardSelectable(handIndex: number): boolean {
    const step = this.pickingOptionalCostObjects;
    return step != null && step.handCards > 0 && handIndex !== this.optionalCostCastHandIndex
      && !this.optionalCostNamedHandIndices().includes(handIndex);
  }

  isOptionalCostHandCardSelected(handIndex: number): boolean {
    return this.pickingOptionalCostObjects != null && this.optionalCostSelectedHandIndices().includes(handIndex);
  }

  toggleOptionalCostHandCard(handIndex: number): void {
    const step = this.pickingOptionalCostObjects;
    if (!step || !this.isOptionalCostHandCardSelectable(handIndex)) return;
    const selected = this.optionalCostSelectedHandIndices();
    if (selected.includes(handIndex)) {
      this.optionalCostSelectedHandIndices.set(selected.filter(index => index !== handIndex));
    } else if (selected.length < step.handCards) {
      this.optionalCostSelectedHandIndices.set([...selected, handIndex]);
    } else if (step.handCards === 1) {
      this.optionalCostSelectedHandIndices.set([handIndex]);
    }
  }

  isOptionalCostGraveyardCardSelectable(graveyardIndex: number): boolean {
    const step = this.pickingOptionalCostObjects;
    return step != null && step.graveyardCards > 0
      && graveyardIndex !== this.pendingOptionalCostObjects?.castGraveyardIndex
      && !this.optionalCostNamedGraveyardIndices().includes(graveyardIndex);
  }

  isOptionalCostGraveyardCardSelected(graveyardIndex: number): boolean {
    return this.pickingOptionalCostObjects != null
      && this.optionalCostSelectedGraveyardIndices().includes(graveyardIndex);
  }

  toggleOptionalCostGraveyardCard(graveyardIndex: number): void {
    const step = this.pickingOptionalCostObjects;
    if (!step || !this.isOptionalCostGraveyardCardSelectable(graveyardIndex)) return;
    const selected = this.optionalCostSelectedGraveyardIndices();
    if (selected.includes(graveyardIndex)) {
      this.optionalCostSelectedGraveyardIndices.set(selected.filter(index => index !== graveyardIndex));
    } else if (selected.length < step.graveyardCards) {
      this.optionalCostSelectedGraveyardIndices.set([...selected, graveyardIndex]);
    }
    if (step.forage) this.optionalCostSelectedPermanentIds.set([]);
  }

  /** Whether what is chosen pays the current step: a forage takes one Food or all its graveyard cards. */
  canConfirmOptionalCostObjects(): boolean {
    const step = this.pickingOptionalCostObjects;
    if (!step) return false;
    const permanents = this.optionalCostSelectedPermanentIds().length;
    const graveyardCards = this.optionalCostSelectedGraveyardIndices().length;
    if (step.forage) {
      return (permanents === 1 && graveyardCards === 0) || (permanents === 0 && graveyardCards === step.graveyardCards);
    }
    return permanents === step.permanents && graveyardCards === step.graveyardCards
      && this.optionalCostSelectedHandIndices().length === step.handCards;
  }

  confirmOptionalCostObjects(): void {
    const step = this.pickingOptionalCostObjects;
    const named = this.pendingOptionalCostObjects;
    if (!step || !named || !this.canConfirmOptionalCostObjects()) return;
    named.parts.push({
      key: step.key,
      permanentIds: this.optionalCostSelectedPermanentIds(),
      handCardIndices: this.optionalCostSelectedHandIndices(),
      graveyardCardIndices: this.optionalCostSelectedGraveyardIndices()
    });
    this.nextOptionalCostStep();
  }

  cancelOptionalCostObjects(): void {
    if (!this.pickingOptionalCostObjects) return;
    this.clearOptionalCostObjectsPrompt();
    this.pendingOptionalCostObjects = null;
    this.pendingRepeatedAdditionalCosts = [];
    this.repeatedCostsAnnouncedFor = null;
    this.optionalCostObjectsAskedFor = null;
    this.pendingKicked = false;
    this.pendingKickerPermanent = null;
    this.pendingCommandCardId = null;
    this.pendingHandAdventure = false;
    this.pendingHandOwnerId = null;
    this.clearZoneCastSource();
  }

  private clearOptionalCostObjectsPrompt(): void {
    this.pickingOptionalCostObjects = null;
    this.optionalCostSteps = [];
    this.optionalCostContinuation = null;
    this.optionalCostCastHandIndex = -1;
    this.optionalCostSelectedPermanentIds.set([]);
    this.optionalCostSelectedHandIndices.set([]);
    this.optionalCostSelectedGraveyardIndices.set([]);
  }

  /**
   * Names the objects chosen for each part of the kicker and the repeated payments on {@code message}, under the
   * part's key, on every cast route alike. Graveyard indices of a card cast from its owner's graveyard are those after
   * the spell leaves it, like its other graveyard costs.
   */
  private addOptionalCostObjectsToMsg(message: PlayCardMessage, named: PendingOptionalCostObjects): void {
    const slot = named.castGraveyardIndex;
    const graveyardIndices = (indices: number[]) =>
      slot >= 0 ? indices.map(index => index > slot ? index - 1 : index) : indices;
    for (const part of named.parts) {
      if (part.permanentIds.length > 0) addCostObjects(message, part.key, 'permanentIds', part.permanentIds);
      if (part.handCardIndices.length > 0) addCostObjects(message, part.key, 'handCardIndices', part.handCardIndices);
      if (part.graveyardCardIndices.length > 0) {
        addCostObjects(message, part.key, 'graveyardCardIndices', graveyardIndices(part.graveyardCardIndices));
      }
    }
  }

  /** Offers, once per cast, how many times to pay each repeatable cost of the face of the card being cast; true while
      that is asked. */
  private offerRepeatedCosts(card: Card, continueCast: () => void): boolean {
    const options = this.castFaceView(card).repeatableCostOptions ?? [];
    const key = card.id ?? card.name;
    if (options.length === 0 || this.repeatedCostsAnnouncedFor === key) return false;
    this.repeatedCostsAnnouncedFor = key;
    this.choosingRepeatedCosts = true;
    this.repeatedCostCardName = card.name;
    this.repeatedCostOptions = options;
    this.repeatedCostCounts = options.map(() => 0);
    this.repeatedCostContinuation = continueCast;
    return true;
  }

  /** Pays the repeatable cost at {@code optionIndex} {@code delta} more (or fewer) times, within its limits. */
  changeRepeatedCostCount(optionIndex: number, delta: number): void {
    const option = this.repeatedCostOptions[optionIndex];
    if (!option) return;
    const next = (this.repeatedCostCounts[optionIndex] ?? 0) + delta;
    if (next < 0 || next > option.maxPayments) return;
    this.repeatedCostCounts = this.repeatedCostCounts.map((count, i) => i === optionIndex ? next : count);
  }

  confirmRepeatedCosts(): void {
    if (!this.choosingRepeatedCosts) return;
    this.pendingRepeatedAdditionalCosts = this.repeatedCostOptions.flatMap((option, i) =>
      Array<string>(this.repeatedCostCounts[i] ?? 0).fill(option.manaCost));
    const next = this.repeatedCostContinuation;
    this.clearRepeatedCostPrompt();
    next?.();
  }

  cancelRepeatedCosts(): void {
    if (!this.choosingRepeatedCosts) return;
    this.clearRepeatedCostPrompt();
    this.pendingRepeatedAdditionalCosts = [];
    this.repeatedCostsAnnouncedFor = null;
    this.optionalCostObjectsAskedFor = null;
    this.pendingKicked = false;
    this.pendingKickerPermanent = null;
    this.pendingCommandCardId = null;
    this.pendingHandAdventure = false;
    this.pendingHandOwnerId = null;
    this.clearZoneCastSource();
  }

  private clearRepeatedCostPrompt(): void {
    this.choosingRepeatedCosts = false;
    this.repeatedCostCardName = '';
    this.repeatedCostOptions = [];
    this.repeatedCostCounts = [];
    this.repeatedCostContinuation = null;
  }

  /** Forgets the exile, library-top or graveyard source of a cast given up before it was sent. */
  private clearZoneCastSource(): void {
    this.pendingFromExileCardId = null;
    this.pendingFromExileFlashforward = false;
    this.pendingFromExileAdventure = false;
    this.pendingFromLibraryTop = false;
    this.pendingLibraryTopAdventure = false;
    this.pendingLibraryTopOwnerId = null;
    this.pendingFlashback = false;
    this.pendingCastPermissionId = null;
  }

  toggleKickerPermanent(permanentId: string): void {
    if (!this.choosingKickerPermanent) return;
    this.kickerPermanentSelectedId.set(
      this.kickerPermanentSelectedId() === permanentId ? null : permanentId);
  }

  canSelectKickerPermanent(permanent: Permanent): boolean {
    if (!this.choosingKickerPermanent) return false;
    const card = this.castingCard(this.kickerPermanentCardIndex);
    return card?.kickerRequiresReturn ? isPermanentCreature(permanent) : !permanent.tapped;
  }

  confirmKickerPermanent(): void {
    const selectedId = this.kickerPermanentSelectedId();
    if (!this.choosingKickerPermanent || selectedId == null) return;
    const savedIndex = this.kickerPermanentCardIndex;
    const castCard = this.castingCard(savedIndex);
    const face = castCard ? this.castFaceView(castCard) : undefined;
    const part = partFor(partsOf(face?.costParts, 'KICKER'), face?.kickerRequiresReturn ? 'RETURN_TO_HAND' : 'TAP');
    this.pendingKickerPermanent = part ? { key: part.key, permanentIds: [selectedId] } : null;
    this.choosingKickerPermanent = false;
    this.kickerPermanentCardIndex = -1;
    this.kickerPermanentDescription = '';
    this.kickerPermanentSelectedId.set(null);
    this.offerBuyback(savedIndex);
  }

  cancelKickerPermanent(): void {
    this.pendingCommandCardId = null;
    this.pendingHandAdventure = false;
    this.pendingHandOwnerId = null;
    this.choosingKickerPermanent = false;
    this.kickerPermanentCardIndex = -1;
    this.kickerPermanentDescription = '';
    this.kickerPermanentSelectedId.set(null);
    this.pendingKicked = false;
    this.pendingKickerPermanent = null;
  }

  confirmBuyback(): void {
    this.pendingBuyback = true;
    const savedIndex = this.buybackCardIndex;
    const requiresSacrifice = this.buybackRequiresSacrifice;
    const sacrificeCount = this.buybackSacrificeCount;
    const discardCount = this.buybackDiscardCount;
    const sacrificeDescription = this.buybackCost.replace(/^Sacrifice /, '');
    this.choosingBuyback = false;
    this.buybackCardIndex = -1;
    this.buybackCardName = '';
    this.buybackCost = '';
    if (requiresSacrifice) {
      this.choosingBuybackSacrifice = true;
      this.buybackSacrificeCardIndex = savedIndex;
      this.buybackSacrificeDescription = sacrificeDescription;
      this.buybackSacrificeCount = sacrificeCount;
      this.buybackSacrificeSelectedIds.set([]);
      return;
    }
    if (discardCount > 0) {
      this.choosingBuybackDiscard = true;
      this.buybackDiscardCardIndex = savedIndex;
      this.buybackDiscardSelectedIndices.set([]);
      return;
    }
    this.continuePlayCard(savedIndex);
  }

  skipBuyback(): void {
    this.pendingBuyback = false;
    const savedIndex = this.buybackCardIndex;
    this.choosingBuyback = false;
    this.buybackCardIndex = -1;
    this.buybackCardName = '';
    this.buybackCost = '';
    this.buybackRequiresSacrifice = false;
    this.buybackSacrificeCount = 0;
    this.buybackDiscardCount = 0;
    this.buybackDiscardSelectedIndices.set([]);
    this.pendingBuybackDiscard = null;
    this.continuePlayCard(savedIndex);
  }

  cancelBuyback(): void {
    this.pendingCommandCardId = null;
    this.pendingHandAdventure = false;
    this.pendingHandOwnerId = null;
    this.choosingBuyback = false;
    this.buybackCardIndex = -1;
    this.buybackCardName = '';
    this.buybackCost = '';
    this.buybackRequiresSacrifice = false;
    this.buybackSacrificeCount = 0;
    this.buybackDiscardCount = 0;
    this.buybackDiscardSelectedIndices.set([]);
    this.pendingBuybackDiscard = null;
    this.pendingBuyback = false;
    this.pendingAlternativeCostId = null;
    this.resetAlternateCostState();
  }

  toggleBuybackSacrifice(permanentId: string): void {
    if (!this.choosingBuybackSacrifice) return;
    const selected = this.buybackSacrificeSelectedIds();
    if (selected.includes(permanentId)) {
      this.buybackSacrificeSelectedIds.set(selected.filter(id => id !== permanentId));
    } else if (selected.length < this.buybackSacrificeCount) {
      this.buybackSacrificeSelectedIds.set([...selected, permanentId]);
    }
  }

  isBuybackSacrificeSelected(permanentId: string): boolean {
    return this.choosingBuybackSacrifice && this.buybackSacrificeSelectedIds().includes(permanentId);
  }

  confirmBuybackSacrifice(): void {
    const selectedIds = this.buybackSacrificeSelectedIds();
    if (!this.choosingBuybackSacrifice || selectedIds.length !== this.buybackSacrificeCount) return;
    const savedIndex = this.buybackSacrificeCardIndex;
    const part = partFor(this.buybackParts(savedIndex), 'SACRIFICE');
    this.pendingBuybackSacrifice = part ? { key: part.key, permanentIds: [...selectedIds] } : null;
    this.choosingBuybackSacrifice = false;
    this.buybackSacrificeCardIndex = -1;
    this.buybackSacrificeDescription = '';
    this.buybackSacrificeSelectedIds.set([]);
    this.buybackRequiresSacrifice = false;
    this.buybackSacrificeCount = 0;
    this.continuePlayCard(savedIndex);
  }

  toggleBuybackDiscard(handIndex: number): void {
    if (!this.choosingBuybackDiscard || (!this.pendingCommandCardId && !this.pendingHandOwnerId && handIndex === this.buybackDiscardCardIndex)) return;
    const selected = this.buybackDiscardSelectedIndices();
    if (selected.includes(handIndex)) {
      this.buybackDiscardSelectedIndices.set(selected.filter(index => index !== handIndex));
    } else if (selected.length < this.buybackDiscardCount) {
      this.buybackDiscardSelectedIndices.set([...selected, handIndex]);
    }
  }

  isBuybackDiscardSelected(handIndex: number): boolean {
    return this.choosingBuybackDiscard && this.buybackDiscardSelectedIndices().includes(handIndex);
  }

  isBuybackDiscardSelectable(handIndex: number): boolean {
    return this.choosingBuybackDiscard && handIndex !== this.buybackDiscardCardIndex;
  }

  confirmBuybackDiscard(): void {
    const selected = this.buybackDiscardSelectedIndices();
    if (!this.choosingBuybackDiscard || selected.length !== this.buybackDiscardCount) return;
    const savedIndex = this.buybackDiscardCardIndex;
    const part = partFor(this.buybackParts(savedIndex), 'DISCARD');
    this.pendingBuybackDiscard = part ? { key: part.key, handCardIndices: [...selected] } : null;
    this.choosingBuybackDiscard = false;
    this.buybackDiscardCardIndex = -1;
    this.buybackDiscardSelectedIndices.set([]);
    this.buybackDiscardCount = 0;
    this.continuePlayCard(savedIndex);
  }

  /** The BUYBACK parts the view of the card at {@code index} lists for the face being cast. */
  private buybackParts(index: number): CostPartView[] {
    const card = this.castingCard(index);
    return card ? partsOf(this.castFaceView(card).costParts, 'BUYBACK') : [];
  }

  cancelBuybackDiscard(): void {
    this.pendingCommandCardId = null;
    this.pendingHandAdventure = false;
    this.pendingHandOwnerId = null;
    this.choosingBuybackDiscard = false;
    this.buybackDiscardCardIndex = -1;
    this.buybackDiscardSelectedIndices.set([]);
    this.buybackDiscardCount = 0;
    this.pendingBuybackDiscard = null;
    this.pendingBuyback = false;
  }

  cancelBuybackSacrifice(): void {
    this.pendingCommandCardId = null;
    this.pendingHandAdventure = false;
    this.pendingHandOwnerId = null;
    this.choosingBuybackSacrifice = false;
    this.buybackSacrificeCardIndex = -1;
    this.buybackSacrificeDescription = '';
    this.buybackSacrificeSelectedIds.set([]);
    this.buybackSacrificeCount = 0;
    this.pendingBuyback = false;
    this.pendingBuybackSacrifice = null;
    this.choosingBuybackDiscard = false;
    this.buybackDiscardCardIndex = -1;
    this.buybackDiscardSelectedIndices.set([]);
    this.pendingBuybackDiscard = null;
  }

  // ========== Modal mode picker ==========

  toggleMode(optionIndex: number): void {
    if (!this.choosingMode) return;
    if (this.modeModesMayRepeat && this.modeChoicesMax > this.modeChoicesRequired) {
      if (this.modeSelectedIndices.length < this.modeChoicesMax) {
        this.modeSelectedIndices = [...this.modeSelectedIndices, optionIndex];
      }
      return;
    }
    if (this.modeChoicesRequired === 1 && this.modeChoicesMax === 1) {
      this.modeSelectedIndices = [optionIndex];
      return;
    }
    if (this.modeModesMayRepeat) {
      const count = this.modeSelectedIndices.filter(i => i === optionIndex).length;
      this.modeSelectedIndices = this.modeSelectedIndices.length >= this.modeChoicesMax
        ? count === 0
          ? this.modeSelectedIndices
          : this.modeSelectedIndices.filter(i => i !== optionIndex)
        : [...this.modeSelectedIndices, optionIndex];
      return;
    }
    if (this.modeSelectedIndices.includes(optionIndex)) {
      this.modeSelectedIndices = this.modeSelectedIndices.filter(i => i !== optionIndex);
    } else if (this.modeSelectedIndices.length < this.modeChoicesMax) {
      this.modeSelectedIndices = [...this.modeSelectedIndices, optionIndex];
    }
  }

  /** Hand-only modes (a split card's fuse) are offered only when casting from the owner's hand. */
  isModeOffered(option: ModalOptionView): boolean {
    return this.modeFromOwnHand || !option.handOnly;
  }

  isModeSelected(optionIndex: number): boolean {
    return this.modeSelectedIndices.includes(optionIndex);
  }

  modeSelectionCount(optionIndex: number): number {
    return this.modeSelectedIndices.filter(i => i === optionIndex).length;
  }

  removeMode(optionIndex: number): void {
    if (!this.choosingMode || !this.modeModesMayRepeat) return;
    const last = this.modeSelectedIndices.lastIndexOf(optionIndex);
    if (last < 0) return;
    this.modeSelectedIndices = this.modeSelectedIndices.filter((_, index) => index !== last);
  }

  /**
   * Encodes the mode selection the same way the engine's ChooseOneEffect.encodeModeSelection
   * does: exact choose-one uses the 0-based mode index; ordinary multi-mode spells use a
   * negative bitmask, while repeatable modes use a positional encoding.
   */
  private encodeModeSelection(indices: number[]): number {
    if (this.modeChoicesRequired === 1 && this.modeChoicesMax === 1) {
      return indices[0];
    }
    if (this.modeModesMayRepeat) {
      const base = this.modeOptions.length + 1;
      let encoded = this.modeChoicesMax > this.modeChoicesRequired ? 1 : 0;
      for (const i of indices) {
        encoded = encoded * base + i + 1;
      }
      return -encoded;
    }
    let mask = 0;
    for (const i of indices) {
      mask |= (1 << i);
    }
    return -mask;
  }

  confirmModes(): void {
    if (!this.choosingMode
        || this.modeSelectedIndices.length < this.modeChoicesRequired
        || this.modeSelectedIndices.length > this.modeChoicesMax) return;
    const g = this.gameSignal();
    if (!g) return;

    const cardIndex = this.modeCardIndex;
    const cardName = this.modeCardName;
    const zoneCard = this.pendingZoneCard;
    const card = zoneCard ?? this.castingCard(cardIndex);
    const modeForAbility = this.modeForAbility;
    const abilityPermanentIndex = this.modeAbilityPermanentIndex;
    const abilityIndex = this.modeAbilityIndex;
    const chosen = this.modeSelectedIndices.map(i => this.modeOptions[i]);
    const encoded = this.encodeModeSelection(this.modeSelectedIndices);
    const castFace = this.choosingCastFace;
    this.pendingModalXValue = this.modeChoicesEqualX && !modeForAbility ? this.modeSelectedIndices.length : null;
    this.resetModeState();

    if (castFace && zoneCard) {
      this.announceOptionalCosts(zoneCard, () => this.continueZonePlay(zoneCard), -1, encoded);
      return;
    }
    if (castFace) {
      this.pendingCastFace = encoded;
      this.beginAlternativeCostChoice(cardIndex);
      return;
    }

    if (modeForAbility) {
      if (chosen.some(o => o.needsTarget)) {
        this.targetingCardIndex = abilityPermanentIndex;
        this.targetingCardName = cardName;
        this.targetingForAbility = true;
        this.targetingAbilityIndex = abilityIndex;
        this.pendingAbilityXValue = encoded;
        this.multiTargetCardIndex = abilityPermanentIndex;
        this.multiTargetCardName = cardName;
        this.sendValidTargetsRequest(null, abilityPermanentIndex, abilityIndex, [], encoded);
      } else {
        this.sendActivateAbilityMessage({
          type: MessageType.ACTIVATE_ABILITY,
          permanentIndex: abilityPermanentIndex,
          abilityIndex,
          xValue: encoded
        });
      }
      return;
    }

    this.continueChosenModes({ cardIndex, cardName, card: card ?? null, zoneCard, encoded, chosen });
  }

  /** Goes on with a modal spell cast once its modes are chosen: the X it announces beside them, if any, then its
      targets and the cast. */
  private continueChosenModes(modalCast: PendingModalCast): void {
    const { cardIndex, cardName, card, zoneCard, encoded, chosen } = modalCast;
    const xCost = this.pendingModalXValue == null ? this.modalXCost(card, chosen, encoded) : null;
    if (xCost != null) {
      // An ordinary {X} modal spell announces X once its modes are chosen (CR 601.2b).
      this.pendingModalCast = modalCast;
      this.choosingXValue = true;
      this.xValueCardIndex = cardIndex;
      this.xValueCardName = cardName;
      this.xValueInput = 0;
      this.xValueMaximum = this.affordableX(xCost, zoneCard != null);
      return;
    }
    this.continueModalCast(modalCast);
  }

  /**
   * The cost a modal spell pays for the modes in {@code chosen} when it has an {X} to announce beside them: the one
   * chosen mode's own cost (a split card's half), else that of the face being cast, a modal double-faced card's mode
   * {@code encoded} naming its face (CR 712.8c). Null when it has none, or is cast without paying its mana cost, which
   * leaves X at 0.
   */
  private modalXCost(card: Card | null | undefined, chosen: ModalOptionView[], encoded: number): string | null {
    if (!card || this.pendingFreeCast) return null;
    const cost = chosen.length === 1 && chosen[0].manaCost
      ? chosen[0].manaCost : this.castFaceView(card, encoded).manaCost;
    return cost?.includes('{X}') ? cost : null;
  }

  /**
   * The largest X the player could pay for {@code cost}: the mana they have, counting their untapped sources for a
   * cast from hand, less the cost's other symbols and any commander tax.
   */
  private affordableX(cost: string, zoneCast: boolean): number {
    let base = 0;
    for (const symbol of cost.replace(/\{X\}/g, '').match(/\{([^}]+)\}/g) ?? []) {
      const amount = parseInt(symbol.slice(1, -1));
      base += isNaN(amount) ? 1 : amount;
    }
    const available = zoneCast ? this.totalManaFn() : Math.max(this.totalManaFn(), this.potentialTotalManaFn());
    const tax = this.pendingCommandCardId ? (this.gameSignal()?.commander?.tax[this.pendingCommandCardId] ?? 0) : 0;
    return Math.max(0, available - base - tax);
  }

  /** Goes on with a modal spell cast once its modes, and the X it announces, are chosen: its targets, then the cast. */
  private continueModalCast(modalCast: PendingModalCast): void {
    const { cardIndex, cardName, card, zoneCard, encoded, chosen } = modalCast;
    if (chosen.some(o => o.needsSpellTarget)) {
      // Works for zone plays too: selectSpellTarget sends via sendPlayCardMessage,
      // which attaches the pending fromExileCardId/fromLibraryTop flags.
      this.targetingSpell = true;
      this.targetingSpellCardIndex = cardIndex;
      this.targetingSpellCardName = cardName;
      this.pendingAbilityXValue = encoded;
      this.spellTargetCount = Math.max(...chosen.map(o => o.targetCount));
      this.spellTargetSelectedIds = [];
      return;
    }
    if (chosen.some(o => o.needsTarget)) {
      this.pendingModalTargeting = true;
      if (zoneCard) {
        // Zone plays can't use VALID_TARGETS_REQUEST (it only knows hand cards)
        this.pendingZoneCard = null;
        this.enterZoneTargeting(zoneCard, encoded);
        return;
      }
      this.targetingCardIndex = cardIndex;
      this.targetingCardName = cardName;
      this.targetingForAbility = false;
      this.targetingAbilityIndex = -1;
      this.pendingAbilityXValue = encoded;
      this.pendingConvokeCard = card?.hasConvoke ? card : null;
      this.sendValidTargetsRequest(cardIndex, null, null, [], encoded);
      return;
    }
    if (!zoneCard && card?.hasConvoke) {
      this.pendingAbilityXValue = encoded;
      this.pendingConvokeCard = card;
      this.pendingMultiTargetIds = [];
      this.enterConvokeMode(cardIndex, card);
      return;
    }
    this.sendPlayCardMessage(cardIndex, null, { xValue: encoded });
  }

  /** "Choose up to one" — decline to pick any mode (engine encodes the skip as -1). */
  skipModes(): void {
    if (!this.choosingMode || !this.modeOptional) return;
    const cardIndex = this.modeCardIndex;
    this.resetModeState();
    this.sendPlayCardMessage(cardIndex, null, { xValue: -1 });
  }

  cancelModes(): void {
    this.pendingModalXValue = null;
    this.pendingCastFace = null;
    this.pendingCommandCardId = null;
    this.pendingHandAdventure = false;
    this.pendingHandOwnerId = null;
    this.resetModeState();
    this.pendingPhyrexianLifeCount = null;
    this.pendingKicked = false;
    this.pendingBuyback = false;
    this.pendingFromExileCardId = null;
    this.pendingFromExileFlashforward = false;
    this.pendingFromExileAdventure = false;
    this.pendingFromLibraryTop = false;
    this.pendingLibraryTopAdventure = false;
    this.pendingLibraryTopOwnerId = null;
    this.pendingZoneCard = null;
    this.pendingExileCounterCostPermanentIds = [];
  }

  private resetModeState(): void {
    this.choosingMode = false;
    this.choosingCastFace = false;
    this.modeCardIndex = -1;
    this.modeCardName = '';
    this.modeOptions = [];
    this.modeChoicesRequired = 1;
    this.modeChoicesMax = 1;
    this.modeOptional = false;
    this.modeModesMayRepeat = false;
    this.modeChoicesEqualX = false;
    this.modeSelectedIndices = [];
    this.modeFromOwnHand = true;
    this.modeForAbility = false;
    this.modeAbilityPermanentIndex = -1;
    this.modeAbilityIndex = -1;
  }

  startFlashbackTargeting(graveyardIndex: number, card: Card): void {
    this.pendingFlashback = true;
    this.planGraveyardCastSteps(graveyardIndex, card);
    if (card.graveyardCastRequiresPermanentExile) {
      this.selectingGraveyardCastExilePermanent = true;
      this.graveyardCastExilePermanentCardIndex = graveyardIndex;
      this.graveyardCastExilePermanentCardName = card.name;
      return;
    }
    if (this.openNextGraveyardCastStep(graveyardIndex, card)) {
      return;
    }
    if (card.hasHarmonize) {
      this.startHarmonizeSelection(graveyardIndex, card);
      return;
    }
    this.continueFlashbackPlay(graveyardIndex, card);
  }

  /**
   * Plans the graveyard-exile and discard prompts of a cast of {@code card} from the graveyard: one prompt for each
   * EXILE_FROM_GRAVEYARD or DISCARD part of the permission the cast uses that asks for a fixed number of objects, each
   * naming its own part's key. A card whose permission lists no such cost gets one prompt from its exile or discard
   * count, for the permission's one part that does it, else the one part of the card's own additional costs that
   * does; with neither there is no part to pay and no prompt.
   */
  private planGraveyardCastSteps(graveyardIndex: number, card: Card): void {
    const parts = this.pendingPermissionParts(graveyardIndex);
    const ownParts = partsOf(card.costParts, 'ADDITIONAL');
    const steps = (action: CostAction) => parts
      .filter(part => part.action === action && part.count > 0)
      .map(part => ({ key: part.key, count: part.count, prompt: part.label }));
    const fallback = (action: CostAction) => partFor(parts, action) ?? partFor(ownParts, action);
    this.graveyardCastExileSteps = steps('EXILE_FROM_GRAVEYARD');
    const exileCount = card.graveyardCastExileCount ?? 0;
    const exilePart = fallback('EXILE_FROM_GRAVEYARD');
    if (this.graveyardCastExileSteps.length === 0 && exileCount > 0 && exilePart) {
      this.graveyardCastExileSteps = [{
        key: exilePart.key,
        count: exileCount,
        prompt: `Exile ${exileCount} ${card.graveyardCastExileLabel ?? 'other cards'}`
      }];
    }
    this.graveyardCastDiscardSteps = steps('DISCARD');
    const discardPart = fallback('DISCARD');
    if (this.graveyardCastDiscardSteps.length === 0 && card.graveyardCastRequiresDiscard && discardPart) {
      const discardCount = card.graveyardCastDiscardCount ?? 1;
      this.graveyardCastDiscardSteps = [{
        key: discardPart.key,
        count: discardCount,
        prompt: `Discard ${discardCount} card${discardCount === 1 ? '' : 's'}`
      }];
    }
  }

  /** Opens the next planned graveyard-exile prompt, else the next discard prompt; false when none is left. */
  private openNextGraveyardCastStep(graveyardIndex: number, card: Card): boolean {
    const exile = this.graveyardCastExileSteps.shift();
    if (exile) {
      this.selectingGraveyardCastExile = true;
      this.graveyardCastExileCardIndex = graveyardIndex;
      this.graveyardCastExileCardName = card.name;
      this.graveyardCastExileCount = exile.count;
      this.graveyardCastExilePrompt = exile.prompt;
      this.graveyardCastExileKey = exile.key;
      this.graveyardCastExileSelectedIndices.set([]);
      return true;
    }
    const discard = this.graveyardCastDiscardSteps.shift();
    if (discard) {
      this.selectingGraveyardCastDiscard = true;
      this.graveyardCastDiscardCardIndex = graveyardIndex;
      this.graveyardCastDiscardCardName = card.name;
      this.graveyardCastDiscardCount = discard.count;
      this.graveyardCastDiscardPrompt = discard.prompt;
      this.graveyardCastDiscardKey = discard.key;
      this.graveyardCastDiscardSelected = [];
      return true;
    }
    return false;
  }

  /** Goes on with a graveyard cast once a prompt is done: the next planned prompt, harmonize, targets, or sending. */
  private continueGraveyardCastAfterStep(graveyardIndex: number, card: Card): void {
    if (this.openNextGraveyardCastStep(graveyardIndex, card)) {
      return;
    }
    if (card.hasHarmonize) {
      this.startHarmonizeSelection(graveyardIndex, card);
    } else if (card.needsTarget || card.additionalBeholdFlashbackOnly) {
      this.continueFlashbackPlay(graveyardIndex, card);
    } else {
      this.sendPlayCardMessage(graveyardIndex, null);
    }
  }

  /** Drops every planned, open and finished graveyard-exile and discard prompt of a graveyard cast. */
  private clearGraveyardCastSteps(): void {
    this.graveyardCastExileSteps = [];
    this.graveyardCastDiscardSteps = [];
    this.graveyardCastExileKey = null;
    this.graveyardCastDiscardKey = null;
    this.graveyardCastExileTaken = [];
    this.graveyardCastExilePrompt = '';
    this.graveyardCastDiscardPrompt = '';
    this.graveyardCastDiscardSelected = [];
    this.pendingGraveyardCastExiles = [];
    this.pendingGraveyardCastDiscards = [];
  }

  private graveyardCardOfCast(graveyardIndex: number): Card | undefined {
    const game = this.gameSignal();
    const playerIndex = game?.playerIds.indexOf(this.websocketService.currentUser?.userId ?? '') ?? -1;
    return playerIndex >= 0 ? game?.graveyards[playerIndex]?.[graveyardIndex] : undefined;
  }

  selectGraveyardCastExilePermanent(permanentId: string): void {
    if (!this.selectingGraveyardCastExilePermanent) return;
    const graveyardIndex = this.graveyardCastExilePermanentCardIndex;
    const card = this.graveyardCardOfCast(graveyardIndex);
    if (!card) return;
    this.pendingGraveyardCastExilePermanentId = permanentId;
    this.selectingGraveyardCastExilePermanent = false;
    this.graveyardCastExilePermanentCardIndex = -1;
    this.graveyardCastExilePermanentCardName = '';
    this.continueGraveyardCastAfterStep(graveyardIndex, card);
  }

  cancelGraveyardCastExilePermanent(): void {
    this.pendingCommandCardId = null;
    this.pendingHandAdventure = false;
    this.pendingHandOwnerId = null;
    this.selectingGraveyardCastExilePermanent = false;
    this.graveyardCastExilePermanentCardIndex = -1;
    this.graveyardCastExilePermanentCardName = '';
    this.pendingGraveyardCastExilePermanentId = null;
    this.clearGraveyardCastSteps();
    this.pendingFlashback = false;
  }

  toggleGraveyardCastExile(index: number): void {
    if (!this.selectingGraveyardCastExile || index === this.graveyardCastExileCardIndex
      || this.graveyardCastExileTaken.includes(index)) return;
    const selected = this.graveyardCastExileSelectedIndices();
    if (selected.includes(index)) {
      this.graveyardCastExileSelectedIndices.set(selected.filter(i => i !== index));
    } else if (selected.length < this.graveyardCastExileCount) {
      this.graveyardCastExileSelectedIndices.set([...selected, index]);
    }
  }

  isGraveyardCastExileSelected(index: number): boolean {
    return this.selectingGraveyardCastExile && this.graveyardCastExileSelectedIndices().includes(index);
  }

  confirmGraveyardCastExile(): void {
    if (!this.selectingGraveyardCastExile || this.graveyardCastExileKey == null
        || this.graveyardCastExileSelectedIndices().length !== this.graveyardCastExileCount) return;
    const graveyardIndex = this.graveyardCastExileCardIndex;
    const card = this.graveyardCardOfCast(graveyardIndex);
    if (!card) return;
    const selected = this.graveyardCastExileSelectedIndices();
    // Graveyard cast requests use indices after the spell itself is removed. The selection UI
    // displays the original graveyard, so shift choices that were below the spell down by one.
    this.pendingGraveyardCastExiles.push({
      key: this.graveyardCastExileKey,
      indices: selected.map(index => index > graveyardIndex ? index - 1 : index)
    });
    this.graveyardCastExileTaken = [...this.graveyardCastExileTaken, ...selected];
    this.selectingGraveyardCastExile = false;
    this.graveyardCastExileCardIndex = -1;
    this.graveyardCastExileCardName = '';
    this.graveyardCastExileCount = 0;
    this.graveyardCastExilePrompt = '';
    this.graveyardCastExileKey = null;
    this.graveyardCastExileSelectedIndices.set([]);
    this.continueGraveyardCastAfterStep(graveyardIndex, card);
  }

  cancelGraveyardCastExile(): void {
    this.pendingCommandCardId = null;
    this.pendingHandAdventure = false;
    this.pendingHandOwnerId = null;
    this.selectingGraveyardCastExile = false;
    this.graveyardCastExileCardIndex = -1;
    this.graveyardCastExileCardName = '';
    this.graveyardCastExileCount = 0;
    this.graveyardCastExileSelectedIndices.set([]);
    this.clearGraveyardCastSteps();
    this.pendingGraveyardCastExilePermanentId = null;
    this.pendingFlashback = false;
  }

  selectGraveyardCastDiscardHandCard(handIndex: number): void {
    if (!this.selectingGraveyardCastDiscard) return;
    const graveyardIndex = this.graveyardCastDiscardCardIndex;
    const card = this.graveyardCardOfCast(graveyardIndex);
    if (!card) return;
    const taken = this.pendingGraveyardCastDiscards.flatMap(discard => discard.indices);
    if (this.graveyardCastDiscardSelected.includes(handIndex) || taken.includes(handIndex)) return;
    this.graveyardCastDiscardSelected = [...this.graveyardCastDiscardSelected, handIndex];
    if (this.graveyardCastDiscardSelected.length < this.graveyardCastDiscardCount) {
      return;
    }
    if (this.graveyardCastDiscardKey != null) {
      this.pendingGraveyardCastDiscards.push({
        key: this.graveyardCastDiscardKey, indices: this.graveyardCastDiscardSelected
      });
    }
    this.graveyardCastDiscardSelected = [];
    this.graveyardCastDiscardKey = null;
    this.graveyardCastDiscardPrompt = '';
    this.selectingGraveyardCastDiscard = false;
    this.graveyardCastDiscardCardIndex = -1;
    this.graveyardCastDiscardCardName = '';
    this.graveyardCastDiscardCount = 0;
    this.continueGraveyardCastAfterStep(graveyardIndex, card);
  }

  cancelGraveyardCastDiscard(): void {
    this.pendingCommandCardId = null;
    this.pendingHandAdventure = false;
    this.pendingHandOwnerId = null;
    this.selectingGraveyardCastDiscard = false;
    this.graveyardCastDiscardCardIndex = -1;
    this.graveyardCastDiscardCardName = '';
    this.graveyardCastDiscardCount = 0;
    this.clearGraveyardCastSteps();
    this.pendingGraveyardCastExilePermanentId = null;
    this.pendingFlashback = false;
  }

  private continueFlashbackPlay(graveyardIndex: number, card: Card): void {
    if (card.additionalBeholdSubtype && card.additionalBeholdFlashbackOnly
        && this.pendingBeholdPermanentId == null && this.pendingBeholdHandCardIndex == null
        && this.pendingBeholdPermanentIds.length === 0 && this.pendingBeholdHandCardIndices.length === 0) {
      this.beginBeholdSelection(card, graveyardIndex, true);
      return;
    }
    this.targetingCardIndex = graveyardIndex;
    this.targetingCardName = card.name;
    this.targetingForAbility = false;
    this.targetingAbilityIndex = -1;
    this.pendingAbilityXValue = null;
    this.pendingConvokeCard = null;
    this.targetingPrompt = 'Choose a target for ' + card.name + ' (flashback).';
    if (card.id) {
      // The server names the targets of the graveyard card, graveyard cards among them (CR 601.2c)
      this.pendingZoneTargetCardId = card.id;
      this.sendValidTargetsRequest(graveyardIndex, null, null);
      return;
    }
    this.selectingTarget = true;
    this.pendingTargetRequest = false;
    // Accept all permanents as potential targets — backend validates on cast
    const allIds = new Set<string>();
    const myBf = this.myBattlefieldFn();
    const opBf = this.opponentBattlefieldFn();
    for (const p of myBf) allIds.add(p.id);
    for (const p of opBf) allIds.add(p.id);
    this.validTargetIds.set(allIds);
    this.validTargetPlayerIds.set(new Set());
  }

  startHarmonizeSelection(graveyardIndex: number, card: Card): void {
    this.pendingFlashback = true;
    this.harmonizing = true;
    this.harmonizeCardIndex = graveyardIndex;
    this.harmonizeCardName = card.name;
    this.harmonizeSelectedPermanentId.set(null);
    this.pendingHarmonizeCard = card;
  }

  toggleHarmonizeCreature(permanentId: string): void {
    if (!this.harmonizing) return;
    this.harmonizeSelectedPermanentId.set(
      this.harmonizeSelectedPermanentId() === permanentId ? null : permanentId);
  }

  isHarmonizeSelected(permanentId: string): boolean {
    return this.harmonizeSelectedPermanentId() === permanentId;
  }

  confirmHarmonize(): void {
    if (!this.harmonizing) return;
    const card = this.pendingHarmonizeCard;
    const cardIndex = this.harmonizeCardIndex;
    this.pendingHarmonizePermanentId = this.harmonizeSelectedPermanentId();
    this.clearHarmonizeState();
    if (card?.needsTarget) {
      this.continueFlashbackPlay(cardIndex, card);
    } else {
      this.sendPlayCardMessage(cardIndex, null);
    }
  }

  skipHarmonize(): void {
    if (!this.harmonizing) return;
    const card = this.pendingHarmonizeCard;
    const cardIndex = this.harmonizeCardIndex;
    this.pendingHarmonizePermanentId = null;
    this.clearHarmonizeState();
    if (card?.needsTarget) {
      this.continueFlashbackPlay(cardIndex, card);
    } else {
      this.sendPlayCardMessage(cardIndex, null);
    }
  }

  cancelHarmonize(): void {
    this.pendingCommandCardId = null;
    this.pendingHandAdventure = false;
    this.pendingHandOwnerId = null;
    if (!this.harmonizing) return;
    this.clearHarmonizeState();
    this.pendingFlashback = false;
    this.pendingHarmonizePermanentId = null;
  }

  private clearHarmonizeState(): void {
    this.harmonizing = false;
    this.harmonizeCardIndex = -1;
    this.harmonizeCardName = '';
    this.harmonizeSelectedPermanentId.set(null);
    this.pendingHarmonizeCard = null;
  }

  // ========== Casting from exile / top of library ==========

  /** Cast a card the server marked playable from exile or outside the game (impulse draw, prepare
      spells, ExileCast cards, Wish). The PLAY_CARD message identifies the card by
      fromExileCardId, so its cardIndex is unused and sent as 0. */
  private pendingCommandCardId: string | null = null;
  /** The card a pending cast from exile or the top of a library is of, which castingCard can't find by index. */
  private pendingZoneCastCardId: string | null = null;
  /** The card cast from exile, a library's top or a graveyard whose targets are being chosen, asked for by its id. */
  private pendingZoneTargetCardId: string | null = null;
  /** The opponent whose revealed hand the pending cast or land play is made from (Sen Triplets). */
  private pendingHandOwnerId: string | null = null;
  private castingCard(index: number): Card | undefined {
    const card = this.castSourceCard(index);
    if (this.pendingHandAdventure === 'granted' && card?.grantedAdventure) return card.grantedAdventure;
    return this.pendingHandAdventure && card?.adventure ? card.adventure : card;
  }
  /** The card at {@code index} of the zone the cast being built is from, whichever face of it is cast. */
  private castSourceCard(index: number): Card | undefined {
    const game = this.gameSignal();
    if (this.pendingHandOwnerId) {
      return game?.opponentHand[index];
    }
    if (this.pendingCommandCardId) {
      return Object.values(game?.commander?.commandZones ?? {}).flat().find(card => card.id === this.pendingCommandCardId);
    }
    return game?.hand?.[index];
  }
  /** The id of the card the cast being built is of, whichever zone it is cast from. */
  private castCardId(index: number): string | null {
    return this.pendingZoneCastCardId ?? this.castingCard(index)?.id ?? null;
  }
  private sendMessage(message: any): void {
    if (this.pendingCommandCardId && (message.type === MessageType.PLAY_CARD || message.type === MessageType.VALID_TARGETS_REQUEST)) {
      message.commandCardId = this.pendingCommandCardId;
      if (message.type === MessageType.PLAY_CARD) this.pendingCommandCardId = null;
    }
    if (this.pendingHandOwnerId && (message.type === MessageType.PLAY_CARD || message.type === MessageType.VALID_TARGETS_REQUEST)) {
      message.handOwnerId = this.pendingHandOwnerId;
      if (message.type === MessageType.PLAY_CARD) this.pendingHandOwnerId = null;
    }
    if (this.pendingHandAdventure && message.type === MessageType.VALID_TARGETS_REQUEST
        && message.cardIndex != null && message.permanentIndex == null) {
      message.adventure = true;
    }
    if (this.pendingHandAdventure && message.type === MessageType.PLAY_CARD) {
      message.adventure = true;
      if (this.pendingHandAdventure === 'granted') message.grantedAdventure = true;
      this.pendingHandAdventure = false;
    }
    if (this.pendingAlternativeCostId && message.type === MessageType.PLAY_CARD) {
      message.alternativeCostId = this.pendingAlternativeCostId;
      this.pendingAlternativeCostId = null;
    }
    if (message.type === MessageType.PLAY_CARD) {
      this.freeCastAnsweredFor = null;
      this.pendingFreeCast = false;
    }
    if (this.pendingCastPermissionId && message.type === MessageType.PLAY_CARD && message.flashback) {
      message.castPermissionId = this.pendingCastPermissionId;
      this.pendingCastPermissionId = null;
    }
    if (message.type === MessageType.PLAY_CARD) {
      this.pendingZonePermissionParts = [];
      this.pendingZoneOwnCostParts = [];
    }
    if (message.type === MessageType.PLAY_CARD) {
      if (this.pendingRepeatedAdditionalCosts.length > 0) {
        message.repeatedAdditionalCosts = this.pendingRepeatedAdditionalCosts;
      }
      if (this.pendingOptionalCostObjects) {
        this.addOptionalCostObjectsToMsg(message, this.pendingOptionalCostObjects);
        this.pendingOptionalCostObjects = null;
      }
      this.pendingRepeatedAdditionalCosts = [];
      this.repeatedCostsAnnouncedFor = null;
      this.optionalCostObjectsAskedFor = null;
    }
    this.websocketService.send(message);
  }

  /**
   * The PERMISSION parts the server lists for the permission the cast being sent uses: for a cast from the caster's
   * graveyard (the card at {@code cardIndex}), those of the permission it names among the card's ways to be cast, or
   * the card's own when only one way applies; for a cast from exile or a library's top, those of the card it casts;
   * none for a cast from hand.
   */
  private pendingPermissionParts(cardIndex: number): CostPartView[] {
    if (this.pendingFlashback) {
      const game = this.gameSignal();
      const playerIndex = game?.playerIds.indexOf(this.websocketService.currentUser?.userId ?? '') ?? -1;
      const card = playerIndex >= 0 ? game?.graveyards?.[playerIndex]?.[cardIndex] : undefined;
      const named = card?.castPermissions?.find(permission => permission.id === this.pendingCastPermissionId);
      return permissionParts(named ? named.parts : card?.costParts);
    }
    return this.pendingFromLibraryTop || this.pendingFromExileCardId != null ? this.pendingZonePermissionParts : [];
  }

  /**
   * The ADDITIONAL parts the server lists for the spell's own additional costs, of the card the cast being sent is of:
   * the card at {@code cardIndex} of the caster's graveyard for a graveyard cast, the card of a cast from exile or a
   * library's top, else the card at {@code cardIndex} of the zone a hand cast is from, as the face cast.
   */
  private pendingOwnCostParts(cardIndex: number): CostPartView[] {
    if (this.pendingFlashback) {
      return partsOf(this.graveyardCardOfCast(cardIndex)?.costParts, 'ADDITIONAL');
    }
    if (this.pendingFromLibraryTop || this.pendingFromExileCardId != null) {
      return this.pendingZoneOwnCostParts;
    }
    return partsOf(this.castingCard(cardIndex)?.costParts, 'ADDITIONAL');
  }

  /**
   * Offers the ways {@code card} in the graveyard can be cast; once the player names one, {@code continueCast} goes
   * on with the cast, which is sent naming it.
   */
  startCastPermissionChoice(card: Card, continueCast: () => void): void {
    this.pendingCastPermissionId = null;
    this.castPermissionOptions = card.castPermissions ?? [];
    this.castPermissionCardName = card.name;
    this.castPermissionContinuation = continueCast;
  }

  chooseCastPermission(option: CastPermissionView): void {
    const continueCast = this.castPermissionContinuation;
    this.cancelCastPermissionChoice();
    this.pendingCastPermissionId = option.id;
    continueCast?.();
  }

  cancelCastPermissionChoice(): void {
    this.castPermissionOptions = [];
    this.castPermissionCardName = '';
    this.castPermissionContinuation = null;
  }

  /** Casts the graveyard card at {@code graveyardIndex} with nothing more to choose. */
  playFromGraveyard(graveyardIndex: number): void {
    const msg: PlayCardMessage = { type: MessageType.PLAY_CARD, cardIndex: graveyardIndex, targetId: null, flashback: true };
    this.addPendingKickedToMsg(msg);
    this.sendMessage(msg);
  }
  startCommanderPlay(card: Card): void {
    if (!card.id) return;
    this.pendingCommandCardId = card.id;
    this.pendingHandOwnerId = null;
    this.pendingFromExileCardId = null;
    this.pendingFromExileFlashforward = false;
    this.pendingFromExileAdventure = false;
    this.pendingFromLibraryTop = false;
    this.pendingLibraryTopAdventure = false;
    this.pendingLibraryTopOwnerId = null;
    this.playCard(0, () => true);
  }
  /** Play the card at {@code index} of the revealed hand of {@code ownerId} (Sen Triplets). */
  startOpponentHandPlay(index: number, ownerId: string): void {
    this.pendingCommandCardId = null;
    this.pendingHandAdventure = false;
    this.pendingFromExileCardId = null;
    this.pendingFromExileFlashforward = false;
    this.pendingFromExileAdventure = false;
    this.pendingFromLibraryTop = false;
    this.pendingLibraryTopAdventure = false;
    this.pendingLibraryTopOwnerId = null;
    this.pendingHandOwnerId = ownerId;
    this.playCard(index, () => true);
  }
  startExilePlay(card: Card): void {
    this.pendingCommandCardId = null;
    this.pendingHandAdventure = false;
    this.pendingHandOwnerId = null;
    if (!card.id) return;
    this.pendingFromExileCardId = card.id;
    this.pendingZoneCastCardId = card.id;
    this.pendingFromExileFlashforward = card.hasFlashforward === true;
    this.pendingFromExileAdventure = card.castAsAdventure === true;
    this.pendingFromLibraryTop = false;
    this.pendingLibraryTopAdventure = false;
    this.pendingLibraryTopOwnerId = null;
    this.beginZoneCast(card);
  }

  /** Cast the top card of the library (AllowCastFromTopOfLibraryEffect). */
  startLibraryTopPlay(card: Card): void {
    this.pendingCommandCardId = null;
    this.pendingHandAdventure = false;
    this.pendingHandOwnerId = null;
    this.pendingFromExileCardId = null;
    this.pendingFromExileFlashforward = false;
    this.pendingFromExileAdventure = false;
    this.pendingFromLibraryTop = true;
    this.pendingLibraryTopAdventure = card.castAsAdventure === true;
    this.pendingLibraryTopOwnerId = card.libraryOwnerId ?? null;
    this.pendingZoneCastCardId = card.id ?? null;
    this.beginZoneCast(card);
  }

  /** Starts a cast from exile or the top of a library: a modal double-faced card's face first, whose kicker and free
      cast are that face's (CR 712.8c), then its optional costs and the rest of the cast. */
  private beginZoneCast(card: Card): void {
    this.pendingZonePermissionParts = permissionParts(card.costParts);
    this.pendingZoneOwnCostParts = partsOf(card.costParts, 'ADDITIONAL');
    if (card.modalDoubleFaced && (card.modalOptions?.length ?? 0) > 0) {
      this.pendingCastFace = null;
      this.openZoneModePicker(card);
      this.choosingCastFace = true;
      return;
    }
    this.announceOptionalCosts(card, () => this.continueZonePlay(card));
  }

  /** Opens the mode picker for a card cast from exile or the top of a library. */
  private openZoneModePicker(card: Card): void {
    this.pendingZoneCard = card;
    this.choosingMode = true;
    this.modeCardIndex = 0;
    this.modeCardName = card.name;
    this.modeOptions = card.modalOptions ?? [];
    this.modeChoicesRequired = card.modalChoicesRequired;
    this.modeChoicesMax = card.modalChoicesMax > 0 ? card.modalChoicesMax : card.modalChoicesRequired;
    this.modeOptional = card.modalOptional;
    this.modeModesMayRepeat = card.modalModesMayRepeat === true;
    this.modeChoicesEqualX = card.modalChoicesEqualX === true;
    this.modeSelectedIndices = [];
    this.modeFromOwnHand = false;
  }

  private continueZonePlay(card: Card): void {
    if (this.offerFreeCast(card, () => this.continueZonePlay(card))) return;
    // "[A] or [B]" additional cost — announced whatever zone the spell is cast from (CR 601.2b, 601.2f)
    if ((this.castFaceView(card).additionalCostAlternatives?.length ?? 0) > 0
        && this.pendingCostAlternative?.cardId !== (card.id ?? null)) {
      this.beginCostAlternativeChoice(card, 0, () => this.continueZonePlay(card));
      return;
    }
    if ((card.exileCastCounterCost ?? 0) > 0
        && !this.selectingExileCounterCost
        && this.pendingExileCounterCostPermanentIds.length === 0) {
      this.pendingZoneCard = card;
      this.selectingExileCounterCost = true;
      this.exileCounterCostCardName = card.name;
      this.exileCounterCostRequired = card.exileCastCounterCost;
      this.exileCounterCostSelectedIds.set([]);
      return;
    }
    // Modal ("choose one/two") spell — pick mode(s) before anything else; a modal double-faced card's face was
    // picked before its costs
    if (card.modalChoicesMax > 0 && card.modalOptions && card.modalOptions.length > 0) {
      const face = this.pendingCastFace;
      if (card.modalDoubleFaced && face != null) {
        this.pendingCastFace = null;
        this.pendingModalXValue = null;
        this.pendingZoneCard = card;
        this.continueChosenModes({ cardIndex: 0, cardName: card.name, card, zoneCard: card,
          encoded: face, chosen: [card.modalOptions[face]] });
        return;
      }
      this.openZoneModePicker(card);
      return;
    }

    if (card.requiresXValue === true) {
      this.pendingZoneCard = card;
      this.choosingXValue = true;
      this.xValueCardIndex = 0;
      this.xValueCardName = card.name;
      this.xValueInput = card.xValueMin ?? 0;
      this.xValueMaximum = card.xValueMax ?? 0;
      return;
    }

    const hasXCost = (card.manaCost?.includes('{X}') ?? false) && !this.pendingFreeCast;
    if (hasXCost) {
      const baseCost = (card.manaCost ?? '').replace('{X}', '');
      let base = 0;
      const matches = baseCost.match(/\{([^}]+)\}/g) || [];
      for (const m of matches) {
        const inner = m.slice(1, -1);
        const num = parseInt(inner);
        base += isNaN(num) ? 1 : num;
      }
      this.pendingZoneCard = card;
      this.choosingXValue = true;
      this.xValueCardIndex = 0;
      this.xValueCardName = card.name;
      this.xValueInput = 0;
      this.xValueMaximum = this.totalManaFn() - base;
      return;
    }
    if (card.needsSpellTarget) {
      this.targetingSpell = true;
      this.targetingSpellCardIndex = 0;
      this.targetingSpellCardName = card.name;
      return;
    }
    if (card.needsTarget) {
      this.enterZoneTargeting(card, null);
      return;
    }
    this.sendPlayCardMessage(0, null);
  }

  /** Asks the server for the targets of a card cast from exile or the top of a library, named by its id, so graveyard
      cards are offered too (CR 601.2c); a commander is asked for by its command-zone id. */
  private enterZoneTargeting(card: Card, xValue: number | null): void {
    this.targetingCardIndex = 0;
    this.targetingCardName = card.name;
    this.targetingForAbility = false;
    this.targetingAbilityIndex = -1;
    this.pendingAbilityXValue = xValue;
    this.pendingConvokeCard = null;
    this.targetingPrompt = 'Choose a target for ' + card.name + '.';
    if (!this.pendingCommandCardId && card.id) {
      this.pendingZoneTargetCardId = card.id;
      this.sendValidTargetsRequest(0, null, null, [], xValue);
      return;
    }
    this.selectingTarget = true;
    const allIds = new Set<string>();
    for (const p of this.myBattlefieldFn()) allIds.add(p.id);
    for (const p of this.opponentBattlefieldFn()) allIds.add(p.id);
    this.validTargetIds.set(allIds);
    const g = this.gameSignal();
    this.validTargetPlayerIds.set(new Set(g?.playerIds ?? []));
    if (this.pendingCommandCardId) this.sendValidTargetsRequest(0, null, null, [], xValue);
    this.targetingPrompt = 'Choose a target for ' + card.name + '.';
  }

  private enterBestowTargeting(card: Card, cardIndex: number): void {
    this.selectingTarget = true;
    this.targetingCardIndex = cardIndex;
    this.targetingCardName = card.name;
    this.targetingForAbility = false;
    this.targetingAbilityIndex = -1;
    this.pendingAbilityXValue = null;
    this.pendingConvokeCard = null;
    const creatureIds = new Set<string>();
    for (const p of this.myBattlefieldFn()) {
      if (isPermanentCreature(p)) creatureIds.add(p.id);
    }
    for (const p of this.opponentBattlefieldFn()) {
      if (isPermanentCreature(p)) creatureIds.add(p.id);
    }
    this.validTargetIds.set(creatureIds);
    this.validTargetPlayerIds.set(new Set());
    this.targetingPrompt = 'Choose a creature for ' + card.name + ' to enchant.';
  }

  /** Sends the cast of the card at {@code cardIndex} with every choice made for it. {@code holdForPayment}: a plain
      hand cast whose cost the pool doesn't cover yet is held back while the player taps mana sources. */
  private sendPlayCardMessage(cardIndex: number, targetId: string | null, extra?: Partial<PlayCardMessage>,
                              holdForPayment = true): void {
    const msg: PlayCardMessage = {
      type: MessageType.PLAY_CARD,
      cardIndex,
      targetId
    };
    const costAlternative = this.takePendingCostAlternative(cardIndex);
    const permission = this.pendingPermissionParts(cardIndex);
    // The spell's own additional costs, each under its ADDITIONAL key; a side of an "[A] or [B]" one is named only
    // through the alternative the player picks for it
    const ownParts = this.pendingOwnCostParts(cardIndex).filter(part => (part.key.alternative ?? -1) < 0);
    // The one part of the spell's own costs that does one of `actions`, the first action that has one
    const ownCost = (...actions: CostAction[]): CostKey | undefined =>
      actions.map(action => partFor(ownParts, action)).find(part => part != null)?.key;
    // Each object the alternative cost takes is named under the ALTERNATIVE key of the part that takes it
    const alternativeParts = () => this.alternativeCostParts(cardIndex);
    let namesAlternativeObjects = false;
    if (this.pendingAlternateExileHandIndex != null) {
      const alternateHandCardIndices = this.pendingAlternateHandCardDiscards || this.alternateCostDiscardsHandCard
          || this.pendingAlternateExileHandIndices.length === 0
        ? [this.pendingAlternateExileHandIndex, ...this.pendingAlternateHandCardIndices]
        : this.pendingAlternateExileHandIndices;
      spreadCostObjects(msg, alternativeParts(), 'handCardIndices', alternateHandCardIndices);
      namesAlternativeObjects = true;
      if (this.castingCard(cardIndex)?.keywords?.includes('MORPH')) {
        msg.morph = true;
      }
      this.pendingAlternateExileHandIndex = null;
      this.pendingAlternateHandCardIndices = [];
      this.pendingAlternateHandCardDiscards = false;
      this.pendingAlternateExileHandIndices = [];
    }
    // Evidence collected for an alternative cost pays it instead of the mana cost (CR 118.9)
    const collectsEvidence = this.pendingAlternateExileGraveyardIndices.length > 0;
    if (collectsEvidence) {
      spreadCostObjects(msg, alternativeParts(), 'graveyardCardIndices', this.pendingAlternateExileGraveyardIndices);
      this.pendingAlternateExileGraveyardIndices = [];
      namesAlternativeObjects = true;
    }
    if (this.pendingAlternateCostPermanentIds.length > 0) {
      spreadCostObjects(msg, alternativeParts(), 'permanentIds', this.pendingAlternateCostPermanentIds);
      this.pendingAlternateCostPermanentIds = [];
      namesAlternativeObjects = true;
    }
    this.pendingAlternativeCostWithoutX = false;
    for (const discard of this.pendingGraveyardCastDiscards) {
      nameCostObjects(msg, discard.key, 'handCardIndices', discard.indices);
    }
    for (const exile of this.pendingGraveyardCastExiles) {
      nameCostObjects(msg, exile.key, 'graveyardCardIndices', exile.indices);
    }
    this.pendingGraveyardCastDiscards = [];
    this.pendingGraveyardCastExiles = [];
    if (this.pendingGraveyardCastExilePermanentId != null) {
      // The permission's permanent exile, else the spell's own exile or sacrifice of one permanent
      const exileKey = partFor(permission, 'EXILE_PERMANENT')?.key ?? ownCost('EXILE_PERMANENT', 'SACRIFICE');
      if (exileKey) nameCostObjects(msg, exileKey, 'permanentIds', [this.pendingGraveyardCastExilePermanentId]);
      this.pendingGraveyardCastExilePermanentId = null;
    }
    // Every object beheld, one or several, pays the spell's one behold
    const beholdKey = ownCost('BEHOLD');
    const beheldPermanents = this.pendingBeholdPermanentId != null
      ? [this.pendingBeholdPermanentId] : this.pendingBeholdPermanentIds;
    const beheldHandCards = this.pendingBeholdHandCardIndex != null
      ? [this.pendingBeholdHandCardIndex] : this.pendingBeholdHandCardIndices;
    if (beholdKey && beheldPermanents.length > 0) {
      nameCostObjects(msg, beholdKey, 'permanentIds', beheldPermanents);
    }
    if (beholdKey && beheldHandCards.length > 0) {
      nameCostObjects(msg, beholdKey, 'handCardIndices', beheldHandCards);
    }
    this.pendingBeholdPermanentId = null;
    this.pendingBeholdHandCardIndex = null;
    this.pendingBeholdPermanentIds = [];
    this.pendingBeholdHandCardIndices = [];
    if (this.pendingBeholdChosenType != null) {
      msg.beholdCreatureType = this.pendingBeholdChosenType;
      this.pendingBeholdChosenType = null;
    }
    if (this.pendingPhyrexianLifeCount != null) {
      msg.phyrexianLifeCount = this.pendingPhyrexianLifeCount;
    }
    if (this.pendingLifeOrManaLifeKey != null) {
      announceCost(msg, this.pendingLifeOrManaLifeKey);
      this.pendingLifeOrManaLifeKey = null;
    }
    if (this.pendingFlashback) {
      msg.flashback = true;
      this.pendingFlashback = false;
    }
    if (this.pendingHarmonizePermanentId != null) {
      const harmonizeTap = partFor(permission, 'TAP');
      if (harmonizeTap) nameCostObjects(msg, harmonizeTap.key, 'permanentIds', [this.pendingHarmonizePermanentId]);
      this.pendingHarmonizePermanentId = null;
    }
    if (this.pendingCommandCardId != null) {
      msg.commandCardId = this.pendingCommandCardId;
      this.pendingCommandCardId = null;
    this.pendingHandOwnerId = null;
    }
    if (this.pendingFromExileCardId != null) {
      msg.fromExileCardId = this.pendingFromExileCardId;
      if (this.pendingFromExileFlashforward) msg.alternateCost = true;
      if (this.pendingFromExileAdventure) msg.adventure = true;
      this.pendingFromExileCardId = null;
      this.pendingFromExileFlashforward = false;
      this.pendingFromExileAdventure = false;
    }
    if (this.pendingFromLibraryTop) {
      msg.fromLibraryTop = true;
      if (this.pendingLibraryTopAdventure) msg.adventure = true;
      if (this.pendingLibraryTopOwnerId != null) msg.libraryOwnerId = this.pendingLibraryTopOwnerId;
      this.pendingFromLibraryTop = false;
      this.pendingLibraryTopAdventure = false;
      this.pendingLibraryTopOwnerId = null;
    }
    if (this.pendingExileCounterCostPermanentIds.length > 0) {
      const counterPart = partFor(permission, 'REMOVE_COUNTERS');
      if (counterPart) {
        nameCostObjects(msg, counterPart.key, 'permanentIds', this.pendingExileCounterCostPermanentIds);
      }
      this.pendingExileCounterCostPermanentIds = [];
    }
    this.pendingZoneCard = null;
    // A cast pays an alternative cost it names, else the one it is forced onto: its card's only one
    if (this.pendingAlternateCost || (namesAlternativeObjects && this.pendingAlternativeCostId == null
        && msg.fromExileCardId == null)) {
      msg.alternateCost = true;
      this.pendingAlternateCost = false;
    }
    if (this.pendingKicked) {
      msg.kicked = true;
      this.pendingKicked = false;
    }
    if (this.pendingKickerPermanent != null) {
      nameCostObjects(msg, this.pendingKickerPermanent.key, 'permanentIds', this.pendingKickerPermanent.permanentIds);
      this.pendingKickerPermanent = null;
    }
    if (this.pendingBuyback) {
      msg.buyback = true;
      this.pendingBuyback = false;
    }
    if (this.pendingBuybackDiscard != null) {
      nameCostObjects(msg, this.pendingBuybackDiscard.key, 'handCardIndices', this.pendingBuybackDiscard.handCardIndices);
      this.pendingBuybackDiscard = null;
    }
    if (this.pendingBuybackSacrifice != null) {
      nameCostObjects(msg, this.pendingBuybackSacrifice.key, 'permanentIds', this.pendingBuybackSacrifice.permanentIds);
      this.pendingBuybackSacrifice = null;
    }
    if (this.pendingAdditionalSacrificePermanentId != null) {
      const sacrificeKey = ownCost('SACRIFICE');
      if (sacrificeKey) nameCostObjects(msg, sacrificeKey, 'permanentIds', [this.pendingAdditionalSacrificePermanentId]);
      this.pendingAdditionalSacrificePermanentId = null;
    }
    if (this.pendingModalXValue != null) {
      msg.modalXValue = this.pendingModalXValue;
      this.pendingModalXValue = null;
    }
    if (costAlternative) {
      this.addCostAlternative(msg, costAlternative);
    }
    if (extra) {
      Object.assign(msg, extra);
    }
    this.addPendingCastFaceToMsg(msg);
    this.pendingPhyrexianLifeCount = null;

    // MTGO-style casting: a plain hand cast whose cost the pool doesn't cover yet is
    // held back while the player taps mana sources; it is sent automatically once the
    // pool covers it (see onGameStateUpdate). Zone plays (flashback/exile/library-top)
    // keep the immediate path — the server marked them strictly affordable.
    const isZonePlay = msg.flashback || msg.commandCardId != null || msg.handOwnerId != null
        || msg.fromExileCardId != null || msg.fromLibraryTop
        || ownParts.some(part => part.action === 'DISCARD' && paymentOf(msg, part.key) != null)
        || msg.morph === true || msg.alternateCost === true || namesAlternativeObjects;
    const additionalManaCost = costAlternative?.kind === 'PAY_MANA' ? costAlternative.manaCost : null;
    if (holdForPayment && !isZonePlay && this.beginCastPaymentIfUnaffordable(msg, additionalManaCost)) {
      this.pendingModalTargeting = false;
      return;
    }
    this.sendMessage(msg);
    this.pendingModalTargeting = false;
  }

  // ========== MTGO-style cast payment ==========

  /** The parts of the alternative cost the cast of the card at {@code cardIndex} pays, each under its ALTERNATIVE key:
      those of the alternative cost it names, else those its card view lists for the one it is forced onto. */
  private alternativeCostParts(cardIndex: number): CostPartView[] {
    const card = this.castingCard(cardIndex);
    const named = card?.alternativeCosts?.find(cost => cost.id === this.pendingAlternativeCostId);
    return partsOf(named?.parts ?? card?.costParts, 'ALTERNATIVE');
  }

  /** The "[A] or [B]" alternative announced for the card at {@code cardIndex}, now spent; null when none was. */
  private takePendingCostAlternative(cardIndex: number): PendingCostAlternative | null {
    const pending = this.pendingCostAlternative;
    this.pendingCostAlternative = null;
    const matches = pending != null && pending.cardId === this.castCardId(cardIndex);
    this.pendingZoneCastCardId = null;
    return matches ? pending : null;
  }

  /** Names in {@code msg} the "[A] or [B]" alternative announced for the card at {@code cardIndex}, if any. */
  /** Names the face chosen for a modal double-faced card's cast as the xValue of a cast request that names no mode;
      the face is spent either way. */
  private addPendingCastFaceToMsg(msg: PlayCardMessage): void {
    if (this.pendingCastFace != null && msg.xValue == null) {
      msg.xValue = this.pendingCastFace;
    }
    this.pendingCastFace = null;
  }

  private addPendingCostAlternativeToMsg(msg: PlayCardMessage, cardIndex: number): void {
    const costAlternative = this.takePendingCostAlternative(cardIndex);
    if (costAlternative) {
      this.addCostAlternative(msg, costAlternative);
    }
  }

  /** Announces the chosen alternative of an "[A] or [B]" additional cost in the cast request with a payment keyed to
      its side (CR 601.2b): naming the objects picked for it, or nothing for the life and the mana alternatives. */
  private addCostAlternative(msg: PlayCardMessage, costAlternative: PendingCostAlternative): void {
    const key = costAlternative.key;
    switch (costAlternative.kind) {
      case 'PAY_LIFE':
      case 'PAY_MANA':
        if (key) announceCost(msg, key);
        break;
      case 'DISCARD':
        if (key && costAlternative.handCardIndex != null) {
          nameCostObjects(msg, key, 'handCardIndices', [costAlternative.handCardIndex]);
        }
        break;
      case 'SACRIFICE':
      case 'PUT_COUNTERS':
        if (key && costAlternative.permanentIds[0] != null) {
          nameCostObjects(msg, key, 'permanentIds', [costAlternative.permanentIds[0]]);
        }
        break;
      case 'TAP':
        if (key) nameCostObjects(msg, key, 'permanentIds', costAlternative.permanentIds);
        break;
      case 'EXILE_FROM_GRAVEYARD':
        if (key) nameCostObjects(msg, key, 'graveyardCardIndices', costAlternative.graveyardCardIndices);
        break;
    }
  }

  /** Enters payment mode for the given PLAY_CARD message when its mana cost isn't
      covered by the current pool. Returns true when the message was held back.
      {@code additionalManaCost} is the chosen mana alternative of an "[A] or [B]" additional
      cost, which the server's strict playability doesn't price in. */
  private beginCastPaymentIfUnaffordable(msg: PlayCardMessage, additionalManaCost: string | null = null): boolean {
    const g = this.gameSignal();
    const handCard = g?.hand?.[msg.cardIndex];
    if (!handCard) return false;
    // A modal double-faced card's cast names its face as msg.xValue, and pays that face's costs (CR 712.8c).
    const card = this.castFaceView(handCard, msg.xValue);

    const xSymbols = (card.manaCost?.match(/\{X\}/g) ?? []).length;
    // A modal spell's msg.xValue is its mode encoding, never X: its X is msg.modalXValue, if it
    // announces one. Only a card with {X} in its cost pays X as generic mana, once per {X}.
    const isModal = handCard.modalChoicesMax > 0 && (handCard.modalOptions?.length ?? 0) > 0;
    const announcedX = isModal ? msg.modalXValue : msg.xValue;
    const xGeneric = xSymbols > 0 && typeof announcedX === 'number' && announcedX > 0 ? announcedX * xSymbols : 0;
    // The server's strict playability already prices in every cost modifier for the base
    // cost, so a client-side pool check is only needed for what strict playability doesn't
    // know: the announced X and a confirmed kicker. Checking the base cost here too would
    // strand cost-reduced cards in payment mode.
    let clientCheckedCost: string | null = null;
    // A free cast pays only the optional and additional costs it announces (CR 118.9, 601.2b)
    const manaCost = this.pendingFreeCast ? '' : card.manaCost ?? '';
    if (xGeneric > 0) {
      clientCheckedCost = manaCost;
    }
    if (msg.kicked && card.kickerCost) {
      clientCheckedCost = (clientCheckedCost ?? manaCost) + card.kickerCost;
    }
    if (this.pendingRepeatedAdditionalCosts.length > 0) {
      clientCheckedCost = (clientCheckedCost ?? manaCost) + this.pendingRepeatedAdditionalCosts.join('');
    }
    if (msg.buyback && card.buybackCost && !card.buybackRequiresSacrifice
        && !(card.buybackDiscardCount && card.buybackDiscardCount > 0)) {
      clientCheckedCost = (clientCheckedCost ?? manaCost) + card.buybackCost;
    }
    if (additionalManaCost) {
      clientCheckedCost = (clientCheckedCost ?? manaCost) + additionalManaCost;
    }
    // A cast declining its free cast pays its mana cost, which strict playability (free) doesn't price.
    const namesManaCost = this.pendingAlternativeCostId === MANA_COST_ALTERNATIVE_ID;
    if (namesManaCost && clientCheckedCost == null) {
      clientCheckedCost = card.manaCost ?? '';
    }

    if (this.isStrictlyPlayableFn(msg.cardIndex)
        && (clientCheckedCost == null || this.canPayManaCost(clientCheckedCost, xGeneric))) {
      return false;
    }

    // The held cast keeps the alternative cost it names, so a cancelled payment can't hand it to the next cast.
    if (this.pendingAlternativeCostId) {
      msg.alternativeCostId = this.pendingAlternativeCostId;
      this.pendingAlternativeCostId = null;
    }
    this.payingForCast = true;
    this.pendingCastCardIndex = msg.cardIndex;
    this.pendingCastCardName = handCard.name;
    this.pendingCastCardId = handCard.id ?? null;
    this.pendingCastManaCost = clientCheckedCost;
    this.pendingCastXValue = xGeneric;
    this.pendingCastMessage = msg;
    this.pendingCastAdditionalManaCost = additionalManaCost;
    return true;
  }

  /** Called after every GAME_STATE while paying: sends the held-back cast/activation once
      the pool covers it, or abandons payment mode when the game moved on under us. */
  onGameStateUpdate(): void {
    this.onCastPaymentGameState();
    this.onAbilityPaymentGameState();
  }

  private onCastPaymentGameState(): void {
    if (!this.payingForCast) return;
    const g = this.gameSignal();
    const card = g?.hand?.[this.pendingCastCardIndex];
    const cardChanged = !card || (this.pendingCastCardId != null && card.id !== this.pendingCastCardId);
    if (!g || cardChanged || this.priorityMovedOn) {
      this.clearCastPayment();
      return;
    }
    if (this.isStrictlyPlayableFn(this.pendingCastCardIndex)
        && (this.pendingCastManaCost == null
            || this.canPayManaCost(this.pendingCastManaCost, this.pendingCastXValue))) {
      const msg = this.pendingCastMessage;
      this.clearCastPayment();
      this.sendMessage(msg);
    }
  }

  /**
   * What the held-back message is waiting on, sent alongside every mana source tapped while
   * paying. The server has no payment session of its own, so this is the only way an "add one
   * mana of any colour" prompt can tell which colours would strand the payment and grey out the
   * rest. Advisory only — every colour stays answerable.
   *
   * Kicker and buyback casts send an empty intent: the server prices the card's own cost, so
   * an unmentioned optional cost could grey out a colour the player actually needs. An empty
   * intent leaves all colours enabled but still tells the server the tap is part of a payment,
   * so the source's triggers wait for the spell instead of going on the stack first.
   */
  private paymentIntent(): { handCardIndex?: number; xValue?: number; abilityPermanentId?: string; abilityIndex?: number } | undefined {
    if (this.payingForCast) {
      const msg = this.pendingCastMessage;
      if (this.pendingCastCardIndex < 0 || msg?.kicked || msg?.buyback
          || this.pendingCastAdditionalManaCost) return {};
      return { handCardIndex: this.pendingCastCardIndex, xValue: this.pendingCastXValue };
    }
    if (this.payingForAbility) {
      const abilityIndex = this.pendingActivationMessage?.abilityIndex;
      if (this.pendingActivationPermanentId == null || typeof abilityIndex !== 'number') return {};
      return { abilityPermanentId: this.pendingActivationPermanentId, abilityIndex };
    }
    return undefined;
  }

  /** Cancel button / Esc while paying: drop the pending cast and untap the mana
      sources tapped for it (the server reverts the recorded mana activations). */
  cancelPendingCast(): void {
    this.pendingCommandCardId = null;
    this.pendingHandAdventure = false;
    this.pendingHandOwnerId = null;
    if (!this.payingForCast) return;
    this.clearCastPayment();
    this.sendMessage({ type: MessageType.REVERT_MANA_ACTIVATIONS });
  }

  private clearCastPayment(): void {
    this.payingForCast = false;
    this.pendingCastCardIndex = -1;
    this.pendingCastCardName = '';
    this.pendingCastCardId = null;
    this.pendingCastManaCost = null;
    this.pendingCastXValue = 0;
    this.pendingCastMessage = null;
    this.pendingCastAdditionalManaCost = null;
  }

  // ========== MTGO-style ability activation payment ==========

  /** Sends an ACTIVATE_ABILITY message, or holds it back in payment mode when its mana
      cost isn't covered by the current pool (mirroring sendPlayCardMessage for casts). */
  private sendActivateAbilityMessage(msg: any, sourceId: string | null = this.abilitySourceId): void {
    if (sourceId) {
      msg = { ...msg, sourcePermanentId: sourceId };
    }
    // Read the intent before the call below can start a payment of its own, so a mana ability
    // activated to pay for something is tagged with what it is paying for — not with itself.
    const intent = this.paymentIntent();
    if (this.beginAbilityPaymentIfUnaffordable(msg)) return;
    this.sendMessage(intent ? { ...msg, paymentIntent: intent } : msg);
  }

  /** Enters payment mode for the given ACTIVATE_ABILITY message when its mana cost isn't
      covered by the current pool. Returns true when the message was held back. */
  private beginAbilityPaymentIfUnaffordable(msg: any): boolean {
    // Never stack a second payment on one already in progress — while paying, clicks are
    // restricted to strictly affordable mana production, so this is just a safety net.
    if (this.payingForCast || this.payingForAbility) return false;
    const perm = msg.sourcePermanentId
      ? this.opponentBattlefieldFn().find(p => p.id === msg.sourcePermanentId)
      : this.myBattlefieldFn()[msg.permanentIndex];
    const ability = perm?.card.activatedAbilities?.[msg.abilityIndex];
    // Loyalty and tap/sacrifice-only costs have no mana component to pay for.
    if (!perm || !ability?.manaCost) return false;
    const hasX = ability.manaCost.includes('{X}');
    const xGeneric = hasX && typeof msg.xValue === 'number' && msg.xValue > 0 ? msg.xValue : 0;
    if (this.canPayManaCost(ability.manaCost, xGeneric)) return false;

    this.payingForAbility = true;
    this.pendingActivationSourceName = perm.card.name;
    this.pendingActivationPermanentId = perm.id;
    this.pendingActivationManaCost = ability.manaCost;
    this.pendingActivationXValue = xGeneric;
    this.pendingActivationRequiresTap = ability.requiresTap;
    this.pendingActivationMessage = msg;
    return true;
  }

  activatePlanarAbility(sourceId: string, abilityIndex: number): void {
    const source = this.gameSignal()?.planechase?.faceUp.find(p => p.id === sourceId);
    const ability = source?.card.activatedAbilities[abilityIndex];
    if (!source || !ability || this.payingForCast || this.payingForAbility) return;
    this.planarActivation = { sourceId, abilityIndex, manaCost: ability.manaCost };
    if (ability.needsTarget || ability.needsSpellTarget) {
      this.selectingTarget = !ability.needsSpellTarget;
      this.targetingSpell = ability.needsSpellTarget;
      this.validTargetIds.set(new Set());
      this.targetingCardName = source.card.name;
      this.targetingAbilityIndex = abilityIndex;
      this.pendingTargetRequest = true;
      this.sendMessage({ type: MessageType.VALID_TARGETS_REQUEST, planarObjectId: sourceId, abilityIndex });
    } else {
      this.sendPlanarActivation();
    }
  }

  private sendPlanarActivation(targetId?: string): void {
    const activation = this.planarActivation;
    if (!activation) return;
    const msg = { type: MessageType.ACTIVATE_PLANAR_ABILITY, sourceId: activation.sourceId,
      abilityIndex: activation.abilityIndex, targetId };
    if (activation.manaCost && !this.canPayManaCost(activation.manaCost)) {
      this.payingForAbility = true;
      this.pendingActivationSourceName = this.targetingCardName || 'Planar ability';
      this.pendingActivationManaCost = activation.manaCost;
      this.pendingActivationMessage = msg;
    } else {
      this.sendMessage(msg);
    }
    this.planarActivation = null;
  }

  rollPlanarDie(): void {
    const g = this.gameSignal();
    const planar = g?.planechase;
    if (!g || !planar?.canRoll || this.payingForCast || this.payingForAbility || this.planarRollPending) return;
    this.pendingPlanarRollSequence = planar.rollSequence;
    this.pendingPlanarTurn = g.turnNumber;
    if (planar.canPayRoll) {
      this.planarRollPending = true;
      this.sendMessage({ type: MessageType.ROLL_PLANAR_DIE });
    } else {
      this.payingForAbility = true;
      this.pendingActivationSourceName = 'Planar die';
      this.pendingActivationManaCost = '{' + planar.rollCost + '}';
      this.pendingActivationMessage = { type: MessageType.ROLL_PLANAR_DIE };
    }
  }

  /** Special action: pay a delayed trigger's "unless that player pays ... before that step" cost,
      first entering payment mode when the mana isn't floating yet. */
  payDelayedTriggerCost(payment: DelayedTriggerPayment): void {
    if (this.payingForCast || this.payingForAbility) return;
    const msg = { type: MessageType.PAY_DELAYED_TRIGGER_COST, sourceCardId: payment.sourceCardId,
      affectedId: payment.affectedId };
    if (this.canPayManaCost(payment.manaCost)) {
      this.sendMessage(msg);
      return;
    }
    this.payingForAbility = true;
    this.pendingActivationSourceName = payment.sourceCardName;
    this.pendingActivationManaCost = payment.manaCost;
    this.pendingActivationMessage = msg;
  }

  private onAbilityPaymentGameState(): void {
    const planar = this.gameSignal()?.planechase;
    if (!planar?.canRoll || planar.rollSequence !== this.pendingPlanarRollSequence) this.planarRollPending = false;
    if (!this.payingForAbility) return;
    if (this.pendingActivationMessage?.type === MessageType.PAY_DELAYED_TRIGGER_COST) {
      const pending = this.pendingActivationMessage;
      const stillOwed = this.gameSignal()?.delayedTriggerPayments?.some(p =>
        p.sourceCardId === pending.sourceCardId && p.affectedId === pending.affectedId);
      if (!stillOwed || this.priorityMovedOn) {
        this.clearAbilityPayment();
      } else if (this.pendingActivationManaCost && this.canPayManaCost(this.pendingActivationManaCost)) {
        this.clearAbilityPayment();
        this.sendMessage(pending);
      }
      return;
    }
    if (this.pendingActivationMessage?.type === MessageType.ROLL_PLANAR_DIE) {
      if (!planar || this.priorityMovedOn || this.gameSignal()?.turnNumber !== this.pendingPlanarTurn
          || planar.rollSequence !== this.pendingPlanarRollSequence) {
        this.clearAbilityPayment();
      } else if (planar.canRoll && planar.canPayRoll) {
        this.clearAbilityPayment();
        this.planarRollPending = true;
        this.sendMessage({ type: MessageType.ROLL_PLANAR_DIE });
      }
      return;
    }
    const g = this.gameSignal();
    if (this.pendingActivationMessage?.type === MessageType.ACTIVATE_PLANAR_ABILITY) {
      const source = g?.planechase?.faceUp.find(p => p.id === this.pendingActivationMessage.sourceId);
      if (!source || this.priorityMovedOn) {
        this.clearAbilityPayment();
      } else if (!this.pendingActivationManaCost || this.canPayManaCost(this.pendingActivationManaCost)) {
        const message = this.pendingActivationMessage;
        this.clearAbilityPayment();
        this.sendMessage(message);
      }
      return;
    }
    // A source named by ID is looked up on the opponent's battlefield; the server goes by the ID.
    const sourceBattlefield = this.pendingActivationMessage?.sourcePermanentId
      ? this.opponentBattlefieldFn() : this.myBattlefieldFn();
    const index = sourceBattlefield.findIndex(p => p.id === this.pendingActivationPermanentId);
    if (!g || index < 0 || this.priorityMovedOn) {
      this.clearAbilityPayment();
      return;
    }
    if (this.pendingActivationManaCost != null
        && this.canPayManaCost(this.pendingActivationManaCost, this.pendingActivationXValue)) {
      const msg = this.pendingActivationMessage;
      msg.permanentIndex = index; // battlefield order may have changed while paying
      this.clearAbilityPayment();
      this.sendMessage(msg);
    }
  }

  /** Cancel button / Esc while paying: drop the pending activation and untap the mana
      sources tapped for it (the server reverts the recorded mana activations). */
  cancelPendingAbility(): void {
    this.pendingCommandCardId = null;
    this.pendingHandAdventure = false;
    this.pendingHandOwnerId = null;
    if (!this.payingForAbility) return;
    this.clearAbilityPayment();
    this.sendMessage({ type: MessageType.REVERT_MANA_ACTIVATIONS });
  }

  private clearAbilityPayment(): void {
    this.payingForAbility = false;
    this.pendingActivationSourceName = '';
    this.pendingActivationPermanentId = null;
    this.pendingActivationManaCost = null;
    this.pendingActivationXValue = 0;
    this.pendingActivationRequiresTap = false;
    this.pendingActivationMessage = null;
  }

  /** Open targeting for a graveyard activated ability that needs a battlefield target (e.g. Gryff's Boon). */
  startGraveyardAbilityTargeting(graveyardCardIndex: number, ability: ActivatedAbilityView): void {
    this.selectingTarget = true;
    this.targetingCardIndex = graveyardCardIndex;
    this.targetingCardName = ability.description ?? 'Ability';
    this.targetingForAbility = false;
    this.targetingForGraveyardAbility = true;
    this.targetingAbilityIndex = 0;
    this.pendingAbilityXValue = null;
    this.pendingConvokeCard = null;
    if (ability.maxTargets > 1) {
      // Target group on the battlefield/players (Soul of Shandalar) — the backend enumerates each
      // position, exactly as it does for a battlefield ability.
      this.selectingTarget = false;
      this.sendValidTargetsRequest(null, null, this.targetingAbilityIndex, [], null, graveyardCardIndex);
      return;
    }
    const allIds = new Set<string>();
    for (const p of this.myBattlefieldFn()) allIds.add(p.id);
    for (const p of this.opponentBattlefieldFn()) allIds.add(p.id);
    this.validTargetIds.set(allIds);
    this.validTargetPlayerIds.set(new Set());
    this.targetingPrompt = 'Choose a target for ' + (ability.description ?? 'the ability') + '.';
  }

  /** Open the X prompt for a graveyard activated ability whose cost contains {X} (e.g. Evershrike). */
  startGraveyardXValue(graveyardCardIndex: number, ability: ActivatedAbilityView): void {
    let base = 0;
    const baseCost = (ability.manaCost ?? '').replace('{X}', '');
    const matches = baseCost.match(/\{([^}]+)\}/g) || [];
    for (const m of matches) {
      const inner = m.slice(1, -1);
      const num = parseInt(inner);
      base += isNaN(num) ? 1 : num;
    }
    this.graveyardXCardIndex = graveyardCardIndex;
    this.choosingXValue = true;
    this.xValueCardIndex = -1;
    this.xValueCardName = ability.description ?? 'Ability';
    this.xValueInput = 0;
    this.xValueMaximum = Math.max(0, this.totalManaFn() - base);
  }

  confirmXValue(): void {
    const g = this.gameSignal();
    if (!g) return;

    if (this.pendingModalCast) {
      const modalCast = this.pendingModalCast;
      this.pendingModalCast = null;
      this.pendingModalXValue = this.xValueInput;
      this.choosingXValue = false;
      this.xValueCardIndex = -1;
      this.xValueCardName = '';
      this.continueModalCast(modalCast);
      return;
    }

    if (this.graveyardXCardIndex >= 0) {
      this.sendMessage({
        type: MessageType.ACTIVATE_GRAVEYARD_ABILITY,
        graveyardCardIndex: this.graveyardXCardIndex,
        abilityIndex: 0,
        xValue: this.xValueInput
      });
      this.choosingXValue = false;
      this.graveyardXCardIndex = -1;
      this.xValueCardName = '';
      this.xValueInput = 0;
      return;
    }

    if (this.targetingForAbility) {
      const perm = this.abilitySource(this.xValueCardIndex);
      const ability = perm?.card.activatedAbilities[this.targetingAbilityIndex];
      if (ability?.needsTarget) {
        // Store X value and request valid targets from backend
        this.pendingAbilityXValue = this.xValueInput;
        this.choosingXValue = false;
        this.targetingCardIndex = this.xValueCardIndex;
        this.targetingCardName = this.xValueCardName;
        this.sendValidTargetsRequest(null, this.xValueCardIndex, this.targetingAbilityIndex,
          [], this.pendingAbilityXValue);
        return;
      }
      // X value only, no target
      this.sendActivateAbilityMessage({
        type: MessageType.ACTIVATE_ABILITY,
        permanentIndex: this.xValueCardIndex,
        abilityIndex: this.targetingAbilityIndex,
        xValue: this.xValueInput
      });
    } else {
      const card = this.pendingZoneCard ?? this.castingCard(this.xValueCardIndex);
      if (this.pendingZoneCard && card?.needsTarget) {
        // Exile / library-top cast with X and a target — enter manual targeting
        const zoneCard = this.pendingZoneCard;
        const savedXValue = this.xValueInput;
        this.pendingZoneCard = null;
        this.choosingXValue = false;
        this.xValueCardIndex = -1;
        this.xValueCardName = '';
        this.enterZoneTargeting(zoneCard, savedXValue);
        return;
      }
      if (card?.needsTarget) {
        // Store X value and request valid targets from backend
        const savedXValue = this.xValueInput;
        const savedCardIndex = this.xValueCardIndex;
        const savedCardName = this.xValueCardName;
        this.choosingXValue = false;
        this.targetingCardIndex = savedCardIndex;
        this.targetingCardName = savedCardName;
        this.targetingForAbility = false;
        this.targetingAbilityIndex = -1;
        this.pendingAbilityXValue = savedXValue;
        this.pendingConvokeCard = null;
        this.xValueCardIndex = -1;
        this.xValueCardName = '';
        this.sendValidTargetsRequest(savedCardIndex, null, null, [], savedXValue);
        return;
      }
      this.sendPlayCardMessage(this.xValueCardIndex, null, { xValue: this.xValueInput });
    }
    this.choosingXValue = false;
    this.xValueCardIndex = -1;
    this.xValueCardName = '';
    this.targetingForAbility = false;
    this.targetingAbilityIndex = -1;
  }

  cancelXValue(): void {
    this.pendingModalCast = null;
    this.pendingModalXValue = null;
    this.pendingCommandCardId = null;
    this.pendingHandAdventure = false;
    this.pendingHandOwnerId = null;
    this.choosingXValue = false;
    this.xValueCardIndex = -1;
    this.graveyardXCardIndex = -1;
    this.xValueCardName = '';
    this.xValueInput = 0;
    this.targetingForAbility = false;
    this.targetingAbilityIndex = -1;
    this.pendingPhyrexianLifeCount = null;
    this.pendingFromExileCardId = null;
    this.pendingFromExileFlashforward = false;
    this.pendingFromExileAdventure = false;
    this.pendingFromLibraryTop = false;
    this.pendingLibraryTopAdventure = false;
    this.pendingLibraryTopOwnerId = null;
    this.pendingZoneCard = null;
    this.pendingExileCounterCostPermanentIds = [];
    this.pendingBeholdPermanentId = null;
    this.pendingBeholdHandCardIndex = null;
    this.pendingBeholdPermanentIds = [];
    this.pendingBeholdHandCardIndices = [];
  }

  selectTarget(permanentId: string): void {
    if (!this.selectingTarget) return;
    if (!this.validTargetIds().has(permanentId)) return;
    if (this.planarActivation) {
      this.sendPlanarActivation(permanentId);
    } else if (this.targetingForGraveyardAbility) {
      const msg: any = {
        type: MessageType.ACTIVATE_GRAVEYARD_ABILITY,
        graveyardCardIndex: this.targetingCardIndex,
        abilityIndex: this.targetingAbilityIndex >= 0 ? this.targetingAbilityIndex : 0,
        targetId: permanentId
      };
      if (this.pendingAbilityXValue != null) {
        msg.xValue = this.pendingAbilityXValue;
      }
      this.sendMessage(msg);
    } else if (this.targetingForAbility) {
      const msg: any = {
        type: MessageType.ACTIVATE_ABILITY,
        permanentIndex: this.targetingCardIndex,
        abilityIndex: this.targetingAbilityIndex,
        targetId: permanentId
      };
      if (this.pendingAbilityXValue != null) {
        msg.xValue = this.pendingAbilityXValue;
      }
      this.sendActivateAbilityMessage(msg);
    } else if (this.pendingConvokeCard?.hasConvoke) {
      // Single-target spell with convoke — save target and enter convoke mode.
      // Preserve a pending X value / mode selection across the targeting-state reset.
      const cardIndex = this.targetingCardIndex;
      const card = this.pendingConvokeCard;
      const savedXValue = this.pendingAbilityXValue;
      this.pendingMultiTargetIds = [permanentId];
      this.resetTargetingState();
      this.pendingAbilityXValue = savedXValue;
      this.enterConvokeMode(cardIndex, card);
      return;
    } else {
      const extra: Partial<PlayCardMessage> = {};
      if (this.pendingAbilityXValue != null) {
        extra['xValue'] = this.pendingAbilityXValue;
      }
      if (this.pendingModalTargeting) {
        extra['targetIds'] = [permanentId];
        this.sendPlayCardMessage(this.targetingCardIndex, null, extra);
      } else {
        this.sendPlayCardMessage(this.targetingCardIndex, permanentId, extra);
      }
    }
    this.resetTargetingState();
  }

  selectHandTarget(handIndex: number): void {
    if (!this.selectingTarget) return;
    const card = this.gameSignal()?.hand?.[handIndex];
    if (!card?.id || !this.validHandTargetIds().has(card.id)) return;
    const extra: Partial<PlayCardMessage> = {};
    if (this.pendingAbilityXValue != null) {
      extra['xValue'] = this.pendingAbilityXValue;
    }
    if (this.pendingModalTargeting) {
      extra['targetIds'] = [card.id];
      this.sendPlayCardMessage(this.targetingCardIndex, null, extra);
    } else {
      this.sendPlayCardMessage(this.targetingCardIndex, card.id, extra);
    }
    this.resetTargetingState();
  }

  selectPlayerTarget(playerIndex: number): void {
    if (!this.selectingTarget) return;
    const g = this.gameSignal();
    if (!g) return;
    const playerId = g.playerIds[playerIndex];
    if (!this.validTargetPlayerIds().has(playerId)) return;
    if (this.planarActivation) {
      this.sendPlanarActivation(playerId);
    } else if (this.targetingForAbility) {
      const msg: any = {
        type: MessageType.ACTIVATE_ABILITY,
        permanentIndex: this.targetingCardIndex,
        abilityIndex: this.targetingAbilityIndex,
        targetId: playerId
      };
      if (this.pendingAbilityXValue != null) {
        msg.xValue = this.pendingAbilityXValue;
      }
      this.sendActivateAbilityMessage(msg);
    } else {
      const extra: Partial<PlayCardMessage> = {};
      if (this.pendingAbilityXValue != null) {
        extra['xValue'] = this.pendingAbilityXValue;
      }
      if (this.pendingModalTargeting) {
        extra['targetIds'] = [playerId];
        this.sendPlayCardMessage(this.targetingCardIndex, null, extra);
      } else {
        this.sendPlayCardMessage(this.targetingCardIndex, playerId, extra);
      }
    }
    this.resetTargetingState();
  }

  selectGraveyardTarget(cardId: string): void {
    if (!this.targetingGraveyard) return;
    if (!this.graveyardTargetCardIds.includes(cardId)) return;
    if (this.multiTargeting) {
      const current = this.multiTargetSelectedIds();
      if (current.includes(cardId) || current.length >= this.multiTargetMaxCount) return;
      const newSelected = [...current, cardId];
      this.targetingGraveyard = false;
      this.graveyardTargetCards = [];
      this.graveyardTargetCardIds = [];
      this.graveyardTargetPrompt = '';
      this.multiTargetSelectedIds.set(newSelected);
      if (newSelected.length < this.multiTargetMaxCount) {
        this.refreshMultiTargets(newSelected);
      } else {
        this.confirmMultiTargets();
      }
      return;
    }
    const extra: Partial<PlayCardMessage> = {};
    if (this.pendingAbilityXValue != null) {
      extra['xValue'] = this.pendingAbilityXValue;
    }
    if (this.pendingModalTargeting) {
      extra['targetIds'] = [cardId];
      this.sendPlayCardMessage(this.targetingCardIndex, null, extra);
    } else {
      this.sendPlayCardMessage(this.targetingCardIndex, cardId, extra);
    }
    this.targetingGraveyard = false;
    this.graveyardTargetCards = [];
    this.graveyardTargetCardIds = [];
    this.graveyardTargetPrompt = '';
    this.resetTargetingState();
  }

  selectExileTarget(cardId: string): void {
    if (!this.targetingExile) return;
    if (!this.exileTargetCardIds.includes(cardId)) return;
    if (this.targetingForAbility) {
      const msg: any = {
        type: MessageType.ACTIVATE_ABILITY,
        permanentIndex: this.targetingCardIndex,
        abilityIndex: this.targetingAbilityIndex,
        targetId: cardId,
        targetZone: 'EXILE'
      };
      if (this.pendingAbilityXValue != null) {
        msg.xValue = this.pendingAbilityXValue;
      }
      this.sendActivateAbilityMessage(msg);
    }
    this.targetingExile = false;
    this.exileTargetCards = [];
    this.exileTargetCardIds = [];
    this.exileTargetPrompt = '';
    this.resetTargetingState();
  }

  cancelExileTargeting(): void {
    this.pendingCommandCardId = null;
    this.pendingHandAdventure = false;
    this.pendingHandOwnerId = null;
    this.targetingExile = false;
    this.exileTargetCards = [];
    this.exileTargetCardIds = [];
    this.exileTargetPrompt = '';
    this.resetTargetingState();
  }

  cancelGraveyardTargeting(): void {
    this.pendingCommandCardId = null;
    this.pendingHandAdventure = false;
    this.pendingHandOwnerId = null;
    const wasMultiTargeting = this.multiTargeting;
    this.targetingGraveyard = false;
    this.graveyardTargetCards = [];
    this.graveyardTargetCardIds = [];
    this.graveyardTargetPrompt = '';
    if (wasMultiTargeting) {
      this.cancelMultiTargeting();
    }
    this.resetTargetingState();
    this.pendingModalTargeting = false;
  }

  private resetTargetingState(): void {
    this.planarActivation = null;
    this.pendingZoneTargetCardId = null;
    this.selectingTarget = false;
    this.targetingCardIndex = -1;
    this.targetingCardName = '';
    this.targetingForAbility = false;
    this.targetingForGraveyardAbility = false;
    this.targetingAbilityIndex = -1;
    this.validTargetIds.set(new Set());
    this.validHandTargetIds.set(new Set());
    this.validTargetPlayerIds.set(new Set());
    this.targetingPrompt = '';
    this.targetingExile = false;
    this.exileTargetCards = [];
    this.exileTargetCardIds = [];
    this.exileTargetPrompt = '';
    this.pendingAbilityXValue = null;
    this.pendingConvokeCard = null;
    // A completed cast consumes these in sendPlayCardMessage before we get here;
    // clearing them covers the cancel paths so the flags can't leak into a later cast.
    this.pendingFlashback = false;
    this.pendingHarmonizePermanentId = null;
    this.selectingGraveyardCastDiscard = false;
    this.graveyardCastDiscardCardIndex = -1;
    this.graveyardCastDiscardCardName = '';
    this.graveyardCastDiscardCount = 0;
    this.selectingGraveyardCastExile = false;
    this.graveyardCastExileCardIndex = -1;
    this.graveyardCastExileCardName = '';
    this.graveyardCastExileCount = 0;
    this.graveyardCastExileSelectedIndices.set([]);
    this.clearGraveyardCastSteps();
    this.selectingGraveyardCastExilePermanent = false;
    this.graveyardCastExilePermanentCardIndex = -1;
    this.graveyardCastExilePermanentCardName = '';
    this.pendingGraveyardCastExilePermanentId = null;
    this.pendingFromExileCardId = null;
    this.pendingFromExileFlashforward = false;
    this.pendingFromExileAdventure = false;
    this.pendingFromLibraryTop = false;
    this.pendingLibraryTopAdventure = false;
    this.pendingLibraryTopOwnerId = null;
    this.pendingZoneCard = null;
    this.pendingExileCounterCostPermanentIds = [];
    // Note: don't reset pendingPhyrexianLifeCount here — it carries through to the final send
  }

  cancelTargeting(): void {
    this.pendingCommandCardId = null;
    this.pendingHandAdventure = false;
    this.pendingHandOwnerId = null;
    this.resetTargetingState();
    this.pendingModalTargeting = false;
    this.pendingModalXValue = null;
    this.clearGraveyardCastSteps();
    this.pendingPhyrexianLifeCount = null;
  }

  selectSpellTarget(entry: StackEntry): void {
    if (!this.targetingSpell || this.pendingTargetRequest || (!entry.isSpell && !this.validTargetIds().has(entry.cardId))) return;
    if (this.planarActivation) {
      this.sendPlanarActivation(entry.cardId);
    } else if (this.targetingForAbility) {
      this.sendActivateAbilityMessage({
        type: MessageType.ACTIVATE_ABILITY,
        permanentIndex: this.targetingSpellCardIndex,
        abilityIndex: this.targetingAbilityIndex,
        targetId: entry.cardId
      });
    } else if (this.spellTargetCount > 1) {
      // Modal mode targeting several spells (one per declared target slot, in card-text order)
      if (this.spellTargetSelectedIds.includes(entry.cardId)) return;
      this.spellTargetSelectedIds = [...this.spellTargetSelectedIds, entry.cardId];
      if (this.spellTargetSelectedIds.length < this.spellTargetCount) return;
      const extra: Partial<PlayCardMessage> = { targetIds: this.spellTargetSelectedIds };
      if (this.pendingAbilityXValue != null) {
        extra['xValue'] = this.pendingAbilityXValue;
      }
      this.sendPlayCardMessage(this.targetingSpellCardIndex, null, extra);
    } else {
      const extra: Partial<PlayCardMessage> = {};
      if (this.pendingAbilityXValue != null) {
        extra['xValue'] = this.pendingAbilityXValue;
      }
      this.sendPlayCardMessage(this.targetingSpellCardIndex, entry.cardId, extra);
    }
    this.resetSpellTargetingState();
  }

  cancelSpellTargeting(): void {
    this.pendingModalXValue = null;
    this.pendingCommandCardId = null;
    this.pendingHandAdventure = false;
    this.pendingHandOwnerId = null;
    this.resetSpellTargetingState();
    this.pendingPhyrexianLifeCount = null;
  }

  private resetSpellTargetingState(): void {
    this.planarActivation = null;
    this.targetingSpell = false;
    this.targetingSpellCardIndex = -1;
    this.targetingSpellCardName = '';
    this.targetingForAbility = false;
    this.targetingAbilityIndex = -1;
    this.pendingAbilityXValue = null;
    this.spellTargetCount = 1;
    this.spellTargetSelectedIds = [];
    this.pendingFromExileCardId = null;
    this.pendingFromExileFlashforward = false;
    this.pendingFromExileAdventure = false;
    this.pendingFromLibraryTop = false;
    this.pendingLibraryTopAdventure = false;
    this.pendingLibraryTopOwnerId = null;
    this.pendingZoneCard = null;
  }

  isValidTarget(perm: Permanent): boolean {
    return this.validTargetIds().has(perm.id);
  }

  // ========== Multi-target selection ==========

  addMultiTarget(permanentId: string): void {
    if (!this.multiTargeting) return;
    const current = this.multiTargetSelectedIds();
    if (current.includes(permanentId)) return;
    if (current.length >= this.multiTargetMaxCount) return;
    if (!this.validTargetIds().has(permanentId)) return;
    const newSelected = [...current, permanentId];
    this.multiTargetSelectedIds.set(newSelected);
    // Refresh valid targets for next position
    if (newSelected.length < this.multiTargetMaxCount) {
      this.refreshMultiTargets(newSelected);
    }
  }

  addMultiTargetPlayer(playerIndex: number): void {
    if (!this.multiTargeting) return;
    const g = this.gameSignal();
    if (!g) return;
    const playerId = g.playerIds[playerIndex];
    if (!this.validTargetPlayerIds().has(playerId)) return;
    const current = this.multiTargetSelectedIds();
    if (current.includes(playerId)) return;
    if (current.length >= this.multiTargetMaxCount) return;
    const newSelected = [...current, playerId];
    this.multiTargetSelectedIds.set(newSelected);
    // Refresh valid targets for next position
    if (newSelected.length < this.multiTargetMaxCount) {
      this.refreshMultiTargets(newSelected);
    }
  }

  removeMultiTarget(permanentId: string): void {
    if (!this.multiTargeting) return;
    const newSelected = this.multiTargetSelectedIds().filter(id => id !== permanentId);
    this.multiTargetSelectedIds.set(newSelected);
    // Request refreshed valid targets from backend with updated already-selected list
    this.refreshMultiTargets(newSelected);
  }

  /** Re-enumerates the next position's legal targets for whichever zone the ability lives in. */
  private refreshMultiTargets(selected: string[]): void {
    if (this.targetingForGraveyardAbility) {
      this.sendValidTargetsRequest(null, null, this.targetingAbilityIndex, selected, null, this.multiTargetCardIndex);
    } else if (this.targetingForAbility) {
      this.sendValidTargetsRequest(null, this.multiTargetCardIndex, this.targetingAbilityIndex, selected);
    } else {
      this.sendValidTargetsRequest(this.multiTargetCardIndex, null, null, selected);
    }
  }

  confirmMultiTargets(): void {
    if (!this.multiTargeting) return;
    const selected = this.multiTargetSelectedIds();
    if (selected.length < this.multiTargetMinCount) return;

    const card = this.pendingConvokeCard;
    this.pendingMultiTargetIds = [...selected];

    this.multiTargeting = false;
    this.multiTargetSelectedIds.set([]);
    this.validTargetIds.set(new Set());
    this.validTargetPlayerIds.set(new Set());

    if (this.targetingForGraveyardAbility) {
      // Multi-target graveyard activated ability (Soul of Shandalar) — the targets ride in the
      // same list field the graveyard-card targeting flavour uses.
      this.sendMessage({
        type: MessageType.ACTIVATE_GRAVEYARD_ABILITY,
        graveyardCardIndex: this.multiTargetCardIndex,
        abilityIndex: this.targetingAbilityIndex >= 0 ? this.targetingAbilityIndex : 0,
        graveyardCardIds: this.pendingMultiTargetIds
      });
      this.resetTargetingState();
      this.resetMultiTargetState();
      return;
    }

    if (this.targetingForAbility) {
      // Multi-target activated ability (e.g. Brass Squire)
      this.sendActivateAbilityMessage({
        type: MessageType.ACTIVATE_ABILITY,
        permanentIndex: this.multiTargetCardIndex,
        abilityIndex: this.targetingAbilityIndex,
        targetIds: this.pendingMultiTargetIds
      });
      this.resetTargetingState();
      this.resetMultiTargetState();
      return;
    }

    // If card has convoke, enter convoke mode
    if (card?.hasConvoke) {
      this.enterConvokeMode(this.multiTargetCardIndex, card);
      return;
    }

    // Send directly
    const multiExtra: Partial<PlayCardMessage> = { targetIds: this.pendingMultiTargetIds };
    if (this.pendingAbilityXValue != null) {
      multiExtra['xValue'] = this.pendingAbilityXValue;
    }
    this.sendPlayCardMessage(this.multiTargetCardIndex, null, multiExtra);
    this.resetTargetingState();
    this.resetMultiTargetState();
  }

  cancelMultiTargeting(): void {
    this.pendingModalXValue = null;
    this.pendingCommandCardId = null;
    this.pendingHandAdventure = false;
    this.pendingHandOwnerId = null;
    this.multiTargeting = false;
    this.multiTargetCardIndex = -1;
    this.multiTargetCardName = '';
    this.multiTargetSelectedIds.set([]);
    this.validTargetIds.set(new Set());
    this.validTargetPlayerIds.set(new Set());
    this.pendingConvokeCard = null;
    this.targetingForAbility = false;
    this.targetingForGraveyardAbility = false;
    this.targetingAbilityIndex = -1;
    this.pendingModalTargeting = false;
    this.pendingPhyrexianLifeCount = null;
  }

  isMultiTargetSelected(permanentId: string): boolean {
    return this.multiTargetSelectedIds().includes(permanentId);
  }

  private resetMultiTargetState(): void {
    this.multiTargetCardIndex = -1;
    this.multiTargetCardName = '';
    this.multiTargetMinCount = 0;
    this.multiTargetMaxCount = 0;
    this.pendingMultiTargetIds = [];
    this.pendingConvokeCard = null;
  }

  // ========== Convoke selection ==========

  private enterConvokeMode(cardIndex: number, card: Card): void {
    this.convoking = true;
    this.convokeCardIndex = cardIndex;
    this.convokeCardName = card.name;
    this.pendingConvokeCard = card;
    this.convokeSelectedCreatureIds.set([]);
  }

  canSelectCastingAssistance(permanent: Permanent): boolean {
    if (!this.convoking || !permanent || permanent.tapped) return false;
    const card = this.pendingConvokeCard;
    const canConvoke = card?.keywords.includes('CONVOKE') ?? false;
    const canImprovise = card?.keywords.includes('IMPROVISE') ?? false;
    return (canConvoke && isPermanentCreature(permanent))
      || (canImprovise && isPermanentArtifact(permanent));
  }

  castingAssistancePermanentLabel(): string {
    const card = this.pendingConvokeCard;
    const canConvoke = card?.keywords.includes('CONVOKE') ?? false;
    const canImprovise = card?.keywords.includes('IMPROVISE') ?? false;
    return canConvoke && canImprovise ? 'creatures or artifacts'
      : canImprovise ? 'artifacts' : 'creatures';
  }

  toggleConvokeCreature(permanentId: string): void {
    if (!this.convoking) return;
    const current = this.convokeSelectedCreatureIds();
    if (current.includes(permanentId)) {
      this.convokeSelectedCreatureIds.set(current.filter(id => id !== permanentId));
    } else {
      this.convokeSelectedCreatureIds.set([...current, permanentId]);
    }
  }

  isConvokeSelected(permanentId: string): boolean {
    return this.convokeSelectedCreatureIds().includes(permanentId);
  }

  confirmConvoke(): void {
    if (!this.convoking) return;
    this.sendConvokeCast({ convokeCreatureIds: this.convokeSelectedCreatureIds() });
  }

  skipConvoke(): void {
    if (!this.convoking) return;
    this.sendConvokeCast({});
  }

  /** Sends the cast waiting on its convoke answer with every choice made for it, and the targets and X chosen
      before the convoke prompt. The creatures and artifacts tapped pay part of its cost, so it isn't held back
      for mana payment. */
  private sendConvokeCast(extra: Partial<PlayCardMessage>): void {
    this.addPendingTargetsToMsg(extra);
    this.addPendingXValueToMsg(extra);
    this.sendPlayCardMessage(this.convokeCardIndex, null, extra, false);
    this.cancelConvoke();
    this.resetMultiTargetState();
  }

  private addPendingTargetsToMsg(msg: any): void {
    if (this.pendingMultiTargetIds.length > 0) {
      if (this.pendingModalTargeting || this.pendingConvokeCard && this.multiTargetMaxCount > 1) {
        msg.targetIds = this.pendingMultiTargetIds;
      } else {
        // Single-target card that went through convoke flow
        msg.targetId = this.pendingMultiTargetIds[0];
      }
    }
    this.pendingModalTargeting = false;
  }

  private addPendingKickedToMsg(msg: any): void {
    if (this.pendingKicked) {
      msg.kicked = true;
      this.pendingKicked = false;
    }
  }

  private addPendingXValueToMsg(msg: any): void {
    if (this.pendingAbilityXValue != null) {
      msg.xValue = this.pendingAbilityXValue;
      this.pendingAbilityXValue = null;
    }
  }

  cancelConvoke(): void {
    this.pendingModalXValue = null;
    this.pendingCommandCardId = null;
    this.pendingHandAdventure = false;
    this.pendingHandOwnerId = null;
    this.convoking = false;
    this.convokeCardIndex = -1;
    this.convokeCardName = '';
    this.convokeSelectedCreatureIds.set([]);
    this.pendingPhyrexianLifeCount = null;
  }

  // ========== Alternate casting cost selection ==========

  private beginBeholdSelection(card: Card, cardIndex: number, fromGraveyard: boolean): void {
    this.choosingCreatureTypeOnly = card.additionalChooseCreatureType === true;
    this.beholdChosenCreatureType = card.additionalBeholdChosenCreatureType || this.choosingCreatureTypeOnly;
    this.choosingBehold = this.beholdChosenCreatureType || card.additionalBeholdCount <= 1;
    this.selectingBeholdPermanent = !this.beholdChosenCreatureType && card.additionalBeholdCount > 1;
    this.selectingBeholdHandCard = !this.beholdChosenCreatureType && card.additionalBeholdCount > 1;
    this.beholdCardIndex = cardIndex;
    this.beholdCardName = card.name;
    this.beholdSubtype = card.additionalBeholdSubtype ?? '';
    this.beholdRequiredCount = Math.max(1, card.additionalBeholdCount);
    this.beholdSelectedCount = 0;
    this.beholdCardIsInGraveyard = fromGraveyard;
    this.pendingBeholdCard = card;
    this.pendingBeholdIsFlashback = fromGraveyard;
    this.pendingBeholdPermanentIds = [];
    this.pendingBeholdHandCardIndices = [];
    this.pendingBeholdChosenType = null;
  }

  chooseBeholdType(chosenType: string): void {
    if (!this.choosingBehold || !this.beholdChosenCreatureType || !chosenType) return;
    this.beholdChosenType = chosenType;
    this.beholdSubtype = chosenType;
    this.pendingBeholdChosenType = chosenType;
    this.choosingBehold = false;
    if (this.choosingCreatureTypeOnly) {
      this.skipBeholdForCardIndex = this.beholdCardIndex;
      this.finishBeholdSelection(this.beholdCardIndex);
      return;
    }
    this.selectingBeholdPermanent = true;
    this.selectingBeholdHandCard = true;
  }

  get beholdCreatureTypes(): string[] {
    if (this.choosingCreatureTypeOnly) {
      return this.pendingBeholdCard?.additionalCreatureTypeChoices ?? [];
    }
    const counts = new Map<string, number>();
    const addCard = (card: Card): void => {
      if (card.type !== 'CREATURE' && !(card.additionalTypes ?? []).includes('CREATURE')) return;
      for (const subtype of card.subtypes ?? []) {
        counts.set(subtype, (counts.get(subtype) ?? 0) + 1);
      }
    };
    for (const permanent of this.myBattlefieldFn()) addCard(permanent.card);
    const game = this.gameSignal();
    if (game) {
      game.hand.forEach((card, index) => {
        if (this.pendingCommandCardId || this.pendingHandOwnerId || index !== this.beholdCardIndex) addCard(card);
      });
    }
    return [...counts.entries()]
      .filter(([, count]) => count >= this.beholdRequiredCount)
      .map(([subtype]) => subtype)
      .sort();
  }

  chooseBeholdPermanent(): void {
    if (!this.choosingBehold) return;
    this.choosingBehold = false;
    this.selectingBeholdPermanent = true;
  }

  chooseBeholdHandCard(): void {
    if (!this.choosingBehold) return;
    this.choosingBehold = false;
    this.selectingBeholdHandCard = true;
  }

  selectBeholdPermanent(permanentId: string): void {
    if (!this.selectingBeholdPermanent) return;
    if (this.pendingBeholdPermanentIds.includes(permanentId)) return;
    this.pendingBeholdPermanentIds.push(permanentId);
    this.beholdSelectedCount = this.pendingBeholdPermanentIds.length + this.pendingBeholdHandCardIndices.length;
    if (this.beholdRequiredCount > 1) {
      if (this.beholdSelectedCount < this.beholdRequiredCount) return;
      this.selectingBeholdPermanent = false;
      this.selectingBeholdHandCard = false;
      this.finishBeholdSelection();
      return;
    }
    const spellIndex = this.beholdCardIndex;
    this.pendingBeholdPermanentId = permanentId;
    this.finishBeholdSelection(spellIndex);
  }

  selectBeholdHandCard(handIndex: number): void {
    if (!this.selectingBeholdHandCard
        || (!this.pendingCommandCardId && !this.pendingHandOwnerId && !this.beholdCardIsInGraveyard && handIndex === this.beholdCardIndex)
        || this.pendingBeholdHandCardIndices.includes(handIndex)) return;
    this.pendingBeholdHandCardIndices.push(handIndex);
    this.beholdSelectedCount = this.pendingBeholdPermanentIds.length + this.pendingBeholdHandCardIndices.length;
    if (this.beholdRequiredCount > 1) {
      if (this.beholdSelectedCount < this.beholdRequiredCount) return;
      this.selectingBeholdPermanent = false;
      this.selectingBeholdHandCard = false;
      this.finishBeholdSelection();
      return;
    }
    const spellIndex = this.beholdCardIndex;
    this.pendingBeholdHandCardIndex = handIndex;
    this.finishBeholdSelection(spellIndex);
  }

  private finishBeholdSelection(singleSpellIndex?: number): void {
    const card = this.pendingBeholdCard;
    const spellIndex = singleSpellIndex ?? this.beholdCardIndex;
    const fromGraveyard = this.pendingBeholdIsFlashback;
    this.choosingBehold = false;
    this.selectingBeholdPermanent = false;
    this.selectingBeholdHandCard = false;
    this.beholdCardIndex = -1;
    this.beholdCardName = '';
    this.beholdSubtype = '';
    this.beholdChosenCreatureType = false;
    this.beholdChosenType = '';
    this.beholdRequiredCount = 1;
    this.beholdSelectedCount = 0;
    this.beholdCardIsInGraveyard = false;
    this.choosingCreatureTypeOnly = false;
    this.pendingBeholdCard = null;
    this.pendingBeholdIsFlashback = false;
    if (fromGraveyard && card) {
      this.continueFlashbackPlay(spellIndex, card);
    } else {
      this.continuePlayCard(spellIndex);
    }
  }

  cancelBehold(): void {
    this.pendingCommandCardId = null;
    this.pendingHandAdventure = false;
    this.pendingHandOwnerId = null;
    this.choosingBehold = false;
    this.selectingBeholdPermanent = false;
    this.selectingBeholdHandCard = false;
    this.beholdCardIndex = -1;
    this.beholdCardName = '';
    this.beholdSubtype = '';
    this.beholdChosenCreatureType = false;
    this.beholdChosenType = '';
    this.beholdRequiredCount = 1;
    this.beholdSelectedCount = 0;
    this.beholdCardIsInGraveyard = false;
    this.pendingBeholdPermanentId = null;
    this.pendingBeholdHandCardIndex = null;
    this.pendingBeholdPermanentIds = [];
    this.pendingBeholdHandCardIndices = [];
    this.pendingBeholdChosenType = null;
    this.choosingCreatureTypeOnly = false;
    this.pendingBeholdCard = null;
    this.pendingBeholdIsFlashback = false;
  }

  declineBehold(): void {
    if (!this.choosingBehold || !this.beholdChosenCreatureType) return;
    const cardIndex = this.beholdCardIndex;
    const fromGraveyard = this.pendingBeholdIsFlashback;
    this.skipBeholdForCardIndex = cardIndex;
    const commanderId = this.pendingCommandCardId;
    const handOwnerId = this.pendingHandOwnerId;
    this.cancelBehold();
    this.pendingCommandCardId = commanderId;
    this.pendingHandOwnerId = handOwnerId;
    if (fromGraveyard) {
      const game = this.gameSignal();
      const playerIndex = game?.playerIds.indexOf(this.websocketService.currentUser?.userId ?? '') ?? -1;
      const card = playerIndex >= 0 ? game?.graveyards[playerIndex]?.[cardIndex] : undefined;
      if (card) this.continueFlashbackPlay(cardIndex, card);
    } else {
      this.continuePlayCard(cardIndex);
    }
  }

  choosePayMana(): void {
    const savedIndex = this.alternateCostCardIndex;
    this.pendingAlternativeCostId = null;
    this.resetAlternateCostState();
    // A cast that pays its mana cost still announces its Phyrexian mana, kicker and buyback (CR 601.2b)
    const continueCast = () => this.continueAfterAlternativeCost(savedIndex);
    const card = this.castingCard(savedIndex);
    if (card && this.offerFreeCast(card, continueCast)) return;
    continueCast();
  }

  /**
   * Asks whether the cast uses the free cast {@code card} is offered or pays its mana cost (CR 118.9, 601.2b), once
   * per cast; {@code continueCast} goes on with it. False when there is nothing to ask.
   */
  private offerFreeCast(card: Card, continueCast: () => void): boolean {
    const offered = card.modalDoubleFaced && this.pendingCastFace != null
      ? card.freeCastOfferedFaces?.includes(this.pendingCastFace) ?? false
      : card.freeCastOffered;
    if (!offered || this.freeCastAnsweredFor === (card.id ?? null)) return false;
    this.choosingFreeCast = true;
    this.freeCastCardName = card.name;
    this.freeCastCardId = card.id ?? null;
    this.freeCastContinuation = continueCast;
    return true;
  }

  /** Casts without paying the mana cost: the cast names no cost, which the server reads as the free cast. */
  chooseFreeCast(): void {
    this.answerFreeCast(true);
  }

  /** Pays the mana cost, naming it so the server declines the free cast. */
  declineFreeCast(): void {
    this.answerFreeCast(false);
  }

  private answerFreeCast(free: boolean): void {
    const continueCast = this.freeCastContinuation;
    if (!this.choosingFreeCast || !continueCast) return;
    this.freeCastAnsweredFor = this.freeCastCardId;
    this.pendingFreeCast = free;
    this.pendingAlternativeCostId = free ? null : MANA_COST_ALTERNATIVE_ID;
    this.choosingFreeCast = false;
    this.freeCastCardName = '';
    this.freeCastCardId = null;
    this.freeCastContinuation = null;
    continueCast();
  }

  /** Abandons the cast. */
  cancelFreeCast(): void {
    this.resetFreeCastChoice();
    this.cancelCostAlternative();
  }

  private resetFreeCastChoice(): void {
    this.choosingFreeCast = false;
    this.freeCastCardName = '';
    this.freeCastCardId = null;
    this.freeCastContinuation = null;
    this.freeCastAnsweredFor = null;
    this.pendingFreeCast = false;
  }

  choosePayLifeForAdditionalCost(): void {
    this.answerAdditionalCost(true);
  }

  choosePayManaForAdditionalCost(): void {
    this.answerAdditionalCost(false);
  }

  /** Records how the life-or-mana additional cost is paid, then goes on to the Phyrexian mana, kicker and buyback
      offers (CR 601.2b). */
  private answerAdditionalCost(payLife: boolean): void {
    if (!this.choosingAdditionalCost) return;
    const savedIndex = this.additionalCostCardIndex;
    const paysManaCost = this.additionalCostPaysManaCost;
    this.pendingLifeOrManaLifeKey = payLife ? this.additionalCostLifeKey : null;
    this.resetAdditionalCostState();
    this.offerPhyrexianPayment(savedIndex, paysManaCost);
  }

  cancelAdditionalCost(): void {
    this.pendingCommandCardId = null;
    this.pendingHandAdventure = false;
    this.pendingHandOwnerId = null;
    this.resetAdditionalCostState();
    this.pendingLifeOrManaLifeKey = null;
  }

  private resetAdditionalCostState(): void {
    this.choosingAdditionalCost = false;
    this.additionalCostCardIndex = -1;
    this.additionalCostCardName = '';
    this.additionalCostLifePayment = 0;
    this.additionalCostManaCost = '';
    this.additionalCostLifeKey = null;
    this.additionalCostPaysManaCost = true;
  }

  /** Offers the ways to pay the "[A] or [B]" additional cost of the face of the card being cast, or goes straight to
      the only payable one; once one is chosen, {@code continueCast} goes on with the cast (continuePlayCard when
      null). */
  private beginCostAlternativeChoice(card: Card, index: number, continueCast: (() => void) | null = null): void {
    const options = this.castFaceView(card).additionalCostAlternatives ?? [];
    this.costAlternativeCardIndex = index;
    this.costAlternativeCardId = card.id ?? null;
    this.costAlternativeContinuation = continueCast;
    this.costAlternativeCardName = card.name;
    this.costAlternativeOptions = options;
    const payable = options.filter(option => option.payable);
    if (payable.length === 1) {
      this.chooseCostAlternative(payable[0]);
      return;
    }
    this.choosingCostAlternative = true;
  }

  /** Pays the additional cost with {@code option}: at once for mana or life, else after picking
      what pays it. */
  chooseCostAlternative(option: AdditionalCostAlternativeView): void {
    if (!option.payable || this.costAlternativeCardIndex < 0) return;
    this.choosingCostAlternative = false;
    if (option.kind === 'PAY_MANA' || option.kind === 'PAY_LIFE') {
      this.completeCostAlternative(option, {});
      return;
    }
    this.pickingCostAlternative = option;
    this.costAlternativeSelectedPermanentIds.set([]);
    this.costAlternativeSelectedGraveyardIndices.set([]);
  }

  get pickingCostAlternativePermanents(): boolean {
    const kind = this.pickingCostAlternative?.kind;
    return kind === 'SACRIFICE' || kind === 'PUT_COUNTERS' || kind === 'TAP';
  }

  get pickingCostAlternativeHandCard(): boolean {
    return this.pickingCostAlternative?.kind === 'DISCARD';
  }

  get pickingCostAlternativeGraveyardCards(): boolean {
    return this.pickingCostAlternative?.kind === 'EXILE_FROM_GRAVEYARD';
  }

  /** The picker's prompt: what to pick, how many are picked, and for which spell. */
  get costAlternativePickPrompt(): string {
    const option = this.pickingCostAlternative;
    if (!option) return '';
    const progress = option.count > 1 ? ` (${this.costAlternativeSelectedCount()}/${option.count})` : '';
    return `${option.label} to cast ${this.costAlternativeCardName}${progress}`;
  }

  private costAlternativeSelectedCount(): number {
    return this.pickingCostAlternativeGraveyardCards
      ? this.costAlternativeSelectedGraveyardIndices().length
      : this.costAlternativeSelectedPermanentIds().length;
  }

  isCostAlternativePermanentChoosable(permanentId: string): boolean {
    return this.pickingCostAlternativePermanents && this.pickingCostAlternative!.permanentIds.includes(permanentId);
  }

  isCostAlternativePermanentSelected(permanentId: string): boolean {
    return this.pickingCostAlternativePermanents && this.costAlternativeSelectedPermanentIds().includes(permanentId);
  }

  toggleCostAlternativePermanent(permanentId: string): void {
    if (!this.isCostAlternativePermanentChoosable(permanentId)) return;
    const count = this.pickingCostAlternative!.count;
    const selected = this.costAlternativeSelectedPermanentIds();
    if (selected.includes(permanentId)) {
      this.costAlternativeSelectedPermanentIds.set(selected.filter(id => id !== permanentId));
    } else if (selected.length < count) {
      this.costAlternativeSelectedPermanentIds.set([...selected, permanentId]);
    } else if (count === 1) {
      this.costAlternativeSelectedPermanentIds.set([permanentId]);
    }
  }

  confirmCostAlternativePermanents(): void {
    const option = this.pickingCostAlternative;
    const selected = this.costAlternativeSelectedPermanentIds();
    if (!option || !this.pickingCostAlternativePermanents || selected.length !== option.count) return;
    this.completeCostAlternative(option, { permanentIds: selected });
  }

  isCostAlternativeHandCardSelectable(handIndex: number): boolean {
    return this.pickingCostAlternativeHandCard && this.pickingCostAlternative!.handCardIndices.includes(handIndex);
  }

  selectCostAlternativeHandCard(handIndex: number): void {
    if (!this.isCostAlternativeHandCardSelectable(handIndex)) return;
    this.completeCostAlternative(this.pickingCostAlternative!, { handCardIndex: handIndex });
  }

  isCostAlternativeGraveyardCardSelectable(graveyardIndex: number): boolean {
    return this.pickingCostAlternativeGraveyardCards
      && this.pickingCostAlternative!.graveyardCardIndices.includes(graveyardIndex);
  }

  isCostAlternativeGraveyardCardSelected(graveyardIndex: number): boolean {
    return this.pickingCostAlternativeGraveyardCards
      && this.costAlternativeSelectedGraveyardIndices().includes(graveyardIndex);
  }

  toggleCostAlternativeGraveyardCard(graveyardIndex: number): void {
    if (!this.isCostAlternativeGraveyardCardSelectable(graveyardIndex)) return;
    const selected = this.costAlternativeSelectedGraveyardIndices();
    if (selected.includes(graveyardIndex)) {
      this.costAlternativeSelectedGraveyardIndices.set(selected.filter(index => index !== graveyardIndex));
    } else if (selected.length < this.pickingCostAlternative!.count) {
      this.costAlternativeSelectedGraveyardIndices.set([...selected, graveyardIndex]);
    }
  }

  confirmCostAlternativeGraveyardCards(): void {
    const option = this.pickingCostAlternative;
    const selected = this.costAlternativeSelectedGraveyardIndices();
    if (!option || !this.pickingCostAlternativeGraveyardCards || selected.length !== option.count) return;
    this.completeCostAlternative(option, { graveyardCardIndices: selected });
  }

  /** Abandons the cast: whichever zone it was cast from and whatever cost was announced before the choice. */
  cancelCostAlternative(): void {
    this.pendingCommandCardId = null;
    this.pendingHandAdventure = false;
    this.pendingHandOwnerId = null;
    this.pendingZoneCastCardId = null;
    this.pendingZoneCard = null;
    this.clearZoneCastSource();
    this.resetAlternateCostState();
    this.pendingAlternativeCostId = null;
    this.pendingKicked = false;
    this.pendingBuyback = false;
    this.pendingPhyrexianLifeCount = null;
    this.resetCostAlternativeChoice();
    this.pendingCostAlternative = null;
  }

  private completeCostAlternative(option: AdditionalCostAlternativeView,
                                  picked: { permanentIds?: string[]; handCardIndex?: number; graveyardCardIndices?: number[] }): void {
    const index = this.costAlternativeCardIndex;
    const continueCast = this.costAlternativeContinuation;
    this.pendingCostAlternative = {
      cardId: this.costAlternativeCardId,
      kind: option.kind,
      key: option.key ?? null,
      manaCost: option.manaCost,
      permanentIds: picked.permanentIds ?? [],
      handCardIndex: picked.handCardIndex ?? null,
      graveyardCardIndices: picked.graveyardCardIndices ?? [],
    };
    this.resetCostAlternativeChoice();
    if (continueCast) {
      continueCast();
    } else {
      this.continuePlayCard(index);
    }
  }

  private resetCostAlternativeChoice(): void {
    this.choosingCostAlternative = false;
    this.costAlternativeCardIndex = -1;
    this.costAlternativeCardId = null;
    this.costAlternativeContinuation = null;
    this.costAlternativeCardName = '';
    this.costAlternativeOptions = [];
    this.pickingCostAlternative = null;
    this.costAlternativeSelectedPermanentIds.set([]);
    this.costAlternativeSelectedGraveyardIndices.set([]);
  }

  toggleAdditionalSacrifice(permanentId: string): void {
    if (!this.choosingAdditionalSacrifice) return;
    this.additionalSacrificeSelectedId.set(
      this.additionalSacrificeSelectedId() === permanentId ? null : permanentId);
  }

  isAdditionalSacrificeSelected(permanentId: string): boolean {
    return this.choosingAdditionalSacrifice && this.additionalSacrificeSelectedId() === permanentId;
  }

  confirmAdditionalSacrifice(): void {
    const selectedId = this.additionalSacrificeSelectedId();
    if (!this.choosingAdditionalSacrifice || selectedId == null) return;
    const savedIndex = this.additionalSacrificeCardIndex;
    this.pendingAdditionalSacrificePermanentId = selectedId;
    this.choosingAdditionalSacrifice = false;
    this.additionalSacrificeCardIndex = -1;
    this.additionalSacrificeCardName = '';
    this.additionalSacrificeSelectedId.set(null);
    const withoutX = this.alternativeCostHasNoX();
    this.resetAlternateCostState();
    // The cast still announces its kicker and buyback and makes its choices (CR 601.2b, 601.2c)
    this.pendingAlternateCost = true;
    this.pendingAlternativeCostWithoutX = withoutX;
    this.continueAfterAlternativeCost(savedIndex, false);
  }

  cancelAdditionalSacrifice(): void {
    this.pendingCommandCardId = null;
    this.pendingHandAdventure = false;
    this.pendingHandOwnerId = null;
    this.choosingAdditionalSacrifice = false;
    this.additionalSacrificeCardIndex = -1;
    this.additionalSacrificeCardName = '';
    this.additionalSacrificeSelectedId.set(null);
    this.pendingAdditionalSacrificePermanentId = null;
    this.resetAlternateCostState();
  }

  /** Pays the alternative cost {@code option}, one of several the card has, as the one named with the cast. */
  choosePayAlternativeCostOption(option: AlternativeCostView): void {
    this.pendingAlternativeCostId = option.id;
    this.applyAlternativeCost(option);
    this.alternativeCostOptions = [];
    this.choosePayAlternateCost();
  }

  /** Collects what {@code option} takes when the alternative cost paid is that one. */
  private applyAlternativeCost(option: AlternativeCostView): void {
    this.alternateCostSacrificeCount = option.sacrificeCount;
    this.alternateCostLifePayment = option.lifePayment;
    this.alternateCostTapCount = option.tapCount;
    this.alternateCostReturnCount = option.returnCount;
    this.alternateCostManaCost = option.manaCost ?? '';
    this.alternateCostExileHandCount = option.exileHandCount;
    this.alternateCostExileHandLabel = option.exileHandLabel ?? '';
    this.alternateCostRevealsHandCard = option.revealsHandCard;
    this.alternateCostDiscardsHandCard = option.discardsHandCard;
    this.alternateCostRequiresTarget = option.requiresTarget ?? false;
    this.alternateCostCollectEvidenceAmount = option.collectEvidenceAmount ?? 0;
    this.alternateCostCollectEvidence = this.alternateCostCollectEvidenceAmount > 0;
  }

  /** What paying {@code option} takes, for its button: its name, mana, life, energy and the objects it uses. */
  alternativeCostOptionText(option: AlternativeCostView): string {
    const parts: string[] = [option.label];
    if (option.manaCost) parts.push(option.manaCost);
    if (option.lifePayment > 0) parts.push(`pay ${option.lifePayment} life`);
    if ((option.energyPayment ?? 0) > 0) parts.push(`pay ${option.energyPayment} energy`);
    if (option.sacrificeCount > 0) parts.push(`sacrifice ${option.sacrificeCount}`);
    if (option.tapCount > 0) parts.push(`tap ${option.tapCount}`);
    if (option.returnCount > 0) parts.push(`return ${option.returnCount}`);
    if (option.exileHandCount > 0) {
      const verb = option.revealsHandCard ? 'reveal' : option.discardsHandCard ? 'discard' : 'exile';
      parts.push(`${verb} ${option.exileHandLabel || 'a card'} from hand`);
    }
    if ((option.collectEvidenceAmount ?? 0) > 0) parts.push(`collect evidence ${option.collectEvidenceAmount}`);
    if (option.requiresTarget) parts.push('enchanting a creature');
    return parts.join(', ');
  }

  /** Casts the card the alternative-cost prompt is for as its Adventure (CR 716.3): the rest of the cast reads the
      Adventure's characteristics alone (CR 716.3a), its alternative costs included, which are offered next, and is
      sent with `adventure`. */
  choosePayAdventure(): void {
    this.castAsAdventure('own');
  }

  /** Casts the card the alternative-cost prompt is for as the second Adventure a static effect grants it (Starting
      Town NPC) rather than its own, the one the player chooses (CR 716.3); the cast is sent with `grantedAdventure`. */
  choosePayGrantedAdventure(): void {
    this.castAsAdventure('granted');
  }

  private castAsAdventure(which: 'own' | 'granted'): void {
    const index = this.alternateCostCardIndex;
    this.pendingAlternativeCostId = null;
    this.resetAlternateCostState();
    this.pendingHandAdventure = which;
    // An alternative cost may pay for the Adventure (CR 118.9): the Adventure's own, asked about now
    this.beginAlternativeCostChoice(index);
  }

  choosePayAlternateCost(): void {
    this.choosingAlternateCost = false;
    // The total cost is the alternative cost plus every additional cost, so an "[A] or [B]" one is still announced
    // (CR 601.2b, 601.2f). Plotting isn't casting, and a face-down spell has no additional cost of its card's.
    const alternateCostCard = this.castingCard(this.alternateCostCardIndex);
    if (alternateCostCard && !this.alternateCostIsPlot && !alternateCostCard.keywords?.includes('MORPH')
        && (this.castFaceView(alternateCostCard).additionalCostAlternatives?.length ?? 0) > 0
        && this.pendingCostAlternative?.cardId !== (alternateCostCard.id ?? null)) {
      this.beginCostAlternativeChoice(alternateCostCard, this.alternateCostCardIndex,
        () => this.choosePayAlternateCost());
      return;
    }
    if (this.alternateCostCollectEvidence) {
      this.selectingAlternateCostGraveyardCards = true;
      this.alternateCostSelectedGraveyardIndices.set([]);
      return;
    }
    const battlefieldNeeded = this.alternateCostSacrificeCount + this.alternateCostTapCount + this.alternateCostReturnCount;
    if (battlefieldNeeded > 0) {
      this.selectingAlternateCostCreatures = true;
      this.alternateCostSelectedIds.set([]);
      return;
    }
    const savedIndex = this.alternateCostCardIndex;
    const card = this.castingCard(savedIndex);
    if (card?.additionalSacrificeCreature) {
      this.choosingAdditionalSacrifice = true;
      this.additionalSacrificeCardIndex = savedIndex;
      this.additionalSacrificeCardName = card.name;
      this.additionalSacrificeSelectedId.set(null);
      return;
    }
    if (this.alternateCostExileHandCount > 0) {
      this.selectingAlternateCostHandCard = true;
      return;
    }
    if (this.alternateCostRequiresTarget) {
      const savedIndex = this.alternateCostCardIndex;
      const g = this.gameSignal();
      const card = this.castingCard(savedIndex);
      this.resetAlternateCostState();
      if (card) {
        this.enterBestowTargeting(card, savedIndex);
      }
      return;
    }
    // Plotting, the card's printed alternative, is a special action rather than a cast: the request asks for it alone
    // and names no cost (CR 116.2k)
    if (this.alternateCostIsPlot && (this.pendingAlternativeCostId ?? 'printed') === 'printed') {
      this.pendingAlternativeCostId = null;
      this.sendMessage({ type: MessageType.PLAY_CARD, cardIndex: savedIndex, plot: true });
      this.resetAlternateCostState();
      return;
    }
    // Alternate cost with no permanent or hand payment. A face-down spell announces nothing more; any other cast
    // still announces its kicker and buyback and makes its choices (CR 601.2b).
    const morph = this.castingCard(this.alternateCostCardIndex)?.keywords?.includes('MORPH') ?? false;
    if (!morph) {
      const withoutX = this.alternativeCostHasNoX();
      this.resetAlternateCostState();
      this.pendingAlternateCost = true;
      this.pendingAlternativeCostWithoutX = withoutX;
      this.continueAfterAlternativeCost(savedIndex, false);
      return;
    }
    const msg: PlayCardMessage = {
      type: MessageType.PLAY_CARD,
      cardIndex: this.alternateCostCardIndex,
      alternateCost: true,
      morph
    };
    this.addPendingCostAlternativeToMsg(msg, this.alternateCostCardIndex);
    this.addPendingCastFaceToMsg(msg);
    this.sendMessage(msg);
    this.resetAlternateCostState();
  }

  /** Hand-card click while paying an exile- or discard-from-hand alternate casting cost. */
  selectAlternateCostHandCard(handIndex: number): void {
    if (!this.selectingAlternateCostHandCard) return;
    if (!this.pendingCommandCardId && !this.pendingHandOwnerId && handIndex === this.alternateCostCardIndex) return;
    if (this.pendingAlternateHandCardIndices.includes(handIndex)) return;
    if (!this.alternateCostDiscardsHandCard && this.alternateCostExileHandCount > 1) {
      const selected = this.alternateCostSelectedHandIndices();
      if (selected.includes(handIndex)) {
        this.alternateCostSelectedHandIndices.set(selected.filter(index => index !== handIndex));
      } else if (selected.length < this.alternateCostExileHandCount) {
        this.alternateCostSelectedHandIndices.set([...selected, handIndex]);
      }
      return;
    }
    if (this.pendingAlternateHandCardIndices.includes(handIndex)) return;
    const spellIndex = this.alternateCostCardIndex;
    this.pendingAlternateHandCardIndices.push(handIndex);
    const requiredHandCardCount = this.alternateCostDiscardsHandCard
      ? Math.max(1, this.alternateCostExileHandCount) : 1;
    if (this.pendingAlternateHandCardIndices.length < requiredHandCardCount) return;
    this.pendingAlternateExileHandIndex = this.pendingAlternateHandCardIndices[0] ?? handIndex;
    this.pendingAlternateHandCardIndices = this.pendingAlternateHandCardIndices.slice(1);
    this.pendingAlternateHandCardDiscards = this.alternateCostDiscardsHandCard;
    // An exiled card's mana value may have to be X (the Shoals), so only a discard leaves X at 0
    this.pendingAlternativeCostWithoutX = this.alternateCostDiscardsHandCard && this.alternativeCostHasNoX();
    this.selectingAlternateCostHandCard = false;
    this.choosingAlternateCost = false;
    this.selectingAlternateCostCreatures = false;
    // Keep spell index; clear other alternate UI state but preserve pending exile index.
    this.alternateCostCardIndex = -1;
    this.alternateCostCardName = '';
    this.alternateCostSacrificeCount = 0;
    this.alternateCostLifePayment = 0;
    this.alternateCostTapCount = 0;
    this.alternateCostReturnCount = 0;
    this.alternateCostManaCost = '';
    this.alternateCostExileHandCount = 0;
    this.alternateCostExileHandLabel = '';
    this.alternateCostRevealsHandCard = false;
    this.alternateCostDiscardsHandCard = false;
    this.alternateCostRequiresTarget = false;
    this.alternateCostSelectedIds.set([]);
    this.continueAfterAlternativeCost(spellIndex, false);
  }

  isAlternateCostHandCardSelected(handIndex: number): boolean {
    return this.alternateCostSelectedHandIndices().includes(handIndex);
  }

  confirmAlternateCostHandCards(): void {
    if (!this.selectingAlternateCostHandCard || this.alternateCostExileHandCount <= 1) return;
    const selected = this.alternateCostSelectedHandIndices();
    if (selected.length !== this.alternateCostExileHandCount) return;
    const spellIndex = this.alternateCostCardIndex;
    this.resetAlternateCostState();
    this.pendingAlternateExileHandIndex = selected[0];
    this.pendingAlternateExileHandIndices = selected;
    this.continueAfterAlternativeCost(spellIndex, false);
  }

  get alternateCostGraveyardCards(): Card[] {
    const game = this.gameSignal();
    const playerIndex = game?.playerIds.indexOf(this.websocketService.currentUser?.userId ?? '') ?? -1;
    return playerIndex >= 0 ? game?.graveyards[playerIndex] ?? [] : [];
  }

  toggleAlternateCostGraveyardCard(graveyardIndex: number): void {
    if (!this.selectingAlternateCostGraveyardCards) return;
    if (!this.alternateCostGraveyardCards[graveyardIndex]) return;
    const selected = this.alternateCostSelectedGraveyardIndices();
    this.alternateCostSelectedGraveyardIndices.set(
      selected.includes(graveyardIndex)
        ? selected.filter(index => index !== graveyardIndex)
        : [...selected, graveyardIndex]);
  }

  isAlternateCostGraveyardCardSelected(graveyardIndex: number): boolean {
    return this.alternateCostSelectedGraveyardIndices().includes(graveyardIndex);
  }

  alternateCostSelectedGraveyardManaValue(): number {
    return this.alternateCostSelectedGraveyardIndices()
      .reduce((total, index) => total + this.cardManaValue(this.alternateCostGraveyardCards[index]), 0);
  }

  confirmAlternateCostGraveyardCards(): void {
    if (!this.selectingAlternateCostGraveyardCards
        || this.alternateCostSelectedGraveyardManaValue() < this.alternateCostCollectEvidenceAmount) return;
    const spellIndex = this.alternateCostCardIndex;
    const selected = [...this.alternateCostSelectedGraveyardIndices()];
    this.resetAlternateCostState();
    this.pendingAlternateExileGraveyardIndices = selected;
    this.pendingAlternativeCostWithoutX = true;
    this.continueAfterAlternativeCost(spellIndex, false);
  }

  cancelAlternateCostGraveyardCards(): void {
    this.pendingCommandCardId = null;
    this.pendingHandAdventure = false;
    this.pendingHandOwnerId = null;
    this.resetAlternateCostState();
  }

  private cardManaValue(card: Card | undefined): number {
    if (!card?.manaCost) return 0;
    return (card.manaCost.match(/\{([^}]+)\}/g) ?? []).reduce((total, symbol) => {
      const value = symbol.slice(1, -1);
      const numeric = Number.parseInt(value, 10);
      return total + (Number.isNaN(numeric) ? value === 'X' ? 0 : 1 : numeric);
    }, 0);
  }

  toggleAlternateCostCreature(permanentId: string): void {
    if (!this.selectingAlternateCostCreatures) return;
    const totalNeeded = this.alternateCostSacrificeCount + this.alternateCostTapCount + this.alternateCostReturnCount;
    const current = this.alternateCostSelectedIds();
    if (current.includes(permanentId)) {
      this.alternateCostSelectedIds.set(current.filter(id => id !== permanentId));
    } else {
      if (current.length >= totalNeeded) return;
      this.alternateCostSelectedIds.set([...current, permanentId]);
    }
  }

  isAlternateCostSelected(permanentId: string): boolean {
    return this.alternateCostSelectedIds().includes(permanentId);
  }

  confirmAlternateCost(): void {
    if (!this.selectingAlternateCostCreatures) return;
    const totalNeeded = this.alternateCostSacrificeCount + this.alternateCostTapCount + this.alternateCostReturnCount;
    const selected = this.alternateCostSelectedIds();
    if (selected.length !== totalNeeded) return;
    const spellIndex = this.alternateCostCardIndex;
    const withoutX = this.alternativeCostHasNoX();
    this.resetAlternateCostState();
    // The cast still announces its kicker and buyback and makes its choices (CR 601.2b, 601.2c)
    this.pendingAlternateCostPermanentIds = [...selected];
    this.pendingAlternativeCostWithoutX = withoutX;
    this.continueAfterAlternativeCost(spellIndex, false);
  }

  /** Whether the alternative cost being paid has no {X}, which leaves 0 the only X (CR 107.3b). */
  private alternativeCostHasNoX(): boolean {
    return !this.alternateCostManaCost.includes('{X}');
  }

  cancelAlternateCost(): void {
    this.pendingCommandCardId = null;
    this.pendingHandAdventure = false;
    this.pendingHandOwnerId = null;
    this.pendingAlternativeCostId = null;
    this.resetAlternateCostState();
  }

  private resetAlternateCostState(): void {
    this.choosingAlternateCost = false;
    this.alternateCostAdventure = null;
    this.alternateCostGrantedAdventure = null;
    this.alternativeCostOptions = [];
    this.selectingAlternateCostCreatures = false;
    this.selectingAlternateCostHandCard = false;
    this.selectingAlternateCostGraveyardCards = false;
    this.alternateCostCardIndex = -1;
    this.alternateCostCardName = '';
    this.alternateCostSacrificeCount = 0;
    this.alternateCostLifePayment = 0;
    this.alternateCostTapCount = 0;
    this.alternateCostReturnCount = 0;
    this.alternateCostManaCost = '';
    this.alternateCostIsPlot = false;
    this.alternateCostExileHandCount = 0;
    this.alternateCostExileHandLabel = '';
    this.alternateCostRevealsHandCard = false;
    this.alternateCostDiscardsHandCard = false;
    this.alternateCostRequiresTarget = false;
    this.alternateCostCollectEvidence = false;
    this.alternateCostCollectEvidenceAmount = 0;
    this.alternateCostSelectedIds.set([]);
    this.alternateCostSelectedHandIndices.set([]);
    this.alternateCostSelectedGraveyardIndices.set([]);
    this.pendingAlternateExileHandIndex = null;
    this.pendingAlternateHandCardIndices = [];
    this.pendingAlternateHandCardDiscards = false;
    this.pendingAlternateExileHandIndices = [];
    this.pendingAlternateCost = false;
    this.pendingAlternateCostPermanentIds = [];
    this.pendingAlternativeCostWithoutX = false;
  }

  toggleExileCounterCostPermanent(permanentId: string): void {
    if (!this.selectingExileCounterCost) return;
    const current = this.exileCounterCostSelectedIds();
    const permanent = this.myBattlefieldFn().find(p => p.id === permanentId);
    const available = permanent ? Object.values(permanent.counters ?? {}).reduce((sum, n) => sum + n, 0) : 0;
    const selectedForPermanent = current.filter(id => id === permanentId).length;
    if (current.length < this.exileCounterCostRequired && selectedForPermanent < available) {
      this.exileCounterCostSelectedIds.set([...current, permanentId]);
      return;
    }
    const existingIndex = current.indexOf(permanentId);
    if (existingIndex >= 0) {
      this.exileCounterCostSelectedIds.set([
        ...current.slice(0, existingIndex), ...current.slice(existingIndex + 1)
      ]);
    }
  }

  isExileCounterCostSelected(permanentId: string): boolean {
    return this.exileCounterCostSelectedIds().includes(permanentId);
  }

  selectedExileCounterCostCount(permanentId: string): number {
    return this.exileCounterCostSelectedIds().filter(id => id === permanentId).length;
  }

  confirmExileCounterCost(): void {
    if (!this.selectingExileCounterCost) return;
    const selected = this.exileCounterCostSelectedIds();
    if (selected.length !== this.exileCounterCostRequired || !this.pendingZoneCard) return;
    const card = this.pendingZoneCard;
    this.pendingExileCounterCostPermanentIds = [...selected];
    this.selectingExileCounterCost = false;
    this.exileCounterCostCardName = '';
    this.exileCounterCostRequired = 0;
    this.exileCounterCostSelectedIds.set([]);
    this.continueZonePlay(card);
  }

  cancelExileCounterCost(): void {
    this.pendingCommandCardId = null;
    this.pendingHandAdventure = false;
    this.pendingHandOwnerId = null;
    this.selectingExileCounterCost = false;
    this.exileCounterCostCardName = '';
    this.exileCounterCostRequired = 0;
    this.exileCounterCostSelectedIds.set([]);
    this.pendingExileCounterCostPermanentIds = [];
    this.pendingZoneCard = null;
    this.pendingFromExileCardId = null;
    this.pendingFromExileFlashforward = false;
    this.pendingFromExileAdventure = false;
  }

  // ========== Tap / ability activation ==========

  tapPermanent(index: number): void {
    const g = this.gameSignal();
    if (g && this.canTapPermanent(index)) {
      const perm = this.myBattlefieldFn()[index];
      if (!perm) return;
      this.offerAbilities(index, perm, this.offeredAbilities(perm, true));
    }
  }

  /** Clicking another player's permanent: offers its abilities that any player may activate. */
  activateOpponentPermanentAbility(index: number): void {
    if (!this.canActivateOpponentPermanent(index)) return;
    const perm = this.opponentBattlefieldFn()[index];
    if (!perm) return;
    this.offerAbilities(index, perm, this.offeredAbilities(perm, false));
  }

  /** Whether another player's permanent has an ability the player may activate right now. */
  canActivateOpponentPermanent(index: number): boolean {
    const perm = this.opponentBattlefieldFn()[index];
    return perm != null && this.canActivateAbilityOf(perm, this.offeredAbilities(perm, false));
  }

  /** Activates the one usable ability of {@code perm} that {@code offered} admits, or opens the
      picker when there are several. {@code index} is the permanent's index on its controller's
      battlefield as the client shows it. */
  private offerAbilities(index: number, perm: Permanent,
                         offered: (a: ActivatedAbilityView, i: number) => boolean): void {
    const abilities = perm.card.activatedAbilities;

    // While paying for a held-back cast/activation only mana production is actionable —
    // starting another non-mana activation would clobber the held message.
    const paying = this.payingForCast || this.payingForAbility;

    // Filter to usable abilities
    const usable = abilities.filter((a, i) => offered(a, i) && this.abilityUsableNow(perm, a, paying));
    if (usable.length === 0) {
      return;
    }

    if (usable.length === 1) {
      // Single usable ability — activate directly
      const abilityIndex = abilities.indexOf(usable[0]);
      this.activateAbilityAtIndex(index, abilityIndex, perm);
    } else {
      // Multiple options — show picker
      this.choosingAbility = true;
      this.abilityChoicePermanentIndex = index;
      this.abilityChoiceSourceId = this.isOwnPermanent(perm) ? null : perm.id;
      this.abilityChoices = abilities
        .map((a, i) => ({ ability: a, index: i, usable: this.abilityUsableNow(perm, a, paying) }))
        .filter(choice => offered(choice.ability, choice.index));
    }
  }

  /** The abilities of {@code perm} the player may activate by who may activate them: on their own
      permanent all of them, on another player's those any player may activate, less those the
      server bars them from (Soul Ransom to its controller, an owner-only ability to a non-owner). */
  private offeredAbilities(perm: Permanent, own: boolean): (a: ActivatedAbilityView, i: number) => boolean {
    const barred = this.gameSignal()?.barredAbilityIndices?.[perm.id] ?? [];
    return (a, i) => (own || !!a.activatableByAnyPlayer) && !barred.includes(i);
  }

  private isOwnPermanent(perm: Permanent): boolean {
    return this.myBattlefieldFn().some(p => p.id === perm.id);
  }

  /** The source of the activation in progress: the other player's permanent it names by ID, or
      the player's own permanent at {@code permanentIndex}. */
  private abilitySource(permanentIndex: number): Permanent | undefined {
    if (this.abilitySourceId) {
      return this.opponentBattlefieldFn().find(p => p.id === this.abilitySourceId);
    }
    return this.myBattlefieldFn()[permanentIndex];
  }

  /** Whether the ability is a legal click right now: any usable ability normally, but only
      strictly affordable mana abilities while a cast/activation payment is in progress. */
  private abilityUsableNow(perm: Permanent, ability: ActivatedAbilityView, paying: boolean): boolean {
    if (paying) {
      return ability.isManaAbility && this.canUseAbility(perm, ability, false);
    }
    return this.canUseAbility(perm, ability);
  }

  canUseAbility(perm: Permanent, ability: ActivatedAbilityView, allowPotentialMana = true): boolean {
    if (ability.loyaltyCost != null || ability.variableLoyaltyCost) {
      const g = this.gameSignal();
      if (!g) return false;
      const myId = this.websocketService.currentUser?.userId;
      // Sorcery-speed: must be active player
      if (g.activePlayerId !== myId) return false;
      // Main phase only
      if (g.currentStep !== 'PRECOMBAT_MAIN' && g.currentStep !== 'POSTCOMBAT_MAIN') return false;
      // Stack must be empty
      if (g.stack.length > 0) return false;
      // Variable loyalty cost: just need the planeswalker to exist (X can be 0)
      if (ability.variableLoyaltyCost) return true;
      // Negative loyalty cost: check sufficient loyalty
      if (ability.loyaltyCost! < 0 && (perm.counters?.['LOYALTY'] ?? 0) < Math.abs(ability.loyaltyCost!)) return false;
      return true;
    }
    if (ability.requiresTap) {
      if (perm.tapped) return false;
      if (perm.summoningSick && isPermanentCreature(perm)) return false;
    }
    if (ability.requiresXValue) {
      const available = ability.xValueFromWaterbendCost
        ? this.availableWaterbendXValue(perm, ability)
        : this.availableXValue(perm, ability);
      const minimum = ability.xValueMin
        ?? (ability.xValueFromCardsInHandColor ? 0 : 1);
      if (available < minimum) return false;
    }
    if (ability.manaCost && !this.canPayManaCost(ability.manaCost, ability.xValueMin ?? 0)
        && !(allowPotentialMana && this.isPotentiallyPayableAbility(perm, ability))) return false;
    return true;
  }

  /** +1/+1 counters the ability's X may draw on: those on the source, or — for a
      "from among creatures you control" cost — those on every creature the player controls. */
  private availableXCounters(perm: Permanent, ability: ActivatedAbilityView): number {
    if (!ability.xValueFromControlledCreatureCounters) return perm.counters?.['PLUS_ONE_PLUS_ONE'] ?? 0;
    return this.myBattlefieldFn()
      .filter(p => isPermanentCreature(p))
      .reduce((sum, p) => sum + (p.counters?.['PLUS_ONE_PLUS_ONE'] ?? 0), 0);
  }

  private availableXValue(perm: Permanent, ability: ActivatedAbilityView): number {
    if (ability.xValueFromEnergyCounters) {
      const game = this.gameSignal();
      const playerIndex = game?.playerIds.indexOf(this.websocketService.currentUser?.userId ?? '') ?? -1;
      return playerIndex >= 0 ? game?.energyCounters?.[playerIndex] ?? 0 : 0;
    }
    if (ability.xValueFromCardsInHandColor) {
      return this.gameSignal()?.hand?.filter(card =>
        card.colors?.includes(ability.xValueFromCardsInHandColor!)).length ?? 0;
    }
    return this.availableXCounters(perm, ability);
  }

  private availableWaterbendXValue(perm: Permanent, ability: ActivatedAbilityView): number {
    const eligiblePermanents = this.myBattlefieldFn().filter(permanent =>
      !permanent.tapped
      && (!ability.requiresTap || permanent.id !== perm.id)
      && (isPermanentArtifact(permanent) || isPermanentCreature(permanent))
    ).length;
    return this.totalManaFn() + eligiblePermanents;
  }

  /** MTGO-style: an ability whose cost exceeds the floating pool is still activatable when
      the server marked it payable after tapping every untapped mana source — activating it
      enters payment mode. The server list is the activated-ability counterpart of
      potentialPlayableCardIndices: color-aware and dual-land-correct. */
  private isPotentiallyPayableAbility(perm: Permanent, ability: ActivatedAbilityView): boolean {
    const indices = this.potentialPayableAbilityIndicesFn()[perm.id];
    if (!indices) return false;
    const abilityIndex = perm.card.activatedAbilities.indexOf(ability);
    return abilityIndex >= 0 && indices.includes(abilityIndex);
  }

  private canPayManaCost(manaCost: string, extraGeneric = 0): boolean {
    const g = this.gameSignal();
    if (!g) return false;
    const pool = g.manaPool;
    const symbols = manaCost.match(/\{([^}]+)\}/g) || [];
    const coloredSymbols = ['W', 'U', 'B', 'R', 'G', 'C'];
    const coloredNeeded: Record<string, number> = {};
    let genericNeeded = extraGeneric;
    for (const sym of symbols) {
      const inner = sym.slice(1, -1);
      if (inner === 'X' || inner === 'T') continue;
      // Phyrexian mana (e.g. R/P) is always payable with 2 life — skip it
      if (inner.endsWith('/P')) continue;
      if (coloredSymbols.includes(inner)) {
        coloredNeeded[inner] = (coloredNeeded[inner] ?? 0) + 1;
      } else {
        const num = parseInt(inner);
        if (!isNaN(num)) genericNeeded += num;
      }
    }
    // Check each colored requirement
    let totalUsed = 0;
    for (const [color, needed] of Object.entries(coloredNeeded)) {
      if ((pool[color] ?? 0) < needed) return false;
      totalUsed += needed;
    }
    // Check generic requirement against remaining mana
    const totalAvailable = Object.values(pool).reduce((sum, v) => sum + v, 0);
    if (totalAvailable - totalUsed < genericNeeded) return false;
    return true;
  }

  activateAbilityAtIndex(permanentIndex: number, abilityIndex: number, perm: Permanent): void {
    const ability = perm.card.activatedAbilities[abilityIndex];
    const sourceId = this.isOwnPermanent(perm) ? null : perm.id;
    // Every branch that returns below waits for a choice (mode, X, target) and owns the activation
    // source from here on. Only the immediate send at the end leaves it alone: a mana ability
    // tapped in the middle of another activation's choice must not redirect that activation.
    const previousSourceId = this.abilitySourceId;
    this.abilitySourceId = sourceId;

    if ((ability.modalChoicesRequired ?? 0) > 0 && (ability.modalOptions?.length ?? 0) > 0) {
      this.choosingMode = true;
      this.modeForAbility = true;
      this.modeAbilityPermanentIndex = permanentIndex;
      this.modeAbilityIndex = abilityIndex;
      this.modeCardIndex = -1;
      this.modeCardName = perm.card.name;
      this.modeOptions = ability.modalOptions ?? [];
      this.modeChoicesRequired = ability.modalChoicesRequired ?? 1;
      this.modeChoicesMax = ability.modalChoicesMax ?? this.modeChoicesRequired;
      this.modeOptional = false;
      this.modeModesMayRepeat = false;
      this.modeSelectedIndices = [];
      return;
    }

    if (ability.requiresXValue) {
      this.choosingXValue = true;
      this.xValueCardIndex = permanentIndex;
      this.xValueCardName = perm.card.name;
      this.xValueInput = ability.xValueFromCardsInHandColor ? 0 : (ability.xValueMin ?? 1);
      this.xValueMaximum = ability.xValueFromWaterbendCost
        ? this.availableWaterbendXValue(perm, ability)
        : this.availableXValue(perm, ability);
      this.targetingForAbility = true;
      this.targetingAbilityIndex = abilityIndex;
      return;
    }

    // Check for variable loyalty cost (-X)
    if (ability.variableLoyaltyCost) {
      this.choosingXValue = true;
      this.xValueCardIndex = permanentIndex;
      this.xValueCardName = perm.card.name;
      this.xValueInput = 0;
      this.xValueMaximum = perm.counters?.['LOYALTY'] ?? 0;
      this.targetingForAbility = true;
      this.targetingAbilityIndex = abilityIndex;
      return;
    }

    // Remove-X-counters cost (Night Dealings): X is capped by the counters on the permanent, and
    // the mana cost is paid separately, so this is a counter prompt rather than a mana one.
    if (ability.variableCounterCostType) {
      this.choosingXValue = true;
      this.xValueCardIndex = permanentIndex;
      this.xValueCardName = perm.card.name;
      this.xValueInput = 0;
      this.xValueMaximum = perm.counters?.[ability.variableCounterCostType] ?? 0;
      this.targetingForAbility = true;
      this.targetingAbilityIndex = abilityIndex;
      return;
    }

    // Check for X cost
    const hasXCost = ability.manaCost?.includes('{X}') ?? false;
    if (hasXCost) {
      const baseCost = (ability.manaCost ?? '').replace('{X}', '');
      let base = 0;
      const matches = baseCost.match(/\{([^}]+)\}/g) || [];
      for (const m of matches) {
        const inner = m.slice(1, -1);
        const num = parseInt(inner);
        base += isNaN(num) ? 1 : num;
      }
      this.choosingXValue = true;
      this.xValueCardIndex = permanentIndex;
      this.xValueCardName = perm.card.name;
      this.xValueInput = ability.xValueMin ?? 0;
      // X can be paid MTGO-style by tapping more lands after announcing, so the cap is
      // the potential mana (pool + untapped sources), not just what's floating now.
      this.xValueMaximum = Math.max(0, Math.max(this.totalManaFn(), this.potentialTotalManaFn()) - base
        - (this.pendingCommandCardId ? (this.gameSignal()?.commander?.tax[this.pendingCommandCardId] ?? 0) : 0));
      this.targetingForAbility = true;
      this.targetingAbilityIndex = abilityIndex;
      return;
    }

    // Check for spell targeting (counter spells from abilities)
    if (ability.needsSpellTarget) {
      this.targetingSpell = true;
      this.targetingSpellCardIndex = permanentIndex;
      this.targetingSpellCardName = perm.card.name;
      this.targetingForAbility = true;
      this.targetingAbilityIndex = abilityIndex;
      this.validTargetIds.set(new Set());
      this.sendValidTargetsRequest(null, permanentIndex, abilityIndex);
      return;
    }

    // Check for targeting — request valid targets from backend
    if (ability.needsTarget) {
      this.targetingCardIndex = permanentIndex;
      this.targetingCardName = perm.card.name;
      this.targetingForAbility = true;
      this.targetingAbilityIndex = abilityIndex;
      this.pendingAbilityXValue = null;
      this.multiTargetCardIndex = permanentIndex;
      this.multiTargetCardName = perm.card.name;
      this.sendValidTargetsRequest(null, permanentIndex, abilityIndex);
      return;
    }

    // No target or X needed — send immediately (or enter payment mode if unaffordable)
    this.abilitySourceId = previousSourceId;
    this.sendActivateAbilityMessage({
      type: MessageType.ACTIVATE_ABILITY,
      permanentIndex,
      abilityIndex
    }, sourceId);
  }

  chooseAbility(choice: { ability: ActivatedAbilityView; index: number; usable: boolean }): void {
    if (!choice.usable) return;
    const perm = this.abilityChoiceSourceId
      ? this.opponentBattlefieldFn().find(p => p.id === this.abilityChoiceSourceId)
      : this.myBattlefieldFn()[this.abilityChoicePermanentIndex];
    if (!perm) return;
    this.activateAbilityAtIndex(this.abilityChoicePermanentIndex, choice.index, perm);
    this.choosingAbility = false;
    this.abilityChoicePermanentIndex = -1;
    this.abilityChoiceSourceId = null;
    this.abilityChoices = [];
  }

  cancelAbilityChoice(): void {
    this.pendingCommandCardId = null;
    this.pendingHandAdventure = false;
    this.pendingHandOwnerId = null;
    this.choosingAbility = false;
    this.abilityChoicePermanentIndex = -1;
    this.abilityChoiceSourceId = null;
    this.abilityChoices = [];
  }

  canTapPermanent(index: number): boolean {
    const perm = this.myBattlefieldFn()[index];
    return perm != null && this.canActivateAbilityOf(perm, this.offeredAbilities(perm, true));
  }

  /** Whether {@code perm} has an ability {@code offered} admits that the player can use now. */
  private canActivateAbilityOf(perm: Permanent,
                               offered: (a: ActivatedAbilityView, i: number) => boolean): boolean {
    if (!this.hasPriority) return false;
    // Mid-targeting: the player must lock in a target before they can tap mana.
    if (this.selectingCastTarget) return false;
    // The held activation's own {T} cost: tapping the source for mana would break the
    // pending activation, so it stays locked while its payment is in progress.
    if (this.payingForAbility && this.pendingActivationRequiresTap
        && perm.id === this.pendingActivationPermanentId) return false;
    const abilities = perm.card.activatedAbilities;
    // Check if any activated ability can be used right now, mana abilities included
    const paying = this.payingForCast || this.payingForAbility;
    return abilities.some((a, i) => offered(a, i) && this.abilityUsableNow(perm, a, paying));
  }
}

/** A modal spell cast whose modes are chosen, waiting for the X it announces beside them. */
interface PendingModalCast {
  cardIndex: number;
  cardName: string;
  card: Card | null;
  zoneCard: Card | null;
  encoded: number;
  chosen: ModalOptionView[];
}
