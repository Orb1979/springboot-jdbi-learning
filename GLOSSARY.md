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

**Order Summary**:
An order and the customer who placed it, without its order lines.
_Avoid_: Order header, order overview

**Customer Spending**:
A customer and the total they have spent: quantity times agreed price, summed over all their order lines. A customer with no orders has spent 0.
_Avoid_: Revenue, customer total
