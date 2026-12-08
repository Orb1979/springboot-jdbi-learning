# Ordering

Customers ordering products. A small domain used to practise writing joins.

## Language

**Customer**:
Someone who places orders.
_Avoid_: Client, buyer, user

**Product**:
Something that can be ordered, with a current price.
_Avoid_: Item, article

**Order**:
One customer's request for one or more products.
_Avoid_: Purchase, transaction

**Order Line**:
One product within an order, with its quantity and the price agreed when it was ordered.
_Avoid_: Order item, order detail
