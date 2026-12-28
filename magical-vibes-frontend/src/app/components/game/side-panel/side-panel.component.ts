import { Component, Input, Output, EventEmitter, signal, inject, HostListener, ViewChild, ElementRef, OnChanges, OnDestroy, SimpleChanges, AfterViewChecked } from '@angular/core';
import { DomSanitizer, SafeHtml } from '@angular/platform-browser';
import { Card, CastInProgress, DelayedTriggerPayment, GameLogEntry, Permanent, StackEntry } from '../../../services/websocket.service';
import { GameChoiceService } from '../../../services/game-choice.service';
import { castStepLabel, castVerb } from '../../../services/cast-choice.service';
import { PreviewTarget, previewTarget } from '../../../services/card-preview.service';
import { manaSymbolHtml } from '../../../utils/mana-symbols';
import { CardDisplayComponent } from '../card-display/card-display.component';
import { CueAnchorDirective } from '../cue-overlay/cue-anchor.directive';

@Component({
  selector: 'app-side-panel',
  standalone: true,
  imports: [CardDisplayComponent, CueAnchorDirective],
  templateUrl: './side-panel.component.html',
  styleUrl: './side-panel.component.css'
})
export class SidePanelComponent implements OnChanges, OnDestroy, AfterViewChecked {
  readonly choice = inject(GameChoiceService);
  private sanitizer = inject(DomSanitizer);

  @Input() hoveredCard: Card | null = null;
  @Input() hoveredPermanent: Permanent | null = null;
  @Input() player1Name = '';
  @Input() player2Name = '';
  @Input() player1HandSize = 0;
  @Input() player2HandSize = 0;
  @Input() player1DeckSize = 0;
  @Input() player2DeckSize = 0;
  @Input() turnNumber = 0;
  @Input() stackEntries: StackEntry[] = [];
  @Input() isStackEmpty = true;
  @Input() myGraveyard: Card[] = [];
  @Input() opponentGraveyard: Card[] = [];
  @Input() opponentPlayerName = '';
  @Input() gameLog: GameLogEntry[] = [];
  @Input() manaEntries: { color: string; count: number }[] = [];
  @Input() declaringAttackers = false;
  @Input() declaringBlockers = false;
  @Input() attackTaxPerCreature = 0;
  @Input() mustAttackWithAtLeastOne = false;
  @Input() hasPriority = false;

  // Player info inputs
  @Input() isActivePlayer0 = false;
  @Input() isActivePlayer1 = false;
  @Input() holdsPriority0 = false;
  @Input() holdsPriority1 = false;
  @Input() lifeTotal0 = 20;
  @Input() lifeTotal1 = 20;
  @Input() poisonCounters0 = 0;
  @Input() poisonCounters1 = 0;
  @Input() energyCounters0 = 0;
  @Input() energyCounters1 = 0;
  @Input() radCounters0 = 0;
  @Input() radCounters1 = 0;
  @Input() playerId0 = '';
  @Input() playerId1 = '';
  @Input() stackTargetId: string | null = null;
  @Input() isGraveyardLandPlayable!: (index: number) => boolean;
  @Input() isGraveyardAbilityActivatable!: (index: number) => boolean;
  @Input() isFlashbackPlayable!: (index: number) => boolean;
  @Input() getPlayerName!: (playerId: string) => string;
  @Input() getStackEntryTargetName!: (entry: StackEntry) => string | null;
  @Input() searchTaxCost = 0;
  @Input() delayedTriggerPayments: DelayedTriggerPayment[] = [];
  @Input() myPlayerIndex = 0;
  @Input() isMindControlling = false;
  @Input() mindControlledPlayerName = '';

  @Output() passPriority = new EventEmitter<void>();
  @Output() paySearchTax = new EventEmitter<void>();
  @Output() confirmAttackers = new EventEmitter<void>();
  @Output() confirmBlockers = new EventEmitter<void>();
  @Output() playerBadgeClick = new EventEmitter<number>();
  @Output() surrenderClick = new EventEmitter<void>();
  @Output() cardHover = new EventEmitter<{ card: Card; permanent?: Permanent | null }>();
  @Output() cardHoverEnd = new EventEmitter<void>();
  @Output() stackEntryHover = new EventEmitter<StackEntry>();
  @Output() stackEntryHoverEnd = new EventEmitter<void>();
  @Output() graveyardLandPlay = new EventEmitter<number>();
  @Output() graveyardAbilityActivate = new EventEmitter<number>();
  @Output() flashbackPlay = new EventEmitter<number>();

  activeTab = signal<'log' | 'stack' | 'graveyard'>('log');
  showPlayerMenu = signal(false);
  logUnreadCount = signal(0);
  previewOverride = signal<Card | null>(null);
  /* Phone layout only: the tab content is collapsed by default to keep the
     bottom control strip compact; tapping a tab expands it, tapping the
     active tab again collapses it. Desktop CSS ignores the toggled class. */
  phoneTabsOpen = signal(false);

  onTabTap(tab: 'log' | 'stack' | 'graveyard'): void {
    if (this.activeTab() === tab) {
      this.phoneTabsOpen.update(open => !open);
    } else {
      this.phoneTabsOpen.set(true);
    }
    if (tab === 'log') {
      this.openLogTab();
    } else {
      this.activeTab.set(tab);
    }
  }

  @ViewChild('logEntries') private logEntriesRef?: ElementRef<HTMLElement>;
  private logPinnedToBottom = true;
  private shouldScrollLog = false;
  private seenLogCount = 0;

  /* A life total changing is the most consequential thing that happens off the board, and
     it used to happen silently — the number was simply different the next time you looked.
     Both badges render from the same markup, so the pending deltas are keyed by player
     index. The chip is absolutely positioned and purely additive: it never moves the row. */
  private static readonly LIFE_DELTA_MS = 1200;
  private readonly lifeDeltas = signal<Record<number, number | null>>({ 0: null, 1: null });
  private readonly lifeDeltaTimers = new Map<number, ReturnType<typeof setTimeout>>();

  get opponentBadgeLifeDelta(): number | null { return this.lifeDeltas()[this.opponentPlayerIndex]; }
  get myBadgeLifeDelta(): number | null { return this.lifeDeltas()[this.myPlayerIndex]; }

  private trackLifeChange(changes: SimpleChanges, input: string, playerIndex: number): void {
    const change = changes[input];
    if (!change || change.firstChange) return;
    const delta = change.currentValue - change.previousValue;
    if (!delta) return;
    this.lifeDeltas.update(d => ({ ...d, [playerIndex]: delta }));
    const running = this.lifeDeltaTimers.get(playerIndex);
    if (running != null) clearTimeout(running);
    this.lifeDeltaTimers.set(playerIndex, setTimeout(() => {
      this.lifeDeltas.update(d => ({ ...d, [playerIndex]: null }));
    }, SidePanelComponent.LIFE_DELTA_MS));
  }

  ngOnDestroy(): void {
    this.lifeDeltaTimers.forEach(t => clearTimeout(t));
    this.lifeDeltaTimers.clear();
  }

  ngOnChanges(changes: SimpleChanges): void {
    this.trackLifeChange(changes, 'lifeTotal0', 0);
    this.trackLifeChange(changes, 'lifeTotal1', 1);
    if (changes['gameLog']) {
      if (this.activeTab() === 'log') {
        this.seenLogCount = this.gameLog.length;
        if (this.logPinnedToBottom) {
          this.shouldScrollLog = true;
        }
      } else {
        this.logUnreadCount.set(this.gameLog.length - this.seenLogCount);
      }
    }
  }

  ngAfterViewChecked(): void {
    if (this.shouldScrollLog && this.logEntriesRef) {
      const el = this.logEntriesRef.nativeElement;
      el.scrollTop = el.scrollHeight;
      this.shouldScrollLog = false;
    }
  }

  openLogTab(): void {
    this.activeTab.set('log');
    this.seenLogCount = this.gameLog.length;
    this.logUnreadCount.set(0);
    this.logPinnedToBottom = true;
    this.shouldScrollLog = true;
  }

  onLogScroll(): void {
    const el = this.logEntriesRef?.nativeElement;
    if (el) {
      this.logPinnedToBottom = el.scrollHeight - el.scrollTop - el.clientHeight < 24;
    }
  }

  // Opponent is always shown on the left, my player on the right
  get opponentPlayerIndex(): number { return 1 - this.myPlayerIndex; }

  get opponentBadgeIsActive(): boolean { return this.opponentPlayerIndex === 0 ? this.isActivePlayer0 : this.isActivePlayer1; }
  get opponentBadgeHoldsPriority(): boolean { return this.opponentPlayerIndex === 0 ? this.holdsPriority0 : this.holdsPriority1; }
  get opponentBadgeLifeTotal(): number { return this.opponentPlayerIndex === 0 ? this.lifeTotal0 : this.lifeTotal1; }
  get opponentBadgePoisonCounters(): number { return this.opponentPlayerIndex === 0 ? this.poisonCounters0 : this.poisonCounters1; }
  get opponentBadgeEnergyCounters(): number { return this.opponentPlayerIndex === 0 ? this.energyCounters0 : this.energyCounters1; }
  get opponentBadgeRadCounters(): number { return this.opponentPlayerIndex === 0 ? this.radCounters0 : this.radCounters1; }
  get opponentBadgePlayerId(): string { return this.opponentPlayerIndex === 0 ? this.playerId0 : this.playerId1; }
  get opponentBadgeHandSize(): number { return this.opponentPlayerIndex === 0 ? this.player1HandSize : this.player2HandSize; }
  get opponentBadgeDeckSize(): number { return this.opponentPlayerIndex === 0 ? this.player1DeckSize : this.player2DeckSize; }

  get myBadgeName(): string { return this.myPlayerIndex === 0 ? this.player1Name : this.player2Name; }
  get myBadgeIsActive(): boolean { return this.myPlayerIndex === 0 ? this.isActivePlayer0 : this.isActivePlayer1; }
  get myBadgeHoldsPriority(): boolean { return this.myPlayerIndex === 0 ? this.holdsPriority0 : this.holdsPriority1; }
  get myBadgeLifeTotal(): number { return this.myPlayerIndex === 0 ? this.lifeTotal0 : this.lifeTotal1; }
  get myBadgePoisonCounters(): number { return this.myPlayerIndex === 0 ? this.poisonCounters0 : this.poisonCounters1; }
  get myBadgeEnergyCounters(): number { return this.myPlayerIndex === 0 ? this.energyCounters0 : this.energyCounters1; }
  get myBadgeRadCounters(): number { return this.myPlayerIndex === 0 ? this.radCounters0 : this.radCounters1; }
  get myBadgePlayerId(): string { return this.myPlayerIndex === 0 ? this.playerId0 : this.playerId1; }
  get myBadgeHandSize(): number { return this.myPlayerIndex === 0 ? this.player1HandSize : this.player2HandSize; }
  get myBadgeDeckSize(): number { return this.myPlayerIndex === 0 ? this.player1DeckSize : this.player2DeckSize; }

  switchToStackTab(): void {
    this.activeTab.set('stack');
  }

  switchToLogTabIfOnStack(): void {
    if (this.activeTab() === 'stack') {
      this.openLogTab();
    }
  }

  isStackTargetPlayer(playerIndex: number): boolean {
    const playerId = playerIndex === 0 ? this.playerId0 : this.playerId1;
    return this.stackTargetId === playerId;
  }

  /** Whether the open prompt lets this player choose {@link entry} as a target. */
  isChoosableStackEntry(entry: StackEntry): boolean {
    return (this.choice.choosingPermanent && this.choice.choosablePermanentIds().has(entry.cardId))
      || (this.choice.choosingMultiplePermanents && this.choice.multiPermanentChoiceIds().has(entry.cardId));
  }

  onStackEntryClick(entry: StackEntry): void {
    if (this.isChoosableStackEntry(entry)) {
      if (this.choice.choosingMultiplePermanents) {
        this.choice.toggleMultiPermanentSelection(entry.cardId);
      } else {
        this.choice.choosePermanent(entry.cardId);
      }
    } else if (this.choice.targeting.targetingSpell
      && (entry.isSpell || this.choice.targeting.validTargetIds().has(entry.cardId))) {
      this.choice.targeting.selectSpellTarget(entry);
    }
  }

  isStackTargetSpell(entry: StackEntry): boolean {
    return this.stackTargetId === entry.cardId;
  }

  readonly manaColors = ['W', 'U', 'B', 'R', 'G', 'C'];

  manaCount(color: string): number {
    return this.manaEntries.find(e => e.color === color)?.count ?? 0;
  }

  manaSymbol(color: string): SafeHtml {
    return this.sanitizer.bypassSecurityTrustHtml(manaSymbolHtml(`{${color}}`));
  }

  castVerb(cast: CastInProgress): string {
    return castVerb(cast);
  }

  castStepLabel(step: string): string {
    return castStepLabel(step);
  }

  formatAbilityDescription(description: string): SafeHtml {
    return this.sanitizer.bypassSecurityTrustHtml(manaSymbolHtml(description));
  }

  @HostListener('document:click')
  onDocumentClick(): void {
    this.showPlayerMenu.set(false);
  }

  onPlayerBadgeClick(event: MouseEvent, playerIndex: number): void {
    const isTargeting = this.choice.targeting.selectingTarget || this.choice.targeting.multiTargeting
      || this.choice.choosingPermanent || this.choice.choosingMultiplePermanents;
    if (playerIndex === this.myPlayerIndex && !isTargeting) {
      event.stopPropagation();
      this.showPlayerMenu.update(v => !v);
    } else {
      this.showPlayerMenu.set(false);
      this.playerBadgeClick.emit(playerIndex);
    }
  }

  onSurrenderClick(): void {
    this.showPlayerMenu.set(false);
    this.surrenderClick.emit();
  }

  onCardHover(card: Card, permanent?: Permanent | null): void {
    this.cardHover.emit({ card, permanent });
  }

  onCardHoverEnd(): void {
    this.cardHoverEnd.emit();
  }

  effectivePreviewCard(): Card | null {
    return this.previewOverride() ?? this.hoveredTarget()?.card ?? null;
  }

  effectivePreviewPermanent(): Permanent | null {
    return this.previewOverride() ? null : this.hoveredTarget()?.permanent ?? null;
  }

  /** Whether the preview shows the card a face-down permanent hides from everyone but the viewer. */
  previewShowsHiddenFace(): boolean {
    return !this.previewOverride() && (this.hoveredTarget()?.hiddenFace ?? false);
  }

  private hoveredTarget(): PreviewTarget | null {
    return this.hoveredCard ? previewTarget(this.hoveredCard, this.hoveredPermanent) : null;
  }

  onLogCardHover(card: Card): void {
    this.previewOverride.set(card);
  }

  onLogCardHoverEnd(): void {
    this.previewOverride.set(null);
  }
}
