import { Injectable } from '@angular/core';
import { Observable, Subject } from 'rxjs';

export enum MessageType {
  ROLL_PLANAR_DIE = 'ROLL_PLANAR_DIE',
  ACTIVATE_PLANAR_ABILITY = 'ACTIVATE_PLANAR_ABILITY',
  LOGIN = 'LOGIN',
  CREATE_GAME = 'CREATE_GAME',
  JOIN_GAME = 'JOIN_GAME',
  LOGIN_SUCCESS = 'LOGIN_SUCCESS',
  LOGIN_FAILURE = 'LOGIN_FAILURE',
  REGISTER = 'REGISTER',
  REGISTER_SUCCESS = 'REGISTER_SUCCESS',
  REGISTER_FAILURE = 'REGISTER_FAILURE',
  TIMEOUT = 'TIMEOUT',
  GAME_JOINED = 'GAME_JOINED',
  ACTIVE_GAME_CHANGED = 'ACTIVE_GAME_CHANGED',
  OPPONENT_JOINED = 'OPPONENT_JOINED',
  NEW_GAME = 'NEW_GAME',
  GAME_UPDATED = 'GAME_UPDATED',
  PASS_PRIORITY = 'PASS_PRIORITY',
  GAME_STATE = 'GAME_STATE',
  KEEP_HAND = 'KEEP_HAND',
  TAKE_MULLIGAN = 'TAKE_MULLIGAN',
  MULLIGAN_RESOLVED = 'MULLIGAN_RESOLVED',
  SELECT_CARDS_TO_BOTTOM = 'SELECT_CARDS_TO_BOTTOM',
  BOTTOM_CARDS = 'BOTTOM_CARDS',
  PLAY_CARD = 'PLAY_CARD',
  BEGIN_CAST = 'BEGIN_CAST',
  CANCEL_CAST = 'CANCEL_CAST',
  TAP_PERMANENT = 'TAP_PERMANENT',
  SET_AUTO_STOPS = 'SET_AUTO_STOPS',
  DECLARE_ATTACKERS = 'DECLARE_ATTACKERS',
  DECLARE_BLOCKERS = 'DECLARE_BLOCKERS',
  AVAILABLE_ATTACKERS = 'AVAILABLE_ATTACKERS',
  AVAILABLE_BLOCKERS = 'AVAILABLE_BLOCKERS',
  GAME_OVER = 'GAME_OVER',
  INTERACTION_PROMPT = 'INTERACTION_PROMPT',
  INTERACTION_ANSWER = 'INTERACTION_ANSWER',
  ACTIVATE_ABILITY = 'ACTIVATE_ABILITY',
  ACTIVATE_EXILED_ABILITY = 'ACTIVATE_EXILED_ABILITY',
  ACTIVATE_GRAVEYARD_ABILITY = 'ACTIVATE_GRAVEYARD_ABILITY',
  ACTIVATE_HAND_ABILITY = 'ACTIVATE_HAND_ABILITY',
  REVEAL_SECRET_MISSION = 'REVEAL_SECRET_MISSION',
  REVEAL_HAND = 'REVEAL_HAND',
  REVEAL_LIBRARY_TOP = 'REVEAL_LIBRARY_TOP',
  REVEAL_PERMANENT = 'REVEAL_PERMANENT',
  ERROR = 'ERROR',
  CREATE_DRAFT = 'CREATE_DRAFT',
  DRAFT_JOINED = 'DRAFT_JOINED',
  DRAFT_PACK_UPDATE = 'DRAFT_PACK_UPDATE',
  DRAFT_PICK = 'DRAFT_PICK',
  DECK_BUILDING_STATE = 'DECK_BUILDING_STATE',
  SUBMIT_DECK = 'SUBMIT_DECK',
  TOURNAMENT_UPDATE = 'TOURNAMENT_UPDATE',
  TOURNAMENT_GAME_READY = 'TOURNAMENT_GAME_READY',
  DRAFT_FINISHED = 'DRAFT_FINISHED',
  COMBAT_DAMAGE_ASSIGNMENT = 'COMBAT_DAMAGE_ASSIGNMENT',
  COMBAT_DAMAGE_ASSIGNED = 'COMBAT_DAMAGE_ASSIGNED',
  REQUEST_CARD_LIST = 'REQUEST_CARD_LIST',
  CARD_LIST_RESPONSE = 'CARD_LIST_RESPONSE',
  VALID_TARGETS_REQUEST = 'VALID_TARGETS_REQUEST',
  VALID_TARGETS_RESPONSE = 'VALID_TARGETS_RESPONSE',
  PAY_SEARCH_TAX = 'PAY_SEARCH_TAX',
  PAY_DELAYED_TRIGGER_COST = 'PAY_DELAYED_TRIGGER_COST',
  REVERT_MANA_ACTIVATIONS = 'REVERT_MANA_ACTIVATIONS',
  SURRENDER = 'SURRENDER',
  LEAVE_GAME = 'LEAVE_GAME',
  LEAVE_DRAFT = 'LEAVE_DRAFT',
  LOBBY_GAMES_RESPONSE = 'LOBBY_GAMES_RESPONSE',
  GAME_REMOVED = 'GAME_REMOVED',
  LOAD_DECK = 'LOAD_DECK',
  LOAD_DECK_RESPONSE = 'LOAD_DECK_RESPONSE',
  VALIDATE_DECK = 'VALIDATE_DECK',
  VALIDATE_DECK_RESPONSE = 'VALIDATE_DECK_RESPONSE',
  SAVE_DECK = 'SAVE_DECK',
  SAVE_DECK_RESPONSE = 'SAVE_DECK_RESPONSE'
}

/** The group a {@link CostKey}'s part counts within; the server's `CostKey.Group`. */
export type CostKeyGroup = 'ADDITIONAL' | 'KICKER' | 'BUYBACK' | 'REPEATED' | 'ALTERNATIVE' | 'PERMISSION' | 'IMPOSED'
  | 'CASUALTY' | 'CONSPIRE' | 'SPLICE' | 'ABILITY';

/**
 * One cost of a cast, as the server lists it on the card view (`CostPartView.key`). `alternative` is the side of an
 * "[A] or [B]" cost, -1 (or left out) for none.
 */
export interface CostKey {
  group: CostKeyGroup;
  part: number;
  alternative?: number;
}

/** What a cost does with the objects its payment names; the server's `CostAction`. */
export type CostAction = 'SACRIFICE' | 'EXILE_PERMANENT' | 'TAP' | 'RETURN_TO_HAND' | 'REMOVE_COUNTERS'
  | 'PUT_COUNTERS' | 'DISCARD' | 'EXILE_FROM_GRAVEYARD' | 'BEHOLD' | 'FORAGE' | 'EXILE_FROM_HAND' | 'REVEAL'
  | 'PAY_LIFE' | 'PAY_MANA';

/** How many objects of one kind a cost's payment may name; the server's `Takes`. */
export type Takes = 'NONE' | 'ONE' | 'ANY';

/**
 * A request to play a card in one go; the server's `PlayCardRequest`. The client casts spells with a
 * {@link BeginCastMessage} and sends this only for what the server makes in one go: a land played from a graveyard,
 * foretelling and plotting (special actions, CR 116.2), and a face-down cast (CR 702.37c).
 */
export interface PlayCardMessage {
  type: MessageType.PLAY_CARD;
  cardIndex: number;
  targetId?: string | null;
  fromGraveyard?: boolean;
  fromExileCardId?: string;
  fromLibraryTop?: boolean;
  morph?: boolean;
  flashback?: boolean;
  castPermissionId?: string;
  foretell?: boolean;
  alternateCost?: boolean;
  prototyped?: boolean;
  /** Plots the card from hand, a special action rather than a cast, naming no cost (CR 116.2k). */
  plot?: boolean;
  commandCardId?: string;
  handOwnerId?: string;
  libraryOwnerId?: string;
  alternativeCostId?: string;
}

/**
 * Begins a cast naming only the card, where it is cast from and the way it is cast; the server's `BeginCastRequest`.
 * The server then asks each choice of the cast through interaction prompts whose `cast` names it (CR 601.2b). The
 * fields mean what they mean in a `PlayCardMessage`.
 */
export interface BeginCastMessage {
  type: MessageType.BEGIN_CAST;
  cardIndex: number;
  handOwnerId?: string;
  fromGraveyard?: boolean;
  fromExileCardId?: string;
  fromLibraryTop?: boolean;
  libraryOwnerId?: string;
  commandCardId?: string;
  alternativeCostId?: string;
  castPermissionId?: string;
  flashback?: boolean;
  adventure?: boolean;
  grantedAdventure?: boolean;
  alternateCost?: boolean;
  /** Casts a card with prototype prototyped, or, when false, with its normal characteristics (CR 719.3). */
  prototyped?: boolean;
}

/**
 * Gives up the cast whose question the player is being asked, when its prompt's `cast.cancellable` says it may be
 * (CR 734.1); the server's `CancelCastRequest`.
 */
export interface CancelCastMessage {
  type: MessageType.CANCEL_CAST;
}

/**
 * The cast an interaction prompt asks a question of: the spell as cast so far, the step asked (a `CastStep` name, or
 * `COUNTER_TYPE`, `TARGET_GROUP`, `ALTERNATIVE_COST`, `COST_OBJECT`, `GRAVEYARD_TARGETS`, `DEATH_REPLACEMENT`) and whether a
 * `CancelCastMessage` gives it up now; the server's `CastInProgressView`.
 */
export interface CastInProgress {
  card: Card | null;
  step: string;
  cancellable: boolean;
}

export enum GameStatus {
  WAITING = 'WAITING',
  MULLIGAN = 'MULLIGAN',
  RUNNING = 'RUNNING',
  FINISHED = 'FINISHED'
}

export enum TurnStep {
  UNTAP = 'UNTAP',
  UPKEEP = 'UPKEEP',
  DRAW = 'DRAW',
  PRECOMBAT_MAIN = 'PRECOMBAT_MAIN',
  BEGINNING_OF_COMBAT = 'BEGINNING_OF_COMBAT',
  DECLARE_ATTACKERS = 'DECLARE_ATTACKERS',
  DECLARE_BLOCKERS = 'DECLARE_BLOCKERS',
  COMBAT_DAMAGE = 'COMBAT_DAMAGE',
  END_OF_COMBAT = 'END_OF_COMBAT',
  POSTCOMBAT_MAIN = 'POSTCOMBAT_MAIN',
  END_STEP = 'END_STEP',
  CLEANUP = 'CLEANUP'
}

export interface TurnStepInfo {
  step: TurnStep;
  displayName: string;
  phaseName: string;
  icon: string;
}

export const TURN_STEPS: TurnStepInfo[] = [
  { step: TurnStep.UNTAP, displayName: 'Untap', phaseName: 'Beginning Phase', icon: 'UN' },
  { step: TurnStep.UPKEEP, displayName: 'Upkeep', phaseName: 'Beginning Phase', icon: 'UP' },
  { step: TurnStep.DRAW, displayName: 'Draw', phaseName: 'Beginning Phase', icon: 'DR' },
  { step: TurnStep.PRECOMBAT_MAIN, displayName: 'Precombat Main', phaseName: 'Precombat Main Phase', icon: 'M1' },
  { step: TurnStep.BEGINNING_OF_COMBAT, displayName: 'Beginning of Combat', phaseName: 'Combat Phase', icon: 'BC' },
  { step: TurnStep.DECLARE_ATTACKERS, displayName: 'Declare Attackers', phaseName: 'Combat Phase', icon: 'AT' },
  { step: TurnStep.DECLARE_BLOCKERS, displayName: 'Declare Blockers', phaseName: 'Combat Phase', icon: 'BL' },
  { step: TurnStep.COMBAT_DAMAGE, displayName: 'Combat Damage', phaseName: 'Combat Phase', icon: 'DM' },
  { step: TurnStep.END_OF_COMBAT, displayName: 'End of Combat', phaseName: 'Combat Phase', icon: 'EC' },
  { step: TurnStep.POSTCOMBAT_MAIN, displayName: 'Postcombat Main', phaseName: 'Postcombat Main Phase', icon: 'M2' },
  { step: TurnStep.END_STEP, displayName: 'End Step', phaseName: 'Ending Phase', icon: 'ES' },
  { step: TurnStep.CLEANUP, displayName: 'Cleanup', phaseName: 'Ending Phase', icon: 'CL' },
];

export interface PhaseGroup {
  phaseName: string;
  steps: TurnStepInfo[];
}

export const PHASE_GROUPS: PhaseGroup[] = TURN_STEPS.reduce<PhaseGroup[]>((groups, stepInfo) => {
  const existing = groups.find(g => g.phaseName === stepInfo.phaseName);
  if (existing) {
    existing.steps.push(stepInfo);
  } else {
    groups.push({ phaseName: stepInfo.phaseName, steps: [stepInfo] });
  }
  return groups;
}, []);

export interface ActivatedAbilityView {
  description: string;
  requiresTap: boolean;
  needsTarget: boolean;
  needsSpellTarget: boolean;
  manaCost: string | null;
  loyaltyCost: number | null;
  minTargets: number;
  maxTargets: number;
  isManaAbility: boolean;
  variableLoyaltyCost: boolean;
  /** CounterType name whose counters the ability removes X of as a cost, or null. */
  variableCounterCostType: string | null;
  requiresXValue?: boolean;
  xValueFromControlledCreatureCounters?: boolean;
  xValueFromEnergyCounters?: boolean;
  xValueFromCardsInHandColor?: string | null;
  xValueFromWaterbendCost?: boolean;
  xValueMin?: number;
  modalChoicesRequired?: number;
  modalChoicesMax?: number;
  modalOptions?: ModalOptionView[] | null;
  /** "Any player may activate this ability": offered on permanents the player doesn't control,
      unless Game.barredAbilityIndices bars this player from it. */
  activatableByAnyPlayer?: boolean;
}

export interface Card {
  id: string | null;
  name: string;
  type: string;
  additionalTypes: string[];
  supertypes: string[];
  subtypes: string[];
  cardText: string | null;
  manaCost: string | null;
  power: number | null;
  toughness: number | null;
  keywords: string[];
  setCode: string | null;
  collectorNumber: string | null;
  color: string | null;
  colors: string[];
  /** Display-only: what tints a land's frame, since a land is colourless in `colors`. */
  colorIdentity?: string[];
  needsTarget: boolean;
  needsSpellTarget: boolean;
  requiresXValue?: boolean;
  xValueMin?: number;
  xValueMax?: number;
  activatedAbilities: ActivatedAbilityView[];
  loyalty: number | null;
  hasConvoke: boolean;
  hasHarmonize?: boolean;
  hasPhyrexianMana: boolean;
  phyrexianManaCount: number;
  token: boolean;
  watermark: string | null;
  hasAlternateCastingCost: boolean;
  alternateCostRequiresTarget?: boolean;
  alternateCostLifePayment: number;
  alternateCostSacrificeCount: number;
  alternateCostTapCount: number;
  alternateCostReturnCount: number;
  alternateCostManaCost: string | null;
  alternateCostExileHandCount: number;
  alternateCostExileHandLabel: string | null;
  alternateCostDiscardsHandCard?: boolean;
  alternateCostRevealsHandCard?: boolean;
  graveyardCastRequiresDiscard?: boolean;
  graveyardCastDiscardCount?: number;
  graveyardCastExileCount?: number;
  graveyardCastExileLabel?: string | null;
  graveyardCastRequiresPermanentExile?: boolean;
  graveyardCastExilePermanentLabel?: string | null;
  additionalBeholdSubtype: string | null;
  additionalBeholdCount: number;
  additionalBeholdFlashbackOnly: boolean;
  additionalBeholdChosenCreatureType: boolean;
  graveyardActivatedAbilities: ActivatedAbilityView[];
  handActivatedAbilities?: ActivatedAbilityView[];
  exileActivatedAbilities?: ActivatedAbilityView[];
  transformable: boolean;
  kickerCost: string | null;
  kickerRequiresTap: boolean;
  kickerRequiresReturn: boolean;
  buybackCost: string | null;
  buybackRequiresSacrifice?: boolean;
  buybackSacrificeCount?: number;
  buybackDiscardCount?: number;
  modalChoicesRequired: number;
  modalChoicesMax: number;
  modalOptional: boolean;
  modalModesMayRepeat?: boolean;
  /** "Choose X" modal (Doomsday Confluence): the number of chosen modes is the spell's X, sent as `modalXValue`. */
  modalChoicesEqualX?: boolean;
  modalOptions: ModalOptionView[] | null;
  /** Additional counters to remove when casting this card from a non-hand zone. */
  exileCastCounterCost: number;
  hasFlashforward?: boolean;
  flashforwardCost?: string | null;
  /** A mandatory creature-type choice made as an additional cast cost. */
  additionalChooseCreatureType?: boolean;
  additionalCreatureTypeChoices?: string[];
  additionalCostLifePayment?: number;
  additionalCostManaCost?: string | null;
  /** The key of the life side of the card's own life-or-mana additional cost, which the cast announces with a
   *  payment keyed to it naming nothing when the player pays the life (CR 601.2b). */
  additionalCostLifeKey?: CostKey | null;
  additionalSacrificeCreature?: boolean;
  /** SOS "Prepared": the spell printed inset on a prepare card's front face. Null for every other
   *  card. Not a face you flip to — the front face stays and this is drawn alongside it. */
  prepareSpell: Card | null;
  /** A playable library-top or exile entry that casts the adventurer card as its Adventure; the view
   *  carries the Adventure's characteristics under the card's id, and the cast is sent with `adventure`. */
  castAsAdventure?: boolean;
  /** On a playable library-top entry: the player whose library the card is on top of, sent back
   *  as {@code libraryOwnerId} so the server plays the top card of that library. */
  libraryOwnerId?: string;
  /** On a card in the viewer's hand: every alternative cost it can be cast for (printed, perpetual, bestow,
   *  granted by a permanent or an effect), each sent back as {@code alternativeCostId} to name the one paid; a cast
   *  pays only the one it names. */
  alternativeCosts?: AlternativeCostView[];
  /** The ways a card in the viewer's graveyard, or on top of a library, can be cast, when there is more than one to choose among, each sent
   *  back as {@code castPermissionId} to name the one used. */
  castPermissions?: CastPermissionView[];
  /** The mana payments of a cost the card may pay any number of times (multikicker, offspring, squad), each sent
   *  back in {@code repeatedAdditionalCosts} once per time it is paid. */
  repeatableCostOptions?: RepeatableCostOptionView[];
  /** What the card's kicker names besides its mana; null when it names nothing. */
  kickerObjects?: KickerObjectsView | null;
  /** On a card in the viewer's hand: the ways to pay its "[A] or [B]" additional cast cost (not a
   *  life-or-mana one), in Oracle order, each with what can pay it now. */
  additionalCostAlternatives?: AdditionalCostAlternativeView[];
  /** A permanent, emblem or effect lets the viewer cast this card without paying its mana cost, which
   *  they may decline to pay that cost instead (sent as the alternative cost {@code 'mana-cost'}). For a modal
   *  double-faced card, set when its front face is offered one. */
  freeCastOffered?: boolean;
  /** A modal double-faced card: the client asks for its face before the costs that face alone is judged by. */
  modalDoubleFaced?: boolean;
  /** The faces such a free cast is offered for, 0 the front face and 1 a modal double-faced card's back face. */
  freeCastOfferedFaces?: number[];
  /** The permanents that offer such a free cast once each turn, when there are several to choose among, each named by
   *  its id as the cast's alternative cost. */
  freeCastSources?: CastPermissionView[];
  /** A modal double-faced card's back face, whose own mana cost, Phyrexian mana, kicker and buyback a cast of that
   *  face reads; null for every other card. */
  backFace?: Card | null;
  /** An adventurer card's Adventure in its viewer's hand, under the card's id, whose characteristics a cast of the
   *  card as its Adventure reads; null on every other view. */
  adventure?: Card | null;
  /** The second Adventure a static effect grants an adventurer card in its viewer's hand that has an Adventure of its
   *  own (Starting Town NPC), under the card's id, which it may be cast as instead; null on every other view. */
  grantedAdventure?: Card | null;
  /** A card with prototype its viewer may cast, as it is cast prototyped, under the card's id, whose characteristics
   *  and costs that cast reads; null on every other view. */
  prototyped?: Card | null;
  /** A spell with its double-faced card's back face up: its set code and collector number name the whole card's
   *  printing, so its art is that printing's back face, as for a transformed permanent. */
  backFaceUp?: boolean;
  /** On a card in the viewer's hand: the costs a cast names objects for besides its alternative costs' (its own
   *  additional costs, its kicker's and buyback's, those imposed on it), each named by echoing its key. */
  costParts?: CostPartView[];
}

/** One cost of a cast the client names objects for, as the server lists it; the payment names it by `key`. */
export interface CostPartView {
  key: CostKey;
  label: string;
  /** What the cost does with the objects its payment names; the client picks the cost it collects for by it. */
  action: CostAction;
  /** How many objects the cost asks for, or 0 when the player picks how many. */
  count: number;
  permanents: Takes;
  handCards: Takes;
  graveyardCards: Takes;
}

/** What the player collects to pay an "[A] or [B]" additional cost alternative; the cast request announces it with a
 *  payment keyed to the alternative's {@link AdditionalCostAlternativeView.key}, naming the cards or permanents it
 *  takes, or nothing for the mana and the life alternatives. */
export type AdditionalCostAlternativeKind = 'PAY_MANA' | 'PAY_LIFE' | 'DISCARD' | 'SACRIFICE' | 'PUT_COUNTERS'
  | 'TAP' | 'EXILE_FROM_GRAVEYARD' | 'REVEAL';

/** One way to pay a hand card's "[A] or [B]" additional cast cost, announced as it is cast. */
export interface AdditionalCostAlternativeView {
  kind: AdditionalCostAlternativeKind;
  label: string;
  /** Whether it can be paid now; an unpayable one is offered greyed out. */
  payable: boolean;
  /** The permanents that can pay a sacrifice, counters or tap alternative. */
  permanentIds: string[];
  /** The hand indices of the cards a discard alternative can discard, or a reveal one reveal (never the spell itself). */
  handCardIndices: number[];
  /** The graveyard indices of the cards a graveyard exile alternative can exile. */
  graveyardCardIndices: number[];
  /** How many permanents or cards it takes. */
  count: number;
  /** The mana a mana alternative adds to the spell's cost. */
  manaCost: string | null;
  /** The key of the side of the cost the alternative is, which the payment announcing it names: with the objects it
   *  takes, or naming nothing for the mana and life alternatives. */
  key: CostKey;
}

/** One way a card in the viewer's graveyard can be cast: flashback, an emblem's permission, retrace, … */
/** One mana payment of a cost a card may pay any number of times; {@code maxPayments} caps how often. */
export interface RepeatableCostOptionView {
  manaCost: string;
  maxPayments: number;
  multikicker: boolean;
  /** The cards from the caster's graveyard each payment exiles (Ruthless Radrat's squad). */
  graveyardCardsPerPayment?: number;
  /** The cards from the caster's hand each payment discards (Thrill-Kill Disciple's squad). */
  handCardsPerPayment?: number;
}

/** What a card's kicker names besides its mana, asked for when it is kicked outside the hand. */
export interface KickerObjectsView {
  label: string;
  permanentCount: number;
  tapsPermanents: boolean;
  handCardCount: number;
  graveyardCardCount: number;
  /** One Food or {@code graveyardCardCount} graveyard cards. */
  forage: boolean;
}

export interface CastPermissionView {
  id: string;
  label: string;
  manaCost: string | null;
  /** The costs of this way of casting the cast names objects for, each under its PERMISSION key. */
  parts?: CostPartView[];
  /** Whether this way has the card's mana cost paid, so the cast may name one of the card's alternative costs. */
  paysManaCost?: boolean;
  /** Whether this way casts the card face down, sent with `morph` in a `PlayCardMessage` (CR 702.37c). */
  faceDown?: boolean;
}

/** One alternative cost a hand card can be cast for, and what the player collects to pay it. */
export interface AlternativeCostView {
  id: string;
  label: string;
  manaCost: string | null;
  lifePayment: number;
  sacrificeCount: number;
  tapCount: number;
  returnCount: number;
  exileHandCount: number;
  exileHandLabel: string | null;
  discardsHandCard: boolean;
  revealsHandCard: boolean;
  /** The faces the card can be cast as for this cost, 0 its front face and 1 a modal double-faced card's back face. */
  faces?: number[];
  /** The energy it pays (Nissa, Worldsoul Speaker's); 0 for none. */
  energyPayment?: number;
  /** The total mana value of graveyard cards it exiles as evidence, sent as the GRAVEYARD_EXILE cost payment; 0 for none. */
  collectEvidenceAmount?: number;
  /** A bestowed cast: the Aura spell targets a creature (CR 702.103b). */
  requiresTarget?: boolean;
  /** The costs of this alternative cost the cast names objects for, each under its ALTERNATIVE key. */
  parts?: CostPartView[];
}

export interface ModalOptionView {
  label: string;
  needsTarget: boolean;
  needsSpellTarget: boolean;
  targetCount: number;
  /** The mode's own total cost (a split card's half or its fuse mode); null when every mode
   *  costs the card's printed cost. */
  manaCost: string | null;
  /** Chosen only when the card is cast from its owner's hand (a split card's fuse mode). */
  handOnly: boolean;
}

/** One attributed contribution of a continuous effect to a permanent's characteristics —
 * the per-source hover breakdown. Display-only; the aggregates on Permanent stay authoritative. */
export interface ModifierLine {
  source: string;
  power: number;
  toughness: number;
  /** Non-null when this source SETS base power; base lines fold in list order, last non-null wins. */
  basePower: number | null;
  baseToughness: number | null;
  gainedKeywords: string[];
  removedKeywords: string[];
  losesAllAbilities: boolean;
  /** Sublayer 7d P/T switch — two switches cancel, only the parity of switch lines matters. */
  switchesPt: boolean;
}

export interface GrantedAbilityView {
  /** Final display text for an ability added beyond the permanent's printed rules text. */
  text: string;
  /** Source card/emblem name when the engine can retain attribution. */
  sourceName: string | null;
}

export interface Permanent {
  id: string;
  card: Card;
  tapped: boolean;
  attacking: boolean;
  blocking: boolean;
  blockingTargets: number[];
  summoningSick: boolean;
  powerModifier: number;
  toughnessModifier: number;
  grantedKeywords: string[];
  /** Final abilities added beyond the card's printed rules text. */
  grantedAbilities?: GrantedAbilityView[];
  removedKeywords: string[];
  effectivePower: number;
  effectiveToughness: number;
  chosenColor: string | null;
  chosenName: string | null;
  regenerationShield: number;
  attachedTo: string | null;
  animatedCreature: boolean;
  /** All counters on this permanent, keyed by CounterType name (e.g. "LOYALTY", "CHARGE"). Only present counters are included. */
  counters: { [counterType: string]: number };
  attackTargetId: string | null;
  markedDamage: number;
  transformed: boolean;
  /** Secrets of Strixhaven "Prepared": true while this permanent is prepared (a castable copy of its
   * prepare spell sits in exile). Not a transform — the front face stays; the prepare spell is shown inset. */
  prepared: boolean;
  /** Per-source attribution of the continuous effects modifying this permanent (hover breakdown).
   * Optional: absent in hand-built mock data (e.g. the tutorial). */
  modifierLines?: ModifierLine[];
  /** Face-up cards imprinted on / exiled with this permanent (Mimic Vat, Oblivion Ring, ...),
   * shown tucked under it. Optional: absent in hand-built mock data. */
  exiledWithCards?: Card[];
  /** Cards exiled face down with this permanent (hideaway, Grimoire Thief, ...);
   * rendered as card backs so hidden information stays hidden. Zero when this is the
   * viewer's own permanent — the server sends faceDownExiledCards instead. */
  faceDownExiledCount?: number;
  /** The face-down exiled cards themselves — only present in the controller's copy of the
   * view; opponents receive faceDownExiledCount card backs instead. */
  faceDownExiledCards?: Card[];
  /** The card of a face-down permanent, sent only to a player who may look at it (its controller, or a
   * player an effect lets look). `card` stays the face-down 2/2 everyone sees; the hover preview shows this. */
  hiddenCard?: Card | null;
}

export interface StackEntry {
  entryType: string;
  card: Card | null;
  controllerId: string;
  description: string;
  cardId: string;
  isSpell: boolean;
  targetId: string | null;
}

export interface GameLogSegment {
  type: 'text' | 'card';
  text?: string | null;
  card?: Card | null;
}

export interface GameLogEntry {
  segments: GameLogSegment[];
}

export function logText(text: string): GameLogEntry {
  return { segments: [{ type: 'text', text }] };
}

export interface PlanechaseView {
  faceUp: { id: string; card: Card; counters: Record<string, number>; availableAbilityIndices?: number[] }[];
  controllerId: string | null;
  deckSize: number;
  rollCost: number;
  canRoll: boolean;
  canPayRoll: boolean;
  lastRoll: 'BLANK' | 'CHAOS' | 'PLANESWALKER' | null;
  lastRollPlayerId: string | null;
  rollSequence: number;
}

/** A delayed-trigger payment ("unless that player pays ... before that step") the viewer may make now. */
export interface DelayedTriggerPayment {
  sourceCardId: string;
  sourceCardName: string;
  affectedId: string;
  affectedName: string | null;
  manaCost: string;
}

export interface CommanderView { format: DeckFormat; commandZones: Record<string, Card[]>; commanders: Record<string, string[]>; commanderNames?: Record<string, string>; tax: Record<string, number>; damageReceived: Record<string, Record<string, number>>; playableCardIds: string[]; revealableMissionIds: string[]; }
export interface Game {
  commander?: CommanderView;
  planechase?: PlanechaseView | null;
  delayedTriggerPayments?: DelayedTriggerPayment[];
  /** Revealed opponent-hand indices this player may play from right now (Sen Triplets). */
  playableOpponentHandIndices?: number[];
  /** Per permanent ID, indices of offered abilities this player may not activate because of who
      may activate them (Soul Ransom to its controller, an owner-only ability to a non-owner). */
  barredAbilityIndices?: Record<string, number[]>;
  /** Per permanent ID and ability index, the greatest X this player could announce, for abilities whose
      costs other than mana or whose text bound the X they choose ("Tap X untapped Knights you control"). */
  abilityXMaximums?: Record<string, Record<string, number>>;
  monarchPlayerId: string | null;
  id: string;
  gameName: string;
  status: GameStatus;
  playerNames: string[];
  playerIds: string[];
  gameLog: GameLogEntry[];
  currentStep: TurnStep | null;
  activePlayerId: string | null;
  turnNumber: number;
  dayNight: 'NEITHER' | 'DAY' | 'NIGHT';
  priorityPlayerId: string | null;
  hand: Card[];
  opponentHand: Card[];
  mulliganCount: number;
  deckSizes: number[];
  handSizes: number[];
  battlefields: Permanent[][];
  manaPool: Record<string, number>;
  autoStopSteps: string[];
  lifeTotals: number[];
  poisonCounters: number[];
  energyCounters: number[];
  radCounters?: number[];
  speeds: number[];
  stack: StackEntry[];
  graveyards: Card[][];
  revealedLibraryTopCards: Card[][];
  mindControlledPlayerId?: string | null;
}

export interface LobbyGame {
  format?: DeckFormat;
  planechase?: boolean;
  id: string;
  gameName: string;
  createdByUsername: string;
  playerCount: number;
  status: GameStatus;
  allRandom: boolean;
}

export type DeckFormat = 'CASUAL' | 'STANDARD' | 'PIONEER' | 'MODERN' | 'LEGACY' | 'VINTAGE' | 'PAUPER' | 'COMMANDER';
export const DECK_FORMATS: DeckFormat[] = ['CASUAL', 'STANDARD', 'PIONEER', 'MODERN', 'LEGACY', 'VINTAGE', 'PAUPER', 'COMMANDER'];
export interface DeckValidation { errors: string[]; legalityUpdatedAt?: string | null; }
export interface SavedDeckEntry {
  setCode: string;
  collectorNumber: string;
  count: number;
  /** The color chosen for a commander that asks for one before the game begins. */
  chosenColor?: string;
}
export interface SavedDeck { id?: string; name: string; format: DeckFormat; entries: SavedDeckEntry[]; sideboard: SavedDeckEntry[]; commanders: SavedDeckEntry[]; }
export interface DeckInfo {
  format?: DeckFormat;
  validation?: DeckValidation;
  id: string;
  name: string;
}

export interface SetInfo {
  code: string;
  name: string;
  randomEligible: boolean;
}

export interface LoginResponse {
  type: MessageType;
  message: string;
  userId?: string;
  username?: string;
  games?: LobbyGame[];
  decks?: DeckInfo[];
  sets?: SetInfo[];
  activeGame?: Game;
  activeDraftId?: string;
}

export interface RegisterResponse {
  type: MessageType;
  message: string;
}

export interface GameNotification {
  type: MessageType;
  message?: string;
  game?: Game;
}

export interface LobbyGameNotification {
  type: MessageType;
  game?: LobbyGame;
}

export interface LobbyGamesNotification {
  type: MessageType;
  games: LobbyGame[];
}

export type VisualCueType =
  | 'DESTROYED'
  | 'SACRIFICED'
  | 'EXILED'
  | 'RETURNED_TO_HAND'
  | 'DIED'
  | 'DAMAGE_TO_PERMANENT'
  | 'DAMAGE_TO_PLAYER'
  | 'SPELL_CAST'
  | 'SPELL_RESOLVED'
  | 'SPELL_COUNTERED'
  | 'LIFE_GAINED'
  | 'LIFE_LOST'
  | 'COUNTERS_ADDED';

/**
 * A cosmetic report of something that happened in the action a game state follows. The client
 * plays a state's cues, in order, on the board as it currently is, then applies the state.
 * A hidden (face-down) source has no name or colors. `targetCardId` is a spell on the stack (the
 * one a spell targets, or the one that was countered); `counterType` is set only on
 * `COUNTERS_ADDED` (e.g. `'PLUS_ONE_PLUS_ONE'`).
 */
export interface VisualCue {
  type: VisualCueType;
  sourceCardId: string | null;
  sourceName: string | null;
  sourceColors: string[];
  targetPermanentId: string | null;
  targetPlayerId: string | null;
  targetCardId: string | null;
  amount: number | null;
  counterType: string | null;
}

export interface GameStateNotification {
  commander?: CommanderView;
  planechase?: PlanechaseView | null;
  delayedTriggerPayments?: DelayedTriggerPayment[];
  /** Revealed opponent-hand indices this player may play from right now (Sen Triplets). */
  playableOpponentHandIndices?: number[];
  /** Per permanent ID, indices of offered abilities this player may not activate because of who
      may activate them (Soul Ransom to its controller, an owner-only ability to a non-owner). */
  barredAbilityIndices?: Record<string, number[]>;
  /** Per permanent ID and ability index, the greatest X this player could announce, for abilities whose
      costs other than mana or whose text bound the X they choose ("Tap X untapped Knights you control"). */
  abilityXMaximums?: Record<string, Record<string, number>>;
  monarchPlayerId: string | null;
  type: MessageType;
  status: GameStatus;
  activePlayerId: string;
  turnNumber: number;
  dayNight: 'NEITHER' | 'DAY' | 'NIGHT';
  currentStep: TurnStep;
  priorityPlayerId: string;
  battlefields: Permanent[][];
  stack: StackEntry[];
  graveyards: Card[][];
  deckSizes: number[];
  handSizes: number[];
  lifeTotals: number[];
  poisonCounters: number[];
  energyCounters: number[];
  radCounters?: number[];
  speeds: number[];
  hand: Card[];
  opponentHand: Card[];
  mulliganCount: number;
  manaPool: Record<string, number>;
  autoStopSteps: string[];
  playableCardIndices: number[];
  playableForetellIndices: number[];
  potentialPlayableCardIndices: number[];
  potentialManaTotal: number;
  potentialPayableAbilityIndices: Record<string, number[]>;
  playableGraveyardLandIndices: number[];
  playableFlashbackIndices: number[];
  playableExileCards: Card[];
  playableLibraryTopCards: Card[];
  newLogEntries: GameLogEntry[];
  visualCues: VisualCue[];
  searchTaxCost: number;
  mindControlledPlayerId?: string | null;
  revealedLibraryTopCards: Card[][];
}

export interface MulliganResolvedNotification {
  type: MessageType;
  playerName: string;
  kept: boolean;
  mulliganCount: number;
}

export interface SelectCardsToBottomNotification {
  type: MessageType;
  count: number;
}

export interface AttackTarget {
  id: string;
  name: string;
  isPlayer: boolean;
}

export interface AvailableAttackersNotification {
  type: MessageType;
  attackerIndices: number[];
  mustAttackIndices: number[];
  availableTargets: AttackTarget[];
  taxPerCreature: number;
  mustAttackWithAtLeastOne: boolean;
  /** True when the recipient chooses attackers for the active player's creatures. */
  choosingForOpponent?: boolean;
}

export interface AvailableBlockersNotification {
  type: MessageType;
  blockerIndices: number[];
  attackerIndices: number[];
  legalBlockPairs: Record<number, number[]>;
  mustBeBlockedAttackerIndices: number[];
  menaceAttackerIndices: number[];
  mustBlockRequirements: Record<number, number[]>;
  /** True when the recipient chooses blocks for an opponent's creatures (Melee): the blocker
      indices then refer to the opponent's battlefield and the attacker indices to the recipient's. */
  choosingForOpponent?: boolean;
}

export interface GameOverNotification {
  type: MessageType;
  /** Null when the game ends in a draw (e.g. Triskaidekaphobia). */
  winnerId: string | null;
  winnerName: string | null;
}

export type InteractionShape =
  'CARD_INDEX_PICK' | 'GRAVEYARD_INDEX_PICK' | 'LIBRARY_INDEX_PICK' | 'PERMANENT_PICK' |
  'MULTI_CARD_PICK' | 'MULTI_PERMANENT_PICK' | 'LIST_PICK' | 'ACCEPT_DECLINE' |
  'NUMBER_PICK' | 'SCRY_ORDER' | 'CARD_ORDER' | 'CARD_DISTRIBUTION';

// The single prompt message for every pending interaction. The shape selects the input UI
// and the answer payload; the optional fields carry the shape's data (unused fields are null).
export interface InteractionPromptNotification {
  type: MessageType;
  shape: InteractionShape;
  prompt: string;
  cardIndices?: number[];
  cards?: Card[];
  cardIds?: string[];
  permanentIds?: string[];
  playerIds?: string[];
  options?: string[];
  maxCount?: number;
  declinable?: boolean;
  canPay?: boolean;
  manaCost?: string | null;
  cardName?: string;
  allGraveyards?: boolean;
  searchable?: boolean;
  /** LIST_PICK options to grey out; still legally answerable, so this is presentation only. */
  disabledOptions?: string[];
  minCount?: number;
  manaPayment?: boolean;
  scrycastCardIndices?: number[];
  /** The cast this prompt asks a question of, sent only to its caster; null for a prompt that asks none. */
  cast?: CastInProgress | null;
}

export interface RevealHandNotification {
  type: MessageType;
  cards: Card[];
  playerName: string;
}

export interface RevealLibraryTopNotification {
  type: MessageType;
  cards: Card[];
  playerName: string;
}

export interface RevealPermanentNotification {
  type: MessageType;
  card: Card;
  playerName: string;
}

export enum DraftStatus {
  WAITING = 'WAITING',
  DRAFTING = 'DRAFTING',
  DECK_BUILDING = 'DECK_BUILDING',
  TOURNAMENT = 'TOURNAMENT',
  FINISHED = 'FINISHED'
}

export interface DraftJoinedNotification {
  type: MessageType;
  draftId: string;
  draftName: string;
  setCode: string;
  playerNames: string[];
  status: string;
}

export interface DraftPackUpdateNotification {
  type: MessageType;
  pack: Card[];
  packNumber: number;
  pickNumber: number;
  pool: Card[];
}

export interface DeckBuildingStateNotification {
  type: MessageType;
  pool: Card[];
  deadlineEpochMillis: number;
  alreadySubmitted?: boolean;
}

export interface TournamentPairing {
  player1Name: string;
  player2Name: string;
  winnerName: string | null;
}

export interface TournamentRound {
  roundName: string;
  pairings: TournamentPairing[];
}

export interface TournamentUpdateNotification {
  type: MessageType;
  rounds: TournamentRound[];
  currentRound: number;
  roundName: string;
}

export interface TournamentGameReadyNotification {
  type: MessageType;
  gameId: string;
  opponentName: string;
}

export interface DraftFinishedNotification {
  type: MessageType;
  winnerName: string;
}

export interface CombatDamageTargetView {
  id: string;
  name: string;
  lethalDamageThreshold: number;
  currentDamage: number;
  isPlayer: boolean;
}

export interface CombatDamageAssignmentNotification {
  type: MessageType;
  attackerIndex: number;
  attackerPermanentId: string;
  attackerName: string;
  totalDamage: number;
  validTargets: CombatDamageTargetView[];
  isTrample: boolean;
  isDeathtouch: boolean;
  singleRecipient: boolean;
}

export interface BrowseCardInfo {
  name: string;
  collectorNumber: string;
  setCode: string;
  manaCost: string | null;
  typeLine: string;
  rarity: string;
  power: string | null;
  toughness: string | null;
  color: string | null;
  colors: string[];
  implemented: boolean;
  cardText: string | null;
  keywords: string[];
  type: string;
  additionalTypes: string[];
  supertypes: string[];
  subtypes: string[];
  loyalty: number | null;
  /** The guild or faction mark printed behind the rules text; null on cards that have none. */
  watermark: string | null;
  backFace: BrowseCardInfo | null;
  /** The spell printed inset on a prepare card's front face; never set together with backFace. */
  prepareSpell: BrowseCardInfo | null;
  /** Scryfall promo_types for this printing (e.g. planeswalkerdeck); empty for ordinary cards. */
  promoTypes: string[];
}

export interface CardListResponse {
  type: MessageType;
  setCode: string;
  cards: BrowseCardInfo[];
}

export interface SaveDeckResponse {
  type: MessageType;
  deck: DeckInfo;
}

export interface ValidTargetsResponse {
  type: MessageType;
  validPermanentIds: string[];
  validPlayerIds: string[];
  validGraveyardCardIds: string[];
  validExiledCardIds: string[];
  validHandCardIds?: string[];
  minTargets: number;
  maxTargets: number;
  prompt: string;
}

export type WebSocketMessage = LoginResponse | GameNotification | LobbyGameNotification | GameStateNotification | MulliganResolvedNotification | SelectCardsToBottomNotification | AvailableAttackersNotification | AvailableBlockersNotification | GameOverNotification | InteractionPromptNotification | RevealHandNotification | RevealLibraryTopNotification | RevealPermanentNotification | DraftJoinedNotification | DraftPackUpdateNotification | DeckBuildingStateNotification | TournamentUpdateNotification | TournamentGameReadyNotification | DraftFinishedNotification | CombatDamageAssignmentNotification | CardListResponse | ValidTargetsResponse | SaveDeckResponse;

export interface User {
  userId: string;
  username: string;
}

@Injectable({
  providedIn: 'root'
})
export class WebsocketService {

  private readonly WS_URL = `${window.location.protocol === 'https:' ? 'wss:' : 'ws:'}//${window.location.host}/ws/login`;
  private ws: WebSocket | null = null;
  private messages = new Subject<WebSocketMessage>();
  private disconnected = new Subject<void>();
  private authenticated = false;

  currentUser: User | null = null;
  currentGame: Game | null = null;
  initialGames: LobbyGame[] = [];
  availableDecks: DeckInfo[] = [];
  availableSets: SetInfo[] = [];
  inDraft = false;
  activeDraftId: string | null = null;
  lastDraftJoined: DraftJoinedNotification | null = null;
  lastDraftPackUpdate: DraftPackUpdateNotification | null = null;
  lastDeckBuildingState: DeckBuildingStateNotification | null = null;
  lastTournamentUpdate: TournamentUpdateNotification | null = null;
  lastDraftFinished: DraftFinishedNotification | null = null;
  pendingGameInputMessage: WebSocketMessage | null = null;

  login(username: string, password: string): Observable<LoginResponse> {
    return new Observable(observer => {
      this.authenticated = false;
      this.currentUser = null;
      this.currentGame = null;
      this.gameContext = null;
      this.subgameDepth = 0;
      this.pendingGameInputMessage = null;
      this.initialGames = [];

      this.ws = new WebSocket(this.WS_URL);

      this.ws.onopen = () => {
        this.ws!.send(JSON.stringify({
          type: MessageType.LOGIN,
          username: username,
          password: password
        }));
      };

      this.ws.onmessage = (event) => {
        try {
          const message: WebSocketMessage = JSON.parse(event.data);
          if ([MessageType.GAME_JOINED, MessageType.OPPONENT_JOINED].includes(message.type)) {
            const incoming = (message as GameNotification).game;
            if (incoming && this.gameContext && incoming.id !== this.gameContext.activeGameId) {
              this.gameContext = null;
              this.subgameDepth = 0;
            }
          }
          if (message.type === MessageType.ACTIVE_GAME_CHANGED) {
            const changed = message as WebSocketMessage & { context: NonNullable<WebsocketService['gameContext']>; depth: number; game: Game };
            this.gameContext = changed.context;
            this.subgameDepth = changed.depth;
            this.currentGame = changed.game;
            this.pendingGameInputMessage = null;
          }

          // Before authenticated, only handle login responses
          if (!this.authenticated) {
            const response = message as LoginResponse;
            if (response.type === MessageType.LOGIN_SUCCESS) {
              this.authenticated = true;
              this.currentUser = { userId: response.userId!, username: response.username! };
              this.initialGames = response.games ?? [];
              this.availableDecks = response.decks ?? [];
              this.availableSets = response.sets ?? [];
              if (response.activeGame) {
                this.currentGame = response.activeGame;
              }
              if (response.activeDraftId) {
                this.activeDraftId = response.activeDraftId;
                this.inDraft = true;
              }
            }
            observer.next(response);
            observer.complete();
            return;
          }

          // Buffer draft state messages so they're available when draft component mounts
          if (message.type === MessageType.DRAFT_JOINED) {
            this.lastDraftJoined = message as DraftJoinedNotification;
          } else if (message.type === MessageType.DRAFT_PACK_UPDATE) {
            this.lastDraftPackUpdate = message as DraftPackUpdateNotification;
          } else if (message.type === MessageType.DECK_BUILDING_STATE) {
            this.lastDeckBuildingState = message as DeckBuildingStateNotification;
          } else if (message.type === MessageType.TOURNAMENT_UPDATE) {
            this.lastTournamentUpdate = message as TournamentUpdateNotification;
          } else if (message.type === MessageType.DRAFT_FINISHED) {
            this.lastDraftFinished = message as DraftFinishedNotification;
          }

          // Buffer game input messages so they're available when game component mounts on rejoin
          if (message.type === MessageType.AVAILABLE_ATTACKERS ||
              message.type === MessageType.AVAILABLE_BLOCKERS ||
              message.type === MessageType.INTERACTION_PROMPT ||
              message.type === MessageType.COMBAT_DAMAGE_ASSIGNMENT) {
            this.pendingGameInputMessage = message;
          }

          // After authenticated, forward everything to the messages stream
          this.messages.next(message);
        } catch (error) {
          observer.error('Failed to parse response');
        }
      };

      this.ws.onerror = () => {
        if (this.authenticated) {
          this.cleanup();
          this.disconnected.next();
        } else {
          observer.error('WebSocket connection error');
          this.cleanup();
        }
      };

      this.ws.onclose = () => {
        if (this.authenticated) {
          this.cleanup();
          this.disconnected.next();
        } else if (!observer.closed) {
          observer.complete();
          this.cleanup();
        }
      };
    });
  }

  register(username: string, password: string, confirmPassword: string): Observable<RegisterResponse> {
    return new Observable(observer => {
      // One-shot socket: the server answers the REGISTER message and closes
      const ws = new WebSocket(this.WS_URL);

      ws.onopen = () => {
        ws.send(JSON.stringify({
          type: MessageType.REGISTER,
          username: username,
          password: password,
          confirmPassword: confirmPassword
        }));
      };

      ws.onmessage = (event) => {
        try {
          const response: RegisterResponse = JSON.parse(event.data);
          observer.next(response);
          observer.complete();
        } catch (error) {
          observer.error('Failed to parse response');
        }
        ws.close();
      };

      ws.onerror = () => {
        if (!observer.closed) {
          observer.error('WebSocket connection error');
        }
      };

      ws.onclose = () => {
        if (!observer.closed) {
          observer.complete();
        }
      };
    });
  }

  gameContext: { sessionId: string; activeGameId: string; activationEpoch: number } | null = null;
  subgameDepth = 0;

  send(message: object): void {
    if (this.ws && this.ws.readyState === WebSocket.OPEN) {
      this.ws.send(JSON.stringify({ ...message, gameContext: this.gameContext }));
    }
  }

  getMessages(): Observable<WebSocketMessage> {
    return this.messages.asObservable();
  }

  onDisconnected(): Observable<void> {
    return this.disconnected.asObservable();
  }

  disconnect(): void {
    this.authenticated = false;
    if (this.ws) {
      // Remove onclose handler to avoid triggering redirect on intentional disconnect
      this.ws.onclose = null;
      this.ws.close();
    }
    this.cleanup();
  }

  isConnected(): boolean {
    return this.authenticated && this.ws !== null && this.ws.readyState === WebSocket.OPEN;
  }

  private cleanup(): void {
    this.ws = null;
    this.currentUser = null;
    this.currentGame = null;
    this.gameContext = null;
    this.subgameDepth = 0;
    this.initialGames = [];
    this.availableDecks = [];
    this.availableSets = [];
    this.authenticated = false;
    this.inDraft = false;
    this.activeDraftId = null;
    this.lastDraftJoined = null;
    this.lastDraftPackUpdate = null;
    this.lastDeckBuildingState = null;
    this.lastTournamentUpdate = null;
    this.lastDraftFinished = null;
    this.pendingGameInputMessage = null;
  }
}
