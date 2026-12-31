-- Lab 1 last line of defense: one AFTER order per user per product, even if the Redis gate loses its state.
-- BEFORE stays unguarded on purpose: it is the version that shows the bug.
DELETE FROM event_order a USING event_order b
 WHERE a.variant = 'after' AND b.variant = 'after'
   AND a.product_id = b.product_id AND a.user_id = b.user_id AND a.id > b.id;
CREATE UNIQUE INDEX ux_event_order_after_user ON event_order (product_id, user_id) WHERE variant = 'after';
