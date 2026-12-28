-- Build plan step 2 (owner approval 2026-12-28): Product Role, explicit colour links and clearances (Product Truth).
-- Nothing is assigned here: existing products start with no role, no colour link and no clearance statement, and
-- no value is derived from a code or a name.
ALTER TABLE product.sku
    ADD COLUMN primary_role       VARCHAR(20) CHECK (primary_role IN ('PANEL', 'SUPPORTING_PRODUCT')),
    ADD COLUMN colour_of_sku_id   VARCHAR(60) REFERENCES product.sku (sku_id),
    ADD COLUMN clearance_required BOOLEAN,
    ADD COLUMN clearance_left_mm  NUMERIC(12, 3) CHECK (clearance_left_mm >= 0),
    ADD COLUMN clearance_right_mm NUMERIC(12, 3) CHECK (clearance_right_mm >= 0),
    ADD COLUMN clearance_above_mm NUMERIC(12, 3) CHECK (clearance_above_mm >= 0),
    ADD COLUMN clearance_below_mm NUMERIC(12, 3) CHECK (clearance_below_mm >= 0),
    ADD COLUMN clearance_front_mm NUMERIC(12, 3) CHECK (clearance_front_mm >= 0),
    ADD CONSTRAINT sku_colour_link_not_self CHECK (colour_of_sku_id <> sku_id),
    -- NULL = not recorded, FALSE = recorded as not needed, TRUE = all five sides stated and at least one above zero.
    ADD CONSTRAINT sku_clearance_complete CHECK (
        (clearance_required IS NOT TRUE
            AND num_nonnulls(clearance_left_mm, clearance_right_mm, clearance_above_mm, clearance_below_mm,
                             clearance_front_mm) = 0)
        OR (clearance_required IS TRUE
            AND num_nonnulls(clearance_left_mm, clearance_right_mm, clearance_above_mm, clearance_below_mm,
                             clearance_front_mm) = 5
            AND clearance_left_mm + clearance_right_mm + clearance_above_mm + clearance_below_mm
                + clearance_front_mm > 0));

CREATE INDEX sku_colour_of_idx ON product.sku (colour_of_sku_id);

-- AB-01: role lock taken when a design that uses the SKU as PRIMARY is published. Permanent (G2-R5).
CREATE TABLE product.sku_role_lock (
    sku_id      VARCHAR(60) PRIMARY KEY REFERENCES product.sku (sku_id),
    locked_role VARCHAR(20) NOT NULL CHECK (locked_role IN ('PANEL', 'SUPPORTING_PRODUCT')),
    locked_at   TIMESTAMPTZ NOT NULL
);

CREATE FUNCTION product.prevent_role_lock_change() RETURNS trigger AS $$
BEGIN
    RAISE EXCEPTION 'A Product Role lock is permanent (G2-R5)';
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER sku_role_lock_permanent BEFORE UPDATE OR DELETE ON product.sku_role_lock
    FOR EACH ROW EXECUTE FUNCTION product.prevent_role_lock_change();

-- A role exists only with PRIMARY permission, and a locked role and its PRIMARY permission cannot change. Checked at
-- commit, because permitted classifications are rewritten row by row within one change.
CREATE FUNCTION product.check_primary_role() RETURNS trigger AS $$
DECLARE
    checked_id      VARCHAR(60);
    current_role_   VARCHAR(20);
    permits_primary BOOLEAN;
    locked          VARCHAR(20);
BEGIN
    IF TG_OP = 'DELETE' THEN
        checked_id := OLD.sku_id;
    ELSE
        checked_id := NEW.sku_id;
    END IF;
    SELECT s.primary_role INTO current_role_ FROM product.sku s WHERE s.sku_id = checked_id;
    SELECT EXISTS (SELECT 1 FROM product.sku_permitted_classification c
                   WHERE c.sku_id = checked_id AND c.classification = 'PRIMARY') INTO permits_primary;
    SELECT l.locked_role INTO locked FROM product.sku_role_lock l WHERE l.sku_id = checked_id;
    IF current_role_ IS NOT NULL AND NOT permits_primary THEN
        RAISE EXCEPTION 'SKU %: a Product Role requires PRIMARY permission (G2-R2)', checked_id;
    END IF;
    IF locked IS NOT NULL AND (current_role_ IS DISTINCT FROM locked OR NOT permits_primary) THEN
        RAISE EXCEPTION 'SKU %: the Product Role is locked by a published design (G2-R5)', checked_id;
    END IF;
    RETURN NULL;
END;
$$ LANGUAGE plpgsql;

CREATE CONSTRAINT TRIGGER sku_role_consistent AFTER INSERT OR UPDATE ON product.sku
    DEFERRABLE INITIALLY DEFERRED FOR EACH ROW EXECUTE FUNCTION product.check_primary_role();
CREATE CONSTRAINT TRIGGER sku_permission_role_consistent AFTER INSERT OR UPDATE OR DELETE
    ON product.sku_permitted_classification
    DEFERRABLE INITIALLY DEFERRED FOR EACH ROW EXECUTE FUNCTION product.check_primary_role();
CREATE CONSTRAINT TRIGGER sku_lock_role_consistent AFTER INSERT ON product.sku_role_lock
    DEFERRABLE INITIALLY DEFERRED FOR EACH ROW EXECUTE FUNCTION product.check_primary_role();
