import type { CostPartView } from './websocket.service';

/**
 * A kind of cost of a cast a {@link CostPayment} pays, which each cast route maps onto its own costs; the server's
 * `CostId`. The spell's own additional costs are paid under their {@link CostKey}s instead.
 */
export type CostId = 'IMPOSED_SACRIFICE' | 'CASUALTY' | 'CONSPIRE' | 'SPLICE';

/** The group a {@link CostKey}'s part counts within; the server's `CostKey.Group`. */
export type CostKeyGroup = 'ADDITIONAL' | 'KICKER' | 'BUYBACK' | 'REPEATED' | 'ALTERNATIVE' | 'PERMISSION' | 'IMPOSED'
  | 'CASUALTY' | 'CONSPIRE' | 'SPLICE';

/**
 * One cost of a cast, as the server lists it on the card view (`CostPartView.key`); the client echoes it back in a
 * {@link CostPayment} and never builds one. `alternative` is the side of an "[A] or [B]" cost, -1 (or left out) for
 * none; an ALTERNATIVE or PERMISSION part counts within the alternative cost or permission the request names.
 */
export interface CostKey {
  group: CostKeyGroup;
  part: number;
  alternative?: number;
}

/** Which cost a {@link CostPayment} pays: a {@link CostId} kind or a {@link CostKey}; the server's `CostRef`. */
export type CostRef = CostId | CostKey;

/** What a cost does with the objects its payment names; the server's `CostAction`. */
export type CostAction = 'SACRIFICE' | 'EXILE_PERMANENT' | 'TAP' | 'RETURN_TO_HAND' | 'REMOVE_COUNTERS'
  | 'PUT_COUNTERS' | 'DISCARD' | 'EXILE_FROM_GRAVEYARD' | 'BEHOLD' | 'FORAGE' | 'EXILE_FROM_HAND' | 'REVEAL'
  | 'PAY_LIFE' | 'PAY_MANA';

/** How many objects of one kind a cost's payment may name; the server's `Takes`. */
export type Takes = 'NONE' | 'ONE' | 'ANY';

/** Whether two costs are the same: the same id, or keys with the same group, part and side. */
export function sameCost(first: CostRef, second: CostRef): boolean {
  if (typeof first === 'string' || typeof second === 'string') return first === second;
  return first.group === second.group && first.part === second.part
    && (first.alternative ?? -1) === (second.alternative ?? -1);
}

/** The objects a PLAY_CARD request names to pay one of its costs; the server's `CostPayment`. */
export interface CostPayment {
  costId: CostRef;
  permanentIds?: string[];
  handCardIndices?: number[];
  graveyardCardIndices?: number[];
}

/** The lists of a {@link CostPayment} that name its objects, by the kind of object each names. */
export type CostObjectSlots = Required<Omit<CostPayment, 'costId'>>;

/** A message that names its costs' objects in one `costPayments` list, at most one payment per cost. */
export interface PaysCosts {
  costPayments?: CostPayment[];
}

/**
 * Names {@code objects} in the {@code slot} of the payment of {@code costId} on {@code message}, in place of what that
 * slot named before. An empty list still names the cost; null or undefined names nothing there, and a payment left naming nothing is removed, as is an empty `costPayments`.
 */
export function nameCostObjects<S extends keyof CostObjectSlots>(message: PaysCosts, costId: CostRef, slot: S,
                                                                 objects: CostObjectSlots[S] | null | undefined): void {
  const payment = paymentOf(message, costId);
  if (objects === null || objects === undefined) {
    if (!payment) return;
    delete payment[slot];
    if (payment.permanentIds || payment.handCardIndices || payment.graveyardCardIndices) return;
    message.costPayments = message.costPayments!.filter(other => other !== payment);
    if (message.costPayments.length === 0) delete message.costPayments;
    return;
  }
  const slots: Partial<CostObjectSlots> = payment ?? {};
  slots[slot] = [...objects] as CostObjectSlots[S];
  if (!payment) message.costPayments = [...(message.costPayments ?? []), { costId, ...slots }];
}

/**
 * Announces the cost {@code key} names on {@code message} with a payment naming nothing, unless a payment names it
 * already: the side of an "[A] or [B]" cost the cast pays, such as its life or its mana side (CR 601.2b).
 */
export function announceCost(message: PaysCosts, key: CostKey): void {
  if (paymentOf(message, key)) return;
  message.costPayments = [...(message.costPayments ?? []), { costId: key }];
}

/** Adds {@code objects} after those the {@code slot} of the payment of {@code costId} on {@code message} names. */
export function addCostObjects<S extends keyof CostObjectSlots>(message: PaysCosts, costId: CostRef, slot: S,
                                                                objects: CostObjectSlots[S]): void {
  const named = paymentOf(message, costId)?.[slot] ?? [];
  nameCostObjects(message, costId, slot, [...named, ...objects] as CostObjectSlots[S]);
}

/** The payment of `costId` a message names, or undefined when it names none. */
export function paymentOf(message: PaysCosts, costId: CostRef): CostPayment | undefined {
  return message.costPayments?.find(payment => sameCost(payment.costId, costId));
}

/** The parts of {@code parts} that pay the costs of the permission a cast uses: those under a PERMISSION key. */
export function permissionParts(parts: CostPartView[] | null | undefined): CostPartView[] {
  return partsOf(parts, 'PERMISSION');
}

/** The parts of {@code parts} under a key of {@code group}, such as a kicker's, a buyback's or the repeated payments'. */
export function partsOf(parts: CostPartView[] | null | undefined, group: CostKeyGroup): CostPartView[] {
  return (parts ?? []).filter(part => part.key.group === group);
}

/**
 * The one part among {@code parts} that does {@code action}; undefined when none does, or when several do, as a flow
 * that collects objects for one cost rather than prompting once per part can't tell them apart.
 */
export function partFor(parts: CostPartView[], action: CostAction): CostPartView | undefined {
  const matching = parts.filter(part => part.action === action);
  return matching.length === 1 ? matching[0] : undefined;
}

/** Which {@link Takes} of a {@link CostPartView} says how many objects of a slot's kind the part's payment names. */
const SLOT_TAKES: Record<keyof CostObjectSlots, 'permanents' | 'handCards' | 'graveyardCards'> = {
  permanentIds: 'permanents',
  handCardIndices: 'handCards',
  graveyardCardIndices: 'graveyardCards'
};

/**
 * Names {@code objects}, collected in one prompt, across those of {@code parts} that take objects of the {@code slot}'s
 * kind, in the order of the parts: a part asking for a count takes that many (one when it takes one), a part asking
 * for any number takes the rest. Objects left over name nothing.
 */
export function spreadCostObjects<S extends keyof CostObjectSlots>(message: PaysCosts, parts: CostPartView[], slot: S,
                                                                   objects: CostObjectSlots[S]): void {
  let next = 0;
  for (const part of parts) {
    const takes = part[SLOT_TAKES[slot]];
    if (takes === 'NONE' || next >= objects.length) continue;
    const wanted = takes === 'ONE' ? 1 : part.count > 0 ? part.count : objects.length - next;
    nameCostObjects(message, part.key, slot, objects.slice(next, next + wanted) as CostObjectSlots[S]);
    next += wanted;
  }
}
