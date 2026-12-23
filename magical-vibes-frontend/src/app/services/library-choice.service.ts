import { Injectable } from '@angular/core';
import {
  WebsocketService, MessageType, Card,
  InteractionPromptNotification
} from './websocket.service';

@Injectable({ providedIn: 'root' })
export class LibraryChoiceService {

  constructor(private websocketService: WebsocketService) {}

  // --- Scry state ---
  scrying = false;
  scryCards: Card[] = [];
  scryPrompt = '';
  scryTopIndices: number[] = [];
  scryBottomIndices: number[] = [];
  scrycastCardIndices: number[] = [];
  // Surveil reuses the scry pile UI, but the reject pile goes to the graveyard, not the bottom.
  scryToGraveyard = false;

  // --- Library search state ---
  searchingLibrary = false;
  librarySearchCards: Card[] = [];
  /** How many of the shown cards may be chosen: the first ones. The others are only looked at. */
  librarySearchSelectableCount = 0;
  librarySearchPrompt = '';
  librarySearchCanFailToFind = false;

  // --- Library reorder state ---
  reorderingLibrary = false;
  reorderAllCards: Card[] = [];
  reorderAvailableIndices: number[] = [];
  reorderOriginalIndices: number[] = [];
  reorderPrompt = '';

  distributingCards = false;
  distributionCards: Card[] = [];
  distributionDestinations: string[] = [];
  distributionPrompt = '';
  /** The card index put into each destination so far, in destination order. */
  distributionAssigned: number[] = [];

  reset(): void {
    this.scrying = false;
    this.scryCards = [];
    this.scryPrompt = '';
    this.scryTopIndices = [];
    this.scryBottomIndices = [];
    this.scrycastCardIndices = [];
    this.scryToGraveyard = false;
    this.searchingLibrary = false;
    this.librarySearchCards = [];
    this.librarySearchSelectableCount = 0;
    this.librarySearchPrompt = '';
    this.librarySearchCanFailToFind = false;
    this.reorderingLibrary = false;
    this.reorderAllCards = [];
    this.reorderAvailableIndices = [];
    this.reorderOriginalIndices = [];
    this.reorderPrompt = '';
    this.clearDistribution();
  }

  // ========== Message handlers ==========

  handleScry(msg: InteractionPromptNotification): void {
    this.scrying = true;
    this.scryCards = msg.cards ?? [];
    this.scryPrompt = msg.prompt;
    this.scryTopIndices = [];
    this.scryBottomIndices = [];
    this.scrycastCardIndices = msg.scrycastCardIndices ?? [];
    this.scryToGraveyard = msg.allGraveyards === true;
  }

  handleReorderLibraryCards(msg: InteractionPromptNotification): void {
    this.reorderingLibrary = true;
    this.reorderAllCards = msg.cards ?? [];
    this.reorderAvailableIndices = this.reorderAllCards.map((_, i) => i);
    this.reorderOriginalIndices = [];
    this.reorderPrompt = msg.prompt;
  }

  handleChooseCardFromLibrary(msg: InteractionPromptNotification): void {
    this.searchingLibrary = true;
    this.librarySearchCards = msg.cards ?? [];
    this.librarySearchSelectableCount = msg.cardIndices?.length ?? this.librarySearchCards.length;
    this.librarySearchPrompt = msg.prompt;
    this.librarySearchCanFailToFind = msg.declinable ?? false;
  }

  handleDistributeCards(msg: InteractionPromptNotification): void {
    this.distributingCards = true;
    this.distributionCards = msg.cards ?? [];
    this.distributionDestinations = msg.options ?? [];
    this.distributionPrompt = msg.prompt;
    this.distributionAssigned = [];
  }

  // ========== Scry ==========

  get scryAvailableCards(): { card: Card; originalIndex: number }[] {
    return this.scryCards
      .map((card, i) => ({ card, originalIndex: i }))
      .filter(item => !this.scryTopIndices.includes(item.originalIndex) && !this.scryBottomIndices.includes(item.originalIndex));
  }

  get scryTopCards(): { card: Card; originalIndex: number; position: number }[] {
    return this.scryTopIndices.map((origIdx, pos) => ({
      card: this.scryCards[origIdx],
      originalIndex: origIdx,
      position: pos + 1
    }));
  }

  get scryBottomCards(): { card: Card; originalIndex: number }[] {
    return this.scryBottomIndices.map(origIdx => ({
      card: this.scryCards[origIdx],
      originalIndex: origIdx
    }));
  }

  scryToTop(originalIndex: number): void {
    this.scryTopIndices = [...this.scryTopIndices, originalIndex];
  }

  scryToBottom(originalIndex: number): void {
    this.scryBottomIndices = [...this.scryBottomIndices, originalIndex];
  }

  canScrycast(originalIndex: number): boolean {
    return !this.scryToGraveyard
      && this.scrycastCardIndices.includes(originalIndex)
      && this.scryAvailableCards.length === 1;
  }

  scrycast(originalIndex: number): void {
    if (!this.canScrycast(originalIndex)) return;
    this.websocketService.send({
      type: MessageType.INTERACTION_ANSWER,
      shape: 'SCRY_ORDER',
      order: this.scryTopIndices,
      secondOrder: this.scryBottomIndices,
      scrycastIndex: originalIndex
    });
    this.scrying = false;
    this.scryCards = [];
    this.scryPrompt = '';
    this.scryTopIndices = [];
    this.scryBottomIndices = [];
    this.scrycastCardIndices = [];
    this.scryToGraveyard = false;
  }

  undoScry(): void {
    // Undo last action from either pile
    if (this.scryBottomIndices.length > 0 && (this.scryTopIndices.length === 0 ||
        this.scryBottomIndices.length >= this.scryTopIndices.length)) {
      this.scryBottomIndices = this.scryBottomIndices.slice(0, -1);
    } else if (this.scryTopIndices.length > 0) {
      this.scryTopIndices = this.scryTopIndices.slice(0, -1);
    }
  }

  undoScryTop(): void {
    if (this.scryTopIndices.length > 0) {
      this.scryTopIndices = this.scryTopIndices.slice(0, -1);
    }
  }

  undoScryBottom(): void {
    if (this.scryBottomIndices.length > 0) {
      this.scryBottomIndices = this.scryBottomIndices.slice(0, -1);
    }
  }

  confirmScry(): void {
    this.websocketService.send({
      type: MessageType.INTERACTION_ANSWER,
      shape: 'SCRY_ORDER',
      order: this.scryTopIndices,
      secondOrder: this.scryBottomIndices
    });
    this.scrying = false;
    this.scryCards = [];
    this.scryPrompt = '';
    this.scryTopIndices = [];
    this.scryBottomIndices = [];
    this.scrycastCardIndices = [];
    this.scryToGraveyard = false;
  }

  // ========== Library search ==========

  chooseLibraryCard(index: number): void {
    if (!this.searchingLibrary || index >= this.librarySearchSelectableCount) return;
    this.websocketService.send({
      type: MessageType.INTERACTION_ANSWER,
      shape: 'LIBRARY_INDEX_PICK',
      index: index
    });
    this.searchingLibrary = false;
    this.librarySearchCards = [];
    this.librarySearchSelectableCount = 0;
    this.librarySearchPrompt = '';
    this.librarySearchCanFailToFind = false;
  }

  declineLibrarySearch(): void {
    if (!this.searchingLibrary) return;
    this.websocketService.send({
      type: MessageType.INTERACTION_ANSWER,
      shape: 'LIBRARY_INDEX_PICK',
      index: -1
    });
    this.searchingLibrary = false;
    this.librarySearchCards = [];
    this.librarySearchSelectableCount = 0;
    this.librarySearchPrompt = '';
    this.librarySearchCanFailToFind = false;
  }

  // ========== Library reorder ==========

  get reorderAvailableCards(): { card: Card; originalIndex: number }[] {
    return this.reorderAvailableIndices.map(i => ({ card: this.reorderAllCards[i], originalIndex: i }));
  }

  get reorderPlacedCards(): { card: Card; originalIndex: number; position: number }[] {
    return this.reorderOriginalIndices.map((origIdx, pos) => ({
      card: this.reorderAllCards[origIdx],
      originalIndex: origIdx,
      position: pos + 1
    }));
  }

  selectReorderCard(originalIndex: number): void {
    this.reorderOriginalIndices = [...this.reorderOriginalIndices, originalIndex];
    this.reorderAvailableIndices = this.reorderAvailableIndices.filter(i => i !== originalIndex);
  }

  undoLastReorderCard(): void {
    if (this.reorderOriginalIndices.length === 0) return;
    const lastIdx = this.reorderOriginalIndices[this.reorderOriginalIndices.length - 1];
    this.reorderOriginalIndices = this.reorderOriginalIndices.slice(0, -1);
    this.reorderAvailableIndices = [...this.reorderAvailableIndices, lastIdx];
  }

  confirmReorder(): void {
    this.websocketService.send({
      type: MessageType.INTERACTION_ANSWER,
      shape: 'CARD_ORDER',
      order: this.reorderOriginalIndices
    });
    this.reorderingLibrary = false;
    this.reorderAllCards = [];
    this.reorderAvailableIndices = [];
    this.reorderOriginalIndices = [];
    this.reorderPrompt = '';
  }

  /** The destination the next clicked card goes to, or null once every destination has its card. */
  get distributionNextDestination(): string | null {
    return this.distributionDestinations[this.distributionAssigned.length] ?? null;
  }

  get distributionAvailableCards(): { card: Card; originalIndex: number }[] {
    return this.distributionCards
      .map((card, i) => ({ card, originalIndex: i }))
      .filter(item => !this.distributionAssigned.includes(item.originalIndex));
  }

  /** Each destination that has its card, with that card. */
  get distributionPlacements(): { destination: string; card: Card }[] {
    return this.distributionAssigned.map((cardIndex, i) => ({
      destination: this.distributionDestinations[i],
      card: this.distributionCards[cardIndex]
    }));
  }

  get distributionComplete(): boolean {
    return this.distributionCards.length > 0
      && this.distributionAssigned.length === this.distributionDestinations.length;
  }

  selectDistributionCard(originalIndex: number): void {
    if (this.distributionNextDestination === null || this.distributionAssigned.includes(originalIndex)) return;
    this.distributionAssigned = [...this.distributionAssigned, originalIndex];
    // The last card left has only the last destination left.
    const remaining = this.distributionAvailableCards;
    if (remaining.length === 1 && this.distributionNextDestination !== null) {
      this.distributionAssigned = [...this.distributionAssigned, remaining[0].originalIndex];
    }
  }

  undoDistribution(): void {
    this.distributionAssigned = this.distributionAssigned.slice(0, -1);
  }

  confirmDistribution(): void {
    if (!this.distributionComplete) return;
    this.websocketService.send({
      type: MessageType.INTERACTION_ANSWER,
      shape: 'CARD_DISTRIBUTION',
      order: this.distributionAssigned
    });
    this.clearDistribution();
  }

  private clearDistribution(): void {
    this.distributingCards = false;
    this.distributionCards = [];
    this.distributionDestinations = [];
    this.distributionPrompt = '';
    this.distributionAssigned = [];
  }
}
