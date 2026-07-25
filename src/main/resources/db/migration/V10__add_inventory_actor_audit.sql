ALTER TABLE inventory_movements ADD COLUMN actor_id VARCHAR(255);

UPDATE inventory_movements
SET actor_id = 'user:' || user_id
WHERE user_id IS NOT NULL;

ALTER TABLE inventory_movements ALTER COLUMN actor_id SET NOT NULL;

CREATE INDEX idx_inventory_movements_actor_id ON inventory_movements (actor_id);
