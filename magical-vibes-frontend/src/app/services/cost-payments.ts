/** Which cost of a cast a {@link CostPayment} pays; the server's `CostId`. */
export type CostId = 'SACRIFICE' | 'ALTERNATIVE_COST' | 'GRAVEYARD_EXILE' | 'DISCARD' | 'DISCARDS'
  | 'IMPOSED_SACRIFICE' | 'ADDITIONAL_COST_SACRIFICE' | 'ALTERNATIVE_COST_DISCARD' | 'BEHOLD' | 'BEHOLD_SELECTION'
  | 'CASUALTY' | 'CONSPIRE' | 'SPLICE' | 'TAP' | 'RETRACE_DISCARD' | 'COUNTER_REMOVAL' | 'KICKER' | 'REPEATED_COST'
  | 'PERMISSION_SACRIFICE';

/** The objects a PLAY_CARD request names to pay one of its costs; the server's `CostPayment`. */
export interface CostPayment {
  costId: CostId;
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
 * slot named before. An empty list still names the cost, as an empty ALTERNATIVE_COST asks for a plot or warp cast;
 * null or undefined names nothing there, and a payment left naming nothing is removed, as is an empty `costPayments`.
 */
export function nameCostObjects<S extends keyof CostObjectSlots>(message: PaysCosts, costId: CostId, slot: S,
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

/** Adds {@code objects} after those the {@code slot} of the payment of {@code costId} on {@code message} names. */
export function addCostObjects<S extends keyof CostObjectSlots>(message: PaysCosts, costId: CostId, slot: S,
                                                                objects: CostObjectSlots[S]): void {
  const named = paymentOf(message, costId)?.[slot] ?? [];
  nameCostObjects(message, costId, slot, [...named, ...objects] as CostObjectSlots[S]);
}

/** The payment of `costId` a message names, or undefined when it names none. */
export function paymentOf(message: PaysCosts, costId: CostId): CostPayment | undefined {
  return message.costPayments?.find(payment => payment.costId === costId);
}
