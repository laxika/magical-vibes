import { Injectable, Signal, signal } from '@angular/core';
import {
  WebsocketService, Game, MessageType, DelayedTriggerPayment, Card, Permanent, StackEntry, ActivatedAbilityView,
  ValidTargetsResponse, ModalOptionView
} from './websocket.service';
import { isPermanentArtifact, isPermanentCreature } from '../components/game/battlefield.utils';

/**
 * Activates the player's abilities: picks which ability of a clicked permanent, then the choices its activation
 * announces (modes, X, targets) and holds the activation back MTGO-style while the player taps mana sources to pay
 * for it. Planar abilities, the planar die and delayed trigger payments go through the same payment flow. Spells are
 * cast through {@link CastChoiceService}, whose choices the server asks.
 */
@Injectable({ providedIn: 'root' })
export class TargetingChoiceService {

  constructor(private websocketService: WebsocketService) {}

  private gameSignal!: Signal<Game | null>;
  private myBattlefieldFn!: () => Permanent[];
  private opponentBattlefieldFn!: () => Permanent[];
  private totalManaFn!: () => number;
  private potentialTotalManaFn: () => number = () => 0;
  private potentialPayableAbilityIndicesFn: () => Record<string, number[]> = () => ({});

  init(
    gameSignal: Signal<Game | null>,
    myBattlefieldFn: () => Permanent[],
    opponentBattlefieldFn: () => Permanent[],
    totalManaFn: () => number,
    potentialTotalManaFn: () => number = () => 0,
    potentialPayableAbilityIndicesFn: () => Record<string, number[]> = () => ({})
  ): void {
    this.gameSignal = gameSignal;
    this.myBattlefieldFn = myBattlefieldFn;
    this.opponentBattlefieldFn = opponentBattlefieldFn;
    this.totalManaFn = totalManaFn;
    this.potentialTotalManaFn = potentialTotalManaFn;
    this.potentialPayableAbilityIndicesFn = potentialPayableAbilityIndicesFn;
  }

  reset(): void {
    this.cancelAbilityChoice();
    this.abilitySourceId = null;
    this.choosingXValue = false;
    this.xValueCardIndex = -1;
    this.xValueCardName = '';
    this.xValueInput = 0;
    this.xValueMaximum = 0;
    this.graveyardXCardIndex = -1;
    this.resetModeState();
    this.resetTargetingState();
    this.pendingTargetRequest = false;
    this.resetSpellTargetingState();
    this.multiTargeting = false;
    this.multiTargetSelectedIds.set([]);
    this.resetMultiTargetState();
    this.targetingGraveyard = false;
    this.graveyardTargetCards = [];
    this.graveyardTargetCardIds = [];
    this.graveyardTargetPrompt = '';
    this.planarRollPending = false;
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
   * "{T}: Add one mana of any colour". Treating that as lost priority discarded the held-back
   * activation the moment a Birds of Paradise was tapped to pay for it, stranding the mana in the
   * pool. Only an explicitly different priority holder means the game moved on under us; a null
   * holder means "wait", so payment mode survives it.
   */
  private get priorityMovedOn(): boolean {
    const g = this.gameSignal();
    return g !== null && g.priorityPlayerId != null && !this.hasPriority;
  }

  /**
   * True while the player is partway through picking the target(s) for an ability they've started
   * activating. The mana is tapped only after the target is locked in (payingForAbility), so during
   * target selection the actionable, highlighted elements are the valid targets — not the player's
   * lands, whose tapping is suppressed until a target is chosen.
   */
  get selectingAbilityTarget(): boolean {
    return this.selectingTarget || this.targetingSpell || this.multiTargeting
      || this.targetingGraveyard || this.targetingExile;
  }

  choosingAbility = false;
  abilityChoicePermanentIndex = -1;
  /** The other player's permanent the picker offers abilities of; null for the player's own,
      which {@code abilityChoicePermanentIndex} names. */
  abilityChoiceSourceId: string | null = null;
  abilityChoices: { ability: ActivatedAbilityView; index: number; usable: boolean }[] = [];
  /** The other player's permanent whose ability is being activated, sent as sourcePermanentId; null
      for the player's own permanents, which are addressed by index. */
  private abilitySourceId: string | null = null;

  choosingXValue = false;
  xValueCardIndex = -1;
  xValueCardName = '';
  xValueInput = 0;
  xValueMaximum = 0;
  /** The graveyard slot of a graveyard ability whose X is being chosen; -1 for a battlefield ability. */
  graveyardXCardIndex = -1;

  choosingMode = false;
  modeCardName = '';
  modeOptions: ModalOptionView[] = [];
  modeChoicesRequired = 1;
  modeChoicesMax = 1;
  modeSelectedIndices: number[] = [];
  private modeAbilityPermanentIndex = -1;
  private modeAbilityIndex = -1;

  selectingTarget = false;
  targetingCardIndex = -1;
  targetingCardName = '';
  targetingForAbility = false;
  targetingForGraveyardAbility = false;
  targetingAbilityIndex = -1;
  pendingAbilityXValue: number | null = null;
  validTargetIds = signal(new Set<string>());
  validTargetPlayerIds = signal(new Set<string>());
  targetingPrompt = '';
  pendingTargetRequest = false;

  targetingSpell = false;
  targetingSpellCardIndex = -1;
  targetingSpellCardName = '';

  multiTargeting = false;
  multiTargetCardIndex = -1;
  multiTargetCardName = '';
  multiTargetMinCount = 0;
  multiTargetMaxCount = 0;
  multiTargetSelectedIds = signal<string[]>([]);

  targetingGraveyard = false;
  graveyardTargetCards: Card[] = [];
  graveyardTargetCardIds: string[] = [];
  graveyardTargetPrompt = '';

  targetingExile = false;
  exileTargetCards: Card[] = [];
  exileTargetCardIds: string[] = [];
  exileTargetPrompt = '';

  // An activation whose mana cost isn't covered by the pool is held back while the player taps
  // mana sources, then sent automatically once the pool covers it.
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

    // Too few targets — auto-cancel to prevent stuck UI. None may be left once every legal target is selected.
    const selectedCount = this.multiTargeting ? this.multiTargetSelectedIds().length : 0;
    if (msg.validPermanentIds.length === 0 && msg.validPlayerIds.length === 0
        && !hasGraveyardTargets && !hasExileTargets && selectedCount < msg.minTargets) {
      this.resetTargetingState();
      this.cancelMultiTargeting();
      return;
    }

    this.validTargetIds.set(new Set(msg.validPermanentIds));
    this.validTargetPlayerIds.set(new Set(msg.validPlayerIds));
    this.targetingPrompt = msg.prompt;
    this.targetingGraveyard = false;
    this.graveyardTargetCards = [];
    this.graveyardTargetCardIds = [];
    this.graveyardTargetPrompt = '';

    // An activation that may choose no target needs the multi-target confirmation to say so.
    const mayChooseNone = msg.minTargets === 0 && !hasGraveyardTargets && !hasExileTargets && !this.planarActivation;
    if (msg.maxTargets > 1 || mayChooseNone) {
      // Responses also arrive as refreshes after each pick (addMultiTarget/removeMultiTarget
      // re-request valid targets) — only clear the selection when first entering the mode.
      if (!this.multiTargeting) {
        this.multiTargeting = true;
        this.multiTargetCardIndex = this.targetingCardIndex;
        this.multiTargetCardName = this.targetingCardName;
        this.multiTargetSelectedIds.set([]);
      }
      this.multiTargetMinCount = msg.minTargets;
      this.multiTargetMaxCount = msg.maxTargets;
    }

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

    // Graveyard targeting: show graveyard cards as targets in an overlay. A multi-target response
    // may also contain permanent targets; the selected cards stay in the same ordered target list.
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

    if (!this.multiTargeting) {
      this.selectingTarget = true;
    }
  }

  private sendValidTargetsRequest(permanentIndex: number | null, abilityIndex: number | null,
                                  alreadySelectedIds: string[] = [], xValue: number | null = null,
                                  graveyardCardIndex: number | null = null): void {
    this.pendingTargetRequest = true;
    const msg: any = {
      type: MessageType.VALID_TARGETS_REQUEST,
      cardIndex: null,
      permanentIndex,
      abilityIndex,
      alreadySelectedIds
    };
    if (graveyardCardIndex != null) {
      msg.graveyardCardIndex = graveyardCardIndex;
    }
    if (permanentIndex != null && this.abilitySourceId) {
      msg.sourcePermanentId = this.abilitySourceId;
    }
    if (xValue != null) {
      msg.xValue = xValue;
    }
    this.websocketService.send(msg);
  }

  onGameStateUpdate(): void {
    this.onAbilityPaymentGameState();
  }

  /**
   * What the held-back activation is waiting on, sent alongside every mana source tapped while
   * paying, so an "add one mana of any colour" prompt can grey out the colours that would strand
   * the payment, and the source's triggers wait for the activation. Advisory only.
   */
  private paymentIntent(): { abilityPermanentId?: string; abilityIndex?: number } | undefined {
    if (!this.payingForAbility) return undefined;
    const abilityIndex = this.pendingActivationMessage?.abilityIndex;
    if (this.pendingActivationPermanentId == null || typeof abilityIndex !== 'number') return {};
    return { abilityPermanentId: this.pendingActivationPermanentId, abilityIndex };
  }

  /** Sends an ACTIVATE_ABILITY message, or holds it back in payment mode when its mana
      cost isn't covered by the current pool. */
  private sendActivateAbilityMessage(msg: any, sourceId: string | null = this.abilitySourceId): void {
    if (sourceId) {
      msg = { ...msg, sourcePermanentId: sourceId };
    }
    // Read the intent before the call below can start a payment of its own, so a mana ability
    // activated to pay for something is tagged with what it is paying for — not with itself.
    const intent = this.paymentIntent();
    if (this.beginAbilityPaymentIfUnaffordable(msg)) return;
    this.websocketService.send(intent ? { ...msg, paymentIntent: intent } : msg);
  }

  /** Enters payment mode for the given ACTIVATE_ABILITY message when its mana cost isn't
      covered by the current pool. Returns true when the message was held back. */
  private beginAbilityPaymentIfUnaffordable(msg: any): boolean {
    // Never stack a second payment on one already in progress — while paying, clicks are
    // restricted to strictly affordable mana production, so this is just a safety net.
    if (this.payingForAbility) return false;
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
    if (!source || !ability || this.payingForAbility) return;
    this.planarActivation = { sourceId, abilityIndex, manaCost: ability.manaCost };
    if (ability.needsTarget || ability.needsSpellTarget) {
      this.selectingTarget = !ability.needsSpellTarget;
      this.targetingSpell = ability.needsSpellTarget;
      this.validTargetIds.set(new Set());
      this.targetingCardName = source.card.name;
      this.targetingAbilityIndex = abilityIndex;
      this.pendingTargetRequest = true;
      this.websocketService.send({ type: MessageType.VALID_TARGETS_REQUEST, planarObjectId: sourceId, abilityIndex });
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
      this.websocketService.send(msg);
    }
    this.planarActivation = null;
  }

  rollPlanarDie(): void {
    const g = this.gameSignal();
    const planar = g?.planechase;
    if (!g || !planar?.canRoll || this.payingForAbility || this.planarRollPending) return;
    this.pendingPlanarRollSequence = planar.rollSequence;
    this.pendingPlanarTurn = g.turnNumber;
    if (planar.canPayRoll) {
      this.planarRollPending = true;
      this.websocketService.send({ type: MessageType.ROLL_PLANAR_DIE });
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
    if (this.payingForAbility) return;
    const msg = { type: MessageType.PAY_DELAYED_TRIGGER_COST, sourceCardId: payment.sourceCardId,
      affectedId: payment.affectedId };
    if (this.canPayManaCost(payment.manaCost)) {
      this.websocketService.send(msg);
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
        this.websocketService.send(pending);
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
        this.websocketService.send({ type: MessageType.ROLL_PLANAR_DIE });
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
        this.websocketService.send(message);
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
      this.websocketService.send(msg);
    }
  }

  /** Cancel button / Esc while paying: drop the pending activation and untap the mana
      sources tapped for it (the server reverts the recorded mana activations). */
  cancelPendingAbility(): void {
    if (!this.payingForAbility) return;
    this.clearAbilityPayment();
    this.websocketService.send({ type: MessageType.REVERT_MANA_ACTIVATIONS });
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
    if (ability.maxTargets > 1) {
      // Target group on the battlefield/players (Soul of Shandalar) — the backend enumerates each
      // position, exactly as it does for a battlefield ability.
      this.selectingTarget = false;
      this.sendValidTargetsRequest(null, this.targetingAbilityIndex, [], null, graveyardCardIndex);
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
    this.graveyardXCardIndex = graveyardCardIndex;
    this.choosingXValue = true;
    this.xValueCardIndex = -1;
    this.xValueCardName = ability.description ?? 'Ability';
    this.xValueInput = 0;
    this.xValueMaximum = Math.max(0, this.totalManaFn() - manaSymbolsBesideX(ability.manaCost));
  }

  confirmXValue(): void {
    if (!this.gameSignal()) return;

    if (this.graveyardXCardIndex >= 0) {
      this.websocketService.send({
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
        this.multiTargetCardIndex = this.xValueCardIndex;
        this.multiTargetCardName = this.xValueCardName;
        this.sendValidTargetsRequest(this.xValueCardIndex, this.targetingAbilityIndex, [],
          this.pendingAbilityXValue);
        return;
      }
      this.sendActivateAbilityMessage({
        type: MessageType.ACTIVATE_ABILITY,
        permanentIndex: this.xValueCardIndex,
        abilityIndex: this.targetingAbilityIndex,
        xValue: this.xValueInput
      });
    }
    this.choosingXValue = false;
    this.xValueCardIndex = -1;
    this.xValueCardName = '';
    this.targetingForAbility = false;
    this.targetingAbilityIndex = -1;
  }

  cancelXValue(): void {
    this.choosingXValue = false;
    this.xValueCardIndex = -1;
    this.graveyardXCardIndex = -1;
    this.xValueCardName = '';
    this.xValueInput = 0;
    this.targetingForAbility = false;
    this.targetingAbilityIndex = -1;
  }

  selectTarget(permanentId: string): void {
    if (!this.selectingTarget) return;
    if (!this.validTargetIds().has(permanentId)) return;
    this.sendTarget(permanentId);
  }

  selectPlayerTarget(playerIndex: number): void {
    if (!this.selectingTarget) return;
    const g = this.gameSignal();
    if (!g) return;
    const playerId = g.playerIds[playerIndex];
    if (!this.validTargetPlayerIds().has(playerId)) return;
    this.sendTarget(playerId);
  }

  /** Activates the ability being targeted with the permanent or player {@code targetId}. */
  private sendTarget(targetId: string): void {
    if (this.planarActivation) {
      this.sendPlanarActivation(targetId);
    } else if (this.targetingForGraveyardAbility) {
      const msg: any = {
        type: MessageType.ACTIVATE_GRAVEYARD_ABILITY,
        graveyardCardIndex: this.targetingCardIndex,
        abilityIndex: this.targetingAbilityIndex >= 0 ? this.targetingAbilityIndex : 0,
        targetId
      };
      if (this.pendingAbilityXValue != null) {
        msg.xValue = this.pendingAbilityXValue;
      }
      this.websocketService.send(msg);
    } else if (this.targetingForAbility) {
      const msg: any = {
        type: MessageType.ACTIVATE_ABILITY,
        permanentIndex: this.targetingCardIndex,
        abilityIndex: this.targetingAbilityIndex,
        targetId
      };
      if (this.pendingAbilityXValue != null) {
        msg.xValue = this.pendingAbilityXValue;
      }
      this.sendActivateAbilityMessage(msg);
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
      this.clearGraveyardTargets();
      this.multiTargetSelectedIds.set(newSelected);
      if (newSelected.length < this.multiTargetMaxCount) {
        this.refreshMultiTargets(newSelected);
      } else {
        this.confirmMultiTargets();
      }
      return;
    }
    if (this.targetingForAbility) {
      const msg: any = {
        type: MessageType.ACTIVATE_ABILITY,
        permanentIndex: this.targetingCardIndex,
        abilityIndex: this.targetingAbilityIndex,
        targetId: cardId,
        targetZone: 'GRAVEYARD'
      };
      if (this.pendingAbilityXValue != null) {
        msg.xValue = this.pendingAbilityXValue;
      }
      this.sendActivateAbilityMessage(msg);
    }
    this.clearGraveyardTargets();
    this.resetTargetingState();
  }

  private clearGraveyardTargets(): void {
    this.targetingGraveyard = false;
    this.graveyardTargetCards = [];
    this.graveyardTargetCardIds = [];
    this.graveyardTargetPrompt = '';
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
    this.resetTargetingState();
  }

  cancelExileTargeting(): void {
    this.resetTargetingState();
  }

  cancelGraveyardTargeting(): void {
    const wasMultiTargeting = this.multiTargeting;
    this.clearGraveyardTargets();
    if (wasMultiTargeting) {
      this.cancelMultiTargeting();
    }
    this.resetTargetingState();
  }

  private resetTargetingState(): void {
    this.planarActivation = null;
    this.selectingTarget = false;
    this.targetingCardIndex = -1;
    this.targetingCardName = '';
    this.targetingForAbility = false;
    this.targetingForGraveyardAbility = false;
    this.targetingAbilityIndex = -1;
    this.validTargetIds.set(new Set());
    this.validTargetPlayerIds.set(new Set());
    this.targetingPrompt = '';
    this.targetingExile = false;
    this.exileTargetCards = [];
    this.exileTargetCardIds = [];
    this.exileTargetPrompt = '';
    this.pendingAbilityXValue = null;
  }

  cancelTargeting(): void {
    this.resetTargetingState();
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
    }
    this.resetSpellTargetingState();
  }

  cancelSpellTargeting(): void {
    this.resetSpellTargetingState();
  }

  private resetSpellTargetingState(): void {
    this.planarActivation = null;
    this.targetingSpell = false;
    this.targetingSpellCardIndex = -1;
    this.targetingSpellCardName = '';
    this.targetingForAbility = false;
    this.targetingAbilityIndex = -1;
    this.pendingAbilityXValue = null;
  }

  isValidTarget(perm: Permanent): boolean {
    return this.validTargetIds().has(perm.id);
  }

  addMultiTarget(permanentId: string): void {
    if (!this.multiTargeting) return;
    if (!this.validTargetIds().has(permanentId)) return;
    this.addMultiTargetId(permanentId);
  }

  addMultiTargetPlayer(playerIndex: number): void {
    if (!this.multiTargeting) return;
    const g = this.gameSignal();
    if (!g) return;
    const playerId = g.playerIds[playerIndex];
    if (!this.validTargetPlayerIds().has(playerId)) return;
    this.addMultiTargetId(playerId);
  }

  private addMultiTargetId(id: string): void {
    const current = this.multiTargetSelectedIds();
    if (current.includes(id) || current.length >= this.multiTargetMaxCount) return;
    const newSelected = [...current, id];
    this.multiTargetSelectedIds.set(newSelected);
    // Refresh valid targets for the next position
    if (newSelected.length < this.multiTargetMaxCount) {
      this.refreshMultiTargets(newSelected);
    }
  }

  removeMultiTarget(permanentId: string): void {
    if (!this.multiTargeting) return;
    const newSelected = this.multiTargetSelectedIds().filter(id => id !== permanentId);
    this.multiTargetSelectedIds.set(newSelected);
    this.refreshMultiTargets(newSelected);
  }

  /** Re-enumerates the next position's legal targets for whichever zone the ability lives in. */
  private refreshMultiTargets(selected: string[]): void {
    if (this.targetingForGraveyardAbility) {
      this.sendValidTargetsRequest(null, this.targetingAbilityIndex, selected, null, this.multiTargetCardIndex);
    } else {
      this.sendValidTargetsRequest(this.multiTargetCardIndex, this.targetingAbilityIndex, selected,
        this.pendingAbilityXValue);
    }
  }

  confirmMultiTargets(): void {
    if (!this.multiTargeting) return;
    const selected = [...this.multiTargetSelectedIds()];
    if (selected.length < this.multiTargetMinCount) return;
    // An activation that takes at most one target names it as its single target.
    const singleTarget = this.multiTargetMaxCount <= 1 ? selected[0] ?? null : undefined;

    this.multiTargeting = false;
    this.multiTargetSelectedIds.set([]);
    this.validTargetIds.set(new Set());
    this.validTargetPlayerIds.set(new Set());

    if (this.targetingForGraveyardAbility) {
      // Multi-target graveyard activated ability (Soul of Shandalar) — the targets ride in the
      // same list field the graveyard-card targeting flavour uses.
      this.websocketService.send({
        type: MessageType.ACTIVATE_GRAVEYARD_ABILITY,
        graveyardCardIndex: this.multiTargetCardIndex,
        abilityIndex: this.targetingAbilityIndex >= 0 ? this.targetingAbilityIndex : 0,
        ...(singleTarget === undefined ? { graveyardCardIds: selected } : singleTarget ? { targetId: singleTarget } : {})
      });
    } else if (this.targetingForAbility) {
      // Multi-target activated ability (e.g. Brass Squire)
      const msg: any = {
        type: MessageType.ACTIVATE_ABILITY,
        permanentIndex: this.multiTargetCardIndex,
        abilityIndex: this.targetingAbilityIndex,
        ...(singleTarget === undefined ? { targetIds: selected } : singleTarget ? { targetId: singleTarget } : {})
      };
      if (this.pendingAbilityXValue != null) {
        msg.xValue = this.pendingAbilityXValue;
      }
      this.sendActivateAbilityMessage(msg);
    }
    this.resetTargetingState();
    this.resetMultiTargetState();
  }

  cancelMultiTargeting(): void {
    this.multiTargeting = false;
    this.multiTargetSelectedIds.set([]);
    this.validTargetIds.set(new Set());
    this.validTargetPlayerIds.set(new Set());
    this.targetingForAbility = false;
    this.targetingForGraveyardAbility = false;
    this.targetingAbilityIndex = -1;
    this.resetMultiTargetState();
  }

  isMultiTargetSelected(permanentId: string): boolean {
    return this.multiTargetSelectedIds().includes(permanentId);
  }

  private resetMultiTargetState(): void {
    this.multiTargetCardIndex = -1;
    this.multiTargetCardName = '';
    this.multiTargetMinCount = 0;
    this.multiTargetMaxCount = 0;
  }

  toggleMode(optionIndex: number): void {
    if (!this.choosingMode) return;
    if (this.modeChoicesRequired === 1 && this.modeChoicesMax === 1) {
      this.modeSelectedIndices = [optionIndex];
      return;
    }
    if (this.modeSelectedIndices.includes(optionIndex)) {
      this.modeSelectedIndices = this.modeSelectedIndices.filter(i => i !== optionIndex);
    } else if (this.modeSelectedIndices.length < this.modeChoicesMax) {
      this.modeSelectedIndices = [...this.modeSelectedIndices, optionIndex];
    }
  }

  isModeSelected(optionIndex: number): boolean {
    return this.modeSelectedIndices.includes(optionIndex);
  }

  /**
   * Encodes the mode selection the same way the engine's ChooseOneEffect.encodeModeSelection
   * does: exact choose-one uses the 0-based mode index; several modes a negative bitmask.
   */
  private encodeModeSelection(indices: number[]): number {
    if (this.modeChoicesRequired === 1 && this.modeChoicesMax === 1) {
      return indices[0];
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
    if (!this.gameSignal()) return;

    const cardName = this.modeCardName;
    const permanentIndex = this.modeAbilityPermanentIndex;
    const abilityIndex = this.modeAbilityIndex;
    const chosen = this.modeSelectedIndices.map(i => this.modeOptions[i]);
    const encoded = this.encodeModeSelection(this.modeSelectedIndices);
    this.resetModeState();

    if (chosen.some(o => o.needsTarget)) {
      this.targetingCardIndex = permanentIndex;
      this.targetingCardName = cardName;
      this.targetingForAbility = true;
      this.targetingAbilityIndex = abilityIndex;
      this.pendingAbilityXValue = encoded;
      this.multiTargetCardIndex = permanentIndex;
      this.multiTargetCardName = cardName;
      this.sendValidTargetsRequest(permanentIndex, abilityIndex, [], encoded);
      return;
    }
    this.sendActivateAbilityMessage({
      type: MessageType.ACTIVATE_ABILITY,
      permanentIndex,
      abilityIndex,
      xValue: encoded
    });
  }

  cancelModes(): void {
    this.resetModeState();
  }

  private resetModeState(): void {
    this.choosingMode = false;
    this.modeCardName = '';
    this.modeOptions = [];
    this.modeChoicesRequired = 1;
    this.modeChoicesMax = 1;
    this.modeSelectedIndices = [];
    this.modeAbilityPermanentIndex = -1;
    this.modeAbilityIndex = -1;
  }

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

    // While paying for a held-back activation only mana production is actionable —
    // starting another non-mana activation would clobber the held message.
    const paying = this.payingForAbility;

    const usable = abilities.filter((a, i) => offered(a, i) && this.abilityUsableNow(perm, a, paying));
    if (usable.length === 0) {
      return;
    }

    if (usable.length === 1) {
      const abilityIndex = abilities.indexOf(usable[0]);
      this.activateAbilityAtIndex(index, abilityIndex, perm);
    } else {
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
      strictly affordable mana abilities while an activation payment is in progress. */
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
      const available = this.maximumXValue(perm, ability);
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

  /** The greatest X this player could announce for an ability that asks for one: no more than the server says
      its costs other than mana allow, and no more than the potential mana when the mana cost has {X}. */
  private maximumXValue(perm: Permanent, ability: ActivatedAbilityView): number {
    if (ability.xValueFromWaterbendCost) return this.availableWaterbendXValue(perm, ability);
    const otherCosts = this.gameSignal()?.abilityXMaximums?.[perm.id]?.[perm.card.activatedAbilities.indexOf(ability)];
    if (ability.manaCost?.includes('{X}')) {
      return Math.min(otherCosts ?? Infinity, this.potentialManaForX(ability.manaCost));
    }
    return otherCosts ?? this.availableXValue(perm, ability);
  }

  /** X can be paid MTGO-style by tapping more lands after announcing, so the cap is the potential mana
      (pool + untapped sources), not just what's floating now. */
  private potentialManaForX(manaCost: string): number {
    return Math.max(0,
      Math.max(this.totalManaFn(), this.potentialTotalManaFn()) - manaSymbolsBesideX(manaCost));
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
      enters payment mode. Color-aware and dual-land-correct, as the server computes it. */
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
    let totalUsed = 0;
    for (const [color, needed] of Object.entries(coloredNeeded)) {
      if ((pool[color] ?? 0) < needed) return false;
      totalUsed += needed;
    }
    const totalAvailable = Object.values(pool).reduce((sum, v) => sum + v, 0);
    return totalAvailable - totalUsed >= genericNeeded;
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
      this.modeAbilityPermanentIndex = permanentIndex;
      this.modeAbilityIndex = abilityIndex;
      this.modeCardName = perm.card.name;
      this.modeOptions = ability.modalOptions ?? [];
      this.modeChoicesRequired = ability.modalChoicesRequired ?? 1;
      this.modeChoicesMax = ability.modalChoicesMax ?? this.modeChoicesRequired;
      this.modeSelectedIndices = [];
      return;
    }

    if (ability.requiresXValue) {
      this.openAbilityX(permanentIndex, abilityIndex, perm,
        ability.xValueFromCardsInHandColor ? 0 : (ability.xValueMin ?? 1),
        this.maximumXValue(perm, ability));
      return;
    }

    // Variable loyalty cost (-X)
    if (ability.variableLoyaltyCost) {
      this.openAbilityX(permanentIndex, abilityIndex, perm, 0, perm.counters?.['LOYALTY'] ?? 0);
      return;
    }

    // Remove-X-counters cost (Night Dealings): X is capped by the counters on the permanent, and
    // the mana cost is paid separately, so this is a counter prompt rather than a mana one.
    if (ability.variableCounterCostType) {
      this.openAbilityX(permanentIndex, abilityIndex, perm, 0,
        perm.counters?.[ability.variableCounterCostType] ?? 0);
      return;
    }

    if (ability.manaCost?.includes('{X}')) {
      this.openAbilityX(permanentIndex, abilityIndex, perm, ability.xValueMin ?? 0,
        this.potentialManaForX(ability.manaCost));
      return;
    }

    // Spell targeting (counter spells from abilities)
    if (ability.needsSpellTarget) {
      this.targetingSpell = true;
      this.targetingSpellCardIndex = permanentIndex;
      this.targetingSpellCardName = perm.card.name;
      this.targetingForAbility = true;
      this.targetingAbilityIndex = abilityIndex;
      this.validTargetIds.set(new Set());
      this.sendValidTargetsRequest(permanentIndex, abilityIndex);
      return;
    }

    if (ability.needsTarget) {
      this.targetingCardIndex = permanentIndex;
      this.targetingCardName = perm.card.name;
      this.targetingForAbility = true;
      this.targetingAbilityIndex = abilityIndex;
      this.pendingAbilityXValue = null;
      this.multiTargetCardIndex = permanentIndex;
      this.multiTargetCardName = perm.card.name;
      this.sendValidTargetsRequest(permanentIndex, abilityIndex);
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

  private openAbilityX(permanentIndex: number, abilityIndex: number, perm: Permanent, input: number,
                       maximum: number): void {
    this.choosingXValue = true;
    this.xValueCardIndex = permanentIndex;
    this.xValueCardName = perm.card.name;
    this.xValueInput = input;
    this.xValueMaximum = maximum;
    this.targetingForAbility = true;
    this.targetingAbilityIndex = abilityIndex;
  }

  chooseAbility(choice: { ability: ActivatedAbilityView; index: number; usable: boolean }): void {
    if (!choice.usable) return;
    const perm = this.abilityChoiceSourceId
      ? this.opponentBattlefieldFn().find(p => p.id === this.abilityChoiceSourceId)
      : this.myBattlefieldFn()[this.abilityChoicePermanentIndex];
    if (!perm) return;
    this.activateAbilityAtIndex(this.abilityChoicePermanentIndex, choice.index, perm);
    this.cancelAbilityChoice();
  }

  cancelAbilityChoice(): void {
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
    if (this.selectingAbilityTarget) return false;
    // The held activation's own {T} cost: tapping the source for mana would break the
    // pending activation, so it stays locked while its payment is in progress.
    if (this.payingForAbility && this.pendingActivationRequiresTap
        && perm.id === this.pendingActivationPermanentId) return false;
    const paying = this.payingForAbility;
    return perm.card.activatedAbilities.some((a, i) => offered(a, i) && this.abilityUsableNow(perm, a, paying));
  }
}

/** The mana value of every symbol of {@code manaCost} but its {X}, each hybrid or colored symbol counting one. */
function manaSymbolsBesideX(manaCost: string | null | undefined): number {
  let base = 0;
  for (const symbol of (manaCost ?? '').replace(/\{X\}/g, '').match(/\{([^}]+)\}/g) ?? []) {
    const amount = parseInt(symbol.slice(1, -1));
    base += isNaN(amount) ? 1 : amount;
  }
  return base;
}
