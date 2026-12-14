/** Which cost of a cast a {@link CostPayment} pays; the server's `CostId`. */
export type CostId = 'SACRIFICE' | 'ALTERNATIVE_COST' | 'GRAVEYARD_EXILE' | 'DISCARD' | 'DISCARDS'
  | 'IMPOSED_SACRIFICE' | 'ADDITIONAL_COST_SACRIFICE' | 'ALTERNATIVE_COST_DISCARD' | 'BEHOLD' | 'BEHOLD_SELECTION'
  | 'CASUALTY' | 'CONSPIRE' | 'SPLICE' | 'TAP' | 'RETRACE_DISCARD' | 'COUNTER_REMOVAL' | 'KICKER' | 'REPEATED_COST';

/** The objects a PLAY_CARD request names to pay one of its costs; the server's `CostPayment`. */
export interface CostPayment {
  costId: CostId;
  permanentIds?: string[];
  handCardIndices?: number[];
  graveyardCardIndices?: number[];
}

type Slot = 'permanentIds' | 'handCardIndices' | 'graveyardCardIndices';

/** Each field a cast is built with that names a cost's objects: the cost it pays, the slot, and whether it holds one
 *  object rather than a list. */
const COST_FIELDS: ReadonlyArray<[field: string, costId: CostId, slot: Slot, single: boolean]> = [
  ['sacrificePermanentId', 'SACRIFICE', 'permanentIds', true],
  ['alternateCostSacrificePermanentIds', 'ALTERNATIVE_COST', 'permanentIds', false],
  ['exileGraveyardCardIndices', 'GRAVEYARD_EXILE', 'graveyardCardIndices', false],
  ['discardHandCardIndex', 'DISCARD', 'handCardIndices', true],
  ['discardHandCardIndices', 'DISCARDS', 'handCardIndices', false],
  ['imposedSacrificePermanentIds', 'IMPOSED_SACRIFICE', 'permanentIds', false],
  ['additionalCostSacrificePermanentIds', 'ADDITIONAL_COST_SACRIFICE', 'permanentIds', false],
  ['alternativeCostDiscardHandCardIndex', 'ALTERNATIVE_COST_DISCARD', 'handCardIndices', true],
  ['beholdPermanentId', 'BEHOLD', 'permanentIds', true],
  ['beholdHandCardIndex', 'BEHOLD', 'handCardIndices', true],
  ['beholdPermanentIds', 'BEHOLD_SELECTION', 'permanentIds', false],
  ['beholdHandCardIndices', 'BEHOLD_SELECTION', 'handCardIndices', false],
  ['exileCounterCostPermanentIds', 'COUNTER_REMOVAL', 'permanentIds', false],
  ['casualtyCreatureIds', 'CASUALTY', 'permanentIds', false],
  ['kickerPermanentIds', 'KICKER', 'permanentIds', false],
  ['kickerHandCardIndex', 'KICKER', 'handCardIndices', true],
  ['kickerGraveyardCardIndices', 'KICKER', 'graveyardCardIndices', false],
  ['repeatedCostHandCardIndices', 'REPEATED_COST', 'handCardIndices', false],
  ['repeatedCostGraveyardCardIndices', 'REPEATED_COST', 'graveyardCardIndices', false],
];

/**
 * Moves the cost fields a PLAY_CARD message was built with (`sacrificePermanentId`, `discardHandCardIndex`, ...)
 * into the one `costPayments` list the server reads, a payment per cost. A field left null or unset names nothing;
 * a list set empty still names its cost, as an empty `alternateCostSacrificePermanentIds` asks for a plot or warp cast.
 * Mutates and returns `message`.
 */
export function foldCostPayments<T extends Record<string, any>>(message: T): T {
  const payments = new Map<CostId, CostPayment>();
  for (const [field, costId, slot, single] of COST_FIELDS) {
    const value = message[field];
    delete message[field];
    if (value === null || value === undefined) continue;
    const payment = payments.get(costId) ?? { costId };
    payment[slot] = [...(payment[slot] ?? []), ...(single ? [value] : value)] as any;
    payments.set(costId, payment);
  }
  if (payments.size > 0) {
    (message as Record<string, any>)['costPayments'] = [...payments.values()];
  }
  return message;
}

/** The payment of `costId` a folded message names, or undefined when it names none. */
export function paymentOf(message: { costPayments?: CostPayment[] }, costId: CostId): CostPayment | undefined {
  return message.costPayments?.find(payment => payment.costId === costId);
}
