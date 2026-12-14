import { foldCostPayments, paymentOf } from './cost-payments';

describe('foldCostPayments', () => {
  it('moves a one-object cost field into a payment of its cost', () => {
    const message = foldCostPayments<any>({ type: 'PLAY_CARD', cardIndex: 0, sacrificePermanentId: 'goblin' });

    expect(message.costPayments).toEqual([{ costId: 'SACRIFICE', permanentIds: ['goblin'] }]);
    expect(message.sacrificePermanentId).toBeUndefined();
    expect(message.cardIndex).toBe(0);
  });

  it('moves list fields into their slots and keeps every cost apart', () => {
    const message = foldCostPayments<any>({
      discardHandCardIndex: 2, exileGraveyardCardIndices: [0, 3], additionalCostSacrificePermanentIds: ['bear'],
    });

    expect(message.costPayments).toEqual([
      { costId: 'GRAVEYARD_EXILE', graveyardCardIndices: [0, 3] },
      { costId: 'DISCARD', handCardIndices: [2] },
      { costId: 'ADDITIONAL_COST_SACRIFICE', permanentIds: ['bear'] },
    ]);
  });

  it('puts the fields of one cost into one payment', () => {
    const message = foldCostPayments<any>({
      kickerPermanentIds: ['land'], kickerHandCardIndex: 1, kickerGraveyardCardIndices: [4],
      beholdPermanentId: 'elf', beholdHandCardIndex: 0,
    });

    expect(paymentOf(message, 'KICKER')).toEqual(
      { costId: 'KICKER', permanentIds: ['land'], handCardIndices: [1], graveyardCardIndices: [4] });
    expect(paymentOf(message, 'BEHOLD')).toEqual({ costId: 'BEHOLD', permanentIds: ['elf'], handCardIndices: [0] });
  });

  it('keeps a cost whose list is set empty, as a plot or warp cast names its alternative cost', () => {
    const message = foldCostPayments<any>({ alternateCostSacrificePermanentIds: [] });

    expect(message.costPayments).toEqual([{ costId: 'ALTERNATIVE_COST', permanentIds: [] }]);
  });

  it('names nothing for a field left null and adds no payments when none is named', () => {
    const message = foldCostPayments<any>({ type: 'PLAY_CARD', sacrificePermanentId: null, discardHandCardIndex: undefined });

    expect(message.costPayments).toBeUndefined();
    expect('sacrificePermanentId' in message).toBe(false);
    expect('discardHandCardIndex' in message).toBe(false);
  });

  it('leaves a message already folded as it is', () => {
    const message = foldCostPayments<any>({ discardHandCardIndices: [1, 2] });

    foldCostPayments(message);

    expect(message.costPayments).toEqual([{ costId: 'DISCARDS', handCardIndices: [1, 2] }]);
  });

  it('finds no payment for a cost the message does not name', () => {
    expect(paymentOf({ costPayments: [{ costId: 'TAP', permanentIds: ['x'] }] }, 'SACRIFICE')).toBeUndefined();
    expect(paymentOf({}, 'SACRIFICE')).toBeUndefined();
  });
});
