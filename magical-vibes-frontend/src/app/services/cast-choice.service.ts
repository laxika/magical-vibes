import { Injectable, signal } from '@angular/core';
import {
  AlternativeCostView, BeginCastMessage, Card, CastInProgress, CastPermissionView, ForetellMessage, MessageType, PlotMessage,
  WebsocketService
} from './websocket.service';
import { hasCardType } from '../utils/format-utils';

/** The alternativeCostId that pays the mana cost, declining a free cast (the server's HandAlternativeCost.MANA_COST_ID). */
export const MANA_COST_ALTERNATIVE_ID = 'mana-cost';

/** The id of a card's printed alternative cost (the server's HandAlternativeCost.PRINTED_ID). */
const PRINTED_ALTERNATIVE_ID = 'printed';

/** The id of the cost a card with flashforward is cast for from exile. */
const FLASHFORWARD_ALTERNATIVE_ID = 'flashforward';

/** The button that plays a land card, rather than casting it, among its ways. */
const LAND_PLAY_LABEL = 'Play it as a land';

/** The fields of a BEGIN_CAST message beyond its type: the card, where it is cast from and the way it is cast. */
export type CastWayFields = Omit<BeginCastMessage, 'type'>;

/**
 * One way the player may begin casting a card, as its button reads: `begin` the BEGIN_CAST fields it adds to the
 * card's zone, or `action` the message of a special action taken instead of casting the card, or `face` an
 * Adventure, or the card prototyped, whose own ways are offered next.
 */
export interface CastWay {
  label: string;
  begin?: Partial<CastWayFields>;
  action?: ForetellMessage | PlotMessage;
  face?: { card: Card; fields: Partial<CastWayFields> };
}

/** What the player may do now with a card in their hand: cast it (or play it as a land), foretell it and plot it. */
export interface HandCardUses {
  castable: boolean;
  foretellable: boolean;
  plottable: boolean;
}

/** The ways offered for the card the player clicked, before its cast begins. */
export interface CastWayChoice {
  cardName: string;
  ways: CastWay[];
}

/**
 * Begins the player's casts and follows them. A click names the card and its zone; when the card can be cast more
 * than one way (an alternative cost, an Adventure, a free cast, one of several graveyard permissions) the player
 * picks the way first, as it restricts every later choice (CR 601.2b). The cast then begins with a BEGIN_CAST
 * message and the server asks each of its choices in turn through ordinary interaction prompts, whose `cast` names
 * the spell being cast ({@link castInProgress}); a CANCEL_CAST gives it up while the prompt says it may be
 * (CR 734.1).
 */
@Injectable({ providedIn: 'root' })
export class CastChoiceService {

  constructor(private websocketService: WebsocketService) {}

  /** The ways offered for the card being cast, or null when no way is being chosen. */
  readonly wayChoice = signal<CastWayChoice | null>(null);

  /** The cast the prompt on screen asks a question of, or null when none is. */
  readonly castInProgress = signal<CastInProgress | null>(null);

  /** The zone fields of the card whose way is being chosen. */
  private origin: CastWayFields = { cardIndex: 0 };

  reset(): void {
    this.wayChoice.set(null);
    this.castInProgress.set(null);
    this.origin = { cardIndex: 0 };
  }

  /** Casts the card at `index` of the player's hand, or plays it when it is a land. */
  castFromHand(index: number, card: Card): void {
    this.offer(card, { cardIndex: index });
  }

  /**
   * Uses the card at `index` of the player's hand in one of the ways `uses` allows now, asking which when there are
   * several: foretelling or plotting it is a special action beside its casts (CR 116.2h, 116.2k).
   */
  useFromHand(index: number, card: Card, uses: HandCardUses): void {
    const actions: CastWay[] = [];
    if (uses.foretellable) {
      actions.push({ label: 'Foretell', action: { type: MessageType.FORETELL, cardIndex: index } });
    }
    if (uses.plottable) {
      const cost = card.alternateCostManaCost ? ` ${card.alternateCostManaCost}` : '';
      actions.push({
        label: `Plot${cost}`, action: { type: MessageType.PLOT, cardIndex: index, fromLibraryTop: false }
      });
    }
    if (actions.length === 0) {
      if (uses.castable) this.castFromHand(index, card);
      return;
    }
    this.origin = { cardIndex: index };
    this.offerWays(card, [...(uses.castable ? castWays(card, {}, true) : []), ...actions]);
  }

  /** Casts the card at `index` of the revealed hand of `ownerId` (Sen Triplets). */
  castFromOpponentHand(index: number, ownerId: string, card: Card): void {
    this.offer(card, { cardIndex: index, handOwnerId: ownerId });
  }

  /** Casts a card from the command zone. */
  castFromCommandZone(card: Card): void {
    if (!card.id) return;
    this.offer(card, { cardIndex: 0, commandCardId: card.id });
  }

  /** Casts a card the server marked playable from exile or outside the game, named by its id. */
  castFromExile(card: Card): void {
    if (!card.id) return;
    const origin: CastWayFields = { cardIndex: 0, fromExileCardId: card.id };
    if (card.castAsAdventure) origin.adventure = true;
    if (card.hasFlashforward) origin.alternativeCostId = FLASHFORWARD_ALTERNATIVE_ID;
    this.offer(card, origin);
  }

  /**
   * Casts the top card of a library, the viewer's own or the one `card.libraryOwnerId` names, asking first which
   * permission it uses when several are listed (each may be used up separately). Life paid rather than its mana cost
   * is a permission of its own, so it is asked beside them. An entry that plots the card is no cast.
   */
  castFromLibraryTop(card: Card): void {
    if (card.plotFromLibraryTop) {
      const plot: PlotMessage = { type: MessageType.PLOT, cardIndex: 0, fromLibraryTop: true };
      this.websocketService.send(plot);
      return;
    }
    const origin: CastWayFields = { cardIndex: 0, fromLibraryTop: true };
    if (card.libraryOwnerId) origin.libraryOwnerId = card.libraryOwnerId;
    if (card.castAsAdventure) origin.adventure = true;
    const permissions = card.castPermissions ?? [];
    if (permissions.length < 2) {
      this.offer(card, origin);
      return;
    }
    this.origin = origin;
    const isLife = (option: AlternativeCostView) => option.id === 'permission-life';
    const costs = card.alternativeCosts ?? [];
    const cast: Card = { ...card, castPermissions: [], alternativeCosts: costs.filter(option => !isLife(option)) };
    this.wayChoice.set({
      cardName: card.name,
      ways: [
        ...permissions.map(permission => ({
          label: permissionLabel(permission), face: { card: cast, fields: { castPermissionId: permission.id } }
        })),
        ...alternativeCostWays({ ...card, alternativeCosts: costs.filter(isLife) }, {}, '')
      ]
    });
  }

  /**
   * Casts the card at `index` of the player's graveyard through a permission, asking which when several are listed,
   * and which cost it pays when the card's view lists alternatives to the mana cost a permission has it pay.
   * A single listed permission is named too: it is listed when other permissions apply to the card but can't be used
   * now, so the cast must say which one it uses. When it may be played from there as a land too (`playableAsLand`),
   * that is offered beside its casts.
   */
  castFromGraveyard(index: number, card: Card | undefined, playableAsLand = false): void {
    this.origin = { cardIndex: index, flashback: true };
    const ways: CastWay[] = !card ? [] : card.prototyped
      ? [...graveyardWays(card, { prototyped: false }, ''),
        ...graveyardWays(card.prototyped, { prototyped: true }, 'Prototype: ')]
      : graveyardWays(card, {}, '');
    if (card && playableAsLand) {
      ways.unshift({ label: LAND_PLAY_LABEL, begin: { flashback: undefined, fromGraveyard: true } });
    }
    if (card && ways.length > 0) {
      this.wayChoice.set({ cardName: card.name, ways });
      if (ways.length === 1) this.chooseWay(ways[0]);
      return;
    }
    this.begin({});
  }

  /** Plays the card at `index` of the player's graveyard as a land; the server asks which face when it has two. */
  playLandFromGraveyard(index: number): void {
    this.origin = { cardIndex: index, fromGraveyard: true };
    this.begin({});
  }

  chooseWay(way: CastWay): void {
    if (!this.wayChoice()) return;
    if (way.face) {
      this.offerWays(way.face.card, castWays(way.face.card, way.face.fields, false));
      return;
    }
    this.wayChoice.set(null);
    if (way.action) {
      this.websocketService.send(way.action);
      return;
    }
    this.begin(way.begin ?? {});
  }

  cancelWayChoice(): void {
    this.wayChoice.set(null);
  }

  /** Whether the cast on screen may be given up now. */
  get canCancelCast(): boolean {
    return this.castInProgress()?.cancellable === true;
  }

  /** Gives up the cast on screen: a begun cast is reversed, an optional resolution cast declined (CR 734.1). */
  cancelCast(): boolean {
    if (!this.canCancelCast) return false;
    this.websocketService.send({ type: MessageType.CANCEL_CAST });
    this.castInProgress.set(null);
    return true;
  }

  /** Records the cast the prompt just shown asks a question of, null for a prompt that asks none. */
  onPrompt(cast: CastInProgress | null | undefined): void {
    this.castInProgress.set(cast ?? null);
  }

  /** The prompt on screen was answered: the cast's next question, if any, arrives as a new prompt. */
  onAnswered(): void {
    this.castInProgress.set(null);
  }

  /** Whether the cast on screen is waiting on its payment, while its caster may activate mana abilities (CR 601.2g). */
  get payingForCast(): boolean {
    return this.castInProgress()?.step === 'PAYMENT';
  }

  /** Whether `card` is the card whose cast the prompt on screen asks a question of. */
  isCastCard(card: Card | null | undefined): boolean {
    const cast = this.castInProgress()?.card;
    return !!card?.id && !!cast?.id && cast.id === card.id;
  }

  /** Offers the ways `card` can be cast from the zone `origin` names, or begins its cast when it has only one. */
  private offer(card: Card, origin: CastWayFields): void {
    this.origin = origin;
    this.offerWays(card, castWays(card, {}, true));
  }

  private offerWays(card: Card, ways: CastWay[]): void {
    if (ways.length === 1 && !ways[0].face) {
      this.wayChoice.set({ cardName: card.name, ways });
      this.chooseWay(ways[0]);
      return;
    }
    this.wayChoice.set({ cardName: card.name, ways });
  }

  private begin(fields: Partial<CastWayFields>): void {
    this.websocketService.send({ type: MessageType.BEGIN_CAST, ...this.origin, ...fields } as BeginCastMessage);
  }
}

/**
 * The ways `card` can be cast, each adding `fields` to its zone's: its mana cost (a land is played instead, unless it
 * can only be cast face down), or the free cast it is offered and its mana cost as the alternative (CR 118.9); each
 * alternative cost it lists by id, that of a card with morph or disguise as its face-down cast (CR 702.37c); and, when
 * `withAdventures`, its Adventures, whose own ways follow (CR 716.3). A plot cost is no cost to cast the card for
 * (CR 116.2k). A card with prototype may be cast prototyped too, its own ways following; every way of it says which cast it is (CR 719.3).
 */
export function castWays(card: Card, fields: Partial<CastWayFields>, withAdventures: boolean): CastWay[] {
  if (card.prototyped) {
    const prototyped = card.prototyped;
    return [
      ...castWays({ ...card, prototyped: null }, { ...fields, prototyped: false }, withAdventures),
      {
        label: `Cast prototyped${prototyped.manaCost ? ' ' + prototyped.manaCost : ''}`,
        face: { card: prototyped, fields: { ...fields, prototyped: true } }
      }
    ];
  }
  const ways: CastWay[] = [];
  const cost = card.manaCost ? ` ${card.manaCost}` : '';
  if (card.freeCastOffered || (card.freeCastOfferedFaces?.length ?? 0) > 0) {
    const sources = card.freeCastSources ?? [];
    for (const source of sources) {
      ways.push({
        label: `Without paying its mana cost (${source.label})`, begin: { ...fields, alternativeCostId: source.id }
      });
    }
    if (sources.length === 0) {
      ways.push({ label: 'Without paying its mana cost', begin: { ...fields } });
    }
    ways.push({ label: `Pay its mana cost${cost}`, begin: { ...fields, alternativeCostId: MANA_COST_ALTERNATIVE_ID } });
  } else if (!card.landOnlyFaceDown) {
    ways.push({ label: hasCardType(card, 'LAND') ? LAND_PLAY_LABEL : `Pay mana${cost}`, begin: { ...fields } });
  }
  const castsFaceDown = ['MORPH', 'DISGUISE'].some(keyword => card.keywords?.includes(keyword));
  const options = card.alternativeCosts ?? [];
  for (const option of options) {
    if (option.id === PRINTED_ALTERNATIVE_ID && castsFaceDown) {
      ways.push({ label: alternativeCostText(option), begin: { ...fields, faceDown: true } });
    } else {
      ways.push({ label: alternativeCostText(option), begin: { ...fields, alternativeCostId: option.id } });
    }
  }
  const castsOnlyFromHand = ['PLOT', 'WARP'].some(keyword => card.keywords?.includes(keyword));
  if (options.length === 0 && card.hasAlternateCastingCost && !castsOnlyFromHand) {
    if (castsFaceDown) {
      ways.push({ label: 'Cast face down', begin: { ...fields, faceDown: true } });
    } else {
      ways.push({ label: 'Pay its alternative cost', begin: { ...fields, alternateCost: true } });
    }
  }
  if (withAdventures && card.adventure) {
    ways.push({
      label: `Cast ${card.adventure.name} (Adventure)${card.adventure.manaCost ? ' ' + card.adventure.manaCost : ''}`,
      face: { card: card.adventure, fields: { ...fields, adventure: true } }
    });
  }
  if (withAdventures && card.grantedAdventure) {
    const granted = card.grantedAdventure;
    ways.push({
      label: `Cast ${granted.name} (Adventure)${granted.manaCost ? ' ' + granted.manaCost : ''}`,
      face: { card: granted, fields: { ...fields, adventure: true, grantedAdventure: true } }
    });
  }
  return ways;
}

/** What paying `option` takes, for its button: its name, mana, life, energy and the objects it uses. */
export function alternativeCostText(option: AlternativeCostView): string {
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

/** What a cast's prompt says is done with its card: a land card asked for its face is played, not cast. */
export function castVerb(cast: CastInProgress): string {
  return cast.step === 'FACE' && !!cast.card && hasCardType(cast.card, 'LAND') ? 'Playing' : 'Casting';
}

/** What the step a cast prompt asks reads as beside the spell's name (a `CastInProgress.step`). */
export function castStepLabel(step: string): string {
  switch (step) {
    case 'FACE': return 'choose a face';
    case 'MODES': return 'choose its modes';
    case 'COST_WAY': return 'choose how to pay an additional cost';
    case 'KICKER': return 'kicker';
    case 'BUYBACK': return 'buyback';
    case 'REPEATS': return 'choose how many times to pay its additional costs';
    case 'X': return 'choose X';
    case 'PHYREXIAN': return 'choose how to pay its Phyrexian mana';
    case 'TARGETS': return 'choose its targets';
    case 'COSTS': return 'choose what pays its costs';
    case 'REVEAL': return 'choose a card to reveal';
    case 'DELVE': return 'delve';
    case 'CONVOKE': return 'convoke';
    case 'ASSIST': return 'another player may help pay';
    case 'PAYMENT': return 'activate mana abilities, then pay';
    case 'COUNTER_TYPE': return 'choose the counters to remove';
    case 'TARGET_GROUP': return 'choose what a target is chosen as';
    case 'ALTERNATIVE_COST': return 'choose which cost to pay';
    case 'COST_OBJECT': return 'choose what pays its cost';
    case 'GRAVEYARD_TARGETS': return 'choose its graveyard targets';
    case 'DEATH_REPLACEMENT': return 'a sacrificed permanent\'s replacement';
    default: return step.toLowerCase().replace(/_/g, ' ');
  }
}

/**
 * The ways a graveyard card may be cast with the characteristics `card` has, each adding `fields`: through each
 * permission listed, for its cost or an alternative to the mana cost it has paid, or as the only permission has it.
 */
function graveyardWays(card: Card, fields: Partial<CastWayFields>, prefix: string): CastWay[] {
  const permissions = card.castPermissions ?? [];
  if (permissions.length === 0) {
    const ways = alternativeCostWays(card, fields, prefix);
    return card.manaCost || ways.length === 0
      ? [{ label: prefix + (card.manaCost ? `Pay mana ${card.manaCost}` : 'Cast'), begin: { ...fields } }, ...ways]
      : ways;
  }
  return permissions.flatMap(permission => {
    const through = { ...fields, castPermissionId: permission.id };
    if (permission.faceDown) {
      return [{ label: `Cast face down, ${permissionLabel(permission)}`, begin: { ...through, faceDown: true } }];
    }
    return [
      { label: prefix + permissionLabel(permission), begin: through },
      ...(permission.paysManaCost ? alternativeCostWays(card, through, `${prefix}${permission.label}, `) : [])
    ];
  });
}

/** The ways a graveyard card's listed alternative costs add to a permission that has its mana cost paid. */
function alternativeCostWays(card: Card, fields: Partial<CastWayFields>, prefix: string): CastWay[] {
  return (card.alternativeCosts ?? []).map(option => ({
    label: prefix + alternativeCostText(option), begin: { ...fields, alternativeCostId: option.id }
  }));
}

function permissionLabel(permission: CastPermissionView): string {
  return permission.manaCost ? `${permission.label} ${permission.manaCost}` : permission.label;
}
