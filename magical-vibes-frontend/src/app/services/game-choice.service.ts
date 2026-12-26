import { computed, inject, Injectable, Signal, signal } from '@angular/core';
import {
  WebsocketService, Game, MessageType, Card, Permanent,
  InteractionPromptNotification, RevealHandNotification, RevealLibraryTopNotification, RevealPermanentNotification,
  CombatDamageAssignmentNotification, ValidTargetsResponse
} from './websocket.service';
import { TargetingChoiceService } from './targeting-choice.service';
import { LibraryChoiceService } from './library-choice.service';
import { DamageChoiceService } from './damage-choice.service';
import { CastChoiceService } from './cast-choice.service';
import { isPermanentCreature } from '../components/game/battlefield.utils';

@Injectable({ providedIn: 'root' })
export class GameChoiceService {

  constructor(private websocketService: WebsocketService) {}

  readonly targeting = inject(TargetingChoiceService);
  readonly library = inject(LibraryChoiceService);
  readonly damage = inject(DamageChoiceService);
  readonly casting = inject(CastChoiceService);

  private gameSignal!: Signal<Game | null>;

  init(
    gameSignal: Signal<Game | null>,
    myBattlefieldFn: () => Permanent[],
    opponentBattlefieldFn: () => Permanent[],
    totalManaFn: () => number,
    potentialTotalManaFn: () => number = () => 0,
    potentialPayableAbilityIndicesFn: () => Record<string, number[]> = () => ({})
  ): void {
    this.reset();
    this.gameSignal = gameSignal;
    this.targeting.init(gameSignal, myBattlefieldFn, opponentBattlefieldFn, totalManaFn,
      potentialTotalManaFn, potentialPayableAbilityIndicesFn);
  }

  reset(): void {
    this.clearPrompts();
    // Reveal hand
    this.revealingHand = false;
    this.revealedHandCards = [];
    this.revealedHandPlayerName = '';
    // Reveal library top
    this.revealingLibraryTop = false;
    this.revealedLibraryTopCards = [];
    this.revealedLibraryTopPlayerName = '';
    this.revealingPermanent = false;
    this.revealedPermanentCard = null;
    this.revealedPermanentPlayerName = '';
    // Sub-services
    this.targeting.reset();
    this.library.reset();
    this.damage.reset();
    this.casting.reset();
  }

  /** Closes every prompt the server asks through an interaction, as when the cast it asked for is given up. */
  private clearPrompts(): void {
    // Hand choice
    this.choosingFromHand = false;
    this.choosableHandIndices.set(new Set());
    this.handChoicePrompt = '';
    this.handChoiceCanDecline = false;
    // List choice
    this.choosingFromList = false;
    this.listChoices.set([]);
    this.listChoiceDisabled.set(new Set());
    this.listChoicePrompt = '';
    this.listChoiceManaPayment = false;
    this.listChoiceSearchable = false;
    this.listChoiceSearchQuery.set('');
    // May ability
    this.awaitingMayAbility = false;
    this.mayAbilityPrompt = '';
    this.mayAbilityCanPay = true;
    this.mayAbilityManaCost = null;
    // Permanent choice
    this.choosingPermanent = false;
    this.choosablePermanentIds.set(new Set());
    this.choosablePlayerIds.set(new Set());
    this.permanentChoiceCards = [];
    this.permanentChoicePrompt = '';
    // Multi-permanent
    this.choosingMultiplePermanents = false;
    this.multiPermanentChoiceIds.set(new Set());
    this.multiPermanentSelectedIds.set(new Set());
    this.multiPermanentChoiceCards = [];
    this.multiPermanentChoiceCardIds = [];
    this.multiPermanentMinCount = 0;
    this.multiPermanentMaxCount = 0;
    this.multiPermanentChoicePrompt = '';
    // Multi-graveyard
    this.choosingGraveyardCards = false;
    this.multiGraveyardCards = [];
    this.graveyardChoiceCardIds = [];
    this.graveyardChoiceSelectedIds.set(new Set());
    this.graveyardChoiceMinCount = 0;
    this.graveyardChoiceMaxCount = 0;
    this.multiGraveyardPrompt = '';
    // Choose from revealed hand
    this.choosingFromRevealedHand = false;
    this.revealedHandChoosableIndices = new Set();
    this.revealedHandChoicePrompt = '';
    this.revealedHandChoiceOptional = false;
    // Choose from graveyard
    this.choosingFromGraveyard = false;
    this.graveyardChoiceIndices = [];
    this.graveyardChoicePoolCards = null;
    this.graveyardChoicePrompt = '';
    this.graveyardChoiceAllGraveyards = false;
    // X value choice
    this.awaitingXValueChoice = false;
    this.xValueChoicePrompt = '';
    this.xValueChoiceMinValue = 0;
    this.xValueChoiceMaxValue = 0;
    this.xValueChoiceInput = 0;
    this.xValueChoiceManaPayment = false;
  }

  // --- Hand choice state ---
  choosingFromHand = false;
  choosableHandIndices = signal(new Set<number>());
  handChoicePrompt = '';
  handChoiceCanDecline = false;

  // --- List choice state ---
  choosingFromList = false;
  listChoices = signal<string[]>([]);
  /**
   * Options the server greyed out because they would strand the payment in progress — e.g. every
   * colour but red on a Birds of Paradise tapped to help cast a {3}{G}{R} spell. Presentation only:
   * the server still accepts any option, so cancelling the cast makes the whole list clickable again.
   */
  listChoiceDisabled = signal(new Set<string>());
  listChoicePrompt = '';
  /** Whether some of the options pay mana ("Pay {2}"), so mana sources may be tapped while choosing. */
  listChoiceManaPayment = false;
  // When true the options are a large card-name list; render an autocomplete search box.
  listChoiceSearchable = false;
  listChoiceSearchQuery = signal('');

  // Options shown under the search box: filtered by the query (case-insensitive substring),
  // capped so a full deck's worth of names never floods the panel. Empty until the player types.
  filteredListChoices = computed<string[]>(() => {
    const query = this.listChoiceSearchQuery().trim().toLowerCase();
    if (!query) return [];
    return this.listChoices()
      .filter(option => option.toLowerCase().includes(query))
      .slice(0, 50);
  });

  // --- May ability state ---
  awaitingMayAbility = false;
  mayAbilityPrompt = '';
  mayAbilityCanPay = true;
  mayAbilityManaCost: string | null = null;

  // --- Permanent choice state ---
  choosingPermanent = false;
  choosablePermanentIds = signal(new Set<string>());
  choosablePlayerIds = signal(new Set<string>());
  /** The choices that are cards in a graveyard or in exile, which the board doesn't show. */
  permanentChoiceCards: Card[] = [];
  permanentChoicePrompt = '';

  // --- Multi-permanent state ---
  choosingMultiplePermanents = false;
  multiPermanentChoiceIds = signal(new Set<string>());
  multiPermanentSelectedIds = signal(new Set<string>());
  multiPermanentChoiceCards: Card[] = [];
  multiPermanentChoiceCardIds: string[] = [];
  multiPermanentMinCount = 0;
  multiPermanentMaxCount = 0;
  multiPermanentChoicePrompt = '';

  // --- Multi-graveyard choice state ---
  choosingGraveyardCards = false;
  multiGraveyardCards: Card[] = [];
  graveyardChoiceCardIds: string[] = [];
  graveyardChoiceSelectedIds = signal(new Set<string>());
  graveyardChoiceMinCount = 0;
  graveyardChoiceMaxCount = 0;
  multiGraveyardPrompt = '';

  // --- Reveal hand state ---
  revealingHand = false;
  revealedHandCards: Card[] = [];
  revealedHandPlayerName = '';

  // --- Reveal library top state (Orcish Spy) ---
  revealingLibraryTop = false;
  revealedLibraryTopCards: Card[] = [];
  revealedLibraryTopPlayerName = '';

  revealingPermanent = false;
  revealedPermanentCard: Card | null = null;
  revealedPermanentPlayerName = '';

  // --- Choose from revealed hand state ---
  choosingFromRevealedHand = false;
  revealedHandChoosableIndices = new Set<number>();
  revealedHandChoicePrompt = '';
  revealedHandChoiceOptional = false;

  // --- Choose from graveyard state ---
  choosingFromGraveyard = false;
  graveyardChoiceIndices: number[] = [];
  /** The server's card pool when the indices address one (cross-graveyard picks); null for the own graveyard. */
  graveyardChoicePoolCards: Card[] | null = null;
  graveyardChoicePrompt = '';
  graveyardChoiceAllGraveyards = false;

  // --- X value choice state ---
  awaitingXValueChoice = false;
  xValueChoicePrompt = '';
  xValueChoiceMinValue = 0;
  xValueChoiceMaxValue = 0;
  xValueChoiceInput = 0;
  xValueChoiceManaPayment = false;

  // ========== Message handlers ==========

  /**
   * The single entry point for interaction prompts: routes by the message's shape to the
   * same UI state each per-kind message used to set. CARD_INDEX_PICK distinguishes picking
   * from the player's own hand (no cards payload) from picking out of presented cards
   * (a revealed hand).
   */
  handleInteractionPrompt(msg: InteractionPromptNotification): void {
    this.casting.onPrompt(msg.cast);
    switch (msg.shape) {
      case 'CARD_INDEX_PICK':
        if (msg.cards) {
          this.revealingHand = true;
          this.choosingFromRevealedHand = true;
          this.revealedHandCards = msg.cards;
          this.revealedHandChoosableIndices = new Set(msg.cardIndices ?? []);
          this.revealedHandChoicePrompt = msg.prompt;
          this.revealedHandChoiceOptional = msg.declinable ?? false;
          this.revealedHandPlayerName = '';
        } else {
          this.choosingFromHand = true;
          this.choosableHandIndices.set(new Set(msg.cardIndices ?? []));
          this.handChoicePrompt = msg.prompt;
          this.handChoiceCanDecline = msg.declinable ?? false;
        }
        break;
      case 'LIST_PICK':
        this.choosingFromList = true;
        this.listChoices.set(msg.options ?? []);
        this.listChoiceDisabled.set(new Set(msg.disabledOptions ?? []));
        this.listChoicePrompt = msg.prompt;
        this.listChoiceManaPayment = msg.manaPayment ?? false;
        this.listChoiceSearchable = msg.searchable ?? false;
        this.listChoiceSearchQuery.set('');
        break;
      case 'ACCEPT_DECLINE':
        this.awaitingMayAbility = true;
        this.mayAbilityPrompt = msg.prompt;
        this.mayAbilityCanPay = msg.canPay ?? true;
        this.mayAbilityManaCost = msg.manaCost ?? null;
        break;
      case 'PERMANENT_PICK':
        this.choosingPermanent = true;
        this.choosablePermanentIds.set(new Set(msg.permanentIds ?? []));
        this.choosablePlayerIds.set(new Set(msg.playerIds ?? []));
        this.permanentChoiceCards = msg.cards ?? [];
        this.permanentChoicePrompt = msg.prompt;
        break;
      case 'MULTI_PERMANENT_PICK':
        this.choosingMultiplePermanents = true;
        this.multiPermanentChoiceCards = msg.cards ?? [];
        this.multiPermanentChoiceCardIds = msg.cardIds ?? [];
        this.multiPermanentChoiceIds.set(new Set([
          ...(msg.permanentIds ?? []),
          ...(msg.playerIds ?? []),
          ...(msg.cardIds ?? [])
        ]));
        this.multiPermanentSelectedIds.set(new Set());
        this.multiPermanentMinCount = msg.minCount ?? 0;
        this.multiPermanentMaxCount = msg.maxCount ?? 0;
        this.multiPermanentChoicePrompt = msg.prompt;
        break;
      case 'MULTI_CARD_PICK':
        this.choosingGraveyardCards = true;
        this.multiGraveyardCards = msg.cards ?? [];
        this.graveyardChoiceCardIds = msg.cardIds ?? [];
        this.graveyardChoiceSelectedIds.set(new Set());
        this.graveyardChoiceMinCount = msg.minCount ?? 0;
        this.graveyardChoiceMaxCount = msg.maxCount ?? 0;
        this.multiGraveyardPrompt = msg.prompt;
        break;
      case 'GRAVEYARD_INDEX_PICK':
        this.choosingFromGraveyard = true;
        this.graveyardChoiceIndices = msg.cardIndices ?? [];
        this.graveyardChoicePoolCards = msg.cards ?? null;
        this.graveyardChoicePrompt = msg.prompt;
        this.graveyardChoiceAllGraveyards = msg.allGraveyards ?? false;
        break;
      case 'NUMBER_PICK':
        this.awaitingXValueChoice = true;
        this.xValueChoicePrompt = msg.prompt;
        this.xValueChoiceMinValue = msg.minCount ?? 0;
        this.xValueChoiceMaxValue = msg.maxCount ?? 0;
        this.xValueChoiceInput = this.xValueChoiceMinValue;
        this.xValueChoiceManaPayment = msg.manaPayment ?? false;
        break;
      case 'SCRY_ORDER':
        this.library.handleScry(msg);
        break;
      case 'CARD_ORDER':
        this.library.handleReorderLibraryCards(msg);
        break;
      case 'LIBRARY_INDEX_PICK':
        this.library.handleChooseCardFromLibrary(msg);
        break;
      case 'CARD_DISTRIBUTION':
        this.library.handleDistributeCards(msg);
        break;
    }
  }

  handleRevealHand(msg: RevealHandNotification): void {
    this.revealingHand = true;
    this.revealedHandCards = msg.cards;
    this.revealedHandPlayerName = msg.playerName;
  }

  handleRevealLibraryTop(msg: RevealLibraryTopNotification): void {
    this.revealingLibraryTop = true;
    this.revealedLibraryTopCards = msg.cards;
    this.revealedLibraryTopPlayerName = msg.playerName;
  }

  handleRevealPermanent(msg: RevealPermanentNotification): void {
    this.revealingPermanent = true;
    this.revealedPermanentCard = msg.card;
    this.revealedPermanentPlayerName = msg.playerName;
  }

  handleCombatDamageAssignment(msg: CombatDamageAssignmentNotification): void {
    this.damage.handleCombatDamageAssignment(msg);
  }

  handleValidTargetsResponse(msg: ValidTargetsResponse): void {
    this.targeting.handleValidTargetsResponse(msg);
  }

  // ========== User actions ==========

  /** Answers the prompt on screen; a cast it asked about asks its next question, if any, in a new prompt. */
  private sendAnswer(answer: object): void {
    this.websocketService.send({ type: MessageType.INTERACTION_ANSWER, ...answer });
    this.casting.onAnswered();
  }

  /**
   * Gives up the cast the prompt on screen asks about, when the server says it may be given up (CR 734.1): its prompt
   * closes, as the server forgets it.
   */
  cancelCast(): void {
    if (!this.casting.cancelCast()) return;
    this.clearPrompts();
    this.closeRevealedHandChoice();
  }

  chooseCardFromHand(index: number): void {
    const g = this.gameSignal();
    if (!g || !this.choosingFromHand) return;
    if (!this.choosableHandIndices().has(index)) return;
    this.sendAnswer({
      shape: 'CARD_INDEX_PICK',
      index: index
    });
    this.choosingFromHand = false;
    this.choosableHandIndices.set(new Set());
    this.handChoicePrompt = '';
  }

  declineHandChoice(): void {
    const g = this.gameSignal();
    if (!g || !this.choosingFromHand) return;
    this.sendAnswer({
      shape: 'CARD_INDEX_PICK',
      index: -1
    });
    this.choosingFromHand = false;
    this.choosableHandIndices.set(new Set());
    this.handChoicePrompt = '';
  }

  updateListChoiceSearch(query: string): void {
    this.listChoiceSearchQuery.set(query);
  }

  chooseFromList(choice: string): void {
    if (!this.choosingFromList || this.listChoiceDisabled().has(choice)) return;
    this.sendAnswer({
      shape: 'LIST_PICK',
      choice: choice
    });
    this.choosingFromList = false;
    this.listChoices.set([]);
    this.listChoiceDisabled.set(new Set());
    this.listChoicePrompt = '';
    this.listChoiceManaPayment = false;
    this.listChoiceSearchable = false;
    this.listChoiceSearchQuery.set('');
  }

  acceptMayAbility(): void {
    if (!this.awaitingMayAbility) return;
    this.sendAnswer({
      shape: 'ACCEPT_DECLINE',
      accepted: true
    });
    this.awaitingMayAbility = false;
    this.mayAbilityPrompt = '';
    this.mayAbilityCanPay = true;
    this.mayAbilityManaCost = null;
  }

  declineMayAbility(): void {
    if (!this.awaitingMayAbility) return;
    this.sendAnswer({
      shape: 'ACCEPT_DECLINE',
      accepted: false
    });
    this.awaitingMayAbility = false;
    this.mayAbilityPrompt = '';
    this.mayAbilityCanPay = true;
    this.mayAbilityManaCost = null;
  }

  confirmXValueChoice(): void {
    if (!this.awaitingXValueChoice) return;
    this.sendAnswer({
      shape: 'NUMBER_PICK',
      number: this.xValueChoiceInput
    });
    this.awaitingXValueChoice = false;
    this.xValueChoicePrompt = '';
    this.xValueChoiceMinValue = 0;
    this.xValueChoiceMaxValue = 0;
    this.xValueChoiceInput = 0;
    this.xValueChoiceManaPayment = false;
  }

  cancelXValueChoice(): void {
    if (!this.awaitingXValueChoice) return;
    this.sendAnswer({
      shape: 'NUMBER_PICK',
      number: 0
    });
    this.awaitingXValueChoice = false;
    this.xValueChoicePrompt = '';
    this.xValueChoiceMinValue = 0;
    this.xValueChoiceMaxValue = 0;
    this.xValueChoiceInput = 0;
    this.xValueChoiceManaPayment = false;
  }

  choosePermanent(permanentId: string): void {
    if (!this.choosingPermanent) return;
    if (!this.choosablePermanentIds().has(permanentId) && !this.choosablePlayerIds().has(permanentId)) return;
    this.sendAnswer({
      shape: 'PERMANENT_PICK',
      id: permanentId
    });
    this.choosingPermanent = false;
    this.choosablePermanentIds.set(new Set());
    this.choosablePlayerIds.set(new Set());
    this.permanentChoiceCards = [];
    this.permanentChoicePrompt = '';
  }

  toggleMultiPermanentSelection(permanentId: string): void {
    if (!this.choosingMultiplePermanents) return;
    if (!this.multiPermanentChoiceIds().has(permanentId)) return;
    const selected = new Set(this.multiPermanentSelectedIds());
    if (selected.has(permanentId)) {
      selected.delete(permanentId);
    } else if (selected.size < this.multiPermanentMaxCount) {
      selected.add(permanentId);
    }
    this.multiPermanentSelectedIds.set(selected);
  }

  toggleMultiPermanentCardSelection(cardId: string): void {
    this.toggleMultiPermanentSelection(cardId);
  }

  /** False until the selection reaches the prompt's minimum count. */
  get canConfirmMultiPermanentChoice(): boolean {
    return this.choosingMultiplePermanents
      && this.multiPermanentSelectedIds().size >= this.multiPermanentMinCount;
  }

  confirmMultiPermanentChoice(): void {
    if (!this.canConfirmMultiPermanentChoice) return;
    this.sendAnswer({
      shape: 'MULTI_PERMANENT_PICK',
      ids: Array.from(this.multiPermanentSelectedIds())
    });
    this.choosingMultiplePermanents = false;
    this.multiPermanentChoiceIds.set(new Set());
    this.multiPermanentSelectedIds.set(new Set());
    this.multiPermanentChoiceCards = [];
    this.multiPermanentChoiceCardIds = [];
    this.multiPermanentMinCount = 0;
    this.multiPermanentMaxCount = 0;
    this.multiPermanentChoicePrompt = '';
  }

  toggleGraveyardCardSelection(index: number): void {
    if (!this.choosingGraveyardCards) return;
    const cardId = this.graveyardChoiceCardIds[index];
    if (!cardId) return;
    const selected = new Set(this.graveyardChoiceSelectedIds());
    if (selected.has(cardId)) {
      selected.delete(cardId);
    } else if (selected.size < this.graveyardChoiceMaxCount) {
      selected.add(cardId);
    }
    this.graveyardChoiceSelectedIds.set(selected);
  }

  confirmGraveyardCardChoice(): void {
    if (!this.choosingGraveyardCards
      || this.graveyardChoiceSelectedIds().size < this.graveyardChoiceMinCount) return;
    this.sendAnswer({
      shape: 'MULTI_CARD_PICK',
      ids: Array.from(this.graveyardChoiceSelectedIds())
    });
    this.choosingGraveyardCards = false;
    this.multiGraveyardCards = [];
    this.graveyardChoiceCardIds = [];
    this.graveyardChoiceSelectedIds.set(new Set());
    this.graveyardChoiceMinCount = 0;
    this.graveyardChoiceMaxCount = 0;
    this.multiGraveyardPrompt = '';
  }

  getOptionDisplayName(color: string): string {
    switch (color) {
      case 'WHITE': return 'White';
      case 'BLUE': return 'Blue';
      case 'BLACK': return 'Black';
      case 'RED': return 'Red';
      case 'GREEN': return 'Green';
      case 'COLORLESS': return 'Colorless';
      case 'PLAINS': return 'Plains';
      case 'ISLAND': return 'Island';
      case 'SWAMP': return 'Swamp';
      case 'MOUNTAIN': return 'Mountain';
      case 'FOREST': return 'Forest';
      case 'ARTIFACT': return 'Artifact';
      case 'CREATURE': return 'Creature';
      case 'ENCHANTMENT': return 'Enchantment';
      case 'LAND': return 'Land';
      case 'PLANESWALKER': return 'Planeswalker';
      case 'ODD': return 'Odd';
      case 'EVEN': return 'Even';
      default: return color;
    }
  }

  isChoosableCard(index: number): boolean {
    return this.choosableHandIndices().has(index);
  }

  // ========== Reveal hand ==========

  closeRevealHand(): void {
    this.revealingHand = false;
    this.revealedHandCards = [];
    this.revealedHandPlayerName = '';
  }

  closeRevealLibraryTop(): void {
    this.revealingLibraryTop = false;
    this.revealedLibraryTopCards = [];
    this.revealedLibraryTopPlayerName = '';
  }

  closeRevealPermanent(): void {
    this.revealingPermanent = false;
    this.revealedPermanentCard = null;
    this.revealedPermanentPlayerName = '';
  }

  chooseFromRevealedHand(index: number): void {
    if (!this.choosingFromRevealedHand) return;
    if (!this.revealedHandChoosableIndices.has(index)) return;
    this.sendAnswer({
      shape: 'CARD_INDEX_PICK',
      index: index
    });
    this.closeRevealedHandChoice();
  }

  declineFromRevealedHand(): void {
    if (!this.choosingFromRevealedHand || !this.revealedHandChoiceOptional) return;
    this.sendAnswer({
      shape: 'CARD_INDEX_PICK',
      index: -1
    });
    this.closeRevealedHandChoice();
  }

  private closeRevealedHandChoice(): void {
    this.choosingFromRevealedHand = false;
    this.revealingHand = false;
    this.revealedHandCards = [];
    this.revealedHandChoosableIndices = new Set();
    this.revealedHandChoicePrompt = '';
    this.revealedHandChoiceOptional = false;
  }

  isRevealedHandCardChoosable(index: number): boolean {
    return this.choosingFromRevealedHand && this.revealedHandChoosableIndices.has(index);
  }

  // ========== Mana tapping (X value choice & may ability) ==========

  /** Whether the prompt on screen asks for a mana payment, during which mana abilities may be activated (CR 605.3a). */
  get payingMana(): boolean {
    return this.awaitingXValueChoice || (this.awaitingMayAbility && this.mayAbilityManaCost != null)
      || (this.choosingFromList && (this.listChoiceManaPayment || this.casting.payingForCast));
  }

  canTapForMana(perm: Permanent): boolean {
    const allowTap = this.payingMana;
    if (!allowTap || perm.tapped) return false;
    if (perm.summoningSick && isPermanentCreature(perm)) return false;
    // Has a mana ability (lands, mana creatures, mana rocks)
    return perm.card.activatedAbilities.some(a => a.isManaAbility);
  }

  updateMayAbilityCanPay(manaPool: Record<string, number>): void {
    if (this.awaitingMayAbility && this.mayAbilityManaCost) {
      this.mayAbilityCanPay = this.canPayFrom(this.mayAbilityManaCost, manaPool);
    }
  }

  /** Greys out the options that pay mana ("Pay {2}") the pool can't pay yet. */
  updateListChoicePayable(manaPool: Record<string, number>): void {
    if (!this.choosingFromList || !this.listChoiceManaPayment) {
      return;
    }
    this.listChoiceDisabled.set(new Set(this.listChoices().filter(option => {
      const manaCost = option.match(/^Pay ((?:\{[^}]+\})+)/)?.[1];
      return manaCost != null && !this.canPayFrom(manaCost, manaPool);
    })));
  }

  private canPayFrom(manaCost: string, manaPool: Record<string, number>): boolean {
    const tokens = manaCost.match(/\{([^}]+)\}/g)?.map(t => t.slice(1, -1)) ?? [];
    const coloredNeeded: Record<string, number> = {};
    let genericNeeded = 0;
    let hasX = false;

    for (const token of tokens) {
      if (/^\d+$/.test(token)) {
        genericNeeded += parseInt(token);
      } else if (token === 'X') {
        hasX = true;
      } else {
        coloredNeeded[token] = (coloredNeeded[token] ?? 0) + 1;
      }
    }

    // Check each colored requirement
    for (const [color, needed] of Object.entries(coloredNeeded)) {
      if ((manaPool[color] ?? 0) < needed) {
        return false;
      }
    }

    // Calculate remaining mana after colored costs
    const totalAvailable = Object.values(manaPool).reduce((sum, v) => sum + v, 0);
    const coloredSpent = Object.values(coloredNeeded).reduce((sum, v) => sum + v, 0);
    const remaining = totalAvailable - coloredSpent;

    return hasX ? remaining > genericNeeded : remaining >= genericNeeded;
  }

  // ========== Graveyard choice ==========

  get graveyardChoiceCards(): { card: Card; index: number; owner: string }[] {
    const g = this.gameSignal();
    if (!g) return [];
    const result: { card: Card; index: number; owner: string }[] = [];
    const pool = this.graveyardChoicePoolCards;

    if (this.graveyardChoiceAllGraveyards && pool) {
      // The server sends every pool card; one exiled face down comes as a face-down placeholder.
      for (const idx of this.graveyardChoiceIndices) {
        const card = pool[idx];
        if (!card) continue;
        const ownerIdx = g.graveyards.findIndex(gy => gy.some(c => c.id === card.id));
        result.push({ card, index: idx, owner: ownerIdx >= 0 ? g.playerNames[ownerIdx] ?? 'Unknown' : 'Exile' });
      }
    } else {
      const myId = this.websocketService.currentUser?.userId ?? '';
      const myPlayerIdx = g.playerIds.indexOf(myId);
      const graveyard = g.graveyards[myPlayerIdx] ?? [];
      const ownerName = g.playerNames[myPlayerIdx] ?? 'Unknown';
      for (const idx of this.graveyardChoiceIndices) {
        if (idx >= 0 && idx < graveyard.length) {
          result.push({ card: graveyard[idx], index: idx, owner: ownerName });
        }
      }
    }

    return result;
  }

  chooseGraveyardCard(index: number): void {
    if (!this.choosingFromGraveyard) return;
    this.sendAnswer({
      shape: 'GRAVEYARD_INDEX_PICK',
      index: index
    });
    this.choosingFromGraveyard = false;
    this.graveyardChoiceIndices = [];
    this.graveyardChoicePoolCards = null;
    this.graveyardChoicePrompt = '';
    this.graveyardChoiceAllGraveyards = false;
  }
}
